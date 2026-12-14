"""Custom vegetation: blossom trees with cloud-pad canopies, layered conifers, bamboo, shrubs and ground cover.

Every tree is grown from a few design numbers (height, lean, branch count, pad size) plus a seed, so a grove
never repeats a tree. Leaves are placed softly: they never replace architecture or rock.
"""
from __future__ import annotations

import math
import random

from .blocks import bid


def _ball(c, x: float, y: float, z: float, r: float, block, soft: bool = False) -> None:
    put = c.soft if soft else c.set
    ir = int(math.ceil(r))
    for dx in range(-ir, ir + 1):
        for dy in range(-ir, ir + 1):
            for dz in range(-ir, ir + 1):
                if dx * dx + dy * dy + dz * dz <= r * r + 0.3:
                    put(int(round(x)) + dx, int(round(y)) + dy, int(round(z)) + dz, block)


def _limb(c, p0, p1, bend, r0: float, r1: float, wood, steps: int | None = None) -> None:
    """A curved limb from p0 to p1 (quadratic curve pulled toward `bend`), radius r0 -> r1."""
    n = steps or int(max(abs(p1[0] - p0[0]), abs(p1[1] - p0[1]), abs(p1[2] - p0[2])) * 1.6) + 2
    for k in range(n + 1):
        t = k / n
        a, b, cc = (1 - t) ** 2, 2 * t * (1 - t), t * t
        x = a * p0[0] + b * bend[0] + cc * p1[0]
        y = a * p0[1] + b * bend[1] + cc * p1[1]
        z = a * p0[2] + b * bend[2] + cc * p1[2]
        _ball(c, x, y, z, r0 + (r1 - r0) * t, wood)


def _pad(c, x: float, y: float, z: float, r: float, leaves, rng: random.Random, flat: float = 0.42) -> None:
    """A cloud pad: a wide dome of leaves, flat underneath, ragged at the rim."""
    ir = int(math.ceil(r)) + 1
    ry = max(2.0, r * flat)
    for dx in range(-ir, ir + 1):
        for dz in range(-ir, ir + 1):
            d2 = (dx * dx + dz * dz) / (r * r)
            if d2 > 1.15:
                continue
            edge = rng.random() * 0.22
            for dy in range(-1, int(ry) + 2):
                yy = dy / ry
                v = d2 + (yy * yy if dy >= 0 else (yy * 2.2) ** 2)
                if v <= 1.0 - edge:
                    c.soft(int(round(x)) + dx, int(round(y)) + dy, int(round(z)) + dz, leaves)


