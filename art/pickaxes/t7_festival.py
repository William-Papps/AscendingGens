"""Festival skins: worn over the Omnitool, outside the progression."""
from parts import *
from t2_adept import _edge_light



def reindeer(p, t):
    """Rudolph (Christmas skin): antlers for a pick, a nose that lights the mine, a striped scarf round the haft."""
    fur = ramp("24120c", "45241a", "6d3d28", "96593a", "bf8156", "e3b487")
    sh = shaft(p, wrap_candy, -15, 9)
    p.band(-4.5, GOLD, 5, 1)
    p.band(-15, GOLD, 4, 2)
    h = p.plate(name="antlers")

    def horn(f, X, Y, px):
        return pick(BONE, 2.8 + f.t * 1.6 + _edge_light(f, px) * .9 - ((f.t * f.L) % 4 < 1) * .6)
    main = [(-1, 13), (-6, 15.4), (-11.6, 12.6), (-16, 5)]
    back = [(1, 13), (5.4, 15), (10, 12.6), (12.4, 7.4)]
    for a, b, c in (((-5, 15), (-7, 17.6), (-6, 21)), ((-10, 13.4), (-13, 15), (-15.6, 18)), ((4.6, 14.6), (6, 17.4), (5, 20.4)),
                    ((9, 13), (11.6, 14.6), (13.4, 17))):
        h.paint(curve([a, b, c], [(0, 2.6), (.5, 2), (1, .9)]), horn, (1.5, .5))
    h.paint(curve(main, [(0, 4), (.4, 4), (.8, 2.8), (1, .8)]), horn, (2, .5))
    h.paint(curve(back, [(0, 4), (.5, 3.4), (1, .8)]), horn, (2, .5))
    k = p.plate(name="head")
    k.paint(ring((0, 9.4), 4.6, sy=1.12), lambda f, X, Y, px: pick(fur, 3 + _edge_light(f, px) * 1.2), 3)
    for s in (1, -1):
        e = p.plate(at=(s * 4, 11.6, 0), rot=(0, s * 24, 0), name="ear")
        e.paint(curve([(0, 0), (s * 2.4, .8), (s * 4.4, -.6)], [(0, 1.6), (.5, 2.8), (1, .8)]), solid(fur, 3.2), 1)
        e.paint(curve([(s * .8, .2), (s * 3, .2)], 1), flat(ROSE, 4), None)
    m = p.plate(at=(0, 9, 3.3), name="face", twin=True)
    for s in (1, -1):                                         # eyes
        m.paint(poly([(s * 2 - .9, 2.6), (s * 2 + .9, 2.6), (s * 2 + .9, .4), (s * 2 - .9, .4)]), flat(OBSIDIAN, 0), .5)
        m.paint(ring((s * 2 - .4, 2), .5), flat(CLOUD, 5), None)
    m.paint(ring((0, -1.8), 2.9, sy=.8), lambda f, X, Y, px: pick(fur, 4.4 + _edge_light(f, px) * .6), 1)
    p.box((-1.5, 6.4, -5.2), (1.5, 9.2, 5.2), CINNABAR, name="nose", glow=(2.6, 5), style="gemcut")
    c = p.plate(name="scarf")
    c.paint(curve([(-4, 4), (0, 3.4), (4, 4)], 2.6), lambda f, X, Y, px: np.where(
        ((np.round(X) // 2) % 2 == 0)[..., None], pick(CINNABAR, 3 + f.s * .8), pick(CLOUD, 4)), 3)
    s = p.plate(at=(3, 3.4, 0), rot=(0, 12, 8), name="scarf_end", twin=True)
    s.paint(curve([(0, 0), (.6, -4), (0, -8)], 3), lambda f, X, Y, px: np.where(
        ((np.round(Y) // 2) % 2 == 0)[..., None], pick(CINNABAR, 3 - f.s * .6), pick(CLOUD, 4)), .5)
    p.box((-1.2, 1, -3.6), (1.2, 3.4, 3.6), GOLD, name="bell")


def wrap_candy(f, X, Y, px):
    """Red and white candy stripes."""
    q = ((np.round(Y) + np.round(X)) // 3) % 2 == 0
    return np.where(q[..., None], pick(CINNABAR, 2.8 + f.s * .9), pick(CLOUD, 3.9 + f.s * .6))
