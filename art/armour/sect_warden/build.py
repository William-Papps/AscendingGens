"""Sect Warden I-IV (Soul-forged): the sect's enforcer. Builds all four tiers as Blockbench models.

    py art/armour/sect_warden/build.py

I: closed great helm with a glowing soul visor slit, tall tower pauldrons, heavy plate cuirass, chains, purple tabard,
   a soul flame burning in the chest (flickering).
II: + soul-flame braziers on the tower pauldrons, riveted gauntlets.
III: + horned warden crest, chain skirt, spiked gauntlets.
IV: + glowing rune engravings on the cuirass and greaves, larger braziers, a soul lantern at the belt.
Soul-forged: flowing glow and flicker; IV animated engravings. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

STEEL = Material("dark_steel", _c("A9B0BD"), _c("7E8594"), _c("5E6473"), _c("444957"), _c("2A2E38"), accent=_c("8A6CC8"), kind="metal")
PURPLE = Material("warden_purple", _c("B48DE6"), _c("8A62C4"), _c("6C46A3"), _c("50317E"), _c("321C52"),
                  accent=_c("C9A8F2"), kind="cloth")
CHAIN = Material("chain", _c("C9CED6"), _c("A0A7B2"), _c("7D8591"), _c("59606B"), _c("383D45"), kind="metal")
SOUL = Material("soul_fire", _c("F0FFFF"), _c("B8FBFF"), _c("6FF0FA"), _c("3CCBE0"), _c("1E8FAE"), kind="glow")
IRON = Material("black_iron", _c("6E6B72"), _c("524F56"), _c("3D3B41"), _c("2B292E"), _c("18171A"), kind="metal")
# the padded coat under the plates: the black-iron colours, painted as cloth (metal banding stacked into bricks)
GAMBESON = Material("warden_gambeson", _c("6E6B72"), _c("524F56"), _c("3D3B41"), _c("2B292E"), _c("18171A"), kind="cloth")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def brazier(s, group, c, r, key, mirror_into=None, big=False):
    """A small iron brazier bowl with a soul flame (stacked, tapering glowing blocks)."""
    x, y, z = c
    s.cylinder(group, (x, y, z), r, 1.0, IRON, key + "_bowl", axis="y", steps=2, mirror_into=mirror_into)
    s.cylinder(group, (x, y - 0.8, z), r * 0.5, 0.7, IRON, key + "_foot", axis="y", steps=2, mirror_into=mirror_into)
    for k, (dx, h, w) in enumerate(((0.0, 1.8 + 0.8 * big, r * 1.1), (0.35, 1.3 + 0.6 * big, r * 0.6),
                                   (-0.4, 1.1 + 0.5 * big, r * 0.55))):
        s.add(group, (x + dx - w / 2, y + 0.4, z - w / 2), (x + dx + w / 2, y + 0.4 + h, z + w / 2), SOUL,
              key + "_flame", rot=(0, 45, 0), origin=(x + dx, y, z), emissive=True, mirror_into=mirror_into,
              name=f"{key}_flame_{k}")


def build(tier):
    s = SetBuilder(f"sect_warden_{tier}", HERE, display=f"Sect Warden {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: closed great helm
    s.wrap(H, HEAD, 24.2, 32.4, 0.55, STEEL, "great_helm", detail="engrave", hide=())
    add(H, (-4.6, 32.3, -4.6), (4.6, 33.2, 4.6), STEEL, "helm_top", trim=PURPLE)
    add(H, (-3.2, 28.6, -4.75), (3.2, 29.3, -4.5), SOUL, "visor_slit", emissive=True)
    add(H, (-0.45, 25.6, -4.75), (0.45, 29.0, -4.5), SOUL, "visor_breath", emissive=True)
    add(H, (-0.5, 33.1, -3.8), (0.5, 35.0, 3.6), PURPLE, "crest", trim=STEEL)
    if tier >= 3:
        for x in (-1, 1):
            add(H, (4.6 * x - 0.7, 29.6, -1.2), (4.6 * x + 0.7, 34.4, 0.2), STEEL, "horn",
                rot=(0, 0, -34 * x), origin=(4.6 * x, 30.6, -0.5), trim=PURPLE, name=f"horn_{x:+d}")
            add(H, (4.6 * x - 0.45, 34.2, -0.95), (4.6 * x + 0.45, 37.0, -0.05), STEEL, "horn_tip",
                rot=(0, 0, -22 * x), origin=(4.6 * x, 30.6, -0.5), name=f"horn_tip_{x:+d}")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.35, GAMBESON, "gambeson")
    add(B, (-4.6, 13.6, -3.05), (4.6, 23.6, -2.45), STEEL, "cuirass", detail="engrave", trim=PURPLE, hide=("south",))
    add(B, (-4.6, 13.6, 2.45), (4.6, 23.6, 3.05), STEEL, "backplate", detail="engrave", hide=("north",))
    s.disc(B, (0, 19.0, -3.2), 1.4, 0.4, IRON, "soul_grate", steps=3)
    s.gem(B, (0, 19.0, -3.5), 1.1, SOUL, "soul_heart")
    for side in (-1, 1):
        for k in range(5):
            t = k / 4
            x, y = side * (3.8 - 3.4 * t), 23.0 - 4.4 * t
            add(B, (x - 0.45, y - 0.3, -3.35), (x + 0.45, y + 0.3, -3.05), CHAIN, "chain_link",
                rot=(0, 0, 40 if k % 2 else -40), origin=(x, y, -3.2), name=f"chain_{side:+d}_{k}")
    if tier == 4:
        for k, (y0, y1) in enumerate(((21.6, 22.0), (16.0, 16.4))):
            add(B, (-4.0, y0, -3.12), (4.0, y1, -3.02), SOUL, f"rune_line{k}", emissive=True)
        for x in (-3.0, 3.0):
            add(B, (x - 0.2, 16.4, -3.12), (x + 0.2, 21.6, -3.02), SOUL, "rune_vert", emissive=True,
                name=f"rune_vert_{x:+.0f}")

    # ------------------------------------------------------------------ arms: tower pauldrons
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, GAMBESON, "sleeve", mirror_into=LA)
    add(RA, (4.0, 18.4, -3.3), (9.3, 25.4, 3.3), STEEL, "tower", trim=PURPLE, detail="engrave", mirror_into=LA)
    add(RA, (3.8, 25.2, -3.5), (9.5, 25.9, 3.5), IRON, "tower_cap", mirror_into=LA)
    for z in (-2.4, 0.0, 2.4):
        s.gem(RA, (9.35, 19.4, z), 0.5, IRON, "tower_rivet", emissive=False, mirror_into=LA, name=f"tower_rivet_{z:+.0f}")
    if tier >= 2:
        brazier(s, RA, (6.6, 26.6, 0), 1.6 + 0.3 * (tier == 4), "brazier", mirror_into=LA, big=tier == 4)
    s.wrap(RA, ARM_R, 12.3, 15.8, 0.55, STEEL, "gauntlet", detail="engrave", mirror_into=LA)
    if tier >= 3:
        for k, z in enumerate((-1.2, 1.2)):
            add(RA, (8.5, 13.6, z - 0.3), (10.3, 14.2, z + 0.3), STEEL, "gauntlet_spike", rot=(0, 0, 15),
                origin=(8.5, 13.9, z), mirror_into=LA, name=f"gauntlet_spike_{k}")

    # ------------------------------------------------------------------ waist: tabard and chain skirt
    s.wrap(W, BODY, 11.9, 13.4, 0.6, IRON, "belt", detail="engrave")
    add(W, (-2.2, 3.8, -3.0), (2.2, 12.2, -2.6), PURPLE, "tabard_front", rot=(-4, 0, 0), origin=(0, 12.2, -2.8),
        detail="engrave", trim=STEEL)
    add(W, (-2.2, 3.8, 2.6), (2.2, 12.2, 3.0), PURPLE, "tabard_back", rot=(4, 0, 0), origin=(0, 12.2, 2.8),
        trim=STEEL)
    if tier >= 3:
        add(W, (-4.5, 7.0, -2.75), (4.5, 12.2, -2.35), CHAIN, "chain_skirt_front", rot=(-5, 0, 0),
            origin=(0, 12.2, -2.55), detail="weave", hide=("south",))
        add(W, (3.7, 7.0, -2.5), (4.6, 12.2, 2.5), CHAIN, "chain_skirt_side", rot=(0, 0, 8), origin=(4.1, 12.2, 0),
            detail="weave", mirror_into=W)
    if tier == 4:
        s.cylinder(W, (-4.7, 9.8, -0.8), 0.85, 1.5, SOUL, "soul_lantern", axis="y", emissive=True)
        for dy in (0.85, -0.85):
            s.cylinder(W, (-4.7, 9.8 + dy, -0.8), 0.6, 0.35, IRON, "soul_lantern_cap", axis="y",
                       name=f"soul_lantern_cap_{dy:+.1f}")

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, GAMBESON, "trousers", mirror_into=LL, hide=("up",))
    add(RL, (-0.25, 4.4, -3.0), (4.05, 11.0, -2.3), STEEL, "greave", detail="engrave", mirror_into=LL,
        hide=("south",))
    if tier == 4:
        add(RL, (1.7, 5.0, -3.12), (2.1, 10.4, -3.0), SOUL, "greave_rune", emissive=True, mirror_into=LL)
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.55, STEEL, "sabaton", detail="engrave", mirror_into=LF, z_front=-2.95,
           hide=("down",))
    add(RF, (-0.7, -0.3, -3.4), (4.5, 0.6, 2.7), IRON, "sole", mirror_into=LF)
    anim = s.flicker([SOUL], 0.45 if tier < 4 else 0.6)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
