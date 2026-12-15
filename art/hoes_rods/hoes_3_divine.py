"""Ascendant and divine hoes: the fox's paw, a rain of thunderbolts, an ice sheet, the phoenix's wing, drifting star
plates, the rising sun, the diving dragon, the torn void, the two fish of the Dao. And the sect builders' hoe."""
from kit import *


def spirit_fox(p, t):
    """The shrine fox digs where it pleases: a soft foreleg, a broad paw, claws that glow in the dark."""
    cap = haft(p, "spirit_fox", t)

    def fur(f, X, Y, px):
        v = 3.7 + f.s * .7 - (f.d < 1.05 * px) * 1.7
        return np.where((f.t > .68)[..., None], pick(FOXFIRE, v - .3), pick(FOXFUR, v))
    n = (1, 2, 3, 5, 7)[t - 1]          # the tails swish behind
    b = p.plate(name="tails")
    q = p.plate(at=(0, 0, 1.6), name="near_tails", twin=True)
    for i in range(n):
        a = -36 + (122 * i / (n - 1) if n > 1 else 44)
        L = 11.4 + (i % 2) * 1.2 + t * .2
        ux, uy = towards(a)
        s_ = curve([(1, 8.6), (1 + ux * L * .45 + uy * 1.6, 8.6 + uy * L * .45 - ux * 1.6), (1 + ux * L, 8.6 + uy * L)],
                   [(0, 1.8), (.55, 3.8), (.8, 3.2), (1, .8)])
        (q if i % 2 else b).paint(s_, fur, .5 if i % 2 else 1.0)
    claw = STEEL if t == 1 else PALEGOLD if t == 2 else ROSE
    h = p.plate(name="claws")
    for i, (x, y, x1, y1) in enumerate(((-13.6, 6.4, -18.4, -.6), (-11.4, 4, -13, -4.4), (-8.4, 3.4, -7.4, -4), (-6.4, 5.4, -3, -.6))):
        line = [(x, y), ((x + x1) / 2 - 1.2, (y + y1) / 2 + .4), (x1, y1 - t * .2)]
        h.paint(curve(line, [(0, 3.2), (.5, 2.8), (1, .7)]), blade(claw, 1, 3, edge_ramp=CLOUD if t >= 3 else None), (1.5, .5))
        if t >= 4:
            h.energy(curve([curve_point(line, v) for v in (.2, .6, .95)], 1.05), FOXFIRE, waves=1.2, lo=2, hi=5)
    f = p.plate(name="foreleg")

    def coat(f_, X, Y, px):
        return pick(FOXFUR, 3.8 + _edge_light(f_, px) * 1.2 - ((np.round(X * .7 + Y) % 4) == 0) * .7)
    f.paint(curve([(1, 7), (.4, 13), (-5, 15.6), (-9.6, 12)], [(0, 4.4), (.5, 4.8), (1, 5.6)]), coat, 2.5)
    f.paint(ring((-10.6, 8.6), 5, sy=.92), lambda f_, X, Y, px: pick(CLOUD, 4 + _edge_light(f_, px) * 1.1), 3)
    for x, y in ((-14.6, 7.4), (-12, 5), (-8.8, 4.6), (-6.6, 6.6)):
        f.paint(ring((x, y), 2), lambda f_, X, Y, px: pick(CLOUD, 4.2 + _edge_light(f_, px) * 1.3), 2.5)
    pad = p.plate(at=(-10.4, 9, 3), name="paw_pad", twin=True)
    pad.paint(ring((0, -.4), 1.9, sy=.8), flat(ROSE, 3), .5)
    for x, y in ((-3, -1), (-1.2, -2.8), (1.4, -2.8)):
        pad.paint(ring((x, y), .8), flat(ROSE, 3), .5)
    if t >= 2:          # an anklet
        f.paint(curve([(-4.6, 18), (-7.6, 11.6)], 1.8), solid(cap, 3.4), 3)
    p.band(4.4, cap, 5, 2)
    p.box((-2.4, 5.4, -2.6), (2.4, 11, 2.6), cap, name="housing")
    m = p.plate(at=(1, 9.6, 3.2), name="fox_mask", twin=True)
    Sprite(FOX if t >= 2 else FOX[2:], CLOUD, {"b": (ROSE, 3), "r": (CINNABAR, 3), "k": (OBSIDIAN, 1)}).place(m, thick=.5)
    if t >= 3:
        tassel(p, (3, 4.4, 0), 8, REDCORD, GOLD, 8)
        p.box((-7.6, 9.6, -1), (-5.6, 11.6, 1), GOLD, name="bell", rot=(0, 0, 10))
    if t >= 5:
        for (x, y), ph in (((-18, 12), 0), ((-11, 19.6), .4), ((-20, -5), .7), ((12.6, 0), .25)):
            d = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="foxfire", bob=(2, ph))
            d.paint(curve([(0, -2), (.6, 0), (-.5, 3)], [(0, 2.8), (.4, 3), (1, .8)]), flame(FOXFIRE, 2.2), 1)


