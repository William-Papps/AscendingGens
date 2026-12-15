"""Nascent soul tools: silver moon, meteor iron, azure sky, eclipse, qilin horn. The heavens lend their shapes."""
from parts import *
from t2_adept import _edge_light


def moonface(r, seed=2):
    """A round moon: lit from the top left, three craters."""
    def f_(f, X, Y, px):
        lam = f.nx * LIGHT[0] + f.ny * LIGHT[1]
        v = 4.2 + lam * f.s * 1.3
        return pick(r, v)
    return f_


def silver_moon(p, t):
    """The new moon is the blade, the full moon is the socket, and the haft is the night between them."""
    sh = shaft(p, bar(BLUECORD if t >= 3 else DARKWOOD, 2.2, 1.0), -15, 9)
    grip(sh, wrap(LEATHER if t < 3 else WHITECORD), -13, -5)
    cap = STEEL if t == 1 else SILVER
    p.band(-4.5, cap, 5, 1)
    p.band(-15, cap, 4, 2)
    p.box((-1, -17.4, -1), (1, -15.6, 1), cap, name="pommel")
    if t >= 3:          # stars along the haft
        for x, y in ((0, 5), (-1, 2), (1, -1.6), (0, -3)):
            sh.paint(ring((x, y), .6), flat(CLOUD, 5), None)
    R_ = 13 + t * .55
    h = p.plate(name="crescent")
    moon = moved(minus(ring((0, 2), R_), ring((.8, -4.2 - t * .15), R_ + .6)), rot=13, about=(0, 8))
    h.paint(moon, lambda f, X, Y, px: pick(SILVER, 3.1 - X * .05 + _edge_light(f, px) * 1.1
                                           + ((X * .9 - Y) % 15 < 3) * .8), (2.5, 2.5))
    inner = moved(minus(ring((0, 2), R_ - 1.2), ring((.6, -3.0), R_ + .2)), rot=13, about=(0, 8))
    if t >= 2:          # a darker field with a pale engraved rim
        h.paint(inner, lambda f, X, Y, px: pick(BLUECORD, 2.4 - X * .05 + _edge_light(f, px) * .8), None)
    if t >= 4:
        h.energy(moved(ring((.2, .4), R_ - .2, R_ - 1.4, 25, 155), rot=13, about=(0, 8)), ICE, waves=2, lo=1.6, hi=5)
    elif t == 3:
        for x, y in ((-8, 10.4), (-4, 12.8), (2, 13.4), (7, 11.4)):
            h.paint(ring((x, y), .6), flat(CLOUD, 5), None)
    p.band(5, cap, 5, 2)
    m = p.plate(name="full_moon")
    rr = 3.4 + (t >= 3) * .8
    m.paint(ring((0, 9), rr), moonface(SILVER if t < 4 else ICE), 3.5 if t < 3 else 4)
    for c_, q in (((-1, 10), 1.1), ((2, 8), .6), ((-1, 6), .6)):
        m.paint(ring(c_, q), flat(SILVER if t < 4 else ICE, 3), None, z=-.5)
    for s_ in (1, -1):   # claws from the haft hold both moons
        k = p.plate(name="claw")
        k.paint(curve([(s_ * .6, 4.6), (s_ * (rr + 1), 6.6), (s_ * (rr + 1), 11), (s_ * 1.6, 14.4)],
                      [(0, 2), (.5, 1.1), (1, .9)]), solid(cap, 3.0), 2.5)
    if t >= 3:
        tassel(p, (3.2, 4, 0), 8, BLUECORD, SILVER, 12)
    if t >= 4:          # a halo behind the crescent
        o = p.plate(name="halo")
        o.paint(ring((0, 9), 10.6, 9.6, 48, 106), flat(ICE, 4), .5)
        o.paint(curve([(0, 14), (0, 21)], [(0, 1.6), (.5, 2.6), (1, .8)]), blade(SILVER, 0, 2.8), 1)
        p.gem((0, -18.6, 0), 2, ICE, name="pommel_gem")
    if t >= 5:          # the phases rise and set round the head
        for (x, y), off, ph in (((-16, 12), 1.5, 0), ((-9.6, 18.6), .8, .25), ((9.6, 18), -.8, .5), ((15.4, 11), -1.5, .75)):
            d = p.plate(at=(x, y, 0), rot=(0, 16, 0), name="phase", bob=(1.6, ph))
            d.paint(minus(ring((0, 0), 2.5), ring((off * 1.4, .2), 2.1)), moonface(ICE), 1)


