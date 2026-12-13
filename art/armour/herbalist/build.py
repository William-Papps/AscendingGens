"""Herbalist I-IV (Mortal): the wandering healer. Builds all four tiers as editable Blockbench models.

    py art/armour/herbalist/build.py

I: linen hood with an open face, linen robe with a rope sash, one leaf-shaped shoulder plate, bark wrist guards,
   herb pouch and vial on the belt, bark boots.
II: + moss vest, a second layered leaf on each shoulder, sprigs tucked in the hood, second pouch and gourd.
III: + woven herb basket on the back (straps over the chest), leaf bracers, leaf-tied gaiters.
IV: + leaf crown on the hood, flower garland across the chest, third shoulder leaf with a blossom, bronze mortar charm.
Mortal: no glow, no animation. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

LINEN = Material("linen", _c("FBF7EC"), _c("EEE6D2"), _c("DDD2B8"), _c("BBAE90"), _c("8E8266"), accent=_c("C9BC9C"), kind="cloth")
MOSS = Material("moss", _c("B6CC8A"), _c("93AD69"), _c("778F51"), _c("5C7040"), _c("3B4828"), accent=_c("A6BD7C"), kind="cloth")
BARK = Material("bark", _c("B08A64"), _c("8E6A48"), _c("704F33"), _c("543925"), _c("352315"), accent=_c("9C7A55"), kind="wood")
LEAF = Material("herb_leaf", _c("B4E58F"), _c("86C95E"), _c("62A83E"), _c("47842B"), _c("2B5419"), kind="cloth")
ROPE = Material("rope", _c("E8D3A0"), _c("CFB57C"), _c("B39860"), _c("8C7446"), _c("5C4A2B"), kind="cloth")
CANE = Material("cane", _c("F1DDA2"), _c("DDC27C"), _c("C4A55C"), _c("9C8040"), _c("66532A"), kind="wood")
CLAY = Material("clay", _c("F0C4A0"), _c("D9A27A"), _c("BD845C"), _c("956445"), _c("62402B"), kind="stone")
GOURD = Material("gourd", _c("F2DE9A"), _c("DCC06A"), _c("BFA04A"), _c("957A33"), _c("62501F"), kind="lacquer")
BLOSSOM = Material("blossom", _c("FFE3EE"), _c("F7C0D6"), _c("EB9CBC"), _c("CC7598"), _c("8E4B66"), kind="cloth")
SUNFLOWER = Material("sun_petal", _c("FFF6BF"), _c("F8E384"), _c("EBC94D"), _c("C9A132"), _c("8A6C1D"), kind="cloth")
BRONZE = Material("bronze", _c("F0CC8A"), _c("D9A85E"), _c("B9873F"), _c("8C6229"), _c("5A3D17"), kind="metal")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def leaf_plate(s, group, center, length, width, yaw, tilt, key, mirror_into=None, name=None):
    """A flat leaf (a diamond: a square plate yawed 45 degrees, stretched) with its vein (groove), tilted."""
    x, y, z = center
    s.add(group, (x - width / 2, y - 0.18, z - length / 2), (x + width / 2, y + 0.18, z + length / 2), LEAF, key,
          rot=(tilt[0], yaw, tilt[1]), origin=center, detail="groove", mirror_into=mirror_into, name=name)


def build(tier):
    s = SetBuilder(f"herbalist_{tier}", HERE, display=f"Herbalist {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: hood with an open face
    hood = LINEN if tier < 3 else MOSS
    add(H, (-4.55, 32.0, -4.5), (4.55, 32.95, 4.75), hood, "hood_top", hide=("down",))
    add(H, (4.0, 24.4, -4.3), (4.75, 32.2, 4.75), hood, "hood_side", mirror_into=H, hide=("west",))
    add(H, (-4.55, 24.1, 4.0), (4.55, 32.2, 4.8), hood, "hood_back", hide=("north",))
    add(H, (-4.65, 30.7, -4.75), (4.65, 32.4, -4.2), BARK if tier >= 2 else hood, "hood_brow", hide=("south",))
    add(H, (3.5, 24.6, -4.75), (4.75, 31.0, -4.2), BARK if tier >= 2 else hood, "hood_cheek", mirror_into=H,
        hide=("south",))
    add(H, (-1.6, 30.9, 4.2), (1.6, 33.7, 6.6), hood, "hood_peak", rot=(-32, 0, 0), origin=(0, 32.2, 4.6))
    if tier >= 2:
        for k, (yaw, tz) in enumerate(((20, -40), (-15, -62))):
            leaf_plate(s, H, (4.9, 30.6 + 0.5 * k, 1.2 - 0.9 * k), 2.6, 1.1, yaw, (12, tz), f"sprig{k}", mirror_into=None,
                       name=f"sprig_{k}")
    if tier == 4:
        for k in range(7):
            a = -90 + 30 * k
            import math
            x, z = 4.0 * math.sin(math.radians(a)), -4.0 * math.cos(math.radians(a))
            leaf_plate(s, H, (x * 1.05, 33.4, z * 1.05), 2.4, 1.0, a, (-35, 0), "crown_leaf", name=f"crown_leaf_{k}")
        s.gem(H, (0, 33.3, -4.9), 0.9, BLOSSOM, "crown_flower", emissive=False)

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, LINEN, "robe")
    # the robe opens down the front onto the under-robe, edged in metal
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), MOSS, "under_robe", hide=("south",))
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), BARK, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    add(B, (-0.6, 17.0, -2.85), (0.6, 24.6, -2.45), BARK, "lapel", rot=(0, 0, -25), origin=(0, 20.8, -2.6))
    if tier >= 2:
        for side in (-1, 1):
            add(B, (0.9 if side > 0 else -4.55, 13.0, -2.95), (4.55 if side > 0 else -0.9, 23.9, -2.5), MOSS,
                "vest_front", detail="stitch", hide=("south",), name=f"vest_front_{side:+d}")
        add(B, (-4.55, 13.0, 2.5), (4.55, 23.9, 2.95), MOSS, "vest_back", detail="stitch", hide=("north",))
    if tier >= 3:
        # woven herb basket on the back, herbs spilling out of the top
        add(B, (-3.3, 14.6, 3.1), (3.3, 23.2, 7.0), CANE, "basket", detail="weave", hide=("north",))
        add(B, (-3.5, 22.6, 2.9), (3.5, 23.4, 7.2), BARK, "basket_rim")
        for k, (x, z, h, rz) in enumerate(((-1.8, 4.6, 3.2, 14), (0.2, 5.6, 4.0, -6), (1.9, 4.4, 2.8, -18))):
            add(B, (x - 0.15, 23.0, z - 0.15), (x + 0.15, 23.0 + h, z + 0.15), LEAF, f"herb_stem{k % 2}",
                rot=(0, 0, rz), origin=(x, 23.0, z), name=f"herb_stem_{k}")
            leaf_plate(s, B, (x - rz * 0.03, 23.0 + h, z), 1.8, 0.9, 40 * k, (30, rz), f"herb_leaf{k % 2}",
                       name=f"herb_leaf_{k}")
        for x in (-2.6, 2.6):
            add(B, (x - 0.4, 13.0, -3.0), (x + 0.4, 24.4, -2.7), BARK, "basket_strap", name=f"basket_strap_{x:+.0f}")
    if tier == 4:
        # flower garland from the right shoulder down to the left hip
        for k in range(5):
            t = k / 4
            x, y = 3.6 - 7.0 * t, 23.6 - 9.6 * t
            mat = BLOSSOM if k % 2 == 0 else SUNFLOWER
            s.gem(B, (x, y, -3.15 if tier < 3 else -3.2), 0.9, mat, "garland_bloom" if k % 2 == 0 else "garland_sun",
                  emissive=False, name=f"garland_{k}")
            if k < 4 and k % 2 == 0:
                leaf_plate(s, B, (x - 0.9, y - 1.2, -3.0), 1.1, 0.6, 0, (90, 30), "garland_leaf",
                           name=f"garland_leaf_{k}")

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.4, 24.1, 0.3, LINEN, "sleeve", mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 15.5, 0.5, BARK, "wrist_guard", detail="stitch", mirror_into=LA)
    n_leaves = {1: 1, 2: 2, 3: 2, 4: 3}[tier]
    for k in range(n_leaves):
        leaf_plate(s, RA, (6.3 + 0.5 * k, 24.4 - 0.9 * k, -0.6 + 1.2 * k), 6.0 - 0.8 * k, 3.2 - 0.4 * k,
                   12 - 24 * k, (0, -14 - 12 * k), f"shoulder_leaf{k}", mirror_into=LA, name=f"shoulder_leaf_{k}")
    if tier == 4:
        s.gem(RA, (7.2, 24.9, -1.6), 1.0, BLOSSOM, "shoulder_blossom", emissive=False, mirror_into=LA)
    if tier >= 3:
        add(RA, (8.35, 12.9, -1.05), (8.65, 15.9, 1.05), LEAF, "bracer_leaf", rot=(45, 0, 0), origin=(8.5, 14.4, 0),
            detail="groove", mirror_into=LA)

    # ------------------------------------------------------------------ waist: rope sash, pouches, vial, gourd
    s.wrap(W, BODY, 12.0, 13.2, 0.6, ROPE, "sash", detail="weave")
    add(W, (-4.4, 9.8, -3.25), (-2.4, 12.2, -2.6), BARK, "pouch", detail="stitch")
    add(W, (-4.5, 11.7, -3.35), (-2.3, 12.4, -2.5), BARK, "pouch_flap")
    s.cylinder(W, (-1.6, 11.0, -3.05), 0.45, 1.8, CLAY, "vial", axis="y")
    add(W, (-1.85, 11.8, -3.3), (-1.35, 12.3, -2.8), BARK, "vial_cork")
    if tier >= 2:
        add(W, (2.4, 9.8, -3.25), (4.4, 12.2, -2.6), BARK, "pouch2", detail="stitch")
        s.cylinder(W, (4.55, 9.9, 0.6), 1.0, 1.8, GOURD, "gourd_body", axis="y")
        s.cylinder(W, (4.55, 11.3, 0.6), 0.55, 0.9, GOURD, "gourd_neck", axis="y")
    if tier == 4:
        s.cylinder(W, (-4.65, 9.6, 1.0), 0.75, 1.4, BRONZE, "mortar", axis="y")
        add(W, (-4.85, 10.0, 0.4), (-4.45, 12.0, 0.8), BARK, "pestle", rot=(0, 0, 18), origin=(-4.65, 10.0, 0.6))
    # robe skirt
    add(W, (-4.2, 6.0, -2.75), (4.2, 12.1, -2.35), LINEN, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.1, -2.55),
        hide=("south",))
    # the under-robe continues down the skirt
    add(W, (-1.2, 6.2, -2.92), (1.2, 12.1, -2.76), MOSS, "skirt_panel", rot=(-5, 0, 0), origin=(0, 12.1, -2.55),
        hide=("south",))
    add(W, (-4.2, 6.0, 2.35), (4.2, 12.1, 2.75), LINEN, "skirt_back", rot=(5, 0, 0), origin=(0, 12.1, 2.55),
        hide=("north",))

    # ------------------------------------------------------------------ legs
    s.wrap(RL, LEG_R, 4.4, 12.0, 0.3, MOSS, "trousers", mirror_into=LL, hide=("up",))
    if tier >= 2:
        add(RL, (0.3, 6.0, -2.8), (3.5, 8.6, -2.3), LINEN, "knee_patch", detail="stitch", mirror_into=LL,
            hide=("south",))
    if tier >= 3:
        leaf_plate(s, RL, (1.9, 5.4, -2.85), 4.0, 2.4, 0, (90, 0), "gaiter_leaf", mirror_into=LL)

    # ------------------------------------------------------------------ feet: bark boots
    s.wrap(RF, LEG_R, 0.5, 4.8, 0.45, BARK, "boot", detail="stitch", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.2), (4.45, 0.55, 2.6), BARK, "boot_sole", mirror_into=LF)
    s.wrap(RF, LEG_R, 4.4, 5.2, 0.6, ROPE, "boot_tie", mirror_into=LF)
    return s.finish()


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
