"""Wanderer I-IV (Mortal): the road-worn traveller. Builds all four tiers as editable Blockbench models.

    py art/armour/wanderer/build.py

I: headband, flax cross-collar tunic, folded shoulder pads, rope belt with a gourd, linen leg wraps, straw sandals.
II: + conical straw hat (douli), straw shoulder capelets, leather bracers, belt pouch.
III: + layered straw rain cape (suoyi), bedroll across the back, indigo scarf, leather boots.
IV: + wide hat with a red tassel, leather pauldrons under the straw, bronze clasp and buckle, knee pads, bronze toes.
Mortal: no glow, no animation. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

def M(name, kind, *hexes, accent=None):
    return Material(name, *(_c(h) for h in hexes), accent=_c(accent) if accent else None, kind=kind)


# painter v2, hue-shifted: warm highlights, cool shadows. Value structure: indigo cloth and leather dark, flax mid,
# straw and linen light, bronze the accent.
FLAX = M("flax", "cloth", "F6EDD2", "E8D7AC", "D0B988", "A48A62", "6E5C44", accent="A98F66")
FLAX_DARK = M("flax_dark", "cloth", "DDCBA0", "C5AE80", "A89064", "7E6A4C", "524434", accent="7C6A47")
LINEN = M("linen", "cloth", "FFFCF0", "F0E8D4", "DDD2B6", "B4A88E", "7E7464", accent="B8AA8A")
STRAW = M("straw", "cloth", "FFF2B4", "EDD585", "D2B45E", "A48840", "6A5424")
ROPE = M("rope", "cloth", "EED9A4", "D2B87C", "B49860", "887046", "56462E")
LEATHER = M("leather", "lacquer", "CFA070", "AE7E50", "8C5E38", "653F28", "3C2418", accent="A9825A")
INDIGO = M("indigo", "cloth", "96A6D0", "6E80B2", "50619A", "37467A", "222B50", accent="C9D2EA")
BRONZE = M("bronze", "metal", "FFE0A0", "E4B060", "BE863A", "8A5A24", "4E3014")
CORD = M("cord", "cloth", "FF9C84", "E2604A", "B83A2C", "802622", "4A1412")
GOURD = M("gourd", "lacquer", "FAE6A0", "E2C46C", "C2A04A", "927430", "5A4418")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def build(tier):
    s = SetBuilder(f"wanderer_{tier}", HERE, display=f"Wanderer {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)

    # ------------------------------------------------------------------ head
    s.wrap(H, HEAD, 28.4, 29.7, 0.45, INDIGO, "headband", detail="stitch")
    add(H, (-0.8, 28.2, 4.35), (0.8, 29.9, 5.15), INDIGO, "headband_knot")
    for k, rx in enumerate((24, 38)):
        add(H, (-0.9 + k * 1.0, 25.4 + k * 0.6, 4.6), (-0.1 + k * 1.0, 28.6, 4.9), INDIGO, f"headband_tail{k}",
            rot=(rx, 0, 0), origin=(0, 28.6, 4.75), name=f"headband_tail_{k}")
    if tier == 1:
        add(H, (-1.1, 31.9, -1.1), (1.1, 33.5, 1.1), FLAX, "topknot_wrap", hide=("down",))
        add(H, (-1.8, 32.6, -0.2), (1.8, 32.95, 0.2), BRONZE if tier > 1 else LEATHER, "topknot_pin")
    else:
        # the douli: a wide conical straw hat, the family's silhouette
        R, n = (8.6, 14) if tier < 4 else (9.8, 16)
        top = 34.7 if tier < 4 else 35.4
        s.cone_plates(H, (0, top, 0), R, 20, n, 0.45, STRAW, f"hat{tier}", detail="weave", hide=("north",))
        add(H, (-0.6, top, -0.6), (0.6, top + 0.7, 0.6), STRAW if tier < 4 else BRONZE, "hat_knob")
        # chin cords
        for x in (4.3, -4.6):
            add(H, (x, 25.6, -0.15), (x + 0.3, 31.8, 0.15), ROPE, "chin_cord", name=f"chin_cord_{x:+.0f}")
        if tier == 4:
            # red tassel hanging from the back of the brim
            add(H, (-0.15, 27.6, 8.3), (0.15, 32.3, 8.6), CORD, "tassel_cord", rot=(8, 0, 0), origin=(0, 32.3, 8.45))
            s.cylinder(H, (0, 27.0, 8.85), 0.55, 1.6, CORD, "tassel", axis="y", detail="fringe")
            add(H, (-0.4, 27.9, 8.45), (0.4, 28.3, 9.25), BRONZE, "tassel_cap")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.4, 24.1, 0.35, FLAX, "tunic")
    # the inner linen robe shows in the V of the cross collar (two layers, not one flat tunic)
    add(B, (-1.7, 19.0, -2.62), (1.7, 24.2, -2.5), LINEN, "under_robe", hide=("south",))
    add(B, (-0.95, 16.6, -2.8), (0.95, 24.7, -2.5), INDIGO, "lapel_r", rot=(0, 0, -27), origin=(0, 20.8, -2.6),
        detail="stitch")
    add(B, (-0.95, 20.8, -2.88), (0.95, 24.7, -2.58), INDIGO, "lapel_l", rot=(0, 0, 27), origin=(0, 22.9, -2.7))
    add(B, (-2.6, 15.2, 2.45), (0.4, 18.4, 2.75), FLAX_DARK, "back_patch", detail="stitch", hide=("north",))
    if tier >= 3:
        s.wrap(B, BODY, 23.0, 24.9, 0.75, INDIGO, "scarf", detail="stitch")
        add(B, (-3.2, 17.6, -3.05), (-1.8, 23.2, -2.75), INDIGO, "scarf_tail", rot=(0, 0, 8), origin=(-2.5, 23.2, -2.9),
            detail="fringe")
        # straw rain cape over the back: three layered, fringed tiers
        for k, (y0, y1, z, rx) in enumerate([(19.4, 24.8, 2.45, 9), (15.2, 20.4, 2.8, 12), (11.0 if tier == 4 else 12.4,
                                                                                         16.2, 3.15, 15)]):
            w = 4.8 + 0.15 * k
            add(B, (-w, y0, z), (w, y1, z + 0.7), STRAW, f"cape{k}", rot=(rx, 0, 0), origin=(0, y1, z + 0.35),
                detail="thatch", hide=("north",), name=f"cape_{k}")
        # bedroll across the upper back, two rope straps
        s.cylinder(B, (0, 23.9, 4.6), 1.35, 9.6, INDIGO if tier == 3 else LEATHER, "bedroll", axis="x", steps=2)
        for x in (-2.8, 2.8):
            s.cylinder(B, (x, 23.9, 4.6), 1.55, 0.5, ROPE, "bedroll_strap", axis="x", steps=2,
                       name=f"bedroll_strap_{x:+.0f}")
    if tier == 4:
        s.disc(B, (0, 23.3, -3.05), 0.85, 0.4, BRONZE, "cape_clasp", steps=2)
        for side in (-1, 1):
            add(B, (side * 0.6 - 0.15, 23.0, -2.95), (side * 0.6 + 0.15, 24.8, -2.75), ROPE, "clasp_cord",
                rot=(0, 0, side * 40), origin=(side * 0.6, 23.3, -2.85), name=f"clasp_cord_{side:+d}")

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.8, 24.1, 0.35, FLAX, "sleeve", mirror_into=LA)
    s.wrap(RA, ARM_R, 15.1, 16.1, 0.6, FLAX_DARK, "sleeve_roll", mirror_into=LA)
    if tier == 1:
        s.wrap(RA, ARM_R, 12.5, 15.1, 0.25, LINEN, "forearm_wrap", detail="stitch", mirror_into=LA)
    else:
        s.wrap(RA, ARM_R, 12.4, 15.4, 0.5, LEATHER, "bracer", detail="stitch", mirror_into=LA)
        add(RA, (3.4, 13.4, -2.65), (8.6, 13.9, 2.65), ROPE if tier < 4 else BRONZE, "bracer_lace", mirror_into=LA)
    if tier == 1:
        add(RA, (4.1, 22.4, -2.6), (8.5, 24.45, 2.6), FLAX_DARK, "shoulder_pad", rot=(0, 0, -9), origin=(6.4, 24.45, 0),
            detail="stitch", mirror_into=LA)
    if tier == 4:
        s.arc_plate(RA, (5.6, 21.4, 0), 3.05, -14, 3.6, 0.6, 5.6, LEATHER, "pauldron_leather", detail="stitch",
                    mirror_into=LA)
    if tier >= 2:
        for k, ang in enumerate((8, -30) if tier < 4 else (6, -26, -58)):
            s.arc_plate(RA, (5.6, 21.4, 0), 3.55, ang, 3.4, 0.5, 5.8, STRAW, f"capelet{k}", detail="thatch",
                        mirror_into=LA, name=f"capelet_{k}")

    # ------------------------------------------------------------------ waist
    # the robe below the belt: front and back flaps, open at the sides so the legs move freely
    add(W, (-3.6, 5.2 if tier < 3 else 4.4, -2.7), (3.6, 12.3, -2.4), FLAX, "robe_front", rot=(-5, 0, 0),
        origin=(0, 12.3, -2.55), detail="hem", hide=("south",))
    add(W, (-3.6, 5.0 if tier < 3 else 4.2, 2.4), (3.6, 12.3, 2.7), FLAX, "robe_back", rot=(6, 0, 0),
        origin=(0, 12.3, 2.55), detail="hem", hide=("north",))
    s.wrap(W, BODY, 12.0, 14.1, 0.45, INDIGO, "sash")
    s.wrap(W, BODY, 12.15, 13.25, 0.6, ROPE, "rope_belt", detail="weave")
    if tier == 4:
        s.disc(W, (0, 12.7, -2.95), 0.8, 0.35, BRONZE, "buckle", steps=2)
    else:
        add(W, (-0.7, 12.0, -3.05), (0.7, 13.4, -2.6), ROPE, "belt_knot", rot=(0, 0, 45), origin=(0, 12.7, -2.8))
    for k, rz in enumerate((-6, 10)):
        add(W, (-0.55 + k * 0.7, 8.6 + k * 0.8, -2.95), (-0.15 + k * 0.7, 12.4, -2.7), ROPE, f"rope_end{k}",
            rot=(0, 0, rz), origin=(0, 12.4, -2.8), name=f"rope_end_{k}")
    # gourd on the right hip
    s.cylinder(W, (4.55, 9.9, -0.6), 1.05, 1.9, GOURD, "gourd_body", axis="y", steps=2)
    s.cylinder(W, (4.55, 11.35, -0.6), 0.6, 1.0, GOURD, "gourd_neck", axis="y", steps=2)
    add(W, (4.3, 11.8, -0.85), (4.8, 12.3, -0.35), LEATHER if tier < 4 else BRONZE, "gourd_cork")
    if tier >= 2:
        add(W, (-5.05, 10.4, -1.3), (-3.95, 12.4, 1.1), LEATHER, "pouch", detail="stitch")
        add(W, (-5.15, 11.7, -1.4), (-4.65, 12.5, 1.2), LEATHER, "pouch_flap")

    # ------------------------------------------------------------------ legs
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, INDIGO if tier >= 2 else FLAX_DARK, "trousers", mirror_into=LL,
           hide=("up",))
    if tier == 4:
        add(RL, (-0.3, 5.0, -2.9), (4.1, 8.0, -2.25), LEATHER, "knee_pad", rot=(-6, 0, 0), origin=(1.9, 8.0, -2.6),
            detail="stitch", mirror_into=LL, hide=("south",))

    # ------------------------------------------------------------------ feet
    if tier <= 2:
        s.wrap(RF, LEG_R, 0.7, 5.3, 0.45, LINEN, "leg_wrap", detail="stitch", mirror_into=LF, hide=("down",))
        add(RF, (-0.6, -0.3, -3.0), (4.4, 0.7, 2.4), STRAW, "sandal", detail="weave", mirror_into=LF)
        add(RF, (-0.65, 0.5, -2.2), (4.45, 1.0, -1.6), ROPE, "sandal_strap", mirror_into=LF)
    else:
        s.wrap(RF, LEG_R, 0.6, 4.6, 0.5, LEATHER, "boot", detail="stitch", mirror_into=LF, z_front=-2.7,
               hide=())
        s.wrap(RF, LEG_R, 4.2, 6.2, 0.6, LINEN, "boot_wrap", detail="stitch", mirror_into=LF)
        add(RF, (-0.65, -0.3, -3.2), (4.45, 0.65, 2.6), LEATHER, "boot_sole", mirror_into=LF)
        if tier == 4:
            add(RF, (0.2, 0.3, -3.55), (3.6, 1.9, -2.75), BRONZE, "toe_cap", mirror_into=LF)
    return s.finish()


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
