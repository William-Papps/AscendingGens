"""Pixel-art painter for VFX sprites: shapes are drawn as light (an intensity field), then cut into a short palette ramp.

Why a field and not strokes: effect art lives on value structure. A line of light is a near-white core inside a light
band inside a saturated rim; drawing the *intensity* and thresholding it into 4-5 colours gives exactly those bands on
every shape, with hard pixel edges and no blur (Minecraft-style, no "mixels", nothing semi-random).

    c = Canvas(96)                                   # 96x96 px, coordinates -1..1 (y up)
    c.light(ring(c, 0.82, 0.035))                    # add a ring of light
    c.light(star(c, 8, 0.6, 0.28, 0.02), 0.8)
    img = c.render(GOLD)                             # PIL RGBA, palette-quantised

All distances are in canvas units (the sprite is 2 units wide). Every function returns a distance field (smaller =
closer to the shape, <= 0 inside); `Canvas.light` turns distance into light with a core width and a glow falloff.
"""
import math

import numpy as np
from PIL import Image

SS = 4  # supersampling: shapes are evaluated 4x finer than the final pixels, then averaged


def _rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


class Ramp:
    """dark rim -> mid -> light -> core (near white), hue-shifted; `haze` is the faint outermost glow colour."""

    def __init__(self, rim, mid, light, core, haze=None, haze_alpha=110):
        self.colors = [_rgb(rim), _rgb(mid), _rgb(light), _rgb(core)]
        self.alphas = [255, 255, 255, 255]
        self.haze = _rgb(haze) if haze else _rgb(rim)
        self.haze_alpha = haze_alpha

    def bright(self, rim_alpha=150, haze_alpha=64):
        """The same hue with no dark tones, for pure light (flashes, glows, motes): mid -> light -> core -> white, the
        outermost band half transparent. Dark rims read as outlines against a daylight sky; light has none."""
        r = Ramp.__new__(Ramp)
        r.colors = [self.colors[1], self.colors[2], self.colors[3], (255, 255, 255)]
        r.alphas = [rim_alpha, 235, 255, 255]
        r.haze = self.colors[1]
        r.haze_alpha = haze_alpha
        return r


JADE = Ramp("0E6B50", "2FC592", "9CF7D2", "F2FFF8", haze="0A4A3A")
GOLD = Ramp("A8560C", "F0A01E", "FFD95E", "FFFCE4", haze="7A3A08")
FIRE = Ramp("9C1C08", "F25A18", "FFB22E", "FFF7CC", haze="6E1206")
VIOLET = Ramp("45178A", "9440F4", "D8A0FF", "FCF2FF", haze="2C0E5E")
AZURE = Ramp("14429A", "3F90FF", "A8DEFF", "F4FCFF", haze="0C2C6E")
VOID = Ramp("12052A", "3A1470", "8A3CE8", "F0DCFF", haze="080212", haze_alpha=200)
BLOOD = Ramp("5E0818", "CC1A30", "FF7068", "FFE8DE", haze="3A040E")
WATER = Ramp("0C4478", "2090D0", "84DCF8", "F0FFFF", haze="082E54")
LEAF = Ramp("1E6420", "58BC3A", "BAF270", "F8FFDC", haze="144416")
PINK = Ramp("8A1E54", "EC5CA0", "FFB6D8", "FFF4FA", haze="5E1238")
SILVER = Ramp("4A5670", "94A4C4", "D8E4F6", "FFFFFF", haze="2E3648")
DUST = Ramp("6A5B48", "8E7C64", "B4A58A", "DCD2BA", haze="3A3026", haze_alpha=150)
SMOKE = Ramp("26262C", "4A4A54", "7C7C88", "B4B4C0", haze="18181C", haze_alpha=170)
STORM = Ramp("3C4262", "565E86", "7780A8", "A2ABCC", haze="1A1C30", haze_alpha=170)
STORM_LIT = Ramp("3E6E72", "4E9A8E", "7CCFB2", "C4F6DE", haze="1A3030", haze_alpha=170)   # storm cloud in jade light
CLOUD = Ramp("A9B4D0", "C9D2E8", "E6ECF8", "FFFFFF", haze="8894B4", haze_alpha=150)


