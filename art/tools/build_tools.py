"""The whole tool catalogue: 28 themes x (pickaxe, hoe, rod) x 5 tiers, as editable Blockbench models + item models.

    py art/tools/build_tools.py [theme ...]

Every theme (in tools.yml order, the progression from mortal bamboo to the Eternal Dao) has its own palette, handle,
head shape and motif; the five tiers of each tool evolve: I plain, II collar and pommel, III the theme's motif, IV a
second motif, wraps and a gem, V the motif's crown and (from the spiritual themes on) animated glow. Writes
art/tools/<theme>/<theme>_<tool>_<tier>.bbmodel and the pack's ascending:tools/<theme>_<tool>_<tier> item models;
rods also get their cast model. tools.yml points at ascending:tools/<theme>_<tool> and tool-looks.yml stages them.
"""
import math
import os
import pathlib
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = pathlib.Path(HERE).parents[1]
sys.path.insert(0, str(ROOT / "tools" / "objcubed"))
from setkit import Material, _c       # noqa: E402
from toolkit import ToolBuilder       # noqa: E402

PACK = ROOT / "resourcepack" / "pack"
sys.path.insert(0, HERE)
import hero_jade      # noqa: E402

HERO = {"jade": hero_jade}


def M(name, *hexes, accent=None):
    return Material(name, *(_c(h) for h in hexes), accent=_c(accent) if accent else None)


# shared materials
WOOD = M("wood", "E9C895", "D4AC72", "B98F56", "94703F", "634A27", accent="8A6538")
DARKWOOD = M("darkwood", "8C6A58", "6E5040", "553A2E", "3E2920", "261812")
BAMBOO = M("bamboo", "D7EFA0", "A9D670", "86BC52", "5F9238", "3C6222")
TWINE = M("twine", "7A6450", "5F4C3C", "4A3A2E", "362A21", "211913")
GOLD = M("gold", "FFF4C0", "F8DC78", "E2B84C", "B28C2E", "735A1A", accent="8A6A1E")
BRONZE = M("bronze", "F0CC8A", "D9A85E", "B9873F", "8C6229", "5A3D17", accent="6FB59E")
SILVER = M("silver", "FFFFFF", "E3E9F2", "C2CCDB", "94A1B6", "606C82", accent="7FA7C9")
STEEL = M("steel", "E6EAEE", "B9C0C8", "959DA8", "6C7480", "434952")
IRON = M("iron", "8E8A94", "6E6A74", "55515B", "3E3B43", "25232A")
LEATHER = M("leather", "C79A6A", "A87A4E", "8A5F3A", "6A4529", "432A18", accent="A9825A")
CLOTH_RED = M("red_cloth", "E26A55", "C44A39", "A2372A", "7A271E", "4D1712")
PAPER = M("paper", "FFFBEF", "F3EBD5", "E4D8B8", "C6B791", "958866", accent="B83A2A")
WHITE = M("white", "FFFFFF", "F4F6F8", "E2E6EC", "C3CAD3", "8F99A6")
BLACK = M("black", "5C5A66", "403E4A", "2C2A34", "1E1C24", "100F14")

# themes in tools.yml order: key, display stem, handle, head, accent, gem, handle style, head shape, motifs, glow
T = []


def theme(key, stem, handle, head, accent, gem, style, shape, motifs, glow=False):
    T.append(dict(key=key, stem=stem, handle=handle, head=head, accent=accent, gem=gem, style=style, shape=shape,
                  motifs=motifs, glow=glow))


LEAF = M("leaf", "B4E58F", "86C95E", "62A83E", "47842B", "2B5419")
PINK = M("blossom", "FFE3EE", "F7B9D3", "EB94BA", "CC6F98", "8E4466")
WILLOW = M("willow", "D2EDA8", "A8D47C", "84B65A", "5F8E3E", "3B5C24")
JADE = M("jade", "B9F5DC", "74D9B2", "3FAE8A", "2A8068", "16503F", accent="D7B85A")
LOTUS = M("lotus", "FFFFFF", "FBF2FA", "F0DDEF", "D7BCD9", "A988AE")
SKY = M("sky", "C9E8FF", "98CDF2", "6FB2E3", "508FC2", "326592")
CLOUD = M("cloud", "FFFFFF", "F7FAFF", "E9F1FB", "CDDBEE", "9DB0CC")
VIOLET = M("violet", "E6D4FF", "C3A3F5", "A07EE0", "7A58BE", "523588")
CINNABAR = M("cinnabar", "FF9A7A", "F06A48", "D24A2E", "A03420", "641E12")
EMERALD = M("emerald", "A8F5D8", "5EDCB0", "2EBD8E", "1F8F6A", "0F5A42")
STONE = M("stone", "C8CCC4", "A7ACA2", "888D83", "686D64", "454943", accent="7FA35A")
MIST = M("mist", "E6FFF6", "BFF5E4", "95E6CF", "6CC4AC", "448F7C")
MOONSTONE = M("moonstone", "FFFFFF", "EEF4FF", "CFDCFF", "A8B8F0", "7684C8")
METEOR = M("meteor", "8C8090", "6A5F70", "4E4555", "38303E", "201A25")
SAPPHIRE = M("sapphire", "C8D8FF", "88A8FF", "4F78F0", "3352C4", "1E3288")
ECLIPSE = M("eclipse", "7A62B8", "553E96", "3A2870", "271A4E", "140C2C")
IVORY = M("ivory", "FFFDF5", "F5EFDD", "E7DDC3", "CBBD9B", "9E8E6C")
FOX = M("fox", "FFE6EE", "FFC2D6", "F49ABC", "D27098", "984868")
STORM = M("storm", "B4BCCC", "8C96AA", "6C7689", "4E5668", "323848")
ICE = M("ice", "FFFFFF", "DDF6FF", "A9E4FB", "72C4EC", "3E93C4")
FLAME = M("flame", "FFFFE0", "FFE08A", "FFB04A", "F0702A", "B83A16")
STARSTEEL = M("starsteel", "E8FFFF", "A8F4F8", "5EDCE6", "2EAFC0", "16788A")
SUN = M("sun", "FFFFF0", "FFF1B8", "FFDC6E", "F0B53A", "B8801C")
DRAGON_JADE = M("dragon_jade", "C4F5DE", "86DDB8", "52BE92", "36926E", "1E5F47")
VOID = M("void", "5E5478", "40385A", "2C2640", "1E1A2C", "100E18")
DAO = M("dao", "FFFFFF", "F6F5F2", "E7E5DF", "C9C6BC", "97948A")


