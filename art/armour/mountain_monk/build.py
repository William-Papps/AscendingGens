"""Mountain Monk I-IV (Cultivation): the mountain ascetic. Builds all four tiers as Blockbench models.

    py art/armour/mountain_monk/build.py

I: bead circlet, maroon robe, saffron kasaya draped over the left shoulder, a wooden prayer-bead mala across the
   chest, white arm wraps, rope belt, straw sandals.
II: + larger mala with a bronze counter bead, gold-edged kasaya, bronze bracelets.
III: + bronze-fronted bead crown, wooden right shoulder guard with hanging bead strings, bronze bell at the belt,
     rope tassels.
IV: + glowing centre bead (pulsing), great mala of large beads, bronze arm rings, patchwork kasaya.
Cultivation: only tier IV glows. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

SAFFRON = Material("saffron", _c("FFD58A"), _c("F7B653"), _c("E59A30"), _c("BD7720"), _c("804E12"), accent=_c("C9842A"), kind="cloth")
MAROON = Material("maroon", _c("B0525A"), _c("8E3A43"), _c("722B34"), _c("561F27"), _c("361117"), accent=_c("8E3A43"), kind="cloth")
BEAD = Material("bead_wood", _c("D7A272"), _c("B98352"), _c("9A683C"), _c("764D2A"), _c("4A2F18"), kind="wood")
WRAP = Material("wrap", _c("FFFBF0"), _c("F0E9D8"), _c("DDD3BC"), _c("BDB094"), _c("8E8266"), accent=_c("C8BCA0"), kind="cloth")
ROPE = Material("rope", _c("E8D3A0"), _c("CFB57C"), _c("B39860"), _c("8C7446"), _c("5C4A2B"), kind="cloth")
STRAW = Material("straw", _c("F6E7A6"), _c("E5CF7E"), _c("CDB25E"), _c("A68C42"), _c("6E5B2A"), kind="cloth")
BRONZE = Material("bronze", _c("F0CC8A"), _c("D9A85E"), _c("B9873F"), _c("8C6229"), _c("5A3D17"), accent=_c("5A3D17"), kind="metal")
GOLD = Material("gold_trim", _c("FFF0B0"), _c("F2D56E"), _c("D6B04A"), _c("A8862E"), _c("6E5619"), kind="metal")
GLOW = Material("spirit_bead", _c("FFFBE6"), _c("FFEFAE"), _c("FCD86B"), _c("E5B23E"), _c("B07F1C"), kind="glow")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def mala(s, group, n, size, depth_z, top_y, low_y, half_w, key, centre=None, centre_mat=None, back=True):
    """A loop of prayer beads: a U across the chest (and a matching arc on the back)."""
    for side, z in ((-1, depth_z), (1, -depth_z)) if back else ((-1, depth_z),):
        for k in range(n):
            t = k / (n - 1)
            x = -half_w + 2 * half_w * t
            y = low_y + (top_y - low_y) * ((2 * t - 1) ** 2)
            mat = BEAD
            if centre is not None and side < 0 and k == n // 2:
                mat = centre_mat
            s.gem(group, (x, y, z), size * (1.25 if (side < 0 and k == n // 2) else 1.0), mat,
                  f"{key}_centre" if mat is not BEAD else key, rot=(0, 0, 45), emissive=mat is GLOW,
                  name=f"{key}_{'f' if side < 0 else 'b'}{k}")


def build(tier):
    s = SetBuilder(f"mountain_monk_{tier}", HERE, display=f"Mountain Monk {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: bead circlet
    n = 14
    for k in range(n):
        a = 360.0 * k / n
        x, z = 4.55 * math.sin(math.radians(a)), -4.55 * math.cos(math.radians(a))
        s.gem(H, (x, 29.4, z), 0.85 if tier < 3 else 0.95, BEAD, "circlet_bead", rot=(0, a, 45), emissive=False,
              name=f"circlet_bead_{k}")
    if tier >= 3:
        add(H, (-1.4, 28.6, -5.1), (1.4, 31.4, -4.5), BRONZE, "crown_front", detail="engrave")
        s.gem(H, (0, 30.0, -5.25), 1.0, GLOW if tier == 4 else BEAD, "crown_bead", emissive=tier == 4)

    # ------------------------------------------------------------------ body: robe and kasaya
    s.wrap(B, BODY, 12.3, 24.1, 0.3, MAROON, "robe")
    detail = "stitch" if tier == 4 else None
    # the kasaya: a broad saffron cloth from the left shoulder across to the right hip, front and back
    add(B, (-2.2, 10.8, -2.95), (2.2, 26.6, -2.5), SAFFRON, "kasaya_front", rot=(0, 0, 34), origin=(0, 18.7, -2.7),
        detail=detail, trim=GOLD if tier >= 2 else None, hide=("south",))
    add(B, (-2.2, 10.8, 2.5), (2.2, 26.6, 2.95), SAFFRON, "kasaya_back", rot=(0, 0, -34), origin=(0, 18.7, 2.7),
        detail=detail, trim=GOLD if tier >= 2 else None, hide=("north",))
    add(B, (-4.65, 21.8, -2.6), (-1.0, 24.6, 2.6), SAFFRON, "kasaya_shoulder", detail=detail, hide=("down",))
    nb = {1: 11, 2: 11, 3: 13, 4: 13}[tier]
    mala(s, B, nb, {1: 0.85, 2: 1.0, 3: 1.05, 4: 1.25}[tier], -3.05, 24.2, 15.6 - 0.4 * (tier >= 3), 3.4, "mala",
         centre=True, centre_mat=GLOW if tier == 4 else (BRONZE if tier >= 2 else BEAD), back=False)

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 18.0, 24.1, 0.3, MAROON, "sleeve", mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 17.6, 0.35, WRAP, "arm_wrap", detail="stitch", mirror_into=LA)
    # kasaya over the left arm (left arm is -x)
    add(LA, (-8.6, 18.4, -2.7), (-3.6, 24.6, 2.7), SAFFRON, "kasaya_arm", rot=(0, 0, 6), origin=(-6, 24.6, 0),
        detail=detail, trim=GOLD if tier >= 2 else None, hide=("up",))
    if tier >= 2:
        for arm, sign in ((RA, 1), (LA, -1)):
            for k in range(7):
                a = 360.0 * k / 7
                x, z = 6 * sign + 2.6 * math.cos(math.radians(a)), 2.6 * math.sin(math.radians(a))
                s.gem(arm, (x, 14.2, z), 0.7, BRONZE, "bracelet_bead", rot=(0, a, 45), emissive=False,
                      name=f"bracelet_{sign:+d}_{k}")
    if tier >= 3:
        s.arc_plate(RA, (5.5, 21.4, 0), 3.0, -16, 3.8, 0.7, 5.6, BEAD, "shoulder_guard", edge=BRONZE)
        for k, z in enumerate((-1.4, 1.4)):
            for j in range(3 if tier == 3 else 4):
                s.gem(RA, (8.75, 21.0 - 0.95 * j, z), 0.75, BEAD if j < 3 else BRONZE, "string_bead", emissive=False,
                      name=f"string_{k}_{j}")
    if tier == 4:
        for arm, sign in ((RA, 1), (LA, -1)):
            s.wrap(arm, ARM_R if sign > 0 else ((-8, 12, -2), (-4, 24, 2)), 17.6, 18.5, 0.65, BRONZE,
                   "arm_ring", detail="engrave", name=f"arm_ring_{sign:+d}")

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 12.0, 13.2, 0.55, ROPE, "rope_belt", detail="weave")
    add(W, (-4.3, 5.6, -2.75), (4.3, 12.2, -2.35), MAROON, "skirt_front", rot=(-4, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",))
    add(W, (-4.3, 5.6, 2.35), (4.3, 12.2, 2.75), MAROON, "skirt_back", rot=(4, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 3:
        for k, x in enumerate((-2.6, -1.8)):
            add(W, (x - 0.15, 7.6 + k, -3.2), (x + 0.15, 12.2, -2.95), ROPE, f"rope_tassel_cord{k}")
            s.cylinder(W, (x, 7.3 + k, -3.08), 0.4, 1.0, ROPE, f"rope_tassel{k}", axis="y", detail="fringe")
        # bronze bell at the right hip
        s.cone_plates(W, (4.4, 11.4, -0.6), 1.25, 58, 8, 0.3, BRONZE, "bell", detail="engrave")
        s.gem(W, (4.4, 9.9, -0.6), 0.5, BRONZE, "bell_clapper", emissive=False)
        add(W, (4.2, 11.3, -0.8), (4.6, 12.3, -0.4), ROPE, "bell_cord")

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.6, 12.0, 0.3, MAROON, "trousers", mirror_into=LL, hide=("up",))
    s.wrap(RF, LEG_R, 0.6, 5.0, 0.4, WRAP, "leg_wrap", detail="stitch", mirror_into=LF, hide=("down",))
    add(RF, (-0.6, -0.3, -3.0), (4.4, 0.6, 2.4), STRAW, "sandal", detail="weave", mirror_into=LF)
    add(RF, (-0.65, 0.4, -2.2), (4.45, 0.95, -1.6), ROPE, "sandal_strap", mirror_into=LF)
    anim = s.pulse([GLOW], 0.5) if tier == 4 else (None, 0)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
