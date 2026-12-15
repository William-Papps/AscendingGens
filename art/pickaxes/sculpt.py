"""Sculpting kit for the pickaxe collection: painted pixel plates with per-texel thickness, real 3D fittings, animated
energy and floating shards, plus a hand-scaled inventory icon drawn from the same design.

    p = Pick("jade_pickaxe_5")
    head = p.plate()
    head.paint(curve([(-2, 9), (-9, 10), (-15, 4)], [6, 5, .6]), blade(JADE), thick=(2.0, .5))
    p.box((-2, 7, -2), (2, 11, 2), GOLD, rot=(0, 0, 45))
    p.build(out_dir).export(pack, "ascending", "tools/jade_pickaxe_5", displays)

Units: one model unit = one texel everywhere (no mixels). The pickaxe stands upright: handle along y (pommel near
y = -16, socket near y = 9), head in the x-y plane, the long beak towards -x (it points away from the player in first
person), thickness along z. Shapes are vector functions, so a design can be rasterised again at icon scale: the
inventory icon is redrawn pixel by pixel from the same drawing, never a shrunken screenshot.

A plate is a pixel canvas. Every painted texel stores a colour, a half thickness and, for energy lines, an animation
phase. Meshing merges texels of equal thickness into boxes: thin cutting edges, thick spines, stepped bevels.
"""
import json
import math
import os
import pathlib
import sys

import numpy as np
from PIL import Image

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(ROOT / "tools" / "objcubed"))
from bbmodel import BBModel, _rot_matrix      # noqa: E402

LIGHT = np.array([-0.55, 0.835])     # from the top left
MIN_HALF = 0.0                       # thinnest half width of a stroke; raised while an icon is drawn (Pick.icon_min)
GLOW_FRAMES = 16
BOB_FRAMES = 8


# ------------------------------------------------------------------------------------------------ colour
def ramp(*hexes):
    """Dark to light. Six steps: outline, deep, shade, base, light, highlight."""
    c = np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in hexes], float)
    if len(c) != 6:
        raise ValueError(f"a ramp has six steps, got {len(c)}")
    return c


def pick(rmp, v):
    """Quantised ramp lookup: clean clusters, no blending."""
    return rmp[np.clip(np.floor(np.asarray(v) + 0.5).astype(int), 0, 5)]


def hash2(a, b, seed=0):
    a, b = np.asarray(a).astype(np.int64), np.asarray(b).astype(np.int64)
    h = (a * 374761393 + b * 668265263 + seed * 1274126177) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


# ------------------------------------------------------------------------------------------------ shapes
class F:
    """Fields of a shape on a pixel grid: inside mask, t along (0..1), s across (-1..1), d distance to the edge,
    (nx, ny) outward edge direction, L length in units."""

    def __init__(self, inside, t, s, d, nx, ny, L):
        self.inside, self.t, self.s, self.d, self.nx, self.ny, self.L = inside, t, s, d, nx, ny, L


def _linear(pts, n=160):
    p = np.array(pts, float)
    cum = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(p, axis=0).T))])
    u = np.linspace(0, cum[-1], n)
    return np.stack([np.interp(u, cum, p[:, 0]), np.interp(u, cum, p[:, 1])], 1)


def _smooth(pts, n=160):
    """Catmull-Rom through the control points."""
    p = np.array(pts, float)
    if len(p) == 2:
        return _linear(p, n)
    q = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    out, segs = [], len(p) - 1
    per = max(8, n // segs)
    for i in range(segs):
        a, b, c, d = q[i], q[i + 1], q[i + 2], q[i + 3]
        u = np.linspace(0, 1, per, endpoint=i == segs - 1)[:, None]
        out.append(0.5 * (2 * b + (c - a) * u + (2 * a - 5 * b + 4 * c - d) * u ** 2
                          + (3 * b - 3 * c + d - a) * u ** 3))
    return np.vstack(out)


def curve(pts, widths, smooth=True, mod=None):
    """A tapered stroke along a smooth curve. widths: values spread evenly over the length, or (t, w) pairs.
    s is +1 on the left of the direction of travel. mod(t, s) scales the width locally (barbs, notches, teeth)."""
    line = _smooth(pts) if smooth else _linear(pts)
    cum = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(line, axis=0).T))])
    L = cum[-1]
    T = cum / L
    if isinstance(widths, (int, float)):
        widths = [widths, widths]
    if isinstance(widths[0], (tuple, list)):
        wt, wv = zip(*widths)
    else:
        wt, wv = np.linspace(0, 1, len(widths)), widths
    tan = np.gradient(line, axis=0)
    tan /= np.maximum(np.hypot(tan[:, 0], tan[:, 1]), 1e-9)[:, None]

    def ev(X, Y):
        dx, dy = X[..., None] - line[:, 0], Y[..., None] - line[:, 1]
        i = np.argmin(dx * dx + dy * dy, axis=-1)
        ex, ey = X - line[i, 0], Y - line[i, 1]
        tx, ty = tan[i, 0], tan[i, 1]
        dist = np.hypot(ex, ey)
        side = np.sign(tx * ey - ty * ex)
        t = T[i]
        w = np.maximum(np.interp(t, wt, wv) / 2, MIN_HALF)
        if mod is not None:
            w = w * mod(t, np.clip(side * dist / np.maximum(w, 1e-6), -1, 1))
        s = np.clip(side * dist / np.maximum(w, 1e-6), -9, 9)
        # the stroke is cut square at its root; at the tip it ends in its width
        along = ex * tx + ey * ty
        cut = ((i == 0) & (along < -0.01)) | ((i == len(line) - 1) & (along > max(wv[-1] / 2, .35)))
        n = np.maximum(dist, 1e-6)
        return F((dist <= w) & ~cut, t, s, w - dist, ex / n, ey / n, L)
    return ev


