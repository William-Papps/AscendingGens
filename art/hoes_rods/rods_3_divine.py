"""Ascendant and divine rods: spirit fox, thundercloud, frostsoul, phoenix flame, starsteel, heavenly sun, jade dragon,
celestial void, eternal dao."""
from kit import *


def spirit_fox(p, t):
    """The fox holds the rod for you. Its tail is the tip; the lantern on the line is how it calls the fish."""
    pts = [(0, -21), (0, -4), (-.4, 7)]
    pl, cap = rod(p, "spirit_fox", t, pts, tip=(11.4, 14.6), w=((0, 3), (1, 2.6)))

    def fur(f, X, Y, px):
        v = 3.7 + f.s * .7 - (f.d < 1.05 * px) * 1.4
        return np.where((f.t > .66)[..., None], pick(FOXFIRE, v - .2), pick(FOXFUR, v))
    h = p.plate(name="tail_tip")
    line = [(-.4, 6), (-1.4, 12), (2, 18), (8, 18.6), (11.6, 14.4)]
    h.paint(curve(line, [(0, 2.2), (.35, 3.6), (.68, 4.6 + t * .12), (1, 1)]), fur, (1.5, .5))
    if t >= 4:
        h.energy(curve([curve_point(line, v) for v in (.1, .35, .6, .92)], 1.05), FOXFIRE, waves=1.6, lo=2, hi=5)
    n = (0, 1, 3, 5, 7)[t - 1]          # the other tails
    b = p.plate(name="tails")
    q = p.plate(at=(0, 0, 1.4), name="near_tails", twin=True)
    for i in range(n):
        a = 206 - (i * 92 / (n - 1) if n > 1 else 44)
        L = 9.4 + (i % 2) * 1.2 + t * .2
        ux, uy = towards(a)
        s_ = curve([(-.6, -4), (-.6 + ux * L * .45 - uy * 1.6, -4 + uy * L * .45 + ux * 1.6), (-.6 + ux * L, -4 + uy * L)], [(0, 1.8), (.55, 3.4), (.8, 3), (1, .8)])
        (q if i % 2 else b).paint(s_, fur, .5 if i % 2 else 1.0)
    c, R_ = (6.4, -3), 3.8 + t * .2
    reel(p, c, R_, cap, solid(REDCORD if t >= 2 else LEATHER, 3, 1))
    m = p.plate(at=(c[0], c[1] + .4, 2.5), name="fox_mask", twin=True)
    Sprite(FOX if t >= 2 else FOX[2:], CLOUD, {"b": (ROSE, 3), "r": (CINNABAR, 3), "k": (OBSIDIAN, 1)}).place(m, thick=.5)
    for y in (4, 9.4):
        guide(p, (p.x_at(y) + .9, y), cap)
    if t >= 3:
        tassel(p, (-1.8, -8, 0), 8, REDCORD, GOLD, -8)
        p.box((-2.8, 2.4, -1), (-.8, 4.4, 1), GOLD, name="bell", rot=(0, 0, 10))
    if t >= 4:
        pl.energy(curve([(0, -6), (0, 1), (-.3, 6)], 1.0), FOXFIRE, waves=1.2, lo=1.8, hi=5)
    if t >= 5:
        for (x, y), ph in (((-8, 15), 0), ((13.4, -9), .4), ((-11, -6), .7), ((3.4, 12), .25)):
            d = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="foxfire", bob=(1.6, ph))
            d.paint(curve([(0, -2), (.6, 0), (-.5, 3)], [(0, 2.8), (.4, 3), (1, .8)]), flame(FOXFIRE, 2.2), 1)
    k = hang(p, 11, REDCORD)          # the shrine lantern
    k.paint(ring((0, -6.8), 2.4, sy=.9), lambda f, X, Y, px: pick(CINNABAR if t < 4 else FOXFIRE, 3.4 + _edge_light(f, px) - (np.abs(X) > 1) * .6), 1.5)
    for y in (-4.6, -9):
        k.paint(curve([(-1.2, y), (1.2, y)], 1), flat(GOLD, 4), 2)
    k.paint(curve([(0, -10), (0, -12)], 1.4), flat(REDCORD, 4), .5)


