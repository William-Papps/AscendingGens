"""Shared island kit: what every sect island is made from (outline, mountains, falls, planting, containment) and the
functional pieces the plugin expects at fixed places (NPC pedestals, AFK pads, the Pet Egg podium).

Coordinates are world coordinates; FLOOR is the walking surface (blocks at y=100, players stand at y=101).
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
from wf.blocks import bid  # noqa: E402
from wf.terrain import Grid, peak, smoothstep, terrace  # noqa: E402

FLOOR = 100
CEILING = 200
PAVE = [("stone_bricks", 62), ("andesite", 16), ("cracked_stone_bricks", 10), ("mossy_stone_bricks", 12)]
MASONRY = [("stone_bricks", 58), ("andesite", 14), ("mossy_stone_bricks", 16), ("cracked_stone_bricks", 12)]


# ------------------------------------------------------------------ masks
def rect_mask(g: Grid, x1, z1, x2, z2, feather: float) -> np.ndarray:
    dx = np.maximum(np.maximum(x1 - g.X, g.X - x2), 0)
    dz = np.maximum(np.maximum(z1 - g.Z, g.Z - z2), 0)
    return 1.0 - smoothstep(np.sqrt(dx * dx + dz * dz) / feather)


def disc_mask(g: Grid, cx, cz, r, feather: float) -> np.ndarray:
    return 1.0 - smoothstep((g.dist(cx, cz) - r) / feather)


def outline(g: Grid, cx: float, cz: float, radius: float, seed: int, wobble: float = 0.34):
    """A lobed island outline: (edge distance inside the outline, mask)."""
    ang = np.arctan2(g.Z - cz, g.X - cx)
    lobes = g.fbm(1.0, 3, seed, X=np.cos(ang) * 1.6 + 5, Z=np.sin(ang) * 1.6 + 5)
    R = radius * (1.0 - wobble / 2 + wobble * lobes)
    edge = R - g.dist(cx, cz)
    return edge, edge > 0


def mountains(g: Grid, peaks: list, seed: int, cell: float = 12.0, step: float = 9.0):
    """peaks: [(x, z, radius, height, sharpness)] -> (height above the floor, joint shade). Each peak gets a
    lower companion spur; the massif is then broken into a bundle of pillars with joints and given ledges."""
    n_mid, n_small = g.fbm(34, 3, seed + 12), g.fbm(12, 3, seed + 13)
    m = g.zeros()
    for k, (px, pz, pr, ph, sharp) in enumerate(peaks):
        m = np.maximum(m, peak(g, px, pz, pr, ph, sharp, warp=g.fbm(22, 3, seed + 40 + k)))
        a = k * 2.4 + seed
        m = np.maximum(m, peak(g, px + math.cos(a) * pr * 0.8, pz + math.sin(a) * pr * 0.8, pr * 0.55, ph * 0.55,
                               sharp, warp=g.fbm(16, 2, seed + 80 + k)))
    cv, cb = terrain.cells(g, cell, seed=seed + 3)
    hi = np.clip((m - 10) / 14, 0, 1)
    m = m * (1 - hi * 0.30 * (1 - cv)) - hi * np.clip(1.6 - cb, 0, 1.6) * 3.0
    m = terrace(m, step, 0.6, warp=n_mid, amount=3.0) + (n_small - 0.5) * 2.2 * np.clip(m / 8, 0, 1)
    shade = hi * np.clip(1.0 - cb / 2.6, 0, 1)
    return m, shade


# ------------------------------------------------------------------ water
def pool(c, g: Grid, T: np.ndarray, px: int, pz: int, pr: float, level: int = FLOOR, lilies: bool = True) -> None:
    """Fills a basin that the landform already dug (its bed is below `level`): water up to level-1."""
    W = bid("water")
    for x in range(int(px - pr) - 1, int(px + pr) + 2):
        for z in range(int(pz - pr) - 1, int(pz + pr) + 2):
            zi, xi = g.ix(x, z)
            t = int(T[zi, xi])
            if math.hypot(x - px, z - pz) <= pr and t < level:
                for y in range(t + 1, level):
                    c.set(x, y, z, W)
                c.set(x, t, z, mix(x, 0, z, [("gravel", 40), ("stone", 30), ("clay", 30)]))
                if lilies and c.get(x, level, z) == 0 and (x * 7 + z * 13) % 23 == 0:
                    c.set(x, level, z, "lily_pad")


def dig_pool(g: Grid, top: np.ndarray, px, pz, pr, level: float = FLOOR, depth: float = 3.5) -> np.ndarray:
    d = g.dist(px, pz) / pr
    return np.where(d < 1, np.minimum(top, level - 1 - depth * (1 - d * d)), top)


def waterfall(c, g: Grid, T: np.ndarray, fx: int, fz: int, fh: float, direction, base: int = FLOOR, half: int = 2) -> None:
    """A fall from the rock buttress at (fx, fz) (about fh above `base`) toward `direction` (unit vector), down
    to a pool whose surface is at base-1. Written in its settled state: a banked source channel on top, one
    flowing block over the lip and falling water below, so a fluid update changes nothing."""
    W = bid("water")
    ux, uz = direction
    n = math.hypot(ux, uz)
    ux, uz = ux / n, uz / n
    px_, pz_ = -uz, ux

    def t(x, z):
        zi, xi = g.ix(x, z)
        return int(T[zi, xi])

    def at(k, w):
        return int(round(fx + ux * k + px_ * w)), int(round(fz + uz * k + pz_ * w))

    lips = []
    for w in (-1, 0, 1):
        k = 0
        while t(*at(k, w)) > base + fh * 0.55 and k < 60:
            k += 1
        lips.append(k)
    k0 = min(lips) - 1
    L = min(t(*at(k0 - b, w)) for w in range(-half, half + 1) for b in range(0, 4)) - 1
    for w in range(-half - 1, half + 2):
        for b in range(-1, 5):
            x, z = at(k0 - b, w)
            if abs(w) == half + 1 or b == 4:
                if c.get(x, L, z) in (0, W) and b >= 0:
                    c.set(x, L, z, "stone")
                continue
            if b < 0:
                continue
            for y in range(L + 1, L + 12):
                c.set(x, y, z, 0)
            c.set(x, L, z, W)
            if c.get(x, L - 1, z) == 0:
                c.set(x, L - 1, z, "stone")
    for w in range(-half - 1, half + 2):
        for b in (1, 2, 3):
            x, z = at(k0 + b, w)
            if abs(w) == half + 1 and b < 3:
                continue
            for y in range(base - 1, L + 12):
                c.set(x, y, z, 0)
            if b == 1 and abs(w) <= half:
                c.set(x, L, z, "water[level=1]")
                for y in range(base, L):
                    c.set(x, y, z, "water[level=8]")
            for y in range(min(t(x, z), base - 2) + 1, base):
                c.set(x, y, z, W)
            if c.get(x, base - 2, z) in (0, W) and t(x, z) >= base - 2:
                c.set(x, base - 2, z, "stone")


# ------------------------------------------------------------------ planting
def scatter_pines(c, g: Grid, top, mask, flat, edge, seed: int = 5, count: int = 170, low_chance: float = 0.16,
                  keep_out=None) -> list:
    T = np.floor(top).astype(int)
    sl = terrain.slope(top)
    rng = random.Random(seed)
    placed = []
    for _ in range(6000):
        x, z = rng.randint(g.x0 + 8, g.x0 + g.sx - 9), rng.randint(g.z0 + 8, g.z0 + g.sz - 9)
        zi, xi = g.ix(x, z)
        if not mask[zi, xi] or flat[zi, xi] > 0.05 or sl[zi, xi] > 1.2 or edge[zi, xi] < 5:
            continue
        y = int(T[zi, xi])
        high = y > FLOOR + 6
        if not high and rng.random() > low_chance:
            continue
        if any((x - px) ** 2 + (z - pz) ** 2 < (36 if high else 90) for px, pz in placed):
            continue
        if keep_out and keep_out(x, z):
            continue
        if c.get(x, y, z) != bid("grass_block") and c.get(x, y, z) != bid("moss_block"):
            continue
        placed.append((x, z))
        if y > FLOOR + 40 or (high and rng.random() < 0.45):
            veg.cliff_pine(c, x, y + 1, z, height=rng.randint(7, 12), seed=len(placed) + seed)
        else:
            veg.pine(c, x, y + 1, z, height=rng.randint(10, 16) if high else rng.randint(15, 26),
                     seed=len(placed) + seed, width=rng.uniform(0.85, 1.1))
        if len(placed) > count:
            break
    return placed


def ground_cover(c, g: Grid, top, mask, drift, seed: int = 77, no_short_grass=None) -> None:
    """Flowers, petals and grass on open lawn. no_short_grass(x, z): where short grass, moss carpet and the
    other blocks the farm treats as crops must not be planted."""
    rng = random.Random(seed)
    grass = bid("grass_block")
    T = np.floor(top).astype(int)
    for zi in range(g.sz):
        for xi in range(g.sx):
            if not mask[zi, xi]:
                continue
            x, z, y = g.x0 + xi, g.z0 + zi, int(T[zi, xi])
            if c.get(x, y, z) != grass or c.get(x, y + 1, z) != 0:
                continue
            r = rng.random()
            d = drift[zi, xi]
            safe = not (no_short_grass and no_short_grass(x, z))
            if d > 0.62 and r < 0.5:
                c.set(x, y + 1, z, rng.choice(["pink_petals[flower_amount=3]", "pink_petals[flower_amount=4]",
                                               "allium", "azure_bluet", "pink_petals[flower_amount=2]"]))
            elif d < 0.36 and r < 0.3:
                c.set(x, y + 1, z, rng.choice(["fern", "short_grass", "short_grass", "moss_carpet"]) if safe else "fern")
            elif r < 0.2:
                c.set(x, y + 1, z, "short_grass" if safe else rng.choice(["fern", "pink_petals[flower_amount=2]"]))
            elif r < 0.215:
                c.set(x, y + 1, z, rng.choice(["oxeye_daisy", "lily_of_the_valley", "allium"]))


def sky_lanterns(c, cx: int, cz: int, count: int, seed: int, r0: float = 8, r1: float = 70, y0: int = FLOOR + 16,
                 y1: int = FLOOR + 46) -> None:
    rng = random.Random(seed)
    for k in range(count):
        a, r = rng.uniform(0, math.tau), rng.uniform(r0, r1)
        veg.sky_lantern(c, cx + int(math.cos(a) * r), rng.randint(y0, y1), cz + int(math.sin(a) * r), big=k % 9 == 0)


# ------------------------------------------------------------------ containment
def _erode(m: np.ndarray, times: int) -> np.ndarray:
    for _ in range(times):
        r = m.copy()
        r[0, :] = r[-1, :] = r[:, 0] = r[:, -1] = False
        for dz in (-1, 0, 1):
            for dx in (-1, 0, 1):
                if dz or dx:
                    r[1:-1, 1:-1] &= m[1 + dz:m.shape[0] - 1 + dz, 1 + dx:m.shape[1] - 1 + dx]
        m = r
    return m


def contain(c, g: Grid, top, mask, edge=None, inner: int = 2, ceiling: int = CEILING) -> None:
    """Invisible walls just inside the island's rim (nobody can walk off a floating island) and the barrier
    ceiling the old world had. The rim is measured on the finished blocks (where there is ground under foot),
    not on the planned outline, so streams, carved rims and thin edges cannot leave a gap. Air becomes barrier,
    water becomes waterlogged barrier. `builds/check.py` proves the ring is closed."""
    B, BW, WATER = bid("barrier"), bid("barrier[waterlogged=true]"), bid("water")
    lo_g, hi_g = FLOOR - 30 - c.y0, FLOOR - c.y0
    slab = c.a[lo_g:hi_g]
    wet = np.isin(slab, [bid(f"water[level={k}]") for k in range(16)])
    ground = ((slab != 0) & ~wet).any(axis=0)
    ring = _erode(ground, inner) & ~_erode(ground, inner + 2)
    inside = _erode(ground, inner + 2)
    lo, hi = FLOOR - 12 - c.y0, min(c.sy, ceiling + 1 - c.y0)
    for zi, xi in zip(*np.nonzero(ring)):
        seg = c.a[lo:hi, zi, xi]
        seg[seg == 0] = B
        seg[seg == WATER] = BW                          # a stream through the ring: still water, but no way out
    if ceiling - c.y0 < c.sy:
        lid = c.a[ceiling - c.y0]
        lid[inside & (lid == 0)] = B


# ------------------------------------------------------------------ fixed functional pieces
def pedestal(c, x: int, z: int) -> None:
    """An NPC pedestal exactly as the plugin builds it: the NPC entity stands on the centre block."""
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            c.set(x + dx, FLOOR, z + dz, "polished_blackstone_bricks")
            for y in range(FLOOR + 1, FLOOR + 5):
                c.set(x + dx, y, z + dz, 0)
    c.set(x, FLOOR + 1, z, "polished_blackstone")


def afk_pad(c, x: int, z: int, anvil: tuple[int, int], anvil_facing: str, mine: bool) -> None:
    """An AFK pad as AfkZone.buildPad lays it out (the pad is the 11x11 carpet, the anvil opens the upgrade menu),
    in the sect's materials: a stone formation court with corner lantern posts."""
    for dx in range(-10, 11):
        for dz in range(-10, 11):
            d = max(abs(dx), abs(dz))
            for y in range(FLOOR + 1, FLOOR + 17):
                c.set(x + dx, y, z + dz, 0)
            b = "polished_blackstone_bricks" if d <= 5 else "dark_prismarine" if d == 6 else \
                "polished_andesite" if d in (7, 10) else mix(x + dx, 0, z + dz, PAVE)
            c.set(x + dx, FLOOR, z + dz, b)
    for dx in range(-5, 6):
        for dz in range(-5, 6):
            c.set(x + dx, FLOOR + 1, z + dz, "red_carpet")
    for sx in (-1, 1):
        for sz in (-1, 1):
            px, pz = x + sx * 6, z + sz * 6
            c.set(px, FLOOR + 1, pz, "polished_andesite")
            c.set(px, FLOOR + 2, pz, "stone_brick_wall")
            c.set(px, FLOOR + 3, pz, "stone_brick_wall")
            c.set(px, FLOOR + 4, pz, "soul_lantern[hanging=false]" if mine else "lantern[hanging=false]")
    c.set(x, FLOOR, z, "sea_lantern")
    ax, az = anvil
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            c.set(ax + dx, FLOOR, az + dz, "gilded_blackstone")
    c.set(ax, FLOOR + 1, az, f"anvil[facing={anvil_facing}]")


