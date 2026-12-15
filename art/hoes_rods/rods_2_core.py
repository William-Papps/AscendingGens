"""Core formation and nascent soul rods: serpent, bronze talisman, mountain spirit, mistveil, gale sword, silver moon,
meteor iron, azure sky, eclipse, qilin horn."""
from kit import *
from hoes_2_core import _patina, jian


def emerald_serpent(p, t):
    """The viper has climbed the pole to see what is on the line. It is holding the line."""
    pts = [(0, -21), (0, -4), (0, 10)]
    pl, cap = rod(p, "emerald_serpent", t, pts, tip=(12.4, 13), w=((0, 3), (1, 2.2)))
    skin = scales(EMERALD, 2, 3.0, 2.0, belly=PALEGOLD)
    coil(p, 0, -1 if t < 3 else -5, 10, (2, 2, 3, 3, 4)[t - 1], 2.6, skin, reach=2.4)
    s = p.plate(name="serpent")
    s.paint(curve([(0, 8.4), (-2.8, 11.6), (-1, 15.4), (3.6, 15.6)], [(0, 2.6), (.5, 3.4), (1, 3.8)]), skin, 1.5)
    serpent_head(p, (3.4, 15.2), -8, t, flip=-1)
    tl = p.plate(name="tail")
    tl.paint(curve([(0, -6.4), (-3.6, -6.6), (-5.6, -4), (-4.6, -1)], [(0, 2.8), (.5, 2.2), (1, .8)]), skin, 1.5)
    c = (6, -3)
    reel(p, c, 3.4 + t * .22, cap, scales(EMERALD, 2, 3, 2) if t >= 2 else solid(EBONY, 3), hub=EMERALD if t < 4 else SPIRIT,
         glow=(2.6, 5) if t >= 4 else None)
    for y in (3.6, 9):
        guide(p, (2, y), cap)
    if t >= 4:
        pl.energy(curve([(0, -6), (0, 9)], 1.0), SPIRIT, waves=1.4, lo=1.6, hi=5)
    if t >= 5:
        w = p.plate(name="crest_fins")
        for x, y, dx, dy in ((-2.6, 12, -4, 2), (-2.6, 15, -3.6, 4), (0, 17.6, -1.4, 4.4)):
            w.paint(curve([(x + .6, y - .6), (x + dx * .4, y + dy * .6), (x + dx, y + dy)], [(0, 2.6), (1, .9)]), blade(SPIRIT, None, 2.6), (1, .5))
        for c_, a, ph in (((-9, 8), 100, .5), ((13.6, -8), 70, .3), ((-8, -3), 30, .7)):
            shard(p, c_, 6, 3.1, a, SPIRIT, bob=(1.8, ph))
    q = hang(p, 11.4, PALEGOLD if t >= 3 else TWINE)
    if t >= 3:          # the pearl it would rather have
        q.paint(ring((0, -7), 2), lambda f, X, Y, px: pick(SPIRIT, 3.4 + _edge_light(f, px) * 1.4), 1.5)
    else:
        q.paint(curve([(0, -5), (0, -9)], [(0, 1.6), (.5, 2.4), (1, .8)]), solid(IVORY, 3.6), 1)
    hook(q, -9.4, cap)