def thundercloud(p, t):
    """The upper half of this rod is a lightning bolt. It has been told to hold still."""
    pts = [(0, -21), (0, -4), (0, 2)]
    pl, cap = rod(p, "thundercloud", t, pts, tip=(6.4, 20), w=((0, 3), (1, 2.8)))
    metal = STORM if t < 3 else SKY
    h = p.plate(name="bolt")
    zig = [(0, 1), (-1.6, 8), (2, 8.6), (.4, 14.6), (4, 15), (6.4, 20.4)]
    h.paint(bolt(zig, [(0, 3.4), (.5, 3.2), (.85, 2.2), (1, .9)]), blade(metal, 0, 2.8, edge_ramp=STEEL if t < 3 else LIGHTNING), (1.5, .5))
    if t >= 2:
        h.energy(bolt(zig, 1.1), LIGHTNING, waves=1.4 + t * .2, lo=.8 if t < 4 else 2, hi=4 if t < 3 else 5)
    for a, b in (((-1.6, 8), (-5, 11.4)), ((2, 8.6), (5, 7)), ((.4, 14.6), (-2.6, 18.4)))[: t - 1]:          # forks
        m = ((a[0] + b[0]) / 2 + .8, (a[1] + b[1]) / 2 - .6)
        if t >= 4:
            h.light(bolt([a, m, b], [(0, 1.8), (1, .8)]), LIGHTNING, .5, waves=1.2, lo=1.8, hi=5)
        else:
            h.paint(bolt([a, m, b], [(0, 1.8), (1, .8)]), flat(metal, 4), .5)

    def storm(f, X, Y, px):
        return pick(STORM, 2.9 + _edge_light(f, px) * 1.3 - np.clip((1 - Y) / 5, -1, 1) * .7)
    k = p.plate(name="storm_cloud")
    puffs = [((-1.8, 2), 2.8, 2.5), ((1.6, 2.6), 2.4, 2), ((-5, .6), 2.3, 2), ((-3.6, 4.4), 2.4, 2), ((-7.4, 2), 1.9, 1.5), ((.4, 5.2), 2, 1.5), ((-6, 5), 1.8, 1.5)]
    for c_, q, th in puffs[: 1 + t + (t >= 5)]:
        k.paint(ring(c_, q), storm, lambda f, px, th=th: np.minimum(th, 1 + np.floor(f.d)))
    if t >= 3:
        k.energy(bolt([(-6, 1), (-3.6, 3.6), (-2, 1.4), (1, 3.4)], 1.05), LIGHTNING, waves=1.6, lo=1, hi=5)
    c, R_ = (6, -4), 3.6 + t * .2          # the reel is a war drum
    p.box((0, -5, -1), (c[0], -3, 1), cap, name="reel_foot")
    d = p.plate(at=(*c, 0), name="drum_reel")
    d.paint(ring((0, 0), R_), solid(LACQUER, 3, 1.3), 2)
    d.paint(ring((0, 0), R_ - 1), flat(PAPER if t < 3 else SUN, 3), 2.5)
    d.paint(curl((0, 0), R_ - 2, 0, .8, 1.1, 1, 1), flat(CINNABAR, 2), None)
    for a in range(0, 360, 45):
        ux, uy = towards(a)
        d.paint(ring((ux * (R_ - .5), uy * (R_ - .5)), .5), flat(cap, 5), None)
    p.diamond(c, 1.5, 6.4, cap, LIGHTNING if t >= 3 else AZURE, 1, glow=(2.4, 5) if t >= 3 else None, gem_out=.4)
    guide(p, (2.8, 9.4), cap)
    if t >= 2:
        guide(p, (3, 14.6), cap)
    if t >= 4:
        s = p.plate(name="rain_of_sparks")
        s.light(bolt([(-5, -1), (-6, -3.4), (-4.6, -4), (-5.8, -7.6)], [(0, 1.6), (1, .8)]), LIGHTNING, .5, waves=1.4, lo=2, hi=5)
    if t >= 5:
        for (x, y, a), ph in (((-9, 12, 50), 0), ((-6.6, 18.4, 20), .3), ((13.6, -8, -50), .6)):
            e = p.plate(at=(x, y, 0), rot=(0, 18, a), name="drum", bob=(1.4, ph))
            e.paint(ring((0, 0), 2.7), solid(LACQUER, 3, 1.2), 1.5)
            e.paint(ring((0, 0), 1.8), flat(SUN, 3), 2)
            e.paint(ring((0, 0), .8), flat(CINNABAR, 2), None)
    q = hang(p, 11.4, BLUECORD if t < 4 else WHITECORD)
    q.paint(bolt([(-.6, -5), (.8, -7), (-.8, -7.4), (.6, -10.6)], [(0, 2), (1, .9)]), flat(LIGHTNING if t >= 2 else STEEL, 4), 1)
    hook(q, -10, cap)


