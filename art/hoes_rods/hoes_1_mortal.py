"""Mortal hoes: bamboo, peach wood, willow, carved jade; adept hoes: lotus, azure cloud, golden crane, violet qi,
cinnabar. Each has a working shape of its own: plate, petal, rake, fan, lily pad, wave, spoonbill, crystal, moon spade."""
from kit import *


def bamboo(p, t):
    """A plain forged plate lashed across a split cane; the cane sprouts as the owner's qi wakes."""
    cane = DRYBAMBOO if t == 1 else BAMBOO
    sh = shaft(p, bar(cane, 3.0, 1.2, seg=6), pts=[(0, -15), (0, 15)], w=3)
    for y in (-9, -3, 3):
        p.band(y - .5, cane, 4, 1, name="node", base=3.6)
    if t >= 2:
        grip(sh, wrap(TWINE, 3), -14, -10)
    p.band(-15, cane, 4, 1.5, name="foot", base=2.6)
    metal = IRON if t < 3 else STEEL
    h = p.plate(name="blade")
    h.paint(curve([(3, 10.6), (-4, 11.4), (-8, 10)], [(0, 2.6), (1, 3.4)]), solid(metal, 2.8), 1.5)      # the tang
    a = 238
    h.paint(spade((-5.6, 12.2), a, 11.5 + t * .4, 5, 8.6 + t * .3, .6),
            sharp(blade(metal, None, 2.5, sheen=.8, grad=1), STEEL, a), (2, .5, .5, .5))
    if t >= 2:          # two rivets
        for c in ((-7, 10.6), (-6.4, 8.6)):
            h.paint(ring(c, .6), flat(metal, 5), None, z=.5)
    if t >= 4:
        h.energy(curve([(-2, 11.2), (-7, 10.4), (-9.6, 6), (-11.6, 3)], 1.05), SPIRIT, waves=1.2, lo=1, hi=4)
        h.energy(curve([(-8.6, 8), (-12, 6.4)], 1.05), SPIRIT, waves=.8, lo=1, hi=4)
        h.energy(curve([(-9.4, 6.4), (-9, 2.6)], 1.05), SPIRIT, waves=.8, lo=1, hi=4)
    cord = TWINE if t < 5 else REDCORD
    p.box((-2.5, 8, -2.5), (2.5, 9.5, 2.5), cord, name="lashing")
    p.box((-2.5, 12, -2.5), (2.5, 13.5, 2.5), cord, name="lashing")
    c = p.plate(at=(0, 0, 2.5), name="lashing_cross", twin=True)
    c.paint(curve([(-2, 9), (2, 12.4)], 1.1), flat(cord, 4), .5)
    c.paint(curve([(2, 9), (-2, 12.4)], 1.1), flat(cord, 3), .5)
    if t >= 3:
        f = p.plate(at=(1.4, 13.5, 0), rot=(0, 24, 0), name="leaves", twin=True)
        for a_, n in ((34, 9), (78, 8), (-8, 8))[: 2 + (t >= 4)]:
            leaf(f, (0, 0), n, a_, LEAF if a_ == 34 else BAMBOO, 3)
    if t >= 4:
        s = p.plate(at=(1.5, 2.4, 0), rot=(0, 18, 0), name="low_leaves", twin=True)
        leaf(s, (0, 0), 8, -28, LEAF, 3)
        leaf(s, (0, 0), 6, 30, BAMBOO, 3)
    if t >= 5:
        g = p.plate(name="shoot")
        g.paint(curve([(0, 15), (.6, 18), (.2, 21.5)], [(0, 2.8), (.5, 2.4), (1, .6)]),
                lambda f, X, Y, px: pick(SPIRIT, 1.6 + f.t * 2.2 + f.s * .8), 1.0)
        leaf(g, (0, 15), 8, 132, LEAF, 3)
        drift_leaves(p, ((-8, 17, 200), (9, 6, 20), (-15.5, 9, 235)), 4.2, (SPIRIT,), 2.2)
        p.gem((0, -16.4, 0), 2, SPIRIT, name="dew")


