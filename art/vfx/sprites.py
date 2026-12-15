"""The shared effect sprites: formations, rings, flashes, beams, decals, flames, clouds.

Each function paints one sprite (see paint.py: shapes as light, cut into a palette ramp). Sprites are grouped by what
they are, not by enchantment: choreographies combine them, tinted variants are separate sprites of the same painter.
"""
import math

import numpy as np

import paint as P
from motifs import blade, bolt, feather, chain, cloud, cracks, flames, petal, rays, rune_ring, spiral, ticks, tongue, trigram_ring
from paint import Canvas, Rand, circle, crescent, over, polar, ring, star_lines

TAU = 2 * math.pi


def angular(ang, seed, freqs=(3, 5, 8, 13, 21)):
    """Periodic noise around a circle, 0..1 (streaks in rings, ragged rims)."""
    rnd = Rand(seed)
    v = np.zeros_like(ang)
    tot = 0.0
    for k, f in enumerate(freqs):
        amp = 1.0 / (1 + k * 0.6)
        v = v + amp * np.sin(f * ang + rnd.range(0, TAU))
        tot += amp
    return v / tot * 0.5 + 0.5


# ---------------------------------------------------------------------- formations (ground / sky circles)
def formation_outer(ramp_lines, ramp_signs, size=128, seed=3):
    """The outer wheel of a celestial formation: a ticked double rim, the eight trigrams, a ring of seal glyphs."""
    g = Canvas(size)
    g.light(ring(g, 0.955, 0.012), 1.0)
    g.light(ring(g, 0.875, 0.0), 0.75)
    g.light(ticks(g, 0.885, 0.945, 72), 0.62, core=0.0, glow=g.px * 1.4)
    g.light(ring(g, 0.615, 0.008), 0.95)
    g.light(ring(g, 0.575, 0.0), 0.6)
    g.light(ring(g, 0.40, 0.006), 0.9)
    # eight spokes between the glyph ring and the trigram ring
    g.light(ticks(g, 0.40, 0.575, 8, rot=TAU / 16), 0.7, core=0.0, glow=g.px * 1.6)
    lines = g.render(ramp_lines)
    s = Canvas(size)
    s.light(trigram_ring(s, 0.665, 0.835), 1.0, core=0.0, glow=s.px * 2.0)
    s.light(rune_ring(s, 0.488, 8, 0.095, seed), 0.95, core=s.px * 0.35, glow=s.px * 1.8)
    return over(lines, s.render(ramp_signs))


def formation_inner(ramp_lines, ramp_core, size=96):
    """The inner wheel: an octagram, a lotus of eight petals and a taiji swirl. Turns against the outer wheel."""
    g = Canvas(size)
    g.light(ring(g, 0.95, 0.014), 1.0)
    g.light(star_lines(g, 8, 0.93, 3), 0.85, core=g.px * 0.3, glow=g.px * 2.0)
    g.light(ring(g, 0.50, 0.01), 0.9)
    lines = g.render(ramp_lines)
    s = Canvas(size)
    for k in range(8):
        d = petal(s, 0.30, 0.17, rot=TAU * k / 8, cx=0.17 * math.sin(TAU * k / 8), cy=0.17 * math.cos(TAU * k / 8), point=1.3)
        s.fill(d, 0.5, edge=0.95)
    s.light(spiral(s, 0.0, 0.15, 0.55, 0.05, 0.012), 1.0, core=0.0, glow=s.px * 1.6)
    s.light(spiral(s, 0.0, 0.15, 0.55, 0.05, 0.012, rot=math.pi), 1.0, core=0.0, glow=s.px * 1.6)
    return over(lines, s.render(ramp_core))


def seal(ramp, size=64, n=6, skip=2, seed=1):
    """A small sealing circle: a star polygon in a double ring (minor formations, charge marks)."""
    g = Canvas(size)
    g.light(ring(g, 0.92, 0.02), 1.0)
    g.light(ring(g, 0.78, 0.0), 0.7)
    g.light(star_lines(g, n, 0.76, skip), 0.9, core=g.px * 0.3, glow=g.px * 2.0)
    g.light(circle(g, 0.12), 1.0, core=0.0, glow=0.10)
    return g.render(ramp)


