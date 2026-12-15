"""Skins: pixel painters for the box faces of rigged VFX models (light from above, hue-shifted five-step ramps).

A skin is `fn(face, w, h) -> uint8 array (h, w, 4)`. Faces: up is the lit top, down the shadowed underside; on side
faces the top rows are lighter than the bottom rows, so a row of boxes reads as one rounded body.
"""
import numpy as np


def ramp(*hexes):
    """deep, shade, base, light, rim (dark to bright)."""
    out = []
    for h in hexes:
        h = h.lstrip("#")
        out.append((int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16)))
    return out


JADE = ramp("0A3A34", "126656", "1F9C78", "4FD29E", "A8F4D2")
JADE_DARK = ramp("072B28", "0D4C42", "15755C", "2DA47C", "6FDDB0")
# a spirit creature's hide: two steps lighter, because half of it is seen from below at 40 % light
SPIRIT = ramp("0E5548", "1A8A6C", "2CBC8A", "68E4B0", "C8FFE8")
SPIRIT_DEEP = ramp("0A4038", "12685A", "1E9472", "3EC496", "90F0C8")
GOLD = ramp("6A3E0C", "A46A18", "DC9E30", "F6CE68", "FFF2BC")
IVORY = ramp("7A6A4A", "B4A47C", "DCD0A8", "F2EAD0", "FFFFF4")
CRIMSON = ramp("4A0810", "86121C", "C42430", "EC5648", "FFA890")
EMBER = ramp("7A1806", "C83C0C", "F47A1C", "FFB840", "FFEEA8")
SUN = ramp("B45A0A", "E88A14", "FFB830", "FFDC6C", "FFF8D0")
PYRE = ramp("A82808", "E0500E", "FF8A20", "FFC048", "FFF0B0")
NIGHT = ramp("0A0C1E", "161A3A", "262C5E", "3E4890", "7482D0")
STEEL = ramp("2A3248", "4E5A78", "8492B4", "C0CCE4", "F4F8FF")
AZURE = ramp("0C2A66", "1650A8", "2E84E4", "74BEFF", "D0EEFF")
VIOLET = ramp("220A4A", "431886", "7430CC", "AC70F4", "E4C4FF")
WOOD = ramp("2E1C0E", "4E3018", "74482A", "9C6840", "C89464")
WHITE = ramp("8A96AA", "B8C2D2", "DCE4EE", "F2F6FA", "FFFFFF")
PEARL = ramp("5A7A9A", "8AB0CC", "BCDCEC", "E4F6FC", "FFFFFF")
LEAF = ramp("123E14", "1E6420", "35902E", "6CC444", "B8F078")
PINK = ramp("5A1438", "962458", "D8488C", "F88CBC", "FFD4E8")
RIVER = ramp("082E54", "0E5088", "1C80BC", "4CB8E4", "B4ECFC")
VOID = ramp("040108", "0E0420", "200A46", "3E1680", "7438D0")


def _img(w, h):
    return np.zeros((h, w, 4), dtype=np.uint8)


def _put(a, idx, r):
    """idx: int array (h, w) of ramp indices (-1 = transparent)."""
    cols = np.array(r + [(0, 0, 0)], dtype=np.uint8)
    a[..., :3] = cols[np.clip(idx, -1, 4)]
    a[..., 3] = np.where(idx >= 0, 255, 0)
    return a


def _vertical(face, w, h):
    """Base ramp index per pixel from the light direction: 2 = base, with a lit top and a dark bottom on sides."""
    idx = np.full((h, w), 2)
    if face == "up":
        idx[:] = 3
    elif face == "down":
        idx[:] = 1
    else:
        y = (np.arange(h) + 0.5) / h
        col = np.where(y < 0.30, 3, np.where(y < 0.68, 2, 1))
        idx[:] = col[:, None]
    return idx


