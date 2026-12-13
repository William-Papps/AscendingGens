"""Painter v2: material-specific pixel shading for cube faces (docs/MODELLING_STANDARDS.md).

A Material with `kind` set is painted here instead of by the flat v1 painter in pixelpaint.py. Rules it follows:

* Light comes from the top (and the front): top faces are the brightest, the lit rim is the top row of a side face,
  the bottom row is the darkest. No pillow shading (no concentric dark border on all four sides).
* Ramps are hue-shifted (author them that way: highlights warmer/yellower, shadows cooler/bluer) and short: rim,
  light, base, shade, deep.
* Materials are told apart by how the shades cluster, never by random noise:
  metal   vertical gradient bands + a short specular streak; sharp rim.
  jade    translucent: a lit diagonal sheen at the upper left, a few soft inclusions, cool shadow at the lower right.
  stone   like jade without the sheen, with sparse crack clusters.
  lacquer smooth plate with one soft highlight line (leather, lacquered wood, enamel).
  cloth   no rim: soft folds (a shade column with a lit edge) and a dark hem.
  wood    broken horizontal grain lines.
  paper   flat, bright, crisp edge.
  glow    emissive: bright core, base surround.
* Details are deliberate shapes (panels, rivets, engraved scrolls, plate rows), placed by rule, never scattered.
"""
from __future__ import annotations


def _put(a, x, y, c):
    a._px(x, y, c)


def _seed(m, rect):
    return (sum(map(ord, m.name)) * 31 + rect[0] * 7 + rect[1] * 13) & 0xFFFF