def frostsoul(p, t):
    """Cut from a frozen waterfall; the icicles along it point at the fish."""
    pts = [(0, -21), (0, -4), (.4, 8), (4, 20)]

    def ice(f, X, Y, px):
        v = 2.8 + f.s * .8 + (hash2(np.floor(f.t * f.L / 3), np.floor(f.s * 1.4), 9) - .5) * 2
        return pick(ICE if t >= 2 else SKY, v)
    pl, cap = rod(p, "frostsoul", t, pts, w=((0, 3), (.4, 3.4), (.8, 2.2), (1, 1.1)))
    h = p.plate(name="ice")
    h.paint(curve(pts[1:], [(0, 3.6), (.6, 2.8), (1, 1.1)]), ice, lambda f, px: np.where(f.t < .6, 2, np.where(f.t < .85, 1.5, .5)))
    for i, y in enumerate((16, 12.6, 9, 5.4, 17.8)[: t]):
        x = p.x_at(y)
        prism(h, (x + .4, y), (x + 1.6 - i * .1, y - 6.4 + (i % 2) * 1.6), 2, SKY if i % 2 else ICE, (1, .5))
    for i, (y, a) in enumerate(((3, 146), (9, 138), (14, 128), (0, 160))[: t - 1]):          # shards on the back
        x = p.x_at(y)
        ux, uy = towards(a)
        L = 6 - i * .5
        prism(h, (x, y), (x + ux * L, y + uy * L), 2.6, AZURE if i % 2 else ICE, (1, .5), flip=True)
    if t >= 4:
        h.energy(curve([(p.x_at(y), y) for y in (-3, 3, 9, 14, 18)], 1.0), CYANSOUL, waves=2, lo=2, hi=5)
    c, R_ = (6.4, -3), 4 + t * .22
    p.box((0, -4, -1), (c[0], -2, 1), cap, name="reel_foot")
    d = p.plate(at=(*c, 0), name="snow_reel")
    d.paint(ring((0, 0), R_), solid(cap, 3, 1.4), 1.5)
    d.paint(ring((0, 0), R_ - 1), solid(AZURE, 2.2, 1), 1.5)
    s = p.plate(at=(*c, 2), name="snowflake", twin=True)
    Sprite(SNOW["small" if t < 3 else "big"], CLOUD if t < 4 else CYANSOUL).place(s, thick=.5)
    if t >= 4:
        s.energy(ring((0, 0), 7), CYANSOUL, waves=3, lo=2.6, hi=5)
    p.box((c[0] - .6, c[1] - .6, -3.4), (c[0] + .6, c[1] + .6, 3.4), cap, name="axle", base=3.6)
    g = p.plate(name="frost_guard")
    for x1, y1, w in ((-5.4, -3, 2.6), (-3.6, -.6, 2.2))[: 1 + (t >= 3)]:
        prism(g, (0, -6), (x1, y1), w, ICE, (1.5, .5))
    for y in (3.6, 10.6):
        guide(p, (p.x_at(y) + 1, y), cap)
    if t >= 5:
        for (x, y), big, ph in (((-9, 16), 1, 0), ((13.4, -10), 1, .5), ((-9.4, 3), 0, .3)):
            e = p.plate(at=(x, y, 0), rot=(0, 20, 0), name="snow", bob=(1.8, ph))
            Sprite(SNOW["big" if big else "small"], ICE).place(e, thick=.5)
    q = hang(p, 12, WHITECORD)
    Sprite(SNOW["small"], ICE if t < 4 else CYANSOUL).place(q, at=(0, -7), thick=1)
    hook(q, -10, cap)


