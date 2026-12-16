"""Heavenly Tribulation: the art of the realm breakthroughs (docs/HEAVENLY_TRIBULATION.md).

Light pieces (light.py) come in two kinds: neutral ones, shown in any realm's colour, and painted ones that belong to a
single realm. Solid things (pillars, the great seal, petals, cranes) are models (tribulation_models.py).

    py art/vfx/tribulation.py [name ...]     previews only, in build/vfx-preview/trib (nothing is registered)
"""
import math
import sys

import numpy as np
from PIL import Image

import calligraphy as C
import light as L
import motifs as M
import paint as P
from kit import PREVIEW
from light import GOLD_FIRE, JADE_LIGHT, Field, fall

TAU = 2 * math.pi


def merge(*imgs):
    """Light images over one another."""
    acc, al = None, None
    for im in imgs:
        a = np.asarray(im).astype(float)
        rgb, k = a[..., :3] / 255, np.where(a[..., 3] > 0, (a[..., 3] + 3) / 256, 0)
        if acc is None:
            acc, al = rgb * k[..., None], k
        else:
            acc = acc * (1 - k[..., None]) + rgb * k[..., None]
            al = al * (1 - k) + k
    return L.encode(acc / np.maximum(al, 1e-6)[..., None], al)


def down(c, f):
    """A supersampled field averaged to final pixels."""
    return np.broadcast_to(f, c.X.shape).astype(float).reshape(c.h, P.SS, c.w, P.SS).mean(axis=(1, 3))


_INK = {}


def stamp(F, glyph, cx, cy, size, rot=0.0, gain=1.0):
    """A character on the field; `rot` clockwise, 0 = upright."""
    if glyph not in _INK:
        _INK[glyph] = C.ink(glyph, 120, 5.4)[0]
    ink = _INK[glyph]
    u, v = P.rotated(F, rot, cx, cy)
    x, y = (u / size + 0.5) * 120 - 0.5, (0.5 - v / size) * 120 - 0.5
    xi, yi = np.clip(np.round(x).astype(int), 0, 119), np.clip(np.round(y).astype(int), 0, 119)
    inside = (x > 0) & (x < 119) & (y > 0) & (y < 119)
    F.put(np.where(inside, ink[yi, xi], 0), gain)


def inscription(F, r, n, size, gain=1.0, order=tuple(C.GLYPHS)):
    for k in range(n):
        a = TAU * k / n
        stamp(F, order[k % len(order)], r * math.sin(a), r * math.cos(a), size, a, gain)


def rings(F, *specs):
    """(radius, half width, reach, gain) ..."""
    for r, w, reach, g in specs:
        F.glow(P.ring(F, r), w, reach, g)


# ====================================================================== neutral pieces
def glow():
    c = Field(256)
    r = np.hypot(c.X, c.Y)
    c.put(np.clip(1 - r, 0, 1) ** 2.4 * 0.95)
    return c.neutral(white=0.9)


def orb():
    c = Field(64)
    r = np.hypot(c.X, c.Y)
    c.put(np.clip(1 - r, 0, 1) ** 2.0 * 0.8)
    c.put(fall(r, 0.16, 0.42))
    return c.neutral(white=0.55)


def glint():
    c = Field(64)
    ax, ay = np.abs(c.X), np.abs(c.Y)
    c.put(np.clip(1 - ax, 0, 1) ** 2.2 * np.exp(-(ay / 0.035) ** 1.4))
    c.put(np.clip(1 - ay, 0, 1) ** 2.2 * np.exp(-(ax / 0.035) ** 1.4))
    r = np.hypot(c.X, c.Y)
    c.put(np.clip(1 - r / 0.5, 0, 1) ** 2.2 * 0.8)
    return c.neutral(white=0.6)


def beam():
    """A column of light: hot thread in the middle, streaming filaments, flared foot, fading into the sky."""
    c = Field(64, 256)
    h = c.h / c.w
    y = (c.Y / h + 1) / 2                       # 0 foot .. 1 top
    wid = 0.5 + 0.36 * np.exp(-y / 0.05)
    x = np.abs(c.X) / wid
    v = np.clip(1 - x, 0, 1) ** 1.8 * 0.55 + np.exp(-(x / 0.22) ** 2) * 0.75
    v = v * (0.72 + 0.6 * P.fbm(c.X * 9 + 3, c.Y * 0.9, 21, 2))
    c.put(v * fall(y, 0.45, 1.0))
    return c.neutral(white=0.82)


def rays(n=26, seed=4):
    """A fan of light shafts of uneven length, to turn slowly behind a bright thing."""
    c = Field(256)
    r, a = P.polar(c)
    rnd = P.Rand(seed)
    v = np.zeros(r.shape)
    for k in range(n):
        a0 = TAU * (k + rnd.range(-0.3, 0.3)) / n
        wide, ln, g = rnd.range(0.035, 0.11), rnd.range(0.55, 1.0), rnd.range(0.35, 0.85)
        da = np.abs((a - a0 + math.pi) % TAU - math.pi)
        v = np.maximum(v, np.clip(1 - da / wide, 0, 1) ** 1.3 * np.clip(1 - r / ln, 0, 1) ** 1.2 * g)
    c.put(np.maximum(v, np.clip(1 - r / 0.4, 0, 1) ** 2))
    return c.neutral(white=0.8)


