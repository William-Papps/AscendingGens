"""Planning previews drawn offline from a canvas: plan, elevations, cross-sections and an isometric view.

These are drawing-board views (average block colours, simple shading). They are for proportion, massing and
silhouette only; final judgement is always made in the real client (dev/worldlab.py).
"""
from __future__ import annotations

import json
from pathlib import Path

import numpy as np
from PIL import Image

from . import blocks

_COLORS = json.loads((Path(__file__).resolve().parent.parent / "data" / "colors.json").read_text())
SKY = (196, 214, 236)


def _lut() -> tuple[np.ndarray, np.ndarray]:
    n = blocks.count()
    rgb = np.zeros((n, 3), dtype=np.float32)
    solid = np.zeros(n, dtype=bool)
    for i in range(1, n):
        name = blocks.name_of(i)
        c = _COLORS.get(name)
        if c is None:
            c = [200, 60, 200, 1.0]
        rgb[i] = c[:3]
        solid[i] = name not in ("barrier", "light", "structure_void")
    return rgb, solid


def _save(img: np.ndarray, path, scale: int) -> Path:
    im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))
    if scale != 1:
        im = im.resize((im.width * scale, im.height * scale), Image.NEAREST)
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)
    return path


def _project(vol: np.ndarray, rgb, solid, depth_axis: int, reverse: bool, fade: float = 0.35):
    """First solid voxel along depth_axis. vol axes: [y, z, x]. Returns (image[y_down, u, 3])."""
    v = np.flip(vol, axis=depth_axis) if reverse else vol
    s = solid[v]
    hit = s.any(axis=depth_axis)
    first = s.argmax(axis=depth_axis)
    ids = np.take_along_axis(v, np.expand_dims(first, depth_axis), axis=depth_axis).squeeze(depth_axis)
    col = rgb[ids]
    n = vol.shape[depth_axis]
    shade = 1.0 - fade * (first / max(1, n - 1))
    # contact shadow: darker where the pixel is deeper than its upper neighbour (overhangs read as depth)
    d = first.astype(np.float32)
    up = np.roll(d, 1, axis=0)
    occl = np.clip((d - up) * 0.06, 0, 0.35)
    occl[0] = 0
    img = col * (shade - occl)[..., None]
    img[~hit] = SKY
    return img


def elevation(c, face: str, path, scale: int = 4) -> Path:
    """face: 'south' = seen from the south looking north, etc."""
    rgb, solid = _lut()
    a = c.a
    if face == "south":      # looking -z: nearest is high z; x to the right
        img = _project(a, rgb, solid, 1, True)
    elif face == "north":    # looking +z: nearest low z; x reversed
        img = _project(a, rgb, solid, 1, False)[:, ::-1]
    elif face == "east":     # looking -x: nearest high x; z reversed (south on the left)
        img = _project(a, rgb, solid, 2, True)[:, ::-1]
    else:                    # west: looking +x
        img = _project(a, rgb, solid, 2, False)
    return _save(img[::-1], path, scale)


def plan(c, path, scale: int = 4, y_max: int | None = None) -> Path:
    """Top view (north up). y_max cuts everything above (floor plans)."""
    rgb, solid = _lut()
    a = c.a if y_max is None else c.a[:max(0, y_max - c.y0 + 1)]
    v = a[::-1]
    s = solid[v]
    hit = s.any(axis=0)
    first = s.argmax(axis=0)
    ids = np.take_along_axis(v, first[None], axis=0)[0]
    h = (a.shape[0] - 1 - first).astype(np.float32)
    shade = 0.62 + 0.38 * (h / max(1, a.shape[0] - 1))
    # light from the north-west: brighten slopes facing it
    gx = np.roll(h, 1, axis=1) - h
    gz = np.roll(h, 1, axis=0) - h
    shade = shade + np.clip(-(gx + gz) * 0.05, -0.2, 0.2)
    img = rgb[ids] * shade[..., None]
    img[~hit] = SKY
    return _save(img, path, scale)


