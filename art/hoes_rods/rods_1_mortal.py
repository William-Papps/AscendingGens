"""Mortal and adept rods: bamboo, peach wood, willow, jade, lotus, azure cloud, golden crane, violet qi, cinnabar.
Every rod has its own pole, its own reel and something of its own on the line."""
from kit import *


def spoked(p, c, R_, r, hub_r, spokes=6, name="reel", crank=True):
    """A wooden wheel reel with open spokes, line wound between its two rims."""
    x, y = c
    p.box((p.x_at(y) - .5, y - 1, -1), (x, y + 1, 1), r, name="reel_foot")
    d = p.plate(at=(x, y, 0), name=name)
    d.paint(ring((0, 0), R_, R_ - 1.1), solid(r, 3, 1.4), 2)
    for k in range(spokes // 2):
        ux, uy = towards(180 * k / (spokes // 2) + 15)
        d.paint(curve([(-ux * (R_ - .5), -uy * (R_ - .5)), (ux * (R_ - .5), uy * (R_ - .5))], 1), flat(r, 3), 1)
    d.paint(ring((0, 0), 1.3), solid(hub_r, 3.4), 2.5)
    if crank:
        p.box((x + R_ * .5, y - .6, 2), (x + R_ * .5 + 1.2, y + .6, 4), hub_r, name="reel_crank", base=3.4)
    return d


def bamboo(p, t):
    """A cut cane, a cork and a bent pin; later the cane remembers that it is alive."""
    cane = DRYBAMBOO if t == 1 else BAMBOO
    pts = [(0, -21), (0, -6), (.7, 9), (4, 20)]
    pl, cap = rod(p, "bamboo", t, pts, w=((0, 3.2), (.5, 2.8), (.8, 2), (1, 1.2)), grip_y=(-19, -10) if t >= 2 else None)
    for y in (-6, 1, 8, 14):
        p.band(y, cane, 3.6 if y < 5 else 3, 1, x=p.x_at(y), name="node", base=3.6)
    cord = TWINE if t < 5 else REDCORD
    pl.paint(curve([(p.x_at(18.4), 18.4), p.tip], 2.2), wrap(cord, 2), 1)        # the line is whipped to the tip
    if t == 2:
        p.box((1, -5, -2.5), (5, -1, 2.5), DRYBAMBOO, name="spool", base=2.8)
        p.box((1.8, -5.6, -1.6), (4.2, -.4, 1.6), TWINE, name="spool_line", base=3.6)
    elif t >= 3:
        spoked(p, (5.4, -3), 3.8 + (t >= 4) * .4, DRYBAMBOO if t < 5 else BAMBOO, GOLD if t >= 4 else IRON)
    if t >= 2:
        for y in (5, 12.4):
            guide(p, (p.x_at(y) + .8, y), cord)
    if t >= 3:
        f = p.plate(at=(p.x_at(8) - 1, 8.4, 0), rot=(0, 24, 0), name="leaves", twin=True)
        for a, n in ((150, 8), (110, 7), (192, 7))[: 1 + (t >= 3) + (t >= 4)]:
            leaf(f, (0, 0), n, a, LEAF if a == 150 else BAMBOO, 3)
    if t >= 4:
        s = p.plate(at=(p.x_at(1) - 1, 1.4, 0), rot=(0, 18, 0), name="low_leaves", twin=True)
        leaf(s, (0, 0), 7, 160, LEAF, 3)
        leaf(s, (0, 0), 6, 205, BAMBOO, 3)
        pl.energy(curve([(0, -5), (.3, 4), (1, 10), (3, 17)], 1.0), SPIRIT, waves=2, lo=1, hi=4.4)
    if t >= 5:
        g = p.plate(at=(p.x_at(15), 15, 0), rot=(0, 20, 0), name="shoot", twin=True)
        leaf(g, (0, 0), 8, 125, SPIRIT, 2.6)
        leaf(g, (0, 0), 7, 165, LEAF, 2.6)
        drift_leaves(p, ((-8, 15, 200), (12.4, 4, 20), (-7, -3, 235)), 4.2, (SPIRIT,), 2.2)
    q = hang(p, 12, TWINE if t < 3 else WHITECORD)
    q.paint(curve([(0, -5), (0, -9.4)], [(0, 1.2), (.4, 2.9), (1, 1)]), lambda f, X, Y, px: np.where(
        (f.t < .5)[..., None], pick(CINNABAR, 3.2 + f.s * .8), pick(PAPER, 3.6 + f.s * .6)), 1)          # cork float
    hook(q, -11, IRON if t < 3 else STEEL)


def peach_blossom(p, t):
    """A crooked branch that was never straightened: it forks, and it flowers."""
    pts = [(.6, -21), (-.8, -12), (.8, -3), (-.8, 6), (1.4, 13), (4.6, 20)]
    pl, cap = rod(p, "peach_blossom", t, pts)
    for (a, b, c), w in (((-.8, 5, 0), 2), ((1, 12, 0), 1.6)):
        pl.paint(curve([(a, b), (a - 2.6, b + 2.4), (a - 3.4, b + 5.4)], [(0, w), (1, .9)]), wood(OAK, seed=3), 1)
    pl.paint(curve([(0, -5), (2.6, -3.4), (3.4, -1.4)], [(0, 1.8), (1, 1)]), wood(OAK, seed=2), 1)
    c = (5.6, -3.4)
    if t == 1:
        spoked(p, c, 3.2, OAK, IRON, 4)
    else:
        reel(p, c, 3.4 + t * .2, cap, lambda f, X, Y, px: pick(OAK, 3.4 - (np.floor(np.hypot(X, Y) * 1.1) % 2) * 1.2), crank=True)
        blossom(p, c, "big", z=3)
    for y in (3.6, 11)[: 1 + (t >= 2)]:
        guide(p, (p.x_at(y) + .8, y), cap)
    blooms = (((-4.2, 11), "small", 1), ((-2.4, 17.6), "small", 1), ((-1, 5.4), "big", 1.5), ((2.4, 14.4), "small", 1.2), ((-3.4, 2), "small", 1))
    for k, (at, size, z) in enumerate(blooms[: (1, 2, 3, 4, 5)[t - 1]]):
        blossom(p, at, size, z=z, tilt=(0, 0, k * 17 % 40), name="bloom")
    if t >= 4:
        pl.energy(curve([(p.x_at(y), y) for y in (-7, -1, 6, 13, 18.6)], 1.0), FOXFIRE, waves=1.8, lo=1.4, hi=4.8)
    if t >= 5:
        k = p.plate(name="crown_twig")
        k.paint(curve([(3.4, 17), (2.6, 20), (4, 22.4)], [(0, 1.6), (1, 1)]), wood(OAK, 3), .5)
        blossom(p, (2, 21), z=0, twin=False, thick=1, name="crown_blossom")
        drift_leaves(p, ((-9, 18, 160), (12, 3, 40), (-9, 7, 220), (-8, -5, 300)), 3, (BLOSSOM,), name="petal", yaw=25)
    q = hang(p, 12, REDCORD if t >= 3 else TWINE)
    Sprite(BLOOM["big" if t >= 3 else "small"], BLOSSOM, {"g": (GOLD, 4)}).place(q, at=(0, -8), thick=1)
    hook(q, -11, GOLD if t >= 3 else IRON)


def willow(p, t):
    """One long withy, bent over the water by its own leaves."""
    pts = [(1, -21), (-.8, -11), (-.6, 0), (1.4, 10), (6, 17), (12, 18), (16, 13)]
    withy = OAK if t < 4 else BAMBOO
    p.x_at = None
    pl, cap = rod(p, "willow", t, pts, w=((0, 3.2), (.5, 2.4), (.8, 1.8), (1, 1.1)), paint=wood(withy, seed=12), grip_y=None)
    ix = {-20: .8, -14: -.3, -8: -.8, -3: -.7, 3: -.1, 9: 1.1}
    p.x_at = lambda y: float(np.interp(y, list(ix), list(ix.values())))
    pl.paint(curve([(.6, -19), (-.4, -14), (-.8, -8)], 4), wrap(LEATHER), round_(2))
    p.band(-7.6, cap, 5, 1, x=-.8)
    c = (4.8, -3)
    if t < 3:
        spoked(p, c, 3.2 + t * .2, OAK, cap, 4 + t * 2 - 2)
    else:
        reel(p, c, 4, cap, lambda f, X, Y, px: pick(LEAF, 3 + _edge_light(f, px) - (np.abs(f.s) < .3) * 1.2), hub=SPIRIT if t >= 4 else LEAF,
             glow=(2.6, 5) if t >= 4 else None)
    for y in (2.6, 8.6)[: 1 + (t >= 2)]:
        guide(p, (p.x_at(y) + .8, y), cap)
    drops = (((10, 18.4), 10, 1), ((6.4, 17.2), 12, -1), ((3, 13.4), 10, 1), ((13.4, 17), 8, -1), ((1.2, 9.6), 9, 1), ((8.2, 18), 14, 1))
    for i, ((x, y), n, s) in enumerate(drops[: (1, 2, 3, 5, 6)[t - 1]]):
        f = p.plate(at=(x, y, 0), rot=(0, (12, -22, 26, 8, -14, 30)[i], 0), name="frond", twin=True)
        line = [(0, 0), (-1.2, -n * .4), (-2.4, -n)]
        for j in range(n // 2):
            leaf(f, curve_point(line, .18 + .8 * j / (n // 2)), 2.8, 250 if j % 2 else 300, LEAF if i % 2 else BAMBOO, 1.6)
        f.paint(curve(line, 1), flat(LEAF, 2), .5)
    if t >= 4:
        pl.energy(curve([(-.7, -5), (0, 4), (3, 13), (8, 17.8), (14, 16.4)], 1.0), SPIRIT, waves=2, lo=1.4, hi=5)
    if t >= 5:
        drift_leaves(p, ((-7, 14, 200), (13, -9, 230), (-8, 2, 150), (-3, 20, 20)), 4, (SPIRIT,), 1.8)
    q = hang(p, 11, WHITECORD if t >= 3 else TWINE)
    leaf(q, (0, -4.4), 4.6, 268, SPIRIT if t >= 4 else LEAF, 3, 1)
    hook(q, -9, cap)


def ruyi(pl, c, r, s=1.0, ang=0.0, outline=GOLD):
    """The ruyi cloud: three lobes with a scroll in each."""
    for k, (d, a, q) in enumerate(((2.4, 150, 2.1), (2.4, 30, 2.1), (2, 90, 2.4))):
        ux, uy = towards(a + ang)
        o = (c[0] + ux * d * s, c[1] + uy * d * s)
        pl.paint(ring(o, q * s + .5), solid(outline, 3.2, 1.2), 1)
        pl.paint(ring(o, q * s - .4), lambda f, X, Y, px: pick(r, 3.2 + _edge_light(f, px) * 1.3), 1.5)
    pl.paint(ring(c, 1.1), flat(outline, 4), 2)


def jade(p, t):
    """The scholar's sceptre that went fishing: a dark pole, a ruyi head of jade, a bi disc for a reel."""
    pts = [(0, -21), (0, -4), (.4, 8), (2.6, 18)]
    pl, cap = rod(p, "jade", t, pts, tip=(4.6, 16.6))
    for y in (0, 7, 13)[: 1 + (t >= 2) + (t >= 4)]:
        p.band(y, cap, 3.4 if y < 5 else 3, 1.2, x=p.x_at(y))
    if t >= 2:          # a jade sleeve above the reel
        pl.paint(curve([(0, 1), (.2, 6)], 3), bar(JADE, 3.2, 1.2), 2)
    h = p.plate(name="ruyi_head")
    if t == 1:
        h.paint(ring((2.6, 18.4), 2.2), lambda f, X, Y, px: pick(JADE, 3.2 + _edge_light(f, px) * 1.3), 1.5)
    else:
        ruyi(h, (2.6, 18), PALEJADE if t >= 3 else JADE, .8 + t * .08, -18, cap)
    d = p.plate(name="tip_ring")
    d.paint(ring((4.6, 16.4), 1.3, .5), flat(cap, 4), .5)
    c = (6.2, -3)
    R_ = 3.6 + t * .2
    p.box((-.5, -4, -1), (c[0] - 1.6, -2, 1), cap, name="reel_foot")
    b = p.plate(at=(*c, 0), name="bi_disc")
    b.paint(ring((0, 0), R_, 1.3), blade(JADE if t < 3 else PALEJADE, 0, base=3, grad=0, bevel=1.4), 2)
    if t >= 3:
        for a in range(0, 360, 60):
            ux, uy = towards(a)
            b.paint(ring((ux * R_ * .66, uy * R_ * .66), .6), flat(JADE, 2), None)
    p.diamond(c, 1.5, 5.4, cap, SPIRIT if t >= 4 else None, 1.1, gem_out=.5)
    p.box((c[0] + 2, c[1] - .6, 2), (c[0] + 3.2, c[1] + .6, 4), cap, name="reel_crank")
    for y in (4, 11):
        guide(p, (p.x_at(y) + .9, y), cap)
    if t >= 4:
        pl.energy(curve([(p.x_at(y), y) for y in (8, 11, 14, 16)], 1.0), SPIRIT, waves=1.2, lo=1.5)
        h.energy(ring((2.6, 18), 1.1), SPIRIT, waves=0, lo=2.4, hi=5)
        tassel(p, (-1.6, 1, 0), 8, JADE, GOLD, -10)
    if t >= 5:
        shard(p, (-7, 15), 7, 3.1, 110, PALEJADE, bob=(1.8, 0))
        shard(p, (-7.6, 3), 6, 3.1, 70, PALEJADE, bob=(1.8, .5))
        shard(p, (13.4, 3), 6, 3.1, 80, SPIRIT, bob=(1.8, .25))
    q = hang(p, 11, WHITECORD)
    q.paint(ring((0, -6.6), 2, .7), blade(PALEJADE, 0, 3, grad=0), 1)
    if t >= 3:
        q.paint(curve([(0, -8.6), (0, -11.6)], [(0, 2), (1, 2.4)]), lambda f, X, Y, px: pick(JADE, 3.4 - f.t - (np.round(X) % 2)), .5)
    else:
        hook(q, -9, cap)


def lotus(p, t):
    """A lotus stem with the bloom still on it, nodding over the pond; the reel is the seed pod."""
    pts = [(0, -21), (0, -5), (.4, 9), (3, 16.4), (7.4, 18.4)]
    pl, cap = rod(p, "lotus", t, pts, tip=(11, 16), w=((0, 3), (.5, 2.4), (1, 1.6)))
    rose = ROSE if t >= 3 else LOTUS
    b = p.plate(name="bloom")
    n = (3, 3, 5, 5, 7)[t - 1]
    for i in sorted(range(n), key=lambda i: -abs(i - (n - 1) / 2)):
        a = -34 + (i - (n - 1) / 2) * (116 / (n - 1) if n > 3 else 34)
        L = 7.4 + t * .25 - abs(i - (n - 1) / 2) * .5
        ux, uy = towards(a)
        b.paint(curve([(7, 18.2), (7 + ux * L * .5, 18.2 + uy * L * .5), (min(22, 7 + ux * L), 18.2 + uy * L)], [(0, 2), (.5, 4.2), (1, .9)]),
                petal(LOTUS, 1, rose), (1.5 if i % 2 else 2, .5))
    b.paint(ring((6.6, 18.2), 2), lambda f, X, Y, px: pick(LEAF, 3 + _edge_light(f, px)), 2)
    if t >= 4:
        b.light(ring((8.6, 17), 1.2), FOXFIRE, 2.5, waves=0, lo=3, hi=5)
    c, R_ = (5.8, -3), 3.6 + t * .2
    # the reel: a lily pad behind a seed pod
    reel(p, c, R_, LEAF, lambda f, X, Y, px: pick(LEAF, 3 + (np.abs(((np.degrees(np.arctan2(Y, X)) % 45) - 22) / 22) > .75) * 1.2), foot=cap)
    s = p.plate(at=(*c, 2), name="seed_pod", twin=True)
    s.paint(ring((0, 0), 2), lambda f, X, Y, px: pick(GOLD if t >= 2 else SUN, 3 + _edge_light(f, px)), .5)
    for x, y in ((0, 0), (-1.1, .6), (1.1, .6), (0, -1.2)):
        s.paint(ring((x, y), .5), flat(GOLD, 1), None)
    g = p.plate(name="leaf_guard")          # a pad cups the hand
    g.paint(curve([(-4.6, -5.6), (0, -7), (4, -5.8)], [(0, 1), (.5, 2.6), (1, 1)]), solid(LEAF, 3.2), 2.5)
    for y in (3.4, 10):
        guide(p, (p.x_at(y) + .8, y), cap)
    if t >= 2:          # a second leaf and a bud on their own stalks
        k = p.plate(name="stalks")
        k.paint(curve([(0, 4), (-3, 7), (-4.6, 10.4)], 1), flat(LEAF, 3), .5)
        k.paint(ring((-6, 11.4), 2.8 + t * .2, sy=.55), lambda f, X, Y, px: pick(LEAF, 3.2 + _edge_light(f, px) * 1.2), 1)
    if t >= 3:
        k.paint(curve([(.4, 9), (-1.6, 13), (-2, 16)], 1), flat(LEAF, 3), .5)
        k.paint(curve([(-2, 15.4), (-2.4, 18), (-1.6, 20.4)], [(0, 1.4), (.45, 3.2), (1, .8)]), petal(LOTUS, 1, ROSE), 1.5)
    if t >= 4:
        pl.energy(curve([(0, -6), (0, 2), (.5, 9), (3, 16)], 1.0), FOXFIRE, waves=1.8, lo=1.6, hi=5)
        tassel(p, (-1.8, -1, 0), 8, ROSE, GOLD, -12)
    if t >= 5:
        drift_leaves(p, ((-9, 17, 140), (13.6, -9, 40), (-9, 4, 200), (-8, -6, 330)), 4.5, (LOTUS, ROSE), name="petal", yaw=22)
    q = hang(p, 12, WHITECORD)
    q.paint(curve([(0, -4.6), (0, -9.6)], [(0, 1), (.5, 3.6), (1, .8)]), petal(LOTUS, 1, rose), 1.5)
    hook(q, -10, cap)


def azure_cloud(p, t):
    """The pole ends in a cloud that has not decided where to go: a white volute curling back over the line."""
    pts = [(0, -21), (0, -4), (0, 8), (.6, 13)]
    pl, cap = rod(p, "azure_cloud", t, pts, tip=(10.6, 13.4), w=((0, 3), (.5, 2.6), (1, 2.2)))

    def cloud(f, X, Y, px):
        return pick(CLOUD, 3.9 - f.s * .6 + _edge_light(f, px) * .8)
    k = p.plate(name="volute")
    spiral = [(.4, 9), (.4, 14), (3, 19), (7.6, 20), (10.6, 16.6), (9.4, 13), (6, 12.6), (4.8, 15.2), (6.6, 16.6)]
    k.paint(curve(spiral, [(0, 2.2), (.35, 3 + t * .12), (.75, 2.2), (1, 1.4)]), cloud, (1.5, 1))
    k.paint(curve([(.6, 11), (1, 15), (3.6, 18.6), (7.6, 19.4)], 1.0), flat(SKY, 3), None)
    if t >= 2:
        for c_, q in (((-.8, 14.6), 2), ((-1.8, 11.6), 1.6), ((1.2, 17.8), 1.9))[: 1 + (t >= 3) + (t >= 4)]:
            k.paint(ring(c_, q), cloud, 1)
    c, R_ = (5.8, -3), 3.8 + t * .2
    reel(p, c, R_, SKY, cloud, foot=cap, th=2)
    s = p.plate(at=(*c, 0), name="reel_scroll")
    s.paint(curl((0, 0), R_ - 1.4, 160, 1.2, 1.1, 1, -1), flat(SKY, 2), 2.25)
    p.diamond(c, 1.6, 5.6, cap, SKY if t < 3 else WATER, 1.1, glow=(2.6, 5) if t >= 3 else None, gem_out=.5)
    for y in (3.4, 8.4):
        guide(p, (p.x_at(y) + .8, y), cap)
    if t >= 2:          # a cloud bank guards the hand
        g = p.plate(name="cloud_guard")
        g.paint(curve([(-5, -5.6), (0, -6.4), (4, -6)], [(0, 1.4), (.5, 3), (1, 1.4)]), cloud, 2.5)
        g.paint(ring((-3, -4.6), 1.9), cloud, 2)
    if t >= 3:
        s = p.plate(at=(-1, 3, 0), rot=(0, 12, 0), name="streamer", twin=True)
        s.paint(curve([(0, 0), (-4, 1), (-5, -3), (-8, -4.4)], [(0, 1.6), (.5, 2.4), (1, 1)]), blade(SKY, None, base=3.4), .5)
    if t >= 4:
        pl.energy(curve([(0, -5), (0, 2), (0, 9)], 1.0), WATER, waves=1.4, lo=2, hi=5)
        k.energy(curve([(.4, 11), (1, 15), (3.6, 18.6), (7.6, 19.4), (10, 16.6)], 1.05), WATER, waves=1.6, lo=2, hi=5)
    if t >= 5:
        drift(p, ((-8.6, 17, 0), (13.6, -9.6, 0), (-9, 5, 0)), lambda d, i: cloudlet(d), name="cloudlet", yaw=0)
    q = hang(p, 12, WHITECORD)
    q.paint(curve([(0, -4.4), (0, -8.6)], [(0, 1), (.7, 3.4), (1, 2)]), lambda f, X, Y, px: pick(WATER if t >= 3 else SKY, 2.6 + f.s * .9 + f.t), 1.5)
    hook(q, -9, cap)


def golden_crane(p, t):
    """The better fisher of the two: a crane whose bill has already caught the line."""
    pts = [(0, -21), (0, -4), (-.4, 6)]
    plume = CLOUD if t > 1 else BRONZE
    pl, cap = rod(p, "golden_crane", t, pts, tip=(14.6, 13), w=((0, 3), (1, 3)), grip_y=(-19, -8))
    h = p.plate(name="crane")
    h.paint(curve([(-.4, 3), (-2, 9), (1, 13.6), (-.4, 17.4), (4.6, 18.6)], [(0, 3.2), (.4, 2.8), (1, 2.8)]),
            lambda f, X, Y, px: pick(plume, 3.8 + f.s * .8 - (f.t < .12) * 1.4), (1.5, 1.5))
    if t >= 2:
        h.paint(curve([(.4, 14), (-.4, 17), (2, 18.4)], 2.8), lambda f, X, Y, px: pick(OBSIDIAN, 2.4 + f.s), None)
    h.paint(curve([(5.6, 18), (10, 16.6), (14.8, 12.8)], [(0, 2.6), (.4, 2), (1, 1)]), blade(cap, -1, 3.1, sheen=.8, edge_ramp=PALEGOLD), (1.5, .5))
    h.paint(curve([(7, 17.2), (12, 14.8)], 1.0), flat(cap, 1), None)
    h.paint(ring((5, 18.4), 2.6), lambda f, X, Y, px: pick(plume, 4 + _edge_light(f, px)), 1.5)
    if t >= 2:
        h.paint(curve([(3.6, 20.4), (6.6, 20.2)], 1.9), solid(CINNABAR, 3.4), 1.5)
    h.paint(ring((5.8, 18.6), .6), flat(OBSIDIAN if t < 4 else CINNABAR, 0 if t < 4 else 4), None, z=.5)
    n = (2, 3, 4, 5, 6)[t - 1]
    w = p.plate(at=(-1, 1, 1), rot=(0, 13, 0), name="wing", twin=True)          # the wing folds back along the arm
    for i in range(n):
        a = 214 - i * 104 / max(1, n - 1)
        L = 7 + i * .7 + t * .25
        ux, uy = towards(a)
        w.paint(curve([(0, 0), (ux * L * .55 - .4, uy * L * .55 + 1), (ux * L, uy * L)], [(0, 2.2), (.5, 3.2), (1, 1.2)]),
                feather(plume, 3.6, tip=OBSIDIAN if t >= 2 else None, tip_at=.74), 1.0 if i % 2 else .5)
    c = (6, -3)
    reel(p, c, 3.6 + t * .2, cap, solid(CINNABAR if t >= 2 else EBONY, 3, 1.2), hub=None if t < 4 else SUN, glow=(2.6, 5) if t >= 4 else None)
    if t in (2, 3):
        p.diamond(c, 1.6, 5.6, cap)
    for y in (4, 11):
        guide(p, (p.x_at(y) + 1 + (y > 5) * .8, y), cap)
    if t >= 3:
        tassel(p, (1.8, -8, 0), 7, REDCORD, GOLD, 10)
    if t >= 4:
        h.energy(curve([(7, 17.4), (10.4, 15.8), (14, 13)], 1.05), SUN, waves=1.1, lo=2, hi=5)
    if t >= 5:
        k = p.plate(name="crest")
        for a, L in ((128, 6), (152, 7), (176, 6.6)):
            ux, uy = towards(a)
            k.paint(curve([(3.4, 19.4), (3.4 + ux * L * .5, min(22, 20.4 + uy * L * .5)), (3.4 + ux * L, min(22.6, 19.4 + uy * L))], [(0, 1), (.7, 1.8), (1, 1)]),
                    feather(GOLD, 3.6, tip=CINNABAR, tip_at=.75), 1)
        drift_leaves(p, ((-10, 14, 200), (14, -9.4, 160), (-11, -4, 60)), 5, (PALEGOLD, CLOUD), name="down", yaw=25)
    q = hang(p, 12, WHITECORD)
    Sprite(["...55....", "5.545444.", "45444434g", "5.344444.", "...43...."], PALEGOLD if t < 3 else SUN, {"g": (OBSIDIAN, 1)}).place(q, at=(0, -7), thick=1)
    hook(q, -9.4, cap)


def violet_qi(p, t):
    """An iron-dark pole that a vein of amethyst has been growing through for a thousand years."""
    pts = [(0, -21), (0, -4), (.6, 8), (3.4, 18)]
    pl, cap = rod(p, "violet_qi", t, pts, tip=(4.6, 18))
    g = p.plate(name="vein")
    spec = [((.6, 8), (-4, 12.4), 2.8), ((0, 0), (-4.6, 3.4), 3), ((1.4, 12), (-1.6, 17.6), 2.6), ((.2, 4), (-5, 7), 2.6), ((1, 10), (5.4, 12.6), 2.2),
            ((0, -2), (-5.4, -2), 2.6), ((.4, 6), (4.6, 8.4), 2.2)]
    for i, (a, b, w) in enumerate(spec[: 1 + t + (t >= 4)]):
        prism(g, a, b, w, VIOLET if i % 2 else AMETHYST, (1 + .5 * (i % 2), .5), flip=bool(i % 2))
    h = p.plate(name="tip_crystal")
    prism(h, (2.6, 14.6), (5, 22.6), 3 + t * .12, AMETHYST if t < 4 else COSMIC, (1.5, .5), glow=(2, 5) if t >= 4 else None)
    if t >= 3:
        prism(h, (2.4, 15), (.2, 20.6), 2.4, VIOLET, (1, .5))
    c, R_ = (5.8, -3), 4 + t * .2
    p.box((0, -4, -1), (c[0], -2, 1), cap, name="reel_foot")
    d = p.plate(at=(*c, 0), name="reel")          # a hexagonal slice of the crystal
    hexa = [(R_ * math.cos(math.radians(a)), R_ * math.sin(math.radians(a))) for a in range(0, 360, 60)]

    def facets(f, X, Y, px):
        k = np.floor((np.degrees(np.arctan2(Y, X)) % 360) / 60)
        v = 3 + np.array([-.2, .9, 1.4, .6, -.9, -1.2])[np.clip(k.astype(int), 0, 5)]
        return pick(AMETHYST, np.where(f.d < px * .95, v + 1, np.where(np.hypot(X, Y) < 1.6, 5, v)))
    d.paint(poly(hexa), facets, (2, 2, .5, 1))
    p.diamond(c, 1.6, 5.4, cap, COSMIC if t >= 3 else VIOLET, 1.1, glow=(2.6, 5) if t >= 3 else None, gem_out=.5)
    p.box((c[0] + 2, c[1] - .6, 2), (c[0] + 3.2, c[1] + .6, 4), cap, name="reel_crank")
    k = p.plate(name="claws")
    for s_ in (1, -1):
        k.paint(curve([(0, -7.4), (s_ * 2.6, -6), (s_ * 2.4, -3.6)], [(0, 2), (1, .9)]), solid(cap, 3), 2.5)
    for y in (3.4, 11):
        guide(p, (p.x_at(y) + .9, y), cap)
    if t >= 4:
        pl.energy(curve([(0, -5), (.1, 2), (.7, 9), (2.4, 15)], 1.0), COSMIC, waves=1.8, lo=1.4, hi=5)
    if t >= 5:
        for c_, a, L, ph in (((-8, 17), 60, 7, 0), ((-9, 9), 120, 6, .4), ((14, 3), 100, 6, .7), ((-8, -4), 80, 5, .2)):
            shard(p, c_, L, 3.1, a, COSMIC if ph in (.4, .2) else AMETHYST, bob=(2, ph), rot=(0, 20))
    q = hang(p, 12, WHITECORD)
    prism(q, (0, -4.4), (0, -10), 3, COSMIC if t >= 3 else AMETHYST, (1, .5))
    hook(q, -10, cap)


def cinnabar(p, t):
    """The elixir master's rod: black and vermilion lacquer, a gourd of line at the hand, a flame for a tip."""
    pts = [(0, -21), (0, -4), (.5, 8), (3, 17)]
    pl, cap = rod(p, "cinnabar", t, pts, tip=(6.6, 16.6))
    pl.paint(curve([(.1, 1), (.5, 8), (1.6, 13)], [(0, 2.8), (1, 2)]), bar(CINNABAR, 3, 1.2, seg=4 if t >= 2 else 0), None)
    h = p.plate(name="flame_tip")
    h.paint(curve([(2.4, 14.6), (3, 18.6), (7, 20), (8.4, 17)], [(0, 2.4), (.5, 3 + t * .1), (1, 1)]), blade(CINNABAR, -1, 3, edge_ramp=STEEL), (1, .5))
    for a, b, c_ in (((2.6, 16), (.4, 18.4), (1.4, 21.6)), ((4, 19), (4.8, 21), (7, 22.6)), ((2.2, 14), (-1, 15.4), (-1.4, 18)))[: t - 1]:
        h.paint(curve([a, b, c_], [(0, 2.4), (.5, 2), (1, .8)]), blade(CINNABAR, 1), (1, .5))
    # the gourd: two bulbs, a stopper, a sash
    c = (5, -3.6)
    p.box((0, -4.6, -1), (c[0], -2.6, 1), cap, name="reel_foot")
    g = p.plate(at=(*c, 0), name="gourd")
    skin = BRONZE if t == 1 else CINNABAR

    def round_paint(f, X, Y, px):
        return pick(skin, 3.1 + (f.nx * LIGHT[0] + f.ny * LIGHT[1]) * f.s * 1.5)
    g.paint(ring((0, -1), 3.4 + t * .1), round_paint, lambda f, px: np.where(f.s < .55, 3.5, np.where(f.s < .85, 2.5, 1.5)))
    g.paint(ring((.4, 3), 2.2), round_paint, lambda f, px: np.where(f.s < .6, 2, 1))
    g.paint(curve([(.6, 4.8), (1, 6.6)], 1.4), solid(cap, 3.4), 1)
    g.paint(curve([(-1.8, 1.4), (2.4, 1.4)], 1.1), flat(REDCORD if t == 1 else GOLD, 3), 2.5)
    if t >= 2:
        p.diamond((c[0], c[1] - 1), 2, 7.4, cap, FIRE if t >= 3 else None, 1.4, glow=(2.6, 5), gem_out=.4)
    p.band(-.2, cap, 4, 1.2)
    for y in (4, 11):
        guide(p, (p.x_at(y) + .9, y), cap)
    if t >= 3:
        talisman(p, (-1.8, 4, 0), 8, -10, REDCORD)
    if t >= 4:
        pl.energy(curve([(p.x_at(y), y) for y in (1, 6, 11, 15)], 1.0), FIRE, waves=1.6, lo=1.4, hi=5)
        f = p.plate(name="living_flame")
        for b, e, w in (((3, 19), (2.4, 23), 2.2), ((5.6, 20), (8.6, 22.6), 2)):
            f.light(curve([(3.4, 17), b, e], [(0, 2.4), (.5, w), (1, .8)]), FIRE, (1, .5), waves=.9, lo=1.6, hi=5)
        talisman(p, (1.8, -8, 0), 6, 8, REDCORD)
    if t >= 5:
        for c_, ph in (((-6, 17), 0), ((14, 6), .4), ((-7, 2), .7), ((13, -4), .2)):
            p.gem((c_[0], c_[1], 0), 2, FIRE, name="ember", bob=(2.2, ph))
        s = p.plate(name="gourd_smoke")
        s.light(curve([(6, 3), (8, 5.4), (6.6, 8), (8.4, 10.4)], [(0, 1.2), (.5, 2), (1, .8)]), FIRE, .5, waves=1.2, lo=1, hi=4.6)
    q = hang(p, 12, REDCORD if t >= 2 else TWINE)
    q.paint(ring((0, -7), 1.9), lambda f, X, Y, px: pick(FIRE if t >= 3 else CINNABAR, 3.6 + _edge_light(f, px) * 1.4), 1.5)
    hook(q, -9, cap)
