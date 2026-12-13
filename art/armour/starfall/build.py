"""Starfall I-IV (Celestial): the falling-star sage. Builds all four tiers as Blockbench models.

    py art/armour/starfall/build.py

I: midnight robe, silver star circlet, star-studded silver shoulder plates, a star emblem; every star twinkles.
II: + stars floating beside the shoulders, two comet tails trailing from the back.
III: + a crown of stars, a constellation cape (stars linked by silver lines), four comet tails.
IV: + a ring of eight stars orbiting behind the head, a falling comet across the back, starlit greaves.
Celestial: cosmic, floating ornaments, twinkle. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

NIGHT = Material("midnight", _c("4C5A9C"), _c("323F7A"), _c("232D5E"), _c("181F44"), _c("0C102A"), accent=_c("8FA0E8"), kind="cloth")
SILVER = Material("silver", _c("FFFFFF"), _c("E4E9F4"), _c("C4CCE0"), _c("96A0BC"), _c("616A88"), accent=_c("323F7A"), kind="metal")
STAR = Material("star", _c("FFFFFF"), _c("FFFDE8"), _c("FFF3B8"), _c("F5D97A"), _c("C9A646"), kind="glow")
STAR_B = Material("star_blue", _c("FFFFFF"), _c("EAF4FF"), _c("C4DEFF"), _c("8DB8F5"), _c("5A84C9"), kind="glow")
COMET = Material("comet", _c("F2FBFF"), _c("C8EBFF"), _c("94D2FA"), _c("5EAEE6"), _c("2F7CBF"), kind="glow")
UNDER = Material("void_star", _c("5A5A96"), _c("363670"), _c("24244E"), _c("161634"), _c("0A0A1C"), kind="cloth")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def star(s, group, c, size, key, mat=STAR, facing="z", mirror_into=None, name=None):
    """A four-point star: two thin crossed plates (a long cross rotated 45 degrees) and a small bright core."""
    x, y, z = c
    t = 0.2
    for k, rot in enumerate(((0, 0, 0), (0, 0, 90))) if facing == "z" else enumerate(((0, 0, 0), (90, 0, 0))):
        if facing == "z":
            frm, to = (x - size / 2, y - size / 7, z - t), (x + size / 2, y + size / 7, z + t)
        else:
            frm, to = (x - t, y - size / 7, z - size / 2), (x + t, y + size / 7, z + size / 2)
        s.add(group, frm, to, mat, key, rot=rot if facing == "z" else rot, origin=c, emissive=True,
              mirror_into=mirror_into, name=f"{name or key}_{k}")
    s.gem(group, c, size * 0.3, mat, key + "_core", rot=(0, 0, 45), mirror_into=mirror_into, name=f"{name or key}_core")


def comet(s, group, head, length, angle, key, name):
    """A comet: a glowing head with a long tapering tail plate behind it."""
    x, y, z = head
    s.gem(group, head, 0.9, STAR_B, key + "_head", name=name + "_head")
    for k, (w, ln) in enumerate(((0.8, length * 0.5), (0.5, length))):
        s.add(group, (x - w / 2, y - ln, z - 0.12), (x + w / 2, y, z + 0.12), COMET, f"{key}_tail{k}",
              rot=(0, 0, angle), origin=head, emissive=k == 0, name=f"{name}_tail_{k}")


def build(tier):
    s = SetBuilder(f"starfall_{tier}", HERE, display=f"Starfall {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head
    s.wrap(H, HEAD, 29.4, 30.4, 0.45, SILVER, "circlet", detail="engrave")
    star(s, H, (0, 31.6, -4.8), 2.6, "circlet_star")
    if tier >= 3:
        for k, (x, y, sz) in enumerate(((-2.8, 32.6, 1.6), (2.8, 32.6, 1.6), (-1.4, 33.8, 1.3), (1.4, 33.8, 1.3))):
            star(s, H, (x, y, -3.6), sz, "crown_star", mat=STAR_B if k % 2 else STAR, name=f"crown_star_{k}")
    if tier == 4:
        for k in range(8):
            a = 360.0 * k / 8 + 22.5
            star(s, H, (6.0 * math.cos(math.radians(a)), 31.0 + 6.0 * math.sin(math.radians(a)), 5.2), 1.6,
                 "orbit_star", mat=STAR if k % 2 else STAR_B, name=f"orbit_star_{k}")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, NIGHT, "robe")
    # the robe opens down the front onto the under-robe, edged in metal
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), UNDER, "under_robe", hide=("south",), detail="stars")
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), SILVER, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    add(B, (-4.5, 14.6, -3.0), (4.5, 23.0, -2.45), SILVER, "breastplate", detail="engrave", trim=NIGHT, hide=("south",))
    star(s, B, (0, 19.0, -3.3), 2.6, "emblem_star")
    for k, (x, y) in enumerate(((-3.0, 22.0), (3.0, 16.2))):
        star(s, B, (x, y, -3.2), 1.0, "chest_star", mat=STAR_B, name=f"chest_star_{k}")
    if tier >= 2:
        nc = 2 if tier == 2 else 4
        for k in range(nc):
            x = (-1.6 + 3.2 * k / max(1, nc - 1)) if nc > 1 else 0
            comet(s, B, (x * 1.4, 23.6 - 0.4 * (k % 2), 3.3), 9.0 - 1.4 * (k % 2), -10 + 20 * k / max(1, nc - 1),
                  "comet", f"comet_{k}")
    if tier >= 3:
        pts = [(-3.2, 21.4), (-1.0, 18.2), (1.6, 19.6), (3.0, 15.4), (-2.2, 14.2)]
        for k, (x, y) in enumerate(pts):
            star(s, B, (x, y, 3.4), 1.1, "cape_star", mat=STAR if k % 2 else STAR_B, name=f"cape_star_{k}")
            if k < len(pts) - 1:
                x2, y2 = pts[k + 1]
                ln, a = math.hypot(x2 - x, y2 - y), math.degrees(math.atan2(y2 - y, x2 - x))
                add(B, ((x + x2) / 2 - ln / 2, (y + y2) / 2 - 0.1, 3.2), ((x + x2) / 2 + ln / 2, (y + y2) / 2 + 0.1, 3.3),
                    SILVER, "constellation_line", rot=(0, 0, a), origin=((x + x2) / 2, (y + y2) / 2, 3.25),
                    name=f"constellation_line_{k}")
    if tier == 4:
        comet(s, B, (3.4, 24.4, 4.2), 13.0, 28, "great_comet", "great_comet")

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, NIGHT, "sleeve", mirror_into=LA)
    s.arc_plate(RA, (5.4, 21.2, 0), 3.3, -6, 3.8, 0.6, 5.6, SILVER, "pauldron", detail="engrave", edge=NIGHT,
                mirror_into=LA)
    s.arc_plate(RA, (5.4, 21.2, 0), 3.6, -40, 3.4, 0.55, 5.4, SILVER, "pauldron_low", detail="engrave", mirror_into=LA)
    star(s, RA, (8.9, 21.4, 0), 1.8, "pauldron_star", facing="x", mirror_into=LA)
    if tier >= 2:
        for k, (dy, dz, sz) in enumerate(((3.2, 2.2, 1.4), (1.6, -2.8, 1.1)) if tier < 4 else
                                          ((3.2, 2.2, 1.5), (1.6, -2.8, 1.2), (4.4, -1.0, 1.0))):
            star(s, RA, (10.4, 22.0 + dy, dz), sz, "float_star", mat=STAR_B if k % 2 else STAR, facing="x",
                 mirror_into=LA, name=f"float_star_{k}")
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.5, SILVER, "bracer", detail="engrave", mirror_into=LA)

    # ------------------------------------------------------------------ waist
    # knee-length robe flaps over the under-robe
    add(W, (-3.6, 4.6, -2.7), (3.6, 12.3, -2.4), NIGHT, "robe_front", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-1.3, 4.6, -2.8), (1.3, 12.3, -2.55), UNDER, "robe_front_inner", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-3.6, 4.4, 2.4), (3.6, 12.3, 2.7), NIGHT, "robe_back", rot=(6, 0, 0), origin=(0, 12.3, 2.55), hide=("north",))
    s.wrap(W, BODY, 12.0, 13.3, 0.6, SILVER, "belt", detail="engrave")
    add(W, (-4.2, 5.8, -2.75), (4.2, 12.2, -2.35), NIGHT, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        trim=SILVER, hide=("south",))
    add(W, (-4.2, 5.8, 2.35), (4.2, 12.2, 2.75), NIGHT, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    star(s, W, (2.4, 9.0, -3.05), 1.2, "skirt_star", mat=STAR_B)

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, UNDER, "trousers", mirror_into=LL, hide=("up",))
    if tier == 4:
        add(RL, (-0.25, 4.4, -2.95), (4.05, 9.6, -2.3), SILVER, "greave", detail="engrave", mirror_into=LL,
            hide=("south",))
        star(s, RL, (1.9, 7.0, -3.1), 1.2, "greave_star", mirror_into=LL)
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.5, SILVER, "boot", detail="engrave", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), NIGHT, "sole", mirror_into=LF)
    anim = s.twinkle([STAR, STAR_B], 0.7)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