def section(c, path, x: int | None = None, z: int | None = None, scale: int = 5) -> Path:
    """A cut through the build: the cut blocks at full colour, everything behind faded."""
    rgb, solid = _lut()
    a = c.a
    if x is not None:
        k = x - c.x0
        cut = a[:, :, k]
        behind = _project(a[:, :, :k + 1], rgb, solid, 2, True, fade=0.2)
    else:
        k = z - c.z0
        cut = a[:, k, :]
        behind = _project(a[:, :k + 1, :], rgb, solid, 1, True, fade=0.2)
    img = behind * 0.55 + np.array(SKY) * 0.45
    m = solid[cut]
    img[m] = rgb[cut][m] * 0.9
    return _save(img[::-1], path, scale)


def iso(c, path, turns: int = 0, scale: int = 2, crop: bool = True) -> Path:
    """2:1 isometric view. turns rotates the view by quarter turns (0: looking north-west, from the south-east)."""
    rgb, solid = _lut()
    a = np.rot90(c.a, k=turns, axes=(1, 2)) if turns else c.a
    s = solid[a]
    # keep voxels with at least one of the three visible faces open: top (+y), south (+z), east (+x)
    top = np.ones_like(s)
    top[:-1] = ~s[1:]
    south = np.ones_like(s)
    south[:, :-1] = ~s[:, 1:]
    east = np.ones_like(s)
    east[:, :, :-1] = ~s[:, :, 1:]
    vis = s & (top | south | east)
    ys, zs, xs = np.nonzero(vis)
    order = np.argsort(xs + zs + ys, kind="stable")
    ys, zs, xs = ys[order], zs[order], xs[order]
    ids = a[ys, zs, xs]
    col = rgb[ids]
    sy, sz, sx = a.shape
    W = (sx + sz) * 2 + 4
    H = (sx + sz) + sy * 2 + 4
    img = np.empty((H, W, 3), dtype=np.float32)
    img[:] = SKY
    px = (xs - zs) * 2 + sz * 2
    py = (xs + zs) + (sy - ys) * 2
    # subtle height tint so stacked storeys separate
    hshade = 0.86 + 0.14 * (ys / max(1, sy - 1))
    tcol = col * (1.0 * hshade)[:, None]
    lcol = col * (0.74 * hshade)[:, None]
    rcol = col * (0.58 * hshade)[:, None]
    t_open, s_open, e_open = top[ys, zs, xs], south[ys, zs, xs], east[ys, zs, xs]
    # sprite: 4 px wide, 4 px tall: rows 0-1 top face, rows 2-3 left (south) and right (east) faces
    for dy in (2, 3):
        for dx in (0, 1):
            img[py + dy, px + dx] = lcol
        for dx in (2, 3):
            img[py + dy, px + dx] = rcol
    for dy in (0, 1):
        for dx in range(4):
            img[py + dy, px + dx] = tcol
    if crop:
        m = (img != np.array(SKY, dtype=np.float32)).any(axis=2)
        rows, cols = np.nonzero(m.any(axis=1))[0], np.nonzero(m.any(axis=0))[0]
        if len(rows):
            img = img[max(0, rows[0] - 6):rows[-1] + 7, max(0, cols[0] - 6):cols[-1] + 7]
    return _save(img, path, scale)


def sheet(paths: list, out, cols: int = 2, cell: tuple[int, int] = (900, 600)) -> Path:
    """Contact sheet of preview images (each fitted into a cell)."""
    rows = (len(paths) + cols - 1) // cols
    im = Image.new("RGB", (cell[0] * cols, cell[1] * rows), SKY)
    for k, p in enumerate(paths):
        t = Image.open(p).convert("RGB")
        t.thumbnail(cell, Image.LANCZOS)
        im.paste(t, ((k % cols) * cell[0] + (cell[0] - t.width) // 2, (k // cols) * cell[1] + (cell[1] - t.height) // 2))
    out = Path(out)
    out.parent.mkdir(parents=True, exist_ok=True)
    im.save(out, quality=88)
    return out
