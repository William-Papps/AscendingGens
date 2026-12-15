"""Core formation tools: emerald serpent, bronze talisman, mountain spirit, mistveil, gale sword."""
from parts import *
from t2_adept import _edge_light


def coil(p, r_, y0, y1, turns, w=2.6, paint=None, name="coil", reach=2.6):
    """A body wound round the haft: strands cross in front going up one way and behind going the other."""
    step = (y1 - y0) / turns
    f = p.plate(at=(0, 0, 2.2), name=name)
    b = p.plate(at=(0, 0, -2.2), name=name + "_back")
    for i in range(turns):
        y = y0 + i * step
        f.paint(curve([(-reach, y), (0, y + step * .2), (reach, y + step * .5)], w), paint, 1.5)
        b.paint(curve([(reach, y + step * .5), (0, y + step * .75), (-reach, y + step)], w), paint, 1.5)


def emerald_serpent(p, t):
    """A temple viper has made the haft its tree; the pick is the long fang-blade in its jaws."""
    sh = shaft(p, wood(EBONY, seed=14), -15, 9)
    grip(sh, wrap(LEATHER), -13, -6)
    cap = BRONZE if t < 3 else GOLD
    p.band(-5.5, cap, 5, 1)
    spike_pommel(p, cap, -15, EMERALD if t >= 4 else None)
    skin = scales(EMERALD, 2, 3.0, 2.0, belly=PALEGOLD)
    if t >= 2:
        coil(p, 0, -4, 6, 2 + (t >= 4), 3, skin)
    h = p.plate(name="blade")
    r = 14 + t * .6
    h.paint(curve([(-2, 9.8), (-8, 9.6), (-r, 3)], [(0, 3.6), (.5, 3.8), (1, .7)]),
            blade(STEEL if t < 4 else SPIRIT, 1, base=2.8, sheen=.8, ridge=.8), (1.5, .5))
    if t >= 4:
        h.energy(curve([(-6, 9.8), (-r + 1.6, 4.4)], 1.05), SPIRIT, waves=1.3, lo=2.4, hi=5)
    s = p.plate(name="serpent")
    # the neck arches over the haft; the tail whips out behind as the counterweight
    s.paint(curve([(0, 7), (4.6, 9), (3.6, 13.4), (-2, 13.2)], [(0, 3), (.5, 4), (1, 4.2)]), skin, 2.0)
    s.paint(curve([(1, 7), (6, 5.6), (10.4 + t * .3, 8), (9.6 + t * .3, 11.4)], [(0, 3), (.5, 2.6), (1, .8)]), skin, 1.5)
    # skull: flat crown, heavy brow, upper jaw drawn over the blade
    s.paint(poly([(1, 15.4), (-3.6, 15.8), (-7.6, 13.6), (-10, 11.4), (-9, 10.2), (-4, 11), (0, 10.4)],
                 axis=((1, 13), (-10, 11))), lambda f, X, Y, px: pick(EMERALD, 3.3 + _edge_light(f, px) * 1.2
                 + (np.floor(X - Y) % 3 == 0) * .7), (2.5, 1.5, 1.5, .5))
    s.paint(curve([(0, 10), (-3.6, 8), (-7, 7.4)], [(0, 3), (.6, 2), (1, .9)]), solid(EMERALD, 2.6), 1.5)      # jaw
    s.paint(curve([(-8.6, 11), (-8.8, 8)], [(0, 1.6), (1, .9)]), flat(IVORY, 4), 2.0)                       # fangs
    s.paint(curve([(-5.6, 8), (-5.8, 10)], 1), flat(IVORY, 3), 1.5)
    s.paint(ring((-4, 13.2), 1.1), flat(SUN if t >= 3 else GOLD, 4), None, z=.5)
    s.paint(ring((-4, 13.2), .5), flat(OBSIDIAN, 0), None)
    if t >= 3:          # brow horns and a gilded crest
        k = p.plate(at=(0, 14.4, 1.6), rot=(0, -16, 0), name="horns", twin=True)
        k.paint(curve([(-2, 0), (2, 2.4), (6.4, 2.2)], [(0, 2.2), (.5, 1.8), (1, .8)]), blade(PALEGOLD, None, 3.2), .5)
        s.paint(curve([(-6, 14.6), (-2, 16.4), (2, 15.4)], 1.1), solid(GOLD, 3.4), 1.0)
    if t >= 4:          # a hood spreads behind the skull
        d = p.plate(at=(2, 13, 1.2), rot=(0, 24, 0), name="hood", twin=True)
        d.paint(curve([(-2, -3.4), (3.6, -2.6), (6.4, 2.6), (2.6, 7)], [(0, 1), (.4, 5), (.75, 4), (1, .9)]),
                scales(EMERALD, 2.4, 2.6, 2.0), .5)
        d.paint(ring((3.6, .6), 1.1), flat(GOLD, 4), None, z=.25)
    p.band(5.4, cap, 5, 1.6)
    if t >= 5:          # the dragon pearl it guards
        p.gem((-13, 12.6, 0), 3, SPIRIT, name="pearl", bob=(1.4, 0))
        w = p.plate(name="crest_fins")
        for x, y, n in ((1.6, 15.4, 4.6), (4.6, 14.2, 4.4), (6.4, 11.6, 3.8)):
            w.paint(curve([(x, y), (x + n * .35, y + n * .7), (x + n, y + n * .8)], [(0, 2.6), (1, .9)]),
                    blade(SPIRIT, None, 2.6), (1, .5))
        for c_, a, ph in (((-17.4, 9), 100, .5), ((14.6, 14), 70, .3), ((-8, 19), 20, .7)):
            shard(p, c_, 6, 3.1, a, SPIRIT, bob=(1.8, ph))


