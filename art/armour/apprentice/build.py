"""Apprentice I-IV (Mortal): the sect's errand disciple. Builds all four tiers as editable Blockbench models.

    py art/armour/apprentice/build.py

I: small guan crown with a hairpin, slate cross-collar robe with wide bell sleeves, white sash, cloth shoes.
II: + scroll satchel (strap across the chest, scroll case at the hip), white cloud collar, sash knot.
III: + tied sleeves with wooden training bracers, lacquered wooden shoulder plates, wooden shin guards.
IV: + bronze disciple badge, layered lacquer plates, crowned guan, wooden practice sword across the back.
Mortal: no glow, no animation. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

SLATE = Material("slate", _c("A9B8CC"), _c("8597B0"), _c("6C7F99"), _c("55657D"), _c("39465A"), accent=_c("C6D2E2"), kind="cloth")
WHITE = Material("white", _c("FFFFFF"), _c("F1F3F5"), _c("E0E4E9"), _c("C3C9D1"), _c("979FAB"), accent=_c("A9B8CC"), kind="cloth")
WOOD = Material("wood", _c("E9C895"), _c("D4AC72"), _c("B98F56"), _c("94703F"), _c("634A27"), accent=_c("8A6538"), kind="wood")
LACQUER = Material("lacquer", _c("C2614D"), _c("A24A3A"), _c("83382C"), _c("622820"), _c("3E1813"), accent=_c("D9A85E"), kind="lacquer")
CLOTH = Material("cloth", _c("6E7077"), _c("54565C"), _c("3F4146"), _c("2E2F33"), _c("1B1C1F"), accent=_c("8A8C93"), kind="cloth")
BRONZE = Material("bronze", _c("F0CC8A"), _c("D9A85E"), _c("B9873F"), _c("8C6229"), _c("5A3D17"), accent=_c("7A5420"), kind="metal")
PAPER = Material("paper", _c("FFFBEF"), _c("F3EBD5"), _c("E4D8B8"), _c("C6B791"), _c("958866"), accent=_c("3A3530"), kind="paper")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def build(tier):
    s = SetBuilder(f"apprentice_{tier}", HERE, display=f"Apprentice {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)

    # ------------------------------------------------------------------ head: guan (hair crown) and hairpin
    gw = 1.3 if tier < 4 else 1.6
    add(H, (-gw, 31.9, -1.5), (gw, 33.9, 1.5), WOOD if tier < 4 else LACQUER, "guan", trim=BRONZE if tier == 4 else None,
        hide=("down",))
    add(H, (-gw - 0.15, 33.7, -1.65), (gw + 0.15, 34.2, 1.65), WOOD if tier < 4 else BRONZE, "guan_top")
    add(H, (-3.0, 33.0, -0.18), (3.0, 33.36, 0.18), WOOD if tier < 3 else BRONZE, "hairpin")
    if tier == 4:
        for x in (-3.1, 3.1):
            s.disc(H, (x, 33.18, 0), 0.45, 0.45, BRONZE, "hairpin_bead", steps=2, facing="x", name=f"hairpin_bead_{x:+.0f}")
        s.disc(H, (0, 33.0, -1.75), 0.7, 0.3, BRONZE, "guan_badge", steps=2)
    if tier >= 2:
        s.wrap(H, HEAD, 28.9, 29.6, 0.4, WHITE, "headband")

    # ------------------------------------------------------------------ body: cross-collar robe
    s.wrap(B, BODY, 12.3, 24.1, 0.35, SLATE, "robe")
    # the robe opens down the front onto the under-robe, edged in metal
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), WHITE, "under_robe", hide=("south",))
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), CLOTH, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    add(B, (-0.75, 16.5, -2.8), (0.75, 24.7, -2.5), WHITE, "lapel_r", rot=(0, 0, -30), origin=(0, 20.6, -2.65))
    add(B, (-0.75, 20.9, -2.87), (0.75, 24.7, -2.57), WHITE, "lapel_l", rot=(0, 0, 30), origin=(0, 22.8, -2.72))
    if tier >= 2:
        # white cloud collar resting on the shoulders
        add(B, (-4.6, 23.2, -2.75), (4.6, 24.9, 2.75), WHITE, "cloud_collar", trim=SLATE, hide=("down",))
        # scroll satchel: strap from the right shoulder to the left hip, scroll case behind the left hip
        add(B, (-0.55, 11.0, -2.95), (0.55, 26.0, -2.7), CLOTH, "satchel_strap", rot=(0, 0, -36),
            origin=(0, 18.5, -2.8))
        add(B, (-0.55, 11.0, 2.7), (0.55, 26.0, 2.95), CLOTH, "satchel_strap_back", rot=(0, 0, 36),
            origin=(0, 18.5, 2.8))
    if tier == 4:
        s.roundel(B, (1.9, 20.6, -2.95), 1.05, 0.35, BRONZE, "badge")
        add(B, (1.55, 20.25, -3.2), (2.25, 20.95, -3.05), LACQUER, "badge_seal")
        # wooden practice sword across the back
        add(B, (-0.45, 10.5, 3.05), (0.45, 26.5, 3.55), WOOD, "sword_blade", rot=(0, 0, 38), origin=(0, 18.5, 3.3),
            detail="groove")
        add(B, (-1.4, 24.0, 2.95), (1.4, 24.6, 3.65), LACQUER, "sword_guard", rot=(0, 0, 38), origin=(0, 18.5, 3.3))
        add(B, (-0.4, 24.6, 3.0), (0.4, 28.2, 3.6), CLOTH, "sword_grip", rot=(0, 0, 38), origin=(0, 18.5, 3.3),
            detail="stitch")

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 16.0, 24.1, 0.35, SLATE, "sleeve", mirror_into=LA)
    s.wrap(RA, ARM_R, 22.9, 24.25, 0.55, WHITE, "shoulder_seam", mirror_into=LA)
    if tier <= 2:
        # wide bell sleeves: the scholar's silhouette
        add(RA, (3.15, 13.0, -3.05), (8.85, 16.6, 3.05), SLATE, "bell_sleeve", rot=(0, 0, -4), origin=(6, 16.6, 0),
            mirror_into=LA, hide=("up",))
        add(RA, (3.0, 12.3, -3.2), (9.0, 13.1, 3.2), WHITE, "bell_cuff", rot=(0, 0, -4), origin=(6, 16.6, 0),
            mirror_into=LA)
    else:
        s.wrap(RA, ARM_R, 12.4, 16.2, 0.35, SLATE, "tied_sleeve", mirror_into=LA)
        s.wrap(RA, ARM_R, 12.6, 15.6, 0.7, WOOD, "bracer", detail="groove", mirror_into=LA)
        for y in (13.1, 15.0):
            s.wrap(RA, ARM_R, y, y + 0.5, 0.85, CLOTH, f"bracer_tie{y:.0f}", mirror_into=LA)
        n = 1 if tier == 3 else 2
        for k in range(n):
            s.arc_plate(RA, (5.4, 21.2, 0), 3.4 + 0.35 * k, -6 - 30 * k, 3.6, 0.6, 5.6, LACQUER, f"shoulder{k}",
                        detail="groove", edge=BRONZE if tier == 4 else None, mirror_into=LA, name=f"shoulder_{k}")

    # ------------------------------------------------------------------ waist: white sash
    s.wrap(W, BODY, 11.7, 13.6, 0.6, WHITE, "sash", detail="stitch")
    if tier >= 2:
        add(W, (-3.9, 11.3, -3.15), (-2.5, 13.6, -2.6), WHITE, "sash_knot", rot=(0, 0, 20), origin=(-3.2, 12.4, -2.9))
        for k, rz in enumerate((4, -9)):
            add(W, (-3.9 + 0.8 * k, 6.8 + 0.7 * k, -3.0), (-3.1 + 0.8 * k, 11.6, -2.7), WHITE, f"sash_tail{k}",
                rot=(0, 0, rz), origin=(-3.5 + 0.8 * k, 11.6, -2.85), name=f"sash_tail_{k}")
        s.cylinder(W, (-4.6, 9.8, 1.6), 0.75, 5.6, PAPER if tier < 4 else LACQUER, "scroll_case", axis="y", steps=2)
        add(W, (-5.3, 12.4, 0.9), (-3.9, 12.9, 2.3), BRONZE, "scroll_cap")
    # robe skirt panels front and back
    add(W, (-4.2, 6.6, -2.8), (4.2, 12.2, -2.4), SLATE, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.6),
        hide=("south",))
    # the under-robe continues down the skirt
    add(W, (-1.2, 6.8, -2.97), (1.2, 12.2, -2.81), WHITE, "skirt_panel", rot=(-5, 0, 0), origin=(0, 12.2, -2.6),
        hide=("south",))
    add(W, (-4.2, 6.6, 2.4), (4.2, 12.2, 2.8), SLATE, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.6),
        hide=("north",))

    # ------------------------------------------------------------------ legs
    s.wrap(RL, LEG_R, 4.0, 12.0, 0.3, WHITE, "trousers", mirror_into=LL, hide=("up",))
    if tier >= 3:
        add(RL, (-0.2, 3.4, -2.95), (4.0, 8.4, -2.3), WOOD, "shin_guard", detail="groove", mirror_into=LL,
            hide=("south",))
        for y in (4.2, 7.2):
            s.wrap(RL, LEG_R, y, y + 0.5, 0.75, CLOTH, f"shin_tie{y:.0f}", mirror_into=LL)

    # ------------------------------------------------------------------ feet: black cloth shoes, white soles
    s.wrap(RF, LEG_R, 0.5, 4.2, 0.45, CLOTH, "shoe", mirror_into=LF, z_front=-2.8, hide=("down",))
    add(RF, (-0.6, -0.3, -3.1), (4.4, 0.55, 2.55), WHITE, "shoe_sole", mirror_into=LF)
    s.wrap(RF, LEG_R, 3.9, 4.6, 0.6, WHITE, "shoe_cuff", mirror_into=LF)
    return s.finish()


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
