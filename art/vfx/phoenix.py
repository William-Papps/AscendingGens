"""The phoenix of Phoenix Rebirth: a heraldic fire bird, upright, wings spread to the sides, tail streaming below.

Rest pose: the bird faces +Z with its body upright; both wings are level, straight out along +-X; the tail streamers
hang down in a fan. Wings and tail are painted feather planes facing +-Z, layered front and back for depth; the body,
neck and head are boxes. Flapping is a turn about Z at the shoulder (`wing_*1`) and the wrist (`wing_*2`).
"""
import math

import numpy as np
from PIL import Image

import paint as P
import skins as S
from kit import RigBuilder
from motifs import feather, flames
from paint import Canvas

D = 2.0


def _layer(c, d, depth, lo=0.5, hi=1.0):
    """Paints a shape over what is there (painter's order): each feather keeps its own dark edge."""
    c.I = np.where(d <= 0, lo + (hi - lo) * np.clip(-d / depth, 0, 1), c.I)


def _feathers(w, h, rows, ramp):
    """rows: lists of (bx, by, length, width, rot) painted back to front."""
    c = Canvas(w, h)
    for f in rows:
        _layer(c, feather(c, *f), f[3] * 0.34)
    return c.render(ramp, haze=None)


def wing_inner(w, h, back=False):
    """The arm of the left wing (shoulder at the left edge): long secondaries under a row of coverts."""
    a = h / w
    top = a * 0.80
    sec = [(-0.92 + 1.84 * t, top - 0.04, a * (1.30 + 0.32 * t) * (1.08 if back else 1), 0.40, math.pi - 0.10 - 0.30 * t)
           for t in (k / 6 for k in range(7))]
    cov = [(-0.95 + 1.9 * t, top, a * 0.74, 0.30, math.pi - 0.12 - 0.28 * t) for t in (k / 8 for k in range(9))]
    if back:
        return _feathers(w, h, sec, P.BLOOD)
    return P.over(_feathers(w, h, sec, P.FIRE), _feathers(w, h, cov, P.GOLD))


def wing_outer(w, h, back=False):
    """The hand of the left wing (wrist at the left edge): primaries fanning from straight down to straight out."""
    a = h / w
    top = a * 0.84
    pri = []
    for k in range(9):
        t = k / 8
        pri.append((-0.95 + 1.45 * t, top - 0.05 - 0.10 * t, a * (1.28 + 0.62 * t) * (1.08 if back else 1), 0.34,
                    math.pi - 0.30 - (math.pi / 2 - 0.42) * t ** 1.2))
    cov = [(-0.96 + 1.3 * t, top, a * (0.66 + 0.2 * t), 0.26, math.pi - 0.34 - 0.9 * t) for t in (k / 6 for k in range(7))]
    if back:
        return _feathers(w, h, pri, P.BLOOD)
    return P.over(_feathers(w, h, pri, P.FIRE), _feathers(w, h, cov, P.GOLD))


def streamer(w, h, eye=P.GOLD, seed=0):
    """A tail streamer hanging from the top edge: a long vane with an eye of light near its tip."""
    c = Canvas(w, h)
    a = h / w
    _layer(c, feather(c, 0, a * 0.97, a * 1.92, 1.7, math.pi), 0.34, lo=0.5, hi=0.95)
    for k in range(9):
        y = a * (0.7 - 0.15 * k)
        for sx in (-1, 1):
            c.I = np.where(P.seg(c, 0, y, sx * 0.62, y - 0.34, 0.03) <= 0, np.minimum(c.I, 0.55), c.I)
    e = Canvas(w, h)
    e.light(P.ring(e, 0.34, 0.05, 0, -a * 0.56), 1.0, glow=0.10)
    e.light(P.circle(e, 0.12, 0, -a * 0.56), 1.0, core=0.0, glow=0.14)
    quill = Canvas(w, h)
    quill.light(P.seg(quill, 0, a * 0.95, 0, -a * 0.3), 0.75, core=0.0, glow=0.10)
    return P.over(c.render(P.FIRE, haze=None), quill.render(P.GOLD, haze=None), e.render(eye, haze=None))


def crest(w, h, n=5):
    """A fan of crest feathers rising from the bottom centre."""
    a = h / w
    rows = [(0.0, -a * 0.96, a * (1.5 + 0.38 * math.sin(math.pi * t)), 0.36, (t - 0.5) * 1.5) for t in ((k + 0.5) / n for k in range(n))]
    return _feathers(w, h, rows, P.GOLD)


def fringe(w, h, n, seed, lean):
    """Fire streaming off a wing's trailing edge: tongues hanging from the top edge, leaning outwards (image right)."""
    c = Canvas(w, h)
    a = h / w
    d = flames(c, -0.92, 0.92, a * 0.9, a * 1.85, n, seed, lean=-lean, rot=math.pi)
    c.body(d, 0.2, lo=0.45, hi=1.0)
    return c.render(P.FIRE.bright(), haze=None)


def flip(img):
    return img.transpose(Image.FLIP_LEFT_RIGHT)