MASK = ["0.......0", "30.....03", "330...033", "343303343", "45c434c54", ".4344434.", ".34.4.43.", "..30503..", "...303..."]


def coin(p, c, bob=None, rot=0, r_=2.4, name="coin"):
    """An old cash coin: round as heaven, with the square hole of earth."""
    d = p.plate(at=(c[0], c[1], c[2] if len(c) > 2 else 0), rot=(0, rot, 0), name=name, bob=bob)
    d.paint(minus(ring((0, 0), r_), poly([(-.6, -.6), (.6, -.6), (.6, .6), (-.6, .6)])),
            lambda f, X, Y, px: pick(GOLD, 3 + _edge_light(f, px) * 1.3), .5)
    return d


def bronze_talisman(p, t):
    """A dagger-axe from an ancestral tomb, green with age; its taotie mask still keeps the seals."""
    sh = shaft(p, wood(DARKWOOD, seed=21), -15, 14)
    grip(sh, wrap(TWINE if t < 3 else REDCORD), -13, -5)
    p.band(-4.5, BRONZE, 5, 1)
    p.band(-15, BRONZE, 5, 2)
    p.band(1.5, VERDIGRIS if t < 3 else BRONZE, 4, 1.4)
    h = p.plate()
    r = 13.5 + t * .5
    # the ge blade: straight back, waisted edge, a long lozenge point
    ge = poly([(1, 13), (-6, 13.4), (-11, 11.4), (-r - .4, 5.6), (-10, 6.6), (-6.4, 7), (-5.2, 4), (-5.6, -.4), (-3, 1.4),
               (1, 1.4)], axis=((1, 10), (-r, 6.4)))

    def patina(f, X, Y, px):
        c = blade(BRONZE, 0, 2.8, sheen=.6, edge_ramp=PALEGOLD if t >= 3 else None)(f, X, Y, px)
        v = pick(VERDIGRIS, 2.9 + _edge_light(f, px) + (np.floor(X * .5 + Y) % 3 == 0) * .6)
        age = hash2(np.floor((X + 40) / 3), np.floor((Y + 40) / 2), 4) > (.35 if t < 3 else .62)
        return np.where((age & (f.d > 1.1 * px))[..., None], v, c)
    h.paint(ge, patina, (2.0, .5))
    h.paint(curve([(-2, 10.4), (-8, 10), (-r + 1.6, 7)], 1.05), flat(BRONZE, 1), None)
    # the square tang behind, pierced and notched
    h.paint(minus(poly([(0, 12), (8.4, 12), (9.4, 10), (8.4, 7.6), (0, 7.6)]), ring((6, 9.8), 1.1)), patina, (2, .5, .5))
    if t >= 2:          # upper spear point turns it into a halberd
        h.paint(curve([(0, 11), (0, 14), (0, 18.6 + t * .3)], [(0, 3), (.4, 4), (1, .7)]), patina, (2, .5))
    if t >= 4:
        h.energy(curve([(-2, 10.4), (-8, 10), (-r + 1.6, 7)], 1.05), SPIRIT, waves=1.6, lo=2, hi=5)
        h.energy(curve([(0, 13), (0, 17.6)], 1.05), SPIRIT, waves=1, lo=2, hi=5)
    p.band(4.6, BRONZE, 5, 2)
    m = p.plate(at=(0, 9.6, 3), name="taotie", twin=True)
    if t >= 3:
        Sprite(MASK, BRONZE, {"c": (SPIRIT if t >= 4 else CINNABAR, 4)}).place(m, thick=.5)
        for s_ in (1, -1):
            k = p.plate(at=(s_ * 3.4, 12.6, 2.4), rot=(0, 0, 0), name="mask_horns", twin=True)
            k.paint(curve([(0, 0), (s_ * 2, 1.2), (s_ * 1.6, 3.4)], [(0, 1.8), (1, .9)]), solid(PALEGOLD, 3), .5)
    else:
        m.paint(ring((0, 0), 2.6), solid(BRONZE, 3.2, 1.4), .5)
        m.paint(ring((0, 0), 1), flat(VERDIGRIS, 3), .5)
    if t >= 2:
        talisman(p, (3, 3, 0), 8, 8, REDCORD)
    if t >= 3:
        talisman(p, (-3, 2.4, 0), 6, -8, REDCORD)
    if t >= 4:          # a bronze bell and a cash coin on a cord
        b = p.plate(at=(8, 7.4, 0), rot=(0, 0, 4), name="bell")
        b.paint(curve([(0, .6), (0, -2)], 1), flat(REDCORD, 3), .5)
        b.paint(poly([(-1.1, -2), (1.1, -2), (2.2, -6), (-2.2, -6)]), solid(BRONZE, 3.2, 1.3), 1.5)
        b.paint(curve([(0, -6), (0, -7.4)], 1), flat(GOLD, 4), .5)
    if t >= 5:          # sealed talismans and cash circle the blade
        for c_, a, ph in (((-9, 17), 18, 0), ((9.6, 17.4), -18, .5)):
            s = p.plate(at=(c_[0], c_[1], 0), rot=(0, 24, a), name="warding_slip", bob=(1.8, ph))
            s.paint(poly([(-1.6, 3.4), (1.6, 3.4), (1.6, -3.4), (-1.6, -3.4)]),
                    lambda f, X, Y, px: pick(PAPER, np.where(f.d < px, 3, 4)), .5)
            s.paint(curve([(0, 2.4), (0, -2.4)], 1.05), lambda f, X, Y, px: pick(REDCORD, 3), None)
        coin(p, (-17, 13.6), (1.8, .25), 20)
        coin(p, (14.6, 11.6), (1.8, .75), -20)
        coin(p, (-14.6, 2.6), (1.8, .6), 10)


