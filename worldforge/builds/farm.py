"""The farm island: the Heavenly Cultivation Gardens.

FIXED BY THE GAME (never move; see docs/world/WORLD_REPLACEMENT.md)
  field         round, radius 98 about (-600, 0): rooted dirt at y=100 with the crop block (short grass) at y=101;
                paths on both axes (3 wide) and a ring path at radius 48..50
  plaza         radius 7.5 at the centre with the fountain; warp (-599.5, 101, 6.5); NPC pedestal (-595, 3)
  farm region   x -716..-484, z -116..116 at y=101: inside it short grass, moss carpet, hay and packed mud are
                crops to the plugin, so none of them is used as decoration there
  AFK pad       centre (-724, 0), 11x11 carpet, anvil (-724, -7) facing south, warp (-715.5, 0.5)

MASTERPLAN (r = distance from the field centre)
  The field is the floor of a round valley. r 98: flowering hedge; r 100..104: irrigation canal with a stone kerb
  and four bridges; r 104..111: promenade; r 112..142: five rice terraces, 3 high and 6 deep, flooded on every
  other level; beyond them the peaks. North, on the axis, the Hall of Abundant Harvest (round, triple-eaved, on a
  round marble terrace) is the landmark; pavilions on the east and south terraces end the other axes; the AFK
  court lies in a gap of the western terraces.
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
from wf.terrain import Grid  # noqa: E402
import kit  # noqa: E402
import parts  # noqa: E402
from kit import FLOOR, PAVE, rect_mask, disc_mask  # noqa: E402

FX, FZ = -600, 0
FIELD_R = 98.0
HALL = (FX, -140)
STEP_H, STEP_D, TERRACE_R0, LEVELS = 3, 6, 112, 5
PEAKS = [
    (FX - 30, -176, 30, 96, 3.4), (FX + 44, -170, 28, 84, 3.2), (FX - 86, -150, 26, 70, 3.0), (FX + 100, -138, 26, 66, 3.0),
    (FX + 160, -60, 26, 60, 2.8), (FX + 168, 40, 26, 52, 2.8), (FX + 120, 128, 26, 56, 2.8),
    (FX + 20, 172, 26, 44, 2.6), (FX - 80, 152, 26, 58, 2.8), (FX - 150, 84, 24, 50, 2.8), (FX - 156, -80, 26, 62, 3.0),
]


def in_region(x, z) -> bool:
    return -716 <= x <= -484 and -116 <= z <= 116


def landform(g: Grid):
    n_big, n_mid, n_small = g.fbm(90, 4, 411), g.fbm(34, 3, 412), g.fbm(12, 3, 413)
    edge, mask = kit.outline(g, FX, FZ, 178, seed=421, wobble=0.16)
    r = g.dist(FX, FZ)
    r_eff = r + (g.fbm(40, 3, 431) - 0.5) * 9 * np.clip((r - 112) / 10, 0, 1)
    level = np.clip(np.floor((r_eff - TERRACE_R0) / STEP_D) + 1, 0, LEVELS)
    X, Z = g.X, g.Z
    # the hall's round site and the AFK court are cut into the terraces, which step up around them
    d_site = g.dist(*HALL) - 31
    cx = np.maximum(np.maximum((FX - 138) - X, X - (FX - 104)), 0)
    cz = np.maximum(np.abs(Z) - 13, 0)
    d_court = np.sqrt(cx * cx + cz * cz)
    wob = (g.fbm(30, 2, 433) - 0.5) * 3
    for d in (d_site, d_court):
        level = np.minimum(level, np.clip(np.ceil((d + wob * (d > 2)) / 5.0), 0, LEVELS))
    site, court = d_site <= 0, d_court <= 0
    top = FLOOR + level * STEP_H
    m, shade = kit.mountains(g, PEAKS, seed=430)
    near = np.minimum(np.clip((d_site - 22) / 12, 0, 1), np.clip((d_court - 22) / 12, 0, 1))
    top = np.maximum(top, FLOOR + m * np.clip((r - 132) / 14, 0, 1) * near)
    flat = np.maximum((r < TERRACE_R0 - 1), site | court).astype(np.float32)
    lvl = level
    top = top - terrain.smoothstep(1.0 - edge / 10.0) * 3.0 * (1 - flat) * (r > 150)
    bottom = terrain.underside(g, edge, FLOOR, 86, seed=405)
    return top, bottom, mask, edge, flat, (n_big, n_mid, n_small), shade, lvl, r_eff


def field(c, g: Grid) -> None:
    for x in range(FX - 112, FX + 113):
        for z in range(-112, 113):
            dx, dz = x - FX, z - FZ
            r = math.hypot(dx, dz)
            if r > 111.5:
                continue
            for y in range(FLOOR + 1, FLOOR + 8):
                c.set(x, y, z, 0)
            axis = abs(dx) <= 1 or abs(dz) <= 1
            if r <= 7.5:
                if r < 1.6:
                    c.set(x, FLOOR - 1, z, "sea_lantern" if (dx, dz) == (0, 0) else "stone_bricks")
                    c.set(x, FLOOR, z, "water")
                elif r < 2.6:
                    c.set(x, FLOOR, z, "polished_andesite")
                    c.set(x, FLOOR + 1, z, "stone_brick_wall")
                else:
                    ring = int(round(r))
                    c.set(x, FLOOR, z, "dark_prismarine" if ring == 4 else "polished_andesite" if ring == 7 else mix(x, 0, z, PAVE))
            elif r < FIELD_R:
                if axis or 48 <= r < 50.6:
                    c.set(x, FLOOR, z, "dirt_path")
                else:
                    c.set(x, FLOOR, z, "rooted_dirt")
                    c.set(x, FLOOR + 1, z, "short_grass")
            elif r < FIELD_R + 1.6:
                c.set(x, FLOOR, z, "dirt_path" if axis else "grass_block")
                if not axis:
                    c.set(x, FLOOR + 1, z, "flowering_azalea_leaves[persistent=true]" if (x * 7 + z * 3) % 10 < 3
                          else "azalea_leaves[persistent=true]")
            elif r < 100.6 or 104.4 <= r < 105.5:
                c.set(x, FLOOR, z, "polished_andesite")                         # canal kerbs
            elif r < 104.4:
                if abs(dx) <= 2 or abs(dz) <= 2:
                    c.set(x, FLOOR, z, "stone_bricks" if (abs(dx) <= 1 or abs(dz) <= 1) else "polished_andesite")
                    if not (abs(dx) <= 1 or abs(dz) <= 1):
                        c.set(x, FLOOR + 1, z, "stone_brick_wall")
                else:
                    c.set(x, FLOOR, z, "water")
                    c.set(x, FLOOR - 1, z, "water")
                    c.set(x, FLOOR - 2, z, mix(x, 0, z, [("clay", 50), ("gravel", 50)]))
                    if (x * 5 + z * 11) % 17 == 0:
                        c.set(x, FLOOR + 1, z, "lily_pad")
            else:
                c.set(x, FLOOR, z, "polished_andesite" if r >= 110.4 else mix(x, 0, z, PAVE))
                a = math.atan2(dz, dx)
                if 107.3 <= r < 108.4 and (a % (math.tau / 32)) * r < 1.0 and not axis and abs(abs(dx) - abs(dz)) > 0:
                    parts.stone_lantern(c.frame(0, FLOOR + 1, 0), x, z)
    kit.pedestal(c, FX + 5, 3)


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
            frac = (r_eff[zi, xi] - TERRACE_R0) - (L - 1) * STEP_D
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
                dx, dz = x - FX, z - FZ
                a = math.atan2(dz, dx)
                row = int(r_eff[zi, xi]) % 2 == 0
                if row and rng.random() < 0.8:
                    c.set(x, t + 1, z, "azalea_leaves[persistent=true]" if rng.random() < 0.85 else "flowering_azalea_leaves[persistent=true]")
                elif rng.random() < 0.25:
                    c.set(x, t + 1, z, rng.choice(["fern", "pink_petals[flower_amount=3]", "allium", "oxeye_daisy"]))


def axis_stair(c, sx: int, sz: int, levels: int) -> None:
    """A straight stair up the terraces on an axis (sx, sz = direction away from the field)."""
    facing = {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}[(sx, sz)]
    for k in range(levels * STEP_H):
        d = TERRACE_R0 - 2 + k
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
        for z in range(-113, -110):
            c.set(x, FLOOR, z, "dark_prismarine" if abs(x - FX) <= 1 else "polished_andesite")
    # pavilions on the second terrace, east and south, at the head of their stairs
    for sx, sz, turns in ((1, 0, 3), (0, 1, 2)):
        axis_stair(c, sx, sz, 2)
        d = TERRACE_R0 + 2 * STEP_H + 9
        px, pz = FX + sx * d, FZ + sz * d
        for x in range(px - 9, px + 10):
            for z in range(pz - 9, pz + 10):
                for y in range(FLOOR, FLOOR + 2 * STEP_H + 1):
                    c.set(x, y, z, mix(x, y, z, kit.MASONRY) if y < FLOOR + 2 * STEP_H else "polished_andesite")
                for y in range(FLOOR + 2 * STEP_H + 1, FLOOR + 2 * STEP_H + 30):
                    c.set(x, y, z, 0)
        parts.pavilion(c.frame(px, FLOOR + 2 * STEP_H + 1, pz, turns))
    # the AFK court in the western gap
    kit.afk_pad(c, FX - 124, 0, (FX - 124, -7), "south", mine=False)
    for x in range(FX - 138, FX - 104):
        for z in range(-13, 14):
            if max(abs(x - (FX - 124)), abs(z)) > 10:
                c.set(x, FLOOR, z, "polished_andesite" if abs(z) == 13 or x == FX - 138 else mix(x, 0, z, PAVE))
                for y in range(FLOOR + 1, FLOOR + 20):
                    c.set(x, y, z, 0)
    parts.paifang(c.frame(FX - 107, FLOOR + 1, 0, 1))


def planting(c, g, top, mask, flat, edge, noise) -> None:
    T = np.floor(top).astype(int)

    def ground(x, z):
        zi, xi = g.ix(x, z)
        return int(T[zi, xi])

    rng = random.Random(450)
    for k in range(16):                                           # blossom trees on the top terrace
        a = math.tau * (k + 0.5) / 16
        d = TERRACE_R0 + LEVELS * STEP_D + 3
        x, z = int(FX + math.cos(a) * d), int(FZ + math.sin(a) * d)
        if math.hypot(x - HALL[0], z - HALL[1]) < 42 or (x < FX - 100 and abs(z) < 24):
            continue
        h = rng.randint(15, 22)
        veg.blossom_tree(c, x, ground(x, z) + 1, z, height=h, spread=h * 0.5, pad=h * 0.3, seed=460 + k, trunk=1.5)

    def keep_out(x, z):
        return math.hypot(x - FX, z - FZ) < 150 or math.hypot(x - HALL[0], z - HALL[1]) < 40
    kit.scatter_pines(c, g, top, mask, flat, edge, seed=455, count=150, low_chance=1.0, keep_out=keep_out)
    for k in range(10):
        a = math.tau * k / 10 + 0.3
        x, z = int(FX + math.cos(a) * 148), int(FZ + math.sin(a) * 148)
        if math.hypot(x - HALL[0], z - HALL[1]) > 44 and not (x < FX - 100 and abs(z) < 24):
            veg.bamboo(c, x, ground(x, z), z, seed=470 + k, count=14, radius=4)


def build() -> Canvas:
    g = Grid(FX - 188, -188, 376, 376)
    c = Canvas(FX - 188, 16, -188, 376, 232, 376)
    top, bottom, mask, edge, flat, noise, shade, lvl, r_eff = landform(g)
    T = np.floor(top).astype(int)
    terrain.fill(c, g, top, bottom, mask, band_warp=noise[1], seed=403, deep_below=62, shade=shade,
                 protect=g.dist(FX, FZ) < 146, moss=g.fbm(26, 3, 491))
    terrain.dress_cliffs(c, g, top, mask, FLOOR + 17, seed=408, moss=noise[2])
    terraces(c, g, top, lvl, r_eff, mask)
    field(c, g)
    structures(c, g, T)
    planting(c, g, top, mask, flat, edge, noise)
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
