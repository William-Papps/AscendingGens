"""Jade theme tools (pickaxe, hoe, rod; tiers I-V): the matching collection for the Jade Talisman armour and the tool
benchmark for docs/MODELLING_STANDARDS.md. Called from build_tools.build() for the "jade" theme.

Same language as the armour: jade plates (painter v2 jade), imperial gold collars and caps (metal), the indigo robe
cloth as the grip, purple spirit gems set in gold sockets, ink talismans. Heads are chunky and readable at hotbar
size: a thick crescent pick, a broad hoe blade, a jointed jade rod.

I   jade head, dark wood handle, gold collar and cap.
II  + indigo grip, gold crest fin on the head, gold pommel.
III + gold-capped points/edge, a talisman slip tied under the head.
IV  + mini crescent horns over the head (the helm's kuwagata), gem sockets on both faces, gold wrap bands.
V   + a gem finial, a second talisman, breathing gems (animated).
"""
import math

from setkit import Material, _c


def M(name, kind, *hexes, accent=None):
    return Material(name, *(_c(h) for h in hexes), accent=_c(accent) if accent else None, kind=kind)


JADE = M("t_jade", "jade", "D8FFE6", "8EE6B4", "3FB58A", "227F6E", "0F4550")
JADE_PALE = M("t_jade_pale", "jade", "EFFFF4", "B4F0CC", "6FD3A6", "3C9C88", "1C5A5C")
GOLD = M("t_gold", "metal", "FFF6C2", "F5D45E", "D9A632", "A4661F", "5E3214")
WOOD = M("t_wood", "wood", "9A7458", "7A5A43", "5E4333", "432F24", "2A1C15")
INDIGO = M("t_indigo", "cloth", "9C8AD6", "6E5BB4", "4A3A8C", "2F2463", "1A1238")
PAPER = M("t_paper", "paper", "FFFFF8", "F7F0DA", "EFE5C8", "D6C7A2", "2E211B", accent="C8372A")
GEM = M("t_gem", "glow", "FFFFFF", "E3C8FF", "A979F0", "7346C8", "3E1F7A")
LINE = M("t_line", "paper", "FFFFFF", "F4F4F4", "E6E6E6", "CCCCCC", "999999")

HY = 5.6      # head centre


def _socket(t, c, r, key, face):
    """Gold socket with a sunk gem on the -z (face=-1) or +z (face=1) side."""
    t.roundel(t.tool, c, r, 0.4, GOLD, key + "_socket")
    t.gem(t.tool, (c[0], c[1], c[2] + face * 0.28), r * 1.0, GEM, key + "_gem", emissive=True)


def _talisman(t, top, length, key, rot=(0, 0, 0)):
    x, y, z = top
    t.add(t.tool, (x - 0.75, y - length, z - 0.1), (x + 0.75, y, z + 0.1), PAPER, key, rot=rot, origin=top,
          detail="seal")


def _handle(t, tier, top):
    t.add(t.tool, (-0.8, -8.4, -0.8), (0.8, top, 0.8), WOOD, "handle")
    t.add(t.tool, (-1.05, -9.2, -1.05), (1.05, -8.2, 1.05), GOLD, "cap")
    if tier >= 2:
        t.add(t.tool, (-0.95, -7.9, -0.95), (0.95, -3.4, 0.95), INDIGO, "grip")
        t.add(t.tool, (-1.0, -3.6, -1.0), (1.0, -3.1, 1.0), GOLD, "grip_band")
    if tier >= 4:
        for k, yy in enumerate((-1.0, 1.6)):
            t.add(t.tool, (-0.95, yy, -0.95), (0.95, yy + 0.45, 0.95), GOLD, "wrap_band", name=f"wrap_band_{k}")
    if tier >= 5:
        t.gem(t.tool, (0, -9.65, 0), 1.0, GEM, "pommel_gem", emissive=True)


