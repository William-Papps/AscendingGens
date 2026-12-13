"""Cloud Walker I-IV (Soul-forged): the sky walker. Builds all four tiers as Blockbench models.

    py art/armour/cloud_walker/build.py

I: silver circlet with a cloud gem, pale robe with a cloud collar, cloud-puff pauldrons, cloud boots (clouds at the feet),
   a glowing sky gem at the heart.
II: + larger clouds, floating wisps beside the shoulders, silver bracers with cloud cuffs.
III: + cloud crown, layered cloud pauldrons, cloud skirt, wisps at the boots.
IV: + a great cloud mantle on the back, more wisps, the clouds shimmer as they drift.
Soul-forged: flowing glow; IV drifting shimmer. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

CLOUD = Material("cloud", _c("FFFFFF"), _c("F7FAFF"), _c("E9F1FB"), _c("CDDBEE"), _c("9DB0CC"), kind="cloth")
CLOUD_BLUE = Material("cloud_blue", _c("F4FAFF"), _c("DCEBFA"), _c("C2DAF2"), _c("9EBFE3"), _c("6F92BE"), kind="cloth")
PALE = Material("pale_blue", _c("DCEEFF"), _c("B9DBF7"), _c("98C5EE"), _c("75A6D6"), _c("4C77A6"), accent=_c("F0F8FF"), kind="cloth")
SILVER = Material("silver", _c("FFFFFF"), _c("E4ECF3"), _c("C4D1DC"), _c("97A8B6"), _c("637483"), accent=_c("98C5EE"), kind="metal")
# the dark layer: storm-sky navy under the pale robe (value structure: navy, pale blue, white clouds, silver)
STORM = Material("storm_robe", _c("8AA2D2"), _c("5670A8"), _c("3A5084"), _c("263864"), _c("141E40"), accent=_c("DCEEFF"), kind="cloth")
SKY = Material("sky_gem", _c("FFFFFF"), _c("DDF5FF"), _c("A8E2FF"), _c("6FC2F2"), _c("3E8FCB"), kind="glow")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def build(tier):
    s = SetBuilder(f"cloud_walker_{tier}", HERE, display=f"Cloud Walker {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    grow = {1: 1.0, 2: 1.2, 3: 1.35, 4: 1.5}[tier]
    # ------------------------------------------------------------------ head
    s.wrap(H, HEAD, 29.4, 30.2, 0.4, SILVER, "circlet", detail="engrave")
    s.gem(H, (0, 29.8, -4.7), 0.9, SKY, "circlet_gem")
    if tier >= 3:
        for k, (x, z, sz) in enumerate(((0, -2.0, 2.8), (-3.0, 0.4, 2.4), (3.0, 0.4, 2.4), (0, 2.6, 2.6))):
            s.cloud(H, (x, 32.8 + (0.4 if k == 0 else 0), z), sz, CLOUD, "crown_cloud", alt=CLOUD_BLUE,
                    name=f"crown_cloud_{k}")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, PALE, "robe")
    # the pale robe opens down the front onto a storm-navy under-robe, edged in silver
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), STORM, "under_robe", hide=("south",))
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), SILVER, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    add(B, (-0.7, 16.8, -2.85), (0.7, 24.7, -2.6), CLOUD, "lapel", rot=(0, 0, -28), origin=(0, 20.8, -2.7))
    for k, (x, z) in enumerate(((-2.6, -2.6), (2.6, -2.6), (0, 2.6))):
        s.cloud(B, (x, 23.8, z), 2.8 * min(grow, 1.25), CLOUD, "collar_cloud", alt=CLOUD_BLUE, name=f"collar_cloud_{k}",
                parts=3)
    s.roundel(B, (0, 19.0, -2.95), 1.35, 0.35, SILVER, "heart_mount")
    s.gem(B, (0, 19.0, -3.25), 0.95, SKY, "heart_gem")
    if tier == 4:
        for k, (x, y, sz) in enumerate(((-2.2, 20.6, 3.6), (2.0, 21.2, 3.4), (0.0, 17.4, 4.0), (-2.6, 14.6, 3.0),
                                        (2.6, 14.4, 3.0))):
            s.cloud(B, (x, y, 3.6), sz, CLOUD, "mantle_cloud", alt=CLOUD_BLUE, name=f"mantle_cloud_{k}", parts=3)

    # ------------------------------------------------------------------ arms: cloud-puff pauldrons
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, PALE, "sleeve", mirror_into=LA)
    s.cloud(RA, (6.4, 24.2, 0), 3.6 * grow, CLOUD, "shoulder_cloud", alt=CLOUD_BLUE, mirror_into=LA)
    if tier >= 3:
        s.cloud(RA, (8.2, 21.6, -0.2), 2.6 * grow, CLOUD_BLUE, "shoulder_cloud_low", alt=CLOUD, mirror_into=LA)
    if tier >= 2:
        # detached wisps floating beside the shoulder
        for k, (dy, dz, sz) in enumerate(((2.4, 2.6, 1.4), (0.6, -3.2, 1.1)) if tier < 4 else
                                          ((2.4, 2.6, 1.5), (0.6, -3.2, 1.2), (-1.6, 3.4, 1.0))):
            s.cloud(RA, (10.2, 22.6 + dy, dz), sz, CLOUD, "wisp", mirror_into=LA, name=f"wisp_{k}", parts=3)
        s.wrap(RA, ARM_R, 12.4, 15.6, 0.45, SILVER, "bracer", detail="engrave", mirror_into=LA)
        s.cloud(RA, (6.0, 12.8, -1.2), 2.4, CLOUD, "cuff_cloud", mirror_into=LA, parts=3)
    else:
        s.wrap(RA, ARM_R, 12.4, 15.2, 0.35, CLOUD, "cuff", mirror_into=LA)

    # ------------------------------------------------------------------ waist
    # knee-length robe flaps, pale over storm navy
    add(W, (-3.6, 4.6, -2.7), (3.6, 12.3, -2.4), PALE, "robe_front", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-1.3, 4.6, -2.8), (1.3, 12.3, -2.55), STORM, "robe_front_inner", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-3.6, 4.4, 2.4), (3.6, 12.3, 2.7), PALE, "robe_back", rot=(6, 0, 0), origin=(0, 12.3, 2.55), hide=("north",))
    s.wrap(W, BODY, 12.0, 13.3, 0.6, SILVER, "belt", detail="engrave")
    add(W, (-4.2, 6.4, -2.75), (4.2, 12.2, -2.35), PALE, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        detail="cloud", hide=("south",))
    add(W, (-4.2, 6.4, 2.35), (4.2, 12.2, 2.75), PALE, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 3:
        for k, (x, z) in enumerate(((-3.4, -2.4), (3.4, -2.4), (4.4, 0.6), (-4.4, 0.6))):
            s.cloud(W, (x, 10.6, z), 2.4, CLOUD, "skirt_cloud", alt=CLOUD_BLUE, name=f"skirt_cloud_{k}", parts=3)

    # ------------------------------------------------------------------ legs and feet: cloud boots
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, STORM, "trousers", mirror_into=LL, hide=("up",))
    s.wrap(RF, LEG_R, 2.2, 5.0, 0.45, SILVER, "boot_shaft", detail="engrave", mirror_into=LF, hide=("down",))
    s.cloud(RF, (1.9, 1.0, -0.6), 4.4 * min(grow, 1.3), CLOUD, "foot_cloud", alt=CLOUD_BLUE, mirror_into=LF, flat=0.55)
    add(RF, (-0.6, -0.3, -2.6), (4.4, 0.4, 2.2), CLOUD_BLUE, "sole", mirror_into=LF)
    if tier >= 3:
        s.cloud(RF, (4.6, 3.6, 1.8), 1.3, CLOUD, "boot_wisp", mirror_into=LF, parts=3)
    anim = s.pulse([SKY], 0.45, glint=(["shoulder_cloud", "collar_cloud", "mantle_cloud", "crown_cloud"]
                                         if tier == 4 else None), glint_amount=0.3)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
