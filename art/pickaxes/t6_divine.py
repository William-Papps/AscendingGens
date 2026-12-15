"""Divine tools: heavenly sun, jade dragon, celestial void, eternal dao. And the sect builders' own pick."""
from parts import *
from t2_adept import _edge_light, curl
from t3_core import coil

CROW = ["0.....0", "00.0.00", ".00000.", "..000..", "..000..", ".0.0.0.", "...0..."]      # wings raised, three legs


def heavenly_sun(p, t):
    """The golden crow's own perch: a sun that never sets, its rays beaten into blades of divine gold and ivory."""
    sh = shaft(p, bar(IVORY, 2.9, 1.1), -15, 9)
    grip(sh, wrap(REDCORD if t >= 3 else LEATHER), -13, -5)
    for y in (-4.5, 1.6) if t >= 2 else (-4.5,):
        p.band(y, GOLD, 5 if y < 0 else 4, 1)
    spike_pommel(p, GOLD, -15, SUN if t >= 3 else None)
    r = 15 + t * .5
    c = (0, 10)
    # standing rays behind the disc, longest at the crown
    b = p.plate(name="rays")
    if t >= 2:
        rays = {2: (90,), 3: (90, 62, 118), 4: (90, 64, 116, 38, 142), 5: (90, 67, 113, 44, 136, 21, 159)}[t]
        for a in rays:
            L = (12 if a == 90 else 10.6 if abs(a - 90) < 30 else 9.6) + (t >= 4) * .6
            aa = math.radians(a)
            ux, uy = math.cos(aa), math.sin(aa)
            b.paint(curve([c, (c[0] + ux * L, c[1] + uy * L)], [(0, 3.4), (.62, 3), (1, .8)]),
                    blade(GOLD if rays.index(a) % 2 == 0 else COPPER, None, 2.7, ridge=1.2), (1.5, .5))
    h = p.plate(name="sun_blade")
    # three rays fused into the beak, stepped like a wing: ivory heart, gold edges
    h.paint(curve([(0, 10), (-6, 13), (-12.6, 12.6)], [(0, 4), (.5, 3.8), (1, .8)]), blade(GOLD, 1, 3, sheen=.8), (1.5, .5))
    main = [(0, 10), (-7, 11), (-13, 8), (-r - .6, 1.6)]
    h.paint(curve(main, [(0, 6), (.4, 6.4), (.75, 4.4), (1, .7)]), blade(GOLD, 1, 2.9, sheen=.8, edge_ramp=PALEGOLD), (2.5, .5))
    h.paint(curve([curve_point(main, v) for v in (0, .3, .6, .82)], [(0, 3.4), (.5, 3), (1, .9)]),
            lambda f, X, Y, px: pick(IVORY, 3.8 + f.s * -.8 + _edge_light(f, px) * .4), None, z=.5)
    if t >= 3:
        h.paint(curve([(0, 9), (-5.6, 7.4), (-10, 2.6)], [(0, 4), (.5, 3.4), (1, .8)]), blade(GOLD, 1, 2.8, sheen=.6), (1.5, .5))
    back = [(0, 10), (5, 10.8), (10 + t * .3, 7)]
    h.paint(curve(back, [(0, 6), (.5, 4.6), (1, .8)]), blade(GOLD, -1, 2.9, sheen=.8, edge_ramp=PALEGOLD), (2.5, .5))
    h.paint(curve([curve_point(back, v) for v in (0, .4, .72)], [(0, 3), (1, .9)]), solid(IVORY, 3.8, .5), None, z=.5)
    if t >= 4:
        h.energy(curve([curve_point(main, v) for v in (.1, .4, .7, .97)], 1.05), SUN, waves=1.4, lo=2, hi=5)
        h.energy(curve([curve_point(back, v) for v in (.2, .6, .95)], 1.05), SUN, waves=1, lo=2, hi=5)
    p.band(4.8, GOLD, 5, 2)
    d = p.plate(at=(*c, 0), name="sun_disc")
    R_ = 4.6 + (t >= 3) * .4
    d.paint(ring((0, 0), R_ + 1), blade(GOLD, 0, 2.8, grad=0, bevel=1.6, edge_ramp=PALEGOLD), 3)
    if t >= 3:
        d.motion(ring((0, 0), R_), lambda X, Y, px, ph: _sun(X, Y, ph), 3.5)
    else:
        d.paint(ring((0, 0), R_), lambda f, X, Y, px: pick(SUN, 4.4 - f.s * 1.4), 3.5)
    e = p.plate(at=(*c, 4), name="golden_crow", twin=True)
    if t >= 2:
        Sprite(CROW, CINNABAR if t < 4 else FIRE).place(e, at=(0, .2), thick=.25)
    if t >= 3:
        tassel(p, (3, 4, 0), 8, REDCORD, GOLD, 10)
    if t >= 4:          # a tilted halo that really circles the sun
        o = p.plate(at=(*c, 0), rot=(72, 0, 14), name="halo")
        o.light(ring((0, 0), 9.6, 8.4), SUN, .5, waves=3, lo=1.4, hi=5)
    if t >= 5:          # loose rays, sharp as the fixed ones
        for (x, y), a, ph in (((-17.6, 13), 144, 0), ((-11.6, 19.6), 122, .3), ((11.8, 19), 58, .6), ((16.6, 13), 30, .85),
                              ((-16, -3.4), 212, .45)):
            q = p.plate(at=(x, y, 0), rot=(0, 18, a - 90), name="loose_ray", bob=(1.8, ph))
            q.paint(curve([(0, -3), (0, 3.4)], [(0, 1), (.35, 3), (1, .9)]), crystal(SUN, 1.9, edge=False), (1, .5))


