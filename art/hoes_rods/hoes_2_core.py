"""Core formation and nascent soul hoes: serpent fangs, a spade coin, a mountain slab, a blade of mist, a fan of swords,
the old moon, sky iron, the roc's talon, the eclipsed disc, the qilin's antler."""
from kit import *


def emerald_serpent(p, t):
    """The temple viper strikes downwards: its two long fangs are the tines."""
    cap = haft(p, "emerald_serpent", t, upper=False)
    skin = scales(EMERALD, 2, 3.0, 2.0, belly=PALEGOLD)
    if t >= 2:
        coil(p, 0, -4, 6, 2 + (t >= 4), 3, skin)
    g = p.plate(name="fangs")
    ivory = IVORY if t < 4 else PALEJADE
    for line in ([(-9.6, 12.4), (-14.4, 9.6), (-17 - t * .2, 3), (-15.6, -4 - t * .3)],
                 [(-6.6, 9.8), (-9.6, 6.6), (-10.6, 1.4), (-8.8, -3.4 - t * .3)]):
        g.paint(curve(line, [(0, 3.4), (.35, 4.2), (.7, 3), (1, .7)]), blade(ivory, 1, 3, sheen=.5, edge_ramp=CLOUD), (2, .5))
        if t >= 4:          # venom in the groove
            g.energy(curve([curve_point(line, v) for v in (.2, .5, .75, .95)], 1.05), SPIRIT, waves=1.3, lo=1.6, hi=5)
    s = p.plate(name="serpent")
    s.paint(curve([(0, 6), (4.4, 9.6), (3.4, 15.4), (-2.6, 17.4), (-6.6, 14.6)], [(0, 3), (.45, 4.2), (1, 4.6)]), skin, 2.0)
    s.paint(curve([(1, 6), (6, 4.6), (10 + t * .3, 7), (9.4 + t * .3, 10.6)], [(0, 3), (.5, 2.6), (1, .8)]), skin, 1.5)
    serpent_head(p, (-6, 14.6), 44, t)
    p.band(5.2, cap, 5, 1.6)
    if t >= 5:
        p.gem((-2.6, 8.6, 0), 3, SPIRIT, name="pearl", bob=(1.4, 0))
        w = p.plate(name="crest_fins")
        for x, y, dx, dy in ((4, 14.4, 4.6, 2.6), (2, 17, 3, 4), (4.6, 11, 4.4, .6)):
            w.paint(curve([(x - 1, y - .6), (x + dx * .4, y + dy * .6), (x + dx, y + dy)], [(0, 2.8), (1, .9)]),
                    blade(SPIRIT, None, 2.6), (1, .5))
        for c_, a, ph in (((-15, 17), 100, .5), ((13.6, 14), 70, .3), ((-20, 8), 30, .7)):
            shard(p, c_, 6, 3.1, a, SPIRIT, bob=(1.8, ph))


def _patina(t, edge_dir):
    def f_(f, X, Y, px):
        c = blade(BRONZE, None, 2.8, sheen=.6)(f, X, Y, px)
        v = pick(VERDIGRIS, 2.9 + _edge_light(f, px) + (np.floor(X * .5 + Y) % 3 == 0) * .6)
        age = hash2(np.floor((X + 40) / 3), np.floor((Y + 40) / 2), 4) > (.35 if t < 3 else .62)
        return np.where((age & (f.d > 1.1 * px))[..., None], v, c)
    return f_ if edge_dir is None else sharp(f_, PALEGOLD if t >= 3 else BRONZE, edge_dir)