class Canvas:
    def __init__(self, w, h=None):
        self.w, self.h = w, h or w
        W, H = self.w * SS, self.h * SS
        aspect = self.h / self.w
        xs = (np.arange(W) + 0.5) / W * 2 - 1
        ys = (1 - (np.arange(H) + 0.5) / H * 2) * aspect
        self.X, self.Y = np.meshgrid(xs, ys)
        self.I = np.zeros((H, W))
        self.px = 2.0 / self.w            # one final pixel in canvas units

    # ------------------------------------------------------------------ light
    def light(self, dist, gain=1.0, core=None, glow=None, mask=None):
        """Adds light around a shape. core: half-width that stays at full brightness (default 0.4 px); glow: distance
        over which it falls to nothing (default 2.6 px)."""
        core = self.px * 0.4 if core is None else core
        glow = self.px * 2.6 if glow is None else glow
        v = np.clip(1 - (dist - core) / glow, 0, 1) ** 1.6 * gain
        if mask is not None:
            v = v * mask
        self.I = np.maximum(self.I, v)
        return self

    def fill(self, dist, level=0.55, edge=None, mask=None):
        """A filled area at a flat light level with a brighter edge line (level 0.3 = rim colour, 0.55 = mid,
        0.8 = light, 1 = core)."""
        inside = (dist <= 0).astype(float) * level
        if mask is not None:
            inside = inside * mask
        self.I = np.maximum(self.I, inside)
        if edge:
            self.light(np.abs(dist), edge, mask=mask)
        return self

    def body(self, dist, depth, lo=0.22, hi=1.0, gamma=1.0, mask=None):
        """A solid shape shaded from its edge (lo) to its middle (hi, reached `depth` inside): thin parts stay in the
        saturated rim colours and only the thick heart turns white. This is how flames, locks and crystals band."""
        v = np.where(dist <= 0, lo + (hi - lo) * np.clip(-dist / depth, 0, 1) ** gamma, 0.0)
        if mask is not None:
            v = v * mask
        self.I = np.maximum(self.I, v)
        return self

    def add(self, field, gain=1.0):
        self.I = np.maximum(self.I, np.clip(field, 0, None) * gain)
        return self

    def mul(self, field):
        self.I = self.I * np.clip(field, 0, 1)
        return self

    def cut(self, dist):
        """Removes light inside a shape."""
        self.I = np.where(dist <= 0, 0, self.I)
        return self

    # ------------------------------------------------------------------ output
    def levels(self):
        """Light per final pixel (box-averaged)."""
        return self.I.reshape(self.h, SS, self.w, SS).mean(axis=(1, 3))

    def render(self, ramp, cuts=(0.16, 0.36, 0.60, 0.84), haze=0.07):
        """Quantises the light into the ramp: below haze transparent, then haze, rim, mid, light, core."""
        L = self.levels()
        out = np.zeros((self.h, self.w, 4), dtype=np.uint8)
        if haze is not None:
            m = L >= haze
            out[m] = (*ramp.haze, ramp.haze_alpha)
        for cut, col, alpha in zip(cuts, ramp.colors, ramp.alphas):
            m = L >= cut
            out[m] = (*col, alpha)
        return Image.fromarray(out, "RGBA")


def shaded(c, dist, tone, ramp, soft=0.2):
    """A solid shape coloured by a tone field (0..1, quantised into the ramp's four colours) instead of by coverage:
    no outline. Pixels the shape only partly covers go half transparent, so the edge stays soft."""
    def px(f):
        return np.broadcast_to(f, c.X.shape).astype(float).reshape(c.h, SS, c.w, SS).mean(axis=(1, 3))
    cover = px(dist <= 0)
    idx = np.clip((px(tone) * 4).astype(int), 0, 3)
    out = np.zeros((c.h, c.w, 4), dtype=np.uint8)
    out[..., :3] = np.array(ramp.colors, dtype=np.uint8)[idx]
    out[..., 3] = np.where(cover >= 0.55, 255, np.where(cover >= soft, 120, 0))
    return Image.fromarray(out, "RGBA")


def over(*layers):
    """Alpha-composites RGBA images of one size, first at the bottom."""
    out = layers[0].copy()
    for l in layers[1:]:
        out = Image.alpha_composite(out, l)
    return out


# ---------------------------------------------------------------------- distance fields
def circle(c, r, cx=0.0, cy=0.0):
    return np.hypot(c.X - cx, c.Y - cy) - r


