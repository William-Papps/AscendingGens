"""Neighbour-dependent block states, computed offline the way the game would on placement.

Region files written directly get no block updates, so stairs corners, fence / wall / pane arms and wall posts
are resolved here. Run `fix(canvas)` once after everything is placed.
"""
from __future__ import annotations

import numpy as np

from . import blocks
from .blocks import category, state, with_props

_DIR = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
_OPP = {"north": "south", "south": "north", "west": "east", "east": "west"}
_CCW = {"north": "west", "west": "south", "south": "east", "east": "north"}
_AXIS = {"north": "z", "south": "z", "west": "x", "east": "x"}


def _ids(pred) -> list[int]:
    return [i for i in range(blocks.count()) if pred(i)]


def fix(c, log=None) -> None:
    a = c.a
    sy, sz, sx = a.shape

    def get(y, z, x):
        if 0 <= y < sy and 0 <= z < sz and 0 <= x < sx:
            return int(a[y, z, x])
        return 0

    # ---- stairs: corner shapes
    stair_ids = _ids(lambda i: category(i) == "stairs")
    if stair_ids:
        info = {i: (state(i)[1]["facing"], state(i)[1]["half"]) for i in stair_ids}
        ys, zs, xs = np.nonzero(np.isin(a, stair_ids))
        new = {}
        for y, z, x in zip(ys.tolist(), zs.tolist(), xs.tolist()):
            i = int(a[y, z, x])
            facing, half = info[i]

            def stair(dname):
                dx, dz = _DIR[dname]
                j = get(y, z + dz, x + dx)
                return info.get(j)

            def can_take(dname):
                s = stair(dname)
                return s is None or s[0] != facing or s[1] != half

            shape = "straight"
            front = stair(facing)
            if front and front[1] == half and _AXIS[front[0]] != _AXIS[facing] and can_take(_OPP[front[0]]):
                shape = "outer_left" if front[0] == _CCW[facing] else "outer_right"
            else:
                back = stair(_OPP[facing])
                if back and back[1] == half and _AXIS[back[0]] != _AXIS[facing] and can_take(back[0]):
                    shape = "inner_left" if back[0] == _CCW[facing] else "inner_right"
            if state(i)[1].get("shape") != shape:
                new[(y, z, x)] = with_props(i, shape=shape)
        for (y, z, x), i in new.items():
            a[y, z, x] = i

    # ---- fences, panes, walls
    def solid(i):
        return category(i) == "full"

    fence_ids = _ids(lambda i: category(i) == "fence")
    pane_ids = _ids(lambda i: category(i) == "pane")
    wall_ids = _ids(lambda i: category(i) == "wall")
    gate_axis = {i: _AXIS[state(i)[1]["facing"]] for i in _ids(lambda i: category(i) == "gate")}

    def wooden(i):
        return blocks.name_of(i) != "nether_brick_fence"

    if fence_ids:
        fset = set(fence_ids)
        ys, zs, xs = np.nonzero(np.isin(a, fence_ids))
        new = []
        for y, z, x in zip(ys.tolist(), zs.tolist(), xs.tolist()):
            i = int(a[y, z, x])
            props = {}
            for d, (dx, dz) in _DIR.items():
                j = get(y, z + dz, x + dx)
                ok = (j in fset and wooden(j) == wooden(i)) or solid(j) or (j in gate_axis and gate_axis[j] != _AXIS[d])
                props[d] = ok
            new.append((y, z, x, with_props(i, **props)))
        for y, z, x, i in new:
            a[y, z, x] = i
    if pane_ids:
        pset = set(pane_ids) | set(wall_ids)
        ys, zs, xs = np.nonzero(np.isin(a, pane_ids))
        new = []
        for y, z, x in zip(ys.tolist(), zs.tolist(), xs.tolist()):
            i = int(a[y, z, x])
            props = {}
            for d, (dx, dz) in _DIR.items():
                j = get(y, z + dz, x + dx)
                props[d] = j in pset or solid(j)
            new.append((y, z, x, with_props(i, **props)))
        for y, z, x, i in new:
            a[y, z, x] = i
    if wall_ids:
        wset = set(wall_ids)
        pset = set(pane_ids)
        ys, zs, xs = np.nonzero(np.isin(a, wall_ids))
        todo = []
        for y, z, x in zip(ys.tolist(), zs.tolist(), xs.tolist()):
            i = int(a[y, z, x])
            conn = {}
            for d, (dx, dz) in _DIR.items():
                j = get(y, z + dz, x + dx)
                conn[d] = j in wset or j in pset or solid(j) or (j in gate_axis and gate_axis[j] != _AXIS[d])
            todo.append((y, z, x, i, conn))
        conn_at = {(y, z, x): conn for y, z, x, _, conn in todo}
        for y, z, x, i, conn in todo:
            above = get(y + 1, z, x)
            above_conn = conn_at.get((y + 1, z, x))
            above_cat = category(above)
            props = {}
            for d in _DIR:
                if not conn[d]:
                    props[d] = "none"
                elif above_cat == "full" or (above_conn is not None and above_conn[d]):
                    props[d] = "tall"
                else:
                    props[d] = "low"
            n, s, w, e = conn["north"], conn["south"], conn["west"], conn["east"]
            straight = (n and s and not w and not e) or (w and e and not n and not s)
            up = not straight
            if straight and above != 0:
                if above_conn is not None:
                    an, as_, aw, ae = above_conn["north"], above_conn["south"], above_conn["west"], above_conn["east"]
                    up = not ((an and as_ and not aw and not ae) or (aw and ae and not an and not as_))
                elif above_cat in ("thin", "fence", "pane", "gate"):
                    up = True
            props["up"] = up
            a[y, z, x] = with_props(i, **props)
    if log:
        log(f"connections fixed ({len(stair_ids)} stair states)")
