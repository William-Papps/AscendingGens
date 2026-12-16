"""The VFX asset kit: sprites (textured planes), rigged models (one item model per bone) and their registry entries.

    from kit import Kit, RigBuilder
    kit = Kit()
    kit.sprite("ring.shock", image, kind="flat", purpose="Expanding shockwave ring")
    rig = RigBuilder(kit, "dragon", tex=256, density=2)
    head = rig.bone("head", (0, 0, 0))
    rig.box(head, (0, 0, 4), (10, 8, 12), SCALES)
    rig.finish()
    kit.finish()            # assets.yml + docs/ASSET_SPECIFICATION.md blocks, preview sheets

Everything is written into resourcepack/pack/assets/ascending under `vfx/`:
    items/vfx/<path>.json  models/item/vfx/<path>.json  textures/item/vfx/<path>.png
and every asset gets the ID `vfx.<path with dots>` (model key `ascending:vfx/<path>`). Gameplay code asks for the ID.

Model conventions (all models): one model unit = 1/16 block; the model's centre (8, 8, 8) is the display entity's
origin; `display.fixed` turns the model half a circle, which cancels the half turn an item display adds, so with
ItemDisplayTransform.FIXED model +X/+Y/+Z are world +X/+Y/+Z. Sprites are emissive (light_emission 15, no shading).

Sprite kinds:
    flat   a horizontal quad (ground circles, shockwaves, decals), visible from above and below
    card   a vertical quad facing +-Z (billboards, slashes, wings)
    cross  two vertical quads crossed on the Y axis, centred (flames, orbs, projectiles)
    pillar like cross, but standing on the origin (beams, pillars: scale Y to stretch them upwards)
    tube   an open n-sided prism around the Y axis, the texture wrapped once around (walls of light, vortices);
           `flare` > 0 leans the sides outwards (a cone / funnel)
Each sprite also gets dissolve frames `<name>_f1.._f3` (see paint.dissolve), and flipbook frames `<name>_0.._n` when
`frames` is given.
"""
import json
import math
import os
import pathlib
import re
import sys

import numpy as np
from PIL import Image

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(ROOT / "tools" / "objcubed"))
sys.path.insert(0, str(HERE))
from bbmodel import BBModel          # noqa: E402
import paint                         # noqa: E402

PACK = ROOT / "resourcepack" / "pack"
NS = "ascending"
ASSETS_YML = ROOT / "src" / "main" / "resources" / "assets.yml"
SPEC_MD = ROOT / "docs" / "ASSET_SPECIFICATION.md"
RIG_DIR = ROOT / "src" / "main" / "resources" / "vfx" / "rigs"
SRC_DIR = HERE / "models"
PREVIEW = ROOT / "build" / "vfx-preview"
STAND = 32.0   # upright sprites are this much flatter in the model than in the world (WorldFx.STAND)
TILT = 42.0    # how far their quads lie back: under 45, so they bake as "up" faces

FIXED = {"fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
         "gui": {"rotation": [20, 205, 0], "translation": [0, 0, 0], "scale": [0.6, 0.6, 0.6]}}
FADES = (0.3, 0.55, 0.8)


def _r(v):
    return round(float(v), 4)



def _retry(fn, tries=8):
    """Windows sometimes holds a freshly written file for a moment (indexer, virus scanner, the pack server reading
    it): a write that fails with EINVAL or a sharing violation succeeds a moment later."""
    import time
    for k in range(tries):
        try:
            return fn()
        except OSError:
            if k == tries - 1:
                raise
            time.sleep(0.15 * (k + 1))


def put_text(path, text, **kw):
    kw.setdefault("encoding", "utf-8")
    _retry(lambda: pathlib.Path(path).write_text(text, **kw))


def put_image(image, path):
    _retry(lambda: image.save(path))