def mountain_spirit(p, t):
    """A piece of the mountain itself: a ridge of chiselled peaks, moss, snow, and a spring that never dries."""
    sh = shaft(p, wood(OAK, seed=31, knots=.5), -15, 8)
    grip(sh, wrap(LEATHER), -13, -5)
    cap = IRON if t < 3 else BRONZE
    p.band(-4.5, cap, 5, 1)
    p.box((-2, -17, -2), (2, -14, 2), ROCK, name="pommel_stone")
    h = p.plate()
    r = 12 + t * .7
    beak = poly([(3, 6.4), (-5, 6.6), (-9, 4.4), (-r, 1.6), (-r + 1, 6), (-10, 9.6), (-7, 12), (-3, 12.4), (3, 13)],
                axis=((3, 9), (-r, 3)))
    h.paint(beak, stone(ROCK, 2.9, 3), (3.5, 1, .5))
    h.paint(poly([(0, 6.4), (6, 6), (9.4, 7.4), (9.8, 11), (7, 13), (0, 13)]), stone(ROCK, 2.8, 8), (3.5, 2, 1))
    # the ridge: peaks rise with every step, snow on the tallest
    peaks = [(-4.4, 5.4, 3.6), (4.6, 5, 3.4), (0, 8.4, 4.4), (-8.4, 4.4, 2.8), (8.4, 4, 2.2)]
    for i, (x, hgt, w) in enumerate(peaks[: (1, 2, 3, 4, 5)[t - 1]]):
        hg = hgt * (1 if t < 5 else 1.12)
        y0 = 11.6 if abs(x) < 6 else 10
        pk = poly([(x - w, y0), (x - w * .3, y0 + hg * .62), (x, y0 + hg), (x + w * .45, y0 + hg * .5), (x + w, y0)])
        h.paint(pk, stone(ROCK, 3.1, 12 + i, 3), (2.5, .5, 1))
        if t >= 3 and i in (0, 1, 2):
            h.paint(poly([(x - w * .32, y0 + hg * .66), (x, y0 + hg + .2), (x + w * .34, y0 + hg * .6),
                          (x + .4, y0 + hg * .74), (x - .4, y0 + hg * .56)]), flat(CLOUD, 4), None)
    if t >= 2:          # moss in the hollows
        for c_, rr in (((-6, 11.8), 2.2), ((3, 12.6), 2), ((7.6, 12.2), 1.8)):
            h.paint(ring(c_, rr, sy=.6), lambda f, X, Y, px: pick(MOSS, 3.4 + _edge_light(f, px)), None, z=.5)
    if t >= 4:          # the spring: falls from the summit and runs out along the beak
        h.energy(curve([(0, 16), (-1.4, 12), (-3, 9.4), (-8, 7), (-r + 1.4, 3)], 1.5), WATER, waves=2.2, lo=2, hi=5)
        h.energy(mirror(curve([(0, 15), (-1.4, 12), (-5, 9), (-8, 9)], 1.05)), WATER, waves=1.4, lo=2, hi=5)
    # roots and bands hold the stone
    k = p.plate(name="roots")
    for s_ in (1, -1):
        k.paint(curve([(0, 2), (s_ * 2.6, 5), (s_ * 4.6, 8.4)], [(0, 2.4), (1, 1)]), wood(OAK, 3, 5), 3.5)
    p.band(4.4, cap, 6, 2, d=8)
    if t >= 3:          # the mountain god's rune
        g = p.plate(at=(0, 9.6, 4), name="rune", twin=True)
        rows = ["..4..", ".4.4.", "4.4.4", "..4..", "44444"]
        if t >= 4:
            g.paint(ring((0, 0), 2.9), flat(ROCK, 1), .5)
            Sprite(rows, WATER).place(g, thick=.5)
        else:
            g.paint(ring((0, 0), 2.6), flat(ROCK, 1), .5)
            Sprite(rows, MOSS).place(g, thick=.5)
    if t >= 5:          # a pine on the cliff; loose crags drift, each with its own grass
        n = p.plate(at=(4.6, 16.4, 0), name="pine")
        n.paint(curve([(0, -1), (.6, 2), (0, 5)], 1), wood(OAK, 3), .5)
        for y, w in ((1.8, 5), (3.6, 3.8), (5, 2.2)):
            n.paint(ring((0, y), w / 2, sy=.45), lambda f, X, Y, px: pick(LEAF, 3 + _edge_light(f, px)), 1)
        for c_, s_, ph in (((-15, 12.6), 2.6, 0), ((14.4, 14), 2.4, .5), ((-12, 18), 2, .3), ((13.4, 4), 1.8, .75)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 18, 0), name="crag", bob=(2, ph))
            d.paint(poly([(-s_, .8), (s_, .8), (s_ * .6, -1.2), (0, -s_ * 1.1), (-s_ * .7, -1)]), stone(ROCK, 3, 2, 2.4), 1.5)
            d.paint(curve([(-s_, 1), (s_, 1)], 1.2), flat(MOSS, 4), 1.5)