# ---------------------------------------------------------------------- rings and waves
def shock_ring(ramp, size=96, seed=7):
    """A shockwave: a hard bright front, its outer edge torn into teeth, thin streaks of light dragging behind it."""
    c = Canvas(size)
    r, ang = polar(c)
    front = 0.84
    c.light(np.abs(r - front), 1.0, core=0.026, glow=0.06)
    rnd = Rand(seed)
    for k in range(46):
        a = TAU * (k + rnd.range(-0.4, 0.4)) / 46
        r0 = front - rnd.range(0.10, 0.42)
        c.light(P.taper(c, r0 * math.sin(a), r0 * math.cos(a), front * math.sin(a), front * math.cos(a), 0.0, 0.016),
                rnd.range(0.45, 0.9), core=0.0, glow=0.028)
    for k in range(30):
        a = TAU * (k + rnd.range(-0.4, 0.4)) / 30
        r1 = front + rnd.range(0.05, 0.14)
        c.light(P.taper(c, front * math.sin(a), front * math.cos(a), r1 * math.sin(a), r1 * math.cos(a), 0.03, 0.0),
                0.8, core=0.0, glow=0.03)
    return c.render(ramp, haze=None)


def soft_ring(ramp, size=64):
    """A thin clean expanding ring (ripples, echoes, minor pulses)."""
    c = Canvas(size)
    c.light(ring(c, 0.88, 0.02), 1.0, glow=c.px * 3.0)
    c.light(ring(c, 0.74, 0.0), 0.5)
    return c.render(ramp)


def dust_ring(ramp, size=96, seed=4, lobes=15):
    """A ring of rolling dust: a broken wreath of billows, lit from above, with gaps where it has torn open."""
    c = Canvas(size)
    rnd = Rand(seed)
    body = np.full(c.X.shape, 1e9)
    lit = np.full(c.X.shape, 1e9)
    for k in range(lobes):
        if k % 5 == 3:
            continue
        a = TAU * (k + rnd.range(-0.3, 0.3)) / lobes
        for j in range(3):
            rr = 0.66 + rnd.range(-0.10, 0.14)
            aa = a + rnd.range(-0.16, 0.16)
            rad = rnd.range(0.09, 0.19)
            x, y = rr * math.sin(aa), rr * math.cos(aa)
            body = np.minimum(body, circle(c, rad, x, y))
            lit = np.minimum(lit, circle(c, rad * 0.6, x - rad * 0.2, y + rad * 0.24))
    r, _ = polar(c)
    tone = np.where(lit + 0.05 <= 0, 0.9, np.where(lit <= 0, 0.62, np.where(r < 0.6, 0.12, 0.38)))
    return P.shaded(c, body, tone, ramp)


# ---------------------------------------------------------------------- flashes and bursts
def flash_star(ramp, size=64, points=4):
    """An impact flash: a wide white-hot heart with long and short rays. Painted in a `bright` ramp it has no dark
    tone at all: for two ticks it is the lightest thing on screen."""
    c = Canvas(size)
    c.light(rays(c, points, 0.0, 0.98, 0.10, 0.0), 1.0, core=0.012, glow=0.11)
    c.light(rays(c, points, 0.0, 0.66, 0.08, 0.0, rot=math.pi / points), 1.0, core=0.008, glow=0.10)
    c.light(circle(c, 0.30), 1.0, core=0.0, glow=0.34)
    return c.render(ramp, cuts=(0.14, 0.30, 0.48, 0.66))


def burst(ramp, size=96, n=18, seed=2):
    """A radial burst of energy shards flying outwards (the release at an impact)."""
    c = Canvas(size)
    rnd = Rand(seed)
    for k in range(n):
        a = TAU * (k + rnd.range(-0.3, 0.3)) / n
        r0, r1 = rnd.range(0.22, 0.40), rnd.range(0.62, 0.98)
        c.light(P.taper(c, r0 * math.sin(a), r0 * math.cos(a), r1 * math.sin(a), r1 * math.cos(a), 0.0, rnd.range(0.022, 0.05)),
                rnd.range(0.75, 1.0), core=0.0, glow=0.05)
    return c.render(ramp)


def orb(ramp, size=32):
    """A mote of spirit energy: a round core with a four-point glint."""
    c = Canvas(size)
    c.light(circle(c, 0.26), 1.0, core=0.0, glow=0.42)
    c.light(rays(c, 4, 0.0, 0.92, 0.05, 0.0), 0.9, core=0.0, glow=0.12)
    return c.render(ramp)


