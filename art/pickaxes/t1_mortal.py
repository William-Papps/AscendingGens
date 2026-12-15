"""Mortal tools: bamboo, peach wood, willow, carved jade. Honest materials, restrained shapes."""
from parts import *


def bamboo(p, t):
    """A forged pick head lashed into a split cane. The cane sprouts as the owner's qi wakes."""
    cane = DRYBAMBOO if t == 1 else BAMBOO
    sh = shaft(p, bar(cane, 3.0, 1.2, seg=6), -15, 14, w=3, pts=[(0, -15), (0, 14)])
    for k, y in enumerate((-9, -3, 3)):
        p.band(y - .5, cane, 4, 1, name="node", base=3.6)
    if t >= 2:
        grip(sh, wrap(TWINE, 3), -14, -10)
    p.band(-15, cane, 4, 1.5, name="foot", base=2.6)
    metal = IRON if t < 3 else STEEL
    h = p.plate()
    r = 10.5 + t * .6
    beak = curve([(1, 9.6), (-5, 10.6), (-r, 5.8)], [(0, 3.6), (.4, 4.0 + t * .15), (.85, 2.2), (1, .7)])
    tail = curve([(-1, 9.6), (-4.5, 9.9), (-(6.2 + t * .5), 8.4)], [(0, 3.6), (.6, 3.2), (1, 1.4 if t < 3 else .7)])
    h.paint(mirror(tail), blade(metal, 1, sheen=.7), (2, 1))
    h.paint(beak, blade(metal, 1, sheen=.7), (2, .5))
    if t >= 4:          # a jade vein let into the steel
        h.energy(curve([(-2.5, 10), (-6, 10), (-r + 2.2, 7.2)], 1.05), SPIRIT, waves=1.2, lo=1, hi=4)
    if t >= 2:          # split-cane cheeks clamp the head
        for s in (1, -1):
            h.paint(curve([(s * 2.6, 7), (s * 2.6, 12)], 1.1), bar(cane, 3.2, .6), 2.5)
    # the lashing: two turns of cord crossing over the head
    cord = TWINE if t < 5 else REDCORD
    p.box((-2.5, 7.2, -2.5), (2.5, 8.7, 2.5), cord, name="lashing")
    p.box((-2.5, 10.6, -2.5), (2.5, 12.1, 2.5), cord, name="lashing")
    c = p.plate(at=(0, 0, 2.5), name="lashing_cross", twin=True)
    c.paint(curve([(-2, 8), (2, 11)], 1.1), flat(cord, 4), .5)
    c.paint(curve([(2, 8), (-2, 11)], 1.1), flat(cord, 3), .5)
    if t >= 3:
        f = p.plate(at=(1.5, 12.5, 0), rot=(0, 24, 0), name="leaves", twin=True)
        for a, n in ((30, 9), (74, 8), (-6, 7))[: 2 + (t >= 4)]:
            leaf(f, (0, 0), n, a, LEAF if a == 30 else BAMBOO, 3)
    if t >= 4:
        s = p.plate(at=(-1.5, 2.4, 0), rot=(0, 18, 0), name="low_leaves", twin=True)
        leaf(s, (0, 0), 8, 205, LEAF, 3)
        leaf(s, (0, 0), 6, 150, BAMBOO, 3)
    if t >= 5:          # the cane has put out a shoot; dew-lit leaves drift round it
        g = p.plate(name="shoot")
        g.paint(curve([(0, 14), (-.6, 17), (-.2, 20.5)], [(0, 2.8), (.5, 2.4), (1, .6)]),
                lambda f, X, Y, px: pick(SPIRIT, 1.6 + f.t * 2.2 + f.s * .8), 1.0)
        leaf(g, (0, 14), 8, 128, LEAF, 3)
        for c_, a, ph in (((-9, 15), 200, 0), ((8.5, 14), 20, .4), ((-13.5, 10.5), 235, .7)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 20, 0), name="drifting", bob=(1.6, ph))
            leaf(d, (0, 0), 4.2, a, SPIRIT, 2.2)
        p.gem((0, -16.4, 0), 2, SPIRIT, name="dew")


