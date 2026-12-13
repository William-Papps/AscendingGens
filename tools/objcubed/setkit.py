"""Shared building blocks for worn 3D armour sets (geometry, UVs, texture, export staging).

    from setkit import SetBuilder, Material, _c
    s = SetBuilder("jade_talisman_1", here)
    s.add(s.body, (-4.5, 13, -2.5), (4.5, 24.5, 2.5), JADE, "cuirass", trim=GOLD, detail="lamellar")
    s.finish()

Conventions (README): the model faces north (-z), the wearer's right is +x, head/body/waist pivot at the neck
(0, 24, 0), arms at (+-5, 22, 0), legs and feet at (+-1.9, 12, 0). `mirror_into` mirrors a right-side piece across x
into the left group, sharing its texture rectangles. finish() culls buried faces, checks the face budget, saves the
editable .bbmodel, the atlas and the per-piece sub-models build_equipment.py exports.
"""
import math
import os

from bbmodel import BBModel
from pixelpaint import Atlas, Material, _c  # noqa: F401  (re-exported for set scripts)

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
PIECES = {"helmet": ["head"], "chestplate": ["body", "right_arm", "left_arm"],
          "leggings": ["waist", "right_leg", "left_leg"], "boots": ["right_foot", "left_foot"]}
# obj^3 draws one armour layer per four faces of the busiest carrier box (the head is an item model, not obj^3)
BUDGET = {"body": 280, "waist": 280, "right_arm": 150, "left_arm": 150, "right_leg": 150, "left_leg": 150,
          "right_foot": 150, "left_foot": 150, "head": 600}


# vanilla limb boxes in player pixels (the wearer's right is +x); armour sits outside these
HEAD = ((-4, 24, -4), (4, 32, 4))
BODY = ((-4, 12, -2), (4, 24, 2))
ARM_R = ((4, 12, -2), (8, 24, 2))
LEG_R = ((-0.1, 0, -2), (3.9, 12, 2))