def poly(pts, axis=None):
    """A closed polygon. axis ((x0,y0),(x1,y1)) gives t; default bottom to top of its bounds."""
    P = np.array(pts, float)
    lo, hi = P.min(0), P.max(0)
    a = np.array(axis if axis is not None else (((lo[0] + hi[0]) / 2, lo[1]), ((lo[0] + hi[0]) / 2, hi[1])), float)
    ad = a[1] - a[0]
    L = float(np.hypot(*ad))
    ad = ad / max(L, 1e-6)
    half = max(1e-6, np.abs((P - a[0]) @ np.array([-ad[1], ad[0]])).max())

    def ev(X, Y):
        inside = np.zeros(X.shape, bool)
        best = np.full(X.shape, 1e9)
        nx, ny = np.zeros(X.shape), np.zeros(X.shape)
        for k in range(len(P)):
            (x0, y0), (x1, y1) = P[k], P[(k + 1) % len(P)]
            if y0 != y1:
                inside ^= ((y0 > Y) != (y1 > Y)) & (X < (x1 - x0) * (Y - y0) / (y1 - y0) + x0)
            ex, ey = x1 - x0, y1 - y0
            u = np.clip(((X - x0) * ex + (Y - y0) * ey) / max(ex * ex + ey * ey, 1e-9), 0, 1)
            qx, qy = x0 + u * ex - X, y0 + u * ey - Y
            d = np.hypot(qx, qy)
            m = d < best
            best = np.where(m, d, best)
            nx = np.where(m, qx / np.maximum(d, 1e-6), nx)
            ny = np.where(m, qy / np.maximum(d, 1e-6), ny)
        rx, ry = X - a[0][0], Y - a[0][1]
        return F(inside, np.clip((rx * ad[0] + ry * ad[1]) / max(L, 1e-6), 0, 1), (-rx * ad[1] + ry * ad[0]) / half,
                 best, nx, ny, L)
    return ev


def ring(c, r_out, r_in=0.0, start=None, end=None, sy=1.0):
    """A disc or ring (or an arc of one, degrees counter-clockwise from +x). t runs around it, s across the band."""
    def ev(X, Y):
        dx, dy = X - c[0], (Y - c[1]) / sy
        r = np.hypot(dx, dy)
        a = np.degrees(np.arctan2(dy, dx)) % 360
        inside = (r <= r_out) & (r >= r_in)
        if start is not None:
            span = (end - start) % 360 or 360
            rel = (a - start) % 360
            inside &= rel <= span
            t = np.clip(rel / span, 0, 1)
        else:
            t = a / 360
        mid, half = (r_out + r_in) / 2, max((r_out - r_in) / 2, 1e-6)
        d = np.minimum(r_out - r, r - r_in) if r_in > 0 else r_out - r
        out = np.where((r > mid) | (r_in <= 0), 1.0, -1.0)
        n = np.maximum(r, 1e-6)
        s = (r - mid) / half if r_in > 0 else r / r_out
        return F(inside, t, s, d, out * dx / n, out * dy / n, math.tau * mid)
    return ev


def minus(a, b):
    """Shape a with shape b cut out of it."""
    def ev(X, Y):
        f, g = a(X, Y), b(X, Y)
        f.inside = f.inside & ~g.inside
        dd = np.maximum(-g.d, 0)
        use = dd < f.d
        f.nx, f.ny = np.where(use, -g.nx, f.nx), np.where(use, -g.ny, f.ny)
        f.d = np.where(use, dd, f.d)
        return f
    return ev


def mirror(shape):
    """The same shape flipped to the other side of the handle (t and s keep their meaning)."""
    def ev(X, Y):
        f = shape(-X, Y)
        f.nx = -f.nx
        return f
    return ev


def moved(shape, dx=0.0, dy=0.0, rot=0.0, scale=1.0, about=(0, 0)):
    """A turned / scaled copy (around `about`), then moved by dx, dy."""
    a = math.radians(rot)
    ca, sa = math.cos(a), math.sin(a)

    def ev(X, Y):
        x, y = X - dx - about[0], Y - dy - about[1]
        f = shape((x * ca + y * sa) / scale + about[0], (-x * sa + y * ca) / scale + about[1])
        f.nx, f.ny = f.nx * ca - f.ny * sa, f.nx * sa + f.ny * ca
        f.d = f.d * scale
        f.L *= scale
        return f
    return ev


class Sprite:
    """Hand-placed pixels: rows of ramp digits (0-5), letters pick another ramp by name, '.' is empty.
    Drawn centred on `at`; place(plate) paints it. Other ramps: {"a": (ramp, index)}."""

    def __init__(self, rows, r, other=None):
        self.rows, self.r, self.other = rows, r, other or {}
        self.h, self.w = len(rows), max(len(x) for x in rows)

    def place(self, pl, at=(0, 0), thick=0.5, flip=False, icon=True):
        cols, full = np.zeros((self.h, self.w, 3)), np.zeros((self.h, self.w), bool)
        for y, row in enumerate(self.rows):
            for x, c in enumerate(row):
                if c in ". ":
                    continue
                full[y, x] = True
                cols[y, x] = self.r[int(c)] if c.isdigit() else self.other[c][0][self.other[c][1]]

        def idx(X, Y):
            u = (X - at[0]) * (-1 if flip else 1) + (self.w - 1) / 2
            v = (at[1] - Y) + (self.h - 1) / 2
            return np.floor(u + .5).astype(int), np.floor(v + .5).astype(int)

        def shape(X, Y):
            x, y = idx(X, Y)
            ok = (x >= 0) & (x < self.w) & (y >= 0) & (y < self.h)
            ins = ok & full[np.clip(y, 0, self.h - 1), np.clip(x, 0, self.w - 1)]
            z = np.zeros(X.shape)
            return F(ins, z + .5, z, z + 1, z, z, 1.0)

        def paint(f, X, Y, px):
            x, y = idx(X, Y)
            return cols[np.clip(y, 0, self.h - 1), np.clip(x, 0, self.w - 1)]
        pl.paint(shape, paint, thick, icon=icon)
        return pl


# ------------------------------------------------------------------------------------------------ painters
# a painter maps (fields, X, Y, px) to an RGB array. px = model units per pixel (1 on the model, about 1.1 on the icon).
def _bevel(f, px, width, strength):
    lam = f.nx * LIGHT[0] + f.ny * LIGHT[1]
    return np.where(f.d < width * px, lam * strength, 0.0)


