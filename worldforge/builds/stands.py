"""The functional pieces players use: the NPC stands, the pet egg's altar and the two AFK courts.

Every piece is drawn in a local frame whose origin is the block the game cares about, at floor level (local y=0 is
the paving, players stand on y=1). NPC stands: the NPC stands on the full block at (0, 1, 0) and looks toward local
-x; the trade it stands for is built behind it, on local +x.
"""
from __future__ import annotations

import math

from wf.arch import mix, sides
from wf.roof import Roof
import hall as H


# ------------------------------------------------------------------ NPC stands
def dais(f, floor: str, edge: str, step: str, top: str) -> None:
    """A low round dais, one step up on every side, five across."""
    for x in range(-3, 4):
        for z in range(-3, 4):
            r = math.hypot(x, z)
            if r <= 3.3:
                f.set(x, 0, z, edge if r > 2.5 else floor)
                for y in range(1, 6):
                    f.set(x, y, z, 0)
    for x in range(-1, 2):
        for z in range(-1, 2):
            f.set(x, 1, z, top)
    for k in range(-1, 2):
        f.set(-2, 1, k, f"{step}[facing=east]")
        f.set(2, 1, k, f"{step}[facing=west]")
        f.set(k, 1, -2, f"{step}[facing=south]")
        f.set(k, 1, 2, f"{step}[facing=north]")


def _cells(f, cells: dict) -> None:
    for (x, y, z), b in cells.items():
        f.set(x, y, z, b)


def ore(f) -> None:
    """The Ore Selector: a vein breaking out of the ground."""
    dais(f, "deepslate_tiles", "polished_deepslate", "polished_deepslate_stairs", "chiseled_deepslate")
    f.set(0, 1, 0, "polished_deepslate")
    heights = {(3, -2): 1, (3, -1): 3, (3, 0): 4, (3, 1): 2, (3, 2): 1, (4, -2): 2, (4, -1): 4, (4, 0): 5, (4, 1): 4,
               (4, 2): 2, (5, -1): 2, (5, 0): 3, (5, 1): 3}
    veins = {(3, 2, -1): "deepslate_diamond_ore", (3, 3, 0): "deepslate_gold_ore", (3, 1, 0): "deepslate_emerald_ore",
             (3, 2, 1): "deepslate_redstone_ore", (4, 4, 0): "deepslate_emerald_ore", (4, 3, 1): "deepslate_lapis_ore",
             (4, 3, -1): "deepslate_gold_ore", (4, 2, 2): "deepslate_diamond_ore", (4, 1, -2): "deepslate_copper_ore"}
    for (x, z), h in heights.items():
        f.set(x, 0, z, "cobbled_deepslate")
        for y in range(1, h + 1):
            f.set(x, y, z, veins.get((x, y, z)) or mix(x, y, z, [("cobbled_deepslate", 50), ("deepslate[axis=y]", 35), ("tuff", 15)]))
    for x, y, z in ((4, 6, 0), (3, 4, -1), (4, 5, 1)):
        f.set(x, y, z, "amethyst_cluster[facing=up]")
    f.set(3, 2, 2, "lantern[hanging=false]")


def crop(f) -> None:
    """The Crop Selector: a vine trellis with the harvest at its foot. (No block here may be one the farm region
    treats as a crop: short grass, moss carpet, hay, packed mud.)"""
    dais(f, "mud_bricks", "polished_tuff", "mud_brick_stairs", "mud_bricks")
    f.set(0, 1, 0, "stripped_oak_wood")
    for z in range(-2, 3):
        f.set(3, 0, z, "rooted_dirt")
    for z in (-2, 2):
        for y in range(1, 5):
            f.set(3, y, z, "stripped_oak_log[axis=y]")
    for z in range(-3, 4):
        f.set(3, 5, z, "stripped_oak_log[axis=z]")
        f.set(3, 6, z, "flowering_azalea_leaves[persistent=true]" if z % 2 else "azalea_leaves[persistent=true]")
    for z in (-3, -1, 1, 3):
        f.set(4, 5, z, "azalea_leaves[persistent=true]")
        f.set(2, 5, z, "stripped_oak_log[axis=x]") if abs(z) == 1 else None
    for z in (-1, 0, 1):
        for y in (3, 4):
            f.set(3, y, z, "bamboo_fence")
    _cells(f, {(3, 1, -1): "pumpkin", (3, 1, 0): "melon", (3, 1, 1): "carved_pumpkin[facing=west]", (3, 2, 0): "pumpkin",
               (4, 1, 1): "melon", (4, 1, -1): "melon", (4, 0, 1): "rooted_dirt", (4, 0, -1): "rooted_dirt",
               (2, 4, -1): "lantern[hanging=true]", (2, 4, 1): "lantern[hanging=true]"})


