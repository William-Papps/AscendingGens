"""Shared architectural helpers: weathered material mixes, the four sides of a rectangular building, platforms,
balustrades and stairs. Dimensions always come from the design that calls them."""
from __future__ import annotations

import hashlib

from .blocks import bid
from .roof import family


def rnd(x: int, y: int, z: int, salt: int = 0) -> float:
    """Deterministic 0..1 per position."""
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    h = (h ^ (h >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65536.0


def mix(x: int, y: int, z: int, parts: list, salt: int = 0):
    """parts: [(block, weight), ...] -> one block, stable per position."""
    total = sum(w for _, w in parts)
    r = rnd(x, y, z, salt) * total
    for b, w in parts:
        r -= w
        if r < 0:
            return b
    return parts[-1][0]


def sides(f, a: int, b: int):
    """Yields (frame, half_length, distance) for the four sides of a rectangle with half extents a (x) and b (z).
    In each side frame the wall runs along local x at local z = -distance, and outward is local -z."""
    yield f.frame(0, 0, 0, 0), a, b        # north face
    yield f.frame(0, 0, 0, 1), b, a        # east face
    yield f.frame(0, 0, 0, 2), a, b        # south face
    yield f.frame(0, 0, 0, 3), b, a        # west face


def tier(f, a: int, b: int, y0: int, h: int, body: list, cap: str, base: str | None = None) -> None:
    """One platform tier: a solid slab of stone with a base course and a projecting cap lip."""
    capf = family(cap)
    for x in range(-a, a + 1):
        for z in range(-b, b + 1):
            edge = abs(x) == a or abs(z) == b
            for y in range(y0, y0 + h):
                if not edge and y < y0 + h - 1:
                    f.set(x, y, z, body[0][0])
                elif y == y0 and base and edge:
                    f.set(x, y, z, base)
                elif y == y0 + h - 1:
                    f.set(x, y, z, cap if not edge else capf["full"])
                else:
                    f.set(x, y, z, mix(x, y, z, body))
    # the lip: a slab course one block out, level with the top course
    for x in range(-a - 1, a + 2):
        for z in range(-b - 1, b + 2):
            if abs(x) == a + 1 or abs(z) == b + 1:
                f.soft(x, y0 + h - 1, z, f"{capf['slab']}[type=top]")


def balustrade(f, a: int, b: int, y: int, post: str, rail: str, cap: str, every: int = 4, gaps=()) -> None:
    """A railing around a rectangle. gaps: [(side, lo, hi)] in side-frame x where the rail is left open."""
    for k, (s, half, dist) in enumerate(sides(f, a, b)):
        for x in range(-half, half + 1):
            if any(g[0] == k and g[1] <= x <= g[2] for g in gaps):
                continue
            is_post = (x + half) % every == 0 or abs(x) == half or any(
                g[0] == k and (x == g[1] - 1 or x == g[2] + 1) for g in gaps)
            if is_post:
                s.set(x, y, -dist, post)
                s.set(x, y + 1, -dist, cap)
            else:
                s.set(x, y, -dist, rail)


def flight(f, x1: int, x2: int, z_top: int, y_top: int, rise: int, stairs: str, fill: str, dz: int = -1) -> None:
    """A straight flight going down from (z_top, y_top) outward (dz=-1: toward -z). Stairs face up the flight."""
    facing = "south" if dz < 0 else "north"
    for k in range(rise):
        z = z_top + dz * (k + 1)
        y = y_top - k - 1
        for x in range(x1, x2 + 1):
            f.set(x, y, z, f"{stairs}[facing={facing}]")
            for yy in range(y - 1, y_top - rise - 1, -1):
                f.set(x, yy, z, fill)


def tier_rect(f, x1: int, z1: int, x2: int, z2: int, y0: int, h: int, body: list, cap: str, base: str | None = None) -> None:
    """A platform tier over an arbitrary rectangle (see tier)."""
    capf = family(cap)
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            edge = x in (x1, x2) or z in (z1, z2)
            for y in range(y0, y0 + h):
                if y == y0 + h - 1:
                    f.set(x, y, z, capf["full"])
                elif not edge:
                    f.set(x, y, z, body[0][0])
                elif y == y0 and base:
                    f.set(x, y, z, base)
                else:
                    f.set(x, y, z, mix(x, y, z, body))
    for x in range(x1 - 1, x2 + 2):
        for z in range(z1 - 1, z2 + 2):
            if x in (x1 - 1, x2 + 1) or z in (z1 - 1, z2 + 1):
                f.soft(x, y0 + h - 1, z, f"{capf['slab']}[type=top]")


def rail_rect(f, x1: int, z1: int, x2: int, z2: int, y: int, post: str, rail: str, cap: str, every: int = 4,
              gaps=()) -> None:
    """A balustrade on the edge of a rectangle. gaps: [(side, lo, hi)], side in "nsew", lo..hi along that edge."""
    def cell(side, t):
        return {"n": (t, z1), "s": (t, z2), "w": (x1, t), "e": (x2, t)}[side]
    for side, lo, hi in (("n", x1, x2), ("s", x1, x2), ("w", z1, z2), ("e", z1, z2)):
        mid = (lo + hi) // 2
        for t in range(lo, hi + 1):
            g = [gp for gp in gaps if gp[0] == side]
            if any(gp[1] <= t <= gp[2] for gp in g):
                continue
            x, z = cell(side, t)
            is_post = (t - mid) % every == 0 or t in (lo, hi) or any(t in (gp[1] - 1, gp[2] + 1) for gp in g)
            if is_post:
                f.set(x, y, z, post)
                f.set(x, y + 1, z, cap)
            else:
                f.set(x, y, z, rail)
