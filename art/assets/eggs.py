"""Pet eggs: an original 3D egg icon for each of the 13 eggs (and its locked look), plus the Dragon Egg at the lake.

    py art/assets/eggs.py

Paths as before: abyssal:egg/<id> and abyssal:egg/<id>_locked (menus), abyssal:dragon_egg (the podium at the lake).
Each egg is a smooth egg shell in its egg's colours with a band and an ornament for its place (a lily pad and ripple
for the Village Pond, bamboo for the Bamboo Grove, a crescent for the Moonlit Meadow, lightning for the Thunder Peak,
stars and a gold halo for the Celestial Palace ...). The locked look is the same egg in grey stone with a gold padlock.
"""
import math
import os
import pathlib
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = pathlib.Path(HERE).parents[1]
sys.path.insert(0, str(ROOT / "tools" / "objcubed"))
sys.path.insert(0, HERE)
from toolkit import ToolBuilder, ICON     # noqa: E402
from setkit import Material              # noqa: E402
import forge                             # noqa: E402
from forge import M, GOLD                # noqa: E402
from pets import ramp, PINK, LEAF, CLOUD, FROST, SPARK, STAR, HALO   # noqa: E402

PACK = ROOT / "resourcepack" / "pack"
OUT = os.path.join(HERE, "eggs")
GREY = None


def grey(m):
    """The locked look: the same material in cool grey stone."""
    tones = []
    for c in (m.rim, m.light, m.base, m.shade, m.deep) if hasattr(m, "rim") else m.tones:
        v = int(0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2])
        v = int(v * 0.72 + 40)
        tones.append("%02X%02X%02X" % (v, v, min(255, v + 8)))
    return M(m.name + "_locked", *tones)


def egg_radius(u, R):
    """The egg profile: u 0 (bottom) .. 1 (top); broadest a little below the middle, narrower towards the top."""
    k = (u - 0.42) / (0.58 if u > 0.42 else 0.42)
    return R * math.sqrt(max(0.0, 1 - k * k)) * (1.0 - 0.16 * max(0, u - 0.42))


def shell(t, col, band, mat, detail=None):
    """An egg of thin stacked discs (smooth at icon size): narrow top, broad lower third."""
    H, R = 13.0, 5.0
    n = 18
    for i in range(n):
        u = (i + 0.5) / n
        r = max(egg_radius(u, R), 0.9)
        t.disc(t.tool, (0, -6.5 + H * (i + 0.5) / n, 0), r, H / n + 0.04, mat(col), f"shell{i % 6}", steps=3,
               facing="y", detail=detail, name=f"shell_{i}")
    t.disc(t.tool, (0, -2.2, 0), egg_radius(0.33, R) + 0.25, 0.9, mat(band), "band", steps=3, facing="y",
           detail="engrave")
    return H, R