def meteor_iron(p, t):
    """Sky iron, forged where it fell. The core never cooled: every hammer blow opened another glowing seam."""
    sh = shaft(p, wood(EBONY, seed=23), -15, 9)
    grip(sh, wrap(LEATHER if t < 4 else REDCORD), -13, -5)
    cap = IRON if t < 3 else DARKSTEEL
    p.band(-4.5, cap, 5, 1)
    p.box((-2, -17, -2), (2, -14.4, 2), DARKSTEEL, name="pommel_slag")
    h = p.plate()
    r = 13.5 + t * .6
    skin = stone(DARKSTEEL, 2.5, 5, 3.2)
    beak = poly([(2, 5.6), (-3, 4.6), (-5, 6), (-8.6, 3.4), (-10.4, 4.6), (-r, -1.4), (-r - .2, 4), (-r + 2, 9), (-11, 10.4),
                 (-8.8, 13.4), (-5, 12.4), (-3, 15), (2, 14)], axis=((2, 10), (-r, 1)))
    h.paint(beak, lambda f, X, Y, px: np.where(((f.d < px) & (f.ny < 0))[..., None], pick(STEEL, 4),
                                               skin(f, X, Y, px)), (3, .5, .5))
    # the raw meteorite behind: a cratered lump
    lump = poly([(0, 5.6), (5, 4.6), (9.6, 6), (11, 9.6), (9.4, 13.4), (5.6, 15), (1, 14)])
    h.paint(lump, stone(DARKSTEEL if t < 4 else OBSIDIAN, 2.6, 9, 3), lambda f, px: np.minimum(4, 1 + np.floor(f.d)))
    for c_, q in (((7, 11.6), 1.5), ((4.6, 8), 1.1), ((8.6, 7.8), .9)):
        h.paint(ring(c_, q), flat(DARKSTEEL, 1), None, z=-.5)
    cracks = [curve([(-2, 12), (-4, 9.4), (-7, 8.6), (-9, 6.4)], 1.05), curve([(4, 14), (5.4, 10), (3, 7)], 1.05),
              curve([(-9, 6.4), (-r + 1.2, 2)], 1.05), curve([(5.4, 10), (9.6, 10)], 1.05),
              curve([(-4, 9.4), (-3, 6.8)], 1.05), curve([(-7, 8.6), (-8.6, 10.6)], 1.05)]
    if t == 2:
        for c_ in cracks[:2]:
            h.paint(c_, flat(EMBER, 2), None)
    if t >= 3:
        for c_ in cracks[: 3 + (t - 3) * 2]:
            h.energy(c_, FIRE, waves=.9, lo=1.2 if t < 5 else 2, hi=4.6)
        for c_, q in (((7, 11.6), 1.1),):
            h.energy(ring(c_, q), FIRE, waves=0, lo=1.6, hi=5)
    # crude iron straps riveted over the socket
    p.box((-3, 5.4, -4), (3, 7.2, 4), cap, name="strap")
    p.box((-3, 12.6, -3.8), (3, 14.2, 3.8), cap, name="strap")
    if t >= 2:
        for y in (6.3, 13.4):
            for x in (-1.8, 1.8):
                p.box((x - .5, y - .5, -4.6), (x + .5, y + .5, 4.6), STEEL, name="rivet", base=4)
    p.band(3.6, cap, 5, 2)
    if t >= 3:          # shards of the crust stand up from the spine
        for i, (x, y, n, a) in enumerate(((-4.4, 13, 5.4, 112), (2, 14, 5, 80), (-9, 10.6, 4.4, 128))[: t - 1]):
            k = p.plate(name="crust")
            a = math.radians(a)
            k.paint(curve([(x, y - 1), (x + math.cos(a) * n, y + math.sin(a) * n)], [(0, 3), (1, .8)]),
                    stone(OBSIDIAN if i % 2 else DARKSTEEL, 2.8, i + 2, 2.4), (1.5, .5))
    if t >= 4:          # the tail of the falling star
        f = p.plate(name="comet_tail")
        for y, n, b in ((13.2, 9.4, 1.6), (10, 10.6, .4), (6.6, 7.6, -1.2)):
            f.light(curve([(8, y), (8 + n * .5, y + b + 1), (8 + n, y + b * 2 + (t >= 5))], [(0, 3.4), (.4, 2.8), (1, .8)]),
                    FIRE, (2, .5), waves=1.2, lo=1, hi=5)
        p.gem((0, -18, 0), 2, FIRE, name="ember")
    if t >= 5:
        for (x, y), s_, ph in (((-15, 12.4), 1.8, 0), ((-9, 18.2), 2.2, .4), ((5, 20), 1.7, .7), ((-17, -2), 1.4, .25)):
            d = p.plate(at=(x, y, 0), rot=(0, 20, 18), name="fragment", bob=(2, ph))
            d.paint(poly([(-s_, -s_ * .6), (s_ * .2, -s_), (s_, 0), (s_ * .3, s_), (-s_ * .8, s_ * .7)]),
                    stone(DARKSTEEL, 2, 4, 2), 1.5)
            d.paint(ring((0, 0), .8), flat(FIRE, 4), None)


