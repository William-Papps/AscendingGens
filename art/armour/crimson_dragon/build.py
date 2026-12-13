"""Crimson Dragon I-IV (Divine): the dragon lord. Builds all four tiers as Blockbench models.

    py art/armour/crimson_dragon/build.py

I: dragon helm with swept gold horns and a brow ridge, crimson scale cuirass with gold trim, horned scale pauldrons, a
   glowing dragon pearl at the heart.
II: + dragon-head pauldrons (jaws, fangs, horns, glowing eyes), a spine ridge down the back.
III: + great horns and long whiskers on the helm, a segmented dragon tail, clawed gauntlets.
IV: + a dragon pearl floating behind the head wreathed in flame, gold-tipped spines; the scales catch a travelling glint.
Divine: mythic beast, pearl glow, scale glints. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

CRIMSON = Material("dragon_crimson", _c("FFB08A"), _c("F0604A"), _c("C8302C"), _c("8A1E30"), _c("4A0E1E"), kind="lacquer")
GOLD = Material("gold", _c("FFF4C0"), _c("F8DC78"), _c("E2B84C"), _c("B28C2E"), _c("735A1A"), accent=_c("8A6A1E"), kind="metal")
BLACK = Material("dragon_black", _c("6C6478"), _c("4A4258"), _c("322A40"), _c("21192C"), _c("100A18"), kind="cloth")
BONE = Material("fang", _c("FFFBEA"), _c("F1EACB"), _c("E0D5AE"), _c("BFB187"), _c("8A7E5C"), kind="lacquer")
PEARL = Material("dragon_pearl", _c("FFFFFF"), _c("FFF0E8"), _c("FFD0B8"), _c("F79A7A"), _c("C2594A"), kind="glow")
EYE = Material("dragon_eye", _c("FFFFE0"), _c("FFF08A"), _c("FFD23C"), _c("F09A1E"), _c("B05C0E"), kind="glow")
FLAME = Material("dragon_flame", _c("FFFFE0"), _c("FFE08A"), _c("FFB04A"), _c("F0702A"), _c("B83A16"), kind="glow")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def horn(s, group, base, length, rot, key, mirror_into=None, name=None, mat=GOLD):
    """A swept horn: thick root, thinner middle, sharp tip (each segment continuing the same rotation)."""
    x, y, z = base
    w = 1.0
    for k, (ln, sc) in enumerate(((length * 0.45, 1.0), (length * 0.35, 0.7), (length * 0.3, 0.42))):
        s.add(group, (x - w * sc / 2, y, z - w * sc / 2), (x + w * sc / 2, y + ln, z + w * sc / 2), mat,
              f"{key}{k}", rot=rot, origin=base, mirror_into=mirror_into, name=f"{name or key}_{k}")
        y += ln * 0.92


def dragon_head(s, group, o, sc, key, mirror_into=None):
    """A dragon's head facing forward (-z): scaled skull, long snout, open jaw with fangs, horns, glowing eyes."""
    ox, oy, oz = o
    s.add(group, (ox - 2.0 * sc, oy - 1.4 * sc, oz - 2.2 * sc), (ox + 2.0 * sc, oy + 1.8 * sc, oz + 2.4 * sc), CRIMSON,
          key + "_skull", detail="plates", mirror_into=mirror_into)
    s.add(group, (ox - 1.2 * sc, oy - 0.4 * sc, oz - 4.6 * sc), (ox + 1.2 * sc, oy + 1.0 * sc, oz - 2.1 * sc), CRIMSON,
          key + "_snout", detail="plates", mirror_into=mirror_into)
    s.add(group, (ox - 1.1 * sc, oy - 1.4 * sc, oz - 4.2 * sc), (ox + 1.1 * sc, oy - 0.6 * sc, oz - 2.1 * sc), BLACK,
          key + "_jaw", rot=(14, 0, 0), origin=(ox, oy - 0.6 * sc, oz - 2.1 * sc), mirror_into=mirror_into)
    for dx in (-0.7, 0.7):
        s.add(group, (ox + dx * sc - 0.18, oy - 1.0 * sc, oz - 4.3 * sc), (ox + dx * sc + 0.18, oy - 0.3 * sc,
              oz - 3.9 * sc), BONE, key + "_fang", mirror_into=mirror_into, name=f"{key}_fang_{dx:+.1f}")
        s.add(group, (ox + dx * 1.5 * sc - 0.3, oy + 0.9 * sc, oz - 2.3 * sc), (ox + dx * 1.5 * sc + 0.3,
              oy + 1.3 * sc, oz - 2.1 * sc), EYE, key + "_eye", emissive=True, mirror_into=mirror_into,
              name=f"{key}_eye_{dx:+.1f}")
    for dx in (-1.2, 1.2):
        horn(s, group, (ox + dx * sc, oy + 1.6 * sc, oz + 0.8 * sc), 3.4 * sc, (60, 0, -dx * 12), key + "_horn",
             mirror_into=mirror_into, name=f"{key}_horn_{dx:+.0f}")


