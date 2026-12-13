"""Tigerclaw I-IV (Mortal): the martial brawler in tiger hide. Builds all four tiers as Blockbench models.

    py art/armour/tigerclaw/build.py

I: red headband with tiger ears, open tiger-striped vest over black leather, fur shoulder pads, red sash, wrist wraps.
II: + white fur collar, bone claw gauntlets, striped knee guards.
III: + tiger-head pauldrons (snout, fangs, ears), a striped tail, longer claws.
IV: + tiger mask helm with fangs and fur cheeks, bronze claws, bronze tiger-face buckle, fur mantle.
Mortal: no glow, no animation. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

TIGER = Material("tiger", _c("FFC98A"), _c("F5A04E"), _c("E07F2E"), _c("B35E1C"), _c("7A3C10"), accent=_c("2A1D16"), kind="lacquer")
FUR = Material("fur_white", _c("FFFFFF"), _c("F2EDE6"), _c("E0D8CC"), _c("C2B8A8"), _c("8E8476"), kind="cloth")
LEATHER = Material("black_leather", _c("5A4F49"), _c("443B36"), _c("332C28"), _c("241F1C"), _c("141110"),
                   accent=_c("6A5C52"), kind="lacquer")
BONE = Material("bone", _c("FFFBEA"), _c("F1EACB"), _c("E0D5AE"), _c("BFB187"), _c("8A7E5C"), kind="lacquer")
RED = Material("red_cloth", _c("E26A55"), _c("C44A39"), _c("A2372A"), _c("7A271E"), _c("4D1712"), accent=_c("8A2E22"), kind="cloth")
BRONZE = Material("bronze", _c("F0CC8A"), _c("D9A85E"), _c("B9873F"), _c("8C6229"), _c("5A3D17"), accent=_c("5A3D17"), kind="metal")
AMBER = Material("amber_eye", _c("FFF1A8"), _c("F7D45C"), _c("E0AE2C"), _c("A97A16"), _c("6B4B0B"), kind="glow")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def ear(s, group, base, size, rz, key, mirror_into=None):
    x, y, z = base
    s.add(group, (x - size / 2, y - size / 2, z - 0.35), (x + size / 2, y + size / 2, z + 0.35), TIGER, key,
          rot=(0, 0, 45 + rz), origin=base, mirror_into=mirror_into)
    s.add(group, (x - size / 4, y - size / 4, z - 0.45), (x + size / 4, y + size / 4, z - 0.3), FUR, key + "_in",
          rot=(0, 0, 45 + rz), origin=base, mirror_into=mirror_into)


def claws(s, group, mat, length, key, mirror_into):
    for i, z in enumerate((-1.6, -0.3, 1.0)):
        s.add(group, (5.4 + 0.2 * i, 9.6 - length, z - 0.3), (5.9 + 0.2 * i, 12.4, z + 0.3), mat, key,
              rot=(-22, 0, 0), origin=(5.65, 12.3, z), mirror_into=mirror_into, name=f"{key}_{i}")


def tiger_head(s, group, origin, scale, key, mirror_into=None):
    """A tiger's head facing forward (-z), for pauldrons: skull, snout, fangs, ears, amber eyes."""
    ox, oy, oz = origin
    sc = scale
    s.add(group, (ox - 2.3 * sc, oy - 2.0 * sc, oz - 2.6 * sc), (ox + 2.3 * sc, oy + 2.0 * sc, oz + 2.4 * sc), TIGER,
          key + "_skull", detail="stripes", mirror_into=mirror_into)
    s.add(group, (ox - 1.3 * sc, oy - 1.9 * sc, oz - 3.7 * sc), (ox + 1.3 * sc, oy - 0.2 * sc, oz - 2.5 * sc), FUR,
          key + "_snout", mirror_into=mirror_into)
    s.add(group, (ox - 0.45 * sc, oy - 0.5 * sc, oz - 3.85 * sc), (ox + 0.45 * sc, oy - 0.05 * sc, oz - 3.6 * sc),
          LEATHER, key + "_nose", mirror_into=mirror_into)
    for dx in (-0.8, 0.8):
        s.add(group, (ox + dx * sc - 0.2, oy - 2.9 * sc, oz - 3.5 * sc), (ox + dx * sc + 0.2, oy - 1.7 * sc,
              oz - 3.1 * sc), BONE, key + "_fang", mirror_into=mirror_into, name=f"{key}_fang_{dx:+.0f}")
        s.add(group, (ox + dx * 1.3 * sc - 0.35, oy + 0.4 * sc, oz - 2.75 * sc), (ox + dx * 1.3 * sc + 0.35,
              oy + 0.9 * sc, oz - 2.55 * sc), AMBER, key + "_eye", mirror_into=mirror_into, name=f"{key}_eye_{dx:+.0f}")
    for dx in (-1.5, 1.5):
        ear(s, group, (ox + dx * sc, oy + 2.1 * sc, oz + 0.3), 1.4 * sc, 0, key + "_ear", mirror_into=mirror_into)