def G(name, *h):      # a glowing gem material
    return M(name, *h)


theme("bamboo", "Bamboo", BAMBOO, WOOD, TWINE, None, "bamboo", "pick", ["leaf", "leaves", "leaf_crown"])
theme("peach_blossom", "Peach Blossom", DARKWOOD, PINK, GOLD, None, "plain", "pick", ["blossom", "blossoms", "blossom_crown"])
theme("willow", "Willow", DARKWOOD, WILLOW, TWINE, None, "wrapped", "pick", ["strands", "strands2", "willow_crown"])
theme("jade", "Jade", DARKWOOD, JADE, GOLD, G("jade_glow", "F2FFF9", "C4FBE5", "84ECC6", "4FC9A0", "2A9A76"),
      "wrapped", "pick", ["gem", "cloud_scroll", "jade_crown"])
theme("lotus", "Lotus", WHITE, LOTUS, GOLD, G("lotus_glow", "FFFFFF", "FFF2FA", "F7C9E6", "E09CC8", "A86A90"),
      "plain", "pick", ["lotus", "lotus2", "lotus_crown"])
theme("azure_cloud", "Azure Cloud", SILVER, SKY, CLOUD, G("sky_glow", "FFFFFF", "DDF5FF", "A8E2FF", "6FC2F2", "3E8FCB"),
      "wrapped", "pick", ["clouds", "clouds2", "cloud_crown"])
theme("golden_crane", "Golden Crane", DARKWOOD, GOLD, CLOTH_RED, G("crane_glow", "FFFFFF", "FFF6DC", "FFE6A6", "F2C668",
      "C08F34"), "wrapped", "pick", ["wings", "wings2", "crane_crown"])
theme("violet_qi", "Violet Qi", BLACK, VIOLET, SILVER, G("qi_glow", "FFFFFF", "F0E2FF", "D4B4FF", "AE84F2", "7C54C4"),
      "wrapped", "pick", ["crystals", "crystals2", "crystal_crown"], glow=True)
theme("cinnabar", "Cinnabar", BLACK, CINNABAR, GOLD, FLAME, "wrapped", "pick", ["flames", "flames2", "flame_crown"], glow=True)
theme("emerald_serpent", "Emerald Serpent", DARKWOOD, EMERALD, GOLD, G("serpent_eye", "FFFFE0", "FFF08A", "FFD23C",
      "F09A1E", "B05C0E"), "coil", "pick", ["fangs", "serpent", "serpent_crown"], glow=True)
theme("bronze_talisman", "Bronze Talisman", DARKWOOD, BRONZE, PAPER, G("talisman_glow", "FFF8E8", "FFE7B0", "FFCF73",
      "E6A63F", "A9731C"), "wrapped", "pick", ["talisman", "talismans", "talisman_crown"], glow=True)
theme("mountain_spirit", "Mountain Spirit", DARKWOOD, STONE, LEAF, G("spirit_glow", "F2FFF0", "D0FBC8", "9EEC8E", "6CC95C",
      "3E9A32"), "wrapped", "pick", ["rock", "moss", "peak_crown"], glow=True)
theme("mistveil", "Mistveil", SILVER, MIST, CLOUD, G("mist_glow", "F0FFFB", "C8FBEE", "8CEEDA", "56CBB4", "2E9A86"),
      "wrapped", "pick", ["wisps", "wisps2", "mist_crown"], glow=True)
theme("gale_sword", "Gale Sword", BLACK, STEEL, SKY, G("gale_glow", "F4FFFF", "C8FBFF", "8CEEF7", "56CBE0", "2E98B5"),
      "wrapped", "blade", ["fins", "fins2", "gale_crown"], glow=True)
theme("silver_moon", "Silver Moon", SILVER, MOONSTONE, SILVER, G("moon_glow", "FFFFFF", "EEF4FF", "CFDCFF", "A8B8F0", "7684C8"),
      "plain", "crescent", ["crescent", "crescent2", "moon_crown"], glow=True)
theme("meteor_iron", "Meteor Iron", IRON, METEOR, BRONZE, G("meteor_core", "FFF6D6", "FFD99A", "FFAA5E", "F07A3E", "B84C24"),
      "wrapped", "pick", ["meteor", "meteor2", "meteor_crown"], glow=True)
theme("azure_sky", "Azure Sky", SILVER, SAPPHIRE, GOLD, G("sapphire_glow", "FFFFFF", "DDE8FF", "A8C0FF", "6F8FF2", "3E5CC4"),
      "wrapped", "pick", ["sky_wings", "sky_wings2", "sky_crown"], glow=True)
