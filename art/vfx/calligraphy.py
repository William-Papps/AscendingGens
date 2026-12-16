"""The characters heaven writes: brush strokes authored by hand (no font), written stroke by stroke as a flipbook.

Every character is a list of strokes; a stroke is a kind and its points on a 100 x 100 sheet (y down). The kind sets how
the brush presses: h horizontal, v vertical, p a falling stroke swept to a point, n a pressed sweep to the right, d a
dot, k a turning stroke that ends in a flicked hook, t a turning stroke that ends square.
"""
import math

import numpy as np

import light as L
import paint as P

GLYPHS = {
    "qi": [("p", [(35, 8), (27, 24), (11, 39)]), ("h", [(30, 22), (80, 19)]), ("h", [(31, 36), (71, 34)]),
           ("k", [(17, 51), (66, 47), (67, 64), (74, 84), (89, 89), (92, 73)])],
    "ji": [("h", [(21, 21), (79, 19)]), ("v", [(36, 7), (36, 52)]), ("v", [(64, 6), (64, 52)]), ("h", [(38, 32), (63, 31)]),
           ("h", [(38, 42), (63, 41)]), ("h", [(9, 54), (91, 52)]), ("p", [(37, 55), (28, 67), (12, 76)]),
           ("n", [(63, 55), (74, 66), (90, 75)]), ("h", [(34, 72), (66, 71)]), ("v", [(50, 60), (50, 90)]), ("h", [(15, 92), (85, 90)])],
    "dan": [("p", [(31, 13), (32, 50), (25, 72), (10, 90)]), ("k", [(31, 14), (71, 12), (71, 50), (70, 88), (57, 80)]),
            ("d", [(45, 26), (56, 40)]), ("h", [(7, 51), (93, 48)])],
    "ying": [("v", [(17, 10), (17, 35)]), ("t", [(17, 11), (43, 10), (43, 35)]), ("p", [(30, 17), (29, 31), (11, 46)]), ("d", [(33, 34), (45, 45)]),
             ("v", [(57, 10), (57, 35)]), ("t", [(57, 11), (83, 10), (83, 35)]), ("p", [(70, 17), (69, 31), (51, 46)]), ("d", [(73, 34), (86, 45)]),
             ("n", [(47, 48), (33, 70), (52, 79), (76, 95)]), ("p", [(66, 56), (58, 78), (20, 96)]), ("h", [(8, 64), (92, 61)])],
    "ling": [("t", [(25, 11), (75, 9), (74, 40)]), ("h", [(29, 25), (73, 24)]), ("h", [(22, 41), (77, 39)]),
             ("d", [(27, 50), (34, 64)]), ("p", [(76, 48), (72, 56), (63, 64)]), ("p", [(50, 43), (49, 66), (14, 94)]),
             ("n", [(51, 64), (64, 80), (91, 93)])],
    "xian": [("p", [(32, 6), (24, 24), (7, 45)]), ("v", [(22, 30), (22, 94)]), ("v", [(62, 12), (62, 80)]),
             ("t", [(41, 40), (41, 81), (86, 79)]), ("v", [(86, 38), (86, 88)])],
    "tian": [("h", [(23, 19), (77, 17)]), ("h", [(11, 46), (89, 44)]), ("p", [(50, 19), (49, 50), (36, 74), (10, 93)]),
             ("n", [(51, 48), (66, 73), (93, 92)])],
    "shen": [("d", [(22, 7), (32, 18)]), ("p", [(10, 29), (41, 27), (30, 44), (7, 60)]), ("v", [(26, 46), (26, 95)]), ("d", [(30, 50), (41, 61)]),
             ("v", [(51, 25), (51, 67)]), ("t", [(51, 26), (89, 24), (88, 67)]), ("h", [(53, 45), (87, 44)]), ("h", [(52, 65), (88, 64)]),
             ("v", [(70, 4), (70, 98)])],
}