def peach_blossom(p, t):
    """A living branch bends over into a broad blade shaped like a fallen peach petal."""
    pts = [(.5, -15), (-.6, -9), (.8, -3), (0, 3), (.6, 9)]
    cap = haft(p, "peach_blossom", t, pts=pts, grip_pts=[(.1, -13), (-.6, -9), (-.1, -6)], upper=False)
    steel = IRON if t == 1 else DARKSTEEL
    rose = steel if t == 1 else ROSE
    h = p.plate(name="blade")

    def petal_(at, a, n, w):          # a petal has a notched tip
        return poly(oriented([(-1.4, 0), (-w * .42, n * .3), (-w * .5, n * .66), (-w * .36, n * .92), (-w * .16, n),
                              (0, n * .87), (w * .16, n), (w * .36, n * .92), (w * .5, n * .66), (w * .42, n * .3),
                              (1.4, 0)], at, a), axis=(at, oriented([(0, n)], at, a)[0]))
    if t >= 3:
        h.paint(petal_((-4, 14), 196, 11, 7), sharp(blade(BLOSSOM, None, 3, grad=-.6), BLOSSOM, 196), (1, .5))
    if t >= 5:
        h.paint(petal_((-1, 11), 284, 10, 6.4), sharp(blade(BLOSSOM, None, 3, grad=-.6), BLOSSOM, 284), (1, .5))
    a = 236
    h.paint(petal_((-5, 13.4), a, 14 + t * .4, 9.6 + t * .2),
            sharp(blade(steel, None, 2.7, ridge=.9, grad=.9), rose, a, w=1.5), (2.5, .5, .5, .5))
    if t >= 2:          # an engraved twig
        h.paint(curve([(-6, 11.6), (-9, 8), (-10.6, 4.6)], 1.05), flat(GOLD, 3), None)
        h.paint(curve([(-8.2, 9), (-11.4, 8.4)], 1.05), flat(GOLD, 3), None)
    if t >= 4:
        h.energy(curve([(-6, 11.6), (-9, 8), (-11.4, 3.4)], 1.05), FOXFIRE, waves=1.4, lo=1.4, hi=4.6)
        h.energy(curve([(-8.2, 9), (-12, 8)], 1.05), FOXFIRE, waves=.8, lo=1.4, hi=4.6)
    k = p.plate(name="branch")
    k.paint(curve([(.6, 7), (1, 12), (-2, 14.6), (-6, 12.6)], [(0, 3.4), (.5, 3.6), (1, 1.6)]), wood(OAK, 2.7, seed=5), 2.5)
    k.paint(curve([(1, 11), (3.6, 13), (4.4, 16)], [(0, 2.4), (1, 1)]), wood(OAK, 3, seed=3), 1.5)
    k.paint(curve([(0, 1), (2.8, 3.4), (3.4, 5.2)], [(0, 1.8), (1, 1)]), wood(OAK, seed=2), 1.0)
    p.band(6, cap, 5, 1.6, x=.3)
    if t >= 2:
        blossom(p, (0, 12.6), "big", z=3)
    if t >= 3:
        blossom(p, (4.4, 16), z=1.5, tilt=(0, 18, 20))
        blossom(p, (3.6, 5.4), z=1.5, tilt=(0, 0, 12))
    if t >= 4:
        blossom(p, (-5.4, 15.4), z=1.6, tilt=(0, 0, 25))
        c = p.plate(at=(3, 3, 0), rot=(0, 0, 8), name="hanging_twig")
        c.paint(curve([(0, 0), (1, -3), (1, -5)], 1), wood(OAK, 3), .5)
        blossom(p, (4.6, -4), z=0, twin=False, name="hanging_blossom", thick=1)
    if t >= 5:
        g = p.plate(name="crown")
        g.paint(curve([(1, 13), (1, 17), (3, 19)], [(0, 2.4), (1, 1)]), wood(OAK, 3, seed=6), 1)
        blossom(p, (4, 20), "big", z=0, twin=False, tilt=(0, 0, -14), thick=1, name="crown_blossom")
        blossom(p, (-1.6, 18.6), z=0, twin=False, tilt=(0, 0, 10), thick=1, name="crown_blossom")
        drift_leaves(p, ((-11, 18, 160), (10.6, 11, 40), (-18, 9, 220), (9, 2, 300)), 3, (BLOSSOM,), name="petal", yaw=25)