def bronze_talisman(p, t):
    """A giant spade coin, the first money, cast in the shape of the first tool; the taotie still guards the socket."""
    cap = haft(p, "bronze_talisman", t)
    h = p.plate(name="spade_coin")
    a, at, g = 232, (-2.6, 13.6), t * .25
    h.paint(poly(oriented([(-1.5, 0), (-1.8, 4.6), (-4.8 - g, 5.4), (-5.6 - g, 14.4 + g), (-2.6, 16.4 + g), (0, 11.4), (2.6, 16.4 + g),
                           (5.6 + g, 14.4 + g), (4.8 + g, 5.4), (1.8, 4.6), (1.5, 0)], at, a),
                 axis=(at, oriented([(0, 16)], at, a)[0])), _patina(t, a), (2, .5, .5, .7))
    line = [oriented(q, at, a) for q in ([(0, 5), (0, 10.6)], [(-2.6, 6.6), (-3.8, 13)], [(2.6, 6.6), (3.8, 13)])]
    for q in line[: 1 if t == 1 else 3]:
        h.paint(curve(q, 1.05), flat(BRONZE, 1 if t < 2 else 5), None)
    if t >= 4:
        for q in line:
            h.energy(curve(q, 1.05), SPIRIT, waves=1, lo=2, hi=5)
    # the tang behind, pierced like its dagger-axe cousin
    h.paint(minus(poly([(0, 12.6), (7.4, 12.6), (8.6, 10.6), (7.4, 8.2), (0, 8.2)]), ring((5.4, 10.4), 1.1)), _patina(t, None),
            (2, .5, .5))
    if t >= 2:
        h.paint(curve([(0, 12), (0, 15), (0, 19 + t * .3)], [(0, 3), (.4, 3.8), (1, .7)]), _patina(t, None), (2, .5))
    p.band(5, cap, 5, 2)
    m = p.plate(at=(0, 10.2, 3), name="taotie", twin=True)
    if t >= 3:
        Sprite(MASK, BRONZE, {"c": (SPIRIT if t >= 4 else CINNABAR, 4)}).place(m, thick=.5)
        for s_ in (1, -1):
            k = p.plate(at=(s_ * 3.4, 13.2, 2.4), name="mask_horns", twin=True)
            k.paint(curve([(0, 0), (s_ * 2, 1.2), (s_ * 1.6, 3.4)], [(0, 1.8), (1, .9)]), solid(PALEGOLD, 3), .5)
    else:
        m.paint(ring((0, 0), 2.6), solid(BRONZE, 3.2, 1.4), .5)
        m.paint(ring((0, 0), 1), flat(VERDIGRIS, 3), .5)
    if t >= 2:
        talisman(p, (3, 4, 0), 8, 8, REDCORD)
    if t >= 3:
        talisman(p, (-3, 3.4, 0), 6, -8, REDCORD)
    if t >= 4:          # a string of cash
        c = p.plate(at=(7.6, 8, 0), name="cash_cord")
        c.paint(curve([(0, 0), (.4, -9)], 1), flat(REDCORD, 3), .5)
        for k in range(3):
            coin(p, (7.8, 5.2 - k * 3.4), r_=1.9, name="cash")
    if t >= 5:
        for c_, a_, ph in (((-11, 18), 18, 0), ((9.6, 18), -18, .5)):
            s = p.plate(at=(c_[0], c_[1], 0), rot=(0, 24, a_), name="warding_slip", bob=(1.8, ph))
            s.paint(poly([(-1.6, 3.4), (1.6, 3.4), (1.6, -3.4), (-1.6, -3.4)]), lambda f, X, Y, px: pick(PAPER, np.where(f.d < px, 3, 4)), .5)
            s.paint(curve([(0, 2.4), (0, -2.4)], 1.05), flat(REDCORD, 3), None)
        coin(p, (-18, 12.6), (1.8, .25), 20)
        coin(p, (14.6, 11.6), (1.8, .75), -20)
        coin(p, (-4, -4.6), (1.8, .6), 10)


def mountain_spirit(p, t):
    """A slab split from the cliff: moss on its back, snow on its ridge, and the waterfall still running over the edge."""
    cap = haft(p, "mountain_spirit", t, upper=False)
    p.box((-2, -17, -2), (2, -14, 2), ROCK, name="pommel_stone")
    h = p.plate(name="cliff")
    g = t * .25
    slab_ = [(3, 6.4), (-2.6, 6), (-4.4, 2.6), (-7, .6), (-8.6, -2 - g), (-12, -1.6 - g), (-15.6 - g, 1), (-16.6 - g, 5.4), (-14.6, 9.4),
             (-11, 13), (-5, 14), (3, 13.4)]
    h.paint(poly(slab_, axis=((2, 12), (-13, 0))), sharp(stone(ROCK, 2.8, 3, 4), IRON, 232, lo=4, hi=5, thr=.55), (3.5, .5, .5, .8))
    h.paint(poly([(0, 6.4), (6, 6), (8.6, 7.4), (9, 11), (6.4, 13), (0, 13)]), stone(ROCK, 2.8, 8), (3.5, 2, 1))
    peaks = [(-6, 5, 3.6), (.6, 7.6, 4.4), (-11, 3.8, 2.8), (6, 4.6, 3), (-2.6, 5.4, 2.6)]
    for i, (x, hg, w) in enumerate(peaks[:t]):
        hg *= 1 if t < 5 else 1.1
        y0 = 12.6 if x > -8 else 11
        h.paint(poly([(x - w, y0), (x - w * .3, y0 + hg * .62), (x, y0 + hg), (x + w * .45, y0 + hg * .5), (x + w, y0)]),
                stone(ROCK, 3.1, 12 + i, 3), (2.5, .5, 1))
        if t >= 3 and i < 3:
            h.paint(poly([(x - w * .32, y0 + hg * .66), (x, y0 + hg + .2), (x + w * .34, y0 + hg * .6), (x + .4, y0 + hg * .74),
                          (x - .4, y0 + hg * .56)]), flat(CLOUD, 4), None)
    if t >= 2:
        for c_, rr in (((-9.4, 12.6), 2.4), ((4.6, 12.6), 2), ((-13.6, 9.8), 1.6)):
            h.paint(ring(c_, rr, sy=.6), lambda f, X, Y, px: pick(MOSS, 3.4 + _edge_light(f, px)), None, z=.5)
    if t >= 4:          # the fall
        for k, (dx, w) in enumerate(((0, 1.6), (2.6, 1.05), (-2.4, 1.05))):
            h.energy(curve([(-7.6 + dx, 12.6), (-9.4 + dx, 8), (-11.6 + dx, 3.4), (-12 + dx, -1.4 + k * .8)], w), WATER, waves=2 + k * .3, lo=1.6, hi=5)
    k = p.plate(name="roots")
    for s_ in (1, -1):
        k.paint(curve([(0, 2), (s_ * 2.6, 5), (s_ * 4.6, 8.4)], [(0, 2.4), (1, 1)]), wood(OAK, 3, 5), 3.5)
    p.band(4.4, cap, 6, 2, d=8)
    if t >= 3:
        r_ = p.plate(at=(0, 9.8, 4), name="rune", twin=True)
        r_.paint(ring((0, 0), 2.9 if t >= 4 else 2.6), flat(ROCK, 1), .5)
        Sprite(["..4..", ".4.4.", "4.4.4", "..4..", "44444"], WATER if t >= 4 else MOSS).place(r_, thick=.5)
    if t >= 5:
        n = p.plate(at=(6, 16.6, 0), name="pine")
        n.paint(curve([(0, -1), (.6, 2), (0, 5)], 1), wood(OAK, 3), .5)
        for y, w in ((1.8, 5), (3.6, 3.8), (5, 2.2)):
            n.paint(ring((0, y), w / 2, sy=.45), lambda f, X, Y, px: pick(LEAF, 3 + _edge_light(f, px)), 1)
        for c_, s_, ph in (((-17, 13.6), 2.4, 0), ((13.4, 13), 2.4, .5), ((-11, 18.6), 2, .3), ((11.4, 3), 1.8, .75)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 18, 0), name="crag", bob=(2, ph))
            d.paint(poly([(-s_, .8), (s_, .8), (s_ * .6, -1.2), (0, -s_ * 1.1), (-s_ * .7, -1)]), stone(ROCK, 3, 2, 2.4), 1.5)
            d.paint(curve([(-s_, 1), (s_, 1)], 1.2), flat(MOSS, 4), 1.5)


