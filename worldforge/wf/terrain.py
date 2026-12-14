"""Terrain as designed landforms, not a noise ring.

A landscape is composed from explicit features on 2D maps (numpy, indexed [z, x] in world coordinates):
a top height map, a bottom map (floating islands have an underside), a land mask and a material plan.
The designer places peaks, ridges, plateaus and basins; noise only roughens what was designed.

    g = Grid(x0, z0, sx, sz)
    n = g.fbm(scale=60, octaves=4, seed=1)          # 0..1 noise over the grid
    h = peak(g, cx, cz, radius, height, sharp=3)    # one karst pillar / mountain
    h = terrace(h, step=7, hard=0.7, warp=n)        # contour ledges (rock strata)
    fill(canvas, g, top, bottom, mask, rock=ROCK_BANDS, ...)
"""
from __future__ import annotations

import numpy as np

from .blocks import bid


class Grid:
    def __init__(self, x0: int, z0: int, sx: int, sz: int):
        self.x0, self.z0, self.sx, self.sz = x0, z0, sx, sz
        self.X, self.Z = np.meshgrid(np.arange(x0, x0 + sx, dtype=np.float32),
                                     np.arange(z0, z0 + sz, dtype=np.float32))

    def zeros(self, v: float = 0.0) -> np.ndarray:
        return np.full((self.sz, self.sx), v, dtype=np.float32)

    def noise(self, scale: float, seed: int = 0, X=None, Z=None) -> np.ndarray:
        """Smooth value noise, 0..1."""
        X = self.X if X is None else X
        Z = self.Z if Z is None else Z
        return _value_noise(X / scale, Z / scale, seed)

    def fbm(self, scale: float, octaves: int = 4, seed: int = 0, gain: float = 0.5, X=None, Z=None) -> np.ndarray:
        out = self.zeros()
        amp, total = 1.0, 0.0
        for o in range(octaves):
            out += amp * self.noise(scale / (2 ** o), seed + o * 101, X, Z)
            total += amp
            amp *= gain
        return out / total

    def ridged(self, scale: float, octaves: int = 4, seed: int = 0) -> np.ndarray:
        """Ridged noise: sharp crests, 0..1."""
        out = self.zeros()
        amp, total = 1.0, 0.0
        for o in range(octaves):
            n = 1.0 - np.abs(2.0 * self.noise(scale / (2 ** o), seed + o * 57) - 1.0)
            out += amp * n * n
            total += amp
            amp *= 0.5
        return out / total

    def dist(self, cx: float, cz: float) -> np.ndarray:
        return np.sqrt((self.X - cx) ** 2 + (self.Z - cz) ** 2)

    def ix(self, x: int, z: int) -> tuple[int, int]:
        return z - self.z0, x - self.x0


def _hash(ix: np.ndarray, iz: np.ndarray, seed: int) -> np.ndarray:
    h = (ix.astype(np.int64) * 374761393 + iz.astype(np.int64) * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF).astype(np.float32) / 65535.0


def _value_noise(x: np.ndarray, z: np.ndarray, seed: int) -> np.ndarray:
    x0, z0 = np.floor(x), np.floor(z)
    fx, fz = x - x0, z - z0
    fx = fx * fx * fx * (fx * (fx * 6 - 15) + 10)
    fz = fz * fz * fz * (fz * (fz * 6 - 15) + 10)
    ix, iz = x0.astype(np.int64), z0.astype(np.int64)
    a, b = _hash(ix, iz, seed), _hash(ix + 1, iz, seed)
    c, d = _hash(ix, iz + 1, seed), _hash(ix + 1, iz + 1, seed)
    return (a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz


def hash3(shape_y: int, g: Grid, seed: int = 0) -> np.ndarray:
    """Per-voxel 0..15 integers [y, z, x] for weighted material picks."""
    X = g.X.astype(np.int64)[None]
    Z = g.Z.astype(np.int64)[None]
    Y = np.arange(shape_y, dtype=np.int64)[:, None, None]
    h = (X * 73856093 ^ Y * 19349663 ^ Z * 83492791 ^ seed * 2654435761) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h >> 16) & 15).astype(np.uint8)


def smoothstep(t):
    t = np.clip(t, 0.0, 1.0)
    return t * t * (3 - 2 * t)


