"""Plays one technique from the showroom and captures frames through it.

    py dev/fx_frames.py "play <technique> [radius] [stage]" <prefix> [x y z yaw pitch] [count] [interval]
"""
import sys
import time

sys.path.insert(0, __import__("os").path.dirname(__import__("os").path.abspath(__file__)))
import devenv  # noqa: E402

tech, prefix = sys.argv[1], sys.argv[2]
pos = sys.argv[3:8] if len(sys.argv) >= 8 else ["-45", "101", "-30", "-35", "-12"]
count = int(sys.argv[8]) if len(sys.argv) > 8 else 8
interval = float(sys.argv[9]) if len(sys.argv) > 9 else 0.6

devenv.rcon("gamemode creative DevTester")
devenv.rcon(f"execute in minecraft:overworld run tp DevTester {' '.join(pos)}")
time.sleep(3)
devenv.cmd_key(["f1"])
devenv.rcon(f"agdev sudo DevTester showroom technique {tech}")
t0 = time.time()
for k in range(count):
    devenv.cmd_shot([f"{prefix}_{k}"])
    wait = t0 + (k + 1) * interval - time.time()
    if wait > 0:
        time.sleep(wait)
devenv.cmd_key(["f1"])
devenv.rcon("gamemode survival DevTester")

from PIL import Image  # noqa: E402
ims = [Image.open(devenv.ROOT / "run" / "shots" / f"{prefix}_{k}.png").convert("RGB") for k in range(count)]
w, h = ims[0].size
cw, ch = 640, 360
cols = 4
sheet = Image.new("RGB", (cw * cols, ch * ((count + cols - 1) // cols)))
for k, im in enumerate(ims):
    sheet.paste(im.resize((cw, ch)), ((k % cols) * cw, (k // cols) * ch))
out = devenv.ROOT / "run" / "shots" / f"{prefix}_sheet.png"
sheet.save(out)
print(out)
