"""Writes canvases straight into Minecraft 1.21.11 region files (Anvil, DataVersion 4671).

No server is needed to build a world: chunks are written as full chunks without light, and Paper relights
them when they are first loaded (isLightOn = 0).

    write_region_dir([canvas, ...], "run/worldlab/bench/region", biome="minecraft:cherry_grove")

A region file is rewritten whole whenever one of its chunks comes from a canvas; chunks of that region that are
not covered by any canvas are dropped (the lab worlds are void worlds).
"""
from __future__ import annotations

import struct
import time
import zlib
from pathlib import Path

import numpy as np

from . import blocks

DATA_VERSION = 4671
MIN_SECTION, MAX_SECTION = -4, 19          # world y -64 .. 319

_BE_IDS = {"banner": "minecraft:banner", "bell": "minecraft:bell", "campfire": "minecraft:campfire",
           "lectern": "minecraft:lectern", "chest": "minecraft:chest", "barrel": "minecraft:barrel",
           "decorated_pot": "minecraft:decorated_pot", "brewing_stand": "minecraft:brewing_stand",
           "enchanting_table": "minecraft:enchanting_table", "sign": "minecraft:sign",
           "hanging_sign": "minecraft:hanging_sign", "shelf": "minecraft:shelf", "conduit": "minecraft:conduit",
           "beacon": "minecraft:beacon"}


def _be_type(name: str) -> str | None:
    if name.endswith("_banner"):
        return "minecraft:banner"
    if name.endswith("_hanging_sign"):
        return "minecraft:hanging_sign"
    if name.endswith("_sign"):
        return "minecraft:sign"
    if name.endswith("_shelf"):
        return "minecraft:shelf"
    if name in ("campfire", "soul_campfire"):
        return "minecraft:campfire"
    return _BE_IDS.get(name)


# ---------------------------------------------------------------- NBT (write only)

def _s(text: str) -> bytes:
    b = text.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def t_byte(name, v): return b"\x01" + _s(name) + struct.pack(">b", v)
def t_int(name, v): return b"\x03" + _s(name) + struct.pack(">i", v)
def t_long(name, v): return b"\x04" + _s(name) + struct.pack(">q", v)
def t_str(name, v): return b"\x08" + _s(name) + _s(v)
def t_comp(name, body: bytes): return b"\x0a" + _s(name) + body + b"\x00"
def t_list(name, elem_type: int, items: list[bytes]): return b"\x09" + _s(name) + struct.pack(">bi", elem_type if items else 0, len(items)) + b"".join(items)
def t_longs(name, arr: np.ndarray): return b"\x0c" + _s(name) + struct.pack(">i", len(arr)) + arr.astype(">u8").tobytes()


def _nbt_value(name: str, v) -> bytes:
    """Generic python -> NBT for block entity extras (int, str, bool, dict, list of dict/str)."""
    if isinstance(v, bool):
        return t_byte(name, 1 if v else 0)
    if isinstance(v, int):
        return t_int(name, v)
    if isinstance(v, str):
        return t_str(name, v)
    if isinstance(v, dict):
        return t_comp(name, b"".join(_nbt_value(k, x) for k, x in v.items()))
    if isinstance(v, list):
        if v and isinstance(v[0], dict):
            return t_list(name, 10, [b"".join(_nbt_value(k, x) for k, x in d.items()) + b"\x00" for d in v])
        return t_list(name, 8, [_s(x) for x in v])
    raise TypeError(type(v))


_palette_cache: dict[int, bytes] = {}


def _palette_entry(i: int) -> bytes:
    hit = _palette_cache.get(i)
    if hit is None:
        name, props = blocks.state(i)
        body = t_str("Name", "minecraft:" + name)
        if props:
            body += t_comp("Properties", b"".join(t_str(k, v) for k, v in props.items()))
        hit = body + b"\x00"
        _palette_cache[i] = hit
    return hit


def _pack(indices: np.ndarray, bits: int) -> np.ndarray:
    per = 64 // bits
    n = len(indices)
    pad = (-n) % per
    if pad:
        indices = np.concatenate([indices, np.zeros(pad, dtype=indices.dtype)])
    v = indices.astype(np.uint64).reshape(-1, per)
    shifts = (np.arange(per, dtype=np.uint64) * np.uint64(bits))
    return np.bitwise_or.reduce(v << shifts, axis=1)


def _section(y: int, cube: np.ndarray | None, biome: str) -> bytes:
    body = t_byte("Y", y)
    if cube is None or not cube.any():
        states = t_list("palette", 10, [_palette_entry(0)])
    else:
        uniq, inv = np.unique(cube, return_inverse=True)
        pal = [_palette_entry(int(u)) for u in uniq]
        if len(uniq) == 1:
            states = t_list("palette", 10, pal)
        else:
            bits = max(4, int(len(uniq) - 1).bit_length())
            states = t_list("palette", 10, pal) + t_longs("data", _pack(inv.ravel(), bits))
    body += t_comp("block_states", states)
    body += t_comp("biomes", t_list("palette", 8, [_s(biome)]))
    return body + b"\x00"