def peak(g: Grid, cx: float, cz: float, radius: float, height: float, sharp: float = 2.5, warp: np.ndarray | None = None,
         squash: tuple[float, float, float] | None = None) -> np.ndarray:
    """One mountain or pillar: height at the centre, falling to 0 at `radius`. sharp > 2 gives a flat top and
    steep flanks (karst pillar); sharp near 1 gives a cone. warp (0..1 noise) makes the outline irregular.
    squash = (angle_degrees, stretch_along, stretch_across) makes it an elongated ridge."""
    dx, dz = g.X - cx, g.Z - cz
    if squash:
        ang = np.deg2rad(squash[0])
        u = dx * np.cos(ang) + dz * np.sin(ang)
        v = -dx * np.sin(ang) + dz * np.cos(ang)
        r = np.sqrt((u / squash[1]) ** 2 + (v / squash[2]) ** 2)
    else:
        r = np.sqrt(dx * dx + dz * dz)
    if warp is not None:
        r = r * (0.72 + 0.56 * warp)
    t = np.clip(1.0 - r / radius, 0.0, 1.0)
    return height * (1.0 - (1.0 - t) ** sharp) if sharp >= 1 else height * t ** (1 / sharp)


def terrace(h: np.ndarray, step: float, hard: float = 0.7, warp: np.ndarray | None = None, amount: float = 3.0) -> np.ndarray:
    """Contour ledges: heights are pulled toward multiples of `step` (hard 0..1), the step lines wander with warp."""
    hw = h + (warp - 0.5) * amount * 2 if warp is not None else h
    k = np.floor(hw / step)
    f = hw / step - k
    f2 = smoothstep((f - 0.5) / max(1e-3, 1.0 - hard) + 0.5)
    out = (k + f2) * step
    return out - ((warp - 0.5) * amount * 2 if warp is not None else 0)


def blend_flat(h: np.ndarray, mask: np.ndarray, level: float) -> np.ndarray:
    """Pulls the height to `level` where mask is 1 (mask 0..1 blends)."""
    return h * (1 - mask) + level * mask


def slope(h: np.ndarray) -> np.ndarray:
    """Largest height difference to a 4-neighbour."""
    s = np.zeros_like(h)
    s[1:] = np.maximum(s[1:], np.abs(h[1:] - h[:-1]))
    s[:-1] = np.maximum(s[:-1], np.abs(h[1:] - h[:-1]))
    s[:, 1:] = np.maximum(s[:, 1:], np.abs(h[:, 1:] - h[:, :-1]))
    s[:, :-1] = np.maximum(s[:, :-1], np.abs(h[:, 1:] - h[:, :-1]))
    return s


def _lut(band: list) -> np.ndarray:
    """[(block, weight /16)] -> 16 ids."""
    ids = []
    for b, w in band:
        ids += [bid(b)] * w
    ids = (ids + [ids[-1]] * 16)[:16]
    return np.array(ids, dtype=np.uint16)


# Rock is painted by tone, dark to light, not by a per-block lottery: the tone of a voxel comes from its stratum,
# a coherent patch noise, a vertical streak, its height and whether it sits in a joint between pillars.
ROCK_RAMP = ["cobbled_deepslate", "deepslate", "tuff", "tuff", "cobblestone", "stone", "stone", "stone", "andesite",
             "andesite", "andesite", "diorite", "calcite"]
BAND_TONE = [0.0, 0.10, -0.12, 0.04, 0.20, -0.05, -0.18, 0.08, 0.26, -0.08, 0.02, -0.14]
ROCK_LIP = [("calcite", 9), ("diorite", 5), ("stone", 2)]


def cells(g: Grid, size: float, seed: int = 0):
    """Voronoi cells about `size` across: (random value 0..1 per cell, distance in blocks to the cell border).
    Used to break a mountain into a bundle of pillars with joints between them."""
    X, Z = g.X / size, g.Z / size
    ix, iz = np.floor(X).astype(np.int64), np.floor(Z).astype(np.int64)
    d1 = np.full(X.shape, 1e9, dtype=np.float32)
    d2 = np.full(X.shape, 1e9, dtype=np.float32)
    val = np.zeros(X.shape, dtype=np.float32)
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            cx, cz = ix + dx, iz + dz
            px = cx + 0.15 + 0.7 * _hash(cx, cz, seed)
            pz = cz + 0.15 + 0.7 * _hash(cx, cz, seed + 1)
            d = np.sqrt((X - px) ** 2 + (Z - pz) ** 2)
            v = _hash(cx, cz, seed + 2)
            closer = d < d1
            d2 = np.where(closer, d1, np.minimum(d2, d))
            val = np.where(closer, v, val)
            d1 = np.where(closer, d, d1)
    return val, (d2 - d1) * size