theme("eclipse", "Eclipse", BLACK, ECLIPSE, SILVER, G("eclipse_glow", "FFFFFF", "EEE0FF", "CDB0FF", "A47CF2", "7048C8"),
      "wrapped", "pick", ["eclipse_disc", "eclipse_ring", "eclipse_crown"], glow=True)
theme("qilin_horn", "Qilin Horn", DARKWOOD, IVORY, GOLD, G("qilin_glow", "FFFFFF", "FFFCE0", "FFF1A8", "F7D66A", "D9A834"),
      "wrapped", "horn", ["horns", "horns2", "qilin_crown"], glow=True)
theme("spirit_fox", "Spirit Fox", DARKWOOD, FOX, GOLD, G("fox_glow", "FFFFFF", "FFE6F0", "FFB8D4", "F087B0", "C05A84"),
      "wrapped", "pick", ["tail", "tails", "fox_crown"], glow=True)
theme("thundercloud", "Thundercloud", BLACK, STORM, GOLD, G("bolt", "FFFFFF", "FFFBD0", "FFEE7A", "F7CF3A", "C79A12"),
      "wrapped", "pick", ["bolt", "storm", "thunder_crown"], glow=True)
theme("frostsoul", "Frostsoul", SILVER, ICE, WHITE, G("frost_glow", "FFFFFF", "E6FBFF", "B4EEFF", "7DD4F5", "44A2D6"),
      "plain", "pick", ["shards", "shards2", "frost_crown"], glow=True)
theme("phoenix_flame", "Phoenix Flame", BLACK, CINNABAR, GOLD, FLAME, "wrapped", "pick",
      ["feathers", "feathers2", "phoenix_crown"], glow=True)
theme("starsteel", "Starsteel", BLACK, STARSTEEL, SILVER, G("star", "FFFFFF", "FFFDE8", "FFF3B8", "F5D97A", "C9A646"),
      "wrapped", "pick", ["stars", "stars2", "star_crown"], glow=True)
theme("heavenly_sun", "Heavenly Sun", GOLD, SUN, CLOTH_RED, SUN, "plain", "pick", ["sun", "sun2", "sun_crown"], glow=True)
theme("jade_dragon", "Jade Dragon", DARKWOOD, DRAGON_JADE, GOLD, G("dragon_pearl", "FFFFFF", "FFF0E8", "FFD0B8", "F79A7A",
      "C2594A"), "coil", "pick", ["dragon", "dragon2", "dragon_crown"], glow=True)
theme("celestial_void", "Celestial Void", BLACK, VOID, VIOLET, G("void_glow", "E6FFFB", "A8F7EC", "5FE3D2", "2FB9AA",
      "16857A"), "wrapped", "pick", ["void_ring", "void_shards", "void_crown"], glow=True)
theme("eternal_dao", "Eternal Dao", BLACK, DAO, GOLD, G("dao_glow", "FFFFFF", "FFF8E0", "FFEBA8", "F5CE5E", "C2962C"),
      "wrapped", "pick", ["taiji", "bagua", "dao_crown"], glow=True)

HEAD_Y = 5.2          # centre of a pick/hoe head


# ---------------------------------------------------------------------- parts
def handle(t, th, tier, kind):
    top = 4.2 if kind != "rod" else -2.6
    h, st = th["handle"], th["style"]
    t.add(t.tool, (-0.7, -8.0, -0.7), (0.7, top, 0.7), h, "handle", detail="groove" if st == "bamboo" else None)
    if st == "bamboo":
        for y in (-5.0, -1.5, 2.0):
            t.add(t.tool, (-0.85, y, -0.85), (0.85, y + 0.45, 0.85), TWINE if tier >= 2 else h, "node",
                  name=f"node_{y:+.0f}")
    if st in ("wrapped", "coil") and tier >= 2 or tier >= 4:
        t.add(t.tool, (-0.85, -7.6, -0.85), (0.85, -3.4, 0.85), LEATHER if st != "coil" else th["accent"], "grip",
              detail="stitch")
    if tier >= 2:
        t.add(t.tool, (-0.95, -8.9, -0.95), (0.95, -7.7, 0.95), th["accent"] if th["accent"] is not PAPER else GOLD,
              "pommel")
    if tier >= 5 and th["gem"] is not None:
        t.gem(t.tool, (0, -9.4, 0), 1.0, th["gem"], "pommel_gem", emissive=th["glow"])
    if st == "coil" and tier >= 3:
        for k in range(6):
            a = 60 * k
            y = -2.6 + 0.9 * k
            x, z = 0.95 * math.cos(math.radians(a)), 0.95 * math.sin(math.radians(a))
            t.add(t.tool, (x - 0.45, y - 0.35, z - 0.45), (x + 0.45, y + 0.35, z + 0.45), th["head"], "coil",
                  rot=(0, -a, 20), origin=(x, y, z), detail="scales", name=f"coil_{k}")