def bronze_talisman(p, t):
    """A ritual pole from an ancestral tomb: a bronze yoke with its bells, seals on the shaft, and a cash coin for a reel."""
    pts = [(0, -21), (0, -4), (0, 8), (.6, 16)]
    pl, cap = rod(p, "bronze_talisman", t, pts, tip=(7.4, 16.2), w=((0, 3), (.6, 2.6), (1, 2.2)))
    h = p.plate(name="yoke")
    pat = _patina(t, None)
    h.paint(curve([(-4.6, 18.4), (-1, 17), (3, 17.4), (7.6, 18)], [(0, 1.2), (.4, 3), (.8, 2.4), (1, 1.4)]), pat, 1.5)       # the crossbar, beaked
    h.paint(curve([(6, 18), (9, 18.4), (9.6, 21)], [(0, 2.2), (.5, 2), (1, .8)]), pat, 1)
    h.paint(curve([(-3.4, 18), (-6, 19), (-5.8, 21)], [(0, 1.8), (1, .8)]), pat, 1)
    if t >= 2:
        h.paint(curve([(.6, 16), (.8, 19), (1, 22.4)], [(0, 2.6), (.4, 3), (1, .7)]), pat, (1.5, .5))
    for i, x in enumerate((-4, 4.4)[: 1 + (t >= 3)]):          # bells
        b = p.plate(at=(x, 17, 0), rot=(0, 0, -6 + 12 * i), name="bell")
        b.paint(curve([(0, .4), (0, -2)], 1), flat(REDCORD, 3), .5)
        b.paint(poly([(-1, -2), (1, -2), (2, -5.4), (-2, -5.4)]), solid(BRONZE, 3.2, 1.3), 1.5)
        b.paint(curve([(0, -5.4), (0, -6.8)], 1), flat(GOLD, 4), .5)
    c, R_ = (6, -3), 3.8 + t * .22
    p.box((0, -4, -1), (c[0] - 1.4, -2, 1), BRONZE, name="reel_foot")
    d = p.plate(at=(*c, 0), name="cash_reel")
    hole = poly([(-1.1, -1.1), (1.1, -1.1), (1.1, 1.1), (-1.1, 1.1)])
    d.paint(minus(ring((0, 0), R_), hole), solid(BRONZE if t < 3 else GOLD, 2.9, 1.5), 2)
    d.paint(minus(ring((0, 0), R_ - 1), poly([(-1.9, -1.9), (1.9, -1.9), (1.9, 1.9), (-1.9, 1.9)])),
            lambda f, X, Y, px: pick(VERDIGRIS if t < 3 else BRONZE, 3 + _edge_light(f, px)), 1.5)
    for a in range(0, 360, 90):          # the four characters on its face
        ux, uy = towards(a)
        o = (ux * (R_ - 1.7), uy * (R_ - 1.7))
        if t >= 4:
            d.energy(ring(o, .7), SPIRIT, waves=0, lo=2.4, hi=5)
        else:
            d.paint(ring(o, .7), flat(BRONZE, 5), None)
    p.box((c[0] + 2.2, c[1] - .6, 2), (c[0] + 3.4, c[1] + .6, 4), BRONZE, name="reel_crank")
    for y in (4, 11):
        guide(p, (p.x_at(y) + .9, y), BRONZE)
    p.band(1.4, VERDIGRIS if t < 3 else BRONZE, 4, 1.4)
    if t >= 2:
        talisman(p, (-1.8, 12, 0), 8, -8, REDCORD, glow=SPIRIT if t >= 5 else None)
    if t >= 3:
        Sprite(MASK, BRONZE, {"c": (SPIRIT if t >= 4 else CINNABAR, 4)}).place(p.plate(at=(.4, 17.4, 2.2), name="taotie", twin=True), thick=.5)
    if t >= 4:
        talisman(p, (-1.8, 3, 0), 7, -8, REDCORD)
        pl.energy(curve([(0, 2), (0, 8), (.5, 14)], 1.0), SPIRIT, waves=1.4, lo=2, hi=5)
    if t >= 5:
        for c_, a_, ph in (((-10, 12), 18, 0), ((13.4, -9), -18, .5)):
            s = p.plate(at=(c_[0], c_[1], 0), rot=(0, 24, a_), name="warding_slip", bob=(1.8, ph))
            s.paint(poly([(-1.6, 3.4), (1.6, 3.4), (1.6, -3.4), (-1.6, -3.4)]), lambda f, X, Y, px: pick(PAPER, np.where(f.d < px, 3, 4)), .5)
            s.paint(curve([(0, 2.4), (0, -2.4)], 1.05), flat(REDCORD, 3), None)
        coin(p, (-9, 2), (1.8, .25), 20)
        coin(p, (-9, -10), (1.8, .75), -20)
    q = hang(p, 11, REDCORD)
    q.paint(minus(ring((0, -7), 2.3), poly([(-.6, -7.6), (.6, -7.6), (.6, -6.4), (-.6, -6.4)])), lambda f, X, Y, px: pick(GOLD, 3 + _edge_light(f, px) * 1.3), 1)
    hook(q, -9.2, BRONZE)


