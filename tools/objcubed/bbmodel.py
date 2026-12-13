"""Write Blockbench .bbmodel projects (format 5.0, "Generic Model") from Python.

The output is an ordinary editable Blockbench project: named bone groups with
pivots, cubes with free rotations, per-face UVs and embedded textures. Models
are authored in code so they can be rebuilt exactly, then opened, inspected
and adjusted in Blockbench like any hand-made model.

    m = BBModel("divine_ascendant_1", 128, 128)
    tex = m.texture("divine", image)                 # PIL.Image (RGBA)
    body = m.group("body", origin=(0, 24, 0))
    m.cube(body, (-4.5, 13, -2.5), (4.5, 24.5, 2.5), uv=uvmap, texture=tex)
    m.save("art/models/divine_ascendant_1.bbmodel")
"""
from __future__ import annotations

import base64
import io
import json
import uuid as _uuid
from dataclasses import dataclass, field

FACES = ("north", "east", "south", "west", "up", "down")

# obj^3 body parts (tools/objcubed/upstream/objcubed.js PART_NAME_TO_ID). A group with one of these names is
# tagged automatically; the tag makes obj^3 anchor the part at the group's pivot (the joint) instead of its
# bounding box, so geometry lands where it was modelled.
BODY_PARTS = {"body": 0, "chest": 0, "torso": 0, "head": 1, "right_arm": 2, "left_arm": 3, "right_leg": 4,
              "left_leg": 5, "right_foot": 6, "left_foot": 7, "right_boot": 6, "left_boot": 7, "waist": 8, "hips": 8}


def _uuid4() -> str:
    return str(_uuid.uuid4())


@dataclass
class Group:
    name: str
    origin: tuple
    rotation: tuple = (0, 0, 0)
    uuid: str = field(default_factory=_uuid4)
    children: list = field(default_factory=list)   # Group or Cube
    color: int = 0


@dataclass
class Cube:
    name: str
    frm: tuple
    to: tuple
    origin: tuple
    rotation: tuple
    faces: dict                                     # face -> {"uv": [u1, v1, u2, v2], "texture": idx} or None
    inflate: float = 0.0
    color: int = 0
    uuid: str = field(default_factory=_uuid4)
    emissive: bool = False


def _rot_matrix(rot):
    """Blockbench cube rotation (degrees, Euler order ZYX: X applied first, then Y, then Z) as a 3x3 matrix."""
    import math
    rx, ry, rz = (math.radians(a) for a in rot)
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    X = ((1, 0, 0), (0, cx, -sx), (0, sx, cx))
    Y = ((cy, 0, sy), (0, 1, 0), (-sy, 0, cy))
    Z = ((cz, -sz, 0), (sz, cz, 0), (0, 0, 1))

    def mul(a, b):
        return tuple(tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)) for i in range(3))
    return mul(Z, mul(Y, X))


def _to_world(p, origin, m):
    d = [p[i] - origin[i] for i in range(3)]
    return tuple(origin[i] + sum(m[i][k] * d[k] for k in range(3)) for i in range(3))


def _inside(w, c, m, tol=0.01):
    """Is the world point w strictly inside cube c (rotation matrix m)?"""
    d = [w[i] - c.origin[i] for i in range(3)]
    loc = [c.origin[i] + sum(m[k][i] * d[k] for k in range(3)) for i in range(3)]   # transpose = inverse
    return all(min(c.frm[i], c.to[i]) - c.inflate + tol < loc[i] < max(c.frm[i], c.to[i]) + c.inflate - tol
               for i in range(3))


