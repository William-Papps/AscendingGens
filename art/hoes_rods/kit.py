"""What the hoes and rods add to the pickaxe kit (art/pickaxes): the same hafts as each theme's pickaxe, broad
cutting blades for the hoes, tapered poles, reels, guides and hanging lines for the rods.

Hoes use the pickaxe frame: haft along y, the blade towards -x (away from the player). Rods are the other way round, like
the vanilla rod sprite: the tip bows towards +x and the line hangs from it, so they face away when the item is turned.
"""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1] / "pickaxes"))
from parts import *                                                     # noqa: F401,F403,E402
from t2_adept import _edge_light, curl, petal, prism                    # noqa: F401,E402
from t3_core import MASK, coil, coin                                          # noqa: F401,E402
from t4_soul import moonface                                            # noqa: F401,E402
from t5_ascendant import FOX, SNOW, bolt                                # noqa: F401,E402
from t6_divine import CROW, _hole, _sun, cosmos, taiji                  # noqa: F401,E402
import sculpt                                                           # noqa: E402


def twinned(f, X, Y, px):
    """Ivory and night wound together (the Eternal Dao's haft)."""
    band = np.floor((np.round(Y) + np.round(X)) / 4) % 2 == 0
    return np.where(band[..., None], pick(IVORY, 3.4 + f.s * .9), pick(OBSIDIAN, 2.4 + f.s * .9))