def head(t, th, tier, kind):
    hm, am, shape = th["head"], th["accent"], th["shape"]
    y = HEAD_Y
    big = 1.0 + 0.07 * (tier - 1)
    edge = am if am not in (PAPER, TWINE) else GOLD
    t.add(t.tool, (-1.25 * big, y - 1.3, -1.15), (1.25 * big, y + 1.4, 1.15), hm, "head_core",
          trim=edge if tier >= 3 else None, detail="engrave" if tier >= 2 else None)
    if tier >= 2:
        t.add(t.tool, (-1.05, y - 2.0, -1.05), (1.05, y - 1.2, 1.05), edge, "collar")
    if shape == "blade":
        for side in ((1, -1) if kind == "pickaxe" else (-1,)):
            L = (4.8 if kind == "pickaxe" else 3.8) * big
            x0, x1 = (1.0, 1.0 + L) if side > 0 else (-1.0 - L, -1.0)
            t.add(t.tool, (x0, y - 0.6, -0.35), (x1, y + 1.8, 0.35), hm, "blade_arm", rot=(0, 0, -8 * side),
                  origin=(side * 1.0, y, 0), detail="sheen", trim=edge, name=f"blade_arm_{side:+d}")
            tx = (x1 if side > 0 else x0)
            t.add(t.tool, (tx - 0.6, y - 0.2, -0.3), (tx + 0.6, y + 1.4, 0.3), edge, "blade_point",
                  rot=(0, 0, 45), origin=(tx, y + 0.6, 0), name=f"blade_point_{side:+d}")
        return
    curve = 1.0 if shape != "crescent" else 1.8
    if kind == "pickaxe":
        for side in (1, -1):
            sx, sy = side * 1.1 * big, y + 0.1
            segs = ((2.3, 1.6, 1.3, 5), (2.0, 1.15, 1.0, 16), (1.7, 0.75, 0.75, 34))
            for k, (ln, h, d, ang) in enumerate(segs):
                ln *= big
                a = ang * curve
                x0, x1 = (sx, sx + ln) if side > 0 else (sx - ln, sx)
                mat = edge if (k == 2 and tier >= 4) else hm
                t.add(t.tool, (x0, sy - h / 2, -d / 2), (x1, sy + h / 2, d / 2), mat, f"pick_seg{k}",
                      rot=(0, 0, -side * a), origin=(sx, sy, 0), detail="engrave" if (k == 0 and tier >= 3) else None,
                      name=f"pick_seg_{side:+d}_{k}")
                sx += side * ln * math.cos(math.radians(a)) * 0.92
                sy -= ln * math.sin(math.radians(a)) * 0.92
            if shape == "horn" and tier >= 3:
                t.add(t.tool, (sx - 0.35, sy, -0.35), (sx + 0.35, sy + 2.6, 0.35), IVORY, "horn_spike",
                      rot=(0, 0, -side * 24), origin=(sx, sy, 0), detail="groove", name=f"horn_spike_{side:+d}")
    elif kind == "axe":
        # a broad, slightly bearded blade to +x and a short spike to -x
        t.add(t.tool, (1.0, y - 2.6, -0.4), (4.4 * big, y + 2.4, 0.4), hm, "axe_blade", rot=(0, 0, 6), origin=(1.0, y, 0),
              detail="sheen", trim=edge)
        t.add(t.tool, (4.1 * big, y - 2.9, -0.3), (4.8 * big, y + 2.7, 0.3), edge, "axe_edge", rot=(0, 0, 6),
              origin=(1.0, y, 0))
        t.add(t.tool, (-2.8, y - 0.4, -0.4), (-1.0, y + 0.6, 0.4), hm, "axe_spike", rot=(0, 0, -14), origin=(-1.0, y, 0))
    elif kind == "shovel":
        # a spade on top of the handle
        t.add(t.tool, (-1.7, y + 0.4, -0.35), (1.7, y + 5.0, 0.35), hm, "spade", detail="sheen", trim=edge)
        t.add(t.tool, (-1.2, y + 4.0, -0.3), (1.2, y + 6.4, 0.3), hm, "spade_tip", rot=(0, 0, 45), origin=(0, y + 5.0, 0))
    else:
        # hoe: a short arm to -x and a broad blade hanging from its end (the vanilla hoe's L)
        L = 2.6 * big
        t.add(t.tool, (-1.0 - L, y - 0.6, -0.6), (-1.0, y + 0.8, 0.6), hm, "hoe_arm", rot=(0, 0, 4), origin=(-1.0, y, 0),
              detail="engrave" if tier >= 3 else None)
        bx = -1.0 - L + 0.2
        t.add(t.tool, (bx - 1.6 * big, y - 3.2 * big, -0.4), (bx + 0.9, y + 0.8, 0.4), hm, "hoe_blade",
              rot=(0, 0, -10), origin=(bx, y + 0.6, 0), detail="sheen", trim=edge if tier >= 4 else None)
        t.add(t.tool, (bx - 1.7 * big, y - 3.5 * big, -0.3), (bx + 0.9, y - 3.0 * big, 0.3),
              edge if tier >= 2 else hm, "hoe_edge", rot=(0, 0, -10), origin=(bx, y + 0.6, 0))
        if shape == "horn" and tier >= 3:
            t.add(t.tool, (0.9, y, -0.35), (1.6, y + 2.6, 0.35), IVORY, "horn_spike", rot=(0, 0, -20),
                  origin=(1.2, y, 0), detail="groove")