def plain(r, edge=True):
    """A smooth plate: lit rim along the top edge, dark line along the bottom."""
    def fn(face, w, h):
        idx = _vertical(face, w, h)
        if edge and h >= 3 and face not in ("up", "down"):
            idx[0, :] = 4
            idx[-1, :] = 0
        if edge and face == "up" and h >= 3 and w >= 3:
            idx[0, :] = 4
        return _put(_img(w, h), idx, r)
    return fn


def scales(r, sw=4, sh=3):
    """Rows of overlapping scallop scales, each with a lit crown and a dark lower edge; rows offset by half a scale."""
    def fn(face, w, h):
        base = _vertical(face, w, h)
        yy, xx = np.mgrid[0:h, 0:w]
        row = yy // sh
        u = (xx + (row % 2) * (sw // 2)) % sw
        v = yy % sh
        idx = base.copy()
        crown = (v == 0) & (u >= 1) & (u <= sw - 2)
        edge = (v == sh - 1) | (u == 0)
        idx[crown] = np.minimum(base[crown] + 1, 4)
        idx[edge] = np.maximum(base[edge] - 1, 0)
        notch = (v == sh - 1) & (u == sw // 2)
        idx[notch] = np.maximum(base[notch] - 2, 0)
        return _put(_img(w, h), idx, r)
    return fn


def plates(r, ph=3, vertical=False):
    """Belly plates: bands across the face, each with a lit upper edge and a dark seam."""
    def fn(face, w, h):
        idx = np.full((h, w), 2 if face != "down" else 2)
        yy, xx = np.mgrid[0:h, 0:w]
        t = (xx if vertical else yy) % ph
        idx[t == 0] = 4
        idx[t == 1] = 3
        idx[t == ph - 1] = 0 if ph >= 4 else 1
        if face == "down":
            idx = np.maximum(idx - 1, 0)
        return _put(_img(w, h), idx, r)
    return fn


def ridged(r, pw=3):
    """Lengthwise ridges (horn, claws, bark): light stripe, base, dark groove, repeating across the width."""
    def fn(face, w, h):
        yy, xx = np.mgrid[0:h, 0:w]
        t = xx % pw
        idx = np.where(t == 0, 3, np.where(t == pw - 1, 1, 2))
        if face == "down":
            idx = np.maximum(idx - 1, 0)
        if h >= 4:
            idx[0, :] = np.minimum(idx[0, :] + 1, 4)
            idx[-1, :] = np.maximum(idx[-1, :] - 1, 0)
        return _put(_img(w, h), idx, r)
    return fn


def glow(r):
    """Emissive: bright core, base surround (eyes, energy cores)."""
    def fn(face, w, h):
        yy, xx = np.mgrid[0:h, 0:w]
        d = np.maximum(np.abs((xx + 0.5) / w - 0.5), np.abs((yy + 0.5) / h - 0.5)) * 2
        idx = np.where(d < 0.45, 4, np.where(d < 0.8, 3, 2))
        return _put(_img(w, h), idx, r)
    return fn


def eye(r, pupil=(10, 6, 20)):
    """A glowing eye with a slit pupil (side faces); other faces glow plainly."""
    g = glow(r)

    def fn(face, w, h):
        a = g(face, w, h)
        if face in ("east", "west", "north", "south") and w >= 3:
            a[:, w // 2, :3] = pupil
        return a
    return fn


def flat(color_index, r):
    def fn(face, w, h):
        return _put(_img(w, h), np.full((h, w), color_index), r)
    return fn


def banded(r_a, r_b, period=6, band=2):
    """A plate of ramp a with engraved bands of ramp b across it (trim rings on blades, cuffs, pillars)."""
    pa = plain(r_a)
    pb = plain(r_b)

    def fn(face, w, h):
        a, b = pa(face, w, h), pb(face, w, h)
        yy, xx = np.mgrid[0:h, 0:w]
        m = (yy % period) < band
        a[m] = b[m]
        return a
    return fn
