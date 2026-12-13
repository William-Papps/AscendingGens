"""The rune rolling screen's background (a signature interface, docs/UI_DESIGN_STANDARDS.md).

    py art/ui/rune_gui.py

Purpose-built around layouts.yml "runes": the six rune families sit on a jade formation ring around the empty centre
slot, the overview sits at the top, upgrades on row 4 and the actions on row 5. Sockets are drawn only where an item
is. The top half is a dark celestial panel inside a vanilla-style bevel frame (it still feels like Minecraft); the
player's inventory below is the game's own chest texture, unchanged. Writes the bitmap and the ascending:ui font
(space glyphs for title offsets plus the background glyphs) and registers gui.runes.background in assets.yml.
"""
import json
import math
import os
import pathlib
import re
import zipfile

from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parents[2]
PACK = ROOT / "resourcepack" / "pack" / "assets" / "ascending"
JAR = pathlib.Path(os.environ.get("APPDATA", "")) / ".minecraft" / "versions" / "1.21.11" / "1.21.11.jar"
ASSETS_YML = ROOT / "src" / "main" / "resources" / "assets.yml"
LAYOUTS = ROOT / "src" / "main" / "resources" / "layouts.yml"

W, H = 176, 222
TOP = 125                      # the chest part ends here; the player inventory below stays vanilla

# palette (brand: jade, gold, ivory, celestial purple)
NIGHT_TOP, NIGHT_BOTTOM = (27, 24, 58), (40, 32, 78)
STAR = (200, 190, 255)
JADE, JADE_DIM, JADE_LIGHT = (63, 181, 138), (34, 110, 92), (142, 230, 180)
GOLD, GOLD_DARK = (230, 190, 90), (150, 100, 40)
SOCKET, SOCKET_EDGE = (16, 13, 34), (70, 60, 120)


def vanilla_chest():
    with zipfile.ZipFile(JAR) as z:
        im = Image.open(z.open("assets/minecraft/textures/gui/container/generic_54.png")).convert("RGBA")
    return im.crop((0, 0, W, H))


def slot_xy(slot):
    r, c = divmod(slot, 9)
    return 7 + 18 * c, 17 + 18 * r          # top-left of the 18x18 slot frame


def layout():
    text = LAYOUTS.read_text(encoding="utf-8")
    block = text.split("\nruns:" if False else "\nrunes:")[1].split("\n\n")[0]
    slots = {}
    for line in block.splitlines():
        m = re.match(r"\s+([a-z-]+):\s*(\[[^\]]*\]|\d+)", line)
        if m and m.group(1) != "rows":
            v = m.group(2)
            slots[m.group(1)] = json.loads(v) if v.startswith("[") else [int(v)]
    return slots


def draw():
    im = vanilla_chest()
    px = im.load()
    d = ImageDraw.Draw(im)
    # the dark celestial panel inside the vanilla bevel (keep the outer 3 px frame of the vanilla window)
    for y in range(3, TOP):
        t = (y - 3) / (TOP - 3)
        c = tuple(round(a + (b - a) * t) for a, b in zip(NIGHT_TOP, NIGHT_BOTTOM)) + (255,)
        for x in range(3, W - 3):
            px[x, y] = c
    # sparse stars on a fixed lattice (rule-placed, never random noise)
    for y in range(6, TOP - 2):
        for x in range(5, W - 5):
            if (x * 7 + y * 13) % 97 == 0:
                px[x, y] = STAR + (255,)
            elif (x * 5 + y * 11) % 151 == 0:
                px[x, y] = (120, 110, 190, 255)
    # the formation: two jade rings around the centre slot, gold ticks every 30 degrees, an inner glow
    cx, cy = slot_xy(22)
    cx, cy = cx + 9, cy + 9
    # the families' orbit: two flattened jade ellipses around the family row, gold ticks on the outer one
    for rx, ry, col in ((79, 20, JADE_DIM), (76, 18, JADE), (16, 14, JADE_DIM)):
        for k in range(1440):
            a = 2 * math.pi * k / 1440
            x, y = round(cx + rx * math.cos(a)), round(cy + ry * math.sin(a))
            if 3 <= x < W - 3 and 16 < y < TOP - 1:
                px[x, y] = col + (255,)
    for k in range(16):
        a = 2 * math.pi * k / 16
        for dr in range(-2, 3):
            x, y = round(cx + (77 + dr) * math.cos(a)), round(cy + (19 + dr * 0.25) * math.sin(a))
            if 3 <= x < W - 3 and 16 < y < TOP - 1:
                px[x, y] = (GOLD if k % 4 == 0 else GOLD_DARK) + (255,)
    for rr in range(1, 13):           # the centre glow: light jade fading out
        f = 1 - rr / 13
        col = tuple(round(n + (j - n) * f) for n, j in zip(NIGHT_TOP, JADE_LIGHT))
        for k in range(360):
            a = 2 * math.pi * k / 360
            x, y = round(cx + rr * math.cos(a)), round(cy + rr * math.sin(a))
            px[x, y] = col + (255,)
    px[cx, cy] = (255, 255, 255, 255)
    # a gold rule under the title
    for x in range(8, W - 8):
        px[x, 15] = GOLD_DARK + (255,)
    # sockets only where an item sits; the roll button gets a gold frame
    lay = layout()
    for name, slots in lay.items():
        for s in slots:
            x, y = slot_xy(s)
            gold = name in ("roll", "roll-all")
            d.rectangle((x, y, x + 17, y + 17), fill=SOCKET + (255,))
            d.rectangle((x, y, x + 17, y + 17), outline=(GOLD if gold else SOCKET_EDGE) + (255,))
            d.line((x, y + 17, x + 17, y + 17), fill=((GOLD_DARK if gold else (40, 34, 70)) + (255,)))
            if name == "families":
                d.rectangle((x - 1, y - 1, x + 18, y + 18), outline=JADE + (255,))
    return im


# every signature background: (file, code point, assets.yml id). One font holds them all.
GLYPHS = [("runes", "E100", "gui.runes.background"), ("constellations", "E101", "gui.constellations.background")]


def write(im, name="runes"):
    out = PACK / "textures" / "font" / "gui"
    out.mkdir(parents=True, exist_ok=True)
    im.save(out / f"{name}.png")
    write_font()


def write_font():
    out = PACK / "textures" / "font" / "gui"
    font = PACK / "font"
    font.mkdir(parents=True, exist_ok=True)
    adv = {}
    for k in range(8):
        adv[chr(0xF801 + k)] = -(1 << k)
        adv[chr(0xF811 + k)] = 1 << k
    providers = [{"type": "space", "advances": adv}]
    y = ASSETS_YML.read_text(encoding="utf-8")
    for name, cp, aid in GLYPHS:
        if not (out / f"{name}.png").exists():
            continue
        providers.append({"type": "bitmap", "file": f"ascending:font/gui/{name}.png", "ascent": 13, "height": H,
                          "chars": [chr(int(cp, 16))]})
        y = re.sub(r"(  " + re.escape(aid) + r": )\{[^}]*\}",
                   lambda m: m.group(1) + '{font: "ascending:ui", char: "' + cp + '", width: 176, top: 0}', y)
    (font / "ui.json").write_text(json.dumps({"providers": providers}, ensure_ascii=True, indent=1), encoding="utf-8")
    ASSETS_YML.write_text(y, encoding="utf-8")

if __name__ == "__main__":
    img = draw()
    write(img)
    img.resize((W * 3, H * 3), Image.NEAREST).save(ROOT / "build" / "rune_gui_preview.png")
    print("rune gui written")