def azure_sky(p, t):
    """The wings of the great roc, whose back is the sky: feathers of blue enamel hung from a golden bone."""
    sh = shaft(p, bar(BLUECORD, 2.4, 1.1) if t > 1 else wood(DARKWOOD), -15, 9)
    grip(sh, wrap(LEATHER if t < 3 else BLUECORD), -13, -5)
    cap = BRONZE if t == 1 else GOLD
    p.band(-4.5, cap, 5, 1)
    p.band(1.6, cap, 4, 1)
    spike_pommel(p, cap, -15, WATER if t >= 4 else None)
    r = 13.8 + t * .6
    bone = [(0, 9.6), (-4.4, 13.4), (-10.4, 12.6), (-r, 5)]
    h = p.plate(name="wing")
    # flight feathers hang from the leading bone; the outermost runs out into the point of the pick
    n = 4 + t
    for i in range(n):
        u = .16 + .74 * i / (n - 1)
        x, y = curve_point(bone, u)
        L = 5.4 + 3.4 * u
        dx = -.35 - u * .25
        ln = math.hypot(dx, 1)
        tipx, tipy = x + dx / ln * L, y - L / ln
        tipx = max(tipx, -20.5)
        h.paint(curve([(x, y), ((x + tipx) / 2 + .7, (y + tipy) / 2), (tipx, tipy)], [(0, 2.6), (.5, 3.2), (1, 1)]),
                feather(AZURE if i % 2 else SKY, 3.1, tip=ICE if t >= 3 else None, tip_at=.8), 1.0 if i % 2 else .5)
    h.paint(curve(bone, [(0, 4), (.4, 3.4), (.8, 2.4), (1, .8)]), blade(cap, -1, 3.0, sheen=.8), (2.5, .5))
    if t >= 4:
        h.energy(curve(bone, 1.05), WATER, waves=1.6, lo=2, hi=5)
    # the other wing, half folded
    q = p.plate(name="wing_folded")
    bone2 = [(0, 9.6), (4, 12.4), (8.6 + t * .3, 10)]
    for i in range(2 + t // 2):
        u = .3 + .6 * i / (1 + t // 2)
        x, y = curve_point(bone2, u)
        L = 5.2 - i * .2
        q.paint(curve([(x, y), (x + 1.4, y - L * .5), (x + 2, y - L)], [(0, 2.4), (.5, 3), (1, 1)]),
                feather(SKY if i % 2 else AZURE, 3.0, tip=ICE if t >= 3 else None, tip_at=.75), 1.0 if i % 2 else .5)
    q.paint(curve(bone2, [(0, 4), (.5, 3), (1, 1)]), blade(cap, 1, 3.0, sheen=.8), (2.5, .5))
    if t >= 2:          # covert scales near the socket
        c = p.plate(at=(0, 0, 2.4), name="coverts", twin=True)
        c.paint(curve([(-1, 10), (-5, 10.6), (-8.6, 9.4)], [(0, 4), (.5, 3.4), (1, 1.4)]), scales(AZURE, 2, 3.4, 1.6), .5)
        c.paint(curve([(1, 10), (4, 10.4), (6.4, 9.2)], [(0, 4), (.5, 3), (1, 1.4)]), scales(AZURE, 2, 3.2, 1.6), .5)
    p.band(5.6, cap, 5, 2)
    p.diamond((0, 9.4), 4.2, 6.4, cap, AZURE if t < 3 else WATER, 2.4, glow=(2.4, 5) if t >= 3 else None)
    if t >= 3:          # a raised golden crest, then a second pair of wings
        k = p.plate(name="crest")
        for x, hgt in ((0, 6), (-2, 4.6), (2, 4.6)):
            k.paint(curve([(x * .4, 11.6), (x, 12 + hgt)], [(0, 2), (.6, 2), (1, .8)]), feather(GOLD, 3.2), 1.5)
    if t >= 4:
        w = p.plate(at=(0, 11.4, 1.8), rot=(0, 0, 0), name="upper_wing", twin=True)
        for i in range(4):
            a = math.radians(156 - i * 13)
            L = 11 - i * 1.5
            w.paint(curve([(0, 0), (math.cos(a) * L * .5, math.sin(a) * L * .5 + 1), (math.cos(a) * L, math.sin(a) * L)],
                          [(0, 2), (.5, 2.8), (1, .9)]), feather(AZURE if i % 2 else SKY, 3.2, tip=ICE), .5)
    if t >= 5:
        for (x, y), a, ph in (((-18, 14), 235, 0), ((13.6, 16), 290, .5), ((5, 20), 280, .3), ((14, 3), 250, .75)):
            d = p.plate(at=(x, y, 0), rot=(0, 24, 0), name="feather", bob=(2, ph))
            aa = math.radians(a)
            d.paint(curve([(-math.cos(aa) * 3, -math.sin(aa) * 3), (math.cos(aa) * 3, math.sin(aa) * 3)],
                          [(0, .9), (.5, 2.8), (1, .9)]), feather(SKY, 3.2, tip=ICE), .5)


def eclipse(p, t):
    """The instant the sun goes out: a black disc, a burning rim, and blades cut from the shadow."""
    sh = shaft(p, wood(EBONY, seed=29), -15, 9)
    grip(sh, wrap(LEATHER if t < 2 else REDCORD), -13, -5)
    cap = DARKSTEEL if t < 3 else PALEGOLD
    p.band(-4.5, cap, 5, 1)
    spike_pommel(p, cap, -15, CORONA if t >= 4 else None)
    r = 14 + t * .6
    h = p.plate(name="shadow_blade")
    beak = curve([(0, 9.6), (-6, 12), (-11.6, 8.8), (-r, 1)], [(0, 4.4), (.35, 5.4), (.75, 3.8), (1, .7)])
    h.paint(beak, blade(VOID, 1, 2.6, sheen=.7, edge_ramp=AMETHYST if t == 1 else CORONA), (2, .5))
    tail = curve([(0, 9.6), (5, 8.4), (8, 11.4), (7.4 + t * .2, 15)], [(0, 4.4), (.4, 4), (.75, 2.8), (1, .7)])
    h.paint(tail, blade(VOID, -1, 2.6, sheen=.7, edge_ramp=AMETHYST if t == 1 else CORONA), (2, .5))
    if t >= 2:
        h.paint(curve([(-3, 11.4), (-7, 12), (-11, 9.4)], 1.05), flat(VIOLET, 3), None)
    if t >= 4:
        h.energy(curve([(-3, 11.4), (-7, 12), (-12, 8.6), (-r + .8, 3)], 1.05), CORONA, waves=1.5, lo=1, hi=5)
    # corona, then the disc in front of it
    R_ = 4.2 + t * .25
    o = p.plate(at=(0, 9.6, 0), name="corona")
    if t >= 3:
        for k in range(8 if t < 5 else 12):          # flares lick outwards past the disc
            a = math.radians(360 * k / (8 if t < 5 else 12) + 11)
            L = R_ + (4.2 if k % 2 else 2.8) + (t >= 5) * 1.2
            o.light(curve([(math.cos(a) * (R_ - 1), math.sin(a) * (R_ - 1)), (math.cos(a + .14) * L, math.sin(a + .14) * L)],
                          [(0, 2.6), (1, .7)]), CORONA, 1.5, waves=.8, lo=1.4, hi=4.8)
    if t >= 2:
        o.light(ring((0, 0), R_ + 1), CORONA, 2.5, waves=2, lo=2.4 if t >= 3 else 1.6, hi=5)
    else:
        o.paint(ring((0, 0), R_ + 1), solid(AMETHYST, 3), 2.5)
    d = p.plate(at=(0, 9.6, 0), name="dark_disc")
    d.paint(ring((0, 0), R_), lambda f, X, Y, px: pick(OBSIDIAN, 1.2 + (f.nx * LIGHT[0] + f.ny * LIGHT[1]) * f.s * 1.2), 3.5)
    if t >= 3:          # the diamond ring: first light at the rim
        d.light(ring((-R_ * .66, R_ * .66), 1.0), SUN, 4, waves=0, lo=3, hi=5)
    p.band(3.6, cap, 5, 2)
    for s_ in (1, -1):
        k = p.plate(name="prongs")
        k.paint(curve([(0, 3), (s_ * 3.6, 4.6), (s_ * 4.4, 7)], [(0, 2.4), (1, .9)]), solid(cap, 3.2), 3.0)
    if t >= 4:
        s = p.plate(name="upper_shade")
        s.paint(curve([(0, 14), (-6, 18), (-13, 15.4)], [(0, 2), (.45, 3.2), (1, .7)]), blade(VOID, 1, 2.4, edge_ramp=CORONA),
                (1, .5))
        tassel(p, (3, 1.6, 0), 8, REDCORD, PALEGOLD, 12)
    if t >= 5:          # slivers of shadow pulled into orbit
        for (x, y), a, ph in (((-17, 12), 110, 0), ((12.4, 18), 50, .5), ((14.6, 5), -50, .25), ((-12, 0), 200, .75)):
            q = p.plate(at=(x, y, 0), rot=(0, 18, a), name="sliver", bob=(1.8, ph))
            q.paint(minus(ring((0, 0), 2.6), ring((1.4, 0), 2.4)), solid(CORONA, 3.2), 1)


def qilin_horn(p, t):
    """Shed by the beast that walks without bending the grass: a branching horn capped in gold, its flame still alive."""
    sh = shaft(p, bar(IVORY, 2.6, 1.1) if t >= 2 else wood(OAK, seed=3), -15, 9)
    grip(sh, wrap(REDCORD if t >= 3 else LEATHER), -13, -5)
    cap = BRONZE if t == 1 else GOLD
    p.band(-4.5, cap, 5, 1)
    p.band(2, cap, 4, 1)
    spike_pommel(p, cap, -15, SPIRIT if t >= 4 else None)
    h = p.plate(name="horn")
    r = 14 + t * .6

    def horn(f, X, Y, px):          # growth rings, paler to the tip
        u = f.t * f.L
        return pick(BONE if t == 1 else IVORY, 2.6 + f.t * 1.5 - f.s * .9 - ((u % 3) < 1) * .9)
    main = [(0, 9), (-5, 12), (-11, 10.6), (-r, 4)]
    back = [(0, 9), (5, 11), (9.6, 8.4)]
    # tines first, the beams over them
    tines = [((-4.6, 12), (-5.6, 15.6), (-9.6, 18.4)), ((4, 10.6), (6, 13.8), (10, 15.2)),
             ((-9, 11.6), (-11.4, 13.8), (-15.6, 14)), ((-1, 11), (.6, 15), (-1.2, 19.4)),
             ((6.6, 10.4), (9.6, 11.6), (13.4, 10.6))]
    for i, (a, b, c) in enumerate(tines[: t]):
        h.paint(curve([a, b, c], [(0, 2.8), (.5, 2.2), (1, .8)]), horn, (1.5, .5))
        if t >= 3:
            u = [curve_point([a, b, c], v) for v in (.74, 1)]
            h.paint(curve(u, [(0, 1.9), (1, .8)]), solid(GOLD, 3.6), None)
    h.paint(curve(main, [(0, 4.6), (.4, 4.2), (.8, 2.8), (1, .7)]), horn, (2.5, .5))
    h.paint(curve(back, [(0, 4.6), (.5, 3.4), (1, .8)]), lambda f, X, Y, px: horn(
        F(f.inside, f.t, -f.s, f.d, f.nx, f.ny, f.L), X, Y, px), (2.5, .5))
    if t >= 2:          # the point is shod in gold
        a, b, c = (curve_point(main, v) for v in (.8, .9, 1))
        h.paint(curve([a, b, c], [(0, 3), (1, .8)]), blade(GOLD, 1, 3.0), (1.5, .5))
    if t >= 4:
        h.energy(curve([curve_point(main, v) for v in (.12, .3, .5, .78)], 1.05), SPIRIT, waves=1.5, lo=1.6, hi=5)
        h.energy(curve([curve_point(back, v) for v in (.15, .5, .85)], 1.05), SPIRIT, waves=1, lo=1.6, hi=5)
    # a collar of jade scales and a mane
    k = p.plate(name="scale_collar")
    k.paint(poly([(-3, 4.6), (3, 4.6), (4.6, 9), (3, 12.4), (-3, 12.4), (-4.6, 9)]), scales(JADE, 3, 3.1, 2.5), 3.0)
    p.band(4.4, cap, 6, 2)
    if t >= 3:
        for y, a in ((12, 24), (9.6, 4), (7, -18)):
            m = p.plate(at=(2.6, y, 2), rot=(0, 14, a), name="mane", twin=True)
            m.light(curve([(0, 0), (3, .8), (6.4, -.4), (9 if t < 5 else 10.4, 1.2)], [(0, 2.6), (.4, 2.8), (1, .8)]),
                    SPIRIT if t >= 4 else JADE, .5, waves=1, lo=1.4, hi=3.8)
    p.diamond((0, 8.8), 3.4, 7, cap, JADE if t < 3 else SPIRIT, 2, glow=(2.4, 5) if t >= 3 else None)
    if t >= 4:
        tassel(p, (3.4, 3.6, 0), 8, REDCORD, GOLD, 10)
    if t >= 5:          # qilin fire gathers on the tines
        for (x, y), ph in (((-11, 20), 0), ((-18, 13.6), .4), ((12, 18), .6), ((-19.4, 5), .8), ((15.6, 12), .2)):
            d = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="qilin_fire", bob=(1.8, ph))
            d.paint(curve([(0, -1.6), (.6, 0), (-.4, 2.4)], [(0, 2.6), (.4, 2.8), (1, .8)]), flame(SPIRIT, 2.4), 1)