def willow(p, t):
    """A bowed haft splits into withies that curl over into a rake; each tine ends in a living leaf."""
    pts = [(2.4, -15), (.4, -9), (-1, -2), (-.4, 4), (.6, 10)]
    cap = haft(p, "willow", t, pts=pts, grip_pts=[(1.9, -13.5), (.4, -9), (-.3, -6)], upper=False)
    withy = OAK if t < 4 else BAMBOO
    tines = (3, 3, 4, 4, 5)[t - 1]
    h = p.plate(name="rake")
    metal = IRON if t == 1 else STEEL if t == 2 else LEAF
    ends = []
    for i in range(tines):
        u = i / (tines - 1)
        x1 = -16 + u * 11.6 - t * .2
        top = 14.4 - u * 1.6
        y1 = 2.6 - u * 1.8 + (i % 2) * 1.4
        line = [(0, 9.6 + u * .6), ((x1 - 1) * .5, top + 1), (x1 + .2, top - 4.6), (x1, y1)]
        ends.append((x1, y1))
        h.paint(curve(line, [(0, 2.2), (.5, 1.8), (1, 1.4)]), wood(withy, 2.9 + (i % 2) * .4, seed=i), 1.5 if i % 2 else 1)
    for i, (x, y) in enumerate(ends):           # leaf-shaped steel (later: real leaf) at the end of each withy
        sh = curve([(x + .2, y + 5.4), (x - .5, y + 1.4), (x + .6, y - 3)], [(0, 1.6), (.42, 3.4), (1, .7)])
        h.paint(sh, sharp(blade(metal, None, 2.8, ridge=1.1, grad=.8), SPIRIT if t >= 3 else metal, 190, thr=.6),
                (1.5, .5))
        if t >= 4:
            h.energy(curve([(x + .2, y + 4.6), (x - .4, y + 1.2), (x + .4, y - 1.4)], 1.05), SPIRIT, waves=1, lo=1.6, hi=5)
    # the cross binding that keeps the tines apart
    h.paint(curve([(ends[0][0] - .6, 9.4), ((ends[0][0] + ends[-1][0]) / 2, 11), (ends[-1][0] + 1, 10)], 1.6),
            wrap(TWINE if t < 3 else cap, 3), 2)
    k = p.plate(name="knot")
    k.paint(curve([(-.6, 5), (-2.6, 8), (-2, 12.6)], [(0, 2), (1, 1)]), wood(withy, 3, 2), 2.5)
    k.paint(curve([(0, 5), (2.8, 8), (1.6, 12.6)], [(0, 2), (1, 1)]), wood(withy, 3, 6), 2.5)
    p.band(6, TWINE if t < 3 else cap, 6, 2)
    if t >= 3:
        p.diamond((0, 10), 3.2, 5.4, cap, SPIRIT if t >= 4 else LEAF, 2, glow=(2.4, 5) if t >= 4 else None)
    for i, (x, y, dx, n) in enumerate(((2, 11, 5, 9), (1.6, 12, 7.6, 11), (1, 12.4, 2.4, 13))):     # fronds behind
        if t < (2, 3, 5)[i]:
            continue
        f = p.plate(at=(x, y, 0), rot=(0, (14, 28, -20)[i], 0), name="frond", twin=True)
        line = [(0, 0), (dx * .55, .8), (dx, -n * .45), (dx * .95, -n)]
        for j in range(5):
            leaf(f, curve_point(line, .3 + .13 * j), 3, 250 if j % 2 else 305, LEAF if i % 2 else BAMBOO, 1.6)
        f.paint(curve(line, 1), flat(LEAF, 2), .5)
    if t >= 5:
        drift_leaves(p, ((-9, 18.4, 200), (-19, 10, 230), (2, 18.5, 150)), 4, (SPIRIT,), 1.8)


