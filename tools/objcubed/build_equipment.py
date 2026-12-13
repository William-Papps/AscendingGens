"""Exports worn 3D armour sets into the resource pack (the automated Blockbench -> pack step).

    py tools/objcubed/build_equipment.py [--no-export] [--config] [set-or-prefix ...]
    py resourcepack/zip-pack.py

Sets are discovered from the `<name>.set.json` manifests the build scripts write next to their .bbmodel files
(setkit.SetBuilder.finish). With names or prefixes (e.g. `wanderer_`), only those sets are exported and installed;
other installed sets stay untouched.

Per set: the real obj^3 exporter runs in Blockbench (bbexport.mjs) for the chestplate, leggings and boots, each from
its per-piece sub-model (build/objcubed-pieces), and the result moves into our namespace
(assets/ascending/equipment/<name>_<piece>.json and its layer textures). The helmet becomes a vanilla item model worn
on the head (item_model.py; animated when the manifest names a frame strip) and the other pieces get 3D inventory
icons from the same geometry. The 1.21.11 shader port is installed as the pack overlay objcubed_75.

--config: point those sets' armor.yml entries (matched by the manifest's display name) at the 3D model
(`model: "ascending:<name>", renderer: obj3`). Nothing else in an entry changes: material, colour and every value stay.
"""
import json
import pathlib
import re
import shutil
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
PACK = ROOT / "resourcepack" / "pack"
STAGE = ROOT / "build" / "objcubed-export"
PIECES_DIR = ROOT / "build" / "objcubed-pieces"
OVERLAY = "objcubed_75"
ARMOR_YML = ROOT / "src" / "main" / "resources" / "armor.yml"
PIECES = ["chestplate", "leggings", "boots"]
ICONS = (("chestplate", ["body", "right_arm", "left_arm"], (0, 18, 0)),
         ("leggings", ["waist", "right_leg", "left_leg"], (0, 10, 0)),
         ("boots", ["right_foot", "left_foot"], (0, 3, 0)))


def manifests(selectors):
    out = []
    for f in sorted((ROOT / "art").rglob("*.set.json")):
        m = json.loads(f.read_text(encoding="utf-8"))
        if not selectors or any(m["name"] == s or m["name"].startswith(s) for s in selectors):
            out.append(m)
    return out


def export(sets):
    if STAGE.exists():
        shutil.rmtree(STAGE)
    STAGE.mkdir(parents=True)
    models = [{"bbmodel": str(PIECES_DIR / f"{s['name']}_{p}.bbmodel"), "name": s["name"], "pieces": [p]}
              for s in sets for p in PIECES]
    (STAGE / "job.json").write_text(json.dumps({"packDir": str(STAGE), "models": models}), encoding="utf-8")
    subprocess.run(["node", str(ROOT / "tools" / "objcubed" / "bbexport.mjs"), str(STAGE / "job.json")], check=True,
                   stdout=subprocess.DEVNULL)


def install(sets):
    eq_src = STAGE / "assets" / "minecraft" / "equipment"
    tex_src = STAGE / "assets" / "minecraft" / "textures" / "entity" / "equipment"
    eq_dst = PACK / "assets" / "ascending" / "equipment"
    tex_dst = PACK / "assets" / "ascending" / "textures" / "entity" / "equipment"
    eq_dst.mkdir(parents=True, exist_ok=True)
    report = {}
    for s in sets:
        layers = 0
        for piece in PIECES:
            asset = f'{s["name"]}_{piece}'
            for old in tex_dst.glob(f"*/{asset}_*.png"):      # stale layers from an earlier, larger export
                old.unlink()
            data = json.loads((eq_src / f"{asset}.json").read_text(encoding="utf-8"))
            for layer, entries in data["layers"].items():
                (tex_dst / layer).mkdir(parents=True, exist_ok=True)
                for e in entries:
                    tex = e["texture"].split(":", 1)[1]
                    shutil.copyfile(tex_src / layer / f"{tex}.png", tex_dst / layer / f"{tex}.png")
                    e["texture"] = f"ascending:{tex}"
                    layers += 1
            (eq_dst / f"{asset}.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
        report[s["name"]] = layers
    return report


def install_items(sets):
    sys.path.insert(0, str(ROOT / "tools" / "objcubed"))
    from item_model import export_item_model
    for s in sets:
        name, bb = s["name"], ROOT / s["bbmodel"]
        stale = PACK / "assets" / "ascending" / "equipment" / f"{name}_helmet.json"
        if stale.exists():
            stale.unlink()
        anim = s.get("anim")
        export_item_model(bb, "head", PACK, "ascending", f"{name}/helmet", animation=str(ROOT / anim) if anim else None)
        for piece, groups, centre in ICONS:
            export_item_model(bb, groups, PACK, "ascending", f"{name}/{piece}", centre=centre)


def install_shaders():
    src = ROOT / "tools" / "objcubed" / "port-1.21.11" / "assets"
    dst = PACK / OVERLAY / "assets"
    if dst.parent.exists():
        shutil.rmtree(dst.parent)
    shutil.copytree(src, dst)
    meta_path = PACK / "pack.mcmeta"
    meta = json.loads(meta_path.read_text(encoding="utf-8"))
    entries = meta.setdefault("overlays", {}).setdefault("entries", [])
    if not any(e.get("directory") == OVERLAY for e in entries):
        entries.append({"formats": [75, 75], "min_format": 75, "max_format": 75, "directory": OVERLAY})
        meta_path.write_text(json.dumps(meta, separators=(",", ":")), encoding="utf-8")


def configure(sets):
    """Points armor.yml entries at the 3D models; bumps the file version once. Changes only model and renderer."""
    text = ARMOR_YML.read_text(encoding="utf-8")
    changed = 0
    for s in sets:
        display = s.get("display")
        if not display:
            continue
        pat = re.compile(r'^(  - \{name: "' + re.escape(display) + r'",.*?)model: [^,}]+(, renderer: obj3)?(.*)$', re.M)
        new, n = pat.subn(lambda m: f'{m.group(1)}model: "ascending:{s["name"]}", renderer: obj3{m.group(3)}', text)
        if n == 1 and new != text:
            text, changed = new, changed + 1
        elif n != 1:
            print(f"  armor.yml: no single entry named {display!r}")
    if changed:
        m = re.search(r"^version: (\d+)", text, re.M)
        text = text[:m.start()] + f"version: {int(m.group(1)) + 1}" + text[m.end():]
        ARMOR_YML.write_text(text, encoding="utf-8")
    print(f"armor.yml: {changed} set(s) pointed at their 3D models")


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    sets = manifests(args)
    if not sets:
        sys.exit("no matching sets (build scripts write <name>.set.json manifests)")
    if "--no-export" not in sys.argv:
        export(sets)
        report = install(sets)
        print("obj3 layers:", ", ".join(f"{k} {v}" for k, v in report.items()))
    install_items(sets)
    install_shaders()
    if "--config" in sys.argv:
        configure(sets)
    print(f"installed {len(sets)} set(s)")