def _face_samples(c, face, n, eps):
    lo = [min(a, b) - c.inflate for a, b in zip(c.frm, c.to)]
    hi = [max(a, b) + c.inflate for a, b in zip(c.frm, c.to)]
    axis, side = {"east": (0, 1), "west": (0, 0), "up": (1, 1), "down": (1, 0), "south": (2, 1), "north": (2, 0)}[face]
    u, v = [i for i in range(3) if i != axis]
    pts = []
    for i in range(n):
        for j in range(n):
            p = [0.0, 0.0, 0.0]
            p[axis] = hi[axis] + eps if side else lo[axis] - eps
            p[u] = lo[u] + (hi[u] - lo[u]) * (i + 0.5) / n
            p[v] = lo[v] + (hi[v] - lo[v]) * (j + 0.5) / n
            pts.append(p)
    # the corners matter too: a face poking out at one edge is visible
    for cu in (lo[u] + 0.02, hi[u] - 0.02):
        for cv in (lo[v] + 0.02, hi[v] - 0.02):
            p = [0.0, 0.0, 0.0]
            p[axis] = hi[axis] + eps if side else lo[axis] - eps
            p[u], p[v] = cu, cv
            pts.append(p)
    return pts


class BBModel:
    def __init__(self, name: str, tex_w: int = 64, tex_h: int = 64):
        self.name = name
        self.tex_w, self.tex_h = tex_w, tex_h
        self.roots: list = []
        self.textures: list = []                    # (name, PIL image)

    # ------------------------------------------------------------------ building
    def texture(self, name: str, image) -> int:
        self.textures.append((name, image))
        return len(self.textures) - 1

    def group(self, name: str, origin=(0, 0, 0), parent: Group | None = None, rotation=(0, 0, 0), color=0) -> Group:
        g = Group(name, tuple(origin), tuple(rotation), color=color)
        (parent.children if parent else self.roots).append(g)
        return g

    def cube(self, parent: Group, frm, to, uv: dict, texture: int = 0, rotation=(0, 0, 0), origin=None,
             inflate=0.0, name="cube", color=0, emissive=False) -> Cube:
        """uv: face -> (u1, v1, u2, v2) in texture pixels, or None to leave the face empty."""
        if origin is None:
            origin = tuple((a + b) / 2 for a, b in zip(frm, to))
        faces = {}
        for f in FACES:
            r = uv.get(f)
            faces[f] = {"uv": [round(x, 4) for x in r], "texture": texture} if r is not None else None
        c = Cube(name, tuple(frm), tuple(to), tuple(origin), tuple(rotation), faces, inflate, color, emissive=emissive)
        parent.children.append(c)
        return c

    # ------------------------------------------------------------------ face culling
    def cull_hidden(self, samples: int = 4, eps: float = 0.05) -> int:
        """Removes faces buried inside other cubes of the same top-level group (they can never be seen).

        Every exported face costs render time in obj^3 armour (each carrier box carries four faces per armour
        layer), so faces against the body or under other plates are dropped. A face is hidden when a grid of
        points just outside it all lie inside other cubes of its group; groups are separate because they move
        apart in game. Returns the number of faces removed.
        """
        removed = 0
        for root in self.roots:
            if not isinstance(root, Group):
                continue
            cubes = []

            def rec(n):
                if isinstance(n, Group):
                    for ch in n.children:
                        rec(ch)
                else:
                    cubes.append(n)
            rec(root)
            frames = [(c, _rot_matrix(c.rotation)) for c in cubes]
            for c, m in frames:
                for f in FACES:
                    if c.faces.get(f) is None:
                        continue
                    pts = _face_samples(c, f, samples, eps)
                    world = [_to_world(p, c.origin, m) for p in pts]
                    if all(any(o is not c and _inside(w, o, om) for o, om in frames) for w in world):
                        c.faces[f] = None
                        removed += 1
        return removed

    # ------------------------------------------------------------------ output
    def _walk(self):
        groups, cubes = [], []

        def rec(node):
            if isinstance(node, Group):
                groups.append(node)
                for ch in node.children:
                    rec(ch)
            else:
                cubes.append(node)
        for r in self.roots:
            rec(r)
        return groups, cubes

    def to_json(self) -> dict:
        groups, cubes = self._walk()
        elements = []
        for c in cubes:
            faces = {}
            for f in FACES:
                v = c.faces[f]
                faces[f] = v if v is not None else {"uv": [0, 0, 0, 0], "texture": None}
            el = {
                "name": c.name, "box_uv": False, "render_order": "default", "locked": False, "export": True,
                "scope": 0, "allow_mirror_modeling": True,
                "from": [round(x, 4) for x in c.frm], "to": [round(x, 4) for x in c.to],
                "autouv": 0, "color": c.color, "rotation": [round(x, 4) for x in c.rotation],
                "origin": [round(x, 4) for x in c.origin], "faces": faces, "type": "cube", "uuid": c.uuid,
            }
            if c.inflate:
                el["inflate"] = c.inflate
            if c.emissive:
                # obj^3 reads its own cube property (and also a name ending in _e)
                el["objcubed_light_emission"] = 15
                if not el["name"].endswith("_e"):
                    el["name"] += "_e"
            elements.append(el)
        group_json = [{
            "name": g.name, "uuid": g.uuid, "export": True, "locked": False, "scope": 0, "selected": False,
            "_static": {"properties": {}, "temp_data": {}}, "origin": list(g.origin), "rotation": list(g.rotation),
            "color": g.color, "children": [], "reset": False, "shade": True, "mirror_uv": False, "visibility": True,
            "autouv": 0, "isOpen": True, "primary_selected": False,
        } for g in groups]

        def outline(node):
            if isinstance(node, Group):
                return {"uuid": node.uuid, "isOpen": True, "children": [outline(ch) for ch in node.children]}
            return node.uuid

        textures = []
        for i, (name, img) in enumerate(self.textures):
            buf = io.BytesIO()
            img.save(buf, "PNG")
            data = "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()
            textures.append({
                "name": name if name.endswith(".png") else name + ".png", "path": "", "folder": "block",
                "namespace": "", "id": str(i), "group": "", "scope": 0, "width": img.width, "height": img.height,
                "uv_width": self.tex_w, "uv_height": self.tex_h, "particle": False, "use_as_default": False,
                "layers_enabled": False, "sync_to_project": "", "file_format": "png", "render_mode": "default",
                "render_sides": "auto", "wrap_mode": "limited", "pbr_channel": "color", "fps": 7, "frame_time": 1,
                "frame_order_type": "loop", "frame_order": "", "frame_interpolate": False, "visible": True,
                "internal": True, "saved": False, "uuid": _uuid4(), "source": data,
            })
        return {
            "meta": {"format_version": "5.0", "model_format": "free", "box_uv": False},
            "name": self.name, "model_identifier": "", "visible_box": [1, 1, 0],
            "variable_placeholders": "", "variable_placeholder_buttons": [], "timeline_setups": [],
            "unhandled_root_fields": {}, "resolution": {"width": self.tex_w, "height": self.tex_h},
            "elements": elements, "groups": group_json, "outliner": [outline(r) for r in self.roots],
            "textures": textures,
            "objcubed": {"version": 1, "settings": {},
                         "bodyPartTags": {g.uuid: BODY_PARTS[g.name] for g in groups if g.name in BODY_PARTS}},
        }

    def save_subset(self, path: str, group_names) -> None:
        """Saves a copy holding only these top-level groups (for per-piece export: smaller encoded textures)."""
        keep = [g for g in self.roots if isinstance(g, Group) and g.name in group_names]
        saved, self.roots = self.roots, keep
        try:
            self.save(path)
        finally:
            self.roots = saved

    def save(self, path: str) -> None:
        with open(path, "w", encoding="utf-8") as f:
            json.dump(self.to_json(), f, indent=1)

    # ------------------------------------------------------------------ stats
    def stats(self) -> dict:
        groups, cubes = self._walk()
        return {"groups": len(groups), "cubes": len(cubes),
                "rotated": sum(1 for c in cubes if any(abs(r) > 1e-6 for r in c.rotation))}