def build(kit):
    rig = RigBuilder(kit, "phoenix", tex=512, density=D, purpose="Phoenix Rebirth: the fire phoenix")
    scales, hide, sun = S.scales(S.PYRE, 4, 3), S.plain(S.PYRE), S.plain(S.SUN)
    body = rig.bone("body", (0, 0, 0))
    rig.box(body, (0, 0, 0), (6, 9, 5), scales, name="torso")
    rig.box(body, (0, 1.5, 1.6), (4.6, 6, 3.4), S.scales(S.SUN, 4, 3), name="breast")
    rig.box(body, (0, -5.2, -0.4), (4.4, 3, 3.6), hide, name="rump")
    for sx in (-1, 1):
        rig.box(body, (sx * 2.0, -7.6, 1.0), (1.0, 3.4, 1.0), sun, rot=(-28, 0, 0), key="leg", name="leg")
        rig.box(body, (sx * 2.0, -9.4, 2.4), (1.6, 0.8, 2.4), sun, key="foot", name="foot")

    neck = rig.bone("neck", (0, 4.0, 0.5), body)
    rig.box(neck, (0, 6.2, 1.2), (3.9, 5.6, 3.9), scales, rot=(14, 0, 0), origin=(0, 4, 0.5), name="neck")
    head = rig.bone("head", (0, 8.6, 2.0), neck)
    rig.box(head, (0, 10.2, 2.8), (4.8, 4.6, 5.6), S.plain(S.SUN), name="skull")
    rig.box(head, (0, 9.9, 7.2), (2.2, 1.7, 4.4), S.plain(S.IVORY), rot=(8, 0, 0), name="beak")
    rig.box(head, (0, 9.2, 9.6), (1.4, 1.4, 1.4), S.plain(S.IVORY), rot=(40, 0, 0), name="hook")
    for sx in (-1, 1):
        rig.box(head, (sx * 2.45, 10.9, 4.0), (0.4, 1.3, 1.8), S.glow(S.JADE), emissive=True, key="eye", name="eye")
    cr = crest(20, 18)
    crb = rig.bone("crest", (0, 12.2, 0.4), head, lit=True)
    rig.plane(crb, (0, 16.7, 0.4), (10, 9), cr, axis="z", key="crest", name="crest")
    rig.plane(head, (0, 15.2, -0.6), (10, 9), cr, axis="x", key="crest", name="crest_side")
    low = rig.bone("beak_low", (0, 9.2, 4.9), head, tier="REDUCED")
    rig.box(low, (0, 8.8, 6.8), (1.7, 0.8, 3.6), S.plain(S.IVORY), name="beak_low")

    inner, inner_b = wing_inner(34, 34), wing_inner(36, 36, back=True)
    outer, outer_b = wing_outer(48, 52), wing_outer(50, 54, back=True)
    fr_in, fr_out = fringe(40, 54, 6, 11, 0.0), fringe(60, 76, 8, 23, 0.34)
    for side, sx in (("l", 1), ("r", -1)):
        mirror = (lambda im: im) if sx > 0 else flip
        w1 = rig.bone(f"wing_{side}1", (sx * 3, 3, 0), body)
        rig.rod(w1, (sx * 3, 3, 0), (sx * 19.5, 3.6, 0), 1.6, sun, key="arm", name="arm")
        f1 = rig.bone(f"wing_{side}1f", (sx * 3, 3, 0), w1, lit=True)
        rig.plane(f1, (sx * 11.2, -8.5, -2.2), (20, 27), mirror(fr_in), axis="z", key=f"fringe_in_{side}", name="inner_fire")
        rig.plane(f1, (sx * 11.2, -4.4, -1.1), (18, 18), mirror(inner_b), axis="z", key=f"inner_b_{side}", name="inner_back")
        rig.plane(f1, (sx * 11.0, -4.0, 0.9), (17, 17), mirror(inner), axis="z", key=f"inner_{side}", name="inner")
        w2 = rig.bone(f"wing_{side}2", (sx * 19, 3.6, 0), w1)
        rig.rod(w2, (sx * 19, 3.6, 0), (sx * 35, 5.2, 0), 1.2, sun, key="hand", name="hand")
        f2 = rig.bone(f"wing_{side}2f", (sx * 19, 3.6, 0), w2, lit=True)
        rig.plane(f2, (sx * 31.5, -11.5, -2.4), (30, 38), mirror(fr_out), axis="z", key=f"fringe_out_{side}", name="outer_fire")
        rig.plane(f2, (sx * 30.6, -7.6, -1.1), (25, 27), mirror(outer_b), axis="z", key=f"outer_b_{side}", name="outer_back")
        rig.plane(f2, (sx * 30.4, -7.2, 0.9), (24, 26), mirror(outer), axis="z", key=f"outer_{side}", name="outer")

    # the tail: five streamers hanging from the rump; the animation fans them out (the rest pose has them all straight down)
    long, short = streamer(14, 56), streamer(12, 44, eye=P.JADE)
    tc = rig.bone("tail_c", (0, -5.5, -1.0), body, lit=True)
    rig.plane(tc, (0, -5.5 - 14, -1.0), (7, 28), long, axis="z", key="long", name="streamer")
    for side, sx in (("l", 1), ("r", -1)):
        t1 = rig.bone(f"tail_{side}", (sx * 1.2, -5.5, -1.3), body, lit=True)
        rig.plane(t1, (sx * 1.2, -5.5 - 12.5, -1.3), (6.5, 25), long, axis="z", key="long", name="streamer")
        t2 = rig.bone(f"tail_{side}2", (sx * 2.0, -5.0, -1.6), body, tier="REDUCED", lit=True)
        rig.plane(t2, (sx * 2.0, -5.0 - 10, -1.6), (5.5, 20), short, axis="z", key="short", name="streamer")
    rig.finish(placeholder="BLAZE_POWDER")
    return rig


def previews(rig):
    from kit import PREVIEW
    rig.render(PREVIEW / "phoenix_front.png", yaw=0, pitch=4, size=(900, 640))
    rig.render(PREVIEW / "phoenix_34.png", yaw=35, pitch=14, size=(900, 640))