def _chunk_nbt(cx: int, cz: int, column: np.ndarray, y0: int, biome: str, block_entities: list[bytes]) -> bytes:
    """column: [y, 16, 16] starting at world y0 (a multiple of 16)."""
    sections = []
    first = y0 >> 4
    count = column.shape[0] >> 4
    for sy in range(MIN_SECTION, MAX_SECTION + 1):
        k = sy - first
        cube = column[k * 16:(k + 1) * 16] if 0 <= k < count else None
        sections.append(_section(sy, cube, biome))
    body = (t_int("DataVersion", DATA_VERSION) + t_int("xPos", cx) + t_int("yPos", MIN_SECTION) + t_int("zPos", cz)
            + t_str("Status", "minecraft:full") + t_long("LastUpdate", 0) + t_long("InhabitedTime", 0)
            + t_byte("isLightOn", 0) + t_list("sections", 10, sections)
            + t_list("block_entities", 10, block_entities) + t_list("block_ticks", 10, [])
            + t_list("fluid_ticks", 10, []))
    return b"\x0a" + _s("") + body + b"\x00"


def _block_entities(canvas, cx: int, cz: int, column: np.ndarray, y0: int, be_ids: dict[int, str]) -> list[bytes]:
    out = []
    if be_ids:
        mask = np.isin(column, list(be_ids.keys()))
        for y, z, x in zip(*np.nonzero(mask)):
            wx, wy, wz = cx * 16 + int(x), y0 + int(y), cz * 16 + int(z)
            extra = canvas.block_entities.get((wx, wy, wz), {})
            body = (t_str("id", be_ids[int(column[y, z, x])]) + t_int("x", wx) + t_int("y", wy) + t_int("z", wz)
                    + t_byte("keepPacked", 0) + b"".join(_nbt_value(k, v) for k, v in extra.items()))
            out.append(body + b"\x00")
    return out


def write_region_dir(canvases: list, region_dir, biome: str = "minecraft:cherry_grove", level: int = 3,
                     log=print) -> int:
    """Writes every chunk the canvases touch. A canvas may carry its own `.biome`. Returns the chunk count."""
    region_dir = Path(region_dir)
    region_dir.mkdir(parents=True, exist_ok=True)
    be_ids = {}
    for i in range(blocks.count()):
        t = _be_type(blocks.name_of(i))
        if t:
            be_ids[i] = t
    regions: dict[tuple[int, int], dict[tuple[int, int], bytes]] = {}
    t0 = time.time()
    for c in canvases:
        cbiome = getattr(c, "biome", None) or biome
        # pad the canvas to chunk and section alignment
        y_lo = (c.y0 >> 4) << 4
        y_hi = ((c.y0 + c.sy + 15) >> 4) << 4
        for cx in range(c.x0 >> 4, ((c.x0 + c.sx - 1) >> 4) + 1):
            for cz in range(c.z0 >> 4, ((c.z0 + c.sz - 1) >> 4) + 1):
                col = np.zeros((y_hi - y_lo, 16, 16), dtype=np.uint16)
                ax1, ax2 = max(cx * 16, c.x0), min(cx * 16 + 16, c.x0 + c.sx)
                az1, az2 = max(cz * 16, c.z0), min(cz * 16 + 16, c.z0 + c.sz)
                col[c.y0 - y_lo:c.y0 - y_lo + c.sy, az1 - cz * 16:az2 - cz * 16, ax1 - cx * 16:ax2 - cx * 16] = \
                    c.a[:, az1 - c.z0:az2 - c.z0, ax1 - c.x0:ax2 - c.x0]
                if not col.any():
                    continue
                bes = _block_entities(c, cx, cz, col, y_lo, be_ids)
                nbt = _chunk_nbt(cx, cz, col, y_lo, cbiome, bes)
                regions.setdefault((cx >> 5, cz >> 5), {})[(cx & 31, cz & 31)] = zlib.compress(nbt, level)
    n = 0
    for (rx, rz), chunks in regions.items():
        locations = bytearray(4096)
        stamps = bytearray(4096)
        payload = bytearray()
        sector = 2
        now = int(time.time())
        for (lx, lz), data in sorted(chunks.items()):
            raw = struct.pack(">IB", len(data) + 1, 2) + data
            sectors = (len(raw) + 4095) // 4096
            raw += b"\x00" * (sectors * 4096 - len(raw))
            idx = 4 * (lx + lz * 32)
            struct.pack_into(">I", locations, idx, (sector << 8) | sectors)
            struct.pack_into(">I", stamps, idx, now)
            payload += raw
            sector += sectors
            n += 1
        (region_dir / f"r.{rx}.{rz}.mca").write_bytes(bytes(locations) + bytes(stamps) + bytes(payload))
    log(f"wrote {n} chunks in {len(regions)} region files to {region_dir} ({time.time() - t0:.1f}s)")
    return n