def mountain_spirit(p, t):
    """A root that grew through a boulder: the boulder is the grip stone, the spring in it feeds the line."""
    pts = [(.4, -21), (-.6, -12), (.4, -4), (-.8, 5), (.8, 13), (4.4, 19)]
    pl, cap = rod(p, "mountain_spirit", t, pts, w=((0, 3.2), (.5, 3), (.8, 2.2), (1, 1.2)))
    pl.paint(curve([(-.8, 5), (-3, 7), (-3.4, 9.6)], [(0, 2), (1, .9)]), wood(OAK, seed=4), 1)
    pl.paint(curve([(.4, 12), (-1.4, 15), (-1, 17.6)], [(0, 1.8), (1, .8)]), wood(OAK, seed=6), 1)
    c, R_ = (5.8, -3.2), 3.8 + t * .22
    reel(p, c, R_, ROCK, stone(ROCK, 3, 4, 2.6), foot=cap)
    s = p.plate(at=(*c, 2), name="millstone_grooves", twin=True)
    for k in range(3):
        ux, uy = towards(60 * k + 12)
        g = curve([(-ux * (R_ - 1), -uy * (R_ - 1)), (ux * (R_ - 1), uy * (R_ - 1))], 1.0)
        if t >= 4:
            s.light(g, WATER, .25, waves=1.4, lo=1.8, hi=5)
        else:
            s.paint(g, flat(ROCK, 1), .25)
    p.box((c[0] - 1, c[1] - 1, -2.8), (c[0] + 1, c[1] + 1, 2.8), cap, name="axle")
    b = p.plate(name="boulder")          # the rock the root grew through
    b.paint(poly([(-4.6, 1.4), (-5.2, 4), (-2.6, 7.2), (1, 7.6), (2.6, 4.6), (2, 1.2), (-1.4, 0)]), stone(ROCK, 3, 7), lambda f, px: np.minimum(3.5, 1.5 + np.floor(f.d)))
    if t >= 2:
        for c_, rr in (((-2.6, 6.6), 2), ((-4.4, 3.4), 1.4)):
            b.paint(ring(c_, rr, sy=.6), lambda f, X, Y, px: pick(MOSS, 3.4 + _edge_light(f, px)), None, z=.5)
    for y in (9.4, 15)[: 1 + (t >= 2)]:
        guide(p, (p.x_at(y) + .9, y), cap)
    if t >= 2:          # crags ride the tip
        h = p.plate(name="tip_crag")
        for x, y, hg, w in ((3, 17.4, 4.6, 2.2), (.8, 16, 3.4, 1.8), (5, 17.6, 3, 1.6))[: t - 1]:
            h.paint(poly([(x - w, y), (x - w * .3, y + hg * .62), (x, y + hg), (x + w * .45, y + hg * .5), (x + w, y)]), stone(ROCK, 3.1, int(y), 2.6), (1.5, .5, 1))
            if t >= 3:
                h.paint(ring((x, y + hg), 1.2), flat(CLOUD, 4), None)
    if t >= 3:
        r_ = p.plate(at=(-1.2, 3.8, 3.5), name="rune", twin=True)
        Sprite(["..4..", ".4.4.", "4.4.4", "..4..", "44444"], WATER if t >= 4 else MOSS).place(r_, thick=.5)
    if t >= 4:
        pl.energy(curve([(p.x_at(y), y) for y in (8, 12, 16, 18.6)], 1.0), WATER, waves=1.6, lo=1.8, hi=5)
        b.energy(curve([(-3.6, 6), (-4.4, 3.4), (-3.4, .6)], 1.2), WATER, waves=1.2, lo=1.8, hi=5)
        n = p.plate(at=(-4, 9.4, 0), name="pine")
        n.paint(curve([(0, -1), (-.4, 2), (0, 5)], 1), wood(OAK, 3), .5)
        for y, w in ((1.8, 5), (3.6, 3.8), (5, 2.2)):
            n.paint(ring((0, y), w / 2, sy=.45), lambda f, X, Y, px: pick(LEAF, 3 + _edge_light(f, px)), 1)
    if t >= 5:
        for c_, s_, ph in (((-9, 18), 2.4, 0), ((13.4, -9), 2.2, .5), ((-9.6, -2), 2, .3)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 18, 0), name="crag", bob=(2, ph))
            d.paint(poly([(-s_, .8), (s_, .8), (s_ * .6, -1.2), (0, -s_ * 1.1), (-s_ * .7, -1)]), stone(ROCK, 3, 2, 2.4), 1.5)
            d.paint(curve([(-s_, 1), (s_, 1)], 1.2), flat(MOSS, 4), 1.5)
    q = hang(p, 11.4, TWINE if t < 3 else WHITECORD)
    q.paint(ring((0, -6.8), 2), stone(ROCK, 3.2, 5, 2), 1.5)          # a pebble sinker
    q.paint(curve([(-1.4, -5.6), (1.4, -5.6)], 1.4), flat(MOSS, 4), None)
    hook(q, -9, cap)


def mistveil(p, t):
    """A pole that is only there where the mist is thin; a paper lantern shows where it ends."""
    pts = [(0, -21), (0, -4), (.4, 8), (4, 19)]
    gaps = {1: (), 2: (.74,), 3: (.66, .82), 4: (.58, .72, .86), 5: (.52, .64, .76, .88)}[t]
    pl, cap = rod(p, "mistveil", t, pts, w=((0, 3), (.5, 2.8), (1, 1.4)))
    if gaps:          # cut the pole: a thin light shows through where it is missing
        line = [(p.x_at(y), y) for y in (-4, 2, 8, 14, 19)]
        for c_ in gaps:
            a, b = (curve_point(pts, c_ + d) for d in (-.026, .026))
            pl.light(curve([a, b], 3.2), CYANSOUL, .5, waves=0, lo=1.6 if t < 4 else 2.4, hi=4 if t < 4 else 5)
        if t >= 4:
            pl.energy(curve(line, 1.0), CYANSOUL, waves=2, lo=1.6, hi=5)

    def veil(f, X, Y, px):
        return pick(CLOUD, 4.3 - f.t * 2.1 - np.abs(f.s) * .6)
    c, R_ = (6, -3), 4 + t * .2
    p.box((0, -3.6, -.8), (c[0] - R_ + 1, -2.4, .8), cap, name="reel_foot")
    d = p.plate(at=(*c, 0), name="reel_ring")          # a hoop with nothing but light in it
    d.paint(ring((0, 0), R_, R_ - 1.3), solid(cap, 3.2, 1.4), 2)
    if t >= 2:
        d.light(curl((0, 0), R_ - 1.6, 90, 1.4, 1.2, 1, -1), MIST if t < 4 else CYANSOUL, .5, waves=2, lo=2, hi=5)
    else:
        d.paint(curl((0, 0), R_ - 1.6, 90, 1.4, 1.2, 1, -1), flat(MIST, 3), .5)
    p.gem((*c, 0), 1.8, MIST if t < 3 else CYANSOUL, name="reel_heart", glow=(2.4, 5) if t >= 3 else None)
    for y in (3.6, 11):
        guide(p, (p.x_at(y) + .9, y), cap)
    for i, (x, y, pts_, yaw) in enumerate(((-.8, 3, [(0, 0), (-3.6, 2.4), (-6.4, .8), (-10, 2.6)], 12), (-.4, 10, [(0, 0), (-3.4, 2.6), (-6.4, 1.4), (-9.4, 3.4)], -14),
                                           (-.8, -5, [(0, 0), (-3, 1.6), (-6, 0), (-8.6, 1)], 10))[: max(0, t - 1)]):
        v = p.plate(at=(x, y, 1), rot=(0, yaw, 0), name="veil", twin=True)
        v.paint(curve(pts_, [(0, 1), (.35, 2.6), (1, .9)]), veil, .5)
    if t >= 4:
        tassel(p, (-1.8, -7, 0), 8, WHITECORD, SILVER, -12)
    if t >= 5:
        for c_, n, ph in (((-8, 18), 5, 0), ((13, -9), 5, .5), ((-10, -3), 4, .3)):
            e = p.plate(at=(c_[0], c_[1], 0), rot=(0, 20, 0), name="wisp", bob=(2, ph))
            e.paint(curve([(-n * .6, 0), (0, .8), (n * .6, -.4)], [(0, .9), (.5, 2.6), (1, .9)]), veil, .5)
    q = hang(p, 11, WHITECORD)          # a little paper lantern
    q.paint(curve([(0, -4), (0, -9)], [(0, 2), (.5, 4), (1, 2)]), lambda f, X, Y, px: pick(MIST if t < 3 else CYANSOUL, 3.8 - np.abs(f.s) - (np.round(f.t * f.L) % 2) * .8), 1.5)
    q.paint(curve([(-1, -4), (1, -4)], 1), flat(cap, 4), 2)
    q.paint(curve([(-1, -9), (1, -9)], 1), flat(cap, 3), 2)
    q.paint(curve([(0, -10), (0, -12)], 1.4), flat(WHITECORD, 2), .5)