def fish(f) -> None:
    """The Fish Selector: a drying frame with the catch line, over a little stone basin."""
    dais(f, "prismarine_bricks", "polished_andesite", "prismarine_brick_stairs", "prismarine_bricks")
    f.set(0, 1, 0, "dark_prismarine")
    for z in range(-2, 3):
        for x in (3, 4, 5):
            rim = abs(z) == 2 or x in (3, 5)
            f.set(x, 0, z, "prismarine_bricks")
            f.set(x, 1, z, "dark_prismarine_slab" if rim else "water")
    f.set(4, 0, 0, "sea_lantern")
    f.set(4, 2, 1, "lily_pad")
    for z in (-3, 3):
        f.set(4, 0, z, "polished_andesite")
        for y in range(1, 6):
            f.set(4, y, z, "stripped_spruce_log[axis=y]")
        f.set(4, 6, z, "spruce_slab")
    for z in range(-4, 5):
        if abs(z) != 3:
            f.set(4, 5, z, "stripped_spruce_log[axis=z]")
    for z, b in ((-1, "lantern[hanging=true]"), (1, "lantern[hanging=true]")):
        f.set(4, 4, z, b)
    f.set(4, 4, 0, "iron_chain")
    f.set(4, 3, 0, "iron_chain")


def rings(f) -> None:
    """Ring Zones: a standing golden ring with a crystal heart."""
    dais(f, "polished_blackstone_bricks", "gilded_blackstone", "polished_blackstone_brick_stairs", "polished_blackstone_bricks")
    f.set(0, 1, 0, "chiseled_polished_blackstone")
    for z in range(-2, 3):
        f.set(3, 0, z, "polished_blackstone_bricks")
    _cells(f, {(3, 1, 0): "chiseled_polished_blackstone", (3, 1, -1): "polished_blackstone_brick_stairs[facing=south]",
               (3, 1, 1): "polished_blackstone_brick_stairs[facing=north]"})
    for y, z in ((2, -1), (2, 0), (2, 1), (3, -2), (4, -2), (5, -2), (3, 2), (4, 2), (5, 2), (6, -1), (6, 0), (6, 1)):
        f.set(3, y, z, "gold_block" if (y + z) % 2 else "raw_gold_block")
    f.set(3, 4, 0, "amethyst_block")
    f.set(3, 5, 0, "amethyst_cluster[facing=up]")
    f.set(3, 3, 0, "amethyst_cluster[facing=down]")


def forge(f) -> None:
    """The Ring Forger: a hooded copper hearth."""
    dais(f, "polished_blackstone_bricks", "polished_andesite", "cut_copper_stairs", "waxed_cut_copper")
    f.set(0, 1, 0, "waxed_chiseled_copper")
    for z in range(-1, 2):
        for x in (3, 4):
            f.set(x, 0, z, "bricks")
            f.set(x, 1, z, "bricks")
    f.set(3, 1, 0, "magma_block")
    f.set(3, 2, 0, "campfire[lit=true,signal_fire=false]")
    for y in (2, 3):
        for x, z in ((3, -1), (3, 1), (4, -1), (4, 0), (4, 1)):
            f.set(x, y, z, "bricks")
    _cells(f, {(3, 4, 0): "waxed_cut_copper", (4, 4, 0): "waxed_cut_copper", (3, 4, -1): "waxed_cut_copper_stairs[facing=south]",
               (4, 4, -1): "waxed_cut_copper_stairs[facing=south]", (3, 4, 1): "waxed_cut_copper_stairs[facing=north]",
               (4, 4, 1): "waxed_cut_copper_stairs[facing=north]", (4, 5, 0): "brick_wall", (4, 6, 0): "brick_wall"})