def thundercloud(p, t):
    """The storm comes to the field: a black bank of cloud, and every bolt that falls from it is a tine."""
    cap = haft(p, "thundercloud", t)
    metal = STORM if t < 3 else SKY
    h = p.plate(name="bolts")
    n = (2, 3, 3, 4, 4)[t - 1]
    for i in range(n):
        x = -15.6 - (n > 3) * 1.6 + i * (10.8 + (n > 3) * 2) / max(1, n - 1)
        y1 = -1.6 - (i % 2) * 2.6 - t * .3
        zig = [(x + 1.6, 11), (x - .6, 6.4), (x + 1.6, 5.4), (x - .8, 1.6), (x + .8, 1), (x - .6, y1)]
        h.paint(bolt(zig, [(0, 3.4), (.45, 2.8), (.8, 2), (1, .7)]), blade(metal, 0, 2.8, edge_ramp=STEEL if t < 3 else LIGHTNING), (1.5, .5))
        if t >= 2:
            h.energy(bolt(zig[:5] + [(x - .4, y1 + 1.4)], 1.05), LIGHTNING, waves=1 + .2 * i, lo=.8 if t < 4 else 2, hi=4 if t < 3 else 5)
    k = p.plate(name="storm_cloud")

    def storm(f, X, Y, px):
        return pick(STORM, 2.9 + _edge_light(f, px) * 1.3 - np.clip((11.5 - Y) / 5, -1, 1) * .8)
    puffs = [((-4, 12), 3.4, 3), ((-10, 11.6), 3.2, 2.5), ((1.6, 11.6), 3.4, 3), ((-14.4, 10.8), 2.6, 2), ((-7.2, 14.4), 3, 2.5),
             ((5.4, 11), 2.6, 2.5), ((-1, 15), 2.8, 2), ((-11.8, 14.2), 2.4, 2), ((-4.4, 17), 2.2, 1.5), ((8, 12.4), 2, 1.5)]
    for c_, q, th in puffs[: 4 + t + (t >= 4)]:
        k.paint(ring(c_, q), storm, lambda f, px, th=th: np.minimum(th, 1 + np.floor(f.d)))
    if t >= 3:
        k.energy(bolt([(-13, 12.4), (-9, 10.8), (-7, 13.4), (-3, 11.4), (0, 13.6), (3, 12)], 1.05), LIGHTNING, waves=1.8, lo=1, hi=5)
        f = p.plate(at=(-8, 12.6, 2.6), rot=(0, -10, 0), name="near_cloud", twin=True)
        for c_, q in (((0, 0), 2.2), ((-2.6, -.6), 1.7), ((2.6, -.8), 1.7)):
            f.paint(ring(c_, q), lambda g, X, Y, px: pick(STORM, 3.5 + _edge_light(g, px)), .5)
    p.band(5, cap, 5, 2)
    p.diamond((1, 9.6), 3.8, 7, cap, AZURE if t < 3 else LIGHTNING, 2.2, glow=(2.2, 5) if t >= 3 else None)
    if t >= 4:          # one strike leaves upwards
        s = p.plate(name="crown_bolt")
        s.light(bolt([(3, 13), (5, 16), (3.4, 16.6), (6, 21)], [(0, 2.4), (1, .8)]), LIGHTNING, 1, waves=1.4, lo=2, hi=5)
    if t >= 5:
        for (x, y, a), ph in (((-17.6, 16, 50), 0), ((-10.6, 20, 20), .25), ((-2, 21, 0), .5), ((12, 17, -40), .75)):
            d = p.plate(at=(x, y, 0), rot=(0, 18, a), name="drum", bob=(1.4, ph))
            d.paint(ring((0, 0), 2.7), solid(LACQUER, 3, 1.2), 1.5)
            d.paint(ring((0, 0), 1.8), flat(SUN, 3), 2)
            d.paint(ring((0, 0), .8), flat(CINNABAR, 2), None)