def gale_sword(p, t):
    """A long sword that was taught patience: the line runs off its point."""
    pts = [(0, -21), (0, -5)]
    pl, cap = rod(p, "gale_sword", t, pts, tip=(2.6, 21.4), grip_y=(-19, -8))
    edge = SKY if t >= 2 else STEEL
    h = p.plate(name="blade")
    line = [(0, -5), (.2, 6), (1, 14), (2.8, 22.4)]
    h.paint(curve(line, [(0, 4 + t * .12), (.75, 3.2 + t * .1), (1, .7)]), blade(STEEL, 0, base=2.8, grad=.8, groove=(0, .22), edge_ramp=edge), (1.5, .5, .5))
    if t >= 4:
        h.energy(curve([curve_point(line, v) for v in (.08, .4, .7, .94)], 1.05), CYANSOUL, waves=1.8, lo=2.2, hi=5)
    for y, x in ((4, .2), (10, .6), (16, 1.5))[: 1 + (t >= 2) + (t >= 3)]:          # rings through the blade, like a nine-ring sword
        guide(p, (x + 1.6, y), cap, size=1.5)
    g = p.plate(name="guard")
    for s_ in (1, -1):
        for i in range(1 + (t >= 2) + (t >= 3)):
            L = 6.4 - i * 1.2 + (t >= 3) * .6
            if s_ > 0 and i:
                continue
            g.paint(curve([(0, -5.6 + i * .7), (s_ * L * .55, -4.6 + i * 1.6), (s_ * L, -2.4 + i * 1.8)], [(0, 2.4), (.5, 2.3), (1, .8)]), feather(cap, 3.2 - i * .3), 2 - i * .5)
    c = (6.4, -4)
    reel(p, c, 3.2 + t * .2, cap, solid(BLUECORD, 3, 1), hub=SKY if t < 4 else CYANSOUL, glow=(2.6, 5) if t >= 4 else None)
    s = p.plate(at=(*c, 2), name="reel_blades", twin=True)          # four small blades turn with the wind
    for a in (45, 135, 225, 315):
        ux, uy = towards(a)
        s.paint(curve([(ux * .8, uy * .8), (ux * (2.4 + t * .2), uy * (2.4 + t * .2))], [(0, 1.6), (1, .8)]), flat(STEEL, 5), .5)
    if t >= 3:
        tassel(p, (-1.8, -8, 0), 8, BLUECORD, SILVER if t < 4 else GOLD, -10)
        w = p.plate(at=(-1, -1, 1), rot=(0, 16, 0), name="streamer", twin=True)
        w.paint(curve([(0, 0), (-4, -1.6), (-7, 1), (-10, -.6)], [(0, 1.4), (.4, 1.9), (1, .8)]), lambda f, X, Y, px: pick(CYANSOUL if t >= 4 else SKY, 4.4 - f.t * 1.8), .5)
    if t >= 4:          # two more swords fly in formation
        b = p.plate(name="escort")
        for x0, y0, x1, y1 in ((-4, 2, -3.4, 14), (-6.6, -1, -6.4, 8))[: t - 3]:
            jian(b, (x0, y0), (x1, y1), 2.8, SILVER, CYANSOUL, .5)
            b.paint(curve([(x0 - 1.6, y0), (x0 + 1.6, y0)], 1.05), flat(GOLD, 4), 1)
    if t >= 5:
        for c_, a, ph in (((-9, 17), 10, 0), ((13, -8), -14, .5), ((-11, 4), 6, .25)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 0, a), name="flying_sword", bob=(1.8, ph))
            jian(d, (0, -2.4), (0, 4.6), 2.9, SILVER, CYANSOUL, .5)
            d.paint(curve([(-1.8, -2.4), (1.8, -2.4)], 1.05), flat(GOLD, 4), .5)
            d.paint(curve([(0, -3), (0, -4.6)], 1.05), flat(BLUECORD, 3), .5)
    q = hang(p, 12, BLUECORD)          # a dagger for a lure, point down
    q.paint(curve([(0, -5.6), (0, -11.6)], [(0, 2.6), (.7, 2.4), (1, .7)]), blade(SILVER, 0, 2.8, edge_ramp=edge), (1, .5))
    q.paint(curve([(-1.6, -5.4), (1.6, -5.4)], 1.1), flat(cap, 4), 1)