def jade(p, t):
    """A fan of river jade hung on the bi disc, with a gold spine that ends in a ruyi cloud."""
    cap = haft(p, "jade", t)
    h = p.plate(name="blade")
    R_ = 12.4 + t * .45
    c = (-1.6, 12)
    if t >= 5:          # a paler fan opens behind the first
        h.paint(ring(c, R_ + 2.2, 4, 172, 262), sharp(blade(PALEJADE, None, 3), PALEJADE, 220, thr=.2), (1, 1))

    def stone_(f, X, Y, px):
        r_, a = np.hypot(X - c[0], Y - c[1]), np.degrees(np.arctan2(Y - c[1], X - c[0])) % 360
        rib = np.abs(((a - 186) / 18) % 1 - .5) > .43
        v = 2.2 + r_ / R_ * 1.5 + .8 * (((X * .9 - Y) % 13) < 2.4) - 1.2 * rib * (r_ > 4)
        col = pick(JADE, v)
        edge_ = r_ > R_ - 1.05 * px
        near = (r_ > R_ - 2.1 * px) & ~edge_
        return np.where(edge_[..., None], PALEJADE[5], np.where(near[..., None], PALEJADE[3], col))
    h.paint(ring(c, R_, 0, 186, 276), stone_, lambda f, px: np.clip(np.round(10.4 - f.s * 9.6) / 2, .5, 2.5))
    if t >= 2:          # a gold guard stick along the top, curling into a ruyi cloud
        gx, gy = towards(184)
        h.paint(curve([(c[0], c[1] + .6), (c[0] + gx * R_ * .6, c[1] + gy * R_ * .6 + 1.2),
                       (c[0] + gx * (R_ + .6), c[1] + gy * R_ + .6)], [(0, 2.4), (.6, 2), (1, 1.4)]), solid(GOLD, 3), 2)
        h.paint(ring((c[0] - R_ + 1, c[1] + 2.2), 2.4 if t >= 3 else 1.8), solid(GOLD, 3.2, 1.4), 1.5)
        h.paint(curl((c[0] - R_ + 1, c[1] + 2.2), 1.5, 200, .8, 1, 1, -1), flat(GOLD, 1), None)
    if t >= 3:          # carved cloud line across the fan
        h.paint(ring(c, R_ * .66, R_ * .66 - 1.05, 196, 268), flat(JADE, 1), None)
    if t >= 4:
        h.energy(ring(c, R_ * .66, R_ * .66 - 1.1, 196, 268), SPIRIT, waves=1.5, lo=1.5)
    p.band(6, cap, 5, 2)
    if t >= 3:
        d = p.plate(name="bi_disc")
        d.paint(ring((0, 10.6), 4.4, 1.6), blade(PALEJADE, 0, base=3, grad=0, bevel=1.4), 3.0)
        p.diamond((0, 10.6), 2.6, 6.6, GOLD, SPIRIT, 1.6)
    else:
        p.diamond((0, 10.6), 4.6, 6, cap, JADE if t == 2 else None, 2.2, glow=None)
    if t >= 2:          # a jade ruyi head is the counterweight
        r_ = p.plate(name="ruyi")
        r_.paint(curve([(2, 11), (5, 12), (7.4, 11)], [(0, 2.4), (1, 2)]), solid(GOLD, 3), 1.5)
        for x, y, q in ((8.4, 13.4, 1.9), (9.8, 10.6, 2.2), (7.6, 8.4, 1.7)):
            r_.paint(ring((x, y), q), lambda f, X, Y, px: pick(JADE, 3 + _edge_light(f, px) * 1.4), 1.5)
    if t >= 4:
        tassel(p, (2.6, 5.4, 0), 8, JADE, GOLD, 10)
    if t >= 5:
        for c_, n, a, r_, ph in (((-10, 18.4), 7, 165, PALEJADE, 0), ((0, 19), 7, 90, SPIRIT, .25),
                                 ((11, 17), 6, 60, PALEJADE, .5)):
            shard(p, c_, n, 3.1, a, r_, bob=(1.8, ph))