def frostsoul(p, t):
    """A sheet of ten-thousand-year ice broken from an eave, its fringe of icicles still growing."""
    cap = haft(p, "frostsoul", t, upper=False)
    p.band(1.6, cap, 4, 1)
    h = p.plate(name="ice_sheet")
    g = t * .25
    n = (3, 4, 5, 5, 6)[t - 1]
    for i in range(n):          # the fringe
        u = i / (n - 1)
        x, y = -16.4 - g + u * 11.4, 4.6 - u * 2.6
        prism(h, (x + .6, y + 3), (x - .4, y - 5.4 - (i % 2) * 2.6 - g), 2.9, ICE if i % 2 else SKY, (1, .5))

    def ice(f, X, Y, px):
        v = 2.6 + (hash2(np.floor((X - Y * .6) / 3.4), np.floor((Y + X * .5) / 4.2), 9) - .5) * 2.2 + (Y < 8) * .5
        return np.where((f.d < 1.05 * px)[..., None], pick(ICE, 4.6), pick(ICE if t >= 2 else SKY, v))
    h.paint(poly([(1, 7.6), (1, 12.6), (-5, 15), (-11, 14), (-16 - g, 10), (-18 - g, 5), (-14.6, 3), (-11.4, 3.8), (-8.4, 1.4), (-4.6, 2), (-4.4, 6.6)],
                 axis=((-2, 14), (-12, 2))), ice, (2.5, .5, .5, .8))
    h.paint(curve([(1.6, 12.4), (-5, 15), (-11, 14.2), (-16.4 - g, 10.2)], [(0, 2.4), (.5, 2.2), (1, 1.2)]),        # snow on the ridge
            lambda f, X, Y, px: pick(CLOUD, 4.2 + _edge_light(f, px)), 2)
    prism(h, (-1, 10), (8.4 + g, 7.6), 4.2, ICE, (2, .5))
    if t >= 2:
        prism(h, (0, 10), (7, 15), 3.2, SKY, (1.5, .5))
    if t >= 3:
        prism(h, (0, 11), (2, 19), 3.6, SKY, (2, .5), flip=True)
        prism(h, (-4, 13), (-8, 19), 3, ICE, (1.5, .5))
    if t >= 4:
        for q in ([(-3, 12), (-7, 9.6), (-9, 5), (-8.6, 2.6)], [(-7, 9.6), (-12.6, 8.8), (-15.6, 5.4)]):
            h.energy(curve(q, 1.05), CYANSOUL, waves=1.5, lo=2, hi=5)
    p.band(5, cap, 5, 2)
    c = p.plate(name="claws")
    for s_ in (1, -1):
        c.paint(curve([(0, 4.6), (s_ * 3.4, 6), (s_ * 3.6, 9)], [(0, 2.4), (1, .9)]), solid(cap, 3), 3)
    if t >= 2:
        g_ = p.plate(name="heart_disc")
        g_.paint(ring((0, 10), 3.7 if t < 3 else 4.4), solid(AZURE, 2.2, 1.0), 3)
        f = p.plate(at=(0, 10, 3.5), name="snowflake", twin=True)
        Sprite(SNOW["small" if t < 3 else "big"], CLOUD if t < 4 else CYANSOUL).place(f, thick=.5)
        if t >= 4:
            f.energy(ring((0, 0), 7), CYANSOUL, waves=3, lo=2.6, hi=5)
    p.diamond((0, 10), 1.8, 8 if t >= 2 else 6, cap, ICE if t < 3 else CYANSOUL, 1.2, glow=(2.6, 5) if t >= 3 else None)
    if t >= 5:
        for (x, y), big, ph in (((-19, 15), 1, 0), ((12.6, 17.6), 1, .5), ((-12, 20.6), 0, .3), ((13, 3), 0, .75)):
            d = p.plate(at=(x, y, 0), rot=(0, 20, 0), name="snow", bob=(1.8, ph))
            Sprite(SNOW["big" if big else "small"], ICE).place(d, thick=.5)


def phoenix_flame(p, t):
    """The phoenix sweeps the field with one wing: pinions of fire hang from a golden bone, longest at the tip."""
    cap = haft(p, "phoenix_flame", t)
    bone = [(0, 9.6), (-3.4, 14), (-9.6, 15.4), (-15.4 - t * .2, 11.6)]
    h = p.plate(name="wing")
    n = 4 + t
    for i in range(n):
        u = .2 + .78 * i / (n - 1)
        x, y = curve_point(bone, u)
        a = 268 - u * 34
        L = 8 + u * 6 + t * .25
        ux, uy = towards(a)
        tip = (max(x + ux * L, -22), y + uy * L)
        stroke = curve([(x, y), ((x + tip[0]) / 2 + .9, (y + tip[1]) / 2), tip], [(0, 2.6), (.55, 3.8), (1, .8)])
        if t >= 3 and i % 2 == 0:
            h.light(stroke, FIRE, .5, waves=1, lo=1, hi=4.6)
        else:
            h.paint(stroke, feather(CINNABAR if t > 1 else EMBER, 3.1, tip=FIRE, tip_at=.6), 1)
    c = p.plate(name="coverts")
    c.paint(curve([(0, 9.4), (-4, 11.6), (-9, 12.4), (-13.4, 9.4)], [(0, 4.4), (.5, 5), (1, 1.6)]), scales(CINNABAR if t > 1 else EMBER, 2.4, 3.2, 2), 2)
    c.paint(curve(bone, [(0, 4), (.4, 3.2), (1, 1.6)]), blade(cap, -1, 3.0, sheen=.8), (2.5, 1))
    if t >= 4:
        c.energy(curve(bone, 1.05), FIRE, waves=1.5, lo=2, hi=5)
    # the bird itself looks back over the haft
    b = p.plate(name="phoenix")
    b.paint(curve([(0, 6), (3.4, 10), (2, 14.6), (4.6, 17)], [(0, 4), (.5, 4.4), (1, 3.6)]), scales(CINNABAR if t > 1 else EMBER, 2.4, 3.2, 2), 2)
    b.paint(ring((5, 17), 2.5), lambda f, X, Y, px: pick(CINNABAR if t > 1 else EMBER, 3.4 + _edge_light(f, px) * 1.2), 2)
    b.paint(curve([(6.6, 17.4), (9, 17), (10.2, 15)], [(0, 2.6), (.5, 2), (1, .8)]), blade(cap, -1, 3.4), (1.5, .5))
    b.paint(ring((5.6, 17.4), .6), flat(OBSIDIAN, 0), None, z=.5)
    if t >= 2:
        k = p.plate(name="crest")
        for a, L in ((112, 5), (140, 6), (166, 5.6))[: t - 1]:
            ux, uy = towards(a)
            k.light(curve([(4.4, 18.4), (4.4 + ux * L * .5, min(22, 18.8 + uy * L * .6)), (4.4 + ux * L, min(22.6, 18.4 + uy * L))],
                          [(0, 2), (.5, 2), (1, .8)]), FIRE, 1, waves=.9, lo=1.2, hi=4.8)
    p.band(4.6, cap, 5, 2)
    if t >= 3:
        p.diamond((0, 9), 3, 7.4, cap, FIRE, 1.8, glow=(2.6, 5))
        for i, (dx, L, yaw) in enumerate(((6, 13, 14), (9.4, 10.6, -10), (3.4, 16, 24))[: t - 2]):
            q = p.plate(at=(2, 6.6, 0), rot=(0, yaw, 0), name="tail_plume", twin=True)
            e = (dx, -L)
            q.paint(curve([(0, 0), (dx * .8, -L * .35), e], [(0, 1), (.7, 1.8), (1, 1)]), feather(CINNABAR, 3.2), .5)
            q.paint(curve([(e[0], e[1] + 2.6), (e[0], e[1] - 1.6)], [(0, 1.4), (.5, 4), (1, .8)]), solid(GOLD, 3.2), .5)
            q.light(ring((e[0], e[1] + .6), 1.1), FIRE, .5, waves=0, lo=2, hi=5)
    if t >= 5:
        for (x, y), ph in (((-12.4, 19), 0), ((-19.4, 15), .4), ((-4, 20), .7), ((14.6, 8), .25), ((-10, -5), .55)):
            d = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="ember", bob=(2.2, ph))
            d.paint(curve([(0, -1.4), (.5, 0), (-.4, 2.4)], [(0, 2.4), (.4, 2.8), (1, .8)]), flame(FIRE, 2.3), 1)