def peach_blossom(p, t):
    """A living peach branch grown round a broad, petal-shaped blade."""
    pts = [(.5, -15), (-.6, -9), (.6, -3), (-.4, 3), (0, 9)]
    sh = shaft(p, wood(OAK, seed=8, knots=.5), pts=pts, w=3)
    sh.paint(curve([(0, -1), (2.6, 1.4), (3.2, 3.2)], [(0, 1.8), (1, 1)]), wood(OAK, seed=2), 1.0)
    grip(sh, wrap(TWINE if t < 3 else REDCORD), pts=[(.1, -13), (-.6, -9), (-.2, -6)], w=4)
    p.band(-15, IRON if t < 3 else GOLD, 4, 2, x=.5, name="cap")
    steel = IRON if t == 1 else DARKSTEEL
    rose = steel if t == 1 else ROSE
    h = p.plate()
    r = 10.5 + t * .6
    if t >= 3:          # a second petal behind the first
        h.paint(curve([(-1, 10.5), (-5, 14.5), (-11, 14.5)], [(0, 3), (.5, 4.6), (1, .7)]), blade(BLOSSOM, 1), (1, .5))
    beak = curve([(0, 9.5), (-6, 11.2), (-r, 5)], [(0, 4), (.42, 7), (.8, 3.4), (1, .6)])
    h.paint(beak, blade(steel, 1, edge_ramp=rose if t > 1 else None, edge_w=1.6 if t > 1 else 1.05, ridge=.8),
            (2.5, .5))
    tail = curve([(0, 9.5), (-4.5, 10), (-7.5, 8)], [(0, 4), (.55, 5.4), (1, .8)])
    h.paint(mirror(tail), blade(steel, 1, edge_ramp=rose if t > 1 else None, edge_w=1.6 if t > 1 else 1.05), (2, .5))
    if t >= 2:          # an engraved twig
        h.paint(curve([(-2, 9.8), (-6, 10.6), (-9, 8.4)], 1.05), flat(GOLD, 3), None)
    if t >= 4:
        h.energy(curve([(-2, 9.8), (-6, 10.6), (-r + 1.6, 6.6)], 1.05), FOXFIRE, waves=1.4, lo=1.4, hi=4.6)
    # roots of the branch grip the blade
    k = p.plate(name="knot")
    k.paint(ring((0, 9.8), 2.9), wood(OAK, 2.6, seed=5), 3.0)
    for s in (1, -1):
        k.paint(curve([(0, 8), (s * 2.8, 9.2), (s * 4.6, 11.6)], [(0, 2), (1, .8)]), wood(OAK, 3, seed=3), 3.0)
    if t >= 2:
        blossom(p, (0, 10), "big", z=3.5)
    if t >= 3:
        blossom(p, (-6, 14), z=1.5)
        blossom(p, (3, 3.6), z=1.5, tilt=(0, 18, 20))
    if t >= 4:
        blossom(p, (6, 11), z=2.0, tilt=(0, 0, 25))
        c = p.plate(at=(3, 1, 0), rot=(0, 0, 8), name="hanging_twig")
        c.paint(curve([(0, 0), (1, -3), (1, -5)], 1), wood(OAK, 3), .5)
        blossom(p, (4.6, -6), z=0, twin=False, name="hanging_blossom", thick=1)
    if t >= 5:          # the crown in full bloom, petals on the wind
        g = p.plate(name="crown")
        g.paint(curve([(0, 12), (1, 15), (4, 17)], [(0, 3), (1, 1)]), wood(OAK, 3, seed=6), 1)
        g.paint(curve([(0, 13), (-2, 16), (-2, 18)], [(0, 2), (1, 1)]), wood(OAK, 3, seed=7), 1)
        blossom(p, (5, 18), "big", z=0, twin=False, tilt=(0, 0, -14), thick=1, name="crown_blossom")
        blossom(p, (-3, 19), z=0, twin=False, tilt=(0, 0, 10), thick=1, name="crown_blossom")
        for c_, a, ph in (((-10, 18), 160, 0), ((11, 13), 40, .45), ((-15, 10), 220, .7), ((9, 3), 300, .25)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 25, 0), name="petal", bob=(1.8, ph))
            leaf(d, (0, 0), 3, a, BLOSSOM, 3)


