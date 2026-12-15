"""Sprites that belong to one idea rather than to a colour family: the void, moons, lanterns, the golden ear, the
taiji, sprouts, fish, the net, the key, the palm print. Painted like the shared sprites (see sprites.py, paint.py)."""
import math

import numpy as np

import paint as P
from motifs import petal, spiral, ticks
from paint import Canvas, Rand, circle, over, ring, seg, taper

TAU = 2 * math.pi

HOLE = P.Ramp("030108", "0B0420", "6A30D0", "F0DCFF", haze="030108", haze_alpha=255)
PAPER = P.Ramp("B02A12", "F0641C", "FFB23A", "FFF0B8", haze="7A1808")
KOI = P.Ramp("C8421A", "FF8A2A", "FFD9A8", "FFFFFF", haze="7A2408")
SCALE_WATER = P.Ramp("14508A", "2E90D0", "8AD8F4", "F0FFFF", haze="0A3058")


def void_hole(size=64):
    """The singularity: a black disc, a thin violet-white limb where light bends round it."""
    c = Canvas(size)
    d = circle(c, 0.80)
    tone = np.where(d > -0.045, 0.95, np.where(d > -0.11, 0.62, np.where(d > -0.2, 0.3, 0.1)))
    return P.shaded(c, d, tone, HOLE)


def accretion(ramp, ramp_hot, size=128, arms=6):
    """The disc of light falling in: spiral arms winding into a bright inner ring, nothing inside it."""
    c = Canvas(size)
    for k in range(arms):
        c.light(spiral(c, 0.26, 0.96, 0.8, 0.055, 0.004, rot=TAU * k / arms), 0.9, core=0.0, glow=0.05)
        c.light(spiral(c, 0.30, 0.80, 0.6, 0.02, 0.0, rot=TAU * (k + 0.5) / arms), 0.55, core=0.0, glow=0.03)
    c.cut(circle(c, 0.22))
    h = Canvas(size)
    h.light(ring(h, 0.26, 0.018), 1.0, glow=0.09)
    for k in range(arms):
        h.light(spiral(h, 0.26, 0.5, 0.36, 0.028, 0.0, rot=TAU * k / arms + 0.05), 1.0, core=0.0, glow=0.028)
    h.cut(circle(h, 0.21))
    return over(c.render(ramp), h.render(ramp_hot))


def moon(ramp, size=64, seed=3):
    """A full moon: lit from the upper left, seas and craters, a bright limb, a halo."""
    c = Canvas(size)
    d = circle(c, 0.66)
    rnd = Rand(seed)
    tone = 0.74 + 0.16 * np.clip((c.Y - c.X) * 0.7, -1, 1)
    for k in range(8):
        a, rr, rad = rnd.range(0, TAU), rnd.range(0.05, 0.5), rnd.range(0.07, 0.17)
        tone = np.where(circle(c, rad, rr * math.sin(a), rr * math.cos(a)) <= 0, tone - 0.26, tone)
    tone = np.where(d > -0.05, 0.98, tone)
    g = Canvas(size)
    g.light(circle(g, 0.66), 0.7, core=0.0, glow=0.26)
    return over(g.render(ramp.bright(120, 60)), P.shaded(c, d, np.clip(tone, 0.26, 0.99), ramp))


def lantern(ramp, w=24, h=32):
    """A paper sky lantern: wider at the top, lit from the flame inside, ribbed, dark rims."""
    c = Canvas(w, h)
    a = h / w
    t = (c.Y + a) / (2 * a)
    half = 0.50 + 0.30 * np.sin(np.pi * np.clip(t * 0.8 + 0.12, 0, 1))
    d = np.maximum(np.abs(c.X) - half, np.maximum(-a * 0.74 - c.Y, c.Y - a * 0.84))
    tone = 0.46 + 0.52 * np.clip(1 - np.hypot(c.X * 1.1, (c.Y + a * 0.40) * 0.8) / 1.1, 0, 1)
    tone = np.where(np.abs(np.abs(c.X) - half * 0.5) < 0.04, tone - 0.14, tone)
    tone = np.where((c.Y > a * 0.72) | (c.Y < -a * 0.62), 0.12, tone)
    body = P.shaded(c, d, np.clip(tone, 0.1, 0.99), ramp)
    f = Canvas(w, h)
    f.light(circle(f, 0.16, 0, -a * 0.86), 1.0, core=0.0, glow=0.22)
    return over(f.render(ramp.bright()), body)


