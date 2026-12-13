"""Heavenly Qilin I-IV (Divine): the holy qilin. Builds all four tiers as Blockbench models.

    py art/armour/heavenly_qilin/build.py

I: jade-scaled helm with gold antlers, a tuft of holy-fire mane, jade scale cuirass with gold edges, scale pauldrons,
   cloven gold hoof boots; holy fire flickers.
II: + two-tine antlers, a flame mane down the back, holy fire on the shoulders.
III: + three-tine antlers, a qilin tail with a flame tip, cloud-wrapped hooves, gold horn on the brow.
IV: + a holy-fire crest, a fiercer mane, glowing jade eyes on the pauldrons; all holy fire flickers brighter.
Divine: mythic beast, holy fire. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

JADE = Material("qilin_jade", _c("C4F5DE"), _c("86DDB8"), _c("52BE92"), _c("36926E"), _c("1E5F47"), kind="jade")
GOLD = Material("gold", _c("FFF4C0"), _c("F8DC78"), _c("E2B84C"), _c("B28C2E"), _c("735A1A"), accent=_c("8A6A1E"), kind="metal")
WHITE = Material("qilin_white", _c("FFFFFF"), _c("F7F9F6"), _c("E7ECE6"), _c("C8D2C8"), _c("94A094"), kind="lacquer")
HOLY = Material("holy_fire", _c("FFFFFF"), _c("FFFCE0"), _c("FFF1A8"), _c("F7D66A"), _c("D9A834"), kind="glow")
CLOUD = Material("cloud", _c("FFFFFF"), _c("F2F8FF"), _c("E0ECF8"), _c("C4D6EA"), _c("94AACA"), kind="cloth")
EYE = Material("jade_eye", _c("F2FFF9"), _c("C4FBE5"), _c("84ECC6"), _c("4FC9A0"), _c("2A9A76"), kind="glow")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}


def antler(s, group, base, side, tines, scale, key):
    """A gold antler: a main beam sweeping up and back with `tines` points branching forwards."""
    x, y, z = base
    s.add(group, (x - 0.4, y, z - 0.4), (x + 0.4, y + 5.0 * scale, z + 0.4), GOLD, key, rot=(34, 0, -side * 22),
          origin=base, name=f"{key}_beam_{side:+d}")
    for k in range(tines):
        t = 0.35 + 0.25 * k
        ty = y + 5.0 * scale * t * math.cos(math.radians(34))
        tz = z + 5.0 * scale * t * math.sin(math.radians(34))
        tx = x - side * 5.0 * scale * t * math.sin(math.radians(22)) * 0.5
        s.add(group, (tx - 0.25, ty, tz - 0.25), (tx + 0.25, ty + 2.2 * scale, tz + 0.25), GOLD, key + "_tine",
              rot=(-26, 0, -side * (8 + 10 * k)), origin=(tx, ty, tz), name=f"{key}_tine_{side:+d}_{k}")


def flame(s, group, base, h, rot, key, name, w=1.0):
    x, y, z = base
    s.add(group, (x - w / 2, y, z - 0.25), (x + w / 2, y + h, z + 0.25), HOLY, key, rot=rot, origin=base,
          emissive=True, name=name)
    s.add(group, (x - w / 4, y + h - 0.2, z - 0.2), (x + w / 4, y + h + h * 0.45, z + 0.2), HOLY, key + "_tip", rot=rot,
          origin=base, emissive=True, name=name + "_tip")


def build(tier):
    s = SetBuilder(f"heavenly_qilin_{tier}", HERE, display=f"Heavenly Qilin {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: antlered helm, flame mane
    s.wrap(H, HEAD, 28.0, 31.8, 0.55, JADE, "helm", detail="scales")
    add(H, (-4.6, 31.7, -4.6), (4.6, 32.8, 4.6), JADE, "helm_cap", detail="scales", trim=GOLD, hide=("down",))
    add(H, (-4.8, 29.8, -5.1), (4.8, 30.8, -4.4), GOLD, "brow_band", detail="engrave")
    if tier >= 3:
        add(H, (-0.45, 30.6, -5.2), (0.45, 33.6, -4.4), GOLD, "brow_horn", rot=(-20, 0, 0), origin=(0, 30.6, -4.8))
    tines = {1: 1, 2: 2, 3: 3, 4: 3}[tier]
    for side in (1, -1):
        antler(s, H, (side * 3.2, 32.4, -0.6), side, tines, 1.0 + 0.15 * (tier >= 3), "antler")
    nm = {1: 3, 2: 4, 3: 4, 4: 5}[tier]
    for k in range(nm):
        flame(s, H, (-1.8 + 3.6 * k / max(1, nm - 1), 31.4 - 0.4 * (k % 2), 4.6), 3.0 + 0.8 * (k % 2) + 0.8 * (tier == 4),
              (48, 0, 0), "mane", f"mane_head_{k}", w=1.4)
    if tier == 4:
        for k, rz in enumerate((-24, 0, 24)):
            flame(s, H, (0, 32.6, -3.0), 3.2 if k == 1 else 2.4, (-16, 0, rz), "crest_fire", f"crest_fire_{k}", w=1.2)

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, WHITE, "under")
    add(B, (-4.6, 13.4, -3.0), (4.6, 23.6, -2.45), JADE, "cuirass", detail="scales", trim=GOLD, hide=("south",))
    add(B, (-4.6, 13.4, 2.45), (4.6, 23.6, 3.0), JADE, "backplate", detail="scales", trim=GOLD, hide=("north",))
    s.disc(B, (0, 19.2, -3.15), 1.5, 0.4, GOLD, "chest_seal", steps=3, detail="cloud")
    s.gem(B, (0, 19.2, -3.45), 1.0, EYE, "chest_jade")
    if tier >= 2:
        for k in range(5 + (tier == 4)):
            flame(s, B, (-1.2 + 2.4 * (k % 2), 23.8 - 1.9 * k, 3.0), 3.2 + 0.6 * (tier == 4), (52, 0, -14 + 28 * (k % 2)),
                  "mane_back", f"mane_back_{k}", w=1.6)

    # ------------------------------------------------------------------ arms
    s.wrap(RA, ARM_R, 15.6, 24.1, 0.3, WHITE, "sleeve", mirror_into=LA)
    for k in range(2):
        s.arc_plate(RA, (5.4, 21.2, 0), 3.3 + 0.3 * k, -4 - 30 * k, 3.8, 0.6, 5.6, JADE, f"pauldron{k}",
                    detail="scales", edge=GOLD, mirror_into=LA, name=f"pauldron_{k}")
    if tier >= 2:
        for side, grp in ((1, RA), (-1, LA)):
            for k in range(3):
                flame(s, grp, (side * (6.0 + 1.0 * k), 24.4 - 0.4 * k, -1.4 + 1.4 * k), 2.8, (0, 0, -side * (18 + 14 * k)),
                      "shoulder_fire", f"shoulder_fire_{side:+d}_{k}", w=1.2)
    if tier == 4:
        s.gem(RA, (9.4, 20.6, -0.8), 0.6, EYE, "pauldron_eye", mirror_into=LA)
        s.gem(RA, (9.4, 20.6, 0.8), 0.6, EYE, "pauldron_eye2", mirror_into=LA)
    s.wrap(RA, ARM_R, 12.4, 15.6, 0.5, GOLD, "bracer", detail="engrave", mirror_into=LA)

    # ------------------------------------------------------------------ waist: tail
    s.wrap(W, BODY, 12.0, 13.3, 0.6, GOLD, "belt", detail="engrave")
    add(W, (-4.2, 5.8, -2.75), (4.2, 12.2, -2.35), JADE, "tasset_front", rot=(-5, 0, 0), origin=(0, 12.2, -2.55),
        detail="scales", trim=GOLD, hide=("south",))
    add(W, (3.7, 6.4, -2.5), (4.55, 12.2, 2.5), JADE, "tasset_side", rot=(0, 0, 9), origin=(4.1, 12.2, 0),
        detail="scales", trim=GOLD, mirror_into=W)
    if tier >= 3:
        y, z = 12.0, 2.9
        for k, (ln, rx, w) in enumerate(((3.6, -36, 1.4), (3.4, -58, 1.1), (3.0, -78, 0.8))):
            add(W, (-w / 2, y - ln, z - w / 2), (w / 2, y, z + w / 2), JADE, f"tail{k}", rot=(rx, 0, 0),
                origin=(0, y, z), detail="scales", name=f"tail_{k}")
            y -= ln * math.cos(math.radians(rx)) * 0.9
            z -= ln * math.sin(math.radians(rx)) * 0.9
        flame(s, W, (0, y - 0.4, z), 3.6, (100, 0, 0), "tail_fire", "tail_fire", w=1.8)

    # ------------------------------------------------------------------ legs and feet: hooves
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, WHITE, "trousers", mirror_into=LL, hide=("up",))
    add(RL, (-0.25, 4.4, -2.95), (4.05, 10.0, -2.3), JADE, "greave", detail="scales", trim=GOLD, mirror_into=LL,
        hide=("south",))
    s.wrap(RF, LEG_R, 2.2, 5.0, 0.5, JADE, "boot", detail="scales", mirror_into=LF, hide=("down",))
    for k, x in enumerate((0.85, 2.95)):
        add(RF, (x - 1.0, -0.3, -3.1), (x + 1.0, 2.4, 2.4), GOLD, "hoof", mirror_into=LF, name=f"hoof_{k}")
    if tier >= 3:
        s.cloud(RF, (1.9, 2.8, -0.6), 3.4, CLOUD, "hoof_cloud", mirror_into=LF, parts=3, flat=0.5)
    anim = s.flicker([HOLY, EYE], 0.45 if tier < 4 else 0.65)
    return s.finish(animation=anim[0], frames=anim[1])


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
