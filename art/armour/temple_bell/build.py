"""Temple Bell I-IV (Cultivation): the bronze temple guardian. Builds all four tiers as Blockbench models.

    py art/armour/temple_bell/build.py

I: bell-shaped bronze helm with a flared rim and hanging loop, flared bell pauldrons, dark robe, two small bells on red
   cords at the belt, engraved bracers.
II: + verdigris patina, three belt bells, wider pauldrons with a second bell ring.
III: + bronze chest plate with a bell relief, flared bell-plate skirt, red cord knots.
IV: + great bell on the back, spirit stones on the helm and chest (pulsing), a ringing glint around the rims.
Cultivation: only tier IV glows. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

BRONZE = Material("temple_bronze", _c("F2C98A"), _c("D8A55E"), _c("BA8540"), _c("8E6029"), _c("5A3B16"),
                  accent=_c("6FB59E"), kind="metal")
VERDI = Material("verdigris", _c("B8E5D4"), _c("86CDB5"), _c("5EAE96"), _c("438A74"), _c("2A5D4D"), accent=_c("D8A55E"), kind="metal")
CLOTH = Material("temple_cloth", _c("6E645C"), _c("564D46"), _c("433B35"), _c("312A25"), _c("1E1916"),
                 accent=_c("7E7268"), kind="cloth")
CORD = Material("red_cord", _c("F08A7A"), _c("D9594A"), _c("B23A2E"), _c("822922"), _c("501611"), kind="cloth")
GOLD = Material("gold", _c("FFF0B0"), _c("F2D56E"), _c("D6B04A"), _c("A8862E"), _c("6E5619"), kind="metal")
SPIRIT = Material("spirit_stone", _c("FFF8E8"), _c("FFE7B0"), _c("FFCF73"), _c("E6A63F"), _c("A9731C"), kind="glow")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def bell(s, group, top, radius, height, key, mat=BRONZE, n=8, cord=True):
    """A small hanging bell: a steep cone of plates, a rim, a clapper and (optionally) a red cord."""
    import math
    pitch = math.degrees(math.atan2(height, radius))
    s.cone_plates(group, top, radius, pitch, n, 0.28, mat, key, detail=None)
    x, y, z = top
    s.gem(group, (x, y - height - 0.25, z), radius * 0.45, BRONZE, key + "_clapper", emissive=False)
    if cord:
        s.add(group, (x - 0.15, y - 0.1, z - 0.15), (x + 0.15, y + 1.2, z + 0.15), CORD, key + "_cord")


def build(tier):
    s = SetBuilder(f"temple_bell_{tier}", HERE, display=f"Temple Bell {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    patina = "patina" if tier >= 2 else "engrave"
    # ------------------------------------------------------------------ head: the bell helm
    s.wrap(H, HEAD, 27.6, 30.6, 0.5, BRONZE, "helm_wall", detail="engrave")
    s.cone_plates(H, (0, 35.2, 0), 5.0, 50, 12, 0.55, BRONZE, "helm_crown", detail=patina, hide=("north",))
    s.wrap(H, HEAD, 27.2, 28.0, 1.0, VERDI if tier >= 2 else BRONZE, "helm_rim")
    add(H, (-0.35, 35.0, -1.0), (0.35, 36.6, 1.0), BRONZE, "helm_loop")
    add(H, (-0.35, 36.2, -0.35), (0.35, 36.9, 0.35), BRONZE, "helm_loop_top")
    if tier == 4:
        s.gem(H, (0, 31.4, -5.1), 1.1, SPIRIT, "helm_stone")
        add(H, (-1.6, 30.2, -5.0), (1.6, 32.6, -4.5), GOLD, "helm_stone_mount", detail="engrave")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, CLOTH, "robe", detail="stitch")
    add(B, (-0.65, 16.8, -2.75), (0.65, 24.7, -2.45), CORD, "lapel", rot=(0, 0, -28), origin=(0, 20.8, -2.6))
    if tier >= 3:
        add(B, (-4.5, 13.4, -3.0), (4.5, 23.4, -2.45), BRONZE, "chest_plate", detail=patina, hide=("south",))
        add(B, (-1.7, 15.6, -3.25), (1.7, 19.6, -2.9), VERDI, "bell_relief", detail="engrave")
        add(B, (-1.1, 19.4, -3.25), (1.1, 21.0, -2.9), VERDI, "bell_relief_top")
        for x in (-3.3, 3.3):
            add(B, (x - 0.4, 22.0, -3.3), (x + 0.4, 23.6, -2.9), CORD, "cord_knot", name=f"cord_knot_{x:+.0f}")
    if tier == 4:
        s.gem(B, (0, 18.0, -3.45), 0.9, SPIRIT, "chest_stone")
        bell(s, B, (0, 25.0, 4.2), 3.0, 7.0, "back_bell", n=10, cord=False)
        add(B, (-0.3, 24.0, 3.3), (0.3, 25.6, 4.6), CORD, "back_bell_cord")

    # ------------------------------------------------------------------ arms: flared bell pauldrons
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, CLOTH, "sleeve", mirror_into=LA)
    r = 3.7 if tier < 2 else 4.2
    import math
    s.cone_plates(RA, (6.0, 26.2, 0), r, 56, 10, 0.5, BRONZE, "pauldron_bell", detail=patina, hide=("north",))
    if tier >= 2:
        s.cone_plates(RA, (6.3, 23.0, 0), r + 0.2, 52, 10, 0.4, VERDI, "pauldron_ring", hide=("north",))
    s.cone_plates(LA, (-6.0, 26.2, 0), r, 56, 10, 0.5, BRONZE, "pauldron_bell", detail=patina, hide=("north",),
                  name="pauldron_bell_l")
    if tier >= 2:
        s.cone_plates(LA, (-6.3, 23.0, 0), r + 0.2, 52, 10, 0.4, VERDI, "pauldron_ring", hide=("north",),
                      name="pauldron_ring_l")
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.5, BRONZE, "bracer", detail="engrave", mirror_into=LA)

    # ------------------------------------------------------------------ waist: belt bells, bell skirt
    s.wrap(W, BODY, 12.0, 13.3, 0.6, CORD, "belt", detail="weave")
    xs = {1: (-2.6, 2.6), 2: (-3.0, 0.0, 3.0), 3: (-3.0, 0.0, 3.0), 4: (-3.0, 0.0, 3.0)}[tier]
    for k, x in enumerate(xs):
        bell(s, W, (x, 11.6, -3.2), 0.85, 1.6, "belt_bell", n=4)
    add(W, (-4.2, 6.6, -2.75), (4.2, 12.2, -2.35), CLOTH, "skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        hide=("south",))
    add(W, (-4.2, 6.6, 2.35), (4.2, 12.2, 2.75), CLOTH, "skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.55),
        hide=("north",))
    if tier >= 3:
        for k, (x, rz) in enumerate(((4.2, 10), (-4.2, -10))):
            add(W, (x - 0.45, 6.4, -2.4), (x + 0.45, 12.2, 2.4), BRONZE, "skirt_bell_plate", rot=(0, 0, rz),
                origin=(x, 12.2, 0), detail=patina, name=f"skirt_bell_plate_{k}")
        add(W, (-3.6, 6.8, 2.6), (3.6, 12.2, 3.2), BRONZE, "skirt_back_plate", rot=(9, 0, 0), origin=(0, 12.2, 2.9),
            detail=patina)

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.4, 12.0, 0.3, CLOTH, "trousers", mirror_into=LL, hide=("up",))
    if tier >= 2:
        add(RL, (-0.2, 4.8, -2.95), (4.0, 7.8, -2.3), BRONZE, "knee_plate", detail=patina, mirror_into=LL,
            hide=("south",))
    s.wrap(RF, LEG_R, 0.5, 4.8, 0.5, CLOTH, "boot", mirror_into=LF, z_front=-2.85, hide=("down",))
    s.wrap(RF, LEG_R, 4.4, 5.2, 0.65, BRONZE, "boot_cuff", detail="engrave", mirror_into=LF)
    add(RF, (-0.65, -0.3, -3.2), (4.45, 0.6, 2.6), BRONZE, "sole", mirror_into=LF)
    anim = s.pulse([SPIRIT], 0.5, glint=["helm_rim", "pauldron_bell", "helm_crown"]) if tier == 4 else (None, 0)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