def shard(ramp, w=16, h=32):
    """A sliver of light (sparks, splinters; stretch it for speed lines)."""
    c = Canvas(w, h)
    a = h / w
    c.light(P.taper(c, 0, -a * 0.9, 0, a * 0.2, 0.0, 0.32), 1.0, core=0.0, glow=0.5)
    c.light(P.taper(c, 0, a * 0.2, 0, a * 0.92, 0.32, 0.0), 1.0, core=0.0, glow=0.5)
    return c.render(ramp)


# ---------------------------------------------------------------------- beams, pillars, streaks
def pillar(ramp, w=32, h=128, seed=5):
    """A pillar of light standing on the ground: a white core inside a sheath, rising streaks alongside, a flared foot;
    the top frays into separate tongues (so stretching it upwards never shows a cut edge)."""
    c = Canvas(w, h)
    a = h / w
    t = (c.Y + a) / (2 * a)                       # 0 at the foot, 1 at the top
    fray = 0.10 * np.sin(c.X * 9.0 + 1.3) + 0.07 * np.sin(c.X * 17.0)
    top = np.clip((1.0 + fray - t) / 0.16, 0, 1)
    half = 0.50 + 0.42 * np.clip(1 - t / 0.07, 0, 1) ** 2
    d = np.abs(c.X) - half
    c.body(d, 0.42, lo=0.2, hi=1.0, mask=top > 0.5)
    c.body(d + 0.16, 0.2, lo=0.62, hi=1.0, mask=top > 0.2)
    rnd = Rand(seed)
    for k in range(10):
        x = rnd.pick((-1, 1)) * rnd.range(0.62, 0.94)
        y0 = rnd.range(-a, a * 0.7)
        c.light(P.seg(c, x, y0, x, y0 + rnd.range(0.4, 1.5)), rnd.range(0.5, 0.85), core=0.0, glow=0.09)
    return c.render(ramp, haze=None)


def ground_streak(ramp, w=24, h=96, seed=1):
    """A crackling line of energy racing along the ground (image top = its direction)."""
    c = Canvas(w, h)
    a = h / w
    d = bolt(c, 0.0, -a * 0.96, 0.0, a * 0.94, seed, jag=0.09, width=0.34, branches=4, steps=9)
    c.body(d, 0.26, lo=0.3, hi=1.0)
    c.light(d, 0.5, core=0.0, glow=0.16)
    return c.render(ramp, haze=None)


def lightning(ramp, w=48, h=128, seed=1):
    """A lightning bolt striking downwards (image bottom = where it lands)."""
    c = Canvas(w, h)
    a = h / w
    d = bolt(c, Rand(seed).range(-0.4, 0.4), a * 0.98, 0.0, -a * 0.98, seed, jag=0.11, width=0.11, branches=3, steps=10)
    c.light(d, 1.0, core=0.0, glow=0.13)
    return c.render(ramp)


def ribbon(ramp, w=96, h=24, seed=1):
    """A ribbon of energy for trails: bright and thick at its head (right), thinning to a wavering tail (left)."""
    c = Canvas(w, h)
    a = h / w
    pts, ws = [], []
    for i in range(13):
        t = i / 12
        pts.append((0.94 - 1.88 * t, a * 0.34 * math.sin(t * 7.0 + seed) * t))
        ws.append(a * 0.42 * (1 - t) ** 1.3)
    c.light(chain(c, pts, ws), 1.0, core=0.0, glow=a * 0.5)
    return c.render(ramp)


# ---------------------------------------------------------------------- ground decals
def crack_decal(ramp, size=128, seed=9):
    """Radial ground cracks glowing from within, around a scorched crater."""
    scorch = Canvas(size)
    r, ang = polar(scorch)
    edge = 0.30 + 0.09 * (angular(ang, seed, (3, 5, 7, 11)) - 0.5)
    scorch.fill(r - edge, 0.30)
    scorch.fill(r - edge * 0.62, 0.5)
    c = Canvas(size)
    c.light(cracks(c, seed, n=9, r0=0.04, r1=0.95, width=0.034), 1.0, core=0.0, glow=0.045)
    c.light(circle(c, 0.07), 1.0, core=0.0, glow=0.10)
    return over(scorch.render(P.SMOKE, haze=None), c.render(ramp))


