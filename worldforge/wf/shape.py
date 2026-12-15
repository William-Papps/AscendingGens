"""Irregular outlines for gameplay surfaces: a hand-placed ring of control radii instead of a rectangle or a circle.

    s = Shape(cx, cz, {0: 60, 46: 72, 90: 48, ...}, wobble=1.5, seed=3)     # degrees (0 = east, 90 = south) -> radius
    d = s.distance(g)        # blocks to the outline on a Grid: <= 0 inside, 1, 2, 3 ... going outward
    s.inside(x, z)

The designer places the lobes and bays; `wobble` only roughens the line between them.
"""
from __future__ import annotations

import math

import numpy as np

from .terrain import Grid


class Shape:
    def __init__(self, cx: int, cz: int, radii: dict[float, float], wobble: float = 1.5, seed: int = 1):
        self.cx, self.cz = cx, cz
        ks = sorted(radii)
        a = np.array([ks[-2] - 360, ks[-1] - 360, *ks, ks[0] + 360, ks[1] + 360], dtype=float)
        r = np.array([radii[ks[-2]], radii[ks[-1]], *[radii[k] for k in ks], radii[ks[0]], radii[ks[1]]], dtype=float)
        m = np.gradient(r, a)
        self._t = np.arange(0, 360, 0.25)
        i = np.clip(np.searchsorted(a, self._t, side="right") - 1, 0, len(a) - 2)
        h = a[i + 1] - a[i]
        u = (self._t - a[i]) / h
        curve = ((2 * u**3 - 3 * u**2 + 1) * r[i] + (u**3 - 2 * u**2 + u) * h * m[i]
                 + (-2 * u**3 + 3 * u**2) * r[i + 1] + (u**3 - u**2) * h * m[i + 1])
        t = np.deg2rad(self._t)
        for k, f in enumerate((7, 13, 21)):
            curve = curve + wobble / (k + 1) * np.sin(f * t + seed * (1.7 + k))
        self._r = curve
        n = int(curve.max()) + 3
        self.x1, self.z1 = cx - n, cz - n
        X, Z = np.meshgrid(np.arange(cx - n, cx + n + 1), np.arange(cz - n, cz + n + 1))
        self.mask = np.hypot(X - cx, Z - cz) <= self.radius(X, Z)
        zs, xs = np.nonzero(self.mask)
        self.box = (int(xs.min()) + self.x1, int(zs.min()) + self.z1, int(xs.max()) + self.x1, int(zs.max()) + self.z1)
        self.area = int(self.mask.sum())

    def radius(self, x, z):
        a = np.rad2deg(np.arctan2(np.asarray(z) - self.cz, np.asarray(x) - self.cx)) % 360
        return np.interp(a, self._t, self._r, period=360)

    def inside(self, x: int, z: int) -> bool:
        i, j = z - self.z1, x - self.x1
        return 0 <= i < self.mask.shape[0] and 0 <= j < self.mask.shape[1] and bool(self.mask[i, j])

    def distance(self, g: Grid) -> np.ndarray:
        m = np.pad(self.mask, 1)
        full = m[1:-1, 1:-1]
        rim = full & ~(m[:-2, 1:-1] & m[2:, 1:-1] & m[1:-1, :-2] & m[1:-1, 2:])
        zs, xs = np.nonzero(rim)
        bx, bz = (xs + self.x1).astype(np.float32), (zs + self.z1).astype(np.float32)
        out = np.empty((g.sz, g.sx), dtype=np.float32)
        for i in range(g.sz):
            out[i] = np.sqrt(((g.X[i][:, None] - bx) ** 2 + (g.Z[i, 0] - bz) ** 2).min(axis=1))
        ins = np.zeros_like(out, dtype=bool)
        for i in range(g.sz):
            k = g.z0 + i - self.z1
            if 0 <= k < full.shape[0]:
                x0 = self.x1 - g.x0
                ins[i, x0:x0 + full.shape[1]] = full[k]
        return np.where(ins, -out, out)

    def spaced(self, d: np.ndarray, g: Grid, at: float, gap: float, keep=None) -> list[tuple[int, int]]:
        """Points on the contour `at` blocks outside the outline, about `gap` apart (lantern posts, inlays)."""
        zs, xs = np.nonzero(np.abs(d - at) < 0.72)
        pts = [(int(x) + g.x0, int(z) + g.z0) for z, x in zip(zs, xs)]
        pts.sort(key=lambda p: math.atan2(p[1] - self.cz, p[0] - self.cx))
        out: list[tuple[int, int]] = []
        for p in pts:
            if (keep is None or keep(*p)) and all(math.hypot(p[0] - q[0], p[1] - q[1]) >= gap for q in out):
                out.append(p)
        return out