# ------------------------------------------------------------------ the pet egg's altar (the plugin builds the same)
def egg_altar(f) -> None:
    """Block for block what PetEggs.podium() builds; local y=0 is the block above the paving."""
    for x in range(-2, 3):
        for z in range(-2, 3):
            ax, az = abs(x), abs(z)
            for y in range(0, 5):
                f.set(x, y, z, 0)
            face = ("north" if z > 0 else "south") if az > ax else ("west" if x > 0 else "east")
            if ax == 2 and az == 2:
                f.set(x, 0, z, "stone_brick_wall")
                f.set(x, 1, z, "lantern[hanging=false]")
            elif ax == 2 or az == 2:
                f.set(x, 0, z, f"stone_brick_stairs[facing={face}]")
            else:
                f.set(x, 0, z, "polished_andesite")
                if ax == 0 and az == 0:
                    f.set(x, 1, z, "end_stone_bricks")


# ------------------------------------------------------------------ the AFK courts
def _mat(f, border: str, field: str, ring: str, heart: str) -> None:
    """The 11 x 11 spirit mat: all of it earns. A round formation woven into a square mat."""
    for x in range(-5, 6):
        for z in range(-5, 6):
            r, m = math.hypot(x, z), max(abs(x), abs(z))
            spoke = (x == 0 or z == 0 or abs(x) == abs(z)) and 1.5 < r < 3.6
            f.set(x, 1, z, (border if m == 5 else heart if r <= 1.5 else ring if 3.6 <= r <= 4.5 or spoke else field) + "_carpet")


def afk_mine(f) -> None:
    """The Crystal Circle (mine): eight dark pillars joined by a ring beam, open to the sky, crystals between them.
    Open toward the warp (north) and the gate (south); the anvil stands in the east bay at (7, 1, 0)."""
    for x in range(-11, 12):
        for z in range(-10, 11):
            r, m = math.hypot(x, z), max(abs(x), abs(z))
            if r > 11.4:
                continue
            for y in range(1, 13):
                f.set(x, y, z, 0)
            f.set(x, 0, z, "deepslate_tiles" if m <= 5 else "polished_deepslate" if r > 10.3 else "amethyst_block"
                  if 8.4 < r <= 9.4 and (x * 3 + z * 5) % 7 == 0 else "deepslate_bricks" if 8.4 < r <= 9.4
                  else mix(x, 0, z, [("polished_deepslate", 50), ("tuff_bricks", 35), ("deepslate_bricks", 15)]))
    _mat(f, "purple", "black", "magenta", "white")
    pillars = [(-9, -4), (-4, -9), (4, -9), (9, -4), (9, 4), (4, 9), (-4, 9), (-9, 4)]
    for x, z in pillars:
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            side = {(1, 0): "west", (-1, 0): "east", (0, 1): "north", (0, -1): "south"}[(dx, dz)]
            f.set(x + dx, 1, z + dz, f"polished_deepslate_stairs[facing={side}]")
            f.set(x + dx, 7, z + dz, f"polished_deepslate_stairs[facing={side},half=top]")
        for y in range(1, 8):
            f.set(x, y, z, "chiseled_deepslate" if y in (2, 6) else "polished_deepslate")
        f.set(x, 8, z, "chiseled_deepslate")
    for k, (x1, z1) in enumerate(pillars):                          # the ring beam and its coping
        x2, z2 = pillars[(k + 1) % 8]
        n = max(abs(x2 - x1), abs(z2 - z1))
        for t in range(n + 1):
            x, z = round(x1 + (x2 - x1) * t / n), round(z1 + (z2 - z1) * t / n)
            f.set(x, 8, z, "deepslate_bricks" if t not in (0, n) else "chiseled_deepslate")
            f.set(x, 9, z, "dark_prismarine")
            if 0 < t < n and t % 4 == 2 - (n == 5):
                f.set(x, 7, z, "iron_chain")
                f.set(x, 6, z, "soul_lantern[hanging=true]")
    for x, z in pillars:
        f.set(x, 9, z, "polished_deepslate")
        f.set(x, 10, z, "amethyst_block")
        f.set(x, 11, z, "amethyst_cluster[facing=up]")
    for x, z, h in ((-7, -7, 3), (7, -7, 2), (-7, 7, 2), (7, 7, 3)):                # crystals in the diagonal bays
        f.set(x, 0, z, "smooth_basalt")
        for y in range(1, h + 1):
            f.set(x, y, z, "amethyst_block")
        f.set(x, h + 1, z, "amethyst_cluster[facing=up]")
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if f.get(x + dx, 1, z + dz) == 0:
                f.set(x + dx, 1, z + dz, "medium_amethyst_bud[facing=up]" if (dx + dz) > 0 else "small_amethyst_bud[facing=up]")
    for z in (-1, 0, 1):
        for x in (6, 7, 8):
            f.set(x, 0, z, "chiseled_deepslate" if (x, z) != (7, 0) else "gold_block")
    f.set(7, 1, 0, "anvil[facing=west]")