def _spline(pts, kind, n=90):
    """Evenly spaced points along a stroke: turning strokes keep their corners, the others bend."""
    p = np.array(pts, dtype=float)
    if kind in "t" or len(p) == 2:
        dense = [p[i] + (p[i + 1] - p[i]) * u for i in range(len(p) - 1) for u in np.linspace(0, 1, 60, endpoint=i == len(p) - 2)]
    elif kind == "k":
        # square at the first corner, round afterwards
        first = [p[0] + (p[1] - p[0]) * u for u in np.linspace(0, 1, 60, endpoint=False)]
        dense = first + list(_catmull(p[1:]))
    else:
        dense = list(_catmull(p))
    d = np.array(dense)
    s = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(d, axis=0).T))])
    u = np.linspace(0, s[-1], n)
    return np.stack([np.interp(u, s, d[:, 0]), np.interp(u, s, d[:, 1])], axis=1), s[-1]


def _catmull(p):
    q = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    for i in range(1, len(q) - 2):
        for u in np.linspace(0, 1, 60, endpoint=i == len(q) - 3):
            a, b, c, d = q[i - 1], q[i], q[i + 1], q[i + 2]
            yield 0.5 * (2 * b + (c - a) * u + (2 * a - 5 * b + 4 * c - d) * u ** 2 + (3 * b - a - 3 * c + d) * u ** 3)


def _press(kind, t):
    """Half-width of the brush along a stroke (share of the full width)."""
    start = 0.78 + 0.20 * np.exp(-(t / 0.07) ** 2)
    if kind == "h":
        return 0.60 + 0.22 * np.exp(-((t - 0.03) / 0.07) ** 2) + 0.34 * np.exp(-((t - 0.95) / 0.06) ** 2) - 0.1 * np.sin(math.pi * t)
    if kind == "v":
        return (0.86 + 0.18 * np.exp(-((t - 0.03) / 0.05) ** 2)) * (1 - 0.55 * np.clip((t - 0.86) / 0.14, 0, 1) ** 1.5)
    if kind == "p":
        return (start + 0.12) * np.clip(1 - t ** 2.6, 0.04, 1)
    if kind == "n":
        return np.where(t < 0.80, 0.34 + 1.02 * (t / 0.80) ** 1.8, 1.36 * np.clip((1 - t) / 0.20, 0.02, 1) ** 0.85)
    if kind == "d":
        return 0.25 + 1.15 * np.sin(math.pi * np.clip(t * 0.78 + 0.12, 0, 1)) ** 1.1
    if kind == "k":
        return 0.74 + 0.22 * np.exp(-(t / 0.06) ** 2) - np.clip((t - 0.88) / 0.12, 0, 1) * 0.68
    return 0.76 + 0.22 * np.exp(-(t / 0.06) ** 2)


