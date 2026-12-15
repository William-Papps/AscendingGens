"""Shared joinery: shafts, grips, pommels, tassels, talismans. Heads are never shared: each theme sculpts its own."""
from palette import *                # noqa: F401,F403
from sculpt import *                 # noqa: F401,F403
from sculpt import _smooth           # noqa: F401


def shaft(p, paint, y0=-16, y1=8, w=3, bend=0.0, r=1.5, pts=None):
    """The handle: a round bar from the pommel up into the socket; bend bows it sideways."""
    pl = p.plate(name="handle")
    pts = pts or [(0, y0), (bend, y0 + (y1 - y0) * .33), (-bend * .6, y0 + (y1 - y0) * .72), (0, y1)]
    pl.paint(curve(pts, w), paint, round_(r))
    pl.line = pts
    return pl


def grip(pl, paint, y0=-13, y1=-5, w=4, r=2.0, pts=None):
    """A wound grip slightly thicker than the shaft."""
    pl.paint(curve(pts or [(0, y0), (0, y1)], w), paint, round_(r))
    return pl


def spike_pommel(p, r, y=-16, gem=None):
    """A forged cap with a short point."""
    p.band(y + .5, r, 4, 2, name="pommel")
    p.box((-1, y - 2.5, -1), (1, y - .5, 1), r, name="pommel", base=2.8)
    if gem is not None:
        p.gem((0, y - 3.2, 0), 1.8, gem, name="pommel_gem")


def tassel(p, at, length, r, cap, sway=10, name="tassel", twin=False, w=3):
    """A silk tassel: a cord, a metal bead, then strands that spread and end unevenly."""
    t = p.plate(at=at, rot=(0, 0, sway), name=name, twin=twin)
    t.paint(curve([(0, 1), (0, -2)], 1), flat(cap, 2), .5)
    t.paint(curve([(0, -3.5), (0, -length)], [(0, w), (.8, w + .1), (1, w + .4)], mod=lambda u, s: np.where(
        (u > .86) & (np.round(s * 2) % 2 == 0), 0.9, 1.0)),
        lambda f, X, Y, px: pick(r, 3.6 - f.t * 1.3 - (np.round(X) % 2) * 1.1), 1.0)
    t.paint(curve([(0, -1.6), (0, -3.4)], w), solid(cap, 3.4), 1.5)
    return t


def talisman(p, at, length, sway=8, ink=REDCORD, w=3, name="talisman", twin=False, glow=None):
    """A paper charm: pale slip, darker border at the foot, a column of ink strokes."""
    t = p.plate(at=at, rot=(0, 0, sway), name=name, twin=twin)
    t.paint(poly([(-w / 2, 0), (w / 2, 0), (w / 2, -length), (-w / 2, -length)]),
            lambda f, X, Y, px: pick(PAPER, np.where(f.t < .12, 2, np.where(f.t > .9, 2, 4))), 0.5)
    seal = curve([(0, -1.4), (0, -length + 1.2)], 1.05)
    if glow is None:
        t.paint(seal, lambda f, X, Y, px: pick(ink, np.where(np.floor(f.t * f.L) % 3 == 2, 9, 2)), None)
    else:
        t.energy(seal, glow, waves=1, lo=1, hi=4)
    return t


def leaf(pl, at, length, ang, r=LEAF, w=3.0, thick=0.5):
    """A single leaf from `at`, pointing at `ang` degrees (counter-clockwise from +x): one half lit, one in shade."""
    a = math.radians(ang)
    ux, uy = math.cos(a), math.sin(a)
    x, y = at
    bow = length * .1 * (1 if ux < 0 else -1)
    sh = curve([(x, y), (x + ux * length * .5 + uy * bow, y + uy * length * .5 - ux * bow),
                (x + ux * length, y + uy * length)], [(0, 1.05), (.4, w), (.75, w * .62), (1, .7)])
    up = 1 if (-uy * LIGHT[0] + ux * LIGHT[1]) > 0 else -1
    pl.paint(sh, lambda f, X, Y, px: pick(r, 2.9 + np.where(f.s * up > .12, 1.0, np.where(f.s * up < -.12, -.6, .2))
                                          + (f.t > .7) * .6), thick)


BLOOM = {
    "big": ["..454..", "44.3.44", "5433345", ".43g34.", ".33g33.", ".44.44.", ".45.54."],
    "small": ["..5..", "54345", ".3g3.", ".434.", ".5.5."],
}


def blossom(p, at, size="small", r=BLOSSOM, heart=GOLD, z=2.5, name="blossom", twin=True, tilt=(0, 0, 0), thick=.5,
            bob=None, icon=True):
    """A five-petalled flower lying on the flank of the head."""
    pl = p.plate(at=(at[0], at[1], z), rot=tilt, name=name, twin=twin, bob=bob)
    Sprite(BLOOM[size], r, {"g": (heart, 4)}).place(pl, thick=thick, icon=icon)
    return pl


def shard(p, c, length, w, ang, r, depth=1.0, bob=None, name="shard", glow=False, z=0.0, twin=False, rot=(0, 0)):
    """A cut crystal splinter around centre c; with bob it floats."""
    pl = p.plate(at=(c[0], c[1], z), rot=(rot[0], rot[1], ang - 90), name=name, bob=bob, twin=twin)
    sh = curve([(0, -length / 2), (0, length / 2)], [(0, 1.0), (.3, w), (.62, w), (1, 1.0)])
    if glow:
        pl.light(sh, r, (depth, .5, .5, .5), waves=.6, lo=2.4, hi=5)
    else:
        pl.paint(sh, crystal(r, base=2.3, edge=False), (depth, .5, .5, .5))
    return pl


def curve_point(pts, t):
    """The point at t on the smooth curve through pts (for placing ornaments along a stroke)."""
    line = _smooth(pts)
    cum = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(line, axis=0).T))])
    return (float(np.interp(t * cum[-1], cum, line[:, 0])), float(np.interp(t * cum[-1], cum, line[:, 1])))