def starsteel(p, t):
    """Plates of star metal hang in a fan around the socket, close enough to cut as one blade."""
    cap = haft(p, "starsteel", t, upper=False)
    hub = (0, 10.6)

    def plate_(f, X, Y, px):
        return pick(STARSTEEL, 1.9 + _edge_light(f, px) * 1.8 + (((X * .8 - Y) % 11) < 2) * .9)
    R_ = 16.4 + t * .4
    h = p.plate(name="star_light")
    rows = {1: ((4, R_, 1),), 2: ((4, 9.4, 1), (10.4, R_, 2)), 3: ((4, 9, 2), (10, R_, 3)), 4: ((4, 8.4, 2), (9.4, 12.6, 3), (13.6, R_, 3)),
            5: ((4, 8.4, 2), (9.4, 12.6, 3), (13.6, R_, 4))}[t]
    if t >= 2:
        for a in (200, 222, 244):
            ux, uy = towards(a)
            h.light(curve([(hub[0] + ux * 4, hub[1] + uy * 4), (hub[0] + ux * (R_ - 2), hub[1] + uy * (R_ - 2))], 1.1), CYANSOUL, .5, waves=1.6, lo=2, hi=5)
    b = p.plate(name="star_plates")
    for k, (r0, r1, n) in enumerate(rows):
        a0, a1 = 190 - k * 2, 258 + k * 2
        gap = 0 if n == 1 else 70 / r1
        for i in range(n):
            s = a0 + (a1 - a0) * i / n + gap / 2
            e = a0 + (a1 - a0) * (i + 1) / n - gap / 2
            last = k == len(rows) - 1
            b.paint(ring(hub, r1 + (.6 if last and i % 2 else 0), r0, s, e), sharp(plate_, CYANSOUL if t >= 3 else STARSTEEL, 224, thr=.5) if last else plate_,
                    (2, .5, .5, .9) if last else 2.5 - k * .5)
    if t >= 3:
        for r, a in ((7, 214), (12, 236), (12.4, 206), (6.6, 246)):
            ux, uy = towards(a)
            b.energy(ring((hub[0] + ux * r, hub[1] + uy * r), .6), CYANSOUL, waves=0, lo=2.4, hi=5)
    for q in ([(2.6, 7.4), (6.4, 6.8), (7.4, 12.6), (2.6, 13.6)], [(7.8, 6.8), (10.4, 6), (12.4 + t * .2, 9.4), (8.8, 12)])[: 1 + (t >= 2)]:
        b.paint(poly(q), plate_, (2.5, 1.5, .5))
    c = p.plate(at=(0, 10.6, 2.8), name="star_core", twin=True)
    for k in range(4):
        ux, uy = towards(90 * k)
        L = (4.8, 3.4)[k % 2] + (t >= 3) * .6
        c.paint(curve([(0, 0), (ux * L, uy * L)], [(0, 2.8), (1, .8)]), solid(cap, 3.4), .5)
    p.box((-2, 7.6, -2.4), (2, 13.4, 2.4), STARSTEEL, name="housing", base=2.6)
    p.diamond((0, 10.6), 2.4, 7.2, cap, STARSTEEL if t == 1 else CYANSOUL, 1.8, glow=(2.4, 5) if t >= 2 else None)
    p.band(5.4, cap, 5, 2)
    if t >= 3:
        k = p.plate(name="spire")
        for q in [[(-1.6, 14.8), (1.6, 14.8), (.4, 21), (-.4, 21)]] + ([[(-3, 14.8), (-6.4, 14.4), (-8.6, 18.6), (-4.4, 16.8)]] if t >= 4 else []):
            k.paint(poly(q), plate_, (1.5, .5, .5))
    if t >= 4:
        o = p.plate(at=(0, 10.6, 0), rot=(74, 0, 12), name="orbit")
        o.light(ring((0, 0), 9.4, 8.3), CYANSOUL, .5, waves=3, lo=1.6, hi=5)
    if t >= 5:
        o = p.plate(at=(0, 10.6, 0), rot=(66, 0, -22), name="orbit_outer")
        o.light(ring((0, 0), 12.4, 11.4), STARSTEEL, .5, waves=4, lo=2, hi=5)
        for (x, y), q, ph in (((-18.6, 13.4), 2, 0), ((-11, 18.6), 2.4, .35), ((9.4, 18), 2.2, .6), ((14.6, 4), 1.8, .85), ((-17.6, -7), 1.6, .2)):
            d = p.plate(at=(x, y, 0), rot=(0, 20, 0), name="star_fragment", bob=(2, ph))
            star4(d, q * 1.4, CYANSOUL)