def rod(t, th, tier):
    hm, am = th["head"], th["accent"]
    # shaft in three tapering sections up to the tip at y = 14
    for k, (y0, y1, w) in enumerate(((-2.8, 4.0, 0.55), (4.0, 9.6, 0.45), (9.6, 14.0, 0.35))):
        t.add(t.tool, (-w, y0, -w), (w, y1, w), th["handle"] if k == 0 else hm, f"shaft{k}",
              detail="groove" if th["style"] == "bamboo" else None)
    t.cylinder(t.tool, (1.2, -5.0, 0), 0.9 + 0.1 * (tier >= 3), 1.0, am if am is not PAPER else GOLD, "reel", axis="x")
    t.add(t.tool, (0.6, -5.3, -0.2), (1.0, -4.7, 0.2), STEEL, "reel_arm")
    for k, y in enumerate((1.6, 6.6, 11.4)[: 1 + min(2, tier - 1)]):
        t.add(t.tool, (0.3, y, -0.25), (1.0, y + 0.45, 0.25), am if am is not PAPER else GOLD, "guide",
              name=f"guide_{k}")
    # the hanging line and hook (left out of the cast model)
    t.add(t.tool, (1.0, 3.4, -0.06), (1.12, 13.8, 0.06), WHITE, "line")
    t.add(t.tool, (0.7, 2.6, -0.1), (1.4, 3.5, 0.1), STEEL, "line_hook")


# ---------------------------------------------------------------------- motifs
def motif(t, th, name, kind, at):
    """Theme ornaments. `at` = (x, y, z) anchor: the head centre (or the rod tip)."""
    x, y, z = at
    gem, glow = th["gem"], th["glow"]
    hm, am = th["head"], th["accent"]
    add = t.add
    if name in ("leaf", "leaves", "leaf_crown"):
        n = {"leaf": 1, "leaves": 2, "leaf_crown": 4}[name]
        for k in range(n):
            a = -30 + 60 * k / max(1, n - 1) if n > 1 else 0
            add(t.tool, (x - 0.6, y + 0.8, z - 0.12), (x + 0.6, y + 3.6, z + 0.12), LEAF, "leaf", rot=(0, 0, a),
                origin=(x, y + 0.8, z), detail="groove", name=f"leaf_{name}_{k}")
    elif name in ("blossom", "blossoms", "blossom_crown"):
        pts = {"blossom": [(0, 0)], "blossoms": [(-1.4, 0.6), (1.4, 0.6)], "blossom_crown": [(0, 1.8), (-1.8, 0.6), (1.8, 0.6)]}[name]
        for k, (dx, dy) in enumerate(pts):
            for p in range(5):
                a = 90 + 72 * p
                px, py = x + dx + 0.7 * math.cos(math.radians(a)), y + dy + 0.7 * math.sin(math.radians(a))
                add(t.tool, (px - 0.45, py - 0.45, z - 1.3), (px + 0.45, py + 0.45, z - 1.05), PINK, "petal",
                    rot=(0, 0, a - 45), origin=(px, py, z - 1.2), name=f"petal_{name}_{k}_{p}")
            t.gem(t.tool, (x + dx, y + dy, z - 1.3), 0.55, gem or GOLD, "blossom_heart", emissive=False,
                  name=f"blossom_heart_{name}_{k}")
    elif name in ("strands", "strands2", "willow_crown"):
        n = {"strands": 2, "strands2": 4, "willow_crown": 6}[name]
        for k in range(n):
            sx = x - 1.6 + 3.2 * k / max(1, n - 1)
            add(t.tool, (sx - 0.15, y - 4.0 - 0.5 * (k % 2), z + 0.6), (sx + 0.15, y - 0.8, z + 0.9), WILLOW, "strand",
                name=f"strand_{name}_{k}")
            add(t.tool, (sx - 0.4, y - 4.6 - 0.5 * (k % 2), z + 0.55), (sx + 0.4, y - 3.6 - 0.5 * (k % 2), z + 0.95), LEAF,
                "strand_leaf", rot=(0, 0, 45), origin=(sx, y - 4.1, z + 0.75), name=f"strand_leaf_{name}_{k}")
    elif name in ("gem", "lotus", "lotus2", "talisman", "rock", "meteor", "eclipse_disc", "sun", "taiji", "bolt",
                  "dragon", "crescent", "clouds", "wings", "crystals", "flames", "fangs", "wisps", "fins", "sky_wings",
                  "horns", "tail", "shards", "feathers", "stars", "void_ring"):
        base_motif(t, th, name, at)
    else:
        crown_motif(t, th, name, at)


