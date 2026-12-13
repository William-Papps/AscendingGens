"""Azure Wind I-IV (Jade & spiritual): the wind-step cultivator. Builds all four tiers as Blockbench models.

    py art/armour/azure_wind/build.py

I: headband with swept-back blades at the temples, white vest over a sky robe, short streaming scarf, swept shoulder
   blades, wind-spiral gem on the chest (pulsing), finned boots.
II: + longer scarf, forearm fins, spiral buckle.
III: + finned crest helm, three-blade shoulder fans, swept wind skirt.
IV: + two long scarf tails, wing blades on the back, a glint sweeping along the blades.
Jade & spiritual: gems pulse from tier I; IV adds a second effect. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

SKY = Material("azure", _c("C8EBFF"), _c("8FD0FA"), _c("5DB3EE"), _c("3E8FCB"), _c("24639A"), accent=_c("E6F6FF"), kind="cloth")
WHITE = Material("wind_white", _c("FFFFFF"), _c("F3F9FD"), _c("E2EEF6"), _c("C3D5E2"), _c("8FA6B8"), accent=_c("9FD3F5"), kind="cloth")
SILVER = Material("silver", _c("FFFFFF"), _c("E3ECF2"), _c("C2D0DA"), _c("94A6B4"), _c("5F7282"), accent=_c("5DB3EE"), kind="metal")
WIND = Material("wind_gem", _c("F4FFFF"), _c("C8FBFF"), _c("8CEEF7"), _c("56CBE0"), _c("2E98B5"), kind="glow")
UNDER = Material("azure_cobalt", _c("7FA6E0"), _c("4A74BE"), _c("325A9E"), _c("223F78"), _c("13264C"), kind="cloth")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def blade(s, group, root, length, width, rot, key, mat=SILVER, mirror_into=None, name=None):
    """A swept blade: a long plate with a narrower tip, pivoting at its root (+z is 'back')."""
    x, y, z = root
    s.add(group, (x - 0.18, y - width / 2, z), (x + 0.18, y + width / 2, z + length), mat, key, rot=rot, origin=root,
          trim=SKY if mat is SILVER else None, mirror_into=mirror_into, name=name)
    s.add(group, (x - 0.15, y - width / 4, z + length - 0.2), (x + 0.15, y + width / 4, z + length + 1.4), mat,
          key + "_tip", rot=rot, origin=root, mirror_into=mirror_into, name=(name or key) + "_tip")


def build(tier):
    s = SetBuilder(f"azure_wind_{tier}", HERE, display=f"Azure Wind {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head
    if tier < 3:
        s.wrap(H, HEAD, 29.0, 30.0, 0.45, SKY, "headband", detail="stitch")
        for k, (dy, ln, rx) in enumerate(((0.0, 4.2, -16), (0.9, 3.2, -30))):
            blade(s, H, (4.55, 29.5 + dy, -1.6), ln, 1.0, (rx, 0, 0), f"temple_blade{k}", mirror_into=H,
                  name=f"temple_blade_{k}")
    else:
        s.wrap(H, HEAD, 28.6, 31.2, 0.5, SILVER, "helm", detail="engrave")
        add(H, (-4.5, 31.1, -4.5), (4.5, 32.6, 4.5), SKY, "helm_cap", trim=SILVER, hide=("down",))
        add(H, (-0.35, 32.4, -3.8), (0.35, 34.2, 3.0), SILVER, "crest_fin", rot=(14, 0, 0), origin=(0, 32.5, -3.8),
            trim=SKY)
        for k, (dy, ln, rx) in enumerate(((0.0, 5.0, -14), (1.0, 4.0, -28), (2.0, 3.0, -42))):
            blade(s, H, (4.7, 29.2 + dy, -1.8), ln, 1.1, (rx, 0, 0), f"helm_blade{k}", mirror_into=H,
                  name=f"helm_blade_{k}")
    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, SKY, "robe")
    # the robe opens down the front onto the under-robe, edged in metal
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), UNDER, "under_robe", hide=("south",))
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), SILVER, "robe_edge",
            name=f"robe_edge_{sx:+d}", hide=("south",))
    for side in (-1, 1):
        add(B, (0.8 if side > 0 else -4.55, 13.0, -2.95), (4.55 if side > 0 else -0.8, 24.0, -2.5), WHITE,
            "vest_front", detail="cloud", hide=("south",), name=f"vest_front_{side:+d}")
    add(B, (-4.55, 13.0, 2.5), (4.55, 24.0, 2.95), WHITE, "vest_back", hide=("north",))
    if tier >= 2:
        s.disc(B, (0, 17.6, 3.05), 2.0 + 0.4 * (tier >= 3), 0.35, SKY, "back_spiral", steps=3, detail="cloud",
               trim=SILVER)
    s.roundel(B, (0, 18.8, -3.0), 1.3, 0.35, SILVER, "spiral_mount")
    s.gem(B, (0, 18.8, -3.3), 1.0, WIND, "spiral_gem")
    # streaming scarf from the neck, swept back
    s.wrap(B, BODY, 23.0, 24.8, 0.8, SKY, "scarf_wrap", detail="stitch")
    tails = {1: [(3.5, 58)], 2: [(5.5, 62)], 3: [(6.5, 64)], 4: [(8.5, 66), (7.0, 74)]}[tier]
    for k, (ln, rx) in enumerate(tails):
        add(B, (-1.6 + 2.2 * k, 23.4 - ln, 2.9), (0.2 + 2.2 * k, 24.4, 3.3), SKY, f"scarf_tail{k}",
            rot=(-rx, 0, 6 - 12 * k), origin=(-0.7 + 2.2 * k, 24.2, 3.1), detail="fringe", name=f"scarf_tail_{k}")
    if tier == 4:
        for k, (ln, ry, rx) in enumerate(((7.4, 34, -16), (6.0, 52, -2))):
            blade(s, B, (1.6, 21.4 - 1.8 * k, 2.95), ln, 1.8, (rx, ry, 0), f"wing_blade{k}", mirror_into=B,
                  name=f"wing_blade_{k}")

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, WHITE, "sleeve", mirror_into=LA)
    n = 2 if tier < 3 else 3
    for k in range(n):
        blade(s, RA, (8.2, 23.4 - 1.1 * k, -2.0), 5.4 - 0.7 * k, 1.8, (-6 - 10 * k, 0, -26 - 8 * k),
              f"shoulder_blade{k}", mirror_into=LA, name=f"shoulder_blade_{k}")
    s.arc_plate(RA, (5.4, 21.2, 0), 3.2, -10, 3.6, 0.55, 5.4, SILVER, "shoulder_cap", detail="engrave", edge=SKY,
                mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.45, SILVER, "bracer", detail="engrave", mirror_into=LA)
    if tier >= 2:
        blade(s, RA, (8.5, 14.4, -0.8), 3.4, 1.0, (-18, 0, 0), "forearm_fin", mirror_into=LA)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 12.0, 13.3, 0.6, SILVER, "belt", detail="engrave")
    if tier >= 2:
        s.roundel(W, (0, 12.65, -3.0), 0.9, 0.35, SKY, "buckle")
    add(W, (-4.2, 6.4, -2.75), (4.2, 12.2, -2.35), SKY, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",))
    # the under-robe continues down the skirt
    add(W, (-1.2, 6.6, -2.92), (1.2, 12.2, -2.76), UNDER, "skirt_panel", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",))
    add(W, (-4.2, 6.4, 2.35), (4.2, 12.2, 2.75), SKY, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 3:
        for k in range(2):
            blade(s, W, (4.4, 11.6 - 1.6 * k, -1.6), 4.6 - 0.8 * k, 1.3, (8 + 10 * k, 0, -8), f"skirt_blade{k}",
                  mirror_into=W, name=f"skirt_blade_{k}")

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, UNDER, "trousers", mirror_into=LL, hide=("up",))
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.45, SKY, "boot", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.2), (4.45, 0.6, 2.6), SILVER, "sole", mirror_into=LF)
    blade(s, RF, (4.3, 3.6, -1.4), 3.2 + 0.4 * (tier >= 3), 1.0, (-10, 0, 0), "ankle_fin", mirror_into=LF)
    glint = [f"shoulder_blade{k}" for k in range(n)] + ["helm_blade0", "helm_blade1"] if tier == 4 else None
    anim = s.pulse([WIND], 0.5, glint=glint)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
