"""Sprites that belong to one idea rather than to a colour family: the void, moons, lanterns, the golden ear, the
taiji, sprouts, fish, the net, the key, the palm print. Painted like the shared sprites (see sprites.py, paint.py)."""
import math

import numpy as np

import paint as P
from motifs import petal, rays, spiral, ticks, tongue
from paint import Canvas, Rand, circle, over, ring, seg, taper

TAU = 2 * math.pi

HOLE = P.Ramp("030108", "0B0420", "6A30D0", "F0DCFF", haze="030108", haze_alpha=255)
PAPER = P.Ramp("B02A12", "F0641C", "FFB23A", "FFF0B8", haze="7A1808")
KOI = P.Ramp("C8421A", "FF8A2A", "FFD9A8", "FFFFFF", haze="7A2408")
FOX = P.Ramp("A878C0", "E4CCF2", "FFFFFF", "FFFFFF", haze="8A5CA0")
MOON_BLOOD = P.Ramp("5C0714", "A01222", "DC2C3A", "FF9478", haze="3A040E")
SCALE_WATER = P.Ramp("14508A", "2E90D0", "8AD8F4", "F0FFFF", haze="0A3058")


def void_hole(size=64):
    """The singularity: a black disc, a thin violet-white limb where light bends round it."""
    c = Canvas(size)
    d = circle(c, 0.80)
    tone = np.where(d > -0.045, 0.95, np.where(d > -0.11, 0.62, np.where(d > -0.2, 0.3, 0.1)))
    return P.shaded(c, d, tone, HOLE)


def accretion(ramp, ramp_hot, size=128, arms=6):
    """The disc of light falling in: spiral arms winding into a bright inner ring, nothing inside it (the singularity
    sits in the gap like a planet in its rings)."""
    c = Canvas(size)
    for k in range(arms):
        c.light(spiral(c, 0.34, 0.96, 0.8, 0.055, 0.004, rot=TAU * k / arms), 0.9, core=0.0, glow=0.05)
        c.light(spiral(c, 0.38, 0.82, 0.6, 0.02, 0.0, rot=TAU * (k + 0.5) / arms), 0.55, core=0.0, glow=0.03)
    c.cut(circle(c, 0.30))
    h = Canvas(size)
    h.light(ring(h, 0.335, 0.016), 1.0, glow=0.07)
    for k in range(arms):
        h.light(spiral(h, 0.335, 0.56, 0.36, 0.028, 0.0, rot=TAU * k / arms + 0.05), 1.0, core=0.0, glow=0.028)
    h.cut(circle(h, 0.295))
    return over(c.render(ramp), h.render(ramp_hot))


def moon(ramp, size=64, seed=3, base=0.74, halo=None):
    """A full moon: lit from the upper left, seas and craters, a bright limb on the lit side, a halo.
    base: the tone of the lit ground (0.74 = pale, 0.58 = a deep-coloured moon)."""
    c = Canvas(size)
    d = circle(c, 0.66)
    rnd = Rand(seed)
    side = np.clip((c.Y - c.X) * 0.7, -1, 1)
    tone = base + 0.15 * side
    for k in range(8):
        a, rr, rad = rnd.range(0, TAU), rnd.range(0.05, 0.5), rnd.range(0.07, 0.17)
        tone = np.where(circle(c, rad, rr * math.sin(a), rr * math.cos(a)) <= 0, tone - 0.26, tone)
    tone = np.where((d > -0.05) & (side > -0.25), 0.98, tone)
    g = Canvas(size)
    g.light(circle(g, 0.66), 0.7, core=0.0, glow=0.26)
    return over(g.render(halo or ramp.bright(120, 60)), P.shaded(c, d, np.clip(tone, 0.02, 0.99), ramp))


def moon_rays(ramp, size=128, n=12, long=True):
    """The glory round a moon, upright: thin tapering rays. Two layers (long, short) sway against each other."""
    c = Canvas(size)
    if long:
        c.light(rays(c, n, 0.40, 0.98, 0.022, 0.0), 1.0, core=0.0, glow=0.035)
    else:
        c.light(rays(c, n, 0.38, 0.70, 0.03, 0.0, rot=math.pi / n), 1.0, core=0.0, glow=0.04)
        c.light(ring(c, 0.375, 0.006), 0.9)
        c.light(ticks(c, 0.74, 0.78, n * 2, rot=math.pi / n / 2), 0.8, core=0.0, glow=c.px * 2.0)
    return c.render(ramp)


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