def mistveil(p, t):
    """A broad blade cut into bands by the morning: each step it is a little less there, and works all the same."""
    cap = haft(p, "mistveil", t)
    line = [(1, 10), (-5, 13.6), (-11, 10.4), (-13 - t * .2, 2.4)]
    gaps = {1: (), 2: (.6,), 3: (.46, .7), 4: (.4, .58, .76), 5: (.34, .5, .66, .82)}[t]

    def cut(u, s):
        g = np.ones_like(u)
        for i, c in enumerate(gaps):
            g = np.where(np.abs(u - c - s * .05 * (1 if i % 2 else -1)) < .028, 0.0, g)
        return g
    wid = [(0, 3.4), (.3, 5), (.62, 7.4), (.9, 9 + t * .2), (1, 8.4)]
    h = p.plate(name="blade")
    if gaps:
        for dx in (-2, 0, 2) if t >= 4 else (0,):
            h.light(curve([(x + dx * u, y) for (x, y), u in zip(line, (0, .4, .8, 1))], [(0, 1.1), (1, 1.1)]), CYANSOUL if t >= 4 else MIST, .5,
                    waves=2, lo=2, hi=5)
    h.paint(curve(line, wid, mod=cut), sharp(blade(MIST, None, 2.8, sheen=.9), CLOUD, 248, thr=.2), (2, .5, .5, .8))

    def veil(f, X, Y, px):
        return pick(CLOUD, 4.3 - f.t * 2.1 - np.abs(f.s) * .6)
    h.paint(curve([(0, 10), (5, 11), (8.6, 8.6)], [(0, 4), (.5, 3.4), (1, .7)]), blade(MIST, -1, 2.8, edge_ramp=CLOUD), (2, .5))
    if t >= 2:
        v = p.plate(at=(1, 11.4, 1.4), rot=(0, -12, 0), name="veil", twin=True)
        v.paint(curve([(0, 0), (3.6, 3), (7, 1.6), (11.4, 3.6)], [(0, 1), (.35, 2.6), (1, .9)]), veil, .5)
    if t >= 3:
        v = p.plate(at=(-3, 13.4, 1.6), rot=(0, 12, 0), name="veil", twin=True)
        v.paint(curve([(0, 0), (-5, 3.4), (-10, 1.6), (-14.6, 3.4)], [(0, 1), (.35, 2.6), (1, .9)]), veil, .5)
        h.paint(curve([(1, 6), (5, 3.4), (8.6, 4.4), (11, 1.6)], [(0, 1), (.35, 2.2), (1, .9)]), veil, .5)
    if t >= 4:          # the fainter blade that is really there
        e = p.plate(name="echo")
        e.paint(curve([(-2, 14.6), (-9, 16), (-16, 11.4), (-18.6, 4)], [(0, 1.4), (.5, 3), (1, 2.6)]), sharp(blade(MIST, None, 2.4), CLOUD, 230), (1, .5))
    p.band(5.8, cap, 5, 2)
    p.diamond((0, 10), 4.4, 6.4, cap, MIST if t < 3 else CYANSOUL, 2.6, glow=(2.4, 5) if t >= 3 else None)
    if t >= 4:
        tassel(p, (3, 5, 0), 8, WHITECORD, SILVER, 12)
    if t >= 5:
        for c_, n, ph in (((-8, 20), 5, 0), ((11, 17), 5, .5), ((-19, 14.6), 4, .3), ((12, -1), 4, .7), ((-17, -4), 4, .15)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 20, 0), name="wisp", bob=(2, ph))
            d.paint(curve([(-n * .6, 0), (0, .8), (n * .6, -.4)], [(0, .9), (.5, 2.6), (1, .9)]), veil, .5)