def blade(r, edge=1, base=2.6, sheen=0.0, ridge=0.0, grad=1.3, bevel=1.0, groove=None, edge_ramp=None, period=15,
          edge_w=1.05):
    """A sharpened blade: dark at the socket, pale along the cutting edge and at the tip.
    edge: +1 / -1 = which side (s) is sharpened, 0 = both, None = none. ridge: a lit spine line. groove: (s, half
    width) of a dark fuller with a lit lower lip. sheen: diagonal metal / jade reflections."""
    def f_(f, X, Y, px):
        v = base + (f.t - 0.45) * grad + _bevel(f, px, 1.15, bevel)
        if sheen:
            q = ((X * 0.9 - Y) / period) % 1.0         # one broad reflection and a thin one beside it
            v = v + sheen * ((q < 0.2) | ((q > 0.3) & (q < 0.37)))
        if ridge:
            v = np.where(np.abs(f.s) < 0.16 + 0.1 * px, v + ridge, v)
        if groove is not None:
            gs, gw = groove
            v = np.where(np.abs(f.s - gs) < gw, v - 1.4, v)
            v = np.where((f.s < gs - gw) & (f.s > gs - 2.2 * gw), v + 0.8, v)
        col = pick(r, v)
        if edge is not None:
            on = f.d < edge_w * px
            near = (f.d < (edge_w + 1.05) * px) & ~on
            if edge:
                on &= f.s * edge > 0
                near &= f.s * edge > 0
            er = r if edge_ramp is None else edge_ramp
            col = np.where(near[..., None], pick(er, np.maximum(v, 3.0 + f.t * 1.0)), col)
            col = np.where(on[..., None], pick(er, 4.0 + f.t * 1.2), col)
        return col
    return f_


def solid(r, base=3.0, bevel=1.2, width=1.1, grad=0.0):
    """A plain forged part with bevelled edges."""
    return lambda f, X, Y, px: pick(r, base + (f.t - .5) * grad + _bevel(f, px, width, bevel))


def wood(r, base=2.7, seed=1, knots=0.0):
    """Grain runs along the shaft in long broken streaks, lit on the left."""
    def f_(f, X, Y, px):
        u = f.t * f.L
        lane = np.floor(f.s * 2.5)
        streak = hash2(lane + 9, np.floor((u + lane * 2.3) / 5.0), seed)
        v = base + f.s * 0.9 + np.where(streak > 0.72, 0.9, np.where(streak < 0.28, -0.9, 0))
        if knots:
            k = hash2(np.floor(u / 6), 3, seed) < knots
            v = np.where(k & (np.abs(f.s) < .5) & (np.abs(u % 6 - 3) < 1), v - 1.6, v)
        return pick(r, v)
    return f_


def wrap(r, pitch=4.0, base=3.0, slant=1.0):
    """Leather or cord wound around the grip: clean diagonal turns, lit on the upper edge, dark between them."""
    def f_(f, X, Y, px):
        u = (np.round(f.t * f.L) + np.round(X) * slant) % pitch
        v = base + f.s * 0.8 + np.where(u >= pitch - 1, 1.0, 0)
        return pick(r, np.where(u < 1, 1.0, v))
    return f_


def bar(r, base=3.0, tone=1.1, seg=0.0):
    """A polished round shaft lit on the left; seg: a dark joint every `seg` units with a lit lip above it."""
    def f_(f, X, Y, px):
        v = base + f.s * tone
        if seg:
            u = (f.t * f.L) % seg
            v = np.where(u < 1, v - 1.6, np.where(u < 2, v + 1.0, v))
        return pick(r, v)
    return f_


def scales(r, size=3.0, base=3.0, cols=2.0, belly=None):
    """Overlapping scales in staggered rows, lit lip and dark seam. belly: a ramp for the s < -0.45 side."""
    def f_(f, X, Y, px):
        u = f.t * f.L
        row = np.floor(u / size)
        fx, fu = (f.s * cols + (row % 2) * 0.5) % 1.0, (u / size) % 1.0
        v = base + f.s * 0.7 + np.where(fu > 0.62, 1.0, 0) - np.where((fu < 0.34) | (fx < 0.18), 1.4, 0)
        c = pick(r, v)
        if belly is not None:
            bv = 3.2 - np.where((u % 2) < 1, 1.0, 0) + f.s * .4
            c = np.where((f.s < -.45)[..., None], pick(belly, bv), c)
        return c
    return f_


def feather(r, base=3.2, barb=2.6, tip=None, tip_at=.64):
    """A feather: pale quill, slanted barbs, darker near the root; tip = a ramp for the last third."""
    def f_(f, X, Y, px):
        u = f.t * f.L
        b = ((u - np.abs(f.s) * 2.2) % barb) < 0.95
        v = base + (f.t - .4) * 1.2 - b * 1.0 + _bevel(f, px, 1.0, .7)
        v = np.where(np.abs(f.s) < .2, v + 1.2, v)
        c = pick(r, v)
        if tip is not None:
            c = np.where((f.t > tip_at)[..., None], pick(tip, v), c)
        return c
    return f_


def crystal(r, base=3.0, edge=True, flip=False):
    """A cut crystal: one lit facet, one shaded facet, a bright ridge between them, a pale point."""
    def f_(f, X, Y, px):
        s = -f.s if flip else f.s
        lit = s > 0.1
        v = base + np.where(lit, .9, -.9) + (f.t - .5) * 1.6
        v = np.where(hash2(np.floor(f.t * f.L / 3), lit, 5) > .7, v + .8, v)
        v = np.where(np.abs(s - .1) < .17 + .08 * px, base + 2.0, v)
        if edge:
            v = np.where(f.d < px * .9, v - .9, v)
        return pick(r, v)
    return f_


def stone(r, base=2.8, seed=3, size=3.4):
    """Chiselled rock: flat angular facets, each one tone, with lit upper edges."""
    def f_(f, X, Y, px):
        a, b = np.floor((X + Y * .55) / size), np.floor((Y - X * .35) / size)
        v = base + (hash2(a, b, seed) - .5) * 2.2 + _bevel(f, px, 1.2, 1.2)
        v = np.where(((Y - X * .35) / size) % 1 > 1 - 1 / size, v + .6, v)
        return pick(r, v)
    return f_


def flame(r, base=2.6):
    """Fire: hottest at the root and core, cooler towards the edges and tips."""
    return lambda f, X, Y, px: pick(r, base + 2.4 * (1 - f.t) - np.abs(f.s) * 1.6)


def flat(r, idx=3):
    return lambda f, X, Y, px: np.broadcast_to(r[idx], X.shape + (3,))


