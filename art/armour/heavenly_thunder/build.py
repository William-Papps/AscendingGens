"""Heavenly Thunder I-IV (Immortal): the storm immortal. Builds all four tiers as Blockbench models.

    py art/armour/heavenly_thunder/build.py

I: storm-navy helm with lightning-bolt horns, navy and violet armour, storm-cloud pauldrons, a glowing thunder seal, bolt
   lines crackling over the chest (flickering).
II: + a ring of four thunder drums on the back, bolts on the bracers.
III: + six drums on a larger ring, double-bolt horns, storm-cloud skirt, bolts on the greaves.
IV: + eight drums, a crackling bolt crest, violet storm core; the bolts flicker like lightning.
Immortal: pulses, glints, crackling bolts. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

NAVY = Material("storm_navy", _c("6F7FB8"), _c("4D5C95"), _c("374477"), _c("27305A"), _c("161B38"), accent=_c("FFE066"), kind="cloth")
VIOLET = Material("storm_violet", _c("C7A6FF"), _c("9C78E8"), _c("7A55C6"), _c("5A3C9C"), _c("382266"), kind="cloth")
STORM = Material("storm_cloud", _c("8C93A8"), _c("6C7389"), _c("545A6E"), _c("3E4355"), _c("272A37"), kind="cloth")
GOLD = Material("gold", _c("FFF4C0"), _c("F8DC78"), _c("E2B84C"), _c("B28C2E"), _c("735A1A"), accent=_c("8A6A1E"), kind="metal")
BOLT = Material("lightning", _c("FFFFFF"), _c("FFFBD0"), _c("FFEE7A"), _c("F7CF3A"), _c("C79A12"), kind="glow")
CORE = Material("storm_core", _c("FFFFFF"), _c("EEE0FF"), _c("CDB0FF"), _c("A47CF2"), _c("7048C8"), kind="glow")
DRUM = Material("drum_skin", _c("FFF3DA"), _c("F2DFB6"), _c("DCC28E"), _c("B69A64"), _c("7E6A42"), kind="lacquer")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def bolt(s, group, start, segs, key, name, plane="z", z=0.0, width=0.45, mirror_into=None):
    """A zigzag lightning bolt of glowing segments: segs = [(dx, dy), ...] relative moves."""
    x, y = start
    for k, (dx, dy) in enumerate(segs):
        ln = math.hypot(dx, dy)
        a = math.degrees(math.atan2(dy, dx))
        mx, my = x + dx / 2, y + dy / 2
        if plane == "z":
            s.add(group, (mx - ln / 2 - 0.1, my - width / 2, z - 0.12), (mx + ln / 2 + 0.1, my + width / 2, z + 0.12),
                  BOLT, key, rot=(0, 0, a), origin=(mx, my, z), emissive=True, mirror_into=mirror_into,
                  name=f"{name}_{k}")
        x, y = x + dx, y + dy


def drum(s, group, c, r, key, name):
    """A thunder drum facing outwards from the ring: a short cylinder with a pale skin and a gold rim."""
    s.cylinder(group, c, r, 1.0, VIOLET, key, axis="z", steps=2, name=name, trim=GOLD)
    h = r * 0.62
    s.add(group, (c[0] - h, c[1] - h, c[2] + 0.45), (c[0] + h, c[1] + h, c[2] + 0.62), DRUM, key + "_skin",
          rot=(0, 0, 22.5), origin=c, detail="engrave", name=name + "_skin")


def build(tier):
    s = SetBuilder(f"heavenly_thunder_{tier}", HERE, display=f"Heavenly Thunder {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: lightning horns
    s.wrap(H, HEAD, 28.4, 31.6, 0.5, NAVY, "helm", detail="engrave")
    add(H, (-4.5, 31.5, -4.5), (4.5, 32.6, 4.5), NAVY, "helm_cap", trim=GOLD, hide=("down",))
    add(H, (-2.2, 28.9, -5.0), (2.2, 30.8, -4.5), GOLD, "brow_plate", detail="engrave")
    s.gem(H, (0, 29.85, -5.1), 0.9, CORE, "brow_core")
    for side in (1, -1):
        bolt(s, H, (side * 4.6, 31.0), [(side * 1.2, 1.4), (-side * 0.5, 0.6), (side * 1.4, 1.8), (-side * 0.4, 0.5),
                                       (side * 1.0, 1.6)], "horn_bolt", f"horn_bolt_{side:+d}", z=-0.4, width=0.65)
        if tier >= 3:
            bolt(s, H, (side * 4.4, 30.0), [(side * 1.6, 0.8), (-side * 0.3, 0.5), (side * 1.4, 1.0)], "horn_bolt2",
                 f"horn_bolt2_{side:+d}", z=0.8, width=0.5)
    if tier == 4:
        bolt(s, H, (0, 32.4), [(0.6, 1.2), (-0.8, 0.6), (0.7, 1.4), (-0.4, 0.8)], "crest_bolt", "crest_bolt", z=-1.0,
             width=0.6)

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, NAVY, "under")
    add(B, (-4.5, 14.0, -3.0), (4.5, 23.2, -2.45), VIOLET, "breastplate", detail="engrave", trim=GOLD, hide=("south",))
    s.disc(B, (0, 18.8, -3.15), 1.4, 0.4, GOLD, "seal", steps=3, detail="cloud")
    s.gem(B, (0, 18.8, -3.45), 1.0, CORE, "seal_core")
    bolt(s, B, (-3.6, 22.6), [(1.2, -1.6), (-0.4, -0.6), (1.4, -1.8)], "chest_bolt", "chest_bolt_l", z=-3.12)
    bolt(s, B, (3.6, 22.6), [(-1.2, -1.6), (0.4, -0.6), (-1.4, -1.8)], "chest_bolt", "chest_bolt_r", z=-3.12)
    add(B, (-4.5, 14.0, 2.45), (4.5, 23.2, 3.0), NAVY, "backplate", detail="engrave", hide=("north",))
    if tier >= 2:
        n = {2: 4, 3: 6, 4: 8}[tier]
        R = 5.4 if tier == 2 else 6.2
        s.crescent(B, (0, 19.0, 3.6), R, 0.55, 0.45, GOLD, "drum_ring", start=0, end=360, segs=10)
        for k in range(n):
            a = 90 + 360.0 * k / n
            drum(s, B, (R * math.cos(math.radians(a)), 19.0 + R * math.sin(math.radians(a)), 3.9), 1.15, "drum",
                 f"drum_{k}")
        if tier == 4:
            s.gem(B, (0, 19.0, 3.8), 1.6, CORE, "storm_core", rot=(45, 0, 45))

    # ------------------------------------------------------------------ arms: storm-cloud pauldrons
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, NAVY, "sleeve", mirror_into=LA)
    s.cloud(RA, (6.5, 24.0, 0), 4.0 + 0.4 * (tier >= 3), STORM, "storm_pauldron", alt=NAVY, mirror_into=LA,
            parts=4 if tier < 3 else 5)
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.5, VIOLET, "bracer", detail="engrave", mirror_into=LA)
    if tier >= 2:
        for side, grp in ((1, RA), (-1, LA)):
            bolt(s, grp, (side * 8.6, 15.4), [(0, -0.8), (side * 0.3, -0.5), (0, -1.0)], "bracer_bolt",
                 f"bracer_bolt_{side:+d}", z=0.0, width=0.4)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 12.0, 13.3, 0.6, GOLD, "belt", detail="engrave")
    add(W, (-4.2, 6.0, -2.75), (4.2, 12.2, -2.35), NAVY, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",), trim=VIOLET)
    add(W, (-4.2, 6.0, 2.35), (4.2, 12.2, 2.75), NAVY, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 3:
        for k, (x, z) in enumerate(((-3.6, -2.0), (3.6, -2.0), (4.4, 1.2), (-4.4, 1.2))):
            s.cloud(W, (x, 10.4, z), 2.4, STORM, "skirt_cloud", alt=NAVY, name=f"skirt_cloud_{k}", parts=3)

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, NAVY, "trousers", mirror_into=LL, hide=("up",))
    if tier >= 3:
        add(RL, (-0.25, 4.4, -2.95), (4.05, 9.6, -2.3), VIOLET, "greave", detail="engrave", mirror_into=LL,
            hide=("south",))
        bolt(s, RL, (1.0, 9.2), [(0.8, -1.4), (-0.6, -0.5), (0.8, -1.6)], "greave_bolt", "greave_bolt", z=-3.05,
             width=0.35)
        bolt(s, LL, (-2.8, 9.2), [(0.8, -1.4), (-0.6, -0.5), (0.8, -1.6)], "greave_bolt", "greave_bolt_l", z=-3.05,
             width=0.35)
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.5, NAVY, "boot", detail="engrave", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), GOLD, "sole", mirror_into=LF)
    s.wrap(RF, LEG_R, 4.6, 5.4, 0.65, VIOLET, "boot_cuff", mirror_into=LF)
    anim = s.flicker([BOLT, CORE], 0.45 if tier < 4 else 0.65)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