def jian(pl, a, b, w, r_=STEEL, edge=SKY, th=1.5):
    """A straight sword blade from a to b."""
    pl.paint(curve([a, b], [(0, w), (.78, w * .9), (1, .7)]), blade(r_, 0, base=2.8, grad=.8, groove=(0, .22), edge_ramp=edge), (th, .5, .5))


def gale_sword(p, t):
    """A war fan whose ribs are flying swords, opened towards the ground."""
    cap = haft(p, "gale_sword", t)
    h = p.plate(name="sword_fan")
    n = (2, 3, 3, 4, 5)[t - 1]
    hub = (-.6, 11)
    span = (206, 244) if n == 2 else (192, 252) if n == 3 else (184, 256) if n == 4 else (178, 262)
    edge = SKY if t >= 2 else STEEL
    order = sorted(range(n), key=lambda i: -(i % 2))
    for i in order:
        a = span[0] + (span[1] - span[0]) * i / (n - 1)
        ux, uy = towards(a)
        L = 16.4 + t * .35 - abs(i - (n - 1) / 2) * .8
        jian(h, (hub[0] + ux * 3, hub[1] + uy * 3), (hub[0] + ux * L, hub[1] + uy * L), 4 if n < 5 else 3.7, SILVER if i % 2 else STEEL, edge,
             1.5 - .5 * (i % 2))
        if t >= 4:
            h.energy(curve([(hub[0] + ux * 7, hub[1] + uy * 7), (hub[0] + ux * (L - 2), hub[1] + uy * (L - 2))], 1.05), CYANSOUL, waves=1.2, lo=2.2, hi=5)
    # the gilded band that binds the ribs
    h.paint(ring(hub, 7, 5.2, span[0] - 12, span[1] + 12), solid(cap, 3, 1.4), 2)
    g = p.plate(name="guard")
    for i in range(1 + (t >= 2) + (t >= 3)):          # a wing of steel feathers behind
        L = 8 - i * 1.2 + (t >= 3) * .8
        g.paint(curve([(0, 10.6 + i * .9), (L * .55, 12.2 + i * 1.9), (L, 15 + i * 1.7)], [(0, 2.6), (.5, 2.4), (1, .8)]), feather(cap, 3.2 - i * .3),
                2.5 - i * .5)
    p.band(6, cap, 5, 2)
    p.box((-2.2, 7.4, -3), (2.2, 13.4, 3), cap, name="housing")
    if t >= 2:
        p.diamond((0, 10.6), 2.6, 6.6, cap, SKY if t < 4 else CYANSOUL, 1.8, glow=(2.6, 5) if t >= 3 else None)
    if t >= 3:
        tassel(p, (3, 6, 0), 8, BLUECORD, SILVER if t < 4 else GOLD, 12)
        w = p.plate(at=(0, 4, 1), rot=(0, 16, 0), name="streamer", twin=True)
        w.paint(curve([(0, 0), (4, -1.6), (7.4, 1), (10.6, -.6)], [(0, 1.4), (.4, 1.9), (1, .8)]),
                lambda f, X, Y, px: pick(CYANSOUL if t >= 4 else SKY, 4.4 - f.t * 1.8), .5)
    if t >= 5:
        for c_, a, ph in (((-9, 18.6), 60, 0), ((2, 19.4), 8, .5), ((-18.6, 14.6), 78, .25), ((12.4, 5), -20, .75)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 0, a), name="flying_sword", bob=(1.8, ph))
            jian(d, (0, -2.4), (0, 4.6), 2.9, SILVER, CYANSOUL, .5)
            d.paint(curve([(-1.8, -2.4), (1.8, -2.4)], 1.05), flat(GOLD, 4), .5)
            d.paint(curve([(0, -3), (0, -4.6)], 1.05), flat(BLUECORD, 3), .5)