# ---------------------------------------------------------------------- clouds, smoke, vortices
def vortex(ramp_cloud, ramp_lit, ramp_eye, size=128, arms=7, seed=6):
    """A sky vortex seen from below: billowing cloud arms winding into a glowing eye. The arms are lit from within:
    their inner reaches take the light of the eye, their outer ends stay storm-dark."""
    c = Canvas(size)
    rnd = Rand(seed)
    d = np.full(c.X.shape, 1e9)
    for k in range(arms):
        rot = TAU * k / arms + rnd.range(-0.12, 0.12)
        r0, turns, w = rnd.range(0.86, 0.98), rnd.range(0.50, 0.72), 0.105 * rnd.range(0.8, 1.2)
        pts, ws = [], []
        for i in range(41):
            t = i / 40
            rr = r0 + (0.20 - r0) * t ** 0.9
            a = rot + turns * TAU * t
            pts.append((rr * math.sin(a), rr * math.cos(a)))
            # billows: the width swells and pinches along the arm, and tapers at both ends
            ws.append(w * (0.25 + 0.75 * math.sin(math.pi * min(1, t * 1.25 + 0.08)) ** 0.7) * (1 + 0.32 * math.sin(t * 19 + k * 2.3)))
        d = np.minimum(d, chain(c, pts, ws))
    r, _ = polar(c)
    depth = np.clip(-d / 0.07, 0, 1)
    tone = 0.30 + 0.62 * depth - 0.22 * np.clip((r - 0.55) / 0.4, 0, 1)
    storm = P.shaded(c, d, tone, ramp_cloud)
    lit = P.shaded(c, np.maximum(d, r - 0.47), 0.36 + 0.6 * depth, ramp_lit)
    e = Canvas(size)
    e.light(ring(e, 0.20, 0.012), 1.0, glow=0.08)
    e.light(circle(e, 0.05), 0.75, core=0.0, glow=0.22)
    return over(storm, lit, e.render(ramp_eye))


def puff(ramp, size=48, seed=1, spread=1.0):
    """A puff of dust or cloud, lit from above, shadowed underneath."""
    c = Canvas(size)
    rnd = Rand(seed)
    body = np.full(c.X.shape, 1e9)
    lit = np.full(c.X.shape, 1e9)
    for k in range(7):
        a = TAU * k / 7 + rnd.range(-0.3, 0.3)
        rr = rnd.range(0.0, 0.42) * spread
        rad = rnd.range(0.26, 0.42) / (0.6 + 0.4 * spread)
        x, y = rr * math.sin(a), rr * math.cos(a) * 0.8
        body = np.minimum(body, circle(c, rad, x, y))
        lit = np.minimum(lit, circle(c, rad * 0.66, x - rad * 0.16, y + rad * 0.22))
    tone = np.where(lit + 0.09 <= 0, 0.9, np.where(lit <= 0, 0.62, np.where((c.Y < -0.18) & (body > -0.16), 0.12, 0.38)))
    return P.shaded(c, body, tone, ramp)


def cloud_bank(ramp, w=96, h=48, seed=2):
    """A bank of cloud: billows piled along a flat base, each lit on its upper left, the belly in shadow."""
    c = Canvas(w, h)
    a = h / w
    rnd = Rand(seed)
    body = np.full(c.X.shape, 1e9)
    lit = np.full(c.X.shape, 1e9)
    n = 9
    for k in range(n):
        t = (k + 0.5) / n
        x = (t - 0.5) * 1.62 + rnd.range(-0.04, 0.04)
        rad = a * (0.34 + 0.40 * math.sin(math.pi * t) ** 0.8) * rnd.range(0.8, 1.15)
        y = -a * 0.42 + rad * rnd.range(0.55, 0.85)
        body = np.minimum(body, circle(c, rad, x, y))
        lit = np.minimum(lit, circle(c, rad * 0.62, x - rad * 0.18, y + rad * 0.24))
    body = np.minimum(body, np.maximum(np.abs(c.X) - 0.80, np.abs(c.Y + a * 0.42) - a * 0.20))
    tone = np.where(lit + 0.07 <= 0, 0.9, np.where(lit <= 0, 0.62, np.where(c.Y < -a * 0.30, 0.12, 0.38)))
    return P.shaded(c, body, tone, ramp)


