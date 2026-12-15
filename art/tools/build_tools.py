"""The Builder's axe and shovel, and the catalogue's model ids in tools.yml.

    py art/tools/build_tools.py             the /shop building axe and shovel (the older box kit)
    py art/tools/build_tools.py --config    points tools.yml and tool-looks.yml at ascending:tools/<theme>_<tool>

The tools of the 28 themes are sculpted elsewhere: pickaxes in art/pickaxes (build.py), hoes and fishing rods in
art/hoes_rods (make.py).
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


BUILDER = dict(key="builder", stem="Builder's", handle=DARKWOOD, head=JADE, accent=GOLD,
               gem=G("builder_gem", "F2FFF9", "C4FBE5", "84ECC6", "4FC9A0", "2A9A76"), style="wrapped", shape="pick",
               motifs=["gem", "cloud_scroll", "jade_crown"], glow=False)


def build_builder_tools():
    """The /shop building tools (Netherite, Efficiency XXV): one jade-and-gold look each, asset IDs
    tool.builder.<kind> in assets.yml."""
    for kind in ("axe", "shovel"):      # the pickaxe: art/pickaxes, the hoe: art/hoes_rods
        name = f"builder_{kind}"
        t = ToolBuilder(name, os.path.join(HERE, "builder"), kind=kind)
        handle(t, BUILDER, 4, kind)
        head(t, BUILDER, 4, kind)
        t.gem(t.tool, (0, HEAD_Y, -1.25), 0.9, BUILDER["gem"], "front_gem", emissive=False)
        t.finish(PACK, "ascending", f"tools/{name}")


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
    build_builder_tools()
