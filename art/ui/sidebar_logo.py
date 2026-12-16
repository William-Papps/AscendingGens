"""The "ASCENDING GENS" logo on top of the scoreboard: hand-drawn pixel capitals, nothing around them.

    py art/ui/sidebar_logo.py                 write the 32 animation frames into the pack
    py art/ui/sidebar_logo.py sheet <file>    a preview at 4x, 2x and 1x on sky, grass and night

Each frame is one glyph of the font abyssal:board (resourcepack/icons/BoardGen.java lists them in board.json and
board-skin.yml; its LOGO_H must equal H here). The glyph must be W wide: the sidebar takes its width from it.
"""
import pathlib
import sys

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "resourcepack/pack/assets/abyssal/textures/font/board"
W, H, FRAMES = 154, 30, 32

# ------------------------------------------------------------------------------------------------ the letters
# 16 tall, 4 px stems, 3 px bars, corners cut instead of rounded
BIG = {
    "A": """
......#......
.....###.....
.....###.....
....#####....
....#####....
...#######...
...###.###...
..####.####..
..###...###..
.####...####.
.###########.
.###########.
####.....####
####.....####
####.....####
####.....####""",
    "S": """
..#########.
.##########.
####....###.
####.....#..
####........
#####.......
.########...
..########..
...########.
......#####.
.......####.
.#.....####.
###....####.
##########..
#########...
.######.....""",
    "C": """
...#######..
..#########.
.#####..###.
####......#.
####........
####........
####........
####........
####........
####........
####........
####........
####......#.
.#####..###.
..#########.
...#######..""",
    "E": """
###########
###########
###########
####.......
####.......
####.......
#########..
#########..
#########..
####.......
####.......
####.......
####.......
###########
###########
###########""",
    "N": """
####.....####
#####....####
#####....####
######...####
######...####
#######..####
#######..####
####.###.####
####.###.####
####..#######
####..#######
####...######
####...######
####....#####
####....#####
####.....####""",
    "D": """
#########...
##########..
###########.
####...#####
####....####
####....####
####....####
####....####
####....####
####....####
####....####
####....####
####...#####
###########.
##########..
#########...""",
    "I": """
####
####
####
####
####
####
####
####
####
####
####
####
####
####
####
####""",
    "G": """
...########.
..#########.
.#####..###.
####......#.
####........
####........
####........
####..######
####..######
####..######
####....####
####....####
####....####
.#####.#####
..##########
...######.##""",
}
SMALL = {
    "G": """
.######
#######
##.....
##.....
##..###
##..###
##...##
#######
.######""",
    "E": """
#######
#######
##.....
#####..
#####..
##.....
##.....
#######
#######""",
    "N": """
##...##
###..##
###..##
####.##
##.#.##
##.####
##..###
##..###
##...##""",
    "S": """
.######
#######
##.....
##.....
#######
.....##
.....##
#######
######.""",
}


def grid(text):
    rows = text.strip("\n").split("\n")
    assert len({len(r) for r in rows}) == 1, rows
    return rows


def word(font, text, gap, y):
    """The word's pixels as {(x, y)}, centred."""
    glyphs = [grid(font[c]) for c in text]
    width = sum(len(g[0]) for g in glyphs) + gap * (len(glyphs) - 1)
    x, out = (W - width) // 2, set()
    for g in glyphs:
        out |= {(x + cx, y + cy) for cy, row in enumerate(g) for cx, ch in enumerate(row) if ch == "#"}
        x += len(g[0]) + gap
    return out


# ------------------------------------------------------------------------------------------------ painting
INK = (12, 20, 24)
JADE = dict(hi=(232, 255, 243), top=(150, 240, 196), mid=(72, 211, 148), low=(38, 168, 112), edge=(22, 122, 84), side=(13, 74, 56))
GOLD = dict(hi=(255, 250, 224), top=(255, 229, 138), mid=(250, 196, 74), low=(224, 152, 44), edge=(174, 104, 28), side=(104, 58, 20))


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def paint(img, px, c, depth, shine=None):
    """Four flat bands from light to dark, one light edge on top, a dark side below (depth px) and an ink outline."""
    side = {(x, y + d) for x, y in px for d in range(1, depth + 1)} - px
    solid = px | side
    for x, y in solid:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                if (x + dx, y + dy) not in solid and 0 <= x + dx < W and 0 <= y + dy < H:
                    img.putpixel((x + dx, y + dy), INK + (255,))
    for p in side:
        img.putpixel(p, c["side"] + (255,))
    top, bottom = min(y for _, y in px), max(y for _, y in px)
    for x, y in px:
        t = (y - top) / (bottom - top)
        col = c["top"] if t < .34 else c["mid"] if t < .67 else c["low"]
        if (x, y - 1) not in px:
            col = c["hi"]
        elif (x, y + 1) not in px:
            col = c["edge"]
        if shine is not None and 0 <= x + (y - top) * .5 - shine < 6:
            k = x + (y - top) * .5 - shine
            col = mix(col, (255, 255, 255), .85 if 1 <= k < 5 else .45)
        img.putpixel((x, y), col + (255,))


def frame(f):
    """Jade ASCENDING over gold GENS. H is 30 because the smallest screen the game scales to (240 px high) has no more
    room above the scoreboard's 15 lines."""
    img = Image.new("RGBA", (W, H))
    a = word(BIG, "ASCENDING", 4, 1)
    b = word(SMALL, "GENS", 4, 19)
    # one shine crosses the big word, then the small one; after that the logo stands still
    paint(img, a, JADE, 1, -14 + f * 15 if f < 12 else None)
    left = min(x for x, _ in b)
    paint(img, b, GOLD, 1, left - 10 + (f - 11) * 9 if 11 <= f < 18 else None)
    # the game measures the glyph to its last column with any alpha: keep it at W
    img.putpixel((W - 1, H - 1), (0, 0, 0, 1))
    return img


def sheet(path):
    """The resting frame at 4x, 2x and 1x on sky, grass and night."""
    m, s = frame(20), Image.new("RGB", (W * 7 + 40, (H * 4 + 10) * 3), (60, 60, 60))
    for i, back in enumerate([(122, 168, 255), (104, 150, 74), (14, 16, 30)]):
        x = 10
        for z in (4, 2, 1):
            b = m.resize((W * z, H * z), 0)
            t = Image.new("RGB", b.size, back)
            t.paste(b, (0, 0), b)
            s.paste(t, (x, i * (H * 4 + 10) + 5))
            x += W * z + 10
    s.save(path)


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "sheet":
        sheet(sys.argv[2])
    else:
        for i in range(FRAMES):
            frame(i).save(OUT / f"logo_{i:02d}.png")
        print(f"{FRAMES} frames, {W}x{H}")