def ink(name, size=160, width=4.5):
    """(opacity, time) per final pixel: how much ink, and when the brush passes (0..1 over the whole character)."""
    ss = 3
    n = size * ss
    ys, xs = np.mgrid[0:n, 0:n]
    X, Y = (xs + 0.5) / n * 112 - 6, (ys + 0.5) / n * 112 - 6      # a margin for the glow
    cover, when = np.zeros((n, n)), np.full((n, n), 9.0)
    strokes = [(k, *_spline(p, k)) for k, p in GLYPHS[name]]
    total = sum(ln + 16 for _, _, ln in strokes)                   # 16: the brush travelling to the next stroke
    at = 0.0
    for si, (kind, pts, ln) in enumerate(strokes):
        t = np.linspace(0, 1, len(pts))
        w = _press(kind, t) * width * {True: 1.0, False: 0.78 if name != 'ying' else 0.62}[len(strokes) < 8]
        best, bt, bs = np.full((n, n), 1e9), np.zeros((n, n)), np.zeros((n, n))
        for i in range(len(pts) - 1):
            (ax, ay), (bx, by) = pts[i], pts[i + 1]
            x0, x1 = int((min(ax, bx) - 12 + 6) / 112 * n), int((max(ax, bx) + 12 + 6) / 112 * n)
            y0, y1 = int((min(ay, by) - 12 + 6) / 112 * n), int((max(ay, by) + 12 + 6) / 112 * n)
            x0, y0, x1, y1 = max(0, x0), max(0, y0), min(n, x1), min(n, y1)
            sx, sy = X[y0:y1, x0:x1] - ax, Y[y0:y1, x0:x1] - ay
            dx, dy = bx - ax, by - ay
            l2 = max(dx * dx + dy * dy, 1e-9)
            u = np.clip((sx * dx + sy * dy) / l2, 0, 1)
            # the brush is held slanted: its footprint is wider across one diagonal
            ex, ey = sx - dx * u, sy - dy * u
            d = np.sqrt(ex * ex + ey * ey - 0.34 * ex * ey) - (w[i] + (w[i + 1] - w[i]) * u)
            sub = best[y0:y1, x0:x1]
            m = d < sub
            sub[m] = d[m]
            bt[y0:y1, x0:x1][m] = ((i + u) / (len(pts) - 1))[m]
            bs[y0:y1, x0:x1][m] = ((sx * dy - sy * dx) / math.sqrt(l2))[m]
        # dry brush: bristle streaks open up where the brush runs fast and light
        streak = P.noise(bs * 1.5 + si * 7, bt * ln * 0.05, 40 + si)
        dry = np.clip((bt - 0.45) / 0.5, 0, 1) * (1.0 if kind in "hpnk" else 0.5)
        body = np.clip(-best / 0.7 + 0.5, 0, 1) * np.where(streak < dry * 0.42, 0.25, 1.0)
        tt = (at + bt * ln) / total
        new = body > cover
        when = np.where((body > 0.05) & (tt < when), tt, when)
        cover = np.where(new, body, cover)
        at += ln + 16
    cov = cover.reshape(size, ss, size, ss).mean(axis=(1, 3))
    tm = np.where(when < 9, when, 0).reshape(size, ss, size, ss).sum(axis=(1, 3)) / np.maximum(1, (when < 9).reshape(size, ss, size, ss).sum(axis=(1, 3)))
    tm[(when < 9).reshape(size, ss, size, ss).sum(axis=(1, 3)) == 0] = 9
    return cov, tm / (1 - 16 / total)


def frames(name, n=12, size=160):
    """The character being written: n neutral (tintable) frames; the last is the finished character."""
    cov, when = ink(name, size)
    out = []
    for k in range(1, n + 1):
        head = k / n * 1.02
        on = cov * (when <= head)
        hot = np.exp(-np.clip(head - when, 0, 9) / 0.13) * on if k < n else on * 0
        a = np.clip(on + L.blur(on, 2.2) * 0.75 + L.blur(on, 7) * 0.75 + L.blur(hot, 5) * 0.9, 0, 1)
        # the heart of each stroke stays white, its edges take the realm's colour
        heart = np.clip(L.blur(on, 1.3) * 1.75 - 0.78, 0, 1)
        white = np.clip(np.maximum(heart * 0.9, hot * 1.2), 0, 1)
        v = L.BODY + (1 - L.BODY) * white
        out.append(L.encode(np.repeat(v[..., None], 3, axis=2), np.clip(a, 0, 1)))
    return out


if __name__ == "__main__":
    import pathlib
    import sys
    from PIL import Image
    out = pathlib.Path(__file__).resolve().parents[2] / "build" / "vfx-preview"
    out.mkdir(parents=True, exist_ok=True)
    sheet = Image.new("RGBA", (4 * 330, 2 * 330), (18, 20, 34, 255))
    for i, g in enumerate(GLYPHS):
        im = frames(g, 12)[-1].resize((320, 320), Image.NEAREST)
        sheet.alpha_composite(im, ((i % 4) * 330, (i // 4) * 330))
    sheet.save(out / "calligraphy.png")
    strip = Image.new("RGBA", (6 * 200, 400), (18, 20, 34, 255))
    for i, f in enumerate(frames(sys.argv[1] if len(sys.argv) > 1 else "dan", 12)):
        strip.alpha_composite(f, ((i % 6) * 200 + 20, (i // 6) * 200 + 20))
    strip.save(out / "calligraphy_write.png")
