"""Enchantment shop icons: flat 16x16 pixel art, one hand-drawn grid per enchant (art/ui/enchant_grids.txt).

    py art/ui/enchant_icons.py            # write textures, models and item definitions into resourcepack/pack
    py art/ui/enchant_icons.py sheet      # only render the review sheets (run/previews/enchant-icons-*.png)

Rules of the set (docs/UI_DESIGN_STANDARDS.md section 9):
  * 14x14 drawing area, the outline takes the outer pixel. Transparent background, light from the top left.
  * One clear shape per icon, 2-3 colour ramps of 4 steps each, shared by the whole set (RAMPS below).
  * The outline is added here: every empty pixel beside the shape gets the dark outline colour of its ramp.

Grid format: "= id ramp ramp ramp" and up to 14 rows of 14 characters. 1-4 = first ramp dark to light, 5-8 = second,
a-d = third, e-h = fourth, k = the outline colour inside the shape, . = empty. A row starting with "+" belongs to a
second layer drawn over the first without getting an outline of its own (speed lines, sparkles).

Each enchant gets four looks: ench_<id> (plain), _ready (green arrow: you can buy a level), _max (gold star) and
_locked (grey, with a padlock). Nothing here touches gameplay.
"""
import json
import pathlib
import sys

from PIL import Image, ImageDraw

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parents[1]
ABYSSAL = ROOT / "resourcepack" / "pack" / "assets" / "abyssal"
PREVIEWS = ROOT / "run" / "previews"

