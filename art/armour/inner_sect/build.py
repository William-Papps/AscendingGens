"""Inner Sect I-IV (Jade & spiritual): the elite disciple. Builds all four tiers as Blockbench models.

    py art/armour/inner_sect/build.py

I: winged silver guan, deep-blue robe under a layered silver cloud collar, crystal sect seal (pulsing), lamellar shoulder
   guards, a sword sheathed across the back, silver belt, armoured boots.
II: + crystal bracers, side tassets, a tassel on the sword hilt.
III: + engraved breastplate, three-plate pauldrons with flanges, larger winged guan, knee guards.
IV: + twin crossed swords on the back, crystals on the pauldrons, a glint running over the guan wings.
Jade & spiritual: gems pulse from tier I; IV adds a second effect. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

BLUE = Material("deep_blue", _c("6F8FD6"), _c("4A68B5"), _c("354F96"), _c("263A75"), _c("172450"), accent=_c("8AA6E6"), kind="cloth")
SILVER = Material("silver", _c("FFFFFF"), _c("E3E9F2"), _c("C2CCDB"), _c("94A1B6"), _c("606C82"), accent=_c("4A68B5"), kind="metal")
CRYSTAL = Material("crystal", _c("FFFFFF"), _c("E2F1FF"), _c("A9D4FF"), _c("71ACEE"), _c("4479C2"), kind="jade")
LEATHER = Material("dark_leather", _c("5C5560"), _c("454049"), _c("343038"), _c("252228"), _c("161418"),
                   accent=_c("6C6670"), kind="lacquer")
TASSEL = Material("tassel", _c("CFE4FF"), _c("9CC2F0"), _c("6E9CDB"), _c("4C77B5"), _c("2F4F86"), kind="cloth")
UNDER = Material("inner_ivory", _c("FFFDF4"), _c("F2EBD8"), _c("E0D6BC"), _c("BCB096"), _c("8A806C"), kind="cloth")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def sword(s, group, angle, z, key, length=16.0):
    """A sheathed sword across the back: scabbard, silver guard, wrapped grip and pommel."""
    o = (0, 18.4, z)
    s.add(group, (-0.55, 18.4 - length / 2, z - 0.3), (0.55, 18.4 + length / 2 - 3.2, z + 0.3), LEATHER, key + "_sheath",
          rot=(0, 0, angle), origin=o, detail="engrave", trim=SILVER)
    s.add(group, (-1.5, 18.4 + length / 2 - 3.4, z - 0.45), (1.5, 18.4 + length / 2 - 2.8, z + 0.45), SILVER,
          key + "_guard", rot=(0, 0, angle), origin=o)
    s.add(group, (-0.4, 18.4 + length / 2 - 2.8, z - 0.3), (0.4, 18.4 + length / 2, z + 0.3), LEATHER, key + "_grip",
          rot=(0, 0, angle), origin=o, detail="stitch")
    s.add(group, (-0.55, 18.4 + length / 2, z - 0.4), (0.55, 18.4 + length / 2 + 0.7, z + 0.4), SILVER,
          key + "_pommel", rot=(0, 0, angle), origin=o)


def build(tier):
    s = SetBuilder(f"inner_sect_{tier}", HERE, display=f"Inner Sect {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: winged guan
    add(H, (-1.6, 31.9, -1.9), (1.6, 34.4, 1.9), SILVER, "guan", detail="engrave", hide=("down",))
    add(H, (-1.8, 34.2, -2.1), (1.8, 34.7, 2.1), BLUE, "guan_top")
    wl = 3.6 if tier < 3 else 5.0
    for k in range(2 if tier < 3 else 3):
        add(H, (1.6, 32.7 + 0.55 * k, -0.25), (1.6 + wl - 0.8 * k, 33.3 + 0.55 * k, 0.25), SILVER, f"guan_wing{k}",
            rot=(0, 0, 24 + 10 * k), origin=(1.6, 33.0, 0), trim=BLUE, mirror_into=H, name=f"guan_wing_{k}")
    s.gem(H, (0, 33.2, -2.1), 0.8, CRYSTAL, "guan_crystal")
    s.wrap(H, HEAD, 29.1, 29.7, 0.4, BLUE, "headband")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, BLUE, "robe")
    # the robe opens down the front onto the under-robe, edged in silver
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), UNDER, "under_robe", hide=("south",))
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), SILVER, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    for k, (y0, w) in enumerate(((22.6, 4.9), (21.2, 4.2), (19.9, 3.2))):
        add(B, (-w, y0, -3.0 - 0.15 * k), (w, y0 + 2.3, -2.4), SILVER, f"cloud_collar{k}", rot=(-10, 0, 0),
            origin=(0, y0 + 2.3, -2.7), detail="cloud", hide=("south",), name=f"cloud_collar_{k}")
    add(B, (-4.9, 21.4, 2.4), (4.9, 24.6, 3.0), SILVER, "collar_back", rot=(10, 0, 0), origin=(0, 24.6, 2.7),
        detail="cloud", hide=("north",))
    if tier >= 3:
        add(B, (-4.5, 13.4, -3.0), (4.5, 19.8, -2.45), SILVER, "breastplate", detail="engrave", hide=("south",))
    s.roundel(B, (0, 17.4, -3.15), 1.3, 0.4, SILVER, "seal_mount")
    s.gem(B, (0, 17.4, -3.45), 1.0, CRYSTAL, "seal_crystal")
    if tier == 4:
        sword(s, B, 34, 3.2, "sword_a")
        sword(s, B, -34, 3.6, "sword_b")
    else:
        sword(s, B, 34, 3.2, "sword_a")
    if tier >= 2:
        add(B, (-4.6, 25.4, 2.9), (-4.3, 27.8, 3.2), TASSEL, "sword_tassel_cord", rot=(0, 0, 34), origin=(0, 18.4, 3.2))

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, BLUE, "sleeve", mirror_into=LA)
    n = 2 if tier < 3 else 3
    for k in range(n):
        s.arc_plate(RA, (5.4, 21.1, 0), 3.4 + 0.3 * k, 6 - 28 * k, 3.6, 0.6, 5.8 - 0.2 * k, SILVER, f"guard{k}",
                    detail="plates" if k else "engrave", edge=BLUE, mirror_into=LA, name=f"guard_{k}")
    if tier >= 3:
        for zs in (-1, 1):
            z0, z1 = (-3.5, -2.95) if zs < 0 else (2.95, 3.5)
            add(RA, (4.5, 18.8, z0), (8.8, 23.9, z1), SILVER, "guard_flange", rot=(-11 * zs, 0, -12),
                origin=(6.6, 23.9, (z0 + z1) / 2), detail="plates", trim=BLUE, mirror_into=LA,
                name="guard_flange_" + ("front" if zs < 0 else "back"))
    if tier == 4:
        s.gem(RA, (9.6, 20.2, 0), 0.9, CRYSTAL, "guard_crystal", rot=(45, 0, 0), mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.5, SILVER, "bracer", detail="engrave", mirror_into=LA)
    if tier >= 2:
        s.gem(RA, (8.6, 14.0, 0), 0.7, CRYSTAL, "bracer_crystal", mirror_into=LA)

    # ------------------------------------------------------------------ waist
    add(W, (-3.6, 4.6, -2.7), (3.6, 12.3, -2.4), BLUE, "robe_front", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-1.3, 4.6, -2.8), (1.3, 12.3, -2.55), UNDER, "robe_front_inner", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-3.6, 4.4, 2.4), (3.6, 12.3, 2.7), BLUE, "robe_back", rot=(6, 0, 0), origin=(0, 12.3, 2.55), hide=("north",))
    s.wrap(W, BODY, 12.0, 13.3, 0.6, SILVER, "belt", detail="engrave")
    s.gem(W, (0, 12.65, -3.05), 0.75, CRYSTAL, "belt_crystal")
    add(W, (-4.2, 6.0, -2.75), (4.2, 12.2, -2.35), BLUE, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",), detail="cloud")
    add(W, (-4.2, 6.0, 2.35), (4.2, 12.2, 2.75), BLUE, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 2:
        add(W, (3.7, 6.6, -2.5), (4.55, 12.2, 2.5), SILVER, "tasset", rot=(0, 0, 9), origin=(4.1, 12.2, 0),
            detail="plates", trim=BLUE, mirror_into=W)

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, BLUE, "trousers", mirror_into=LL, hide=("up",))
    if tier >= 3:
        add(RL, (-0.2, 4.8, -2.95), (4.0, 7.9, -2.3), SILVER, "knee_guard", detail="cloud", mirror_into=LL,
            hide=("south",))
    s.wrap(RF, LEG_R, 0.5, 5.2, 0.5, SILVER, "boot", detail="engrave", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), SILVER, "sole", mirror_into=LF)
    s.wrap(RF, LEG_R, 4.8, 5.6, 0.65, BLUE, "boot_cuff", mirror_into=LF)
    glint = [f"guan_wing{k}" for k in range(3)] if tier == 4 else None
    anim = s.pulse([CRYSTAL], 0.5, glint=glint)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