# ---------------------------------------------------------------------- flames
def flame_frames(ramp, w=32, h=48, n=4, seed=3, tongues=3):
    """A looping spirit flame: tongues that sway and stretch over the frames."""
    out = []
    a = h / w
    for f in range(n):
        ph = TAU * f / n
        c = Canvas(w, h)
        d = np.full(c.X.shape, 1e9)
        rnd = Rand(seed)
        for k in range(tongues):
            x = (k - (tongues - 1) / 2) * 0.46 + rnd.range(-0.06, 0.06)
            ht = a * (1.25 + 0.5 * (1 - abs(k - (tongues - 1) / 2))) * (0.86 + 0.14 * math.sin(ph + k * 2.1))
            d = np.minimum(d, tongue(c, x, -a * 0.96, ht, 0.36, lean=0.22 * math.sin(ph + k * 1.7),
                                     curl=0.45 * math.sin(ph * 1.0 + k * 2.6 + 1.0)))
        c.body(d, 0.30, lo=0.2, hi=1.0)
        out.append(c.render(ramp, haze=None))
    return out


# ---------------------------------------------------------------------- the build
# ---------------------------------------------------------------------- slashes, swords
def slash_arc(ramp, size=96, seed=1):
    """A crescent of cut air: a hard bright leading edge, thinning to points, with a few torn slivers behind it."""
    c = Canvas(size)
    d = crescent(c, 0.86, 0.21, rot=0.0)
    c.body(d, 0.10, lo=0.34, hi=1.0)
    rnd = Rand(seed)
    for k in range(5):
        a = rnd.range(-0.9, 0.9)
        r0, r1 = rnd.range(0.42, 0.56), rnd.range(0.60, 0.74)
        c.light(P.taper(c, r0 * math.sin(a), r0 * math.cos(a), r1 * math.sin(a + 0.25), r1 * math.cos(a + 0.25), 0.0, 0.02),
                0.7, core=0.0, glow=0.03)
    return c.render(ramp, haze=None)


def spirit_sword(ramp, w=24, h=96):
    """A sword of pure light, point down (the rain of swords behind the modelled ones): blade, guard, grip, aura."""
    c = Canvas(w, h)
    a = h / w
    c.light(blade(c, a * 0.42, -a * 0.96, 0.30, tip=0.22), 0.55, core=0.0, glow=0.5)        # aura
    c.body(blade(c, a * 0.42, -a * 0.96, 0.30, tip=0.22), 0.26, lo=0.5, hi=1.0)
    c.fill(P.seg(c, -0.74, a * 0.44, 0.74, a * 0.44, 0.09), 0.72)                             # guard
    c.fill(P.seg(c, 0, a * 0.46, 0, a * 0.86, 0.10), 0.5)                                     # grip
    c.fill(circle(c, 0.17, 0, a * 0.90), 0.8)                                                 # pommel
    return c.render(ramp)


def sword_array(ramp_lines, ramp_blades, size=128, n=12):
    """The sword formation's array: a ring of blades pointing outwards between two rule lines, a star of crossed
    swords inside."""
    lines = Canvas(size)
    lines.light(ring(lines, 0.95, 0.010), 1.0)
    lines.light(ring(lines, 0.89, 0.0), 0.7)
    lines.light(ring(lines, 0.52, 0.008), 1.0)
    lines.light(ring(lines, 0.47, 0.0), 0.6)
    lines.light(ticks(lines, 0.89, 0.95, 48), 0.7)
    lines.light(star_lines(lines, 6, 0.47, 2), 0.9)
    lines.light(ring(lines, 0.20, 0.008), 1.0)
    blades = Canvas(size)
    d = np.full(blades.X.shape, 1e9)
    for k in range(n):
        u, v = P.rotated(blades, TAU * k / n)
        d = np.minimum(d, P.polygon_uv(u, v, [(-0.045, 0.56), (-0.045, 0.78), (0.0, 0.86), (0.045, 0.78), (0.045, 0.56)]))
        d = np.minimum(d, np.maximum(np.abs(u) - 0.10, np.abs(v - 0.555) - 0.012))
    blades.body(d, 0.03, lo=0.4, hi=1.0)
    return over(lines.render(ramp_lines), blades.render(ramp_blades, haze=None))