def _sun(X, Y, ph):
    r = np.hypot(X, Y)
    a = np.arctan2(Y, X)
    v = 4.6 - r * .36 + .55 * np.sin(a * 4 + r * .8 - ph * math.tau) + .3 * np.sin(r * 1.6 - ph * math.tau)
    i = np.clip(np.floor(v).astype(int), 0, 4)
    fr = np.clip(v - i, 0, 1)[..., None]
    return SUN[i] * (1 - fr) + SUN[i + 1] * fr


def jade_dragon(p, t):
    """The true dragon of the eastern sea: antlers, mane and whiskers, coiled on the haft, its breath drawn out
    into a blade."""
    sh = shaft(p, wood(DARKWOOD, seed=61) if t < 3 else bar(LACQUER, 2.6, 1.1), -15, 8)
    grip(sh, wrap(LEATHER if t < 2 else REDCORD), -13, -6.5)
    p.band(-6, GOLD, 5, 1)
    spike_pommel(p, GOLD, -15, SPIRIT if t >= 4 else None)
    hide = scales(JADE, 2, 3.0, 2.0, belly=PALEGOLD)
    if t >= 2:
        coil(p, 0, -4.6, 5.6, 2 if t < 4 else 3, 3.2, hide)
    r = 17 + t * .5
    # breath made blade
    br = p.plate(name="breath_blade")
    bl = [(-3, 9.6), (-10, 8.6), (-14.6, 5), (-r, -1.4)]
    br.paint(curve(bl, [(0, 2.8), (.4, 4.6), (.75, 3.2), (1, .7)]),
             blade(PALEJADE if t < 4 else SPIRIT, 1, 2.7, sheen=.8, edge_ramp=CLOUD), (1.5, .5))
    if t >= 3:
        br.energy(curve([curve_point(bl, v) for v in (.2, .45, .7, .96)], 1.05), SPIRIT, waves=1.5, lo=2, hi=5)
    h = p.plate(name="dragon")
    # neck and tail
    h.paint(curve([(0, 6), (4.6, 8.6), (4, 13), (0, 13.6)], [(0, 3.4), (.5, 5), (1, 5.4)]), hide, 2.5)
    tl = [(1, 6.4), (6, 4.8), (10.6, 6.6), (11.4 + t * .2, 11)]
    h.paint(curve(tl, [(0, 3.4), (.5, 3), (1, 1)]), hide, 1.5)
    h.paint(curve([(11, 9), (13.4, 12.6), (11.4, 15.4)], [(0, 1.4), (.45, 3), (1, .8)]), blade(GOLD, None, 3.2), 1)
    # lower jaw, then the skull over it
    h.paint(poly([(2, 10), (-3, 8.6), (-7, 6), (-9.8, 6.8), (-8.4, 4), (-3.4, 4.8), (1, 6.4)], axis=((2, 9), (-9, 7))),
            lambda f, X, Y, px: pick(JADE, 2.5 + _edge_light(f, px) * 1.1), 2)
    skull = poly([(3, 10), (4.6, 14), (2.6, 18), (-1.6, 18.2), (-4, 16), (-6.4, 14.2), (-8.4, 15), (-9.4, 16.4), (-11.6, 15.6),
                  (-12.4, 13), (-10.6, 11), (-6, 11.6), (-1, 10)], axis=((3, 13), (-12, 12)))

    def face(f, X, Y, px):
        v = 3.2 + _edge_light(f, px) * 1.3 + ((np.round(X) + np.round(Y) * 2) % 5 == 0) * .8 * (X > -4)
        return pick(JADE, v)
    h.paint(skull, face, (3, 2, 1, .5))
    h.paint(curve([(-5.6, 11.8), (-10.6, 11.4)], 1), flat(PALEGOLD, 3), None)                 # gilded lip
    for x, y0, y1 in ((-10.4, 10.6, 7.8), (-7.4, 11, 9), (-8.4, 6.2, 8.6), (-5, 6.6, 8.8)):                     # fangs
        h.paint(curve([(x, y0), (x - .2, y1)], [(0, 1.2), (1, .9)]), flat(IVORY, 5), 2)
    h.paint(curve([(-4.6, 16.4), (-1, 16.8), (3, 15)], 1.5), solid(GOLD, 3.6), None, z=.5)   # brow
    h.paint(ring((-2, 14), 1.5), flat(SUN, 4), None, z=.5)
    if t >= 4:
        h.energy(ring((-2, 14), 1.5), SUN, waves=0, lo=2, hi=4)
    h.paint(curve([(-2, 15), (-2, 13)], 1), flat(CINNABAR, 1), None)
    h.paint(curve([(1.6, 10.6), (3, 13)], 1.2), flat(JADE, 1), None)              # cheek line
    h.paint(ring((-11, 14), .6), flat(JADE, 0), None)                                      # nostril
    # antlers stand off both sides of the skull
    a = p.plate(at=(0, 16.6, 1.8), rot=(0, -15, 0), name="antlers", twin=True)
    horn = BRONZE if t == 1 else IVORY
    a.paint(curve([(-.4, 0), (3.4, 3), (8.4, 4.4), (12, 3.4)] if t >= 2 else [(-.4, 0), (3, 2.4), (7, 3)],
                  [(0, 2.4), (.6, 1.8), (1, .8)]), blade(horn, None, 3.2, grad=1.8), .5)
    if t >= 2:
        a.paint(curve([(3, 2.8), (4.6, 5), (4, 6.4)], [(0, 1.6), (1, .8)]), blade(horn, None, 3.4), .5)
    if t >= 4:
        a.paint(curve([(7, 4), (9.4, 5.4), (9.6, 6.6)], [(0, 1.4), (1, .8)]), blade(horn, None, 3.6), .5)
    if t >= 2:          # whiskers
        w = p.plate(at=(-10.6, 13, 1.4), rot=(0, 24, 0), name="whiskers", twin=True)
        w.paint(curve([(0, 0), (-2.4, 3), (-5.6, 2), (-7.4, 4)], 1.0), flat(GOLD, 4), .25)
        if t >= 3:
            w.paint(curve([(1, -1), (-1.4, -5), (.4, -8.4), (-1, -11)], 1.0), flat(GOLD, 3), .25)
    if t >= 3:          # the mane streams back like fire under water
        for i, (y, an, L) in enumerate(((15, 26, 9), (12.6, 8, 10.4), (10, -8, 10), (7.6, -26, 8), (16, 48, 7))[: t]):
            m = p.plate(at=(3.6, y, 1.6), rot=(0, 13, an), name="mane", twin=True)
            m.in_icon = i % 2 == 0 and i < 4
            s_ = curve([(-1, 0), (L * .35, 1.3), (L * .7, -.4), (L, 1)], [(0, 2.6), (.4, 3), (1, .8)])
            if t >= 4:
                m.light(s_, SPIRIT, .5, waves=1.1, lo=1, hi=4.4)
            else:
                m.paint(s_, feather(GOLD, 3.0, tip=PALEGOLD), .5)
        h.paint(curve([(-4, 6.6), (-3, 3.6), (-4.6, 1)], [(0, 2.6), (.5, 2), (1, .8)]), feather(GOLD, 3.2), 1)     # beard
    if t >= 4:          # fins down the neck
        f = p.plate(name="fins")
        for x, y, dx, dy in ((4.4, 15, 3, 4), (6.6, 12.4, 4.4, 2.6), (7, 9.4, 4.6, .6)):
            f.paint(curve([(x - 1, y - .6), (x + dx * .5, y + dy * .7), (x + dx, y + dy)], [(0, 3), (1, .8)]),
                    blade(GOLD, None, 3), 1)
    p.band(5, GOLD, 5.4, 1.6)
    if t >= 5:          # the pearl, and the clouds it rides on
        q = p.plate(at=(-16.4, 12.6, 0), rot=(0, 18, 0), name="pearl", bob=(1.4, 0))
        q.paint(ring((0, 0), 2.6), lambda f, X, Y, px: pick(SPIRIT, 2.6 - (X - Y) * .5), 2)
        for a_ in (30, 90, 150):
            aa = math.radians(a_)
            q.paint(curve([(math.cos(aa) * 2.4, math.sin(aa) * 2.4), (math.cos(aa) * 4 + 1, math.sin(aa) * 4.4)],
                          [(0, 1.8), (1, .8)]), flame(SUN, 1.8), 1)
        for (x, y), ph in (((-12.6, 0), .4), ((15, 1.6), .65), ((-8.6, 20.6), .2)):
            k = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="cloud", bob=(1.8, ph))
            k.paint(curve([(-3.4, -.4), (3.4, -.4)], [(0, 1), (.4, 2.4), (1, 1)]), lambda f, X, Y, px: pick(CLOUD, 3.8 + f.s), 1)
            k.paint(ring((-.6, .8), 1.7), lambda f, X, Y, px: pick(CLOUD, 4.2 + _edge_light(f, px)), 1)