def mistveil(p, t):
    """A blade half dissolved in morning mist: cut into slices that still remember being whole."""
    sh = shaft(p, bar(MIST if t >= 3 else BONE, 2.6, 1.1), -15, 9)
    grip(sh, wrap(WHITECORD if t < 4 else BLUECORD), -13, -5)
    cap = SILVER
    p.band(-4.5, cap, 5, 1)
    p.band(-15, cap, 4, 2)
    r = 14 + t * .6
    line = [(1, 9.4), (-6, 11.4), (-11, 8.6), (-r, 2)]
    wid = [(0, 4.4), (.35, 5.6), (.7, 4), (1, .7)]
    gaps = {1: (), 2: (.58,), 3: (.4, .66), 4: (.36, .56, .76), 5: (.3, .46, .62, .78)}[t]

    def cut(u, s):
        g = np.ones_like(u)
        for c in gaps:
            g = np.where(np.abs(u - c - s * .035) < .032, 0.0, g)
        return g
    h = p.plate(name="blade")
    if gaps:            # the light that holds the slices together
        h.light(curve(line, [(0, 1.1), (.94, 1.1), (1, .5)]), CYANSOUL if t >= 4 else MIST, .5, waves=2, lo=2, hi=5)
    h.paint(curve(line, wid, mod=cut), blade(MIST, 1, base=3.0, sheen=.9, edge_ramp=CLOUD), (2, .5))
    tail = [(0, 9.4), (5, 10.4), (9.6, 7)]
    h.paint(curve(tail, [(0, 4.4), (.5, 4), (1, .7)]), blade(MIST, -1, base=2.8, sheen=.8, edge_ramp=CLOUD), (2, .5))

    def veil(f, X, Y, px):
        return pick(CLOUD, 4.3 - f.t * 2.1 - np.abs(f.s) * .6)
    # veils of mist stream from the head
    if t >= 2:
        v = p.plate(at=(1, 11, 1.4), rot=(0, -12, 0), name="veil", twin=True)
        v.paint(curve([(0, 0), (4, 2.6), (7, .8), (12, 2.4)], [(0, 1), (.35, 2.6), (1, .9)]), veil, .5)
    if t >= 3:
        v = p.plate(at=(1, 6, 1.4), rot=(0, 14, 0), name="veil", twin=True)
        v.paint(curve([(0, 0), (3.4, -2.2), (7, -1), (10.4, -4)], [(0, 1), (.35, 2.2), (1, .9)]), veil, .5)
        h.paint(curve([(0, 12), (-3.6, 15.4), (-9, 15)], [(0, 2), (.5, 2.4), (1, .7)]), veil, .5)
    if t >= 4:          # a second, fainter blade, the one that is really there
        e = p.plate(name="echo")
        e.paint(curve([(0, 13), (-6, 16.4), (-12, 14.4), (-15.4, 9.6)], [(0, 1.4), (.4, 2.8), (1, .7)]),
                blade(MIST, 1, base=2.6, edge_ramp=CLOUD), (1, .5))
    p.band(5.8, cap, 5, 2)
    p.diamond((0, 9.6), 4.4, 6.4, cap, MIST if t < 3 else CYANSOUL, 2.6, glow=(2.4, 5) if t >= 3 else None)
    if t >= 4:
        tassel(p, (3, 5, 0), 8, WHITECORD, SILVER, 12)
        p.gem((0, -17.2, 0), 2, CYANSOUL, name="dew")
    if t >= 5:
        for c_, n, ph in (((-9, 19), 5, 0), ((11, 16), 5, .5), ((-17, 13), 4, .3), ((13, 3), 4, .7)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 20, 0), name="wisp", bob=(2, ph))
            d.paint(curve([(-n * .6, 0), (0, .8), (n * .6, -.4)], [(0, .9), (.5, 2.6), (1, .9)]), veil, .5)