def blossom_tree(c, x: int, y: int, z: int, height: int = 30, spread: float = 16, pad: float = 9, seed: int = 0,
                 wood: str = "dark_oak_wood", leaves: str = "cherry_leaves", lean: float | None = None,
                 trunk: float = 2.6, flat: float = 0.58) -> None:
    """A great blossom tree: a leaning, tapering trunk with flared roots, 4-6 sweeping limbs and cloud pads."""
    rng = random.Random(seed * 7919 + x * 31 + z)
    wood_id, leaf_id = bid(wood), bid(leaves)
    lean = rng.uniform(0, math.tau) if lean is None else lean
    lx, lz = math.cos(lean), math.sin(lean)
    th = height * 0.55
    top = (x + lx * height * 0.22, y + th, z + lz * height * 0.22)
    bend = (x - lx * height * 0.10, y + th * 0.55, z - lz * height * 0.10)
    _limb(c, (x, y - 1, z), top, bend, trunk, trunk * 0.62, wood_id)
    # roots: more of them opposite the lean
    for k in range(6):
        a = lean + math.pi + (k - 2.5) * 0.9 + rng.uniform(-0.2, 0.2)
        rl = trunk * rng.uniform(1.8, 2.8)
        _limb(c, (x, y + 2, z), (x + math.cos(a) * rl, y - 2, z + math.sin(a) * rl),
              (x + math.cos(a) * rl * 0.6, y + 1.5, z + math.sin(a) * rl * 0.6), trunk * 0.55, 0.9, wood_id)
    n = rng.randint(4, 6)
    for k in range(n):
        a = lean + k * math.tau / n + rng.uniform(-0.35, 0.35)
        reach = spread * rng.uniform(0.55, 1.0)
        rise = height * rng.uniform(0.12, 0.42)
        t0 = rng.uniform(0.62, 1.0)
        start = (x + (top[0] - x) * t0, y + th * t0, z + (top[2] - z) * t0)
        end = (start[0] + math.cos(a) * reach, y + th + rise, start[2] + math.sin(a) * reach)
        mid = (start[0] + math.cos(a) * reach * 0.55, start[1] + rise * 0.15, start[2] + math.sin(a) * reach * 0.55)
        _limb(c, start, end, mid, trunk * 0.5, 0.8, wood_id)
        pr = pad * rng.uniform(0.75, 1.15)
        _pad(c, end[0], end[1], end[2], pr, leaf_id, rng, flat)
        for _ in range(rng.randint(1, 2)):          # overlapping companions make a cloud, not a disc
            oa = rng.uniform(0, math.tau)
            _pad(c, end[0] + math.cos(oa) * pr * 0.7, end[1] + rng.uniform(1.5, pr * 0.45),
                 end[2] + math.sin(oa) * pr * 0.7, pr * rng.uniform(0.5, 0.7), leaf_id, rng, flat)
        if rng.random() < 0.7:      # a smaller pad partway along
            _pad(c, mid[0] + rng.uniform(-2, 2), mid[1] + 2, mid[2] + rng.uniform(-2, 2), pr * 0.6, leaf_id, rng, flat)
    _pad(c, top[0], top[1] + height * 0.3, top[2], pad * 1.1, leaf_id, rng, flat)
    _pad(c, top[0] + lx * 3, top[1] + height * 0.3 + pad * 0.4, top[2] + lz * 3, pad * 0.65, leaf_id, rng, flat)
    _limb(c, top, (top[0], top[1] + height * 0.3, top[2]), (top[0] + lx * 2, top[1] + height * 0.15, top[2] + lz * 2),
          trunk * 0.5, 0.8, wood_id)