def silver_moon(p, t):
    """The new moon hooks the line, the full moon winds it in."""
    pts = [(0, -21), (0, -4), (0, 7), (1, 13)]
    R_, c = 6 + t * .2, (4.6, 15.2)
    r_in = R_ - 1                        # the horns lie where the two circles meet
    along = (R_ ** 2 - r_in ** 2 + 9.68) / 6.22
    out = math.sqrt(R_ ** 2 - along ** 2)
    horn = (c[0] + (along + out) * .707, c[1] + (out - along) * .707)
    pl, cap = rod(p, "silver_moon", t, pts, tip=(horn[0] - .4, horn[1] - .8), w=((0, 3), (.6, 2.6), (1, 2)))
    h = p.plate(name="crescent")

    def silver(f, X, Y, px):
        return pick(SILVER, 3.1 + _edge_light(f, px) * 1.1 + ((X * .9 - Y) % 11 < 2) * .7)
    cut = ring((c[0] + 2.2, c[1] - 2.2), r_in)
    h.paint(minus(ring(c, R_), cut), silver, (1.5, 1.5))
    if t >= 2:
        h.paint(minus(ring(c, R_ - 1.1), ring((c[0] + 1.8, c[1] - 1.8), R_ - .7)), lambda f, X, Y, px: pick(BLUECORD, 2.6 + _edge_light(f, px) * .8), None)
    h.paint(ring(horn, 1.1), flat(cap, 5), 1.5)          # a bead on the upper horn holds the line
    if t >= 4:
        h.energy(ring(c, R_ - .4, R_ - 1.5, 60, 240), ICE, waves=1.6, lo=1.8, hi=5)
    if t >= 3:          # a star inside the crescent
        s = p.plate(at=(6.2, 13.4, 0), name="evening_star")
        star4(s, 2.6, CLOUD if t < 4 else ICE, th=1, idx=5)
    o, q_ = (6, -3), 3.8 + t * .22
    p.box((0, -4, -1), (o[0], -2, 1), cap, name="reel_foot")
    m = p.plate(at=(*o, 0), name="full_moon")
    m.paint(ring((0, 0), q_), moonface(SILVER if t < 4 else ICE), lambda f, px: np.where(f.s < .6, 2.5, np.where(f.s < .86, 2, 1)))
    for dx, dy, r_ in ((-1, 1.2, 1.1), (1.6, -1, .6), (-1.2, -1.8, .6), (1.4, 1.8, .6)):
        m.paint(ring((dx, dy), r_), flat(SILVER if t < 4 else ICE, 3), None, z=-.5)
    p.box((o[0] + 2, o[1] - .6, 2), (o[0] + 3.2, o[1] + .6, 4), cap, name="reel_crank")
    for y in (3.6, 9):
        guide(p, (p.x_at(y) + .9, y), cap)
    k = p.plate(name="moon_guard")
    k.paint(minus(ring((0, -3.4), 4.6), ring((0, -1), 4.8)), solid(cap, 3.1), 2)
    if t >= 2:
        for x, y in ((-1, 1), (0, 5), (1, 8), (0, -2), (0, 11))[: t]:
            pl.paint(ring((x * .6, y), .6), flat(CLOUD, 5), None)
    if t >= 3:
        tassel(p, (-1.8, -7.4, 0), 8, BLUECORD, SILVER, -12)
    if t >= 4:
        pl.energy(curve([(0, -1), (0, 5), (.8, 12)], 1.0), ICE, waves=1.4, lo=1.6, hi=5)
        a = p.plate(name="halo")
        a.paint(ring(c, R_ + 2.4, R_ + 1.5, 70, 200), flat(ICE, 4), .5)
    if t >= 5:
        for (x, y), off, ph in (((-8, 16), 1.5, 0), ((-9, 7), .8, .25), ((-8.6, -2), -.8, .5), ((14, -8), -1.5, .75)):
            d = p.plate(at=(x, y, 0), rot=(0, 16, 0), name="phase", bob=(1.6, ph))
            d.paint(minus(ring((0, 0), 2.5), ring((off * 1.4, .2), 2.1)), moonface(ICE), 1)
    q = hang(p, 11, WHITECORD)
    q.paint(minus(ring((0, -6.6), 2.4), ring((1.3, -6), 1.9)), silver, 1)
    hook(q, -9, cap)


