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
          "right_foot": 150, "left_foot": 150, "head": 400}


class SetBuilder:
    def __init__(self, name: str, out_dir: str, size: int = 128):
        self.name, self.out_dir, self.size = name, out_dir, size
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
            mirror_into=None, name=None, hide=()):
        """A cube (and, with mirror_into, its mirror across x). Same key -> same texture rects (and paint).
        hide: faces never visible in any pose: no UV space, not exported."""
        size = tuple(b - a for a, b in zip(frm, to))
        faces = tuple(f for f in ("north", "east", "south", "west", "up", "down") if f not in hide)
        rects = self.atlas.cube_uv(size, key=key, faces=faces)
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
        for k in range(steps):
            r = 90.0 * k / steps
            if facing == "z":
                frm, to, rot = (cx - half, cy - half, cz - thick / 2), (cx + half, cy + half, cz + thick / 2), (0, 0, r)
            else:
                frm, to, rot = (cx - thick / 2, cy - half, cz - half), (cx + thick / 2, cy + half, cz + half), (r, 0, 0)
            self.add(group, frm, to, mat, key, rot=rot, origin=center, trim=trim, detail=detail, emissive=emissive,
                     mirror_into=mirror_into, name=f"{name or key}_{k}")

    # ------------------------------------------------------------------ texture helpers
    def tint(self, image, rect, toward, amount):
        x, y, w, h = rect
        px = image.load()
        for j in range(y, y + h):
            for i in range(x, x + w):
                c = px[i, j]
                px[i, j] = tuple(round(c[k] + (toward[k] - c[k]) * amount) for k in range(3)) + (c[3],)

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
        print(out, m.stats())
        return faces
