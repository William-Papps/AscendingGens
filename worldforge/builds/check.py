"""Offline checks of the replacement world before it goes anywhere near a server.

    py worldforge/builds/check.py

1. The blocks the game depends on are exactly where the plugin expects them (docs/world/WORLD_REPLACEMENT.md).
2. Containment: a flood fill of everywhere a player can walk, jump, fall, swim or climb from each warp must never
   leave the island (fall into the void or reach the edge of the canvas).
"""
from __future__ import annotations

import re
import sys
from collections import deque
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
sys.path.insert(0, str(Path(__file__).resolve().parent))
from wf import blocks  # noqa: E402
from farm import FIELD  # noqa: E402
from mine import PIT  # noqa: E402

PASS = re.compile(r"^(air|cave_air|water|short_grass|tall_grass|fern|large_fern|vine|glow_lichen|sugar_cane|kelp|"
                  r"kelp_plant|seagrass|tall_seagrass|pink_petals|wildflowers|leaf_litter|.*_carpet|.*torch|"
                  r"dandelion|poppy|allium|azure_bluet|oxeye_daisy|cornflower|lily_of_the_valley|.*_tulip|"
                  r"lilac|peony|rose_bush|sunflower|wheat|carrots|potatoes|beetroots|.*_sapling|snow|"
                  r"amethyst_cluster|.*_amethyst_bud|flowering_azalea|azalea|sweet_berry_bush|.*_sign|ladder|"
                  r"spore_blossom|hanging_roots|cherry_sapling|bamboo_sapling|firefly_bush|bush|cactus_flower)$")
LOW = re.compile(r"(_fence|_wall|_fence_gate)$")
CLIMB = {"vine", "ladder"}


def tables():
    n = blocks.count()
    names = [blocks.name_of(i) for i in range(n)]
    passable = np.array([bool(PASS.match(nm)) for nm in names])
    low = np.array([bool(LOW.search(nm)) and "wall_" not in nm for nm in names])
    water = np.array([nm == "water" for nm in names])
    climb = np.array([nm in CLIMB for nm in names])
    return names, passable, low, water, climb


def containment(c, starts, T) -> tuple[int, list]:
    names, passable, low, water, climb = T
    a = c.a
    P = passable[a]
    P[1:] &= ~low[a[:-1]]                      # nobody stands in the cell above a fence or wall
    W, C = water[a], climb[a]
    sy, sz, sx = a.shape
    seen = np.zeros(a.shape, dtype=bool)
    escapes = []
    q = deque()
    for (x, y, z) in starts:
        q.append((x - c.x0, y - c.y0, z - c.z0))
    n = 0
    while q:
        x, y, z = q.popleft()
        if not (0 < x < sx - 1 and 0 < z < sz - 1) or y <= 1:
            if len(escapes) < 5:
                escapes.append((x + c.x0, y + c.y0, z + c.z0))
            continue
        if y >= sy - 2 or seen[y, z, x]:
            continue
        if not P[y, z, x] or not (P[y + 1, z, x] or W[y, z, x]):
            continue
        seen[y, z, x] = True
        n += 1
        wet = W[y, z, x]
        if P[y - 1, z, x]:
            q.append((x, y - 1, z))
            if not wet and not C[y, z, x]:
                continue                        # falling
        if wet or C[y, z, x]:
            q.append((x, y + 1, z))
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q.append((x + dx, y, z + dz))
            if P[y + 2, z, x]:
                q.append((x + dx, y + 1, z + dz))
    return n, escapes


def expect(c, x, y, z, name, problems, what) -> None:
    got = blocks.name_of(c.get(x, y, z))
    if got != name:
        problems.append(f"{what}: ({x},{y},{z}) is {got}, expected {name}")