def ring():
    """A thin ring of light with a softer one inside it (ground rings, halos)."""
    c = Field(192)
    rings(c, (0.90, 0.008, 0.07, 1.0), (0.80, 0.0, 0.03, 0.5))
    return c.neutral(white=0.7)


def ripple():
    """Rings on water: several crests, the outer ones fainter."""
    c = Field(192)
    r, a = P.polar(c)
    wob = 0.012 * np.sin(a * 5 + 1) + 0.008 * np.sin(a * 9)
    for k, (rr, g) in enumerate(((0.93, 0.55), (0.76, 0.8), (0.55, 0.55), (0.36, 0.35))):
        c.glow(np.abs(r - rr - wob * (1 + k * 0.4)), 0.004, 0.06, g)
    return c.neutral(white=0.8)


def wall(seed=3):
    """A wall of light for shockwaves: a hot foot, licking streaks above it (wraps round)."""
    c = Field(512, 96)
    h = c.h / c.w
    u, y = (c.X + 1) / 2, (c.Y / h + 1) / 2

    def wrap(f, s, yy):
        # noise that closes on itself: sampled on a circle
        return P.fbm(np.cos(u * TAU) * f + 60, np.sin(u * TAU) * f + 60 + yy, s, 3)
    top = 0.25 + 0.75 * wrap(9, seed, 0) ** 1.2
    v = np.clip(1 - y / top, 0, 1) ** 1.5 * (0.45 + 0.8 * wrap(34, seed + 5, y * 0.7))
    c.put(np.maximum(v, np.exp(-y / 0.06)))
    return c.neutral(white=0.85)


def streak():
    """A rushing thread of energy, pointed at both ends, the head (right) brighter."""
    c = Field(192, 24)
    h = c.h / c.w
    t = (c.X + 1) / 2
    env = np.clip(t, 0, 1) ** 1.4 * fall(t, 0.9, 1.0)
    d = np.abs(c.Y / h)
    c.put(np.clip(1 - d / np.maximum(0.02, env), 0, 1) ** 1.5 * env * 0.8)
    c.put(np.exp(-(d / np.maximum(0.02, 0.28 * env)) ** 2) * env)
    return c.neutral(white=0.62)


def rain():
    c = Field(16, 96)
    h = c.h / c.w
    y = (c.Y / h + 1) / 2
    c.put(np.exp(-(c.X / 0.2) ** 2) * np.sin(math.pi * np.clip(y, 0, 1)) ** 1.5 * 0.7)
    return c.neutral(white=0.9)


def swirl(arms=5, seed=8):
    """Streams of light winding in to a centre (energy being drawn in; turn it and shrink it)."""
    c = Field(256)
    r, a = P.polar(c)
    tw = a + 3.1 * np.log(np.maximum(r, 0.02) + 0.12)
    v = np.zeros(r.shape)
    rnd = P.Rand(seed)
    for k in range(arms * 3):
        a0 = TAU * k / (arms * 3) + rnd.range(-0.12, 0.12)
        g = (0.95, 0.45, 0.3)[k % 3] * rnd.range(0.8, 1.0)
        wide = (0.20, 0.10, 0.06)[k % 3]
        da = np.abs((tw - a0 + math.pi) % TAU - math.pi) * (0.35 + r)
        v = np.maximum(v, np.clip(1 - da / wide, 0, 1) ** 1.8 * g * fall(r, rnd.range(0.55, 0.75), 1.0))
    c.put(v * (0.55 + 0.6 * P.fbm(c.X * 5 + 9, c.Y * 5 + 9, 4)))
    c.put(np.clip(1 - r / 0.22, 0, 1) ** 1.6)
    return c.neutral(white=0.8)


# ---------------------------------------------------------------------- lightning
def _bolt_path(x0, y0, x1, y1, rnd, jag, depth):
    pts, amp = [(x0, y0), (x1, y1)], jag
    for _ in range(depth):
        out = [pts[0]]
        for a, b in zip(pts, pts[1:]):
            dx, dy = b[0] - a[0], b[1] - a[1]
            ln = max(math.hypot(dx, dy), 1e-6)
            k, t = rnd.range(-amp, amp), rnd.range(0.4, 0.6)
            out += [(a[0] + dx * t - dy / ln * k, a[1] + dy * t + dx / ln * k), b]
        pts, amp = out, amp * 0.56
    return pts


