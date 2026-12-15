"""The asset forge: original 3D item models for the asset registry (assets.yml), category by category.

    py art/assets/forge.py [category ...]          # runes realms mutations constellations dao bloodlines artefacts

Every ID gets an editable Blockbench model (art/assets/<category>/) and an item model at
ascending:asset/<id with dots as slashes>; the ID's `model:` in assets.yml is filled in (the gameplay code already asks
for these IDs, so menus pick the art up at once). Icons sit around the origin within +-8 units.
"""
import math
import os
import pathlib
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = pathlib.Path(HERE).parents[1]
sys.path.insert(0, str(ROOT / "tools" / "objcubed"))
from setkit import Material, _c     # noqa: E402
from toolkit import ToolBuilder     # noqa: E402

PACK = ROOT / "resourcepack" / "pack"
ASSETS_YML = ROOT / "src" / "main" / "resources" / "assets.yml"
DONE = {}


def M(name, *hexes, accent=None):
    return Material(name, *(_c(h) for h in hexes), accent=_c(accent) if accent else None)


GOLD = M("gold", "FFF4C0", "F8DC78", "E2B84C", "B28C2E", "735A1A", accent="8A6A1E")
SILVER = M("silver", "FFFFFF", "E3E9F2", "C2CCDB", "94A1B6", "606C82", accent="7FA7C9")
BRONZE = M("bronze", "F0CC8A", "D9A85E", "B9873F", "8C6229", "5A3D17")
ELECTRUM = M("electrum", "F8EFCB", "ECDBA5", "D6BA77", "A98B4D", "6B5530")
STONE = M("stone", "C8CCC4", "A7ACA2", "888D83", "686D64", "454943")
JADE = M("jade", "B9F5DC", "74D9B2", "3FAE8A", "2A8068", "16503F")
WHITE_JADE = M("white_jade", "FFFFFF", "F4FBF6", "E2F2E8", "C6DCCD", "94AE9C")
NIGHT = M("night", "4C5A9C", "323F7A", "232D5E", "181F44", "0C102A")


def G(name, *h):
    return M(name, *h)


def build(asset_id, category, fn, animation=None, frames=0, size=64, display=None):
    import menu_icons
    if menu_icons.is_flat("ascending", "asset/" + asset_id.replace(".", "/")):
        return                      # flat 16x16 menu pictures: art/ui/menu_icons.py (run it again after this script:
        #                             runes, emblems and companions are 3D in the world and flat in menus)
    name = asset_id.replace(".", "_")
    t = ToolBuilder(name, os.path.join(HERE, category), kind="icon", size=size)
    anim = fn(t)
    if anim:
        animation, frames = anim
    path = "asset/" + asset_id.replace(".", "/")
    t.finish(PACK, "ascending", path, animation=animation, frames=frames, display=display)
    DONE[asset_id] = f"ascending:{path}"