def silver_moon(p, t):
    """The old moon lies on its back: a crescent blade in front of the haft, cradling the full moon it used to be."""
    cap = haft(p, "silver_moon", t)
    c, R_ = (-7.4, 6.8), 9.4 + t * .35
    cut = ring((c[0] + 3.6, c[1] + 3.6), R_ - 1.6)
    h = p.plate(name="crescent")

    def silver(f, X, Y, px):
        return pick(SILVER, 3 + _edge_light(f, px) * 1.1 + ((X * .9 - Y) % 13 < 2.6) * .8)
    h.paint(minus(ring(c, R_), cut), sharp(silver, SILVER, 225, thr=-.1), (2.5, 2.5, .5, 1))
    if t >= 2:          # the night engraved in the blade
        h.paint(minus(ring(c, R_ - 2), ring((c[0] + 3.2, c[1] + 3.2), R_ - .9)), lambda f, X, Y, px: pick(BLUECORD, 2.4 + _edge_light(f, px) * .8), None)
    if t >= 4:
        h.energy(ring(c, R_ - 1.6, R_ - 2.8, 150, 300), ICE, waves=2, lo=1.6, hi=5)
    elif t == 3:
        for a in (180, 206, 232, 262):
            ux, uy = towards(a)
            h.paint(ring((c[0] + ux * (R_ - 2.7), c[1] + uy * (R_ - 2.7)), .6), flat(CLOUD, 5), None)
    k = p.plate(name="cradle")          # two silver arms from the haft to the horns of the moon
    k.paint(curve([(1, 12), (-3, 15.4), (-8.6, 14.8)], [(0, 3), (.5, 2.4), (1, 1.4)]), solid(cap, 3.0), 1.5)
    k.paint(curve([(0, 5), (-2, 2.6), (-3.6, .6)], [(0, 3), (1, 1.6)]), solid(cap, 2.8), 1.5)
    m = p.plate(name="full_moon")
    rr, o = 3.6 + (t >= 3) * .6, (-2, 9)
    m.paint(ring(o, rr), moonface(SILVER if t < 4 else ICE), 3.5 if t < 3 else 4)
    for dx, dy, q in ((-1, 1, 1.1), (2, -1, .6), (-1, -2.6, .6)):
        m.paint(ring((o[0] + dx, o[1] + dy), q), flat(SILVER if t < 4 else ICE, 3), None, z=-.5)
    p.band(5, cap, 5, 2)
    if t >= 3:
        tassel(p, (3.2, 4, 0), 8, BLUECORD, SILVER, 12)
        s = p.plate(name="stars")
        s.paint(curve([(1, 12), (5, 14), (8, 12.6)], [(0, 2.4), (1, 1)]), solid(cap, 3), 1.5)
        star4(s, 3, CLOUD, (9, 12.6), 1)
    if t >= 4:          # a halo behind
        q = p.plate(name="halo")
        q.paint(ring((-2, 9), 11, 10, 20, 110), flat(ICE, 4), .5)
        q.paint(curve([(0, 13), (0, 20.6)], [(0, 1.6), (.5, 2.6), (1, .8)]), blade(SILVER, 0, 2.8), 1)
    if t >= 5:
        for (x, y), off, ph in (((-18, 14.4), 1.5, 0), ((-10, 19.4), .8, .25), ((9.6, 18.6), -.8, .5), ((14, 8), -1.5, .75)):
            d = p.plate(at=(x, y, 0), rot=(0, 16, 0), name="phase", bob=(1.6, ph))
            d.paint(minus(ring((0, 0), 2.5), ring((off * 1.4, .2), 2.1)), moonface(ICE), 1)


