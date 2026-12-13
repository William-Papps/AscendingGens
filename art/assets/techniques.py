"""Spiritual techniques: the animation props and menu icons of every technique (technique.<id>.<part> in assets.yml).

    py art/assets/techniques.py

Props (core, palm, blade, petal, head / body / tail, wolf, flower, jade, phoenix, sword, seal, taiji) are what the
technique choreographies (technique/bukkit/fx) show as item displays. Icons are medallions in the technique's school
colour (spiritual: gold and violet, pickaxe: azure, hoe: jade, rod: teal) with the technique's emblem on the front.
Sources in art/assets/techniques/.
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
import forge                                     # noqa: E402
import props as P                                # noqa: E402
from props import Sub, tone, GOLD, SILVER, JADE, WHITE_JADE, RED, GLOW, PAPER, DARKWOOD, BRONZE, STONE  # noqa: E402
from forge import G, M, NIGHT                    # noqa: E402
import pets                                      # noqa: E402
import companions                                # noqa: E402


def glow(name, hexs):
    t = tone(name, hexs)
    return G(name + "_g", *("%02X%02X%02X" % c[:3] for c in (t.rim, t.light, t.base, t.shade, t.deep)))


BOLT = glow("tq_bolt", "FFF07A")
QI = glow("tq_qi", "5EE6B0")
AZURE = glow("tq_azure", "6EC6FF")
VIOLET = glow("tq_violet", "B48CF5")
EMBER = glow("tq_ember", "FF8A4A")
PINKG = glow("tq_pink", "F7B2D4")
MOON = glow("tq_moon", "D8E4FF")
VOID = M("tq_void", "3A2A5A", "2A1E42", "1E1430", "140C22", "0A0612")
WHEAT = tone("tq_wheat", "E8C060")


# ====================================================================== emblems (props; around the origin, +-7)
def bolt(S, mat=BOLT, key="bolt"):
    for k, (x, y, a) in enumerate(((0.8, 4.0, -28), (-0.6, 0.6, 28), (0.8, -2.8, -28), (-0.2, -5.6, 18))):
        S.box((x, y, 0), (1.6, 4.2, 1.2), mat, key, rot=(0, 0, a), emissive=True, name=f"{key}_{k}")


def palm(S, mat=BOLT, key="palm"):
    S.box((0, -1.6, 0), (6.4, 6.4, 1.6), mat, key + "_hand", emissive=True)
    for k, (x, h) in enumerate(((-2.4, 4.0), (-0.8, 5.0), (0.8, 5.2), (2.4, 4.4))):
        S.box((x, 1.6 + h / 2, 0), (1.3, h, 1.4), mat, key + "_finger", emissive=True, name=f"{key}_finger_{k}")
    S.box((4.0, -0.6, 0), (1.4, 3.6, 1.4), mat, key + "_thumb", rot=(0, 0, -35), origin=(3.2, -2.0, 0), emissive=True)
    S.disc(S.tool, (0, -1.6, 0.9), 2.0, 0.3, GOLD, key + "_mark", steps=2)


def blade(S, mat=None, key="blade"):
    m = mat or glow("tq_wind", "E6F6FF")
    S.crescent(S.tool, (0, -2.0, 0), 7.0, 2.4, 0.8, m, key, start=20, end=160, segs=7, emissive=True)
    for k in range(3):
        S.box((-3.0 + 3.0 * k, -5.4 - 0.4 * (k % 2), 0), (2.4, 0.5, 0.4), m, key + "_gust", emissive=True,
              name=f"{key}_gust_{k}")


def petal(S, mat=None, key="petal"):
    m = mat or glow("tq_gold_petal", "F2C24E")
    S.box((0, 0, 0), (5.4, 11.0, 0.8), m, key, emissive=True, detail="sheen")
    S.box((0, 4.4, 0), (3.8, 3.8, 0.8), m, key + "_tip", rot=(0, 0, 45), emissive=True)
    S.box((0, -1.0, 0.45), (0.5, 9.0, 0.2), GOLD, key + "_vein")


def orb(S, mat, key="orb", ring=GOLD):
    P.sphere(S, (0, 0, 0), 4.6, mat, key, layers=7, emissive=True)
    if ring is not None:
        S.crescent(S.tool, (0, 0, 0), 6.0, 0.5, 0.5, ring, key + "_ring", start=0, end=360, segs=12)


def dragon_head(S, key="dh"):
    jade = tone("tq_dragon", "3FAE8A", accent="1E5F47")
    S.box((0, 0, 0), (6.0, 5.0, 7.0), jade, key + "_skull", detail="scales")
    S.box((0, -1.0, 5.2), (4.4, 2.6, 4.4), jade, key + "_snout", detail="scales")
    S.box((0, -3.0, 4.4), (4.0, 1.2, 5.0), GOLD, key + "_jaw", rot=(18, 0, 0), origin=(0, -2.4, 2.0))
    for sx in (1, -1):
        S.box((sx * 2.0, 4.0, -2.8), (0.9, 5.6, 0.9), GOLD, key + "_horn", rot=(-40, 0, sx * -18),
              origin=(sx * 2.0, 2.0, -2.0), name=f"{key}_horn_{sx:+d}")
        S.box((sx * 2.2, -1.4, 9.0), (0.3, 0.3, 4.0), GOLD, key + "_whisker", rot=(10, sx * 30, 0),
              origin=(sx * 2.0, -1.2, 7.0), name=f"{key}_whisker_{sx:+d}")
        S.box((sx * 3.05, 1.2, 2.4), (0.3, 1.2, 1.6), GLOW, key + "_eye", emissive=True, name=f"{key}_eye_{sx:+d}")
    S.cloud(S.tool, (0, 2.4, -3.4), 6.0, WHITE_JADE, key + "_mane", parts=5)
    S.gem(S.tool, (0, 0.4, 7.6), 1.4, GLOW, key + "_pearl_glint")


def dragon_body(S, key="db"):
    jade = tone("tq_dragon", "3FAE8A", accent="1E5F47")
    S.box((0, 0, 0), (5.0, 5.0, 8.0), jade, key, detail="scales")
    S.box((0, -2.6, 0), (4.0, 0.5, 7.4), GOLD, key + "_belly", detail="lamellar")
    for k in range(3):
        S.box((0, 3.2, -2.6 + 2.6 * k), (0.4, 2.0, 1.6), GOLD, key + "_fin", rot=(-25, 0, 0), name=f"{key}_fin_{k}")


def dragon_tail(S, key="dt"):
    jade = tone("tq_dragon", "3FAE8A", accent="1E5F47")
    for k in range(3):
        w = 4.4 - 1.2 * k
        S.box((0, 0, 3.0 - 3.0 * k), (w, w, 3.2), jade, key + str(k), detail="scales", name=f"{key}_{k}")
    S.cloud(S.tool, (0, 0, -5.4), 3.6, WHITE_JADE, key + "_tuft", parts=4)


def wolf(S, t):
    spec = {"a": "quad", "col": glow("tq_wolf", "8EC8FF"), "belly": glow("tq_wolf_b", "D8EEFF"),
            "body": (3.4, 3.0, 6.0), "head": (3.0, 2.8, 2.8), "legs": (2.8, 1.1), "ears": "point", "tail": "bushy",
            "tail_tip": GLOW, "snout": (1.6, 1.2, 1.8), "glow_eyes": True}
    pets.quad(t, spec)


def flower(S, mat=None, key="blossom"):
    m = mat or PINKG
    for k in range(5):
        a = 72 * k
        S.box((0, 3.0, 0), (4.0, 5.0, 0.8), m, key + "_petal", rot=(0, 0, a), origin=(0, 0, 0), emissive=True,
              name=f"{key}_petal_{k}")
    S.disc(S.tool, (0, 0, 0.6), 2.0, 1.0, GOLD, key + "_heart", steps=2)
    for k in range(5):
        a = 72 * k + 36
        S.gem(S.tool, (-2.0 * math.sin(math.radians(a)), 2.0 * math.cos(math.radians(a)), 1.2), 0.6, GLOW,
              key + "_stamen", name=f"{key}_stamen_{k}")


def jade_bi(S, key="bi"):
    S.crescent(S.tool, (0, 0, 0), 4.6, 3.4, 1.6, tone("tq_jade_bi", "52BE92", accent="2E8064"), key, start=0, end=360,
               segs=12)
    S.gem(S.tool, (0, 0, 0), 2.6, QI, key + "_core", rot=(45, 45, 0))
    S.box((0, 5.6, 0), (0.6, 3.0, 0.6), RED, key + "_cord")
    S.box((0, -7.0, 0), (1.0, 2.4, 0.6), RED, key + "_tassel")


def sword(S, key="jian", mat=None):
    blade_m = mat or glow("tq_sword", "E6F2FF")
    S.box((0, 2.0, 0), (1.6, 12.0, 0.5), blade_m, key + "_blade", emissive=True, detail="sheen")
    S.box((0, 8.4, 0), (1.1, 1.1, 0.5), blade_m, key + "_tip", rot=(0, 0, 45), emissive=True)
    S.box((0, -4.4, 0), (4.6, 0.9, 1.2), GOLD, key + "_guard", detail="engrave")
    S.box((0, -6.4, 0), (0.9, 3.2, 0.9), RED, key + "_grip")
    S.gem(S.tool, (0, -8.2, 0), 1.0, GOLD, key + "_pommel", emissive=False)


def seal(S, key="hseal"):
    S.disc(S.tool, (0, 0, 0), 6.2, 1.4, GOLD, key, steps=3, detail="engrave")
    S.disc(S.tool, (0, 0, 0.6), 4.6, 0.6, glow("tq_heaven", "FFF6D0"), key + "_face", steps=3, emissive=True,
           detail="script")
    for k in range(8):
        a = 45 * k
        S.box((7.6 * math.sin(math.radians(a)), 7.6 * math.cos(math.radians(a)), 0), (0.8, 2.4, 0.4), GLOW, key + "_ray",
              rot=(0, 0, -a), emissive=True, name=f"{key}_ray_{k}")


def taiji(S, key="taiji"):
    light = M("tq_yang", "FFFFFF", "FBF8EE", "F0EAD6", "D6CCAE", "A0946E")
    dark = M("tq_yin", "4A4A5A", "34344A", "22222E", "16161E", "0A0A10")
    S.disc(S.tool, (0, 0, 0), 6.4, 1.2, GOLD, key + "_rim", steps=3)
    S.box((-1.6, 0, 0.5), (3.2, 9.6, 0.4), light, key + "_yang_half")
    S.box((1.6, 0, 0.5), (3.2, 9.6, 0.4), dark, key + "_yin_half")
    S.disc(S.tool, (0, 2.4, 0.75), 2.4, 0.3, dark, key + "_yin_head", steps=2)
    S.disc(S.tool, (0, -2.4, 0.75), 2.4, 0.3, light, key + "_yang_head", steps=2)
    S.disc(S.tool, (0, 2.4, 0.95), 0.8, 0.3, light, key + "_dot_light", steps=2)
    S.disc(S.tool, (0, -2.4, 0.95), 0.8, 0.3, dark, key + "_dot_dark", steps=2)


def sprout(S, gem, key="sprout"):
    S.disc(S.tool, (0, -5.6, 0), 3.6, 1.6, DARKWOOD, key + "_soil", steps=3, facing="y")
    S.box((0, -2.6, 0), (0.6, 5.0, 0.6), P.LEAFG, key + "_stem")
    for sx in (1, -1):
        S.box((sx * 1.8, -0.4, 0), (3.4, 0.4, 1.8), P.LEAFG, key + "_leaf", rot=(0, 0, sx * 25), origin=(0, -0.6, 0),
              name=f"{key}_leaf_{sx:+d}")
    S.gem(S.tool, (0, 1.8, 0), 2.4, gem, key + "_gem", rot=(45, 45, 0))


def rings(S, mat, key="echo"):
    for k in range(3):
        S.crescent(S.tool, (0, 0, 0), 2.4 + 2.0 * k, 0.6, 0.5, mat, key + str(k), start=0, end=360, segs=10 + 2 * k,
                   emissive=True, name=f"{key}_{k}")
    S.gem(S.tool, (0, 0, 0), 1.6, mat, key + "_core")


def chain(S, mat, key="chain"):
    for k in range(4):
        S.crescent(S.tool, (-4.8 + 3.2 * k, 0, 0), 1.6, 0.6, 0.6, mat, key + str(k % 2), start=0, end=360, segs=8,
                   facing="z" if k % 2 == 0 else "x", emissive=True, name=f"{key}_{k}")


def sheaf(S, key="sheaf"):
    for k in range(5):
        a = -24 + 12 * k
        S.box((0, 1.0, 0), (0.4, 11.0, 0.4), WHEAT, key + "_stalk", rot=(0, 0, a), origin=(0, -4.0, 0),
              name=f"{key}_stalk_{k}")
        S.box((-6.0 * math.sin(math.radians(a)), 1.0 + 5.6 * math.cos(math.radians(a)), 0), (1.4, 2.8, 1.4), GOLD,
              key + "_ear", rot=(0, 0, a), detail="weave", name=f"{key}_ear_{k}")
    S.box((0, -1.6, 0), (2.4, 1.0, 1.6), RED, key + "_tie")


def hook(S, mat=SILVER, key="hook"):
    S.box((0, 2.4, 0), (0.6, 8.0, 0.6), mat, key + "_shank")
    S.crescent(S.tool, (1.4, -1.6, 0), 1.6, 0.6, 0.6, mat, key + "_bend", start=180, end=360, segs=5)
    S.box((3.0, -0.6, 0), (0.5, 2.0, 0.5), mat, key + "_point")
    S.crescent(S.tool, (0, 6.8, 0), 0.8, 0.4, 0.4, mat, key + "_eye", start=0, end=360, segs=6)


def net(S, key="net"):
    rope = tone("tq_rope", "C8A870")
    for k in range(5):
        S.box((-4.0 + 2.0 * k, 0, 0), (0.3, 10.0, 0.3), rope, key + "_v", name=f"{key}_v_{k}")
        S.box((0, -4.0 + 2.0 * k, 0), (10.0, 0.3, 0.3), rope, key + "_h", name=f"{key}_h_{k}")
    for k, (x, y) in enumerate(((-5, -5), (5, -5), (-5, 5), (5, 5))):
        S.gem(S.tool, (x, y, 0), 1.0, BRONZE, key + "_weight", emissive=False, name=f"{key}_weight_{k}")


def conch(S, key="conch"):
    shell = tone("tq_conch", "F2D2C0")
    for k in range(5):
        S.disc(S.tool, (0, -4.0 + 2.0 * k, 0), 4.2 - 0.8 * k, 2.2, shell, key + str(k % 2), steps=3, facing="y",
               detail="engrave", name=f"{key}_{k}")
    S.cone_plates(S.tool, (0, -4.0, 0), 3.6, -60, 6, 0.6, PINKG, key + "_lip")
    S.crescent(S.tool, (0, 2.0, 0), 5.0, 0.4, 0.4, glow("tq_song", "8EE0D8"), key + "_note", start=20, end=140, segs=5,
               emissive=True)


def serpent_head(S, key="lev"):
    sea = tone("tq_lev", "2E7A8A", accent="164A56")
    S.box((0, 0, 0), (5.0, 4.0, 6.0), sea, key + "_skull", detail="scales")
    S.box((0, -1.0, 4.4), (3.6, 2.2, 3.4), sea, key + "_snout", detail="scales")
    for sx in (1, -1):
        S.box((sx * 3.0, 1.2, -1.0), (0.4, 3.4, 4.0), glow("tq_lev_fin", "8EE0D8"), key + "_fin", rot=(0, sx * 20, 0),
              emissive=True, name=f"{key}_fin_{sx:+d}")
        S.box((sx * 2.55, 0.8, 2.0), (0.2, 1.0, 1.4), GLOW, key + "_eye", emissive=True, name=f"{key}_eye_{sx:+d}")
    for k in range(3):
        S.box((0, 2.6 + 0.4 * k, -2.0 + 1.8 * k), (0.4, 2.0, 1.2), glow("tq_lev_fin", "8EE0D8"), key + "_crest",
              rot=(-30, 0, 0), emissive=True, name=f"{key}_crest_{k}")


def footprints(S, key="steps"):
    ghost = glow("tq_ghost", "C8D8FF")
    for k, (x, y, a) in enumerate(((-2.0, -3.6, 10), (2.0, 0.4, -10), (-1.6, 4.4, 8))):
        S.box((x, y, 0), (2.6, 4.4, 0.6), ghost if k < 2 else GLOW, key, rot=(0, 0, a), emissive=True,
              name=f"{key}_{k}")
        S.box((x, y + 2.6, 0), (2.0, 1.2, 0.6), ghost if k < 2 else GLOW, key + "_toe", rot=(0, 0, a),
              origin=(x, y, 0), emissive=True, name=f"{key}_toe_{k}")


def moon_wave(S, key="mtide"):
    S.crescent(S.tool, (0, 2.0, 0), 4.6, 2.2, 1.2, MOON, key + "_moon", start=100, end=320, segs=7, emissive=True)
    for k in range(3):
        S.crescent(S.tool, (-4.0 + 4.0 * k, -5.0, 0.4), 2.0, 0.7, 0.8, glow("tq_wave", "6EC6FF"), key + "_wave",
                   start=0, end=180, segs=4, emissive=True, name=f"{key}_wave_{k}")


def storm(S, key="storm"):
    S.cloud(S.tool, (0, 3.6, 0), 9.0, tone("tq_storm", "6A6E8A"), key + "_cloud", parts=5)
    bolt(Sub(S.t, S.p((0.6, -2.6, 1.0)), 0.7 * S.s), key=key + "_bolt")


EMBLEM = {   # technique -> (emblem, school)
    "qi_gathering": (lambda S, t: orb(S, QI), "spirit"),
    "thunder_palm": (lambda S, t: (palm(S), bolt(Sub(t, (4.6, 3.6, 1.4), 0.4))), "spirit"),
    "wind_slash": (lambda S, t: blade(S), "spirit"),
    "golden_lotus": (lambda S, t: P.lotus_flower(S, mat=glow("tq_gold_lotus", "F2C24E")), "spirit"),
    "dragons_descent": (lambda S, t: dragon_head(Sub(t, (0, 0, -1.0), 0.8)), "spirit"),
    "phantom_step": (lambda S, t: footprints(S), "spirit"),
    "spirit_touch": (lambda S, t: (palm(S, mat=QI), P.lotus_flower(Sub(t, (0, -4.6, 2.0), 0.35))), "spirit"),
    "moon_tide": (lambda S, t: moon_wave(S), "spirit"),
    "spirit_wolves": (lambda S, t: P.paw(S, mat=glow("tq_wolfpaw", "8EC8FF")), "spirit"),
    "heavenly_storm": (lambda S, t: storm(S), "spirit"),
    "eternal_blossom": (lambda S, t: flower(S), "spirit"),
    "jade_fortune": (lambda S, t: jade_bi(S), "spirit"),
    "phoenix_rebirth": (lambda S, t: P.flame(S, mat=EMBER), "spirit"),
    "sword_formation": (lambda S, t: [sword(Sub(t, (0, 0, 0), 0.85), key=f"jian{k}") for k in range(1)], "spirit"),
    "heavens_judgment": (lambda S, t: (seal(Sub(t, (0, 0, 0), 0.8)), bolt(Sub(t, (0, 0, 1.4), 0.6))), "spirit"),
    "void_devourer": (lambda S, t: orb(S, VOID, ring=VIOLET), "spirit"),
    "creation_destruction": (lambda S, t: taiji(S), "spirit"),
    "wisdom_sprout": (lambda S, t: sprout(S, AZURE), "pickaxe"),
    "pickaxe_common_keys": (lambda S, t: P_key(S, AZURE), "pickaxe"),
    "credit_finder": (lambda S, t: P.crystal(S, QI, n=4), "pickaxe"),
    "overcharge": (lambda S, t: (orb(S, BOLT, ring=None), bolt(Sub(t, (4.0, 0, 2.0), 0.4))), "pickaxe"),
    "chain_reaction": (lambda S, t: chain(S, EMBER), "pickaxe"),
    "echo": (lambda S, t: rings(S, VIOLET), "pickaxe"),
    "treasure_hunter": (lambda S, t: P.chest(S, open_glow=GLOW), "pickaxe"),
    "token_seedling": (lambda S, t: sprout(S, AZURE), "pickaxe"),
    "sweep": (lambda S, t: blade(S, mat=AZURE), "pickaxe"),
    "hoe_common_keys": (lambda S, t: P_key(S, QI), "hoe"),
    "fertilizer": (lambda S, t: sprout(S, glow("tq_fert", "B4F08A")), "hoe"),
    "credit_seed": (lambda S, t: sprout(S, QI), "hoe"),
    "harvest_moon": (lambda S, t: (moon_wave(S), sheaf(Sub(t, (3.6, -3.4, 1.6), 0.4))), "hoe"),
    "golden_harvest": (lambda S, t: sheaf(S), "hoe"),
    "seed_pouch": (lambda S, t: bag(S), "hoe"),
    "combine_harvester": (lambda S, t: blade(S, mat=glow("tq_scythe", "B4F08A")), "hoe"),
    "demeters_gift": (lambda S, t: (sheaf(Sub(t, (-2.0, 0, 0), 0.8)), flower(Sub(t, (3.6, -3.0, 1.6), 0.4))), "hoe"),
    "ruby_greed": (lambda S, t: P.crystal(S, glow("tq_ruby", "F25A6A"), n=4), "rod"),
    "double_hook": (lambda S, t: (hook(Sub(t, (-2.2, 0, 0), 0.9)), hook(Sub(t, (2.2, 0, 0), 0.9), key="hook2")), "rod"),
    "credit_pearl": (lambda S, t: (P.sphere(S, (0, 0, 0), 4.0, glow("tq_pearl", "F2EEF8"), "pearl", layers=7,
                                            emissive=True)), "rod"),
    "feeding_frenzy": (lambda S, t: (P.fish(S), bolt(Sub(t, (4.6, 4.0, 2.0), 0.35))), "rod"),
    "net_cast": (lambda S, t: net(S), "rod"),
    "sunken_chest": (lambda S, t: (P.chest(S, body=tone("tq_sunk", "4A6A6A")), S.cloud(S.tool, (3.0, 4.6, 0), 3.0,
                                                                                          tone("tq_bubbles", "C8ECFF"),
                                                                                          "bubbles", parts=3)), "rod"),
    "pirates_booty": (lambda S, t: P.coin_stack(S), "rod"),
    "siren_song": (lambda S, t: conch(S), "rod"),
    "leviathans_call": (lambda S, t: serpent_head(S), "rod"),
}
SCHOOL = {"spirit": ("C8A040", VIOLET), "pickaxe": ("3A78C8", AZURE), "hoe": ("3FAE8A", QI), "rod": ("2E8A8A",
                                                                                                   glow("tq_teal",
                                                                                                        "6EE0D8"))}


def P_key(S, gem):
    S.crescent(S.tool, (-3.0, 3.0, 0), 3.0, 1.2, 1.2, GOLD, "key_bow", start=0, end=360, segs=10)
    S.box((1.0, -1.0, 0), (1.4, 10.0, 1.2), GOLD, "key_shaft", rot=(0, 0, 45), origin=(-1.0, 1.0, 0))
    S.box((3.4, -3.0, 0), (2.4, 1.0, 1.2), GOLD, "key_tooth", rot=(0, 0, 45), origin=(3.4, -3.0, 0))
    S.gem(S.tool, (-3.0, 3.0, 0.6), 1.8, gem, "key_gem", rot=(0, 0, 45))


def bag(S):
    cloth = tone("tq_bag", "8A6A3A")
    P.sphere(S, (0, -2.0, 0), 4.8, cloth, "bag_body", layers=7)
    S.disc(S.tool, (0, 2.8, 0), 1.8, 1.0, GOLD, "bag_tie", steps=2, facing="y")
    S.cone_plates(S.tool, (0, 5.4, 0), 2.4, -40, 6, 0.5, cloth, "bag_top")
    for k in range(3):
        S.gem(S.tool, (-1.6 + 1.6 * k, 3.4 + (k % 2) * 0.6, 1.4), 0.9, P.LEAFG, "bag_seed", emissive=False,
              name=f"bag_seed_{k}")


def medallion(t, school):
    rim_hex, inner = SCHOOL[school]
    S = Sub(t)
    S.disc(S.tool, (0, 0, -1.6), 7.2, 1.2, tone(f"tq_med_{school}", rim_hex, accent="FFFFFF"), "med", steps=3,
           detail="engrave")
    S.disc(S.tool, (0, 0, -1.6), 7.6, 0.8, GOLD, "med_rim", steps=3)
    S.crescent(S.tool, (0, 0, -0.9), 6.4, 0.4, 0.3, inner, "med_ring", start=0, end=360, segs=12, emissive=True)


PROPS = {   # technique.<id>.<part> other than .icon
    "thunder_palm.palm": lambda S, t: palm(S),
    "wind_slash.blade": lambda S, t: blade(S),
    "golden_lotus.petal": lambda S, t: petal(S),
    "golden_lotus.core": lambda S, t: orb(S, glow("tq_gold_core", "F2C24E")),
    "dragons_descent.head": lambda S, t: dragon_head(S),
    "dragons_descent.body": lambda S, t: dragon_body(S),
    "dragons_descent.tail": lambda S, t: dragon_tail(S),
    "spirit_wolves.wolf": lambda S, t: wolf(S, t),
    "eternal_blossom.flower": lambda S, t: flower(S),
    "jade_fortune.jade": lambda S, t: jade_bi(S),
    "phoenix_rebirth.phoenix": lambda S, t: companions.phoenix(t, 3),
    "sword_formation.sword": lambda S, t: sword(S),
    "heavens_judgment.seal": lambda S, t: seal(S),
    "void_devourer.core": lambda S, t: orb(S, VOID, ring=VIOLET),
    "creation_destruction.taiji": lambda S, t: taiji(S),
}


def asset_ids():
    text = forge.ASSETS_YML.read_text(encoding="utf-8")
    return re.findall(r"^  (technique\.[a-z_]+\.[a-z_]+):", text, re.M)


def build_all():
    for aid in asset_ids():
        _, tid, part = aid.split(".")
        if part == "icon":
            emblem, school = EMBLEM[tid]

            def fn(t, emblem=emblem, school=school):
                medallion(t, school)
                S = Sub(t, (0, 0, 0.8), 0.62)
                emblem(S, S)            # emblems place their own badges with Sub(t, ...): composed with S
                return anim(t)
        elif f"{tid}.{part}" in PROPS:
            def fn(t, f=PROPS[f"{tid}.{part}"]):
                f(Sub(t), t)
                return anim(t)
        else:   # .core of the tool techniques: the emblem itself at full size
            emblem, _ = EMBLEM[tid]

            def fn(t, emblem=emblem):
                emblem(Sub(t), t)
                return anim(t)
        forge.build(aid, "techniques", fn, size=128)
    forge.write_registry()


def anim(t):
    used = {v[1] for v in t.keys.values()}
    glowing = [m for m in used if m.name.endswith("_g") or m in (GLOW,)]
    return t.pulse(glowing, 0.35) if glowing else None


if __name__ == "__main__":
    build_all()