def meteor_iron(p, t):
    """Drawn from a fallen star while it was still falling; nobody could straighten it."""
    pts = [(0, -21), (0, -4), (-1, 3), (1, 8), (.4, 13), (4.6, 19.6)]
    p.icon_min, p.cast, p.tip = 1.12, "line", pts[-1]
    own, cord, cap, gem = HAFT["meteor_iron"](t)
    pl = p.plate(name="pole")
    pl.paint(curve([(0, -21), (0, -4)], 3), own, round_(1.5))
    pl.paint(curve(pts[1:], [(0, 3.8), (.4, 3.2), (.75, 2.6), (1, 1.1)], smooth=False), stone(DARKSTEEL, 2.8, 5, 2.6), lambda f, px: np.where(f.t < .7, 1.5, np.where(f.t < .9, 1, .5)))
    pl.paint(curve([(0, -19), (0, -8)], 4), wrap(cord), round_(2))
    p.x_at = lambda y: float(np.interp(y, [a[1] for a in pts], [a[0] for a in pts]))
    p.band(-7.4, cap, 5, 1)
    p.band(-20, cap, 4, 2)
    p.box((-1.6, -22.4, -1.6), (1.6, -20.4, 1.6), DARKSTEEL, name="butt")
    if t >= 4:
        p.gem((0, -22.3, 0), 2, gem, name="butt_gem")
    for x, y, dx, dy in ((-1, 3, -3.6, 2.6), (1, 8, 3, 2.2), (.4, 13, -3, 3.4), (3, 17, -1.4, 4.4))[: t]:          # splinters at the bends
        pl.paint(curve([(x, y - 1), (x + dx, y + dy)], [(0, 2.8), (1, .8)]), stone(OBSIDIAN if t >= 4 else DARKSTEEL, 3, 4, 2), (1, .5))
    if t >= 2:
        crack = curve([(0, -5), (-1, 3), (1, 8), (.4, 13), (3.6, 18)], 1.05, smooth=False)
        if t == 2:
            pl.paint(crack, flat(EMBER, 2), None)
        else:
            pl.energy(crack, FIRE, waves=1.6, lo=1 if t < 5 else 2, hi=4.8)
    c, R_ = (6.2, -3.4), 4 + t * .2
    p.box((0, -4.4, -1.2), (c[0], -2.4, 1.2), cap, name="reel_foot")
    d = p.plate(at=(*c, 0), name="meteor_reel")          # the reel is the rest of the meteorite
    lump = [(R_ * k * math.cos(math.radians(a)), R_ * k * math.sin(math.radians(a))) for a, k in zip(range(0, 360, 45), (1, .9, 1.06, .92, 1.04, .9, 1.02, .94))]
    d.paint(poly(lump), stone(DARKSTEEL if t < 4 else OBSIDIAN, 2.8, 9, 2.6), lambda f, px: np.minimum(3, 1 + np.floor(f.d)))
    for x, y, q_ in ((-1.4, 1.2, 1.2), (1.6, -1, 1), (.6, 2.2, .6)):
        d.paint(ring((x, y), q_), flat(DARKSTEEL, 1), None, z=-.5)
        if t >= 3:
            d.energy(ring((x, y), q_ - .4), FIRE, waves=0, lo=1.6, hi=5)
    p.box((c[0] - .8, c[1] - .8, -3.6), (c[0] + .8, c[1] + .8, 3.6), STEEL if t >= 2 else cap, name="axle", base=3.6)
    for y in (5.4, 14.6)[: 1 + (t >= 2)]:
        guide(p, (p.x_at(y) + 1.4, y), cap)
    if t >= 4:          # the fall, still happening
        f = p.plate(name="comet_tail")
        for (x, y), n, b in (((-1, -3), 8, -2), ((-1.6, 0), 9, 0), ((-1.4, 6), 7, 2)):
            f.light(curve([(x, y), (x - n * .5, y + b * .5 + 1), (x - n, y + b + 2)], [(0, 2.6), (.4, 2.6), (1, .8)]), FIRE, (1, .5), waves=1.2, lo=1, hi=5)
    if t >= 5:
        for (x, y), s_, ph in (((-9, 15), 2, 0), ((13.4, -9), 1.7, .4), ((-7.4, 20), 1.5, .7)):
            e = p.plate(at=(x, y, 0), rot=(0, 20, 18), name="fragment", bob=(2, ph))
            e.paint(poly([(-s_, -s_ * .6), (s_ * .2, -s_), (s_, 0), (s_ * .3, s_), (-s_ * .8, s_ * .7)]), stone(DARKSTEEL, 2, 4, 2), 1.5)
            e.paint(ring((0, 0), .8), flat(FIRE, 4), None)
    q = hang(p, 11, DARKSTEEL if t < 3 else REDCORD, idx=4 if t < 3 else 3)
    q.paint(poly([(-2, -6), (0, -4.6), (2, -6.2), (1.6, -8.4), (-1, -9)]), stone(DARKSTEEL, 3, 4, 2), 1.5)
    if t >= 3:
        q.energy(ring((0, -6.8), .9), FIRE, waves=0, lo=2, hi=5)
    hook(q, -8.8, STEEL)