def meteor_iron(p, t):
    """A slab of sky iron hammered flat at one end only. The edge has never stopped glowing."""
    cap = haft(p, "meteor_iron", t)
    h = p.plate(name="slab")
    g = t * .25
    skin = stone(DARKSTEEL, 2.5, 5, 3.4)
    edge = [(-18 - g, 2.4), (-16.4, -1.6 - g), (-12.6, -1.2 - g), (-9.4, -4 - g), (-5.6, -1.4)]
    h.paint(poly([(2, 6), (2, 14.4), (-4, 15.6), (-7, 13), (-11.6, 14), (-16, 9)] + edge + [(-5, 3), (-2.6, 3.8)], axis=((0, 12), (-13, -2))),
            skin, (3, .5, .5, .8))
    h.paint(curve(edge, [(0, 2), (.5, 2.6), (1, 1.6)], smooth=False), flat(STEEL if t < 3 else EMBER, 3), None)
    if t >= 3:
        h.energy(curve(edge, [(0, 1.4), (.5, 2.2), (1, 1.2)], smooth=False), FIRE, waves=1.6, lo=1.4 if t < 5 else 2.2, hi=5)
    cracks = [curve([(-2, 12), (-5, 9), (-9, 8), (-12, 3.6), (-12.6, -1)], 1.05), curve([(-9, 8), (-14, 7.4), (-16, 3)], 1.05),
              curve([(-5, 9), (-6, 4), (-8, 0)], 1.05), curve([(-7, 13), (-8.4, 10.4), (-9, 8)], 1.05)]
    if t == 2:
        h.paint(cracks[0], flat(EMBER, 2), None)
    if t >= 3:
        for c_ in cracks[: t - 1]:
            h.energy(c_, FIRE, waves=.9, lo=1.2 if t < 5 else 2, hi=4.6)
    # the raw meteorite is the counterweight
    h.paint(poly([(1, 6.4), (5, 5.4), (8.6, 7), (9.4, 10.4), (7.4, 13.6), (1, 14)]), stone(DARKSTEEL if t < 4 else OBSIDIAN, 2.6, 9, 3),
            lambda f, px: np.minimum(4, 1 + np.floor(f.d)))
    for c_, q in (((6, 11.2), 1.3), ((4.4, 8), 1)):
        h.paint(ring(c_, q), flat(DARKSTEEL, 1), None, z=-.5)
    if t >= 3:
        h.energy(ring((6, 11.2), 1), FIRE, waves=0, lo=1.6, hi=5)
    p.box((-3, 5.4, -4), (3, 7.2, 4), cap, name="strap")
    p.box((-3, 12.6, -3.8), (3, 14.2, 3.8), cap, name="strap")
    if t >= 2:
        for y in (6.3, 13.4):
            for x in (-1.8, 1.8):
                p.box((x - .5, y - .5, -4.6), (x + .5, y + .5, 4.6), STEEL, name="rivet", base=4)
    if t >= 3:          # shards of the crust stand up from the back
        for i, (x, y, n, a) in enumerate(((-6, 13.6, 5.4, 108), (1, 14, 5.4, 84), (-13, 11.4, 4.6, 130))[: t - 1]):
            k = p.plate(name="crust")
            ux, uy = towards(a)
            k.paint(curve([(x, y - 1), (x + ux * n, y + uy * n)], [(0, 3), (1, .8)]), stone(OBSIDIAN if i % 2 else DARKSTEEL, 2.8, i + 2, 2.4), (1.5, .5))
    if t >= 4:
        f = p.plate(name="comet_tail")
        for y, n, b in ((12.6, 8.4, 2), (10, 10, .8), (7, 7, -1)):
            f.light(curve([(7, y), (7 + n * .5, y + b + 1), (7 + n, y + b * 2 + (t >= 5))], [(0, 3.4), (.4, 2.8), (1, .8)]), FIRE, (2, .5), waves=1.2, lo=1, hi=5)
    if t >= 5:
        for (x, y), s_, ph in (((-18, 13), 1.8, 0), ((-10, 19), 2.2, .4), ((5, 20), 1.7, .7), ((-14, -8), 1.4, .25)):
            d = p.plate(at=(x, y, 0), rot=(0, 20, 18), name="fragment", bob=(2, ph))
            d.paint(poly([(-s_, -s_ * .6), (s_ * .2, -s_), (s_, 0), (s_ * .3, s_), (-s_ * .8, s_ * .7)]), stone(DARKSTEEL, 2, 4, 2), 1.5)
            d.paint(ring((0, 0), .8), flat(FIRE, 4), None)


def azure_sky(p, t):
    """The great roc's own foot: three hooked talons on a golden leg, sky-blue feathers at the ankle."""
    cap = haft(p, "azure_sky", t)
    gold = BRONZE if t == 1 else GOLD
    q = p.plate(name="wing")           # half a wing behind, the tool's balance
    for i in range(1 + t):
        a = -30 + i * 100 / (1 + t)
        L = 8.4 + i * .35 + t * .2
        ux, uy = towards(a)
        q.paint(curve([(.6, 9), (.6 + ux * L * .5 + .6, 9 + uy * L * .5 - .8), (.6 + ux * L, 9 + uy * L)], [(0, 2.4), (.5, 3.4), (1, 1)]),
                feather(SKY if i % 2 else AZURE, 3.0, tip=ICE if t >= 3 else None, tip_at=.75), 1.0 if i % 2 else .5)
    f = p.plate(name="ankle_feathers")
    for i, (x, y, a, L) in enumerate(((-1.4, 13, 250, 7), (-4, 13.8, 262, 6.4), (-.6, 14, 96, 5.4), (-3.4, 15.2, 112, 5), (-1, 12, 226, 6.4))[: 2 + (t >= 2) + (t >= 3) + (t >= 4)]):
        ux, uy = towards(a)
        f.paint(curve([(x, y), (x + ux * L * .5 + .6, y + uy * L * .5), (x + ux * L, y + uy * L)], [(0, 2.4), (.5, 3.2), (1, 1)]),
                feather(AZURE if i % 2 else SKY, 3.1, tip=ICE if t >= 3 else None, tip_at=.75), 2.5 if i % 2 else 2)
    h = p.plate(name="talons")
    toes = ([(-6, 14.4), (-12, 15), (-17, 10), (-17.6 - t * .2, 1.4)], [(-6, 13.4), (-10.6, 11.6), (-12.6, 5.4), (-11, -1.6 - t * .3)],
            [(-5, 13), (-6.6, 9), (-7, 4.4), (-4.8, .4)])
    for i, line in enumerate(toes):
        w = [(0, 3.4), (.4, 3.6 - i * .2), (.7, 3), (1, .7)]
        h.paint(curve(line, w), sharp(scales(gold, 2.2, 3.2, 1.8), gold, 200, thr=.6), (2, .5))
        claw = [curve_point(line, v) for v in (.52, .7, .86, 1)]
        h.paint(curve(claw, [(0, 3.4), (.4, 3.2), (1, .7)]), blade(OBSIDIAN if t < 3 else AZURE, 1, 2.8, sheen=.6, edge_ramp=STEEL if t < 3 else ICE), None, z=.5)
        if t >= 4:
            h.energy(curve([curve_point(line, v) for v in (.12, .4, .7, .95)], 1.05), WATER, waves=1.4, lo=1.8, hi=5)
    h.paint(curve([(0, 8), (-.6, 13), (-5, 14.8), (-7.4, 13.4)], [(0, 4), (.5, 4), (1, 4.6)]), scales(gold, 2.4, 3.3, 2), 2.5)
    p.band(5.6, cap, 5, 2)
    p.diamond((0, 9.4), 4.2, 6.4, cap, AZURE if t < 3 else WATER, 2.4, glow=(2.4, 5) if t >= 3 else None)
    if t >= 4:
        k = p.plate(name="crest")
        for x, hgt in ((0, 6), (-2, 4.6), (2, 4.6)):
            k.paint(curve([(x * .4, 13), (x, 13.6 + hgt)], [(0, 2), (.6, 2), (1, .8)]), feather(GOLD, 3.2), 1.5)
    if t >= 5:
        for (x, y), a, ph in (((-13, 19.4), 235, 0), ((13, 17), 290, .5), ((-20.6, 12), 250, .3), ((13, 0), 250, .75)):
            d = p.plate(at=(x, y, 0), rot=(0, 24, 0), name="feather", bob=(2, ph))
            ux, uy = towards(a)
            d.paint(curve([(-ux * 3, -uy * 3), (ux * 3, uy * 3)], [(0, .9), (.5, 2.8), (1, .9)]), feather(SKY, 3.2, tip=ICE), .5)