def build(tier):
    s = SetBuilder(f"crimson_dragon_{tier}", HERE, display=f"Crimson Dragon {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: dragon helm
    # a dragon-head helm: a stepped crimson dome, the gold upper jaw jutting over the face with fangs at the
    # forehead, glowing eyes on the jaw, a nostril ridge and a mane flowing down the back
    s.wrap(H, HEAD, 27.8, 31.2, 0.55, CRIMSON, "helm", detail="plates")
    add(H, (-4.0, 31.1, -4.0), (4.0, 32.2, 4.0), CRIMSON, "helm_dome0", hide=("down",))
    add(H, (-3.0, 32.1, -3.0), (3.0, 33.0, 3.0), CRIMSON, "helm_dome1", hide=("down",))
    add(H, (-2.7, 29.7, -6.8), (2.7, 31.1, -4.4), GOLD, "upper_jaw", rot=(-6, 0, 0), origin=(0, 30.4, -4.4))
    add(H, (-1.1, 30.9, -6.6), (1.1, 31.7, -4.6), GOLD, "nose_ridge", rot=(-6, 0, 0), origin=(0, 30.4, -4.4))
    for side in (1, -1):
        add(H, (side * 2.0 - 0.3, 28.3, -6.5), (side * 2.0 + 0.3, 29.8, -5.9), BONE, "fang", name=f"fang_{side:+d}")
        s.gem(H, (side * 2.55, 31.1, -5.5), 0.75, EYE, "jaw_eye", name=f"jaw_eye_{side:+d}")
    for k in range(5):
        add(H, (-2.4 + 1.2 * k - 0.5, 25.6 - 0.4 * abs(k - 2), 4.7), (-2.4 + 1.2 * k + 0.5, 31.0, 5.3),
            FLAME if tier == 4 else CRIMSON, "mane", rot=(14, 0, (k - 2) * 6), origin=(-2.4 + 1.2 * k, 31.0, 5.0),
            emissive=tier == 4, name=f"mane_{k}")
    add(H, (-4.8, 29.6, -5.2), (4.8, 30.8, -4.4), GOLD, "brow_ridge", rot=(-12, 0, 0), origin=(0, 30.2, -4.8),
        detail="engrave")
    add(H, (-1.0, 30.6, -5.6), (1.0, 33.0, -4.5), GOLD, "brow_crest", detail="cloud")
    big = 1.0 if tier < 3 else 1.5
    for side in (1, -1):
        horn(s, H, (side * 3.4, 32.2, -1.0), 5.0 * big, (58, 0, -side * 22), "helm_horn", name=f"helm_horn_{side:+d}")
        if tier >= 3:
            add(H, (side * 3.6 - 0.15, 28.4, -5.1), (side * 3.6 + 0.15, 29.0, -4.8), GOLD, "whisker_root",
                name=f"whisker_root_{side:+d}")
            for k, (ln, rz) in enumerate(((4.0, -side * 62), (3.4, -side * 82))):
                add(H, (side * 3.6 - 0.12, 28.7 - ln, -5.0), (side * 3.6 + 0.12, 28.7, -4.8), GOLD, f"whisker{k}",
                    rot=(0, 0, rz), origin=(side * 3.6, 28.7, -4.9), name=f"whisker_{side:+d}_{k}")
    for k in range(3 + (tier >= 3)):
        add(H, (-0.35, 32.6, -2.6 + 2.0 * k), (0.35, 34.4 - 0.3 * k, -1.4 + 2.0 * k), GOLD if tier == 4 else CRIMSON,
            "head_spine", rot=(-28, 0, 0), origin=(0, 32.6, -2.0 + 2.0 * k), name=f"head_spine_{k}")
    if tier == 4:
        s.gem(H, (0, 32.6, 6.2), 2.2, PEARL, "float_pearl", rot=(45, 45, 0))
        for k in range(6):
            a = 360.0 * k / 6
            px, py = 2.0 * math.cos(math.radians(a)), 32.6 + 2.0 * math.sin(math.radians(a))
            add(H, (px - 0.35, py, 6.0), (px + 0.35, py + 1.8, 6.4), FLAME, "pearl_flame", rot=(0, 0, a - 90),
                origin=(px, py, 6.2), emissive=True, name=f"pearl_flame_{k}")

    # ------------------------------------------------------------------ body: scale cuirass and pearl
    s.wrap(B, BODY, 12.3, 24.1, 0.3, BLACK, "under")
    add(B, (-4.6, 13.4, -3.0), (4.6, 23.6, -2.45), CRIMSON, "cuirass", detail="plates", trim=GOLD, hide=("south",))
    add(B, (-4.6, 13.4, 2.45), (4.6, 23.6, 3.0), CRIMSON, "backplate", detail="plates", trim=GOLD, hide=("north",))
    # the dragon pearl held by four gold claws
    s.roundel(B, (0, 19.2, -3.15), 1.6, 0.4, GOLD, "pearl_seat")
    s.gem(B, (0, 19.2, -3.5), 1.3, PEARL, "pearl", rot=(45, 0, 45))
    for k in range(4):
        a = 45 + 90 * k
        add(B, (-0.25, 19.2, -3.6), (0.25, 21.0, -3.2), GOLD, "pearl_claw", rot=(0, 0, a), origin=(0, 19.2, -3.4),
            name=f"pearl_claw_{k}")
    if tier >= 2:
        for k in range(5):
            add(B, (-0.4, 21.6 - 2.2 * k, 2.95), (0.4, 23.8 - 2.2 * k, 4.4 - 0.15 * k), GOLD if tier == 4 else CRIMSON,
                "back_spine", rot=(-30, 0, 0), origin=(0, 22.0 - 2.2 * k, 3.0), name=f"back_spine_{k}")

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, BLACK, "sleeve", mirror_into=LA)
    if tier == 1:
        s.arc_plate(RA, (5.4, 21.2, 0), 3.3, -8, 3.8, 0.6, 5.6, CRIMSON, "pauldron", detail="plates", edge=GOLD,
                    mirror_into=LA)
        horn(s, RA, (8.2, 23.2, 0), 2.6, (0, 0, -40), "pauldron_horn", mirror_into=LA)
    else:
        dragon_head(s, RA, (6.6, 22.8, 0.4), 0.95 + 0.15 * (tier >= 3), "pauldron_dragon", mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.5, CRIMSON, "gauntlet", detail="plates", mirror_into=LA)
    if tier >= 3:
        for k, z in enumerate((-1.3, 0.0, 1.3)):
            add(RA, (5.6 + 0.2 * k, 9.9, z - 0.25), (6.1 + 0.2 * k, 12.4, z + 0.25), GOLD, "claw", rot=(-24, 0, 0),
                origin=(5.85, 12.3, z), mirror_into=LA, name=f"claw_{k}")

    # ------------------------------------------------------------------ waist: tail
    s.wrap(W, BODY, 12.0, 13.3, 0.6, GOLD, "belt", detail="engrave")
    add(W, (-4.2, 5.8, -2.75), (4.2, 12.2, -2.35), CRIMSON, "tasset_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        detail="plates", trim=GOLD, hide=("south",))
    add(W, (3.7, 6.4, -2.5), (4.55, 12.2, 2.5), CRIMSON, "tasset_side", rot=(0, 0, 9), origin=(4.1, 12.2, 0),
        detail="plates", trim=GOLD, mirror_into=W)
    if tier >= 3:
        y, z = 12.0, 2.9
        for k, (ln, rx, w) in enumerate(((3.6, -30, 1.6), (3.4, -50, 1.3), (3.2, -70, 1.0), (2.6, -86, 0.7))):
            add(W, (-w / 2, y - ln, z - w / 2), (w / 2, y, z + w / 2), CRIMSON, f"tail{k}", rot=(rx, 0, 0),
                origin=(0, y, z), detail="plates", name=f"tail_{k}")
            y -= ln * math.cos(math.radians(rx)) * 0.9
            z -= ln * math.sin(math.radians(rx)) * 0.9
        add(W, (-0.9, y - 1.6, z - 0.3), (0.9, y, z + 0.3), GOLD, "tail_fin", rot=(-86, 0, 0), origin=(0, y, z))

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, BLACK, "trousers", mirror_into=LL, hide=("up",))
    add(RL, (-0.25, 4.4, -2.95), (4.05, 10.0, -2.3), CRIMSON, "greave", detail="plates", trim=GOLD, mirror_into=LL,
        hide=("south",))
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.5, CRIMSON, "boot", detail="plates", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), GOLD, "sole", mirror_into=LF)
    for k, x in enumerate((0.4, 1.9, 3.4)):
        add(RF, (x - 0.25, -0.3, -4.0), (x + 0.25, 0.9, -3.1), GOLD, "toe_claw", mirror_into=LF, name=f"toe_claw_{k}")
    glint = ["helm_horn0", "helm_horn1", "helm_horn2", "brow_ridge", "head_spine"] if tier == 4 else None
    anim = s.pulse([PEARL, EYE, FLAME], 0.5, glint=glint)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