def _fill_side(a, rect, m):
    x, y, w, h = rect
    R, L, B, S, D = m.rim, m.light, m.base, m.shade, m.deep
    k = m.kind
    sd = _seed(m, rect)
    for j in range(h):
        for i in range(w):
            c = B
            if k == "metal":
                t = j / max(1, h - 1)
                c = L if t < 0.34 else (B if t < 0.72 else S)
            elif k in ("jade", "stone"):
                # top-left lit, bottom-right in shadow: a slightly domed plate lit from above-front
                if k == "jade" and i + 2 * j < max(2, w * 0.45):
                    c = L
                elif (w - 1 - i) + 2 * (h - 1 - j) < max(2, w * 0.4):
                    c = S
            elif k == "cloth":
                # folds: every ~4-5 texels a shade column with a lit column beside it, broken near the top
                col = (i * 5 + sd) % 9
                if w >= 4 and col == 0 and 1 < j < h - 1:
                    c = S
                elif w >= 4 and col == 5 and 1 < j < h // 2 + 1:
                    c = L
            elif k == "wood":
                if j % 3 == 1 and (i * 3 + j * 5 + sd) % 7 not in (0, 1):
                    c = S
            elif k == "glow":
                c = L if (0 < i < w - 1 and 0 < j < h - 1) else B
            _put(a, x + i, y + j, c)
    # edges: lit top row, dark bottom row (form, not a frame)
    if h >= 3:
        top = {"cloth": L, "wood": L, "paper": R}.get(k, R)
        for i in range(w):
            _put(a, x + i, y, top)
            _put(a, x + i, y + h - 1, D if k != "paper" else S)
        if (h >= 6 and k == "metal") or (h >= 9 and k in ("jade", "lacquer", "stone")):
            for i in range(w):
                _put(a, x + i, y + h - 2, S)
    else:
        for i in range(w):      # plate thickness: catches a little light on top, body colour below
            _put(a, x + i, y, L if k in ("metal", "jade", "paper", "glow") else B)
            if h == 2:
                _put(a, x + i, y + 1, S if k != "glow" else B)
    # specular and sheen accents
    if k == "metal" and w >= 4 and h >= 4:
        for i in range(1, min(4, w - 1)):
            _put(a, x + i, y + 1, R)
        if h >= 6 and w >= 6:
            _put(a, x + w - 2, y + h - 3, L)        # bounced light low on the far side
    if k == "jade" and w >= 5 and h >= 5:
        # soft inclusions: a two-texel light fleck with a shade texel under it, on a staggered grid
        for gj in range(2, h - 2, 4):
            for gi in range(1 + (gj // 4) % 2 * 2 + sd % 2, w - 2, 5):
                _put(a, x + gi, y + gj, L)
                _put(a, x + gi + 1, y + gj, L)
                _put(a, x + gi + 1, y + gj + 1, S)
        _put(a, x + 1, y + 1, R)
    if k == "lacquer" and w >= 4 and h >= 5:
        for i in range(1, w - 1):
            if i != w // 2:
                _put(a, x + i, y + 2, L)
    if k == "stone" and w >= 5 and h >= 5:
        for gj in range(2, h - 2, 5):
            gi = (sd + gj * 3) % max(1, w - 3) + 1
            _put(a, x + gi, y + gj, D)
            _put(a, x + gi + 1, y + gj + 1, S)


def _fill_top(a, rect, m, face):
    x, y, w, h = rect
    R, L, B, S, D = m.rim, m.light, m.base, m.shade, m.deep
    for j in range(h):
        for i in range(w):
            if face == "up":
                c = L
                # cloth tops stay plain (a dot pattern here read as little squares on every shoulder)
                if (j == 0 or i == 0) and w > 2 and h > 2 and m.kind in ("metal", "jade", "lacquer", "paper", "glow"):
                    c = R
                elif (j == h - 1 or i == w - 1) and w > 2 and h > 2:
                    c = B
            else:
                c = S if (j < h - 1 or h <= 2) else D
            _put(a, x + i, y + j, c)


def _trim(a, rect, t):
    x, y, w, h = rect
    if w < 3 or h < 3:
        return
    for i in range(w):
        _put(a, x + i, y, t.rim)
        _put(a, x + i, y + h - 1, t.shade)
    for j in range(1, h - 1):
        _put(a, x, y + j, t.light)
        _put(a, x + w - 1, y + j, t.base)
    _put(a, x, y + h - 1, t.deep)
    _put(a, x + w - 1, y + h - 1, t.deep)


def _detail(a, rect, m, detail):
    x, y, w, h = rect
    R, L, B, S, D = m.rim, m.light, m.base, m.shade, m.deep
    if detail == "panel" and w >= 6 and h >= 6:
        # a recessed panel: shadowed upper/left inner edge, lit lower/right inner edge
        x0, y0, x1, y1 = x + 1, y + 1, x + w - 2, y + h - 2
        if w >= 9 and h >= 9:
            x0, y0, x1, y1 = x + 2, y + 2, x + w - 3, y + h - 3
        for i in range(x0, x1 + 1):
            _put(a, i, y0, D)
            _put(a, i, y1, R)
        for j in range(y0, y1 + 1):
            _put(a, x0, j, S)
            _put(a, x1, j, L)
    elif detail == "rivets" and w >= 4 and h >= 4:
        for (i, j) in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
            _put(a, x + i, y + j, R)
            if j + 1 < h:
                _put(a, x + i, y + j + 1, D)
    elif detail == "scroll" and w >= 6 and h >= 3:
        # an engraved cloud-scroll band through the middle: a repeating curl of dark lines with lit lower edges
        mid = y + h // 2
        for i in range(w):
            p = i % 6
            if p in (0, 1, 2):
                _put(a, x + i, mid - (1 if p == 1 else 0), D)
            elif p == 3:
                _put(a, x + i, mid + 1 if h > 3 else mid, D)
            if p in (0, 2, 4):
                _put(a, x + i, min(y + h - 1, mid + 1), L)
    elif detail == "plates" and h >= 6:
        # overlapping plate rows (lamellar seen up close): each 4-texel row has a lit lip and a shadowed underside,
        # with staggered vertical seams. Calm on purpose: the rows read as plates, not stripes.
        for j in range(1, h - 1):
            r, p = (j - 1) // 4, (j - 1) % 4
            for i in range(w):
                if p == 0:
                    c = R if m.kind == "metal" else L
                elif p == 3:
                    c = S
                else:
                    c = None
                if (i + 3 * (r % 2)) % 6 == 0 and p in (1, 2, 3):
                    c = S if p != 3 else D
                if c is not None:
                    _put(a, x + i, y + j, c)
    elif detail == "seal" and m.accent and w >= 3 and h >= 5:
        # talisman: ink strokes down the middle and a vermilion seal near the foot
        ink = D
        cx = x + w // 2
        for j in range(2, h - 4):
            if j % 4 != 3:
                _put(a, cx, y + j, ink)
            if j % 4 == 1 and w >= 5:
                _put(a, cx - 1, y + j, ink)
                _put(a, cx + 1, y + j, ink)
        for i in (-1, 0, 1) if w >= 4 else (0,):
            for j in (h - 3, h - 2):
                _put(a, cx + i, y + j, m.accent)
    elif detail == "slits" and w >= 4 and h >= 3:
        for i in range(1, w - 1, 2):
            for j in range(1, h - 1):
                _put(a, x + i, y + j, D)
    elif detail == "facet" and w * h <= 2:
        # a one-texel gem face: its colour, not a white rim (a field of white dots reads as noise)
        for j in range(h):
            for i in range(w):
                _put(a, x + i, y + j, B if w * h == 1 or (i + j) % 2 else L)
    elif detail == "facet":
        for j in range(h):
            for i in range(w):
                c = B
                if i + j < max(1, (w + h) // 3):
                    c = L
                elif i + j >= w + h - 2 and w + h > 3:
                    c = S
                _put(a, x + i, y + j, c)
        _put(a, x + (1 if w > 2 else 0), y + (1 if h > 2 else 0), R)
    elif detail == "stars" and m.accent:
        # a night sky: sparse single stars on a fixed lattice, one four-point star on larger faces
        sd = _seed(m, rect)
        for j in range(1, h - 1):
            for i in range(w):
                if (i * 7 + j * 11 + sd) % 23 == 0:
                    _put(a, x + i, y + j, m.accent)
        if w >= 6 and h >= 6:
            cx, cy = x + 2 + sd % (w - 4), y + 2 + (sd // 7) % (h - 4)
            for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
                _put(a, cx + dx, cy + dy, m.accent if (dx, dy) != (0, 0) else R)
    elif detail == "beads":
        # a strand of pearls: alternating lit bead and shadowed gap down the strand
        for j in range(h):
            for i in range(w):
                _put(a, x + i, y + j, (R if i == 0 else L) if j % 2 == 0 else S)
    elif detail == "scales" and w >= 4 and h >= 4:
        # overlapping scales, 4 wide and 3 tall, staggered: a lit lip on top, the body, a shadow under the next row
        for j in range(h):
            r, v = divmod(j, 3)
            for i in range(w):
                u = (i + (2 if r % 2 else 0)) % 4
                if v == 0:
                    c = L if u in (1, 2) else B
                elif v == 1:
                    c = B
                else:
                    c = S if u in (0, 3) else B
                _put(a, x + i, y + j, c)
    elif detail == "weave" and w >= 3 and h >= 3:
        # mail or woven cord: staggered short links, a lit top and a shadowed bottom row per link
        for j in range(h):
            r, v = divmod(j, 2)
            for i in range(w):
                u = (i + (2 if r % 2 else 0)) % 4
                c = (L if u in (1, 2) else S) if v == 0 else (B if u in (1, 2) else D)
                _put(a, x + i, y + j, c)
    elif detail == "hem" and h >= 4 and m.accent:
        for i in range(w):
            _put(a, x + i, y + h - 2, m.accent)
            if i % 3 == 1:
                _put(a, x + i, y + h - 3, m.accent)


def paint_face2(a, rect, m, face, trim=None, detail=None):
    side = face not in ("up", "down")
    if side:
        _fill_side(a, rect, m)
    else:
        _fill_top(a, rect, m, face)
    if trim is not None and side:
        _trim(a, rect, trim)
    if detail and (side or detail == "facet"):
        if detail in ("panel", "rivets", "scroll", "plates", "seal", "slits", "facet", "hem", "stars", "beads", "scales",
                      "weave"):
            _detail(a, rect, m, detail)
        else:
            a._detail(rect, m, detail)