def golden_ear(ramp, w=24, h=96):
    """A giant ear of grain: stalk, two leaves, paired kernels up the head, long awns."""
    c = Canvas(w, h)
    a = h / w
    c.body(seg(c, 0, -a * 0.98, 0, a * 0.2, 0.075), 0.06, lo=0.35, hi=0.7)
    for sx in (-1, 1):
        c.body(petal(c, a * 0.5, 0.30, rot=sx * 0.42, cx=0, cy=-a * 0.75, point=1.5), 0.1, lo=0.3, hi=0.75)
    for k in range(10):
        y = a * (0.10 + 0.082 * k)
        for sx in (-1, 1):
            c.light(seg(c, sx * 0.28, y + 0.3, sx * (0.74 - 0.03 * k), y + 1.05), 0.55, core=0.0, glow=0.03)
            c.body(petal(c, 0.56, 0.36, rot=sx * (0.62 - 0.035 * k), cx=sx * 0.04, cy=y, point=1.2), 0.11, lo=0.42, hi=1.0)
    c.body(petal(c, 0.62, 0.34, rot=0, cx=0, cy=a * 0.90 - 0.1, point=1.2), 0.1, lo=0.42, hi=1.0)
    return c.render(ramp, haze=None)


def taiji(size=64):
    """Yin and yang in a gold rim."""
    c = Canvas(size)
    big = 0.84
    d = circle(c, big)
    light = c.X > 0
    light = np.where(circle(c, big / 2, 0, big / 2) <= 0, True, np.where(circle(c, big / 2, 0, -big / 2) <= 0, False, light))
    light = np.where(circle(c, big * 0.15, 0, big / 2) <= 0, False, light)
    light = np.where(circle(c, big * 0.15, 0, -big / 2) <= 0, True, light)
    yang = P.shaded(c, np.where(light, d, 1.0), np.where(d > -0.05, 0.6, 0.95), P.SILVER)
    yin = P.shaded(c, np.where(light, 1.0, d), np.where(d > -0.05, 0.9, 0.3), P.VOID)
    g = Canvas(size)
    g.light(ring(g, big + 0.07, 0.012), 1.0)
    return over(g.render(P.GOLD), yin, yang)


def sprout(ramp, w=16, h=24):
    """A seedling: a stem and two leaves."""
    c = Canvas(w, h)
    a = h / w
    c.body(seg(c, 0, -a * 0.95, 0, a * 0.1, 0.09), 0.07, lo=0.35, hi=0.7)
    for sx in (-1, 1):
        c.body(petal(c, a * 0.85, 0.62, rot=sx * 0.72, cx=0, cy=a * 0.02, point=1.2), 0.16, lo=0.35, hi=1.0)
    return c.render(ramp, haze=None)


def fish(ramp, w=32, h=16):
    """A fish seen from the side, head to the right: body, forked tail, a fin, an eye."""
    c = Canvas(w, h)
    a = h / w
    d = np.hypot((c.X - 0.14) / 0.62, c.Y / (a * 0.62)) - 1
    tone = 0.62 + 0.3 * np.clip(c.Y / (a * 0.6), -1, 1)
    tone = np.where(np.sin(c.X * 16) * np.sin(c.Y * 22 + c.X * 6) > 0.55, tone - 0.14, tone)
    body = P.shaded(c, d * 0.3, np.clip(tone, 0.27, 0.99), ramp)
    t = Canvas(w, h)
    for sy in (-1, 1):
        t.body(taper(t, -0.42, 0, -0.95, sy * a * 0.8, 0.10, 0.02), 0.06, lo=0.4, hi=0.85)
    t.body(taper(t, 0.1, a * 0.5, -0.2, a * 0.95, 0.12, 0.0), 0.06, lo=0.4, hi=0.85)
    e = Canvas(w, h)
    e.light(circle(e, 0.035, 0.52, a * 0.16), 1.0, core=0.02, glow=0.02)
    return over(t.render(ramp, haze=None), body, e.render(P.SILVER, haze=None))


