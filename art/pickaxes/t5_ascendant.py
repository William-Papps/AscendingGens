"""Ascendant tools: spirit fox, thundercloud, frostsoul, phoenix flame, starsteel. Spirits that chose to be tools."""
from parts import *
from t2_adept import _edge_light, prism
from t4_soul import moonface

FOX = ["4.........4", "44.......44", "4b4.....4b4", "4bb44444bb4", "44444r44444", "344rr5rr443", ".4kk454kk4.",
       ".344454443.", "..3445443..", "...34k43...", "....343...."]


def spirit_fox(p, t):
    """A shrine fox sits in the socket. Its claw is the blade; a tail for every century it has waited."""
    sh = shaft(p, wood(DARKWOOD, seed=41) if t < 3 else bar(LACQUER, 3, 1.2), -15, 9)
    grip(sh, wrap(LEATHER if t < 3 else WHITECORD), -13, -5)
    cap = BRONZE if t < 3 else GOLD
    p.band(-4.5, cap, 5, 1)
    p.band(1.4, cap, 4, 1)
    spike_pommel(p, cap, -15, FOXFIRE if t >= 4 else None)
    r = 14 + t * .6
    n = (1, 3, 5, 7, 9)[t - 1]
    # the tails: a fan from under the rear of the blade to high over the head

    def tail(i, k):
        a = math.radians(-14 + (112 * i / max(1, k - 1) if k > 1 else 26))
        L = 12.4 + (i % 2) * 1.2 + t * .25
        ux, uy = math.cos(a), math.sin(a)
        nx, ny = -uy, ux
        return [(1, 8.6), (1 + ux * L * .45 - nx * 1.6, 8.6 + uy * L * .45 - ny * 1.6), (1 + ux * L, 8.6 + uy * L)]

    def fur(f, X, Y, px):
        v = 3.7 + f.s * .7 - (f.d < 1.05 * px) * 1.7          # a shaded rim keeps the tails apart
        return np.where((f.t > .68)[..., None], pick(FOXFIRE, v - .3), pick(FOXFUR, v))
    b = p.plate(name="tails")
    f_ = p.plate(at=(0, 0, 1.6), rot=(0, 0, 0), name="near_tails", twin=True)
    for i in range(n):
        sh_ = curve(tail(i, n), [(0, 1.8), (.55, 3.8), (.8, 3.2), (1, .8)])
        if i % 2 == 0:
            b.paint(sh_, fur, 1.0)
        else:
            f_.paint(sh_, fur, .5)
    h = p.plate(name="claw")
    h.paint(curve([(0, 9.4), (-6, 11.6), (-11.6, 8.6), (-r, 1.4)], [(0, 4.4), (.35, 5.6), (.75, 3.8), (1, .7)]),
            blade(FOXFUR if t < 3 else ROSE, 1, 2.9, sheen=.8, edge_ramp=CLOUD if t >= 3 else IVORY), (2, .5))
    if t >= 2:
        h.paint(curve([(-2, 11.6), (-6, 13.2), (-10.6, 11.2)], [(0, 1.8), (1, .9)]), solid(cap, 3.2), 1.5)
    if t >= 4:
        h.energy(curve([(-4, 10.2), (-7.6, 10.2), (-12, 7), (-r + 1, 3)], 1.05), FOXFIRE, waves=1.5, lo=2, hi=5)
    p.band(4.4, cap, 5, 2)
    p.box((-2.4, 5.4, -2.6), (2.4, 12, 2.6), cap, name="housing")
    m = p.plate(at=(0, 9.6, 3), name="fox_mask", twin=True)
    Sprite(FOX if t >= 2 else FOX[2:], CLOUD, {"b": (ROSE, 3), "r": (CINNABAR, 3), "k": (OBSIDIAN, 1)}).place(m, thick=.5)
    if t >= 3:          # the red cord of the shrine, with its bell
        tassel(p, (-3, 4.4, 0), 8, REDCORD, GOLD, -8)
        p.box((2.2, 2.4, -1), (4.2, 4.4, 1), GOLD, name="bell", rot=(0, 0, 10))
    if t >= 4:
        k = p.plate(name="claw_second")
        k.paint(curve([(-2, 12), (-7, 16), (-13.6, 13.4)], [(0, 2.4), (.45, 3), (1, .7)]), blade(ROSE, 1, 2.8, edge_ramp=CLOUD),
                (1, .5))
    if t >= 5:          # fox lanterns
        for (x, y), ph in (((-17, 10), 0), ((-11, 19), .4), ((-12, -1), .7), ((12, 1), .25)):
            d = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="foxfire", bob=(2, ph))
            d.paint(curve([(0, -2), (.6, 0), (-.5, 3)], [(0, 2.8), (.4, 3), (1, .8)]), flame(FOXFIRE, 2.2), 1)