# theme: shaft painter, grip cord, fittings, gem - the pickaxe's own materials, by tier
HAFT = {
    "bamboo": lambda t: (bar(DRYBAMBOO if t == 1 else BAMBOO, 3, 1.2, seg=6), TWINE, DRYBAMBOO if t == 1 else BAMBOO, SPIRIT),
    "peach_blossom": lambda t: (wood(OAK, seed=8, knots=.5), TWINE if t < 3 else REDCORD, IRON if t < 3 else GOLD, FOXFIRE),
    "willow": lambda t: (wood(OAK if t < 4 else BAMBOO, seed=12), LEATHER, IRON if t < 3 else GOLD, SPIRIT),
    "jade": lambda t: (wood(DARKWOOD, seed=4), LEATHER if t < 3 else BLUECORD, IRON if t == 1 else GOLD, SPIRIT),
    "lotus": lambda t: (bar(LEAF, 2.6, 1.1), LEAF if t < 3 else WHITECORD, SILVER if t < 4 else GOLD, FOXFIRE),
    "azure_cloud": lambda t: (wood(DARKWOOD if t < 3 else EBONY, seed=6), BLUECORD, SILVER, WATER),
    "golden_crane": lambda t: (bar(EBONY, 3, 1.3), LEATHER if t < 3 else REDCORD, BRONZE if t == 1 else GOLD, SUN),
    "violet_qi": lambda t: (wood(EBONY, seed=9), LEATHER if t < 3 else BLUECORD, DARKSTEEL if t < 3 else SILVER, COSMIC),
    "cinnabar": lambda t: (bar(LACQUER if t > 1 else DARKWOOD, 3.1, 1.2), LEATHER if t < 2 else REDCORD,
                           DARKSTEEL if t < 3 else GOLD, FIRE),
    "emerald_serpent": lambda t: (wood(EBONY, seed=14), LEATHER, BRONZE if t < 3 else GOLD, EMERALD),
    "bronze_talisman": lambda t: (wood(DARKWOOD, seed=21), TWINE if t < 3 else REDCORD, BRONZE, SPIRIT),
    "mountain_spirit": lambda t: (wood(OAK, seed=31, knots=.5), LEATHER, IRON if t < 3 else BRONZE, WATER),
    "mistveil": lambda t: (bar(MIST if t >= 3 else BONE, 2.6, 1.1), WHITECORD if t < 4 else BLUECORD, SILVER, CYANSOUL),
    "gale_sword": lambda t: (wood(EBONY, seed=17), BLUECORD, DARKSTEEL if t == 1 else SILVER if t < 4 else GOLD, CYANSOUL),
    "silver_moon": lambda t: (bar(BLUECORD if t >= 3 else DARKWOOD, 2.2, 1), LEATHER if t < 3 else WHITECORD,
                              STEEL if t == 1 else SILVER, ICE),
    "meteor_iron": lambda t: (wood(EBONY, seed=23), LEATHER if t < 4 else REDCORD, IRON if t < 3 else DARKSTEEL, FIRE),
    "azure_sky": lambda t: (bar(BLUECORD, 2.4, 1.1) if t > 1 else wood(DARKWOOD), LEATHER if t < 3 else BLUECORD,
                            BRONZE if t == 1 else GOLD, WATER),
    "eclipse": lambda t: (wood(EBONY, seed=29), LEATHER if t < 2 else REDCORD, DARKSTEEL if t < 3 else PALEGOLD, CORONA),
    "qilin_horn": lambda t: (bar(IVORY, 2.6, 1.1) if t >= 2 else wood(OAK, seed=3), REDCORD if t >= 3 else LEATHER,
                             BRONZE if t == 1 else GOLD, SPIRIT),
    "spirit_fox": lambda t: (wood(DARKWOOD, seed=41) if t < 3 else bar(LACQUER, 3, 1.2), LEATHER if t < 3 else WHITECORD,
                             BRONZE if t < 3 else GOLD, FOXFIRE),
    "thundercloud": lambda t: (wood(EBONY, seed=43), BLUECORD, DARKSTEEL if t < 3 else BRONZE if t < 4 else GOLD, LIGHTNING),
    "frostsoul": lambda t: (wood(DARKWOOD, seed=47) if t < 3 else bar(AZURE, 2.2, 1), LEATHER if t < 3 else WHITECORD,
                            STEEL if t < 3 else SILVER, ICE),
    "phoenix_flame": lambda t: (bar(LACQUER, 2.8, 1.2) if t >= 2 else wood(DARKWOOD, seed=51), LEATHER if t < 3 else REDCORD,
                                BRONZE if t < 2 else GOLD, FIRE),
    "starsteel": lambda t: (bar(STARSTEEL, 2.4, 1.2, seg=7 if t >= 3 else 0), LEATHER if t < 3 else BLUECORD,
                            DARKSTEEL if t < 3 else SILVER, CYANSOUL),
    "heavenly_sun": lambda t: (bar(IVORY, 2.9, 1.1), REDCORD if t >= 3 else LEATHER, GOLD, SUN),
    "jade_dragon": lambda t: (wood(DARKWOOD, seed=61) if t < 3 else bar(LACQUER, 2.6, 1.1), LEATHER if t < 2 else REDCORD,
                              GOLD, SPIRIT),
    "celestial_void": lambda t: (cosmos(OBSIDIAN, 1.9, None), BLUECORD if t >= 3 else LEATHER, DARKSTEEL if t < 3 else SILVER,
                                 COSMIC),
    "eternal_dao": lambda t: (twinned if t >= 2 else bar(IVORY, 3, 1.1), BLUECORD if t < 4 else REDCORD,
                              SILVER if t == 1 else GOLD, COSMIC),
}


def haft(p, theme, t, top=9, pts=None, grip_pts=None, upper=True):
    """The theme's haft as on its pickaxe. Returns the fitting ramp."""
    paint, cord, cap, gem = HAFT[theme](t)
    sh = shaft(p, paint, -15, top, pts=pts)
    grip(sh, wrap(cord), -13, -5, pts=grip_pts)
    foot = (pts or [(0, 0)])[0][0]
    if grip_pts is None:
        p.band(-4.5, cap, 5, 1)
    p.band(-15, cap, 4, 2, x=foot)
    p.box((foot - 1, -17.2, -1), (foot + 1, -15.6, 1), cap, name="pommel", base=2.8)
    if t >= 2 and upper:
        p.band(1.6, cap, 4, 1)
    if t >= 4:
        p.gem((foot, -18.2, 0), 2, gem, name="pommel_gem")
    return cap


