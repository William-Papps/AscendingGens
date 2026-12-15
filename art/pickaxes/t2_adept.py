"""Adept tools: lotus, azure cloud, golden crane, violet qi, cinnabar. Spirit begins to shape the metal."""
from parts import *


def petal(r, lit=1, tip=None):
    """A lotus petal: white at the heart, colour gathering at the tip, fine veins."""
    tip = r if tip is None else tip

    def f_(f, X, Y, px):
        v = 4.4 - f.t * 1.5 + f.s * lit * .6 + _edge_light(f, px)
        c = pick(r, v)
        c = np.where((f.t > .62)[..., None], pick(tip, v - .2), c)
        return c
    return f_


def _edge_light(f, px):
    return np.where(f.d < px, (f.nx * LIGHT[0] + f.ny * LIGHT[1]) * 1.1, 0)


def lotus(p, t):
    """The head is a lotus opening sideways: two long petals are the beak, the rest unfold with each step."""
    sh = shaft(p, bar(LEAF, 2.6, 1.1), -15, 9)
    grip(sh, wrap(LEAF if t < 3 else WHITECORD), -13, -5)
    cap = SILVER if t < 4 else GOLD
    p.band(-4.5, cap, 5, 1)
    p.band(-15, cap, 4, 2)
    r = 12 + t * .7
    tip = ROSE if t >= 3 else LOTUS
    b = p.plate(name="back_petals")
    if t >= 3:
        for a, n in ((128, 10), (52, 9)):
            x, y = math.cos(math.radians(a)), math.sin(math.radians(a))
            b.paint(curve([(0, 9), (x * n * .5 - .6 * x, 9 + y * n * .5), (x * n * 1.05, 9 + y * n)],
                          [(0, 3), (.5, 5.6), (1, .9)]), petal(LOTUS, 1, tip), (1.5, .5))
        b.paint(curve([(0, 9), (0, 14), (0, 20 if t >= 5 else 18)], [(0, 3), (.45, 5.4), (1, .9)]),
                petal(LOTUS, 1, tip), (2, .5))
    h = p.plate(name="petals")
    beak = curve([(0, 9.5), (-6, 11.6), (-11, 9), (-r, 3.6)], [(0, 3.6), (.4, 6.6), (.75, 4), (1, .9)])
    h.paint(beak, petal(LOTUS, -1, tip), (2.5, .5))
    back = curve([(0, 9.5), (-4.5, 11), (-9, 8 if t < 4 else 7)], [(0, 3.6), (.5, 5.6), (1, .9)])
    h.paint(mirror(back), petal(LOTUS, -1, tip), (2.5, .5))
    if t >= 2:          # inner petals stand off the flanks
        q = p.plate(at=(0, 0, 2.6), rot=(0, 0, 0), name="inner_petals", twin=True)
        q.paint(curve([(0, 9), (-4, 10.5), (-8, 8.4)], [(0, 2.6), (.5, 4), (1, .9)]), petal(LOTUS, -1, tip), (1, .5))
        q.paint(mirror(curve([(0, 9), (-3.4, 10.2), (-6, 8.6)], [(0, 2.6), (.5, 3.6), (1, .9)])),
                petal(LOTUS, -1, tip), (1, .5))
        if t >= 4:
            q.paint(curve([(0, 9), (0, 11.5), (0, 15)], [(0, 2.6), (.5, 4.4), (1, .9)]), petal(LOTUS, 1, tip), (1, .5))
    if t >= 4:
        h.energy(curve([(-3, 10.4), (-7, 11.2), (-r + 1.4, 5.4)], 1.05), FOXFIRE, waves=1.4, lo=2, hi=5)
    # calyx and seed pod
    c = p.plate(name="calyx")
    c.paint(poly([(-2, 4.5), (2, 4.5), (4.6, 8.6), (2, 7.8), (0, 9), (-2, 7.8), (-4.6, 8.6)]), solid(LEAF, 3), 2.5)
    p.box((-2, 8, -3.6), (2, 11, 3.6), GOLD if t >= 2 else SUN, name="seed_pod",
          emblem=[".1.", "1.1", ".1."] if t < 4 else None, base=3.4)
    if t >= 4:
        p.box((-1, 8.6, -4.2), (1, 10.6, 4.2), FOXFIRE, name="heart", glow=(3, 5), style="gemcut")
        tassel(p, (3, 5, 0), 8, ROSE, GOLD, 12)
    if t >= 5:
        for c_, a, ph in (((-11, 16.5), 140, 0), ((11, 15.5), 40, .5), ((-17, 9.5), 200, .25), ((14, 8), 330, .75)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 22, 0), name="petal", bob=(1.8, ph))
            leaf(d, (0, 0), 4.5, a, LOTUS if ph < .3 else ROSE, 3)
        p.gem((0, -17.4, 0), 2.2, FOXFIRE, name="dewdrop")