def willow(p, t):
    """A bowed willow haft and one long leaf-shaped reaping blade, trailing fronds."""
    pts = [(2.4, -15), (.4, -9), (-1, -2), (-.6, 4), (.4, 10)]
    sh = shaft(p, wood(OAK if t < 4 else BAMBOO, seed=12), pts=pts, w=3)
    grip(sh, wrap(LEATHER), pts=[(1.9, -13.5), (.4, -9), (-.3, -6)], w=4)
    cap = IRON if t < 3 else GOLD
    p.band(-15, cap, 4, 2, x=2.4, rot=12, name="cap")
    h = p.plate()
    r = 12.5 + t * .7
    metal, pale = (IRON, None) if t == 1 else (STEEL, None) if t == 2 else (LEAF, SPIRIT)
    beak = curve([(1, 11), (-5, 12.8), (-11, 9.5), (-r, 2.4)], [(0, 3.6), (.35, 5.2), (.75, 3.6), (1, .5)])
    h.paint(beak, blade(metal, 1, edge_ramp=pale, ridge=1.2, sheen=.5), (2.0, .5))
    if t >= 3:          # leaf veins
        for k in range(4):
            x = -3.2 - k * 2.4
            y = 12 - .06 * (x + 5) ** 2
            h.paint(curve([(x, y), (x - 1.8, y - 2.2)], 1.0), flat(LEAF, 2), None, icon=False)
    h.paint(curve([(0, 10.6), (4, 11), (6.6, 9.4 if t < 2 else 8.6)], [(0, 3.4), (.6, 2.6), (1, .8)]),
            blade(metal, -1, edge_ramp=pale), (2, .5))
    if t >= 4:
        h.energy(curve([(-1, 11.8), (-5, 12.6), (-11, 9.4), (-r + 1, 3.8)], 1.05), SPIRIT, waves=1.6, lo=1.6, hi=5)
    # the haft splits round the blade; a cord or a gold band closes it
    k = p.plate(name="knot")
    k.paint(curve([(-.6, 5), (-2.6, 8.6), (-1.6, 13)], [(0, 2), (1, 1)]), wood(OAK if t < 4 else BAMBOO, 3, 2), 2.5)
    k.paint(curve([(-.2, 5), (2.8, 8.6), (2.2, 13)], [(0, 2), (1, 1)]), wood(OAK if t < 4 else BAMBOO, 3, 6), 2.5)
    p.band(6, TWINE if t < 3 else cap, 6, 2)
    if t >= 3:
        p.diamond((0, 10.8), 3.2, 5.4, cap, SPIRIT if t >= 4 else LEAF, 2, glow=(2.4, 5) if t >= 4 else None)
    # fronds: long thin withies with paired leaves, swept back over the haft
    for i, (x, y, dx, n) in enumerate(((3, 11.5, 5.5, 9), (2.4, 12.6, 8, 11.5), (1.2, 13, 2.4, 13), (3, 12, 10, 8))):
        if t < (2, 3, 4, 5)[i]:
            continue
        f = p.plate(at=(x, y, 0), rot=(0, (14, 28, -20, 8)[i], 0), name="frond", twin=True)
        line = [(0, 0), (dx * .55, .6 if i < 3 else 2), (dx, -n * .45), (dx * .95, -n)]
        for j in range(3 + n // 4 if isinstance(n, int) else 5):
            u = .3 + .62 * j / 5
            q = np.array(curve_point(line, u))
            leaf(f, q, 3, 250 if j % 2 else 305, LEAF if i % 2 else BAMBOO, 1.6)
        f.paint(curve(line, 1), flat(LEAF, 2), .5)
    if t >= 5:
        for c_, a, ph in (((-9, 16), 200, 0), ((-14.5, 11), 230, .5), ((-3, 17.5), 150, .25)):
            d = p.plate(at=(c_[0], c_[1], 0), rot=(0, 20, 0), name="drifting", bob=(1.6, ph))
            leaf(d, (0, 0), 4, a, SPIRIT, 1.8)
        p.gem((2.8, -17.2, 0), 2, SPIRIT, name="dew")


def jade(p, t):
    """River jade carved into a crescent, hung on a bi disc, the ring of heaven."""
    sh = shaft(p, wood(DARKWOOD, seed=4), -15, 9)
    grip(sh, wrap(LEATHER if t < 3 else BLUECORD), -13, -5)
    cap = IRON if t == 1 else GOLD
    p.band(-4.5, cap, 4.5, 1.5)
    if t >= 2:
        p.band(1.5, cap, 4, 1)
    spike_pommel(p, cap, -15, SPIRIT if t >= 4 else None)
    h = p.plate()
    r = 12 + t * .7
    if t >= 5:          # a second crescent rises behind the first
        h.paint(curve([(0, 12), (-6, 17), (-13.5, 15.8)], [(0, 4), (.5, 3.4), (1, .6)]), blade(PALEJADE, 1), (1, .5))
        h.paint(curve([(0, 12), (5, 15.6), (9.5, 14.4)], [(0, 4), (.5, 2.8), (1, .6)]), blade(PALEJADE, -1), (1, .5))
    beak = curve([(0, 9.5), (-6, 11), (-r, 4.4 - t * .2)], [(0, 5.5), (.45, 6 + t * .15), (.8, 3.6), (1, .7)])
    h.paint(beak, blade(JADE, 1, sheen=.9, edge_ramp=PALEJADE), (2.5, .5, .5, .5))
    back = curve([(0, 9.5), (-5, 10.2), (-8.5 - t * .4, 7.2)], [(0, 5.5), (.6, 4.4), (1, 1)])
    h.paint(mirror(back), blade(JADE, 1, sheen=.9, edge_ramp=PALEJADE), (2.5, .5, .5, .5))
    if t >= 2:          # a gold spine that ends in a cloud hook
        h.paint(curve([(-1.5, 12.2), (-6, 13.6), (-10, 11.6)], [(0, 1.9), (1, .9)]), solid(GOLD, 3), 1.5)
        h.paint(mirror(curve([(-1.5, 12.2), (-4.6, 12.6), (-7, 10.8)], [(0, 1.9), (1, .9)])), solid(GOLD, 3), 1.5)
    if t >= 3:          # carved cloud line
        h.paint(curve([(-3.5, 9), (-7, 9.8), (-9.5, 8)], 1.05), flat(JADE, 1), None)
    if t >= 4:
        h.energy(curve([(-3.5, 9), (-7, 9.8), (-r + 1.6, 5.6)], 1.05), SPIRIT, waves=1.5, lo=1.5)
    p.band(6, cap, 5, 2)
    if t >= 3:
        d = p.plate(name="bi_disc")
        d.paint(ring((0, 10), 4.4, 1.6), blade(PALEJADE, 0, base=3, grad=0, bevel=1.4), 3.0)
        p.diamond((0, 10), 2.6, 6.6, GOLD, SPIRIT, 1.6)
    else:
        p.diamond((0, 10), 4.6, 6, cap, JADE if t == 2 else None, 2.2, glow=None)
    if t >= 4:
        tassel(p, (2.6, 5.4, 0), 8, JADE, GOLD, 10)
    if t >= 5:
        shard(p, (-17.5, 9.5), 7, 3.1, 250, PALEJADE, bob=(1.8, 0))
        shard(p, (13.5, 10), 6, 3.1, 290, PALEJADE, bob=(1.8, .5))
        shard(p, (0, 19), 7, 3.1, 90, SPIRIT, bob=(1.8, .25))
