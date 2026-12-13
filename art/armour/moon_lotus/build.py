"""Moon Lotus I-IV (Jade & spiritual): the lunar lotus cultivator. Builds all four tiers as Blockbench models.

    py art/armour/moon_lotus/build.py

I: six-petal lotus crown, white robe with a lavender sash, silver collar, moonstone at the heart (pulsing), lotus shoulder
   caps, petal skirt, silver bracers and boots.
II: + silver crescent moon on the back, moonstones on the bracers, second petal ring on the shoulders.
III: + double lotus crown with a crescent behind it, long flowing sleeve panels, lotus knee caps.
IV: + full-moon disc behind the crescent, petal cape, a moon glint travelling over the crescents.
Jade & spiritual: gems pulse from tier I; IV adds a second effect. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

MOON = Material("moon_white", _c("FFFFFF"), _c("F6F5FB"), _c("E7E5F2"), _c("CBC7DE"), _c("9A94B6"), accent=_c("D8CCF0"), kind="cloth")
LAVENDER = Material("lavender", _c("EEE3FF"), _c("D4C1F2"), _c("B9A0E0"), _c("977DC0"), _c("66528C"), accent=_c("F3EAFF"), kind="cloth")
PETAL = Material("lotus_petal", _c("FFFFFF"), _c("FBF2FA"), _c("F0DDEF"), _c("D7BCD9"), _c("A988AE"), kind="cloth")
SILVER = Material("silver", _c("FFFFFF"), _c("E3E7EF"), _c("C3CAD8"), _c("97A0B3"), _c("646C80"), accent=_c("B9A0E0"), kind="metal")
MOONSTONE = Material("moonstone", _c("FFFFFF"), _c("EEF4FF"), _c("CFDCFF"), _c("A8B8F0"), _c("7684C8"), kind="jade")
# the dark layer the white robe was missing: a midnight-violet under-robe (value structure: dark, white, silver)
MIDNIGHT = Material("midnight_robe", _c("948ACA"), _c("625AA0"), _c("453C7E"), _c("2E285E"), _c("1A163C"), accent=_c("D8CCF0"), kind="cloth")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def build(tier):
    s = SetBuilder(f"moon_lotus_{tier}", HERE, display=f"Moon Lotus {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: lotus crown, crescent
    s.wrap(H, HEAD, 30.6, 31.4, 0.4, SILVER, "circlet", detail="engrave")
    s.lotus(H, (0, 32.0, 0), 6, 2.6, 1.7, 42, PETAL, "crown_petal", alt=LAVENDER, radius=1.0)
    if tier >= 3:
        s.lotus(H, (0, 32.2, 0), 8, 3.4, 1.9, 58, PETAL, "crown_outer", alt=LAVENDER, radius=1.8, yaw0=22.5)
        s.crescent(H, (0, 32.0, 5.0), 4.4, 1.3, 0.5, SILVER, "head_crescent", start=200, end=340, segs=6)
    s.gem(H, (0, 32.6, 0), 1.0, MOONSTONE, "crown_stone", rot=(45, 45, 0))
    if tier == 4:
        s.roundel(H, (0, 31.4, 5.6), 2.7, 0.35, MOONSTONE, "moon_disc", emissive=True)

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, MOON, "robe")
    # the white over-robe opens down the front onto the midnight under-robe, edged in silver
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), MIDNIGHT, "under_robe", hide=("south",), detail="stars")
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), SILVER, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    add(B, (-0.7, 16.8, -2.85), (0.7, 24.7, -2.6), LAVENDER, "lapel", rot=(0, 0, -28), origin=(0, 20.8, -2.7))
    s.wrap(B, BODY, 22.9, 24.6, 0.75, SILVER, "collar", detail="engrave")
    s.roundel(B, (0, 19.6, -2.95), 1.4, 0.35, SILVER, "heart_mount")
    s.gem(B, (0, 19.6, -3.25), 1.0, MOONSTONE, "heart_stone")
    if tier >= 2:
        s.crescent(B, (0, 18.6, 3.3), 4.1, 2.2, 0.7, SILVER, "back_crescent", start=210, end=330 + 20 * (tier >= 3),
                   segs=6)
    if tier == 4:
        s.roundel(B, (0, 18.6, 3.05), 2.9, 0.3, MOON, "back_moon")
        for k in range(5):
            add(B, (-4.4 + 1.8 * k, 12.0 + (k % 2) * 0.8, 2.9), (-2.8 + 1.8 * k, 23.0, 3.25), PETAL,
                "cape_petal" if k % 2 else "cape_petal_b", rot=(6, 0, 0), origin=(-3.6 + 1.8 * k, 23.0, 3.1),
                hide=("north",), name=f"cape_petal_{k}")

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, MOON, "sleeve", mirror_into=LA)
    s.lotus(RA, (6.1, 23.9, 0), 6, 2.4, 1.9, 62, PETAL, "shoulder_petal", alt=LAVENDER, radius=1.4, mirror_into=LA)
    if tier >= 2:
        s.lotus(RA, (6.1, 23.7, 0), 6, 3.0, 2.0, 74, LAVENDER, "shoulder_outer", alt=PETAL, radius=2.0, yaw0=30,
                mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.45, SILVER, "bracer", detail="engrave", mirror_into=LA)
    if tier >= 2:
        s.gem(RA, (8.55, 14.0, 0), 0.8, MOONSTONE, "bracer_stone", mirror_into=LA)
    if tier >= 3:
        for zs in (-1, 1):
            z = -2.6 if zs < 0 else 2.6
            add(RA, (3.9, 8.6, z - 0.25), (8.1, 15.4, z + 0.25), MOON, "sleeve_panel", rot=(-8 * zs, 0, 0),
                origin=(6.0, 15.4, z), detail="cloud", mirror_into=LA, name=f"sleeve_panel_{zs:+d}")

    # ------------------------------------------------------------------ waist
    # knee-length robe flaps (white over midnight) under the petal skirt
    add(W, (-3.6, 4.6, -2.7), (3.6, 12.3, -2.4), MOON, "robe_front", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-1.3, 4.6, -2.8), (1.3, 12.3, -2.55), MIDNIGHT, "robe_front_inner", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-3.6, 4.4, 2.4), (3.6, 12.3, 2.7), MOON, "robe_back", rot=(6, 0, 0), origin=(0, 12.3, 2.55), hide=("north",))
    s.wrap(W, BODY, 12.0, 13.3, 0.6, LAVENDER, "sash", detail="stitch")
    for k in range(10):
        import math
        a = 36.0 * k
        px, pz = 4.6 * math.sin(math.radians(a)), 3.2 * math.cos(math.radians(a))
        add(W, (px - 1.1, 7.6, pz - 0.15), (px + 1.1, 12.2, pz + 0.15), PETAL if k % 2 else LAVENDER,
            "skirt_petal" if k % 2 else "skirt_petal_b", rot=(-10, a, 0), origin=(px, 12.2, pz),
            name=f"skirt_petal_{k}")

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, MIDNIGHT, "trousers", mirror_into=LL, hide=("up",))
    if tier >= 3:
        s.lotus(RL, (1.9, 6.0, -2.4), 5, 1.6, 1.3, 50, PETAL, "knee_lotus", alt=LAVENDER, radius=0.5, axis="y",
                mirror_into=LL)
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.45, SILVER, "boot", detail="engrave", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.2), (4.45, 0.6, 2.6), SILVER, "sole", mirror_into=LF)
    s.wrap(RF, LEG_R, 4.6, 5.4, 0.6, LAVENDER, "boot_cuff", mirror_into=LF)
    glint = ["head_crescent0", "head_crescent1", "head_crescent2", "head_crescent3", "head_crescent4",
             "head_crescent5"] if tier == 4 else None
    anim = s.pulse([MOONSTONE], 0.45, glint=glint)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