def fixed(cs) -> list[str]:
    spawn, mine, farm, lake, treasure = cs
    p: list[str] = []
    # spawn: the marker the plugin reads as "built", the pads and the portal stand at y=101
    for x, z, what in ((0, -60, "mine pad"), (40, 0, "farm pad"), (-40, 0, "lake pad"), (0, 30, "portal"), (0, 0, "spawn")):
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if blocks.name_of(spawn.get(x + dx, 100, z + dz)) in ("air", "water"):
                    p.append(f"{what}: no floor at ({x + dx},100,{z + dz})")
                for y in (101, 102):
                    if blocks.name_of(spawn.get(x + dx, y, z + dz)) != "air":
                        p.append(f"{what}: ({x + dx},{y},{z + dz}) is not free")
    expect(mine, 600, 85, 0, "bedrock", p, "mine marker")
    # the ore body: plain stone inside the basin's outline, none of it elsewhere in the mine region (the plugin
    # reads every plain stone block in the region's box as ore)
    x1, z1, x2, z2 = PIT.box
    java = (Path(__file__).resolve().parents[2] / "src/main/java/com/abyssalgens/world/SpawnBuilder.java").read_text(encoding="utf-8")
    if f"BASIN = {{{x1}, {z1}, {x2}, {z2}}}" not in java:
        p.append(f"mine: SpawnBuilder.BASIN is not PIT.box {PIT.box}")
    bad = stray = 0
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            ore = PIT.inside(x, z)
            for y in range(86, 101):
                stone = blocks.name_of(mine.get(x, y, z)) == "stone"
                bad += ore and not stone
                stray += stone and not ore
            if ore:
                bad += blocks.name_of(mine.get(x, 101, z)) != "air"
                bad += blocks.name_of(mine.get(x, 85, z)) != "bedrock"
    if bad:
        p.append(f"mine pit: {bad} blocks differ from the stone body on bedrock with free air above")
    if stray:
        p.append(f"mine: {stray} plain stone blocks outside the pit but inside the region box")
    print(f"mine ore columns: {PIT.area}")
    for c, x, z, what in ((mine, 605, 46, "ore selector"), (mine, 595, 46, "ring zones"), (mine, 595, 51, "ring forger"),
                          (farm, -595, 3, "crop selector"), (lake, 5, -528, "fish selector")):
        for dx in (-1, 0, 1):                       # flat paving under the NPC and round it, free room above
            for dz in (-1, 0, 1):
                got = blocks.name_of(c.get(x + dx, 100, z + dz))
                if got in ("air", "water") or re.search("slab|stairs|carpet|wall|fence", got):
                    p.append(f"{what}: ({x + dx},100,{z + dz}) is {got}, not flat ground")
                for y in (101, 102, 103):
                    expect(c, x + dx, y, z + dz, "air", p, what)
    expect(treasure, 0, 101, 600, "barrier", p, "case block")
    for c, x, z, what in ((treasure, 0, 606, "case warp"), (mine, 600, 48, "mine warp"), (mine, 600, 56, "afkmine warp"), (farm, -600, 6, "farm warp"),
                          (farm, -716, 0, "afkfarm warp"), (lake, 0, -524, "lake warp")):
        for y in (101, 102):
            expect(c, x, y, z, "air", p, what)
        if blocks.name_of(c.get(x, 100, z)) in ("air", "water"):
            p.append(f"{what}: no floor")
    for c, cx, cz, ax, az, what in ((mine, 600, 63, 607, 63, "mine AFK"), (farm, -724, 0, -724, -7, "farm AFK")):
        expect(c, ax, 101, az, "anvil", p, what + " anvil")
        for dx in range(-5, 6):
            for dz in range(-5, 6):
                if not blocks.name_of(c.get(cx + dx, 101, cz + dz)).endswith("_carpet"):
                    p.append(f"{what}: no carpet at ({cx + dx},{cz + dz})")
                for y in (102, 103):
                    expect(c, cx + dx, y, cz + dz, "air", p, what)
    # farm: crops only inside the field, nothing that counts as a crop elsewhere in the region
    crops = stray = 0
    for x in range(-716, -483):
        for z in range(-116, 117):
            nm = blocks.name_of(farm.get(x, 101, z))
            if nm in ("short_grass", "moss_carpet", "hay_block", "packed_mud"):
                if FIELD.inside(x, z):
                    crops += 1
                else:
                    stray += 1
    if crops < 30000:
        p.append(f"farm: only {crops} crop blocks")
    if stray:
        p.append(f"farm: {stray} crop-type blocks outside the field but inside the farm region")
    print(f"farm crops: {crops}")
    # lake: water surface at y=100 through the fishing region, the dock
    wet = sum(1 for x in range(-60, 61) for z in range(-660, -539) if blocks.name_of(lake.get(x, 100, z)) == "water")
    high = sum(1 for x in range(-60, 61) for z in range(-650, -550) if blocks.name_of(lake.get(x, 101, z)) == "water")
    print(f"lake surface blocks in the pond region: {wet}")
    if wet < 5000:
        p.append(f"lake: only {wet} water surface blocks")
    if high:
        p.append(f"lake: {high} water blocks above the surface level inside the pond region")
    for z in range(-566, -534):
        for x in (-1, 0, 1):
            expect(lake, x, 100, z, "spruce_planks", p, "dock")
            expect(lake, x, 101, z, "air", p, "dock")
    return p


if __name__ == "__main__":
    import world
    cs = world.build_all()
    problems = fixed(cs)
    T = tables()
    starts = {
        "spawn": [(0, 101, 0)], "mine": [(600, 101, 48)], "farm": [(-600, 101, 6), (-716, 101, 0)], "lake": [(0, 101, -524)],
        "treasure": [(0, 101, 606)],
    }
    for name, c in zip(("spawn", "mine", "farm", "lake", "treasure"), cs):
        n, esc = containment(c, starts[name], T)
        print(f"{name}: {n} reachable positions, escapes: {esc or 'none'}")
        if esc:
            problems.append(f"{name}: players can leave the island, e.g. {esc}")
    print("\n".join(problems) if problems else "ALL CHECKS PASS")
    raise SystemExit(1 if problems else 0)
