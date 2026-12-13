"""Divine Ascendant I-IV (Primordial): the divine emperor, the summit of the armour ladder (endgame benchmark).

    py art/armour/divine_ascendant/build.py

Identity: an imperial crown with a flat mortarboard (pearl curtains from II) and a radiant sun halo behind the head.
Value structure: a night-sky robe scattered with stars (dark), porcelain-white plate (light), saturated gold (bright),
sun-gold cores as the accent, an imperial jade-plaque belt. Painted by pixelpaint2.

I   crown and board, a thin sun ring, porcelain cuirass with a sun emblem, porcelain lames, flared night sleeves.
II  + pearl curtains front and back, phoenix plumes on the crown, a gold fourth lame, thigh plates.
III + halo rays, a celestial ribbon (pibo) floating behind the back, ribbon tails at the sleeves, gold shoulder fins.
IV  + an outer halo ring with sun-gem ray tips, porcelain feather wings with gold tips, a longer apron.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c      # noqa: E402


def M(name, kind, *hexes, accent=None):
    return Material(name, *(_c(h) for h in hexes), accent=_c(accent) if accent else None, kind=kind)


PORCELAIN = M("porcelain", "lacquer", "FFFFFF", "F6F3FF", "DEDAF2", "AFA8D4", "6E6698")
GOLD = M("imperial_gold", "metal", "FFF8C8", "FFD860", "E8A92E", "B0661A", "5E2A10")
NIGHT = M("night", "cloth", "5A6FD0", "34409A", "1F2566", "141845", "0A0C24", accent="FFE9A0")
SUN = M("sun", "glow", "FFFFFF", "FFF4C4", "FFD25A", "F09A28", "A0501A")
PEARL = M("pearl", "paper", "FFFFFF", "F8F4FF", "E6E0F6", "B4ACD8", "7A70A8")
RIBBON = M("ribbon", "cloth", "F2E4FF", "C9AAF6", "9C74E2", "6C48B4", "3C2470", accent="FFD860")
JADE = M("belt_jade", "jade", "D8FFE6", "8EE6B4", "3FB58A", "227F6E", "0F4550")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def build(tier):
    s = SetBuilder(f"divine_ascendant_{tier}", HERE, display=f"Divine Ascendant {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)

    def sun_gem(group, c, size, key, mirror_into=None, rot=(0, 0, 45)):
        s.gem(group, c, size, SUN, key, rot=rot, mirror_into=mirror_into)

    def socket(group, c, r, key, facing="z", mirror_into=None):
        s.roundel(group, c, r, 0.45, GOLD, key + "_socket", facing=facing, mirror_into=mirror_into)
        off = {"z": (0, 0, -0.32), "x": (0.32, 0, 0)}[facing]
        sun_gem(group, tuple(a + b for a, b in zip(c, off)), r * 1.05, key + "_gem", mirror_into=mirror_into,
                rot=(0, 0, 45) if facing == "z" else (45, 0, 0))

    def polyline(group, start, segs, thick, depth, mat, key, mirror_into=None, taper=0.6):
        px, py, pz = start
        n = len(segs)
        for k, (ln, ang) in enumerate(segs):
            t = thick * (1 - (1 - taper) * k / max(1, n - 1))
            add(group, (px - 0.15, py - t / 2, pz - depth / 2), (px + ln + 0.15, py + t / 2, pz + depth / 2), mat,
                f"{key}{k}", rot=(0, 0, ang), origin=(px, py, pz), mirror_into=mirror_into, name=f"{key}_{k}")
            px += ln * math.cos(math.radians(ang))
            py += ln * math.sin(math.radians(ang))
        return px, py, pz

    # ============================================================== HELMET: imperial crown, mortarboard, sun halo
    add(H, (-4.7, 28.0, -4.7), (4.7, 29.3, 4.7), GOLD, "circlet", detail="scroll", hide=("down",))
    add(H, (-4.35, 29.2, -4.35), (4.35, 31.4, 4.35), PORCELAIN, "crown_cap", hide=("down",))
    add(H, (-3.4, 31.3, -3.4), (3.4, 32.0, 3.4), NIGHT, "crown_top", hide=("down",))
    add(H, (-1.1, 29.4, -4.8), (1.1, 33.2, -4.35), GOLD, "crown_plate", hide=("south",))
    socket(H, (0, 31.0, -4.95), 0.85, "crown_sun")
    add(H, (1.4, 29.4, -4.75), (2.8, 32.3, -4.3), GOLD, "crown_leaf", rot=(0, 0, -16), origin=(2.1, 29.4, -4.5),
        mirror_into=H, hide=("south",))
    add(H, (-0.6, 31.9, -0.6), (0.6, 33.4, 0.6), GOLD, "board_post")
    add(H, (-3.1, 33.2, -5.9), (3.1, 33.45, 5.0), GOLD, "board_rim")
    add(H, (-3.0, 33.4, -5.8), (3.0, 33.95, 4.9), NIGHT, "board", detail="stars")
    if tier >= 2:
        for k, x in enumerate((-2.55, -1.7, -0.85, 0.0, 0.85, 1.7, 2.55)):     # pearl curtain (旒) at the front
            add(H, (x - 0.25, 30.2, -5.75), (x + 0.25, 33.25, -5.25), PEARL, "tassel", detail="beads",
                name=f"tassel_f{k}")
        for k, x in enumerate((-2.4, -1.2, 0.0, 1.2, 2.4)):
            add(H, (x - 0.25, 30.6, 4.45), (x + 0.25, 33.25, 4.95), PEARL, "tassel", detail="beads",
                name=f"tassel_b{k}")
        polyline(H, (4.4, 29.9, 0.6), [(1.5, 34), (1.4, 60), (1.0, 86)], 0.75, 0.5, GOLD, "plume", mirror_into=H)
    # the sun halo behind the head
    # a nimbus wider than the helm, so from the front it rings the head instead of crossing the neck
    HY, HR = 30.2, 6.1
    s.crescent(H, (0, HY, 5.6), HR, 0.75, 0.4, GOLD, "halo", start=0, end=360, segs=14)
    s.roundel(H, (0, HY, 5.8), 1.6, 0.35, SUN, "halo_core")
    if tier >= 3:
        for k in range(12):
            a = 360.0 * k / 12 + 15
            ln = 2.4 if k % 2 == 0 else 1.4
            r0 = HR + 0.4
            x, y = r0 * math.cos(math.radians(a)), HY + r0 * math.sin(math.radians(a))
            add(H, (x - 0.1, y - 0.3, 5.45), (x + ln, y + 0.3, 5.75), GOLD, "ray_long" if k % 2 == 0 else "ray",
                rot=(0, 0, a), origin=(x, y, 5.5), name=f"ray_{k}")
            if tier >= 4 and k % 2 == 0:
                r1 = r0 + ln + 0.3
                sun_gem(H, (r1 * math.cos(math.radians(a)), HY + r1 * math.sin(math.radians(a)), 5.6), 0.8,
                        "ray_gem")
    if tier >= 4:
        s.crescent(H, (0, HY, 6.0), HR + 4.6, 0.45, 0.3, GOLD, "halo_outer", start=0, end=360, segs=18)

    # ============================================================== CHEST: night robe, porcelain cuirass, sun emblem
    add(B, (-4.3, 12.3, -2.3), (4.3, 24.0, 2.3), NIGHT, "robe", detail="stars", hide=("up", "down"))
    add(B, (-0.6, 18.4, -2.6), (0.6, 24.6, -2.3), PORCELAIN, "collar", rot=(0, 0, -27), origin=(0, 18.4, -2.45),
        mirror_into=B)
    add(B, (-4.4, 23.2, 2.2), (4.4, 26.0, 2.85), GOLD, "collar_back", rot=(10, 0, 0), origin=(0, 23.2, 2.5))
    add(B, (3.9, 23.2, -2.0), (4.55, 25.6, 2.5), GOLD, "collar_side", rot=(0, 0, -8), origin=(4.2, 23.2, 0),
        mirror_into=B)
    add(B, (0.15, 18.6, -3.1), (3.95, 22.6, -2.3), PORCELAIN, "pectoral", rot=(0, -10, 0), origin=(0.15, 20, -2.7),
        trim=GOLD, mirror_into=B, hide=("south",))
    add(B, (-3.4, 13.2, -2.95), (3.4, 19.2, -2.3), PORCELAIN, "abdomen", detail="plates", hide=("south",))
    s.roundel(B, (0, 18.8, -3.25), 2.1, 0.5, GOLD, "emblem_rim")
    s.roundel(B, (0, 18.8, -3.5), 1.45, 0.3, SUN, "emblem_sun")
    sun_gem(B, (0, 18.8, -3.7), 0.9, "emblem_gem")
    add(B, (-3.6, 13.4, 2.3), (3.6, 22.4, 3.0), PORCELAIN, "backplate", trim=GOLD, detail="panel", hide=("north",))
    socket(B, (0, 18.4, 3.3), 1.3, "back_sun", facing="z")
    if tier >= 3:   # the celestial ribbon floats behind the back, from elbow to elbow
        s.crescent(B, (0, 19.4, 4.9), 6.6, 0.9, 1.5, RIBBON, "pibo", start=198, end=342, segs=7)
    if tier >= 4:   # porcelain feather wings, gold tips
        for k, (ang, ln) in enumerate([(8, 6.6), (26, 8.0), (44, 8.4), (62, 7.4), (80, 5.8)]):
            bx, by, bz = 1.3, 21.4 - 0.25 * k, 3.3 + 0.15 * k
            rot, org = (0, -22, ang), (bx, by, bz)
            add(B, (bx - 0.2, by - 0.55, bz - 0.18), (bx + ln - 1.2, by + 0.55, bz + 0.18), PORCELAIN, "feather",
                rot=rot, origin=org, mirror_into=B, name=f"feather_{k}")
            add(B, (bx + ln - 1.3, by - 0.6, bz - 0.22), (bx + ln + 0.3, by + 0.6, bz + 0.22), GOLD, "feather_tip",
                rot=rot, origin=org, mirror_into=B, name=f"feather_tip_{k}")

    # ============================================================== ARMS: porcelain lames, flared imperial sleeves
    add(RA, (3.9, 13.2, -2.25), (8.1, 24.0, 2.25), NIGHT, "sleeve", detail="stars", hide=("up", "down"))
    add(RA, (3.4, 11.0, -2.9), (8.6, 13.4, 2.9), NIGHT, "sleeve_flare", detail="hem", hide=("up",))
    PC = (5.4, 21.3, 0.0)
    lames = [(20, 3.1, 5.8), (-8, 3.3, 6.1), (-36, 3.3, 6.4)] + ([(-62, 3.1, 6.6)] if tier >= 2 else [])
    for i, (ang, ln, dp) in enumerate(lames):
        last = tier >= 2 and i == len(lames) - 1
        s.arc_plate(RA, PC, 3.4, ang, ln, 0.7, dp, GOLD if last else PORCELAIN, f"lame{i}", mirror_into=LA,
                    name=f"lame_{i}")
    for zs in (-1, 1):
        z0, z1 = (-3.4, -2.85) if zs < 0 else (2.85, 3.4)
        side, inner = ("front", ("south",)) if zs < 0 else ("back", ("north",))
        add(RA, (5.0, 21.4, z0), (8.5, 24.3, z1), PORCELAIN, "flange_hi", rot=(-8 * zs, 0, -14),
            origin=(6.7, 24.3, (z0 + z1) / 2), mirror_into=LA, name="flange_hi_" + side, hide=inner)
        add(RA, (5.6, 19.0, z0 - 0.25 * (zs < 0)), (8.9, 21.8, z1 + 0.25 * (zs > 0)), PORCELAIN, "flange_lo",
            rot=(-8 * zs, 0, -20), origin=(7.2, 21.8, (z0 + z1) / 2), mirror_into=LA, name="flange_lo_" + side,
            hide=inner)
        add(RA, (5.55, 18.7, z0 - 0.3 * (zs < 0)), (8.95, 19.2, z1 + 0.3 * (zs > 0)), GOLD, "flange_lip",
            rot=(-8 * zs, 0, -20), origin=(7.2, 21.8, (z0 + z1) / 2), mirror_into=LA, name="flange_lip_" + side,
            hide=inner)
    socket(RA, (8.8, 19.8, 0), 0.9, "shoulder_sun", facing="x", mirror_into=LA)
    add(RA, (3.85, 13.4, -2.35), (8.15, 16.6, 2.35), GOLD, "bracer", detail="scroll", mirror_into=LA,
        hide=("up", "down"))
    add(RA, (8.1, 13.7, -1.4), (8.5, 16.3, 1.4), PORCELAIN, "bracer_plate", mirror_into=LA)
    if tier >= 3:
        polyline(RA, (7.4, 24.0, 0), [(1.5, 62), (1.3, 92), (0.9, 118)], 0.8, 0.55, GOLD, "fin", mirror_into=LA)
        add(RA, (8.2, 4.8, -1.1), (8.7, 13.0, 1.1), RIBBON, "ribbon_tail", rot=(0, 0, 8), origin=(8.45, 13.0, 0),
            detail="hem", mirror_into=LA)

    # ============================================================== WAIST: imperial jade belt, apron, porcelain tassets
    add(W, (-4.6, 12.0, -2.75), (4.6, 13.5, 2.75), GOLD, "belt", hide=("up", "down"))
    for k, x in enumerate((-3.2, 3.2)):
        add(W, (x - 0.7, 12.1, -2.95), (x + 0.7, 13.4, -2.7), JADE, "belt_plaque", name=f"belt_plaque_{k}")
    for k, z in enumerate((-1.2, 1.2)):
        add(W, (4.6, 12.1, z - 0.7), (4.85, 13.4, z + 0.7), JADE, "belt_plaque_side", mirror_into=W,
            name=f"belt_plaque_side_{k}")
    add(W, (-1.4, 11.7, -3.05), (1.4, 13.8, -2.7), JADE, "belt_buckle", trim=GOLD)
    apron = 3.4 if tier == 4 else 4.6
    add(W, (-2.6, apron, -2.95), (2.6, 12.0, -2.55), NIGHT, "apron", rot=(-5, 0, 0), origin=(0, 12.0, -2.75),
        detail="stars")
    add(W, (-1.5, apron + 0.8, -3.15), (1.5, 11.4, -2.85), PORCELAIN, "apron_panel", rot=(-5, 0, 0),
        origin=(0, 12.0, -2.75), trim=GOLD)
    add(W, (3.6, 8.6, -2.6), (4.5, 12.1, 2.6), PORCELAIN, "tasset_hi", rot=(0, 0, 12), origin=(4.05, 12.1, 0),
        mirror_into=W)
    add(W, (3.9, 5.9, -2.85), (4.8, 9.2, 2.85), PORCELAIN, "tasset_lo", rot=(0, 0, 18), origin=(4.35, 9.2, 0),
        mirror_into=W)
    add(W, (3.95, 5.5, -2.9), (4.85, 6.1, 2.9), GOLD, "tasset_lip", rot=(0, 0, 18), origin=(4.35, 9.2, 0),
        mirror_into=W)
    add(W, (-2.9, 6.3, 2.6), (2.9, 12.1, 3.2), PORCELAIN, "tasset_back", rot=(8, 0, 0), origin=(0, 12.1, 2.9),
        trim=GOLD, hide=("north",))

    # ============================================================== LEGS
    add(RL, (-0.3, 4.6, -2.25), (4.1, 11.9, 2.25), NIGHT, "trouser", detail="stars", hide=("up",), mirror_into=LL)
    if tier >= 2:
        add(RL, (-0.2, 8.0, -2.85), (4.0, 11.6, -2.25), PORCELAIN, "thigh_plate", trim=GOLD, mirror_into=LL,
            hide=("south",))
    socket(RL, (1.9, 6.4, -2.55), 1.0, "knee", facing="z", mirror_into=LL)

    # ============================================================== BOOTS: porcelain greaves, gold cloud toes
    add(RF, (-0.4, 0.5, -2.5), (4.2, 4.8, 2.5), NIGHT, "boot", mirror_into=LF)
    add(RF, (-0.35, 1.4, -3.0), (4.15, 5.6, -2.45), PORCELAIN, "greave", rot=(-6, 0, 0), origin=(1.9, 5.6, -2.7),
        trim=GOLD, mirror_into=LF, hide=("south",))
    add(RF, (-0.35, 1.4, 2.45), (4.15, 4.8, 2.95), PORCELAIN, "heel_guard", mirror_into=LF, hide=("north",))
    add(RF, (-0.6, 5.2, -2.75), (4.4, 5.9, 2.75), GOLD, "boot_cuff", mirror_into=LF)
    add(RF, (-0.5, -0.3, -3.2), (4.3, 0.6, 2.6), GOLD, "sole", mirror_into=LF)
    add(RF, (0.7, 0.2, -4.2), (3.1, 1.5, -3.1), GOLD, "toe", mirror_into=LF)
    add(RF, (1.2, 0.9, -4.8), (2.6, 2.9, -4.0), GOLD, "toe_curl", rot=(32, 0, 0), origin=(1.9, 0.9, -4.4),
        mirror_into=LF)

    # ------------------------------------------------------------ helmet animation: the sun breathes, light circles the halo
    def animate(f, frame):
        k = 0.5 - 0.5 * math.cos(2 * math.pi * f / 12)
        for key, (rects, mat) in s.keys.items():
            if mat is SUN:
                for rect in rects.values():
                    s.tint(frame, rect, (255, 255, 255), 0.4 * k)
        for g in range(14):
            key = f"halo{g}"
            d = min((f - g * 12 // 14) % 12, (g * 12 // 14 - f) % 12)
            if d <= 1 and key in s.keys:
                for rect in s.keys[key][0].values():
                    s.tint(frame, rect, (255, 252, 230), 0.6 if d == 0 else 0.25)

    return s.finish(animation=animate, frames=12)


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
