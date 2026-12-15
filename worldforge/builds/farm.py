"""The farm island: the Heavenly Cultivation Gardens.

FIXED BY THE GAME (never move; see docs/world/WORLD_REPLACEMENT.md)
  field         FIELD (below), flat: rooted dirt at y=100 with the crop block (short grass) at y=101
  plaza         at the centre with the fountain; warp (-599.5, 101, 6.5); NPC stand (-595, 3)
  farm region   x -716..-484, z -116..116 at y=101: inside it short grass, moss carpet, hay and packed mud are
                crops to the plugin, so none of them is used as decoration there, and FIELD must stay inside it
  AFK court     the 11x11 mat centred on (-724, 0), anvil (-724, -7) facing south, warp (-715.5, 0.5)

MASTERPLAN (d = blocks outside the field's outline)
  The field is one huge flat floor with an irregular, lobed outline, like paddies that grew along a valley. Winding
  paths (PATHS) divide it into a few massive patches of different shapes. Everything around follows the outline:
  d 0..1.6 flowering hedge; 2..6.4 irrigation canal with a stone kerb and four bridges; to 13.5 the promenade; from
  14 five rice terraces, 3 high and 6 deep, flooded on every other level; beyond them the peaks. North, on the axis,
  the Hall of Abundant Harvest (round, triple-eaved, on a round marble terrace) is the landmark; pavilions on the
  east and south terraces end the other axes; the AFK court lies in a gap of the western terraces.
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
from wf.shape import Shape  # noqa: E402
from wf.terrain import Grid  # noqa: E402
import kit  # noqa: E402
import parts  # noqa: E402
import stands  # noqa: E402
from kit import FLOOR, PAVE, rect_mask, disc_mask  # noqa: E402

FX, FZ = -600, 0
FIELD = Shape(FX, FZ, {0: 92, 12: 90, 26: 99, 40: 113, 50: 107, 62: 89, 76: 86, 90: 93, 104: 108, 118: 128, 132: 146,
                       144: 138, 156: 108, 168: 90, 180: 90, 194: 93, 206: 108, 216: 117, 226: 109, 240: 92, 254: 88,
                       270: 88, 284: 96, 298: 120, 312: 142, 324: 140, 336: 112, 348: 94}, wobble=1.8, seed=5)
PLAZA_R = 9.5
HALL = (FX, -140)
STEP_H, STEP_D, TERRACE_D0, LEVELS = 3, 6, 14, 5
PEAKS = [
    (FX - 30, -180, 30, 96, 3.4), (FX + 44, -174, 28, 84, 3.2), (FX - 80, -166, 26, 74, 3.0), (FX + 92, -162, 26, 68, 3.0),
    (FX + 162, -54, 26, 60, 2.8), (FX + 160, 36, 26, 52, 2.8), (FX + 134, 134, 24, 56, 2.8), (FX + 148, -112, 22, 50, 2.8),
    (FX + 24, 166, 26, 44, 2.6), (FX - 60, 168, 26, 58, 2.8), (FX - 160, 62, 24, 50, 2.8), (FX - 162, -58, 26, 62, 3.0),
]


def in_region(x, z) -> bool:
    return -716 <= x <= -484 and -116 <= z <= 116


def landform(g: Grid):
    n_big, n_mid, n_small = g.fbm(90, 4, 411), g.fbm(34, 3, 412), g.fbm(12, 3, 413)
    d = FIELD.distance(g)
    edge, mask = kit.outline(g, FX, FZ, 190, seed=421, wobble=0.14)
    edge = np.maximum(edge, 58 + (n_mid - 0.5) * 8 - d)                  # the lobes always keep their terraces
    edge = np.minimum(edge, np.minimum(np.minimum(g.X - g.x0, g.x0 + g.sx - 1 - g.X), np.minimum(g.Z - g.z0, g.z0 + g.sz - 1 - g.Z)) - 4)
    mask = edge > 0
    r_eff = d + (g.fbm(40, 3, 431) - 0.5) * 9 * np.clip((d - TERRACE_D0) / 10, 0, 1)
    level = np.clip(np.floor((r_eff - TERRACE_D0) / STEP_D) + 1, 0, LEVELS)
    X, Z = g.X, g.Z
    # the hall's round site and the AFK court are cut into the terraces, which step up around them
    d_site = g.dist(*HALL) - 31
    cx = np.maximum(np.maximum((FX - 138) - X, X - (FX - 104)), 0)
    cz = np.maximum(np.abs(Z) - 13, 0)
    d_court = np.sqrt(cx * cx + cz * cz)
    wob = (g.fbm(30, 2, 433) - 0.5) * 3
    for dd in (d_site, d_court):
        level = np.minimum(level, np.clip(np.ceil((dd + wob * (dd > 2)) / 5.0), 0, LEVELS))
    site, court = d_site <= 0, d_court <= 0
    top = FLOOR + level * STEP_H
    m, shade = kit.mountains(g, PEAKS, seed=430)
    near = np.minimum(np.clip((d_site - 22) / 12, 0, 1), np.clip((d_court - 22) / 12, 0, 1))
    top = np.maximum(top, FLOOR + m * np.clip((d - 34) / 14, 0, 1) * near)
    flat = np.maximum((d < TERRACE_D0 - 1), site | court).astype(np.float32)
    lvl = level
    top = top - terrain.smoothstep(1.0 - edge / 10.0) * 3.0 * (1 - flat) * (d > 46)
    bottom = terrain.underside(g, edge, FLOOR, 86, seed=405)
    return top, bottom, mask, edge, flat, (n_big, n_mid, n_small), shade, lvl, r_eff, d


def _spline(pts: list, closed: bool) -> list[tuple[float, float]]:
    """Catmull-Rom through the points, sampled about every third of a block."""
    n = len(pts)
    out = []
    for i in range(n if closed else n - 1):
        p = [pts[(i + k) % n] if closed else pts[min(max(i + k, 0), n - 1)] for k in (-1, 0, 1, 2)]
        m = int(math.dist(p[1], p[2]) * 3) + 1
        for s in range(m + 1):
            u = s / m
            out.append(tuple(0.5 * (2 * p[1][k] + (p[2][k] - p[0][k]) * u + (2 * p[0][k] - 5 * p[1][k] + 4 * p[2][k] - p[3][k]) * u * u
                                    + (3 * p[1][k] - p[0][k] - 3 * p[2][k] + p[3][k]) * u ** 3) for k in (0, 1)))
    return out


# the winding paths (dx, dz from the plaza); the four main ones run from the plaza to the four bridges
PATHS = [
    ([(0, -8), (0, -24), (5, -46), (-4, -68), (0, -82), (0, -90)], False),
    ([(8, 0), (26, 0), (46, 8), (68, -5), (84, 0), (94, 0)], False),
    ([(0, 8), (0, 24), (-7, 44), (5, 66), (0, 82), (0, 95)], False),
    ([(-8, 0), (-24, 0), (-46, -7), (-66, 6), (-82, 0), (-92, 0)], False),
    ([(52, 6), (68, 42), (32, 62), (-4, 52), (-54, 82), (-88, 50), (-50, -6), (-66, -50), (-34, -64), (3, -52), (58, -80),
      (88, -44)], True),
]


def path_mask() -> np.ndarray:
    """Field-local mask (index [dz + 140, dx + 140]) of every block the paths cover."""
    m = np.zeros((281, 281), dtype=bool)
    for pts, closed in PATHS:
        for px, pz in _spline(pts, closed):
            for ix in range(int(px) - 2, int(px) + 3):
                for iz in range(int(pz) - 2, int(pz) + 3):
                    if math.hypot(ix - px, iz - pz) <= 1.55:
                        m[iz + 140, ix + 140] = True
    return m


def field(c, g: Grid, D) -> None:
    paths = path_mask()
    lamps = {(x, z) for x, z in FIELD.spaced(D, g, 10.5, 22) if abs(x - FX) > 5 and abs(z - FZ) > 5}
    for zi, xi in zip(*np.nonzero(D < TERRACE_D0 - 0.4)):
        x, z, d = g.x0 + int(xi), g.z0 + int(zi), float(D[zi, xi])
        dx, dz = x - FX, z - FZ
        for y in range(FLOOR + 1, FLOOR + 8):
            c.set(x, y, z, 0)
        axis = abs(dx) <= 1 or abs(dz) <= 1
        r = math.hypot(dx, dz)
        if r <= PLAZA_R:
            if r < 1.6:
                c.set(x, FLOOR - 1, z, "sea_lantern" if (dx, dz) == (0, 0) else "stone_bricks")
                c.set(x, FLOOR, z, "water")
            elif r < 2.6:
                c.set(x, FLOOR, z, "polished_andesite")
                c.set(x, FLOOR + 1, z, "stone_brick_wall")
            else:
                ring = int(round(r))
                c.set(x, FLOOR, z, "dark_prismarine" if ring == 4 else "polished_andesite" if ring >= 9 else mix(x, 0, z, PAVE))
        elif d <= 0:
            if paths[dz + 140, dx + 140]:
                c.set(x, FLOOR, z, "dirt_path")
            else:
                c.set(x, FLOOR, z, "rooted_dirt")
                c.set(x, FLOOR + 1, z, "short_grass")
        elif d < 1.9:
            c.set(x, FLOOR, z, "dirt_path" if axis else "grass_block")
            if not axis:
                c.set(x, FLOOR + 1, z, "flowering_azalea_leaves[persistent=true]" if (x * 7 + z * 3) % 10 < 3
                      else "azalea_leaves[persistent=true]")
        elif d < 2.9 or 6.4 <= d < 7.5:
            c.set(x, FLOOR, z, "polished_andesite")                         # canal kerbs
        elif d < 6.4:
            if abs(dx) <= 2 or abs(dz) <= 2:
                c.set(x, FLOOR, z, "stone_bricks" if axis else "polished_andesite")
                if not axis:
                    c.set(x, FLOOR + 1, z, "stone_brick_wall")
            else:
                c.set(x, FLOOR, z, "water")
                c.set(x, FLOOR - 1, z, "water")
                c.set(x, FLOOR - 2, z, mix(x, 0, z, [("clay", 50), ("gravel", 50)]))
                if (x * 5 + z * 11) % 17 == 0:
                    c.set(x, FLOOR + 1, z, "lily_pad")
        else:
            c.set(x, FLOOR, z, "polished_andesite" if d >= 12.6 else mix(x, 0, z, PAVE))
    for x, z in lamps:
        parts.stone_lantern(c.frame(0, FLOOR + 1, 0), x, z)
    stands.crop(c.frame(FX + 5, FLOOR, 3))


def terraces(c, g: Grid, top, lvl, r_eff, mask) -> None:
    """Rice terraces: a mossy retaining wall at the front of each level, flooded paddies on the odd levels, tea rows
    and flowers on the even ones."""
    T = np.floor(top).astype(int)
    rng = random.Random(440)
    for zi in range(1, g.sz - 1):
        for xi in range(1, g.sx - 1):
            L = int(lvl[zi, xi])
            if L <= 0 or not mask[zi, xi]:
                continue
            x, z = g.x0 + xi, g.z0 + zi
            t = int(T[zi, xi])
            if t != FLOOR + L * STEP_H:
                continue                                        # mountain above the terraces
            frac = (r_eff[zi, xi] - TERRACE_D0) - (L - 1) * STEP_D
            low = min(int(T[zi + 1, xi]), int(T[zi - 1, xi]), int(T[zi, xi + 1]), int(T[zi, xi - 1]))
            if t - low >= 2:                                    # the wall
                for y in range(low, t):
                    c.set(x, y, z, mix(x, y, z, [("mossy_stone_bricks", 45), ("stone_bricks", 30), ("mossy_cobblestone", 25)]))
                c.set(x, t, z, "moss_block" if rng.random() < 0.5 else "grass_block")
                continue
            if L == LEVELS:
                continue
            if L % 2 == 1 and frac >= 1.2:
                high = max(int(T[zi + 1, xi]), int(T[zi - 1, xi]), int(T[zi, xi + 1]), int(T[zi, xi - 1]))
                if high > t:                                    # keep a bank under the next wall
                    continue
                c.set(x, t - 1, z, "clay")
                c.set(x, t, z, "water")
                r = rng.random()
                if r < 0.05:
                    c.set(x, t + 1, z, "lily_pad")
            elif L % 2 == 0 and frac >= 1.2:
                row = int(r_eff[zi, xi]) % 2 == 0
                if row and rng.random() < 0.8:
                    c.set(x, t + 1, z, "azalea_leaves[persistent=true]" if rng.random() < 0.85 else "flowering_azalea_leaves[persistent=true]")
                elif rng.random() < 0.25:
                    c.set(x, t + 1, z, rng.choice(["fern", "pink_petals[flower_amount=3]", "allium", "oxeye_daisy"]))


def axis_foot(sx: int, sz: int) -> int:
    """How far from the plaza the first terrace stands on an axis."""
    return int(FIELD.radius(FX + sx * 50, FZ + sz * 50)) + TERRACE_D0


def axis_stair(c, sx: int, sz: int, levels: int) -> None:
    """A straight stair up the terraces on an axis (sx, sz = direction away from the field)."""
    facing = {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}[(sx, sz)]
    for k in range(levels * STEP_H):
        d = axis_foot(sx, sz) - 2 + k
        y = FLOOR + 1 + k
        for w in range(-3, 4):
            x, z = FX + sx * d + (w if sx == 0 else 0), FZ + sz * d + (w if sz == 0 else 0)
            if abs(w) == 3:
                for yy in range(FLOOR, y + 1):
                    c.set(x, yy, z, "polished_andesite")
                c.set(x, y + 1, z, "stone_brick_wall")
                continue
            c.set(x, y, z, ("dark_prismarine_stairs" if w == 0 else "stone_brick_stairs") + f"[facing={facing}]")
            for yy in range(FLOOR, y):
                c.set(x, yy, z, "stone_bricks")
            for yy in range(y + 1, y + 7):
                c.set(x, yy, z, 0)


def structures(c, g, T) -> None:
    parts.round_hall(c.frame(HALL[0], FLOOR + 1, HALL[1]))
    for x in range(FX - 3, FX + 4):                              # the approach from the north bridge
        for z in range(-112, 1 - axis_foot(0, -1)):
            c.set(x, FLOOR, z, "dark_prismarine" if abs(x - FX) <= 1 else "polished_andesite")
    # pavilions on the second terrace, east and south, at the head of their stairs
    for sx, sz, turns in ((1, 0, 3), (0, 1, 2)):
        axis_stair(c, sx, sz, 2)
        d = axis_foot(sx, sz) + 2 * STEP_H + 9
        px, pz = FX + sx * d, FZ + sz * d
        for x in range(px - 9, px + 10):
            for z in range(pz - 9, pz + 10):
                for y in range(FLOOR, FLOOR + 2 * STEP_H + 1):
                    c.set(x, y, z, mix(x, y, z, kit.MASONRY) if y < FLOOR + 2 * STEP_H else "polished_andesite")
                for y in range(FLOOR + 2 * STEP_H + 1, FLOOR + 2 * STEP_H + 30):
                    c.set(x, y, z, 0)
        parts.pavilion(c.frame(px, FLOOR + 2 * STEP_H + 1, pz, turns))
    # the AFK court in the western gap
    for x in range(FX - 138, FX - 103):
        for z in range(-13, 14):
            c.set(x, FLOOR, z, "polished_andesite" if abs(z) == 13 or x == FX - 138 else mix(x, 0, z, PAVE))
            for y in range(FLOOR + 1, FLOOR + 30):
                c.set(x, y, z, 0)
    stands.afk_farm(c.frame(FX - 124, FLOOR, 0))
    for sz in (-1, 1):
        for x in (FX - 135, FX - 110):
            c.set(x, FLOOR, sz * 11, "grass_block")
            veg.shrub(c, x, FLOOR + 1, sz * 11, seed=x, leaves="flowering_azalea_leaves")


def planting(c, g, top, mask, flat, edge, noise, D) -> None:
    T = np.floor(top).astype(int)

    def ground(x, z):
        zi, xi = g.ix(x, z)
        return int(T[zi, xi])

    def out_to(a, want):                                          # along the ray at angle a, `want` outside the field
        r = 60.0
        while r < 180 and D[g.ix(int(FX + math.cos(a) * r), int(FZ + math.sin(a) * r))] < want:
            r += 1
        return int(FX + math.cos(a) * r), int(FZ + math.sin(a) * r)

    rng = random.Random(450)
    for k in range(16):                                           # blossom trees on the top terrace
        a = math.tau * (k + 0.5) / 16
        x, z = out_to(a, TERRACE_D0 + LEVELS * STEP_D + 3)
        if math.hypot(x - HALL[0], z - HALL[1]) < 42 or (x < FX - 100 and abs(z) < 24):
            continue
        h = rng.randint(15, 22)
        veg.blossom_tree(c, x, ground(x, z) + 1, z, height=h, spread=h * 0.5, pad=h * 0.3, seed=460 + k, trunk=1.5)

    def keep_out(x, z):
        return D[g.ix(x, z)] < 50 or math.hypot(x - HALL[0], z - HALL[1]) < 40
    kit.scatter_pines(c, g, top, mask, flat, edge, seed=455, count=150, low_chance=1.0, keep_out=keep_out)
    for k in range(10):
        a = math.tau * k / 10 + 0.3
        x, z = out_to(a, 48)
        if math.hypot(x - HALL[0], z - HALL[1]) > 44 and not (x < FX - 100 and abs(z) < 24):
            veg.bamboo(c, x, ground(x, z), z, seed=470 + k, count=14, radius=4)


def build() -> Canvas:
    g = Grid(FX - 200, -200, 400, 400)
    c = Canvas(FX - 200, 16, -200, 400, 232, 400)
    top, bottom, mask, edge, flat, noise, shade, lvl, r_eff, D = landform(g)
    T = np.floor(top).astype(int)
    terrain.fill(c, g, top, bottom, mask, band_warp=noise[1], seed=403, deep_below=62, shade=shade,
                 protect=D < 46, moss=g.fbm(26, 3, 491))
    terrain.dress_cliffs(c, g, top, mask, FLOOR + 17, seed=408, moss=noise[2])
    terraces(c, g, top, lvl, r_eff, mask)
    field(c, g, D)
    structures(c, g, T)
    planting(c, g, top, mask, flat, edge, noise, D)
    kit.ground_cover(c, g, top, mask, noise[1], seed=477, no_short_grass=in_region)
    kit.sky_lanterns(c, FX, FZ, 60, seed=409, r0=30, r1=120, y0=FLOOR + 24, y1=FLOOR + 56)
    for x, y, z, r in ((FX - 34, FLOOR + 40, -108, 3), (FX + 34, FLOOR + 42, -108, 3)):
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
    render.plan(c, out / "farm_plan.png", scale=2)
    if "--world" in sys.argv:
        anvil.write_region_dir([c], ROOT / "run" / "worldlab" / "bench_farm" / "region")
    print(f"done {time.time() - t0:.0f}s")