def ornament(t, key, mat):
    if key == "shallows":         # Village Pond: lily pad with a lotus bud at the base
        t.disc(t.tool, (0, -6.7, 0), 7.2, 0.4, mat(LEAF), "pad", steps=3, facing="y")
        t.lotus(t.tool, (3.6, -6.4, 4.2), 7, 2.4, 1.4, 45, mat(PINK), "bloom", radius=0.4)
        t.gem(t.tool, (3.6, -5.6, 4.2), 0.9, mat(HALO), "bloom_heart", rot=(0, 45, 0), emissive=False)
    elif key == "tide_pool":      # Spirit Spring: a mist ring
        for k in range(4):
            a = 90 * k + 30
            t.cloud(t.tool, (5.2 * math.sin(math.radians(a)), -4.8 + 1.4 * (k % 2), 5.2 * math.cos(math.radians(a))),
                    3.0, mat(CLOUD), "mist", parts=3, name=f"mist_{k}")
    elif key == "kelp_forest":    # Bamboo Grove: two bamboo stalks with leaves
        bam = ramp("egg_bamboo", "8EBA52")
        for sx in (1, -1):
            x, z = sx * 3.6, 3.8
            t.add(t.tool, (x - 0.7, -6.6, z - 0.7), (x + 0.7, 5.0 + sx, z + 0.7), mat(bam), "stalk", detail="groove",
                  name=f"stalk_{sx:+d}")
            for k, y in enumerate((-1.0, 2.6)):
                t.add(t.tool, (x, y, z - 0.15), (x + sx * 3.4, y + 0.9, z + 0.15), mat(LEAF), "bleaf",
                      rot=(0, 0, sx * (20 + 15 * k)), origin=(x, y + 0.45, z), name=f"bleaf_{sx:+d}_{k}")
    elif key == "seagrass_meadow":   # Moonlit Meadow: a silver crescent behind the egg
        t.crescent(t.tool, (-1.2, 1.6, 5.2), 3.0, 1.3, 0.6, mat(ramp("egg_moon", "E8EEFA")), "moon", start=100,
                   end=280, segs=7, emissive=mat is ident)
        for k, (x, y) in enumerate(((2.2, 3.6), (3.0, -0.6), (1.0, 5.4))):
            t.gem(t.tool, (x, y, 4.6 - abs(x) * 0.3), 0.7, mat(STAR), "star", name=f"mstar_{k}", emissive=mat is ident)
    elif key == "coral_reef":     # Peach Blossom: blossoms on the band
        for k in range(4):
            a = 90 * k + 20
            bx, bz = 5.2 * math.sin(math.radians(a)), 5.2 * math.cos(math.radians(a))
            t.lotus(t.tool, (bx, -2.2, bz), 5, 2.0, 1.4, 75, mat(ramp("egg_blossom", "FFD6EA")), "blossom", radius=0.3,
                    name=f"blossom_{k}")
            t.gem(t.tool, (bx, -1.9, bz), 0.6, mat(HALO), "blossom_heart", emissive=False, name=f"blossom_heart_{k}")
    elif key == "pearl_bed":      # Jade Vein: jade crystals at the base
        for k, (x, z, h, rz) in enumerate(((3.4, 3.2, 5.0, -20), (-3.4, 3.0, 4.2, 22), (0.4, 4.6, 3.2, 8),
                                           (4.4, -1.0, 3.0, -25))):
            t.add(t.tool, (x - 0.9, -6.6, z - 0.9), (x + 0.9, -6.6 + h, z + 0.9), mat(ramp("egg_jade", "6EE0B4")), "crystal",
                  rot=(0, 45, rz), origin=(x, -6.4, z), detail="facet", emissive=mat is ident, name=f"crystal_{k}")
    elif key == "lagoon":         # Willow River: hanging willow strands
        for k in range(5):
            a = 72 * k
            x, z = 4.0 * math.sin(math.radians(a)), 4.0 * math.cos(math.radians(a))
            t.add(t.tool, (x - 0.4, -2.4, z - 0.4), (x + 0.4, 5.6, z + 0.4), mat(LEAF), "willow", detail="fringe",
                  rot=(10 * math.cos(math.radians(a)), 0, -10 * math.sin(math.radians(a))), origin=(x, 5.4, z),
                  name=f"willow_{k}")
    elif key == "mangrove_swamp":  # Misty Marsh: reeds and moss
        reed = ramp("egg_reed", "8A9A5A")
        for k, (x, z, h) in enumerate(((3.8, 3.6, 9.0), (4.8, 2.0, 7.0), (-3.8, 3.6, 8.0), (-1.6, 4.8, 6.0))):
            t.add(t.tool, (x - 0.35, -6.6, z - 0.35), (x + 0.35, -6.6 + h, z + 0.35), mat(reed), "reed",
                  name=f"reed_{k}")
            t.add(t.tool, (x - 0.7, -6.6 + h - 2.2, z - 0.7), (x + 0.7, -6.6 + h, z + 0.7),
                  mat(ramp("egg_cattail", "7A5232")), "cattail", name=f"cattail_{k}")
        t.cloud(t.tool, (0, -5.6, 0), 6.0, mat(LEAF), "moss", parts=3)
    elif key == "shipwreck":      # Fallen Sect: a sealing talisman across a cracked shell
        t.add(t.tool, (-1.6, -4.6, 4.9), (1.6, 3.4, 5.4), mat(ramp("egg_talisman", "F2D27A", accent="C83A2A")),
              "talisman", rot=(12, 0, 0), origin=(0, -0.6, 5.1), detail="script")
        for k, (x, y, a) in enumerate(((1.2, 4.0, 35), (2.2, 5.0, -30), (-1.8, 3.2, 60))):
            t.add(t.tool, (x - 0.2, y - 1.0, 3.6), (x + 0.2, y + 1.0, 4.4), mat(ramp("egg_crack", "2A2424")), "crack",
                  rot=(0, 0, a), origin=(x, y, 4.0), name=f"crack_{k}")
    elif key == "open_ocean":     # Cloud Peak: clouds around the base
        for k in range(3):
            a = 120 * k
            t.cloud(t.tool, (5.0 * math.sin(math.radians(a + 30)), -5.2, 5.0 * math.cos(math.radians(a + 30))), 4.6,
                    mat(CLOUD), "cloud", parts=4, name=f"cloud_{k}")
    elif key == "hurricane_seas":  # Thunder Peak: a lightning bolt
        for k, (x, y, a) in enumerate(((0.6, 4.0, -28), (-0.4, 1.2, 28), (0.6, -1.6, -28), (-0.2, -4.0, 20))):
            t.add(t.tool, (x - 0.6, y - 1.8, 4.6), (x + 0.6, y + 1.8, 5.4), mat(SPARK), "bolt", rot=(0, 0, a),
                  origin=(x, y, 5.0), emissive=mat is ident, name=f"bolt_{k}")
    elif key == "glacier_bay":    # Frozen Summit: ice crystals
        for k in range(5):
            a = 72 * k + 10
            x, z = 4.6 * math.sin(math.radians(a)), 4.6 * math.cos(math.radians(a))
            t.add(t.tool, (x - 0.8, -6.6, z - 0.8), (x + 0.8, -6.6 + 4.0 + (k % 2) * 2.2, z + 0.8), mat(FROST), "ice",
                  rot=(15 * math.cos(math.radians(a)), 45, -15 * math.sin(math.radians(a))), origin=(x, -6.4, z),
                  detail="facet", emissive=mat is ident, name=f"ice_{k}")
    elif key == "hadal_trench":   # Celestial Palace: a gold halo and stars
        t.crescent(t.tool, (0, 1.0, -1.0), 6.4, 0.7, 0.6, mat(HALO), "halo", start=0, end=360, segs=12,
                   emissive=mat is ident)
        for k in range(5):
            a = 72 * k
            t.gem(t.tool, (4.4 * math.sin(math.radians(a)), 1.0 + 2.4 * math.cos(math.radians(2 * a)),
                           4.4 * math.cos(math.radians(a))), 1.1, mat(STAR), "star", name=f"star_{k}",
                  emissive=mat is ident)