# ------------------------------------------------------------------------------------------------ hoe blades
def oriented(pts, at, ang):
    """Points drawn with the root at (0, 0) and the cutting edge at +v, placed at `at` with +v pointing at `ang` degrees."""
    a = math.radians(ang)
    vx, vy = math.cos(a), math.sin(a)
    return [(at[0] + u * vy + v * vx, at[1] - u * vx + v * vy) for u, v in pts]


def towards(ang):
    return math.cos(math.radians(ang)), math.sin(math.radians(ang))


def spade(at, ang, length, w0, w1, bow=1.0, waist=None, n=7):
    """A hoe blade: w0 wide at the root, w1 at the cutting edge, which bows out by `bow`. waist: (v, width) between."""
    side = [(w0 / 2, 0)] + ([(waist[1] / 2, waist[0])] if waist else []) + [(w1 / 2, length)]
    edge = [(w1 / 2 * (1 - 2 * k / n), length + bow * (1 - (1 - 2 * k / n) ** 2)) for k in range(1, n)]
    pts = side + edge + [(-u, v) for u, v in reversed(side)]
    end = oriented([(0, length + bow)], at, ang)[0]
    return poly(oriented(pts, at, ang), axis=(at, end))


def sharp(paint, r, ang, w=1.05, lo=4.0, hi=5.0, thr=.35):
    """Adds a ground cutting edge to a painter: the rim that faces `ang` degrees is pale, the row behind it lit."""
    ux, uy = towards(ang)

    def f_(f, X, Y, px):
        c = paint(f, X, Y, px)
        k = f.nx * ux + f.ny * uy > thr
        on = k & (f.d < w * px)
        near = k & (f.d < (w + 1.05) * px) & ~on
        c = np.where(near[..., None], pick(r, lo - .8), c)
        return np.where(on[..., None], pick(r, np.where(f.d < .55 * px, hi, lo)), c)
    return f_


def drift(p, spots, draw, amp=1.8, name="drifting", yaw=20):
    """Tier V: pieces that float. spots: (x, y, angle); draw(plate, i) paints one around its own origin."""
    for i, (x, y, a) in enumerate(spots):
        d = p.plate(at=(x, y, 0), rot=(0, yaw, a), name=name, bob=(amp, (i * .37) % 1))
        draw(d, i)


def drift_leaves(p, spots, n, ramps, w=3.0, name="drifting", yaw=20, amp=1.8):
    """Floating leaves or petals: spots are (x, y, direction); the ramps alternate."""
    for i, (x, y, a) in enumerate(spots):
        d = p.plate(at=(x, y, 0), rot=(0, yaw, 0), name=name, bob=(amp, (i * .37) % 1))
        leaf(d, (0, 0), n, a, ramps[i % len(ramps)], w)


def cloudlet(pl, r=CLOUD, s=1.0):
    def paint(f, X, Y, px):
        return pick(r, 3.9 - f.s * .6 + _edge_light(f, px) * .8)
    pl.paint(curve([(-3 * s, -.6), (3 * s, -.6)], [(0, 1), (.4, 2.4 * s), (1, 1)]), paint, 1)
    pl.paint(ring((.4, .8), 1.5 * s), paint, 1)


def star4(pl, q, r, c=(0, 0), th=.5, idx=4):
    for a in (0, 90):
        ux, uy = towards(a)
        pl.paint(curve([(c[0] - ux * q, c[1] - uy * q), (c[0] + ux * q, c[1] + uy * q)], [(0, .8), (.5, 2), (1, .8)]),
                 flat(r, idx), th)