def eclipse(p, t):
    """The black sun rolls along the furrow: a disc carried in a fork, its burning rim ground to an edge."""
    cap = haft(p, "eclipse", t, upper=False)
    c, R_ = (-8.4, 7), 6 + t * .3
    rim = AMETHYST if t == 1 else CORONA
    o = p.plate(at=(*c, 0), name="rim")
    if t >= 3:          # flares on the working side
        n = 7 if t < 5 else 9
        for k in range(n):
            a = math.radians(118 + 206 * k / (n - 1))
            L = R_ + (4.6 if k % 2 else 3.2) + (t >= 5) * .8
            o.light(curve([(math.cos(a) * (R_ - 1), math.sin(a) * (R_ - 1)), (math.cos(a + .14) * L, math.sin(a + .14) * L)], [(0, 3), (1, .7)]), CORONA, 1,
                    waves=.8, lo=1.4, hi=4.8)
    if t >= 2:
        o.light(ring((0, 0), R_ + 1.6), CORONA, (2.5, .5, .5), waves=2, lo=2.4 if t >= 3 else 1.4, hi=5 if t >= 3 else 4)
    else:
        o.paint(ring((0, 0), R_ + 1.6), solid(rim, 3), (2.5, .5, .5))
    d = p.plate(at=(*c, 0), name="dark_disc")
    d.paint(ring((0, 0), R_), lambda f, X, Y, px: pick(OBSIDIAN, 1.2 + (f.nx * LIGHT[0] + f.ny * LIGHT[1]) * f.s * 1.2), 3)
    if t >= 3:          # the diamond ring: first light at the rim
        d.light(ring((-R_ * .66, R_ * .66), 1.0), SUN, 3.5, waves=0, lo=3, hi=5)
    k = p.plate(at=(0, 0, 3.4), name="fork", twin=True)
    k.paint(curve([(0, 5), (1, 11), (-3, 13.6), (-7, 10.6), (*c,)], [(0, 2.6), (.5, 2.6), (1, 2)]), solid(cap, 3.2, 1.2), .5)
    p.diamond(c, 2.6, 8, cap, rim if t < 4 else CORONA, 1.6, glow=(2.6, 5) if t >= 3 else None)
    b = p.plate(name="shadow_blade")
    b.paint(curve([(0, 8), (4.6, 9), (8, 12), (7.4 + t * .2, 16)], [(0, 4), (.4, 4), (.75, 2.8), (1, .7)]),
            blade(VOID, -1, 2.6, sheen=.7, edge_ramp=rim), (2, .5))
    if t >= 2:
        b.paint(curve([(0, 11), (.4, 15), (-2.4, 18.6)], [(0, 3.6), (.5, 3), (1, .7)]), blade(VOID, 1, 2.6, edge_ramp=rim), (1.5, .5))
    p.band(4.6, cap, 5, 2)
    p.box((-2, 6, -3), (2, 10, 3), cap, name="housing")
    if t >= 4:
        s = p.plate(name="upper_shade")
        s.paint(curve([(-1, 14.4), (-8, 18.4), (-15.6, 15.6)], [(0, 2), (.45, 3.2), (1, .7)]), blade(VOID, 1, 2.4, edge_ramp=CORONA), (1, .5))
        tassel(p, (3, 4, 0), 8, REDCORD, PALEGOLD, 12)
    if t >= 5:
        for (x, y), a, ph in (((-19, 15.6), 110, 0), ((11.4, 18.6), 50, .5), ((13, 4), -50, .25), ((-14.6, -5.4), 200, .75)):
            q = p.plate(at=(x, y, 0), rot=(0, 18, a), name="sliver", bob=(1.8, ph))
            q.paint(minus(ring((0, 0), 2.6), ring((1.4, 0), 2.4)), solid(CORONA, 3.2), 1)