def heavenly_sun(p, t):
    """Dawn turned upside down: half a sun hangs from the haft and its rays break the ground."""
    cap = haft(p, "heavenly_sun", t)
    c = (-7, 10.6)
    R_ = 5 + t * .2
    b = p.plate(name="rays")
    n = (5, 5, 7, 7, 9)[t - 1]
    for i in range(n):
        a = 172 + 126 * i / (n - 1)
        long_ = i % 2 == 0
        L = (12.4 if long_ else 9.4) + t * .3
        ux, uy = towards(a)
        b.paint(curve([(c[0] + ux * 3, c[1] + uy * 3), (c[0] + ux * L, c[1] + uy * L)], [(0, 4.2), (.55, 3.6), (1, .7)]),
                blade(GOLD if long_ else COPPER, 0, 2.8, ridge=1.0, edge_ramp=PALEGOLD if long_ else None), (2 if long_ else 1.5, .5))
        if t >= 4 and long_:
            b.energy(curve([(c[0] + ux * 6.6, c[1] + uy * 6.6), (c[0] + ux * (L - 1), c[1] + uy * (L - 1))], 1.05), SUN, waves=1, lo=2, hi=5)
    h = p.plate(name="horizon")          # the golden horizon the sun hangs from
    h.paint(curve([(2, 11.6), (-4, 14.4), (-10.6, 14.6), (-15.4 - t * .2, 12.4)], [(0, 4.6), (.5, 4), (1, 1.2)]), blade(GOLD, None, 3, sheen=.9), (2.5, .5))
    h.paint(curve([(0, 12), (-5, 14.4), (-11, 14.4)], [(0, 2), (1, 1)]), solid(IVORY, 3.8, .5), None, z=.5)
    d = p.plate(at=(*c, 0), name="sun_disc")
    d.paint(ring((0, 0), R_ + 1), blade(GOLD, 0, 2.8, grad=0, bevel=1.6, edge_ramp=PALEGOLD), 2.5)
    if t >= 3:
        d.motion(ring((0, 0), R_), lambda X, Y, px, ph: _sun(X, Y, ph), 3)
    else:
        d.paint(ring((0, 0), R_), lambda f, X, Y, px: pick(SUN, 4.4 - f.s * 1.4), 3)
    if t >= 2:
        e = p.plate(at=(*c, 3.5), name="golden_crow", twin=True)
        Sprite(CROW, CINNABAR if t < 4 else FIRE).place(e, at=(0, .2), thick=.25)
    back = [(0, 10), (4.6, 11), (9 + t * .3, 8)]
    h.paint(curve(back, [(0, 5), (.5, 4), (1, .8)]), blade(GOLD, -1, 2.9, sheen=.8, edge_ramp=PALEGOLD), (2, .5))
    p.band(5.4, cap, 5, 2)
    p.diamond((0, 10.6), 3.4, 7, cap, SUN, 2, glow=(2.6, 5) if t >= 3 else None)
    if t >= 2:
        k = p.plate(name="crown_rays")
        for a, L in ((90, 9.6), (62, 8.4), (34, 7.6))[: t - 1]:
            ux, uy = towards(a)
            k.paint(curve([(ux * 2, 10.6 + uy * 2), (ux * L, 10.6 + uy * L)], [(0, 3), (.6, 2.6), (1, .8)]), blade(GOLD, None, 2.7, ridge=1.2), (1.5, .5))
    if t >= 3:
        tassel(p, (3, 4.4, 0), 8, REDCORD, GOLD, 10)
    if t >= 4:
        o = p.plate(at=(*c, 0), rot=(72, 0, 14), name="halo")
        o.light(ring((0, 0), 9.4, 8.2), SUN, .5, waves=3, lo=1.4, hi=5)
    if t >= 5:
        for (x, y), a, ph in (((-19.4, 17), 130, 0), ((-9, 19.8), 100, .3), ((11, 17.6), 50, .6), ((-20.4, -3), 218, .85), ((-5, -6), 270, .45)):
            q = p.plate(at=(x, y, 0), rot=(0, 18, a - 90), name="loose_ray", bob=(1.8, ph))
            q.paint(curve([(0, -3), (0, 3.4)], [(0, 1), (.35, 3), (1, .9)]), crystal(SUN, 1.9, edge=False), (1, .5))


