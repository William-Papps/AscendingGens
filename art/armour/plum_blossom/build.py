"""Plum Blossom I-IV (Cultivation): the blossom swordsman. Builds all four tiers as Blockbench models.

    py art/armour/plum_blossom/build.py

I: blossom hairpin, ivory robe with pink sash, a blossom on each shoulder, a blossoming dark-wood branch across the chest.
II: + petal skirt around the waist, second shoulder blossom, pink cuffs.
III: + blossom circlet, large five-petal pauldrons, branch bracers, a blossoming branch across the back.
IV: + glowing spirit buds in the blossom hearts (pulsing), gold blossom crest, petal streamers from the sleeves.
Cultivation: only tier IV glows. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

PLUM = Material("plum", _c("FFE2EE"), _c("F7B9D3"), _c("EB94BA"), _c("CC6F98"), _c("8E4466"), kind="cloth")
PLUM_DEEP = Material("plum_deep", _c("F59CC0"), _c("DF6E9C"), _c("C24E80"), _c("963962"), _c("5E2340"),
                     accent=_c("F7C9DC"), kind="cloth")
IVORY = Material("ivory", _c("FFFDF7"), _c("F6F0E3"), _c("E8DFCB"), _c("CCC0A3"), _c("9C8F72"), accent=_c("E7A8C4"), kind="cloth")
WOOD = Material("darkwood", _c("8C6A58"), _c("6E5040"), _c("553A2E"), _c("3E2920"), _c("261812"), kind="wood")
GOLD = Material("gold", _c("FFF0B0"), _c("F2D56E"), _c("D6B04A"), _c("A8862E"), _c("6E5619"), kind="metal")
BUD = Material("spirit_bud", _c("FFF5F9"), _c("FFD1E3"), _c("F9A3C6"), _c("E2779F"), _c("AE4B73"), kind="glow")
UNDER = Material("plum_wine", _c("B8708E"), _c("8E4466"), _c("6C2F4C"), _c("4E2036"), _c("2E1220"), kind="cloth")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def blossom(s, group, c, r, petal, facing, key, heart=GOLD, glow=False, mirror_into=None, name=None):
    """Five diamond petals around a heart, lying in the plane named by `facing` (x, y or z)."""
    cx, cy, cz = c
    h = petal / 2
    t = 0.3
    for k in range(5):
        a = 90 + 72 * k
        ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
        if facing == "z":
            p, frm, to, rot = (cx + r * ca, cy + r * sa, cz), None, None, (0, 0, a - 45)
            frm, to = (p[0] - h, p[1] - h, cz - t / 2), (p[0] + h, p[1] + h, cz + t / 2)
        elif facing == "y":
            p = (cx + r * ca, cy, cz + r * sa)
            frm, to, rot = (p[0] - h, cy - t / 2, p[2] - h), (p[0] + h, cy + t / 2, p[2] + h), (0, -(a - 45), 0)
        else:
            p = (cx, cy + r * sa, cz + r * ca)
            frm, to, rot = (cx - t / 2, p[1] - h, p[2] - h), (cx + t / 2, p[1] + h, p[2] + h), (a - 45, 0, 0)
        s.add(group, frm, to, PLUM if k % 2 == 0 else PLUM_DEEP, key + ("_petal" if k % 2 == 0 else "_petal_b"),
              rot=rot, origin=p, mirror_into=mirror_into, name=f"{name or key}_petal_{k}")
    s.gem(group, c, petal * 0.55, BUD if glow else heart, key + ("_bud" if glow else "_heart"), emissive=glow,
          mirror_into=mirror_into, name=f"{name or key}_heart")


def branch(s, group, start, end, z, key, thick=0.5, mirror_into=None):
    (x0, y0), (x1, y1) = start, end
    ln = math.hypot(x1 - x0, y1 - y0)
    ang = math.degrees(math.atan2(y1 - y0, x1 - x0))
    mx, my = (x0 + x1) / 2, (y0 + y1) / 2
    s.add(group, (mx - ln / 2, my - thick / 2, z - 0.2), (mx + ln / 2, my + thick / 2, z + 0.2), WOOD, key,
          rot=(0, 0, ang), origin=(mx, my, z), mirror_into=mirror_into)


def build(tier):
    s = SetBuilder(f"plum_blossom_{tier}", HERE, display=f"Plum Blossom {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    glow = tier == 4
    # ------------------------------------------------------------------ head
    add(H, (1.0, 31.8, -0.2), (4.9, 32.2, 0.2), WOOD, "hairpin", rot=(0, 0, 20), origin=(1.0, 32.0, 0))
    blossom(s, H, (4.65, 30.6, -0.5), 1.0, 1.1, "x", "hair_blossom", glow=glow)
    if tier >= 3:
        for k in range(6):
            a = 360 * k / 6 + 30
            blossom(s, H, (4.55 * math.sin(math.radians(a)), 31.3, -4.55 * math.cos(math.radians(a))), 0.6, 0.75,
                    "y", "circlet", glow=False, name=f"circlet_{k}")
        s.wrap(H, HEAD, 30.9, 31.5, 0.35, WOOD, "circlet_band")
    if tier == 4:
        blossom(s, H, (0, 31.7, -4.9), 1.5, 1.5, "z", "crest", heart=GOLD, glow=True)
        add(H, (-0.25, 29.6, -4.85), (0.25, 31.0, -4.6), GOLD, "crest_stem")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, IVORY, "robe")
    # the robe opens down the front onto the under-robe, edged in metal
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), UNDER, "under_robe", hide=("south",))
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), GOLD, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    add(B, (-0.7, 16.8, -2.85), (0.7, 24.7, -2.45), PLUM_DEEP, "lapel", rot=(0, 0, -28), origin=(0, 20.8, -2.6))
    branch(s, B, (3.6, 23.0), (-2.6, 15.2), -2.75, "chest_branch")
    branch(s, B, (0.6, 19.2), (-2.4, 20.6), -2.78, "chest_twig", thick=0.35)
    for k, (x, y) in enumerate(((2.2, 21.3), (-1.6, 16.4))):
        blossom(s, B, (x, y, -2.95), 0.7, 0.9, "z", "chest_blossom", glow=glow, name=f"chest_blossom_{k}")
    if tier >= 3:
        branch(s, B, (-3.8, 23.2), (3.2, 14.6), 2.75, "back_branch")
        for k, (x, y) in enumerate(((-1.0, 19.6),)):
            blossom(s, B, (x, y, 2.95), 0.7, 0.9, "z", "back_blossom", glow=False, name=f"back_blossom_{k}")

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 14.8, 24.1, 0.3, IVORY, "sleeve", mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 15.0, 0.45, PLUM_DEEP if tier >= 2 else IVORY, "cuff", mirror_into=LA)
    if tier <= 2:
        blossom(s, RA, (6.2, 24.35, 0.0), 1.15, 1.5, "y", "shoulder_blossom", glow=False, mirror_into=LA)
        branch(s, RA, (4.2, 24.2), (8.4, 23.4), -1.9, "shoulder_twig", thick=0.4, mirror_into=LA)
        if tier == 2:
            blossom(s, RA, (7.9, 22.4, 1.6), 0.7, 0.9, "x", "shoulder_bud", glow=False, mirror_into=LA)
    else:
        # five-petal pauldron facing outwards, over a dark-wood shoulder cap
        s.arc_plate(RA, (5.5, 21.4, 0), 3.0, -14, 3.6, 0.55, 5.4, WOOD, "shoulder_cap", mirror_into=LA)
        blossom(s, RA, (8.95, 20.9, 0), 1.8, 2.3, "x", "pauldron", glow=glow, mirror_into=LA)
        branch(s, RA, (8.6, 13.0), (8.6, 16.0), -1.6, "bracer_branch", mirror_into=LA)
        s.wrap(RA, ARM_R, 13.0, 16.0, 0.5, WOOD, "bracer", mirror_into=LA)
    if tier == 4:
        for k, z in enumerate((-1.4, 0.2, 1.6)):
            add(RA, (7.9, 8.6 + k * 0.6, z - 0.45), (8.3, 12.6, z + 0.45), PLUM if k % 2 else PLUM_DEEP,
                f"streamer{k % 2}", rot=(0, 0, 8 + 4 * k), origin=(8.1, 12.6, z), mirror_into=LA,
                name=f"streamer_{k}")

    # ------------------------------------------------------------------ waist
    # knee-length robe flaps over the under-robe
    add(W, (-3.6, 4.6, -2.7), (3.6, 12.3, -2.4), IVORY, "robe_front", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-1.3, 4.6, -2.8), (1.3, 12.3, -2.55), UNDER, "robe_front_inner", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-3.6, 4.4, 2.4), (3.6, 12.3, 2.7), IVORY, "robe_back", rot=(6, 0, 0), origin=(0, 12.3, 2.55), hide=("north",))
    s.wrap(W, BODY, 12.0, 13.3, 0.6, PLUM_DEEP, "sash", detail="stitch")
    add(W, (-3.8, 11.4, -3.2), (-2.4, 13.4, -2.6), PLUM_DEEP, "sash_knot", rot=(0, 0, 45), origin=(-3.1, 12.4, -2.9))
    add(W, (-3.8, 7.0, -3.05), (-2.9, 11.6, -2.75), PLUM_DEEP, "sash_tail", rot=(0, 0, -6), origin=(-3.3, 11.6, -2.9))
    add(W, (-4.2, 6.2, -2.75), (4.2, 12.2, -2.35), IVORY, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",))
    add(W, (-4.2, 6.2, 2.35), (4.2, 12.2, 2.75), IVORY, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 2:
        # a ring of overlapping petals around the hips, angled outwards
        n = 10 if tier < 4 else 12
        for k in range(n):
            a = 360.0 * k / n
            px, pz = 4.9 * math.sin(math.radians(a)), 3.4 * math.cos(math.radians(a))
            add(W, (px - 1.2, 8.6, pz - 0.15), (px + 1.2, 12.0, pz + 0.15), PLUM if k % 2 else PLUM_DEEP,
                "skirt_petal" if k % 2 else "skirt_petal_b", rot=(-14, a, 0), origin=(px, 12.0, pz),
                name=f"skirt_petal_{k}")

    # ------------------------------------------------------------------ legs
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, UNDER, "trousers", mirror_into=LL, hide=("up",))
    if tier >= 3:
        blossom(s, RL, (1.9, 6.4, -2.65), 0.75, 0.95, "z", "knee_blossom", glow=False, mirror_into=LL)

    # ------------------------------------------------------------------ feet
    s.wrap(RF, LEG_R, 0.5, 4.8, 0.45, WOOD, "boot", mirror_into=LF, z_front=-2.8, hide=("down",))
    s.wrap(RF, LEG_R, 4.4, 5.2, 0.6, PLUM_DEEP, "boot_cuff", mirror_into=LF)
    add(RF, (-0.6, -0.3, -3.1), (4.4, 0.55, 2.55), WOOD, "sole", mirror_into=LF)
    if tier >= 2:
        blossom(s, RF, (1.9, 2.4, -2.85), 0.55, 0.75, "z", "toe_blossom", glow=False, mirror_into=LF)
    anim = s.pulse([BUD], 0.5, glint=["crest_petal", "crest_petal_b"]) if glow else (None, 0)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