def curl(c, rad, start, turns, w0, w1, dirn=1, n=28):
    """A cloud volute: a spiral that winds in from radius rad around c."""
    pts = []
    for i in range(n):
        u = i / (n - 1)
        a = math.radians(start + dirn * 360 * turns * u)
        rr = rad * (1 - u * .86)
        pts.append((c[0] + math.cos(a) * rr, c[1] + math.sin(a) * rr))
    return curve(pts, [(0, w0), (1, w1)])


def azure_cloud(p, t):
    """Auspicious cloud scrolls: volutes of white cloud roll along a wind-blue blade."""
    sh = shaft(p, wood(DARKWOOD if t < 3 else EBONY, seed=6), -15, 9)
    grip(sh, wrap(BLUECORD), -13, -5)
    cap = SILVER
    p.band(-4.5, cap, 5, 1)
    p.band(-15, cap, 4, 2)
    if t >= 2:
        p.box((-1.5, -17, -1.5), (1.5, -15.6, 1.5), CLOUD, name="pommel_cloud")
    h = p.plate()
    r = 12.5 + t * .7
    beak = curve([(1, 8.6), (-6, 9.6), (-11, 7.4), (-r, 2.6)], [(0, 5), (.4, 5.6), (.78, 3.6), (1, .9)])
    h.paint(beak, blade(SKY, 1, sheen=.8, edge_ramp=ICE), (2, .5))
    if t >= 4:
        h.energy(curve([(-2, 8), (-7, 8.6), (-r + 1.6, 4.4)], 1.05), WATER, waves=1.6, lo=2, hi=5)
    k = p.plate(name="clouds")

    def cloud(f, X, Y, px):
        return pick(CLOUD, 3.9 - f.s * .7 + _edge_light(f, px) * .8)
    # the great volute is the counterweight; smaller ones ride the spine towards the beak
    k.paint(curve([(-9, 12.2), (-3, 12.6), (3, 13.2), (7.2, 13.4)], [(0, 1), (.4, 3), (1, 3)]), cloud, 2.5)
    k.paint(ring((6, 9.6), 5.0), cloud, 2.5)
    k.paint(curl((6.2, 9.4), 3.4, 150, 1.3, 1.1, 1.1, -1), flat(CLOUD, 1), None)
    k.paint(ring((-4.4, 12.6), 2.6), cloud, 2.0)
    k.paint(curl((-4.4, 12.8), 1.6, 200, .8, 1, 1, -1), flat(CLOUD, 2), None)
    if t >= 2:
        k.paint(ring((-8.6, 11.4), 2.1), cloud, 1.5)
        k.paint(curl((-8.6, 11.5), 1.2, 200, .7, 1, 1, -1), flat(CLOUD, 2), None, icon=False)
    if t >= 3:
        k.paint(ring((1, 14.4), 3.2), cloud, 2.5)
        k.paint(curl((1, 14.6), 2, 200, .9, 1, 1, -1), flat(CLOUD, 2), None)
        k.paint(curve([(6, 5.4), (9.5, 4.6), (12.5, 6)], [(0, 2.6), (.5, 2.4), (1, 1)]), cloud, 1.5)
    p.band(5.5, cap, 5, 2)
    p.diamond((0, 9.6), 4, 6.2, cap, SKY if t < 3 else WATER, 2.4, glow=(2.6, 5) if t >= 3 else None)
    if t >= 3:          # cloud banks on the flanks give the head real depth
        f = p.plate(at=(3.4, 12, 3), rot=(0, 16, 0), name="flank_cloud", twin=True)
        f.paint(curve([(-3.4, 0), (0, .6), (3.4, 0)], [(0, 1.6), (.5, 3.2), (1, 1)]), cloud, .5)
    if t >= 4:
        s = p.plate(at=(1.5, 5, 0), rot=(0, 10, 0), name="streamer", twin=True)
        s.paint(curve([(0, 0), (4, -1), (4.4, -5), (7.6, -7)], [(0, 1.6), (.5, 2.4), (1, 1)]),
                blade(SKY, None, base=3.4), .5)
    if t >= 5:
        w = p.plate(name="wind_crest")
        w.paint(curve([(-2, 16), (-7, 19), (-14, 16)], [(0, 1), (.4, 2.8), (1, 1)]), blade(SKY, 1, edge_ramp=ICE), (1, .5))
        for c_, ph, s_ in (((-16.5, 9.5), 0, 1), ((12.5, 14.8), .5, 1), ((-10, 2), .3, 0)):
            d = p.plate(at=(c_[0], c_[1], 0), name="cloudlet", bob=(1.8, ph))
            d.paint(curve([(-3, -.6), (3, -.6)], [(0, 1), (.4, 2.4), (1, 1)]), cloud, 1)
            d.paint(ring((.4 if s_ else -.6, .8), 1.5), cloud, 1)
        p.gem((0, -18, 0), 2, WATER, name="raindrop")