def phoenix_flame(p, t):
    """One tail plume of the vermilion bird, longer than a man, its eye still burning at the tip."""
    body = CINNABAR if t > 1 else EMBER
    pts = [(0, -21), (0, -4), (-.8, 6), (1, 14), (5.6, 19)]
    pl, cap = rod(p, "phoenix_flame", t, pts, tip=(7.4, 17.6))
    h = p.plate(name="plume")
    line = [(0, -2), (-.8, 6), (1, 14), (5.6, 19)]
    h.paint(curve(line, [(0, 2), (.3, 5 + t * .3), (.7, 5.4 + t * .3), (1, 3)], mod=lambda u, s: np.where((np.floor(u * 22 + np.abs(s) * 1.5) % 4 < 1) & (np.abs(s) > .55), .7, 1.0)),
            feather(body, 3.2, tip=FIRE if t >= 2 else None, tip_at=.72), .5)
    q_ = p.plate(name="quill")
    q_.paint(curve(line, [(0, 2.6), (.7, 1.8), (1, 1.2)]), blade(cap, -1, 3.2, sheen=.7), lambda f, px: np.where(f.t < .6, 1.5, 1))
    if t >= 4:
        q_.energy(curve(line, 1.0), FIRE, waves=1.8, lo=2, hi=5)
    e = p.plate(name="plume_eye")
    e.paint(ring((5.8, 19), 3.1 + t * .1), solid(cap, 3.2, 1.2), 1)
    e.paint(ring((5.8, 19), 2.1), flat(body, 2), 1.5)
    if t >= 2:
        e.light(ring((5.8, 19), 1.4), FIRE, 1.5, waves=0, lo=2.4, hi=5)
    else:
        e.paint(ring((5.8, 19), 1.2), flat(EMBER, 4), 1.5)
    n = (2, 3, 4, 5, 5)[t - 1]          # a wing of flame guards the hand
    w = p.plate(at=(-.6, -4, 1), rot=(0, 12, 0), name="wing", twin=True)
    for i in range(n):
        a = 198 - i * 88 / (n - 1)
        L = 7.4 + (i % 2) + t * .25
        ux, uy = towards(a)
        stroke = curve([(0, 0), (ux * L * .55 - uy * 1.4, uy * L * .55 + ux * 1.4), (ux * L, uy * L)], [(0, 2.2), (.5, 3.2), (1, .8)])
        if t >= 3 and i % 2 == 0:
            w.light(stroke, FIRE, .5, waves=1, lo=1, hi=4.6)
        else:
            w.paint(stroke, feather(body, 3.0, tip=FIRE, tip_at=.6), 1.0)
    c = (6.4, -3)
    reel(p, c, 3.8 + t * .2, cap, flame(FIRE, 1.4) if t >= 2 else solid(EMBER, 3), hub=FIRE if t >= 3 else None, glow=(2.6, 5) if t >= 3 else None)
    if t < 3:
        p.diamond(c, 1.6, 5.6, cap)
    for y in (4, 11):
        guide(p, (p.x_at(y) + 1.4, y), cap)
    if t >= 5:
        k = p.plate(name="crest")
        for b in ((4.4, 22.8), (8, 22.8), (10.6, 20.6)):
            k.light(curve([(5.8, 19), ((5.8 + b[0]) / 2 + .4, (19 + b[1]) / 2 + .4), b], [(0, 2), (.5, 2), (1, .8)]), FIRE, .5, waves=.9, lo=1.4, hi=4.8)
        for (x, y), ph in (((-8, 13), 0), ((14, -9), .4), ((-6, 19), .7), ((-9, -8), .25)):
            d = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="ember", bob=(2.2, ph))
            d.paint(curve([(0, -1.4), (.5, 0), (-.4, 2.4)], [(0, 2.4), (.4, 2.8), (1, .8)]), flame(FIRE, 2.3), 1)
    q = hang(p, 11, REDCORD if t >= 3 else TWINE)
    q.paint(curve([(0, -5), (.4, -7), (0, -10)], [(0, 1.2), (.5, 3.2), (1, .8)]), feather(body, 3.2, tip=FIRE), 1)
    hook(q, -9, cap)


def starsteel(p, t):
    """Five lengths of star metal in a row, held by nothing but agreement."""
    pl, cap = rod(p, "starsteel", t, [(0, -21), (0, -4)], tip=(3.4, 20), w=((0, 3), (1, 3)))
    p.x_at = lambda y: float(np.interp(y, (-4, 2, 9, 20), (0, 0, .4, 3.4)))
    line = [(0, -4.4), (0, 2), (.4, 9), (3.6, 20.6)]

    def plate_(f, X, Y, px):
        return pick(STARSTEEL, 2.2 + f.s * 1.2 + (((X * .8 - Y) % 9) < 1.6) * .9 + (f.t > .9) * .5)
    h = p.plate(name="segments")
    gaps = {1: (), 2: (.5,), 3: (.34, .66), 4: (.26, .5, .74), 5: (.22, .42, .62, .82)}[t]
    if gaps:
        h.light(curve(line, [(0, 1.3), (1, .9)]), CYANSOUL, .5, waves=2, lo=2, hi=5)

    def split(u, s):
        g = np.ones_like(u)
        for c_ in gaps:
            g = np.where(np.abs(u - c_ - s * .02) < .042, 0.0, np.where(np.abs(u - c_) < .07, 1.22, g))
        return g
    h.paint(curve(line, [(0, 4), (.6, 3), (1, 1.3)], mod=split), plate_, lambda f, px: np.where(f.t < .6, 2, np.where(f.t < .85, 1.5, 1)))
    c, R_ = (6.2, -3), 3.8 + t * .22
    p.box((0, -4, -1), (c[0], -2, 1), cap, name="reel_foot")
    d = p.plate(at=(*c, 0), name="star_reel")
    d.paint(ring((0, 0), R_), lambda f, X, Y, px: pick(STARSTEEL, 2.4 + _edge_light(f, px) * 1.6), 2)
    s = p.plate(at=(*c, 2), name="star_core", twin=True)
    for k in range(8 if t >= 3 else 4):
        ux, uy = towards(90 * k + 45 * (k > 3))
        L = (R_ + .6) if k < 4 else R_ - 1.6
        s.paint(curve([(0, 0), (ux * L, uy * L)], [(0, 2.4), (1, .8)]), solid(cap, 3.4), .5)
    p.diamond(c, 1.8, 6, cap, STARSTEEL if t == 1 else CYANSOUL, 1.3, glow=(2.4, 5) if t >= 2 else None)
    for y in (3, 11):
        guide(p, (p.x_at(y) + 1.4, y), cap)
    if t >= 2:
        k = p.plate(name="star_fins")          # plates that ride beside the pole
        for q in ([(-2.6, -6), (-5.6, -5), (-6.4, -.4), (-3.4, -2.4)], [(-2.6, 1), (-5, 3), (-5.2, 7.4), (-3, 5.6)], [(-2, 9), (-4, 11.4), (-3.6, 15), (-2, 13)])[: t - 1]:
            k.paint(poly(q), lambda f, X, Y, px: pick(STARSTEEL, 2.4 + _edge_light(f, px) * 1.8), (1.5, .5, .5))
    if t >= 4:
        o = p.plate(at=(.4, 8, 0), rot=(74, 0, 12), name="orbit")
        o.light(ring((0, 0), 7, 5.9), CYANSOUL, .5, waves=3, lo=1.6, hi=5)
    if t >= 5:
        o = p.plate(at=(2, 15, 0), rot=(70, 0, -18), name="orbit_small")
        o.light(ring((0, 0), 5, 4), STARSTEEL, .5, waves=3, lo=2, hi=5)
        for (x, y), q, ph in (((-9, 17), 2, 0), ((13.4, -9.4), 2.2, .35), ((-10, 6), 1.6, .6), ((-9.4, -6), 1.8, .85)):
            e = p.plate(at=(x, y, 0), rot=(0, 20, 0), name="star_fragment", bob=(2, ph))
            star4(e, q * 1.4, CYANSOUL)
    q = hang(p, 11, WHITECORD)
    star4(q, 3, CYANSOUL if t >= 2 else STEEL, (0, -7), 1)
    hook(q, -9.4, cap)