def bolt(pts, w):
    """A lightning bolt: a hard zigzag stroke."""
    return curve(pts, w, smooth=False)


def thundercloud(p, t):
    """A captured storm: the beak is a thunderbolt frozen mid-strike, the weight behind it is the cloud."""
    sh = shaft(p, wood(EBONY, seed=43), -15, 9)
    grip(sh, wrap(BLUECORD), -13, -5)
    cap = DARKSTEEL if t < 3 else BRONZE if t < 4 else GOLD
    p.band(-4.5, cap, 5, 1)
    spike_pommel(p, cap, -15, LIGHTNING if t >= 4 else None)
    if t >= 3:
        p.band(1.4, cap, 4, 1)
    r = 14.5 + t * .6
    h = p.plate(name="thunderbolt")
    zig = [(1, 9.4), (-5, 11.4), (-6.4, 8), (-11.6, 9.2), (-11.4, 5.4), (-r, 1)]
    steel = STORM if t < 3 else SKY
    h.paint(bolt(zig, [(0, 4.6), (.4, 4.4), (.75, 3.2), (1, .7)]), blade(steel, 0, 2.7, sheen=.6,
            edge_ramp=STEEL if t < 3 else LIGHTNING), (2, .5))
    hook = [(0, 9.4), (5, 9), (5.6, 12), (9.4, 10.4), (10.4 + t * .3, 14)]
    if t >= 2:
        h.energy(bolt([(-2, 10.2), (-5, 11), (-6.2, 8.4), (-11.2, 8.8), (-11.4, 5.8), (-r + 1, 2)], 1.1), LIGHTNING,
                 waves=1.2 + t * .3, lo=.8 if t < 4 else 2, hi=4 if t < 3 else 5)
    k = p.plate(name="storm_cloud")

    def storm(f, X, Y, px):
        return pick(STORM, 2.9 + _edge_light(f, px) * 1.3 - np.clip((11.5 - Y) / 5, -1, 1) * .8)
    k.paint(bolt(hook, [(0, 4), (.6, 3), (1, .7)]), blade(steel, 0, 2.7, edge_ramp=STEEL if t < 3 else LIGHTNING), (1.5, .5))
    puffs = [((2, 12), 3.2, 3), ((-2.6, 12.8), 2.8, 2.5), ((6, 11), 2.8, 2.5), ((.6, 15), 2.9, 2.5), ((-6.4, 13.2), 2.2, 2),
             ((9, 11.4), 2.2, 2), ((4.8, 14.4), 2.5, 2), ((-3.6, 16), 2.2, 1.5), ((3.4, 17.4), 2, 1.5)]
    for c_, q, th in puffs[: 2 + t + (t >= 4) * 2]:
        k.paint(ring(c_, q), storm, lambda f, px, th=th: np.minimum(th, 1 + np.floor(f.d)))
    if t >= 3:          # lightning walks inside the cloud
        k.energy(bolt([(-4, 14.6), (-1, 12.6), (1, 14.6), (4, 12), (7, 12.6)], 1.05), LIGHTNING, waves=1.6, lo=1, hi=5)
        f = p.plate(at=(3, 12.6, 2.6), rot=(0, 14, 0), name="near_cloud", twin=True)
        for c_, q in (((0, 0), 2.2), ((-2.6, -.6), 1.7), ((2.6, -.8), 1.7)):
            f.paint(ring(c_, q), lambda g, X, Y, px: pick(STORM, 3.5 + _edge_light(g, px)), .5)
    p.band(5, cap, 5, 2)
    p.diamond((0, 8.8), 3.8, 6.6, cap, AZURE if t < 3 else LIGHTNING, 2.2, glow=(2.2, 5) if t >= 3 else None)
    if t >= 4:          # strikes fall from the cloud
        s = p.plate(at=(0, 0, 0), name="strikes")
        s.light(bolt([(6, 8.6), (4.6, 5.6), (6.8, 5), (5, .4)], [(0, 1.8), (1, .8)]), LIGHTNING, 1, waves=1.6, lo=2, hi=5)
        s.light(bolt([(9, 9.4), (8, 6.8), (9.8, 6.4), (8.8, 3.6)], [(0, 1.6), (1, .8)]), LIGHTNING, .5, waves=1.3, lo=2, hi=5)
    if t >= 5:          # the thunder god's drums ring the storm
        for a, ph in ((148, 0), (112, .25), (76, .5), (40, .75)):
            x, y = math.cos(math.radians(a)) * 16.4, 5.4 + math.sin(math.radians(a)) * 14.6
            d = p.plate(at=(x, y, 0), rot=(0, 18, a - 90), name="drum", bob=(1.6, ph))
            d.paint(ring((0, 0), 2.7), solid(LACQUER, 3, 1.2), 1.5)
            d.paint(ring((0, 0), 1.8), flat(SUN, 3), 2)
            d.paint(ring((0, 0), .8), flat(CINNABAR, 2), None)