# ------------------------------------------------------------------------------------------------ thickness
def lens(root, tip=0.5, rim=0.5, step=1.0, ease=1.0):
    """Half thickness of a blade: `rim` at the edge, one `step` more each texel inwards, at most root -> tip."""
    def h(f, px):
        top = root + (tip - root) * np.clip(f.t, 0, 1) ** ease
        return np.minimum(top, rim + step * np.floor(np.maximum(f.d, 0)))
    return h


def slab(h):
    return lambda f, px: np.full(f.t.shape, float(h))


def round_(r):
    """A round bar: thickest along its middle."""
    return lambda f, px: np.where(np.abs(f.s) < .55, r, r - .5)


# ------------------------------------------------------------------------------------------------ plate
class Plate:
    def __init__(self, at, rot, bounds, name, bob=None, twin=False):
        self.at, self.rot, self.bounds, self.name, self.bob, self.twin = at, rot, bounds, name, bob, twin
        self.ops = []
        self.in_icon = True
        self.icon_rot = None         # another rotation in the icon (a fishing line hangs straight down there)

    @staticmethod
    def _thick(t):
        return lens(*t) if isinstance(t, tuple) else slab(t) if isinstance(t, (int, float)) else t

    def paint(self, shape, paint, thick=None, z=0, icon=True):
        """thick: a thickness function, a (root, tip, ...) lens, a number, or None = keep what is there (surface
        detail, clipped to existing texels). z: adds to the thickness. icon=False leaves it out of the icon."""
        self.ops.append((shape, paint, self._thick(thick), None, z, icon))
        return self

    def energy(self, shape, r, waves=1.0, speed=1, lo=2, hi=5, z=0.0, icon=True):
        """Animated energy on the surface (clipped to existing texels): brightness travels along t."""
        self.ops.append((shape, r, None, (waves, speed, lo, hi), z, icon))
        return self

    def light(self, shape, r, thick, waves=1.0, speed=1, lo=2, hi=5, icon=True):
        """A self-lit part of its own (flames, cores, crystals): colour and thickness, animated."""
        self.ops.append((shape, r, self._thick(thick), (waves, speed, lo, hi), 0, icon))
        return self

    def motion(self, shape, fn, thick=None, z=0.0, icon=True):
        """A self-lit part with its own animation: fn(X, Y, px, phase 0..1) returns the colours of a frame."""
        self.ops.append((shape, fn, self._thick(thick), "fn", z, icon))
        return self

    def raster(self, X, Y, px, icon=False):
        sh = X.shape
        col, half = np.zeros(sh + (3,)), np.zeros(sh)
        gl, gphase = np.full(sh, -1, int), np.zeros(sh)
        specs = []
        for shape, paint, thick, en, z, ic in self.ops:
            if icon and not ic:
                continue
            f = shape(X, Y)
            m = f.inside.copy()
            if thick is None:
                m &= half > 0
            if not m.any():
                continue
            if en is None:
                col = np.where(m[..., None], paint(f, X, Y, px), col)
                gl = np.where(m, -1, gl)
            elif en == "fn":
                specs.append((paint, None, px, 0, 0, np.stack([X, Y], -1)))
                gl = np.where(m, len(specs) - 1, gl)
            else:
                specs.append((paint, *en, np.abs(f.s)))
                gl = np.where(m, len(specs) - 1, gl)
                gphase = np.where(m, f.t, gphase)
            if thick is not None:
                half = np.where(m, np.maximum(0.5, np.round(thick(f, px) * 2) / 2), half)
            if z:
                half = np.where(m, np.maximum(half + z, .25), half)
        return col, half, gl, gphase, specs

    @staticmethod
    def glow_frame(gl, gphase, specs, k, n):
        col = np.zeros(gl.shape + (3,))
        for i, (r, waves, speed, lo, hi, sa) in enumerate(specs):
            m = gl == i
            if not m.any():
                continue
            if waves is None:
                col = np.where(m[..., None], r(sa[..., 0], sa[..., 1], speed, k / n), col)
                continue
            ph = (gphase * waves - speed * k / n) % 1.0
            v = lo + (hi - lo) * (0.5 + 0.5 * np.cos(math.tau * ph)) ** 1.4
            v = v - np.clip(sa - .45, 0, 1) * 1.2
            # smooth between ramp steps: the light swells, it doesn't flicker
            i0 = np.clip(np.floor(v).astype(int), 0, 4)
            fr = np.clip(v - i0, 0, 1)[..., None]
            col = np.where(m[..., None], r[i0] * (1 - fr) + r[i0 + 1] * fr, col)
        return col