def lotus(p, t):
    """The blade is a lily pad tilted to shed the rain; a lotus opens at the bend of the stem."""
    cap = haft(p, "lotus", t)
    h = p.plate(name="lily_pad")
    c, R_ = (-9.4, 7.2), 7.4 + t * .25
    notch = poly([c, (c[0] + 6.6, c[1] + 9.6), (c[0] + 11, c[1] + 4.6)])

    def pad(f, X, Y, px):
        dx, dy = X - c[0], Y - c[1]
        r_, a = np.hypot(dx, dy), np.degrees(np.arctan2(dy, dx)) % 360
        vein = (np.abs(((a + 9) / 36) % 1 - .5) < .02 + .5 / np.maximum(r_, 1.4)) & (r_ > 1.4) & (r_ < R_ - 1.6)
        v = 2.7 + (dx * LIGHT[0] + dy * LIGHT[1]) / R_ * .9 + (r_ > R_ * .55) * .5
        col = pick(LEAF, np.where(vein, v + 1.4, v))
        rim = r_ > R_ - 1.1 * px
        low = (dx * -.7 + dy * -.72) > R_ * .15
        col = np.where(rim[..., None], pick(LEAF, 4.6), col)
        return np.where((rim & low)[..., None], pick(ROSE if t >= 3 else SILVER, 4.4), col)
    h.paint(minus(ring(c, R_), notch), pad, lambda f, px: np.where(f.s > 1 - 1.3 / R_, .5, np.where(f.s > .5, 1, 1.5)))
    if t >= 4:          # dew runs along the veins
        for a in (162, 198, 234, 270):
            ux, uy = towards(a)
            h.energy(curve([(c[0] + ux * 1.6, c[1] + uy * 1.6), (c[0] + ux * (R_ - 1.4), c[1] + uy * (R_ - 1.4))], 1.05),
                     FOXFIRE if a in (198, 270) else SPIRIT, waves=1, lo=1.6, hi=5)
    s = p.plate(name="stem")
    s.paint(curve([(0, 7), (.4, 12), (-3.4, 13.2), (-8, 8.4)], [(0, 3), (.5, 2.8), (1, 1.6)]), bar(LEAF, 3, 1.2), 2)
    tip = ROSE if t >= 3 else LOTUS
    b = p.plate(name="blossom")
    n = (2, 3, 4, 5, 5)[t - 1]
    for i in range(n):
        a = (64, 22, 100, -14, 130)[i]
        L = (9, 8, 8.6, 6.8, 7)[i] + t * .15
        ux, uy = towards(a)
        b.paint(curve([(0, 10.4), (ux * L * .5, 10.4 + uy * L * .5 - .5), (ux * L, 10.4 + uy * L)],
                      [(0, 2.6), (.5, 4.8), (1, .9)]), petal(LOTUS, 1, tip), (1.5 + (i % 2) * .5, .5))
    q = p.plate(at=(0, 10.4, 2.4), name="near_petals", twin=True)
    for a, L in ((44, 6), (96, 5.4), (0, 5.6))[: 1 + (t >= 2) + (t >= 4)]:
        ux, uy = towards(a)
        q.paint(curve([(0, 0), (ux * L * .5, uy * L * .5), (ux * L, uy * L)], [(0, 2.4), (.5, 4), (1, .9)]),
                petal(LOTUS, 1, tip), (1, .5))
    p.box((-1.6, 8.6, -3.4), (1.6, 11.6, 3.4), GOLD if t >= 2 else SUN, name="seed_pod", base=3.4)
    if t >= 4:
        p.box((-1, 9.2, -4), (1, 11.2, 4), FOXFIRE, name="heart", glow=(3, 5), style="gemcut")
        tassel(p, (2.8, 5, 0), 8, ROSE, GOLD, 12)
    if t >= 3:          # a bud on its own stalk
        k = p.plate(name="bud")
        k.paint(curve([(1, 4), (4.6, 5.4), (6.6, 4)], 1), flat(LEAF, 3), .5)
        k.paint(curve([(6.4, 4.4), (8, 2.6), (8.6, 0)], [(0, 1.4), (.45, 3.4), (1, .8)]), petal(LOTUS, 1, ROSE), 1.5)
    if t >= 5:
        drift_leaves(p, ((-13, 17.6, 140), (12, 17, 40), (-19, 12.6, 200), (13.4, 5, 330)), 4.5, (ROSE, LOTUS),
                     name="petal", yaw=22)
        p.gem((-9.4, 7.2, 0), 3, FOXFIRE, name="dewdrop")


def azure_cloud(p, t):
    """A breaking wave of sky: the crest curls in cloud scrolls, the water runs down to the edge."""
    cap = haft(p, "azure_cloud", t, upper=False)
    h = p.plate(name="wave")
    g = t * .3
    wave = poly([(1, 7.4), (1, 12), (-5, 15.4), (-11, 14.6), (-15.6 - g, 10), (-17.4 - g, 3.6), (-16.4 - g, -1.4),
                 (-13, .4), (-10.4, -1 - g), (-7.4, 1), (-5, .2), (-6.4, 4.4), (-4, 7)], axis=((-3, 13), (-12.4, -1)))

    def water(f, X, Y, px):
        d = np.hypot(X + 3, Y - 15)
        v = 2.2 + f.t * 1.4 + _edge_light(f, px) * .8 + np.where((d + .8 * np.sin(X * .7)) % 4 < 1.05, 1.1, 0)
        return pick(SKY, v)
    h.paint(wave, sharp(water, ICE, 244, thr=.25), (2.5, .5, .5, .7))
    if t >= 4:
        for k in (0, 1, 2):
            h.energy(curve([(-5 - k * 2.6, 12.6 - k), (-7.6 - k * 2.6, 8 - k), (-8 - k * 2.8, 3 - k * .6)], 1.05), WATER,
                     waves=1.4, lo=1.6, hi=5)
    k = p.plate(name="clouds")

    def cloud(f, X, Y, px):
        return pick(CLOUD, 3.9 - f.s * .7 + _edge_light(f, px) * .8)
    k.paint(curve([(2, 11), (-5, 14.8), (-11.6, 14.4), (-16, 10.4)], [(0, 4), (.5, 3), (1, 1.2)]), cloud, 2.5)
    puffs = (((2.6, 11), 3.8), ((-5.4, 15.2), 3), ((-11.4, 14.4), 2.6), ((-1.4, 14.6), 2.8), ((-15.4, 11.4), 1.9))
    for i, (c_, q) in enumerate(puffs[: 2 + (t >= 2) + (t >= 3) + (t >= 4)]):
        k.paint(ring(c_, q), cloud, 2.5 - .5 * (i > 1))
        k.paint(curl(c_, q * .66, 170, .9, 1.1, 1, -1), flat(CLOUD, 1 + (i > 0)), None)
    if t >= 2:          # a wisp trails behind
        k.paint(curve([(4, 9), (8, 8.4), (10.6, 10.4)], [(0, 2.8), (.5, 2.4), (1, 1)]), cloud, 1.5)
    p.band(5.5, cap, 5, 2)
    p.diamond((1.2, 10.4), 3.6, 6.2, cap, SKY if t < 3 else WATER, 2.2, glow=(2.6, 5) if t >= 3 else None)
    if t >= 3:
        s = p.plate(at=(1.5, 5, 0), rot=(0, 10, 0), name="streamer", twin=True)
        s.paint(curve([(0, 0), (4, -1), (4.4, -5), (7.6, -7)], [(0, 1.6), (.5, 2.4), (1, 1)]),
                blade(SKY, None, base=3.4), .5)
    if t >= 5:
        w = p.plate(name="spray")
        w.paint(curve([(-4, 17), (-10, 20), (-17, 16)], [(0, 1), (.4, 2.8), (1, 1)]), blade(SKY, 1, edge_ramp=ICE), (1, .5))
        drift(p, ((-20, 10, 0), (9.6, 16, 0), (-19, -4, 0)), lambda d, i: cloudlet(d), name="cloudlet", yaw=0)