def heavenly_sun(p, t):
    """The golden crow flies ahead with the sun in tow; the fisherman only has to hold on."""
    pts = [(0, -21), (0, -4), (0, 7), (1.4, 14)]
    pl, cap = rod(p, "heavenly_sun", t, pts, tip=(9.6, 14.6), w=((0, 3), (.6, 2.8), (1, 2)))
    h = p.plate(name="dawn")          # a rising half sun crowns the pole
    c = (4, 15)
    rays = (90, 30, 150) if t < 3 else (90, 50, 130, 14, 166) if t < 5 else (90, 60, 120, 32, 148, 8, 172)
    for i, a in enumerate(rays):
        ux, uy = towards(a)
        L = (7.4 if i % 2 == 0 else 6.6) + t * .12
        h.paint(curve([c, (c[0] + ux * L, c[1] + uy * L)], [(0, 3), (.6, 2.4), (1, .7)]), blade(GOLD if i % 2 == 0 else COPPER, None, 2.8, ridge=1), (1, .5))
    h.paint(minus(ring(c, 4.6 + t * .1), poly([(-4, 13.4), (14, 13.4), (14, 4), (-4, 4)])), lambda f, X, Y, px: pick(SUN, 4.6 - f.s * 1.8), 1.5)
    h.paint(curve([(-1.4, 13.4), (4, 14), (10, 14.2)], [(0, 1), (.4, 2.4), (1, 1.4)]), blade(GOLD, None, 3.2, sheen=.8), 2)
    if t >= 4:
        h.energy(ring(c, 3.4, 2.3, 0, 180), SUN, waves=1.4, lo=2.4, hi=5)
    o, R_ = (6.4, -3), 3.8 + t * .22
    b = p.plate(at=(*o, 0), name="sun_rays")
    if t >= 2:
        n = (8, 8, 12, 12)[t - 2]
        for k in range(n):
            ux, uy = towards(360 * k / n + 12)
            L = R_ + (2.4 if k % 2 else 1.6)
            b.paint(curve([(ux * (R_ - 1), uy * (R_ - 1)), (ux * L, uy * L)], [(0, 2.2), (1, .7)]), solid(GOLD, 3.4), 1)
    p.box((0, -4, -1), (o[0], -2, 1), cap, name="reel_foot")
    d = p.plate(at=(*o, 0), name="sun_reel")
    d.paint(ring((0, 0), R_), blade(GOLD, 0, 2.8, grad=0, bevel=1.6, edge_ramp=PALEGOLD), 2)
    if t >= 3:
        d.motion(ring((0, 0), R_ - 1), lambda X, Y, px, ph: _sun(X * 1.3, Y * 1.3, ph), 2.5)
    else:
        d.paint(ring((0, 0), R_ - 1), lambda f, X, Y, px: pick(SUN, 4.4 - f.s * 1.4), 2.5)
    e = p.plate(at=(*o, 3), name="golden_crow", twin=True)
    if t >= 2:
        Sprite(CROW, CINNABAR if t < 4 else FIRE).place(e, thick=.25)
    p.box((o[0] + 2.4, o[1] - .6, 2.6), (o[0] + 3.6, o[1] + .6, 4.6), cap, name="reel_crank")
    for y in (3.6, 10):
        guide(p, (p.x_at(y) + 1, y), cap)
    p.band(.6, cap, 4, 1.2)
    if t >= 3:          # a gilded feather guard
        g = p.plate(name="crow_wing")
        for a, L in ((172, 7), (152, 7.4), (130, 6.6))[: t - 1]:
            ux, uy = towards(a)
            g.paint(curve([(0, -6), (ux * L * .5, -6 + uy * L * .5 - .6), (ux * L, -6 + uy * L)], [(0, 2.2), (.5, 2.8), (1, .9)]), feather(GOLD, 3.1), 1.5)
        tassel(p, (1.8, -8, 0), 7, REDCORD, GOLD, 10)
    if t >= 4:
        pl.energy(curve([(0, 2), (0, 7), (1, 12)], 1.0), SUN, waves=1.2, lo=2, hi=5)
        k = p.plate(at=(*o, 0), rot=(72, 0, 14), name="halo")
        k.light(ring((0, 0), 7.4, 6.4), SUN, .5, waves=3, lo=1.4, hi=5)
    if t >= 5:
        for (x, y), a, ph in (((-8, 18), 130, 0), ((-9, 7), 160, .3), ((13.6, -10), -40, .6), ((-9.6, -7), 210, .85)):
            q = p.plate(at=(x, y, 0), rot=(0, 18, a - 90), name="loose_ray", bob=(1.8, ph))
            q.paint(curve([(0, -3), (0, 3.4)], [(0, 1), (.35, 3), (1, .9)]), crystal(SUN, 1.9, edge=False), (1, .5))
    q = hang(p, 11.4, REDCORD if t >= 3 else TWINE)
    star4(q, 3.2, GOLD, (0, -7), .5, 4)
    q.paint(ring((0, -7), 1.8), lambda f, X, Y, px: pick(SUN, 4.8 - f.s * 1.2), 1.5)
    hook(q, -9.8, cap)


