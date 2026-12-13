"""Jade Talisman I-IV (Immortal): the sect guardian of talismans. Builds all four tiers as Blockbench models.

    py art/armour/jade_talisman/build.py

I: domed lamellar helm with a gold cloud crest and upswept wings, round heart mirror, layered lamellar shoulder guards with
   gold bosses, inked talismans, charcoal sash, upturned gold toes; jade glow pulse, crest glint.
II: + taller finial, more talismans, jade greaves, a jade shoulder ridge.
III: + a ring of talismans floating behind the helm, third wings, a double apron, a talisman cape; the talisman script
     glows in turn.
IV: + a talisman ring floating behind the back with a jade core, long talisman banners, a jade sun in the crest.
Immortal: pulses, glints, animated script. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c      # noqa: E402

JADE = Material("jade", _c("B9F5DC"), _c("74D9B2"), _c("3FAE8A"), _c("2A8068"), _c("16503F"), accent=_c("D7B85A"))
JADE_DARK = Material("jade_dark", _c("8FD9BC"), _c("4FB592"), _c("2F8D6E"), _c("1F6650"), _c("0F3E30"))
GOLD = Material("gold", _c("F7E59A"), _c("E3C463"), _c("C69C3C"), _c("916E28"), _c("5B4418"), accent=_c("7A5A1E"))
IVORY = Material("ivory", _c("FFFDF5"), _c("F5EFDD"), _c("E7DDC3"), _c("CBBD9B"), _c("9E8E6C"), accent=_c("B83A2A"))
CHARCOAL = Material("charcoal", _c("6A6F77"), _c("50545B"), _c("3A3D43"), _c("2A2C31"), _c("18191C"),
                    accent=_c("4FB592"))
VERMILION = Material("vermilion", _c("F28C6E"), _c("DC5A3E"), _c("B83A2A"), _c("8A2A1E"), _c("571812"))
GLOW = Material("jade_glow", _c("F2FFF9"), _c("C4FBE5"), _c("84ECC6"), _c("4FC9A0"), _c("2A9A76"))
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}
CURRENT = [None]


def gem(group, c, size, key, mirror_into=None, name=None, rot=(0, 0, 45)):
    s = CURRENT[0]
    s.add(group, (c[0] - size / 2, c[1] - size / 2, c[2] - size / 2), (c[0] + size / 2, c[1] + size / 2, c[2] + size / 2),
          GLOW, key, rot=rot, origin=c, detail="facet", emissive=True, mirror_into=mirror_into, name=name)


def talisman(group, top, length, key, rot=(0, 0, 0), mirror_into=None, name=None, depth_axis="z", clip=True):
    """A hanging paper charm: ivory strip with an ink stroke and a vermilion seal, a gold clip at the top."""
    s = CURRENT[0]
    x, y, z = top
    if depth_axis == "z":
        frm, to = (x - 0.6, y - length, z - 0.1), (x + 0.6, y, z + 0.1)
        clip_box = ((x - 0.75, y - 0.5, z - 0.25), (x + 0.75, y + 0.1, z + 0.25))
    else:
        frm, to = (x - 0.1, y - length, z - 0.6), (x + 0.1, y, z + 0.6)
        clip_box = ((x - 0.25, y - 0.5, z - 0.75), (x + 0.25, y + 0.1, z + 0.75))
    s.add(group, frm, to, IVORY, key, rot=rot, origin=top, detail="talisman", mirror_into=mirror_into, name=name)
    if clip:
        s.add(group, clip_box[0], clip_box[1], GOLD, "talisman_clip", rot=rot, origin=top, mirror_into=mirror_into,
              name=(name or key) + "_clip")


def build(tier):
    s = SetBuilder(f"jade_talisman_{tier}", HERE, display=f"Jade Talisman {ROMAN[tier]}")
    CURRENT[0] = s
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ====================================================================== HELMET: domed lamellar helm, cloud crest
    add(H, (-4.5, 30.3, -4.5), (4.5, 32.6, 4.5), JADE, "helm_bowl", detail="lamellar", hide=("down",))
    add(H, (-3.6, 32.5, -3.6), (3.6, 33.6, 3.6), JADE_DARK, "helm_dome", trim=GOLD, hide=("down",))
    add(H, (-2.3, 33.5, -2.3), (2.3, 34.2, 2.3), GOLD, "helm_cap", detail="cloud", hide=("down",))
    add(H, (-0.4, 34.1, -0.4), (0.4, 35.5, 0.4), GOLD, "finial_stem")
    gem(H, (0, 36.1, 0), 1.3, "finial_gem", rot=(35, 45, 0))
    # gold band and lamellar neck and cheek guards, flared outwards
    add(H, (-4.75, 29.5, -4.9), (4.75, 30.5, -4.4), GOLD, "band_front", detail="groove", hide=("south",))
    add(H, (-4.75, 29.5, 4.4), (4.75, 30.5, 4.9), GOLD, "band_back", hide=("north",))
    add(H, (4.4, 29.5, -4.75), (4.9, 30.5, 4.75), GOLD, "band_side", mirror_into=H, hide=("west",))
    add(H, (4.25, 24.6, -3.0), (4.85, 29.7, 3.8), JADE, "cheek_guard", rot=(0, 0, -9), origin=(4.55, 29.7, 0),
        detail="lamellar", trim=GOLD, mirror_into=H)
    add(H, (-4.6, 24.4, 4.15), (4.6, 29.7, 4.8), JADE, "neck_guard", rot=(14, 0, 0), origin=(0, 29.7, 4.45),
        detail="lamellar", trim=GOLD)
    # cloud crest: a gold disc with a glowing jade heart, two curls sweeping up and out
    s.disc(H, (0, 31.6, -5.05), 1.7, 0.5, GOLD, "crest_disc", steps=3, detail="cloud")
    gem(H, (0, 31.6, -5.45), 1.0, "crest_gem", rot=(0, 0, 45))
    for k, (dx, dy, ln, rz) in enumerate([(1.3, 31.5, 3.2, -28), (2.6, 32.9, 2.2, -58)]):
        add(H, (dx, dy - 0.45, -5.2), (dx + ln, dy + 0.45, -4.75), GOLD, f"crest_curl{k}", rot=(0, 0, -rz),
            origin=(dx, dy, -5.0), mirror_into=H, name=f"crest_curl_{k}")
    # upswept cloud wings at the temples: a gold blade with a jade inlay
    for k, (y, ln, rz, z0) in enumerate([(30.2, 4.6, -24, -1.2), (30.0, 3.4, -42, 0.9)]):
        add(H, (4.6, y, z0), (5.25, y + ln, z0 + 1.7), GOLD, f"wing{k}", rot=(0, 0, rz), origin=(4.9, y, z0 + 0.85),
            trim=GOLD, mirror_into=H, name=f"wing_{k}")
        add(H, (5.15, y + 0.6, z0 + 0.35), (5.45, y + ln - 0.7, z0 + 1.35), JADE, f"wing_inlay{k}", rot=(0, 0, rz),
            origin=(4.9, y, z0 + 0.85), mirror_into=H, name=f"wing_inlay_{k}")
    # two talismans hanging behind the helm
    talisman(H, (-1.1, 29.4, 5.05), 4.6, "helm_talisman", rot=(10, 0, 4), mirror_into=H)

    # ====================================================================== CHEST: lamellar cuirass and heart mirror
    add(B, (-4.3, 12.6, -2.3), (4.3, 24.0, 2.3), IVORY, "under_robe", hide=("up", "down"))
    add(B, (-4.65, 13.2, -2.95), (4.65, 19.4, -2.3), JADE, "cuirass_low", detail="lamellar", hide=("south",))
    add(B, (-4.65, 19.2, -3.05), (4.65, 23.4, -2.35), JADE, "cuirass_high", rot=(-5, 0, 0), origin=(0, 19.2, -2.7),
        detail="lamellar", hide=("south",))
    add(B, (-4.65, 13.2, 2.3), (4.65, 23.6, 2.95), JADE, "cuirass_back", detail="lamellar", hide=("north",))
    add(B, (4.3, 13.2, -2.6), (4.85, 22.8, 2.6), JADE, "cuirass_side", detail="lamellar", mirror_into=B, hide=("west",))
    add(B, (-4.8, 12.4, -3.25), (4.8, 13.5, -2.4), GOLD, "hem_front", detail="groove", hide=("south",))
    add(B, (-4.8, 12.4, 2.4), (4.8, 13.5, 3.25), GOLD, "hem_back", hide=("north",))
    # heart mirror: gold rim, dark jade face, glowing heart
    s.disc(B, (0, 19.6, -3.3), 2.5, 0.55, GOLD, "mirror_rim", steps=3)
    s.disc(B, (0, 19.6, -3.62), 1.85, 0.3, JADE_DARK, "mirror_face", steps=3)
    gem(B, (0, 19.6, -3.85), 1.0, "mirror_gem")
    # straps holding the mirror: up to the shoulders, out to the sides
    add(B, (-0.35, 21.2, -3.15), (0.35, 26.2, -2.9), GOLD, "strap_up", rot=(0, 0, -34), origin=(0, 21.4, -3.0),
        mirror_into=B)
    add(B, (2.3, 19.25, -3.2), (4.75, 19.95, -2.85), GOLD, "strap_side", mirror_into=B)
    # ivory standing collar with gold edging
    add(B, (-3.7, 23.3, -2.95), (-0.15, 25.1, -2.45), IVORY, "collar_front", rot=(0, 0, 16), origin=(-0.15, 23.3, -2.7),
        trim=GOLD, mirror_into=B)
    add(B, (-4.3, 23.5, 2.2), (4.3, 25.7, 2.9), IVORY, "collar_back", trim=GOLD)
    add(B, (3.85, 23.5, -2.45), (4.45, 25.3, 2.45), IVORY, "collar_side", trim=GOLD, mirror_into=B)
    # back: charcoal sash from shoulder to hip with a jade boss and a talisman
    add(B, (-0.95, 12.8, 3.0), (0.95, 25.0, 3.35), CHARCOAL, "sash_back", rot=(0, 0, -33), origin=(0, 18.9, 3.17),
        detail="stitch")
    s.disc(B, (0, 18.9, 3.5), 1.25, 0.35, GOLD, "back_boss", steps=2, detail="cloud")
    gem(B, (0, 18.9, 3.75), 0.8, "back_gem")
    talisman(B, (2.6, 22.8, 3.2), 5.0, "back_talisman", rot=(-4, 0, 0))

    # ====================================================================== ARMS: layered lamellar shoulder guards
    add(RA, (3.85, 12.6, -2.2), (8.15, 22.2, 2.2), IVORY, "sleeve", hide=("up", "down"))
    PC = (5.3, 20.9, 0.0)
    for i, (ang, ln, dp) in enumerate([(12, 3.4, 6.2), (-24, 3.6, 6.6), (-60, 3.6, 6.4)]):
        s.arc_plate(RA, PC, 3.7, ang, ln, 0.75, dp, JADE, f"pauldron{i}", detail="lamellar", edge=GOLD, mirror_into=LA,
                    name=f"pauldron_{i}")
    for zs in (-1, 1):   # front and back flanges close the shoulder guard, so it reads as a solid shell
        z0, z1 = (-3.75, -3.15) if zs < 0 else (3.15, 3.75)
        add(RA, (4.4, 18.6, z0), (8.9, 23.9, z1), JADE, "pauldron_flange", rot=(-12 * zs, 0, -12),
            origin=(6.6, 23.9, (z0 + z1) / 2), detail="lamellar", trim=GOLD, mirror_into=LA,
            name="pauldron_flange_" + ("front" if zs < 0 else "back"))
    add(RA, (8.0, 15.2, -3.0), (8.75, 20.4, 3.0), JADE, "pauldron_drop", rot=(0, 0, 11), origin=(8.4, 20.4, 0),
        detail="lamellar", trim=GOLD, mirror_into=LA)
    s.disc(RA, (9.25, 19.6, 0), 1.45, 0.4, GOLD, "pauldron_boss", steps=2, detail="cloud", mirror_into=LA, facing="x")
    gem(RA, (9.55, 19.6, 0), 0.8, "pauldron_gem", mirror_into=LA, rot=(45, 0, 0))
    add(RA, (3.8, 16.6, -2.35), (8.2, 17.5, 2.35), CHARCOAL, "elbow_wrap", detail="stitch", mirror_into=LA,
        hide=("up", "down"))
    add(RA, (3.7, 12.7, -2.5), (8.3, 16.7, 2.5), JADE, "vambrace", trim=GOLD, detail="lamellar", mirror_into=LA,
        hide=("up", "down"))
    add(RA, (3.6, 12.2, -2.65), (8.4, 12.9, 2.65), GOLD, "cuff", mirror_into=LA)
    talisman(RA, (6.6, 19.0, -3.25), 4.0, "arm_talisman", rot=(-6, 0, 0), mirror_into=LA)

    # ====================================================================== WAIST: belt, buckle, sash knot, apron, tassets
    add(W, (-4.75, 12.0, -2.85), (4.75, 13.4, 2.85), GOLD, "belt", detail="groove", hide=("up", "down"))
    s.disc(W, (0, 12.7, -3.05), 1.3, 0.4, JADE_DARK, "buckle", steps=2)
    gem(W, (0, 12.7, -3.3), 0.75, "buckle_gem")
    add(W, (2.5, 11.6, -3.35), (3.9, 13.0, -2.65), CHARCOAL, "sash_knot", rot=(0, 0, 45), origin=(3.2, 12.3, -3.0))
    add(W, (2.5, 6.6, -3.25), (3.5, 11.8, -2.85), CHARCOAL, "sash_tail0", rot=(-4, 0, 9), origin=(3.0, 11.8, -3.05),
        detail="stitch")
    add(W, (3.3, 7.6, -3.15), (4.2, 11.8, -2.8), CHARCOAL, "sash_tail1", rot=(-4, 0, -7), origin=(3.7, 11.8, -3.0))
    add(W, (-2.3, 5.4, -3.05), (2.3, 12.1, -2.6), IVORY, "apron", rot=(-7, 0, 0), origin=(0, 12.1, -2.8),
        detail="talisman", trim=GOLD)
    add(W, (3.75, 6.0, -2.45), (4.55, 12.2, 2.45), JADE, "tasset_side", rot=(0, 0, 10), origin=(4.15, 12.2, 0),
        detail="lamellar", trim=GOLD, mirror_into=W)
    add(W, (-2.7, 6.4, 2.55), (2.7, 12.2, 3.1), JADE, "tasset_back", rot=(9, 0, 0), origin=(0, 12.2, 2.8),
        detail="lamellar", trim=GOLD)
    talisman(W, (-3.1, 12.1, -3.2), 4.4, "belt_talisman", rot=(-5, 0, 3))

    # ====================================================================== LEGS: ivory trousers, jade knee guards
    add(RL, (-0.3, 4.4, -2.3), (4.1, 11.8, 2.3), IVORY, "trouser", hide=("up",), mirror_into=LL)
    add(RL, (-0.25, 4.6, -2.95), (4.05, 7.8, -2.3), JADE, "knee_guard", rot=(-8, 0, 0), origin=(1.9, 7.8, -2.6),
        trim=GOLD, mirror_into=LL, hide=("south",))
    s.disc(RL, (1.9, 6.3, -3.15), 0.85, 0.35, GOLD, "knee_boss", steps=2, mirror_into=LL)

    # ====================================================================== BOOTS: charcoal boots, jade shins, upturned toes
    add(RF, (-0.4, 0.6, -2.5), (4.2, 5.0, 2.5), CHARCOAL, "boot", detail="stitch", mirror_into=LF)
    add(RF, (-0.3, 1.6, -3.0), (4.1, 5.6, -2.45), JADE, "shin_plate", rot=(-6, 0, 0), origin=(1.9, 5.6, -2.7),
        trim=GOLD, detail="cloud", mirror_into=LF, hide=("south",))
    add(RF, (-0.6, 4.6, -2.7), (4.4, 5.4, 2.7), GOLD, "boot_cuff", mirror_into=LF)
    add(RF, (-0.5, -0.3, -3.3), (4.3, 0.7, 2.6), GOLD, "sole", mirror_into=LF)
    add(RF, (0.8, 0.3, -4.2), (3.0, 1.5, -3.1), GOLD, "toe", mirror_into=LF)
    add(RF, (1.3, 1.0, -4.65), (2.5, 2.7, -3.95), GOLD, "toe_curl", rot=(32, 0, 0), origin=(1.9, 1.0, -4.3),
        mirror_into=LF)

    # ================================================================== tier II-IV evolution
    if tier >= 2:
        add(H, (-0.4, 35.4, -0.4), (0.4, 37.0, 0.4), GOLD, "finial_stem_high")
        gem(H, (0, 37.6, 0), 1.1, "finial_gem_high", rot=(35, 45, 0))
        talisman(H, (-3.2, 29.2, 4.9), 3.6, "helm_talisman_side", rot=(12, 0, 10), mirror_into=H)
        talisman(B, (-2.6, 22.8, 3.2), 5.0, "back_talisman_l", rot=(-4, 0, 0))
        add(RL, (-0.3, 8.0, -2.95), (4.1, 11.6, -2.3), JADE, "thigh_guard", detail="lamellar", trim=GOLD,
            mirror_into=LL, hide=("south",))
        s.arc_plate(RA, (5.3, 20.9, 0), 4.3, -6, 2.6, 0.6, 5.0, JADE_DARK, "pauldron_ridge", edge=GOLD, mirror_into=LA)
    if tier >= 3:
        # a ring of talismans floating behind the helm
        for k in range(8):
            a = 360.0 * k / 8 + 22.5
            x, y = 5.4 * math.cos(math.radians(a)), 31.0 + 5.4 * math.sin(math.radians(a))
            talisman(H, (x, y + 1.1, 5.9), 2.2, "ring_talisman", rot=(0, 0, a - 90), name=f"ring_talisman_{k}",
                     clip=False)
        add(H, (4.5, 31.2, -0.3), (5.1, 35.6, 1.3), GOLD, "wing2", rot=(0, 0, -14), origin=(4.8, 31.2, 0.5),
            mirror_into=H)
        add(W, (-2.0, 3.6, -3.25), (2.0, 7.0, -2.95), IVORY, "apron_low", rot=(-9, 0, 0), origin=(0, 7.0, -3.1),
            detail="talisman", trim=GOLD)
        for k, x in enumerate((-3.6, -1.2, 1.2, 3.6)):
            talisman(B, (x, 13.2, 3.4), 5.4 - 0.6 * (k % 2), "cape_talisman", rot=(-8, 0, 0), name=f"cape_talisman_{k}",
                     clip=False)
    if tier == 4:
        # talismans floating in a ring behind the back, long banners from the belt, a jade sun in the crest
        for k in range(8):
            a = 360.0 * k / 8
            x, y = 5.6 * math.cos(math.radians(a)), 18.6 + 5.6 * math.sin(math.radians(a))
            talisman(B, (x, y + 1.2, 5.4), 2.4, "back_ring_talisman", rot=(0, 0, a - 90), name=f"back_ring_{k}",
                     clip=False)
        s.disc(B, (0, 18.6, 5.2), 1.6, 0.4, GOLD, "back_ring_core", steps=3, detail="cloud")
        gem(B, (0, 18.6, 5.55), 1.1, "back_ring_gem")
        for x in (-3.9, 3.9):
            talisman(W, (x, 12.2, -2.9), 7.6, "banner", rot=(-6, 0, 0), name=f"banner_{x:+.0f}")
        gem(H, (0, 31.6, -5.75), 1.4, "crest_sun", rot=(0, 0, 45))


    # ---------------------------------------------------------------- animation (helmet texture)
    # jade hearts breathe; the crest catches a glint; from tier III the talisman script glows in turn
    def animate(f, frame):
        pulse = 0.5 - 0.5 * math.cos(2 * math.pi * f / 12)
        for key, (rects, mat) in s.keys.items():
            if mat is GLOW:
                for rect in rects.values():
                    s.tint(frame, rect, (255, 255, 255), (0.5 + 0.1 * (tier == 4)) * pulse)
        if f in (3, 4, 5):
            for key in ("crest_curl0", "crest_curl1", "crest_disc"):
                for rect in s.keys[key][0].values():
                    s.tint(frame, rect, (255, 250, 220), {3: 0.25, 4: 0.55, 5: 0.25}[f])
        if tier >= 3:
            for key in ("ring_talisman", "helm_talisman", "helm_talisman_side"):
                if key in s.keys and (f // 2) % 3 == ("ring_talisman", "helm_talisman", "helm_talisman_side").index(key):
                    for rect in s.keys[key][0].values():
                        s.tint(frame, rect, (255, 214, 160), 0.35)

    return s.finish(animation=animate, frames=12)


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
