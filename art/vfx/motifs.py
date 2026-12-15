"""Reusable shapes for VFX sprites, as distance fields on a paint.Canvas (see paint.py): flame tongues, lightning,
clouds, spirals, ground cracks, petals, the eight trigrams, seal-script-like runes, blades and feathers.
"""
import math

import numpy as np

from paint import Rand, arc, circle, fbm, polar, polygon, polyline, ring, rotated, seg, taper  # noqa: F401


def chain(c, pts, widths):
    """A tapered stroke through points: half-width widths[i] at pts[i]."""
    d = np.full(c.X.shape, 1e9)
    for i in range(len(pts) - 1):
        d = np.minimum(d, taper(c, pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], widths[i], widths[i + 1]))
    return d


def tongue(c, bx, by, length, width, lean=0.0, curl=0.0, steps=7, rot=0.0):
    """A flame tongue / lock of spirit hair: wide at the base (bx, by), tapering to a point, bending as it rises.
    lean: sideways drift over its length; curl: extra hook near the tip; rot: direction (0 = up, clockwise)."""
    pts, ws = [], []
    for i in range(steps + 1):
        t = i / steps
        x = lean * t * t * length + curl * math.sin(t * math.pi) * length * 0.35
        y = t * length
        s, co = math.sin(rot), math.cos(rot)
        pts.append((bx + x * co + y * s, by - x * s + y * co))
        ws.append(width * (1 - t) ** 0.85 * (0.75 + 0.25 * math.cos(t * math.pi * 0.5)))
    return chain(c, pts, ws)


def flames(c, x0, x1, base_y, height, n, seed, lean=0.0, width=None, rot=0.0):
    """A row of flame tongues along a baseline from x0 to x1 (a mane, a fire, a crest)."""
    rnd = Rand(seed)
    d = np.full(c.X.shape, 1e9)
    width = width or (x1 - x0) / n * 0.62
    for k in range(n):
        x = x0 + (x1 - x0) * (k + 0.5) / n + rnd.range(-0.04, 0.04) * (x1 - x0)
        h = height * rnd.range(0.55, 1.0) * (0.75 + 0.25 * math.sin(math.pi * (k + 0.5) / n))
        d = np.minimum(d, tongue(c, x, base_y, h, width * rnd.range(0.8, 1.15), lean + rnd.range(-0.12, 0.12),
                                 rnd.range(-0.5, 0.5), rot=rot))
    return d


def bolt_pts(ax, ay, bx, by, seed, jag=0.12, steps=9):
    rnd = Rand(seed)
    dx, dy = bx - ax, by - ay
    ln = math.hypot(dx, dy)
    nx, ny = -dy / ln, dx / ln
    pts = [(ax, ay)]
    for i in range(1, steps):
        t = i / steps + rnd.range(-0.3, 0.3) / steps
        o = rnd.range(-jag, jag) * ln
        pts.append((ax + dx * t + nx * o, ay + dy * t + ny * o))
    pts.append((bx, by))
    return pts


def bolt(c, ax, ay, bx, by, seed, jag=0.12, width=0.03, branches=2, steps=9):
    """A lightning bolt from a to b: jagged, thicker where it starts, with forks."""
    pts = bolt_pts(ax, ay, bx, by, seed, jag, steps)
    d = chain(c, pts, [width * (1 - 0.6 * i / (len(pts) - 1)) for i in range(len(pts))])
    rnd = Rand(seed + 99)
    for k in range(branches):
        i = 2 + int(rnd.next() * (len(pts) - 4))
        px, py = pts[i]
        ang = math.atan2(by - ay, bx - ax) + rnd.pick((-1, 1)) * rnd.range(0.4, 0.9)
        ln = math.hypot(bx - ax, by - ay) * rnd.range(0.18, 0.34)
        bp = bolt_pts(px, py, px + math.cos(ang) * ln, py + math.sin(ang) * ln, seed + 7 * k + 1, jag * 1.4, 4)
        d = np.minimum(d, chain(c, bp, [width * 0.55 * (1 - i / (len(bp) - 1)) for i in range(len(bp))]))
    return d


def cloud(c, cx, cy, w, h, seed, lobes=6):
    """An auspicious-cloud blob: overlapping circles along an ellipse, flat-bottomed."""
    rnd = Rand(seed)
    d = np.full(c.X.shape, 1e9)
    for k in range(lobes):
        t = (k + 0.5) / lobes
        x = cx + (t - 0.5) * w * 0.9
        r = h * (0.32 + 0.26 * math.sin(math.pi * t)) * rnd.range(0.85, 1.15)
        d = np.minimum(d, circle(c, r, x, cy + r * 0.35 + rnd.range(-0.02, 0.02)))
    d = np.minimum(d, np.maximum(np.abs(c.X - cx) - w * 0.45, np.abs(c.Y - cy) - h * 0.14))
    return d


def spiral(c, r0, r1, turns, w0, w1, rot=0.0, steps=40, cx=0.0, cy=0.0):
    """A spiral arm from radius r0 to r1 over `turns` (vortex arms, curling energy)."""
    pts, ws = [], []
    for i in range(steps + 1):
        t = i / steps
        r = r0 + (r1 - r0) * t
        a = rot + turns * 2 * math.pi * t
        pts.append((cx + r * math.sin(a), cy + r * math.cos(a)))
        ws.append(w0 + (w1 - w0) * t)
    return chain(c, pts, ws)


