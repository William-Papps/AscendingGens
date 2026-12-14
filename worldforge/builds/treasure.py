"""The treasure island: the Pavilion of Celestial Treasures (the cosmetic case room, `/case`).

FIXED BY THE GAME (config.yml of the server: cosmetics.case.block, warps.case)
  case block    (0, 101, 600): the plugin keeps a chest there (pack off) or a barrier with its 3D chest (pack on).
                It is written as a barrier; the plugin turns it into whichever it needs.
  warp          (0.5, 101, 606.5) looking north, slightly down, at the case six blocks ahead

The old room was a closed Christmas cabin. Its replacement is an open terrace on a small peak: the case stands on
the formation dais under a double-eaved pavilion, the arriving player looks through the pavilion at a fall that
drops into a pool on the same axis, with spirit crystals and the cliffs closing the view.
"""
from __future__ import annotations

import math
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
from kit import FLOOR, PAVE, disc_mask, rect_mask  # noqa: E402

CX, CZ = 0, 600
PEAKS = [(0, 538, 30, 84, 3.4), (-36, 556, 20, 58, 3.2), (38, 552, 22, 66, 3.4), (-14, 530, 12, 112, 4.6),
         (22, 534, 11, 98, 4.6), (-52, 600, 15, 26, 2.4), (54, 596, 15, 30, 2.4)]
FALL = (0, 556, 14, 46, (0.0, 1.0))
POOL = (0, 574, 8)
TERRACE = 16.5


def landform(g: Grid):
    n_big, n_mid, n_small = g.fbm(70, 4, 811), g.fbm(30, 3, 812), g.fbm(12, 3, 813)
    edge, mask = kit.outline(g, CX, CZ - 12, 74, seed=821)
    top = FLOOR + (n_big - 0.5) * 5 + (n_mid - 0.5) * 3
    m, shade = kit.mountains(g, PEAKS, seed=830)
    fx, fz, fr, fh, _ = FALL
    m = np.maximum(m, peak(g, fx, fz, fr, fh, 7.0, warp=g.fbm(14, 2, 860)))
    top = np.maximum(top, FLOOR + m)
    flat = disc_mask(g, CX, CZ, TERRACE + 6, 7)
    flat = np.maximum(flat, rect_mask(g, -5, 560, 5, 600, 6))
    flat = np.maximum(flat, disc_mask(g, POOL[0], POOL[1], POOL[2] + 4, 5))
    top = top * (1 - flat) + FLOOR * flat
    top = kit.dig_pool(g, top, *POOL, level=FLOOR)
    top = top - terrain.smoothstep(1.0 - edge / 10.0) * 3.0 * (1 - flat)
    bottom = terrain.underside(g, edge, FLOOR, 60, seed=805)
    return top, bottom, mask, edge, flat, (n_big, n_mid, n_small), shade