# ------------------------------------------------------------------------------------------------ creatures
def dragon_head(p, at, ang, t, flip=1, s=1.0):
    """The jade dragon's head (the one on its pickaxe), joined to the neck at `at` and turned by `ang` degrees. It faces
    -x, or +x with flip=-1. Returns the direction-free local mapper, for pieces that go into its mouth."""
    def P(x, y):
        return flip * (x - 2) * s, (y - 13) * s

    def Q(*pts):
        return [P(*q) for q in pts]
    rot_ = (0, 0, ang)
    h = p.plate(at=(at[0], at[1], 0), rot=rot_, name="dragon_head")
    h.paint(poly(Q((2, 10), (-3, 8.6), (-7, 6), (-9.8, 6.8), (-8.4, 4), (-3.4, 4.8), (1, 6.4)), axis=Q((2, 9), (-9, 7))),
            lambda f, X, Y, px: pick(JADE, 2.5 + _edge_light(f, px) * 1.1), 2)

    def face(f, X, Y, px):
        return pick(JADE, 3.2 + _edge_light(f, px) * 1.3 + ((np.round(X) + np.round(Y) * 2) % 5 == 0) * .8 * (f.t < .45))
    h.paint(poly(Q((3, 10), (4.6, 14), (2.6, 18), (-1.6, 18.2), (-4, 16), (-6.4, 14.2), (-8.4, 15), (-9.4, 16.4), (-11.6, 15.6),
                   (-12.4, 13), (-10.6, 11), (-6, 11.6), (-1, 10)), axis=Q((3, 13), (-12, 12))), face, (3, 2, 1, .5))
    h.paint(curve(Q((-5.6, 11.8), (-10.6, 11.4)), 1), flat(PALEGOLD, 3), None)
    for x, y0, y1 in ((-10.4, 10.6, 7.8), (-7.4, 11, 9), (-8.4, 6.2, 8.6), (-5, 6.6, 8.8)):
        h.paint(curve(Q((x, y0), (x - .2, y1)), [(0, 1.2), (1, .9)]), flat(IVORY, 5), 2)
    h.paint(curve(Q((-4.6, 16.4), (-1, 16.8), (3, 15)), 1.5), solid(GOLD, 3.6), None, z=.5)
    h.paint(ring(P(-2, 14), 1.5), flat(SUN, 4), None, z=.5)
    if t >= 4:
        h.energy(ring(P(-2, 14), 1.5), SUN, waves=0, lo=2, hi=4)
    h.paint(curve(Q((-2, 15), (-2, 13)), 1), flat(CINNABAR, 1), None)
    h.paint(ring(P(-11, 14), .6), flat(JADE, 0), None)
    horn = blade(BRONZE if t == 1 else IVORY, None, 3.2, grad=1.8)
    a = p.plate(at=(at[0], at[1], 1.8), rot=(0, 0, ang), name="antlers", twin=True)
    a.paint(curve(Q((-.4, 16.6), (3.4, 19.6), (8.4, 21), (12, 20)) if t >= 2 else Q((-.4, 16.6), (3, 19), (7, 19.6)),
                  [(0, 2.4), (.6, 1.8), (1, .8)]), horn, .5)
    if t >= 2:
        a.paint(curve(Q((3, 19.4), (4.8, 21), (4.6, 22)), [(0, 1.6), (1, .8)]), horn, .5)
        w = p.plate(at=(at[0], at[1], 2.6), rot=rot_, name="whiskers", twin=True)
        w.paint(curve(Q((-10.6, 13), (-13, 16), (-16, 15), (-18, 17)), 1.0), flat(GOLD, 4), .25)
    if t >= 3:
        for i, (y, an, L) in enumerate(((15, 26, 8), (12.6, 8, 9), (10, -8, 8), (16, 48, 6))[: t - 1]):
            ux, uy = towards(an)
            m = p.plate(at=(at[0], at[1], 1.4 + .4 * i), rot=rot_, name="mane", twin=True)
            m.in_icon = i % 2 == 0
            s_ = curve(Q((2.6, y), (3.6 + ux * L * .4, y + uy * L * .4 + 1.2), (3.6 + ux * L * .7, y + uy * L * .7 - .4),
                         (3.6 + ux * L, y + uy * L + .6)), [(0, 2.6), (.4, 3), (1, .8)])
            if t >= 4:
                m.light(s_, SPIRIT, .5, waves=1.1, lo=1, hi=4.4)
            else:
                m.paint(s_, feather(GOLD, 3.0, tip=PALEGOLD), .5)
        h.paint(curve(Q((-4, 6.6), (-3, 3.6), (-4.6, 1)), [(0, 2.6), (.5, 2), (1, .8)]), feather(GOLD, 3.2), 1)
    return P