def build(tier):
    s = SetBuilder(f"tigerclaw_{tier}", HERE, display=f"Tigerclaw {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head
    if tier < 4:
        s.wrap(H, HEAD, 29.0, 30.3, 0.45, RED, "headband", detail="stitch")
        for k, rx in enumerate((26, 40)):
            add(H, (-0.9 + k * 1.0, 26.0 + 0.5 * k, 4.6), (-0.1 + k * 1.0, 29.4, 4.9), RED, f"band_tail{k}",
                rot=(rx, 0, 0), origin=(0, 29.4, 4.75), name=f"band_tail_{k}")
        for x in (-3.0, 3.0):
            ear(s, H, (x, 32.5, 0.6), 2.0, 0, "head_ear", mirror_into=None)
    else:
        # tiger mask helm: striped skull cap, brow with eye slits, fangs at the temples, fur cheeks, big ears
        add(H, (-4.6, 29.6, -4.6), (4.6, 33.0, 4.7), TIGER, "mask_cap", detail="stripes", hide=("down",))
        add(H, (-4.75, 28.6, -5.1), (4.75, 30.4, -4.4), TIGER, "mask_brow", detail="stripes", hide=("south",))
        for x in (-2.0, 2.0):
            add(H, (x - 1.0, 28.9, -5.25), (x + 1.0, 29.5, -5.05), AMBER, "mask_eye", name=f"mask_eye_{x:+.0f}")
        s.add(H, (-1.4, 29.6, -5.55), (1.4, 31.4, -4.6), FUR, "mask_snout_bridge")
        for x in (-3.6, 3.6):
            add(H, (x - 0.3, 26.2, -5.0), (x + 0.3, 28.8, -4.5), BONE, "mask_fang", rot=(0, 0, 8 if x > 0 else -8),
                origin=(x, 28.8, -4.75), name=f"mask_fang_{x:+.0f}")
        add(H, (4.2, 24.6, -3.6), (5.4, 29.0, 3.6), FUR, "cheek_fur", rot=(0, 0, -10), origin=(4.6, 29.0, 0),
            detail="fringe", mirror_into=H)
        add(H, (-4.6, 25.0, 4.2), (4.6, 29.8, 5.0), TIGER, "mask_nape", detail="stripes", hide=("north",))
        for x in (-3.3, 3.3):
            ear(s, H, (x, 33.4, 0.4), 2.8, 0, "mask_ear")

    # ------------------------------------------------------------------ body: black leather, open striped vest
    s.wrap(B, BODY, 12.3, 24.1, 0.3, LEATHER, "undershirt")
    for side in (-1, 1):
        add(B, (1.3 if side > 0 else -4.6, 12.8, -2.95), (4.6 if side > 0 else -1.3, 24.0, -2.45), TIGER, "vest_front",
            detail="stripes", hide=("south",), name=f"vest_front_{side:+d}")
    add(B, (-4.6, 12.8, 2.45), (4.6, 24.0, 2.95), TIGER, "vest_back", detail="stripes", hide=("north",))
    if tier >= 2:
        s.wrap(B, BODY, 22.8, 25.0, 1.0, FUR, "fur_collar", detail="fringe")
    if tier == 4:
        add(B, (-4.9, 13.4, 2.8), (4.9, 23.6, 3.7), TIGER, "fur_mantle", rot=(8, 0, 0), origin=(0, 23.6, 3.2),
            detail="stripes", hide=("north",))
        add(B, (-5.0, 12.4, 3.3), (5.0, 14.2, 4.3), FUR, "mantle_hem", rot=(8, 0, 0), origin=(0, 23.6, 3.2),
            detail="fringe")

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 16.0, 24.1, 0.3, LEATHER, "sleeve", mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.45, RED, "wrist_wrap", detail="stitch", mirror_into=LA)
    if tier <= 2:
        s.arc_plate(RA, (5.6, 21.6, 0), 3.0, -12, 3.6, 1.0, 5.4, TIGER, "fur_pad", detail="stripes", mirror_into=LA)
        add(RA, (4.6, 23.6, -2.8), (8.2, 24.6, 2.8), FUR, "fur_tuft", rot=(0, 0, -12), origin=(6.4, 24.6, 0),
            detail="fringe", mirror_into=LA)
    else:
        tiger_head(s, RA, (6.6, 22.6, 0.2), 0.95 if tier == 3 else 1.1, "pauldron_head", mirror_into=LA)
    if tier >= 2:
        s.wrap(RA, ARM_R, 12.1, 13.2, 0.7, LEATHER, "gauntlet_band", mirror_into=LA)
        claws(s, RA, BRONZE if tier == 4 else BONE, {2: 1.6, 3: 2.4, 4: 2.8}[tier], "claw", LA)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 11.9, 13.4, 0.6, RED, "sash", detail="stitch")
    if tier == 4:
        s.disc(W, (0, 12.65, -3.1), 1.15, 0.45, BRONZE, "buckle", steps=3, detail="stripes")
        for x in (-0.45, 0.45):
            add(W, (x - 0.15, 12.5, -3.45), (x + 0.15, 12.9, -3.3), LEATHER, "buckle_eye", name=f"buckle_eye_{x:+.1f}")
    else:
        add(W, (2.4, 11.5, -3.25), (3.8, 13.3, -2.65), RED, "sash_knot", rot=(0, 0, 45), origin=(3.1, 12.4, -2.95))
        add(W, (2.6, 7.2, -3.1), (3.5, 11.8, -2.8), RED, "sash_tail", rot=(0, 0, 8), origin=(3.0, 11.8, -2.95))
    if tier >= 3:
        # a striped tail swinging out behind
        y, z = 12.2, 3.0
        for k, (ln, rx) in enumerate(((3.4, 40), (3.2, 62), (2.8, 82))):
            add(W, (-0.55, y - ln, z - 0.55), (0.55, y, z + 0.55), TIGER if k < 2 else LEATHER, f"tail{k}",
                rot=(rx, 0, 0), origin=(0, y, z), detail="stripes" if k < 2 else None, name=f"tail_{k}")
            import math
            y -= ln * math.cos(math.radians(rx)) * 0.92
            z += ln * math.sin(math.radians(rx)) * 0.92

    # ------------------------------------------------------------------ legs
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, LEATHER, "trousers", mirror_into=LL, hide=("up",))
    if tier >= 2:
        add(RL, (-0.2, 5.0, -2.95), (4.0, 8.4, -2.3), TIGER, "knee_guard", detail="stripes", mirror_into=LL,
            hide=("south",))

    # ------------------------------------------------------------------ feet
    s.wrap(RF, LEG_R, 0.5, 4.6, 0.45, RED if tier < 3 else LEATHER, "leg_wrap", detail="stitch", mirror_into=LF,
           hide=("down",))
    add(RF, (-0.6, -0.3, -3.1), (4.4, 0.55, 2.5), LEATHER, "shoe_sole", mirror_into=LF)
    add(RF, (-0.5, 0.4, -3.05), (4.3, 2.2, -2.3), TIGER if tier >= 3 else LEATHER, "toe", mirror_into=LF,
        detail="stripes" if tier >= 3 else None)
    return s.finish()


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
