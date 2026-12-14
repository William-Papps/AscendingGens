"""Secondary sect buildings: pavilion, tower, gate, lantern. Each is drawn in its own frame (front = -z, y=0 is the
first course above the ground) and shares the hall's palette so the whole sect reads as one hand.

  pavilion   open square pavilion, 4 columns 6 apart, tent roof 13 across        ~14 tall   (pads, rest points)
  tower      battered stone base 11x11x7, timber upper storey, ring eave + tent roof   ~27 tall   (bell / drum)
  paifang    four-pillar, three-roof gateway 25 wide, centre opening 7              ~15 tall   (thresholds)
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from wf.arch import mix, sides  # noqa: E402
from wf.roof import Roof  # noqa: E402
import hall as H  # noqa: E402

STONE = [("stone_bricks", 60), ("andesite", 20), ("polished_andesite", 12), ("mossy_stone_bricks", 8)]


def stone_lantern(f, x: int, z: int) -> None:
    f.set(x, 0, z, "polished_andesite")
    f.set(x, 1, z, "stone_brick_wall")
    f.set(x, 2, z, "ochre_froglight")
    f.set(x, 3, z, "stone_brick_slab")


def pavilion(f, pad: str | None = None) -> None:
    for x in range(-5, 6):
        for z in range(-5, 6):
            f.set(x, 0, z, "smooth_quartz" if max(abs(x), abs(z)) == 5 else mix(x, 0, z, H.FLOOR))
            if max(abs(x), abs(z)) == 5 and abs(x) > 1 and abs(z) > 1:
                pass
    for s, half, dist in sides(f, 5, 5):
        for x in (-1, 0, 1):
            s.set(x, 0, -dist - 1, f"{H.STEP}[facing=south]")
    for sx in (-3, 3):
        for sz in (-3, 3):
            H.column(f, sx, sz, 1, 6)
    for s, half, dist in sides(f, 3, 3):
        for x in range(-3, 4):
            if abs(x) != 3:
                s.set(x, 6, -dist, H.BEAM)
                if abs(x) == 2:
                    s.set(x, 5, -dist, f"{H.BEAM_STAIR}[facing={'west' if x < 0 else 'east'},half=top]")
            s.set(x, 7, -dist, H.PAINT)
            s.set(x, 7, -dist - 1, f"{H.PAINT_STAIR}[facing=south,half=top]" if x in (-3, 0, 3) else f"{H.GOLD}_slab[type=top]")
        for x in (-2, 2):                                   # low seat rail between the columns, open in the middle
            s.set(x, 1, -dist, "mangrove_fence")
    Roof(a=6, b=6, profile=[0, 0, 1, 2, 4, 6, 9, 12], kind="tent", lift=5, lift_run=5, flare=2, style=H.STYLE).build(f, 8)
    f.set(0, 7, 0, "iron_chain")
    f.set(0, 6, 0, "lantern[hanging=true]")
    if pad:
        for x in range(-1, 2):
            for z in range(-1, 2):
                f.set(x, 0, z, pad)


def tower(f, bell: bool = True) -> None:
    # battered stone base
    for y in range(0, 8):
        a = 6 if y < 2 else 5
        for x in range(-a, a + 1):
            for z in range(-a, a + 1):
                edge = max(abs(x), abs(z)) == a
                if edge or y == 7:
                    f.set(x, y, z, mix(x, y, z, STONE))
    for y in range(0, 4):                                    # arched doorway front and back
        for x in range(-1, 2):
            if y == 3 and x != 0:
                continue
            for z in (-6, -5, 5, 6):
                f.set(x, y, z, 0)
    for x in (-1, 1):
        f.set(x, 3, -5, f"stone_brick_stairs[facing={'east' if x < 0 else 'west'},half=top]")
    # the balcony
    for x in range(-6, 7):
        for z in range(-6, 7):
            if max(abs(x), abs(z)) == 6:
                f.set(x, 7, z, "smooth_quartz_slab[type=top]")
                f.set(x, 8, z, H.POST if (abs(x) == 6 and abs(z) == 6) or (x % 3 == 0 and z % 3 == 0) else H.RAIL)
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
    Roof(a=8, b=8, profile=[0, 0, 1, 2, 3, 5, 7, 9, 12, 15], kind="tent", lift=6, lift_run=7, flare=2,
         style=H.STYLE).build(f, 15)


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
    Roof(a=7, b=3, profile=[0, 1, 2, 4, 6], kind="hip", lift=4, lift_run=4, flare=1, style=H.STYLE).build(f, 12)
    for sx in (-1, 1):
        r = f.frame(sx * 9, 0, 0)
        Roof(a=5, b=3, profile=[0, 1, 2, 4, 6], kind="hip", lift=3, lift_run=3, flare=1, style=H.STYLE).build(r, 9)