def base_motif(t, th, name, at):
    x, y, z = at
    gem, glow = th["gem"], th["glow"]
    hm, am = th["head"], th["accent"]
    add = t.add
    if gem is not None and name not in ("rock", "talisman", "clouds", "wings", "fins", "tail", "wisps"):
        t.gem(t.tool, (x, y, z - 1.25), 0.95, gem, "front_gem", emissive=glow)
    if name == "lotus" or name == "lotus2":
        t.lotus(t.tool, (x, y - 1.8, z), 6 if name == "lotus" else 8, 1.6, 1.1, 50, LOTUS, "lotus_petal",
                alt=PINK, radius=1.0)
    elif name == "talisman":
        for k, dx in enumerate((-0.8, 0.8)):
            add(t.tool, (x + dx - 0.45, y - 4.6, z - 1.25), (x + dx + 0.45, y - 1.6, z - 1.1), PAPER, "talisman",
                rot=(0, 0, 6 - 12 * k), origin=(x + dx, y - 1.6, z - 1.2), detail="talisman", name=f"talisman_{k}")
    elif name == "rock":
        add(t.tool, (x - 1.5, y + 1.0, z - 1.2), (x + 1.4, y + 2.6, z + 1.3), STONE, "rock", rot=(10, 20, 12),
            origin=(x, y + 1.8, z), detail="patina")
    elif name == "meteor":
        add(t.tool, (x - 1.4, y + 0.9, z - 1.3), (x + 1.4, y + 3.0, z + 1.3), METEOR, "meteor_rock", rot=(18, 30, 10),
            origin=(x, y + 2.0, z))
    elif name == "eclipse_disc":
        t.disc(t.tool, (x, y + 0.2, z - 1.15), 1.9, 0.3, ECLIPSE, "eclipse_disc", steps=3)
    elif name == "sun":
        for k in range(8):
            a = 45 * k
            px, py = x + 2.2 * math.cos(math.radians(a)), y + 2.2 * math.sin(math.radians(a))
            add(t.tool, (px - 0.7, py - 0.2, z - 1.2), (px + 0.7, py + 0.2, z - 1.0), SUN, "sun_ray", rot=(0, 0, a),
                origin=(px, py, z - 1.1), emissive=True, name=f"sun_ray_{k}")
    elif name == "taiji":
        t.disc(t.tool, (x, y + 0.1, z - 1.15), 1.8, 0.3, DAO, "taiji_white", steps=3)
        t.disc(t.tool, (x - 0.5, y + 0.1, z - 1.3), 1.0, 0.3, BLACK, "taiji_black", steps=2)
    elif name == "bolt":
        for k, (dx, dy, a) in enumerate(((0.3, 2.6, -30), (-0.3, 3.8, 30), (0.4, 5.0, -30))):
            add(t.tool, (x + dx - 0.25, y + dy - 0.8, z - 0.2), (x + dx + 0.25, y + dy + 0.6, z + 0.2), gem, "bolt",
                rot=(0, 0, a), origin=(x + dx, y + dy, z), emissive=True, name=f"bolt_{k}")
    elif name == "dragon":
        add(t.tool, (x - 1.0, y - 0.6, z - 3.4), (x + 1.0, y + 0.8, z - 1.1), hm, "dragon_snout", detail="scales")
        for dx in (-0.8, 0.8):
            add(t.tool, (x + dx - 0.25, y + 1.0, z - 1.4), (x + dx + 0.25, y + 3.2, z - 0.9), GOLD, "dragon_horn",
                rot=(-30, 0, dx * 18), origin=(x + dx, y + 1.0, z - 1.1), name=f"dragon_horn_{dx:+.1f}")
    elif name == "crescent":
        t.crescent(t.tool, (x, y + 1.4, z), 2.6, 0.9, 0.5, MOONSTONE, "crescent", start=200, end=340, segs=5)
    elif name == "clouds":
        for dx in (-3.6, 3.6):
            t.cloud(t.tool, (x + dx, y + 0.4, z), 1.8, CLOUD, "cloud", parts=3, name=f"cloud_{dx:+.0f}")
    elif name == "wings":
        for side in (1, -1):
            add(t.tool, (x + side * 1.2 - 0.4, y + 0.6, z - 0.15), (x + side * 1.2 + 0.4, y + 4.0, z + 0.15), GOLD,
                "wing", rot=(0, 0, -side * 38), origin=(x + side * 1.2, y + 0.6, z), trim=WHITE, name=f"wing_{side:+d}")
    elif name == "crystals":
        for k, a in enumerate((-24, 0, 24)):
            add(t.tool, (x - 0.45, y + 1.0, z - 0.45), (x + 0.45, y + 3.4 + (k == 1), z + 0.45), gem, "crystal",
                rot=(0, 45, a), origin=(x, y + 1.0, z), detail="facet", emissive=True, name=f"crystal_{k}")
    elif name == "flames":
        for k, a in enumerate((-22, 0, 22)):
            add(t.tool, (x - 0.5, y + 1.0, z - 0.3), (x + 0.5, y + 3.0 + (k == 1), z + 0.3), FLAME, "flame",
                rot=(0, 0, a), origin=(x, y + 1.0, z), emissive=True, name=f"flame_{k}")
    elif name == "fangs":
        for dx in (-0.6, 0.6):
            add(t.tool, (x + dx - 0.2, y - 2.6, z - 1.3), (x + dx + 0.2, y - 1.2, z - 0.9), IVORY, "fang",
                name=f"fang_{dx:+.1f}")
    elif name == "wisps":
        for k, (dx, dy) in enumerate(((-2.6, 1.6), (2.4, 2.2))):
            t.cloud(t.tool, (x + dx, y + dy, z + 0.6), 1.2, MIST, "wisp", parts=3, name=f"wisp_{k}")
    elif name in ("fins", "sky_wings"):
        mat = SKY if name == "fins" else SAPPHIRE
        for side in (1, -1):
            add(t.tool, (x - 0.15, y + 0.4, z), (x + 0.15, y + 1.6, z + 3.6), mat, "fin", rot=(-10, side * 30, 0),
                origin=(x, y + 1.0, z), trim=SILVER, name=f"fin_{side:+d}")
    elif name == "horns":
        add(t.tool, (x - 0.4, y + 1.0, z - 0.4), (x + 0.4, y + 4.0, z + 0.4), IVORY, "horn", detail="groove")
    elif name == "tail":
        t.cloud(t.tool, (x + 1.6, y - 3.4, z + 0.8), 1.8, FOX, "fox_tail", parts=3)
    elif name == "shards":
        for k, a in enumerate((-30, 30)):
            add(t.tool, (x - 0.4, y + 1.0, z - 0.4), (x + 0.4, y + 3.6, z + 0.4), ICE, "shard", rot=(0, 45, a),
                origin=(x, y + 1.0, z), detail="facet", emissive=True, name=f"shard_{k}")
    elif name == "feathers":
        for k, a in enumerate((-30, 0, 30)):
            add(t.tool, (x - 0.5, y + 1.0, z - 0.2), (x + 0.5, y + 4.2, z + 0.2), CINNABAR, "feather",
                rot=(0, 0, a), origin=(x, y + 1.0, z), name=f"feather_{k}")
            add(t.tool, (x - 0.3, y + 4.0, z - 0.18), (x + 0.3, y + 5.0, z + 0.18), FLAME, "feather_flame",
                rot=(0, 0, a), origin=(x, y + 1.0, z), emissive=True, name=f"feather_flame_{k}")
    elif name == "stars":
        for k, (dx, dy) in enumerate(((-2.4, 2.4), (2.2, 2.8), (0, 3.6))):
            for r in (0, 90):
                add(t.tool, (x + dx - 0.6, y + dy - 0.15, z - 0.15), (x + dx + 0.6, y + dy + 0.15, z + 0.15), gem,
                    "star", rot=(0, 0, r), origin=(x + dx, y + dy, z), emissive=True, name=f"star_{k}_{r}")
    elif name == "void_ring":
        t.crescent(t.tool, (x, y, z), 3.0, 0.5, 0.4, VIOLET, "void_ring", start=0, end=360, segs=10)