class Pick:
    """One pickaxe: plates, boxes, and the three textures (painted, energy, floating)."""

    def __init__(self, name):
        self.name = name
        self.order = []
        self.icon_scale = None
        self.fp = {}             # first-person adjustments for the display transform
        self.frames = GLOW_FRAMES
        self.icon_min = 0.0     # icon strokes are at least this many pixels wide
        self.cast = None        # a name prefix: parts left out of the second, `_cast` model (a rod's hanging line)

    def plate(self, at=(0, 0, 0), rot=(0, 0, 0), bounds=(-23, -23, 24, 24), name="head", bob=None, twin=False):
        """at/rot: where the plate's own origin sits and how it is turned. bob: (amplitude, phase) lets the whole
        plate float. twin: a second copy mirrored to the other side of the z = 0 plane (wings, horns, ears)."""
        p = Plate(at, rot, bounds, name, bob, twin)
        self.order.append(p)
        return p

    def box(self, frm, to, r, rot=(0, 0, 0), origin=None, name="fitting", base=3.0, glow=None, emblem=None,
            icon=True, bob=None, twin=False, style="bevel"):
        """A solid fitting with bevelled, painted faces. glow: (lo, hi) pulses with the energy texture.
        emblem: rows of ramp digits painted in the middle of the front and back face."""
        o_ = origin or tuple((a + c) / 2 for a, c in zip(frm, to))
        e = 0.03 + 0.02 * (len(self.order) % 5)      # a hair of inflation, different each time: nothing is coplanar
        b = dict(frm=tuple(v - e for v in frm), to=tuple(v + e for v in to), r=r, rot=rot,
                 origin=o_, name=name, base=base, glow=glow,
                 emblem=emblem, icon=icon, bob=bob, style=style)
        self.order.append(b)
        if twin:
            o = b["origin"]
            self.box((frm[0], frm[1], -to[2]), (to[0], to[1], -frm[2]), r, (-rot[0], -rot[1], rot[2]),
                     (o[0], o[1], -o[2]), name + "_b", base, glow, emblem, False, bob, False, style)
        return self

    # ---------------------------------------------------------------- fittings made of boxes
    def band(self, y, r, w=4.0, h=2.0, d=None, x=0.0, name="band", rot=0.0, base=3.0):
        """A ring around the shaft: an octagonal collar of two crossed boxes."""
        d = w if d is None else d
        o = (x, y, 0)
        self.box((x - w / 2, y - h / 2, -d / 2 + .5), (x + w / 2, y + h / 2, d / 2 - .5), r, (0, 0, rot), o, name,
                 base=base)
        self.box((x - w / 2 + .5, y - h / 2, -d / 2), (x + w / 2 - .5, y + h / 2, d / 2), r, (0, 0, rot), o, name,
                 base=base + .2)

    def diamond(self, c, size, depth, r, gem=None, gem_size=None, name="socket", glow=(3, 5), gem_out=.75):
        """A square socket standing on its corner, with a gem set into both faces."""
        x, y = c
        h = size / 2
        self.box((x - h, y - h, -depth / 2), (x + h, y + h, depth / 2), r, (0, 0, 45), (x, y, 0), name)
        if gem is not None:
            g = (gem_size or size * .5) / 2
            self.box((x - g, y - g, -depth / 2 - gem_out), (x + g, y + g, depth / 2 + gem_out), gem, (0, 0, 45),
                     (x, y, 0), name + "_gem", glow=glow, style="gemcut")

    def gem(self, c, size, r, rot=(35, 45, 0), name="gem", glow=(2.6, 5), bob=None):
        h = size / 2
        self.box(tuple(v - h for v in c), tuple(v + h for v in c), r, rot, tuple(c), name, glow=glow, bob=bob,
                 style="gemcut")

    # ---------------------------------------------------------------- build
    def build(self, out_dir):
        main, glow, bob = Sheet("main"), Sheet("glow"), Sheet("bob")
        els = []       # (name, frm, to, rot, origin, faces{face: (sheet, rect)}, emissive)
        for item in self.order:
            els += (self._mesh_plate if isinstance(item, Plate) else self._mesh_box)(item, main, glow, bob)
        size = main.pack()
        for s in (glow, bob):
            if s.rects:
                s.pack()
        self.sheets = {"main": main, "glow": glow, "bob": bob}
        self.els = els
        # ---- the editable Blockbench project: one texture per sheet, the first frame of the animated ones
        m = BBModel(self.name, size, size)
        tex = {"main": m.texture(self.name, main.image(0))}
        for s, suffix in ((glow, "_glow"), (bob, "_float")):
            if s.rects:
                tex[s.name] = m.texture(self.name + suffix, s.image(0))
        groups = {}
        for name, frm, to, rot, org, faces, em in els:
            if name not in groups:
                groups[name] = m.group(name, (0, 0, 0))
            c = m.cube(groups[name], frm, to, {}, rotation=rot, origin=org, name=name, emissive=em)
            for f, (s, r) in faces.items():
                k = size / s.size            # Blockbench UVs are in project units
                c.faces[f] = {"uv": [round(v * k, 4) for v in Sheet.uv(r)], "texture": tex[s.name]}
        os.makedirs(out_dir, exist_ok=True)
        m.save(os.path.join(out_dir, self.name + ".bbmodel"))
        return self

    def _mesh_plate(self, p, main, glow, bob):
        x0, y0, x1, y1 = p.bounds
        # texel centres sit on whole units, so shafts and spines are an odd number of texels wide and symmetric
        X, Y = np.meshgrid(np.arange(x0, x1) * 1.0, np.arange(y0, y1) * 1.0)
        col, half, gl, gph, specs = p.raster(X, Y, 1.0)
        if not (half > 0).any():
            return []
        rows, cols = np.where(half > 0)
        r0, r1, c0, c1 = rows.min(), rows.max() + 1, cols.min(), cols.max() + 1
        col, half, gl, gph = (a[r0:r1, c0:c1] for a in (col, half, gl, gph))
        specs = [s[:5] + (s[5][r0:r1, c0:c1],) for s in specs]
        k_ = self.order.index(p) % 12
        eps = 0.011 * k_             # plates overlap: a hair of offset each keeps equal depths from z-fighting
        ox, oy = float(x0 + c0) - .5 + eps * .6, float(y0 + r0) - .5 + eps * .6
        H, W = half.shape

        def flip(a):
            return a[::-1]
        out = []
        isg = gl >= 0
        variants, regs, reg_main, reg_glow, gb = [], [], None, None, None
        if p.bob is not None:
            still = np.where(isg[..., None], Plate.glow_frame(gl, gph, specs, 0, 1), col) if isg.any() else col
            variants = _bob_variants(p.bob)
            for _, vis in variants:
                regs.append(bob.add(W, H, lambda k, v=vis: _rgba(flip(still), flip(half > 0), v[k % BOB_FRAMES])))
        else:
            if (~isg & (half > 0)).any():
                reg_main = main.add(W, H, lambda k: _rgba(flip(col), flip((half > 0) & ~isg)))
            if isg.any():
                gr, gc = np.where(isg)
                gb = (gr.min(), gr.max() + 1, gc.min(), gc.max() + 1)
                sl = np.s_[gb[0]:gb[1], gb[2]:gb[3]]
                gspecs = [s[:5] + (s[5][sl],) for s in specs]
                reg_glow = glow.add(gb[3] - gb[2], gb[1] - gb[0], lambda k: _rgba(
                    flip(Plate.glow_frame(gl[sl], gph[sl], gspecs, k, self.frames)), flip(isg[sl])))
        done = np.zeros_like(half, bool)
        key = half * 2 + (isg * 100 if p.bob is None else 0)
        rects = []
        for r in range(H):
            for c in range(W):
                if done[r, c] or half[r, c] <= 0:
                    continue
                k = key[r, c]
                free = (key == k) & ~done
                w = 1
                while c + w < W and free[r, c + w]:
                    w += 1
                h = 1
                while r + h < H and free[r + h, c:c + w].all():
                    h += 1
                h2 = 1                       # growing upwards first may give a larger box
                while r + h2 < H and free[r + h2, c]:
                    h2 += 1
                w2 = 1
                while c + w2 < W and free[r:r + h2, c + w2].all():
                    w2 += 1
                if w2 * h2 > w * h:
                    w, h = w2, h2
                done[r:r + h, c:c + w] = True
                rects.append((r, c, h, w, k >= 100))
        pad = np.pad(half, 1)
        if p.bob is not None:        # drifting parts are nudged inside the item model limits (-24..24 around the centre)
            amp = p.bob[0] / 2 + .05
            x, y, z = p.at
            x += max(0, -23.9 - (x + ox)) - max(0, x + ox + W - 23.9)
            y += max(0, -23.9 - (y + oy - amp)) - max(0, y + oy + H + amp - 23.9)
            p.at = (x, y, z)
        copies = [(1, p.at, p.rot)]
        if p.twin:
            copies.append((-1, (p.at[0], p.at[1], -p.at[2]), (-p.rot[0], -p.rot[1], p.rot[2])))
        for sign, at, rt in copies:
            for r, c, h, w, g in rects:
                hz = float(half[r, c])
                x, y = at[0] + ox + c, at[1] + oy + r
                frm, to = (x, y, at[2] - hz - eps), (x + w, y + h, at[2] + hz + eps)
                pr, pc = r + 1, c + 1
                vis = {"south": True, "north": True,
                       "west": (pad[pr:pr + h, pc - 1] < hz).any(), "east": (pad[pr:pr + h, pc + w] < hz).any(),
                       "down": (pad[pr - 1, pc:pc + w] < hz).any(), "up": (pad[pr + h, pc:pc + w] < hz).any()}

                def mk(reg, rr, cc, HH):
                    s, (u0, v0) = reg
                    top, bot, u, uu = v0 + (HH - rr - h), v0 + (HH - rr), u0 + cc, u0 + (cc + w)
                    fs = {"south": (u, top, uu, bot), "north": (uu, top, u, bot), "west": (u, top, u + 1, bot),
                          "east": (uu - 1, top, uu, bot), "up": (u, top, uu, top + 1), "down": (u, bot - 1, uu, bot)}
                    return {f: (s, rect) for f, rect in fs.items() if vis[f]}
                nm = p.name + ("_b" if sign < 0 else "")
                if p.bob is not None:
                    for (dy, _), reg in zip(variants, regs):
                        out.append((nm + "_float", (frm[0], frm[1] + dy, frm[2]), (to[0], to[1] + dy, to[2]), rt,
                                    (at[0], at[1] + dy, at[2]), mk(reg, r, c, H), True))
                elif g:
                    out.append((nm + "_energy", frm, to, rt, tuple(at),
                                mk(reg_glow, r - gb[0], c - gb[2], gb[1] - gb[0]), True))
                else:
                    out.append((nm, frm, to, rt, tuple(at), mk(reg_main, r, c, H), False))
        return out

    def _mesh_box(self, b, main, glow, bob):
        dx, dy, dz = (b["to"][i] - b["frm"][i] for i in range(3))
        dims = {"south": (dx, dy), "north": (dx, dy), "west": (dz, dy), "east": (dz, dy), "up": (dx, dz),
                "down": (dx, dz)}
        variants = _bob_variants(b["bob"]) if b["bob"] is not None else [(0.0, None)]
        out, cache, o = [], {}, b["origin"]
        for shift, vis in variants:
            fc = {}
            for f, (w, h) in dims.items():
                iw, ih = max(1, round(w)), max(1, round(h))
                tone = {"up": .7, "down": -.9}.get(f, 0.0)
                em = f in ("south", "north") and b["emblem"] is not None
                kk = (iw, ih, tone, em, shift)
                if kk not in cache:
                    pt = _box_face(b, iw, ih, tone, em)
                    if vis is not None:
                        cache[kk] = bob.add(iw, ih, lambda k, pt=pt, v=vis: _rgba(pt(5, 16), None, v[k % BOB_FRAMES]))
                    elif b["glow"]:
                        cache[kk] = glow.add(iw, ih, lambda k, pt=pt: _rgba(pt(k, self.frames)))
                    else:
                        cache[kk] = main.add(iw, ih, lambda k, pt=pt: _rgba(pt(0, 1)))
                s, (u, v) = cache[kk]
                fc[f] = (s, (u, v, u + iw, v + ih))
            out.append((b["name"] + ("_float" if vis is not None else ""),
                        (b["frm"][0], b["frm"][1] + shift, b["frm"][2]), (b["to"][0], b["to"][1] + shift, b["to"][2]),
                        b["rot"], (o[0], o[1] + shift, o[2]), fc, bool(b["glow"]) or vis is not None))
        return out

    # ---------------------------------------------------------------- pack files
    def export(self, pack, ns, path, displays):
        base = pathlib.Path(pack) / "assets" / ns
        key = {"main": "#t", "glow": "#g", "bob": "#f"}
        els, hidden = [], []
        for name, frm, to, rot, org, faces, em in self.els:
            fs = {f: {"uv": [round(v * 16.0 / s.size, 4) for v in Sheet.uv(r)], "texture": key[s.name]}
                  for f, (s, r) in faces.items()}
            if not fs:
                continue
            e = {"from": [round(8 + v, 3) for v in frm], "to": [round(8 + v, 3) for v in to], "faces": fs}
            if any(abs(a) > 1e-6 for a in rot):
                e["rotation"] = {"x": rot[0], "y": rot[1], "z": rot[2], "origin": [round(8 + v, 3) for v in org]}
            if em:
                e["light_emission"] = 15
            if min(e["from"] + e["to"]) < -16 or max(e["from"] + e["to"]) > 32:
                raise ValueError(f"{self.name}: {name} spans {e['from']}..{e['to']}; item models stay in -16..32")
            els.append(e)
            hidden.append(self.cast is not None and name.startswith(self.cast))
        tdir, mdir = base / "textures" / "item", base / "models" / "item"
        for d in (tdir, mdir, base / "items"):
            (d / path).parent.mkdir(parents=True, exist_ok=True)
        for old in tdir.glob(path + "*.png*"):
            if old.name.split(".")[0] in {pathlib.Path(path).name + s for s in ("", "_glow", "_float", "_icon", "_cast",
                                                                                "_cast_icon")}:
                old.unlink()
        tex = {"t": f"{ns}:item/{path}", "particle": f"{ns}:item/{path}"}
        self.sheets["main"].image(0).save(tdir / f"{path}.png", optimize=True)
        for s, k, suffix, frames, time in ((self.sheets["glow"], "g", "_glow", self.frames, 3),
                                           (self.sheets["bob"], "f", "_float", BOB_FRAMES, 5)):
            if not s.rects:
                continue
            tex[k] = f"{ns}:item/{path}{suffix}"
            strip = Image.new("RGBA", (s.size, s.size * frames))
            for n in range(frames):
                strip.paste(s.image(n), (0, s.size * n))
            strip.save(tdir / f"{path}{suffix}.png", optimize=True)
            (tdir / f"{path}{suffix}.png.mcmeta").write_text(
                json.dumps({"animation": {"frametime": time, "interpolate": True}}), encoding="utf-8")
        model = {"textures": tex, "gui_light": "front", "display": displays, "elements": els}
        (mdir / f"{path}.json").write_text(json.dumps(model, separators=(",", ":")), encoding="utf-8")
        # the inventory icon: a flat drawing of the same design, used only in the GUI
        def look(suffix):
            return {"type": "minecraft:model", "model": f"{ns}:item/{path}{suffix}"}

        def icon(suffix, **kw):
            self.icon(**kw).save(tdir / f"{path}{suffix}.png", optimize=True)
            (mdir / f"{path}{suffix}.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {
                "layer0": f"{ns}:item/{path}{suffix}"}}), encoding="utf-8")
        icon("_icon")
        flat_, held = look("_icon"), look("")
        if self.cast is not None:       # a rod whose line is out: the game draws the real line, so ours is left away
            model["elements"] = [e for e, h in zip(els, hidden) if not h]
            (mdir / f"{path}_cast.json").write_text(json.dumps(model, separators=(",", ":")), encoding="utf-8")
            icon("_cast_icon", without=self.cast)

            def switch(on, off):
                return {"type": "minecraft:condition", "property": "minecraft:fishing_rod/cast", "on_true": on,
                        "on_false": off}
            flat_, held = switch(look("_cast_icon"), flat_), switch(look("_cast"), held)
        item = {"model": {
            "type": "minecraft:select", "property": "minecraft:display_context",
            "cases": [{"when": "gui", "model": flat_}],
            "fallback": held}}
        (base / "items" / f"{path}.json").write_text(json.dumps(item), encoding="utf-8")
        return {"elements": len(els), "faces": sum(len(e["faces"]) for e in els), "tex": self.sheets["main"].size,
                "glow": self.sheets["glow"].size, "float": self.sheets["bob"].size}

    # ---------------------------------------------------------------- icon
    def icon(self, size=32, without=None):
        """The design drawn again on a size x size grid, leaning like a vanilla tool, with a dark outline.
        without: a name prefix of the parts to leave out (the frame stays the same)."""
        global LIGHT, MIN_HALF
        turned = {p.name: p.icon_rot for p in self.order if isinstance(p, Plate) and p.icon_rot is not None}
        a = math.radians(-45)
        ca, sa = math.cos(a), math.sin(a)
        pts = []
        for name, frm, to, rot, org, faces, em in self.els:
            if name.endswith("_float"):
                continue
            R = _rot_matrix(next((r for n, r in turned.items() if name.startswith(n)), rot))
            for x in (frm[0], to[0]):
                for y in (frm[1], to[1]):
                    d = (x - org[0], y - org[1], 0)
                    w = [org[i] + sum(R[i][k] * d[k] for k in range(3)) for i in range(2)]
                    pts.append((w[0] * ca - w[1] * sa, w[0] * sa + w[1] * ca))
        P = np.array(pts)
        lo, hi = P.min(0), P.max(0)
        px = self.icon_scale or max((hi - lo).max() / (size - 2), 0.8)
        cx, cy = (lo + hi) / 2
        i = np.arange(size) + .5
        U, V = np.meshgrid((i - size / 2) * px + cx, (size / 2 - i) * px + cy)
        X, Y = U * ca + V * sa, -U * sa + V * ca           # back to the upright model
        col, depth = np.zeros((size, size, 3)), np.full((size, size), -1e9)
        mask = np.zeros((size, size), bool)
        keep = LIGHT
        LIGHT = np.array([keep[0] * ca + keep[1] * sa, -keep[0] * sa + keep[1] * ca])   # still top left on screen
        MIN_HALF = self.icon_min * px / 2
        try:
            for it in self.order:
                if without is not None and (it.name if isinstance(it, Plate) else it["name"]).startswith(without):
                    continue
                if (it.bob if isinstance(it, Plate) else it["bob"]) is not None:
                    continue            # drifting pieces would only clutter a slot
                if isinstance(it, Plate) and not it.in_icon:
                    continue
                c, m, z = self._icon_plate(it, X, Y, px) if isinstance(it, Plate) else self._icon_box(it, X, Y, px)
                if c is None:
                    continue
                m = m & (z >= depth)
                col = np.where(m[..., None], c, col)
                depth = np.where(m, z, depth)
                mask |= m
        finally:
            LIGHT, MIN_HALF = keep, 0.0
        pad = np.pad(mask, 1).astype(int)                  # drop stray single pixels
        around = sum(np.roll(np.roll(pad, r, 0), c, 1) for r in (-1, 0, 1) for c in (-1, 0, 1) if r or c)[1:-1, 1:-1]
        mask &= around > 0
        img = np.zeros((size, size, 4), np.uint8)
        img[mask, :3] = np.clip(col[mask], 0, 255)
        img[mask, 3] = 255
        for y in range(size):
            for x in range(size):
                if mask[y, x]:
                    continue
                near = [(y + b, x + a) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))
                        if 0 <= y + b < size and 0 <= x + a < size and mask[y + b, x + a]]
                if near:
                    c = np.mean([col[q] for q in near], 0) * .26 + np.array([8, 6, 16])
                    img[y, x] = (*np.clip(c, 0, 255).astype(int), 255)
        return Image.fromarray(img, "RGBA")

    @staticmethod
    def _icon_plate(p, X, Y, px):
        R = _rot_matrix(p.rot if p.icon_rot is None else p.icon_rot)
        A = np.array([[R[0][0], R[0][1]], [R[1][0], R[1][1]]])
        if abs(np.linalg.det(A)) < .3:
            return None, None, None
        I = np.linalg.inv(A)
        dx, dy = X - p.at[0], Y - p.at[1]
        c, h, gl, gph, specs = p.raster(I[0, 0] * dx + I[0, 1] * dy, I[1, 0] * dx + I[1, 1] * dy, px, icon=True)
        if specs:
            c = np.where((gl >= 0)[..., None], Plate.glow_frame(gl, gph, specs, 0, 1), c)
        return c, h > 0, p.at[2] + h

    @staticmethod
    def _icon_box(b, X, Y, px):
        if not b["icon"]:
            return None, None, None
        o, f, t = b["origin"], b["frm"], b["to"]
        if b["rot"][0] % 90 or b["rot"][1] % 90:           # a tumbled gem: draw it as a diamond
            r = max(t[0] - f[0], t[1] - f[1], t[2] - f[2]) * .72
            m = np.abs(X - o[0]) + np.abs(Y - o[1]) <= r * 1.15
            v = 3.6 + ((X - o[0]) * LIGHT[0] + (Y - o[1]) * LIGHT[1]) / r * 1.8
            return pick(b["r"], v), m, np.full(X.shape, o[2] + 9.0)
        R = _rot_matrix(b["rot"])
        A = np.array([[R[0][0], R[0][1]], [R[1][0], R[1][1]]])
        I = np.linalg.inv(A)
        dx, dy = X - o[0], Y - o[1]
        lx, ly = I[0, 0] * dx + I[0, 1] * dy + o[0], I[1, 0] * dx + I[1, 1] * dy + o[1]
        d = np.stack([lx - f[0], t[0] - lx, ly - f[1], t[1] - ly])
        k, dm = d.argmin(0), d.min(0)
        n = np.array([(-1, 0), (1, 0), (0, -1), (0, 1)], float) @ A.T
        small = min(t[0] - f[0], t[1] - f[1]) < 2.2 * px
        v = b["base"] + (0.6 if b["glow"] else 0) + np.where(dm < px, (n[k] @ LIGHT) * (1.0 if small else 1.5), 0)
        return pick(b["r"], v), dm >= -px * .15, np.full(X.shape, t[2])


