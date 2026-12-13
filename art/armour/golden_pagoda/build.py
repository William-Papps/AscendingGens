"""Golden Pagoda I-IV (Soul-forged): the living pagoda. Builds all four tiers as Blockbench models.

    py art/armour/golden_pagoda/build.py

I: one-roof pagoda helm (jade tiles, upturned gold eaves), pagoda-roof pauldrons, red temple body with gold pillars and
   lintel, tiered gold base at the waist.
II: + two-roof helm, bells hanging from the eaves, jade tile panels.
III: + three-roof helm, double-roof pauldrons, a lintel crest on the chest.
IV: + spire with a glowing pearl, glowing jade at the pillars, a glint running along every eave.
Soul-forged: flowing glow; IV animated glints. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

GOLD = Material("gold", _c("FFF2B8"), _c("F5D872"), _c("DDB54B"), _c("AF8A2F"), _c("715A1A"), accent=_c("8A6A1E"), kind="metal")
RED = Material("temple_red", _c("F27A64"), _c("D44A39"), _c("B2332A"), _c("85241F"), _c("531512"), accent=_c("F5D872"), kind="lacquer")
TILE = Material("jade_tile", _c("B6F0D2"), _c("7FD6AF"), _c("4FB48A"), _c("33896A"), _c("1D5C47"), kind="jade")
PEARL = Material("pearl_glow", _c("FFFFFF"), _c("FFF6DC"), _c("FFE6A6"), _c("F2C668"), _c("C08F34"), kind="glow")
JADE = Material("jade_glow", _c("F2FFF9"), _c("C4FBE5"), _c("84ECC6"), _c("4FC9A0"), _c("2A9A76"), kind="glow")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def roof(s, group, apex, half, pitch, key, bells=False, mirror_into=None):
    """A square pagoda roof: four tiled planes from the apex, gold upturned eave tips at the corners."""
    s.cone_plates(group, apex, half, pitch, 4, 0.45, TILE, key, detail="plates", yaw0=0, hide=("north",))
    if mirror_into is not None:
        s.cone_plates(mirror_into, (-apex[0], apex[1], apex[2]), half, pitch, 4, 0.45, TILE, key, detail="plates",
                      yaw0=0, hide=("north",), name=key + "_l")
    import math
    ax, ay, az = apex
    drop = half * math.tan(math.radians(pitch))
    for k, (sx, sz) in enumerate(((1, 1), (1, -1), (-1, 1), (-1, -1))):
        cx, cz = ax + sx * half * 0.98, az + sz * half * 0.98
        s.add(group, (cx - 0.45, ay - drop - 0.4, cz - 0.45), (cx + 0.45, ay - drop + 1.4, cz + 0.45), GOLD,
              key + "_eave", rot=(-24 * sz, 0, 24 * sx), origin=(cx, ay - drop, cz), mirror_into=mirror_into,
              name=f"{key}_eave_{k}")
        if bells:
            s.cylinder(group, (cx, ay - drop - 1.3, cz), 0.35, 0.8, GOLD, key + "_bell", axis="y",
                       mirror_into=mirror_into, name=f"{key}_bell_{k}")
    # gold eave band under the roof edge
    s.add(group, (ax - half, ay - drop - 0.5, az - half), (ax + half, ay - drop, az + half), GOLD, key + "_band",
          hide=("up",), mirror_into=mirror_into)


def build(tier):
    s = SetBuilder(f"golden_pagoda_{tier}", HERE, display=f"Golden Pagoda {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: stacked pagoda roofs
    s.wrap(H, HEAD, 28.4, 31.4, 0.5, RED, "helm_wall", detail="engrave")
    for x in (-3.9, 3.9):
        for z in (-3.9, 3.9):
            add(H, (x - 0.45, 28.2, z - 0.45), (x + 0.45, 31.6, z + 0.45), GOLD, "helm_pillar",
                name=f"helm_pillar_{x:+.0f}_{z:+.0f}")
    tiers = {1: 1, 2: 2, 3: 3, 4: 3}[tier]
    y, half = 33.6, 5.8
    for k in range(tiers):
        roof(s, H, (0, y, 0), half, 26, f"helm_roof{k}", bells=tier >= 2 and k == 0)
        if k < tiers - 1:
            add(H, (-half * 0.55, y - 0.6, -half * 0.55), (half * 0.55, y + 1.0, half * 0.55), RED, f"helm_storey{k}",
                detail="engrave", trim=GOLD)
        y += 1.9
        half *= 0.68
    if tier == 4:
        add(H, (-0.3, y - 1.5, -0.3), (0.3, y + 1.4, 0.3), GOLD, "spire")
        for k in range(3):
            s.cylinder(H, (0, y - 0.9 + 0.7 * k, 0), 0.55 - 0.1 * k, 0.25, GOLD, "spire_ring", axis="y",
                       name=f"spire_ring_{k}")
        s.gem(H, (0, y + 1.8, 0), 1.0, PEARL, "spire_pearl", rot=(45, 45, 0))

    # ------------------------------------------------------------------ body: red temple with gold pillars
    s.wrap(B, BODY, 12.3, 24.1, 0.35, RED, "body")
    for x in (-3.6, 3.6):
        add(B, (x - 0.55, 12.6, -2.95), (x + 0.55, 23.4, -2.4), GOLD, "pillar", detail="engrave", name=f"pillar_{x:+.0f}")
        add(B, (x - 0.55, 12.6, 2.4), (x + 0.55, 23.4, 2.95), GOLD, "pillar_back", name=f"pillar_back_{x:+.0f}")
        if tier == 4:
            s.gem(B, (x, 18.0, -3.1), 0.7, JADE, "pillar_jade", name=f"pillar_jade_{x:+.0f}")
    add(B, (-4.65, 22.6, -3.0), (4.65, 23.8, 3.0), GOLD, "lintel", detail="engrave")
    if tier >= 2:
        add(B, (-2.6, 14.0, -2.85), (2.6, 21.8, -2.45), TILE, "tile_panel", detail="plates", hide=("south",))
    if tier >= 3:
        add(B, (-2.0, 23.6, -3.0), (2.0, 25.0, -2.5), GOLD, "lintel_crest", detail="cloud")
        s.gem(B, (0, 24.3, -3.15), 0.75, JADE if tier == 4 else GOLD, "lintel_gem", emissive=tier == 4)

    # ------------------------------------------------------------------ arms: pagoda-roof pauldrons
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, RED, "sleeve", mirror_into=LA)
    roof(s, RA, (6.4, 27.0, 0), 3.4, 30, "pauldron_roof", bells=False, mirror_into=LA)
    if tier >= 3:
        roof(s, RA, (6.6, 24.6, 0), 4.0, 22, "pauldron_roof_low", mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.45, GOLD, "bracer", detail="engrave", mirror_into=LA)

    # ------------------------------------------------------------------ waist: tiered base
    s.wrap(W, BODY, 11.8, 13.4, 0.75, GOLD, "base_band", detail="engrave")
    add(W, (-4.5, 6.4, -2.85), (4.5, 12.0, -2.4), RED, "base_front", rot=(-6, 0, 0), origin=(0, 12.0, -2.6),
        trim=GOLD, hide=("south",))
    add(W, (-4.5, 6.4, 2.4), (4.5, 12.0, 2.85), RED, "base_back", rot=(6, 0, 0), origin=(0, 12.0, 2.6), trim=GOLD,
        hide=("north",))
    add(W, (3.8, 6.6, -2.6), (4.65, 12.0, 2.6), RED, "base_side", rot=(0, 0, 8), origin=(4.2, 12.0, 0), trim=GOLD,
        mirror_into=W)

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, RED, "trousers", mirror_into=LL, hide=("up",))
    s.wrap(RF, LEG_R, 0.5, 5.0, 0.5, GOLD, "boot", detail="engrave", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), RED, "sole", mirror_into=LF)
    s.wrap(RF, LEG_R, 4.6, 5.4, 0.65, TILE, "boot_cuff", mirror_into=LF)
    if tier == 4:
        anim = s.pulse([PEARL, JADE], 0.45, glint=["helm_roof0_eave", "helm_roof1_eave", "helm_roof2_eave",
                                                   "pauldron_roof_eave"])
    elif tier >= 2:
        anim = s.pulse([], 0.0, glint=["helm_roof0_eave", "pauldron_roof_eave"], glint_amount=0.4)
    else:
        anim = (None, 0)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