def qilin_horn(p, t):
    """The first farmers hoed with antlers. This one was given freely: gold-shod tines, jade scales, living fire."""
    cap = haft(p, "qilin_horn", t)
    bone = BONE if t == 1 else IVORY

    def horn(f, X, Y, px):
        u = f.t * f.L
        return pick(bone, 2.6 + f.t * 1.5 - f.s * .9 - ((u % 3) < 1) * .9)
    h = p.plate(name="antler")
    beam = [(0, 9), (-4, 13.6), (-10.6, 14.6), (-17, 11.6 - t * .1)]
    n = (2, 3, 3, 4, 4)[t - 1]
    for i in range(n):
        u = .34 + .5 * i / max(1, n - 1)
        x, y = curve_point(beam, u)
        L = 12.6 + t * .35 - (n - 1 - i) * .9
        tine = [(x, y), (x - 2, y - L * .5), (x - .4, y - L)]
        h.paint(curve(tine, [(0, 3), (.5, 2.5), (1, .8)]), horn, (1.5, .5))
        if t >= 2:
            h.paint(curve([curve_point(tine, v) for v in (.66, .84, 1)], [(0, 2.5), (1, .8)]), blade(GOLD, -1, 3.2), None)
        if t >= 4:
            h.energy(curve([curve_point(tine, v) for v in (.05, .3, .62)], 1.05), SPIRIT, waves=1, lo=1.6, hi=5)
    tip = [curve_point(beam, .86), (-18.6, 9.6), (-18.4, 3.6 - t * .3)]
    h.paint(curve(tip, [(0, 2.6), (1, .7)]), horn, (1.5, .5))
    if t >= 2:
        h.paint(curve([curve_point(tip, v) for v in (.55, .8, 1)], [(0, 2.4), (1, .7)]), blade(GOLD, -1, 3.2), None)
    h.paint(curve(beam, [(0, 4.6), (.4, 4.2), (.8, 3.2), (1, 2.4)]), horn, (2.5, 1))
    back = [(0, 9), (4.6, 12.4), (8.6, 14), (9, 18)]
    h.paint(curve(back, [(0, 4.4), (.5, 3), (1, .8)]), horn, (2, .5))
    if t >= 3:
        h.paint(curve([(6, 13.4), (9.4, 12.6), (12.4, 14.4)], [(0, 2.4), (1, .8)]), horn, (1.5, .5))
    if t >= 4:
        h.paint(curve([(-6, 14.4), (-6, 17.4), (-8.6, 20)], [(0, 2.6), (1, .8)]), horn, (1.5, .5))
        h.energy(curve([curve_point(beam, v) for v in (.12, .4, .7, .92)], 1.05), SPIRIT, waves=1.5, lo=1.6, hi=5)
    k = p.plate(name="scale_collar")
    k.paint(poly([(-3, 4.6), (3, 4.6), (4.4, 8.6), (2.8, 12), (-2.8, 12), (-4.4, 8.6)]), scales(JADE, 3, 3.1, 2.5), 3.0)
    p.band(4.4, cap, 6, 2)
    if t >= 3:
        for y, a in ((10.6, 6), (8.4, -14), (6.4, -34)):
            m = p.plate(at=(2.6, y, 2), rot=(0, 14, a), name="mane", twin=True)
            m.light(curve([(0, 0), (3, .8), (6.4, -.4), (9 if t < 5 else 10.4, 1.2)], [(0, 2.6), (.4, 2.8), (1, .8)]), SPIRIT if t >= 4 else JADE, .5, waves=1,
                    lo=1.4, hi=3.8)
    p.diamond((0, 8.4), 3.4, 7, cap, JADE if t < 3 else SPIRIT, 2, glow=(2.4, 5) if t >= 3 else None)
    if t >= 4:
        tassel(p, (3.4, 3.6, 0), 8, REDCORD, GOLD, 10)
    if t >= 5:
        for (x, y), ph in (((-12, 19.6), 0), ((-20.6, 14), .4), ((4, 19), .6), ((14, 18), .8), ((-14.6, -4), .2)):
            d = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="qilin_fire", bob=(1.8, ph))
            d.paint(curve([(0, -1.6), (.6, 0), (-.4, 2.4)], [(0, 2.6), (.4, 2.8), (1, .8)]), flame(SPIRIT, 2.4), 1)