def cracks(c, seed, n=7, r0=0.05, r1=0.9, width=0.035, cx=0.0, cy=0.0):
    """Radial ground cracks from the centre: jagged, tapering, each with a fork."""
    rnd = Rand(seed)
    d = np.full(c.X.shape, 1e9)
    for k in range(n):
        a = 2 * math.pi * (k + rnd.range(-0.3, 0.3)) / n
        ln = r1 * rnd.range(0.6, 1.0)
        bx, by = cx + math.sin(a) * ln, cy + math.cos(a) * ln
        d = np.minimum(d, bolt(c, cx + math.sin(a) * r0, cy + math.cos(a) * r0, bx, by, seed * 31 + k, 0.1,
                               width * rnd.range(0.7, 1.1), branches=2, steps=6))
    return d


def petal(c, length, width, rot=0.0, cx=0.0, cy=0.0, point=1.0):
    """A petal / leaf / lens with its base at (cx, cy), pointing along rot. point > 1 sharpens the tip."""
    u, v = rotated(c, -rot, cx, cy)
    t = np.clip(v / length, 0, 1)
    half = width * 0.5 * np.sin(np.pi * t ** (1.0 / point)) ** 0.8
    d = np.abs(u) - half
    outside = np.hypot(u, np.where(v < 0, v, v - length))
    return np.where((v < 0) | (v > length), outside, d)


def trigram_ring(c, r0, r1, rot=0.0, n=8, span=0.26):
    """The eight trigrams around a circle: three stacked bars each (solid = yang, broken = yin), heaven first."""
    patterns = [(1, 1, 1), (0, 1, 1), (1, 0, 1), (0, 0, 1), (1, 1, 0), (0, 1, 0), (1, 0, 0), (0, 0, 0)]
    r, ang = polar(c)
    d = np.full(c.X.shape, 1e9)
    bar = (r1 - r0) / 5.0
    for k in range(n):
        a = rot + 2 * math.pi * k / n
        da = np.abs((ang - a + math.pi) % (2 * math.pi) - math.pi)
        for j in range(3):
            rc = r0 + bar * (0.5 + 2 * j)
            dd = np.maximum(np.abs(r - rc) - bar * 0.5, (da - span) * r)
            if not patterns[k % 8][j]:
                dd = np.maximum(dd, (span * 0.22 - da) * r)
            d = np.minimum(d, dd)
    return d


def rune(c, cx, cy, size, seed, rot=0.0):
    """A seal-script-like glyph: a few strokes on a 3x3 grid (decoration, not writing)."""
    rnd = Rand(seed)
    u, v = rotated(c, -rot, cx, cy)
    d = np.full(c.X.shape, 1e9)
    g = [-size / 2, 0.0, size / 2]

    def stroke(ax, ay, bx, by):
        px, py = u - ax, v - ay
        dx, dy = bx - ax, by - ay
        t = np.clip((px * dx + py * dy) / max(dx * dx + dy * dy, 1e-12), 0, 1)
        return np.hypot(px - dx * t, py - dy * t)
    for _ in range(4 + int(rnd.next() * 2)):
        if rnd.next() < 0.5:
            y = rnd.pick(g)
            a, b = sorted((rnd.pick(g), rnd.pick(g)))
            if a == b:
                a, b = g[0], g[2]
            d = np.minimum(d, stroke(a, y, b, y))
        else:
            x = rnd.pick(g)
            a, b = sorted((rnd.pick(g), rnd.pick(g)))
            if a == b:
                a, b = g[0], g[2]
            d = np.minimum(d, stroke(x, a, x, b))
    return d


def rune_ring(c, r, n, size, seed, rot=0.0):
    d = np.full(c.X.shape, 1e9)
    for k in range(n):
        a = rot + 2 * math.pi * k / n
        d = np.minimum(d, rune(c, r * math.sin(a), r * math.cos(a), size, seed + k * 13, rot=a))
    return d


def ticks(c, r0, r1, n, rot=0.0, width=0.0):
    """Radial tick marks between two radii."""
    r, ang = polar(c)
    a = (ang - rot) % (2 * math.pi / n)
    a = np.minimum(a, 2 * math.pi / n - a)
    return np.maximum(a * r - width, np.maximum(r0 - r, r - r1))


def rays(c, n, r0, r1, w0, w1, rot=0.0, seed=None):
    """n tapered rays from radius r0 to r1 (starbursts). With a seed the lengths vary."""
    rnd = Rand(seed) if seed is not None else None
    d = np.full(c.X.shape, 1e9)
    for k in range(n):
        a = rot + 2 * math.pi * k / n
        ln = r1 * (rnd.range(0.55, 1.0) if rnd else 1.0)
        d = np.minimum(d, taper(c, r0 * math.sin(a), r0 * math.cos(a), ln * math.sin(a), ln * math.cos(a), w0, w1))
    return d


def blade(c, y0, y1, width, tip=0.2, cx=0.0):
    """A straight double-edged blade along the Y axis from y0 (guard) to y1 (point): signed distance."""
    t1 = y1 - (y1 - y0) * tip
    pts = [(cx - width, y0), (cx - width, t1), (cx, y1), (cx + width, t1), (cx + width, y0)]
    return polygon(c, pts)


def feather(c, bx, by, length, width, rot=0.0):
    """One feather: a long pointed vane from its quill base (bx, by) along rot. Signed distance."""
    u, v = rotated(c, -rot, bx, by)
    t = np.clip(v / length, 0, 1)
    half = width * 0.5 * (np.sin(np.pi * t ** 0.7) ** 0.6) * (1 - 0.35 * t)
    inside = (v >= 0) & (v <= length)
    return np.where(inside, np.abs(u) - half, np.hypot(u, np.where(v < 0, v, v - length)))