def _crown(t, tier, top_y):
    """Ornaments above the head: crest fin (II), crescent horns (IV), gem finial (V)."""
    if tier >= 2:
        t.add(t.tool, (-0.9, top_y - 0.2, -0.45), (0.9, top_y + 1.0, 0.45), GOLD, "crest")
    if tier >= 4:
        for side in (1, -1):
            px, py = side * 0.6, top_y + 0.6
            for k, (ln, ang) in enumerate(((1.4, 55), (1.2, 85), (0.8, 112))):
                a = ang if side > 0 else 180 - ang
                t.add(t.tool, (px - 0.1, py - 0.3, -0.3), (px + ln + 0.1, py + 0.3, 0.3), GOLD, f"horn{k}",
                      rot=(0, 0, a), origin=(px, py, 0), name=f"horn_{side:+d}_{k}")
                px += ln * math.cos(math.radians(a))
                py += ln * math.sin(math.radians(a))
    if tier >= 5:
        t.add(t.tool, (-0.3, top_y + 0.7, -0.3), (0.3, top_y + 1.9, 0.3), GOLD, "finial")
        t.gem(t.tool, (0, top_y + 2.4, 0), 1.1, GEM, "finial_gem", rot=(35, 45, 0), emissive=True)


def pickaxe(t, tier):
    _handle(t, tier, HY - 1.0)
    t.add(t.tool, (-1.15, HY - 2.3, -1.15), (1.15, HY - 1.3, 1.15), GOLD, "collar")
    t.add(t.tool, (-1.6, HY - 1.4, -1.3), (1.6, HY + 1.6, 1.3), JADE, "head_core")
    t.add(t.tool, (-1.7, HY + 1.4, -1.4), (1.7, HY + 1.9, 1.4), GOLD, "head_rim")
    # crescent arms: thick at the root, tapering and curving down to the points
    for side in (1, -1):
        sx, sy = side * 1.4, HY + 0.2
        segs = ((2.5, 2.3, 1.7, 4), (2.2, 1.7, 1.35, 18), (2.0, 1.15, 1.0, 36))
        for k, (ln, h, d, ang) in enumerate(segs):
            x0, x1 = (sx, sx + ln) if side > 0 else (sx - ln, sx)
            mat = GOLD if (k == 2 and tier >= 3) else (JADE_PALE if k == 1 else JADE)
            t.add(t.tool, (x0, sy - h / 2, -d / 2), (x1, sy + h / 2, d / 2), mat, f"arm{k}",
                  rot=(0, 0, -side * ang), origin=(sx, sy, 0), name=f"arm_{side:+d}_{k}")
            sx += side * ln * math.cos(math.radians(ang)) * 0.92
            sy -= ln * math.sin(math.radians(ang)) * 0.92
        if tier >= 3:
            t.add(t.tool, (sx - 0.45, sy - 0.45, -0.4), (sx + 0.45, sy + 0.45, 0.4), GOLD, "point",
                  rot=(0, 0, 45), origin=(sx, sy, 0), name=f"point_{side:+d}")
    if tier >= 4:
        for face in (-1, 1):
            _socket(t, (0, HY + 0.1, face * 1.45), 0.75, "face", face)
    else:
        t.add(t.tool, (-0.5, HY - 0.4, -1.45), (0.5, HY + 0.6, 1.45), GOLD, "rivet")
    _crown(t, tier, HY + 1.9)
    if tier >= 3:
        _talisman(t, (1.0, HY - 2.4, 0.0), 3.2, "talisman", rot=(0, 0, 6))
    if tier >= 5:
        _talisman(t, (-1.0, HY - 2.4, 0.0), 2.6, "talisman_b", rot=(0, 0, -6))


