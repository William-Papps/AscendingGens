"""The Hall of Ascension: the sect's main hall (benchmark landmark).

DESIGN (blocks; the hall's own frame: x = long axis, front = -z, y=0 = first course of the podium, F = hall floor)

  Type        three-storey hall, two ring eaves under a hip-and-gable roof (三重檐歇山), front portico (抱厦)
  Podium      three marble tiers, 3 high each (F = 9); a full-width front terrace 8 deep (月台)
  Storey 1    eave columns x = ±4, ±10, ±16, ±21, ±25 (bays 8, 6, 6, 5, 4) at z = ±13; hall wall x ±21, z ±9
              columns 8 (F..F+7), bracket band 3 (F+8..F+10), eave plate F+11
  Eave 1      eave line 61x37, ring 9 deep, rises 6 to the wall at F+17
  Storey 2    wall x ±21, z ±9: lattice band F+18..F+21, brackets F+22..F+24, plate F+25
  Eave 2      eave line 53x29, ring 8 deep, rises 5 to the wall at F+30
  Storey 3    wall x ±18, z ±6: lattice band F+31..F+33, brackets F+34..F+35, plate F+36
  Roof        hip-and-gable, eave line 47x23, gables 6 in from the ends, ridge F+44, ornaments to F+48
  Portico     centre three bays, 8 forward of the eave columns, its own hip-and-gable roof turned to face the
              approach, ridge meeting the top of eave 1
  Section     PROFILE is the roof cross-section in half blocks per block inward from the eave
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from wf.arch import flight, mix, rail_rect, sides, tier_rect  # noqa: E402
from wf.roof import Roof, RoofStyle  # noqa: E402

PROFILE = [0, 0, 1, 2, 3, 4, 5, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24]
F = 9

# ---- palette (one role each)
MARBLE = [("calcite", 60), ("diorite", 22), ("polished_diorite", 18)]
CAP = "smooth_quartz"
PLINTH = "polished_andesite"
STEP = "smooth_quartz_stairs"
WAY = "dark_prismarine_stairs"
POST, RAIL, POSTCAP = "quartz_pillar", "pale_oak_fence", "smooth_quartz_slab"
COLUMN = "stripped_mangrove_log"
COLBASE = "chiseled_quartz_block"
BEAM = "mangrove_planks"
BEAM_STAIR = "mangrove_stairs"
PAINT = "warped_planks"            # the painted (jade) members of the bracket zone
PAINT_STAIR = "warped_stairs"
GOLD = "bamboo_mosaic"
PAPER = "mushroom_stem"
LATTICE = "bamboo_trapdoor"
FLOOR = [("polished_andesite", 55), ("smooth_stone", 45)]
STYLE = RoofStyle(tile="dark_prismarine", rib="waxed_oxidized_cut_copper", soffit="mangrove_planks",
                  ridge="polished_blackstone_bricks", gable="calcite", gable_trim="mangrove_planks",
                  accent="gold_block")
STYLE_LIGHT = RoofStyle(tile="dark_prismarine", rib="waxed_oxidized_cut_copper", soffit="mangrove_planks", soffit_depth=1,
                        ridge="polished_blackstone_bricks", gable="calcite", gable_trim="mangrove_planks",
                        accent="gold_block")


def _col_xs(half: int, lines: list[int]) -> set[int]:
    return {s * x for x in lines if x <= half for s in (-1, 1)}


def _clusters(cols: set[int]) -> set[int]:
    """Bracket sets: on every column and evenly between them."""
    out = set(cols)
    o = sorted(cols)
    for p, q in zip(o, o[1:]):
        g = q - p
        if g >= 8:
            out |= {p + g // 3, q - g // 3}
        elif g >= 5:
            out.add((p + q) // 2)
    return out


def podium(f) -> None:
    for k, (a, bf, bb) in enumerate(((37, 33, 25), (33, 29, 21), (29, 25, 17))):
        y0 = k * 3
        tier_rect(f, -a, -bf, a, bb, y0, 3, MARBLE, CAP, PLINTH if k == 0 else None)
        gaps = [("n", -8, 8), ("w", -12, -4), ("e", -12, -4)]
        rail_rect(f, -a, -bf, a, bb, y0 + 3, POST, RAIL, POSTCAP, 4, gaps)
        # front flight (15 wide, jade way in the middle) and the two side flights onto the terrace
        flight(f, -7, 7, -bf, y0 + 3, 3, STEP, "calcite")
        flight(f, -1, 1, -bf, y0 + 3, 3, WAY, "calcite")
        for sx, turns in ((-1, 3), (1, 1)):
            s = f.frame(0, 0, 0, turns)
            lo, hi = (4, 12) if sx > 0 else (-12, -4)
            # in the side frame local x runs along world z (sign depends on the turn)
            for step in range(3):
                x = sx * (a + step + 1)
                y = y0 + 2 - step
                for z in range(-11, -4):
                    f.set(x, y, z, f"{STEP}[facing={'west' if sx > 0 else 'east'}]")
                    for yy in range(y0, y):
                        f.set(x, yy, z, "calcite")
        # cheek blocks beside the front flight
        for sx in (-8, 8):
            for step in range(1, 4):
                for y in range(y0, y0 + 4 - step):
                    f.set(sx, y, -bf - step, mix(sx, y, step, MARBLE))
                f.set(sx, y0 + 4 - step, -bf - step, "smooth_quartz_slab")
    for x in range(-28, 29):
        for z in range(-24, 17):
            f.set(x, F - 1, z, mix(x, 0, z, FLOOR))
    # the processional strip across the terrace
    for z in range(-25, -13):
        for x in range(-1, 2):
            f.set(x, F - 1, z, "dark_prismarine")


def column(f, x, z, y0, y1) -> None:
    f.set(x, y0, z, COLBASE)
    for y in range(y0 + 1, y1 + 1):
        f.set(x, y, z, COLUMN)


def bracket_band(s, half: int, dist: int, y: int, cols: set[int], tiers: int = 3, lo: int | None = None,
                 hi: int | None = None) -> None:
    """The bracket band on one side: architrave on the column line, then `tiers - 1` purlins stepping outward,
    each carried by bracket sets, with a gold fascia line under the eave."""
    clusters = _clusters(cols)
    lo = -half if lo is None else lo
    hi = half if hi is None else hi
    for x in range(lo, hi + 1):
        s.set(x, y, -dist, PAINT if x not in cols else BEAM)
        for t in range(1, tiers):
            s.set(x, y + t, -dist, BEAM)
            s.set(x, y + t, -dist - t, BEAM)                 # purlin
            for zz in range(1, t):
                s.set(x, y + t, -dist - zz, BEAM)
        if x in clusters:
            for t in range(tiers):
                st = PAINT_STAIR if t % 2 == 0 else BEAM_STAIR
                s.set(x, y + t, -dist - t - 1, f"{st}[facing=south,half=top]")
        else:
            s.soft(x, y + tiers - 1, -dist - tiers, f"{GOLD}_slab[type=top]")


def window_wall(s, half: int, dist: int, y0: int, y1: int, cols: set[int], dado: int = 2, door=None) -> None:
    """A wall bay system one block behind the column line: dado, lattice with mullions, transom, head."""
    z = -dist + 1
    o = sorted(cols)
    for x in range(-half, half + 1):
        if x in cols:
            continue
        p = max(c for c in o if c < x)
        mullion = (x - p) % 3 == 0
        is_door = door is not None and door[0] <= x <= door[1]
        for y in range(y0, y1 + 1):
            rel, top = y - y0, y1 - y
            if is_door and door[2] <= x <= door[3] and rel <= 5:
                continue
            if top == 0 or mullion or (rel < dado and not is_door) or (top == 2 and y1 - y0 >= 6):
                s.set(x, y, z, BEAM)
                if rel < dado and not mullion and not is_door:
                    s.set(x, y, -dist, "mangrove_trapdoor[facing=north,open=true,half=bottom]")
            else:
                s.set(x, y, z, PAPER)
                s.set(x, y, -dist, f"{LATTICE}[facing=north,open=true,half=bottom]")


def storey1(f) -> None:
    for k, (s, half, dist) in enumerate(sides(f, 25, 13)):
        cols = _col_xs(half, [4, 10, 16, 21, 25] if k % 2 == 0 else [3, 9, 13])
        for x in cols:
            column(s, x, -dist, F, F + 7)
        for x in range(-half, half + 1):
            if x not in cols:
                s.set(x, F + 7, -dist, BEAM)
                if x - 1 in cols:
                    s.set(x, F + 6, -dist, f"{BEAM_STAIR}[facing=west,half=top]")
                elif x + 1 in cols:
                    s.set(x, F + 6, -dist, f"{BEAM_STAIR}[facing=east,half=top]")
            for z in range(-dist + 1, -dist + 4):
                s.set(x, F + 10, z, "mangrove_slab[type=top]")          # veranda ceiling
        bracket_band(s, half, dist, F + 8, cols)
    for k, (s, half, dist) in enumerate(sides(f, 21, 9)):
        cols = _col_xs(half, [4, 10, 16, 21] if k % 2 == 0 else [3, 9])
        for x in cols:
            column(s, x, -dist, F, F + 24)
        window_wall(s, half, dist, F, F + 7, cols, door=(-9, 9, -2, 2) if k == 0 else None)
        for x in range(-half, half + 1):                                # hidden wall behind eave 1
            if x not in cols:
                for y in range(F + 8, F + 18):
                    s.set(x, y, -dist + 1, BEAM)


def storey2(f) -> None:
    for k, (s, half, dist) in enumerate(sides(f, 21, 9)):
        cols = _col_xs(half, [4, 10, 16, 21] if k % 2 == 0 else [3, 9])
        window_wall(s, half, dist, F + 18, F + 21, cols, dado=1)
        bracket_band(s, half, dist, F + 22, cols)
        for x in range(-half - 1, half + 2):                            # wall ridge over eave 1
            s.set(x, F + 17, -dist - 1, "polished_blackstone_brick_slab[type=bottom]")
            s.set(x, F + 17, -dist, "polished_blackstone_bricks")


def storey3(f) -> None:
    for k, (s, half, dist) in enumerate(sides(f, 18, 6)):
        cols = _col_xs(half, [4, 10, 14, 18] if k % 2 == 0 else [2, 6])
        for x in cols:
            column(s, x, -dist, F + 25, F + 35)
        for x in range(-half, half + 1):
            if x not in cols:
                for y in range(F + 25, F + 31):
                    s.set(x, y, -dist + 1, BEAM)
        window_wall(s, half, dist, F + 31, F + 33, cols, dado=0)
        bracket_band(s, half, dist, F + 34, cols, tiers=2)
        for x in range(-half - 1, half + 2):
            s.set(x, F + 30, -dist - 1, "polished_blackstone_brick_slab[type=bottom]")
            s.set(x, F + 30, -dist, "polished_blackstone_bricks")


def portico(f) -> None:
    """The front porch over the centre three bays: four columns forward on the terrace under a roof whose gable
    faces the approach."""
    zf = -21
    for x in (-10, -4, 4, 10):
        column(f, x, zf, F, F + 7)
        for z in range(zf + 1, -13):
            f.set(x, F + 7, z, BEAM)
            f.set(x, F + 8, z, PAINT)
    for x in range(-10, 11):
        if x not in (-10, -4, 4, 10):
            f.set(x, F + 7, zf, BEAM)
        f.set(x, F + 8, zf, PAINT if x not in (-10, -4, 4, 10) else BEAM)
        f.set(x, F + 9, zf, BEAM)
        f.set(x, F + 10, zf, BEAM)
        if x in (-10, -7, -4, 0, 4, 7, 10):
            f.set(x, F + 8, zf - 1, f"{PAINT_STAIR}[facing=south,half=top]")
            f.set(x, F + 9, zf - 2, f"{BEAM_STAIR}[facing=south,half=top]")
        f.set(x, F + 9, zf - 1, BEAM)
    r = f.frame(0, F + 11, -17, 1)       # the roof's long axis runs front to back
    Roof(a=10, b=14, profile=PROFILE, kind="xieshan", gable_inset=5, lift=5, lift_run=8, flare=2,
         style=STYLE).build(r, 0)


def roofs(f) -> None:
    Roof(a=30, b=18, profile=PROFILE, kind="hip", ring=9, lift=6, lift_run=12, flare=2, style=STYLE).build(f, F + 11)
    Roof(a=26, b=14, profile=PROFILE, kind="hip", ring=8, lift=6, lift_run=11, flare=2, style=STYLE).build(f, F + 25)
    Roof(a=23, b=11, profile=PROFILE, kind="xieshan", gable_inset=6, lift=6, lift_run=10, flare=2,
         style=STYLE).build(f, F + 36)


def details(f) -> None:
    for z in (-15, 15):
        for x in (-7, 7, -13, 13, -19, 19):
            f.set(x, F + 7, z, "iron_chain")
            f.set(x, F + 6, z, "lantern[hanging=true]")
    for x in range(-2, 3):                                               # the name board on the portico
        f.set(x, F + 9, -22, "blue_terracotta" if abs(x) < 2 else "gold_block")


def interior(f) -> None:
    """The nave: two rows of great columns lead from the door to a two-step dais and a gilded screen under a
    coffered jade ceiling 16 above the floor."""
    for x in range(-20, 21):
        for z in range(-8, 9):
            edge = abs(x) == 20 or abs(z) == 8
            f.set(x, F - 1, z, "polished_blackstone" if edge else mix(x, 0, z, FLOOR))
            cof = "mangrove_planks" if (x % 4 == 0 or z % 4 == 0) else GOLD if (x % 4 == 2 and z % 4 == 2) else PAINT
            f.set(x, F + 16, z, cof)
    for z in range(-8, 3):
        for x in range(-1, 2):
            f.set(x, F - 1, z, "dark_prismarine")
        for x in (-2, 2):
            f.set(x, F - 1, z, "polished_blackstone")
    for cx in (-13, -5, 5, 13):
        for cz in (-4, 4):
            column(f, cx, cz, F, F + 13)
            f.set(cx, F + 14, cz, GOLD)
            f.set(cx, F + 15, cz, PAINT)
        for z in range(-7, 8):                               # tie beams across the nave
            if abs(z) != 4:
                f.set(cx, F + 15, z, BEAM)
        for sz in (-3, 3):
            f.set(cx, F + 14, sz, f"{BEAM_STAIR}[facing={'north' if sz < 0 else 'south'},half=top]")
        for y in (F + 14, F + 13, F + 12):
            f.set(cx, y, 0, "iron_chain")
        f.set(cx, F + 11, 0, "lantern[hanging=true]")
    for x in range(-19, 20):                                 # the purlins over the column rows
        for cz in (-4, 4):
            if x not in (-13, -5, 5, 13):
                f.set(x, F + 15, cz, BEAM)
    # the dais
    for x in range(-10, 11):
        f.set(x, F, 2, f"{STEP}[facing=south]")
        for z in range(3, 8):
            f.set(x, F, z, "smooth_quartz")
    for x in range(-6, 7):
        f.set(x, F + 1, 4, f"{STEP}[facing=south]")
        for z in range(5, 8):
            f.set(x, F + 1, z, "smooth_quartz")
    for x in range(-1, 2):
        f.set(x, F, 2, f"{WAY}[facing=south]")
        f.set(x, F + 1, 4, f"{WAY}[facing=south]")
        f.set(x, F, 3, "dark_prismarine")
    # the gilded screen behind the seat of the sect master
    for x in range(-5, 6):
        for y in range(F + 2, F + 10):
            frame = abs(x) == 5 or y in (F + 2, F + 9)
            r = abs(x) + abs(y - (F + 5.5))
            f.set(x, y, 7, "dark_prismarine" if frame else "gold_block" if r <= 1.5 else PAINT if r <= 2.5 else GOLD)
        f.set(x, F + 10, 7, f"{PAINT_STAIR}[facing=south,half=bottom]" if abs(x) < 5 else "gold_block")
    for x in (-4, 4):                                        # incense stands
        f.set(x, F + 2, 5, "polished_blackstone_wall")
        f.set(x, F + 3, 5, "candle[candles=3,lit=true]")
    for x in range(-1, 2):                                   # the seat: jade and amethyst, the only purple in the hall
        f.set(x, F + 2, 6, "dark_prismarine_stairs[facing=south]" if x == 0 else "dark_prismarine")
    for x in (-2, 2):
        f.set(x, F + 2, 6, "amethyst_block")
        f.set(x, F + 3, 6, "amethyst_cluster[facing=up]")
    for x in (-17, -9, 9, 17):                               # side lanterns along the walls
        for z in (-7, 7):
            f.set(x, F, z, "polished_blackstone_wall")
            f.set(x, F + 1, z, "lantern[hanging=false]")


def build(f) -> None:
    podium(f)
    storey1(f)
    roofs(f)
    portico(f)
    storey2(f)
    storey3(f)
    interior(f)
    details(f)


if __name__ == "__main__":
    from wf import anvil, connect, render
    from wf.canvas import Canvas
    ROOT = Path(__file__).resolve().parents[2]
    c = Canvas(-64, 96, 32, 128, 80, 112)
    c.fill(-64, 99, 32, 63, 99, 143, "stone")
    for x in range(-64, 64):
        for z in range(32, 144):
            c.set(x, 100, z, mix(x, 100, z, [("stone_bricks", 60), ("andesite", 25), ("mossy_stone_bricks", 15)]))
    build(c.frame(0, 101, 96))
    connect.fix(c)
    out = ROOT / "run" / "previews"
    render.sheet([render.elevation(c, "north", out / "hall_north.png"), render.elevation(c, "east", out / "hall_east.png"),
                  render.section(c, out / "hall_section.png", x=0), render.plan(c, out / "hall_plan.png", y_max=115)],
                 out / "hall_sheet.jpg")
    if "--world" in sys.argv:
        anvil.write_region_dir([c], ROOT / "run" / "worldlab" / "bench" / "region")
