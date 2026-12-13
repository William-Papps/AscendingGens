"""Vermilion Phoenix I-IV (Celestial): the phoenix of rebirth. Builds all four tiers as Blockbench models.

    py art/armour/vermilion_phoenix/build.py

I: gold helm with a plume of phoenix feathers, vermilion robe with gold, phoenix emblem, three flame-feather pauldrons
   with glowing flame tips, a short three-feather tail; fire flickers.
II: + phoenix-head crest with a curved beak, four-feather pauldrons, five tail feathers.
III: + folded phoenix wings on the back, seven long tail feathers, flame cuffs.
IV: + a halo of flame tongues behind the head, nine tail feathers, flame-edged wings.
Celestial: elemental fire, floating ornaments. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

VERM = Material("vermilion", _c("FF8E73"), _c("F05A3F"), _c("D63A28"), _c("A6281D"), _c("6A1611"), accent=_c("FFD36A"), kind="lacquer")
ORANGE = Material("phoenix_orange", _c("FFC587"), _c("FF9A4A"), _c("F27A2C"), _c("C25A1C"), _c("80380F"), kind="lacquer")
GOLD = Material("gold", _c("FFF4C0"), _c("F8DC78"), _c("E2B84C"), _c("B28C2E"), _c("735A1A"), accent=_c("D63A28"), kind="metal")
FLAME = Material("phoenix_flame", _c("FFFFE0"), _c("FFF0A0"), _c("FFD054"), _c("FF9C2E"), _c("E0601A"), kind="glow")
DARK = Material("ember_black", _c("6A4A44"), _c("4E3430"), _c("3A2522"), _c("281816"), _c("170D0C"), kind="lacquer")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def feather(s, group, root, length, width, rot, key, mat=VERM, tip=True, mirror_into=None, name=None):
    """A phoenix feather pivoting at its root: coloured vane, gold quill and a glowing flame tip."""
    x, y, z = root
    s.add(group, (x - width / 2, y - length, z - 0.2), (x + width / 2, y, z + 0.2), mat, key, rot=rot, origin=root,
          mirror_into=mirror_into, name=name)
    s.add(group, (x - 0.15, y - length + 0.4, z - 0.25), (x + 0.15, y - 0.2, z + 0.25), GOLD, key + "_quill", rot=rot,
          origin=root, mirror_into=mirror_into, name=(name or key) + "_quill")
    if tip:
        s.add(group, (x - width / 2 + 0.15, y - length - 1.4, z - 0.18), (x + width / 2 - 0.15, y - length + 0.2, z + 0.18),
              FLAME, key + "_flame", rot=rot, origin=root, emissive=True, mirror_into=mirror_into,
              name=(name or key) + "_flame")


def build(tier):
    s = SetBuilder(f"vermilion_phoenix_{tier}", HERE, display=f"Vermilion Phoenix {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head
    s.wrap(H, HEAD, 28.4, 31.4, 0.5, GOLD, "helm", detail="engrave")
    add(H, (-4.5, 31.3, -4.5), (4.5, 32.4, 4.5), VERM, "helm_cap", trim=GOLD, hide=("down",))
    s.gem(H, (0, 29.9, -5.0), 1.0, FLAME, "helm_ember")
    for k, (rx, rz, ln) in enumerate(((-150, 0, 4.2), (-160, 14, 3.4), (-160, -14, 3.4))):
        feather(s, H, (0, 32.2, 1.2), ln + 0.6 * (tier >= 3), 1.1, (rx, 0, rz), f"plume{k % 2}", name=f"plume_{k}")
    if tier >= 2:
        # phoenix head: crowned skull with a hooked beak, over the brow
        add(H, (-1.3, 32.2, -4.6), (1.3, 34.6, -1.8), VERM, "crest_head", trim=GOLD)
        add(H, (-0.6, 32.6, -6.8), (0.6, 33.6, -4.5), GOLD, "beak", rot=(16, 0, 0), origin=(0, 33.4, -4.6))
        add(H, (-0.45, 32.0, -7.0), (0.45, 32.9, -6.3), GOLD, "beak_hook", rot=(16, 0, 0), origin=(0, 33.4, -4.6))
        for x in (-1.35, 1.25):
            add(H, (x, 33.4, -4.2), (x + 0.1, 33.9, -3.6), DARK, "crest_eye", name=f"crest_eye_{x:+.1f}")
        for k, rz in enumerate((-18, 0, 18)):
            add(H, (-0.3, 34.4, -3.6), (0.3, 37.0 + 0.4 * (k == 1), -2.8), FLAME, "crest_flame", rot=(-20, 0, rz),
                origin=(0, 34.4, -3.2), emissive=True, name=f"crest_flame_{k}")
    if tier == 4:
        for k in range(9):
            a = 20 + 140 * k / 8
            r = 5.6
            px, py = r * math.cos(math.radians(a)), 30.6 + r * math.sin(math.radians(a))
            add(H, (px - 0.5, py, 5.0), (px + 0.5, py + 2.4 + (k % 2) * 0.8, 5.4), FLAME, f"halo_flame{k % 2}",
                rot=(0, 0, a - 90), origin=(px, py, 5.2), emissive=True, name=f"halo_flame_{k}")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, VERM, "robe")
    add(B, (-4.5, 14.6, -3.0), (4.5, 23.0, -2.45), GOLD, "breastplate", detail="engrave", hide=("south",))
    s.disc(B, (0, 18.8, -3.15), 1.5, 0.4, VERM, "emblem", steps=3, detail="cloud", trim=GOLD)
    s.gem(B, (0, 18.8, -3.45), 1.0, FLAME, "emblem_ember")
    if tier >= 3:
        for side in (1, -1):
            for k in range(3 + (tier == 4)):
                feather(s, B, (side * 1.6, 21.6 - 0.6 * k, 3.1 + 0.2 * k), 7.0 - 0.7 * k, 1.6,
                        (14, 0, side * (124 + 16 * k)), f"wing{k}", mat=ORANGE if k % 2 else VERM, tip=tier == 4,
                        name=f"wing_{side:+d}_{k}")

    # ------------------------------------------------------------------ arms: flame-feather pauldrons
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, VERM, "sleeve", mirror_into=LA)
    s.arc_plate(RA, (5.4, 21.2, 0), 3.2, -10, 3.6, 0.55, 5.4, GOLD, "shoulder_cap", detail="engrave", mirror_into=LA)
    n = 3 if tier == 1 else 4
    for k in range(n):
        feather(s, RA, (7.4 + 0.3 * k, 24.2 - 0.45 * k, -1.8 + 1.2 * k), 4.4 + 0.4 * k, 1.4, (0, -6 + 4 * k, 48 + 8 * k),
                f"pauldron_feather{k % 2}", mat=VERM if k % 2 == 0 else ORANGE, mirror_into=LA,
                name=f"pauldron_feather_{k}")
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.5, GOLD, "bracer", detail="engrave", mirror_into=LA)
    if tier >= 3:
        for z in (-1.2, 1.2):
            add(RA, (8.4, 12.2, z - 0.35), (8.9, 15.0, z + 0.35), FLAME, "cuff_flame", rot=(0, 0, -20),
                origin=(8.6, 13.0, z), emissive=True, mirror_into=LA, name=f"cuff_flame_{z:+.0f}")

    # ------------------------------------------------------------------ waist: cascading tail
    s.wrap(W, BODY, 12.0, 13.3, 0.6, GOLD, "belt", detail="engrave")
    add(W, (-4.2, 6.0, -2.75), (4.2, 12.2, -2.35), VERM, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        trim=GOLD, hide=("south",))
    nt = {1: 3, 2: 5, 3: 7, 4: 9}[tier]
    for k in range(nt):
        a = -50 + 100 * k / (nt - 1) if nt > 1 else 0
        ln = 6.0 + 3.0 * (1 - abs(a) / 50) + 1.0 * (tier >= 3)
        feather(s, W, (a / 50 * 2.6, 12.0, 2.9), ln, 1.3, (-26 - 0.12 * abs(a), 0, a * 0.5),
                f"tail{k % 2}", mat=VERM if k % 2 == 0 else ORANGE, name=f"tail_{k}")

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, DARK, "trousers", mirror_into=LL, hide=("up",))
    add(RL, (-0.25, 4.6, -2.95), (4.05, 8.4, -2.3), GOLD, "knee_guard", detail="engrave", mirror_into=LL,
        hide=("south",))
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.5, VERM, "boot", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), GOLD, "sole", mirror_into=LF)
    s.wrap(RF, LEG_R, 4.6, 5.4, 0.65, GOLD, "boot_cuff", mirror_into=LF)
    anim = s.flicker([FLAME], 0.5 if tier < 4 else 0.7)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