def cosmos(r=VOID, base=2.9, edge=COSMIC, sides=0):
    """Night itself: drifting violet nebula, cold stars, a burning edge."""
    def f_(f, X, Y, px):
        neb = np.sin(X * .55 + Y * .3) + np.sin(Y * .7 - X * .2 + 1.4)
        v = base + neb * .55 + (f.t - .5) * .8
        c = pick(r, v)
        x, y = np.floor(X + 40.5), np.floor(Y + 40.5)
        st = hash2(x, y, 77)
        inner = f.d > 1.2 * px
        c = np.where(((st > .955) & inner)[..., None], pick(COSMIC, 5), c)
        c = np.where(((st < .05) & inner)[..., None], pick(COSMIC, 2), c)
        if edge is not None:
            on = f.d < 1.05 * px
            if sides:
                on &= f.s * sides > 0
            c = np.where(on[..., None], pick(edge, 2.4 + f.t * 2.2), c)
        return c
    return f_


def _hole(X, Y, ph):
    """An accretion disc seen from above, turning."""
    r = np.hypot(X, Y)
    a = np.arctan2(Y, X)
    v = 3.4 - np.abs(r - 6) * .5 + 1.6 * np.sin(a * 2 + r * .7 - ph * math.tau)
    i = np.clip(np.floor(v).astype(int), 0, 4)
    fr = np.clip(v - i, 0, 1)[..., None]
    return COSMIC[i] * (1 - fr) + COSMIC[i + 1] * fr