# ------------------------------------------------------------------------------------------------ helpers
def _rgba(rgb, mask=None, alpha=1.0):
    h, w = rgb.shape[:2]
    out = np.zeros((h, w, 4), np.uint8)
    out[..., :3] = np.clip(np.round(rgb), 0, 255)
    out[..., 3] = 255 * alpha if mask is None else np.where(mask, 255 * alpha, 0)
    return out


def _bob_variants(bob):
    """Floating by texture: copies of the part at three heights; each animation frame shows exactly one of them."""
    amp, phase = bob
    seq = [int(round(1 + math.sin(math.tau * (k / BOB_FRAMES + phase)))) for k in range(BOB_FRAMES)]
    return [(dy, [1.0 if s == i else 0.0 for s in seq]) for i, dy in enumerate((-amp / 2, 0.0, amp / 2)) if i in seq]


def _box_face(b, w, h, tone, emblem):
    r = b["r"]
    ys, xs = np.mgrid[0:h, 0:w]
    v = np.full((h, w), b["base"] + tone, float)
    if b["style"] == "gemcut":
        q = xs + ys - (w + h - 2) / 2
        v += np.where(q < 0, 1.0, np.where(q > .5, -.8, .2))
    elif b["style"] != "plain":
        if min(w, h) >= 2:
            v[0, :] += 1.2
            v[-1, :] -= 1.2
        if w >= 3:
            v[1:, 0] += .7
            v[1:, -1] -= .7
            v[0, 0] += .6
    em = None
    if emblem:
        em = np.full((h, w), -1)
        rows = b["emblem"]
        oy, ox = (h - len(rows)) // 2, (w - len(rows[0])) // 2
        for y, row in enumerate(rows):
            for x, c in enumerate(row):
                if c != "." and 0 <= y + oy < h and 0 <= x + ox < w:
                    em[y + oy, x + ox] = int(c)

    def f(k, n):
        if b["glow"]:
            lo, hi = b["glow"]
            vv = v + lo + (hi - lo) * (.5 + .5 * math.cos(math.tau * k / n)) - 3.6
            i0 = np.clip(np.floor(vv).astype(int), 0, 4)
            fr = np.clip(vv - i0, 0, 1)[..., None]
            c = r[i0] * (1 - fr) + r[i0 + 1] * fr
        else:
            c = pick(r, v)
        return c if em is None else np.where((em >= 0)[..., None], r[np.maximum(em, 0)], c)
    return f