def golden_crane(p, t):
    """The crane bows to the paddy: a long gooseneck, and a golden spoonbill that turns the earth."""
    cap = haft(p, "golden_crane", t)
    plume = CLOUD if t > 1 else BRONZE
    w = p.plate(at=(1, 8, 1.4), rot=(0, -13, 0), name="wing", twin=True)       # folded wing on the back
    for i in range(t):
        a = -40 + i * 21
        L = 8.6 + i * .5 + t * .25
        ux, uy = towards(a)
        w.paint(curve([(0, 0), (ux * L * .55 + .4, uy * L * .55 + 1), (ux * L, uy * L)], [(0, 2.4), (.5, 3.4), (1, 1.2)]),
                feather(plume, 3.6, tip=OBSIDIAN if t >= 2 else None, tip_at=.74), 1.0 if i % 2 else .5)
    h = p.plate(name="bill")
    a = 240
    h.paint(spade((-10.4, 12), a, 12.6 + t * .3, 2.4, 8 + t * .3, 1.6, waist=(5, 2.6)),
            sharp(blade(cap, None, 3, sheen=.9, grad=.8), PALEGOLD, a), (2, .5, .5, .7))
    h.paint(curve([(-10.8, 11.4), (-13, 7.4)], 1), flat(cap, 1), None)
    if t >= 4:
        for b in ((-15, 3.6), (-12.4, 2.4), (-17, 5.6)):
            h.energy(curve([(-13.2, 7.2), b], 1.05), SUN, waves=.8, lo=2, hi=5)
    c = p.plate(name="crane")
    c.paint(curve([(0, 4.6), (3, 9), (2, 14.6), (-3.6, 17), (-8.6, 14)], [(0, 4), (.25, 4.6), (.6, 3.4), (1, 3.4)]),
            lambda f, X, Y, px: pick(plume, 3.8 + f.s * .8 - (f.t < .14) * 1.4), (2.5, 1.5, 1))
    if t >= 2:          # the black neck band
        c.paint(curve([(-1, 16.6), (-5.6, 16.6)], [(0, 2.2), (1, 3)]), lambda f, X, Y, px: pick(OBSIDIAN, 2.4 + f.s), None)
    c.paint(ring((-9, 13.6), 3.1), lambda f, X, Y, px: pick(plume, 4 + _edge_light(f, px)), 2.0)
    if t >= 2:
        c.paint(curve([(-10.8, 15.8), (-7.8, 16)], 1.9), solid(CINNABAR, 3.4), 2.0)
    c.paint(ring((-9.8, 13.6), .6), flat(OBSIDIAN if t < 4 else CINNABAR, 0 if t < 4 else 4), None, z=.5)
    p.band(5, cap, 5, 2)
    if t >= 3:
        p.diamond((1.6, 9), 3, 7.4, cap, CINNABAR if t < 4 else SUN, 1.6, glow=(2.6, 5) if t >= 4 else None)
        tassel(p, (3.4, 3, 0), 7, REDCORD, GOLD, 10)
    if t >= 5:          # crest plumes
        k = p.plate(name="crest")
        for a_, L in ((70, 6.4), (46, 7.6), (22, 7)):
            ux, uy = towards(a_)
            k.paint(curve([(-6, 16), (-6 + ux * L * .5 - 1, 16 + uy * L * .6), (-6 + ux * L, 16 + uy * L * .9)],
                          [(0, 1), (.7, 1.8), (1, 1)]), feather(GOLD, 3.6, tip=CINNABAR, tip_at=.75), 1)
        drift_leaves(p, ((-16, 18, 200), (-19.4, 8, 160), (9, 18, 60)), 5, (PALEGOLD, CLOUD), name="down", yaw=25)


