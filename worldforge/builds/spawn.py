"""The spawn island: the Celestial Sect on a floating mountain (benchmark scene, later the real spawn).

MASTERPLAN (world coordinates; the walking surface is y=100 blocks, players stand at y=101)

  Axis        arrival court at the origin -> domain portal (0, 30) -> forecourt (z 44..60) -> grand stair ->
              Hall of Ascension (centre 0, 96), the landmark, backed by the tallest peaks
  Fixed       spawn (0,101,0) looking +z; portal pad (0,30); mine pad (0,-60); farm pad (40,0); lake pad (-40,0)
  Background  karst peaks south of the hall (to y~195), lower shoulders east and west, a low open rim to the
              north so the arrival court looks out over the cloud sea
  Foreground  two great blossom trees frame the hall from the arrival point; lanterns float over the court
  Island      a lobed outline about 300 across; the underside hangs in dark stalactite lobes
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
from wf.canvas import Canvas  # noqa: E402
from wf.terrain import Grid, peak, smoothstep, terrace  # noqa: E402
import hall  # noqa: E402
import kit  # noqa: E402
import parts  # noqa: E402

FLOOR = 100
HALL = (0, 96)

# (cx, cz, radius, height, sharpness): the designed peaks
PEAKS = [
    (4, 168, 42, 78, 3.2), (-54, 150, 30, 74, 3.0), (58, 154, 32, 84, 3.4),      # the massif behind the hall
    (-40, 152, 16, 122, 4.4), (47, 160, 18, 138, 4.6), (-8, 186, 22, 96, 3.6),   # its pinnacles, off the axis
    (-98, 118, 30, 54, 2.8), (104, 112, 32, 62, 3.0),                            # shoulders
    (-128, 52, 26, 34, 2.4), (132, 44, 26, 40, 2.6),                             # east / west rim
    (-112, -34, 24, 26, 2.2), (118, -44, 22, 30, 2.4),
    (-64, -104, 20, 20, 2.0), (70, -110, 22, 24, 2.2),                           # the low northern gate posts
]
PONDS = [(-58, 112, 11), (60, 114, 10)]                  # (x, z, radius): the two pools at the foot of the falls
# (x, z, radius, height) of the rock buttress a fall drops from, and the unit direction it falls toward
FALLS = [(-56, 138, 17, 58, (-0.08, -1.0)), (58, 138, 15, 42, (0.08, -1.0))]
STREAMS = [[(-66, 106), (-92, 92), (-118, 96), (-146, 104)], [(68, 108), (96, 96), (122, 100), (150, 108)]]
TOWERS = [(-46, -27), (46, -27)]                        # bell and drum tower just inside the gate
WINGS = [(-64, 36, 1), (64, 36, 3)]                        # (x, z, turns): the side halls face the axis
PRECINCT = (-84, -44, 84, 72)                            # the walled inner court (x1, z1, x2, z2)
PADS = {"mine": (0, -60), "farm": (40, 0), "lake": (-40, 0)}


def rect_mask(g: Grid, x1, z1, x2, z2, feather: float) -> np.ndarray:
    dx = np.maximum(np.maximum(x1 - g.X, g.X - x2), 0)
    dz = np.maximum(np.maximum(z1 - g.Z, g.Z - z2), 0)
    return 1.0 - smoothstep(np.sqrt(dx * dx + dz * dz) / feather)


def landform(g: Grid):
    n_big, n_mid, n_small = g.fbm(90, 4, 11), g.fbm(34, 3, 12), g.fbm(12, 3, 13)
    # outline: a lobed disc centred a little south of the court
    cx, cz = 0.0, 18.0
    ang = np.arctan2(g.Z - cz, g.X - cx)
    lobes = g.fbm(1.0, 3, 21, X=np.cos(ang) * 1.6 + 5, Z=np.sin(ang) * 1.6 + 5)
    R = 150 * (0.80 + 0.34 * lobes)
    edge = R - g.dist(cx, cz)
    mask = edge > 0
    # gardens: gently rolling ground
    top = FLOOR + (n_big - 0.5) * 7 + (n_mid - 0.5) * 3
    # the mountains
    m = g.zeros()
    for k, (px, pz, pr, ph, sharp) in enumerate(PEAKS):
        w = g.fbm(22, 3, 40 + k)
        m = np.maximum(m, peak(g, px, pz, pr, ph, sharp, warp=w))
        # each main peak gets a lower companion spur
        a = k * 2.4
        m = np.maximum(m, peak(g, px + math.cos(a) * pr * 0.8, pz + math.sin(a) * pr * 0.8, pr * 0.55, ph * 0.55,
                               sharp, warp=g.fbm(16, 2, 80 + k)))
    for fx, fz, fr, fh, _ in FALLS:                       # the buttresses the waterfalls drop from
        m = np.maximum(m, peak(g, fx, fz, fr, fh, 7.0, warp=g.fbm(14, 2, 60 + fx)))
    # a mountain is a bundle of pillars: each Voronoi cell stands at its own height, with joints between
    cv, cb = terrain.cells(g, 12.0, seed=3)
    hi = np.clip((m - 10) / 14, 0, 1)
    m = m * (1 - hi * 0.30 * (1 - cv)) - hi * np.clip(1.6 - cb, 0, 1.6) * 3.0
    m = terrace(m, 9.0, 0.6, warp=n_mid, amount=3.0) + (n_small - 0.5) * 2.2 * np.clip(m / 8, 0, 1)
    shade = hi * np.clip(1.0 - cb / 2.6, 0, 1)
    top = np.maximum(top, FLOOR + m)
    # the designed flats
    flat = np.zeros_like(top)
    flat = np.maximum(flat, 1.0 - smoothstep((g.dist(0, 0) - 26) / 10))             # arrival court
    flat = np.maximum(flat, rect_mask(g, -9, -70, 9, 60, 8))                         # the axis
    flat = np.maximum(flat, rect_mask(g, -50, -7, 50, 7, 8))                         # cross path to the pads
    flat = np.maximum(flat, rect_mask(g, -46, 40, 46, 126, 10))                      # forecourt and hall site
    x1, z1, x2, z2 = PRECINCT
    flat = np.maximum(flat, rect_mask(g, x1 - 3, z1 - 3, x2 + 3, z2 + 3, 8))         # the walled precinct
    for px, pz, pr in PONDS:
        flat = np.maximum(flat, 1.0 - smoothstep((g.dist(px, pz) - pr - 3) / 8))
    top = top * (1 - flat) + FLOOR * flat
    for px, pz, pr in PONDS:                                                         # the pool basins
        d = g.dist(px, pz) / pr
        top = np.where(d < 1, np.minimum(top, FLOOR - 1 - 3.5 * (1 - d * d)), top)
    # the rim falls away a little so the edge reads as a cliff lip
    top = top - smoothstep(1.0 - edge / 10.0) * 3.0 * (1 - flat)
    bottom = terrain.underside(g, edge, FLOOR, 78, seed=5)
    return top, bottom, mask, edge, flat, (n_big, n_mid, n_small), shade


def paving(c, g: Grid, flat) -> None:
    PAVE = [("stone_bricks", 62), ("andesite", 16), ("cracked_stone_bricks", 10), ("mossy_stone_bricks", 12)]
    for x in range(-84, 85):
        for z in range(-72, 62):
            r = math.hypot(x, z)
            b = None
            if r <= 15:
                ring = int(round(r))
                b = "polished_andesite" if ring in (9, 14, 15) else "dark_prismarine" if ring == 4 else \
                    "smooth_quartz" if ring <= 1 else "polished_diorite" if ring in (2, 3) else mix(x, 0, z, PAVE)
            elif abs(x) <= 4 and -68 <= z <= 60:
                b = "polished_andesite" if abs(x) == 4 else "polished_diorite" if abs(x) <= 1 else mix(x, 0, z, PAVE)
            elif abs(z) <= 3 and abs(x) <= 46:
                b = "polished_andesite" if abs(z) == 3 else mix(x, 0, z, PAVE)
            elif abs(z) <= 3 and abs(x) <= 83:
                b = "polished_andesite" if abs(z) == 3 else mix(x, 0, z, PAVE)
            elif 46 <= z <= 60 and abs(x) <= 36:
                b = "polished_andesite" if (abs(x) == 36 or z == 46) else mix(x, 0, z, PAVE)
            if b:
                c.set(x, FLOOR, z, b)
                for y in range(FLOOR + 1, FLOOR + 6):
                    c.set(x, y, z, 0)


def ground_cover(c, g: Grid, top, mask, noise) -> None:
    rng = random.Random(77)
    grass = bid("grass_block")
    T = np.floor(top).astype(int)
    drift = noise[1]
    for zi in range(g.sz):
        for xi in range(g.sx):
            if not mask[zi, xi]:
                continue
            x, z, y = g.x0 + xi, g.z0 + zi, int(T[zi, xi])
            if c.get(x, y, z) != grass or c.get(x, y + 1, z) != 0:
                continue
            r = rng.random()
            d = drift[zi, xi]
            if d > 0.62 and r < 0.5:
                c.set(x, y + 1, z, rng.choice(["pink_petals[flower_amount=3]", "pink_petals[flower_amount=4]",
                                               "allium", "azure_bluet", "pink_petals[flower_amount=2]"]))
            elif d < 0.36 and r < 0.3:
                c.set(x, y + 1, z, rng.choice(["fern", "short_grass", "short_grass", "moss_carpet"]))
            elif r < 0.2:
                c.set(x, y + 1, z, "short_grass")
            elif r < 0.215:
                c.set(x, y + 1, z, rng.choice(["oxeye_daisy", "lily_of_the_valley", "allium"]))


def trees(c, g: Grid, top, mask, flat, edge) -> None:
    T = np.floor(top).astype(int)
    sl = terrain.slope(top)

    def ground(x, z):
        zi, xi = g.ix(x, z)
        return int(T[zi, xi])

    # the two great blossom trees that frame the hall, and their smaller kin around the court
    veg.blossom_tree(c, -36, FLOOR + 1, 40, height=34, spread=17, pad=10, seed=1, lean=math.radians(200))
    veg.blossom_tree(c, 37, FLOOR + 1, 42, height=38, spread=18, pad=11, seed=2, lean=math.radians(-20))
    for k, (x, z, h) in enumerate([(-22, -24, 15), (23, -22, 16), (-70, -24, 20), (72, -26, 19), (-22, 20, 15),
                                   (23, 18, 14), (-100, -30, 24), (102, -24, 22), (-100, 76, 26), (102, 70, 24)]):
        veg.blossom_tree(c, x, ground(x, z) + 1, z, height=h, spread=h * 0.5, pad=h * 0.3, seed=10 + k, trunk=1.5)
    # conifers on the mountain ledges and the rim
    rng = random.Random(5)
    placed = []
    for _ in range(5000):
        x, z = rng.randint(g.x0 + 8, g.x0 + g.sx - 9), rng.randint(g.z0 + 8, g.z0 + g.sz - 9)
        zi, xi = g.ix(x, z)
        if not mask[zi, xi] or flat[zi, xi] > 0.05 or sl[zi, xi] > 1.2 or edge[zi, xi] < 5:
            continue
        y = int(T[zi, xi])
        high = y > FLOOR + 6
        if not high and rng.random() < 0.84:
            continue
        if any((x - px) ** 2 + (z - pz) ** 2 < (36 if high else 90) for px, pz in placed):
            continue
        if abs(x) < 48 and 36 < z < 130:
            continue
        if any(math.hypot(x - px, z - pz) < pr + 6 for px, pz, pr in PONDS) or \
                any(abs(x - tx) < 12 and abs(z - tz) < 12 for tx, tz in TOWERS):
            continue
        placed.append((x, z))
        if y > FLOOR + 40 or (high and rng.random() < 0.45):
            veg.cliff_pine(c, x, y + 1, z, height=rng.randint(7, 12), seed=len(placed))
        else:
            veg.pine(c, x, y + 1, z, height=rng.randint(10, 16) if high else rng.randint(15, 26), seed=len(placed),
                     width=rng.uniform(0.85, 1.1))
        if len(placed) > 170:
            break
    for k, (x, z) in enumerate([(-66, 2, ), (-72, 12), (68, 4), (74, -8), (-48, -44), (50, -48), (-90, 30), (94, 24)]):
        veg.bamboo(c, x, ground(x, z), z, seed=k, count=14, radius=4)
    for k in range(90):
        x, z = rng.randint(-120, 120), rng.randint(-110, 110)
        zi, xi = g.ix(x, z)
        if mask[zi, xi] and flat[zi, xi] < 0.3 and sl[zi, xi] < 1.5 and edge[zi, xi] > 4:
            y = int(T[zi, xi])
            if rng.random() < 0.5:
                veg.shrub(c, x, y + 1, z, seed=k, leaves=rng.choice(["azalea_leaves", "flowering_azalea_leaves"]))
            else:
                veg.boulder(c, x, y, z, r=rng.uniform(1.4, 2.6), seed=k)


def water(c, g: Grid, top) -> None:
    """Mirror pools, cascades down the cliff into them, and streams that run to the rim and fall into the sky."""
    T = np.floor(top).astype(int)
    W = bid("water")

    def t(x, z):
        zi, xi = g.ix(x, z)
        return int(T[zi, xi])

    for px, pz, pr in PONDS:
        for x in range(px - pr - 1, px + pr + 2):
            for z in range(pz - pr - 1, pz + pr + 2):
                if math.hypot(x - px, z - pz) <= pr and t(x, z) < FLOOR:
                    for y in range(t(x, z) + 1, FLOOR):
                        c.set(x, y, z, W)
                    c.set(x, t(x, z), z, mix(x, 0, z, [("gravel", 40), ("stone", 30), ("clay", 30)]))
                    if c.get(x, FLOOR, z) == 0 and (x * 7 + z * 13) % 23 == 0:
                        c.set(x, FLOOR, z, "lily_pad")
    for fx, fz, fr, fh, (ux, uz) in FALLS:
        # march from the buttress centre toward the pool until the rock ends: that is the lip
        px_, pz_ = -uz, ux
        lips = []
        for w in (-1, 0, 1):
            k = 0
            while t(int(round(fx + ux * k + px_ * w)), int(round(fz + uz * k + pz_ * w))) > FLOOR + fh * 0.55 and k < 60:
                k += 1
            lips.append(k)
        k0 = min(lips) - 1                                  # last rock column on the centre line
        L = min(t(int(round(fx + ux * (k0 - b) + px_ * w)), int(round(fz + uz * (k0 - b) + pz_ * w)))
                for w in (-2, -1, 0, 1, 2) for b in range(0, 4)) - 1
        for w in (-3, -2, -1, 0, 1, 2, 3):
            for b in range(-1, 5):                          # the channel on top, banked on both sides
                x, z = int(round(fx + ux * (k0 - b) + px_ * w)), int(round(fz + uz * (k0 - b) + pz_ * w))
                if abs(w) == 3 or b == 4:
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
        for w in (-3, -2, -1, 0, 1, 2, 3):
            for b in (1, 2, 3):                             # the free fall in front of the lip, in a cut-back alcove
                x, z = int(round(fx + ux * (k0 + b) + px_ * w)), int(round(fz + uz * (k0 + b) + pz_ * w))
                if abs(w) == 3 and b < 3:
                    continue
                for y in range(FLOOR - 1, L + 12):
                    c.set(x, y, z, 0)
                if b == 1 and abs(w) <= 2:
                    c.set(x, L, z, "water[level=1]")
                    for y in range(FLOOR, L):
                        c.set(x, y, z, "water[level=8]")
                for y in range(min(t(x, z), FLOOR - 2) + 1, FLOOR):
                    c.set(x, y, z, W)
                if c.get(x, FLOOR - 2, z) in (0, W) and t(x, z) >= FLOOR - 2:
                    c.set(x, FLOOR - 2, z, "stone")
    for path in STREAMS:
        for (x1, z1), (x2, z2) in zip(path, path[1:]):
            n = int(math.hypot(x2 - x1, z2 - z1))
            for k in range(n + 1):
                cx, cz = x1 + (x2 - x1) * k / n, z1 + (z2 - z1) * k / n
                for dx in range(-2, 3):
                    for dz in range(-2, 3):
                        x, z = int(round(cx)) + dx, int(round(cz)) + dz
                        d = math.hypot(dx, dz)
                        zi, xi = g.ix(x, z)
                        inside = c.get(x, FLOOR - 3, z) != 0
                        if d <= 1.5:
                            for y in range(FLOOR, FLOOR + 14):
                                if c.get(x, y, z) != W:
                                    c.set(x, y, z, 0)
                            if inside:
                                c.set(x, FLOOR - 1, z, W)
                                c.set(x, FLOOR - 2, z, mix(x, 0, z, [("gravel", 50), ("stone", 50)]))
                        elif d <= 2.9 and inside:
                            for y in range(FLOOR + 1, FLOOR + 14):
                                if c.get(x, y, z) != W:
                                    c.set(x, y, z, 0)
                            if c.get(x, FLOOR, z) in (0, W):
                                c.set(x, FLOOR - 1, z, mix(x, 1, z, [("stone", 50), ("mossy_cobblestone", 25), ("andesite", 25)]))
        # the fall off the rim
        (x1, z1), (x2, z2) = path[-2], path[-1]
        n = math.hypot(x2 - x1, z2 - z1)
        ux, uz = (x2 - x1) / n, (z2 - z1) / n
        k = 0                                   # walk the last reach until the ground ends: the lip is there
        while c.get(int(round(x1 + ux * k)), FLOOR - 3, int(round(z1 + uz * k))) != 0 and k < 80:
            k += 1
        for kk in (k, k + 1):
            for w in (-1, 0, 1):
                x, z = int(round(x1 + ux * kk - uz * w)), int(round(z1 + uz * kk + ux * w))
                if c.get(x, FLOOR - 2, z) != 0 or c.get(x, FLOOR - 1, z) == W:
                    continue
                c.set(x, FLOOR - 1, z, "water[level=1]")
                for y in range(c.y0, FLOOR - 1):
                    if c.get(x, y, z) == 0:
                        c.set(x, y, z, "water[level=8]")


LAWN = None


def gardens(c) -> None:
    """The precinct's four quarters: stone paths to every building, hedged flower beds beside the tower paths and a
    lotus pond in each inner quarter. Only lawn is touched, so nothing built is overwritten."""
    global LAWN
    from wf.blocks import bid, name_of
    lawn = {bid("grass_block"), bid("moss_block"), bid("podzol"), bid("coarse_dirt"), bid("dirt")}
    PAVE = [("stone_bricks", 62), ("andesite", 16), ("cracked_stone_bricks", 10), ("mossy_stone_bricks", 12)]

    def free(x, z):
        return c.get(x, FLOOR, z) in lawn and c.get(x, FLOOR + 1, z) == 0

    def path(x1, z1, x2, z2):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for z in range(min(z1, z2), max(z1, z2) + 1):
                if free(x, z):
                    edge_ = (x in (x1, x2)) if abs(x2 - x1) < abs(z2 - z1) else (z in (z1, z2))
                    c.set(x, FLOOR, z, "polished_andesite" if edge_ else mix(x, 0, z, PAVE))

    def bed(x1, z1, x2, z2, flowers):
        cx, cz = (x1 + x2) // 2, (z1 + z2) // 2
        if not all(free(x, z) for x in range(x1, x2 + 1) for z in range(z1, z2 + 1)):
            return
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                rim = x in (x1, x2) or z in (z1, z2)
                if rim:
                    corner = x in (x1, x2) and z in (z1, z2)
                    c.set(x, FLOOR + 1, z, "flowering_azalea_leaves[persistent=true]" if corner else
                          "azalea_leaves[persistent=true]")
                elif (x, z) == (cx, cz):
                    c.set(x, FLOOR + 1, z, "polished_andesite")
                    c.set(x, FLOOR + 2, z, "stone_brick_wall")
                    c.set(x, FLOOR + 3, z, "lantern[hanging=false]")
                elif max(abs(x - cx), abs(z - cz)) == 1:
                    c.set(x, FLOOR, z, "moss_block")
                else:
                    c.set(x, FLOOR, z, "grass_block")
                    c.set(x, FLOOR + 1, z, flowers[(x * 7 + z * 13) % len(flowers)])

    def pond(cx, cz, a, b):
        for x in range(cx - a - 2, cx + a + 3):
            for z in range(cz - b - 2, cz + b + 3):
                d = math.hypot((x - cx) / a, (z - cz) / b)
                if d > 1.25 or not free(x, z):
                    continue
                if d <= 1.0:
                    c.set(x, FLOOR - 1, z, "sea_lantern" if (x, z) == (cx, cz) else
                          mix(x, 0, z, [("dark_prismarine", 60), ("prismarine_bricks", 25), ("moss_block", 15)]))
                    c.set(x, FLOOR, z, "water")
                    if (x * 31 + z * 17) % 9 == 0 and d < 0.85:
                        c.set(x, FLOOR + 1, z, "lily_pad")
                else:
                    c.set(x, FLOOR, z, "polished_diorite" if d <= 1.12 else "polished_andesite")
        for dx, dz in ((-a - 2, 0), (a + 2, 0)):                   # a scholar's rock at each end
            x, z = cx + dx, cz + dz
            if c.get(x, FLOOR + 1, z) == 0:
                c.set(x, FLOOR + 1, z, "mossy_cobblestone")
                c.set(x, FLOOR + 2, z, "mossy_cobblestone_wall")

    for sx in (-1, 1):
        path(sx * 45, -19, sx * 47, -4)                             # cross axis to the bell / drum tower
        path(sx * 5, 35, sx * 51, 37)                               # main axis to the side hall
        path(sx * 57, 63, sx * 59, 71)                              # forecourt corner to the moon gate
        path(sx * 37, 53, sx * 59, 55)
        path(sx * 57, 53, sx * 59, 63)
        tulips = ["pink_tulip", "white_tulip", "allium", "pink_tulip", "azure_bluet"]
        for bx in (31, 51):
            x1, x2 = sorted((sx * bx, sx * (bx + 10)))
            bed(x1, -16, x2, -8, tulips)
        pond(sx * 26, -32, 8, 5)
        pond(sx * 26, 27, 7, 4)
        bed(*sorted((sx * 12, sx * 20)), 8, 14, ["allium", "lilac[half=lower]"][:1] + ["azure_bluet", "white_tulip"])[:0] if False else None
    for sx in (-1, 1):
        x1, x2 = sorted((sx * 10, sx * 18))
        bed(x1, 9, x2, 15, ["azure_bluet", "white_tulip", "allium"])
        bed(x1, -15, x2, -9, ["azure_bluet", "white_tulip", "allium"])


def structures(c) -> None:
    f = c.frame(0, FLOOR + 1, 0)
    parts.paifang(c.frame(0, FLOOR + 1, -44))
    for name, (x, z) in PADS.items():
        parts.pavilion(c.frame(x, FLOOR + 1, z, {"mine": 0, "farm": 3, "lake": 1}[name]), pad="verdant_froglight")
    x1, z1, x2, z2 = PRECINCT
    y = FLOOR + 1
    # the precinct wall: north side either side of the gateway, east and west sides, south side up to the podium
    parts.wall(c.frame(0, y, z1), x1, -13)
    parts.wall(c.frame(0, y, z1), 13, x2)
    parts.wall(c.frame(0, y, z2), x1, -39)
    parts.wall(c.frame(0, y, z2), 39, x2)
    parts.wall(c.frame(x1, y, 0, 1), z1, z2)
    parts.wall(c.frame(x2, y, 0, 1), z1, z2)
    parts.moon_gate(c.frame(x1, y, 0, 1), 0)                 # the cross axis ends in a round gate on each side
    parts.moon_gate(c.frame(x2, y, 0, 1), 0)
    parts.moon_gate(c.frame(0, y, z2), -58)                  # to the pools and the falls
    parts.moon_gate(c.frame(0, y, z2), 58)
    for wx, wz, turns in WINGS:
        parts.wing_hall(c.frame(wx, y, wz, turns))
    parts.tower(c.frame(TOWERS[0][0], FLOOR + 1, TOWERS[0][1], 2), bell=True)
    parts.tower(c.frame(TOWERS[1][0], FLOOR + 1, TOWERS[1][1], 2), bell=False)
    for z in range(-36, 58, 8):
        if abs(z) < 18 or abs(z - 30) < 7:
            continue
        for x in (-6, 6):
            parts.stone_lantern(f, x, z)
    for x in range(-34, 35, 8):
        if abs(x) >= 18:
            for z in (-5, 5):
                parts.stone_lantern(f, x, z)
    # the domain portal: a low formation dais that leaves the view of the hall open
    for x in range(-5, 6):
        for z in range(-5, 6):
            r = math.hypot(x, z)
            if r <= 5.3:
                b = "amethyst_block" if 3.6 < r <= 4.6 else "polished_blackstone" if r > 4.6 else \
                    "purple_stained_glass" if max(abs(x), abs(z)) <= 1 else "polished_andesite"
                c.set(x, FLOOR, 30 + z, b)
                if b == "purple_stained_glass":
                    c.set(x, FLOOR - 1, 30 + z, "sea_lantern")
    for x, z in ((-5, 25), (5, 25), (-5, 35), (5, 35)):
        c.set(x, FLOOR + 1, z, "polished_blackstone")
        c.set(x, FLOOR + 2, z, "amethyst_block")
        c.set(x, FLOOR + 3, z, "amethyst_cluster[facing=up]")


GREAT_LANTERNS = [(-17, 128, -22, 3), (17, 126, -20, 3), (-24, 133, 16, 3), (25, 136, 14, 3), (-62, 130, -4, 2),
                  (64, 132, 2, 2), (-44, 140, 66, 3), (46, 143, 64, 3), (0, 150, -62, 3)]


def lanterns(c) -> None:
    for x, y, z, r in GREAT_LANTERNS:
        veg.great_lantern(c, x, y, z, r)
    rng = random.Random(9)
    for k in range(70):
        a, r = rng.uniform(0, math.tau), rng.uniform(8, 70)
        x, z = int(math.cos(a) * r), int(math.sin(a) * r * 0.9) + 14
        y = rng.randint(FLOOR + 16, FLOOR + 46)
        if abs(x) < 40 and z > 52:
            y += 40
        veg.sky_lantern(c, x, y, z, big=k % 9 == 0)


def build() -> Canvas:
    g = Grid(-176, -176, 352, 352)
    c = Canvas(-176, 16, -176, 352, 240, 352)
    top, bottom, mask, edge, flat, noise, shade = landform(g)
    terrain.fill(c, g, top, bottom, mask, band_warp=noise[1], seed=3, deep_below=62, shade=shade, protect=flat > 0.02,
                 moss=g.fbm(26, 3, 91))
    terrain.dress_cliffs(c, g, top, mask, FLOOR + 5, seed=8, moss=noise[2])
    paving(c, g, flat)
    hall.build(c.frame(HALL[0], FLOOR + 1, HALL[1]))
    structures(c)
    gardens(c)
    water(c, g, top)
    trees(c, g, top, mask, flat, edge)
    ground_cover(c, g, top, mask, noise)
    lanterns(c)
    kit.contain(c, g, top, mask, edge)
    return c


if __name__ == "__main__":
    import time
    from wf import anvil, connect, render
    ROOT = Path(__file__).resolve().parents[2]
    t0 = time.time()
    c = build()
    print(f"built in {time.time() - t0:.0f}s")
    connect.fix(c)
    print(f"connected {time.time() - t0:.0f}s")
    out = ROOT / "run" / "previews"
    render.plan(c, out / "spawn_plan.png", scale=2)
    render.iso(c, out / "spawn_iso.png", scale=1)
    if "--world" in sys.argv:
        anvil.write_region_dir([c], ROOT / "run" / "worldlab" / "bench" / "region")
    print(f"done {time.time() - t0:.0f}s")
