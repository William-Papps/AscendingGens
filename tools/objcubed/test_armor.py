"""Pipeline proof: a simple armour set with one colour per body part and a red marker on the right side."""
import os, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from bbmodel import BBModel

COL = {"head": (235, 235, 235, 255), "body": (60, 110, 230, 255), "right_arm": (60, 200, 90, 255),
       "left_arm": (30, 120, 50, 255), "waist": (170, 80, 220, 255), "right_leg": (240, 210, 60, 255),
       "left_leg": (160, 130, 20, 255), "right_foot": (250, 140, 40, 255), "left_foot": (150, 80, 20, 255),
       "marker": (230, 30, 30, 255)}
img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
slot = {}
for i, (k, c) in enumerate(COL.items()):
    x, y = (i % 4) * 16, (i // 4) * 16
    for px in range(x, x + 16):
        for py in range(y, y + 16):
            edge = px in (x, x + 15) or py in (y, y + 15)
            img.putpixel((px, py), tuple(max(0, v - 60) for v in c[:3]) + (255,) if edge else c)
    slot[k] = (x, y)

m = BBModel("test_armor", 64, 64)
tex = m.texture("test_armor", img)

def uv(part):
    x, y = slot[part]
    return {f: (x + 1, y + 1, x + 15, y + 15) for f in ("north", "east", "south", "west", "up", "down")}

# conventions (README): the wearer's right is +x; waist pivot at the neck (it rides the torso bone)
head = m.group("head", (0, 24, 0))
m.cube(head, (-4.5, 28, -4.5), (4.5, 30, 4.5), uv("head"))
m.cube(head, (4.5, 29, -0.5), (6.5, 33, 0.5), uv("marker"), rotation=(0, 0, -22.5))            # right-side spike
body = m.group("body", (0, 24, 0))
m.cube(body, (-4.5, 15, -2.75), (4.5, 24.5, 2.75), uv("body"))
m.cube(body, (-1.5, 18.5, -4), (1.5, 21.5, -2.5), uv("marker"), rotation=(0, 0, 45))            # chest gem (front = -z)
ra = m.group("right_arm", (5, 22, 0))
m.cube(ra, (3.5, 20, -2.5), (9, 25, 2.5), uv("right_arm"), rotation=(0, 0, -22.5), origin=(5, 22, 0))
m.cube(ra, (4, 13, -2.5), (9, 17, 2.5), uv("marker"))                                             # right forearm band
la = m.group("left_arm", (-5, 22, 0))
m.cube(la, (-9, 20, -2.5), (-3.5, 25, 2.5), uv("left_arm"), rotation=(0, 0, 22.5), origin=(-5, 22, 0))
waist = m.group("waist", (0, 24, 0))
m.cube(waist, (-4.75, 11, -2.75), (4.75, 14, 2.75), uv("waist"))
m.cube(waist, (-3, 6, -3.25), (3, 11, -2.75), uv("waist"), rotation=(-15, 0, 0), origin=(0, 11, -3))  # front tasset
rl = m.group("right_leg", (1.9, 12, 0))
m.cube(rl, (-0.25, 4, -2.25), (4.25, 11, 2.25), uv("right_leg"))
m.cube(rl, (1, 6.5, -3.5), (3, 8.5, -2.25), uv("marker"))                                         # right knee
ll = m.group("left_leg", (-1.9, 12, 0))
m.cube(ll, (-4.25, 4, -2.25), (0.25, 11, 2.25), uv("left_leg"))
rf = m.group("right_foot", (1.9, 12, 0))
m.cube(rf, (-0.5, 0, -3.5), (4.5, 4, 2.5), uv("right_foot"))
lf = m.group("left_foot", (-1.9, 12, 0))
m.cube(lf, (-4.5, 0, -3.5), (0.5, 4, 2.5), uv("left_foot"))
out = sys.argv[1] if len(sys.argv) > 1 else "build/objcubed-test/test_armor.bbmodel"
m.save(out)
print(out, m.stats())
