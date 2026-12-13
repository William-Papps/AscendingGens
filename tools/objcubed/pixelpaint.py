"""Purpose-built pixel-art textures for cube models: an atlas packer plus material painters.

Every cube face gets its own rectangle in the atlas at one texel per model unit (Minecraft-native density). Faces
are painted by material with flat colour ramps and deliberate edges: a lit rim along the top, a shadowed edge along
the bottom, optional trim borders and inset details. No noise, no photographic texture.

    atlas = Atlas(128, 128)
    rects = atlas.cube_uv(cube_size, key="pauldron_top")        # same key -> same rectangles (mirrored pieces)
    atlas.paint(rects, Material.ELECTRUM, trim=None)
    image = atlas.image
"""
from __future__ import annotations

import math
from dataclasses import dataclass

from PIL import Image

FACES = ("north", "east", "south", "west", "up", "down")


def _c(h: str, a: int = 255) -> tuple:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


@dataclass(frozen=True)
class Material:
    """A colour ramp: rim (lit edge), light, base, shade, deep (outline / gaps)."""
    name: str
    rim: tuple
    light: tuple
    base: tuple
    shade: tuple
    deep: tuple
    accent: tuple | None = None       # optional sparse accent (iridescence, stitching)
    kind: str | None = None           # v2 painter: metal | jade | stone | cloth | lacquer | wood | paper | glow