SNOW = {"big": ["....5....", "..4.5.4..", ".4.454.4.", "...454...", "555535555", "...454...", ".4.454.4.", "..4.5.4..",
                "....5...."],
        "small": ["...5...", ".4.5.4.", "..454..", "5553555", "..454..", ".4.5.4.", "...5..."]}


def frostsoul(p, t):
    """Ten-thousand-year ice: clear blades with their own winter, hung with icicles."""
    sh = shaft(p, wood(DARKWOOD, seed=47) if t < 3 else bar(AZURE, 2.2, 1.0), -15, 9)
    grip(sh, wrap(LEATHER if t < 3 else WHITECORD), -13, -5)
    cap = STEEL if t < 3 else SILVER
    p.band(-4.5, cap, 5, 1)
    p.band(-15, cap, 4, 2)
    r = 14.5 + t * .6
    h = p.plate(name="ice")
    main = [(1, 9.6), (-6, 12.4), (-12, 9.4), (-r, 2.6)]
    # icicles first; they hang from the underside of the beak
    for i, u in enumerate((.24, .42, .6, .76)[: t - 1] if t > 1 else ()):
        x, y = curve_point(main, u)
        prism(h, (x, y), (x - .6, y - 10 + i * 1.1 + (i % 2) * 1.8), 2.6, ICE if i % 2 else SKY, (1, .5))
    h.paint(curve(main, [(0, 5), (.35, 6), (.75, 4), (1, .7)]),
            lambda f, X, Y, px: np.where((f.d < 1.05 * px)[..., None], pick(ICE, 4.6),
                                         pick(ICE if t >= 2 else SKY, 2.5 + f.t * 1.4
                                              + (hash2(np.floor((X - Y * .6) / 3), np.floor((Y + X * .5) / 4), 9) - .5) * 2.2)),
            (2.5, .5))
    prism(h, (-1, 9.6), (8.6 + t * .4, 6.4), 4.6, ICE, (2, .5))
    if t >= 2:
        prism(h, (0, 10), (7, 14.4), 3.2, SKY, (1.5, .5))
    if t >= 3:
        prism(h, (-1, 11), (-5, 18), 3.4, ICE, (1.5, .5))
        prism(h, (0, 11), (2.6, 19), 3.6, SKY, (2, .5), flip=True)
    if t >= 4:
        h.energy(curve([curve_point(main, v) for v in (.1, .3, .55, .8, .95)], 1.05), CYANSOUL, waves=1.5, lo=2, hi=5)
        g = p.plate(name="rear_spires")
        prism(g, (1, 9), (12.4, 10.6), 3, AZURE, (1, .5))
        prism(g, (-3, 11), (-11.4, 16.6), 3, AZURE, (1, .5))
    # the frozen heart: a snowflake on each flank
    p.band(5, cap, 5, 2)
    c = p.plate(name="claws")
    for s_ in (1, -1):
        c.paint(curve([(0, 4.6), (s_ * 3.4, 6), (s_ * 3.6, 9)], [(0, 2.4), (1, .9)]), solid(cap, 3), 3)
    if t >= 2:
        g = p.plate(name="heart_disc")
        g.paint(ring((0, 10), 3.7 if t < 3 else 4.6), solid(AZURE, 2.2, 1.0), 3)
        f = p.plate(at=(0, 10, 3.5), name="snowflake", twin=True)
        Sprite(SNOW["small" if t < 3 else "big"], CLOUD if t < 4 else CYANSOUL).place(f, thick=.5)
        if t >= 4:
            f.energy(ring((0, 0), 7), CYANSOUL, waves=3, lo=2.6, hi=5)
    p.diamond((0, 10), 1.8, 8 if t >= 2 else 6, cap, ICE if t < 3 else CYANSOUL, 1.2, glow=(2.6, 5) if t >= 3 else None)
    if t >= 4:
        s = p.plate(at=(0, -15.6, 0), name="pommel_ice")
        prism(s, (0, 0), (0, -4), 2.6, ICE, (1, .5))
    if t >= 5:          # its own snowfall
        for (x, y), R_, ph in (((-16.6, 13.4), 3.2, 0), ((13.6, 16), 3.2, .5), ((-8, 20.4), 2.2, .3), ((14.6, 3), 2.2, .75)):
            d = p.plate(at=(x, y, 0), rot=(0, 20, 0), name="snow", bob=(1.8, ph))
            Sprite(SNOW["big" if R_ > 3 else "small"], ICE).place(d, thick=.5)