def celestial_void(p, t):
    """What is left when a star is swallowed: a blade coming apart around a hole in the sky."""
    sh = shaft(p, cosmos(OBSIDIAN, 1.9, None), -15, 6)
    grip(sh, wrap(BLUECORD if t >= 3 else LEATHER), -13, -5)
    cap = DARKSTEEL if t < 3 else SILVER
    p.band(-4.5, cap, 5, 1)
    p.band(-15, cap, 4, 2)
    p.gem((0, -17.4, 0), 2.2, COSMIC if t >= 2 else VOID, name="pommel_gem", glow=(2, 5) if t >= 2 else None)
    if t >= 3:
        sh.energy(curve([(0, -3.4), (.8, -1), (-.8, 1.6), (0, 4)], 1.0), COSMIC, waves=1.2, lo=1.6, hi=5)
    r = 16.5 + t * .5
    main = [(-1, 11), (-7, 13.6), (-13, 10), (-r, 1)]
    breaks = {1: (), 2: (.62,), 3: (.5, .74), 4: (.4, .58, .78), 5: (.32, .48, .64, .8)}[t]

    def broken(u, s):
        g = np.ones_like(u)
        for k, c in enumerate(breaks):          # jagged gaps, wider towards the tip
            g = np.where(np.abs(u - c - s * (.05 if k % 2 else -.05)) < .02 + .014 * k, 0.0, g)
        return g
    h = p.plate(name="void_blade")
    if breaks:
        h.light(curve(main, [(0, 1.2), (.96, 1), (1, .5)]), COSMIC, .5, waves=1.8, lo=2, hi=5)
    h.paint(curve(main, [(0, 4.6), (.35, 6.6), (.75, 4.4), (1, .7)], mod=broken), cosmos(sides=1), (2.5, .5))
    second = [(1, 11), (6, 13), (10.4, 11), (11.4 + t * .3, 6)]
    h.paint(curve(second, [(0, 4.6), (.45, 4.6), (1, .7)], mod=None if t < 4 else lambda u, s: np.where(
        np.abs(u - .6 - s * .05) < .035, 0.0, 1.0)), cosmos(sides=-1), (2, .5))
    if t >= 2:          # lower talons close round the singularity
        k = p.plate(name="talons")
        k.paint(curve([(-1, 4), (-5.4, 4.6), (-7.4, 1 - t * .3)], [(0, 3), (.5, 2.8), (1, .7)]), cosmos(sides=1), (2, .5))
        k.paint(curve([(1, 4), (5, 4.4), (6.4, 1.4)], [(0, 3), (.5, 2.6), (1, .7)]), cosmos(sides=-1), (2, .5))
    # the yoke that holds nothing at all
    y = p.plate(name="yoke")
    for s_ in (1, -1):
        y.paint(curve([(s_ * .4, 3), (s_ * 4.8, 5), (s_ * 5, 11), (s_ * 1.2, 13.6)], [(0, 2.6), (.5, 1.6), (1, 1.4)]),
                solid(cap, 2.8), 2)
    p.band(3.4, cap, 5, 2)
    c = p.plate(at=(0, 8.8, 0), name="singularity")
    R_ = 2.7 + (t >= 3) * .5
    if t >= 2:
        c.light(ring((0, 0), R_ + 1), COSMIC, 2, waves=2, lo=2, hi=5)
    c.paint(ring((0, 0), R_), lambda f, X, Y, px: pick(OBSIDIAN, 0.6 + (f.d < px) * .7), 3)
    if t >= 3:          # the accretion disc, a real tilted ring of light
        o = p.plate(at=(0, 8.8, 0), rot=(70, 0, 16), name="accretion")
        o.motion(ring((0, 0), 8.2 + (t >= 4) * 1.2, 5.0), lambda X, Y, px, ph: _hole(X, Y, ph), .5)
    if t >= 4:
        n = p.plate(name="rift_crest")
        n.paint(curve([(-1, 14), (-6, 18.6), (-13, 17.6)], [(0, 2), (.45, 3.4), (1, .7)]), cosmos(sides=1), (1, .5))
        n.paint(curve([(1, 14), (3.4, 18), (8.6, 19)], [(0, 2), (.5, 2.8), (1, .7)]), cosmos(sides=-1), (1, .5))
    if t >= 5:
        for y, R2, tilt in ((1.4, 5.2, 10), (-1.8, 4.2, -12)):        # light falls inwards along the haft too
            o = p.plate(at=(0, y, 0), rot=(78, 0, tilt), name="haft_ring")
            o.light(ring((0, 0), R2, R2 - 1), COSMIC, .5, waves=2, lo=1, hi=5)
        for (x, yy), s_, ph in (((-18, 11), 2.4, 0), ((-12.4, 20), 2, .35), ((13.4, 18.4), 2.2, .6), ((16, 3), 1.8, .85),
                                ((-13.4, -4), 1.8, .2)):
            d = p.plate(at=(x, yy, 0), rot=(0, 20, 24), name="void_shard", bob=(2.2, ph))
            d.paint(poly([(-s_, -s_ * .4), (-.2, -s_ * 1.3), (s_, .2), (.4, s_ * 1.4)]),
                    lambda f, X, Y, px: pick(COSMIC, 1.6 + (f.d < px) * 1.6), 1)


