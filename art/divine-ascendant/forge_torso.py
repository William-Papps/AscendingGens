"""Author an articulated-display torso shell as Blockbench Java item geometry."""
from pathlib import Path
import json

pack = Path(__file__).resolve().parents[2] / "resourcepack/pack/assets/ascending"
key = "divine_ascendant/torso_shell"
materials = {
    # Deliberate rectangles in the existing faces of the 256 x 128 item atlas.
    "opal": [5.5, 11.5, 6.5, 13.5],
    "electrum": [8, 0, 12, 16],
    "star": [12, 0, 16, 16],
    "deep": [5, 15.25, 5.75, 15.75],
    "eclipse": [8, 10, 10, 14],
    "chest": [5, 10, 7, 14.5],
}
elements = []


def plate(name, low, high, material, *, axis=None, angle=0, hinge=None, front=None):
    texture = "#crown" if material in {"electrum", "star"} else "#metal"
    faces = {face: {"texture": texture, "uv": materials[material]}
             for face in ("north", "south", "west", "east", "up", "down")}
    faces["down"] = {"texture": "#metal", "uv": materials["deep"]}
    if front:
        faces["north"] = {"texture": "#metal", "uv": materials[front]}
    element = {"name": name, "from": low, "to": high, "faces": faces}
    if axis:
        element["rotation"] = {"axis": axis, "angle": angle, "origin": hinge}
    elements.append(element)


# Coordinates are in Minecraft item units. One unit is 1/16 block.
# The shell stays attached to the torso. Its outer plates leave room for the arms.
plate("raised breastplate", [4.1, 6.5, 4.65], [11.9, 12.2, 5.65], "opal", front="chest")
for side, sign in (("left", -1), ("right", 1)):
    shoulder_x = 2.6 if sign < 0 else 13.4
    hinge = [shoulder_x, 11.9, 7.8]
    plate(side + " pauldron base",
          [shoulder_x - 2.4, 11, 5.25], [shoulder_x + 2.4, 12.6, 10.35],
          "deep", axis="z", angle=-sign * 22.5, hinge=hinge)
    plate(side + " raised shoulder blade",
          [shoulder_x - 2.05, 11.75, 5.1], [shoulder_x + 2.05, 13.25, 10.5],
          "opal", axis="z", angle=-sign * 22.5, hinge=hinge)
    plate(side + " rim",
          [shoulder_x - 2.05, 12.85, 5], [shoulder_x + 2.05, 13.35, 5.65],
          "electrum", axis="z", angle=-sign * 22.5, hinge=hinge)
    hip_x = 4.1 if sign < 0 else 11.9
    plate(side + " waist tasset",
          [hip_x - 1.85, 2.3, 4.5], [hip_x + 1.85, 6.6, 5.35],
          "opal", axis="z", angle=sign * 22.5, hinge=[hip_x, 6.6, 5])
    plate(side + " waist trim",
          [hip_x - 1.85, 2.15, 4.45], [hip_x + 1.85, 2.8, 5.4],
          "electrum", axis="z", angle=sign * 22.5, hinge=[hip_x, 6.6, 5])
plate("spine mount", [5.9, 7.5, 10.5], [10.1, 12.05, 11.9], "eclipse")
plate("back diamond", [6.45, 8.25, 11.8], [9.55, 11.35, 12.6], "electrum",
      axis="z", angle=45, hinge=[8, 9.8, 12])
plate("raised compass", [6.7, 8.75, 4.2], [9.3, 11.35, 4.85], "star",
      axis="z", angle=45, hinge=[8, 10.05, 4.85])

model = {"credit": "AscendingGens Divine Ascendant prototype",
         "textures": {"metal": "ascending:item/divine_ascendant/outer",
                      "crown": "ascending:item/divine_ascendant/crown", "particle": "#metal"},
         "elements": elements}
for relative, value in [
    (f"models/item/{key}.json", model),
    (f"items/{key}.json", {"model": {"type": "minecraft:model", "model": f"ascending:item/{key}"}}),
]:
    path = pack / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8")
print(f"{key}: {len(elements)} distinct modeled parts")
