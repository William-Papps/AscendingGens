"""Standard world review views (spectator, HUD hidden) and a contact sheet: docs/BUILDING_STANDARDS.md inspection.

    py dev/world_views.py <prefix> [spawn|mine]
"""
import sys
import time

sys.path.insert(0, __import__("os").path.dirname(__import__("os").path.abspath(__file__)))
import devenv  # noqa: E402
from PIL import Image  # noqa: E402

prefix = sys.argv[1]
SET = sys.argv[2] if len(sys.argv) > 2 else "spawn"
SETS = {"spawn": [
    ("arrival", "0.5 102.6 1.5 0 -3"),
    ("way", "0.5 102.6 13.5 0 -6"),
    ("gate", "-11.5 103 22.5 -40 -4"),
    ("hall_side", "-38.5 104 58.5 -70 -8"),
    ("falls_e", "36.5 104 70.5 -60 -14"),
    ("falls_w", "-36.5 104 72.5 60 -14"),
    ("north", "0.5 103 -12.5 180 -4"),
    ("farm_gate", "13.5 102.6 3.5 -100 -6"),
    ("sect", "36.5 103 -32.5 -136 -6"),
    ("bell", "-36.5 103 -32.5 136 -8"),
    ("over_s", "0.5 138 -40.5 0 26"),
], "mine": [
    ("pad", "600.5 101 50.5 180 -2"),
    ("rim_w", "540.5 104 0.5 -90 6"),
    ("rim_e", "660.5 104 0.5 90 6"),
    ("temple", "600.5 103 10.5 180 -8"),
    ("over", "600.5 150 75.5 180 30"),
    ("north", "600.5 104 -45.5 0 4"),
], "lake": [
    ("arrival", "0.5 101.6 -522.5 180 -2"),
    ("dock", "0.5 102 -548.5 180 -4"),
    ("bridge", "26.5 112 -572.5 110 28"),
    ("shore_e", "70.5 103 -585.5 110 -4"),
    ("shore_w", "-70.5 103 -615.5 -70 -4"),
    ("over", "0.5 150 -490.5 180 30"),
    ("far", "0.5 148 -684.5 0 26"),
], "farm": [
    ("arrival", "-599.5 101.6 6.5 180 -4"),
    ("pavilion", "-588.5 104 14.5 140 -6"),
    ("field", "-600.5 103 60.5 180 -4"),
    ("edge_e", "-530.5 104 0.5 90 -4"),
    ("granary", "-600.5 104 -95.5 180 -4"),
    ("over", "-600.5 170 110.5 180 38"),
    ("pagoda", "-505.5 104 20.5 120 -6"),
    ("terraces", "-640.5 104 100.5 -20 -10"),
    ("corner", "-680.5 112 90.5 40 -2"),
]}
VIEWS = SETS[SET]
devenv.rcon("gamemode spectator DevTester")
devenv.cmd_key(["f1"])
shots = []
for name, pos in VIEWS:
    devenv.rcon(f"execute in minecraft:overworld run tp DevTester {pos}")
    time.sleep(3.5)
    devenv.cmd_shot([f"{prefix}_{name}"])
    shots.append(devenv.ROOT / "run" / "shots" / f"{prefix}_{name}.png")
devenv.cmd_key(["f1"])
devenv.rcon("gamemode creative DevTester")
cw, ch = 960, 540
sheet = Image.new("RGB", (cw * 2, ch * ((len(shots) + 1) // 2)))
for k, p in enumerate(shots):
    sheet.paste(Image.open(p).convert("RGB").resize((cw, ch)), ((k % 2) * cw, (k // 2) * ch))
out = devenv.ROOT / "run" / "shots" / f"{prefix}_sheet.png"
sheet.save(out)
print(out)