def egg_podium(c, x: int, y: int, z: int) -> None:
    """The Pet Egg podium, block for block as PetEggs.podium() builds it (egg-locations.yml says it exists)."""
    def stair(m, dx, dz):
        face = ("north" if dz > 0 else "south") if abs(dz) > abs(dx) else ("west" if dx > 0 else "east")
        return f"{m}[facing={face}]"
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            ax, az = abs(dx), abs(dz)
            for yy in range(y, y + 5):
                c.set(x + dx, yy, z + dz, 0)
            if ax == 2 and az == 2:
                c.set(x + dx, y, z + dz, "chiseled_polished_blackstone")
                c.set(x + dx, y + 1, z + dz, "polished_blackstone_wall")
                c.set(x + dx, y + 2, z + dz, "amethyst_cluster[facing=up]")
            elif ax == 2 or az == 2:
                c.set(x + dx, y, z + dz, stair("polished_blackstone_brick_stairs", dx, dz))
            else:
                c.set(x + dx, y, z + dz, "polished_blackstone_bricks")
                if ax == 1 and az == 1:
                    c.set(x + dx, y + 1, z + dz, "purpur_slab")
                elif ax == 1 or az == 1:
                    c.set(x + dx, y + 1, z + dz, stair("purpur_stairs", dx, dz))
                else:
                    c.set(x + dx, y + 1, z + dz, "crying_obsidian")


# ------------------------------------------------------------------ masonry
def retaining(c, g: Grid, T: np.ndarray, region, base: int = FLOOR, rail: str | None = "stone_brick_wall") -> None:
    """Turns every terrace face inside region(x, z) into masonry: where a column stands higher than a neighbour,
    the exposed face becomes stone courses with a polished cap, and the lip gets a low parapet."""
    for zi in range(1, g.sz - 1):
        for xi in range(1, g.sx - 1):
            x, z = g.x0 + xi, g.z0 + zi
            if not region(x, z):
                continue
            t = int(T[zi, xi])
            low = min(int(T[zi + 1, xi]), int(T[zi - 1, xi]), int(T[zi, xi + 1]), int(T[zi, xi - 1]))
            if t - low < 2:
                continue
            for y in range(max(low, base) , t):
                c.set(x, y, z, "dark_prismarine" if y == t - 1 and t - low >= 4 else
                      "polished_andesite" if (y - base) % 7 == 0 else mix(x, y, z, MASONRY))
            c.set(x, t, z, "polished_andesite")
            if rail and c.get(x, t + 1, z) == 0:
                c.set(x, t + 1, z, rail)