def taiji(X, Y, R_, turn):
    """The supreme ultimate: True where it is light. The two eyes keep one texel each."""
    a = turn
    x, y = X * math.cos(a) + Y * math.sin(a), -X * math.sin(a) + Y * math.cos(a)
    q = round(R_ / 2)
    up, dn = np.hypot(x, y - q), np.hypot(x, y + q)
    light = np.where(up < R_ / 2, True, np.where(dn < R_ / 2, False, x < .1))
    e = 1.2 if R_ > 5 else .9
    return np.where(up < e, False, np.where(dn < e, True, light))


def eternal_dao(p, t):
    """One became two, two became three, three became the ten thousand things. This is the tool that dug them out."""
    p.frames = 32
    R_ = 4.6 + (t >= 3) * .9
    c = (0, 10)
    # the haft is divided like everything else: ivory and night wound together

    def twin_(f, X, Y, px):
        band = np.floor((np.round(Y) + np.round(X) * 1.0) / 4) % 2 == 0
        return np.where(band[..., None], pick(IVORY, 3.4 + f.s * .9), pick(OBSIDIAN, 2.4 + f.s * .9))
    sh = shaft(p, twin_ if t >= 2 else bar(IVORY, 3, 1.1), -15, 8)
    grip(sh, wrap(BLUECORD if t < 4 else REDCORD), -13, -6)
    cap = SILVER if t == 1 else GOLD
    p.band(-5.4, cap, 5, 1)
    spike_pommel(p, cap, -15, COSMIC if t >= 3 else None)
    if t >= 3:
        p.band(3.4, cap, 4, 1)
    r = 16 + t * .6
    if t >= 4:          # the second pair of blades, crossed in colour
        u = p.plate(name="upper_blades")
        u.paint(curve([(-1, 13), (-7, 18), (-14.6, 17)], [(0, 3), (.45, 4), (1, .7)]), cosmos(OBSIDIAN, 2.2, COSMIC, 1), (1.5, .5))
        u.paint(curve([(1, 13), (6, 17.4), (12, 17)], [(0, 3), (.45, 3.6), (1, .7)]),
                blade(IVORY, -1, 3.2, edge_ramp=GOLD), (1.5, .5))
    h = p.plate(name="yang_blade")
    main = [(0, 10), (-7, 12), (-13.4, 8.4), (-r, 0)]
    h.paint(curve(main, [(0, 5), (.36, 7), (.75, 4.6), (1, .7)]),
            blade(IVORY, 1, 3.1, sheen=.7, edge_ramp=GOLD if t >= 2 else SILVER), (2.5, .5))
    h.paint(curve([curve_point(main, v) for v in (.12, .4, .72)], [(0, 1), (.4, 2.6), (1, .8)]),
            solid(OBSIDIAN, 2, .8), None, z=-.5)          # a seed of night in the light
    back = [(0, 10), (5.4, 11.6), (10.6, 9), (12.6 + t * .4, 3.4)]
    h.paint(curve(back, [(0, 5), (.4, 5.8), (.78, 3.8), (1, .7)]), cosmos(OBSIDIAN, 2.1, COSMIC if t >= 2 else VIOLET, -1), (2.5, .5))
    h.paint(curve([curve_point(back, v) for v in (.14, .4, .7)], [(0, 1), (.4, 2.4), (1, .8)]), solid(IVORY, 3.6, .6), None, z=-.5)
    if t >= 3:          # qi runs out along one blade and home along the other
        h.energy(curve([curve_point(main, v) for v in (.1, .4, .74, .97)], 1.05), SUN, waves=1.4, lo=2, hi=5)
        h.energy(curve([curve_point(back, v) for v in (.97, .7, .4, .12)], 1.05), COSMIC, waves=1.2, lo=2, hi=5)
    p.band(4.8, cap, 5, 2)
    d = p.plate(at=(*c, 0), name="taiji")
    d.paint(ring((0, 0), R_ + 1.1), blade(cap, 0, 2.9, grad=0, bevel=1.6, edge_ramp=PALEGOLD if t >= 2 else None), 3)
    if t >= 4:          # it turns
        def spin(X, Y, px, ph):
            q = taiji(X, Y, R_, -math.tau * ph)
            return np.where(q[..., None], IVORY[5], OBSIDIAN[1])
        d.motion(ring((0, 0), R_), spin, 3.5)
    else:
        d.paint(ring((0, 0), R_), lambda f, X, Y, px: np.where(taiji(X, Y, R_, 0)[..., None], IVORY[5], OBSIDIAN[1]), 3.5)
    if t >= 3:          # an arc of trigrams; complete at the last step
        tri = ((1, 1, 1), (0, 1, 1), (1, 0, 1), (0, 0, 1), (1, 1, 0), (0, 1, 0), (1, 0, 0), (0, 0, 0))
        angs = {3: (90,), 4: (90, 45, 135), 5: (90, 45, 135, 0, 180, 225, 315)}[t]
        for i, a in enumerate(angs):
            rad = 10.2 if t < 5 else 12.4
            aa = math.radians(a)
            x, y = c[0] + math.cos(aa) * rad, c[1] + math.sin(aa) * rad * (1 if a < 190 else .95)
            q = p.plate(at=(x, min(y, 20.6), 0), rot=(0, 0, a - 90), name="trigram",
                        bob=(1.4, i / 8) if t >= 5 else None)
            q.in_icon = False
            for k, full in enumerate(tri[i]):
                yy = k * 2 - 2
                parts_ = [[(-2, yy), (2, yy)]] if full else [[(-2, yy), (-1, yy)], [(1, yy), (2, yy)]]
                for s_ in parts_:
                    ln = curve([(s_[0][0] - .4, yy), (s_[1][0] + .4, yy)], 1.05)
                    if t >= 5:
                        q.paint(ln, flat(SUN, 4), .5)
                    else:
                        q.light(ln, SUN, .5, waves=0, lo=2, hi=5)
    if t >= 4:
        tassel(p, (3.2, 4, 0), 8, REDCORD, GOLD, 10)
    if t >= 5:          # the halo of ten thousand things: day on one side, night on the other
        o = p.plate(at=(*c, 0), name="halo")
        o.light(ring((0, 0), 9.6, 8.5, 90, 270), SUN, .5, waves=2, lo=1.6, hi=5)
        o.light(ring((0, 0), 9.6, 8.5, 270, 450), COSMIC, .5, waves=2, lo=1.6, hi=5)