def violet_qi(p, t):
    """One enormous amethyst, grown out of the haft and split to an edge; smaller crystals crowd its root."""
    cap = haft(p, "violet_qi", t)
    h = p.plate(name="great_crystal")
    a, n, w, at = 226, 15.4 + t * .6, 8 + t * .35, (-1.4, 12.4)

    def facet(f, X, Y, px):
        u = f.s
        v = 3 + np.where(u > .34, 1.2, np.where(u > -.3, .1, -1.1)) + (f.t - .5) * 1.2
        v = np.where(hash2(np.floor(f.t * 5), np.floor(u * 1.5 + 4), 3) > .72, v + .7, v)
        v = np.where(np.abs(u - .34) < .1, 5, np.where(np.abs(u + .3) < .08, v + 1, v))
        return pick(AMETHYST, np.where(f.d < px * .9, v - .7, v))
    h.paint(poly(oriented([(-w * .3, 0), (-w * .5, n * .28), (-w * .52, n * .72), (-w * .1, n), (w * .3, n * .86),
                           (w * .52, n * .6), (w * .5, n * .2), (w * .3, 0)], at, a),
                 axis=(at, oriented([(0, n)], at, a)[0])), sharp(facet, AMETHYST, a, thr=.2), (2.5, .5, .5, 1))
    g = p.plate(name="cluster")
    spec = [((1, 10), (5, 16), 3.4), ((-3, 12), (-8.6, 17.6), 3.4), ((0, 11), (-1.6, 19.4), 4), ((1, 9), (9, 12), 3.2),
            ((-6, 11), (-14.6, 13.4), 3)]
    for i, (a_, b, q) in enumerate(spec[: t]):
        prism(g, a_, b, q, VIOLET if i % 2 else AMETHYST, (1.5 + .5 * (i % 2), .5), flip=bool(i % 2))
    prism(g, (-3, 8), (-4.4, 1.4 - t * .3), 3.2, VIOLET, (2, .5))
    q = p.plate(at=(0, 10, 2), name="flank_crystals", twin=True)
    if t >= 2:
        prism(q, (-1, 0), (-5.6, 3), 3, VIOLET, (1, .5))
    if t >= 3:
        prism(q, (.4, 0), (3.4, 4.6), 3, AMETHYST, (1.5, .5))
        prism(q, (-1, -1), (-5.4, -5), 2.8, AMETHYST, (1, .5))
    if t >= 4:
        h.energy(curve(oriented([(0, 3.6), (-.8, n * .5), (.6, n * .86)], at, a), 1.1), COSMIC, waves=1.6, lo=2, hi=5)
        h.energy(curve(oriented([(-.6, n * .5), (-2.8, n * .68)], at, a), 1.05), COSMIC, waves=.8, lo=2, hi=5)
    c = p.plate(name="claws")
    for m in (lambda s: s, mirror):
        c.paint(m(curve([(0, 4.6), (-3.4, 6.8), (-3, 10.4)], [(0, 2.4), (1, 1)])), solid(cap, 3), 3.0)
    p.band(4.6, cap, 5, 2)
    if t >= 3:
        p.diamond((0, 9), 3, 7, cap, COSMIC, 2)
    if t >= 4:
        s = p.plate(at=(0, -1, 0), name="haft_crystals")
        prism(s, (0, 0), (4.4, 3), 2.4, AMETHYST, (1, .5))
        prism(s, (0, -2), (-3.8, 1), 2.2, VIOLET, (1, .5))
    if t >= 5:
        for c_, a_, L, ph in (((-18, 14), 130, 6, 0), ((-13.4, 19.6), 60, 6, .4), ((10, 17.6), 110, 7, .7),
                              ((14, 7), 70, 6, .2), ((-17.4, -5.4), 40, 5, .5)):
            shard(p, c_, L, 3.1, a_, COSMIC if ph in (.4, .2) else AMETHYST, bob=(2, ph), rot=(0, 20))