def jade_dragon(p, t):
    """The dragon king's own: he lies along the pole from tail to whiskers and lets the line out between his teeth."""
    pts = [(0, -21), (0, -4), (0, 9)]
    pl, cap = rod(p, "jade_dragon", t, pts, tip=(13.4, 11), w=((0, 3), (1, 2.4)))
    hide = scales(JADE, 2, 3.0, 2.0, belly=PALEGOLD)
    coil(p, 0, -1 if t < 2 else -5, 9, (2, 3, 3, 3, 3)[t - 1], 3, hide, reach=2.5)
    h = p.plate(name="dragon")
    h.paint(curve([(0, 6.6), (-3.4, 10), (-2.2, 14.4), (2.4, 14.6)], [(0, 3), (.45, 4.4), (1, 4.6)]), hide, 2)
    h.paint(curve([(0, -6.4), (-4, -7), (-6.6, -4), (-6 - t * .1, 0)], [(0, 3), (.5, 2.4), (1, 1)]), hide, 1.5)          # tail guards the hand
    h.paint(curve([(-6, -1.4), (-8, 1.6), (-6.4, 4)], [(0, 1.4), (.45, 2.8), (1, .8)]), blade(GOLD, None, 3.2), 1)
    if t >= 4:
        f = p.plate(name="fins")
        for x, y, dx, dy in ((-3.6, 12.6, -4, 2), (-3.6, 9.6, -4, .2), (-2, 15, -2.4, 4)):
            f.paint(curve([(x + 1, y - .6), (x + dx * .5, y + dy * .7), (x + dx, y + dy)], [(0, 2.8), (1, .8)]), blade(GOLD, None, 3), 1)
    dragon_head(p, (2, 14), -6, t, flip=-1, s=.84)
    c, R_ = (6.8, -3), 3.8 + t * .22
    reel(p, c, R_, cap, lambda f, X, Y, px: pick(JADE if t < 4 else SPIRIT, 3 + _edge_light(f, px) + (((np.degrees(np.arctan2(Y, X)) / 45 + np.hypot(X, Y) * .35) % 1) < .22) * 1.4),
         hub=SPIRIT if t >= 3 else JADE, glow=(2.6, 5) if t >= 3 else None)
    guide(p, (3, 4.6), cap)
    if t >= 4:
        pl.energy(curve([(0, -6), (0, 8)], 1.0), SPIRIT, waves=1.6, lo=1.8, hi=5)
        tassel(p, (1.8, -8.4, 0), 7, REDCORD, GOLD, 10)
    if t >= 5:
        for (x, y), ph in (((-11, 17), 0), ((13.6, -9.4), .4), ((-11, 6), .65), ((-6, -13), .2)):
            k = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="cloud", bob=(1.8, ph))
            cloudlet(k)
    q = hang(p, 10.6, PALEGOLD if t >= 2 else TWINE)          # the flaming pearl, on a line of gold
    q.paint(ring((0, -6.8), 2.2), lambda f, X, Y, px: pick(SPIRIT if t >= 2 else PALEJADE, 3 + _edge_light(f, px) * 1.4), 1.5)
    if t >= 3:
        for a in (30, 90, 150):
            ux, uy = towards(a)
            q.paint(curve([(ux * 2, -6.8 + uy * 2), (ux * 3.6 + .6, -6.8 + uy * 3.8)], [(0, 1.6), (1, .8)]), flame(SUN, 1.8), 1)
    hook(q, -8.8, cap)