def blossom(ramp, size=96, n=8, length=0.92, width=0.46, rot=0.0, heart=None):
    """A flower seen from above: n petals round a heart, each shaded from its base to a pale edge."""
    c = Canvas(size)
    for k in range(n):
        c.body(petal(c, length, width, rot=rot + TAU * k / n, point=1.3), 0.14, lo=0.34, hi=1.0)
    out = c.render(ramp, haze=None)
    if heart is not None:
        h = Canvas(size)
        h.light(circle(h, 0.10), 1.0, core=0.04, glow=0.07)
        for k in range(n * 2):
            a = TAU * k / (n * 2)
            h.light(circle(h, 0.018, 0.19 * math.sin(a), 0.19 * math.cos(a)), 1.0, core=0.01, glow=0.02)
        out = over(out, h.render(heart))
    return out


def fox(ramp, ramp_tail, size=64, flick=0.0):
    """A fox spirit sitting, seen from the side, head to the right: a body of pale flame, pricked ears, and a fan of
    tails made of flame tongues. flick: -1..1 swings the tails."""
    def big(cv):
        # room on the left for the fan of tails
        cv.X, cv.Y = (cv.X - 0.16) / 1.04, (cv.Y - 0.02) / 1.04
        return cv
    c = big(Canvas(size))
    # tails first (behind the body): five tongues fanned from the base of the spine
    t = big(Canvas(size))
    for k in range(5):
        a = -1.25 + 0.42 * k + 0.22 * flick * (1 + 0.3 * k)
        t.body(tongue(t, -0.20, -0.52, 0.84 + 0.08 * (k % 2), 0.24, lean=0.10 * math.sin(k * 1.7 + flick), curl=0.25 + 0.2 * flick,
                      rot=a), 0.09, lo=0.34, hi=1.0)
    # haunch and chest
    d = np.hypot((c.X + 0.05) / 0.30, (c.Y + 0.42) / 0.36) - 1
    d = np.minimum(d * 0.3, (np.hypot((c.X - 0.14) / 0.20, (c.Y + 0.14) / 0.34) - 1) * 0.2)
    # forelegs
    d = np.minimum(d, seg(c, 0.22, -0.3, 0.24, -0.80, 0.055))
    d = np.minimum(d, seg(c, 0.10, -0.3, 0.12, -0.80, 0.05))
    # neck and head
    d = np.minimum(d, seg(c, 0.18, 0.10, 0.30, 0.36, 0.11))
    d = np.minimum(d, circle(c, 0.17, 0.34, 0.44))
    d = np.minimum(d, taper(c, 0.40, 0.42, 0.66, 0.34, 0.09, 0.02))            # muzzle
    d = np.minimum(d, taper(c, 0.24, 0.54, 0.18, 0.84, 0.075, 0.0))            # ears
    d = np.minimum(d, taper(c, 0.40, 0.56, 0.44, 0.84, 0.07, 0.0))
    c.body(d, 0.10, lo=0.40, hi=1.0)
    e = big(Canvas(size))
    e.light(circle(e, 0.022, 0.42, 0.47), 1.0, core=0.012, glow=0.012)
    return over(t.render(ramp_tail, haze=None), c.render(ramp, haze=None), e.render(P.GOLD, haze=None))


def gate(ramp_post, ramp_roof, w=96, h=96):
    """The Dragon Gate: two pillars, a tie beam, a roof with upturned eaves, a plaque of light."""
    c = Canvas(w, h)
    for sx in (-1, 1):
        c.fill(np.maximum(np.abs(c.X - sx * 0.56) - 0.075, np.abs(c.Y + 0.25) - 0.72), 0.55, edge=0.9)
        c.fill(np.maximum(np.abs(c.X - sx * 0.56) - 0.12, np.abs(c.Y + 0.93) - 0.05), 0.45, edge=0.8)
    c.fill(np.maximum(np.abs(c.X) - 0.72, np.abs(c.Y - 0.28) - 0.05), 0.6, edge=0.95)
    posts = c.render(ramp_post, haze=None)
    r = Canvas(w, h)
    # the roof: a beam whose ends sweep upwards
    sweep = 0.16 * np.clip((np.abs(r.X) - 0.45) / 0.5, 0, 1) ** 2 * 4
    roof = np.maximum(np.abs(r.X) - 0.96, np.abs(r.Y - 0.52 - sweep) - (0.075 - 0.03 * np.clip(np.abs(r.X) - 0.5, 0, 1)))
    r.fill(roof, 0.6, edge=1.0)
    r.fill(np.maximum(np.abs(r.X) - 0.80, np.abs(r.Y - 0.42) - 0.03), 0.45, edge=0.8)
    r.light(np.maximum(np.abs(r.X) - 0.10, np.abs(r.Y - 0.72) - 0.10), 1.0, core=0.0, glow=0.03)
    r.light(circle(r, 0.045, 0, 0.72), 1.0, core=0.03, glow=0.05)
    return over(posts, r.render(ramp_roof, haze=None))


