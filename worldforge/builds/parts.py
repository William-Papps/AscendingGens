"""Secondary sect buildings: pavilion, tower, gate, lantern. Each is drawn in its own frame (front = -z, y=0 is the
first course above the ground) and shares the hall's palette so the whole sect reads as one hand.

  pavilion   double-eave square pavilion (重檐四角亭): 12 outer columns on a 11x11 line carry a ring eave 17
             across, 4 inner columns 6 apart rise through it to a lattice clerestory and a tent roof 13 across;
             the floor is flush with the ground so a warp pad keeps its height        ~21 tall   (pads)
  wing_hall  five-bay side hall (配殿): podium 2 high 39x27, eave columns x ±4 ±10 ±15 at z ±9 (veranda all
             round), hall wall x ±10 z ±5 with lattice bays, hip-and-gable roof 39x27    ~25 tall
  wall       precinct wall: stone plinth, ivory plaster 3 high, jade tile coping; moon_gate = round doorway
  tower      battered stone base 11x11x7, timber upper storey, ring eave + tent roof   ~27 tall   (bell / drum)
  paifang    four-pillar, three-roof gateway 25 wide, centre opening 7              ~15 tall   (thresholds)
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from wf.arch import flight, mix, rail_rect, sides, tier_rect  # noqa: E402
from wf.roof import Roof  # noqa: E402
import hall as H  # noqa: E402

STONE = [("stone_bricks", 60), ("andesite", 20), ("polished_andesite", 12), ("mossy_stone_bricks", 8)]


def stone_lantern(f, x: int, z: int) -> None:
    f.set(x, 0, z, "polished_andesite")
    f.set(x, 1, z, "stone_brick_wall")
    f.set(x, 2, z, "ochre_froglight")
    f.set(x, 3, z, "stone_brick_slab")


def pavilion(f, pad: str | None = None) -> None:
    for x in range(-7, 8):
        for z in range(-7, 8):
            m = max(abs(x), abs(z))
            f.set(x, -1, z, "smooth_quartz" if m == 7 else "polished_andesite" if m in (6, 3) else mix(x, 0, z, H.FLOOR))
            for y in range(0, 6):
                f.set(x, y, z, 0)
    for k, (s, half, dist) in enumerate(sides(f, 5, 5)):
        cols = {-5, -2, 2, 5}
        for x in cols:
            H.column(s, x, -dist, 0, 4)
        for x in range(-half, half + 1):
            if x not in cols:
                s.set(x, 4, -dist, H.BEAM)
                if x - 1 in cols:
                    s.set(x, 3, -dist, f"{H.BEAM_STAIR}[facing=west,half=top]")
                elif x + 1 in cols:
                    s.set(x, 3, -dist, f"{H.BEAM_STAIR}[facing=east,half=top]")
            if 2 < abs(x) < 5:
                s.set(x, 0, -dist, "mangrove_fence")          # seat rail in the corner bays
            for z in range(-dist + 1, -dist + 2):
                s.set(x, 6, z, "mangrove_slab[type=top]")
        H.bracket_band(s, half, dist, 5, cols, tiers=2)
    Roof(a=8, b=8, profile=[0, 0, 1, 2, 3, 4, 5], kind="hip", ring=5, lift=4, lift_run=5, flare=1, bulge=0, light=True, style=H.STYLE_LIGHT).build(f, 7)
    for k, (s, half, dist) in enumerate(sides(f, 3, 3)):
        for x in (-3, 3):
            H.column(s, x, -dist, 0, 11)
        for x in range(-4, 5):
            s.set(x, 9, -dist - 1, "polished_blackstone_brick_slab[type=bottom]")   # wall ridge over the ring eave
        for x in range(-2, 3):
            s.set(x, 8, -dist, H.BEAM)
            s.set(x, 9, -dist, H.BEAM)
            s.set(x, 10, -dist, f"{H.LATTICE}[facing=north,open=true,half=bottom]")
            s.set(x, 11, -dist, H.BEAM)
        H.bracket_band(s, half, dist, 12, {-3, 3}, tiers=2)
    for x in range(-2, 3):
        for z in range(-2, 3):
            f.set(x, 13, z, "mangrove_slab[type=top]")
    Roof(a=6, b=6, profile=[0, 0, 1, 2, 4, 6, 9, 12], kind="tent", lift=4, lift_run=4, flare=1, bulge=0, light=True, style=H.STYLE_LIGHT).build(f, 14)
    f.set(0, 12, 0, "iron_chain")
    f.set(0, 11, 0, "iron_chain")
    f.set(0, 10, 0, "lantern[hanging=true]")
    if pad:
        for x in range(-1, 2):
            for z in range(-1, 2):
                f.set(x, -1, z, pad)


def wing_hall(f) -> None:
    P, A, B, WA, WB = 2, 15, 9, 10, 5
    tier_rect(f, -A - 4, -B - 4, A + 4, B + 4, 0, P, H.MARBLE, H.CAP, H.PLINTH)
    rail_rect(f, -A - 4, -B - 4, A + 4, B + 4, P, H.POST, H.RAIL, H.POSTCAP, 4, [("n", -5, 5)])
    flight(f, -4, 4, -B - 4, P, P, H.STEP, "calcite")
    flight(f, -1, 1, -B - 4, P, P, H.WAY, "calcite")
    for x in range(-A - 3, A + 4):
        for z in range(-B - 3, B + 4):
            f.set(x, P - 1, z, mix(x, 0, z, H.FLOOR))
    for z in range(-B - 4, -WB + 1):
        for x in range(-1, 2):
            f.set(x, P - 1, z, "dark_prismarine")
    for k, (s, half, dist) in enumerate(sides(f, A, B)):
        cols = H._col_xs(half, [4, 10, 15] if k % 2 == 0 else [3, 9])
        for x in cols:
            H.column(s, x, -dist, P, P + 6)
        for x in range(-half, half + 1):
            if x not in cols:
                s.set(x, P + 6, -dist, H.BEAM)
                if x - 1 in cols:
                    s.set(x, P + 5, -dist, f"{H.BEAM_STAIR}[facing=west,half=top]")
                elif x + 1 in cols:
                    s.set(x, P + 5, -dist, f"{H.BEAM_STAIR}[facing=east,half=top]")
            for z in range(-dist + 1, -dist + 4):
                s.set(x, P + 9, z, "mangrove_slab[type=top]")
        H.bracket_band(s, half, dist, P + 7, cols)
    for k, (s, half, dist) in enumerate(sides(f, WA, WB)):
        cols = H._col_xs(half, [4, 10] if k % 2 == 0 else [5])
        for x in cols:
            H.column(s, x, -dist, P, P + 12)
        H.window_wall(s, half, dist, P, P + 6, cols, door=(-4, 4, -1, 1) if k == 0 else None)
        for x in range(-half, half + 1):
            if x not in cols:
                for y in range(P + 7, P + 13):
                    s.set(x, y, -dist + 1, H.BEAM)
    for x in range(-WA + 1, WA):                             # ceiling
        for z in range(-WB + 2, WB - 1):
            f.set(x, P + 9, z, "mangrove_slab[type=top]")
    Roof(a=A + 4, b=B + 4, profile=H.PROFILE, kind="xieshan", gable_inset=5, lift=5, lift_run=9, flare=2,
         style=H.STYLE).build(f, P + 10)
    for x in (-7, 7, -13, 13):
        f.set(x, P + 6, -B - 2, "iron_chain")
        f.set(x, P + 5, -B - 2, "lantern[hanging=true]")


PLASTER = "mushroom_stem"


def wall(f, x1: int, x2: int, pier_every: int = 9) -> None:
    """A precinct wall along local x at z=0: plinth, ivory plaster, tile coping with a dark ridge."""
    for x in range(x1, x2 + 1):
        pier = (x - x1) % pier_every == 0 or x == x2
        f.set(x, 0, 0, mix(x, 0, 0, STONE))
        for y in range(1, 4):
            f.set(x, y, 0, "polished_andesite" if pier and y == 1 else PLASTER)
        if pier:
            for z in (-1, 1):
                f.soft(x, 0, z, f"stone_brick_stairs[facing={'south' if z < 0 else 'north'}]")
        f.set(x, 4, 0, "dark_prismarine")
        f.soft(x, 4, -1, "dark_prismarine_stairs[facing=south]")
        f.soft(x, 4, 1, "dark_prismarine_stairs[facing=north]")
        f.set(x, 5, 0, "polished_blackstone_brick_slab[type=bottom]")


def moon_gate(f, x0: int) -> None:
    """A round doorway in a wall along local x, centred on x0: the wall rises to 8 around a stone-ringed opening
    7 across with a level threshold."""
    for x in range(x0 - 6, x0 + 7):
        dx = x - x0
        for z in (-1, 1):                                    # the low wall's coping and pier feet stop here
            for y in range(0, 6):
                f.set(x, y, z, 0)
        for y in range(0, 8):
            r = (dx * dx + (y - 3) ** 2) ** 0.5
            if abs(dx) == 6:
                f.set(x, y, 0, "polished_andesite" if y < 8 else 0)      # end piers
            elif r <= 3.4:
                f.set(x, y, 0, 0)
            elif r <= 4.5:
                f.set(x, y, 0, "polished_andesite")
            else:
                f.set(x, y, 0, PLASTER if y > 0 else "stone_bricks")
        f.set(x, 8, 0, "dark_prismarine")
        f.set(x, 8, -1, "dark_prismarine_stairs[facing=south]")
        f.set(x, 8, 1, "dark_prismarine_stairs[facing=north]")
        f.set(x, 9, 0, "polished_blackstone_brick_slab[type=bottom]")
        if abs(dx) <= 3:
            f.set(x, -1, 0, "polished_andesite")             # threshold


def tower(f, bell: bool = True) -> None:
    # battered stone base with a string course, corbels under the balcony and an arched doorway on each side
    for y in range(0, 8):
        a = 6 if y < 3 else 5
        for x in range(-a, a + 1):
            for z in range(-a, a + 1):
                edge = max(abs(x), abs(z)) == a
                if edge or y == 7:
                    quoin = abs(x) == a and abs(z) == a
                    f.set(x, y, z, "polished_andesite" if quoin or y in (2, 6) else mix(x, y, z, STONE))
    for s_, half, dist in sides(f, 5, 5):
        for x in range(-5, 6):
            s_.soft(x, 6, -6, "stone_brick_stairs[facing=south,half=top]")       # corbel course
        for y in range(0, 5):
            for x in range(-2, 3):
                door = abs(x) <= 1 and (y < 4 or x == 0)
                if door:
                    s_.set(x, y, -6, 0)
                    s_.set(x, y, -5, 0)
                elif y >= 3:
                    s_.set(x, y, -5, "polished_andesite")
                else:
                    s_.set(x, y, -6, "polished_andesite")
        for x in (-1, 1):
            s_.set(x, 3, -5, f"stone_brick_stairs[facing={'east' if x < 0 else 'west'},half=top]")
        s_.set(0, 5, -6, "chiseled_stone_bricks")
    for x in range(-4, 5):
        for z in range(-4, 5):
            f.set(x, -1, z, mix(x, 0, z, H.FLOOR))
    # the balcony
    for x in range(-6, 7):
        for z in range(-6, 7):
            if max(abs(x), abs(z)) == 6:
                f.set(x, 7, z, "smooth_quartz_slab[type=top]")
                f.set(x, 8, z, H.POST if (abs(x) == 6 and abs(z) == 6) else H.RAIL)
    # timber storey
    for sx in (-4, 4):
        for sz in (-4, 4):
            H.column(f, sx, sz, 8, 13)
    for s, half, dist in sides(f, 4, 4):
        for x in range(-3, 4):
            s.set(x, 13, -dist, H.BEAM)
            s.set(x, 14, -dist, H.PAINT)
            s.set(x, 8, -dist, H.BEAM)
            if abs(x) == 3:
                for y in range(9, 13):
                    s.set(x, y, -dist, f"{H.LATTICE}[facing=north,open=true,half=bottom]")
        for x in range(-4, 5):
            s.set(x, 14, -dist - 1, f"{H.PAINT_STAIR}[facing=south,half=top]" if x in (-4, 0, 4) else f"{H.GOLD}_slab[type=top]")
    f.set(0, 12, 0, "iron_chain")
    f.set(0, 11, 0, "bell[attachment=ceiling,facing=north]" if bell else "note_block")
    for x in range(-3, 4):
        for z in range(-3, 4):
            f.set(x, 14, z, "mangrove_slab[type=top]")
    Roof(a=8, b=8, profile=[0, 0, 1, 2, 3, 5, 7, 9, 12, 15], kind="tent", lift=5, lift_run=6, flare=1, bulge=0,
         light=True, style=H.STYLE_LIGHT).build(f, 15)


def paifang(f) -> None:
    for x, h in ((-11, 8), (-4, 11), (4, 11), (11, 8)):
        f.set(x, 0, 0, "polished_andesite")
        for z in (-1, 1):
            f.set(x, 0, z, "stone_brick_stairs[facing=%s]" % ("south" if z < 0 else "north"))
        for y in range(1, h + 1):
            f.set(x, y, 0, H.COLUMN)
    for x in range(-11, 12):
        side = abs(x) > 4
        top = 8 if side else 11
        if abs(x) not in (4, 11):
            f.set(x, top - 1, 0, H.BEAM)
            f.set(x, top - 3, 0, H.PAINT if not side else H.BEAM)
            if not side and abs(x) <= 2:
                f.set(x, top - 2, 0, "blue_terracotta" if abs(x) < 2 else "gold_block")
        f.set(x, top, 0, H.BEAM)
        for z in (-1, 1):
            f.set(x, top, z, f"{H.PAINT_STAIR}[facing={'south' if z < 0 else 'north'},half=top]")
    Roof(a=7, b=3, profile=[0, 0, 1, 2, 4], kind="hip", lift=3, lift_run=4, flare=1, bulge=0, ridge_crest=False,
         light=True, style=H.STYLE_LIGHT).build(f, 12)
    for sx in (-1, 1):
        r = f.frame(sx * 9, 0, 0)
        Roof(a=5, b=3, profile=[0, 0, 1, 2, 4], kind="hip", lift=3, lift_run=3, flare=1, bulge=0, ridge_crest=False,
             light=True, style=H.STYLE_LIGHT).build(r, 9)