def ring(c, r, half_width=0.0, cx=0.0, cy=0.0):
    return np.abs(np.hypot(c.X - cx, c.Y - cy) - r) - half_width


def seg(c, ax, ay, bx, by, half_width=0.0):
    px, py = c.X - ax, c.Y - ay
    dx, dy = bx - ax, by - ay
    t = np.clip((px * dx + py * dy) / max(dx * dx + dy * dy, 1e-12), 0, 1)
    return np.hypot(px - dx * t, py - dy * t) - half_width


def taper(c, ax, ay, bx, by, w0, w1):
    """A segment whose half-width goes from w0 at a to w1 at b (blades, rays, claws)."""
    px, py = c.X - ax, c.Y - ay
    dx, dy = bx - ax, by - ay
    t = np.clip((px * dx + py * dy) / max(dx * dx + dy * dy, 1e-12), 0, 1)
    return np.hypot(px - dx * t, py - dy * t) - (w0 + (w1 - w0) * t)


def polyline(c, pts, half_width=0.0, closed=False):
    d = np.full(c.X.shape, 1e9)
    n = len(pts)
    for i in range(n if closed else n - 1):
        a, b = pts[i], pts[(i + 1) % n]
        d = np.minimum(d, seg(c, a[0], a[1], b[0], b[1]))
    return d - half_width


def polygon(c, pts):
    """Signed distance to a closed polygon (negative inside)."""
    d = polyline(c, pts, closed=True)
    inside = np.zeros(c.X.shape, dtype=bool)
    n = len(pts)
    for i in range(n):
        (x1, y1), (x2, y2) = pts[i], pts[(i + 1) % n]
        cond = ((y1 > c.Y) != (y2 > c.Y)) & (c.X < (x2 - x1) * (c.Y - y1) / (y2 - y1 + 1e-12) + x1)
        inside ^= cond
    return np.where(inside, -d, d)


def polygon_uv(u, v, pts):
    """Signed distance to a polygon in given coordinates (for shapes drawn in a rotated frame)."""
    d = np.full(u.shape, 1e18)
    sign = np.ones(u.shape)
    n = len(pts)
    for i in range(n):
        ax, ay = pts[i]
        bx, by = pts[(i + 1) % n]
        ex, ey = bx - ax, by - ay
        wx, wy = u - ax, v - ay
        t = np.clip((wx * ex + wy * ey) / (ex * ex + ey * ey), 0, 1)
        d = np.minimum(d, (wx - ex * t) ** 2 + (wy - ey * t) ** 2)
        c1, c2, c3 = v >= ay, v < by, ex * wy > ey * wx
        sign = np.where((c1 & c2 & c3) | (~c1 & ~c2 & ~c3), -sign, sign)
    return sign * np.sqrt(d)


def ngon_pts(n, r, rot=0.0, cx=0.0, cy=0.0):
    return [(cx + r * math.sin(rot + 2 * math.pi * k / n), cy + r * math.cos(rot + 2 * math.pi * k / n)) for k in range(n)]


def star_pts(n, r_out, r_in, rot=0.0, cx=0.0, cy=0.0):
    pts = []
    for k in range(2 * n):
        r = r_out if k % 2 == 0 else r_in
        a = rot + math.pi * k / n
        pts.append((cx + r * math.sin(a), cy + r * math.cos(a)))
    return pts


def star_lines(c, n, r, skip=2, rot=0.0):
    """The lines of a {n/skip} star polygon (a pentagram is 5/2, an octagram 8/3)."""
    pts = ngon_pts(n, r, rot)
    d = np.full(c.X.shape, 1e9)
    for k in range(n):
        a, b = pts[k], pts[(k + skip) % n]
        d = np.minimum(d, seg(c, a[0], a[1], b[0], b[1]))
    return d


def arc(c, r, a0, a1, half_width=0.0, cx=0.0, cy=0.0):
    """Part of a ring between angles a0..a1 (radians, 0 = up, clockwise)."""
    ang = np.arctan2(c.X - cx, c.Y - cy)
    mid, half = (a0 + a1) / 2, abs(a1 - a0) / 2
    da = np.abs((ang - mid + math.pi) % (2 * math.pi) - math.pi)
    d_ring = np.abs(np.hypot(c.X - cx, c.Y - cy) - r)
    ends = [np.hypot(c.X - cx - r * math.sin(a), c.Y - cy - r * math.cos(a)) for a in (a0, a1)]
    return np.where(da <= half, d_ring, np.minimum(*ends)) - half_width