def soft(name, hexs, accent=None):
    """A low-contrast ramp for smooth shells: thin stacked layers would otherwise show every outline as a stripe."""
    r, g, b = int(hexs[0:2], 16), int(hexs[2:4], 16), int(hexs[4:6], 16)
    tones = []
    for f in (1.1, 1.05, 1.0, 0.93, 0.86):
        tones.append("%02X%02X%02X" % tuple(min(255, int(c + (255 - c) * (f - 1) * 1.2)) if f > 1 else int(c * f)
                                            for c in (r, g, b)))
    return M(name, *tones, accent=accent)


def ident(m):
    return m


def lock(t):
    t.add(t.tool, (-2.4, -4.6, 4.6), (2.4, -0.6, 6.6), GOLD, "lock_body", detail="engrave")
    t.crescent(t.tool, (0, -0.6, 5.6), 1.7, 0.6, 0.6, GOLD, "shackle", start=0, end=180, segs=5)
    t.add(t.tool, (-0.4, -3.4, 6.6), (0.4, -2.0, 6.75), forge.M("keyhole", "3A3030", "2A2222", "1E1818",
                                                                 "140E0E", "0A0606"), "keyhole")


def egg(key, colour, locked):
    def fn(t):
        mat = (lambda m: GREY_CACHE.setdefault(m.name, grey(m))) if locked else ident
        col = soft(f"egg_{key}", PALETTE.get(key, colour), accent=ACCENT.get(key))
        band = ramp(f"egg_{key}_band", "E2B84C") if not locked else GOLD
        shell(t, col, band, mat, detail=PATTERN.get(key))
        ornament(t, key, mat)
        if locked:
            lock(t)
        elif key in ("hadal_trench", "hurricane_seas", "glacier_bay", "pearl_bed"):
            return t.pulse([m for m in (HALO, SPARK, FROST, STAR) if any(v[1] is m for v in t.keys.values())], 0.35)
    return fn