class Sheet:
    """A texture sheet packed from painted rectangles; every frame is painted by the same callbacks."""

    def __init__(self, name):
        self.name, self.rects, self.size = name, [], 0

    def add(self, w, h, paint):
        pos = [0, 0]
        self.rects.append((int(w), int(h), paint, pos))
        return self, (_Lazy(pos, 0), _Lazy(pos, 1))

    def pack(self):
        todo = sorted(self.rects, key=lambda r: (-r[1], -r[0]))
        for size in (16, 32, 64, 128, 256):
            if self._try(todo, size):
                self.size = size
                return size
        raise ValueError(f"{self.name} sheet does not fit 256 px")

    @staticmethod
    def _try(todo, size):
        sky = [0] * size
        for w, h, _, pos in todo:
            best = None
            for x in range(size - w + 1):
                y = max(sky[x:x + w])
                if y + h <= size and (best is None or y < best[0]):
                    best = (y, x)
            if best is None:
                return False
            pos[1], pos[0] = best
            sky[best[1]:best[1] + w] = [best[0] + h] * w
        return True

    def image(self, frame):
        a = np.zeros((self.size, self.size, 4), np.uint8)
        for w, h, paint, (x, y) in self.rects:
            a[y:y + h, x:x + w] = paint(frame)
        return Image.fromarray(a, "RGBA")

    @staticmethod
    def uv(rect):
        return [v() for v in rect]


class _Lazy:
    """A texture coordinate that is known only after the sheet has been packed."""

    def __init__(self, pos, i, add=0):
        self.pos, self.i, self.a = pos, i, add

    def __add__(self, o):
        return _Lazy(self.pos, self.i, self.a + o)

    def __sub__(self, o):
        return _Lazy(self.pos, self.i, self.a - o)

    def __call__(self):
        return self.pos[self.i] + self.a