def crescent(c, r, shift, cx=0.0, cy=0.0, rot=0.0):
    """A moon / slash shape: a disc minus a disc shifted by `shift` towards `rot`."""
    d1 = circle(c, r, cx, cy)
    d2 = circle(c, r, cx + shift * math.sin(rot), cy + shift * math.cos(rot))
    return np.maximum(d1, -d2)


def polar(c, cx=0.0, cy=0.0):
    """(radius, angle) fields; angle 0 = up, clockwise, in -pi..pi."""
    return np.hypot(c.X - cx, c.Y - cy), np.arctan2(c.X - cx, c.Y - cy)


def rotated(c, rot, cx=0.0, cy=0.0):
    """Coordinates rotated by `rot` about (cx, cy): returns (u, v) with v along the rotated 'up'."""
    x, y = c.X - cx, c.Y - cy
    s, co = math.sin(rot), math.cos(rot)
    return x * co - y * s, x * s + y * co


# ---------------------------------------------------------------------- deterministic noise
def _hash(ix, iy, seed):
    h = (ix * 374761393 + iy * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def noise(x, y, seed=0):
    """Smooth value noise 0..1 (for flame edges, clouds and cracks; shapes only, never as texture grain)."""
    xi, yi = np.floor(x).astype(np.int64), np.floor(y).astype(np.int64)
    xf, yf = x - xi, y - yi
    u, v = xf * xf * (3 - 2 * xf), yf * yf * (3 - 2 * yf)
    a, b = _hash(xi, yi, seed), _hash(xi + 1, yi, seed)
    cc, d = _hash(xi, yi + 1, seed), _hash(xi + 1, yi + 1, seed)
    return a + (b - a) * u + (cc - a) * v + (a - b - cc + d) * u * v


def fbm(x, y, seed=0, octaves=3):
    out, amp, tot = 0.0, 1.0, 0.0
    for o in range(octaves):
        out = out + noise(x * 2 ** o, y * 2 ** o, seed + o * 17) * amp
        tot += amp
        amp *= 0.5
    return out / tot


class Rand:
    """Small deterministic generator (so art rebuilds identically)."""

    def __init__(self, seed):
        self.s = seed * 2654435761 % 2 ** 32 or 1

    def next(self):
        self.s = (self.s * 1664525 + 1013904223) % 2 ** 32
        return self.s / 2 ** 32

    def range(self, a, b):
        return a + (b - a) * self.next()

    def pick(self, seq):
        return seq[int(self.next() * len(seq)) % len(seq)]


# ---------------------------------------------------------------------- dissolve frames
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16.0


def dissolve_soft(img, amount, seed=0, cell=3.2):
    """A frame of a cloud or puff thinning out: clumps of noise open holes in it, small ones first. (The ordered
    pattern of `dissolve` reads as a wire mesh on big soft shapes; this reads as smoke tearing apart.)"""
    a = np.array(img)
    h, w = a.shape[:2]
    ys, xs = np.mgrid[0:h, 0:w]
    n = 0.65 * noise(xs / cell, ys / cell, seed + 17) + 0.35 * noise(xs / (cell * 0.45), ys / (cell * 0.45), seed + 5)
    n = (n - n.min()) / max(1e-9, n.max() - n.min())
    a[n < amount] = 0
    if amount > 0.2:
        a[a[..., 3] < 255] = 0
    return Image.fromarray(a, "RGBA")


def dissolve(img, amount, seed=0):
    """A frame of the sprite dissolving: an ordered (Bayer) pattern eats `amount` of the pixels, darkest first, so
    rims go before cores and the shape thins out instead of fading evenly. Pure pixel art: no partial alpha."""
    a = np.array(img)
    h, w = a.shape[:2]
    thresh = np.tile(BAYER, (h // 4 + 1, w // 4 + 1))[:h, :w]
    lum = a[..., :3].astype(float).max(axis=2) / 255.0
    # brighter pixels resist longer: shift their threshold up
    keep = thresh + (lum - 0.5) * 0.5 >= amount
    a[~keep] = 0
    # half-transparent haze pixels go first
    if amount > 0.2:
        a[a[..., 3] < 255] = 0
    return Image.fromarray(a, "RGBA")
