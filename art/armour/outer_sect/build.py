"""Outer Sect I-IV (Cultivation): the uniformed outer disciple. Builds all four tiers as Blockbench models.

    py art/armour/outer_sect/build.py

I: sky headband with trailing ribbons and a small silver guan with a hairpin, white robe, four-petal sky cloud collar, silver sect emblem, small shoulder guard,
   sword belt with a scabbard at the left hip.
II: + silver bracers, second shoulder plate, scabbard tassel.
III: + silver breastplate with a sky inlay, tassets, knee guards, winged guan.
IV: + spirit stones in the emblem and crown (pulsing), short sky half-cape, flared cloud-edged pauldrons.
Cultivation: only tier IV glows. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

WHITE = Material("sect_white", _c("FFFFFF"), _c("F4F7FB"), _c("E4EAF2"), _c("C8D2DF"), _c("97A3B4"),
                 accent=_c("B7D9F2"), kind="cloth")
SKY = Material("sky", _c("C9E8FF"), _c("98CDF2"), _c("6FB2E3"), _c("508FC2"), _c("326592"), accent=_c("E4F4FF"), kind="cloth")
SILVER = Material("silver", _c("F4F8FC"), _c("CBD6E2"), _c("A9B6C6"), _c("7E8B9D"), _c("525D6D"), accent=_c("6E9CC4"), kind="metal")
SPIRIT = Material("spirit_stone", _c("F0FDFF"), _c("BFF0FF"), _c("84DAF5"), _c("52B7DD"), _c("2D8AB3"), kind="glow")
LEATHER = Material("dark_leather", _c("7D6A5C"), _c("5F4F44"), _c("4A3C33"), _c("352A24"), _c("201915"),
                   accent=_c("8C7868"), kind="lacquer")
TASSEL = Material("sky_tassel", _c("D2ECFF"), _c("A5D3F5"), _c("7DB9E6"), _c("5A96C6"), _c("3A6B96"), kind="cloth")
UNDER = Material("sect_navy", _c("8CA0CE"), _c("5A6FA4"), _c("3E5284"), _c("2A3A64"), _c("161F40"), kind="cloth")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def build(tier):
    s = SetBuilder(f"outer_sect_{tier}", HERE, display=f"Outer Sect {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: silver guan, ribbons
    # a sky headband knotted at the back with two trailing ribbons; a small two-step silver guan over the topknot,
    # pierced by a silver hairpin with sky beads
    s.wrap(H, HEAD, 28.6, 29.5, 0.3, SKY, "headband", detail="hem")
    add(H, (-0.7, 28.4, 4.5), (0.7, 29.7, 4.95), SKY, "band_knot")
    for k, (x, rz) in enumerate(((-0.95, 6), (0.15, -4))):
        add(H, (x, 23.4 + k * 0.8, 4.55), (x + 0.8, 28.7, 4.75), SKY, f"ribbon{k}", rot=(14, 0, rz),
            origin=(x + 0.4, 28.7, 4.65), name=f"ribbon_{k}")
    add(H, (-1.2, 31.9, -1.5), (1.2, 32.9, 1.5), SILVER, "guan", detail="engrave", hide=("down",))
    add(H, (-0.7, 32.8, -1.65), (0.7, 33.7, 1.65), SILVER, "guan_top", trim=SKY)
    add(H, (-2.6, 32.25, -0.15), (2.6, 32.55, 0.15), SILVER, "hairpin")
    for sx in (-1, 1):
        add(H, (sx * 2.6 - 0.25, 32.15, -0.25), (sx * 2.6 + 0.25, 32.65, 0.25), SKY, "pin_bead",
            name=f"pin_bead_{sx:+d}")
    if tier >= 3:
        add(H, (1.2, 32.9, -0.3), (3.6, 33.7, 0.3), SILVER, "guan_wing", rot=(0, 0, 24), origin=(1.2, 33.2, 0),
            trim=SKY, mirror_into=H)
    if tier == 4:
        s.gem(H, (0, 33.25, -1.85), 0.75, SPIRIT, "crown_stone")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, WHITE, "robe")
    add(B, (-0.7, 16.8, -2.75), (0.7, 24.7, -2.45), SKY, "lapel", rot=(0, 0, -28), origin=(0, 20.8, -2.6))
    # the robe opens down the front onto the under-robe, edged in silver
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), UNDER, "under_robe", hide=("south",))
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), SILVER, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    # four-petal cloud collar: rounded petals on the chest, back and shoulders
    for name, frm, to, rot, origin in (
            ("collar_front", (-2.6, 21.0, -3.0), (2.6, 24.4, -2.4), (-12, 0, 0), (0, 24.4, -2.7)),
            ("collar_back", (-2.6, 21.0, 2.4), (2.6, 24.4, 3.0), (12, 0, 0), (0, 24.4, 2.7))):
        add(B, frm, to, SKY, name, rot=rot, origin=origin, trim=SILVER, detail="cloud")
    s.roundel(B, (0, 19.0, -2.95), 1.2 + 0.15 * (tier >= 3), 0.35, SILVER, "emblem")
    if tier == 4:
        s.gem(B, (0, 19.0, -3.25), 0.8, SPIRIT, "emblem_stone")
    if tier >= 3:
        add(B, (-4.5, 14.2, -3.0), (4.5, 22.0, -2.45), SILVER, "breastplate", detail="engrave", hide=("south",))
        add(B, (-2.0, 15.0, -3.2), (2.0, 17.4, -2.9), SKY, "breast_inlay", detail="cloud")
        s.roundel(B, (0, 19.0, -3.2), 1.35, 0.35, SILVER, "emblem_raised")
    if tier == 4:
        add(B, (-4.3, 13.8, 2.6), (4.3, 23.8, 3.3), SKY, "half_cape", rot=(7, 0, 0), origin=(0, 23.8, 2.95),
            detail="cloud", trim=SILVER, hide=("north",))

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, WHITE, "sleeve", mirror_into=LA)
    s.wrap(RA, ARM_R, 15.0, 15.8, 0.5, SKY, "sleeve_band", mirror_into=LA)
    plates = {1: 1, 2: 2, 3: 2, 4: 3}[tier]
    for k in range(plates):
        s.arc_plate(RA, (5.4, 21.2, 0), 3.3 + 0.3 * k, -4 - 28 * k, 3.4, 0.55, 5.4 - 0.2 * k, SILVER, f"guard{k}",
                    detail="engrave", edge=SKY if tier >= 3 else None, mirror_into=LA, name=f"guard_{k}")
    if tier == 4:
        for zs in (-1, 1):   # cloud-edged flares closing the guard front and back
            z0, z1 = (-3.35, -2.85) if zs < 0 else (2.85, 3.35)
            add(RA, (4.7, 19.4, z0), (8.6, 23.6, z1), SILVER, "guard_flare", rot=(-10 * zs, 0, -12),
                origin=(6.6, 23.6, (z0 + z1) / 2), detail="cloud", trim=SKY, mirror_into=LA,
                name="guard_flare_" + ("front" if zs < 0 else "back"))
    if tier >= 2:
        s.wrap(RA, ARM_R, 12.4, 15.2, 0.5, SILVER, "bracer", detail="engrave", mirror_into=LA)
    else:
        s.wrap(RA, ARM_R, 12.4, 15.2, 0.3, WHITE, "cuff", mirror_into=LA)

    # ------------------------------------------------------------------ waist: sword belt and scabbard
    add(W, (-3.6, 4.6, -2.7), (3.6, 12.3, -2.4), WHITE, "robe_front", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-1.3, 4.6, -2.8), (1.3, 12.3, -2.55), UNDER, "robe_front_inner", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-3.6, 4.4, 2.4), (3.6, 12.3, 2.7), WHITE, "robe_back", rot=(6, 0, 0), origin=(0, 12.3, 2.55), hide=("north",))
    s.wrap(W, BODY, 12.0, 13.2, 0.6, LEATHER, "belt", detail="stitch")
    add(W, (-0.8, 11.95, -3.1), (0.8, 13.25, -2.7), SILVER, "belt_plate", detail="engrave")
    # scabbard hanging diagonally at the left hip, hilt forward
    add(W, (-5.1, 4.0, -0.5), (-4.3, 12.6, 0.5), LEATHER, "scabbard", rot=(-28, 0, 0), origin=(-4.7, 12.0, 0),
        detail="engrave")
    add(W, (-5.2, 11.6, -0.65), (-4.2, 12.2, 0.65), SILVER, "scabbard_throat", rot=(-28, 0, 0),
        origin=(-4.7, 12.0, 0))
    add(W, (-5.05, 12.0, -0.3), (-4.35, 15.0, 0.3), LEATHER, "hilt", rot=(-28, 0, 0), origin=(-4.7, 12.0, 0),
        detail="stitch")
    add(W, (-5.5, 11.9, -1.1), (-3.9, 12.4, 1.1), SILVER, "sword_guard", rot=(-28, 0, 0), origin=(-4.7, 12.0, 0))
    if tier >= 2:
        add(W, (-4.85, 9.6, -2.6), (-4.55, 12.2, -2.3), TASSEL, "tassel_cord")
        s.cylinder(W, (-4.7, 9.1, -2.45), 0.45, 1.2, TASSEL, "tassel", axis="y", detail="fringe")
    add(W, (-4.2, 6.2, -2.75), (4.2, 12.2, -2.35), WHITE, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",))
    add(W, (-4.2, 6.2, 2.35), (4.2, 12.2, 2.75), WHITE, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 3:
        add(W, (3.7, 7.2, -2.4), (4.5, 12.2, 2.4), SILVER, "tasset", rot=(0, 0, 9), origin=(4.1, 12.2, 0),
            detail="engrave", trim=SKY, mirror_into=W)

    # ------------------------------------------------------------------ legs
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, UNDER, "trousers", mirror_into=LL, hide=("up",))
    add(RL, (3.95, 4.4, -0.4), (4.25, 11.8, 0.4), SKY, "trouser_stripe", mirror_into=LL)
    if tier >= 3:
        add(RL, (-0.2, 4.8, -2.95), (4.0, 7.9, -2.3), SILVER, "knee_guard", detail="cloud", mirror_into=LL,
            hide=("south",))

    # ------------------------------------------------------------------ feet
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.45, WHITE, "boot", mirror_into=LF, z_front=-2.8, hide=("down",))
    s.wrap(RF, LEG_R, 4.6, 5.4, 0.6, SKY, "boot_cuff", mirror_into=LF)
    add(RF, (-0.6, -0.3, -3.1), (4.4, 0.55, 2.55), SILVER if tier >= 2 else LEATHER, "sole", mirror_into=LF)
    if tier >= 3:
        add(RF, (0.3, 0.4, -3.35), (3.5, 2.2, -2.75), SILVER, "toe_guard", mirror_into=LF)
    anim = s.pulse([SPIRIT], 0.55, glint=["guan_top", "guan", "hairpin"]) if tier == 4 else (None, 0)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