def celestial_void(p, t):
    """The pole bends round something that is not there. Whatever bites, bites from the other side."""
    pts = [(0, -21), (0, -4), (0, 6), (.6, 10)]
    pl, cap = rod(p, "celestial_void", t, pts, tip=(10.4, 11.4), w=((0, 3), (1, 2.6)))
    c, R_ = (5.4, 15), 5.6 + t * .18
    cuts = {1: (), 2: (70,), 3: (120, 40), 4: (150, 90, 30), 5: (164, 118, 72, 26)}[t]

    def torn(shape):
        def ev(X, Y):
            f = shape(X, Y)
            a = np.degrees(np.arctan2(Y - c[1], X - c[0])) % 360
            for k in cuts:
                f.inside &= np.abs((a - k + 180) % 360 - 180) * R_ * .01745 > .6 + .1 * t
            return f
        return ev
    h = p.plate(name="void_arch")
    if cuts:
        h.light(ring(c, R_ - .6, R_ - 1.7, -30, 222), COSMIC, .5, waves=2, lo=2, hi=5)
    h.paint(torn(ring(c, R_ + .5, R_ - 2.2, -34, 226)), cosmos(VOID, 2.9, COSMIC), 1.5)
    for (x, y), (x1, y1) in (((.4, 17), (-4, 20.6)), ((-.2, 13), (-4.6, 14)), ((4, 20), (3, 23)))[: max(0, t - 1)]:          # thorns of night
        h.paint(curve([(x, y), ((x + x1) / 2 - .4, (y + y1) / 2 + .4), (x1, y1)], [(0, 2.4), (1, .7)]), cosmos(VOID, 2.9, COSMIC), (1, .5))
    s = p.plate(at=(*c, 0), name="singularity")
    if t >= 2:
        s.light(ring((0, 0), 2 + t * .1), COSMIC, 1, waves=2, lo=2, hi=5)
    s.paint(ring((0, 0), 1.3 + t * .1), flat(OBSIDIAN, 0), 1.5)
    if t >= 3:
        o = p.plate(at=(*c, 0), rot=(70, 0, 16), name="accretion")
        o.motion(ring((0, 0), 4.4, 2.6), lambda X, Y, px, ph: _hole(X * 1.7, Y * 1.7, ph), .5)
    o_, q_ = (6.2, -3), 3.8 + t * .2
    reel(p, o_, q_, cap, cosmos(VOID, 2.8, None), hub=COSMIC if t >= 2 else VIOLET, glow=(2, 5) if t >= 2 else None)
    if t >= 4:
        r_ = p.plate(at=(*o_, 0), rot=(72, 0, -14), name="reel_ring")
        r_.light(ring((0, 0), 6.6, 5.6), COSMIC, .5, waves=2, lo=1, hi=5)
    g = p.plate(name="talon_guard")
    g.paint(curve([(0, -6.4), (-4, -6), (-6, -3), (-5 - t * .2, .4)], [(0, 3), (.4, 2.8), (1, .7)]), cosmos(VOID, 2.9, COSMIC, 1), (1.5, .5))
    for y in (2.6, 8):
        guide(p, (1 + (y > 5) * .2, y), cap)
    if t >= 3:
        pl.energy(curve([(0, -1), (.7, 2), (-.6, 5), (.4, 9)], 1.0), COSMIC, waves=1.4, lo=1.6, hi=5)
    if t >= 5:
        for (x, yy), s_, ph in (((-9, 10), 2.2, 0), ((-9.4, 1), 1.8, .35), ((13, -9), 2, .6), ((-8, -10), 1.6, .85)):
            d = p.plate(at=(x, yy, 0), rot=(0, 20, 24), name="void_shard", bob=(2.2, ph))
            d.paint(poly([(-s_, -s_ * .4), (-.2, -s_ * 1.3), (s_, .2), (.4, s_ * 1.4)]), lambda f, X, Y, px: pick(COSMIC, 1.6 + (f.d < px) * 1.6), 1)
    q = hang(p, 10.6, BLUECORD if t < 3 else WHITECORD)
    q.paint(ring((0, -6.8), 2.2), flat(COSMIC, 2 if t < 3 else 3), 1)
    q.paint(ring((0, -6.8), 1.3), flat(OBSIDIAN, 0), 1.5)
    hook(q, -9, cap)