def judgment_sun(ramp_lines, ramp_core, size=96):
    """The lowest wheel of Heaven's Judgment: a sun of twelve long rays inside a double ring, an eye of light at its heart."""
    g = Canvas(size)
    g.light(ring(g, 0.95, 0.014), 1.0)
    g.light(ring(g, 0.86, 0.0), 0.7)
    g.light(ticks(g, 0.86, 0.95, 36), 0.6, core=0.0, glow=g.px * 1.4)
    g.light(star_lines(g, 12, 0.84, 5), 0.8, core=g.px * 0.3, glow=g.px * 1.8)
    g.light(ring(g, 0.36, 0.01), 0.95)
    lines = g.render(ramp_lines)
    s = Canvas(size)
    s.light(rays(s, 12, 0.38, 0.80, 0.05, 0.0, rot=TAU / 24), 1.0, core=0.0, glow=s.px * 2.2)
    s.light(circle(s, 0.20), 1.0, core=0.0, glow=0.10)
    s.light(ring(s, 0.28, 0.0), 0.8)
    return over(lines, s.render(ramp_core))


def feather_mote(ramp, w=16, h=32):
    """A single loose feather, quill down."""
    c = Canvas(w, h)
    a = h / w
    d = feather(c, 0.0, -a * 0.95, a * 1.9, 1.5, 0.0)
    c.body(d, 0.34, lo=0.3, hi=1.0)
    c.I = np.where(P.seg(c, 0, -a * 0.95, 0, a * 0.5, 0.05) <= 0, np.maximum(c.I, 0.95), c.I)
    return c.render(ramp, haze=None)


# ---------------------------------------------------------------------- the build
# One set of light in every colour the techniques use. Each family is painted from its own hue-shifted ramp (never a
# tint of another), so a white-hot core stays white in all of them.
FAMILIES = {"jade": P.JADE, "gold": P.GOLD, "azure": P.AZURE, "violet": P.VIOLET, "fire": P.FIRE, "white": P.SILVER,
            "water": P.WATER, "leaf": P.LEAF, "pink": P.PINK, "blood": P.BLOOD, "void": P.VOID}
TORCH = {"jade": "SOUL_TORCH", "azure": "SOUL_TORCH", "water": "SOUL_TORCH", "violet": "SOUL_TORCH", "void": "SOUL_TORCH"}