# outline, dark, mid, light, highlight (hues shift towards yellow in the light and towards purple in the dark)
RAMPS = {
    "jade":   ("0b3430", "157a5c", "26ad78", "5be3a0", "d0ffe4"),
    "leaf":   ("173314", "2f7326", "52a331", "8fd448", "dcf791"),
    "qi":     ("0f2450", "1c5cae", "2c97e6", "74d4fb", "e4fcff"),
    "ice":    ("24365a", "5a88bd", "93c4ea", "d0edfb", "ffffff"),
    "gold":   ("4c230c", "b5651a", "eba526", "ffda52", "fff8c2"),
    "fire":   ("4a0f12", "c02f12", "ef6c1b", "ffb232", "fff0a0"),
    "red":    ("3c0a1a", "8e1728", "cd2c32", "f4604f", "ffb8a4"),
    "pink":   ("4c1639", "ac3a74", "e268a4", "faa7ca", "ffe9f3"),
    "purple": ("231149", "50289c", "8049da", "b98af7", "eedcff"),
    "void":   ("07040f", "130a26", "24123f", "3b2163", "5b3691"),
    "steel":  ("1f2330", "58627c", "8d99b3", "c4cedd", "ffffff"),
    "wood":   ("2a170c", "5e391e", "8e5b2c", "bd8543", "e6bb7c"),
    "stone":  ("212129", "4a4a56", "72727f", "9f9faa", "cfcfd7"),
    "bone":   ("46372a", "a08a6b", "d4c6a3", "f3ebd3", "ffffff"),
    "orange": ("461a0a", "b4440f", "e6731d", "ffa245", "ffdba6"),
    "teal":   ("0a2f38", "12707a", "1fa7a8", "5fe0d2", "d2fff5"),
}
AMOUNTS = (1, 5, 10, 25, 50, 100, 250)      # EnchantUpgradeMenu.AMOUNTS
CHARS = {c: (i // 4, i % 4 + 1) for i, c in enumerate("12345678abcdefgh")}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def load_grids(path=HERE / "enchant_grids.txt"):
    out, cur, mirror = {}, None, False
    for n, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        line = line.rstrip()
        if not line or line.startswith("#"):
            continue
        if line.startswith("="):
            _, name, *ramps = line.split()
            mirror = ramps[-1] == "~"             # only the left half is drawn: a symmetric face
            ramps = ramps[:-1] if mirror else ramps
            cur = out[name] = {"ramps": ramps, "rows": [], "top": []}
            continue
        key = "top" if line.startswith("+") else "rows"
        row = line.lstrip("+")
        if len(row) > 14 or any(c != "." and c != "k" and c not in CHARS for c in row):
            raise SystemExit(f"{path.name}:{n}: bad row '{row}' ({len(row)} wide)")
        if mirror:
            row = row.ljust(7, ".") + row.ljust(7, ".")[::-1]
        cur[key].append(row.ljust(14, "."))
    for name, g in out.items():
        if len(g["rows"]) > 14 or len(g["top"]) > 14:
            raise SystemExit(f"{name}: more than 14 rows")
    return out


def draw(g, outline=True):
    """The grid with its outline, as a 16x16 RGBA image."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    ramp_at = {}
    for y, row in enumerate(g["rows"]):
        for x, c in enumerate(row):
            if c in ".k":
                continue
            r, step = CHARS[c]
            img.putpixel((x + 1, y + 1), rgb(RAMPS[g["ramps"][r]][step]))
            ramp_at[(x + 1, y + 1)] = g["ramps"][r]
    filled = dict(ramp_at)
    for y in range(16):
        for x in range(16):
            if (x, y) in filled or not outline:
                continue
            near = [filled[p] for p in ((x - 1, y), (x, y - 1), (x + 1, y), (x, y + 1)) if p in filled]
            if near:
                img.putpixel((x, y), rgb(RAMPS[max(sorted(set(near)), key=near.count)][0]))
    for y, row in enumerate(g["top"]):
        for x, c in enumerate(row):
            if c in ".k":
                continue
            r, step = CHARS[c]
            img.putpixel((x + 1, y + 1), rgb(RAMPS[g["ramps"][r]][step]))
    return img


def ring(img):
    """A near-black edge all around (corners too), so a badge stands out on an icon of its own colour."""
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    solid = {(x, y) for x in range(16) for y in range(16) if img.getpixel((x, y))[3]}
    for x in range(16):
        for y in range(16):
            if (x, y) not in solid and any((x + a, y + b) in solid for a in (-1, 0, 1) for b in (-1, 0, 1)):
                out.putpixel((x, y), (16, 14, 20, 255))
    out.alpha_composite(img)
    return out


DIGITS = {"3": "### ..# .## ..# ###", "4": "#.# #.# ### ..# ..#", "6": "### #.. ### #.# ###",
          "7": "### ..# ..# ..# ..#", "8": "### #.# ### #.# ###", "9": "### #.# ### ..# ###", "+": "... .#. ### .#. ...", "0": "### #.# #.# #.# ###", "1": ".#. ##. .#. .#. ###",
          "2": "### ..# ### #.. ###", "5": "### #.. ### ..# ###"}


def number(text):
    """White pixel digits in the bottom right corner, like an item count (which stops at 99)."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    x = 15 - (len(text) * 4 - 1)
    for i, ch in enumerate(text):
        for r, row in enumerate(DIGITS[ch].split()):
            for c, on in enumerate(row):
                if on == "#":
                    img.putpixel((x + i * 4 + c, 10 + r), (255, 255, 255, 255))
    return ring(img)


def locked(img):
    """The icon in muted grey: the shape stays recognisable, the colour says it isn't available yet."""
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            r, g, b, a = img.getpixel((x, y))
            if a:
                v = 0.3 * r + 0.59 * g + 0.11 * b
                out.putpixel((x, y), tuple(int(c + v * 0.5) for c in (34, 35, 42)) + (255,))
    return out


# ---------------------------------------------------------------------------------------------- pack files
DISPLAY = {"ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]}}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":")) + "\n", encoding="utf-8", newline="\n")


def flat(texture):
    return {"parent": "minecraft:item/generated", "textures": {"layer0": texture}}


def export(grids):
    tex = ABYSSAL / "textures" / "item"
    for name, g in grids.items():
        img = draw(g)
        if name.startswith("shop_badge_") and name != "shop_badge_tab":
            img = ring(draw(g, outline=False))
        img.save(tex / f"{name}.png", optimize=True)
        (tex / f"{name}.png.mcmeta").unlink(missing_ok=True)       # the old icons were animated
        write(ABYSSAL / "models" / "item" / f"{name}.json", flat(f"abyssal:item/{name}"))
        plain = {"type": "minecraft:model", "model": f"abyssal:item/{name}"}
        write(ABYSSAL / "items" / f"{name}.json", {"model": plain})
        if name.startswith("shop_tab_"):           # the selected tool has a green bar under it
            write(ABYSSAL / "items" / f"{name}_on.json", {"model": {"type": "minecraft:composite", "models": [
                plain, {"type": "minecraft:model", "model": "abyssal:item/shop_badge_tab"}]}})
        if not name.startswith("ench_"):
            continue
        locked(img).save(tex / f"{name}_locked.png", optimize=True)
        write(ABYSSAL / "models" / "item" / f"{name}_locked.json", flat(f"abyssal:item/{name}_locked"))
        for state in ("ready", "max", "locked"):
            base = plain if state != "locked" else {"type": "minecraft:model", "model": f"abyssal:item/{name}_locked"}
            badge = {"type": "minecraft:model", "model": f"abyssal:item/shop_badge_{state}"}
            write(ABYSSAL / "items" / f"{name}_{state}.json",
                  {"model": {"type": "minecraft:composite", "models": [base, badge]}})
    for state in ("ready", "max", "locked", "tab"):      # badges sit in front of the icon in the slot
        model = flat(f"abyssal:item/shop_badge_{state}")
        model["display"] = {"gui": {"rotation": [0, 0, 0], "translation": [0, 0, 8], "scale": [1, 1, 1]}}
        write(ABYSSAL / "models" / "item" / f"shop_badge_{state}.json", model)
    for n in AMOUNTS:                             # "+n levels" buttons: the arrow with its number
        number(f"+{n}").save(tex / f"shop_number_{n}.png", optimize=True)
        model = flat(f"abyssal:item/shop_number_{n}")
        model["display"] = {"gui": {"rotation": [0, 0, 0], "translation": [0, 0, 8], "scale": [1, 1, 1]}}
        write(ABYSSAL / "models" / "item" / f"shop_number_{n}.json", model)
        for base in ("shop_buy", "shop_buy_off"):
            write(ABYSSAL / "items" / f"{base}_{n}.json", {"model": {"type": "minecraft:composite", "models": [
                {"type": "minecraft:model", "model": f"abyssal:item/{base}"},
                {"type": "minecraft:model", "model": f"abyssal:item/shop_number_{n}"}]}})
    print(f"{len(grids)} icons written to {ABYSSAL.relative_to(ROOT)}")


# ---------------------------------------------------------------------------------------------- review sheets
def sheet(grids):
    """Every icon side by side on the vanilla slot colour: actual size (GUI scale 2), 3x, in grey, and the states."""
    PREVIEWS.mkdir(parents=True, exist_ok=True)
    names = [n for n in grids if n.startswith("ench_")]
    cols, rows = 13, (len(names) + 12) // 13

    def board(scale, fn):
        s = Image.new("RGBA", (cols * 18, rows * 18), rgb("c6c6c6"))
        d = ImageDraw.Draw(s)
        for i, n in enumerate(names):
            x, y = i % cols * 18, i // cols * 18
            d.rectangle((x, y, x + 17, y + 17), fill=rgb("8b8b8b"))
            d.line((x, y, x + 17, y), fill=rgb("373737"))
            d.line((x, y, x, y + 17), fill=rgb("373737"))
            d.line((x + 17, y, x + 17, y + 17), fill=rgb("ffffff"))
            d.line((x, y + 17, x + 17, y + 17), fill=rgb("ffffff"))
            im = fn(n, i)
            s.paste(im, (x + 1, y + 1), im)
        return s.resize((s.width * scale, s.height * scale), Image.NEAREST)

    def grey(n, _i):
        im = draw(grids[n])
        return Image.merge("RGBA", (*[im.convert("L")] * 3, im.getchannel("A")))

    def state(n, i):
        im = draw(grids[n])
        st = ("ready", "plain", "max", "locked")[i % 4]
        if st == "locked":
            im = locked(im)
        if st != "plain" and f"shop_badge_{st}" in grids:
            im.alpha_composite(ring(draw(grids[f"shop_badge_{st}"], outline=False)))
        return im

    board(2, lambda n, i: draw(grids[n])).save(PREVIEWS / "enchant-icons-actual.png")
    board(6, lambda n, i: draw(grids[n])).save(PREVIEWS / "enchant-icons-large.png")
    board(4, grey).save(PREVIEWS / "enchant-icons-grey.png")
    board(4, state).save(PREVIEWS / "enchant-icons-states.png")
    print(f"{len(names)} enchant icons: run/previews/enchant-icons-*.png")


if __name__ == "__main__":
    all_grids = load_grids()
    sheet(all_grids)
    if "sheet" not in sys.argv:
        export(all_grids)