def golden_crane(p, t):
    """The crane that carries sages to heaven: its long bill is the pick, its wing sweeps back."""
    sh = shaft(p, bar(EBONY, 3.0, 1.3), -15, 8)
    grip(sh, wrap(LEATHER if t < 3 else REDCORD), -13, -5)
    cap = BRONZE if t == 1 else GOLD
    p.band(-4.5, cap, 5, 1)
    spike_pommel(p, cap, -15)
    if t >= 2:
        p.band(1, cap, 4, 1)
    h = p.plate(name="crane")
    r = 14 + t * .5
    # the neck rises out of the haft and arches forward into the head and bill
    neck = curve([(0, 5), (1.6, 10), (-1, 14.4), (-5.4, 13)], [(0, 4), (.4, 4), (.8, 3.4), (1, 3.4)])
    h.paint(neck, lambda f, X, Y, px: pick(CLOUD if t > 1 else BRONZE, 3.8 + f.s * .8 - (f.t < .2) * 1.4), (2.5, 1.5, 1))
    bill = curve([(-5, 12.4), (-10, 10.2), (-r, 5)], [(0, 3.4), (.4, 2.8), (1, .9)])
    h.paint(bill, blade(cap, 1, base=3.1, sheen=.8, edge_ramp=PALEGOLD), (1.5, .5))
    h.paint(curve([(-6, 11.8), (-11, 9.2)], 1.0), flat(cap, 1), None)
    h.paint(ring((-4.8, 13), 3.0), lambda f, X, Y, px: pick(CLOUD if t > 1 else BRONZE, 4 + _edge_light(f, px)), 2.0)
    if t >= 2:          # the red crown of the immortal crane, and the black cheek
        h.paint(curve([(-6.6, 14.8), (-3.6, 15.8)], 1.9), solid(CINNABAR, 3.4), 2.0)
        h.paint(curve([(-3, 11.6), (.4, 12.6)], 1.6), flat(OBSIDIAN, 2), None)
    h.paint(ring((-5.6, 12.8), .6), flat(OBSIDIAN if t < 4 else CINNABAR, 0 if t < 4 else 4), None, z=.5)
    # the wing: overlapping flight feathers, longest on top, black-tipped
    n = (2, 3, 4, 5, 6)[t - 1]
    w = p.plate(at=(1.4, 9, 1.4), rot=(0, -13, 0), name="wing", twin=True)
    fr = CLOUD if t > 1 else BRONZE
    for i in range(n):
        a = -34 + i * (84 / max(1, n - 1))
        L = 7.5 + i * .9 + t * .35
        ux, uy = math.cos(math.radians(a)), math.sin(math.radians(a))
        w.paint(curve([(0, 0), (ux * L * .55 + .4, uy * L * .55 + 1.2), (ux * L, uy * L)],
                      [(0, 2.4), (.5, 3.4), (1, 1.2)]),
                feather(fr, 3.6, tip=OBSIDIAN if t >= 2 else None, tip_at=.74), 1.0 if i % 2 else .5)
    w.paint(curve([(-.5, -1.5), (1.5, 1), (2.4, 4.6)], [(0, 3), (1, 2)]), scales(cap, 2.2, 3.4), 1.5)
    if t >= 4:
        h.energy(curve([(-6, 12.4), (-10.5, 10.4), (-r + 1.4, 6.2)], 1.05), SUN, waves=1.3, lo=2, hi=5)
    p.band(5, cap, 5, 2)
    if t >= 3:
        p.diamond((1.2, 8.6), 3, 7.4, cap, CINNABAR if t < 4 else SUN, 1.6, glow=(2.6, 5) if t >= 4 else None)
    if t >= 4:
        tassel(p, (3.4, 4.4, 0), 8, REDCORD, GOLD, 10)
    if t >= 5:          # crest plumes and drifting down
        k = p.plate(name="crest")
        for a, L in ((62, 8), (40, 8.5), (18, 7.5)):
            ux, uy = math.cos(math.radians(a)), math.sin(math.radians(a))
            k.paint(curve([(-3, 15), (-3 + ux * L * .5 - 1, 15 + uy * L * .6), (-3 + ux * L, 15 + uy * L * .9)],
                          [(0, 1), (.7, 1.8), (1, 1)]), feather(GOLD, 3.6, tip=CINNABAR, tip_at=.75), 1)
        for c_, a, ph in (((-12, 15), 200, 0), ((-17, 11), 160, .5), ((11, 18), 60, .3)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 25, 0), name="down", bob=(1.8, ph))
            leaf(d, (0, 0), 5, a, CLOUD if ph else PALEGOLD, 3)