def hoe(t, tier):
    _handle(t, tier, HY - 1.0)
    t.add(t.tool, (-1.15, HY - 2.3, -1.15), (1.15, HY - 1.3, 1.15), GOLD, "collar")
    t.add(t.tool, (-1.4, HY - 1.4, -1.2), (1.4, HY + 1.5, 1.2), JADE, "head_core")
    t.add(t.tool, (-1.5, HY + 1.3, -1.3), (1.5, HY + 1.8, 1.3), GOLD, "head_rim")
    # the arm reaches out to -x, the broad blade hangs from its end and sweeps back slightly
    t.add(t.tool, (-4.4, HY - 0.5, -0.8), (-1.3, HY + 1.0, 0.8), JADE_PALE, "arm", rot=(0, 0, 3),
          origin=(-1.3, HY, 0))
    bx = -4.2
    t.add(t.tool, (bx - 1.9, HY - 4.0, -0.55), (bx + 1.0, HY + 1.0, 0.55), JADE, "blade", rot=(0, 0, -8),
          origin=(bx, HY + 0.5, 0))
    t.add(t.tool, (bx - 2.0, HY - 4.6, -0.6), (bx + 1.05, HY - 3.8, 0.6), GOLD if tier >= 3 else JADE_PALE,
          "edge", rot=(0, 0, -8), origin=(bx, HY + 0.5, 0))
    if tier >= 4:
        for face in (-1, 1):
            _socket(t, (0, HY + 0.05, face * 1.35), 0.7, "face", face)
    else:
        t.add(t.tool, (-0.5, HY - 0.4, -1.35), (0.5, HY + 0.6, 1.35), GOLD, "rivet")
    # a short gold spur to +x balances the head
    t.add(t.tool, (1.3, HY - 0.3, -0.5), (2.5, HY + 0.7, 0.5), GOLD, "spur", rot=(0, 0, -14), origin=(1.3, HY, 0))
    _crown(t, tier, HY + 1.8)
    if tier >= 3:
        _talisman(t, (1.0, HY - 2.4, 0.0), 3.0, "talisman", rot=(0, 0, 6))


def rod(t, tier):
    _handle(t, tier, -2.4)
    # jointed jade shaft: sections with gold nodes, tapering to the tip
    secs = ((-2.6, 3.6, 0.62), (3.6, 8.8, 0.52), (8.8, 13.6, 0.42))
    for k, (y0, y1, w) in enumerate(secs):
        t.add(t.tool, (-w, y0, -w), (w, y1, w), JADE if k != 1 else JADE_PALE, f"shaft{k}")
        t.add(t.tool, (-w - 0.15, y1 - 0.25, -w - 0.15), (w + 0.15, y1 + 0.25, w + 0.15), GOLD, f"node{k}")
    t.roundel(t.tool, (1.25, -5.0, 0), 1.1 + 0.1 * (tier >= 3), 1.0, GOLD, "reel", facing="x")
    t.gem(t.tool, (1.85, -5.0, 0), 0.8, GEM, "reel_gem", rot=(45, 0, 0), emissive=tier >= 4)
    t.add(t.tool, (0.6, -5.3, -0.2), (0.9, -4.7, 0.2), GOLD, "reel_arm")
    for k, y in enumerate((1.4, 6.4, 11.2)[: 1 + min(2, tier - 1)]):
        t.add(t.tool, (0.4, y, -0.25), (1.05, y + 0.5, 0.25), GOLD, "guide", name=f"guide_{k}")
    t.add(t.tool, (-0.3, 13.5, -0.3), (0.3, 14.3, 0.3), GOLD, "tip")
    if tier >= 3:   # a talisman charm on the tip
        _talisman(t, (-0.6, 13.8, 0.0), 2.4, "talisman", rot=(0, 0, -8))
    if tier >= 5:
        t.gem(t.tool, (0, 14.9, 0), 0.9, GEM, "tip_gem", rot=(35, 45, 0), emissive=True)
    # the hanging line and hook (left out of the cast model)
    t.add(t.tool, (1.0, 3.4, -0.06), (1.12, 13.8, 0.06), LINE, "line")
    t.add(t.tool, (0.7, 2.6, -0.1), (1.4, 3.5, 0.1), GOLD, "line_hook")


def build(t, kind, tier):
    {"pickaxe": pickaxe, "hoe": hoe, "rod": rod}[kind](t, tier)
    if tier >= 4:
        return t.pulse([GEM], 0.45 if tier == 5 else 0.3)
    return None
