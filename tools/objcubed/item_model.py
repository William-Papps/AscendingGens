"""Exports one bone group of a .bbmodel as a vanilla item model (a helmet worn on the head, or any held model).

Why: obj^3 armour costs render time per armour layer (four faces per carrier box per layer), and the head has a
single carrier box, so a detailed helmet needs ~70 layers. Minecraft draws a head-slot item that has no equipment
asset as an ordinary item model on the head (like a carved pumpkin), which is batched and cheap. 1.21.11 block models
take free rotations on all three axes ("rotation": {"x", "y", "z", "origin"}, built with JOML rotationZYX, the same
order Blockbench uses), so the sculpted helmet survives unchanged. Measured on 20 wearers: obj^3 helmet +3.6 ms/frame.

    from item_model import export_item_model
    export_item_model(bbmodel_path, "head", pack_dir, "ascending", "divine_ascendant_1/helmet")

Coordinates: the group is modelled in player pixels around the head (pivot (0,24,0), head centre (0,28,0)). The item
model is centred on (8,8,8); the head layer draws items at 0.625 scale, so display.head scales by 1.6 to keep one
model unit = one player pixel.
"""
import base64
import io
import json
import pathlib

from PIL import Image

HEAD_CENTRE = (0.0, 28.0, 0.0)
HEAD_SCALE = 1.6           # 1 / 0.625


def _collect(node, by_uuid, out):
    for ch in node["children"]:
        if isinstance(ch, str):
            out.append(by_uuid[ch])
        else:
            _collect(ch, by_uuid, out)


def export_item_model(bbmodel: str, group, pack: pathlib.Path, ns: str, path: str, centre=HEAD_CENTRE,
                      animation: str | None = None, frametime: int = 2, display: dict | None = None,
                      items_json: dict | None = None) -> dict:
    """animation: optional vertical strip of square frames (same UV layout as the model texture) to animate the
    texture with a .mcmeta (glints, pulsing gems); the model keeps its geometry."""
    d = json.loads(pathlib.Path(bbmodel).read_text(encoding="utf-8"))
    by_uuid = {e["uuid"]: e for e in d["elements"]}
    names = {g["uuid"]: g["name"] for g in d["groups"]}
    groups = [group] if isinstance(group, str) else list(group)
    cubes = []
    for g in groups:   # several bones (e.g. body + arms for a chestplate icon) export together in their rest pose
        root = next(n for n in d["outliner"] if isinstance(n, dict) and names.get(n["uuid"]) == g)
        _collect(root, by_uuid, cubes)

    tex = d["textures"][0]
    img = Image.open(io.BytesIO(base64.b64decode(tex["source"].split(",", 1)[1]))).convert("RGBA")
    tw, th = d["resolution"]["width"], d["resolution"]["height"]
    su, sv = 16.0 / tw, 16.0 / th

    def m(p):
        return [round(8.0 + p[0] - centre[0], 4), round(8.0 + p[1] - centre[1], 4), round(8.0 + p[2] - centre[2], 4)]

    elements = []
    for c in cubes:
        faces = {}
        for f, v in c["faces"].items():
            if v.get("texture") is None:
                continue
            u1, v1, u2, v2 = v["uv"]
            faces[f] = {"uv": [round(u1 * su, 4), round(v1 * sv, 4), round(u2 * su, 4), round(v2 * sv, 4)], "texture": "#t"}
        if not faces:
            continue
        frm, to = m(c["from"]), m(c["to"])
        infl = c.get("inflate", 0)
        if infl:
            frm = [a - infl for a in frm]
            to = [a + infl for a in to]
        el = {"from": frm, "to": to, "faces": faces}
        rx, ry, rz = c.get("rotation", [0, 0, 0])
        if rx or ry or rz:
            el["rotation"] = {"x": rx, "y": ry, "z": rz, "origin": m(c["origin"])}
        if c.get("objcubed_light_emission"):
            el["light_emission"] = int(c["objcubed_light_emission"])
        elements.append(el)

    lo = [min(min(e["from"][i], e["to"][i]) for e in elements) for i in range(3)]
    hi = [max(max(e["from"][i], e["to"][i]) for e in elements) for i in range(3)]
    if min(lo) < -16 or max(hi) > 32:
        raise ValueError(f"{group}: model spans {lo}..{hi}; item models must stay within -16..32")
    size = max(hi[i] - lo[i] for i in range(3))
    gui = round(min(0.9, 15.0 / size), 3)

    tex_path = f"{ns}:item/{path}"
    model = {
        "textures": {"t": tex_path, "particle": tex_path},
        "gui_light": "front",
        "display": {
            "head": {"scale": [HEAD_SCALE] * 3},
            "gui": {"rotation": [20, 205, 0], "translation": [0, 0, 0], "scale": [gui] * 3},
            "ground": {"scale": [0.35] * 3},
            "fixed": {"rotation": [0, 180, 0], "scale": [gui] * 3},
        },
        "elements": elements,
    }
    if display is not None:
        model["display"] = display
    base = pack / "assets" / ns
    (base / "models" / "item" / path).parent.mkdir(parents=True, exist_ok=True)
    (base / "models" / "item" / f"{path}.json").write_text(json.dumps(model, separators=(",", ":")), encoding="utf-8")
    (base / "textures" / "item" / path).parent.mkdir(parents=True, exist_ok=True)
    tex_file = base / "textures" / "item" / f"{path}.png"
    meta_file = tex_file.with_suffix(".png.mcmeta")
    if animation:
        strip = Image.open(animation).convert("RGBA")
        if strip.width != img.width or strip.height % strip.width:
            raise ValueError(f"{animation}: expected a strip of {img.width}px square frames")
        strip.save(tex_file)
        meta_file.write_text(json.dumps({"animation": {"frametime": frametime, "interpolate": True}}), encoding="utf-8")
    else:
        img.save(tex_file)
        if meta_file.exists():
            meta_file.unlink()
    (base / "items" / path).parent.mkdir(parents=True, exist_ok=True)
    if items_json is not False:
        (base / "items" / f"{path}.json").write_text(
            json.dumps(items_json or {"model": {"type": "minecraft:model", "model": f"{ns}:item/{path}"}}),
            encoding="utf-8")
    return {"elements": len(elements), "faces": sum(len(e["faces"]) for e in elements), "span": [lo, hi]}
