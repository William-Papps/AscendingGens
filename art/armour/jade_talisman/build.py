"""Jade Talisman I-IV: the jade guardian of the talisman sect (mid-game benchmark, docs/MODELLING_STANDARDS.md).

    py art/armour/jade_talisman/build.py

Value structure (dark to light): indigo robe and leather underneath, jade plates in the middle, gold trim and the crest on
top, purple spirit gems as the accent. Painted by pixelpaint2 (hue-shifted ramps, material-specific shading).

I   kabuto-style jade helm with a flared neck guard and a gold crest disc; heart-mirror breastplate over an indigo robe
    with an ivory cross collar; two-lame pauldrons; gold-plaqued belt with a talisman banner; jade greaves, cloud toes.
II  + short crest horns, a third pauldron lame, jade thigh plates, a jade bi on the back, twin helm talismans.
III + full crescent horns, beast-mouth shoulder guards, a gold half-mask, a floating talisman halo behind the head,
    talisman-wrapped vambraces.
IV  + spurred horns tipped with gems, a ring of talismans orbiting a jade bi behind the back, a longer banner.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c      # noqa: E402


def M(name, kind, *hexes, accent=None):
    return Material(name, *(_c(h) for h in hexes), accent=_c(accent) if accent else None, kind=kind)


# hue-shifted ramps: highlights lean yellow-green / warm, shadows lean blue / cool
JADE = M("jade", "jade", "D8FFE6", "8EE6B4", "3FB58A", "227F6E", "0F4550")
JADE_PALE = M("jade_pale", "jade", "EFFFF4", "B4F0CC", "6FD3A6", "3C9C88", "1C5A5C")
GOLD = M("gold", "metal", "FFF6C2", "F5D45E", "D9A632", "A4661F", "5E3214")
INDIGO = M("indigo", "cloth", "9C8AD6", "6E5BB4", "4A3A8C", "2F2463", "1A1238", accent="D9A632")
IVORY = M("ivory", "cloth", "FFFFF4", "F6F0DC", "EAE0C4", "CDBE98", "A8987A")
PAPER = M("paper", "paper", "FFFFF8", "F7F0DA", "EFE5C8", "D6C7A2", "2E211B", accent="C8372A")
LEATHER = M("leather", "lacquer", "8C6A52", "6B4E3C", "4E372B", "36241C", "1E1410")
GEM = M("spirit_gem", "glow", "FFFFFF", "E3C8FF", "A979F0", "7346C8", "3E1F7A")
FANG = M("fang", "paper", "FFFFF4", "F2EBD6", "E0D4B4", "B9A983", "6E6048")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def build(tier):
    s = SetBuilder(f"jade_talisman_{tier}", HERE, display=f"Jade Talisman {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)

    def gem(group, c, size, key, mirror_into=None, rot=(0, 0, 45)):
        s.gem(group, c, size, GEM, key, rot=rot, mirror_into=mirror_into)

    def socket(group, c, r, key, facing="z", mirror_into=None, gem_size=None):
        """A gem set into a gold socket: the gem sinks halfway into the ring, so it reads as set, not stuck on."""
        s.roundel(group, c, r, 0.45, GOLD, key + "_socket", facing=facing, mirror_into=mirror_into)
        off = {"z": (0, 0, -0.32), "x": (0.32, 0, 0)}[facing]
        gem(group, tuple(a + b for a, b in zip(c, off)), gem_size or r * 1.05, key + "_gem", mirror_into=mirror_into,
            rot=(0, 0, 45) if facing == "z" else (45, 0, 0))

    def talisman(group, top, length, key, rot=(0, 0, 0), mirror_into=None, name=None, clip=True, width=1.3):
        x, y, z = top
        add(group, (x - width / 2, y - length, z - 0.08), (x + width / 2, y, z + 0.08), PAPER, key, rot=rot,
            origin=top, detail="seal", mirror_into=mirror_into, name=name)
        if clip:
            add(group, (x - width / 2 - 0.1, y - 0.45, z - 0.2), (x + width / 2 + 0.1, y + 0.1, z + 0.2), GOLD,
                "talisman_clip", rot=rot, origin=top, mirror_into=mirror_into, name=(name or key) + "_clip")

    def polyline(group, start, segs, thick, depth, mat, key, mirror_into=None, taper=0.75):
        """A curved bar (horn, crest arm) from segments: (length, angle in degrees from +x, counter-clockwise)."""
        px, py, pz = start
        n = len(segs)
        for k, (ln, ang) in enumerate(segs):
            t = thick * (1 - (1 - taper) * k / max(1, n - 1))
            add(group, (px - 0.15, py - t / 2, pz - depth / 2), (px + ln + 0.15, py + t / 2, pz + depth / 2), mat,
                f"{key}{k}", rot=(0, 0, ang), origin=(px, py, pz), mirror_into=mirror_into, name=f"{key}_{k}")
            px += ln * math.cos(math.radians(ang))
            py += ln * math.sin(math.radians(ang))
        return px, py, pz

    # ============================================================== HELMET: jade kabuto, flared neck guard, crest
    # a stepped dome (a pixel circle seen from the side), gold rib down the front, gold tehen knob on top
    add(H, (-4.6, 28.6, -4.6), (4.6, 31.4, 4.6), JADE, "helm_bowl", hide=("down",))
    add(H, (-4.05, 31.3, -4.05), (4.05, 32.4, 4.05), JADE, "helm_dome0", hide=("down",))
    add(H, (-3.1, 32.3, -3.1), (3.1, 33.2, 3.1), JADE_PALE, "helm_dome1", hide=("down",))
    add(H, (-1.8, 33.1, -1.8), (1.8, 33.7, 1.8), GOLD, "helm_cap", hide=("down",))
    add(H, (-0.7, 33.6, -0.7), (0.7, 34.5, 0.7), GOLD, "helm_knob")
    add(H, (-0.45, 29.0, -4.8), (0.45, 33.2, 4.8), GOLD, "helm_rib", hide=("down",))
    add(H, (-4.95, 28.1, -4.95), (4.95, 29.0, -4.5), GOLD, "brow_band", detail="scroll", hide=("south",))
    add(H, (4.5, 28.1, -4.95), (4.95, 29.0, 4.95), GOLD, "brow_band_side", mirror_into=H, hide=("west",))
    add(H, (-4.95, 28.1, 4.5), (4.95, 29.0, 4.95), GOLD, "brow_band_back", hide=("north",))
    add(H, (-4.3, 28.2, -5.5), (4.3, 28.6, -4.7), GOLD, "visor", rot=(-12, 0, 0), origin=(0, 28.4, -4.7))
    # neck guard: two flared jade lames and a gold lip, back and sides
    for t, (y0, y1, flare, mat) in enumerate([(26.9, 28.6, 16, JADE), (25.3, 27.1, 26, JADE), (24.4, 25.4, 34, GOLD)]):
        grow = 0.35 * t
        add(H, (-5.0 - grow, y0, 4.5 + grow * 0.6), (5.0 + grow, y1, 5.1 + grow * 0.6), mat, f"shikoro_back{t}",
            rot=(flare, 0, 0), origin=(0, y1, 4.8), hide=("north",))
        add(H, (4.5 + grow * 0.6, y0, -2.4 + t * 0.2), (5.1 + grow * 0.6, y1, 5.0 + grow), mat, f"shikoro_side{t}",
            rot=(0, 0, -flare), origin=(4.8, y1, 0), mirror_into=H, hide=("west",))
    # turned-back front wings of the neck guard
    add(H, (4.7, 26.6, -5.3), (5.25, 29.0, -3.0), JADE, "fukigaeshi", rot=(0, -28, -10), origin=(4.95, 29.0, -3.0),
        trim=GOLD, mirror_into=H)
    add(H, (4.65, 26.4, -5.35), (5.3, 26.9, -2.95), GOLD, "fukigaeshi_lip", rot=(0, -28, -10),
        origin=(4.95, 29.0, -3.0), mirror_into=H)
    # crest: gold-rimmed jade disc with a spirit gem
    s.roundel(H, (0, 30.5, -5.2), 1.75, 0.5, GOLD, "crest_rim")
    s.roundel(H, (0, 30.5, -5.45), 1.25, 0.3, JADE_PALE, "crest_face")
    gem(H, (0, 30.5, -5.65), 0.85, "crest_gem")
    if tier >= 2:
        # kuwagata horns: broad gold crescents that reach out past the helm, then hook upward
        horn = [(2.1, 10), (1.7, 40)] if tier == 2 else [(2.1, 6), (2.0, 28), (1.9, 56), (1.5, 84), (0.9, 112)]
        tip = polyline(H, (1.3, 30.7, -5.2), horn, 1.15, 0.6, GOLD, "horn", mirror_into=H, taper=0.5)
        if tier >= 4:
            polyline(H, (3.4, 31.0, -5.15), [(1.4, 62), (1.1, 94)], 0.7, 0.5, GOLD, "spur", mirror_into=H)
            gem(H, (tip[0] - 0.2, tip[1] + 0.2, tip[2]), 0.7, "horn_gem", mirror_into=H)
    # helm talismans hang from the neck guard
    for k, x in enumerate((0.0,) if tier == 1 else (-1.4, 1.4)):
        talisman(H, (x, 28.4, 5.35), 3.8, "helm_talisman", rot=(16, 0, 0), name=f"helm_talisman_{k}",
                 width=2.0)
    if tier >= 3:
        add(H, (-3.3, 24.5, -4.8), (3.3, 26.9, -4.35), GOLD, "half_mask", detail="slits", hide=("south",))
        add(H, (-3.7, 26.6, -4.85), (3.7, 27.2, -4.3), GOLD, "mask_rim", hide=("south",))
        for k in range(7):
            a = 90 + (k - 3) * 30
            x, y = 6.2 * math.cos(math.radians(a)), 29.6 + 6.2 * math.sin(math.radians(a))
            talisman(H, (x, y + 1.2, 6.2), 2.4, "halo_talisman", rot=(0, 0, a - 90), name=f"halo_{k}", clip=False,
                     width=1.1)

    # ============================================================== CHEST: indigo robe, cross collar, heart mirror
    add(B, (-4.3, 12.3, -2.3), (4.3, 24.0, 2.3), INDIGO, "robe", hide=("up", "down"))
    add(B, (-0.65, 18.0, -2.6), (0.65, 24.6, -2.3), IVORY, "collar", rot=(0, 0, -27), origin=(0, 18.0, -2.45),
        mirror_into=B)
    add(B, (-4.25, 23.4, 2.25), (4.25, 24.6, 2.75), IVORY, "collar_back")
    add(B, (-3.1, 13.3, -3.05), (3.1, 21.0, -2.3), JADE, "breastplate", trim=GOLD, hide=("south",))
    add(B, (3.0, 13.3, -3.0), (4.85, 20.6, -2.3), JADE, "breast_side", rot=(0, -24, 0), origin=(3.0, 17, -2.65),
        mirror_into=B, hide=("south",))
    add(B, (-3.25, 20.8, -3.25), (3.25, 21.45, -2.3), GOLD, "breast_rim", detail="scroll")
    s.roundel(B, (0, 17.4, -3.25), 2.2, 0.5, GOLD, "mirror_rim")
    s.roundel(B, (0, 17.4, -3.5), 1.6, 0.3, JADE_PALE, "mirror_face")
    gem(B, (0, 17.4, -3.7), 0.95, "mirror_gem")
    add(B, (-3.7, 13.4, 2.3), (3.7, 22.6, 3.0), JADE, "backplate", trim=GOLD, detail="panel", hide=("north",))
    if tier >= 2:
        s.roundel(B, (0, 18.2, 3.25), 2.0, 0.45, JADE_PALE, "back_bi")
        socket(B, (0, 18.2, 3.55), 0.75, "back_bi_core", facing="z")

    # ============================================================== ARMS: lamellar pauldrons, beast-mouth guards
    add(RA, (3.9, 12.6, -2.25), (8.1, 24.0, 2.25), INDIGO, "sleeve", hide=("up", "down"))
    PC = (5.4, 21.3, 0.0)
    # lames in small angle steps so the shoulder reads as a curve, not a staircase
    lames = [(18, 3.1, 5.8), (-10, 3.3, 6.1), (-38, 3.3, 6.4)] + ([(-64, 3.1, 6.6)] if tier >= 2 else [])
    for i, (ang, ln, dp) in enumerate(lames):
        s.arc_plate(RA, PC, 3.4, ang, ln, 0.7, dp, JADE if i < len(lames) - 1 else JADE_PALE, f"pauldron{i}",
                    mirror_into=LA, name=f"pauldron_{i}")
    for zs in (-1, 1):   # front and back flanges close the shell: two overlapping lames, not one framed slab
        z0, z1 = (-3.4, -2.85) if zs < 0 else (2.85, 3.4)
        side = "front" if zs < 0 else "back"
        inner = ("south",) if zs < 0 else ("north",)
        add(RA, (5.0, 21.4, z0), (8.5, 24.3, z1), JADE, "flange_hi", rot=(-8 * zs, 0, -14),
            origin=(6.7, 24.3, (z0 + z1) / 2), mirror_into=LA, name="flange_hi_" + side, hide=inner)
        add(RA, (5.6, 19.0, z0 - 0.25 * (zs < 0)), (8.9, 21.8, z1 + 0.25 * (zs > 0)), JADE_PALE, "flange_lo",
            rot=(-8 * zs, 0, -20), origin=(7.2, 21.8, (z0 + z1) / 2), mirror_into=LA, name="flange_lo_" + side, hide=inner)
        add(RA, (5.55, 18.7, z0 - 0.3 * (zs < 0)), (8.95, 19.2, z1 + 0.3 * (zs > 0)), GOLD, "flange_lip",
            rot=(-8 * zs, 0, -20), origin=(7.2, 21.8, (z0 + z1) / 2), mirror_into=LA, name="flange_lip_" + side, hide=inner)
    add(RA, (5.0, 24.2, -2.4), (7.4, 24.9, 2.4), GOLD, "pauldron_cap", rot=(0, 0, -8), origin=(6.2, 24.5, 0),
        mirror_into=LA)
    if tier >= 3:
        # tunjian: a gold beast head on the upper arm, the arm emerging from its jaws
        add(RA, (8.0, 16.8, -2.0), (9.3, 20.0, 2.0), GOLD, "beast_head", mirror_into=LA)
        add(RA, (9.2, 19.5, -1.9), (9.75, 20.2, 1.9), GOLD, "beast_brow", detail="scroll", mirror_into=LA)
        add(RA, (9.2, 18.0, -0.55), (9.85, 19.3, 0.55), GOLD, "beast_nose", mirror_into=LA)
        for zz in (-1.0, 1.0):
            gem(RA, (9.45, 19.25, zz), 0.55, "beast_eye", mirror_into=LA, rot=(45, 0, 0))
            add(RA, (9.0, 16.0, zz - 0.25), (9.5, 17.0, zz + 0.25), FANG, "beast_fang", mirror_into=LA,
                name=f"beast_fang_{zz:+.0f}")
        s.crescent(RA, (8.7, 18.4, 0), 2.6, 0.9, 0.6, GOLD, "beast_mane", start=20, end=160, segs=4, facing="x",
                   mirror_into=LA)
    else:
        socket(RA, (8.75, 19.6, 0), 0.9, "pauldron_boss", facing="x", mirror_into=LA)
    add(RA, (3.85, 13.0, -2.35), (8.15, 16.8, 2.35), JADE, "vambrace", mirror_into=LA, hide=("up", "down"))
    add(RA, (3.65, 16.6, -2.55), (8.35, 17.2, 2.55), GOLD, "vambrace_rim", mirror_into=LA)
    add(RA, (8.2, 13.3, -0.45), (8.5, 16.5, 0.45), GOLD, "vambrace_ridge", mirror_into=LA)
    add(RA, (3.6, 12.4, -2.6), (8.4, 13.0, 2.6), GOLD, "cuff", mirror_into=LA)
    if tier >= 3:
        talisman(RA, (6.0, 16.4, -2.6), 3.2, "arm_talisman", rot=(0, 0, 0), mirror_into=LA, clip=False, width=1.1)

    # ============================================================== WAIST: belt plaques, banner, layered tassets
    add(W, (-4.6, 12.0, -2.75), (4.6, 13.5, 2.75), LEATHER, "belt", hide=("up", "down"))
    for k, x in enumerate((-3.0, 3.0)):
        add(W, (x - 0.75, 12.15, -2.95), (x + 0.75, 13.35, -2.7), GOLD, "plaque", detail="rivets", name=f"plaque_{k}")
    add(W, (-1.3, 11.6, -3.1), (1.3, 13.9, -2.7), GOLD, "buckle", detail="rivets")
    gem(W, (0, 12.75, -3.25), 0.8, "buckle_gem")
    add(W, (-2.4, 5.4, -2.95), (2.4, 12.0, -2.55), INDIGO, "apron", rot=(-6, 0, 0), origin=(0, 12.0, -2.75),
        detail="hem")
    banner = {1: 5.4, 2: 6.2, 3: 6.8, 4: 8.2}[tier]
    talisman(W, (0, 11.7, -3.3), banner, "banner", rot=(-7, 0, 0), width=3.0)
    add(W, (3.6, 8.6, -2.6), (4.5, 12.1, 2.6), JADE, "tasset_hi", rot=(0, 0, 12), origin=(4.05, 12.1, 0),
        mirror_into=W)
    add(W, (3.9, 5.9, -2.85), (4.8, 9.2, 2.85), JADE, "tasset_lo", rot=(0, 0, 18), origin=(4.35, 9.2, 0),
        mirror_into=W)
    add(W, (3.95, 5.5, -2.9), (4.85, 6.1, 2.9), GOLD, "tasset_lip", rot=(0, 0, 18), origin=(4.35, 9.2, 0),
        mirror_into=W)
    add(W, (-2.9, 6.3, 2.6), (2.9, 12.1, 3.2), JADE, "tasset_back", rot=(8, 0, 0), origin=(0, 12.1, 2.9),
        trim=GOLD, hide=("north",))

    # ============================================================== LEGS
    add(RL, (-0.3, 4.6, -2.25), (4.1, 11.9, 2.25), INDIGO, "trouser", hide=("up",), mirror_into=LL)
    if tier >= 2:
        add(RL, (-0.2, 8.0, -2.85), (4.0, 11.6, -2.25), JADE, "thigh_plate", trim=GOLD, mirror_into=LL,
            hide=("south",))
    socket(RL, (1.9, 6.4, -2.55), 1.0, "knee", facing="z", mirror_into=LL, gem_size=0.7)

    # ============================================================== BOOTS: leather boots, jade greaves, cloud toes
    add(RF, (-0.4, 0.5, -2.5), (4.2, 4.8, 2.5), LEATHER, "boot", mirror_into=LF)
    add(RF, (-0.35, 1.4, -3.0), (4.15, 5.6, -2.45), JADE, "greave", rot=(-6, 0, 0), origin=(1.9, 5.6, -2.7),
        trim=GOLD, mirror_into=LF, hide=("south",))
    add(RF, (-0.6, 5.2, -2.75), (4.4, 5.9, 2.75), GOLD, "boot_cuff", mirror_into=LF)
    add(RF, (-0.35, 1.4, 2.45), (4.15, 4.8, 2.95), JADE, "heel_guard", mirror_into=LF, hide=("north",))
    add(RF, (-0.5, -0.3, -3.2), (4.3, 0.6, 2.6), GOLD, "sole", mirror_into=LF)
    add(RF, (0.8, 0.2, -4.1), (3.0, 1.4, -3.1), GOLD, "toe", mirror_into=LF)
    add(RF, (1.3, 0.9, -4.6), (2.5, 2.6, -3.9), GOLD, "toe_curl", rot=(32, 0, 0), origin=(1.9, 0.9, -4.25),
        mirror_into=LF)

    if tier == 4:
        # a ring of talismans orbiting a jade bi behind the back
        for k in range(10):
            a = 360.0 * k / 10 + 18
            x, y = 5.6 * math.cos(math.radians(a)), 18.2 + 5.6 * math.sin(math.radians(a))
            talisman(B, (x, y + 1.2, 5.6), 2.4, "orbit_talisman", rot=(0, 0, a - 90), name=f"orbit_{k}", clip=False,
                     width=1.1)
        s.roundel(B, (0, 18.2, 5.2), 2.4, 0.4, GOLD, "orbit_ring")
        s.roundel(B, (0, 18.2, 5.0), 1.85, 0.35, JADE_PALE, "orbit_bi")
        gem(B, (0, 18.2, 4.75), 1.1, "orbit_gem")

    # ------------------------------------------------------------ helmet animation: gems breathe, crest catches light
    def animate(f, frame):
        k = 0.5 - 0.5 * math.cos(2 * math.pi * f / 12)
        for key, (rects, mat) in s.keys.items():
            if mat is GEM:
                for rect in rects.values():
                    s.tint(frame, rect, (255, 255, 255), 0.45 * k)
        sweep = [x for x in ("horn0", "horn1", "horn2", "horn3", "horn4") if x in s.keys] or ["crest_rim_0", "crest_rim_1", "crest_rim_2"]
        for g, key in enumerate(sweep):
            d = abs(f - (3 + g))
            if d <= 1:
                for rect in s.keys[key][0].values():
                    s.tint(frame, rect, (255, 250, 225), 0.5 if d == 0 else 0.2)

    return s.finish(animation=animate, frames=12)


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