def structures(c, g, T) -> None:
    # the round terrace: three rings of paving, a marble kerb with a balustrade open on the two axes
    for x in range(CX - 18, CX + 19):
        for z in range(CZ - 18, CZ + 19):
            r = math.hypot(x - CX, z - CZ)
            if r > TERRACE:
                continue
            ring = int(round(r))
            c.set(x, FLOOR - 1, z, "stone_bricks")
            c.set(x, FLOOR, z, "smooth_quartz" if ring >= 16 else "dark_prismarine" if ring in (11, 15) else
                  "polished_diorite" if ring in (12, 13, 14) and (int(math.degrees(math.atan2(z - CZ, x - CX)) + 360) // 15) % 2 == 0
                  else mix(x, 0, z, PAVE))
            for y in range(FLOOR + 1, FLOOR + 12):
                c.set(x, y, z, 0)
            if r > TERRACE - 1.0 and abs(x - CX) > 3 and abs(z - CZ) > 3:
                a = math.degrees(math.atan2(z - CZ, x - CX)) % 30
                post = min(a, 30 - a) < 2.0
                c.set(x, FLOOR + 1, z, "polished_diorite" if post else "diorite_wall")
                if post:
                    c.set(x, FLOOR + 2, z, "smooth_quartz_slab[type=bottom]")
    parts.pavilion(c.frame(CX, FLOOR + 1, CZ))
    # the formation dais under the case: amethyst ring, light under glass, gilded corners
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            m = max(abs(dx), abs(dz))
            c.set(CX + dx, FLOOR, CZ + dz, "amethyst_block" if m == 2 else "purple_stained_glass" if m == 1 else "gold_block")
            if m == 1:
                c.set(CX + dx, FLOOR - 1, CZ + dz, "sea_lantern")
    c.set(CX, FLOOR + 1, CZ, "barrier")
    for dx, dz in ((-9, 9), (9, 9), (-9, -9), (9, -9)):
        parts.stone_lantern(c.frame(0, FLOOR + 1, 0), CX + dx, CZ + dz)
    # the way from the pavilion to the pool
    for z in range(POOL[1] + POOL[2], CZ - int(TERRACE)):
        for x in range(-2, 3):
            if c.get(x, FLOOR, z) and c.get(x, FLOOR + 1, z) == 0:
                c.set(x, FLOOR, z, "polished_andesite" if abs(x) == 2 else mix(x, 0, z, PAVE))


def build() -> Canvas:
    g = Grid(-96, 496, 192, 192)
    c = Canvas(-96, 16, 496, 192, 232, 192)
    top, bottom, mask, edge, flat, noise, shade = landform(g)
    T = np.floor(top).astype(int)
    terrain.fill(c, g, top, bottom, mask, band_warp=noise[1], seed=803, deep_below=62, shade=shade,
                 protect=flat > 0.02, moss=g.fbm(26, 3, 891))
    terrain.dress_cliffs(c, g, top, mask, FLOOR + 5, seed=808, moss=noise[2])
    kit.pool(c, g, T, *POOL, level=FLOOR)
    structures(c, g, T)
    fx, fz, fr, fh, d = FALL
    kit.waterfall(c, g, T, fx, fz, fh, d, base=FLOOR)

    def ground(x, z):
        zi, xi = g.ix(x, z)
        return int(T[zi, xi])
    for k, (x, z, h) in enumerate([(-24, 622, 20), (26, 620, 22), (-30, 588, 16), (32, 586, 17)]):
        veg.blossom_tree(c, x, ground(x, z) + 1, z, height=h, spread=h * 0.5, pad=h * 0.3, seed=850 + k, trunk=1.5)
    for k, (x, z, h) in enumerate([(-15, 578, 13), (15, 577, 15), (-22, 604, 9), (22, 603, 10)]):
        veg.crystal_cluster(c, x, ground(x, z) + 1, z, h, seed=870 + k)

    def keep_out(x, z):
        return math.hypot(x - CX, z - CZ) < TERRACE + 8 or (abs(x) < 14 and 560 < z < 600)
    kit.scatter_pines(c, g, top, mask, flat, edge, seed=855, count=60, keep_out=keep_out)
    kit.ground_cover(c, g, top, mask, noise[1], seed=877)
    kit.sky_lanterns(c, CX, CZ, 26, seed=809, r0=10, r1=50, y0=FLOOR + 20, y1=FLOOR + 44)
    veg.great_lantern(c, -20, FLOOR + 30, 596, 3)
    veg.great_lantern(c, 21, FLOOR + 33, 594, 3)
    kit.contain(c, g, top, mask, edge)
    return c


if __name__ == "__main__":
    import time
    from wf import anvil, connect, render
    ROOT = Path(__file__).resolve().parents[2]
    t0 = time.time()
    c = build()
    connect.fix(c)
    render.plan(c, ROOT / "run" / "previews" / "treasure_plan.png", scale=2)
    if "--world" in sys.argv:
        anvil.write_region_dir([c], ROOT / "run" / "worldlab" / "bench_treasure" / "region")
    print(f"done {time.time() - t0:.0f}s")