def net(ramp, size=96, n=9):
    """A casting net seen from above: a mesh inside a weighted rim."""
    c = Canvas(size)
    r = np.hypot(c.X, c.Y)
    u, v = (c.X + c.Y) * 0.7071, (c.X - c.Y) * 0.7071
    cell = 1.9 / n
    mesh = np.minimum(np.abs((u + 4) % cell - cell / 2), np.abs((v + 4) % cell - cell / 2)) - 0.004
    mesh = np.maximum(mesh, r - 0.9)
    c.light(mesh, 0.75, core=0.0, glow=c.px * 1.6)
    c.light(ring(c, 0.9, 0.012), 1.0)
    c.light(ticks(c, 0.88, 0.97, 16), 0.9, core=0.0, glow=c.px * 2.0)
    return c.render(ramp)


def key(ramp, w=16, h=32):
    """An old key: a ring bow, a shaft, two wards."""
    c = Canvas(w, h)
    a = h / w
    c.light(ring(c, 0.50, 0.14, 0, a * 0.55), 1.0, core=0.0, glow=0.07)
    c.light(seg(c, 0, a * 0.2, 0, -a * 0.9, 0.11), 1.0, core=0.0, glow=0.07)
    for y in (-a * 0.86, -a * 0.56):
        c.light(seg(c, 0, y, 0.5, y, 0.09), 1.0, core=0.0, glow=0.06)
    return c.render(ramp)


def palm(ramp, size=96):
    """A palm print: the heel of the hand, five fingers, lines of force in the palm."""
    c = Canvas(size)
    d = np.hypot(c.X / 0.46, (c.Y + 0.30) / 0.44) - 1
    d = d * 0.4
    fingers = [(-0.36, 0.02, -0.52, 0.52, 0.085), (-0.16, 0.10, -0.20, 0.82, 0.09), (0.04, 0.12, 0.05, 0.90, 0.095),
               (0.24, 0.08, 0.30, 0.78, 0.09), (0.44, -0.24, 0.80, 0.14, 0.095)]
    for ax, ay, bx, by, wd in fingers:
        d = np.minimum(d, seg(c, ax, ay, bx, by, wd))
    c.body(d, 0.12, lo=0.3, hi=0.85)
    lines = Canvas(size)
    lines.light(seg(lines, -0.3, -0.2, 0.3, -0.05), 1.0, core=0.0, glow=0.03)
    lines.light(seg(lines, -0.28, -0.42, 0.2, -0.30), 1.0, core=0.0, glow=0.03)
    lines.light(ring(lines, 0.97, 0.008), 0.8)
    return over(c.render(ramp), lines.render(ramp.bright()))


def build(kit):
    kit.sprite("void/hole", void_hole(64), "card", purpose="Void Devourer: the singularity", placeholder="ENDER_PEARL")
    kit.sprite("void/accretion", accretion(P.VIOLET, P.PINK, 128), "flat",
               purpose="Void Devourer: accretion disc winding into the singularity", placeholder="ENDER_EYE")
    kit.sprite("sky/moon_blood", moon(P.BLOOD, 64, 3), "card", purpose="Blood Moon: the moon", placeholder="REDSTONE_BLOCK")
    kit.sprite("sky/moon_silver", moon(P.SILVER, 64, 5), "card", purpose="Moonlit Ripple: the moon", placeholder="QUARTZ_BLOCK")
    kit.sprite("sky/lantern", lantern(PAPER), "card", purpose="Harvest Festival: sky lantern", placeholder="LANTERN")
    kit.sprite("plant/golden_ear", golden_ear(P.GOLD), "cross", size=(4, 16),
               purpose="Golden Harvest: the giant golden ear of grain", placeholder="WHEAT")
    kit.sprite("plant/sprout", sprout(P.LEAF), "cross", purpose="A seedling (Qi Seedling, Fertilizer)", placeholder="WHEAT_SEEDS")
    kit.sprite("circle/taiji", taiji(64), "flat", purpose="Creation and Destruction: yin and yang", placeholder="ENDER_EYE")
    kit.sprite("water/fish", fish(SCALE_WATER), "card", purpose="A leaping fish, head right (Double Hook, Feeding Frenzy, Net Cast)",
               placeholder="COD")
    kit.sprite("water/koi", fish(KOI), "card", purpose="A leaping koi, head right", placeholder="TROPICAL_FISH")
    kit.sprite("water/net", net(P.WATER, 96), "flat", purpose="Net Cast: the net of light", placeholder="COBWEB")
    kit.sprite("icon/key", key(P.GOLD), "card", purpose="Key Finder: the key", placeholder="TRIPWIRE_HOOK")
    kit.sprite("decal/palm", palm(P.VIOLET, 96), "flat", purpose="Thunder Palm: the palm print", placeholder="AMETHYST_SHARD")
