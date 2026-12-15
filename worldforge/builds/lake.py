"""The lake island: the Celestial Spirit Lake.

FIXED BY THE GAME (never move; see docs/world/WORLD_REPLACEMENT.md)
  lake          about radius 50 round (0, -600), water surface at y=100 (as before), inside the "pond" region
                x -60..60, y 92..104, z -660..-540 where fishing counts
  plaza         (0, -528), warp (0.5, 101, -523.5) looking north, NPC stand (5, -528), Pet Egg altar (-5, 101, -528)
  dock          x -1..1, z -566..-535, planks at y=100

MASTERPLAN
  Players arrive on the south shore and look north along the dock: the Pagoda of the Still Moon on its islet in the
  middle of the water, joined to the east shore by a three-arched bridge; beyond it, on the north shore, the
  Waterside Hall on a stone embankment between two falls that drop from the cliffs straight into the lake; the
  north massif closes the view. A pavilion stands on the west shore. The shore itself is irregular, with two coves
  under the falls, reeds, lilies and blossom trees.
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
import stands  # noqa: E402
from kit import FLOOR, PAVE, rect_mask, disc_mask  # noqa: E402

LX, LZ = 0, -600
PLAZA = (0, -528)
ISLET_R = 14.0
HALL = (0, -676)
PEAKS = [
    (0, -742, 44, 104, 3.4), (-58, -722, 30, 80, 3.2), (60, -718, 30, 88, 3.4), (-20, -752, 17, 128, 4.4),
    (26, -748, 16, 118, 4.4),
    (-112, -640, 28, 62, 3.0), (114, -632, 28, 66, 3.0), (-120, -566, 26, 44, 2.6), (122, -560, 26, 48, 2.6),
    (-84, -492, 22, 28, 2.2), (88, -490, 22, 30, 2.2),
]
FALLS = [(-40, -664, 15, 52, (0.25, 1.0)), (40, -664, 15, 48, (-0.25, 1.0))]


def lake_radius(g_or_ang, noise=None):
    a = g_or_ang
    r = 50 + 3.5 * np.sin(2 * a + 1.3) + 2.5 * np.sin(5 * a + 0.4)
    for ca in (math.atan2(-1.0, -0.62), math.atan2(-1.0, 0.62)):      # coves under the falls
        d = np.abs(np.angle(np.exp(1j * (a - ca))))
        r = r + 9 * np.clip(1 - d / 0.30, 0, 1)
    return r


def landform(g: Grid):
    n_big, n_mid, n_small = g.fbm(90, 4, 611), g.fbm(34, 3, 612), g.fbm(12, 3, 613)
    edge, mask = kit.outline(g, LX, LZ - 12, 150, seed=621)
    r = g.dist(LX, LZ)
    ang = np.arctan2(g.Z - LZ, g.X - LX)
    R = lake_radius(ang) + (g.fbm(9, 2, 615) - 0.5) * 3
    shore = R - r                                                    # > 0 inside the lake
    top = FLOOR + (n_big - 0.5) * 6 + (n_mid - 0.5) * 3
    m, shade = kit.mountains(g, PEAKS, seed=630)
    for fx, fz, fr, fh, _ in FALLS:
        m = np.maximum(m, peak(g, fx, fz, fr, fh, 7.0, warp=g.fbm(14, 2, 660 + fx)))
    top = np.maximum(top, FLOOR + m)
    flat = np.clip(1.0 - terrain.smoothstep((-shore - 6) / 10), 0, 1)                  # the shore belt is level
    flat = np.maximum(flat, disc_mask(g, PLAZA[0], PLAZA[1], 14, 8))
    flat = np.maximum(flat, rect_mask(g, -4, PLAZA[1], 4, -548, 5))
    flat = np.maximum(flat, rect_mask(g, HALL[0] - 26, HALL[1] - 16, HALL[0] + 26, HALL[1] + 22, 5))
    top = top * (1 - flat) + FLOOR * flat
    islet = r <= ISLET_R
    water = (shore > 0) & ~islet
    depth = np.clip(1 + np.minimum(shore, r - ISLET_R) / 3.0, 1, 7)
    top = np.where(water, FLOOR - depth, top)
    top = np.where(islet, FLOOR, top)
    top = np.where((shore <= 0) & (shore > -1.5), np.minimum(top, FLOOR), top)
    top = top - terrain.smoothstep(1.0 - edge / 10.0) * 3.0 * (1 - flat)
    bottom = terrain.underside(g, edge, FLOOR, 82, seed=605)
    return top, bottom, mask, edge, flat, (n_big, n_mid, n_small), shade, water, shore


def lake(c, g: Grid, T, water, shore) -> None:
    rng = random.Random(640)
    for zi in range(g.sz):
        for xi in range(g.sx):
            x, z = g.x0 + xi, g.z0 + zi
            if water[zi, xi]:
                b = int(T[zi, xi])
                c.set(x, b, z, mix(x, b, z, [("sand", 50), ("gravel", 22), ("clay", 16), ("mud", 12)]))
                for y in range(b + 1, FLOOR + 1):
                    c.set(x, y, z, "water")
                for y in range(FLOOR + 1, FLOOR + 6):
                    c.set(x, y, z, 0)
                d = FLOOR - b
                v = rng.random()
                if d >= 3 and v < 0.04:
                    h = rng.randint(1, d - 2)
                    for k in range(1, h + 1):
                        c.set(x, b + k, z, "kelp[age=25]" if k == h else "kelp_plant")
                elif d >= 2 and v < 0.14:
                    c.set(x, b + 1, z, "seagrass")
                if shore[zi, xi] < 7 and abs(x) > 4 and rng.random() < 0.07:
                    c.set(x, FLOOR + 1, z, "lily_pad")
            elif -7 < shore[zi, xi] <= 0 and math.hypot(x - LX, z - LZ) > ISLET_R + 1:
                # the shore: grass to the water, stones and reeds
                t = int(T[zi, xi])
                if t != FLOOR or c.get(x, FLOOR + 1, z):
                    continue
                v = rng.random()
                rocks = (math.sin(x * 0.31) + math.cos(z * 0.27)) > 0.9
                if rocks:
                    c.set(x, FLOOR, z, mix(x, 0, z, [("andesite", 45), ("mossy_cobblestone", 35), ("stone", 20)]))
                    if v < 0.3:
                        c.set(x, FLOOR + 1, z, mix(x, 1, z, [("mossy_cobblestone", 50), ("andesite", 50)]))
                elif shore[zi, xi] > -1.6 and v < 0.28 and abs(x) > 5:
                    for k in range(1, rng.randint(2, 4)):
                        c.set(x, FLOOR + k, z, "sugar_cane")
                elif shore[zi, xi] > -3 and v < 0.2:
                    c.set(x, FLOOR, z, "moss_block")


def islet(c) -> None:
    for x in range(-16, 17):
        for z in range(-16, 17):
            r = math.hypot(x, z)
            if r <= ISLET_R:
                wx, wz = LX + x, LZ + z
                for y in range(FLOOR - 8, FLOOR):
                    c.set(wx, y, wz, mix(wx, y, wz, kit.MASONRY) if r > ISLET_R - 1.2 else "stone")
                c.set(wx, FLOOR, wz, "polished_andesite" if r > ISLET_R - 1.2 else mix(wx, 0, wz, PAVE))
                if r > ISLET_R - 1.2 and not (abs(z) <= 2 and x > 0) and not (abs(x) <= 1 and z > 0):
                    c.set(wx, FLOOR + 1, wz, "stone_brick_wall")
    parts.pagoda(c.frame(LX, FLOOR + 1, LZ), tiers=5, w0=5)


def bridge(c, x1: int, x2: int, z: int, rise: int = 4) -> None:
    """A three-arched stone bridge along x (deck 5 wide)."""
    n = x2 - x1
    for i in range(n + 1):
        x = x1 + i
        t = i / n
        h2 = int(round(2 * rise * math.sin(math.pi * t) ** 0.8))          # deck height in half blocks
        y, half = FLOOR + h2 // 2, h2 % 2
        arch = abs(math.sin(math.pi * 3 * t))                               # 0 at the piers, 1 mid-span
        for dz in range(-2, 3):
            if half:
                c.set(x, y + 1, z + dz, "stone_brick_slab[type=bottom]")
                c.set(x, y, z + dz, mix(x, y, z + dz, kit.MASONRY))
            else:
                c.set(x, y, z + dz, mix(x, y, z + dz, kit.MASONRY) if h2 else "stone_bricks")
            lo = FLOOR - 7 if arch < 0.32 else y - 1 - (0 if arch > 0.75 else 1 if arch > 0.5 else 2)
            for yy in range(lo, y):
                if arch < 0.32 or yy >= FLOOR + 1 or True:
                    if yy >= lo:
                        c.set(x, yy, z + dz, "polished_andesite" if (arch < 0.32 and abs(dz) == 2) else mix(x, yy, z + dz, kit.MASONRY))
            for yy in range(y + 1 + half, y + 6):
                c.set(x, yy, z + dz, 0)
        for dz in (-2, 2):
            c.set(x, y + 1 + half, z + dz, "stone_brick_wall")
            if i % 6 == 0:
                c.set(x, y + 2 + half, z + dz, "stone_brick_wall")
                c.set(x, y + 3 + half, z + dz, "lantern[hanging=false]")


def structures(c, g, T) -> None:
    px, pz = PLAZA
    # the arrival plaza
    for x in range(px - 9, px + 10):
        for z in range(pz - 9, pz + 10):
            r = math.hypot(x - px, z - pz)
            if r <= 8.4:
                ring = int(round(r))
                c.set(x, FLOOR - 1, z, "stone_bricks")
                c.set(x, FLOOR, z, "smooth_quartz" if ring <= 1 else "polished_diorite" if ring == 2 else
                      "dark_prismarine" if ring == 3 else "polished_andesite" if ring >= 8 else mix(x, 0, z, PAVE))
                for y in range(FLOOR + 1, FLOOR + 8):
                    c.set(x, y, z, 0)
    stands.fish(c.frame(px + 5, FLOOR, pz))
    stands.egg_altar(c.frame(px - 5, FLOOR + 1, pz))
    for sx in (-1, 1):
        parts.stone_lantern(c.frame(0, FLOOR + 1, 0), px + sx * 6, pz + 6)
        parts.stone_lantern(c.frame(0, FLOOR + 1, 0), px + sx * 6, pz - 6)
    # the dock
    for z in range(-566, -534):
        for x in (-1, 0, 1):
            c.set(x, FLOOR, z, "spruce_planks")
            for y in range(FLOOR + 1, FLOOR + 6):
                c.set(x, y, z, 0)
        if z % 3 == 0 and z <= -548:
            for x in (-2, 2):
                zi, xi = g.ix(x, z)
                for y in range(int(T[zi, xi]), FLOOR + 1):
                    c.set(x, y, z, "spruce_log")
                c.set(x, FLOOR + 1, z, "spruce_fence")
                if z % 9 == 0:
                    c.set(x, FLOOR + 2, z, "lantern[hanging=false]")
    c.set(0, FLOOR + 1, -567, "lantern[hanging=false]") if False else None
    for x in (-3, -2, 2, 3):                                        # the dock head widens into a fishing stage
        for z in range(-566, -561):
            c.set(x, FLOOR, z, "spruce_planks")
    for x in range(-3, 4):
        c.set(x, FLOOR, -567, "spruce_planks")
    for x, z in ((-3, -567), (3, -567)):
        c.set(x, FLOOR + 1, z, "spruce_fence")
        c.set(x, FLOOR + 2, z, "lantern[hanging=false]")
    islet(c)
    # the bridge from the east shore to the islet
    x_shore = 46
    while not (c.get(x_shore, FLOOR, LZ) and c.get(x_shore, FLOOR, LZ) != c.get(0, FLOOR, -580)) and x_shore < 70:
        x_shore += 1
    bridge(c, int(ISLET_R) - 1, x_shore + 1, LZ)
    for x in range(x_shore + 1, x_shore + 9):
        for dz in range(-2, 3):
            c.set(x, FLOOR, LZ + dz, "polished_andesite" if abs(dz) == 2 else mix(x, 0, LZ + dz, PAVE))
    # the Waterside Hall on its embankment
    hx, hz = HALL
    for x in range(hx - 24, hx + 25):
        for z in range(hz - 15, hz + 21):
            zi, xi = g.ix(x, z)
            edge_ = x in (hx - 24, hx + 24) or z == hz + 20
            for y in range(FLOOR - 7, FLOOR + 1):
                if y > int(T[zi, xi]) - 1 or True:
                    c.set(x, y, z, ("polished_andesite" if y == FLOOR else mix(x, y, z, kit.MASONRY)) if edge_ else
                          (mix(x, 0, z, PAVE) if y == FLOOR else "stone"))
            for y in range(FLOOR + 1, FLOOR + 30):
                c.set(x, y, z, 0)
            if edge_ and not (z == hz + 20 and abs(x - hx) <= 4):
                c.set(x, FLOOR + 1, z, "stone_brick_wall")
    for k in range(3):                                              # water stairs
        for x in range(hx - 4, hx + 5):
            c.set(x, FLOOR - k, hz + 21 + k, "stone_brick_stairs[facing=north]")
            for y in range(FLOOR - 7, FLOOR - k):
                c.set(x, y, hz + 21 + k, "stone_bricks")
    parts.wing_hall(c.frame(hx, FLOOR + 1, hz, 2))
    # a pavilion on the west shore, its floor level with the ground
    parts.pavilion(c.frame(-60, FLOOR + 1, LZ + 4, 1))


def planting(c, g, top, mask, flat, edge, noise, shore) -> None:
    T = np.floor(top).astype(int)

    def ground(x, z):
        zi, xi = g.ix(x, z)
        return int(T[zi, xi])

    for k, (x, z, h) in enumerate([(-22, -536, 20), (24, -538, 22), (-52, -556, 18), (56, -560, 19), (-66, -630, 21),
                                   (68, -634, 20), (-34, -518, 16), (36, -516, 17), (74, -590, 18), (-76, -584, 17)]):
        veg.blossom_tree(c, x, ground(x, z) + 1, z, height=h, spread=h * 0.5, pad=h * 0.3, seed=650 + k, trunk=1.5)

    def keep_out(x, z):
        return math.hypot(x - LX, z - LZ) < 70 or (abs(x - HALL[0]) < 30 and abs(z - HALL[1]) < 26) or \
            math.hypot(x - PLAZA[0], z - PLAZA[1]) < 22
    kit.scatter_pines(c, g, top, mask, flat, edge, seed=655, count=150, keep_out=keep_out)
    for k, (x, z) in enumerate([(-70, -560, ), (72, -566), (-40, -506), (44, -504), (-84, -610), (88, -606)]):
        veg.bamboo(c, x, ground(x, z), z, seed=670 + k, count=14, radius=4)


def build() -> Canvas:
    g = Grid(-168, LZ - 180, 336, 352)
    c = Canvas(-168, 16, LZ - 180, 336, 232, 352)
    top, bottom, mask, edge, flat, noise, shade, water, shore = landform(g)
    T = np.floor(top).astype(int)
    terrain.fill(c, g, top, bottom, mask, band_warp=noise[1], seed=603, deep_below=62, shade=shade,
                 protect=flat > 0.02, moss=g.fbm(26, 3, 691))
    terrain.dress_cliffs(c, g, top, mask, FLOOR + 5, seed=608, moss=noise[2])
    lake(c, g, T, water & mask, shore)
    structures(c, g, T)
    for fx, fz, fr, fh, d in FALLS:
        kit.waterfall(c, g, T, fx, fz, fh, d, base=FLOOR + 1)
    planting(c, g, top, mask, flat, edge, noise, shore)
    kit.ground_cover(c, g, top, mask, noise[1], seed=677)
    kit.sky_lanterns(c, LX, LZ, 56, seed=609, r0=10, r1=90, y0=FLOOR + 22, y1=FLOOR + 52)
    for x, y, z, r in ((-30, FLOOR + 34, -560, 3), (30, FLOOR + 36, -560, 3), (-44, FLOOR + 40, -640, 3), (44, FLOOR + 42, -640, 3)):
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
    render.plan(c, out / "lake_plan.png", scale=2)
    if "--world" in sys.argv:
        anvil.write_region_dir([c], ROOT / "run" / "worldlab" / "bench_lake" / "region")
    print(f"done {time.time() - t0:.0f}s")
