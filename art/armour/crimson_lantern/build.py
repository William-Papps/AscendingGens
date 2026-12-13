"""Crimson Lantern I-IV (Jade & spiritual): the lantern-night guardian. Builds all four tiers as Blockbench models.

    py art/armour/crimson_lantern/build.py

I: black lacquer helm with a red tassel, paper lantern pauldrons with gold caps and tassels, lacquer chest plate with a
   red knot charm, red sash, a small belt lantern, red boots.
II: + the lanterns are lit (glowing), gold lattice charm, longer tassels.
III: + lantern crest on the helm, lacquer plates under the shoulder lanterns, lacquer tassets.
IV: + a lantern hung from a pole on the back; every lantern flickers.
Jade & spiritual: glow from tier II here (lit lanterns); IV adds flicker. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

LACQUER = Material("black_lacquer", _c("5C5256"), _c("3F373B"), _c("2C2629"), _c("1E191C"), _c("100D0F"),
                   accent=_c("C9A24A"), kind="lacquer")
CRIMSON = Material("crimson", _c("F27A6A"), _c("D9493C"), _c("B8302A"), _c("8A211E"), _c("561312"), accent=_c("E8B44A"), kind="cloth")
PAPER = Material("lantern_paper", _c("FFD9A8"), _c("FF9C6E"), _c("EC6447"), _c("C2412F"), _c("82261C"), kind="paper")
GLOW = Material("lantern_glow", _c("FFF6D6"), _c("FFD99A"), _c("FFAA5E"), _c("F07A3E"), _c("B84C24"), kind="glow")
GOLD = Material("gold", _c("FFF0B0"), _c("F2D56E"), _c("D6B04A"), _c("A8862E"), _c("6E5619"), accent=_c("8A6A1E"), kind="metal")
WOOD = Material("dark_wood", _c("8C6A58"), _c("6E5040"), _c("553A2E"), _c("3E2920"), _c("261812"), kind="wood")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def lantern(s, group, c, r, h, key, lit, mirror_into=None, tassel=2.0, name=None):
    """A round paper lantern: glowing (or unlit) body, gold caps, gold ribs, a red tassel below."""
    x, y, z = c
    s.cylinder(group, c, r, h, GLOW if lit else PAPER, key + ("_lit" if lit else ""), axis="y", steps=2,
               mirror_into=mirror_into, name=name, emissive=lit)
    for dy, rr in ((h / 2, r * 0.7), (-h / 2, r * 0.7)):
        s.cylinder(group, (x, y + dy, z), rr, 0.45, GOLD, key + "_cap", axis="y", steps=2, mirror_into=mirror_into,
                   name=f"{name or key}_cap_{dy:+.1f}")
    s.add(group, (x - 0.12, y - h / 2 - 0.2 - tassel, z - 0.12), (x + 0.12, y - h / 2 - 0.2, z + 0.12), CRIMSON,
          key + "_cord", mirror_into=mirror_into, name=f"{name or key}_cord")
    s.cylinder(group, (x, y - h / 2 - 0.4 - tassel, z), 0.35, 0.9, CRIMSON, key + "_tassel", axis="y", detail="fringe",
               mirror_into=mirror_into, name=f"{name or key}_tassel")


def build(tier):
    s = SetBuilder(f"crimson_lantern_{tier}", HERE, display=f"Crimson Lantern {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    lit = tier >= 2
    # ------------------------------------------------------------------ head
    s.wrap(H, HEAD, 28.4, 31.0, 0.5, LACQUER, "helm", detail="engrave")
    s.cone_plates(H, (0, 33.6, 0), 5.1, 26, 10, 0.5, LACQUER, "helm_dome", hide=("north",))
    s.wrap(H, HEAD, 28.2, 28.9, 0.8, GOLD, "helm_rim")
    add(H, (-1.3, 28.8, -5.05), (1.3, 31.2, -4.55), CRIMSON, "helm_front_plate", detail="engrave")
    if tier >= 3:
        lantern(s, H, (0, 35.4, 0), 1.0, 1.6, "crest_lantern", lit, tassel=0.0)
        add(H, (-0.2, 33.4, -0.2), (0.2, 34.6, 0.2), GOLD, "crest_stem")
    else:
        add(H, (-0.15, 33.4, -0.15), (0.15, 34.6, 0.15), CRIMSON, "top_cord")
        s.cylinder(H, (0, 34.9, 0), 0.45, 1.0, CRIMSON, "top_tassel", axis="y", detail="fringe")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, CRIMSON, "robe")
    add(B, (-4.45, 13.6, -3.0), (4.45, 23.4, -2.45), LACQUER, "chest_plate", trim=GOLD, detail="engrave",
        hide=("south",))
    add(B, (-4.45, 13.6, 2.45), (4.45, 23.4, 3.0), LACQUER, "back_plate", trim=GOLD, hide=("north",))
    # red knot charm (a lattice diamond) on the chest, gold lattice from tier II
    add(B, (-1.3, 17.0, -3.3), (1.3, 19.6, -2.95), GOLD if tier >= 2 else CRIMSON, "knot", rot=(0, 0, 45),
        origin=(0, 18.3, -3.1), detail="weave")
    add(B, (-0.2, 13.6, -3.25), (0.2, 17.2, -3.0), CRIMSON, "knot_tail")
    if tier == 4:
        # lantern hung from a pole on the back
        add(B, (-0.3, 13.0, 3.2), (0.3, 28.6, 3.8), WOOD, "pole", rot=(0, 0, -16), origin=(0, 18.0, 3.5))
        add(B, (-0.3, 27.8, 3.2), (4.0, 28.4, 3.8), WOOD, "pole_arm", rot=(0, 0, -16), origin=(0, 18.0, 3.5))
        lantern(s, B, (3.8, 23.6, 4.3), 1.6, 2.6, "pole_lantern", lit, tassel=1.6)
        add(B, (3.7, 25.0, 4.2), (3.9, 28.0, 4.4), CRIMSON, "pole_cord")

    # ------------------------------------------------------------------ arms: lantern pauldrons
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, CRIMSON, "sleeve", mirror_into=LA)
    if tier >= 3:
        s.arc_plate(RA, (5.4, 21.2, 0), 3.3, -18, 3.8, 0.6, 5.6, LACQUER, "shoulder_plate", edge=GOLD, mirror_into=LA)
    lantern(s, RA, (6.6, 25.6 + 0.2 * (tier >= 3), 0), 2.0, 3.0 + 0.4 * (tier >= 3), "shoulder_lantern", lit, mirror_into=LA,
            tassel=1.4 + 0.8 * (tier >= 2))
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.45, LACQUER, "bracer", trim=GOLD, mirror_into=LA)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 12.0, 13.3, 0.6, CRIMSON, "sash", detail="stitch")
    lantern(s, W, (-4.6, 10.2, -1.0), 0.9, 1.5, "belt_lantern", lit, tassel=0.8)
    add(W, (-4.7, 11.0, -1.1), (-4.5, 12.4, -0.9), GOLD, "belt_lantern_hook")
    add(W, (-4.2, 6.2, -2.75), (4.2, 12.2, -2.35), LACQUER, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        trim=GOLD, hide=("south",))
    add(W, (-4.2, 6.2, 2.35), (4.2, 12.2, 2.75), LACQUER, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 3:
        add(W, (3.7, 6.6, -2.5), (4.55, 12.2, 2.5), LACQUER, "tasset", rot=(0, 0, 9), origin=(4.1, 12.2, 0),
            trim=GOLD, mirror_into=W)

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, LACQUER, "trousers", mirror_into=LL, hide=("up",))
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.5, CRIMSON, "boot", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), LACQUER, "sole", mirror_into=LF)
    s.wrap(RF, LEG_R, 4.6, 5.4, 0.65, GOLD, "boot_cuff", mirror_into=LF)
    if tier == 4:
        anim = s.flicker([GLOW], 0.5)
    elif lit:
        anim = s.pulse([GLOW], 0.35)
    else:
        anim = (None, 0)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
