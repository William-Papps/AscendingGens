"""Block states: a global registry of validated 1.21.11 block states with small integer ids.

    bid("stone")                                   -> id
    bid("spruce_stairs[facing=north,half=top]")    -> id (missing properties take the vanilla defaults)
    B("spruce_stairs", facing="north")             -> the same, from keyword arguments

Every state is checked against the vanilla block report (data/blocks_1.21.11.json), so a typo fails at build
time instead of turning into air in the world.
"""
from __future__ import annotations

import json
from pathlib import Path

_DATA = json.loads((Path(__file__).resolve().parent.parent / "data" / "blocks_1.21.11.json").read_text())

AIR = 0
_ids: dict[str, int] = {"air": 0}
_states: list[tuple[str, dict]] = [("air", {})]      # id -> (name, full property dict)
_alias: dict[str, int] = {}
_cat_cache: dict[int, str] = {}


def _parse(spec: str) -> tuple[str, dict]:
    spec = spec.strip()
    if spec.startswith("minecraft:"):
        spec = spec[10:]
    if "[" in spec:
        name, rest = spec.split("[", 1)
        props = dict(kv.split("=") for kv in rest.rstrip("]").split(",") if kv)
    else:
        name, props = spec, {}
    return name, props


def bid(spec) -> int:
    """Id of a block state given as text (cached)."""
    if isinstance(spec, int):
        return spec
    hit = _alias.get(spec)
    if hit is not None:
        return hit
    name, props = _parse(spec)
    info = _DATA.get(name)
    if info is None:
        raise KeyError(f"unknown block: {name}")
    full = dict(info["d"])
    for k, v in props.items():
        v = str(v).lower() if isinstance(v, bool) else str(v)
        if k not in info["p"] or v not in info["p"][k]:
            raise KeyError(f"bad property {k}={v} for {name} (allowed: {info['p'].get(k)})")
        full[k] = v
    if name.endswith("_leaves") and "persistent" not in props:
        full["persistent"] = "true"          # hand-placed leaves never decay
    key = name + ("[" + ",".join(f"{k}={full[k]}" for k in sorted(full)) + "]" if full else "")
    i = _ids.get(key)
    if i is None:
        i = len(_states)
        _ids[key] = i
        _states.append((name, full))
    _alias[spec] = i
    return i


def B(name: str, **props) -> int:
    if not props:
        return bid(name)
    return bid(name + "[" + ",".join(f"{k}={str(v).lower() if isinstance(v, bool) else v}" for k, v in props.items()) + "]")


def state(i: int) -> tuple[str, dict]:
    return _states[i]


def name_of(i: int) -> str:
    return _states[i][0]


def with_props(i: int, **props) -> int:
    name, full = _states[i]
    merged = dict(full)
    merged.update({k: str(v).lower() if isinstance(v, bool) else str(v) for k, v in props.items()})
    return bid(name + ("[" + ",".join(f"{k}={v}" for k, v in merged.items()) + "]" if merged else ""))


def count() -> int:
    return len(_states)


def exists(name: str) -> bool:
    return name in _DATA


# ---------------------------------------------------------------- categories

_THIN_SUFFIX = ("_stairs", "_slab", "_fence", "_fence_gate", "_wall", "_pane", "_bars", "_trapdoor", "_door",
                "lantern", "torch", "_carpet", "_leaves", "_banner", "_chain", "_rod", "_button", "_sign",
                "_pressure_plate", "_sapling", "_bed", "_candle", "_head", "_skull", "_pot", "_bush", "_tulip",
                "_orchid", "_roots", "_fungus", "_vines", "_plant", "_petals", "_coral", "_coral_fan", "_cluster",
                "_bud", "_rail", "_glass", "_lichen", "_azalea", "_stem", "_shelf", "_campfire", "_anvil", "_egg")