def gale_sword(p, t):
    """Two flying swords locked through one guard: the long jian strikes, the short one balances."""
    sh = shaft(p, wood(EBONY, seed=17), -15, 9)
    grip(sh, wrap(BLUECORD), -13, -5)
    cap = DARKSTEEL if t == 1 else SILVER if t < 4 else GOLD
    p.band(-4.5, cap, 5, 1)
    spike_pommel(p, cap, -15)
    h = p.plate(name="swords")
    r = 15 + t * .5

    def jian(pl, a, b, w, r_=STEEL, edge=SKY if t >= 2 else None, th=1.5):
        sh_ = curve([a, b], [(0, w), (.74, w * .9), (1, .7)])
        pl.paint(sh_, blade(r_, 0, base=2.8, grad=.8, groove=(0, .22), edge_ramp=edge), (th, .5, .5))
        return sh_
    jian(h, (-1, 10), (-r, 5.4), 4.2)
    jian(h, (1, 10), (9.6 + t * .4, 7.4), 3.4)
    if t >= 4:
        h.energy(curve([(-3, 9.4), (-r + 2, 6)], 1.05), CYANSOUL, waves=1.6, lo=2.2, hi=5)
    # the winged guard
    g = p.plate(name="guard")
    for s_ in (1, -1):
        for i in range(1 + (t >= 2) + (t >= 3)):
            L = 7.4 - i * 1.5 + (t >= 3) * .8
            g.paint(curve([(0, 10.6 + i * .9), (s_ * L * .55, 12.2 + i * 1.9), (s_ * L, 15 + i * 1.7)],
                          [(0, 2.6), (.5, 2.4), (1, .8)]),
                    feather(cap, 3.2 - i * .3), 2.5 - i * .5)
    p.band(6, cap, 5, 2)
    p.box((-2.2, 7.4, -3), (2.2, 12.4, 3), cap, name="housing")
    if t >= 2:
        p.diamond((0, 9.9), 2.6, 6.6, cap, SKY if t < 4 else CYANSOUL, 1.8, glow=(2.6, 5) if t >= 3 else None)
    if t >= 3:          # sword tassels and a wind streamer
        tassel(p, (3, 5.4, 0), 8, BLUECORD, SILVER if t < 4 else GOLD, 12)
        w = p.plate(at=(0, 4, 1), rot=(0, 16, 0), name="streamer", twin=True)
        w.paint(curve([(0, 0), (-4, -1.6), (-7.4, 1), (-10.6, -.6)], [(0, 1.4), (.4, 1.9), (1, .8)]),
                lambda f, X, Y, px: pick(CYANSOUL if t >= 4 else SKY, 4.4 - f.t * 1.8), .5)
    if t >= 4:          # more swords answer the call
        b = p.plate(name="sword_array")
        jian(b, (0, 12), (0, 22), 3.0, SILVER, SKY, 1)
    if t >= 5:
        for c_, a, ph in (((-8.4, 17), 28, 0), ((8.4, 17), -28, .5), ((-15.4, 13.4), 62, .25), ((15, 13), -62, .75)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 0, a), name="flying_sword", bob=(1.8, ph))
            jian(d, (0, -2.4), (0, 4.6), 2.9, SILVER, CYANSOUL, .5)
            d.paint(curve([(-1.8, -2.4), (1.8, -2.4)], 1.05), flat(GOLD, 4), .5)
            d.paint(curve([(0, -3), (0, -4.6)], 1.05), flat(BLUECORD, 3), .5)
        p.gem((0, -18.2, 0), 2, CYANSOUL, name="pommel_gem")