def paint_glyph(t, key, rows, ink, face="north", bg=None):
    """Paints a pixel glyph (rows of '#' / '.') into a face rect, scaled to fit, centred."""
    img = t.atlas.image
    rects, _ = t.keys[key]
    if face not in rects:
        return
    x0, y0, w, h = rects[face]
    gh, gw = len(rows), len(rows[0])
    sc = max(1, min(w // gw, h // gh))
    ox, oy = x0 + (w - gw * sc) // 2, y0 + (h - gh * sc) // 2
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch == "#":
                for dj in range(sc):
                    for di in range(sc):
                        img.putpixel((ox + i * sc + di, oy + j * sc + dj), ink)


def write_registry():
    text = ASSETS_YML.read_text(encoding="utf-8")
    n = 0
    for aid, model in DONE.items():
        pat = re.compile(r'^(  ' + re.escape(aid) + r': \{placeholder: [A-Z_]+, model: )"[^"]*"\}', re.M)
        text, k = pat.subn(lambda m: f'{m.group(1)}"{model}"}}', text)
        n += k
    ASSETS_YML.write_text(text, encoding="utf-8")
    print(f"assets.yml: {n} model(s) set")


# ====================================================================== glyphs (12 x 12)
GLYPHS = {
    "qi": ["....####....", "..##....##..", ".#..####..#.", "#..#....#..#", "#.#..##..#.#", "#.#.#..#.#.#",
           "#.#.#.#..#.#", "#..#..#.#..#", ".#..##..#.#.", "..##....#.#.", "....####..#.", "..........#."],
    "earth": ["............", ".....#......", "....###.....", "...#####.#..", "..#######.#.", ".#########.#",
              "############", "............", "############", ".##########.", "............", "............"],
    "life": [".....##.....", "....####....", "...##..##...", "..##....##..", "..#..##..#..", "...#.##.#...",
             ".....##.....", "..##.##.##..", "...######...", ".....##.....", ".....##.....", "....####...."],
    "fortune": ["...######...", "..########..", ".####..####.", "####....####", "###..##..###", "###.####.###",
                "###.####.###", "###..##..###", "####....####", ".####..####.", "..########..", "...######..."],
    "spirit": [".....#......", ".....##.....", "....###.....", "....####.#..", "...######...", "..##.####...",
               ".##..##.##..", ".##...#..##.", ".###.....##.", "..###...###.", "...#######..", ".....###...."],
    "celestial": [".....##.....", ".....##.....", ".....##.....", "....####....", "...######...", "############",
                  "############", "...######...", "....####....", ".....##.....", ".....##.....", ".....##....."],
    "lock": ["...######...", "..##....##..", "..#......#..", "..#......#..", "############", "############",
             "#####..#####", "#####..#####", "######.#####", "############", "############", "............"],
}


# ====================================================================== runes (6 elements x 8 rarities)
RUNE_INK = {"qi": (94, 230, 210, 255), "earth": (230, 170, 80, 255), "life": (120, 220, 110, 255),
            "fortune": (255, 214, 90, 255), "spirit": (190, 140, 255, 255), "celestial": (150, 210, 255, 255)}
RARITY = ["common", "uncommon", "rare", "epic", "legendary", "mythic", "divine", "primordial"]
TABLET = {
    "common": STONE,
    "uncommon": M("moss_stone", "C6D8B8", "A2B892", "829970", "637A54", "40523A"),
    "rare": M("blue_slate", "B8C8E6", "8EA4CC", "6A80AE", "4E628C", "313F5E"),
    "epic": M("violet_slate", "CDB8F0", "A890DA", "866CBC", "664E98", "41306A"),
    "legendary": M("obsidian", "6E6478", "4E465A", "373044", "262030", "151119"),
    "mythic": M("crimson_crystal", "FFB0A0", "F47A66", "D8503E", "A8362A", "6E1C14"),
    "divine": WHITE_JADE,
    "primordial": M("iridescent", "FFFFFF", "E8F4FF", "CFE0FF", "B6C0F5", "8C94D8"),
}
FRAME = {"rare": SILVER, "epic": SILVER, "legendary": GOLD, "mythic": GOLD, "divine": GOLD, "primordial": ELECTRUM}
RUNE_GEM = {"epic": G("epic_gem", "F2E8FF", "D8C0FF", "B48CF5", "8A60D8", "5C38A8"),
            "legendary": G("legend_gem", "FFFDE0", "FFEFA0", "FFD45A", "E8A830", "A8741A"),
            "mythic": G("mythic_gem", "FFF0EC", "FFC4B8", "FF8A74", "E05440", "A02E1E"),
            "divine": G("divine_gem", "FFFFFF", "FFF8E0", "FFEBA8", "F5CE5E", "C2962C"),
            "primordial": G("primal_gem", "FFFFFF", "F0E8FF", "D8D0FF", "A8B8FF", "7A8CE0")}


def rune(element, rarity):
    r = RARITY.index(rarity)

    def fn(t):
        add = t.add
        tab = TABLET[rarity]
        w, h = 5.6 + 0.2 * r, 7.0 + 0.25 * r
        add(t.tool, (-w / 2, -h / 2, -0.8), (w / 2, h / 2, 0.8), tab, "tablet", detail="patina" if r < 2 else None)
        # bevelled top
        add(t.tool, (-w / 2 + 0.6, h / 2 - 0.2, -0.6), (w / 2 - 0.6, h / 2 + 0.6, 0.6), tab, "tablet_top")
        glow = r >= 3
        ink = RUNE_INK[element]
        inlay_mat = M(f"inlay_{element}_{rarity}", "1E1C24", "1E1C24", "1E1C24", "1E1C24", "1E1C24") if not glow else \
            G(f"inlay_glow_{element}_{rarity}", "FFFFFF", "FFFFFF", "FFFFFF", "FFFFFF", "FFFFFF")
        add(t.tool, (-w / 2 + 0.8, -h / 2 + 0.9, -0.95), (w / 2 - 0.8, h / 2 - 0.9, -0.8), inlay_mat, "glyph_inlay",
            emissive=glow, hide=("east", "west", "up", "down", "south"), uv_scale=3.0)
        paint_glyph(t, "glyph_inlay", GLYPHS[element], ink if glow else (ink[0] // 2 + 60, ink[1] // 2 + 60,
                                                                           ink[2] // 2 + 60, 255))
        if not glow:
            # unlit runes: the inlay shows the stone, the glyph carved in the element's dull colour
            rects, _ = t.keys["glyph_inlay"]
            x0, y0, ww, hh = rects["north"]
            img = t.atlas.image
            for j in range(hh):
                for i in range(ww):
                    if img.getpixel((x0 + i, y0 + j))[:3] == (30, 28, 36):
                        img.putpixel((x0 + i, y0 + j), tuple(tab.shade)[:3] + (255,))
        if rarity in FRAME:
            fr = FRAME[rarity]
            for k, (frm, to) in enumerate((((-w / 2 - 0.3, -h / 2 - 0.3, -0.9), (w / 2 + 0.3, -h / 2 + 0.4, 0.9)),
                                           ((-w / 2 - 0.3, h / 2 - 0.4, -0.9), (w / 2 + 0.3, h / 2 + 0.3, 0.9)),
                                           ((-w / 2 - 0.3, -h / 2, -0.9), (-w / 2 + 0.4, h / 2, 0.9)),
                                           ((w / 2 - 0.4, -h / 2, -0.9), (w / 2 + 0.3, h / 2, 0.9)))):
                add(t.tool, frm, to, fr, "frame", detail="engrave", name=f"frame_{k}")
        if rarity in RUNE_GEM:
            n = 2 if rarity == "epic" else 4
            pts = [(-w / 2, h / 2), (w / 2, h / 2), (-w / 2, -h / 2), (w / 2, -h / 2)][:n]
            for k, (x, y) in enumerate(pts):
                t.gem(t.tool, (x, y, -0.9), 0.9, RUNE_GEM[rarity], "corner_gem", name=f"corner_gem_{k}")
        if r >= 5:
            for k, (x, y, a) in enumerate(((-w / 2 - 2.0, 1.2, 20), (w / 2 + 2.0, -0.8, -20))):
                add(t.tool, (x - 0.45, y - 1.4, -0.45), (x + 0.45, y + 1.4, 0.45), RUNE_GEM[rarity], "shard",
                    rot=(0, 45, a), origin=(x, y, 0), detail="facet", emissive=True, name=f"shard_{k}")
        if r >= 6:
            t.crescent(t.tool, (0, 0.4, 1.4), w / 2 + 2.2, 0.5, 0.35, GOLD if rarity == "divine" else ELECTRUM,
                       "halo", start=0, end=360, segs=12)
        if r == 7:
            for k in range(4):
                a = 45 + 90 * k
                t.gem(t.tool, ((w / 2 + 2.4) * math.cos(math.radians(a)), 0.4 + (w / 2 + 2.4) * math.sin(math.radians(a)),
                               1.4), 0.7, RUNE_GEM["primordial"], "orbit_gem", name=f"orbit_gem_{k}")
        if glow:
            return t.pulse([m for m in (inlay_mat, RUNE_GEM.get(rarity)) if m is not None], 0.35)
    return fn


# ====================================================================== realm emblems (medallions)
REALM = [("mortal", BRONZE, "life"), ("qi_awakening", JADE, "qi"), ("foundation_establishment", STONE, "earth"),
         ("core_formation", GOLD, "fortune"), ("nascent_soul", WHITE_JADE, "spirit"),
         ("spirit_ascension", SILVER, "celestial"), ("immortal", GOLD, "spirit"),
         ("celestial_sovereign", ELECTRUM, "celestial"), ("divinity", WHITE_JADE, "celestial")]


def emblem(idx, key, metal, glyph):
    def fn(t):
        r = 5.4 + 0.15 * idx
        t.disc(t.tool, (0, 0, 0), r, 1.0, metal, "medallion", steps=3, detail="engrave")
        t.disc(t.tool, (0, 0, -0.55), r - 1.0, 0.3, NIGHT if idx >= 4 else STONE, "medallion_face", steps=3)
        glow = idx >= 3
        inlay = G(f"realm_inlay_{key}", "FFFFFF", "FFFFFF", "FFFFFF", "FFFFFF", "FFFFFF") if glow else \
            M(f"realm_inlay_{key}", "2A2830", "2A2830", "2A2830", "2A2830", "2A2830")
        h = (r - 1.0) * 1.05
        t.add(t.tool, (-h / 1.45, -h / 1.45, -0.85), (h / 1.45, h / 1.45, -0.7), inlay, "inlay", emissive=glow,
              hide=("east", "west", "up", "down", "south"), uv_scale=3.0)
        paint_glyph(t, "inlay", GLYPHS[glyph], RUNE_INK[glyph] if glow else (200, 170, 110, 255))
        if idx >= 5:     # rays
            for k in range(8):
                a = 22.5 + 45 * k
                px, py = (r + 0.9) * math.cos(math.radians(a)), (r + 0.9) * math.sin(math.radians(a))
                t.add(t.tool, (px - 0.9, py - 0.3, -0.3), (px + 0.9, py + 0.3, 0.3), GOLD, "ray", rot=(0, 0, a),
                      origin=(px, py, 0), name=f"ray_{k}")
        if idx >= 7:     # halo
            t.crescent(t.tool, (0, 0, 0.9), r + 2.0, 0.5, 0.35, GOLD, "halo", start=0, end=360, segs=12)
        if glow:
            return t.pulse([inlay], 0.3)
    return fn


def locked_emblem(t):
    t.disc(t.tool, (0, 0, 0), 5.4, 1.0, STONE, "medallion", steps=3)
    ink = M("lock_inlay", "3A3840", "3A3840", "3A3840", "3A3840", "3A3840")
    t.add(t.tool, (-3.0, -3.0, -0.85), (3.0, 3.0, -0.7), ink, "inlay", hide=("east", "west", "up", "down", "south"),
          uv_scale=3.0)
    paint_glyph(t, "inlay", GLYPHS["lock"], (150, 150, 158, 255))


# ====================================================================== mutation icons (crystal clusters)
MUTATIONS = {"golden": ("FFF8D0", "FFE680", "FFC93C", "D89A1E", "8E6010"),
             "spiritbound": ("E8FFF6", "B4F5DA", "6EE0B4", "34B489", "18785A"),
             "celestial": ("F4ECFF", "DCC8FF", "B89AF5", "8C6AD8", "5C40A8"),
             "corrupted": ("F2C8D0", "D07888", "A8304A", "781A30", "400A18"),
             "voidborn": ("8E86A8", "5E5478", "40385A", "2C2640", "161222"),
             "immortal": ("FFFFFF", "FFF8E8", "FFEDC0", "F2D27E", "C2A04A"),
             "primordial": ("FFFFFF", "F0F4FF", "D8E4FF", "AEB8F5", "8088D0")}


def mutation(key):
    def fn(t):
        c = G(f"mut_{key}", *MUTATIONS[key])
        base = M("mut_base", "8E8A94", "6E6A74", "55515B", "3E3B43", "25232A") if key not in ("golden", "immortal") \
            else GOLD
        t.add(t.tool, (-4.2, -6.0, -4.2), (4.2, -4.6, 4.2), base, "base", detail="engrave")
        for k, (x, z, h, rz, rx) in enumerate(((0, 0, 9.0, 0, 0), (-2.4, 1.0, 6.0, 18, -8), (2.4, -0.8, 6.6, -20, 10),
                                               (0.8, 2.4, 5.0, -8, -18), (-1.4, -2.2, 5.4, 10, 16))):
            w = 1.9 if k == 0 else 1.3
            t.add(t.tool, (x - w / 2, -4.8, z - w / 2), (x + w / 2, -4.8 + h, z + w / 2), c, f"crystal{min(k, 1)}",
                  rot=(rx, 45, rz), origin=(x, -4.8, z), detail="facet", emissive=key != "voidborn",
                  name=f"crystal_{k}")
        if key in ("corrupted", "voidborn"):
            for k in range(3):
                a = 120 * k
                t.add(t.tool, (5.0 * math.cos(math.radians(a)) - 0.4, 1.0 + k, 5.0 * math.sin(math.radians(a)) - 0.4),
                      (5.0 * math.cos(math.radians(a)) + 0.4, 3.0 + k, 5.0 * math.sin(math.radians(a)) + 0.4), c,
                      "orbit_shard", rot=(0, 45, 30), origin=(0, 2, 0), detail="facet", emissive=True,
                      name=f"orbit_shard_{k}")
        if key in ("immortal", "primordial"):
            t.crescent(t.tool, (0, 1.0, 0), 5.6, 0.5, 0.4, GOLD if key == "immortal" else ELECTRUM, "halo",
                       start=0, end=360, segs=12, facing="x")
        return t.pulse([c], 0.4)
    return fn


# ====================================================================== constellations (star maps)
STAR = G("star", "FFFFFF", "FFFDE8", "FFF3B8", "F5D97A", "C9A646")
CONSTELLATIONS = {
    "fortune": [(-3, 2), (-1, 3.4), (1.4, 2.6), (3, 0.6), (1.2, -1.6), (-1.6, -1.2)],
    "creation": [(-3.2, -2), (-1.6, 0), (0, 2.8), (1.6, 0), (3.2, -2), (0, -0.8)],
    "destruction": [(-3, 3), (-1, 1), (1, -1), (3, -3), (1.4, 2.4), (-1.4, -2.4)],
    "fate": [(0, 3.4), (2.6, 1.4), (2.0, -2.0), (-2.0, -2.0), (-2.6, 1.4), (0, 0)],
    "spirit": [(-2.8, -2.8), (-2.2, 0.4), (-0.4, 2.6), (1.8, 1.8), (2.8, -0.6), (0.8, -2.6)],
    "eternity": [(-3.4, 0), (-1.6, 1.8), (0, 0), (1.6, -1.8), (3.4, 0), (1.6, 1.8), (-1.6, -1.8)],
    "divinity": [(0, 3.6), (0, 1.2), (-2.6, 0.4), (2.6, 0.4), (0, -1.4), (-1.6, -3.2), (1.6, -3.2)],
}


def constellation(key):
    def fn(t):
        pts = CONSTELLATIONS[key]
        t.disc(t.tool, (0, 0, 0.3), 5.8, 0.6, NIGHT, "sky_disc", steps=3)
        t.crescent(t.tool, (0, 0, 0), 6.1, 0.55, 0.8, SILVER, "sky_rim", start=0, end=360, segs=12)
        for k, (x, y) in enumerate(pts):
            for r in (0, 90):
                t.add(t.tool, (x - 0.7, y - 0.16, -0.25), (x + 0.7, y + 0.16, -0.05), STAR, "star", rot=(0, 0, r + 45 * (k % 2)),
                      origin=(x, y, -0.15), emissive=True, name=f"star_{k}_{r}")
            if k:
                x0, y0 = pts[k - 1]
                ln, a = math.hypot(x - x0, y - y0), math.degrees(math.atan2(y - y0, x - x0))
                t.add(t.tool, ((x + x0) / 2 - ln / 2, (y + y0) / 2 - 0.08, -0.08), ((x + x0) / 2 + ln / 2, (y + y0) / 2 + 0.08, 0.0),
                      SILVER, "line", rot=(0, 0, a), origin=((x + x0) / 2, (y + y0) / 2, -0.04), name=f"line_{k}")
        return t.twinkle([STAR], 0.6)
    return fn


# ====================================================================== Dao (elemental discs)
DAO = {"earth": ("earth", STONE, (230, 170, 80, 255)), "life": ("life", JADE, (140, 235, 120, 255)),
       "fortune": ("fortune", GOLD, (255, 230, 120, 255)), "fate": ("celestial", NIGHT, (160, 200, 255, 255)),
       "creation": ("qi", WHITE_JADE, (110, 230, 210, 255)), "destruction": ("spirit", M("ember", "FFB08A", "F27A4E",
                                                                                          "D2502E", "A0361E", "641E10"),
                                                                       (255, 150, 90, 255))}


def dao(key):
    def fn(t):
        glyph, mat, ink = DAO[key]
        t.disc(t.tool, (0, 0, 0), 5.6, 1.2, mat, "dao_disc", steps=3, detail="engrave")
        t.crescent(t.tool, (0, 0, 0), 5.9, 0.6, 1.5, GOLD, "dao_rim", start=0, end=360, segs=12)
        inlay = G(f"dao_inlay_{key}", "FFFFFF", "FFFFFF", "FFFFFF", "FFFFFF", "FFFFFF")
        t.add(t.tool, (-3.2, -3.2, -0.75), (3.2, 3.2, -0.6), inlay, "inlay", emissive=True,
              hide=("east", "west", "up", "down", "south"), uv_scale=3.0)
        paint_glyph(t, "inlay", GLYPHS[glyph], ink)
        for k in range(4):
            a = 45 + 90 * k
            t.gem(t.tool, (5.0 * math.cos(math.radians(a)), 5.0 * math.sin(math.radians(a)), -0.7), 0.8, GOLD,
                  "dao_stud", emissive=False, name=f"dao_stud_{k}")
        return t.pulse([inlay], 0.3)
    return fn


# ====================================================================== bloodlines (banners)
BLOODLINES = {"azure_dragon": ("4A90D9", "celestial"), "golden_phoenix": ("F2B533", "spirit"),
              "heavenly_tiger": ("E8782E", "earth"), "ancient_tortoise": ("3FA36A", "life"),
              "void_serpent": ("7A4FC4", "qi"), "celestial_emperor": ("F4F1E8", "fortune")}


def shade(hexs, f):
    r, g, b = int(hexs[0:2], 16), int(hexs[2:4], 16), int(hexs[4:6], 16)
    return "%02X%02X%02X" % tuple(max(0, min(255, int(c * f))) for c in (r, g, b))


def bloodline(key):
    def fn(t):
        col, glyph = BLOODLINES[key]
        cloth = M(f"banner_{key}", shade(col, 1.35), shade(col, 1.15), col, shade(col, 0.75), shade(col, 0.5))
        t.add(t.tool, (-0.4, -8.0, -0.4), (0.4, 8.0, 0.4), GOLD, "pole")
        t.add(t.tool, (-4.6, 6.2, -0.35), (4.6, 7.0, 0.35), GOLD, "crossbar")
        for x in (-4.9, 4.9):
            t.gem(t.tool, (x, 6.6, 0), 0.8, GOLD, "bar_end", emissive=False, name=f"bar_end_{x:+.0f}")
        t.add(t.tool, (-4.2, -4.4, -0.25), (4.2, 6.2, 0.05), cloth, "banner", detail="fringe")
        for k, x in enumerate((-2.8, 0, 2.8)):
            t.add(t.tool, (x - 1.0, -6.0, -0.2), (x + 1.0, -4.2, 0.0), cloth, "banner_tail", rot=(0, 0, 45),
                  origin=(x, -4.4, -0.1), name=f"banner_tail_{k}")
        inlay = G(f"bl_inlay_{key}", "FFFFFF", "FFFFFF", "FFFFFF", "FFFFFF", "FFFFFF")
        t.add(t.tool, (-2.6, -1.6, -0.4), (2.6, 3.6, -0.25), inlay, "emblem", emissive=True,
              hide=("east", "west", "up", "down", "south"), uv_scale=3.0)
        paint_glyph(t, "emblem", GLYPHS[glyph], (40, 34, 30, 255))
        t.gem(t.tool, (0, 8.6, 0), 1.2, GOLD, "pole_finial", rot=(45, 45, 0), emissive=False)
    return fn


# ====================================================================== divine artefacts
ARTE_GLOW = G("artefact_glow", "FFFFFF", "FFF6DC", "FFE6A6", "F2C668", "C08F34")
SOUL = G("soul_glow", "F0FFFF", "C8F4FF", "94DCF5", "5EB4E0", "2F80B8")
VOIDG = G("void_glow", "E6FFFB", "A8F7EC", "5FE3D2", "2FB9AA", "16857A")
SAND = G("sand_glow", "FFFBE6", "FFEFAE", "FCD86B", "E5B23E", "B07F1C")


def hourglass(t):
    for y, sc in ((6.4, 1.0), (-6.4, 1.0)):
        t.disc(t.tool, (0, y, 0), 4.0, 1.0, GOLD, "hg_cap", steps=3, facing="y", detail="engrave", name=f"hg_cap_{y:+.0f}")
    for k in range(4):
        a = 45 + 90 * k
        t.add(t.tool, (3.0 * math.cos(math.radians(a)) - 0.35, -6.0, 3.0 * math.sin(math.radians(a)) - 0.35),
              (3.0 * math.cos(math.radians(a)) + 0.35, 6.0, 3.0 * math.sin(math.radians(a)) + 0.35), GOLD, "hg_post",
              name=f"hg_post_{k}")
    glass = M("glass", "FFFFFF", "EEF6FF", "D8E8F8", "B8CCE4", "8AA0BC")
    t.cylinder(t.tool, (0, 3.0, 0), 2.4, 5.0, glass, "hg_glass_top", axis="y", steps=3)
    t.cylinder(t.tool, (0, -3.0, 0), 2.4, 5.0, glass, "hg_glass_bottom", axis="y", steps=3)
    t.cylinder(t.tool, (0, -4.4, 0), 2.0, 2.2, SAND, "hg_sand", axis="y", steps=3, emissive=True)
    t.add(t.tool, (-0.2, -3.4, -0.2), (0.2, 1.4, 0.2), SAND, "hg_stream", emissive=True)
    return t.pulse([SAND], 0.4)


def emperors_seal(t):
    jade = M("seal_jade", "C4F5DE", "86DDB8", "52BE92", "36926E", "1E5F47")
    t.add(t.tool, (-4.6, -6.0, -4.6), (4.6, 0.6, 4.6), jade, "seal_block", detail="engrave", trim=GOLD)
    t.add(t.tool, (-5.0, -6.6, -5.0), (5.0, -5.6, 5.0), GOLD, "seal_base")
    # a crouching beast knob: body, head, mane, tail
    t.add(t.tool, (-2.6, 0.6, -1.6), (2.6, 3.4, 2.4), GOLD, "knob_body", detail="scales")
    t.add(t.tool, (-1.6, 2.2, -3.6), (1.6, 5.2, -0.8), GOLD, "knob_head", detail="scales")
    t.add(t.tool, (-1.0, 2.6, -4.6), (1.0, 4.0, -3.4), GOLD, "knob_snout")
    for x in (-1.2, 1.2):
        t.add(t.tool, (x - 0.35, 5.0, -2.6), (x + 0.35, 6.6, -1.6), GOLD, "knob_horn", rot=(-20, 0, 0),
              origin=(x, 5.0, -2.1), name=f"knob_horn_{x:+.0f}")
        t.gem(t.tool, (x * 0.8, 4.4, -3.65), 0.5, ARTE_GLOW, "knob_eye", name=f"knob_eye_{x:+.0f}")
    t.add(t.tool, (-0.5, 1.4, 2.2), (0.5, 4.6, 3.2), GOLD, "knob_tail", rot=(-30, 0, 0), origin=(0, 1.4, 2.7))
    return t.pulse([ARTE_GLOW], 0.4)


def mirror_of_souls(t):
    t.disc(t.tool, (0, 1.0, 0), 5.4, 1.0, SILVER, "mirror_frame", steps=3, detail="engrave")
    t.disc(t.tool, (0, 1.0, -0.6), 4.4, 0.3, SOUL, "mirror_face", steps=3, emissive=True)
    t.add(t.tool, (-0.9, -7.6, -0.6), (0.9, -3.6, 0.6), SILVER, "mirror_handle", detail="engrave")
    t.add(t.tool, (-1.4, -4.4, -0.8), (1.4, -3.6, 0.8), GOLD, "mirror_collar")
    for k in range(6):
        a = 60 * k
        t.gem(t.tool, (5.4 * math.cos(math.radians(a)), 1.0 + 5.4 * math.sin(math.radians(a)), -0.6), 0.8, SOUL,
              "mirror_gem", name=f"mirror_gem_{k}")
    return t.pulse([SOUL], 0.45)


def lotus_of_eternity(t):
    petal = G("lotus_glow", "FFFFFF", "FFF2FA", "F7C9E6", "E09CC8", "A86A90")
    t.disc(t.tool, (0, -5.6, 0), 4.2, 0.8, GOLD, "lotus_base", steps=3, facing="y", detail="engrave")
    t.lotus(t.tool, (0, -5.0, 0), 8, 5.0, 2.6, 58, petal, "lotus_outer", radius=1.4)
    t.lotus(t.tool, (0, -4.6, 0), 6, 4.2, 2.2, 34, petal, "lotus_inner", radius=0.6, yaw0=30)
    t.gem(t.tool, (0, -1.6, 0), 1.6, ARTE_GLOW, "lotus_heart", rot=(45, 45, 0))
    return t.pulse([petal, ARTE_GLOW], 0.35)


def eye_of_heaven(t):
    t.crescent(t.tool, (0, 0, 0), 5.6, 1.0, 1.2, GOLD, "eye_ring", start=0, end=360, segs=12)
    white = M("eye_white", "FFFFFF", "F6F5F2", "E7E5DF", "C9C6BC", "97948A")
    t.add(t.tool, (-4.6, -1.8, -0.6), (4.6, 1.8, 0.6), white, "eye_almond")
    t.add(t.tool, (-2.4, -2.4, -0.6), (2.4, 2.4, 0.6), white, "eye_almond_mid", rot=(0, 0, 45), origin=(0, 0, 0))
    t.disc(t.tool, (0, 0, -0.75), 1.9, 0.3, SOUL, "iris", steps=3, emissive=True)
    t.disc(t.tool, (0, 0, -0.95), 0.9, 0.3, NIGHT, "pupil", steps=2)
    for k in range(8):
        a = 22.5 + 45 * k
        px, py = 7.0 * math.cos(math.radians(a)), 7.0 * math.sin(math.radians(a))
        t.add(t.tool, (px - 0.9, py - 0.25, -0.2), (px + 0.9, py + 0.25, 0.2), GOLD, "eye_ray", rot=(0, 0, a),
              origin=(px, py, 0), name=f"eye_ray_{k}")
    return t.pulse([SOUL], 0.5)


def primordial_core(t):
    core = G("core_glow", "FFFFFF", "F0F4FF", "D8E4FF", "AEB8F5", "8088D0")
    t.gem(t.tool, (0, 0, 0), 4.4, core, "core", rot=(35, 45, 0))
    t.gem(t.tool, (0, 0, 0), 3.6, core, "core_inner", rot=(0, 0, 45))
    t.crescent(t.tool, (0, 0, 0), 6.2, 0.5, 0.5, ELECTRUM, "ring_a", start=0, end=360, segs=12)
    t.crescent(t.tool, (0, 0, 0), 6.6, 0.45, 0.45, GOLD, "ring_b", start=0, end=360, segs=12, facing="x")
    for k in range(4):
        a = 90 * k + 45
        t.gem(t.tool, (6.2 * math.cos(math.radians(a)), 6.2 * math.sin(math.radians(a)), 0), 0.8, VOIDG, "ring_gem",
              name=f"ring_gem_{k}")
    return t.pulse([core, VOIDG], 0.45)


def book_of_fate(t):
    cover = M("fate_cover", "6E5CC4", "4E3E9E", "38297A", "271C58", "150E34")
    pages = M("fate_pages", "FFFBEF", "F3EBD5", "E4D8B8", "C6B791", "958866")
    t.add(t.tool, (-5.0, -6.4, -1.6), (5.0, 6.4, -1.0), cover, "cover_front", trim=GOLD, detail="engrave")
    t.add(t.tool, (-5.0, -6.4, 1.0), (5.0, 6.4, 1.6), cover, "cover_back", trim=GOLD)
    t.add(t.tool, (-4.7, -6.0, -1.0), (4.7, 6.0, 1.0), pages, "pages", detail="script")
    t.add(t.tool, (-5.6, -6.4, -1.6), (-4.6, 6.4, 1.6), cover, "spine", detail="engrave")
    inlay = G("fate_eye", "FFFFFF", "FFFFFF", "FFFFFF", "FFFFFF", "FFFFFF")
    t.add(t.tool, (-2.4, -2.4, -1.75), (2.4, 2.4, -1.6), inlay, "cover_sigil", emissive=True,
          hide=("east", "west", "up", "down", "south"), uv_scale=3.0)
    paint_glyph(t, "cover_sigil", GLYPHS["celestial"], (200, 180, 255, 255))
    for k, (x, y) in enumerate(((-5.0, 6.4), (5.0, 6.4), (-5.0, -6.4), (5.0, -6.4))):
        t.gem(t.tool, (x, y, -1.3), 0.9, GOLD, "corner", emissive=False, name=f"corner_{k}")
    return t.pulse([inlay], 0.4)


ARTEFACTS = {"celestial_hourglass": hourglass, "emperors_seal": emperors_seal, "mirror_of_souls": mirror_of_souls,
             "lotus_of_eternity": lotus_of_eternity, "eye_of_heaven": eye_of_heaven,
             "primordial_core": primordial_core, "book_of_fate": book_of_fate}


CATEGORIES = {
    "constellations": lambda: [build(f"constellation.{k}", "constellations", constellation(k)) for k in CONSTELLATIONS],
    "dao": lambda: [build(f"dao.{k}", "dao", dao(k)) for k in DAO],
    "bloodlines": lambda: [build(f"bloodline.{k}", "bloodlines", bloodline(k)) for k in BLOODLINES],
    "artefacts": lambda: [build(f"artefact.{k}", "artefacts", fn) for k, fn in ARTEFACTS.items()],
    "runes": lambda: [build(f"rune.{e}.{r}", "runes", rune(e, r)) for e in RUNE_INK for r in RARITY],
    "realms": lambda: ([build(f"realm.emblem.{k}", "realms", emblem(i, k, m, g)) for i, (k, m, g) in enumerate(REALM)]
                       + [build("realm.emblem.locked", "realms", locked_emblem)]),
    "mutations": lambda: [build(f"mutation.{k}", "mutations", mutation(k)) for k in MUTATIONS],
}

if __name__ == "__main__":
    cats = sys.argv[1:] or list(CATEGORIES)
    for c in cats:
        CATEGORIES[c]()
        print(f"{c}: done")
    write_registry()