def serpent_head(p, at, ang, t, flip=1):
    """The temple viper's head: neck joint at `at`, facing -x (flip=-1: +x), turned by `ang` degrees."""
    def Q(*pts):
        return [(flip * (x + .5), y - 13) for x, y in pts]
    s = p.plate(at=(at[0], at[1], 0), rot=(0, 0, ang), name="serpent_head")
    s.paint(curve(Q((0, 10), (-3.6, 8), (-7, 7.4)), [(0, 3), (.6, 2), (1, .9)]), solid(EMERALD, 2.6), 1.5)
    s.paint(poly(Q((2, 15.4), (-3.6, 15.8), (-7.6, 13.6), (-10, 11.4), (-9, 10.2), (-4, 11), (1.4, 10.4)),
                 axis=Q((1, 13), (-10, 11))),
            lambda f, X, Y, px: pick(EMERALD, 3.3 + _edge_light(f, px) * 1.2 + (np.floor(X - Y) % 3 == 0) * .7),
            (2.5, 1.5, 1.5, .5))
    s.paint(ring(Q((-4, 13.2))[0], 1.1), flat(SUN if t >= 3 else GOLD, 4), None, z=.5)
    s.paint(ring(Q((-4, 13.2))[0], .5), flat(OBSIDIAN, 0), None)
    if t >= 3:          # brow horns and a gilded crest
        k = p.plate(at=(at[0], at[1], 1.6), rot=(0, 0, ang), name="horns", twin=True)
        k.paint(curve(Q((-2, 14.4), (2, 16.8), (6.4, 16.6)), [(0, 2.2), (.5, 1.8), (1, .8)]), blade(PALEGOLD, None, 3.2), .5)
        s.paint(curve(Q((-6, 14.6), (-2, 16.4), (2, 15.4)), 1.1), solid(GOLD, 3.4), 1.0)
    if t >= 4:          # the hood
        d = p.plate(at=(at[0], at[1], 1.2), rot=(0, 24 * flip, ang), name="hood", twin=True)
        d.paint(curve(Q((0, 9.6), (5.6, 10.4), (8.4, 15.6), (4.6, 20)), [(0, 1), (.4, 5), (.75, 4), (1, .9)]),
                scales(EMERALD, 2.4, 2.6, 2.0), .5)
        d.paint(ring(Q((5.6, 13.6))[0], 1.1), flat(GOLD, 4), None, z=.25)
    return s


# ------------------------------------------------------------------------------------------------ rods
HANG = 26          # how far the pole leans forward in the hand: the line hangs straight down at that lean


def pole(p, paint, pts, w=((0, 3), (.45, 2.6), (.8, 2), (1, 1.2)), th=((0, 1.5), (.5, 1.5), (.75, 1), (1, .5)), name="pole",
         plate=None):
    """The rod itself: tapering in width and depth from the grip to the tip. Returns the plate; plate.line = pts."""
    pl = plate or p.plate(name=name)
    tt, tv = zip(*th)
    sh = curve(pts, list(w))
    pl.paint(sh, paint, lambda f, px: np.interp(f.t, tt, tv) - .5 * (np.abs(f.s) > .6) * (np.interp(f.t, tt, tv) > .9))
    pl.line = pts
    return pl


