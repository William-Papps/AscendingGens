"""Exports every worn 3D armour set into the resource pack (the automated Blockbench -> pack step).

    py tools/objcubed/build_equipment.py            # then: py resourcepack/zip-pack.py

For each set below: runs the real obj^3 exporter in Blockbench (bbexport.mjs), then moves the result into our
namespace: resourcepack/pack/assets/ascending/equipment/<name>_<piece>.json and its layer textures under
assets/ascending/textures/entity/equipment/<layer>/. obj^3's held-item outputs (an override of the vanilla leather
chestplate item, its atlas entry) are not copied: armour needs only the equipment assets. Finally the 1.21.11 shader
port is installed as the pack overlay objcubed_75 (format 75 only; other versions keep vanilla shaders).
"""
import json
import pathlib
import shutil
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
PACK = ROOT / "resourcepack" / "pack"
STAGE = ROOT / "build" / "objcubed-export"
OVERLAY = "objcubed_75"

# One export per piece (from the per-piece sub-models the build scripts write to build/objcubed-pieces): each armour
# layer texture then carries only that piece's geometry instead of the whole set's. The helmet is not an obj^3 piece:
# it becomes a vanilla item model worn on the head (item_model.py), which renders far cheaper.
PIECES = ["chestplate", "leggings", "boots"]
SET_NAMES = ["divine_ascendant_1", "jade_talisman_1"]
SET_MODELS = {"divine_ascendant_1": "art/divine-ascendant/model/divine_ascendant_1.bbmodel",
              "jade_talisman_1": "art/jade-talisman/model/jade_talisman_1.bbmodel"}
# optional animated helmet texture strips (written by the set's build script), played with a .mcmeta
HELMET_ANIMATIONS = {"divine_ascendant_1": "art/divine-ascendant/model/divine_ascendant_1_helmet_anim.png",
                     "jade_talisman_1": "art/jade-talisman/model/jade_talisman_1_helmet_anim.png"}
SETS = [{"bbmodel": f"build/objcubed-pieces/{n}_{p}.bbmodel", "name": n, "pieces": [p]} for n in SET_NAMES for p in PIECES]


def export():
    if STAGE.exists():
        shutil.rmtree(STAGE)
    job = {"packDir": str(STAGE), "models": SETS}
    STAGE.mkdir(parents=True)
    (STAGE / "job.json").write_text(json.dumps(job), encoding="utf-8")
    subprocess.run(["node", str(ROOT / "tools" / "objcubed" / "bbexport.mjs"), str(STAGE / "job.json")], check=True)


def install():
    eq_src = STAGE / "assets" / "minecraft" / "equipment"
    tex_src = STAGE / "assets" / "minecraft" / "textures" / "entity" / "equipment"
    eq_dst = PACK / "assets" / "ascending" / "equipment"
    tex_dst = PACK / "assets" / "ascending" / "textures" / "entity" / "equipment"
    eq_dst.mkdir(parents=True, exist_ok=True)
    count = 0
    for s in SETS:
        for piece in s["pieces"]:
            asset = f'{s["name"]}_{piece}'
            data = json.loads((eq_src / f"{asset}.json").read_text(encoding="utf-8"))
            for layer, entries in data["layers"].items():
                (tex_dst / layer).mkdir(parents=True, exist_ok=True)
                for e in entries:
                    tex = e["texture"].split(":", 1)[1]
                    shutil.copyfile(tex_src / layer / f"{tex}.png", tex_dst / layer / f"{tex}.png")
                    e["texture"] = f"ascending:{tex}"
                    count += 1
            (eq_dst / f"{asset}.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print(f"installed {len(SET_NAMES)} set(s), {count} armour layers")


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
    print(f"shader port installed as overlay {OVERLAY}")


def install_helmets():
    sys.path.insert(0, str(ROOT / "tools" / "objcubed"))
    from item_model import export_item_model
    for name in SET_NAMES:
        stale = PACK / "assets" / "ascending" / "equipment" / f"{name}_helmet.json"
        if stale.exists():
            stale.unlink()
        anim = HELMET_ANIMATIONS.get(name)
        info = export_item_model(ROOT / SET_MODELS[name], "head", PACK, "ascending", f"{name}/helmet",
                                 animation=str(ROOT / anim) if anim else None)
        print(f"{name} helmet item model: {info['elements']} elements, {info['faces']} faces")
        # inventory icons for the obj3 pieces: the same geometry as small 3D item models (GUI only)
        for piece, groups, centre in (("chestplate", ["body", "right_arm", "left_arm"], (0, 18, 0)),
                                      ("leggings", ["waist", "right_leg", "left_leg"], (0, 10, 0)),
                                      ("boots", ["right_foot", "left_foot"], (0, 3, 0))):
            export_item_model(ROOT / SET_MODELS[name], groups, PACK, "ascending", f"{name}/{piece}", centre=centre)


if __name__ == "__main__":
    if "--no-export" not in sys.argv:
        export()
    install()
    install_helmets()
    install_shaders()