class Kit:
    def __init__(self):
        self.entries = []      # (id, purpose, spec, placeholder)
        self.sheet = []        # (label, image) for the preview sheet

    # ------------------------------------------------------------------ files
    @staticmethod
    def _paths(path):
        base = PACK / "assets" / NS
        return base / "items" / "vfx" / f"{path}.json", base / "models" / "item" / "vfx" / f"{path}.json", \
            base / "textures" / "item" / "vfx" / f"{path}.png"

    def write_model(self, path, texture_path, elements, image=None, mcmeta=None):
        """Writes items json + model json (+ texture when image is given). texture_path: path under textures/item/vfx."""
        item, model, tex = self._paths(path)
        for p in (item, model, tex):
            p.parent.mkdir(parents=True, exist_ok=True)
        t = f"{NS}:item/vfx/{texture_path}"
        put_text(model, json.dumps({"textures": {"t": t, "particle": t}, "gui_light": "front", "display": FIXED,
                                     "elements": elements}, separators=(",", ":")), encoding="utf-8")
        put_text(item, json.dumps({"model": {"type": "minecraft:model", "model": f"{NS}:item/vfx/{path}"}}),
                        encoding="utf-8")
        if image is not None:
            put_image(image, tex)
            meta = tex.with_suffix(".png.mcmeta")
            if mcmeta:
                put_text(meta, json.dumps(mcmeta), encoding="utf-8")
            elif meta.exists():
                meta.unlink()

    def register(self, path, purpose, spec, placeholder):
        self.entries.append(("vfx." + path.replace("/", "."), purpose, spec, placeholder, f"{NS}:vfx/{path}"))

    # ------------------------------------------------------------------ sprites
    @staticmethod
    def sprite_elements(kind, w, h, sides=8, radius=8.0, flare=0.0, double=True):
        """Geometry of a sprite of w x h model units (see the module docstring for kinds)."""
        def face(uv):
            return {"uv": [_r(v) for v in uv], "texture": "#t"}
        el = []
        if kind == "flat":
            x0, x1, z0, z1 = 8 - w / 2, 8 + w / 2, 8 - h / 2, 8 + h / 2
            el.append({"from": [_r(x0), 8, _r(z0)], "to": [_r(x1), 8, _r(z1)],
                       "faces": {"up": face((0, 0, 16, 16)), "down": face((0, 16, 16, 0))}})
        elif kind in ("card", "cross", "pillar"):
            # Upright sprites are modelled lying back, squashed STAND times in height, and the display stands them up by
            # scaling Y (WorldFx.STAND). Why: the client shades every display quad by its face direction against two
            # lights from above, emissive or not (up 100 %, sides 50-74 %, down 40 %), and a quad's direction is its
            # nearest axis when the model is baked. A quad tilted 42 degrees from flat bakes as "up"; scaling Y leaves
            # that direction alone, so the sprite stands within two degrees of vertical and is still lit as a floor.
            rise = h / STAND
            ln = rise / math.sin(math.radians(TILT))
            y0 = 8 if kind == "pillar" else 8 - (h / 2) / STAND
            x0, x1 = 8 - w / 2, 8 + w / 2
            def lean(frm, to, axis, angle, uv, rot=0):
                f = face(uv)
                if rot:
                    f["rotation"] = rot
                return {"from": [_r(v) for v in frm], "to": [_r(v) for v in to], "faces": {"up": f},
                        "rotation": {"x": angle if axis == "x" else 0, "y": 0, "z": angle if axis == "z" else 0, "origin": [8, _r(y0), 8]}}
            el.append(lean((x0, y0, 8 - ln), (x1, y0, 8), "x", TILT, (0, 0, 16, 16)))             # seen from +Z
            # the back: a card is seen from both sides (mirrored, as the back of a painted sign is), each side lit as a floor
            el.append(lean((x0, y0, 8), (x1, y0, 8 + ln), "x", -TILT, (16, 16, 0, 0)))            # seen from -Z
            if kind != "card":
                el.append(lean((8 - ln, y0, x0), (8, y0, x1), "z", -TILT, (0, 0, 16, 16), 90))    # seen from +X
                el.append(lean((8, y0, x0), (8 + ln, y0, x1), "z", TILT, (0, 0, 16, 16), 270))    # seen from -X
        elif kind == "tube":
            side = 2 * radius * math.tan(math.pi / sides)
            y0 = 8 - h / 2
            for k in range(sides):
                u0, u1 = 16 * k / sides, 16 * (k + 1) / sides
                e = {"from": [_r(8 - side / 2), _r(y0), _r(8 + radius)], "to": [_r(8 + side / 2), _r(y0 + h), _r(8 + radius)],
                     "faces": {"south": face((u0, 0, u1, 16))}}
                if double:
                    e["faces"]["north"] = face((u1, 0, u0, 16))
                e["rotation"] = {"x": _r(-flare), "y": _r(360 * k / sides), "z": 0, "origin": [8, _r(y0), 8]} if flare else \
                    {"angle": _r(360 * k / sides), "axis": "y", "origin": [8, 8, 8]}
                el.append(e)
        else:
            raise ValueError(kind)
        for e in el:
            e["shade"] = False
            e["light_emission"] = 15
        lo = min(min(e["from"] + e["to"]) for e in el)
        hi = max(max(e["from"] + e["to"]) for e in el)
        if lo < -16 or hi > 32:
            raise ValueError(f"sprite geometry {lo}..{hi} leaves the -16..32 model range")
        return el

    def sprite(self, path, image, kind="flat", size=None, purpose="", placeholder="GLOWSTONE_DUST", fade=True,
               frames=None, loop=None, frametime=2, sides=8, radius=8.0, flare=0.0, soft=False):
        """image: PIL RGBA (any size; non-square images keep their aspect on the quad).
        frames: list of PIL images for a one-shot flipbook (-> <path>_0.._n; `image` is frame 0's fallback).
        loop: list of PIL images for a looping animated texture (.mcmeta, runs on the client's clock)."""
        w, h = image.size
        if size is None:
            size = (16.0, 16.0 * h / w) if w >= h else (16.0 * w / h, 16.0)
        el = self.sprite_elements(kind, size[0], size[1], sides, radius, flare)
        mcmeta = None
        tex = image
        if loop:
            strip = Image.new("RGBA", (w, h * len(loop)))
            for i, f in enumerate(loop):
                strip.paste(f, (0, h * i))
            tex = strip
            mcmeta = {"animation": {"frametime": frametime, "interpolate": False}}
        self.write_model(path, path, el, tex, mcmeta)
        variants = []
        if fade and not loop:
            for i, amount in enumerate(FADES, 1):
                self.write_model(f"{path}_f{i}", f"{path}_f{i}", el,
                                 paint.dissolve_soft(image, amount) if soft else paint.dissolve(image, amount))
            variants.append("dissolve `_f1.._f3`")
        if frames:
            for i, f in enumerate(frames):
                self.write_model(f"{path}_{i}", f"{path}_{i}", el, f)
            variants.append(f"flipbook `_0.._{len(frames) - 1}`")
        if loop:
            variants.append(f"looping texture, {len(loop)} frames x {frametime} ticks")
        spec = f"{kind} sprite, {w}x{h} px, emissive" + (", " + ", ".join(variants) if variants else "")
        self.register(path, purpose, spec, placeholder)
        self.sheet.append((path, image))
        if frames:
            for i, f in enumerate(frames):
                self.sheet.append((f"{path}_{i}", f))
        return path

    # ------------------------------------------------------------------ light (see light.py)
    def light(self, path, image, kind="quad", purpose="", placeholder="GLOWSTONE_DUST", frames=None, loop=None, frametime=2,
              sides=24):
        """A piece of pure light: images made with light.py, coloured and faded by the item's tint (custom model data
        colour 0; white when it has none). Every kind is one block big, so a motion's scale is its size in blocks:
            quad   1x1, upright, facing +-Z and centred; each side reads the right way round
            post   1x1, upright, standing on the origin (beams, bolts)
            tube   an open ring of `sides` walls, 1 across and 1 high, standing on the origin; the texture goes round once
        frames: flipbook (`_0.._n`; the plain ID shows the last frame); loop: an endlessly looping texture."""
        def face(uv):
            return {"uv": [_r(v) for v in uv], "texture": "#t", "tintindex": 0}
        if kind in ("quad", "post"):
            y0 = 8 if kind == "post" else 0
            el = [{"from": [0, y0, 8], "to": [16, y0 + 16, 8], "faces": {"south": face((0, 0, 16, 16)), "north": face((0, 0, 16, 16))}}]
        elif kind == "tube":
            el, side = [], 2 * 8 * math.tan(math.pi / sides)
            for k in range(sides):
                u0, u1 = 16 * k / sides, 16 * (k + 1) / sides
                el.append({"from": [_r(8 - side / 2), 8, 16], "to": [_r(8 + side / 2), 24, 16],
                           "faces": {"south": face((u0, 0, u1, 16)), "north": face((u1, 0, u0, 16))},
                           "rotation": {"x": 0, "y": _r(360 * k / sides), "z": 0, "origin": [8, 8, 8]}})
        else:
            raise ValueError(kind)
        for e in el:
            e["shade"] = False
            e["light_emission"] = 15
        mcmeta, tex = None, frames[-1] if frames else image
        if loop:
            image = loop[0]
            tex = Image.new("RGBA", (image.width, image.height * len(loop)))
            for i, f in enumerate(loop):
                tex.paste(f, (0, image.height * i))
            mcmeta = {"animation": {"frametime": frametime, "interpolate": False, "width": image.width, "height": image.height}}
        elif frames:
            image = frames[-1]
        self._light_model(path, el, tex, mcmeta)
        for i, f in enumerate(frames or []):
            self._light_model(f"{path}_{i}", el, f)
        spec = f"light {kind}, {image.width}x{image.height} px, tint = colour x opacity" \
            + (f", flipbook `_0.._{len(frames) - 1}`" if frames else "") + (f", loops {len(loop)} frames x {frametime} ticks" if loop else "")
        self.register(path, purpose, spec, placeholder)
        self.sheet.append((path, image))

    def _light_model(self, path, el, tex, mcmeta=None):
        self.write_model(path, path, el, tex, mcmeta)
        put_text(self._paths(path)[0], json.dumps({"model": {"type": "minecraft:model", "model": f"{NS}:item/vfx/{path}",
                 "tints": [{"type": "minecraft:custom_model_data", "index": 0, "default": 16777215}]}}), encoding="utf-8")

    # ------------------------------------------------------------------ registry + docs
    def finish(self):
        self._write_block(ASSETS_YML, "  # vfx:begin (generated by art/vfx/build.py; edit there)", "  # vfx:end",
                          [f"  {i}: {{placeholder: {ph}, model: \"{model}\"}}" for i, _, _, ph, model in self.entries],
                          anchor_before="\nglyphs:")
        rows = ["| ID | Purpose | Format | Placeholder | Status |", "|---|---|---|---|---|"]
        rows += [f"| `{i}` | {purpose} | {spec} | {ph} | delivered |" for i, purpose, spec, ph, _ in self.entries]
        self._write_block(SPEC_MD, "<!-- vfx:begin (generated by art/vfx/build.py; edit there) -->", "<!-- vfx:end -->",
                          rows, anchor_before=None, heading="\n## VFX library (enchantment animations)\n\n"
                          "Sprites and rig bones of the cinematic enchantment effects, built by `art/vfx/build.py` "
                          "(sources: `art/vfx/`, editable rigs: `art/vfx/models/*.bbmodel`). See `docs/VFX_PIPELINE.md`.\n")
        self._sheet()
        print(f"vfx: {len(self.entries)} assets")

    @staticmethod
    def _write_block(file, begin, end, lines, anchor_before=None, heading=""):
        text = file.read_text(encoding="utf-8")
        block = begin + "\n" + "\n".join(lines) + "\n" + end
        if begin in text:
            text = re.sub(re.escape(begin) + r".*?" + re.escape(end), lambda m: block, text, flags=re.S)
        elif anchor_before and anchor_before in text:
            text = text.replace(anchor_before, "\n" + block + "\n" + anchor_before, 1)
        else:
            text = text.rstrip("\n") + "\n" + heading + "\n" + block + "\n"
        put_text(file, text, encoding="utf-8", newline="\n")

    def _sheet(self):
        """Preview sheet of every sprite on a dark ground, 3x nearest-neighbour."""
        if not self.sheet:
            return
        PREVIEW.mkdir(parents=True, exist_ok=True)
        cell, cols = 200, 8
        rows = (len(self.sheet) + cols - 1) // cols
        out = Image.new("RGBA", (cell * cols, cell * rows), (24, 26, 34, 255))
        for i, (label, img) in enumerate(self.sheet):
            s = max(1, min((cell - 8) // img.width, (cell - 8) // img.height))
            big = img.resize((img.width * s, img.height * s), Image.NEAREST)
            x, y = (i % cols) * cell + (cell - big.width) // 2, (i // cols) * cell + (cell - big.height) // 2
            out.alpha_composite(big, (x, y))
        put_image(out, PREVIEW / "sprites.png")


# ====================================================================== rigs
FACE_DIMS = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}


def rot_matrix(rot):
    """Blockbench / item model rotation (degrees; X applied first, then Y, then Z) as a 3x3 matrix."""
    rx, ry, rz = (math.radians(a) for a in rot)
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    mx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    my = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    mz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return mz @ my @ mx


def face_corners(frm, to, face):
    """The face's corners in UV order (u1v1, u2v1, u2v2, u1v2), Minecraft's default face orientation."""
    x0, y0, z0 = frm
    x1, y1, z1 = to
    return {
        "north": [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)],
        "south": [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
        "east": [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
        "west": [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
        "up": [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
        "down": [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)],
    }[face]


def _mat(rot=None, pos=None, scale=1.0):
    m = np.eye(4)
    if rot is not None:
        m[:3, :3] = rot * scale
    elif scale != 1.0:
        m[:3, :3] *= scale
    if pos is not None:
        m[:3, 3] = pos
    return m


SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}


class Bone:
    def __init__(self, name, pivot, parent, tier):
        self.name, self.pivot, self.parent, self.tier = name, tuple(float(v) for v in pivot), parent, tier
        self.cubes = []
        self.group = None


class RigBuilder:
    """A rigged model: bones with pivots, boxes painted by a skin function, alpha planes painted as sprites.

    Coordinates are model units in the rig's rest pose (the rig faces +Z, up is +Y). density = texture pixels per
    model unit. A skin is `fn(face, w_px, h_px) -> RGBA uint8 array (h, w, 4)`.
    """

    def __init__(self, kit, name, tex=128, density=1.0, purpose=""):
        self.kit, self.name, self.tex, self.density, self.purpose = kit, name, tex, density, purpose
        self.image = Image.new("RGBA", (tex, tex), (0, 0, 0, 0))
        self.bones, self.clips = [], {}
        self._x = self._y = self._row = 0
        self._keys = {}
        # Blockbench ids from the rig's name, so a rebuild that changes nothing writes the same .bbmodel
        import random
        import uuid
        ids = random.Random("vfx rig " + name)
        uuid.uuid4 = lambda: uuid.UUID(int=ids.getrandbits(128), version=4)
        self.model = BBModel("vfx_" + name, tex, tex)

    # ------------------------------------------------------------------ building
    def bone(self, name, pivot=(0, 0, 0), parent=None, tier="MINIMAL", lit=False):
        """lit: a bone of feather / flame / cloth planes that must stay bright from the side. It takes only unrotated
        planes facing Z; they are exported as leaning "up" quads squashed STAND times in height, and the rig stands
        them up again (the same trick as upright sprites: the client lights a quad by its baked direction)."""
        b = Bone(name, pivot, parent, tier)
        b.lit = lit
        b.group = self.model.group(name, pivot, parent.group if parent else None)
        self.bones.append(b)
        return b

    def _alloc(self, w, h):
        w, h = max(1, int(round(w))), max(1, int(round(h)))
        if self._x + w > self.tex:
            self._x, self._y, self._row = 0, self._y + self._row + 1, 0
        if self._y + h > self.tex:
            raise ValueError(f"rig {self.name}: texture {self.tex}px is full")
        r = (self._x, self._y, w, h)
        self._x += w + 1
        self._row = max(self._row, h)
        return r

    def box(self, bone, center, size, skin, rot=(0, 0, 0), origin=None, key=None, density=None, emissive=False,
            hide=(), name=None):
        """A box centred on `center`. Same key = same texture rectangles (repeated parts share their paint)."""
        d = density or self.density
        frm = tuple(c - s / 2 for c, s in zip(center, size))
        to = tuple(c + s / 2 for c, s in zip(center, size))
        faces = {}
        cached = self._keys.get(key) if key else None
        for f, (a, b) in FACE_DIMS.items():
            if f in hide:
                continue
            if cached:
                faces[f] = cached[f]
                continue
            w, h = max(1, round(size[a] * d)), max(1, round(size[b] * d))
            rect = self._alloc(w, h)
            arr = skin(f, w, h)
            self.image.paste(Image.fromarray(np.asarray(arr, dtype=np.uint8), "RGBA"), rect[:2])
            faces[f] = (rect[0], rect[1], rect[0] + rect[2], rect[1] + rect[3])
        if key and not cached:
            self._keys[key] = faces
        self._add(bone, frm, to, faces, rot, origin or center, emissive, name or key or "box")

    def rod(self, bone, p0, p1, thick, skin, key=None, emissive=False, name=None, overlap=0.0):
        """A square bar from p0 to p1 (horns, limbs, whiskers): chains of rods stay connected whatever their angles."""
        d = np.array(p1, dtype=float) - np.array(p0, dtype=float)
        ln = float(np.linalg.norm(d))
        rx = -math.degrees(math.asin(max(-1.0, min(1.0, d[1] / ln))))
        ry = math.degrees(math.atan2(d[0], d[2]))
        t = thick if isinstance(thick, (tuple, list)) else (thick, thick)
        self.box(bone, (p0[0], p0[1], p0[2] + ln / 2 - overlap / 2), (t[0], t[1], ln + overlap), skin, rot=(rx, ry, 0),
                 origin=tuple(p0), key=key, emissive=emissive, name=name)

    def plane(self, bone, center, size, image, axis="z", rot=(0, 0, 0), origin=None, key=None, emissive=True, name=None):
        """A two-sided alpha plane. size = (width, height) in model units; the image is stretched over it.
        axis z: the plane faces +-Z (image right = +X, up = +Y); x: faces +-X (image right = +Z);
        y: horizontal (image right = +X, image top = -Z)."""
        cached = self._keys.get(key) if key else None
        if cached:
            rect = cached
        else:
            rect = self._alloc(*image.size)
            self.image.paste(image, rect[:2])
            if key:
                self._keys[key] = rect
        u1, v1, u2, v2 = rect[0], rect[1], rect[0] + rect[2], rect[1] + rect[3]
        w, h = size
        cx, cy, cz = center
        if axis == "z":
            frm, to = (cx - w / 2, cy - h / 2, cz), (cx + w / 2, cy + h / 2, cz)
            faces = {"south": (u1, v1, u2, v2), "north": (u2, v1, u1, v2)}
        elif axis == "x":
            frm, to = (cx, cy - h / 2, cz - w / 2), (cx, cy + h / 2, cz + w / 2)
            faces = {"west": (u1, v1, u2, v2), "east": (u2, v1, u1, v2)}
        else:
            frm, to = (cx - w / 2, cy, cz - h / 2), (cx + w / 2, cy, cz + h / 2)
            faces = {"up": (u1, v1, u2, v2), "down": (u1, v2, u2, v1)}
        self._add(bone, frm, to, faces, rot, origin or center, emissive, name or key or "plane")

    def _add(self, bone, frm, to, faces, rot, origin, emissive, name):
        cube = {"from": frm, "to": to, "faces": faces, "rot": tuple(rot), "origin": tuple(origin), "emissive": emissive}
        bone.cubes.append(cube)
        self.model.cube(bone.group, frm, to, {f: uv for f, uv in faces.items()}, rotation=rot, origin=origin, name=name,
                        emissive=emissive)

    def clip(self, name, length, tracks, loop=False):
        """tracks: bone name -> channel (rx ry rz tx ty tz s) -> [[tick, value, EASE?], ...]"""
        self.clips[name] = {"length": length, "loop": loop, "tracks": tracks}

    # ------------------------------------------------------------------ export
    def _lit_elements(self, bone, scale):
        px, py, pz = bone.pivot
        su = 16.0 / self.tex
        out = []
        for c in bone.cubes:
            (x0, y0, z0), (x1, y1, z1) = c["from"], c["to"]
            if abs(z1 - z0) > 1e-6 or any(abs(a) > 1e-6 for a in c["rot"]) or "south" not in c["faces"]:
                raise ValueError(f"rig {self.name}: lit bone {bone.name} takes only unrotated planes facing Z")
            u1, v1, u2, v2 = [v * su for v in c["faces"]["south"]]
            mx0, mx1 = 8 + (x0 - px) / scale, 8 + (x1 - px) / scale
            yb = 8 + (y0 - py) / scale / STAND
            zc = 8 + (z0 - pz) / scale
            ln = (y1 - y0) / scale / STAND / math.sin(math.radians(TILT))

            def quad(za, zb, angle, uv):
                e = {"from": [_r(mx0), _r(yb), _r(za)], "to": [_r(mx1), _r(yb), _r(zb)],
                     "faces": {"up": {"uv": [_r(v) for v in uv], "texture": "#t"}},
                     "rotation": {"x": angle, "y": 0, "z": 0, "origin": [8, _r(yb), _r(zc)]}}
                if c["emissive"]:
                    e["light_emission"] = 15
                    e["shade"] = False
                return e
            out.append(quad(zc - ln, zc, TILT, (u1, v1, u2, v2)))        # seen from +Z
            out.append(quad(zc, zc + ln, -TILT, (u1, v2, u2, v1)))       # seen from -Z
        return out

    def _elements(self, bone, scale):
        if getattr(bone, "lit", False):
            return self._lit_elements(bone, scale)
        px, py, pz = bone.pivot
        su, sv = 16.0 / self.tex, 16.0 / self.tex

        def m(p):
            return [_r(8 + (p[0] - px) / scale), _r(8 + (p[1] - py) / scale), _r(8 + (p[2] - pz) / scale)]
        out = []
        for c in bone.cubes:
            e = {"from": m(c["from"]), "to": m(c["to"]),
                 "faces": {f: {"uv": [_r(uv[0] * su), _r(uv[1] * sv), _r(uv[2] * su), _r(uv[3] * sv)], "texture": "#t"}
                           for f, uv in c["faces"].items()}}
            if any(abs(a) > 1e-6 for a in c["rot"]):
                e["rotation"] = {"x": _r(c["rot"][0]), "y": _r(c["rot"][1]), "z": _r(c["rot"][2]), "origin": m(c["origin"])}
            if c["emissive"]:
                e["light_emission"] = 15
                e["shade"] = False
            out.append(e)
        return out

    def _bone_scale(self, bone):
        """Item models must stay within -16..32: bigger bones are shrunk in the model and scaled back up by the rig."""
        ext = 0.0
        for c in bone.cubes:
            r = rot_matrix(c["rot"])
            for f in ("north", "south"):
                for p in face_corners(c["from"], c["to"], f):
                    q = r @ (np.array(p) - np.array(c["origin"])) + np.array(c["origin"]) - np.array(bone.pivot)
                    ext = max(ext, float(np.abs(q).max()))
        return max(1.0, ext / 23.5)

    def finish(self, placeholder="PAPER", fade=True):
        self.model.texture(self.name, self.image)
        SRC_DIR.mkdir(parents=True, exist_ok=True)
        data = self.model.to_json()
        data["animations"] = self._bb_animations()
        put_text((SRC_DIR / f"{self.name}.bbmodel"), json.dumps(data, indent=1), encoding="utf-8")
        tex_path = f"rig/{self.name}"
        base = PACK / "assets" / NS / "textures" / "item" / "vfx" / "rig"
        base.mkdir(parents=True, exist_ok=True)
        put_image(self.image, base / f"{self.name}.png")
        fades = []
        if fade:
            for i, amount in enumerate(FADES, 1):
                put_image(paint.dissolve(self.image, amount), base / f"{self.name}_f{i}.png")
                fades.append((f"_f{i}", f"{tex_path}_f{i}"))
        bones_json = []
        for b in self.bones:
            entry = {"name": b.name, "parent": b.parent.name if b.parent else None, "pivot": [_r(v) for v in b.pivot],
                     "tier": b.tier}
            if b.cubes:
                scale = self._bone_scale(b)
                el = self._elements(b, scale)
                path = f"rig/{self.name}/{b.name}"
                self.kit.write_model(path, tex_path, el)
                for suffix, tpath in fades:
                    self.kit.write_model(path + suffix, tpath, el)
                self.kit.register(path, f"{self.purpose or self.name}: bone `{b.name}`",
                                  f"rig bone ({len(el)} elements, shared {self.tex}px texture `vfx/rig/{self.name}.png`"
                                  + (", dissolve `_f1.._f3`" if fade else "") + ")", placeholder)
                entry["asset"] = "vfx." + path.replace("/", ".")
                if scale > 1.0:
                    entry["scale"] = _r(scale)
                if getattr(b, "lit", False):
                    entry["lit"] = True
            bones_json.append(entry)
        RIG_DIR.mkdir(parents=True, exist_ok=True)
        put_text((RIG_DIR / f"{self.name}.json"), json.dumps(
            {"name": self.name, "bones": bones_json, "clips": self.clips}, indent=1), encoding="utf-8", newline="\n")
        PREVIEW.mkdir(parents=True, exist_ok=True)
        put_image(self.image, PREVIEW / f"rig_{self.name}_texture.png")
        faces = sum(len(c["faces"]) for b in self.bones for c in b.cubes)
        print(f"rig {self.name}: {len(self.bones)} bones, {sum(len(b.cubes) for b in self.bones)} elements, {faces} faces")

    def _bb_animations(self):
        """The clips as Blockbench animations, so the rig opens with its motion in Blockbench."""
        import uuid
        out = []
        by_name = {b.name: b for b in self.bones}
        for name, clip in self.clips.items():
            animators = {}
            for bone, channels in clip["tracks"].items():
                keys = {}
                for ch, pts in channels.items():
                    kind = "rotation" if ch[0] == "r" else "position" if ch[0] == "t" else "scale"
                    for p in pts:
                        k = keys.setdefault((kind, p[0]), {"x": 1 if kind == "scale" else 0, "y": 1 if kind == "scale" else 0,
                                                           "z": 1 if kind == "scale" else 0})
                        if kind == "scale":
                            k["x"] = k["y"] = k["z"] = p[1]
                        else:
                            # Blockbench's animation X and Y rotations run the other way from cube rotations
                            sign = -1 if kind == "rotation" and ch[1] in "xy" else 1
                            k[ch[1]] = p[1] * sign
                animators[by_name[bone].group.uuid] = {"name": bone, "type": "bone", "keyframes": [
                    {"channel": kind, "data_points": [{"x": str(v["x"]), "y": str(v["y"]), "z": str(v["z"])}],
                     "uuid": str(uuid.uuid4()), "time": _r(t / 20.0), "color": -1, "interpolation": "catmullrom"}
                    for (kind, t), v in sorted(keys.items())]}
            out.append({"uuid": str(uuid.uuid4()), "name": name, "loop": "loop" if clip["loop"] else "once",
                        "override": False, "length": _r(clip["length"] / 20.0), "snapping": 20, "selected": False,
                        "anim_time_update": "", "blend_weight": "", "start_delay": "", "loop_delay": "",
                        "animators": animators})
        return out

    # ------------------------------------------------------------------ preview
    def part_quads(self, bone, matrix, pose=None, out=None):
        """World-space quads of one bone and its children, the bone's pivot placed by `matrix` (4x4).
        pose: bone name -> (rx, ry, rz) extra rotation in degrees."""
        pose = pose or {}
        out = [] if out is None else out
        m = matrix @ _mat(rot_matrix(pose.get(bone.name, (0, 0, 0))))
        for c in bone.cubes:
            r = rot_matrix(c["rot"])
            o = np.array(c["origin"])
            for f, uv in c["faces"].items():
                pts = []
                for p in face_corners(c["from"], c["to"], f):
                    q = r @ (np.array(p, dtype=float) - o) + o - np.array(bone.pivot)
                    pts.append((m @ np.append(q, 1.0))[:3])
                normal = np.cross(pts[1] - pts[0], pts[3] - pts[0])
                n = normal / (np.linalg.norm(normal) + 1e-9)
                shade = 1.0 if c["emissive"] else 0.5 + 0.5 * max(0.0, min(1.0, 0.55 + 0.45 * n[1] + 0.2 * n[2]))
                out.append((np.array(pts), uv, shade))
        for ch in self.bones:
            if ch.parent is bone:
                self.part_quads(ch, m @ _mat(None, np.array(ch.pivot) - np.array(bone.pivot)), pose, out)
        return out

    def quads(self, pose=None):
        """World-space textured quads of the whole rig in its rest layout."""
        out = []
        for b in self.bones:
            if b.parent is None:
                self.part_quads(b, _mat(None, np.array(b.pivot)), pose, out)
        return out

    def by_name(self, name):
        return next(b for b in self.bones if b.name == name)

    def render(self, file, yaw=30, pitch=20, size=(900, 600), zoom=None, pose=None, bg=(24, 26, 34, 255)):
        img = rasterise(self.quads(pose), self.image, yaw, pitch, size, zoom, bg)
        PREVIEW.mkdir(parents=True, exist_ok=True)
        put_image(img, PREVIEW / file)
        return img


def rasterise(quads, texture, yaw=30, pitch=20, size=(900, 600), zoom=None, bg=(24, 26, 34, 255)):
    """A small orthographic software renderer for previews: textured quads, z-buffer, alpha test, face shading.
    yaw turns the camera around the model (0 = looking at its front, +Z towards the camera)."""
    W, H = size
    tex = np.array(texture)
    ya, pa = math.radians(yaw), math.radians(pitch)
    ry = np.array([[math.cos(ya), 0, -math.sin(ya)], [0, 1, 0], [math.sin(ya), 0, math.cos(ya)]])
    rx = np.array([[1, 0, 0], [0, math.cos(pa), -math.sin(pa)], [0, math.sin(pa), math.cos(pa)]])
    view = rx @ ry
    allp = np.concatenate([q[0] for q in quads]) @ view.T
    lo, hi = allp.min(axis=0), allp.max(axis=0)
    if zoom is None:
        zoom = min((W - 40) / max(hi[0] - lo[0], 1e-6), (H - 40) / max(hi[1] - lo[1], 1e-6))
    cx, cy = (lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2
    color = np.zeros((H, W, 4), dtype=np.uint8)
    color[:] = bg
    depth = np.full((H, W), -1e18)
    for pts, uv, shade in quads:
        p = pts @ view.T
        sx = (p[:, 0] - cx) * zoom + W / 2
        sy = H / 2 - (p[:, 1] - cy) * zoom
        u1, v1, u2, v2 = uv
        uvs = np.array([(u1, v1), (u2, v1), (u2, v2), (u1, v2)], dtype=float)
        for tri in ((0, 1, 2), (0, 2, 3)):
            ax, ay, bx, by, cx2, cy2 = sx[tri[0]], sy[tri[0]], sx[tri[1]], sy[tri[1]], sx[tri[2]], sy[tri[2]]
            x0, x1 = int(max(0, math.floor(min(ax, bx, cx2)))), int(min(W - 1, math.ceil(max(ax, bx, cx2))))
            y0, y1 = int(max(0, math.floor(min(ay, by, cy2)))), int(min(H - 1, math.ceil(max(ay, by, cy2))))
            if x1 < x0 or y1 < y0:
                continue
            den = (by - cy2) * (ax - cx2) + (cx2 - bx) * (ay - cy2)
            if abs(den) < 1e-9:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
            w0 = ((by - cy2) * (gx - cx2) + (cx2 - bx) * (gy - cy2)) / den
            w1 = ((cy2 - ay) * (gx - cx2) + (ax - cx2) * (gy - cy2)) / den
            w2 = 1 - w0 - w1
            inside = (w0 >= -1e-6) & (w1 >= -1e-6) & (w2 >= -1e-6)
            if not inside.any():
                continue
            z = w0 * p[tri[0], 2] + w1 * p[tri[1], 2] + w2 * p[tri[2], 2]
            tu = w0 * uvs[tri[0], 0] + w1 * uvs[tri[1], 0] + w2 * uvs[tri[2], 0]
            tv = w0 * uvs[tri[0], 1] + w1 * uvs[tri[1], 1] + w2 * uvs[tri[2], 1]
            ui = np.clip(np.floor(np.minimum(tu, max(u1, u2) - 1e-3)).astype(int), 0, tex.shape[1] - 1)
            vi = np.clip(np.floor(np.minimum(tv, max(v1, v2) - 1e-3)).astype(int), 0, tex.shape[0] - 1)
            tx = tex[vi, ui]
            sub_d = depth[y0:y1 + 1, x0:x1 + 1]
            sub_c = color[y0:y1 + 1, x0:x1 + 1]
            ok = inside & (tx[..., 3] > 25) & (z > sub_d)
            rgb = np.clip(tx[..., :3].astype(float) * shade, 0, 255).astype(np.uint8)
            sub_c[ok, :3] = rgb[ok]
            sub_d[ok] = z[ok]
    return Image.fromarray(color, "RGBA")