def builder(p, t):
    """The sect architects' pick (Builder's tools in the shop): dressed steel, a square setting hammer, jade and cord."""
    sh = shaft(p, wood(OAK, seed=71), -15, 9)
    grip(sh, wrap(LEATHER), -13, -5)
    p.band(-4.5, GOLD, 5, 1)
    p.band(-15, GOLD, 4, 2)
    h = p.plate()
    h.paint(curve([(0, 10), (-6, 11), (-12, 8.4), (-15.4, 4.6)], [(0, 5), (.5, 5), (.8, 3.4), (1, .8)]),
            blade(DARKSTEEL, 1, 2.8, sheen=.8, edge_ramp=STEEL), (2.5, .5))
    h.paint(curve([(-2, 12.4), (-7, 13.2), (-11, 11)], [(0, 1.8), (1, .9)]), solid(GOLD, 3.2), 1.5)
    h.energy(curve([(-3, 9.6), (-7, 10), (-12, 7.4)], 1.05), SPIRIT, waves=1.4, lo=1, hi=4.4)
    h.paint(poly([(0, 7.6), (6, 8.2), (6, 12.2), (0, 12.6)]), solid(DARKSTEEL, 2.8), 2.5)
    p.box((6, 6.8, -3.2), (10, 13.4, 3.2), DARKSTEEL, name="hammer", base=2.8)
    p.box((9.6, 6.4, -3.6), (11, 13.8, 3.6), STEEL, name="hammer_face", base=3)
    p.box((5.6, 6.6, -3.4), (6.6, 13.6, 3.4), GOLD, name="hammer_band")
    p.band(5.4, GOLD, 5, 2)
    p.diamond((0, 10), 4.6, 6.4, GOLD, SPIRIT, 2.4, glow=(2, 4.6))
    # the plumb line every builder carries
    q = p.plate(at=(3.4, 5, 0), name="plumb_line")
    q.paint(curve([(0, 1), (0, -5)], 1), flat(REDCORD, 4), .5)
    q.paint(poly([(-1.4, -5), (1.4, -5), (1.4, -7), (0, -9.4), (-1.4, -7)]), solid(BRONZE, 3.2), 1.5)
