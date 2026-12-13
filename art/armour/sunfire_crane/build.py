"""Sunfire Crane I-IV (Soul-forged): the crane of the rising sun. Builds all four tiers as Blockbench models.

    py art/armour/sunfire_crane/build.py

I: white helm with a red crown and a crest feather, white robe with red and black trim, gold sun emblem, three-feather
   wing pauldrons (white with black tips), black boots.
II: + small crane-head crest, sun disc with flame rays on the back (glowing), four-feather wings.
III: + full crane head and neck crest with a long beak, five-feather wings with gold edges, tail feathers.
IV: + glowing sun heart on the helm and chest, longer rays, the sun's flames glint and flow.
Soul-forged: flowing glow; IV animated flames. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

WHITE = Material("crane_white", _c("FFFFFF"), _c("F6F6F3"), _c("E6E5DF"), _c("C9C7BD"), _c("98958A"), accent=_c("D94A3F"), kind="cloth")
RED = Material("crane_red", _c("FF8A7A"), _c("EE5646"), _c("D23B30"), _c("A22A23"), _c("681814"), kind="cloth")
BLACK = Material("feather_black", _c("6C6E7A"), _c("4E505C"), _c("383A44"), _c("26272F"), _c("15161B"), kind="cloth")
GOLD = Material("gold", _c("FFF2B8"), _c("F5D872"), _c("DDB54B"), _c("AF8A2F"), _c("715A1A"), accent=_c("D23B30"), kind="metal")
SUN = Material("sun_glow", _c("FFF8D6"), _c("FFE38A"), _c("FFBF4A"), _c("F0912E"), _c("BD5E1A"), kind="glow")
FLAME = Material("sun_flame", _c("FFE7B0"), _c("FFB864"), _c("FF8A3D"), _c("E35A27"), _c("A33616"), kind="glow")
UNDER = Material("crane_crimson", _c("F27A6C"), _c("D2443A"), _c("A82E28"), _c("7C1F1C"), _c("4E1210"), kind="cloth")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def feather(s, group, root, length, width, rot, key, gold_edge=False, mirror_into=None, name=None):
    """A white flight feather with a black tip (and an optional gold edge), pivoting at its root."""
    x, y, z = root
    s.add(group, (x - width / 2, y - length, z - 0.2), (x + width / 2, y, z + 0.2), WHITE, key, rot=rot, origin=root,
          trim=GOLD if gold_edge else None, mirror_into=mirror_into, name=name)
    s.add(group, (x - width / 2 + 0.1, y - length - 1.6, z - 0.18), (x + width / 2 - 0.1, y - length + 0.2, z + 0.18),
          BLACK, key + "_tip", rot=rot, origin=root, mirror_into=mirror_into, name=(name or key) + "_tip")


def build(tier):
    s = SetBuilder(f"sunfire_crane_{tier}", HERE, display=f"Sunfire Crane {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head
    s.wrap(H, HEAD, 28.2, 31.6, 0.5, WHITE, "helm", detail="engrave")
    add(H, (-4.5, 31.5, -4.5), (4.5, 32.6, 4.5), WHITE, "helm_cap", hide=("down",))
    add(H, (-2.2, 32.5, -2.2), (2.2, 33.3, 2.2), RED, "crown", hide=("down",))
    s.wrap(H, HEAD, 28.0, 28.7, 0.8, GOLD, "helm_rim")
    if tier == 1:
        feather(s, H, (0, 36.6, 1.6), 3.0, 1.2, (-18, 0, 0), "crest_feather")
    else:
        # crane head on a curved neck, beak pointing forward
        big = 1.0 if tier == 2 else 1.35
        add(H, (-0.6 * big, 33.0, -0.4), (0.6 * big, 33.0 + 2.6 * big, 0.8), WHITE, "neck", rot=(-18, 0, 0),
            origin=(0, 33.0, 0.2))
        hy, hz = 33.0 + 2.5 * big, -0.9 * big
        add(H, (-1.0 * big, hy - 0.4, hz - 1.1 * big), (1.0 * big, hy + 1.4 * big, hz + 1.0 * big), WHITE, "crane_head")
        add(H, (-0.8 * big, hy + 1.3 * big, hz - 0.8 * big), (0.8 * big, hy + 1.75 * big, hz + 0.6 * big), RED,
            "crane_crown")
        add(H, (-0.35, hy + 0.1, hz - 1.1 * big - 2.8 * big), (0.35, hy + 0.65, hz - 1.0 * big), GOLD, "beak",
            rot=(-6, 0, 0), origin=(0, hy + 0.4, hz - 1.0 * big))
        for x in (-1.0 * big - 0.02, 1.0 * big - 0.12):
            add(H, (x, hy + 0.5 * big, hz - 0.6 * big), (x + 0.14, hy + 0.9 * big, hz - 0.2 * big), BLACK,
                "crane_eye", name=f"crane_eye_{x:+.1f}")
        if tier >= 3:
            for k, rx in enumerate((-30, -48)):
                feather(s, H, (0, hy + 1.0, hz + 0.8), 2.6, 0.9, (rx - 90, 0, 0), f"plume{k}", name=f"plume_{k}")
    if tier == 4:
        s.gem(H, (0, 30.0, -5.0), 1.1, SUN, "helm_sun")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, WHITE, "robe")
    # the robe opens down the front onto the under-robe, edged in metal
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), UNDER, "under_robe", hide=("south",))
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), GOLD, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    add(B, (-0.75, 16.6, -2.88), (0.75, 24.7, -2.48), BLACK, "lapel", rot=(0, 0, -28), origin=(0, 20.8, -2.6))
    add(B, (-0.4, 16.6, -2.83), (0.4, 24.7, -2.73), RED, "lapel_trim", rot=(0, 0, -28), origin=(0, 20.8, -2.6))
    s.roundel(B, (0, 18.4, -2.95), 1.35, 0.35, GOLD, "sun_emblem")
    if tier == 4:
        s.gem(B, (0, 18.4, -3.25), 0.9, SUN, "chest_sun")
    if tier >= 2:
        # the rising sun on the back: a glowing disc with radiating flame rays
        rays = 8 if tier < 4 else 12
        r_disc = 2.6 if tier < 3 else 3.0
        s.disc(B, (0, 19.4, 3.3), r_disc, 0.45, SUN, "sun_disc", steps=3, emissive=True)
        s.roundel(B, (0, 19.4, 3.05), r_disc + 0.5, 0.3, GOLD, "sun_rim")
        for k in range(rays):
            a = 360.0 * k / rays + 90
            ln = (1.8 if k % 2 else 2.8) + 0.8 * (tier == 4)
            rr = r_disc + 0.2 + ln / 2
            px, py = rr * math.cos(math.radians(a)), 19.4 + rr * math.sin(math.radians(a))
            add(B, (px - ln / 2, py - 0.35, 3.15), (px + ln / 2, py + 0.35, 3.45), FLAME, f"sun_ray{k % 2}",
                rot=(0, 0, a), origin=(px, py, 3.3), emissive=True, name=f"sun_ray_{k}")

    # ------------------------------------------------------------------ arms: wing pauldrons
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, WHITE, "sleeve", mirror_into=LA)
    s.wrap(RA, ARM_R, 15.0, 15.8, 0.5, RED, "sleeve_band", mirror_into=LA)
    n = {1: 3, 2: 4, 3: 5, 4: 5}[tier]
    for k in range(n):
        feather(s, RA, (7.4 + 0.3 * k, 24.4 - 0.45 * k, -2.0 + 1.0 * k), 4.6 + 0.4 * k, 1.5, (0, -8 + 4 * k, 46 + 8 * k),
                f"wing{k}", gold_edge=tier >= 3, mirror_into=LA, name=f"wing_{k}")
    s.arc_plate(RA, (5.4, 21.2, 0), 3.2, -8, 3.6, 0.55, 5.4, WHITE, "shoulder_cap", edge=GOLD, mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 15.0, 0.45, BLACK, "bracer", mirror_into=LA)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 12.0, 13.3, 0.6, BLACK, "sash", detail="stitch")
    s.roundel(W, (0, 12.65, -3.05), 0.9, 0.35, GOLD, "buckle")
    add(W, (-4.2, 6.2, -2.75), (4.2, 12.2, -2.35), WHITE, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        trim=RED, hide=("south",))
    # a black centre panel down the skirt (the crane's black tail feathers), continuing the crimson under-robe's line
    add(W, (-1.2, 6.4, -2.92), (1.2, 12.2, -2.76), BLACK, "skirt_panel", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",))
    add(W, (-4.2, 6.2, 2.35), (4.2, 12.2, 2.75), WHITE, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 3:
        for k in range(5):
            feather(s, W, (-1.6 + 0.8 * k, 12.0, 2.9), 5.2 + (1.0 if k == 2 else 0), 1.1, (-34, 0, -24 + 12 * k),
                    f"tail{k % 2}", name=f"tail_{k}")

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, BLACK, "trousers", mirror_into=LL, hide=("up",))
    add(RL, (3.95, 4.4, -0.4), (4.25, 11.8, 0.4), RED, "trouser_stripe", mirror_into=LL)
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.5, BLACK, "boot", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), GOLD, "sole", mirror_into=LF)
    s.wrap(RF, LEG_R, 4.6, 5.4, 0.6, GOLD, "boot_cuff", mirror_into=LF)
    if tier >= 2:
        glint = ["sun_ray0", "sun_ray1"] if tier == 4 else None
        anim = s.pulse([SUN, FLAME], 0.35 if tier < 4 else 0.5, glint=glint)
    else:
        anim = (None, 0)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
