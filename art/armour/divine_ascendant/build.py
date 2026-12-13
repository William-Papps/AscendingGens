"""Divine Ascendant I-IV (Primordial): the summit. Builds all four tiers as editable Blockbench models.

    py art/armour/divine_ascendant/build.py

I: crowned closed helm with spires and an eclipse halo, arc-plate pauldrons, sculpted cuirass with a crystal compass star,
   wing feathers, lotus tassets; the halo glint turns and the crystals pulse.
II: + a second, outer halo ring with crystal nodes, outer crown spires, a crystal mantle on the shoulders.
III: + great crystal wings rising from the back, a primordial core over the compass star, a lower lotus.
IV: + a third ring tilted around the head, crystal shards orbiting the crown, fuller wings; every ring glints.
Primordial: the most elaborate effects. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c      # noqa: E402

# ---------------------------------------------------------------------- materials
ELECTRUM = Material("electrum", _c("F8EFCB"), _c("ECDBA5"), _c("D6BA77"), _c("A98B4D"), _c("6B5530"))
OPAL = Material("opal", _c("FFFFFF"), _c("F2F3FA"), _c("DFE3F3"), _c("BAC2E2"), _c("8B94C0"), accent=_c("EBCBEF"))
INDIGO = Material("indigo", _c("5B50A2"), _c("41387B"), _c("312A60"), _c("231D47"), _c("151131"), accent=_c("7064C8"))
CRYSTAL = Material("crystal", _c("FFFFFF"), _c("E0E9FF"), _c("AEC1FF"), _c("8296F0"), _c("5669CA"))
ECLIPSE = Material("eclipse", _c("9DAAFF"), _c("2C2749"), _c("1B1731"), _c("130F23"), _c("0B0915"))

ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}
CURRENT = [None]


def add(*args, **kw):
    return CURRENT[0].add(*args, **kw)


def rotate_xy(p, about, deg):
    a = math.radians(deg)
    dx, dy = p[0] - about[0], p[1] - about[1]
    return (about[0] + dx * math.cos(a) - dy * math.sin(a), about[1] + dx * math.sin(a) + dy * math.cos(a))



def arc_plate(group, center, radius, angle, length, thick, depth, mat, key, trim=ELECTRUM, mirror_into=None,
              edge=True, name=None):
    """A thin plate on an arc around center (x-y plane). angle 0 = on top (normal up), -90 = outer side (+x)."""
    a = math.radians(angle + 90)
    px, py = center[0] + radius * math.cos(a), center[1] + radius * math.sin(a)
    z0, z1 = center[2] - depth / 2, center[2] + depth / 2
    add(group, (px - length / 2, py - thick / 2, z0), (px + length / 2, py + thick / 2, z1), mat, key,
        rot=(0, 0, angle), origin=(px, py, center[2]), trim=trim, detail="sheen", mirror_into=mirror_into, name=name)
    if edge:
        # raised electrum edge along the plate's outer rim
        ex, ey = px + (thick / 2 + 0.2) * math.cos(a), py + (thick / 2 + 0.2) * math.sin(a)
        ex2, ey2 = ex + (length / 2 - 0.3) * math.cos(a - math.pi / 2), ey + (length / 2 - 0.3) * math.sin(a - math.pi / 2)
        add(group, (ex2 - 0.35, ey2 - 0.3, z0 - 0.15), (ex2 + 0.35, ey2 + 0.3, z1 + 0.15), ELECTRUM, key + "_edge",
            rot=(0, 0, angle), origin=(ex2, ey2, center[2]), mirror_into=mirror_into,
            name=(name or key) + "_edge")


def feather(group, base, length, width, rot, mat, key, mirror_into=None, name=None, tip=True):
    """A thin swept feather plate rising from base (rotation pivot at its root), with an electrum spine."""
    x, y, z = base
    add(group, (x - width / 2, y, z - 0.25), (x + width / 2, y + length, z + 0.25), mat, key, rot=rot,
        origin=base, trim=ELECTRUM, mirror_into=mirror_into, name=name)
    add(group, (x - 0.2, y + 0.4, z - 0.4), (x + 0.2, y + length - 0.3, z + 0.4), ELECTRUM, key + "_spine", rot=rot,
        origin=base, mirror_into=mirror_into, name=(name or key) + "_spine")


def build(tier):
    s = SetBuilder(f"divine_ascendant_{tier}", HERE, display=f"Divine Ascendant {ROMAN[tier]}")
    CURRENT[0] = s
    head, body, r_arm, l_arm, waist = s.head, s.body, s.r_arm, s.l_arm, s.waist
    r_leg, l_leg, r_foot, l_foot = s.r_leg, s.l_leg, s.r_foot, s.l_foot
    # ====================================================================== HELMET: diadem of spires, feather crests, halo
    add(head, (-4.55, 29.4, -4.85), (4.55, 30.6, -4.35), ELECTRUM, "band_fb", detail="groove", name="band_front", hide=("south",))
    add(head, (-4.55, 29.4, 4.35), (4.55, 30.6, 4.85), ELECTRUM, "band_fb", name="band_back", hide=("north",))
    add(head, (4.35, 29.4, -4.55), (4.85, 30.6, 4.55), ELECTRUM, "band_side", mirror_into=head, name="band_side")
    # skull cap and a flared, stepped nape guard: the crown sits on a closed helm, so no hair shows from behind
    add(head, (-4.4, 30.5, -4.4), (4.4, 32.55, 4.4), INDIGO, "skull_cap", trim=ELECTRUM, hide=("down",))
    add(head, (-0.5, 32.4, -4.3), (0.5, 33.2, 4.6), ELECTRUM, "cap_ridge", detail="groove")
    add(head, (-4.45, 24.6, 3.95), (4.45, 29.5, 4.6), OPAL, "nape", trim=ELECTRUM, detail="groove", hide=("north",))
    add(head, (-4.6, 23.6, 4.0), (4.6, 25.4, 5.0), OPAL, "nape_flare", rot=(-28, 0, 0), origin=(0, 25.4, 4.3),
        trim=ELECTRUM)
    add(head, (3.95, 24.6, -1.5), (4.6, 29.5, 4.45), OPAL, "temple_guard", trim=ELECTRUM, mirror_into=head, hide=("west",))
    add(head, (-3.4, 27.4, -5.05), (3.4, 29.6, -4.45), OPAL, "brow", rot=(10, 0, 0), origin=(0, 29.6, -4.75),
        trim=ELECTRUM, detail="sheen")
    add(head, (-0.9, 27.9, -5.75), (0.9, 29.7, -5.0), CRYSTAL, "brow_gem", rot=(10, 0, 45), origin=(0, 28.8, -5.4),
        detail="facet", emissive=True)
    # centre spire: tall stepped opal shaft, electrum collar, large crystal tip
    add(head, (-1.1, 30.4, -5.2), (1.1, 34.4, -4.3), OPAL, "spire_c1", trim=ELECTRUM, detail="sheen")
    add(head, (-1.35, 34.2, -5.3), (1.35, 34.9, -4.2), ELECTRUM, "spire_collar")
    add(head, (-0.7, 34.9, -5.05), (0.7, 37.0, -4.45), OPAL, "spire_c2", trim=ELECTRUM)
    add(head, (-1.0, 36.6, -5.15), (1.0, 38.6, -4.35), CRYSTAL, "spire_tip", rot=(0, 0, 45), origin=(0, 37.6, -4.75),
        detail="facet", emissive=True)
    # inner spires lean out, with their own crystal points
    add(head, (1.9, 30.4, -5.0), (3.3, 34.0, -4.4), OPAL, "spire_i1", rot=(0, 0, -14), origin=(2.6, 30.4, -4.7),
        trim=ELECTRUM, mirror_into=head)
    tip = rotate_xy((2.6, 34.4), (2.6, 30.4), -14)
    add(head, (tip[0] - 0.6, tip[1] - 0.6, -4.95), (tip[0] + 0.6, tip[1] + 0.6, -4.45), CRYSTAL, "spire_i_tip",
        rot=(0, 0, 31), origin=(tip[0], tip[1], -4.7), detail="facet", emissive=True, mirror_into=head)
    # feather crests at the temples sweep back like folded wings
    for k, (ln, ry, rz) in enumerate([(5.6, 28, -18), (4.8, 38, -30), (4.0, 48, -42)]):
        feather(head, (4.7, 29.0, -1.0 + k * 0.9), ln, 1.3, (-20, ry, rz), OPAL, f"crest{k}", mirror_into=head,
                name=f"crest_{k}")
    add(head, (4.4, 25.8, -3.6), (5.0, 29.4, 0.6), OPAL, "cheek", rot=(0, 8, -5), origin=(4.7, 29.4, -1.5),
        trim=ELECTRUM, mirror_into=head)
    # eclipse halo: 12 electrum segments (ends hidden: they overlap their neighbours), 4 crystal nodes
    HC, HR = (0.0, 30.6, 5.8), 6.4
    seg = 2 * math.pi * HR / 12 + 0.35
    for k in range(12):
        a = 360.0 * k / 12
        px, py = HC[0] + HR * math.cos(math.radians(a)), HC[1] + HR * math.sin(math.radians(a))
        add(head, (px - seg / 2, py - 0.4, HC[2] - 0.3), (px + seg / 2, py + 0.4, HC[2] + 0.3),
            ELECTRUM, f"halo_seg{k}", rot=(0, 0, a + 90), origin=(px, py, HC[2]), name=f"halo_{k}", hide=("east", "west"),
            emissive=True)
        if k % 3 == 0:
            add(head, (px - 0.7, py - 0.7, HC[2] - 0.5), (px + 0.7, py + 0.7, HC[2] + 0.5), CRYSTAL, "halo_node",
                rot=(0, 0, 45), origin=(px, py, HC[2]), detail="facet", emissive=True, name=f"halo_node_{k}")
    # a small eclipse star with a crystal heart, joined to the ring by four fine spokes (the head stays visible)
    for k, r in enumerate((0, 45)):
        add(head, (-1.9, 28.7, 6.0), (1.9, 32.5, 6.3), ECLIPSE, "eclipse", rot=(0, 0, r), origin=(0, 30.6, 6.15),
            name=f"eclipse_{k}")
    add(head, (-0.75, 29.85, 5.85), (0.75, 31.35, 6.45), CRYSTAL, "eclipse_heart", rot=(0, 0, 45), origin=(0, 30.6, 6.15),
        detail="facet", emissive=True, name="eclipse_heart")
    for k in range(4):
        a = 90.0 * k + 45
        mx, my = HC[0] + 4.1 * math.cos(math.radians(a)), HC[1] + 4.1 * math.sin(math.radians(a))
        add(head, (mx - 2.0, my - 0.15, 6.05), (mx + 2.0, my + 0.15, 6.25), ELECTRUM, "halo_spoke",
            rot=(0, 0, a), origin=(mx, my, 6.15), name=f"halo_spoke_{k}", hide=("east", "west"))

    # ====================================================================== CHEST: sculpted cuirass, compass star, wings
    add(body, (-4.3, 12.6, -2.45), (4.3, 24.0, 2.45), INDIGO, "under_core", detail="stitch", hide=("up", "down"))
    add(body, (0.0, 17.8, -3.35), (4.5, 24.2, -2.45), OPAL, "pectoral", rot=(-4, -12, 0), origin=(0, 21.0, -2.45),
        trim=ELECTRUM, detail="sheen", mirror_into=body, hide=("south",))
    add(body, (-0.65, 13.2, -3.75), (0.65, 24.3, -2.7), ELECTRUM, "keel", detail="groove")
    add(body, (-4.55, 23.5, -3.4), (4.55, 24.4, -2.4), ELECTRUM, "breast_ridge")
    for i, (y0, y1, z) in enumerate([(16.3, 17.9, -3.15), (14.7, 16.3, -3.05), (13.1, 14.7, -2.95)]):
        add(body, (0.0, y0, z), (4.1 - 0.2 * i, y1, -2.45), OPAL, f"lame{i}", rot=(0, -8, 0), origin=(0, y0, -2.45),
            mirror_into=body, name=f"lame_{i}")
        add(body, (0.0, y0, z - 0.15), (4.1 - 0.2 * i, y0 + 0.35, -2.4), ELECTRUM, f"lame_edge{i}", rot=(0, -8, 0),
            origin=(0, y0, -2.45), mirror_into=body, name=f"lame_edge_{i}")
    add(body, (4.25, 13.0, -2.6), (4.65, 23.6, 2.6), ELECTRUM, "side_strap", mirror_into=body, hide=("west",))
    add(body, (-4.4, 13.2, 2.45), (4.4, 24.2, 3.15), OPAL, "backplate", trim=ELECTRUM, detail="groove", hide=("north",))
    # compass star medallion: a ringed setting, long cardinal points, shorter diagonals, a large crystal core
    SC = (0.0, 20.4, -3.95)
    for k in range(8):
        a = 45.0 * k + 22.5
        px, py = SC[0] + 1.75 * math.cos(math.radians(a)), SC[1] + 1.75 * math.sin(math.radians(a))
        add(body, (px - 0.75, py - 0.3, SC[2] - 0.3), (px + 0.75, py + 0.3, SC[2] + 0.35), ELECTRUM, "star_ring",
            rot=(0, 0, a + 90), origin=(px, py, SC[2]), name=f"star_ring_{k}", hide=("east", "west"))
    add(body, (-0.6, 16.6, -4.15), (0.6, 24.2, -3.55), ELECTRUM, "star_v", name="star_vertical")
    add(body, (-3.4, 19.8, -4.15), (3.4, 21.0, -3.55), ELECTRUM, "star_h", name="star_horizontal")
    for k, r in enumerate((45, -45)):
        add(body, (-0.45, 17.9, -4.1), (0.45, 22.9, -3.6), ELECTRUM, "star_d", rot=(0, 0, r), origin=(0, 20.4, -3.85),
            name=f"star_diag_{k}")
    add(body, (-1.1, 19.3, -4.7), (1.1, 21.5, -3.8), CRYSTAL, "star_core", rot=(0, 0, 45), origin=(0, 20.4, -4.25),
        detail="facet", emissive=True)
    # gorget and back collar
    add(body, (0.3, 23.7, -3.4), (4.2, 25.3, -2.6), ELECTRUM, "gorget", rot=(-22, 0, 12), origin=(2.2, 24.1, -3.0),
        mirror_into=body)
    add(body, (-4.2, 23.8, 2.4), (4.2, 26.6, 3.2), OPAL, "collar_back", rot=(20, 0, 0), origin=(0, 24.0, 2.8),
        trim=ELECTRUM)
    # eclipse emblem on the back
    EC = (0.0, 18.8, 3.4)
    for k in range(8):
        a = 45.0 * k
        px, py = EC[0] + 2.3 * math.cos(math.radians(a)), EC[1] + 2.3 * math.sin(math.radians(a))
        add(body, (px - 0.95, py - 0.28, EC[2] - 0.2), (px + 0.95, py + 0.28, EC[2] + 0.3), ELECTRUM, "emblem_seg",
            rot=(0, 0, a + 90), origin=(px, py, EC[2]), name=f"emblem_{k}", hide=("east", "west"))
    for k, r in enumerate((0, 45)):
        add(body, (-1.55, 17.25, 3.15), (1.55, 20.35, 3.5), ECLIPSE, "emblem_disc", rot=(0, 0, r), origin=(0, 18.8, 3.32),
            name=f"emblem_disc_{k}")
    # folded wings: three feathers per side fan up and out from the shoulder blades
    for k, (ln, rz, ry) in enumerate([(9.0, -28, -18), (7.6, -42, -24), (6.2, -56, -30)]):
        feather(body, (1.4, 20.6 - k * 0.9, 3.4 + k * 0.25), ln, 1.7, (-12, ry, rz), OPAL, f"wing{k}",
                mirror_into=body, name=f"wing_{k}")

    # ====================================================================== ARMS: domed pauldrons, crests, bracers
    add(r_arm, (3.85, 12.4, -2.2), (8.15, 22.2, 2.2), INDIGO, "sleeve", detail="stitch", mirror_into=l_arm, hide=("up", "down"))
    PC = (5.2, 20.8, 0.0)
    for i, (ang, ln, dp) in enumerate([(14, 3.0, 6.6), (-10, 3.1, 7.0), (-34, 3.1, 6.8), (-58, 3.0, 6.3), (-82, 2.9, 5.6)]):
        arc_plate(r_arm, PC, 3.9, ang, ln, 0.8, dp, OPAL, f"pauldron{i}", mirror_into=l_arm, name=f"pauldron_{i}")
    for zs, rx in ((-1, -16), (1, 16)):
        z0, z1 = (-3.95, -3.35) if zs < 0 else (3.35, 3.95)
        add(r_arm, (4.6, 19.4, z0), (8.8, 23.6, z1), OPAL, "pauldron_flange", rot=(rx, 0, -14),
            origin=(6.7, 23.6, (z0 + z1) / 2), trim=ELECTRUM, mirror_into=l_arm,
            name="pauldron_flange_" + ("front" if zs < 0 else "back"))
    add(r_arm, (3.6, 16.6, -2.6), (8.4, 19.0, 2.6), OPAL, "rerebrace", trim=ELECTRUM, detail="sheen", mirror_into=l_arm, hide=("up", "down"))
    gem = (PC[0] + 4.45 * math.cos(math.radians(-22 + 90)), PC[1] + 4.45 * math.sin(math.radians(-22 + 90)))
    add(r_arm, (gem[0] - 0.7, gem[1] - 0.7, -3.95), (gem[0] + 0.7, gem[1] + 0.7, -3.25), CRYSTAL, "pauldron_gem",
        rot=(0, 0, 18), origin=(gem[0], gem[1], -3.6), detail="facet", emissive=True, mirror_into=l_arm)
    for k, (ln, rz) in enumerate([(5.4, -12), (4.4, -30), (3.4, -48)]):
        feather(r_arm, (6.3 + k * 0.6, 24.4 - k * 0.5, 0.6 + k * 0.5), ln, 1.1, (18, 0, rz), ELECTRUM, f"arm_crest{k}",
                mirror_into=l_arm, name=f"arm_crest_{k}")
    add(r_arm, (3.65, 18.9, -2.45), (8.35, 19.7, 2.45), ELECTRUM, "bicep_band", mirror_into=l_arm, hide=("up", "down"))
    add(r_arm, (3.7, 14.6, -2.65), (8.6, 16.4, 2.65), OPAL, "elbow", trim=ELECTRUM, mirror_into=l_arm, hide=("up", "down"))
    add(r_arm, (8.35, 13.6, -1.7), (8.95, 17.6, 1.7), ELECTRUM, "elbow_fan", rot=(0, 0, -10), origin=(8.4, 15.6, 0),
        mirror_into=l_arm)
    add(r_arm, (3.8, 12.3, -2.55), (8.45, 14.6, 2.55), OPAL, "vambrace", trim=ELECTRUM, detail="sheen", mirror_into=l_arm, hide=("up", "down"))
    add(r_arm, (3.6, 12.0, -2.75), (8.65, 12.8, 2.75), ELECTRUM, "cuff", mirror_into=l_arm)
    add(r_arm, (8.45, 12.8, -0.65), (8.95, 14.1, 0.65), CRYSTAL, "wrist_gem", rot=(45, 0, 0), origin=(8.7, 13.45, 0),
        detail="facet", emissive=True, mirror_into=l_arm)

    # ====================================================================== WAIST: crystal belt and lotus tassets
    add(waist, (-4.7, 11.4, -2.85), (4.7, 13.0, 2.85), ELECTRUM, "belt", detail="groove", hide=("up", "down"))
    add(waist, (-1.7, 10.9, -3.2), (1.7, 13.5, -2.85), ELECTRUM, "buckle_set")
    add(waist, (-1.0, 11.2, -3.55), (1.0, 13.2, -3.0), CRYSTAL, "buckle_gem", rot=(0, 0, 45), origin=(0, 12.2, -3.27),
        detail="facet", emissive=True)
    for k, (x0, x1, ry, ln) in enumerate([(-1.6, 1.6, 0, 6.2), (1.3, 4.3, -16, 5.4)]):
        add(waist, (x0, 11.4 - ln, -3.3), (x1, 11.4, -2.85), OPAL, f"petal{k}", rot=(12, ry, 0),
            origin=((x0 + x1) / 2, 11.4, -3.05), trim=ELECTRUM, detail="sheen",
            mirror_into=waist if k else None, name=f"petal_{k}")
    add(waist, (4.6, 6.2, -2.3), (5.15, 11.6, 2.3), OPAL, "tasset_side", rot=(0, 0, 12), origin=(4.9, 11.6, 0),
        trim=ELECTRUM, mirror_into=waist)
    add(waist, (0.2, 5.4, 2.85), (4.2, 11.4, 3.35), OPAL, "tasset_back", rot=(-12, 6, 0), origin=(2.2, 11.4, 3.1),
        trim=ELECTRUM, mirror_into=waist)

    # ====================================================================== LEGS: cuisses and gem knee cops
    add(r_leg, (-0.35, 4.6, -2.3), (4.15, 11.6, 2.3), INDIGO, "leg_wrap", detail="stitch", mirror_into=l_leg, hide=("up",))
    add(r_leg, (-0.25, 6.8, -2.85), (4.25, 11.2, -2.3), OPAL, "cuisse", rot=(4, 0, 0), origin=(2.0, 11.2, -2.5),
        trim=ELECTRUM, detail="sheen", mirror_into=l_leg)
    add(r_leg, (4.1, 6.8, -2.2), (4.6, 11.0, 1.8), ELECTRUM, "cuisse_side", mirror_into=l_leg)
    add(r_leg, (0.2, 4.7, -3.35), (3.6, 7.0, -2.35), OPAL, "poleyn", rot=(12, 0, 0), origin=(1.9, 7.0, -2.85),
        trim=ELECTRUM, mirror_into=l_leg)
    add(r_leg, (1.35, 5.25, -3.85), (2.45, 6.35, -3.2), CRYSTAL, "knee_gem", rot=(12, 0, 45), origin=(1.9, 5.8, -3.5),
        detail="facet", emissive=True, mirror_into=l_leg)
    add(r_leg, (4.15, 4.2, -2.1), (4.7, 7.8, 0.9), ELECTRUM, "knee_fan", rot=(0, 0, 10), origin=(4.4, 6.0, 0),
        mirror_into=l_leg)

    # ====================================================================== BOOTS: pointed sabatons and ankle wings
    add(r_foot, (-0.4, 0.8, -2.5), (4.2, 4.8, 2.5), OPAL, "boot", trim=ELECTRUM, mirror_into=l_foot)
    add(r_foot, (-0.6, 4.4, -2.75), (4.4, 5.2, 2.75), ELECTRUM, "boot_cuff", mirror_into=l_foot)
    add(r_foot, (-0.45, -0.3, -3.3), (4.25, 0.8, 2.6), ELECTRUM, "sole", mirror_into=l_foot)
    add(r_foot, (-0.25, 0.4, -3.75), (4.05, 2.1, -2.4), OPAL, "sabaton", rot=(-8, 0, 0), origin=(1.9, 0.4, -2.4),
        trim=ELECTRUM, mirror_into=l_foot)
    add(r_foot, (0.9, 0.4, -4.5), (2.9, 1.7, -3.45), ELECTRUM, "toe_cap", rot=(0, 45, 0), origin=(1.9, 1.05, -3.95),
        mirror_into=l_foot)
    for k, (ln, rx) in enumerate([(4.4, -28), (3.4, -46)]):
        feather(r_foot, (4.45, 1.8 + k * 0.4, 1.2 + k * 0.6), ln, 1.0, (rx, 0, -8), ELECTRUM, f"ankle_wing{k}",
                mirror_into=l_foot, name=f"ankle_wing_{k}")
    add(r_foot, (4.25, 2.4, -1.5), (4.9, 3.5, -0.4), CRYSTAL, "ankle_gem", detail="facet", emissive=True,
        mirror_into=l_foot)

    # ================================================================== tier II-IV: the summit escalates
    if tier >= 2:
        # an outer halo ring with crystal nodes, larger than the eclipse halo
        HR2 = 7.8
        seg2 = 2 * math.pi * HR2 / 16 + 0.35
        for k in range(16):
            a = 360.0 * k / 16 + 11.25
            px, py = HC[0] + HR2 * math.cos(math.radians(a)), HC[1] + HR2 * math.sin(math.radians(a))
            add(head, (px - seg2 / 2, py - 0.3, HC[2] + 0.4), (px + seg2 / 2, py + 0.3, HC[2] + 0.9), ELECTRUM,
                f"halo2_seg{k % 4}", rot=(0, 0, a + 90), origin=(px, py, HC[2] + 0.65), name=f"halo2_{k}",
                hide=("east", "west"), emissive=True)
            if k % 4 == 2:
                add(head, (px - 0.6, py - 0.6, HC[2] + 0.2), (px + 0.6, py + 0.6, HC[2] + 1.1), CRYSTAL, "halo2_node",
                    rot=(0, 0, 45), origin=(px, py, HC[2] + 0.65), detail="facet", emissive=True, name=f"halo2_node_{k}")
        for k, (x, ln) in enumerate(((-3.0, 3.2), (3.0, 3.2))):
            add(head, (x - 0.5, 30.4, -4.9), (x + 0.5, 30.4 + ln, -4.3), OPAL, "spire_outer", trim=ELECTRUM,
                name=f"spire_outer_{k}")
            add(head, (x - 0.45, 30.4 + ln, -4.85), (x + 0.45, 30.4 + ln + 1.2, -4.35), CRYSTAL, "spire_outer_tip",
                rot=(0, 0, 45), origin=(x, 30.4 + ln + 0.6, -4.6), detail="facet", emissive=True,
                name=f"spire_outer_tip_{k}")
        for k, (dz, ln, rz) in enumerate(((-1.4, 3.2, -30), (1.2, 2.6, -46))):
            add(r_arm, (8.6, 22.2, dz - 0.45), (9.5, 22.2 + ln, dz + 0.45), CRYSTAL, f"mantle_crystal{k}",
                rot=(0, 45, rz), origin=(9.0, 22.2, dz), detail="facet", emissive=True, mirror_into=l_arm,
                name=f"mantle_crystal_{k}")
    if tier >= 3:
        # great crystal wings rising from the back
        for side in (1, -1):
            for k in range(4 + (tier == 4)):
                ln = 11.5 - 1.2 * k
                rz = side * (126 + 11 * k)
                x0 = side * 2.0
                add(body, (x0 - 1.0, 21.8 - ln, 3.9 + 0.12 * k), (x0 + 1.0, 21.8, 4.2 + 0.12 * k),
                    CRYSTAL if k % 2 == 0 else OPAL, f"wing_crystal{k % 2}", rot=(12, 0, rz),
                    origin=(x0, 21.8, 4.05 + 0.12 * k), detail="facet" if k % 2 == 0 else "sheen",
                    emissive=k % 2 == 0, trim=ELECTRUM if k % 2 else None, name=f"wing_crystal_{side:+d}_{k}")
        add(body, (-1.6, 18.8, -4.6), (1.6, 22.0, -4.1), CRYSTAL, "primordial_core", rot=(0, 0, 45),
            origin=(0, 20.4, -4.35), detail="facet", emissive=True)
        add(waist, (-2.4, 4.6, -3.4), (2.4, 7.0, -3.0), OPAL, "lotus_low", rot=(-14, 0, 0), origin=(0, 7.0, -3.2),
            trim=ELECTRUM, detail="sheen")
    if tier == 4:
        # a third ring tilted around the head and crystal shards orbiting the crown
        for k in range(12):
            a = 360.0 * k / 12
            pz, py = 6.6 * math.cos(math.radians(a)), 31.0 + 6.6 * math.sin(math.radians(a))
            add(head, (-0.25, py - 0.3, pz - 1.6), (0.25, py + 0.3, pz + 1.6), ELECTRUM, f"halo3_seg{k % 3}",
                rot=(-(a + 90), 0, 0), origin=(0, py, pz), emissive=True, name=f"halo3_{k}", hide=("north", "south"))
        for k in range(6):
            a = 360.0 * k / 6 + 30
            px, pz = 6.2 * math.sin(math.radians(a)), 6.2 * math.cos(math.radians(a))
            add(head, (px - 0.4, 35.2 + (k % 2), pz - 0.4), (px + 0.4, 37.4 + (k % 2), pz + 0.4), CRYSTAL, "orbit_shard",
                rot=(0, 45, 18), origin=(px, 36.2, pz), detail="facet", emissive=True, name=f"orbit_shard_{k}")


    # ---------------------------------------------------------------- animation (helmet texture)
    # the halo glint travels around the ring (it reads as turning); every crystal breathes; higher tiers add the
    # outer rings' glints and brighter crystals
    def animate(f, frame):
        for k in range(12):
            d = (f - k) % 12
            amount = {0: 1.0, 1: 0.7, 2: 0.4}.get(d, 0.0)
            for rect in s.keys[f"halo_seg{k}"][0].values():
                if amount:
                    s.tint(frame, rect, (255, 255, 255), amount)
                else:
                    s.tint(frame, rect, (169, 139, 77), 0.35)
        if tier >= 2:
            key = f"halo2_seg{(3 - f % 4)}"
            for rect in s.keys[key][0].values():
                s.tint(frame, rect, (255, 255, 255), 0.8)
        if tier == 4:
            key = f"halo3_seg{f % 3}"
            for rect in s.keys[key][0].values():
                s.tint(frame, rect, (230, 236, 255), 0.8)
        pulse = 0.5 - 0.5 * math.cos(2 * math.pi * f / 12)
        for key, (rects, mat) in s.keys.items():
            if mat is CRYSTAL:
                for rect in rects.values():
                    s.tint(frame, rect, (255, 255, 255), (0.45 + 0.1 * (tier - 1)) * pulse)

    return s.finish(animation=animate, frames=12)


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