def crown_motif(t, th, name, at):
    """Second and third motif levels: the theme grows (more of its ornament plus a crown piece)."""
    x, y, z = at
    gem, glow = th["gem"], th["glow"]
    base = {"cloud_scroll": "gem", "jade_crown": "crystals", "lotus_crown": "lotus2", "clouds2": "clouds",
            "cloud_crown": "clouds", "wings2": "wings", "crane_crown": "wings", "crystals2": "crystals",
            "crystal_crown": "crystals", "flames2": "flames", "flame_crown": "flames", "serpent": "fangs",
            "serpent_crown": "fangs", "talismans": "talisman", "talisman_crown": "talisman", "moss": "rock",
            "peak_crown": "rock", "wisps2": "wisps", "mist_crown": "wisps", "fins2": "fins", "gale_crown": "fins",
            "crescent2": "crescent", "moon_crown": "crescent", "meteor2": "meteor", "meteor_crown": "meteor",
            "sky_wings2": "sky_wings", "sky_crown": "sky_wings", "eclipse_ring": "eclipse_disc",
            "eclipse_crown": "eclipse_disc", "horns2": "horns", "qilin_crown": "horns", "tails": "tail",
            "fox_crown": "tail", "storm": "bolt", "thunder_crown": "bolt", "shards2": "shards", "frost_crown": "shards",
            "feathers2": "feathers", "phoenix_crown": "feathers", "stars2": "stars", "star_crown": "stars",
            "sun2": "sun", "sun_crown": "sun", "dragon2": "dragon", "dragon_crown": "dragon",
            "void_shards": "void_ring", "void_crown": "void_ring", "bagua": "taiji", "dao_crown": "taiji",
            "leaf_crown": "leaves", "willow_crown": "strands2", "blossom_crown": "blossoms"}.get(name)
    if base:
        base_motif(t, th, base, at)
    crown = name.endswith("_crown")
    if crown or name in ("cloud_scroll", "talismans", "moss", "storm", "bagua", "eclipse_ring", "serpent", "tails",
                         "void_shards", "dragon2"):
        # a crown piece above the head: a mount and a rising finial (glowing for the spiritual themes)
        t.add(t.tool, (x - 0.8, y + 1.25, z - 0.8), (x + 0.8, y + 2.0, z + 0.8), GOLD, "crown_mount")
        if crown:
            mat = gem if gem is not None else GOLD
            t.add(t.tool, (x - 0.35, y + 2.0, z - 0.35), (x + 0.35, y + 4.8, z + 0.35), GOLD, "crown_spire")
            t.gem(t.tool, (x, y + 5.4, z), 1.2, mat, "crown_gem", rot=(45, 45, 0), emissive=glow)
        if name == "eclipse_ring":
            t.crescent(t.tool, (x, y + 0.2, z - 0.9), 2.4, 0.4, 0.3, SILVER, "eclipse_ring", start=0, end=360, segs=8)
        if name == "bagua":
            for k in range(8):
                a = 45 * k
                px, py = x + 2.6 * math.cos(math.radians(a)), y + 0.1 + 2.6 * math.sin(math.radians(a))
                t.add(t.tool, (px - 0.5, py - 0.3, z - 1.25), (px + 0.5, py + 0.3, z - 1.05), GOLD, "bagua",
                      rot=(0, 0, a + 90), origin=(px, py, z - 1.15), name=f"bagua_{k}")
        if name in ("void_shards",):
            for k, a in enumerate((-40, 40)):
                t.add(t.tool, (x - 0.35, y + 1.6, z - 0.35), (x + 0.35, y + 4.0, z + 0.35), VOID, "void_shard",
                      rot=(0, 45, a), origin=(x, y + 1.6, z), detail="facet", name=f"void_shard_{k}")