def build(kit):
    # celestial formations
    kit.sprite("circle/heaven_outer", formation_outer(P.GOLD, P.JADE, 128, 3), "flat",
               purpose="Celestial formation, outer wheel (trigrams, seal glyphs)", placeholder="HEART_OF_THE_SEA")
    kit.sprite("circle/heaven_inner", formation_inner(P.JADE, P.GOLD, 96), "flat",
               purpose="Celestial formation, inner wheel (octagram, lotus, taiji)", placeholder="HEART_OF_THE_SEA")
    kit.sprite("circle/vortex", vortex(P.STORM, P.STORM_LIT, P.JADE, 128), "flat",
               purpose="Sky vortex: cloud arms winding into a glowing eye", placeholder="WHITE_DYE")
    kit.sprite("circle/sword_array", sword_array(P.AZURE, P.SILVER, 128), "flat",
               purpose="Sword formation array: a ring of blades around crossed swords", placeholder="HEART_OF_THE_SEA")
    kit.sprite("circle/judgment_crown", formation_outer(P.VIOLET, P.GOLD, 128, 23), "flat",
               purpose="Heaven's Judgment: the crown wheel, highest and widest", placeholder="GOLD_BLOCK")
    kit.sprite("circle/judgment_wheel", formation_outer(P.GOLD, P.SILVER, 128, 17), "flat",
               purpose="Heaven's Judgment: the middle wheel", placeholder="GOLD_BLOCK")
    kit.sprite("circle/judgment_sun", judgment_sun(P.GOLD, P.SILVER, 96), "flat",
               purpose="Heaven's Judgment: the sun wheel, lowest", placeholder="GOLD_BLOCK")
    kit.sprite("ring/dust", dust_ring(P.DUST, 96, 4), "flat", purpose="Rolling dust wreath at an impact", soft=True,
               placeholder="GUNPOWDER")
    for i, (name, ramp) in enumerate(FAMILIES.items()):
        glow = P.SILVER.bright(220) if name == "white" else ramp
        light = ramp.bright() if name != "void" else ramp
        seal_n, seal_skip = ((6, 2), (8, 3), (5, 2), (7, 3), (6, 2), (8, 3), (5, 2), (6, 2), (5, 2), (7, 2), (9, 4))[i]
        kit.sprite(f"circle/seal_{name}", seal(ramp, 64, seal_n, seal_skip, seed=i + 1), "flat",
                   purpose=f"Small sealing circle ({name})", placeholder="HEART_OF_THE_SEA")
        kit.sprite(f"ring/shock_{name}", shock_ring(glow, 96, 7 + i), "flat", purpose=f"Shockwave front with a streaked wake ({name})")
        kit.sprite(f"ring/soft_{name}", soft_ring(ramp), "flat", purpose=f"Thin expanding ripple ({name})")
        kit.sprite(f"flash/star_{name}", flash_star(light, 64, 4), "card", purpose=f"Impact flash, four long rays ({name})")
        kit.sprite(f"flash/burst_{name}", burst(ramp, 96, 18, 2 + i), "flat", purpose=f"Radial burst of energy shards ({name})")
        kit.sprite(f"flash/slash_{name}", slash_arc(ramp, 96, 1 + i), "flat", purpose=f"Crescent slash ({name})")
        kit.sprite(f"mote/orb_{name}", orb(ramp.bright(200) if name != "void" else ramp), "card", purpose=f"Mote of spirit energy ({name})")
        kit.sprite(f"mote/shard_{name}", shard(ramp), "cross", purpose=f"Sliver of light / speed line ({name})")
        kit.sprite(f"beam/pillar_{name}", pillar(ramp, 32, 128, 5 + i), "pillar", size=(4, 16),
                   purpose=f"Pillar of light standing on the ground ({name})")
        kit.sprite(f"beam/bolt_{name}", lightning(ramp, 48, 128, 1 + i), "pillar", size=(6, 16),
                   purpose=f"Lightning bolt striking the ground ({name})", frames=[lightning(ramp, 48, 128, 20 + i), lightning(ramp, 48, 128, 40 + i)])
        kit.sprite(f"streak/ground_{name}", ground_streak(ramp, 24, 96, 1 + i), "flat", size=(4, 16),
                   purpose=f"Line of energy racing along the ground ({name})")
        kit.sprite(f"streak/ribbon_{name}", ribbon(ramp, 96, 24, 1 + i), "cross", size=(16, 4),
                   purpose=f"Trail ribbon: bright head, wavering tail ({name})")
        kit.sprite(f"decal/crack_{name}", crack_decal(ramp, 128, 9 + 3 * i), "flat",
                   purpose=f"Glowing ground cracks around a scorched crater ({name})", placeholder="CRACKED_STONE_BRICKS")
        fl = flame_frames(ramp, 32, 48, 4, 3 + 2 * i)
        kit.sprite(f"flame/spirit_{name}", fl[0], "cross", purpose=f"Looping spirit flame ({name})", loop=fl, frametime=3,
                   placeholder=TORCH.get(name, "TORCH"))
    for name in ("azure", "gold", "white", "jade"):
        kit.sprite(f"sword/spirit_{name}", spirit_sword(FAMILIES[name].bright(170) if name != "white" else P.SILVER.bright(200), 24, 96),
                   "cross", size=(4, 16), purpose=f"Sword of light, point down ({name})", placeholder="IRON_SWORD")
    for name in ("fire", "gold", "white", "pink", "leaf"):
        kit.sprite(f"mote/feather_{name}", feather_mote(FAMILIES[name]), "card", purpose=f"Loose feather or petal ({name})",
                   placeholder="FEATHER")
    # clouds
    kit.sprite("cloud/puff_dust", puff(P.DUST, 48, 1), "card", purpose="Puff of dust", placeholder="GUNPOWDER", soft=True,
               frames=[puff(P.DUST, 48, 1, 0.6), puff(P.DUST, 48, 1, 1.0), puff(P.DUST, 48, 1, 1.5)])
    kit.sprite("cloud/puff_white", puff(P.CLOUD, 48, 3), "card", purpose="Puff of mist or steam", placeholder="WHITE_DYE", soft=True)
    kit.sprite("cloud/puff_smoke", puff(P.SMOKE, 48, 5), "card", purpose="Puff of smoke", placeholder="GUNPOWDER", soft=True)
    kit.sprite("cloud/bank_storm", cloud_bank(P.STORM, 96, 48, 2), "card", size=(16, 8), soft=True,
               purpose="Auspicious cloud bank (storm grey)", placeholder="WHITE_DYE")
    kit.sprite("cloud/bank_white", cloud_bank(P.CLOUD, 96, 48, 5), "card", size=(16, 8), soft=True,
               purpose="Auspicious cloud bank (white)", placeholder="WHITE_DYE")