def veil(ramp, w=64, h=64):
    """The film of light inside the gate: ripples, brightest in the middle."""
    c = Canvas(w, h)
    inside = np.maximum(np.abs(c.X) - 0.86, np.abs(c.Y) - 0.92)
    for k in range(5):
        y = -0.8 + 0.4 * k
        c.light(np.maximum(np.abs(c.Y - y - 0.06 * np.sin(c.X * 6 + k)) - 0.012, inside), 0.75, core=0.0, glow=0.07)
    c.light(circle(c, 0.12), 0.9, core=0.0, glow=0.5)
    c.mul(np.where(inside <= 0, 1.0, 0.0))
    return c.render(ramp)


def lotus_pad(ramp, size=64):
    """A lotus leaf lying on the water: a disc with a notch and veins."""
    c = Canvas(size)
    r, a = P.polar(c)
    d = np.maximum(circle(c, 0.86), -(np.abs(a) - 0.16) * r)        # notch towards the top
    tone = 0.55 + 0.25 * np.cos(a * 9) * np.clip(r / 0.8, 0, 1) - 0.2 * np.clip((r - 0.6) / 0.3, 0, 1)
    tone = np.where(d > -0.05, 0.9, tone)
    return P.shaded(c, d, np.clip(tone, 0.28, 0.99), ramp)


def build(kit):
    kit.sprite("void/hole", void_hole(64), "card", purpose="Void Devourer: the singularity", placeholder="ENDER_PEARL")
    kit.sprite("void/accretion", accretion(P.VIOLET, P.PINK, 128), "flat",
               purpose="Void Devourer: accretion disc winding into the singularity", placeholder="ENDER_EYE")
    kit.sprite("sky/moon_blood", moon(MOON_BLOOD, 64, 3, base=0.58, halo=P.BLOOD), "card", purpose="Blood Moon: the moon",
               placeholder="REDSTONE_BLOCK")
    kit.sprite("sky/rays_blood_long", moon_rays(P.BLOOD, 128, 12, True), "card", purpose="Blood Moon: long rays of the glory",
               placeholder="REDSTONE")
    kit.sprite("sky/rays_blood_short", moon_rays(P.BLOOD, 128, 12, False), "card", purpose="Blood Moon: short rays and halo ring",
               placeholder="REDSTONE")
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
    kit.sprite("plant/blossom_outer", blossom(P.PINK, 96, 8, 0.94, 0.46), "flat", purpose="Eternal Blossom: outer ring of petals, from above",
               placeholder="PINK_PETALS")
    kit.sprite("plant/blossom_inner", blossom(P.PINK.bright(120, 40), 96, 8, 0.62, 0.36, rot=TAU / 16, heart=P.GOLD), "flat",
               purpose="Eternal Blossom: inner petals and heart, from above", placeholder="PINK_PETALS")
    kit.sprite("plant/lotus_gold_outer", blossom(P.GOLD, 96, 10, 0.95, 0.40), "flat", purpose="Golden Lotus: the outermost petals lying open",
               placeholder="SUNFLOWER")
    kit.sprite("plant/lotus_pad", lotus_pad(P.LEAF), "flat", purpose="A lotus leaf on the water", placeholder="LILY_PAD")
    import sprites
    kit.sprite("circle/tide_outer", sprites.formation_outer(P.WATER, P.AZURE, 128, 5), "flat",
               purpose="Call of the River Dragon: the great seal on the water", placeholder="HEART_OF_THE_SEA")
    foxes = [fox(FOX, P.PINK, 64, f) for f in (0.0, 0.5, 1.0, 0.5, 0.0, -0.5, -1.0, -0.5)]
    kit.sprite("spirit/fox", foxes[0], "card", purpose="Fox Spirit Charm: the fox spirit, head right; its tails sway (looping texture)",
               placeholder="FOX_SPAWN_EGG", loop=foxes, frametime=2)
    kit.sprite("sky/gate", gate(P.BLOOD, P.GOLD), "card", purpose="Dragon Gate Carp: the Dragon Gate", placeholder="CRIMSON_FENCE_GATE")
    kit.sprite("sky/gate_veil", veil(P.GOLD), "card", purpose="Dragon Gate Carp: the film of light inside the gate", placeholder="GLOWSTONE_DUST")
    import sprites as SP
    kit.sprite("circle/coin_jade", SP.seal(P.JADE, 64, 8, 2, seed=1), "card", purpose="Jade Fortune: the rune seal standing on edge like a coin",
               placeholder="EMERALD")
