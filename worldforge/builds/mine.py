"""The mine island: the Spiritual Mountain Sanctuary.

FIXED BY THE GAME (never move; see docs/world/WORLD_REPLACEMENT.md)
  pit           x 550..650, z -37..37, y 86..100 of plain stone (every player sees their own ore), bedrock at y=85
  warp          (600.5, 101, 48.5) looking north over the pit
  NPC pedestals (605,46) (595,46) (595,51)
  AFK pad       centre (600,63), 11x11 carpet, anvil (607,63) facing west, warp (600.5, 56.5)

MASTERPLAN (dx, dz are measured from the pit centre (600, 0))
  The pit is a sunken court in the lap of a mountain. Players arrive on the south forecourt and look north:
  pit -> grand stair -> first terrace (+7) with two pools -> second terrace (+14) -> the Pagoda of Ten Thousand
  Veins (seven tiers, 76 tall) -> the main massif with two falls. East and west of the pit, a terrace (+7) each
  carries a side hall whose roof shows above the retaining wall; behind them ridges close the valley. Spirit-crystal
  formations stand at the four corners of the promenade and on the terraces. The south rim stays low.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from wf import terrain, veg  # noqa: E402
from wf.arch import mix  # noqa: E402
from wf.canvas import Canvas  # noqa: E402
from wf.terrain import Grid, peak  # noqa: E402
import kit  # noqa: E402
import parts  # noqa: E402
from kit import FLOOR, PAVE, rect_mask  # noqa: E402

MX, MZ = 600, 0
PIT = (550, -37, 650, 37)
T1, T2 = 7, 14
PEAKS = [
    (MX + 0, -138, 46, 112, 3.4), (MX - 62, -116, 30, 82, 3.2), (MX + 64, -112, 32, 92, 3.4),   # the north massif
    (MX - 22, -150, 18, 136, 4.4), (MX + 30, -146, 17, 124, 4.4),                               # its pinnacles
    (MX - 122, -40, 30, 72, 3.0), (MX + 124, -34, 30, 78, 3.2),                                 # the side ridges
    (MX - 124, 34, 28, 54, 2.8), (MX + 126, 40, 28, 58, 2.8),
    (MX - 92, 98, 24, 36, 2.4), (MX + 96, 100, 24, 40, 2.4),                                    # low south shoulders
]
FALLS = [(MX - 50, -104, 15, 60, (0.0, 1.0)), (MX + 50, -104, 15, 56, (0.0, 1.0))]
POOLS = [(MX - 50, -80, 8), (MX + 50, -80, 8)]
CRYSTALS = [(MX - 62, -50, 16), (MX + 62, -50, 18), (MX - 61, 49, 12), (MX + 61, 49, 13),
            (MX - 96, -22, 14), (MX + 97, 24, 15), (MX - 30, -98, 11), (MX + 31, -97, 12)]


def landform(g: Grid):
    n_big, n_mid, n_small = g.fbm(90, 4, 211), g.fbm(34, 3, 212), g.fbm(12, 3, 213)
    edge, mask = kit.outline(g, MX, -14, 150, seed=221)
    top = FLOOR + (n_big - 0.5) * 6 + (n_mid - 0.5) * 3
    m, shade = kit.mountains(g, PEAKS, seed=230)
    for fx, fz, fr, fh, _ in FALLS:
        m = np.maximum(m, peak(g, fx, fz, fr, fh, 7.0, warp=g.fbm(14, 2, 260 + fx)))
    top = np.maximum(top, FLOOR + m)
    # designed levels, feathered into the mountain
    lvl = [
        (rect_mask(g, MX - 100, -32, MX - 63, 32, 7), FLOOR + T1),                   # west terrace
        (rect_mask(g, MX + 63, -32, MX + 100, 32, 7), FLOOR + T1),                   # east terrace
        (rect_mask(g, MX - 62, -94, MX + 62, -51, 7), FLOOR + T1),                   # first north terrace
        (rect_mask(g, MX - 36, -102, MX + 36, -68, 5), FLOOR + T2),                   # second north terrace
        (rect_mask(g, MX - 56, -43, MX + 56, 43, 6), FLOOR),                         # promenade round the pit
        (rect_mask(g, MX - 26, 43, MX + 26, 80, 8), FLOOR),                          # south forecourt
    ]
    flat = np.zeros_like(top)
    for msk, level in lvl:
        top = top * (1 - msk) + level * msk
        flat = np.maximum(flat, msk)
    # hard edges where the game or the masonry needs them
    X, Z = g.X, g.Z
    hard = [(MX - 62, -94, MX + 62, -51, FLOOR + T1), (MX - 36, -102, MX + 36, -68, FLOOR + T2),
            (MX - 100, -32, MX - 63, 32, FLOOR + T1), (MX + 63, -32, MX + 100, 32, FLOOR + T1),
            (MX - 56, -50, MX + 56, 43, FLOOR), (MX - 26, 43, MX + 26, 80, FLOOR),
            (MX - 62, -43, MX - 57, 43, FLOOR), (MX + 57, -43, MX + 62, 43, FLOOR)]
    for x1, z1, x2, z2, level in hard:
        top = np.where((X >= x1) & (X <= x2) & (Z >= z1) & (Z <= z2), level, top)
    for px, pz, pr in POOLS:
        top = kit.dig_pool(g, top, px, pz, pr, level=FLOOR + T1)
    top = top - terrain.smoothstep(1.0 - edge / 10.0) * 3.0 * (1 - flat)
    bottom = terrain.underside(g, edge, FLOOR, 80, seed=205)
    return top, bottom, mask, edge, flat, (n_big, n_mid, n_small), shade


def pit(c) -> None:
    x1, z1, x2, z2 = PIT
    for x in range(x1 - 1, x2 + 2):
        for z in range(z1 - 1, z2 + 2):
            inside = x1 <= x <= x2 and z1 <= z <= z2
            if inside:
                c.set(x, 85, z, "bedrock")
                for y in range(86, FLOOR + 1):
                    c.set(x, y, z, "stone")
                for y in range(FLOOR + 1, FLOOR + 24):
                    c.set(x, y, z, 0)
            else:
                # the pit's lining, seen when the stone is mined away: dark courses with a jade band
                for y in range(84, FLOOR):
                    c.set(x, y, z, "dark_prismarine" if y == 96 else "polished_deepslate" if y in (91, 99)
                          else mix(x, y, z, [("deepslate_bricks", 70), ("cracked_deepslate_bricks", 12), ("deepslate_tiles", 18)]))
                c.set(x, FLOOR, z, "polished_andesite")


def paving(c) -> None:
    x1, z1, x2, z2 = PIT
    for x in range(MX - 62, MX + 63):
        for z in range(-50, 81):
            dx = x - MX
            in_pit = x1 - 1 <= x <= x2 + 1 and z1 - 1 <= z <= z2 + 1
            prom = abs(dx) <= 56 and -43 <= z <= 43
            court = abs(dx) <= 22 and 43 < z <= 78
            apron = abs(dx) <= 62 and -50 <= z <= 43            # the strip under the retaining walls
            if in_pit or not (prom or court or apron):
                continue
            ring = max(abs(dx) - 51, abs(z) - 38) if prom else 9
            if court:
                b = "polished_andesite" if abs(dx) == 22 or z == 78 else "polished_diorite" if abs(dx) <= 1 and z < 52 \
                    else mix(x, 0, z, PAVE)
            elif prom:
                b = "dark_prismarine" if ring == 3 else "polished_andesite" if ring == 5 else mix(x, 0, z, PAVE)
            else:
                b = mix(x, 1, z, [("stone_bricks", 40), ("mossy_stone_bricks", 30), ("moss_block", 30)])
            c.set(x, FLOOR, z, b)
            for y in range(FLOOR + 1, FLOOR + 6):
                if c.get(x, y, z) and (prom or court):
                    c.set(x, y, z, 0)


def stairs(c) -> None:
    """Grand stair on the axis up both north terraces; side stairs up to the east and west terraces."""
    for k in range(T1):                                           # promenade -> first terrace, z -44 .. -50
        z, y = -44 - k, FLOOR + 1 + k
        for x in range(MX - 6, MX + 7):
            jade = abs(x - MX) <= 1
            c.set(x, y, z, ("dark_prismarine_stairs" if jade else "stone_brick_stairs") + "[facing=north]")
            for yy in range(FLOOR + 1, y):
                c.set(x, yy, z, "stone_bricks")
            for yy in range(y + 1, y + 6):
                c.set(x, yy, z, 0)
        for x in (MX - 7, MX + 7):                                # cheek walls
            for yy in range(FLOOR + 1, y + 1):
                c.set(x, yy, z, "polished_andesite")
            c.set(x, y + 1, z, "stone_brick_wall")
    for k in range(T2 - T1):                                      # first -> second terrace, z -61 .. -67
        z, y = -61 - k, FLOOR + T1 + 1 + k
        for x in range(MX - 6, MX + 7):
            jade = abs(x - MX) <= 1
            c.set(x, y, z, ("dark_prismarine_stairs" if jade else "stone_brick_stairs") + "[facing=north]")
            for yy in range(FLOOR + T1 + 1, y):
                c.set(x, yy, z, "stone_bricks")
            for yy in range(y + 1, y + 6):
                c.set(x, yy, z, 0)
        for x in (MX - 7, MX + 7):
            for yy in range(FLOOR + T1 + 1, y + 1):
                c.set(x, yy, z, "polished_andesite")
            c.set(x, y + 1, z, "stone_brick_wall")
    for x in range(MX - 6, MX + 7):                               # landing strips
        for z in range(-60, -50):
            c.set(x, FLOOR + T1, z, "dark_prismarine" if abs(x - MX) <= 1 else mix(x, 0, z, PAVE))
        for z in range(-90, -67):
            if abs(x - MX) <= 1:
                c.set(x, FLOOR + T2, z, "dark_prismarine")
    for sx in (-1, 1):                                            # side stairs, x 57..63
        for k in range(T1):
            x, y = MX + sx * (57 + k), FLOOR + 1 + k
            for z in range(-5, 6):
                jade = abs(z) <= 1
                c.set(x, y, z, ("dark_prismarine_stairs" if jade else "stone_brick_stairs")
                      + f"[facing={'east' if sx > 0 else 'west'}]")
                for yy in range(FLOOR + 1, y):
                    c.set(x, yy, z, "stone_bricks")
                for yy in range(y + 1, y + 6):
                    c.set(x, yy, z, 0)
            for z in (-6, 6):
                for yy in range(FLOOR + 1, y + 1):
                    c.set(x, yy, z, "polished_andesite")
                c.set(x, y + 1, z, "stone_brick_wall")


def structures(c, g, T) -> None:
    def terrace_region(x, z):
        dx = abs(x - MX)
        return (dx <= 104 and -100 <= z <= 46) and not (dx <= 6 and -68 <= z <= -43) and not (57 <= dx <= 64 and abs(z) <= 5)
    kit.retaining(c, g, T, terrace_region)
    stairs(c)
    parts.pagoda(c.frame(MX, FLOOR + T2 + 1, -84), tiers=7, w0=9)
    parts.wing_hall(c.frame(MX - 84, FLOOR + T1 + 1, 0, 1))
    parts.wing_hall(c.frame(MX + 84, FLOOR + T1 + 1, 0, 3))
    # the fixed pieces
    for px, pz in ((MX + 5, 46), (MX - 5, 46), (MX - 5, 51)):
        kit.pedestal(c, px, pz)
    kit.afk_pad(c, MX, 63, (MX + 7, 63), "west", mine=True)
    parts.paifang(c.frame(MX, FLOOR + 1, 82))
    for z in range(46, 78, 8):
        for x in (MX - 20, MX + 20):
            parts.stone_lantern(c.frame(0, FLOOR + 1, 0), x, z)
    for sx in (-1, 1):
        for z in (-40, -20, 20, 40):
            parts.stone_lantern(c.frame(0, FLOOR + 1, 0), MX + sx * 54, z)
    for x in range(MX - 48, MX + 49, 16):
        if abs(x - MX) > 8:
            parts.stone_lantern(c.frame(0, FLOOR + 1, 0), x, -41)
    for k, (x, z, h) in enumerate(CRYSTALS):
        zi, xi = g.ix(x, z)
        veg.crystal_cluster(c, x, int(T[zi, xi]) + 1, z, h, seed=40 + k)


def planting(c, g, top, mask, flat, edge, noise) -> None:
    T = np.floor(top).astype(int)

    def ground(x, z):
        zi, xi = g.ix(x, z)
        return int(T[zi, xi])

    for k, (x, z, h) in enumerate([(MX - 44, -58, 20), (MX + 44, -58, 22), (MX - 40, 62, 22), (MX + 42, 60, 20),
                                   (MX - 72, 60, 18), (MX + 74, 64, 19), (MX - 96, 36, 17), (MX + 98, -36, 18)]):
        veg.blossom_tree(c, x, ground(x, z) + 1, z, height=h, spread=h * 0.5, pad=h * 0.3, seed=300 + k, trunk=1.5)

    def keep_out(x, z):
        return abs(x - MX) < 66 and -100 < z < 84
    kit.scatter_pines(c, g, top, mask, flat, edge, seed=305, count=150, keep_out=keep_out)
    rng = random.Random(306)
    for k, (x, z) in enumerate([(MX - 34, 88), (MX + 36, 90), (MX - 70, 84), (MX + 72, 86)]):
        veg.bamboo(c, x, ground(x, z), z, seed=310 + k, count=14, radius=4)
    for k in range(70):
        x, z = MX + rng.randint(-120, 120), rng.randint(-60, 120)
        zi, xi = g.ix(x, z)
        if mask[zi, xi] and flat[zi, xi] < 0.3 and edge[zi, xi] > 4 and terrain.slope(top)[zi, xi] < 1.5:
            y = int(T[zi, xi])
            if rng.random() < 0.5:
                veg.shrub(c, x, y + 1, z, seed=k, leaves=rng.choice(["azalea_leaves", "flowering_azalea_leaves"]))
            else:
                veg.boulder(c, x, y, z, r=rng.uniform(1.4, 2.6), seed=k)


def build() -> Canvas:
    g = Grid(MX - 168, -176, 336, 352)
    c = Canvas(MX - 168, 16, -176, 336, 240, 352)
    top, bottom, mask, edge, flat, noise, shade = landform(g)
    T = np.floor(top).astype(int)
    terrain.fill(c, g, top, bottom, mask, band_warp=noise[1], seed=203, deep_below=62, shade=shade,
                 protect=flat > 0.02, moss=g.fbm(26, 3, 291))
    terrain.dress_cliffs(c, g, top, mask, FLOOR + 5, seed=208, moss=noise[2])
    pit(c)
    paving(c)
    structures(c, g, T)
    for px, pz, pr in POOLS:
        kit.pool(c, g, T, px, pz, pr, level=FLOOR + T1)
    for fx, fz, fr, fh, d in FALLS:
        kit.waterfall(c, g, T, fx, fz, fh - T1, d, base=FLOOR + T1)
    planting(c, g, top, mask, flat, edge, noise)
    kit.ground_cover(c, g, top, mask, noise[1], seed=277)
    kit.sky_lanterns(c, MX, 0, 46, seed=209, r0=20, r1=90, y0=FLOOR + 20, y1=FLOOR + 50)
    for x, y, z, r in ((MX - 30, FLOOR + 30, 58, 3), (MX + 30, FLOOR + 32, 58, 3), (MX - 62, FLOOR + 36, -40, 3),
                       (MX + 62, FLOOR + 38, -40, 3)):
        veg.great_lantern(c, x, y, z, r)
    kit.contain(c, g, top, mask, edge)
    return c


if __name__ == "__main__":
    import time
    from wf import anvil, connect, render
    ROOT = Path(__file__).resolve().parents[2]
    t0 = time.time()
    c = build()
    connect.fix(c)
    out = ROOT / "run" / "previews"
    render.plan(c, out / "mine_plan.png", scale=2)
    if "--world" in sys.argv:
        anvil.write_region_dir([c], ROOT / "run" / "worldlab" / "bench_mine" / "region")
    print(f"done {time.time() - t0:.0f}s")