_THIN_NAMES = {"air", "water", "lava", "short_grass", "tall_grass", "fern", "large_fern", "dandelion", "poppy",
               "blue_orchid", "allium", "azure_bluet", "oxeye_daisy", "cornflower", "lily_of_the_valley",
               "sunflower", "lilac", "rose_bush", "peony", "bamboo", "sugar_cane", "vine", "ladder", "lily_pad",
               "snow", "moss_carpet", "pink_petals", "wildflowers", "leaf_litter", "cobweb", "bell", "lectern",
               "scaffolding", "pointed_dripstone", "amethyst_cluster", "end_rod", "lightning_rod", "campfire",
               "soul_campfire", "candle", "torchflower", "pitcher_plant", "spore_blossom", "big_dripleaf",
               "small_dripleaf", "hanging_roots", "glow_lichen", "sea_pickle", "kelp", "seagrass",
               "tall_seagrass", "barrier", "light", "structure_void", "flower_pot", "chest", "hopper", "cauldron",
               "composter", "grindstone", "stonecutter", "brewing_stand", "enchanting_table", "conduit",
               "decorated_pot", "dragon_egg", "iron_bars", "glass", "tinted_glass", "ice", "cactus", "bamboo_sapling",
               "firefly_bush", "bush", "cactus_flower", "short_dry_grass", "tall_dry_grass", "dead_bush",
               "sweet_berry_bush", "crimson_roots", "warped_roots", "nether_sprouts", "weeping_vines", "twisting_vines",
               "cave_vines", "open_eyeblossom", "closed_eyeblossom", "pale_hanging_moss", "pale_moss_carpet",
               "resin_clump", "mangrove_propagule", "sculk_vein", "chorus_plant", "chorus_flower", "dirt_path",
               "farmland", "honey_block", "slime_block"}


def category(i: int) -> str:
    """stairs | slab | fence | gate | wall | pane | air | fluid | thin | full"""
    c = _cat_cache.get(i)
    if c is not None:
        return c
    name, props = _states[i]
    if name in ("air", "cave_air", "void_air"):
        c = "air"
    elif name in ("water", "lava"):
        c = "fluid"
    elif name.endswith("_stairs"):
        c = "stairs"
    elif name.endswith("_slab"):
        c = "full" if props.get("type") == "double" else "slab"
    elif name.endswith("_fence"):
        c = "fence"
    elif name.endswith("_fence_gate"):
        c = "gate"
    elif name.endswith("_wall"):
        c = "wall"
    elif name.endswith("_pane") or name.endswith("_bars"):
        c = "pane"
    elif name in _THIN_NAMES or name.endswith(_THIN_SUFFIX):
        c = "thin"
    else:
        c = "full"
    _cat_cache[i] = c
    return c


def is_full(i: int) -> bool:
    return category(i) == "full"


# ---------------------------------------------------------------- rotation

_CW = {"north": "east", "east": "south", "south": "west", "west": "north"}
_rot_cache: dict[tuple[int, int, bool], int] = {}


def _rot_facing(v: str, turns: int) -> str:
    for _ in range(turns % 4):
        v = _CW.get(v, v)
    return v


def transform_state(i: int, turns: int = 0, mirror_x: bool = False) -> int:
    """The state after mirroring across the YZ plane (x -> -x, first) and then `turns` quarter turns clockwise
    seen from above (north -> east -> south -> west)."""
    turns %= 4
    if i == 0 or (turns == 0 and not mirror_x):
        return i
    key = (i, turns, mirror_x)
    hit = _rot_cache.get(key)
    if hit is not None:
        return hit
    name, props = _states[i]
    p = dict(props)
    if mirror_x:
        if p.get("facing") in ("east", "west"):
            p["facing"] = "west" if p["facing"] == "east" else "east"
        if "east" in p and "west" in p:
            p["east"], p["west"] = p["west"], p["east"]
        if "rotation" in p:
            p["rotation"] = str((16 - int(p["rotation"])) % 16)
        if name.endswith("_stairs") and p.get("shape", "straight") != "straight":
            s = p["shape"]
            p["shape"] = s.replace("left", "@").replace("right", "left").replace("@", "right")
        if p.get("hinge") in ("left", "right"):
            p["hinge"] = "left" if p["hinge"] == "right" else "right"
    if turns:
        if "facing" in p:
            p["facing"] = _rot_facing(p["facing"], turns)
        if "axis" in p and turns % 2 == 1 and p["axis"] in ("x", "z"):
            p["axis"] = "z" if p["axis"] == "x" else "x"
        if "rotation" in p:
            p["rotation"] = str((int(p["rotation"]) + 4 * turns) % 16)
        if all(k in p for k in ("north", "east", "south", "west")):
            for _ in range(turns):
                p["north"], p["east"], p["south"], p["west"] = p["west"], p["north"], p["east"], p["south"]
    out = bid(name + ("[" + ",".join(f"{k}={v}" for k, v in p.items()) + "]" if p else ""))
    _rot_cache[key] = out
    return out