def phoenix_flame(p, t):
    """The vermilion bird of the south: hooked golden bill, burning crest, and tail plumes that never turn to ash."""
    sh = shaft(p, bar(LACQUER, 2.8, 1.2) if t >= 2 else wood(DARKWOOD, seed=51), -15, 8)
    grip(sh, wrap(LEATHER if t < 3 else REDCORD), -13, -5)
    cap = BRONZE if t < 2 else GOLD
    p.band(-4.5, cap, 5, 1)
    spike_pommel(p, cap, -15, FIRE if t >= 4 else None)
    r = 14.5 + t * .5
    # wings of flame behind the neck
    n = t + 2
    w = p.plate(at=(1, 8.6, 1.2), rot=(0, -12, 0), name="wing", twin=True)
    for i in range(n):
        a = math.radians(-26 + 96 * i / (n - 1))
        L = 8.6 + i * .7 + t * .4
        ux, uy = math.cos(a), math.sin(a)
        stroke = curve([(0, 0), (ux * L * .55 + uy * 1.6, uy * L * .55 - ux * 1.6), (ux * L, uy * L)],
                       [(0, 2.4), (.5, 3.6), (1, .8)])
        if t >= 3 and i % 2 == 0:
            w.light(stroke, FIRE, .5, waves=1, lo=1, hi=4.6)
        else:
            w.paint(stroke, feather(CINNABAR, 3.0, tip=FIRE, tip_at=.6), 1.0)
    h = p.plate(name="phoenix")
    body = scales(CINNABAR if t > 1 else EMBER, 2.4, 3.2, 2.0)
    h.paint(curve([(0, 5), (2.4, 9.6), (-.6, 13.6), (-5, 12.6)], [(0, 4.2), (.4, 5), (.8, 4.6), (1, 4.4)]), body, (2.5, 2, 1))
    # the bill: thick, hooked, golden
    h.paint(curve([(-4.6, 12.8), (-9.6, 12), (-13, 8), (-r, 1.6)], [(0, 5), (.3, 4.6), (.65, 3.2), (1, .7)]),
            blade(cap, 1, 3.0, sheen=.8, edge_ramp=PALEGOLD), (2, .5))
    h.paint(curve([(-5, 10.6), (-9, 9.4), (-11.2, 6.6)], [(0, 1.1), (1, 1)]), flat(cap, 1), None)
    h.paint(ring((-4.4, 13.2), 3.1), lambda f, X, Y, px: pick(CINNABAR if t > 1 else EMBER, 3.4 + _edge_light(f, px) * 1.2), 2.5)
    h.paint(ring((-5.2, 13.2), 1.1), flat(FIRE, 4), None, z=.5)
    h.paint(ring((-5.4, 13.2), .5), flat(OBSIDIAN, 0), None)
    if t >= 2:          # burning crest
        k = p.plate(name="crest")
        for i, (a, L) in enumerate(((98, 5), (70, 7.4), (44, 8), (22, 7))[: t]):
            a = math.radians(a)
            x, y = -3.6 + i * 1.2, 15.2
            end = (x + math.cos(a) * L, min(22.4, y + math.sin(a) * L))
            s_ = curve([(x, y - 1), ((x + end[0]) / 2 - .6, (y + end[1]) / 2 + .6), end], [(0, 2.4), (.5, 2.4), (1, .8)])
            k.light(s_, FIRE, 1, waves=.9, lo=1.2, hi=4.8)
    if t >= 4:
        h.energy(curve([(-7, 12.4), (-12, 9), (-r + .8, 3.4)], 1.05), FIRE, waves=1.3, lo=2, hi=5)
    p.band(4.6, cap, 5, 2)
    if t >= 3:
        p.diamond((1, 8), 3, 7.4, cap, FIRE, 1.8, glow=(2.6, 5))
        # tail plumes with burning eyes trail down past the haft
        for i, (dx, L, yaw) in enumerate(((6, 13, 14), (9.4, 10.6, -10), (3.4, 16, 24))[: t - 2]):
            q = p.plate(at=(2, 5.6, 0), rot=(0, yaw, 0), name="tail_plume", twin=True)
            e = (dx, -L)
            q.paint(curve([(0, 0), (dx * .8, -L * .35), e], [(0, 1), (.7, 1.8), (1, 1)]), feather(CINNABAR, 3.2), .5)
            q.paint(curve([(e[0], e[1] + 2.6), (e[0], e[1] - 1.6)], [(0, 1.4), (.5, 4), (1, .8)]), solid(GOLD, 3.2), .5)
            q.light(ring((e[0], e[1] + .6), 1.1), FIRE, .5, waves=0, lo=2, hi=5)
    if t >= 5:          # embers rise from it
        for (x, y), ph in (((-12.4, 17), 0), ((-18, 11), .4), ((-7.6, 20.4), .7), ((14.6, 3), .25), ((-13, -2), .55)):
            d = p.plate(at=(x, y, 0), rot=(0, 18, 0), name="ember", bob=(2.2, ph))
            d.paint(curve([(0, -1.4), (.5, 0), (-.4, 2.4)], [(0, 2.4), (.4, 2.8), (1, .8)]), flame(FIRE, 2.3), 1)