def azure_sky(p, t):
    """The leading bone of the roc's wing, feathers and all. Cast it and it still catches the wind."""
    pts = [(0, -21), (0, -4), (-.6, 6), (1, 14), (5.4, 20)]
    gold = BRONZE if t == 1 else GOLD
    pl, cap = rod(p, "azure_sky", t, pts, w=((0, 3), (.45, 2.8), (.8, 2.2), (1, 1.1)))
    bone = [(0, -3), (-.6, 6), (1, 14), (5.4, 20)]
    w = p.plate(name="wing")
    n = 3 + t
    for i in range(n):
        u = .1 + .84 * i / (n - 1)
        x, y = curve_point(bone, u)
        a = 206 - u * 34
        L = 5 + 3.4 * math.sin(math.pi * min(1, u + .15)) + t * .25
        ux, uy = towards(a)
        w.paint(curve([(x, y), (x + ux * L * .5, y + uy * L * .5 + .7), (x + ux * L, y + uy * L)], [(0, 2.4), (.5, 3.1), (1, 1)]),
                feather(AZURE if i % 2 else SKY, 3.1, tip=ICE if t >= 3 else None, tip_at=.76), 1.0 if i % 2 else .5)
    g = p.plate(name="bone")
    g.paint(curve(bone, [(0, 3), (.6, 2.2), (1, 1.1)]), blade(gold, -1, 3, sheen=.8), lambda f, px: np.where(f.t < .6, 1.5, np.where(f.t < .85, 1, .5)))
    if t >= 4:
        g.energy(curve(bone, 1.0), WATER, waves=1.8, lo=2, hi=5)
    c = (6, -3)
    reel(p, c, 3.6 + t * .22, cap, lambda f, X, Y, px: pick(AZURE, 2.8 + _edge_light(f, px) + (np.abs(np.hypot(X, Y) - 1.8) < .5) * 1.6), hub=AZURE if t < 3 else WATER, glow=(2.4, 5) if t >= 3 else None)
    for y in (3.6, 11):
        guide(p, (p.x_at(y) + 1, y), cap)
    if t >= 2:          # a pair of half-folded pinions guards the hand
        k = p.plate(name="pinions")
        for a, L in ((164, 7), (142, 6))[: 1 + (t >= 3)]:
            ux, uy = towards(a)
            k.paint(curve([(0, -6), (ux * L * .5, -6 + uy * L * .5 - .6), (ux * L, -6 + uy * L)], [(0, 2.2), (.5, 2.8), (1, 1)]), feather(GOLD, 3.1), 1.5)
    if t >= 5:
        for (x, y), a, ph in (((-11, 17), 235, 0), ((13.6, -9.4), 290, .5), ((-11, 0), 250, .3)):
            d = p.plate(at=(x, y, 0), rot=(0, 24, 0), name="feather", bob=(2, ph))
            ux, uy = towards(a)
            d.paint(curve([(-ux * 3, -uy * 3), (ux * 3, uy * 3)], [(0, .9), (.5, 2.8), (1, .9)]), feather(SKY, 3.2, tip=ICE), .5)
    q = hang(p, 12, BLUECORD if t < 3 else WHITECORD)          # a feather fly
    q.paint(curve([(0, -4.4), (-.4, -7), (.6, -10.4)], [(0, 1.2), (.5, 3), (1, .8)]), feather(SKY, 3.2, tip=ICE if t >= 2 else None), 1)
    hook(q, -9.4, cap)


def eclipse(p, t):
    """Totality on a string: the black sun turns at the hand, and a ring of its fire holds the line."""
    pts = [(0, -21), (0, -4), (0, 7), (1, 13)]
    pl, cap = rod(p, "eclipse", t, pts, tip=(8, 12), w=((0, 3), (.6, 2.6), (1, 2)))
    rim = AMETHYST if t == 1 else CORONA
    o, R_ = (4.4, 16), 4.2 + t * .15
    h = p.plate(at=(*o, 0), name="tip_ring")          # a ring of fire round nothing
    if t >= 3:
        for k in range(6 if t < 5 else 9):
            a = math.radians(360 * k / (6 if t < 5 else 9) + 24)
            L = R_ + (2.4 if k % 2 else 1.6)
            h.light(curve([(math.cos(a) * (R_ - 1), math.sin(a) * (R_ - 1)), (math.cos(a + .2) * L, math.sin(a + .2) * L)], [(0, 2), (1, .7)]), CORONA, .5, waves=.8, lo=1.4, hi=4.8)
    if t >= 2:
        h.light(ring((0, 0), R_, R_ - 1.5), CORONA, 1, waves=2, lo=1.6, hi=5)
    else:
        h.paint(ring((0, 0), R_, R_ - 1.5), solid(rim, 3), 1)
    h.paint(minus(ring((0, 0), R_ + .4), ring((1.6, -1.2), R_)), blade(VOID, None, 2.8), 1.5)          # the shadow covering it
    c, q_ = (6.2, -3), 3.8 + t * .22
    p.box((0, -4, -1), (c[0], -2, 1), cap, name="reel_foot")
    d = p.plate(at=(*c, 0), name="black_sun")
    if t >= 2:
        d.light(ring((0, 0), q_ + .9), CORONA, 1.5, waves=2, lo=2 if t >= 3 else 1.4, hi=5)
    else:
        d.paint(ring((0, 0), q_ + .9), solid(rim, 3), 1.5)
    d.paint(ring((0, 0), q_), lambda f, X, Y, px: pick(OBSIDIAN, 1.2 + (f.nx * LIGHT[0] + f.ny * LIGHT[1]) * f.s * 1.2), 2.5)
    if t >= 3:
        d.light(ring((-q_ * .66, q_ * .66), .9), SUN, 3, waves=0, lo=3, hi=5)
    p.diamond(c, 1.5, 6.4, cap, rim, 1, glow=(2.6, 5) if t >= 3 else None, gem_out=.4)
    b = p.plate(name="shadow_guard")
    b.paint(curve([(0, -5.6), (-4, -5.4), (-6.8, -2.6), (-6 - t * .2, 1.4)], [(0, 3), (.4, 3), (.75, 2.2), (1, .7)]), blade(VOID, 1, 2.6, sheen=.7, edge_ramp=rim), (1.5, .5))
    if t >= 2:
        b.paint(curve([(0, 2), (-3, 5), (-3.4, 9.4)], [(0, 2.6), (.5, 2.2), (1, .7)]), blade(VOID, 1, 2.6, edge_ramp=rim), (1, .5))
    if t >= 4:
        b.paint(curve([(0, 8), (-3, 11.4), (-3, 15.4)], [(0, 2.4), (.5, 2.2), (1, .7)]), blade(VOID, 1, 2.6, edge_ramp=rim), (1, .5))
        pl.energy(curve([(0, -1), (0, 6), (.8, 12)], 1.0), CORONA, waves=1.6, lo=1.4, hi=5)
        tassel(p, (1.8, -8, 0), 7, REDCORD, PALEGOLD, 10)
    for y in (3.4, 9):
        guide(p, (p.x_at(y) + .9, y), cap)
    if t >= 5:
        for (x, y), a, ph in (((-9, 17), 110, 0), ((13.6, -9.6), 50, .5), ((-11, 7), 160, .25), ((-10, -7), 200, .75)):
            q = p.plate(at=(x, y, 0), rot=(0, 18, a), name="sliver", bob=(1.8, ph))
            q.paint(minus(ring((0, 0), 2.6), ring((1.4, 0), 2.4)), solid(CORONA, 3.2), 1)
    q = hang(p, 10.4, REDCORD if t >= 2 else TWINE)
    q.paint(ring((0, -6.6), 2.2), flat(rim, 3), 1)
    q.paint(ring((0, -6.6), 1.3), flat(OBSIDIAN, 1), 1.5)
    hook(q, -8.8, cap)