GREY_CACHE = {}
# art colours per egg theme (pets.yml colours are the menus' text colours, kept from the old sea eggs)
PALETTE = {"shallows": "6CC4E8", "tide_pool": "8EE0D8", "kelp_forest": "6EC06A", "seagrass_meadow": "3E4C8A",
           "coral_reef": "F4A8C0", "pearl_bed": "3FAE8A", "lagoon": "88C8A0", "mangrove_swamp": "6A7A4A",
           "shipwreck": "C8BCA8", "open_ocean": "8CC0F0", "hurricane_seas": "5A5A8A", "glacier_bay": "C8E8FA",
           "hadal_trench": "2E2A5E"}
ACCENT = {"tide_pool": "FFFFFF", "seagrass_meadow": "D8E0F0", "open_ocean": "FFFFFF", "hadal_trench": "F2D27A",
          "hurricane_seas": "F2E27A", "pearl_bed": "B9F5DC", "coral_reef": "FFFFFF", "glacier_bay": "FFFFFF"}
PATTERN = {"tide_pool": "cloud", "open_ocean": "cloud", "seagrass_meadow": "patina", "hadal_trench": "patina",
           "pearl_bed": "patina", "mangrove_swamp": "patina", "shipwreck": "patina", "glacier_bay": "patina"}


def dragon_egg(t):
    """The Dragon Egg on the podium at the lake: a scaled jade egg held by a golden dragon claw on a lotus."""
    scale = soft("dragon_scale", "52BE92", accent="2E8064")
    H, n = 13.0, 11
    for i in range(n):
        u = (i + 0.5) / n
        r = 4.8 * math.sqrt(max(0.0, 1 - ((u - 0.42) / 0.58) ** 2)) * (1.0 - 0.18 * max(0, u - 0.42))
        t.disc(t.tool, (0, -5.0 + H * i / n + H / n / 2, 0), max(r, 1.2), H / n + 0.02, scale, f"dshell{i}", steps=3,
               facing="y", detail="scales", name=f"dshell_{i}")
    for k in range(4):            # the claw: four golden talons rising around the egg
        a = 90 * k + 45
        x, z = 4.6 * math.sin(math.radians(a)), 4.6 * math.cos(math.radians(a))
        t.add(t.tool, (x - 0.6, -5.4, z - 0.6), (x + 0.6, 1.6, z + 0.6), GOLD, "talon",
              rot=(-14 * math.cos(math.radians(a)), 0, 14 * math.sin(math.radians(a))), origin=(x, -5.4, z),
              detail="scales", name=f"talon_{k}")
        t.gem(t.tool, (x * 0.86, 2.2, z * 0.86), 0.9, GOLD, "talon_tip", emissive=False, name=f"talon_tip_{k}")
    t.lotus(t.tool, (0, -6.2, 0), 8, 3.6, 2.4, 70, PINK, "lotus", radius=3.4)
    t.disc(t.tool, (0, -6.4, 0), 4.4, 0.8, GOLD, "base", steps=3, facing="y", detail="engrave")
    t.gem(t.tool, (0, 8.6, 0), 1.6, HALO, "crown_gem", rot=(45, 45, 0))
    return t.pulse([HALO], 0.4)


def egg_ids():
    text = (ROOT / "src" / "main" / "resources" / "pets.yml").read_text(encoding="utf-8")
    sect = text.split("\neggs:\n", 1)[1]
    return re.findall(r'^  ([a-z_]+):\n    name: "[^"]+"\n    color: "#([0-9A-Fa-f]{6})"', sect, re.M)


def finish(t, path, anim):
    import menu_icons
    if menu_icons.is_flat("abyssal", path):
        return                      # flat 16x16 menu pictures: art/ui/menu_icons.py
    a, f = anim if anim else (None, 0)
    t.finish(PACK, "abyssal", path, animation=a, frames=f, display=ICON)


if __name__ == "__main__":
    for key, colour in egg_ids():
        for locked in (False, True):
            name = f"egg_{key}" + ("_locked" if locked else "")
            t = ToolBuilder(name, OUT, kind="icon", size=128)
            anim = egg(key, colour.upper(), locked)(t)
            finish(t, f"egg/{key}" + ("_locked" if locked else ""), anim)
        print(key, "done")
    t = ToolBuilder("dragon_egg", OUT, kind="icon", size=128)
    finish(t, "dragon_egg", dragon_egg(t))
    # the old flat egg textures under the same names are replaced; nothing else to clean