class Atlas:
    def __init__(self, w: int = 128, h: int = 128, pad: int = 0):
        self.w, self.h, self.pad = w, h, pad
        self.image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self._x = 0
        self._y = 0
        self._row = 0
        self._by_key: dict = {}

    # ------------------------------------------------------------------ packing
    def _alloc(self, w: int, h: int) -> tuple:
        w, h = max(1, w), max(1, h)
        if self._x + w > self.w:
            self._x = 0
            self._y += self._row + self.pad
            self._row = 0
        if self._y + h > self.h:
            raise ValueError(f"atlas {self.w}x{self.h} is full (need {w}x{h} at row {self._y})")
        r = (self._x, self._y, w, h)
        self._x += w + self.pad
        self._row = max(self._row, h)
        return r

    def cube_uv(self, size: tuple, key: str | None = None, faces=FACES) -> dict:
        """Allocates one rectangle per face for a cube of size (sx, sy, sz) model units. Returns face -> rect."""
        if key is not None and key in self._by_key:
            return self._by_key[key]
        sx, sy, sz = (max(1, round(v)) for v in size)
        dims = {"north": (sx, sy), "south": (sx, sy), "east": (sz, sy), "west": (sz, sy),
                "up": (sx, sz), "down": (sx, sz)}
        rects = {f: self._alloc(*dims[f]) for f in faces}
        if key is not None:
            self._by_key[key] = rects
        return rects

    @staticmethod
    def uv_of(rects: dict, mirror: bool = False) -> dict:
        """face -> (u1, v1, u2, v2) for bbmodel.cube(). mirror flips U (for the mirrored side of a symmetric pair)."""
        out = {}
        for f, (x, y, w, h) in rects.items():
            out[f] = (x + w, y, x, y + h) if mirror else (x, y, x + w, y + h)
        return out

    # ------------------------------------------------------------------ painting
    def _px(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.image.putpixel((x, y), c)

    def paint_face(self, rect, m: Material, face: str, trim: Material | None = None, detail: str | None = None):
        if m.kind:
            from pixelpaint2 import paint_face2
            return paint_face2(self, rect, m, face, trim, detail)
        x, y, w, h = rect
        side = face not in ("up", "down")
        for j in range(h):
            for i in range(w):
                if side:
                    # flat plate with defined edges: lit rim, a soft light line under it on tall faces, flat base,
                    # a shade line and a dark bottom edge. No stripes across the plate body.
                    if h <= 2:
                        # thin edges (plate thickness) take the body colour: a rim here would make every edge glow
                        c = m.base if j == 0 else m.shade
                    elif j == 0:
                        c = m.rim
                    elif j == 1 and h >= 6:
                        c = m.light
                    elif j == h - 1 and h >= 3:
                        c = m.deep
                    elif j == h - 2 and h >= 5:
                        c = m.shade
                    else:
                        c = m.base
                    if w >= 4 and (i == 0 or i == w - 1) and 0 < j < h - 1 and c == m.base:
                        c = m.shade
                else:
                    if face == "up":
                        c = m.rim if (i == 0 or j == 0) and w > 1 and h > 1 else m.light
                    else:
                        c = m.shade
                self._px(x + i, y + j, c)
        if trim is not None and w >= 3 and h >= 3:
            # a one-texel trim frame of another material (e.g. electrum edging around an opal plate)
            for i in range(w):
                self._px(x + i, y, trim.rim)
                self._px(x + i, y + h - 1, trim.shade)
            for j in range(1, h - 1):
                self._px(x, y + j, trim.base)
                self._px(x + w - 1, y + j, trim.shade)
        if detail == "facet" or (detail and side):
            self._detail(rect, m, detail)

    def _detail(self, rect, m: Material, detail: str):
        x, y, w, h = rect
        cx, cy = x + w // 2, y + h // 2
        if detail == "sheen" and m.accent and w >= 3 and h >= 3:
            # a short diagonal iridescent sheen, the opal's signature
            for k in range(min(w, h) - 2):
                self._px(x + 1 + k, y + h - 2 - k, m.accent)
        elif detail == "stitch" and m.accent and h >= 3:
            for i in range(1, w - 1, 2):
                self._px(x + i, y + h // 2, m.accent)
        elif detail == "facet":
            # crystal: periwinkle body, a light upper-left facet, one white glint, a darker lower-right facet
            for j in range(h):
                for i in range(w):
                    c = m.base
                    if i + j < max(1, (w + h) // 3):
                        c = m.light
                    elif i + j >= w + h - 2 and w + h > 3:
                        c = m.shade
                    self._px(x + i, y + j, c)
            self._px(x + min(1, w - 1) if w > 2 else x, y + min(1, h - 1) if h > 2 else y, m.rim)
        elif detail == "groove" and h >= 4:
            for i in range(w):
                self._px(x + i, y + h // 2, m.deep)
        elif detail == "lamellar" and h >= 4:
            # rows of small overlapping scales, two texels tall: a lit top edge, a staggered seam every 3 texels
            for j in range(1, h - 1):
                row, top = (j - 1) // 2, (j - 1) % 2 == 0
                for i in range(w):
                    # calm: a light top edge per row, base below, one shade seam per scale on the lower row only
                    if top:
                        c = m.light
                    else:
                        c = m.shade if (i + 2 * (row % 2)) % 4 == 3 else m.base
                    self._px(x + i, y + j, c)
        elif detail == "weave" and h >= 3 and w >= 3:
            # woven straw/bamboo/cane: a two-texel checker of light and shade under the rim
            for j in range(1, h - 1):
                for i in range(w):
                    if ((i // 2) + (j // 2)) % 2 == 0:
                        self._px(x + i, y + j, m.light if j % 2 else m.base)
                    else:
                        self._px(x + i, y + j, m.shade if j % 2 else m.base)
        elif detail == "thatch" and h >= 3:
            # layered straw: vertical strands (alternating tones) with ragged dark tips along the bottom
            for i in range(w):
                tone = (m.light, m.base, m.base, m.shade)[(i * 3 + i // 2) % 4]
                for j in range(1, h):
                    self._px(x + i, y + j, tone)
                for j in range(h - 1 - (i % 3 == 0) - (i % 5 == 2), h):
                    if i % 2 == 0:
                        self._px(x + i, y + j, m.deep)
        elif detail == "fringe" and h >= 3:
            # straw or cloth fringe: ragged dark gaps along the bottom edge
            for i in range(w):
                depth = 1 + (i * 7 % 3 == 0) + (i % 4 == 1)
                for j in range(h - min(depth, h - 1), h):
                    if i % 2 == 0:
                        self._px(x + i, y + j, m.deep)
        elif detail == "stripes" and m.accent and w >= 3:
            # bold diagonal stripes (tiger, banded lacquer)
            for j in range(1, h - 1):
                for i in range(w):
                    if (i + j) % 5 in (0, 1) and (i * 3 + j) % 7 != 0:
                        self._px(x + i, y + j, m.accent)
        elif detail == "hex" and w >= 4 and h >= 4:
            # tortoise-shell scutes: a honeycomb of outlined cells with lighter centres
            for j in range(1, h - 1):
                for i in range(w):
                    row = j // 3
                    col = (i + (2 if row % 2 else 0)) // 4
                    ii = (i + (2 if row % 2 else 0)) % 4
                    jj = j % 3
                    if jj == 0 or ii == 0:
                        c = m.deep
                    elif ii == 2 and jj == 1:
                        c = m.light
                    else:
                        c = m.base if (col + row) % 2 else m.shade
                    self._px(x + i, y + j, c)
        elif detail == "patina" and m.accent:
            # verdigris: scattered weathered spots
            for j in range(h):
                for i in range(w):
                    if (i * 7 + j * 13 + (i * j) % 5) % 11 == 0:
                        self._px(x + i, y + j, m.accent)
        elif detail == "engrave" and h >= 5:
            # two engraved bands with a dotted line between
            for i in range(w):
                self._px(x + i, y + 1, m.deep)
                self._px(x + i, y + h - 2, m.deep)
                if i % 2 == 0:
                    self._px(x + i, y + h // 2, m.shade)
        elif detail == "script" and m.accent and h >= 3:
            # rows of ink script: short strokes with gaps
            for j in range(1, h - 1, 2):
                for i in range(1, w - 1):
                    if (i * 5 + j * 3) % 7 not in (0, 4):
                        self._px(x + i, y + j, m.accent)
        elif detail == "scales" and w >= 3 and h >= 3:
            # overlapping dragon scales: staggered rows of small arcs, lit at the top, dark at the lower edge
            for j in range(1, h - 1):
                row = (j - 1) // 2
                for i in range(w):
                    u = (i + (1 if row % 2 else 0)) % 3
                    top = (j - 1) % 2 == 0
                    if top:
                        c = m.light if u == 1 else m.base
                    else:
                        c = m.shade if u == 0 else m.base
                    self._px(x + i, y + j, c)
        elif detail == "talisman" and m.accent:
            # paper charm: a vertical ink stroke with breaks and a square seal near the foot
            ink = m.accent
            if w >= 3:
                for j in range(1, max(2, h - 3)):
                    if j % 3 != 0:
                        self._px(cx, y + j, ink)
            if w >= 3 and h >= 5:
                for i in (-1, 0, 1):
                    for j in (h - 3, h - 2):
                        self._px(cx + i, y + j, ink)
        elif detail == "cloud" and m.accent and w >= 5 and h >= 4:
            # an incised cloud scroll: a small curl and a tail
            pts = [(1, 1), (2, 1), (3, 1), (3, 2), (2, 2), (1, 3), (2, 3), (3, 3), (4, 3)]
            for (i, j) in pts:
                if i < w - 1 and j < h - 1:
                    self._px(x + i, y + j, m.accent)

    def paint(self, rects: dict, m: Material, trim: Material | None = None, detail: str | None = None,
              faces=FACES, cap: Material | None = None):
        """Paints every face of one cube. cap: a different material for up/down (e.g. a trim colour on plate edges)."""
        for f in faces:
            if f not in rects:
                continue
            mat = cap if (cap is not None and f in ("up", "down", "east", "west") and min(rects[f][2], rects[f][3]) <= 1) else m
            self.paint_face(rects[f], mat, f, trim=trim if f in ("north", "south") else None, detail=detail)

    def save(self, path: str):
        self.image.save(path)


def ring(n: int, radius: float, center: tuple, plane: str = "xy"):
    """n positions and rotation angles (degrees) around a circle, for ring/halo segments."""
    out = []
    for k in range(n):
        a = 2 * math.pi * k / n
        dx, dy = radius * math.cos(a), radius * math.sin(a)
        if plane == "xy":
            out.append(((center[0] + dx, center[1] + dy, center[2]), math.degrees(a)))
        else:
            out.append(((center[0] + dx, center[1], center[2] + dy), math.degrees(a)))
    return out