def qilin_horn(p, t):
    """The long horn itself, ringed with its years: jade scales where it left the brow, gold where it meets the line."""
    bone = BONE if t == 1 else IVORY
    pts = [(0, -21), (0, -5), (-1.4, 4), (0, 13), (5.4, 20)]

    def horn(f, X, Y, px):
        u = f.t * f.L
        return pick(bone, 2.5 + f.t * 1.4 + f.s * .9 - (((u + f.s * 1.4) % 3) < 1) * .9)
    pl, cap = rod(p, "qilin_horn", t, pts, w=((0, 3), (.36, 4.2), (.7, 2.8), (1, 1.1)), paint=horn)
    tines = (((-1.6, 5), (-4.4, 7), (-5, 11.4)), ((-.8, 10), (-3, 13), (-2.4, 17.4)), ((-1.2, 1), (-4.6, 2), (-6.6, 5.4)), ((1.6, 16), (.8, 19), (2.4, 22.4)))
    for a, b, c_ in tines[: (1, 2, 3, 3, 4)[t - 1]]:
        pl.paint(curve([a, b, c_], [(0, 2.4), (.5, 2), (1, .8)]), horn, (1, .5))
        if t >= 3:
            pl.paint(curve([curve_point([a, b, c_], v) for v in (.7, 1)], [(0, 1.9), (1, .8)]), solid(GOLD, 3.6), None)
    if t >= 2:          # the point is shod in gold
        pl.paint(curve([curve_point(pts, v) for v in (.88, .94, 1)], [(0, 2.2), (1, 1)]), solid(GOLD, 3.4), None, z=.5)
    if t >= 4:
        pl.energy(curve([curve_point(pts, v) for v in (.38, .5, .64, .78, .87)], 1.05), SPIRIT, waves=1.8, lo=1.6, hi=5)
    k = p.plate(name="scale_collar")
    k.paint(poly([(-2.6, -7), (2.6, -7), (3.4, -4), (2.2, -.6), (-2.8, -.2), (-3.6, -4)]), scales(JADE, 2.6, 3.1, 2.5), 2.5)
    c = (6.6, -3.4)
    reel(p, c, 3.4 + t * .22, cap, scales(JADE, 2, 3.1, 2), hub=JADE if t < 3 else SPIRIT, glow=(2.4, 5) if t >= 3 else None)
    for y in (3.6, 10):
        guide(p, (p.x_at(y) + 1.4, y), cap)
    if t >= 3:          # the mane
        for y, a in ((-1.4, 166), (-3.6, 184), (-5.6, 204)):
            m = p.plate(at=(-2.4, y, 1.4), rot=(0, -14, a - 180), name="mane", twin=True)
            m.light(curve([(0, 0), (-3, .8), (-6, -.4), (-8.4 if t < 5 else -9.6, 1.2)], [(0, 2.4), (.4, 2.6), (1, .8)]), SPIRIT if t >= 4 else JADE, .5, waves=1, lo=1.4, hi=3.8)
    if t >= 4:
        tassel(p, (1.8, -8, 0), 7, REDCORD, GOLD, 10)
    if t >= 5:
        for (x, y), ph in (((-8, 14), 0), ((-5, 20), .4), ((13.4, -8), .6), ((-11, 4), .8)):
            d = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="qilin_fire", bob=(1.8, ph))
            d.paint(curve([(0, -1.6), (.6, 0), (-.4, 2.4)], [(0, 2.6), (.4, 2.8), (1, .8)]), flame(SPIRIT, 2.4), 1)
    q = hang(p, 12, REDCORD if t >= 3 else TWINE)          # a bell
    q.paint(poly([(-.9, -4.6), (.9, -4.6), (2.2, -8.6), (-2.2, -8.6)]), solid(cap, 3.2, 1.3), 1.5)
    q.paint(curve([(0, -8.6), (0, -9.8)], 1), flat(JADE if t < 3 else SPIRIT, 4), 1)
    hook(q, -10, cap)