def jade_dragon(p, t):
    """The dragon dives: it leaves the haft in a great arc and the breath it drives into the ground is the blade."""
    cap = haft(p, "jade_dragon", t, upper=False)
    hide = scales(JADE, 2, 3.0, 2.0, belly=PALEGOLD)
    if t >= 2:
        coil(p, 0, -4.2, 5, 2 if t < 4 else 3, 3.2, hide)
    a = 236
    br = p.plate(name="breath_blade")
    root = (-9.6, 8.2)
    g = t * .25
    br.paint(poly(oriented([(-1.6, 0), (-2.8, 4), (-6 - g, 11), (-4.4, 11.8), (-3, 14 + g), (-.6, 12.8), (1.2, 14.6 + g), (3, 12), (6.6 + g, 10.6),
                            (3, 4), (1.6, 0)], root, a), axis=(root, oriented([(0, 12)], root, a)[0])),
             sharp(blade(PALEJADE if t < 4 else SPIRIT, None, 2.6, sheen=.8), CLOUD, a, thr=.2), (1.5, .5, .5, .7))
    if t >= 3:
        for q in ([(0, 1), (0, 6), (.6, 12.6)], [(0, 4), (-2, 7), (-4, 11)], [(0, 4), (2, 7), (4.4, 10.4)])[: 1 + (t >= 4) * 2]:
            br.energy(curve(oriented(q, root, a), 1.05), SPIRIT if t < 4 else CYANSOUL, waves=1.3, lo=2, hi=5)
    h = p.plate(name="dragon")
    h.paint(curve([(0, 5), (4.6, 8), (4.8, 14), (.4, 17.6), (-4.4, 15.4)], [(0, 3.4), (.45, 5), (1, 5.4)]), hide, 2.5)
    tl = [(1, 5), (6, 3), (10.6, 4.6), (12 + t * .2, 8.6)]
    h.paint(curve(tl, [(0, 3.4), (.5, 3), (1, 1)]), hide, 1.5)
    h.paint(curve([(11.4, 7), (14, 10), (12.4, 13)], [(0, 1.4), (.45, 3), (1, .8)]), blade(GOLD, None, 3.2), 1)
    if t >= 4:          # fins along the arched back
        f = p.plate(name="fins")
        for x, y, dx, dy in ((6, 14.4, 4, 2.6), (6.8, 10.6, 4.4, .6), (3, 17.6, 2.6, 3.8)):
            f.paint(curve([(x - 1, y - .6), (x + dx * .5, y + dy * .7), (x + dx, y + dy)], [(0, 3), (1, .8)]), blade(GOLD, None, 3), 1)
    dragon_head(p, (-4, 15), 50, t, s=.92)
    p.band(4.4, cap, 5.4, 1.6)
    if t >= 5:
        q = p.plate(at=(-19, 11, 0), rot=(0, 18, 0), name="pearl", bob=(1.4, 0))
        q.paint(ring((0, 0), 2.6), lambda f, X, Y, px: pick(SPIRIT, 2.6 - (X - Y) * .5), 2)
        for a_ in (30, 90, 150):
            ux, uy = towards(a_)
            q.paint(curve([(ux * 2.4, uy * 2.4), (ux * 4 + 1, uy * 4.4)], [(0, 1.8), (1, .8)]), flame(SUN, 1.8), 1)
        for (x, y), ph in (((-18, -6), .4), ((13, -1), .65), ((10, 19.6), .2)):
            k = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="cloud", bob=(1.8, ph))
            cloudlet(k)


