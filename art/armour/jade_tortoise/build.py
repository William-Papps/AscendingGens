"""Jade Tortoise I-IV (Cultivation): the immovable defender. Builds all four tiers as Blockbench models.

    py art/armour/jade_tortoise/build.py

I: domed hex-scute helm with a bronze rim, tortoise carapace on the back, rounded shell pauldrons, leather under-armour,
   shell toe caps.
II: + segmented plastron over the chest and belly, shell bracers.
III: + three-plate pauldrons, knee shells, a flared shell neck guard on the helm, side tassets.
IV: + jade set into the carapace and helm (pulsing), raised scute ridge, tortoise-head crest.
Cultivation: only tier IV glows. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

SHELL = Material("shell", _c("C3E09B"), _c("94C06B"), _c("6F9F4C"), _c("527C37"), _c("314E20"), accent=_c("A9CF82"), kind="lacquer")
UMBER = Material("umber", _c("A98563"), _c("87654A"), _c("6B4D37"), _c("4F3727"), _c("2F2017"), accent=_c("957358"), kind="cloth")
PLASTRON = Material("plastron", _c("F4E3A8"), _c("E3CB82"), _c("CDB062"), _c("A68C45"), _c("6E5C2C"), kind="lacquer")
BRONZE = Material("bronze", _c("F0CC8A"), _c("D9A85E"), _c("B9873F"), _c("8C6229"), _c("5A3D17"), accent=_c("5A3D17"), kind="metal")
JADE = Material("jade_glow", _c("F2FFF9"), _c("C4FBE5"), _c("84ECC6"), _c("4FC9A0"), _c("2A9A76"), kind="glow")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def build(tier):
    s = SetBuilder(f"jade_tortoise_{tier}", HERE, display=f"Jade Tortoise {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    glow = tier == 4
    # ------------------------------------------------------------------ head: domed shell helm
    s.wrap(H, HEAD, 28.8, 31.0, 0.55, SHELL, "helm_band", detail="hex")
    s.cone_plates(H, (0, 34.0, 0), 5.3, 30, 12, 0.6, SHELL, "helm_dome", detail="hex", hide=("north",))
    s.wrap(H, HEAD, 28.6, 29.2, 0.8, BRONZE, "helm_rim", detail="engrave")
    add(H, (-0.5, 33.8, -0.5), (0.5, 34.6, 0.5), BRONZE, "helm_knob")
    if tier >= 3:
        add(H, (-4.8, 24.6, 3.9), (4.8, 29.2, 5.0), SHELL, "neck_shell", rot=(16, 0, 0), origin=(0, 29.2, 4.45),
            detail="hex", hide=("north",))
        add(H, (4.0, 25.2, -2.6), (5.1, 29.0, 3.6), SHELL, "cheek_shell", rot=(0, 0, -10), origin=(4.5, 29.0, 0),
            detail="hex", mirror_into=H)
    if tier == 4:
        add(H, (-1.2, 29.4, -6.3), (1.2, 31.2, -4.6), SHELL, "crest_head", detail="hex")
        add(H, (-0.8, 29.2, -6.9), (0.8, 30.4, -6.0), UMBER, "crest_beak")
        for x in (-0.75, 0.75):
            s.gem(H, (x, 30.6, -6.35), 0.45, JADE, "crest_eye", name=f"crest_eye_{x:+.1f}")
        s.gem(H, (0, 34.9, 0), 1.1, JADE, "helm_jade", rot=(45, 45, 0))

    # ------------------------------------------------------------------ body: leather, carapace, plastron
    s.wrap(B, BODY, 12.3, 24.1, 0.3, UMBER, "under_armour", detail="stitch")
    depth = 1.9 if tier < 4 else 2.3
    add(B, (-4.9, 12.8, 2.4), (4.9, 24.2, 2.4 + depth), SHELL, "carapace", detail="hex", hide=("north",))
    add(B, (-4.2, 13.4, 2.4 + depth - 0.1), (4.2, 23.6, 2.4 + depth + 0.6), SHELL, "carapace_top", detail="hex",
        hide=("north",))
    add(B, (-5.1, 12.4, 2.3), (5.1, 13.2, 2.6 + depth), BRONZE, "carapace_rim", hide=("north",))
    if tier == 4:
        add(B, (-0.7, 13.6, 2.4 + depth + 0.4), (0.7, 23.4, 2.4 + depth + 1.3), SHELL, "scute_ridge", detail="hex")
        for k, y in enumerate((15.4, 18.6, 21.8)):
            s.gem(B, (0, y, 2.4 + depth + 1.35), 1.0, JADE, "carapace_jade", rot=(0, 0, 45), name=f"carapace_jade_{k}")
    if tier >= 2:
        for k, (y0, y1) in enumerate(((13.0, 16.4), (16.6, 20.0), (20.2, 23.6))):
            add(B, (-4.3 + 0.2 * k, y0, -3.05), (4.3 - 0.2 * k, y1, -2.4), PLASTRON, f"plastron{k}",
                rot=(-3 * (k - 1), 0, 0), origin=(0, (y0 + y1) / 2, -2.7), detail="groove", hide=("south",))
    else:
        add(B, (-3.6, 14.0, -2.9), (3.6, 22.6, -2.4), PLASTRON, "breast_shell", detail="groove", hide=("south",))
    for x in (-4.1, 4.1):
        s.gem(B, (x, 23.4, -2.6), 0.55, BRONZE, "rivet", emissive=False, name=f"rivet_{x:+.0f}")

    # ------------------------------------------------------------------ arms: rounded shell pauldrons
    s.wrap(RA, ARM_R, 15.8, 24.1, 0.3, UMBER, "sleeve", mirror_into=LA)
    plates = 2 if tier < 3 else 3
    for k in range(plates):
        s.arc_plate(RA, (5.3, 21.0, 0), 3.4 + 0.25 * k, 8 - 30 * k, 3.6, 0.85, 6.0 - 0.3 * k, SHELL, f"pauldron{k}",
                    detail="hex", edge=BRONZE if k == 0 else None, mirror_into=LA, name=f"pauldron_{k}")
    for zs in (-1, 1):
        z0, z1 = (-3.5, -2.9) if zs < 0 else (2.9, 3.5)
        add(RA, (4.4, 19.0, z0), (8.6, 23.9, z1), SHELL, "pauldron_cap", rot=(-10 * zs, 0, -10),
            origin=(6.5, 23.9, (z0 + z1) / 2), detail="hex", mirror_into=LA,
            name="pauldron_cap_" + ("front" if zs < 0 else "back"))
    if tier >= 2:
        add(RA, (8.0, 12.6, -2.6), (8.75, 16.4, 2.6), SHELL, "bracer_shell", detail="hex", mirror_into=LA)
        s.wrap(RA, ARM_R, 12.4, 16.2, 0.4, UMBER, "bracer", mirror_into=LA)
    else:
        s.wrap(RA, ARM_R, 12.4, 15.8, 0.35, UMBER, "cuff", mirror_into=LA)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 12.0, 13.3, 0.6, BRONZE, "belt", detail="engrave")
    add(W, (-4.2, 7.0, -2.8), (4.2, 12.2, -2.4), UMBER, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.6),
        detail="stitch", hide=("south",))
    add(W, (-4.2, 7.0, 2.4), (4.2, 12.2, 2.8), UMBER, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.6),
        hide=("north",))
    if tier >= 3:
        add(W, (3.7, 6.8, -2.6), (4.7, 12.2, 2.6), SHELL, "tasset", rot=(0, 0, 10), origin=(4.2, 12.2, 0),
            detail="hex", mirror_into=W)

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.4, 12.0, 0.3, UMBER, "trousers", mirror_into=LL, hide=("up",))
    if tier >= 3:
        add(RL, (-0.1, 4.8, -3.0), (3.9, 7.8, -2.35), SHELL, "knee_shell", rot=(-8, 0, 0), origin=(1.9, 7.8, -2.7),
            detail="hex", mirror_into=LL, hide=("south",))
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.5, UMBER, "boot", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.7, -0.3, -3.3), (4.5, 0.6, 2.7), BRONZE, "sole", mirror_into=LF)
    add(RF, (-0.3, 0.3, -3.6), (4.1, 2.6, -2.8), SHELL, "toe_shell", detail="hex", mirror_into=LF)
    s.wrap(RF, LEG_R, 4.6, 5.4, 0.65, BRONZE, "boot_cuff", mirror_into=LF)
    anim = s.pulse([JADE], 0.5, glint=["helm_rim", "helm_knob"]) if glow else (None, 0)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
