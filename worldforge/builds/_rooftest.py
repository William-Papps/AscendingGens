"""Roof study: three roof kinds side by side on plain bodies (lab world 'bench')."""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from wf.canvas import Canvas
from wf import anvil, connect, render
from wf.roof import Roof, RoofStyle

ROOT = Path(__file__).resolve().parents[2]
c = Canvas(-80, 96, -48, 160, 64, 96)
c.fill(-80, 99, -48, 79, 99, 47, "stone_bricks")
c.fill(-80, 100, -48, 79, 100, 47, "grass_block")

def body(f, a, b, h):
    for x in range(-a, a + 1):
        for z in range(-b, b + 1):
            edge = abs(x) == a or abs(z) == b
            if edge:
                for y in range(h):
                    col = (abs(x) == a and (z + b) % 4 == 0) or (abs(z) == b and (x + a) % 4 == 0)
                    f.set(x, y, z, "stripped_mangrove_log" if col else "calcite")

PROFILE = [0, 0, 1, 2, 3, 4, 6, 8, 10, 12, 14, 17, 20, 23]
# 1: xieshan hall
f = c.frame(-45, 101, 0)
body(f, 14, 7, 7)
Roof(a=19, b=12, profile=PROFILE, kind="xieshan", lift=6, lift_run=11, flare=3, gable_inset=7).build(f, 7)
# 2: hip
f = c.frame(5, 101, 0)
body(f, 12, 6, 7)
Roof(a=17, b=11, profile=PROFILE, kind="hip", lift=6, lift_run=11, flare=3).build(f, 7)
# 3: tent (square pagoda roof)
f = c.frame(50, 101, 0)
body(f, 5, 5, 7)
Roof(a=10, b=10, profile=[0, 0, 1, 2, 3, 4, 6, 8, 10, 13, 16], kind="hip", lift=6, lift_run=9, flare=3).build(f, 7)
connect.fix(c)
out = ROOT / "run" / "previews"
p = [render.iso(c, out / "roof_iso.png"), render.elevation(c, "south", out / "roof_south.png"),
     render.elevation(c, "east", out / "roof_east.png"), render.section(c, out / "roof_sec.png", x=-45)]
print(render.sheet(p, out / "roof_sheet.jpg"))
if "--world" in sys.argv:
    anvil.write_region_dir([c], ROOT / "run" / "worldlab" / "bench" / "region")
