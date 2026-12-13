"""Golden Sutra I-IV (Immortal): living scripture. Builds all four tiers as Blockbench models.

    py art/armour/golden_sutra/build.py

I: gold crown with a flame finial, saffron robe, a sutra scroll band across the chest, prayer-wheel pauldrons, script
   bracers, a glowing gold seal.
II: + dharma wheel on the back, scroll bands at the waist, script greaves.
III: + scripture plates orbiting the body at the chest, a halo plate behind the crown, larger wheels.
IV: + script that glows line by line, the wheel's spokes glint in turn, unrolled scroll banners.
Immortal: pulses, glints, animated script. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

GOLD = Material("gold", _c("FFF4C0"), _c("F8DC78"), _c("E2B84C"), _c("B28C2E"), _c("735A1A"), accent=_c("8A6A1E"), kind="metal")
SAFFRON = Material("saffron", _c("FFD58A"), _c("F7B653"), _c("E59A30"), _c("BD7720"), _c("804E12"), accent=_c("FFE6B0"), kind="cloth")
SCROLL = Material("scroll", _c("FFFDF2"), _c("F6EED8"), _c("E9DCBC"), _c("CDBB92"), _c("9C8A64"), accent=_c("A58D62"), kind="paper")
INK = Material("ink", _c("6A6070"), _c("4D4552"), _c("37313B"), _c("26222A"), _c("151217"), kind="cloth")
SEAL = Material("gold_glow", _c("FFFFF0"), _c("FFF1B8"), _c("FFDC6E"), _c("F0B53A"), _c("B8801C"), kind="glow")
UNDER = Material("sutra_maroon", _c("C46A5C"), _c("98443A"), _c("76302A"), _c("56201E"), _c("341210"), kind="cloth")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def wheel(s, group, c, r, key, facing="z", spokes=8, glow=True):
    """A dharma wheel: a rim of segments, spokes and a glowing hub."""
    cx, cy, cz = c
    s.crescent(group, c, r, 0.7, 0.45, GOLD, key + "_rim", start=0, end=360, segs=12, facing=facing)
    for k in range(spokes):
        a = 360.0 * k / spokes
        mx, my = cx + r * 0.5 * math.cos(math.radians(a)), cy + r * 0.5 * math.sin(math.radians(a))
        s.add(group, (mx - r * 0.5, my - 0.2, cz - 0.15), (mx + r * 0.5, my + 0.2, cz + 0.15), GOLD, f"{key}_spoke",
              rot=(0, 0, a), origin=(mx, my, cz), name=f"{key}_spoke_{k}")
    s.gem(group, c, 1.1, SEAL if glow else GOLD, key + "_hub", emissive=glow)


def prayer_wheel(s, group, c, r, h, key, mirror_into=None):
    x, y, z = c
    s.cylinder(group, c, r, h, GOLD, key, axis="y", steps=3, detail="script", mirror_into=mirror_into)
    s.cylinder(group, (x, y, z), r + 0.12, h * 0.45, SCROLL, key + "_band", axis="y", steps=3, detail="script",
               mirror_into=mirror_into)
    s.add(group, (x - 0.25, y + h / 2, z - 0.25), (x + 0.25, y + h / 2 + 1.4, z + 0.25), GOLD, key + "_finial",
          mirror_into=mirror_into)
    s.gem(group, (x, y + h / 2 + 1.8, z), 0.7, SEAL, key + "_tip", mirror_into=mirror_into)


def build(tier):
    s = SetBuilder(f"golden_sutra_{tier}", HERE, display=f"Golden Sutra {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: gold crown with a flame finial
    s.wrap(H, HEAD, 29.0, 31.0, 0.5, GOLD, "crown_band", detail="engrave")
    for k in range(5):
        x = -3.6 + 1.8 * k
        h = 2.4 if k in (0, 4) else (3.2 if k in (1, 3) else 4.0)
        add(H, (x - 0.65, 30.8, -4.95), (x + 0.65, 30.8 + h, -4.45), GOLD, f"crown_point{h:.0f}",
            rot=(-6, 0, 0), origin=(x, 30.8, -4.7), detail="cloud", name=f"crown_point_{k}")
    add(H, (-0.5, 32.4, -0.5), (0.5, 35.2, 0.5), GOLD, "finial")
    for k, (h, w) in enumerate(((1.8, 1.4), (1.2, 0.9))):
        add(H, (-w / 2, 35.0 + 1.4 * k, -w / 2), (w / 2, 35.0 + 1.4 * k + h, w / 2), SEAL, f"flame{k}",
            rot=(0, 45, 0), origin=(0, 35.0, 0), emissive=True)
    s.gem(H, (0, 30.0, -5.05), 1.0, SEAL, "crown_gem")
    if tier >= 3:
        s.disc(H, (0, 31.4, 5.3), 4.6 if tier == 3 else 5.2, 0.35, GOLD, "halo_plate", steps=3, detail="script")
        s.disc(H, (0, 31.4, 5.5), 3.0, 0.3, SCROLL, "halo_inner", steps=3, detail="script")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, SAFFRON, "robe")
    # the robe opens down the front onto the under-robe, edged in metal
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), UNDER, "under_robe", hide=("south",))
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), GOLD, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    add(B, (-0.95, 10.4, -3.0), (0.95, 27.2, -2.55), SCROLL, "scroll_band", rot=(0, 0, 33), origin=(0, 18.8, -2.8),
        detail="script")
    add(B, (-0.95, 10.4, 2.55), (0.95, 27.2, 3.0), SCROLL, "scroll_band_back", rot=(0, 0, -33), origin=(0, 18.8, 2.8),
        detail="script")
    s.roundel(B, (-1.6, 20.6, -3.2), 1.3, 0.4, GOLD, "seal_mount")
    s.gem(B, (-1.6, 20.6, -3.5), 0.95, SEAL, "seal")
    if tier >= 2:
        wheel(s, B, (0, 18.6, 4.0), 3.2 if tier == 2 else 3.8, "dharma_wheel")
    if tier >= 3:
        # scripture plates orbiting the chest
        n = 8 if tier == 3 else 10
        for k in range(n):
            a = 360.0 * k / n
            px, pz = 6.6 * math.sin(math.radians(a)), 4.6 * math.cos(math.radians(a))
            add(B, (px - 0.9, 18.0, pz - 0.12), (px + 0.9, 20.6, pz + 0.12), SCROLL, "orbit_plate", rot=(0, a, 0),
                origin=(px, 19.3, pz), detail="script", name=f"orbit_plate_{k}")

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, SAFFRON, "sleeve", mirror_into=LA)
    s.arc_plate(RA, (5.4, 21.2, 0), 3.2, -10, 3.6, 0.55, 5.4, GOLD, "shoulder_cap", detail="engrave", mirror_into=LA)
    prayer_wheel(s, RA, (6.6, 26.0, 0), 1.6 + 0.3 * (tier >= 3), 2.6 + 0.4 * (tier >= 3), "prayer_wheel",
                 mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.5, SCROLL, "script_bracer", detail="script", mirror_into=LA)
    s.wrap(RA, ARM_R, 15.4, 16.0, 0.65, GOLD, "bracer_rim", mirror_into=LA)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 12.0, 13.3, 0.6, GOLD, "belt", detail="engrave")
    add(W, (-4.2, 6.0, -2.75), (4.2, 12.2, -2.35), SAFFRON, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",))
    # the under-robe continues down the skirt
    add(W, (-1.2, 6.2, -2.92), (1.2, 12.2, -2.76), UNDER, "skirt_panel", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",))
    add(W, (-4.2, 6.0, 2.35), (4.2, 12.2, 2.75), SAFFRON, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 2:
        s.wrap(W, BODY, 9.6, 11.0, 0.75, SCROLL, "waist_scroll", detail="script")
    if tier == 4:
        for x in (-3.0, 3.0):
            add(W, (x - 0.9, 2.6, -3.15), (x + 0.9, 12.0, -2.9), SCROLL, "banner", rot=(-6, 0, 0), origin=(x, 12.0, -3.0),
                detail="script", name=f"banner_{x:+.0f}")
            s.cylinder(W, (x, 2.6, -3.0), 0.45, 2.2, GOLD, "banner_rod", axis="x", name=f"banner_rod_{x:+.0f}")

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, UNDER, "trousers", mirror_into=LL, hide=("up",))
    if tier >= 2:
        add(RL, (-0.25, 4.4, -2.95), (4.05, 9.6, -2.3), SCROLL, "greave", detail="script", trim=GOLD, mirror_into=LL,
            hide=("south",))
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.5, GOLD, "boot", detail="engrave", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), INK, "sole", mirror_into=LF)

    def animate(f, frame):
        k = 0.5 - 0.5 * math.cos(2 * math.pi * f / 12)
        for key, (rects, mat) in s.keys.items():
            if mat is SEAL:
                for rect in rects.values():
                    s.tint(frame, rect, (255, 255, 255), 0.45 * k)
        if tier == 4:     # the script glows line by line, the halo's scripture in turn
            for i, key in enumerate(("crown_band", "halo_plate", "halo_inner")):
                if f % 3 == i and key in s.keys:
                    for rect in s.keys[key][0].values():
                        s.tint(frame, rect, (255, 236, 160), 0.4)
    return s.finish(animation=animate, frames=12)


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