def fill(c, g: Grid, top: np.ndarray, bottom: np.ndarray, mask: np.ndarray, grass_slope: float = 1.6,
         band_height: float = 5.0, band_warp: np.ndarray | None = None, seed: int = 0, lip: bool = True,
         surface: str = "grass_block", deep_below: int | None = None, shade: np.ndarray | None = None,
         protect: np.ndarray | None = None, grooves: bool = True, tone: float = 0.5,
         moss: np.ndarray | None = None, moss_base: int = 100) -> None:
    """Writes the terrain into the canvas: rock between bottom and top where mask is set, painted by tone
    (strata, patches, streaks, height, joints), a grass skin on gentle ground, a pale lip under the grass at
    cliff edges, dark rock low on the underside. Where two strata meet, the cliff face is cut back one block,
    so the strata read as shadow lines. shade (0..1) darkens joints; protect marks columns that are never cut."""
    y0, sy = c.y0, c.sy
    ox, oz = g.x0 - c.x0, g.z0 - c.z0
    assert ox >= 0 and oz >= 0 and ox + g.sx <= c.sx and oz + g.sz <= c.sz
    view = c.a[:, oz:oz + g.sz, ox:ox + g.sx]
    T = np.floor(top).astype(np.int32)
    Bm = np.floor(bottom).astype(np.int32)
    ramp = np.array([bid(b) for b in ROCK_RAMP], dtype=np.uint16)
    lipl = _lut(ROCK_LIP)
    hv = hash3(sy, g, seed)
    warp = (band_warp - 0.5) * 12 if band_warp is not None else np.zeros_like(top)
    sl = slope(top)
    low = T.copy()
    low[1:] = np.minimum(low[1:], T[:-1]); low[:-1] = np.minimum(low[:-1], T[1:])
    low[:, 1:] = np.minimum(low[:, 1:], T[:, :-1]); low[:, :-1] = np.minimum(low[:, :-1], T[:, 1:])
    gentle = sl <= grass_slope
    streak = (g.noise(3.2, seed + 400) - 0.5) * 0.16 + (g.noise(9.0, seed + 401) - 0.5) * 0.12
    broken = g.noise(6.0, seed + 402)
    period = 6.0
    layers: dict[int, np.ndarray] = {}

    def patch(y: int) -> np.ndarray:
        k, f = int(y // period), (y % period) / period
        for kk in (k, k + 1):
            if kk not in layers:
                layers[kk] = g.fbm(11.0, 2, seed + 500 + kk * 7)
        if len(layers) > 6:
            for old in [q for q in layers if q < k - 1]:
                del layers[old]
        f = f * f * (3 - 2 * f)
        return layers[k] * (1 - f) + layers[k + 1] * f

    grass_id, dirt_id = bid(surface), bid("dirt")
    moss_id, mossy_id = bid("moss_block"), bid("mossy_cobblestone")
    for yi in range(sy):
        y = y0 + yi
        solid = mask & (y <= T) & (y >= Bm)
        if not solid.any():
            continue
        band = np.floor((y + warp) / band_height).astype(np.int64)
        v = tone + np.take(np.array(BAND_TONE, dtype=np.float32), band % len(BAND_TONE))
        v = v + (patch(y) - 0.5) * 0.5 + streak + (hv[yi].astype(np.float32) - 7.5) / 100.0
        v = v + np.clip((y - 100) / 130.0, -0.2, 1.0) * 0.14
        if shade is not None:
            v = v - shade * 0.34
        if deep_below is not None:
            v = v - np.clip((deep_below + 8 - y) / 26.0, 0.0, 1.0) * 0.42
        ids = ramp[np.clip((v * len(ROCK_RAMP)).astype(np.int64), 0, len(ROCK_RAMP) - 1)]
        if moss is not None:                               # damp faces: moss low on the cliffs and in wet patches
            wet = moss + np.clip((moss_base + 22 - y) / 30.0, 0.0, 1.0) * 0.30 + (hv[yi].astype(np.float32) - 7.5) / 50.0
            if shade is not None:
                wet = wet + shade * 0.12
            ids = np.where(wet > 0.80, moss_id, np.where(wet > 0.66, mossy_id, ids))
        depth = T - y
        if lip:
            lm = (depth >= 1) & (depth <= 2) & gentle & (y > low)
            ids = np.where(lm, lipl[hv[yi]], ids)
        ids = np.where((depth >= 1) & (depth <= 3) & gentle & ~((y > low) & lip), dirt_id, ids)
        ids = np.where((depth == 0) & gentle, grass_id, ids)
        if grooves:
            inner = solid.copy()
            inner[1:] &= solid[:-1]; inner[:-1] &= solid[1:]
            inner[:, 1:] &= solid[:, :-1]; inner[:, :-1] &= solid[:, 1:]
            inner[0] = inner[-1] = False
            inner[:, 0] = inner[:, -1] = False
            seam = np.floor((y + 1 + warp) / band_height).astype(np.int64) != band
            cut = solid & ~inner & seam & (depth >= 2) & (y - Bm >= 2) & (broken > 0.28)
            if protect is not None:
                cut &= ~protect
            solid = solid & ~cut
        layer = view[yi]
        layer[solid] = ids[solid]


def dress_cliffs(c, g: Grid, top: np.ndarray, mask: np.ndarray, y_min: int, seed: int = 0, vines: float = 0.16,
                 bushes: float = 0.07, moss: np.ndarray | None = None) -> None:
    """Growth on the mountains: vines hang over cliff lips, bushes sit on ledges, moss takes the damp tops."""
    import random
    rng = random.Random(seed)
    T = np.floor(top).astype(int)
    grass, moss_id = bid("grass_block"), bid("moss_block")
    side = {(1, 0): "west", (-1, 0): "east", (0, 1): "north", (0, -1): "south"}  # vine face toward the cliff
    leaves = ["azalea_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]",
              "azalea_leaves[persistent=true]", "spruce_leaves[persistent=true]"]
    for zi in range(1, g.sz - 1):
        for xi in range(1, g.sx - 1):
            if not mask[zi, xi]:
                continue
            y = int(T[zi, xi])
            if y < y_min:
                continue
            x, z = g.x0 + xi, g.z0 + zi
            if c.get(x, y, z) != grass:
                continue
            if moss is not None and moss[zi, xi] > 0.58:
                c.set(x, y, z, moss_id)
            r = rng.random()
            if r < bushes and c.get(x, y + 1, z) == 0:
                c.set(x, y + 1, z, rng.choice(leaves))
                if rng.random() < 0.4:
                    c.set(x, y + 2, z, rng.choice(leaves))
            for (dx, dz), face in side.items():
                ny = int(T[zi + dz, xi + dx])
                if y - ny < 4 or rng.random() > vines * 4:
                    continue
                nx, nz = x + dx, z + dz
                if rng.random() < 0.35 and c.get(nx, y, nz) == 0:
                    c.set(nx, y, nz, rng.choice(leaves))            # a tuft hanging over the lip
                    start = y - 1
                else:
                    start = y
                n = rng.randint(2, min(12, y - ny - 1))
                for k in range(n):
                    if c.get(nx, start - k, nz) != 0 or c.get(x, start - k, z) == 0:
                        break
                    c.set(nx, start - k, nz, f"vine[{face}=true]")


def underside(g: Grid, edge: np.ndarray, top_level: float, depth: float, seed: int = 0, lobes: float = 26.0) -> np.ndarray:
    """The bottom map of a floating island. edge = distance inside the island's outline (blocks).
    The belly hangs in lobes about half as deep as the island is wide, with stalactite spikes."""
    n = g.fbm(lobes, 3, seed)
    lob = g.ridged(lobes * 0.8, 2, seed + 9)
    spikes = np.clip(g.noise(7.0, seed + 31) - 0.62, 0, 1) * 55
    t = np.clip(edge / (depth * 1.1), 0.0, 1.0)
    belly = depth * (t ** 0.75) * (0.55 + 0.6 * n) + lob * depth * 0.35 * t + spikes * t
    return top_level - 3 - belly