def cinnabar(p, t):
    """The alchemist monk's moon spade: a vermilion crescent, horns to the earth, with the furnace fire between them."""
    cap = haft(p, "cinnabar", t)
    h = p.plate(name="moon_spade")
    c, R_ = (-8.4, 6.4), 8.6 + t * .3
    a = 226
    ux, uy = towards(a)
    cut = ring((c[0] + ux * 5.4, c[1] + uy * 5.4), 6.6 + t * .12)

    def lacq(f, X, Y, px):
        return pick(CINNABAR, 2.9 + _edge_light(f, px) * 1.3 + (((X * .9 - Y) % 14) < 2.4) * .8)
    h.paint(curve([(2, 10), (-2, 12.4), (-5, 10.4)], [(0, 4.4), (.5, 5), (1, 5)]), lacq, 2.5)
    h.paint(minus(ring(c, R_), cut), sharp(lacq, STEEL, a, thr=.5, w=1.3), lambda f, px: np.minimum(2.5, .5 + np.floor(f.d)))
    if t >= 2:          # black lacquer field with a gold cloud line
        h.paint(minus(ring(c, R_ - 1.8), ring((c[0] + ux * 5, c[1] + uy * 5), 8.6)), solid(LACQUER, 1.6, 1.2), None, z=.5)
        h.paint(ring(c, R_ - 2.6, R_ - 3.65, a + 112, a + 248), flat(GOLD, 3), None)
    if t >= 4:
        h.energy(ring(c, R_ - 2.6, R_ - 3.65, a + 106, a + 254), FIRE, waves=1.6, lo=2, hi=5)
    for b, n in ((122, 5), (92, 5.6), (158, 4.6), (60, 5))[: t - 1]:       # flame tongues on the back of the crescent
        bx, by = towards(b)
        s = (c[0] + bx * (R_ - 1), c[1] + by * (R_ - 1))
        h.paint(curve([s, (s[0] + bx * n * .5 + by * 1.2, s[1] + by * n * .5 - bx * 1.2), (s[0] + bx * n, s[1] + by * n)],
                      [(0, 3.4), (.5, 2.8), (1, .8)]), blade(CINNABAR, 1), (1.5, .5))
    p.band(5.6, cap, 5, 2)
    p.box((-2.6, 7, -3), (2.6, 12, 3), cap, name="housing", emblem=None if t >= 3 else [".2.", "2.2", ".2."])
    if t >= 2:
        k = p.plate(name="flame_finial")
        k.paint(curve([(1, 12), (3.6, 14.4), (2.4, 18)], [(0, 3.4), (.5, 3), (1, .8)]), blade(CINNABAR, -1), (1.5, .5))
    if t >= 3:
        p.box((-1.4, 8.2, -3.6), (1.4, 10.8, 3.6), FIRE if t >= 4 else CINNABAR, name="pill_furnace",
              glow=(2.6, 5) if t >= 4 else None, style="gemcut")
        talisman(p, (3.4, 6.4, 0), 8, 10, REDCORD)
    if t >= 4:          # a furnace flame burns in the mouth of the moon
        f = p.plate(name="furnace_flame")
        s = (c[0] + ux, c[1] + uy)
        for d_, n in ((-34, 5.4), (0, 8), (34, 5.4)):
            bx, by = towards(a + d_)
            f.light(curve([s, (s[0] + bx * n * .5 + by * .8, s[1] + by * n * .5 - bx * .8), (s[0] + bx * n, s[1] + by * n)],
                          [(0, 3), (.4, 3), (1, .8)]), FIRE, (1.5, .5), waves=.8, lo=1.6, hi=5)
    if t >= 5:
        g = p.plate(name="crown_fire")
        for x, n, b in ((4.6, 5, 1), (.6, 8, -.6), (-3, 5.6, -1)):
            g.light(curve([(x * .5, 12), (x * .8 + b, 12 + n * .5), (x, 13 + n)], [(0, 3), (.4, 3), (1, .9)]), FIRE,
                    (1.5, .5), waves=.8, lo=1.6, hi=5)
        for c_, ph in (((-14, 18), 0), ((10, 17), .4), ((-20, -1), .7), ((11.4, 8), .2)):
            p.gem((c_[0], c_[1], 0), 2, FIRE, name="ember", bob=(2.2, ph))
