"""The Heavenly Constellations screen's background (a signature interface, docs/UI_DESIGN_STANDARDS.md).

    py art/ui/constellation_gui.py

Purpose-built around layouts.yml "constellations": seven constellations, one per column, five stars each from the
bottom up. Each column is drawn as a constellation: gold lines join its stars, and the star sockets are octagons (a
star, not an inventory square). A soft violet nebula band lies behind them; the action row and the player's
inventory below are plain. Shares the font writer of rune_gui.py (one font, every signature background).
"""
import json
import math
import re

from PIL import Image, ImageDraw

import rune_gui as R

W, H, TOP = R.W, R.H, R.TOP
NEBULA = (96, 64, 150)
LINE, LINE_GLOW = (232, 196, 100), (120, 92, 60)
STAR_FILL, STAR_EDGE = (20, 16, 40), (150, 130, 220)


def layout():
    text = R.LAYOUTS.read_text(encoding="utf-8")
    block = text.split("\nconstellations:")[1].split("\n\n")[0]
    paths = {}
    other = {}
    for line in block.splitlines():
        m = re.match(r"\s+([a-z-]+):\s*(\[[^\]]*\]|\d+)", line)
        if not m or m.group(1) == "rows":
            continue
        v = m.group(2)
        if v.startswith("["):
            paths[m.group(1)] = json.loads(v)
        else:
            other[m.group(1)] = int(v)
    return paths, other


def center(slot):
    x, y = R.slot_xy(slot)
    return x + 9, y + 9


def draw():
    im = R.vanilla_chest()
    px = im.load()
    d = ImageDraw.Draw(im)
    for y in range(3, TOP):
        t = (y - 3) / (TOP - 3)
        base = tuple(round(a + (b - a) * t) for a, b in zip(R.NIGHT_TOP, R.NIGHT_BOTTOM))
        for x in range(3, W - 3):
            # a soft nebula band running diagonally (a smooth falloff, not noise)
            dist = abs((x - 20) * 0.55 - (y - 20)) / 26.0
            k = max(0.0, 1 - dist) ** 2 * 0.55
            px[x, y] = tuple(round(c + (n - c) * k) for c, n in zip(base, NEBULA)) + (255,)
    for y in range(6, TOP - 2):
        for x in range(5, W - 5):
            if (x * 7 + y * 13) % 97 == 0:
                px[x, y] = R.STAR + (255,)
            elif (x * 5 + y * 11) % 151 == 0:
                px[x, y] = (120, 110, 190, 255)
    for x in range(8, W - 8):
        px[x, 15] = R.GOLD_DARK + (255,)
    paths, other = layout()
    # constellation lines between consecutive stars (drawn first, the sockets go on top)
    for stars in paths.values():
        for a, b in zip(stars, stars[1:]):
            (x0, y0), (x1, y1) = center(a), center(b)
            d.line((x0 - 1, y0, x1 - 1, y1), fill=LINE_GLOW + (255,), width=1)
            d.line((x0 + 1, y0, x1 + 1, y1), fill=LINE_GLOW + (255,), width=1)
            d.line((x0, y0, x1, y1), fill=LINE + (255,), width=1)
    # octagonal star sockets
    for stars in paths.values():
        for k, s in enumerate(stars):
            x, y = R.slot_xy(s)
            # 16 px inside the 18 px slot, so the gold lines show in the 2 px gaps between stars
            poly = [(x + 5, y + 1), (x + 12, y + 1), (x + 16, y + 5), (x + 16, y + 12), (x + 12, y + 16), (x + 5, y + 16),
                    (x + 1, y + 12), (x + 1, y + 5)]
            d.polygon(poly, fill=STAR_FILL + (255,), outline=(R.GOLD if k == len(stars) - 1 else STAR_EDGE) + (255,))
    # the action row: plain sockets
    for name, s in other.items():
        x, y = R.slot_xy(s)
        d.rectangle((x, y, x + 17, y + 17), fill=R.SOCKET + (255,), outline=R.SOCKET_EDGE + (255,))
    return im


if __name__ == "__main__":
    img = draw()
    R.write(img, "constellations")
    img.resize((W * 3, H * 3), Image.NEAREST).save(R.ROOT / "build" / "constellation_gui_preview.png")
    print("constellation gui written")
