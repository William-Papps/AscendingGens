"""A dense block volume in world coordinates, and a local frame for placing rotated parts.

    c = Canvas(x0, y0, z0, sx, sy, sz)        # world-space box; the array is indexed [y, z, x]
    c.set(x, y, z, "stone")                   # out-of-range writes are ignored
    f = c.frame(ox, oy, oz, turns=1)          # local +x/+z rotated clockwise by quarter turns, states rotated too
    f.set(lx, ly, lz, "spruce_stairs[facing=north]")
"""
from __future__ import annotations

import numpy as np

from .blocks import AIR, bid, transform_state


class Canvas:
    def __init__(self, x0: int, y0: int, z0: int, sx: int, sy: int, sz: int):
        self.x0, self.y0, self.z0 = x0, y0, z0
        self.sx, self.sy, self.sz = sx, sy, sz
        self.a = np.zeros((sy, sz, sx), dtype=np.uint16)
        self.block_entities: dict[tuple[int, int, int], dict] = {}
        self.biomes: dict | None = None

    # ---- single blocks
    def inside(self, x: int, y: int, z: int) -> bool:
        return 0 <= x - self.x0 < self.sx and 0 <= y - self.y0 < self.sy and 0 <= z - self.z0 < self.sz

    def set(self, x: int, y: int, z: int, b) -> None:
        x -= self.x0
        y -= self.y0
        z -= self.z0
        if 0 <= x < self.sx and 0 <= y < self.sy and 0 <= z < self.sz:
            self.a[y, z, x] = b if isinstance(b, int) else bid(b)

    def get(self, x: int, y: int, z: int) -> int:
        x -= self.x0
        y -= self.y0
        z -= self.z0
        if 0 <= x < self.sx and 0 <= y < self.sy and 0 <= z < self.sz:
            return int(self.a[y, z, x])
        return AIR

    def soft(self, x: int, y: int, z: int, b) -> None:
        """Place only into air (decoration that must not eat structure)."""
        if self.get(x, y, z) == AIR:
            self.set(x, y, z, b)

    def fill(self, x1, y1, z1, x2, y2, z2, b) -> None:
        b = b if isinstance(b, int) else bid(b)
        x1, x2 = sorted((x1 - self.x0, x2 - self.x0))
        y1, y2 = sorted((y1 - self.y0, y2 - self.y0))
        z1, z2 = sorted((z1 - self.z0, z2 - self.z0))
        self.a[max(y1, 0):max(y2 + 1, 0), max(z1, 0):max(z2 + 1, 0), max(x1, 0):max(x2 + 1, 0)] = b

    def frame(self, ox: int, oy: int, oz: int, turns: int = 0, mirror_x: bool = False) -> "Frame":
        return Frame(self, ox, oy, oz, turns, mirror_x)

    def top(self, x: int, z: int, y_from: int | None = None) -> int:
        """Y of the highest non-air block in the column (or y0-1)."""
        lx, lz = x - self.x0, z - self.z0
        if not (0 <= lx < self.sx and 0 <= lz < self.sz):
            return self.y0 - 1
        col = self.a[:, lz, lx]
        if y_from is not None:
            col = col[:max(0, y_from - self.y0 + 1)]
        nz = np.nonzero(col)[0]
        return self.y0 + int(nz[-1]) if len(nz) else self.y0 - 1


class Frame:
    """Local coordinates: +x to the right, +z to the back, rotated clockwise (seen from above) by quarter turns.
    turns=0: local +x = world +x (east), local +z = world +z (south). A part designed with its front facing
    local -z (north) faces east after one turn."""

    def __init__(self, target, ox: int, oy: int, oz: int, turns: int = 0, mirror_x: bool = False):
        self.t = target
        self.ox, self.oy, self.oz = ox, oy, oz
        self.turns = turns % 4
        self.mirror_x = mirror_x

    def w(self, lx: int, ly: int, lz: int) -> tuple[int, int, int]:
        if self.mirror_x:
            lx = -lx
        t = self.turns
        if t == 0:
            x, z = lx, lz
        elif t == 1:
            x, z = -lz, lx
        elif t == 2:
            x, z = -lx, -lz
        else:
            x, z = lz, -lx
        return self.ox + x, self.oy + ly, self.oz + z

    def _state(self, b) -> int:
        b = b if isinstance(b, int) else bid(b)
        return transform_state(b, self.turns, self.mirror_x)

    def set(self, lx, ly, lz, b) -> None:
        self.t.set(*self.w(lx, ly, lz), self._state(b))

    def soft(self, lx, ly, lz, b) -> None:
        x, y, z = self.w(lx, ly, lz)
        if self.t.get(x, y, z) == AIR:
            self.t.set(x, y, z, self._state(b))

    def get(self, lx, ly, lz) -> int:
        return self.t.get(*self.w(lx, ly, lz))

    def fill(self, x1, y1, z1, x2, y2, z2, b) -> None:
        s = self._state(b)
        for ly in range(min(y1, y2), max(y1, y2) + 1):
            for lz in range(min(z1, z2), max(z1, z2) + 1):
                for lx in range(min(x1, x2), max(x1, x2) + 1):
                    self.t.set(*self.w(lx, ly, lz), s)

    def frame(self, ox, oy, oz, turns: int = 0, mirror_x: bool = False) -> "Frame":
        """A frame nested in this one."""
        return Frame(self, ox, oy, oz, turns, mirror_x)