def starsteel(p, t):
    """Plates of star metal that fell together and will not touch: gravity is a habit this pick has given up."""
    sh = shaft(p, bar(STARSTEEL, 2.4, 1.2, seg=7 if t >= 3 else 0), -15, 9)
    grip(sh, wrap(LEATHER if t < 3 else BLUECORD), -13, -5)
    cap = DARKSTEEL if t < 3 else SILVER
    p.band(-4.5, cap, 5, 1)
    p.box((-1.5, -17.6, -1.5), (1.5, -14.6, 1.5), STARSTEEL, (0, 45, 0), name="pommel")
    r = 15 + t * .5
    core = [(0, 10), (-7, 11), (-r + .6, 4)]
    h = p.plate(name="star_light")
    if t >= 2:
        h.light(curve(core, [(0, 1.1), (1, .8)]), CYANSOUL, .5, waves=2, lo=2, hi=5)
        h.light(curve([(0, 10), (5, 10.4), (9.6, 8)], 1.1), CYANSOUL, .5, waves=1.2, lo=2, hi=5)
    plates = [[(2.4, 6.6), (-3, 6.4), (-5, 13.4), (2.4, 13.6)], [(-4.6, 6.2), (-8.6, 5), (-11, 11.6), (-6.4, 13.4)],
              [(-10, 4.4), (-13, 2.4), (-14.8, 7.6), (-12.2, 10.6)], [(-14.2, 1.8), (-r - .4, -2), (-r - .2, 3), (-15.8, 5.6)]]
    back = [[(3.2, 6.8), (6.4, 6.6), (7.4, 12.6), (3.2, 13.4)], [(7.8, 6.4), (10.4, 5), (12.8 + t * .2, 8.6), (8.8, 11.6)]]
    if t == 1:          # still one piece
        plates = [[(2.4, 6.6), (-3, 6.4), (-9, 4.6), (-r, -.6), (-14.4, 6.4), (-11, 11), (-5, 13.4), (2.4, 13.6)]]
        back = [[(2, 6.8), (7, 6.4), (10, 5), (11, 8.6), (7.4, 12.2), (2, 13.4)]]

    def plate_(f, X, Y, px):
        v = 1.9 + _edge_light(f, px) * 1.8 + (((X * .8 - Y) % 11) < 2) * .9
        c = pick(STARSTEEL, v)
        return np.where(((f.d < 1.05 * px) & (f.ny < -.2))[..., None], pick(STARSTEEL, 5), c)
    b = p.plate(name="star_plates")
    for q in plates + back:
        b.paint(poly(q), plate_, (2.5, 1.5, .5))
    if t >= 3:          # constellations punched through the steel
        stars = [(-8, 9), (-12, 6), (5, 11), (10, 8)]
        for x, y in stars:
            b.energy(ring((x, y), .6), CYANSOUL, waves=0, lo=2.4, hi=5)
    c = p.plate(at=(0, 10, 2.8), name="star_core", twin=True)
    for k in range(4):   # a four-pointed star
        a = math.radians(90 * k)
        L = (4.8, 3.4)[k % 2] + (t >= 3) * .6
        c.paint(curve([(0, 0), (math.cos(a) * L, math.sin(a) * L)], [(0, 2.8), (1, .8)]), solid(cap, 3.4), .5)
    p.diamond((0, 10), 2.4, 7.2, cap, STARSTEEL if t == 1 else CYANSOUL, 1.8, glow=(2.4, 5) if t >= 2 else None)
    p.band(4.8, cap, 5, 2)
    if t >= 3:          # a spire hangs over the socket; two more plates join it at the fourth step
        k = p.plate(name="spire")
        for q in [[(-1.6, 14.4), (1.6, 14.4), (.4, 21), (-.4, 21)]] + ([[(-3, 14.6), (-6.4, 14.4), (-8.6, 18.6), (-4.4, 16.8)],
                 [(3, 14.6), (6, 14.2), (8, 18), (4.2, 16.6)]] if t >= 4 else []):
            k.paint(poly(q), plate_, (1.5, .5, .5))
    if t >= 4:          # an orbit, really around the head
        o = p.plate(at=(0, 10, 0), rot=(74, 0, 12), name="orbit")
        o.light(ring((0, 0), 9.4, 8.3), CYANSOUL, .5, waves=3, lo=1.6, hi=5)
    if t >= 5:
        o = p.plate(at=(0, 10, 0), rot=(66, 0, -22), name="orbit_outer")
        o.light(ring((0, 0), 12.4, 11.4), STARSTEEL, .5, waves=4, lo=2, hi=5)
        for (x, y), q, ph in (((-17.4, 11.4), 2, 0), ((-10, 18), 2.4, .35), ((9.4, 17.6), 2.2, .6), ((16.2, 5), 1.8, .85)):
            d = p.plate(at=(x, y, 0), rot=(0, 20, 0), name="star_fragment", bob=(2, ph))
            for a in (0, 90):
                aa = math.radians(a)
                d.paint(curve([(-math.cos(aa) * q * 1.4, -math.sin(aa) * q * 1.4), (math.cos(aa) * q * 1.4, math.sin(aa) * q * 1.4)],
                              [(0, .8), (.5, 2), (1, .8)]), flat(CYANSOUL, 4), .5)