def rod(p, theme, t, pts, w=((0, 3), (.45, 2.6), (.8, 2), (1, 1.2)), paint=None, tip=None, grip_y=(-19, -8), cord=None):
    """Pole, grip and butt in the theme's materials. pts run from the butt (y = -21) to the tip (y = 20 or so)."""
    own, cord_, cap, gem = HAFT[theme](t)
    cord = cord_ if cord is None else cord
    p.icon_min = 1.12
    p.cast = "line"
    p.tip = tip or pts[-1]
    pl = pole(p, paint or own, pts, w)
    line = sculpt._smooth(pts)

    def x_at(y):
        return float(np.interp(y, line[:, 1], line[:, 0])) if np.all(np.diff(line[:, 1]) > 0) else 0.0
    p.x_at = x_at
    if grip_y:
        g = [(x_at(y), y) for y in np.linspace(*grip_y, 4)]
        pl.paint(curve(g, 4), wrap(cord), round_(2.0))
        p.band(grip_y[1] + .5, cap, 5, 1, x=x_at(grip_y[1]))
    p.band(-20, cap, 4, 2, x=x_at(-20))
    p.box((x_at(-21) - 1, -22, -1), (x_at(-21) + 1, -20.6, 1), cap, name="butt", base=2.8)
    if t >= 4:
        p.gem((x_at(-21), -22.3, 0), 2, gem, name="butt_gem")
    return pl, cap


def guide(p, at, r, ang=0.0, size=1.6, name="guide"):
    """A line guide: a small ring standing off the pole, towards the line side."""
    g = p.plate(at=(at[0], at[1], 0), rot=(0, 0, ang), name=name)
    g.paint(ring((size + .6, 0), size, size - .95), solid(r, 3.4, 1.0), .5)
    return g


def running_line(p, pts, r=WHITECORD, idx=4):
    """The line from the reel along the guides to the tip."""
    q = p.plate(name="lead")
    q.paint(curve(pts, .8, smooth=False), flat(r, idx), .5, icon=False)
    return q


def hang(p, length, r=WHITECORD, at=None, idx=4):
    """The line that hangs from the tip, as a plate turned to hang straight: draw the lure around (0, -length) on it.
    Parts named `line...` disappear in the cast model, where the game draws the real line."""
    x, y = at or p.tip
    q = p.plate(at=(x, y, 0), rot=(0, 0, HANG), name="line")
    q.icon_rot = (0, 0, 45)
    q.paint(curve([(0, 0), (0, -length)], 1), flat(r, idx), .5)
    return q


def hook(pl, y, r=STEEL, s=1.0):
    """A fish hook below the lure."""
    pl.paint(curve([(0, y), (0, y - 2.4 * s), (1.4 * s, y - 3.4 * s), (2.4 * s, y - 1.8 * s)], 1.05), flat(r, 4), .5)


def reel(p, c, R_, cap, face=None, th=2.0, hub=None, crank=True, foot=None, glow=None, name="reel"):
    """A wheel reel (the old angler's `fishing cart`): a disc on the line side of the pole, its foot clamped to it.
    face: a painter for the disc. hub: a gem ramp. Returns the disc plate (its origin is the hub)."""
    x, y = c
    px_ = p.x_at(y)
    p.box((px_ - .5, y - 1, -1), (x, y + 1, 1), cap if foot is None else foot, name=name + "_foot")
    d = p.plate(at=(x, y, 0), name=name)
    d.paint(ring((0, 0), R_), solid(cap, 2.9, 1.5), th)
    if face is not None:
        d.paint(ring((0, 0), R_ - 1), face, th - .5)
    if hub is not None:
        p.diamond((x, y), 1.6, th * 2 + 1, cap, hub, 1.1, glow=glow, gem_out=.5)
    if crank:
        p.box((x + R_ * .45, y - .6, th), (x + R_ * .45 + 1.2, y + .6, th + 2), cap, name=name + "_crank", base=3.4)
    return d


__all__ = [n for n in dir() if not n.startswith("__")]        # the theme files also use the kit's _private painters
