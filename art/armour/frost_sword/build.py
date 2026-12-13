"""Frost Sword I-IV (Immortal): the sword immortal of ice. Builds all four tiers as Blockbench models.

    py art/armour/frost_sword/build.py

I: silver circlet with an ice-shard crown, white robe with ice-blue trim, blade-shaped pauldrons, three swords floating in
   a fan behind the back, a glowing frost gem.
II: + five floating swords, shard bracers, frost tassets.
III: + seven swords, a taller five-shard crown, layered three-blade pauldrons, ice shards at the hem.
IV: + nine swords, ice glow at the guards; a frost glint runs along the sword array.
Immortal: pulses, glints. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

WHITE = Material("frost_white", _c("FFFFFF"), _c("F2F8FC"), _c("E0ECF4"), _c("C1D3E2"), _c("8CA4B8"), accent=_c("9FD8F5"), kind="cloth")
ICE = Material("ice", _c("FFFFFF"), _c("DDF6FF"), _c("A9E4FB"), _c("72C4EC"), _c("3E93C4"), kind="jade")
ICE_DEEP = Material("ice_deep", _c("C9F0FF"), _c("8FD6F7"), _c("5FB5E6"), _c("3E8BC4"), _c("235E92"), accent=_c("DDF6FF"), kind="jade")
SILVER = Material("silver", _c("FFFFFF"), _c("E4ECF2"), _c("C4D0DA"), _c("96A6B4"), _c("617282"), accent=_c("72C4EC"), kind="metal")
GRIP = Material("grip", _c("6E7A8C"), _c("525C6C"), _c("3C4452"), _c("2A303B"), _c("181C24"), kind="cloth")
FROST = Material("frost_glow", _c("FFFFFF"), _c("E6FBFF"), _c("B4EEFF"), _c("7DD4F5"), _c("44A2D6"), kind="glow")
UNDER = Material("frost_navy", _c("8094C0"), _c("52699C"), _c("38507E"), _c("26385E"), _c("141F38"), kind="cloth")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def float_sword(s, group, base, length, tilt, key, name, glow=False):
    """A sword floating point-up: silver blade with an ice edge, crossguard, wrapped grip."""
    x, y, z = base
    s.add(group, (x - 0.5, y, z - 0.14), (x + 0.5, y + length, z + 0.14), SILVER, key + "_blade", rot=(0, 0, tilt),
          origin=base, trim=ICE, name=name + "_blade")
    s.add(group, (x - 0.3, y + length - 0.2, z - 0.12), (x + 0.3, y + length + 1.0, z + 0.12), ICE, key + "_point",
          rot=(0, 0, tilt), origin=base, name=name + "_point")
    s.add(group, (x - 1.2, y - 0.45, z - 0.25), (x + 1.2, y, z + 0.25), FROST if glow else SILVER, key + "_guard",
          rot=(0, 0, tilt), origin=base, emissive=glow, name=name + "_guard")
    s.add(group, (x - 0.25, y - 2.0, z - 0.2), (x + 0.25, y - 0.45, z + 0.2), GRIP, key + "_grip", rot=(0, 0, tilt),
          origin=base, name=name + "_grip")


def shard(s, group, base, length, width, rot, key, mat=ICE, name=None, mirror_into=None):
    x, y, z = base
    s.add(group, (x - width / 2, y, z - width / 2), (x + width / 2, y + length, z + width / 2), mat, key,
          rot=rot, origin=base, detail="facet", mirror_into=mirror_into, name=name)


def build(tier):
    s = SetBuilder(f"frost_sword_{tier}", HERE, display=f"Frost Sword {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: ice-shard crown
    s.wrap(H, HEAD, 29.6, 30.6, 0.45, SILVER, "circlet", detail="engrave")
    shards = [(0, 4.2, 0)] + [(1.6, 3.0, -16), (-1.6, 3.0, 16)] + ([(3.0, 2.2, -30), (-3.0, 2.2, 30)] if tier >= 3 else [])
    for k, (x, ln, rz) in enumerate(shards):
        shard(s, H, (x, 30.4, -4.7), ln + 0.8 * (tier >= 3), 0.95, (-8, 45, rz), "crown_shard", name=f"crown_shard_{k}")
    s.gem(H, (0, 30.1, -5.0), 0.9, FROST, "crown_gem")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, WHITE, "robe")
    # the robe opens down the front onto the under-robe, edged in metal
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), UNDER, "under_robe", hide=("south",))
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), SILVER, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    add(B, (-0.7, 16.8, -2.85), (0.7, 24.7, -2.45), ICE_DEEP, "lapel", rot=(0, 0, -28), origin=(0, 20.8, -2.6))
    add(B, (-4.5, 15.4, -3.0), (4.5, 22.8, -2.45), SILVER, "breastplate", detail="engrave", trim=ICE_DEEP,
        hide=("south",))
    s.gem(B, (0, 19.4, -3.3), 1.1, FROST, "frost_gem")
    n = {1: 3, 2: 5, 3: 7, 4: 9}[tier]
    spread = {1: 36, 2: 64, 3: 96, 4: 128}[tier]
    for k in range(n):
        a = -spread / 2 + spread * k / (n - 1)
        rr = 4.6
        bx, by = rr * math.sin(math.radians(a)), 16.0 + rr * (math.cos(math.radians(a)) - 1) * 0.6
        float_sword(s, B, (bx, by + 2.0, 4.6 + 0.12 * (k % 2)), 7.4 - abs(a) / 60, -a * 0.9, "back_sword",
                    f"back_sword_{k}", glow=tier == 4)

    # ------------------------------------------------------------------ arms: blade pauldrons
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, WHITE, "sleeve", mirror_into=LA)
    nb = {1: 2, 2: 2, 3: 3, 4: 3}[tier]
    for k in range(nb):
        y = 24.2 - 1.3 * k
        add(RA, (4.0, y - 0.6, -2.9 + 0.3 * k), (10.2 - 1.2 * k, y, 2.9 - 0.3 * k), SILVER, f"blade_plate{k}",
            rot=(0, 0, -20 - 8 * k), origin=(4.6, y, 0), trim=ICE, detail="engrave", mirror_into=LA,
            name=f"blade_plate_{k}")
        add(RA, (9.8 - 1.2 * k, y - 0.45, -1.6 + 0.3 * k), (11.2 - 1.2 * k, y - 0.15, 1.6 - 0.3 * k), ICE,
            f"blade_tip{k}", rot=(0, 0, -20 - 8 * k), origin=(4.6, y, 0), mirror_into=LA, name=f"blade_tip_{k}")
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.5, SILVER, "bracer", detail="engrave", mirror_into=LA)
    if tier >= 2:
        shard(s, RA, (8.6, 13.0, 0.0), 3.0, 0.8, (0, 45, -24), "bracer_shard", mirror_into=LA)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 12.0, 13.3, 0.6, SILVER, "belt", detail="engrave")
    add(W, (-4.2, 6.0, -2.75), (4.2, 12.2, -2.35), WHITE, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        trim=ICE_DEEP, hide=("south",))
    # the under-robe continues down the skirt
    add(W, (-1.2, 6.2, -2.92), (1.2, 12.2, -2.76), UNDER, "skirt_panel", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",))
    add(W, (-4.2, 6.0, 2.35), (4.2, 12.2, 2.75), WHITE, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 2:
        add(W, (3.7, 6.6, -2.5), (4.55, 12.2, 2.5), SILVER, "tasset", rot=(0, 0, 9), origin=(4.1, 12.2, 0),
            trim=ICE, mirror_into=W)
    if tier >= 3:
        for k, x in enumerate((-3.0, -1.0, 1.0, 3.0)):
            shard(s, W, (x, 6.6, -2.85), -1.8 - 0.6 * (k % 2), 0.7, (0, 45, 0), "hem_shard", name=f"hem_shard_{k}")

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, UNDER, "trousers", mirror_into=LL, hide=("up",))
    s.wrap(RF, LEG_R, 0.5, 5.2, 0.5, SILVER, "boot", detail="engrave", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), ICE_DEEP, "sole", mirror_into=LF)
    s.wrap(RF, LEG_R, 4.8, 5.6, 0.65, ICE, "boot_cuff", mirror_into=LF)
    anim = s.pulse([FROST, ICE], 0.4, glint=["crown_shard", "circlet"] if tier == 4 else None)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