def pine(c, x: int, y: int, z: int, height: int = 18, seed: int = 0, log: str = "spruce_log",
         leaves: str = "spruce_leaves", width: float = 1.0) -> None:
    """A layered conifer: separate tiers of boughs two blocks apart, widening downward, with drooping tips and
    the trunk showing between the tiers."""
    rng = random.Random(seed * 104729 + x * 17 + z)
    log_id, leaf_id = bid(log), bid(leaves)
    for k in range(height):
        c.set(x, y + k, z, log_id)
    bare = max(3, int(height * rng.uniform(0.22, 0.34)))
    top = y + height
    for dy in range(0, 3):
        c.soft(x, top + dy, z, leaf_id)
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        c.soft(x + dx, top, z + dz, leaf_id)
    tiers = max(3, (height - bare) // 2)
    rmax = max(2.6, height * 0.21) * width
    for k in range(1, tiers + 1):
        yy = top - k * 2
        rr = 1.4 + (rmax - 1.4) * (k / tiers) ** 0.85 + rng.uniform(-0.3, 0.3)
        ir = int(math.ceil(rr))
        for dx in range(-ir, ir + 1):
            for dz in range(-ir, ir + 1):
                d = math.hypot(dx, dz)
                if d == 0:
                    continue
                # boughs reach further along the axes and diagonals alternately: a star, not a disc
                lobe = 0.75 + 0.25 * math.cos(4 * math.atan2(dz, dx) + (k % 2) * math.pi / 4 * 4)
                if d <= rr * lobe + 0.35:
                    c.soft(x + dx, yy, z + dz, leaf_id)
                    if d > rr * lobe - 1.0 and rr > 2.6:
                        c.soft(x + dx, yy - 1, z + dz, leaf_id)
                elif d <= rr * 0.45:
                    c.soft(x + dx, yy + 1, z + dz, leaf_id)


def cliff_pine(c, x: int, y: int, z: int, height: int = 10, seed: int = 0, lean: float | None = None) -> None:
    """A wind-shaped mountain pine: a leaning trunk carrying a few flat pads of needles."""
    blossom_tree(c, x, y, z, height=height, spread=height * 0.75, pad=height * 0.42, seed=seed, wood="spruce_wood",
                 leaves="spruce_leaves", lean=lean, trunk=1.1, flat=0.3)


def bamboo(c, x: int, y: int, z: int, seed: int = 0, count: int = 9, radius: float = 3.0) -> None:
    """A clump of bamboo stalks of different heights."""
    rng = random.Random(seed * 31337 + x * 13 + z)
    for _ in range(count):
        bx = x + int(round(rng.gauss(0, radius * 0.5)))
        bz = z + int(round(rng.gauss(0, radius * 0.5)))
        top = c.top(bx, bz, y + 3)
        if top < y - 3 or c.get(bx, top + 1, bz) != 0:
            continue
        h = rng.randint(7, 15)
        for k in range(h):
            lv = "large" if k >= h - 2 else "small" if k >= h - 4 else "none"
            c.soft(bx, top + 1 + k, bz, f"bamboo[age=1,leaves={lv},stage=0]")


def shrub(c, x: int, y: int, z: int, seed: int = 0, leaves: str = "azalea_leaves", r: float = 1.6) -> None:
    rng = random.Random(seed + x * 7 + z * 3)
    lid = bid(leaves)
    ir = int(math.ceil(r))
    for dx in range(-ir, ir + 1):
        for dz in range(-ir, ir + 1):
            for dy in range(0, ir + 1):
                if dx * dx + dz * dz + dy * dy * 1.6 <= r * r + rng.uniform(-0.6, 0.4):
                    c.soft(x + dx, y + dy, z + dz, lid)


def boulder(c, x: int, y: int, z: int, r: float = 2.2, seed: int = 0, blocks_=("stone", "andesite", "tuff")) -> None:
    rng = random.Random(seed + x * 11 + z * 5)
    ir = int(math.ceil(r)) + 1
    sx, sy, sz = rng.uniform(0.8, 1.3), rng.uniform(0.6, 0.9), rng.uniform(0.8, 1.3)
    for dx in range(-ir, ir + 1):
        for dz in range(-ir, ir + 1):
            for dy in range(-1, ir + 1):
                if (dx / sx) ** 2 + (dy / sy) ** 2 + (dz / sz) ** 2 <= r * r + rng.uniform(-0.8, 0.3):
                    c.set(x + dx, y + dy, z + dz, rng.choice(blocks_))


def sky_lantern(c, x: int, y: int, z: int, big: bool = False) -> None:
    """A floating festival lantern (light source)."""
    if not big:
        c.soft(x, y + 1, z, "mangrove_slab[type=bottom]")
        c.soft(x, y, z, "ochre_froglight")
        c.soft(x, y - 1, z, "mangrove_trapdoor[half=top,open=false]")
        return
    for dy in range(0, 3):
        for dx in range(-1, 2):
            for dz in range(-1, 2):
                if abs(dx) + abs(dz) < 2:
                    c.soft(x + dx, y + dy, z + dz, "ochre_froglight" if dy != 1 or (dx, dz) == (0, 0) else "shroomlight")
    for dx, dz in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        for dy in range(0, 3):
            c.soft(x + dx, y + dy, z + dz, "mangrove_fence")
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            c.soft(x + dx, y + 3, z + dz, "mangrove_slab[type=bottom]")
            c.soft(x + dx, y - 1, z + dz, "mangrove_slab[type=top]")
    c.soft(x, y + 4, z, "gold_block")
    c.soft(x, y - 2, z, "iron_chain")
    c.soft(x, y - 3, z, "red_candle[candles=3,lit=false]") if False else c.soft(x, y - 3, z, "mangrove_fence")


def great_lantern(c, x: int, y: int, z: int, r: int = 3) -> None:
    """A great festival lantern: a glowing paper globe with gold hoops, dark caps and a red tassel. y = centre."""
    import math
    for dx in range(-r, r + 1):
        for dy in range(-r, r + 1):
            for dz in range(-r, r + 1):
                d = math.sqrt(dx * dx + (dy * 1.12) ** 2 + dz * dz)
                if d > r + 0.3:
                    continue
                shell = d > r - 0.9
                if not shell:
                    c.soft(x + dx, y + dy, z + dz, "shroomlight")
                elif dy == 0 or (abs(dx) == abs(dz) and r >= 3):
                    c.soft(x + dx, y + dy, z + dz, "gold_block" if dy == 0 else "bamboo_mosaic")
                else:
                    c.soft(x + dx, y + dy, z + dz, "ochre_froglight")
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            c.set(x + dx, y + r, z + dz, "mangrove_planks")
            c.set(x + dx, y - r, z + dz, "mangrove_planks")
    c.set(x, y + r + 1, z, "gold_block")
    c.set(x, y + r + 2, z, "iron_chain")
    c.set(x, y - r - 1, z, "gold_block")
    for k in range(2, 5):
        c.set(x, y - r - k, z, "mangrove_fence")
    c.set(x, y - r - 5, z, "red_wool")
    c.set(x, y - r - 6, z, "red_wool")
    c.set(x, y - r - 7, z, "mangrove_fence")


def crystal(c, x: int, y: int, z: int, h: int, r: float = 2.0, lean=(0.0, 0.0), block: str = "amethyst_block") -> None:
    """One spirit crystal: a tapering four-sided shard along a leaning axis, with a cluster on its tip."""
    import math
    cx = cz = 0
    for t in range(h + 1):
        rad = r * (1 - t / (h + 1)) ** 0.7 + 0.15
        cx, cz = int(round(x + lean[0] * t)), int(round(z + lean[1] * t))
        n = int(math.ceil(rad))
        for dx in range(-n, n + 1):
            for dz in range(-n, n + 1):
                if abs(dx) + abs(dz) <= rad * 1.3 and max(abs(dx), abs(dz)) <= rad:
                    c.set(cx + dx, y + t, cz + dz, block)
    c.soft(cx, y + h + 1, cz, "amethyst_cluster[facing=up]")


def crystal_cluster(c, x: int, y: int, z: int, h: int = 14, seed: int = 0) -> None:
    """A formation of spirit crystals growing from a geode base: one tall shard, four to six lesser ones leaning
    outward, a calcite and basalt collar, hidden light so the formation glows."""
    import math
    rng = random.Random(seed)
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            d = math.hypot(dx, dz) + rng.uniform(-0.6, 0.6)
            if d <= 4:
                c.set(x + dx, y - 1, z + dz, "smooth_basalt" if d > 2.6 else "calcite")
                if 2.2 < d <= 3.4 and rng.random() < 0.45:
                    c.soft(x + dx, y, z + dz, rng.choice(["smooth_basalt", "calcite", "amethyst_block"]))
    a0 = rng.uniform(0, math.tau)
    crystal(c, x, y, z, h, r=max(1.6, h / 7), lean=(math.cos(a0) * 0.08, math.sin(a0) * 0.08))
    n = rng.randint(4, 6)
    for k in range(n):
        a = a0 + math.tau * k / n + rng.uniform(-0.3, 0.3)
        hh = int(h * rng.uniform(0.3, 0.62))
        d = rng.uniform(1.5, 2.8)
        crystal(c, int(round(x + math.cos(a) * d)), y, int(round(z + math.sin(a) * d)), hh, r=max(1.0, hh / 6),
                lean=(math.cos(a) * rng.uniform(0.25, 0.5), math.sin(a) * rng.uniform(0.25, 0.5)))
    for dx, dz in ((3, 0), (-3, 0), (0, 3), (0, -3)):
        c.soft(x + dx, y + 2, z + dz, "light[level=13]")