def eternal_dao(p, t):
    """Two lines, one ivory and one night, wind round each other from the hand to the tip and come out as one."""
    p.frames = 32
    pts = [(0, -21), (0, -4), (0, 14), (2.6, 20)]
    pl, cap = rod(p, "eternal_dao", t, pts, tip=(5.4, 18.6), w=((0, 3), (.4, 1.4), (1, 1.4)), grip_y=(-19, -8))
    turns = 5
    y0, y1 = -5, 15
    step = (y1 - y0) / turns
    front, back = p.plate(at=(0, 0, 1), name="strand_front"), p.plate(at=(0, 0, -1), name="strand_back")

    def ivory(f, X, Y, px):
        return pick(IVORY, 3.4 + f.s * 1.1)
    night = cosmos(OBSIDIAN, 2.4, None)
    for i in range(turns):          # over, under, over
        y = y0 + i * step
        amp = 2.2 + t * .12 - i * .16
        s_ = 1 if i % 2 == 0 else -1
        yang = curve([(-amp * s_, y), (0, y + step / 2), (amp * s_, y + step)], 2)
        yin = curve([(amp * s_, y), (0, y + step / 2), (-amp * s_, y + step)], 2)
        (front if i % 2 == 0 else back).paint(yang, ivory, 1)
        (back if i % 2 == 0 else front).paint(yin, night, 1)
        if t >= 4:
            (front if i % 2 == 0 else back).energy(curve([(-amp * s_, y), (0, y + step / 2), (amp * s_, y + step)], .9), SUN, waves=1, lo=2.4, hi=5)
            (back if i % 2 == 0 else front).energy(curve([(amp * s_, y), (0, y + step / 2), (-amp * s_, y + step)], .9), COSMIC, waves=1, lo=2, hi=5)
    h = p.plate(name="union")          # where the two become one: a golden ring, half day, half night
    c = (3, 18.6)
    h.paint(ring(c, 3.4 + t * .1, 1.8, 90, 270), ivory if t < 2 else solid(IVORY, 3.8), 1.5)
    h.paint(ring(c, 3.4 + t * .1, 1.8, 270, 450), night, 1.5)
    h.paint(ring((c[0], c[1]), 1.6), solid(cap, 3.6, 1), 1)
    o, R_ = (7, -3.4), 4 + t * .24
    p.box((0, -4.4, -1), (o[0], -2.4, 1), cap, name="reel_foot")
    d = p.plate(at=(*o, 0), name="taiji_reel")
    d.paint(ring((0, 0), R_ + .6), blade(cap, 0, 2.9, grad=0, bevel=1.6, edge_ramp=PALEGOLD if t >= 2 else None), 2)
    r_ = R_ - .5
    if t >= 3:          # it turns
        d.motion(ring((0, 0), r_), lambda X, Y, px, ph: np.where(taiji(X, Y, r_, -math.tau * ph)[..., None], IVORY[5], OBSIDIAN[1]), 2.5)
    else:
        d.paint(ring((0, 0), r_), lambda f, X, Y, px: np.where(taiji(X, Y, r_, 0)[..., None], IVORY[5], OBSIDIAN[1]), 2.5)
    p.box((o[0] + R_ - 1, o[1] - .6, 2), (o[0] + R_ + .2, o[1] + .6, 4), cap, name="reel_crank")
    for y in (5, 11):
        guide(p, (2.4, y), cap)
    if t >= 2:          # brush-stroke guard
        g = p.plate(name="guard")
        g.paint(curve([(0, -6.4), (-4, -6.4), (-6.4, -3.6)], [(0, 3), (.5, 2.6), (1, .7)]), blade(IVORY, 1, 3.2, edge_ramp=GOLD), (1.5, .5))
    if t >= 3:
        tri = ((1, 1, 1), (0, 1, 1), (1, 0, 1), (0, 0, 1), (0, 1, 0))
        spots = {3: ((-7, 3, 90),), 4: ((-7, 3, 90), (-7, 10, 90)), 5: ((-9, 1, 90), (-9, 9, 80), (-6.6, 17, 50), (13.6, -10.4, -130), (-9, -8, 110))}[t]
        for i, (x, y, a) in enumerate(spots):
            q = p.plate(at=(x, y, 0), rot=(0, 0, a), name="trigram", bob=(1.4, i / 8) if t >= 5 else None)
            q.in_icon = False
            for r, full in enumerate(tri[i]):
                yy = r * 2 - 2
                for x0, x1 in (((-2, 2),) if full else ((-2, -1), (1, 2))):
                    ln = curve([(x0 - .4, yy), (x1 + .4, yy)], 1.05)
                    if t >= 5:
                        q.paint(ln, flat(SUN, 4), .5)
                    else:
                        q.light(ln, SUN, .5, waves=0, lo=2, hi=5)
    if t >= 4:
        tassel(p, (1.8, -8.6, 0), 7, REDCORD, GOLD, 10)
    q = hang(p, 11.4, WHITECORD)
    q.paint(ring((0, -7), 2.6), flat(cap, 3), 1)
    q.paint(ring((0, -7), 1.9), lambda f, X, Y, px: np.where((X + .3 * np.sign(Y + 7) < 0)[..., None], IVORY[5], OBSIDIAN[1]), 1.5)
    hook(q, -9.6, cap)