class SetBuilder:
    def __init__(self, name: str, out_dir: str, size: int = 128, display: str | None = None):
        """name: asset name (e.g. wanderer_2); display: the armor.yml set name (e.g. "Wanderer II")."""
        self.name, self.out_dir, self.size, self.display = name, out_dir, size, display
        self.atlas = Atlas(size, size)
        self.model = BBModel(name, size, size)
        self.keys = {}          # texture key -> (face rects, material), for animation frames and custom painting
        self._painted = set()
        m = self.model
        self.head = m.group("head", (0, 24, 0))
        self.body = m.group("body", (0, 24, 0))
        self.r_arm = m.group("right_arm", (5, 22, 0))
        self.l_arm = m.group("left_arm", (-5, 22, 0))
        self.waist = m.group("waist", (0, 24, 0))       # rides the torso bone: pivot at the neck
        self.r_leg = m.group("right_leg", (1.9, 12, 0))
        self.l_leg = m.group("left_leg", (-1.9, 12, 0))
        self.r_foot = m.group("right_foot", (1.9, 12, 0))
        self.l_foot = m.group("left_foot", (-1.9, 12, 0))

    # ------------------------------------------------------------------ primitives
    def add(self, group, frm, to, mat, key, rot=(0, 0, 0), origin=None, trim=None, detail=None, emissive=False,
            mirror_into=None, name=None, hide=(), uv_scale=1.0):
        """A cube (and, with mirror_into, its mirror across x). Same key -> same texture rects (and paint).
        hide: faces never visible in any pose: no UV space, not exported."""
        size = tuple(b - a for a, b in zip(frm, to))
        faces = tuple(f for f in ("north", "east", "south", "west", "up", "down") if f not in hide)
        # uv_scale > 1 gives the faces more texels than units (crisp painted emblems on small plates)
        rects = self.atlas.cube_uv(tuple(v * uv_scale for v in size), key=key, faces=faces)
        self.keys[key] = (rects, mat)
        if key not in self._painted:
            self.atlas.paint(rects, mat, trim=trim, detail=detail)
            self._painted.add(key)
        if origin is None:
            origin = tuple((a + b) / 2 for a, b in zip(frm, to))
        self.model.cube(group, frm, to, Atlas.uv_of(rects), texture=0, rotation=rot, origin=origin,
                        name=name or key, emissive=emissive)
        if mirror_into is not None:
            uv = Atlas.uv_of(rects, mirror=True)
            uv["east"], uv["west"] = uv.get("west"), uv.get("east")
            uv = {f: v for f, v in uv.items() if v is not None}
            self.model.cube(mirror_into, (-to[0], frm[1], frm[2]), (-frm[0], to[1], to[2]), uv, texture=0,
                            rotation=(rot[0], -rot[1], -rot[2]), origin=(-origin[0], origin[1], origin[2]),
                            name=(name or key) + "_l", emissive=emissive)

    def arc_plate(self, group, center, radius, angle, length, thick, depth, mat, key, trim=None, detail=None,
                  mirror_into=None, name=None, edge=None):
        """A plate on an arc around center (x-y plane); angle 0 = on top (normal up), -90 = outer side (+x).
        edge: a material for a raised rim along the plate's outer edge."""
        a = math.radians(angle + 90)
        px, py = center[0] + radius * math.cos(a), center[1] + radius * math.sin(a)
        z0, z1 = center[2] - depth / 2, center[2] + depth / 2
        self.add(group, (px - length / 2, py - thick / 2, z0), (px + length / 2, py + thick / 2, z1), mat, key,
                 rot=(0, 0, angle), origin=(px, py, center[2]), trim=trim, detail=detail, mirror_into=mirror_into,
                 name=name)
        if edge is not None:
            ex, ey = px + (thick / 2 + 0.2) * math.cos(a), py + (thick / 2 + 0.2) * math.sin(a)
            ex2 = ex + (length / 2 - 0.3) * math.cos(a - math.pi / 2)
            ey2 = ey + (length / 2 - 0.3) * math.sin(a - math.pi / 2)
            self.add(group, (ex2 - 0.35, ey2 - 0.3, z0 - 0.15), (ex2 + 0.35, ey2 + 0.3, z1 + 0.15), edge,
                     key + "_edge", rot=(0, 0, angle), origin=(ex2, ey2, center[2]), mirror_into=mirror_into,
                     name=(name or key) + "_edge")

    def disc(self, group, center, radius, thick, mat, key, steps=3, trim=None, detail=None, emissive=False,
             mirror_into=None, name=None, facing="z"):
        """A round disc (facing z: in the x-y plane; facing x: in the y-z plane) built from `steps` squares
        rotated evenly through 90 degrees: 2 = octagon, 3 = dodecagon."""
        half = radius * math.cos(math.pi / (4 * steps))     # apothem of the 4*steps-gon with this circumradius
        cx, cy, cz = center
        base_thick = thick
        for k in range(steps):
            r = 90.0 * k / steps
            thick = base_thick - 0.06 * k        # never coplanar: overlapping squares would z-fight in game
            if facing == "z":
                frm, to, rot = (cx - half, cy - half, cz - thick / 2), (cx + half, cy + half, cz + thick / 2), (0, 0, r)
            elif facing == "y":     # horizontal disc (hat brims, dome tiers, shell layers)
                frm, to, rot = (cx - half, cy - thick / 2, cz - half), (cx + half, cy + thick / 2, cz + half), (0, r, 0)
            else:
                frm, to, rot = (cx - thick / 2, cy - half, cz - half), (cx + thick / 2, cy + half, cz + half), (r, 0, 0)
            self.add(group, frm, to, mat, key, rot=rot, origin=center, trim=trim, detail=detail, emissive=emissive,
                     mirror_into=mirror_into, name=f"{name or key}_{k}")

    def roundel(self, group, center, radius, thick, mat, key, facing="z", trim=None, detail=None, emissive=False,
                mirror_into=None, name=None):
        """A round plate the Minecraft way: a pixel circle of three axis-aligned boxes (wide, square, tall), never
        rotated squares (those read as a star/sawblade). facing z: in the x-y plane; x: y-z plane; y: horizontal."""
        cx, cy, cz = center
        for k, (a, b) in enumerate(((1.0, 0.55), (0.82, 0.82), (0.55, 1.0))):
            u, v, t = radius * a, radius * b, thick / 2 - 0.04 * (k == 1)
            if facing == "z":
                frm, to = (cx - u, cy - v, cz - t), (cx + u, cy + v, cz + t)
            elif facing == "x":
                frm, to = (cx - t, cy - v, cz - u), (cx + t, cy + v, cz + u)
            else:
                frm, to = (cx - u, cy - t, cz - v), (cx + u, cy + t, cz + v)
            self.add(group, frm, to, mat, f"{key}_{k}", trim=trim, detail=detail, emissive=emissive,
                     mirror_into=mirror_into, name=f"{name or key}_{k}")

    def cylinder(self, group, center, radius, length, mat, key, axis="x", steps=2, trim=None, detail=None,
                 mirror_into=None, name=None, emissive=False):
        """A short cylinder along an axis (bedrolls, scrolls, lanterns, gourds): a disc as thick as it is long."""
        facing = {"x": "x", "y": "y", "z": "z"}[axis]
        self.disc(group, center, radius, length, mat, key, steps=steps, trim=trim, detail=detail,
                  mirror_into=mirror_into, name=name, facing=facing, emissive=emissive)

    def cone_plates(self, group, apex, radius, pitch, n, thick, mat, key, detail=None, trim=None, name=None,
                    yaw0=0.0, hide=()):
        """A smooth cone (conical hats, roofs, flared skirts) of n plates radiating from the apex, each pitched
        `pitch` degrees below horizontal: the brim is a clean n-gon. Plates overlap near the apex."""
        L = radius / math.cos(math.radians(pitch))
        w = 2 * radius * math.tan(math.pi / n) + 0.25
        ax, ay, az = apex
        for k in range(n):
            self.add(group, (ax - w / 2, ay - thick, az), (ax + w / 2, ay, az + L), mat, key,
                     rot=(pitch, yaw0 + 360.0 * k / n, 0), origin=apex, detail=detail, trim=trim,
                     name=f"{name or key}_{k}", hide=hide)

    def cone(self, group, base_center, radii, layer_h, mat, key, steps=2, detail=None, mirror_into=None, name=None,
             tilt=(0, 0, 0)):
        """A stepped cone/dome of horizontal discs (conical hats, domes, roofs): radii from the bottom layer up."""
        bx, by, bz = base_center
        for i, rad in enumerate(radii):
            c = (bx, by + layer_h * (i + 0.5), bz)
            self.disc(group, c, rad, layer_h, mat, f"{key}{i}", steps=steps, detail=detail, mirror_into=mirror_into,
                      name=f"{name or key}_{i}", facing="y")

    def wrap(self, group, box, y0, y1, out, mat, key, trim=None, detail=None, mirror_into=None, name=None,
             hide=("up", "down"), rot=(0, 0, 0), origin=None, z_front=None):
        """A sleeve, band, trouser or boot around a limb box ((x0,y0,z0),(x1,y1,z1)), `out` texels outside it,
        between heights y0 and y1. Caps are hidden by default (they sit against the limb)."""
        (x0, by0, z0), (x1, by1, z1) = box
        # a cap at the very end of the limb (the shoulder top, the robe's neckline) is visible: keep it
        hide = tuple(f for f in hide if not (f == "up" and y1 >= by1 - 0.01) and not (f == "down" and y0 <= by0 + 0.01))
        frm = (x0 - out, y0, (z_front if z_front is not None else z0 - out))
        to = (x1 + out, y1, z1 + out)
        self.add(group, frm, to, mat, key, trim=trim, detail=detail, mirror_into=mirror_into, name=name, hide=hide,
                 rot=rot, origin=origin)

    def gem(self, group, c, size, mat, key, rot=(0, 0, 45), mirror_into=None, name=None, emissive=True):
        """A faceted gem (spirit stone, crystal, pearl) rotated to show its facets; glows unless emissive=False."""
        h = size / 2
        self.add(group, (c[0] - h, c[1] - h, c[2] - h), (c[0] + h, c[1] + h, c[2] + h), mat, key, rot=rot, origin=c,
                 detail="facet", emissive=emissive, mirror_into=mirror_into, name=name)

    def lotus(self, group, center, n, petal_len, petal_w, open_deg, mat, key, alt=None, axis="y", radius=0.6,
              mirror_into=None, name=None, yaw0=0.0):
        """A lotus: n petals around a centre, each rising from its base and opening `open_deg` from the axis.
        axis y: opens upwards (crowns, shoulder caps); axis x: opens outwards along +x (side ornaments)."""
        cx, cy, cz = center
        for k in range(n):
            a = yaw0 + 360.0 * k / n
            if axis == "y":
                bx, bz = cx + radius * math.sin(math.radians(a)), cz + radius * math.cos(math.radians(a))
                frm, to = (bx - petal_w / 2, cy, bz - 0.15), (bx + petal_w / 2, cy + petal_len, bz + 0.15)
                rot, origin = (open_deg, a, 0), (bx, cy, bz)
            else:
                by, bz = cy + radius * math.sin(math.radians(a)), cz + radius * math.cos(math.radians(a))
                frm, to = (cx, by - petal_w / 2, bz - 0.15), (cx + petal_len, by + petal_w / 2, bz + 0.15)
                rot, origin = (a, 0, -open_deg), (cx, by, bz)
            m = alt if (alt is not None and k % 2) else mat
            self.add(group, frm, to, m, key + ("_b" if m is alt else ""), rot=rot, origin=origin,
                     mirror_into=mirror_into, name=f"{name or key}_{k}")

    def crescent(self, group, center, radius, thick, depth, mat, key, start=200, end=340, segs=5, facing="z",
                 mirror_into=None, name=None, emissive=False):
        """A crescent moon (or any arc) of plate segments in the x-y plane (facing z) or y-z plane (facing x)."""
        cx, cy, cz = center
        span = (end - start) / segs
        seg_len = 2 * math.pi * radius * span / 360 + 0.25
        for k in range(segs):
            a = start + span * (k + 0.5)
            taper = 1.0 - abs((k + 0.5) / segs - 0.5) * 1.1
            th = max(0.35, thick * taper)
            if facing == "z":
                px, py = cx + radius * math.cos(math.radians(a)), cy + radius * math.sin(math.radians(a))
                frm, to = (px - seg_len / 2, py - th / 2, cz - depth / 2), (px + seg_len / 2, py + th / 2, cz + depth / 2)
                rot, origin = (0, 0, a + 90), (px, py, cz)
            else:
                pz, py = cz + radius * math.cos(math.radians(a)), cy + radius * math.sin(math.radians(a))
                frm, to = (cx - depth / 2, py - th / 2, pz - seg_len / 2), (cx + depth / 2, py + th / 2, pz + seg_len / 2)
                rot, origin = (-(a + 90), 0, 0), (cx, py, pz)
            self.add(group, frm, to, mat, f"{key}{k}", rot=rot, origin=origin, mirror_into=mirror_into,
                     name=f"{name or key}_{k}", emissive=emissive)

    def cloud(self, group, c, size, mat, key, alt=None, mirror_into=None, name=None, flat=0.7, emissive=False, parts=5):
        """A cloud puff: a cluster of `parts` (3-5) overlapping rounded blocks around c (`size` ~ its width)."""
        x, y, z = c
        h = size * 0.5
        parts_list = [((0, 0.15, 0), 1.0), ((-0.55, -0.1, 0.1), 0.7), ((0.6, -0.15, -0.05), 0.72), ((0.1, 0.45, 0.05), 0.6),
                 ((-0.25, -0.2, 0.45), 0.55)]
        for k, ((dx, dy, dz), sc) in enumerate(parts_list[:parts]):
            cx, cy, cz = x + dx * size, y + dy * size * flat, z + dz * size * 0.6
            r = h * sc
            m = alt if (alt is not None and k % 2) else mat
            self.add(group, (cx - r, cy - r * flat, cz - r * 0.8), (cx + r, cy + r * flat, cz + r * 0.8), m,
                     key + ("_b" if m is alt else ""), mirror_into=mirror_into, name=f"{name or key}_{k}",
                     emissive=emissive)

    def twinkle(self, materials, amount=0.65, frames=12, base=0.15):
        """Stars/sparks: every texture key of these materials flashes at its own phase (keys hash to a frame)."""
        mats = list(materials)

        def anim(f, frame):
            for i, (key, (rects, mat)) in enumerate(self.keys.items()):
                if any(mat is m for m in mats):
                    phase = (sum(map(ord, key)) * 7) % frames
                    d = min((f - phase) % frames, (phase - f) % frames)
                    k = amount if d == 0 else (amount * 0.45 if d == 1 else base)
                    for rect in rects.values():
                        self.tint(frame, rect, (255, 255, 255), k)
        return anim, frames

    def flicker(self, materials, amount=0.55, frames=12):
        """A lantern/flame animation: these materials brighten and dim irregularly."""
        mats = list(materials)
        levels = [0.55, 0.9, 0.7, 1.0, 0.6, 0.85, 0.5, 0.95, 0.75, 0.65, 1.0, 0.6]

        def anim(f, frame):
            k = levels[f % len(levels)]
            for key, (rects, mat) in self.keys.items():
                if any(mat is m for m in mats):
                    for rect in rects.values():
                        self.tint(frame, rect, (255, 250, 220), amount * k)
        return anim, frames

    # ------------------------------------------------------------------ texture helpers
    def tint(self, image, rect, toward, amount):
        x, y, w, h = rect
        px = image.load()
        for j in range(y, y + h):
            for i in range(x, x + w):
                c = px[i, j]
                px[i, j] = tuple(round(c[k] + (toward[k] - c[k]) * amount) for k in range(3)) + (c[3],)

    def pulse(self, materials, amount=0.5, frames=12, glint=None, glint_amount=0.55):
        """A helmet animation: every face of these materials breathes toward white; optional `glint` keys catch a
        travelling light at mid-cycle. Returns (animation, frames) for finish()."""
        mats = list(materials)

        def anim(f, frame):
            k = 0.5 - 0.5 * math.cos(2 * math.pi * f / frames)
            for key, (rects, mat) in self.keys.items():
                if any(mat is m for m in mats):
                    for rect in rects.values():
                        self.tint(frame, rect, (255, 255, 255), amount * k)
            if glint:
                mid = frames // 2
                for g, key in enumerate(glint):
                    d = abs(f - (mid - len(glint) // 2 + g))
                    if d <= 1 and key in self.keys:
                        for rect in self.keys[key][0].values():
                            self.tint(frame, rect, (255, 252, 230), glint_amount * (1.0 if d == 0 else 0.4))
        return anim, frames

    # ------------------------------------------------------------------ output
    def finish(self, animation=None, frames: int = 0):
        """Culls, checks the budget, saves .bbmodel + atlas + per-piece sub-models. animation(f, image) paints
        frame f (0..frames-1) onto a copy of the atlas; the strip is the helmet's animated texture."""
        m = self.model
        m.texture(self.name, self.atlas.image)
        culled = m.cull_hidden()
        out = os.path.join(self.out_dir, f"{self.name}.bbmodel")
        m.save(out)

        def count(g):
            return sum(count(ch) if hasattr(ch, "children") else sum(1 for v in ch.faces.values() if v)
                       for ch in g.children)
        faces = {g.name: count(g) for g in m.roots}
        print(f"{self.name}: culled {culled} hidden faces; faces per part: {faces}")
        for g in m.roots:     # a down face at y=0 z-fights the player's own foot: soles must reach below the foot
            if g.name in ("right_foot", "left_foot"):
                for c in g.children:
                    if hasattr(c, "frm") and abs(min(c.frm[1], c.to[1])) < 0.01 and c.faces.get("down") \
                            and not any(c.rotation):
                        print(f"  WARNING {c.name}: bottom face at y=0 z-fights the foot; start soles at y=-0.3")
        over = {k: v for k, v in faces.items() if v > BUDGET.get(k, 150)}
        if over:
            print(f"  WARNING over the face budget {BUDGET}: {over}")
        stage = os.path.join(ROOT, "build", "objcubed-pieces")
        os.makedirs(stage, exist_ok=True)
        for piece, groups in PIECES.items():
            m.save_subset(os.path.join(stage, f"{self.name}_{piece}.bbmodel"), groups)
        self.atlas.save(os.path.join(self.out_dir, f"{self.name}_atlas.png"))
        if animation and frames:
            from PIL import Image
            strip = Image.new("RGBA", (self.size, self.size * frames))
            for f in range(frames):
                frame = self.atlas.image.copy()
                animation(f, frame)
                strip.paste(frame, (0, self.size * f))
            strip.save(os.path.join(self.out_dir, f"{self.name}_helmet_anim.png"))
        rel = lambda p: os.path.relpath(p, ROOT).replace(os.sep, "/")       # noqa: E731
        manifest = {"name": self.name, "display": self.display, "bbmodel": rel(out), "faces": faces}
        if animation and frames:
            manifest["anim"] = rel(os.path.join(self.out_dir, f"{self.name}_helmet_anim.png"))
        import json
        with open(os.path.join(self.out_dir, f"{self.name}.set.json"), "w", encoding="utf-8") as fh:
            json.dump(manifest, fh, indent=1)
        print(out, m.stats())
        return faces