def celestial_void(p, t):
    """A broad crescent being pulled, plate by plate, into the hole it was cut from."""
    cap = haft(p, "celestial_void", t, upper=False)
    c = (-7, 8)
    R_ = 8.6 + t * .35
    cuts = {1: (), 2: (222,), 3: (196, 248), 4: (184, 222, 260), 5: (172, 204, 236, 268)}[t]

    def torn(shape):
        def ev(X, Y):
            f = shape(X, Y)
            a = np.degrees(np.arctan2(Y - c[1], X - c[0])) % 360
            r = np.hypot(X - c[0], Y - c[1])
            for k, q in enumerate(cuts):
                f.inside &= np.abs((a - q - (r - 6) * (2.4 if k % 2 else -2.4) + 180) % 360 - 180) * r * .01745 > .62
            return f
        return ev
    crescent = minus(ring(c, R_), ring((c[0] + 2.4, c[1] + 2.4), R_ - 3.4))
    h = p.plate(name="void_blade")
    if cuts:
        h.light(ring((c[0] - .5, c[1] - .5), R_ - 2, R_ - 3.1, 130, 320), COSMIC, .5, waves=2.4, lo=2, hi=5)
    h.paint(torn(crescent), sharp(cosmos(VOID, 2.9, None), COSMIC, 225, lo=3, hi=4.4, thr=-.05), (2.5, 2.5, .5, 1))
    h.paint(curve([(0, 13), (-4, 16.6), (-10, 17.4), (-15, 15)], [(0, 3.6), (.4, 3.8), (1, .7)]), cosmos(sides=1), (1.5, .5))
    second = [(1, 11), (5.4, 12.6), (9.4, 10.6), (10.4 + t * .3, 6)]
    h.paint(curve(second, [(0, 4.4), (.45, 4.2), (1, .7)]), cosmos(sides=-1), (2, .5))
    y = p.plate(name="yoke")
    y.paint(curve([(.6, 4), (2, 9), (0, 13.6), (-4.6, 15)], [(0, 3), (.5, 2.4), (1, 1.4)]), solid(cap, 2.8), 2)
    y.paint(curve([(0, 4), (-2, 1.6), (-4.4, .4)], [(0, 2.8), (1, 1.2)]), solid(cap, 2.6), 2)
    p.band(3.4, cap, 5, 2)
    o_ = (c[0] + .6, c[1] + .6)
    s = p.plate(at=(*o_, 0), name="singularity")
    q_ = 2.5 + (t >= 3) * .5
    if t >= 2:
        s.light(ring((0, 0), q_ + 1), COSMIC, 2, waves=2, lo=2, hi=5)
    s.paint(ring((0, 0), q_), lambda f, X, Y, px: pick(OBSIDIAN, 0.6 + (f.d < px) * .7), 3)
    if t >= 3:
        o = p.plate(at=(*o_, 0), rot=(70, 0, 16), name="accretion")
        o.motion(ring((0, 0), 6.8 + (t >= 4) * .8, 4.4), lambda X, Y, px, ph: _hole(X * 1.2, Y * 1.2, ph), .5)
    if t >= 4:
        n = p.plate(name="rift_crest")
        n.paint(curve([(1, 13), (3.4, 17.4), (8.6, 19)], [(0, 2), (.5, 2.8), (1, .7)]), cosmos(sides=-1), (1, .5))
        n.paint(curve([(0, 14), (-1.6, 18), (-.4, 21.6)], [(0, 2), (.5, 2.8), (1, .7)]), cosmos(sides=1), (1, .5))
    if t >= 5:
        for y_, R2, tilt in ((1, 5.2, 10), (-1.8, 4.2, -12)):
            o = p.plate(at=(0, y_, 0), rot=(78, 0, tilt), name="haft_ring")
            o.light(ring((0, 0), R2, R2 - 1), COSMIC, .5, waves=2, lo=1, hi=5)
        for (x, yy), s_, ph in (((-20, 10), 2.2, 0), ((-18, 19), 2, .35), ((13, 17.6), 2.2, .6), ((13.6, 2), 1.8, .85), ((-13.4, -6.4), 2, .2)):
            d = p.plate(at=(x, yy, 0), rot=(0, 20, 24), name="void_shard", bob=(2.2, ph))
            d.paint(poly([(-s_, -s_ * .4), (-.2, -s_ * 1.3), (s_, .2), (.4, s_ * 1.4)]), lambda f, X, Y, px: pick(COSMIC, 1.6 + (f.d < px) * 1.6), 1)