def _draw_path(c, pts, w0, w1, reach, gain):
    n = len(pts) - 1
    d = np.full(c.X.shape, 9.0)
    for i in range(n):
        wa, wb = w0 + (w1 - w0) * i / n, w0 + (w1 - w0) * (i + 1) / n
        (ax, ay), (bx, by) = pts[i], pts[i + 1]
        rows = np.where((c.Y[:, 0] >= min(ay, by) - reach * 1.2) & (c.Y[:, 0] <= max(ay, by) + reach * 1.2))[0]
        if not len(rows):
            continue
        s = slice(rows[0], rows[-1] + 1)
        px, py, dx, dy = c.X[s] - ax, c.Y[s] - ay, bx - ax, by - ay
        t = np.clip((px * dx + py * dy) / max(dx * dx + dy * dy, 1e-12), 0, 1)
        d[s] = np.minimum(d[s], np.hypot(px - dx * t, py - dy * t) - (wa + (wb - wa) * t))
    c.glow(d, 0.0, reach * 0.26, gain, power=1.6)
    c.glow(d, 0.0, reach, gain * 0.42, power=2.2)


def bolt(seed):
    """Lightning from the sky: one trunk, forks that thin out, light around it. Strikes at the foot's middle."""
    c = Field(160, 480)
    rnd = P.Rand(seed * 77 + 5)
    h = 3.0
    trunk = _bolt_path(rnd.range(-0.25, 0.25), h, 0, -h, rnd, 0.55, 7)
    _draw_path(c, trunk, 0.010, 0.020, 0.50, 1.0)
    for _ in range(8):
        x, y = trunk[int(len(trunk) * rnd.range(0.1, 0.8))]
        side = 1 if rnd.next() < 0.5 else -1
        ln = rnd.range(0.7, 1.7)
        br = _bolt_path(x, y, max(-0.95, min(0.95, x + side * ln * 0.6)), y - ln, rnd, 0.24, 4)
        _draw_path(c, br, 0.006, 0.0005, 0.22, 0.8)
        if rnd.next() < 0.7:
            x2, y2 = br[len(br) // 2]
            _draw_path(c, _bolt_path(x2, y2, max(-0.97, min(0.97, x2 + side * ln * 0.35)), y2 - ln * 0.3, rnd, 0.1, 3), 0.003, 0.0, 0.13, 0.65)
    c.I = c.I * fall(np.abs(c.X), 0.86, 1.0) * fall(c.Y, h * 0.9, h)        # nothing is cut off at the frame
    return c.neutral(white=0.66)


def _line(c, pts):
    d = np.full(c.X.shape, 9.0)
    for a, b in zip(pts, pts[1:]):
        d = np.minimum(d, P.seg(c, a[0], a[1], b[0], b[1]))
    return d


def arc(seed):
    """An electric arc between two points (the middles of the left and right edges)."""
    c = Field(256, 64)
    h = c.h / c.w
    rnd = P.Rand(seed * 31 + 9)
    main = _bolt_path(-1, 0, 1, 0, rnd, 0.15, 7)
    d = _line(c, main)
    c.glow(d, 0.003, 0.034, 1.0, power=1.6)
    c.glow(d, 0.0, 0.17, 0.35)
    for _ in range(3):
        x, y = main[int(len(main) * rnd.range(0.15, 0.75))]
        side = 1 if rnd.next() < 0.5 else -1
        c.glow(_line(c, _bolt_path(x, y, x + rnd.range(0.1, 0.3), side * rnd.range(0.1, 0.2), rnd, 0.05, 3)), 0.001, 0.028, 0.7, power=1.5)
    c.I = c.I * fall(np.abs(c.Y) / h, 0.8, 1.0)
    return c.neutral(white=0.62)


# ---------------------------------------------------------------------- cloud
def puff(seed):
    """A puff of cloud lit from above. Its greys take the tint, so one puff is mist, storm or smoke."""
    c = Field(96)
    rnd = P.Rand(seed * 13 + 2)
    dens = np.zeros(c.X.shape)
    for _ in range(9):
        a, rr = rnd.range(0, TAU), rnd.range(0.0, 0.42)
        cx, cy, s = math.cos(a) * rr * 1.15, math.sin(a) * rr * 0.7, rnd.range(0.26, 0.5)
        dens = np.maximum(dens, np.clip(1 - np.hypot(c.X - cx, c.Y - cy) / s, 0, 1) ** 0.7)
    n = P.fbm(c.X * 3.2 + seed * 7 + 20, c.Y * 3.2 + 20, seed, 4)
    dens = np.clip(dens * 1.25 - (1 - n) * 0.62, 0, 1)
    up = np.roll(dens, 5 * P.SS, axis=0)
    lit = np.clip(0.5 + (dens - up) * 1.2 + c.Y * 0.25 + (n - 0.5) * 0.5, 0, 1)
    v = 0.48 + 0.42 * down(c, lit)
    return L.encode(np.repeat(v[..., None], 3, axis=2), np.clip(down(c, dens) * 1.5, 0, 0.9) * down(c, fall(np.hypot(c.X, c.Y), 0.7, 1.0)))


def _canopy(seed=6):
    """Fields of the storm overhead: cloud density and how much light reaches each part from the eye."""
    c = Field(320)
    r, a = P.polar(c)
    tw = a + 2.2 * np.log(np.maximum(r, 0.01) + 0.2)
    x, y = np.cos(tw) * (r * 3.2 + 1.4), np.sin(tw) * (r * 3.2 + 1.4)
    n = P.fbm(x * 1.7 + 40, y * 1.7 + 40, seed, 5)
    bands = 0.5 + 0.5 * np.sin(tw * 5 + n * 4.5)
    dens = np.clip(n * 0.85 + bands * 0.4 - 0.28, 0, 1) * (1 - fall(r, 0.05, 0.17))
    rim = fall(r + (n - 0.5) * 0.5, 0.60, 0.98)
    return c, r, n, bands, dens, rim


def smoke(seed):
    """A bank of storm cloud: near black below, a cold violet light on its shoulders. Takes no colour."""
    c = Field(128)
    rnd = P.Rand(seed * 29 + 5)
    dens = np.zeros(c.X.shape)
    for _ in range(15):
        a, rr = rnd.range(0, TAU), rnd.range(0.0, 0.46)
        cx, cy, s = math.cos(a) * rr * 1.3, math.sin(a) * rr * 0.72, rnd.range(0.2, 0.46)
        dens = np.maximum(dens, np.clip(1 - np.hypot(c.X - cx, c.Y - cy) / s, 0, 1) ** 0.6)
    n = P.fbm(c.X * 3.4 + seed * 11 + 20, c.Y * 3.4 + 20, seed + 3, 5)
    dens = np.clip(dens * 1.45 - (1 - n) * 0.8, 0, 1)
    up = np.roll(dens, 6 * P.SS, axis=0)
    t = down(c, np.clip(0.30 + (dens - up) * 1.5 + c.Y * 0.3 + (n - 0.5) * 0.9, 0, 1))[..., None]
    dark, mid, lit = L.hexc("0C0B1A"), L.hexc("2A2648"), L.hexc("6A6299")
    rgb = np.where(t < 0.55, dark + (mid - dark) * t / 0.55, mid + (lit - mid) * (t - 0.55) / 0.45)
    return L.encode(rgb, np.clip(down(c, dens) * 2.1, 0, 0.95) * down(c, fall(np.hypot(c.X, c.Y), 0.66, 1.0)))


def ink():
    """Ink spreading in the air: the dark that heaven's handwriting stands on, so light reads against a bright sky."""
    c = Field(256)
    r, a = P.polar(c)
    n = P.fbm(c.X * 2.6 + 30, c.Y * 2.6 + 30, 21, 5)
    fine = P.fbm(np.cos(a) * 5 + r * 1.5 + 20, np.sin(a) * 5 + r * 1.5 + 20, 8, 4)
    edge = fall(r + (n - 0.5) * 0.42 + (fine - 0.5) * 0.20, 0.50, 0.86)
    # a few drops thrown off the rim
    rnd = P.Rand(44)
    drops = np.zeros(r.shape)
    for _ in range(26):
        b, q, s = rnd.range(0, TAU), rnd.range(0.74, 0.95), rnd.range(0.006, 0.026)
        drops = np.maximum(drops, fall(np.hypot(c.X - math.cos(b) * q, c.Y - math.sin(b) * q), s * 0.5, s))
    wash = 0.78 + 0.22 * np.clip((n - 0.3) * 2, 0, 1)
    t = down(c, np.clip(r * 0.9 + (n - 0.5) * 0.8, 0, 1))[..., None]
    rgb = L.hexc("080A12") * (1 - t) + L.hexc("1E2338") * t
    return L.encode(rgb, np.clip(down(c, np.maximum(edge * wash, drops * 0.8)), 0, 0.9))


def canopy():
    c, r, n, bands, dens, rim = _canopy()
    t = down(c, np.clip(0.25 + (n - 0.45) * 1.5 + (bands - 0.5) * 0.35, 0, 1))[..., None]
    dark, mid, lit = L.hexc("0B0A18"), L.hexc("262342"), L.hexc("5A5388")
    rgb = np.where(t < 0.5, dark + (mid - dark) * t * 2, mid + (lit - mid) * (t - 0.5) * 2)
    return L.encode(rgb, np.clip(down(c, dens * 1.7), 0, 0.97) * down(c, rim))


def canopy_lit():
    """The same storm lit from inside: shown over the canopy for a tick or two when lightning runs through it."""
    c, r, n, bands, dens, rim = _canopy()
    edge = np.clip(1 - np.abs(dens - 0.42) / 0.16, 0, 1)
    c.put((edge * 0.75 + dens * 0.35) * rim * np.clip(1.15 - r, 0, 1))
    c.put(np.clip(1 - r / 0.26, 0, 1) ** 1.7)
    return c.neutral(white=0.8)


def flame_wall(k, n=6):
    """One frame of a ring of flames (wraps round, loops): the aura that stands around a cultivator."""
    c = Field(256, 96)
    h = c.h / c.w
    u, y = (c.X + 1) / 2, (c.Y / h + 1) / 2
    v = np.zeros(u.shape)
    rnd = P.Rand(19)
    for _ in range(26):
        # a tongue rises, leans and thins once per loop
        u0, t0, tall, wide = rnd.next(), rnd.next(), rnd.next(), rnd.next()
        t = (k / n + t0) % 1
        hgt = (0.45 + 0.55 * tall) * (0.55 + 0.45 * math.sin(math.pi * t))
        base = y - t * 0.35
        w = 0.034 * np.clip(1 - base / hgt, 0, 1) ** 0.8 * (1 if wide < 0.6 else 0.6)
        du = np.abs((u - u0 - 0.04 * math.sin(TAU * (t + t0)) * np.clip(y, 0, 1) + 0.5) % 1 - 0.5)
        v = np.maximum(v, np.clip(1 - du / np.maximum(w, 1e-4), 0, 1) ** 1.1 * (base > -0.1) * math.sin(math.pi * t) ** 0.6 * np.clip(1.15 - y, 0, 1))
    c.put(np.maximum(v, np.exp(-y / 0.10) * 0.7))
    return c.neutral(white=0.82)


# ---------------------------------------------------------------------- formations any realm can wear
def sigil_outer():
    c = Field(384)
    rings(c, (0.965, 0.004, 0.03, 1.0), (0.755, 0.003, 0.025, 0.9), (0.94, 0.0, 0.012, 0.6), (0.715, 0.0, 0.014, 0.5))
    inscription(c, 0.852, 16, 0.17, 0.95)
    for k in range(16):
        a = TAU * (k + 0.5) / 16
        c.glow(P.circle(c, 0.006, 0.852 * math.sin(a), 0.852 * math.cos(a)), 0.004, 0.03, 0.9)
    c.glow(M.ticks(c, 0.69, 0.712, 96), 0.001, 0.008, 0.7)
    c.bloom(6, 0.8)
    return c.neutral(white=0.8)


def sigil_inner():
    c = Field(320)
    c.glow(P.star_lines(c, 9, 0.93, 4), 0.003, 0.024, 0.85)
    rings(c, (0.95, 0.004, 0.03, 1.0), (0.42, 0.003, 0.03, 0.9), (0.36, 0.0, 0.02, 0.6))
    for k in range(9):
        cx, cy = 0.68 * math.sin(TAU * k / 9), 0.68 * math.cos(TAU * k / 9)
        c.glow(P.ring(c, 0.07, 0.0, cx, cy), 0.002, 0.02, 0.8)
        c.glow(P.circle(c, 0.02, cx, cy), 0.0, 0.03, 0.9)
    c.bloom(6, 0.8)
    return c.neutral(white=0.8)


# ====================================================================== Qi Awakening
def petal_dist(c, r0, r1, half, rot):
    """A lotus petal from r0 to r1 pointing at `rot`, `half` = half its angle where it is widest."""
    r, a = P.polar(c)
    da = np.abs((a - rot + math.pi) % TAU - math.pi)
    t = np.clip((r - r0) / (r1 - r0), 0, 1)
    d = (da - half * np.sin(math.pi * t ** 0.75) ** 0.8) * np.maximum(r, 0.05)
    return np.where((r < r0) | (r > r1), np.maximum(d, np.maximum(r0 - r, r - r1)), d)


def breath_circle():
    """The lotus on the ground under the cultivator: two rows of petals, dew, ripples."""
    c = Field(384)
    r, a = P.polar(c)
    for n, r0, r1, half, off, g in ((12, 0.30, 0.86, 0.25, 0.5, 0.75), (12, 0.22, 0.66, 0.24, 0.0, 1.0)):
        for k in range(n):
            rot = TAU * (k + off) / n
            d = petal_dist(c, r0, r1, half, rot)
            c.put(np.where(d <= 0, np.clip((r - r0) / (r1 - r0), 0, 1) ** 1.6 * 0.30, 0), g)
            c.glow(np.abs(d), 0.002, 0.022, g)
            da = np.abs((a - rot + math.pi) % TAU - math.pi) * r
            c.put(np.where(d <= 0, np.clip(1 - da / 0.006, 0, 1) * np.clip((r1 - r) / 0.3, 0, 1) * 0.45, 0), g)
    rings(c, (0.95, 0.003, 0.03, 0.9), (0.905, 0.0, 0.015, 0.5), (0.20, 0.003, 0.03, 0.9))
    for k in range(24):
        ang = TAU * (k + 0.5) / 24
        c.glow(P.circle(c, 0.004, 0.927 * math.sin(ang), 0.927 * math.cos(ang)), 0.002, 0.018, 0.9)
    c.put(np.clip(1 - r / 0.2, 0, 1) ** 1.2 * 0.5)
    c.bloom(6, 0.7)
    return c.ramp(JADE_LIGHT)


# ====================================================================== Foundation
def earth_array():
    """The array under the pillars: heaven round, earth square, eight trigrams, the nine palaces. Jade with gold."""
    j, g = Field(448), Field(448)
    rings(j, (0.975, 0.004, 0.022, 1.0), (0.945, 0.0, 0.012, 0.6), (0.70, 0.003, 0.02, 0.9))
    tri = M.trigram_ring(j, 0.745, 0.90, 0.0, 8, 0.24)
    g.glow(np.abs(tri + 0.006), 0.002, 0.012, 0.95)
    g.put(fall(tri, -0.012, 0.0) * 0.36)
    for rot, gn in ((math.pi / 4, 0.95), (0, 0.6)):
        j.glow(P.polyline(j, P.ngon_pts(4, 0.70, rot), closed=True), 0.003, 0.02, gn)
    q = 0.70 / math.sqrt(2)
    box = np.maximum(np.abs(j.X), np.abs(j.Y)) - q
    for k in (-1, 1):
        for d in (np.abs(j.X - k * q / 3), np.abs(j.Y - k * q / 3)):
            j.glow(np.maximum(d, box), 0.002, 0.014, 0.65)
    cells = [(-1, 1), (0, 1), (1, 1), (1, 0), (1, -1), (0, -1), (-1, -1), (-1, 0)]
    for (x, y), name in zip(cells, ("qi", "shen", "dan", "xian", "tian", "ling", "ying", "shen")):
        stamp(g, name, x * q * 2 / 3, y * q * 2 / 3, 0.17, 0, 0.5)
    j.glow(M.ticks(j, 0.915, 0.94, 72), 0.001, 0.007, 0.7)
    rings(g, (0.145, 0.004, 0.02, 1.0))
    j.put(np.clip(1 - np.hypot(j.X, j.Y), 0, 1) * 0.12)
    j.bloom(6, 0.7)
    g.bloom(6, 0.8)
    return merge(j.ramp(JADE_LIGHT), g.ramp(GOLD_FIRE))


def seal_print():
    """What the great seal leaves in the ground: a square frame of light around the character for foundation."""
    c = Field(320)
    box = np.maximum(np.abs(c.X), np.abs(c.Y))
    c.glow(np.abs(box - 0.84), 0.028, 0.03, 1.0)
    c.glow(np.abs(box - 0.73), 0.005, 0.02, 0.9)
    stamp(c, "ji", 0, 0, 1.34, 0, 1.0)
    worn = P.fbm(c.X * 7 + 25, c.Y * 7 + 25, 12, 3)
    c.I = c.I * np.clip(0.55 + (worn - 0.28) * 2.4, 0.25, 1)
    c.bloom(8, 0.9)
    return c.ramp(GOLD_FIRE)


def chain(n=7):
    """Links of light, drawn taut between two pillars (repeats along its length)."""
    c = Field(256, 32)
    for k in range(n):
        x = -1 + (2 * k + 1) / n
        d = np.hypot(np.maximum(np.abs(c.X - x) - 0.062, 0), c.Y) - 0.045
        c.glow(np.abs(d), 0.008, 0.03, 0.95)
    for k in range(n + 1):
        c.glow(np.hypot(np.maximum(np.abs(c.X + 1 - 2 * k / n) - 0.075, 0), c.Y), 0.010, 0.03, 0.95)
    c.glow(np.abs(c.Y), 0, 0.12, 0.3)
    return c.neutral(white=0.8)


# ====================================================================== Core Formation
def mandala_outer():
    """The burning wheel: an inscribed band between rings, spokes of light, hooked flames along its edge."""
    c = Field(448)
    r, a = P.polar(c)
    rings(c, (0.865, 0.006, 0.03, 1.0), (0.845, 0.0, 0.012, 0.6), (0.655, 0.005, 0.026, 1.0), (0.63, 0.0, 0.012, 0.6))
    inscription(c, 0.752, 18, 0.165, 1.0)
    for k in range(18):
        s, co = math.sin(TAU * (k + 0.5) / 18), math.cos(TAU * (k + 0.5) / 18)
        c.glow(P.seg(c, s * 0.665, co * 0.665, s * 0.838, co * 0.838), 0.002, 0.012, 0.55)
    c.glow(M.ticks(c, 0.60, 0.625, 108), 0.001, 0.007, 0.7)
    sweep = a + np.clip(r - 0.87, 0, 1) * 3.4                     # the flames are all blown the same way round
    for k in range(36):
        tall = 0.06 + 0.065 * (0.5 + 0.5 * math.sin(k * 2.4)) * (1.4 if k % 4 == 0 else 1)
        t = (r - 0.87) / tall
        da = np.abs((sweep - TAU * k / 36 + math.pi) % TAU - math.pi)
        c.put(np.where((t > 0) & (t < 1), np.clip(1 - da / (0.085 * np.clip(1 - t, 0, 1) ** 0.8 + 1e-4), 0, 1) ** 0.9 * (1 - 0.45 * t), 0))
    c.bloom(7, 0.85)
    return c.ramp(GOLD_FIRE)


def mandala_mid():
    """Lotus and star lattice turning against the wheel."""
    c = Field(384)
    r, _ = P.polar(c)
    c.glow(P.star_lines(c, 16, 0.94, 7), 0.002, 0.014, 0.6)
    c.glow(P.star_lines(c, 8, 0.94, 3), 0.003, 0.022, 0.95)
    for n, r0, r1, half, off, g in ((16, 0.46, 0.80, 0.17, 0.5, 0.6), (16, 0.36, 0.64, 0.18, 0, 0.9)):
        for k in range(n):
            d = petal_dist(c, r0, r1, half, TAU * (k + off) / n)
            c.put(np.where(d <= 0, np.clip((r - r0) / (r1 - r0), 0, 1) ** 2 * 0.35, 0), g)
            c.glow(np.abs(d), 0.002, 0.016, g)
    rings(c, (0.955, 0.005, 0.03, 1.0), (0.35, 0.004, 0.025, 1.0), (0.315, 0.0, 0.012, 0.6))
    for k in range(8):
        c.glow(P.circle(c, 0.016, 0.94 * math.sin(TAU * k / 8), 0.94 * math.cos(TAU * k / 8)), 0.004, 0.04, 1.0)
    c.bloom(7, 0.8)
    return c.ramp(GOLD_FIRE)


def mandala_inner():
    """The sun in the middle of the wheel: long and short blades, the furnace ring."""
    c = Field(256)
    for n, r1, w, off, g in ((24, 0.98, 0.030, 0, 0.9), (24, 0.74, 0.045, 0.5, 0.75)):
        for k in range(n):
            s, co = math.sin(TAU * (k + off) / n), math.cos(TAU * (k + off) / n)
            c.glow(P.taper(c, 0.44 * s, 0.44 * co, r1 * s, r1 * co, w, 0.001), 0.0, 0.02, g)
    rings(c, (0.43, 0.012, 0.04, 1.0), (0.34, 0.003, 0.03, 0.8))
    c.bloom(6, 0.8)
    return c.ramp(GOLD_FIRE)


def sun(k, n=8):
    """One frame of the burning pill: cells of fire rolling over a ball, hotter where they part."""
    c = Field(112)
    R = 0.80
    r = np.hypot(c.X, c.Y)
    z = np.sqrt(np.clip(1 - (r / R) ** 2, 0, 1))
    lon, lat = np.arctan2(c.X / R, np.maximum(z, 1e-3)), c.Y / R
    ph = k / n
    # the fire moves by a fixed step over the loop; the two ends are cross-faded so it closes
    x = lon * 2.1 + ph * 4 + 50
    n1 = P.fbm(x, lat * 4.2 + 29, 3, 3) * (1 - ph) + P.fbm(x - 4, lat * 4.2 + 29, 3, 3) * ph
    vein = np.clip(1 - np.abs(n1 - 0.5) / 0.09, 0, 1)
    c.put(np.clip((0.44 + 0.34 * (n1 - 0.3) + vein * 0.5 + 0.30 * (1 - z) ** 2) * (r < R), 0, 1))
    c.glow(np.abs(r - R), 0.012, 0.05, 0.95)
    c.put(np.where(r >= R, np.clip(1 - (r - R) / (1 - R), 0, 1) ** 2 * 0.6, 0))
    return c.ramp(GOLD_FIRE)


def halo():
    """The halo behind a cultivator who has formed a core: a thin sun ring with nine flames."""
    c = Field(256)
    rings(c, (0.66, 0.012, 0.05, 1.0), (0.59, 0.0, 0.02, 0.6))
    for off, r1, w, g in ((0, 0.95, 0.045, 0.95), (0.5, 0.82, 0.025, 0.8)):
        for k in range(9):
            s, co = math.sin(TAU * (k + off) / 9), math.cos(TAU * (k + off) / 9)
            c.glow(P.taper(c, 0.70 * s, 0.70 * co, r1 * s, r1 * co, w, 0.002), 0.0, 0.03, g)
    c.bloom(8, 0.9)
    return c.ramp(GOLD_FIRE)


# ====================================================================== building
def cached(key, fn, *args):
    """Images are kept in build/vfx-cache until one of the painters' sources changes (painting them all takes minutes)."""
    import hashlib
    import inspect
    import pickle
    src = "".join(inspect.getsource(m) for m in (L, C, P, M)) + HELPERS + inspect.getsource(fn) + repr(args) + key
    file = PREVIEW.parent / "vfx-cache" / (key + "-" + hashlib.sha1(src.encode()).hexdigest()[:16] + ".pkl")
    if file.exists():
        return pickle.loads(file.read_bytes())
    out = fn(*args)
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_bytes(pickle.dumps(out))
    return out


HELPERS = "".join(__import__("inspect").getsource(f) for f in (merge, down, stamp, inscription, rings, _bolt_path, _draw_path, _line, _canopy, petal_dist))


def inspect_src(fn):
    """A short tag of a function's source, for loops whose painter is called indirectly."""
    import hashlib
    import inspect
    return "-" + hashlib.sha1(inspect.getsource(fn).encode()).hexdigest()[:8]


def flame_loop():
    return [flame_wall(k) for k in range(6)]


def sun_loop():
    return [sun(k) for k in range(8)]


LIGHTS = {
    # id: (kind, purpose, painter)
    "glow": ("quad", "Soft glow, any colour", glow),
    "orb": ("quad", "Bright mote with a white heart, any colour", orb),
    "glint": ("quad", "Four-pointed glint, any colour", glint),
    "beam": ("post", "Column of light, any colour", beam),
    "rays": ("quad", "Fan of light shafts, any colour", rays),
    "ring": ("quad", "Thin ring of light, any colour", ring),
    "ripple": ("quad", "Rings on water, any colour", ripple),
    "wall": ("tube", "Shockwave: a ring-shaped wall of light, any colour", wall),
    "streak": ("quad", "Rushing thread of energy (head at +X), any colour", streak),
    "rain": ("quad", "Streak of rain or falling light, any colour", rain),
    "swirl": ("quad", "Energy winding in to a centre, any colour", swirl),
    "canopy": ("quad", "Storm over a tribulation (seen from below)", canopy),
    "canopy_lit": ("quad", "The storm lit from inside, any colour", canopy_lit),
    "ink": ("quad", "Ink spreading in the air behind heaven's handwriting (dark, takes no colour)", ink),
    "sigil_outer": ("quad", "Heavenly formation, inscribed outer ring, any colour", sigil_outer),
    "sigil_inner": ("quad", "Heavenly formation, inner star, any colour", sigil_inner),
    "breath_circle": ("quad", "Qi Awakening: lotus on the ground", breath_circle),
    "earth_array": ("quad", "Foundation: the array under the pillars", earth_array),
    "seal_print": ("quad", "Foundation: the print of the great seal", seal_print),
    "chain": ("quad", "Chain of light along X, any colour", chain),
    "mandala_outer": ("quad", "Core Formation: burning inscribed wheel", mandala_outer),
    "mandala_mid": ("quad", "Core Formation: lotus lattice", mandala_mid),
    "mandala_inner": ("quad", "Core Formation: sun blades", mandala_inner),
    "halo": ("quad", "Core Formation: halo behind the cultivator", halo),
}
REALM_GLYPHS = {"qi": "Qi Awakening (breath)", "ji": "Foundation Establishment (foundation)", "dan": "Core Formation (elixir)",
                "ying": "Nascent Soul (infant)", "ling": "Spirit Ascension (spirit)", "xian": "Immortal (immortal)",
                "tian": "Celestial Sovereign (heaven)", "shen": "Divinity (god)"}


def build(kit):
    import tribulation_models
    for name, (kind, purpose, fn) in LIGHTS.items():
        kit.light("trib/" + name, cached(name, fn), kind, purpose)
    for i in range(4):
        kit.light(f"trib/bolt_{i}", cached("bolt", bolt, i + 1), "post", "Lightning from the sky, any colour")
    for i in range(3):
        kit.light(f"trib/arc_{i}", cached("arc", arc, i + 1), "quad", "Electric arc along X, any colour")
        kit.light(f"trib/smoke_{i}", cached("smoke", smoke, i + 1), "quad", "Bank of storm cloud (dark, takes no colour)")
        kit.light(f"trib/puff_{i}", cached("puff", puff, i + 1), "quad", "Puff of mist, storm or smoke, any colour")
    kit.light("trib/flames", None, "tube", "Aura: a ring of flames, any colour", loop=cached("flames" + inspect_src(flame_wall), flame_loop), frametime=2)
    kit.light("trib/sun", None, "quad", "Core Formation: the burning pill", loop=cached("sun" + inspect_src(sun), sun_loop), frametime=2)
    for g, what in REALM_GLYPHS.items():
        kit.light(f"trib/glyph_{g}", None, "quad", f"Heaven's handwriting: {what}, any colour", frames=cached("glyph", C.frames, g, 12))
    return tribulation_models.build(kit)


def preview(names, every, file):
    out = PREVIEW / "trib"
    out.mkdir(parents=True, exist_ok=True)
    cell, cols = 300, 8
    sheet = Image.new("RGBA", (cell * cols, cell * ((len(names) + cols - 1) // cols)), (30, 34, 58, 255))
    for i, n in enumerate(names):
        im = every[n]()
        s = min((cell - 10) / im.width, (cell - 10) / im.height)
        big = im.resize((int(im.width * s), int(im.height * s)), Image.NEAREST if s > 1 else Image.BOX)
        sheet.alpha_composite(big, ((i % cols) * cell + (cell - big.width) // 2, (i // cols) * cell + (cell - big.height) // 2))
    sheet.save(out / file)
    print(out / file)


if __name__ == "__main__":
    every = {k: (lambda k=k, f=v[2]: cached(k, f)) for k, v in LIGHTS.items()}
    every.update({f"bolt_{i}": (lambda i=i: cached("bolt", bolt, i + 1)) for i in range(4)})
    every.update({f"arc_{i}": (lambda i=i: cached("arc", arc, i + 1)) for i in range(3)})
    every.update({f"puff_{i}": (lambda i=i: cached("puff", puff, i + 1)) for i in range(3)})
    every.update({f"smoke_{i}": (lambda i=i: cached("smoke", smoke, i + 1)) for i in range(3)})
    every.update({"flames": lambda: flame_wall(2), "sun": lambda: sun(0)})
    preview(sys.argv[1:] or list(every), every, "sheet.png")
