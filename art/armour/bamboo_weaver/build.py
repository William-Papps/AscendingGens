"""Bamboo Weaver I-IV (Mortal): armour woven and lashed from bamboo. Builds all four tiers as Blockbench models.

    py art/armour/bamboo_weaver/build.py

I: green headwrap with a leaf pin, slatted bamboo breastplate bound with twine, shoulder slats, cane sandals, shin splints.
II: + slatted back, slat skirt, woven cane bracers.
III: + bamboo helm (a ring of slats under a woven cane cone), layered hanging slat pauldrons.
IV: + carved leaf crest, leaf charms on the belt, leaf-tipped pauldrons, cane gorget.
Mortal: no glow, no animation. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

BAMBOO = Material("bamboo", _c("D7EFA0"), _c("A9D670"), _c("86BC52"), _c("5F9238"), _c("3C6222"), kind="wood")
BAMBOO_OLD = Material("bamboo_old", _c("E6E7A6"), _c("C9CC7C"), _c("ABAF5C"), _c("848741"), _c("575A28"), kind="wood")
CANE = Material("cane", _c("F1DDA2"), _c("DDC27C"), _c("C4A55C"), _c("9C8040"), _c("66532A"), kind="wood")
TWINE = Material("twine", _c("7A6450"), _c("5F4C3C"), _c("4A3A2E"), _c("362A21"), _c("211913"), kind="cloth")
LEAF = Material("leaf", _c("B8E68A"), _c("8CCB5E"), _c("6AAE43"), _c("4C8A2F"), _c("2E5A1B"), accent=_c("A3D978"), kind="cloth")
CLOTH = Material("green_cloth", _c("A9C095"), _c("8AA376"), _c("71895E"), _c("586D48"), _c("394830"),
                 accent=_c("8FA67C"), kind="cloth")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def slats(s, group, x0, x1, y0, y1, z, n, mat, key, depth=0.55, mirror_into=None, rot=(0, 0, 0), origin=None,
          stagger=0.12, hide=()):
    """n vertical bamboo slats side by side between x0 and x1 (nodes drawn by the groove detail)."""
    w = (x1 - x0) / n
    for i in range(n):
        dz = stagger if i % 2 else 0.0
        zz = z - dz if z < 0 else z + dz
        s.add(group, (x0 + i * w + 0.05, y0 + (0.25 if i % 2 else 0), min(zz, zz + depth)),
              (x0 + (i + 1) * w - 0.05, y1 - (0.2 if i % 2 == 0 else 0), max(zz, zz + depth)), mat, key,
              detail="groove", rot=rot, origin=origin, mirror_into=mirror_into, name=f"{key}_{i}", hide=hide)


def leaf(s, group, base, length, width, rot, key, mirror_into=None):
    x, y, z = base
    s.add(group, (x - width / 2, y, z - 0.12), (x + width / 2, y + length, z + 0.12), LEAF, key, rot=rot, origin=base,
          detail="groove", mirror_into=mirror_into)
    s.add(group, (x - width / 2 + 0.35, y + length - 0.1, z - 0.1), (x + width / 2 - 0.35, y + length + 0.7, z + 0.1),
          LEAF, key + "_tip", rot=rot, origin=base, mirror_into=mirror_into)


def build(tier):
    s = SetBuilder(f"bamboo_weaver_{tier}", HERE, display=f"Bamboo Weaver {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head
    if tier <= 2:
        s.wrap(H, HEAD, 27.8, 30.3, 0.4, CLOTH, "headwrap", detail="stitch")
        leaf(s, H, (4.5, 29.0, -1.5), 3.2, 1.3, (-20, 0, -30), "hair_leaf")
    else:
        # a ring of upright slats around the head under a woven cane cone
        n, r = 12, 4.75
        for k in range(n):
            a = 360.0 * k / n
            cx, cz = r * math.sin(math.radians(a)), r * math.cos(math.radians(a))
            y0 = 25.2 if (k % 2) else 25.6
            add(H, (cx - 0.85, y0, cz - 0.3), (cx + 0.85, 31.6, cz + 0.3), BAMBOO if k % 2 else BAMBOO_OLD,
                "helm_slat" if k % 2 else "helm_slat_b", rot=(0, a, 0), origin=(cx, 28.4, cz), detail="groove",
                name=f"helm_slat_{k}")
        s.wrap(H, HEAD, 30.4, 31.2, 0.95, TWINE, "helm_lashing")
        s.cone_plates(H, (0, 34.0, 0), 5.9, 24, 10, 0.4, CANE, "helm_cone", detail="weave", hide=("north",))
        add(H, (-0.4, 33.8, -0.4), (0.4, 35.0, 0.4), TWINE, "helm_knot")
        if tier == 4:
            for k, (rz, ln) in enumerate(((0, 4.4), (-26, 3.6), (26, 3.6))):
                leaf(s, H, (0, 30.6, -5.3), ln, 1.5, (-12, 0, rz), f"crest_leaf{k}")
            add(H, (-0.9, 29.6, -5.55), (0.9, 31.0, -5.1), CANE, "crest_mount", detail="weave")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, CLOTH, "shirt")
    slats(s, B, -4.5, 4.5, 13.6, 23.6, -2.95, 5, BAMBOO, "chest_slat", hide=("south",))
    for y in (15.0, 21.6):
        add(B, (-4.7, y, -3.25), (4.7, y + 0.6, -2.4), TWINE, f"chest_lash{y:.0f}", hide=("south",))
    if tier >= 2:
        slats(s, B, -4.5, 4.5, 13.6, 23.6, 2.4, 5, BAMBOO_OLD, "back_slat", hide=("north",))
        for y in (15.0, 21.6):
            add(B, (-4.7, y, 2.4), (4.7, y + 0.6, 3.25), TWINE, f"back_lash{y:.0f}", hide=("north",))
    if tier == 4:
        s.wrap(B, BODY, 23.1, 24.7, 0.95, CANE, "gorget", detail="weave")

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.5, 24.1, 0.3, CLOTH, "sleeve", mirror_into=LA)
    for i, z in enumerate((-1.9, 0.0, 1.9)):
        add(RA, (3.9, 23.7 + 0.1 * (i % 2), z - 0.85), (8.7, 24.4 + 0.1 * (i % 2), z + 0.85), BAMBOO, "shoulder_slat",
            rot=(0, 0, -8), origin=(6.3, 24.0, z), detail="groove", mirror_into=LA, name=f"shoulder_slat_{i}")
    if tier >= 2:
        s.wrap(RA, ARM_R, 12.5, 15.6, 0.5, CANE, "bracer", detail="weave", mirror_into=LA)
    if tier >= 3:
        rows = 1 if tier == 3 else 2
        for row in range(rows):
            for i, z in enumerate((-2.25, -0.75, 0.75, 2.25)):
                top = 23.6 - row * 2.4
                add(RA, (8.15 + row * 0.35, top - 4.2, z - 0.7), (8.7 + row * 0.35, top, z + 0.7),
                    BAMBOO if (i + row) % 2 else BAMBOO_OLD, f"pauldron_slat{row}{i % 2}", rot=(0, 0, 13),
                    origin=(8.4, top, z), detail="groove", mirror_into=LA, name=f"pauldron_slat_{row}_{i}")
            add(RA, (8.0 + row * 0.35, 22.9 - row * 2.4, -3.1), (8.9 + row * 0.35, 23.5 - row * 2.4, 3.1), TWINE,
                f"pauldron_lash{row}", rot=(0, 0, 13), origin=(8.4, 23.6 - row * 2.4, 0), mirror_into=LA)
        if tier == 4:
            for z in (-1.6, 1.6):
                leaf(s, RA, (9.3, 19.4, z), 3.0, 1.2, (0, 0, -160), "pauldron_leaf", mirror_into=LA)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 12.0, 13.3, 0.6, TWINE, "belt", detail="weave")
    if tier >= 2:
        slats(s, W, -4.0, 4.0, 7.4, 12.2, -2.95, 5, BAMBOO_OLD, "skirt_slat", rot=(-6, 0, 0),
              origin=(0, 12.2, -2.75), hide=("south",))
        slats(s, W, -4.0, 4.0, 7.4, 12.2, 2.4, 5, BAMBOO, "skirt_back", rot=(6, 0, 0), origin=(0, 12.2, 2.75),
              hide=("north",))
    if tier == 4:
        for k, (x, ln) in enumerate(((-3.2, 3.0), (-2.2, 2.4), (3.4, 2.8))):
            add(W, (x - 0.12, 10.0, -3.35), (x + 0.12, 12.2, -3.15), TWINE, f"charm_cord{k}")
            leaf(s, W, (x, 10.2, -3.3), -ln, 1.1, (0, 0, 0), f"charm_leaf{k}")

    # ------------------------------------------------------------------ legs
    s.wrap(RL, LEG_R, 4.2, 12.0, 0.3, CLOTH, "trousers", mirror_into=LL, hide=("up",))
    slats(s, RL, -0.1, 3.9, 3.6, 9.0, -2.9, 3, BAMBOO, "shin_splint", mirror_into=LL, hide=("south",))
    s.wrap(RL, LEG_R, 7.4, 8.0, 0.75, TWINE, "splint_lash", mirror_into=LL)

    # ------------------------------------------------------------------ feet
    s.wrap(RF, LEG_R, 0.6, 3.8, 0.4, TWINE if tier >= 3 else CLOTH, "ankle_wrap", detail="stitch", mirror_into=LF,
           hide=("down",))
    add(RF, (-0.6, -0.3, -3.1), (4.4, 0.6, 2.5), CANE, "sandal", detail="weave", mirror_into=LF)
    add(RF, (-0.65, 0.4, -2.3), (4.45, 0.95, -1.7), TWINE, "sandal_strap", mirror_into=LF)
    return s.finish()


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