def build(th, kind, tier):
    name = f"{th['key']}_{kind}_{tier}"
    t = ToolBuilder(name, os.path.join(HERE, th["key"]), kind=kind)
    if th["key"] in HERO:      # hand-designed collections (painter v2) replace the generic recipe
        anim = HERO[th["key"]].build(t, kind, tier)
        return t.finish(PACK, "ascending", f"tools/{name}", animation=anim[0] if anim else None,
                        frames=anim[1] if anim else 0, cast_hide=("line",))
    handle(t, th, tier, kind)
    if kind == "rod":
        rod(t, th, tier)
        at = (0, 14.2, 0)
    else:
        head(t, th, tier, kind)
        at = (0, HEAD_Y, 0)
    levels = {1: 0, 2: 0, 3: 1, 4: 2, 5: 3}[tier]
    if levels:      # each motif level includes the one below it (crown_motif maps a level to its base ornament)
        motif(t, th, th["motifs"][levels - 1], kind, at if kind != "rod" else (0, 13.0, 0))
    if tier >= 4 and th["style"] != "bamboo":
        for k, yy in enumerate((-2.2, 0.6)):
            t.add(t.tool, (-0.85, yy, -0.85), (0.85, yy + 0.5, 0.85), GOLD if tier == 5 else th["accent"]
                  if th["accent"] is not PAPER else GOLD, "wrap_band", name=f"wrap_band_{k}")
    anim = None
    if tier == 5 and th["glow"]:
        anim = t.pulse([m for m in (th["gem"], SUN, FLAME, ICE) if m is not None], 0.5,
                       glint=["crown_spire", "crown_mount", "collar", "pick_seg0", "hoe_blade"])
    elif tier >= 4 and th["gem"] is not None:
        anim = t.pulse([th["gem"]], 0.35)
    path = f"tools/{name}"
    return t.finish(PACK, "ascending", path, animation=anim[0] if anim else None, frames=anim[1] if anim else 0,
                    cast_hide=("line",))


BUILDER = dict(key="builder", stem="Builder's", handle=DARKWOOD, head=JADE, accent=GOLD,
               gem=G("builder_gem", "F2FFF9", "C4FBE5", "84ECC6", "4FC9A0", "2A9A76"), style="wrapped", shape="pick",
               motifs=["gem", "cloud_scroll", "jade_crown"], glow=False)


def build_builder_tools():
    """The /shop building tools (Netherite, Efficiency XXV): one jade-and-gold look each, asset IDs
    tool.builder.<kind> in assets.yml."""
    for kind in ("axe", "shovel", "hoe"):      # the pickaxe: art/pickaxes
        name = f"builder_{kind}"
        t = ToolBuilder(name, os.path.join(HERE, "builder"), kind=kind)
        handle(t, BUILDER, 4, kind)
        head(t, BUILDER, 4, kind)
        t.gem(t.tool, (0, HEAD_Y, -1.25), 0.9, BUILDER["gem"], "front_gem", emissive=False)
        t.finish(PACK, "ascending", f"tools/{name}")


def base_items(only=()):
    """The tier-less item ids tools.yml names (ascending:tools/<theme>_<tool>) show tier 1."""
    for th in T:
        if only and th["key"] not in only:
            continue
        for kind in ("hoe", "rod"):                # pickaxes: art/pickaxes/build.py
            src = PACK / "assets" / "ascending" / "items" / "tools" / f"{th['key']}_{kind}_1.json"
            dst = PACK / "assets" / "ascending" / "items" / "tools" / f"{th['key']}_{kind}.json"
            dst.write_text(src.read_text(encoding="utf-8"), encoding="utf-8")


def configure():
    """Points tools.yml's 84 entries (in order) at ascending:tools/<theme>_<tool> and stages them in tool-looks.yml.
    Only `model` values change; names, colours, materials and every price and multiplier stay."""
    import re
    res = ROOT / "src" / "main" / "resources"
    ty = (res / "tools.yml").read_text(encoding="utf-8")
    out, section, idx = [], None, 0
    for line in ty.splitlines():
        m = re.match(r"^(pickaxe|hoe|rod):\s*$", line)
        if m:
            section, idx = m.group(1), 0
        elif section and line.startswith("  - {name:"):
            key = T[idx]["key"]
            line = re.sub(r'model: "[^"]+"', f'model: "ascending:tools/{key}_{section}"', line)
            idx += 1
        elif line and not line.startswith(" "):
            section = None
        out.append(line)
    text = "\n".join(out) + "\n"
    m = re.search(r"^version: (\d+)", text, re.M)
    if 'ascending:tools/' not in ty:
        text = text[:m.start()] + f"version: {int(m.group(1)) + 1}" + text[m.end():]
    (res / "tools.yml").write_text(text, encoding="utf-8")
    looks = (res / "tool-looks.yml").read_text(encoding="utf-8")
    add = [f'  - "ascending:tools/{th["key"]}_{k}"' for k in ("pickaxe", "hoe", "rod") for th in T]
    missing = [a for a in add if a not in looks]
    if missing:
        looks = looks.rstrip() + "\n# AscendingGens 3D tools (art/tools/build_tools.py): ascending:tools/<theme>_<tool> -> _<tier>\n" \
            + "\n".join(missing) + "\n"
        (res / "tool-looks.yml").write_text(looks, encoding="utf-8")
    print(f"tools.yml: {sum(1 for l in text.splitlines() if 'ascending:tools/' in l)} entries; tool-looks: +{len(missing)}")


if __name__ == "__main__":
    if "--config" in sys.argv:
        configure()
        sys.exit(0)
    only = sys.argv[1:]
    n = 0
    for th in T:
        if only and th["key"] not in only:
            continue
        for kind in ("hoe", "rod"):        # pickaxes are sculpted by art/pickaxes/build.py
            for tier in range(1, 6):
                build(th, kind, tier)
                n += 1
    base_items(only)
    if not only or "builder" in only:
        build_builder_tools()
    print(f"built {n} tools")