def eternal_dao(p, t):
    """Two fish chase each other round the haft: the white one is the blade, the black one is its answer."""
    p.frames = 32
    cap = haft(p, "eternal_dao", t)
    g = t * .25
    h = p.plate(name="yang_fish")
    yang = [(7, 14.6), (.6, 18), (-7, 15.4), (-11.4 - g, 8), (-11.6 - g, 2.6)]
    h.paint(curve(yang, [(0, .7), (.3, 3.6), (.62, 7), (.86, 10 + g), (1, 9.6 + g)]),
            sharp(blade(IVORY, None, 3, sheen=.7, grad=.8), GOLD if t >= 2 else SILVER, 236, thr=.1, w=1.3), (2.5, 2, .5, .8))
    eye = curve_point(yang, .84)
    h.paint(ring(eye, 1.9), flat(OBSIDIAN, 1), None, z=.5)
    k = p.plate(name="yin_fish")
    yin = [(-5, 3), (0, 1.4), (6, 4), (8.6 + g, 9)]
    k.paint(curve(yin, [(0, .7), (.35, 3.4), (.75, 6), (1, 6.4)]), cosmos(OBSIDIAN, 2.1, COSMIC if t >= 2 else VIOLET, -1), (2.5, 2, .5, .8))
    k.paint(ring(curve_point(yin, .84), 1.4), flat(IVORY, 5), None, z=.5)
    if t >= 2:          # fins
        h.paint(curve([(-4, 17), (-8.6, 19.6), (-14, 18.4)], [(0, 3), (.5, 2.6), (1, .7)]), blade(IVORY, 1, 3.2, edge_ramp=GOLD), (1, .5))
        k.paint(curve([(6, 2.6), (10.4, .6), (12.6, 2.4)], [(0, 2.6), (.5, 2.4), (1, .7)]), cosmos(OBSIDIAN, 2.1, COSMIC, -1), (1, .5))
    if t >= 3:          # qi runs out along one and home along the other
        h.energy(curve([curve_point(yang, v) for v in (.1, .34, .56, .72)], 1.05), SUN, waves=1.4, lo=2, hi=5)
        k.energy(curve([curve_point(yin, v) for v in (.72, .5, .3, .08)], 1.05), COSMIC, waves=1.2, lo=2, hi=5)
    if t >= 4:
        for dx in (-3.4, 0, 3.4):
            h.energy(curve([(eye[0] + dx, eye[1] - 2.6), (eye[0] + dx * 1.2, eye[1] - 6)], 1.05), SUN, waves=.8, lo=2, hi=5)
    c, R_ = (0, 9.8), 4 + (t >= 3) * .7
    d = p.plate(at=(*c, 0), name="taiji")
    d.paint(ring((0, 0), R_ + 1.1), blade(cap, 0, 2.9, grad=0, bevel=1.6, edge_ramp=PALEGOLD if t >= 2 else None), 3)
    if t >= 4:
        def spin(X, Y, px, ph):
            return np.where(taiji(X, Y, R_, -math.tau * ph)[..., None], IVORY[5], OBSIDIAN[1])
        d.motion(ring((0, 0), R_), spin, 3.5)
    else:
        d.paint(ring((0, 0), R_), lambda f, X, Y, px: np.where(taiji(X, Y, R_, 0)[..., None], IVORY[5], OBSIDIAN[1]), 3.5)
    p.band(4.4, cap, 5, 2)
    if t >= 3:          # trigrams stand round the tool; at the last step they float free
        tri = ((1, 1, 1), (0, 1, 1), (1, 0, 1), (0, 0, 1), (1, 1, 0), (0, 1, 0), (1, 0, 0))
        spots = {3: ((0, 20, 0),), 4: ((0, 20.6, 0), (9, 16.4, -45)),
                 5: ((1, 21, 0), (10.4, 17, -45), (15, 9, -90), (-19.6, 14, 60), (-18, -4, 130), (-5, -6, 180), (13, -2, -130))}[t]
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
        tassel(p, (3.2, 3.6, 0), 8, REDCORD, GOLD, 10)


def builder(p, t):
    """The sect architects' hoe (Builder's tools in the shop): a dressed steel plate, gold fittings, jade and cord."""
    sh = shaft(p, wood(OAK, seed=71), -15, 9)
    grip(sh, wrap(LEATHER), -13, -5)
    p.band(-4.5, GOLD, 5, 1)
    p.band(-15, GOLD, 4, 2)
    h = p.plate(name="blade")
    h.paint(curve([(0, 10), (-5, 12.4), (-8.6, 11)], [(0, 4.6), (1, 3.4)]), solid(DARKSTEEL, 2.9), 2)
    a = 240
    h.paint(spade((-6.6, 12.6), a, 13.4, 5, 9.6, .4), sharp(blade(DARKSTEEL, None, 2.8, sheen=.9, grad=.8), STEEL, a, w=1.5), (2.5, .5, .5, .6))
    h.paint(curve([(-4.6, 13.6), (-9, 14), (-12.6, 10.4)], [(0, 1.8), (1, 1)]), solid(GOLD, 3.2), 1.5)
    for q in ([(0, 2.6), (0, 10.6)], [(0, 5), (-2.8, 9)], [(0, 5), (2.8, 9)]):
        h.energy(curve(oriented(q, (-6.6, 12.6), a), 1.05), SPIRIT, waves=1.2, lo=1, hi=4.4)
    p.box((2, 7.4, -2.6), (6, 12.6, 2.6), DARKSTEEL, name="hammer", base=2.8)
    p.box((5.6, 7, -3), (7, 13, 3), STEEL, name="hammer_face", base=3)
    p.band(5.4, GOLD, 5, 2)
    p.diamond((0, 10), 4.6, 6.4, GOLD, SPIRIT, 2.4, glow=(2, 4.6))
    q = p.plate(at=(3.4, 5, 0), name="plumb_line")
    q.paint(curve([(0, 1), (0, -5)], 1), flat(REDCORD, 4), .5)
    q.paint(poly([(-1.4, -5), (1.4, -5), (1.4, -7), (0, -9.4), (-1.4, -7)]), solid(BRONZE, 3.2), 1.5)
