"""The Domain sanctuary: the scenery around every player's Domain plot.

A Domain is its own world. The plot is 5 x 5 chunks (x and z -32..47), its top layer at y=100, and the personal
world border stands on its edge: players build inside and only ever LOOK at what is outside. So this builder writes
no block inside the plot's chunks. The region files it produces are shipped in the plugin jar
(src/main/resources/domain-scenery) and laid under each Domain world by com.ascendinggens.domain.DomainScenery.

    py worldforge/builds/domain.py --ship       writes the shipped region files (no plot chunks)
    py worldforge/builds/domain.py --world      lab preview with a stand-in plot: run/worldlab/bench_domain

DESIGN (what the owner of the plot sees; the home faces north)
  The plot is the inner court of a mountain terrace: a paved promenade with a marble balustrade and lantern posts
  runs round it, held by a masonry wall above the gardens below.
  North   the main view: a rock massif with two pinnacles and a fall dropping into a pool under the balustrade
  North-east  a five-tier pagoda on a shoulder of the massif
  West    a pavilion on a knoll in front of a ridge
  East    a ridge with pines
  South   the way in: a paifang gate and a stair going down between blossom trees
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

P0, P1 = -32, 47                      # the plot (inclusive), fixed by islands.yml: chunks 5, height 100
C = 8                                 # its centre on both axes
W = 6                                 # width of the promenade
O0, O1 = P0 - W, P1 + W               # the promenade's outer edge (the balustrade)
X0, SIZE = -96, 208                   # 13 x 13 chunks: the plot and four chunks of scenery on every side

PEAKS = [(8, -70, 24, 70, 3.4), (-24, -64, 15, 50, 3.4), (40, -62, 14, 42, 3.2), (-8, -76, 10, 94, 4.6),
         (26, -74, 9, 80, 4.6),
         (-72, -22, 17, 46, 3.0), (-70, 38, 14, 32, 2.8), (86, -8, 17, 44, 3.0), (84, 34, 14, 32, 2.8),
         (-40, 80, 12, 16, 2.2), (58, 82, 12, 18, 2.2)]
FALL = (8, -60, 12, 40, (0.0, 1.0))
POOL = (8, -46, 6)
PAGODA = (62, -52, 9)                 # x, z, height of its terrace above the floor
PAVILION = (-62, 8, 4)
GATE = (C, 64)


def in_plot(x, z):
    return P0 <= x <= P1 and P0 <= z <= P1


def landform(g: Grid):
    n_big, n_mid, n_small = g.fbm(70, 4, 911), g.fbm(30, 3, 912), g.fbm(12, 3, 913)
    edge, mask = kit.outline(g, C, C, 94, seed=921, wobble=0.16)
    top = FLOOR - 4 + (n_big - 0.5) * 6 + (n_mid - 0.5) * 3
    m, shade = kit.mountains(g, PEAKS, seed=930)
    fx, fz, fr, fh, _ = FALL
    m = np.maximum(m, peak(g, fx, fz, fr, fh, 7.0, warp=g.fbm(14, 2, 960)))
    top = np.maximum(top, FLOOR + m)
    flat = g.zeros()
    for (x, z, h), r in ((PAGODA, 11), (PAVILION, 9)):
        f = disc_mask(g, x, z, r, 5)
        top = top * (1 - f) + (FLOOR + h) * f
        flat = np.maximum(flat, f)
    f = rect_mask(g, C - 5, O1, C + 5, GATE[1] + 3, 4)                     # the landing in front of the gate
    top = top * (1 - f) + FLOOR * f
    flat = np.maximum(flat, f)
    top = kit.dig_pool(g, top, *POOL, level=FLOOR - 1, depth=3.0)
    prom = (g.X >= O0) & (g.X <= O1) & (g.Z >= O0) & (g.Z <= O1)
    top = np.where(prom, np.maximum(top * 0 + FLOOR, FLOOR), top)
    flat = np.maximum(flat, prom.astype(float))
    top = top - terrain.smoothstep(1.0 - edge / 10.0) * 3.0 * (1 - flat)
    bottom = terrain.underside(g, edge, FLOOR, 56, seed=905)
    return top, bottom, mask, edge, flat, (n_big, n_mid, n_small), shade, prom


def promenade(c, g, T) -> None:
    for x in range(O0, O1 + 1):
        for z in range(O0, O1 + 1):
            if in_plot(x, z):
                continue
            d = min(x - O0, O1 - x, z - O0, O1 - z)              # 0 on the outer edge
            inner = max(P0 - x, x - P1, P0 - z, z - P1) == 1     # the course against the plot
            c.set(x, FLOOR - 1, z, "stone_bricks")
            c.set(x, FLOOR, z, "smooth_quartz" if d == 0 else "dark_prismarine" if inner else
                  "polished_andesite" if d == 1 else mix(x, 0, z, PAVE))
            for y in range(FLOOR + 1, FLOOR + 10):
                c.set(x, y, z, 0)
            if d == 0:
                gate = z == O1 and abs(x - C) <= 3
                corner = (x in (O0, O1)) and (z in (O0, O1))
                along = (x - C) if z in (O0, O1) else (z - C)
                if gate:
                    continue
                if corner or along % 8 == 4:
                    c.set(x, FLOOR + 1, z, "polished_diorite")
                    c.set(x, FLOOR + 2, z, "diorite_wall")
                    c.set(x, FLOOR + 3, z, "lantern[hanging=false]")
                else:
                    c.set(x, FLOOR + 1, z, "diorite_wall")
    # the masonry that carries the promenade
    for x in range(O0, O1 + 1):
        for z in range(O0, O1 + 1):
            if in_plot(x, z) or min(x - O0, O1 - x, z - O0, O1 - z) != 0:
                continue
            lo = min(int(T[g.ix(x + dx, z + dz)]) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            for y in range(max(lo - 1, FLOOR - 24), FLOOR):
                c.set(x, y, z, "dark_prismarine" if y == FLOOR - 1 else
                      "polished_andesite" if (FLOOR - y) % 6 == 0 else mix(x, y, z, kit.MASONRY))
    f = c.frame(0, FLOOR + 1, 0)
    for x, z in ((O0 + 2, O0 + 2), (O1 - 2, O0 + 2), (O0 + 2, O1 - 2), (O1 - 2, O1 - 2)):
        parts.stone_lantern(f, x, z)


def structures(c, g, T) -> None:
    promenade(c, g, T)
    # the way in: landing, gate, and the stair that goes down to the south
    gx, gz = GATE
    for z in range(O1 + 1, gz + 4):
        for x in range(gx - 4, gx + 5):
            c.set(x, FLOOR - 1, z, "stone_bricks")
            c.set(x, FLOOR, z, "polished_andesite" if abs(x - gx) == 4 else
                  "polished_diorite" if abs(x - gx) <= 1 else mix(x, 0, z, PAVE))
            for y in range(FLOOR + 1, FLOOR + 14):
                c.set(x, y, z, 0)
    parts.paifang(c.frame(gx, FLOOR + 1, gz))
    for k in range(1, 12):
        z = gz + 3 + k
        for x in range(gx - 3, gx + 4):
            y = FLOOR - k
            if c.get(x, y - 2, z) == 0 and k > 4:
                continue
            c.set(x, y, z, "stone_brick_stairs[facing=north]" if abs(x - gx) < 3 else "polished_andesite")
            c.set(x, y - 1, z, "stone_bricks")
            for yy in range(y + 1, y + 8):
                c.set(x, yy, z, 0)
    x, z, h = PAGODA
    parts.pagoda(c.frame(x, FLOOR + h + 1, z, 2), tiers=5, w0=5)
    x, z, h = PAVILION
    parts.pavilion(c.frame(x, FLOOR + h + 1, z, 1))


def build(preview: bool = False) -> Canvas:
    g = Grid(X0, X0, SIZE, SIZE)
    c = Canvas(X0, 32, X0, SIZE, 176, SIZE)
    top, bottom, mask, edge, flat, noise, shade, prom = landform(g)
    T = np.floor(top).astype(int)
    T = _Index(T, g)
    terrain.fill(c, g, top, bottom, mask, band_warp=noise[1], seed=903, deep_below=62, shade=shade,
                 protect=flat > 0.02, moss=g.fbm(26, 3, 991))
    terrain.dress_cliffs(c, g, top, mask, FLOOR + 5, seed=908, moss=noise[2])
    kit.pool(c, g, T.a, *POOL, level=FLOOR - 1)
    structures(c, g, T)
    fx, fz, fr, fh, d = FALL
    kit.waterfall(c, g, T.a, fx, fz, fh + 1, d, base=FLOOR - 1)

    def ground(x, z):
        return int(T[g.ix(x, z)])
    for k, (x, z, h) in enumerate([(-58, -44, 20), (-12, -50, 12), (30, -50, 12), (-54, 62, 20), (72, 60, 20),
                                   (-10, 74, 15), (28, 76, 15), (74, -20, 16)]):
        veg.blossom_tree(c, x, ground(x, z) + 1, z, height=h, spread=h * 0.5, pad=h * 0.3, seed=950 + k, trunk=1.5)
    for k, (x, z) in enumerate([(-50, -8), (-50, 30), (66, 14), (66, 44), (-20, 62), (38, 62)]):
        veg.bamboo(c, x, ground(x, z), z, seed=970 + k, count=12, radius=4)

    def keep_out(x, z):
        return (O0 - 7 <= x <= O1 + 7 and O0 - 7 <= z <= O1 + 7) or (abs(x - C) < 9 and z > O1) or \
            math.hypot(x - PAGODA[0], z - PAGODA[1]) < 14 or math.hypot(x - PAVILION[0], z - PAVILION[1]) < 12
    kit.scatter_pines(c, g, top, mask, flat, edge, seed=955, count=58, keep_out=keep_out)
    kit.ground_cover(c, g, top, mask, noise[1], seed=977)
    kit.sky_lanterns(c, C, C, 34, seed=909, r0=52, r1=84, y0=FLOOR + 14, y1=FLOOR + 44)
    veg.great_lantern(c, -52, FLOOR + 30, -52, 3)
    veg.great_lantern(c, 60, FLOOR + 26, 58, 3)
    # nothing of the sanctuary may reach into the plot's chunks: that space belongs to the player
    c.a[:, P0 - c.z0:P1 + 1 - c.z0, P0 - c.x0:P1 + 1 - c.x0] = 0
    if preview:
        for x in range(P0, P1 + 1):
            for z in range(P0, P1 + 1):
                ex, ez = x in (P0, P1), z in (P0, P1)
                c.set(x, FLOOR, z, "sea_lantern" if ex and ez else "dark_prismarine" if ex or ez else "grass_block")
                c.set(x, FLOOR - 1, z, "dirt")
                c.set(x, FLOOR - 2, z, "dirt")
                c.set(x, FLOOR - 3, z, "sand")
    return c


class _Index:
    """T[g.ix(x, z)] with the (zi, xi) tuple g.ix returns."""
    def __init__(self, a, g):
        self.a, self.g = a, g

    def __getitem__(self, zx):
        return self.a[zx[0], zx[1]]


if __name__ == "__main__":
    import shutil
    import time
    from wf import anvil, connect, render
    ROOT = Path(__file__).resolve().parents[2]
    t0 = time.time()
    if "--ship" in sys.argv:
        c = build()
        connect.fix(c)
        c.a[:, P0 - c.z0:P1 + 1 - c.z0, P0 - c.x0:P1 + 1 - c.x0] = 0
        out = ROOT / "src" / "main" / "resources" / "domain-scenery"
        if out.exists():
            shutil.rmtree(out)
        anvil.write_region_dir([c], out, level=9)
        print(sorted((p.name, p.stat().st_size) for p in out.iterdir()))
    else:
        c = build(preview=True)
        connect.fix(c)
        render.plan(c, ROOT / "run" / "previews" / "domain_plan.png", scale=2)
        if "--world" in sys.argv:
            anvil.write_region_dir([c], ROOT / "run" / "worldlab" / "bench_domain" / "region")
    print(f"done {time.time() - t0:.0f}s")
