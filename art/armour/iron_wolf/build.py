"""Iron Wolf I-IV (Jade & spiritual): the pack warrior. Builds all four tiers as Blockbench models.

    py art/armour/iron_wolf/build.py

I: fur hood with wolf ears, steel chest plate under a fur mantle, jagged steel pauldrons, a chain across the chest,
   amber pack stone at the collar (pulsing).
II: + spiked steel bracers, chain belt, fur-topped boots.
III: + wolf-skull helm (long snout, fangs, pointed ears, amber eyes), layered jagged pauldrons.
IV: + fur cape, claw-mark engraving, amber stones on the pauldrons; the eyes pulse and a glint runs along the fangs.
Jade & spiritual: gems pulse from tier I; IV adds a second effect. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

STEEL = Material("steel", _c("E6EAEE"), _c("B9C0C8"), _c("959DA8"), _c("6C7480"), _c("434952"), accent=_c("5A616B"), kind="metal")
FUR = Material("dark_fur", _c("8A8178"), _c("6C645C"), _c("554E48"), _c("403A35"), _c("27231F"), kind="cloth")
FUR_LIGHT = Material("grey_fur", _c("D8D4CE"), _c("B8B2AA"), _c("9A938A"), _c("787169"), _c("524C46"), kind="cloth")
LEATHER = Material("black_leather", _c("5A4F49"), _c("443B36"), _c("332C28"), _c("241F1C"), _c("141110"),
                   accent=_c("6A5C52"), kind="lacquer")
CHAIN = Material("chain", _c("D2D7DD"), _c("A9B0B9"), _c("858D98"), _c("5E6570"), _c("3A3F47"), kind="metal")
BONE = Material("bone", _c("FFFBEA"), _c("F1EACB"), _c("E0D5AE"), _c("BFB187"), _c("8A7E5C"), kind="lacquer")
AMBER = Material("amber", _c("FFF6C4"), _c("FFDC70"), _c("F5B02E"), _c("C98216"), _c("8A520B"), kind="jade")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def ear(s, group, base, h, key, mirror_into=None):
    """A tall pointed wolf ear leaning outwards (from its base), with a pale inner face."""
    x, y, z = base
    rz = -14 if x > 0 else 14
    s.add(group, (x - 1.1, y, z - 0.5), (x + 1.1, y + h, z + 0.5), FUR, key, rot=(-8, 0, rz), origin=base,
          mirror_into=mirror_into, name=f"{key}_{x:+.0f}")
    s.add(group, (x - 0.6, y + h - 0.2, z - 0.4), (x + 0.6, y + h + 1.3, z + 0.4), FUR, key + "_tip",
          rot=(-8, 0, rz), origin=base, mirror_into=mirror_into, name=f"{key}_tip_{x:+.0f}")
    s.add(group, (x - 0.55, y + 0.4, z - 0.65), (x + 0.55, y + h - 0.2, z - 0.45), FUR_LIGHT, key + "_inner",
          rot=(-8, 0, rz), origin=base, mirror_into=mirror_into, name=f"{key}_inner_{x:+.0f}")


def spikes(s, group, base_x, y, zs, length, key, mirror_into=None):
    for k, z in enumerate(zs):
        s.add(group, (base_x, y - 0.35, z - 0.35), (base_x + length, y + 0.35, z + 0.35), STEEL, key,
              rot=(0, 0, 18), origin=(base_x, y, z), mirror_into=mirror_into, name=f"{key}_{k}")


def build(tier):
    s = SetBuilder(f"iron_wolf_{tier}", HERE, display=f"Iron Wolf {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head
    if tier < 3:
        add(H, (-4.6, 31.9, -4.4), (4.6, 32.9, 4.8), FUR, "hood_top", hide=("down",))
        add(H, (4.0, 24.4, -4.2), (4.8, 32.2, 4.8), FUR, "hood_side", mirror_into=H, hide=("west",))
        add(H, (-4.6, 24.0, 4.0), (4.6, 32.2, 4.9), FUR, "hood_back", hide=("north",))
        add(H, (-4.7, 30.8, -4.75), (4.7, 32.3, -4.2), FUR_LIGHT, "hood_brow", hide=("south",))
        for x in (-2.7, 2.7):
            ear(s, H, (x, 32.6, -0.8), 2.6, "hood_ear")
    else:
        # wolf-skull helm: steel skull with a long snout over the brow, fangs, swept ears, amber eyes
        s.wrap(H, HEAD, 28.4, 32.4, 0.5, STEEL, "helm", detail="engrave")
        add(H, (-4.5, 32.2, -4.5), (4.5, 33.2, 4.5), STEEL, "helm_cap", hide=("down",))
        add(H, (-1.8, 29.6, -8.4), (1.8, 32.2, -4.3), STEEL, "snout", rot=(8, 0, 0), origin=(0, 31.0, -4.4),
            detail="engrave")
        add(H, (-1.2, 31.6, -8.2), (1.2, 32.6, -4.6), STEEL, "snout_ridge", rot=(8, 0, 0), origin=(0, 31.0, -4.4))
        add(H, (-0.7, 30.9, -8.75), (0.7, 31.8, -8.2), LEATHER, "nose", rot=(8, 0, 0), origin=(0, 31.0, -4.4))
        for x in (-1.3, 1.3):
            add(H, (x - 0.25, 28.0, -8.0), (x + 0.25, 29.8, -7.4), BONE, "fang", rot=(8, 0, 0), origin=(0, 31.0, -4.4),
                name=f"fang_{x:+.0f}")
            s.gem(H, (x * 1.55, 31.0, -4.9), 0.7, AMBER, "eye", rot=(0, 0, 45), name=f"eye_{x:+.0f}")
        for x in (-3.0, 3.0):
            ear(s, H, (x, 32.9, 0.6), 3.4, "helm_ear")
        add(H, (-4.7, 24.6, 4.0), (4.7, 28.6, 5.1), FUR, "nape_fur", rot=(12, 0, 0), origin=(0, 28.6, 4.5),
            detail="fringe")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, LEATHER, "undercoat", detail="stitch")
    add(B, (-4.4, 14.0, -3.0), (4.4, 22.6, -2.4), STEEL, "chest_plate", detail="engrave" if tier < 4 else "lamellar",
        hide=("south",))
    add(B, (-4.4, 14.0, 2.4), (4.4, 22.6, 3.0), STEEL, "back_plate", detail="engrave", hide=("north",))
    s.wrap(B, BODY, 22.3, 25.2, 1.1, FUR, "fur_mantle", detail="fringe")
    s.gem(B, (0, 23.3, -3.5), 0.9, AMBER, "pack_stone")
    for k in range(6):   # a chain from the right shoulder to the left hip
        t = k / 5
        add(B, (3.4 - 6.8 * t - 0.5, 22.0 - 8.4 * t - 0.35, -3.3), (3.4 - 6.8 * t + 0.5, 22.0 - 8.4 * t + 0.35, -3.0),
            CHAIN, "chain_link", rot=(0, 0, 51 if k % 2 else -39), origin=(3.4 - 6.8 * t, 22.0 - 8.4 * t, -3.15),
            name=f"chain_link_{k}")
    if tier == 4:
        add(B, (-4.8, 11.6, 2.9), (4.8, 23.4, 3.8), FUR, "fur_cape", rot=(8, 0, 0), origin=(0, 23.4, 3.35),
            detail="fringe", hide=("north",))

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, LEATHER, "sleeve", mirror_into=LA)
    n = 1 if tier < 3 else 2
    for k in range(n):
        s.arc_plate(RA, (5.4, 21.2, 0), 3.3 + 0.35 * k, -6 - 30 * k, 3.8, 0.65, 5.6, STEEL, f"pauldron{k}",
                    detail="engrave", mirror_into=LA, name=f"pauldron_{k}")
    spikes(s, RA, 8.4, 22.6, (-1.6, 0.0, 1.6), 2.0 + 0.6 * (tier >= 3), "pauldron_spike", mirror_into=LA)
    if tier >= 3:
        spikes(s, RA, 8.8, 20.2, (-1.0, 1.0), 1.6, "pauldron_spike_low", mirror_into=LA)
    add(RA, (4.2, 23.2, -2.9), (8.4, 24.9, 2.9), FUR, "shoulder_fur", rot=(0, 0, -10), origin=(6.3, 24.9, 0),
        detail="fringe", mirror_into=LA)
    if tier == 4:
        s.gem(RA, (9.3, 21.6, 0), 0.85, AMBER, "pauldron_stone", rot=(45, 0, 0), mirror_into=LA)
    if tier >= 2:
        s.wrap(RA, ARM_R, 12.4, 15.8, 0.5, STEEL, "bracer", detail="engrave", mirror_into=LA)
        spikes(s, RA, 8.4, 14.2, (-1.0, 1.0), 1.2, "bracer_spike", mirror_into=LA)
    else:
        s.wrap(RA, ARM_R, 12.4, 15.6, 0.4, LEATHER, "wrist_wrap", detail="stitch", mirror_into=LA)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 12.0, 13.3, 0.55, LEATHER, "belt", detail="stitch")
    if tier >= 2:
        for k in range(5):
            add(W, (-4.0 + 2.0 * k - 0.5, 11.6, -3.2), (-4.0 + 2.0 * k + 0.5, 12.3, -2.9), CHAIN, "belt_chain",
                rot=(0, 0, 30 if k % 2 else -30), origin=(-4.0 + 2.0 * k, 11.95, -3.05), name=f"belt_chain_{k}")
    add(W, (-4.3, 6.4, -2.8), (4.3, 12.2, -2.4), FUR, "fur_skirt_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.6),
        detail="fringe", hide=("south",))
    add(W, (-4.3, 6.4, 2.4), (4.3, 12.2, 2.8), FUR, "fur_skirt_back", rot=(5, 0, 0), origin=(0, 12.2, 2.6),
        detail="fringe", hide=("north",))
    add(W, (3.7, 6.8, -2.5), (4.55, 12.2, 2.5), STEEL, "tasset", rot=(0, 0, 9), origin=(4.1, 12.2, 0),
        detail="engrave", mirror_into=W)

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, LEATHER, "trousers", mirror_into=LL, hide=("up",))
    add(RL, (-0.2, 4.8, -2.95), (4.0, 7.9, -2.3), STEEL, "knee_guard", detail="engrave", mirror_into=LL,
        hide=("south",))
    s.wrap(RF, LEG_R, 0.5, 4.8, 0.5, STEEL if tier >= 3 else LEATHER, "boot", mirror_into=LF, z_front=-2.85,
           hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), LEATHER, "sole", mirror_into=LF)
    if tier >= 2:
        s.wrap(RF, LEG_R, 4.4, 5.8, 0.8, FUR, "boot_fur", detail="fringe", mirror_into=LF)
    glint = ["fang", "snout_ridge"] if tier == 4 else None
    anim = s.pulse([AMBER], 0.5, glint=glint)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
