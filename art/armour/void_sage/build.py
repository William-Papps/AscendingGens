"""Void Sage I-IV (Celestial): the sage of the void. Builds all four tiers as Blockbench models.

    py art/armour/void_sage/build.py

I: deep hood with a mask bearing a glowing void eye, void-black robe with violet trim, void shards on the shoulders, a
   teal void gem; nebula shimmer.
II: + a void ring floating behind the head, shards floating beside the shoulders.
III: + a second ring floating around the waist, an eye of the void on the chest, larger shards, mantle of shards.
IV: + a third, tilted ring around the head, a crown of shards, more floating shards, shimmering edges.
Celestial: cosmic, floating ornaments, shimmer. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

VOID = Material("void", _c("4A4060"), _c("332B46"), _c("241E33"), _c("181423"), _c("0C0A12"), accent=_c("7B5BC9"), kind="lacquer")
VIOLET = Material("void_violet", _c("C7A6FF"), _c("9C78E8"), _c("7A55C6"), _c("5A3C9C"), _c("382266"), kind="cloth")
SHARD = Material("void_shard", _c("5E5478"), _c("40385A"), _c("2C2640"), _c("1E1A2C"), _c("100E18"), kind="glow")
TEAL = Material("void_teal", _c("E6FFFB"), _c("A8F7EC"), _c("5FE3D2"), _c("2FB9AA"), _c("16857A"), kind="lacquer")
NEBULA = Material("nebula", _c("FFF0FF"), _c("F0C8FF"), _c("D498F7"), _c("A866E0"), _c("7039B0"), kind="glow")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def shard(s, group, c, length, rot, key, mirror_into=None, name=None, glow_edge=True):
    """A black void shard (a long diamond) with a glowing teal edge."""
    x, y, z = c
    s.add(group, (x - 0.55, y - length / 2, z - 0.55), (x + 0.55, y + length / 2, z + 0.55), SHARD, key,
          rot=rot, origin=c, detail="facet", mirror_into=mirror_into, name=name)
    if glow_edge:
        s.add(group, (x - 0.2, y - length / 2 - 0.3, z - 0.2), (x + 0.2, y + length / 2 + 0.3, z + 0.2), TEAL,
              key + "_edge", rot=rot, origin=c, emissive=True, mirror_into=mirror_into, name=(name or key) + "_edge")


def ring(s, group, c, r, key, facing="z", segs=12, tilt=None):
    s.crescent(group, c, r, 0.55, 0.45, VIOLET, key, start=0, end=360, segs=segs, facing=facing, emissive=False)


def build(tier):
    s = SetBuilder(f"void_sage_{tier}", HERE, display=f"Void Sage {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: hood and mask
    add(H, (-4.7, 32.0, -4.5), (4.7, 33.2, 4.9), VOID, "hood_top", hide=("down",))
    add(H, (4.0, 24.2, -4.4), (4.85, 32.3, 4.9), VOID, "hood_side", mirror_into=H, hide=("west",))
    add(H, (-4.7, 23.8, 4.0), (4.7, 32.3, 5.0), VOID, "hood_back", hide=("north",))
    add(H, (-1.8, 32.6, 3.6), (1.8, 35.0, 6.4), VOID, "hood_peak", rot=(-36, 0, 0), origin=(0, 32.6, 4.8))
    add(H, (-4.75, 30.6, -4.9), (4.75, 32.4, -4.35), VIOLET, "hood_rim", hide=("south",))
    add(H, (-3.6, 25.4, -4.85), (3.6, 30.7, -4.4), SHARD, "mask", detail="engrave", hide=("south",))
    s.gem(H, (0, 28.6, -5.0), 1.2, TEAL, "void_eye", rot=(0, 0, 45))
    add(H, (-2.8, 28.45, -4.95), (2.8, 28.75, -4.85), TEAL, "eye_line", emissive=True)
    if tier >= 2:
        ring(s, H, (0, 30.6, 5.6), 5.2, "head_ring", segs=12)
        s.gem(H, (0, 30.6, 5.6), 1.0, NEBULA, "head_ring_core")
    if tier == 4:
        ring(s, H, (0, 31.0, 0.4), 6.4, "tilted_ring", facing="x", segs=12)
        for k in range(5):
            a = -60 + 30 * k
            shard(s, H, (3.4 * math.sin(math.radians(a)), 34.4 + (1.0 if k == 2 else 0), -3.2 * math.cos(math.radians(a))),
                  2.6 + 0.8 * (k == 2), (0, a, 0), "crown_shard", name=f"crown_shard_{k}", glow_edge=k % 2 == 0)

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, VOID, "robe")
    add(B, (-0.8, 12.6, -2.8), (0.8, 24.4, -2.45), VIOLET, "robe_seam")
    s.disc(B, (0, 20.2, -3.0), 1.3, 0.35, VIOLET, "gem_mount", steps=3)
    s.gem(B, (0, 20.2, -3.3), 1.0, NEBULA if tier >= 3 else TEAL, "void_gem")
    if tier >= 3:
        add(B, (-2.2, 16.6, -2.95), (2.2, 18.0, -2.6), SHARD, "chest_eye_lid")
        s.gem(B, (0, 17.3, -2.9), 1.0, TEAL, "chest_eye", rot=(0, 0, 45))
        for k in range(5):
            shard(s, B, (-3.2 + 1.6 * k, 19.0 - (k % 2) * 1.2, 3.4), 4.2 + (k % 2), (10, 0, -12 + 6 * k), "mantle_shard",
                  name=f"mantle_shard_{k}", glow_edge=k % 2 == 0)

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, VOID, "sleeve", mirror_into=LA)
    s.arc_plate(RA, (5.4, 21.2, 0), 3.2, -8, 3.6, 0.55, 5.4, SHARD, "shoulder_plate", edge=VIOLET, mirror_into=LA)
    for k, (dz, ln, rz) in enumerate(((-1.4, 3.4, -24), (1.2, 2.8, -40)) if tier < 3 else
                                      ((-1.6, 4.2, -22), (0.0, 3.2, -36), (1.6, 3.6, -48))):
        shard(s, RA, (8.2, 24.6, dz), ln, (0, 0, rz), f"shoulder_shard{k % 2}", mirror_into=LA,
              name=f"shoulder_shard_{k}")
    if tier >= 2:
        for k, (dy, dz) in enumerate(((1.6, 3.4), (-1.6, -3.2)) if tier < 4 else ((1.6, 3.4), (-1.6, -3.2), (3.4, -1.0))):
            shard(s, RA, (11.0, 21.0 + dy, dz), 2.2, (20, 0, 30), "float_shard", mirror_into=LA,
                  name=f"float_shard_{k}", glow_edge=True)
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.45, SHARD, "bracer", detail="engrave", mirror_into=LA)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 12.0, 13.3, 0.55, VIOLET, "belt", detail="engrave")
    add(W, (-4.2, 5.6, -2.75), (4.2, 12.2, -2.35), VOID, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        trim=VIOLET, hide=("south",))
    add(W, (-4.2, 5.6, 2.35), (4.2, 12.2, 2.75), VOID, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 3:
        for k in range(12):     # a floating ring around the hips: tangential segments
            a = 30.0 * k
            px, pz = 6.0 * math.sin(math.radians(a)), 6.0 * math.cos(math.radians(a))
            add(W, (px - 1.7, 9.9, pz - 0.2), (px + 1.7, 10.4, pz + 0.2), VIOLET, "waist_ring", rot=(0, a, 0),
                origin=(px, 10.15, pz), name=f"waist_ring_{k}")

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, VOID, "trousers", mirror_into=LL, hide=("up",))
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.5, SHARD, "boot", detail="engrave", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), VIOLET, "sole", mirror_into=LF)
    anim = s.twinkle([TEAL, NEBULA], 0.55, base=0.25)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