def prism(pl, base, tip, w, r, thick, glow=None, flip=False):
    """One crystal: straight sides, a cut point."""
    (x0, y0), (x1, y1) = base, tip
    sh = curve([base, tip], [(0, w), (.68, w), (1, .9)])
    if glow:
        pl.light(sh, r, thick, waves=.7, lo=glow[0], hi=glow[1])
    else:
        pl.paint(sh, crystal(r, flip=flip), thick)


def violet_qi(p, t):
    """Purple qi from the east: a living amethyst cluster has swallowed the pick head."""
    sh = shaft(p, wood(EBONY, seed=9), -15, 9)
    grip(sh, wrap(LEATHER if t < 3 else BLUECORD), -13, -5)
    cap = DARKSTEEL if t < 3 else SILVER
    p.band(-4.5, cap, 5, 1)
    p.band(-15, cap, 4, 2)
    h = p.plate(name="crystal")
    r = 13 + t * .7
    prism(h, (2, 10), (-r, 5.2), 4.4 + t * .2, AMETHYST, (2.5, .5))
    prism(h, (-2, 10), (8.5 + t * .4, 7.4), 4.2, AMETHYST, (2.5, .5))
    g = p.plate(name="cluster")
    spec = [((-1, 9), (-7.6, 15.4), 3.4), ((1, 10), (4.6, 16.8), 3.4), ((0, 10), (-1.8, 19), 4), ((1, 9), (9, 13), 3),
            ((-2, 9), (-12.4, 12), 3)]
    for i, (a, b, w) in enumerate(spec[: t]):
        prism(g, a, b, w, AMETHYST if i % 2 == 0 else VIOLET, (1.5 + .5 * (i % 2), .5), flip=bool(i % 2))
    q = p.plate(at=(0, 9.4, 2), rot=(0, 0, 0), name="flank_crystals", twin=True)      # crystals that grow outwards
    if t >= 2:
        prism(q, (-.5, -1), (-4.4, 3), 3, VIOLET, (1, .5))
    if t >= 3:
        prism(q, (.5, -1), (3.6, 4), 3, AMETHYST, (1.5, .5))
    if t >= 4:
        h.energy(curve([(-2, 9.5), (-r + 3, 6)], 1.05), COSMIC, waves=1.6, lo=2, hi=5)
        prism(g, (0, 8), (-5.6, 2.6), 3, VIOLET, (1.5, .5))
        prism(g, (1, 7), (5.4, 2.4), 2.6, AMETHYST, (1.5, .5))
    # silver claws hold the matrix
    c = p.plate(name="claws")
    c.paint(curve([(0, 4.6), (-3.4, 6.6), (-3.2, 10)], [(0, 2.4), (1, 1)]), solid(cap, 3.2), 3.0)
    c.paint(mirror(curve([(0, 4.6), (-3.4, 6.6), (-3.2, 10)], [(0, 2.4), (1, 1)])), solid(cap, 2.8), 3.0)
    p.band(4.6, cap, 5, 2)
    if t >= 3:
        p.diamond((0, 8.6), 3, 7, cap, COSMIC, 2)
    if t >= 4:          # the vein has reached the haft
        s = p.plate(at=(0, -1, 0), name="haft_crystals")
        prism(s, (0, 0), (-4.4, 3.6), 2.4, AMETHYST, (1, .5))
        prism(s, (0, -2), (4, 1), 2.2, VIOLET, (1, .5))
        p.gem((0, -17.2, 0), 2.4, COSMIC, name="pommel_gem")
    if t >= 5:
        for c_, a, L, ph in (((-18, 11), 120, 6, 0), ((-13, 17.5), 60, 7, .4), ((12, 17), 110, 7, .7),
                             ((16, 8), 70, 6, .2), ((6, 19), 80, 5, .5)):
            shard(p, c_, L, 3.1, a, COSMIC if ph in (.4, .2) else AMETHYST, bob=(2, ph), rot=(0, 20))


