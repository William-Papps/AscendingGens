"""The mine island: the Spiritual Mountain Sanctuary.

FIXED BY THE GAME (never move; see docs/world/WORLD_REPLACEMENT.md)
  marker        bedrock at (600, 85, 0): how the plugin recognises a built mine
  ore body      PIT (below): plain stone y 86..100 on bedrock y=85, flat top, free air above. gameplay.yml's mine
                region is PIT.box; inside that box only plain stone (mine.base-block) is ore, so nothing else there
                may be plain stone (`no_stray_ore`)
  warp          (600.5, 101, 48.5) looking north over the pit
  NPC stands    (605,46) ore selector  (595,46) ring zones  (595,51) ring forger
  AFK court     the 11x11 mat centred on (600,63), anvil (607,63) facing west, warp (600.5, 56.5)

MASTERPLAN (dx, dz are measured from (600, 0); d = blocks outside the pit's outline)
  The pit is an irregular quarry basin of five lobes, not a court. A dressed kerb with crystal inlays and a paved walk
  follow its outline (d 0..9). Three sides are built: the north terraces (+7, +14) with the Pagoda of Ten Thousand
  Veins, and an east and a west terrace (+7) with a side hall; their walls follow the basin. Between them, behind the
  north-west and north-east lobes, the mountain itself comes down to the walk in rock ledges with spirit crystals. The
  south corners stay low and green. Players arrive on the south forecourt and look north.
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
from wf.blocks import bid  # noqa: E402
from wf.shape import Shape  # noqa: E402
from wf.terrain import Grid, peak  # noqa: E402
import kit  # noqa: E402
import parts  # noqa: E402
import stands  # noqa: E402
from kit import FLOOR, PAVE, rect_mask  # noqa: E402

MX, MZ = 600, 0
PIT = Shape(MX, -8, {0: 60, 9: 59, 24: 51, 47: 76, 64: 55, 80: 48, 98: 48, 118: 46, 142: 74, 160: 53, 174: 59, 184: 60,
                     196: 54, 217: 85, 238: 60, 252: 44, 270: 44, 286: 45, 301: 60, 322: 88, 340: 58, 352: 60},
            wobble=1.4, seed=3)
PIT_Y1 = 86
WALK = 9                                     # the paved walk round the basin ends here; walls start at WALL
WALL = 12
T1, T2 = 7, 14
NS, ES = -17, 11                             # how far the north / the side terraces stand back from the old court
PEAKS = [
    (MX + 0, -155, 46, 112, 3.4), (MX - 62, -133, 30, 82, 3.2), (MX + 64, -129, 32, 92, 3.4),   # the north massif
    (MX - 22, -167, 18, 136, 4.4), (MX + 30, -163, 17, 124, 4.4),                               # its pinnacles
    (MX - 104, -92, 27, 66, 3.0), (MX + 106, -94, 27, 74, 3.2),                                 # shoulders over the lobes
    (MX - 136, -38, 28, 72, 3.0), (MX + 138, -32, 28, 78, 3.2),                                 # the side ridges
    (MX - 134, 40, 26, 54, 2.8), (MX + 136, 46, 26, 58, 2.8),
    (MX - 96, 100, 24, 36, 2.4), (MX + 100, 102, 24, 40, 2.4),                                  # low south shoulders
]
FALLS = [(MX - 50, -121, 15, 60, (0.0, 1.0)), (MX + 50, -121, 15, 56, (0.0, 1.0))]
POOLS = [(MX - 50, -97, 8), (MX + 50, -97, 8)]
CRYSTALS = [(MX - 84, -62, 17), (MX + 86, -68, 19), (MX - 74, 50, 12), (MX + 70, 58, 14),
            (MX - 107, -24, 14), (MX + 108, 24, 15), (MX - 30, -115, 11), (MX + 31, -114, 12),
            (MX - 92, -46, 9), (MX + 94, -50, 10)]
# the built terraces: (x1, z1, x2, z2, height); everywhere else the mountain meets the walk
TERRACES = [(MX - 62, -111, MX + 62, -60, T1), (MX - 36, -119, MX + 36, -85, T2),
            (MX - 111, -32, MX - 66, 31, T1), (MX + 66, -32, MX + 111, 31, T1)]


def in_stair(X, Z):
    """The cells of the three outer stairs (they stand on the floor level)."""
    dx = np.abs(X - MX)
    return ((dx <= 7) & (Z >= -50 + NS) & (Z < -40)) | ((dx <= 63 + ES - 1) & (dx > 50) & (np.abs(Z) <= 6))


def landform(g: Grid):
    n_big, n_mid, n_small = g.fbm(90, 4, 211), g.fbm(34, 3, 212), g.fbm(12, 3, 213)
    edge, mask = kit.outline(g, MX, -22, 166, seed=221, wobble=0.3)
    d = PIT.distance(g)
    X, Z = g.X, g.Z
    top = FLOOR + (n_big - 0.5) * 6 + (n_mid - 0.5) * 3
    m, shade = kit.mountains(g, PEAKS, seed=230)
    for fx, fz, fr, fh, _ in FALLS:
        m = np.maximum(m, peak(g, fx, fz, fr, fh, 7.0, warp=g.fbm(14, 2, 260 + fx)))
    # behind the north lobes the rock steps down to the walk in ledges; the south stays a meadow
    rock = np.clip((-Z - 18 + (n_mid - 0.5) * 30) / 14, 0, 1)
    ledge = 17 * terrain.smoothstep((d - WALK - 1 + (n_mid - 0.5) * 9) / 26)
    ledge = terrain.terrace(ledge, 4.0, 0.85, warp=n_small, amount=1.6)
    m = np.maximum(m, ledge * rock)
    top = np.maximum(top, FLOOR + m * np.clip((d - WALK) / 3, 0, 1))
    flat = np.zeros_like(top)
    for x1, z1, x2, z2, h in TERRACES:                                  # feathered into the mountain behind
        msk = rect_mask(g, x1, z1, x2, z2, 6)
        top = top * (1 - msk) + (FLOOR + h) * msk
        flat = np.maximum(flat, msk)
    court = rect_mask(g, MX - 26, 30, MX + 26, 80, 8)
    top, flat = top * (1 - court) + FLOOR * court, np.maximum(flat, court)
    for x1, z1, x2, z2, h in TERRACES:
        top = np.where((X >= x1) & (X <= x2) & (Z >= z1) & (Z <= z2) & (d >= WALL), FLOOR + h, top)
    top = np.where((X >= MX - 26) & (X <= MX + 26) & (Z >= 30) & (Z <= 80), FLOOR, top)
    low = (d < WALK + 1) | in_stair(X, Z)
    top, flat = np.where(low, FLOOR, top), np.maximum(flat, low.astype(np.float32))
    top = np.where((d < WALL) & ~low & (flat > 0.5), FLOOR, top)        # the planted strip under the walls
    for px, pz, pr in POOLS:
        top = kit.dig_pool(g, top, px, pz, pr, level=FLOOR + T1)
    top = top - terrain.smoothstep(1.0 - edge / 10.0) * 3.0 * (1 - flat)
    bottom = terrain.underside(g, edge, FLOOR, 80, seed=205)
    return top, bottom, mask, edge, flat, (n_big, n_mid, n_small), shade, d


def pit(c, g: Grid, d) -> None:
    for zi, xi in zip(*np.nonzero(d <= 1.5)):
        x, z = g.x0 + int(xi), g.z0 + int(zi)
        if d[zi, xi] <= 0:
            c.set(x, PIT_Y1 - 1, z, "bedrock")
            for y in range(PIT_Y1, FLOOR + 1):
                c.set(x, y, z, "stone")
            for y in range(FLOOR + 1, FLOOR + 24):
                c.set(x, y, z, 0)
        else:
            # the basin's lining, seen when the stone is mined away: dark courses with a jade band
            for y in range(PIT_Y1 - 2, FLOOR):
                c.set(x, y, z, "dark_prismarine" if y == 96 else "polished_deepslate" if y in (91, 99)
                      else mix(x, y, z, [("deepslate_bricks", 70), ("cracked_deepslate_bricks", 12), ("deepslate_tiles", 18)]))
            c.set(x, FLOOR, z, "polished_deepslate")


KERB = [("deepslate_tiles", 62), ("cracked_deepslate_tiles", 12), ("polished_deepslate", 26)]
WALKWAY = [("stone_bricks", 40), ("tuff_bricks", 24), ("andesite", 14), ("cracked_stone_bricks", 8), ("mossy_stone_bricks", 14)]


def paving(c, g: Grid, d, top) -> None:
    """The dressed kerb, the walk that follows the basin, the rough strip under the rocks and the south forecourt."""
    for zi, xi in zip(*np.nonzero((d > 0) & (d < WALL + 1))):
        x, z, k = g.x0 + int(xi), g.z0 + int(zi), float(d[zi, xi])
        if int(top[zi, xi]) != FLOOR or (abs(x - MX) <= 22 and z >= 44):
            continue
        if k <= 2.6:
            b = "polished_deepslate" if k <= 1.5 else mix(x, 0, z, KERB)
        elif k <= WALK:
            b = "polished_tuff" if k <= 3.6 else "polished_andesite" if WALK - 1 < k else mix(x, 0, z, WALKWAY)
        else:
            b = mix(x, 1, z, [("stone_bricks", 16), ("mossy_stone_bricks", 26), ("moss_block", 34), ("mossy_cobblestone", 24)])
        c.set(x, FLOOR, z, b)
        if k <= WALK:
            for y in range(FLOOR + 1, FLOOR + 6):
                c.set(x, y, z, 0)
    for x in range(MX - 22, MX + 23):
        for z in range(42, 79):
            zi, xi = g.ix(x, z)
            if d[zi, xi] <= 2.6 or (d[zi, xi] <= WALK and z < 44):
                continue
            dx = x - MX
            c.set(x, FLOOR, z, "polished_andesite" if abs(dx) == 22 or z == 78 else "polished_diorite" if abs(dx) <= 1 and z < 52
                  else mix(x, 0, z, PAVE))
            for y in range(FLOOR + 1, FLOOR + 6):
                c.set(x, y, z, 0)
    for x, z in PIT.spaced(d, g, 2.0, 11):                              # spirit crystal inlays in the kerb
        c.set(x, FLOOR, z, "amethyst_block")
    for x in range(MX - 1, MX + 2):                                     # the way in, from the court to the edge
        for z in range(38, 44):
            if d[g.ix(x, z)] > 1.5:
                c.set(x, FLOOR, z, "polished_diorite")


def stairs(c) -> None:
    """Grand stair on the axis up both north terraces; side stairs up to the east and west terraces."""
    for k in range(T1):                                           # walk -> first terrace, z -61 .. -67
        z, y = -44 + NS - k, FLOOR + 1 + k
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
    for k in range(T2 - T1):                                      # first -> second terrace, z -78 .. -84
        z, y = -61 + NS - k, FLOOR + T1 + 1 + k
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
        for z in range(-60 + NS, -50 + NS):
            c.set(x, FLOOR + T1, z, "dark_prismarine" if abs(x - MX) <= 1 else mix(x, 0, z, PAVE))
        for z in range(-90 + NS, -67 + NS):
            if abs(x - MX) <= 1:
                c.set(x, FLOOR + T2, z, "dark_prismarine")
    for sx in (-1, 1):                                            # side stairs, dx 68..74
        for k in range(T1):
            x, y = MX + sx * (57 + ES + k), FLOOR + 1 + k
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


def structures(c, g, T, d) -> None:
    def terrace_region(x, z):
        built = any(x1 - 1 <= x <= x2 + 1 and z1 - 1 <= z <= z2 + 1 for x1, z1, x2, z2, _ in TERRACES)
        stair2 = abs(x - MX) <= 6 and -68 + NS <= z <= -60 + NS
        return built and d[g.ix(x, z)] > WALK and not bool(in_stair(x, z)) and not stair2
    kit.retaining(c, g, T, terrace_region)
    stairs(c)
    parts.pagoda(c.frame(MX, FLOOR + T2 + 1, -84 + NS), tiers=7, w0=9)
    parts.wing_hall(c.frame(MX - 84 - ES, FLOOR + T1 + 1, 0, 1))
    parts.wing_hall(c.frame(MX + 84 + ES, FLOOR + T1 + 1, 0, 3))
    # the fixed pieces
    stands.afk_mine(c.frame(MX, FLOOR, 63))
    stands.ore(c.frame(MX + 5, FLOOR, 46))
    stands.rings(c.frame(MX - 5, FLOOR, 46, 2))
    stands.forge(c.frame(MX - 5, FLOOR, 51, 2))
    parts.paifang(c.frame(MX, FLOOR + 1, 82))
    for z in range(54, 78, 8):
        for x in (MX - 20, MX + 20):
            parts.stone_lantern(c.frame(0, FLOOR + 1, 0), x, z)

    def lamp(x, z):
        return not in_stair(x, z) and abs(z) > 8 and not (abs(x - MX) < 14 and (z > 30 or z < -40))
    for x, z in PIT.spaced(d, g, WALK - 1.5, 19, keep=lamp):
        if int(T[g.ix(x, z)]) == FLOOR:
            parts.stone_lantern(c.frame(0, FLOOR + 1, 0), x, z)
    for k, (x, z, h) in enumerate(CRYSTALS):
        veg.crystal_cluster(c, x, int(T[g.ix(x, z)]) + 1, z, h, seed=40 + k)


def planting(c, g, top, mask, flat, edge, noise, d) -> None:
    T = np.floor(top).astype(int)

    def ground(x, z):
        zi, xi = g.ix(x, z)
        return int(T[zi, xi])

    for k, (x, z, h) in enumerate([(MX - 40, -77, 20), (MX + 42, -78, 22), (MX - 38, 62, 22), (MX + 40, 72, 20),
                                   (MX - 78, 62, 18), (MX + 88, 58, 19), (MX - 106, 40, 17), (MX + 108, -38, 18)]):
        veg.blossom_tree(c, x, ground(x, z) + 1, z, height=h, spread=h * 0.5, pad=h * 0.3, seed=300 + k, trunk=1.5)

    def keep_out(x, z):
        return d[g.ix(x, z)] < WALL + 4 or (abs(x - MX) < 36 and 30 < z < 84)
    kit.scatter_pines(c, g, top, mask, flat, edge, seed=305, count=150, keep_out=keep_out)
    rng = random.Random(306)
    for k, (x, z) in enumerate([(MX - 34, 88), (MX + 36, 90), (MX - 70, 84), (MX + 72, 86)]):
        veg.bamboo(c, x, ground(x, z), z, seed=310 + k, count=14, radius=4)
    for k in range(110):
        x, z = MX + rng.randint(-120, 120), rng.randint(-100, 120)
        zi, xi = g.ix(x, z)
        if mask[zi, xi] and flat[zi, xi] < 0.3 and d[zi, xi] > WALL and edge[zi, xi] > 4 and terrain.slope(top)[zi, xi] < 1.5:
            y = int(T[zi, xi])
            if rng.random() < 0.5:
                veg.shrub(c, x, y + 1, z, seed=k, leaves=rng.choice(["azalea_leaves", "flowering_azalea_leaves"]))
            else:
                veg.boulder(c, x, y, z, r=rng.uniform(1.4, 2.6), seed=k)


def no_stray_ore(c, d, g: Grid) -> None:
    """Inside the region box only the ore body may be plain stone."""
    x1, z1, x2, z2 = PIT.box
    box = c.a[PIT_Y1 - c.y0:FLOOR + 1 - c.y0, z1 - c.z0:z2 + 1 - c.z0, x1 - c.x0:x2 + 1 - c.x0]
    out = d[z1 - g.z0:z2 + 1 - g.z0, x1 - g.x0:x2 + 1 - g.x0] > 0
    box[(box == bid("stone")) & out[None]] = bid("tuff")


def build() -> Canvas:
    g = Grid(MX - 188, -216, 376, 400)
    c = Canvas(MX - 188, 16, -216, 376, 240, 400)
    top, bottom, mask, edge, flat, noise, shade, d = landform(g)
    T = np.floor(top).astype(int)
    terrain.fill(c, g, top, bottom, mask, band_warp=noise[1], seed=203, deep_below=62, shade=shade,
                 protect=flat > 0.02, moss=g.fbm(26, 3, 291))
    terrain.dress_cliffs(c, g, top, mask, FLOOR + 5, seed=208, moss=noise[2])
    pit(c, g, d)
    paving(c, g, d, top)
    structures(c, g, T, d)
    for px, pz, pr in POOLS:
        kit.pool(c, g, T, px, pz, pr, level=FLOOR + T1)
    for fx, fz, fr, fh, way in FALLS:
        kit.waterfall(c, g, T, fx, fz, fh - T1, way, base=FLOOR + T1)
    planting(c, g, top, mask, flat, edge, noise, d)
    kit.ground_cover(c, g, top, mask, noise[1], seed=277)
    kit.sky_lanterns(c, MX, -6, 46, seed=209, r0=20, r1=96, y0=FLOOR + 20, y1=FLOOR + 50)
    for x, y, z, r in ((MX - 30, FLOOR + 30, 58, 3), (MX + 30, FLOOR + 32, 58, 3), (MX - 62, FLOOR + 36, -50, 3),
                       (MX + 62, FLOOR + 38, -50, 3)):
        veg.great_lantern(c, x, y, z, r)
    no_stray_ore(c, d, g)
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