def afk_farm(f) -> None:
    """The Harvest Pavilion (farm): an open timber hall with a double roof over the mat, planters between the posts.
    Open toward the field (east); the anvil stands in the north bay at (0, 1, -7)."""
    for x in range(-10, 11):
        for z in range(-10, 11):
            m = max(abs(x), abs(z))
            for y in range(1, 24):
                f.set(x, y, z, 0)
            f.set(x, 0, z, "spruce_planks" if m <= 5 else "stripped_spruce_log[axis=%s]" % ("z" if abs(x) == 6 and abs(z) < 6 else "x")
                  if m == 6 else "polished_andesite" if m in (8, 10) else mix(x, 0, z, [("stone_bricks", 60), ("andesite", 20), ("mossy_stone_bricks", 20)]))
    _mat(f, "green", "lime", "yellow", "white")
    for s, half, dist in sides(f, 7, 7):
        cols = {-7, -3, 3, 7}
        for x in cols:
            H.column(s, x, -dist, 1, 7)
        for x in range(-half, half + 1):
            if x not in cols:
                s.set(x, 7, -dist, H.BEAM)
                if x - 1 in cols or x + 1 in cols:
                    s.set(x, 6, -dist, f"{H.BEAM_STAIR}[facing={'west' if x - 1 in cols else 'east'},half=top]")
        for x in (-5, 5):
            s.set(x, 6, -dist, "lantern[hanging=true]")
        s.set(0, 6, -dist, H.PAINT)
        H.bracket_band(s, half, dist, 8, cols, tiers=2)
        for z in range(-dist + 1, -dist + 3):
            for x in range(-half + 1, half):
                s.set(x, 9, z, "mangrove_slab[type=top]")
    Roof(a=10, b=10, profile=[0, 0, 1, 2, 3, 4, 5], kind="hip", ring=5, lift=4, lift_run=6, flare=1, bulge=0, light=True,
         style=H.STYLE_LIGHT).build(f, 10)
    for s, half, dist in sides(f, 5, 5):
        for x in (-5, 5):
            H.column(s, x, -dist, 10, 14)
        for x in range(-4, 5):
            s.set(x, 11, -dist, H.BEAM)
            s.set(x, 12, -dist, H.BEAM)
            s.set(x, 13, -dist, f"{H.LATTICE}[facing=north,open=true,half=bottom]")
            s.set(x, 14, -dist, H.BEAM)
        H.bracket_band(s, half, dist, 15, {-5, 0, 5}, tiers=2)
    for x in range(-4, 5):
        for z in range(-4, 5):
            f.set(x, 16, z, "mangrove_slab[type=top]")
    Roof(a=8, b=8, profile=[0, 0, 1, 2, 3, 5, 7, 10, 13, 16], kind="tent", lift=4, lift_run=5, flare=1, bulge=0, light=True,
         style=H.STYLE_LIGHT).build(f, 17)
    for s, turn in ((f.frame(0, 0, 0, 2), 2), (f.frame(0, 0, 0, 3), 3), (f.frame(0, 0, 0, 0), 0)):   # planters, not on the east side
        for x in (-6, -5, -4, 4, 5, 6):
            s.set(x, 1, -7, "spruce_planks" if abs(x) != 5 else "rooted_dirt")
            s.set(x, 2, -7, "flowering_azalea_leaves[persistent=true]" if abs(x) == 5 else "azalea_leaves[persistent=true]")
    for x in (-1, 0, 1):
        for z in (-8, -7, -6):
            f.set(x, 0, z, "chiseled_stone_bricks" if (x, z) != (0, -7) else "gold_block")
    f.set(0, 1, -7, "anvil[facing=south]")