def cinnabar(p, t):
    """Carved vermilion lacquer over black steel: a moon-spade beak and a flame hook, sealed by the alchemists."""
    sh = shaft(p, bar(LACQUER if t > 1 else DARKWOOD, 3.1, 1.2), -15, 9)
    grip(sh, wrap(LEATHER if t < 2 else REDCORD), -13, -5)
    cap = DARKSTEEL if t < 3 else GOLD
    p.band(-4.5, cap, 5, 1)
    p.band(1.5, cap, 4, 1)
    spike_pommel(p, cap, -15, FIRE if t >= 4 else None)
    h = p.plate()
    r = 12.5 + t * .7
    # a broad raven-bill: straight back, a notched shoulder, one heavy hooked point
    bill = poly([(1, 7.2), (-4, 7.4), (-8, 5.6), (-r + 1, .4), (-r - .6, -2.4), (-r - .4, 3), (-r + 1, 8.4),
                 (-r + .6, 11.8), (-r + 3, 11), (-8, 13.2), (-4, 12.2), (1, 12)], axis=((1, 10), (-r, 1)))
    h.paint(bill, blade(CINNABAR, 0, base=2.9, sheen=.8, grad=.8, edge_ramp=STEEL), (2.5, .5))
    if t >= 2:          # black lacquer field with a carved cloud
        h.paint(poly([(-3, 8.8), (-7, 8), (-r + 3.4, 4), (-r + 2.4, 7), (-8, 11), (-3, 10.6)],
                     axis=((-3, 10), (-r + 3, 5))), solid(LACQUER, 1.6, 1.2), None, z=.5)
        h.paint(curve([(-4, 9.6), (-6.4, 10.2), (-8.6, 8.6)], 1.05), flat(GOLD, 3), None)
    if t >= 4:
        h.energy(curve([(-3, 9.6), (-6.4, 10.2), (-r + 1.2, 3)], 1.05), FIRE, waves=1.4, lo=2, hi=5)
    # the flame hook behind
    h.paint(curve([(0, 10), (5, 10.8), (9 + t * .3, 7)], [(0, 4.4), (.5, 4.6), (1, .9)]),
            blade(CINNABAR, -1, sheen=.8, edge_ramp=STEEL), (2, .5))
    if t >= 2:
        h.paint(curve([(3, 12), (6.4, 14.4), (5.6, 17 if t > 3 else 15.6)], [(0, 3.4), (.5, 2.8), (1, .9)]),
                blade(CINNABAR, -1), (1.5, .5))
    if t >= 3:
        h.paint(curve([(-2, 12), (-3.4, 15), (-1.2, 18.4)], [(0, 3.4), (.5, 3), (1, .9)]), blade(CINNABAR, 1), (1.5, .5))
    p.band(5.6, cap, 5, 2)
    p.box((-2.6, 7, -3), (2.6, 12, 3), cap, name="housing", emblem=None if t >= 3 else [".2.", "2.2", ".2."])
    if t >= 3:
        p.box((-1.4, 8.2, -3.6), (1.4, 10.8, 3.6), FIRE if t >= 4 else CINNABAR, name="pill_furnace",
              glow=(2.6, 5) if t >= 4 else None, style="gemcut")
        talisman(p, (3.4, 6.4, 0), 8, 10, REDCORD)
    if t >= 4:
        talisman(p, (-3, 6, 0), 6, -8, REDCORD)
    if t >= 5:          # furnace sparks and a corona of flame
        f = p.plate(name="furnace_flame")
        for x, n, b in ((-4.4, 5, -1), (0, 8, .6), (3.6, 5.4, 1)):
            f.light(curve([(x * .5, 12), (x * .8 + b, 12 + n * .5), (x, 13 + n)], [(0, 3), (.4, 3), (1, .9)]), FIRE,
                    (1.5, .5), waves=.8, lo=1.6, hi=5)
        for c_, ph in (((-9, 17), 0), ((9, 18), .4), ((-18.4, 9), .7), ((13.4, 11), .2)):
            p.gem((c_[0], c_[1], 0), 2, FIRE, name="ember", bob=(2.2, ph))
