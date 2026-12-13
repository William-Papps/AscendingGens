"""3D generators: a model for each of the 75 generator tiers and an overlay for each of the 7 mutations.

    py art/assets/generators.py

A generator model encloses its block (the vanilla block stays for interaction; the item display drawn by
IslandManager.updateGenModel covers it): a shrine body in the tier's own colours (sampled from the vanilla block
texture: colours only, no pixels copied), corner pillars and a top platform whose style grows with the generator page
(wood, jade, gold, crystal, celestial), and a sculpted ornament for what the generator produces on top. Mutation
overlays (`mutation.<key>.overlay`) wrap a mutated stack. Registers the IDs (gen.tier.<n>, mutation.<key>.overlay) in
assets.yml with their models and documents them in docs/ASSET_SPECIFICATION.md.
"""
import dataclasses
import math
import os
import pathlib
import re
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = pathlib.Path(HERE).parents[1]
sys.path.insert(0, str(ROOT / "tools" / "objcubed"))
sys.path.insert(0, HERE)
from setkit import Material, _c    # noqa: E402
from toolkit import ToolBuilder    # noqa: E402
import forge                       # noqa: E402
from PIL import Image              # noqa: E402

PACK = ROOT / "resourcepack" / "pack"
JAR = pathlib.Path(os.environ.get("APPDATA", "")) / ".minecraft" / "versions" / "1.21.11" / "1.21.11.jar"
GEN_YML = ROOT / "src" / "main" / "resources" / "generators.yml"
NONE_DISPLAY = {"fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
                "gui": {"rotation": [25, -40, 0], "translation": [0, -1.5, 0], "scale": [0.5, 0.5, 0.5]},
                "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.3, 0.3, 0.3]}}
_jar = None


def jar():
    global _jar
    if _jar is None:
        _jar = zipfile.ZipFile(JAR)
    return _jar


def texture_palette(names, fallback=("C8C8C8",)):
    """Five-step ramp (rim..deep) from the first vanilla texture that exists among `names`."""
    for n in names:
        for folder in ("block", "item"):
            path = f"assets/minecraft/textures/{folder}/{n}.png"
            try:
                data = jar().read(path)
            except KeyError:
                continue
            import io
            im = Image.open(io.BytesIO(data)).convert("RGBA")
            px = [p for p in im.getdata() if p[3] > 200]
            if not px:
                continue
            px.sort(key=lambda p: 0.3 * p[0] + 0.59 * p[1] + 0.11 * p[2])
            q = lambda f: px[min(len(px) - 1, int(f * (len(px) - 1)))]        # noqa: E731
            ramp = [q(0.97), q(0.78), q(0.52), q(0.26), q(0.04)]
            return ["%02X%02X%02X" % c[:3] for c in ramp]
    return [fallback[0]] * 5


def block_names(block):
    b = block.lower()
    out = [b, b + "_side", b + "_top", b + "_front"]
    for pre in ("waxed_", "chiseled_", "polished_", "smooth_", "stripped_"):
        if b.startswith(pre):
            r = b[len(pre):]
            out += [r, r + "_side", r + "_top"]
    out += [b.replace("_block", ""), b.replace("_bricks", "_brick"), b.replace("_tiles", "_tile")]
    special = {"honeycomb_block": ["honeycomb_block"], "waxed_copper_block": ["copper_block"],
               "waxed_exposed_copper": ["exposed_copper"], "waxed_weathered_copper": ["weathered_copper"],
               "waxed_oxidized_copper": ["oxidized_copper"], "waxed_chiseled_copper": ["chiseled_copper"],
               "respawn_anchor": ["respawn_anchor_side0"], "sculk_catalyst": ["sculk_catalyst_side"],
               "sculk_shrieker": ["sculk_shrieker_side"], "creaking_heart": ["creaking_heart"],
               "crimson_hyphae": ["crimson_stem"], "warped_hyphae": ["warped_stem"], "budding_amethyst": ["budding_amethyst"],
               "reinforced_deepslate": ["reinforced_deepslate_side"], "deepslate_emerald_ore": ["deepslate_emerald_ore"],
               "ancient_debris": ["ancient_debris_side"], "lodestone": ["lodestone_side"]}
    return special.get(b, []) + out


def drop_names(drop):
    d = drop.lower().rstrip("_")
    return [d, d + "_5", d.replace("_", "")]


ORNAMENT = {}
for k in ("sand clay_ball mud snowball glowstone_dust redstone bone_meal gunpowder blaze_powder coal flint "
          "magma_cream").split():
    ORNAMENT[k] = "pile"
for k in ("dried_kelp seagrass bamboo stick nether_wart warped_fungus glow_berries chorus_fruit sculk_vein "
          "resin_clump").split():
    ORNAMENT[k] = "plant"
for k in "cod tropical_fish pufferfish salmon".split():
    ORNAMENT[k] = "fish"
for k in "turtle_scute nautilus_shell shulker_shell armadillo_scute".split():
    ORNAMENT[k] = "shell"
for k in "ink_sac glow_ink_sac".split():
    ORNAMENT[k] = "ink"
for k in ("prismarine_shard prismarine_crystals amethyst_shard echo_shard quartz amethyst_cluster ice lapis_lazuli "
          "emerald diamond").split():
    ORNAMENT[k] = "crystal"
for k in "raw_copper copper_ingot iron_ingot gold_ingot netherite_scrap netherite_ingot gold_nugget".split():
    ORNAMENT[k] = "ingot"
for k in "lightning_rod brush trident mace compass clock recovery_compass blaze_rod".split():
    ORNAMENT[k] = "relic"
for k in ("ender_pearl ghast_tear ender_eye slime_ball heart_of_the_sea conduit heavy_core end_crystal nether_star "
          "dragon_egg").split():
    ORNAMENT[k] = "orb"
for k in "golden_apple enchanted_golden_apple".split():
    ORNAMENT[k] = "peach"
for k in "phantom_membrane elytra dragon_breath".split():
    ORNAMENT[k] = "wings"
for k in "totem_of_undying experience_bottle netherite_upgrade_smithing_template disc_fragment_5".split():
    ORNAMENT[k] = "tablet"

PAGE_FRAME = [
    forge.M("frame_wood", "B08A64", "8E6A48", "704F33", "543925", "352315"),
    forge.JADE, forge.GOLD,
    forge.M("frame_crystal", "FFFFFF", "E6F4FF", "C4DEF8", "98BCE6", "6A90C4"),
    forge.ELECTRUM,
]
PAGE_GLOW = [None, None, forge.G("gen_glow_gold", "FFFDE0", "FFEFA0", "FFD45A", "E8A830", "A8741A"),
             forge.G("gen_glow_crystal", "FFFFFF", "E6FBFF", "B4EEFF", "7DD4F5", "44A2D6"),
             forge.G("gen_glow_celestial", "FFFFFF", "F4ECFF", "DCC8FF", "B89AF5", "8C6AD8")]


def tiers():
    out = []
    for m in re.finditer(r'^  - \{name: "([^"]+)", block: ([A-Z_]+), drop: ([A-Z_]+)', GEN_YML.read_text(encoding="utf-8"),
                         re.M):
        out.append(m.groups())
    return out


def ornament(t, kind, dm, glow, y0):
    add = t.add
    if kind == "pile":
        for k, (r, h) in enumerate(((4.4, 1.0), (3.4, 1.0), (2.2, 1.0), (1.1, 0.9))):
            t.roundel(t.tool, (0, y0 + 0.5 + k * 0.95, 0), r, h, dm, f"pile{k}", facing="y")
    elif kind == "plant":
        for k, (x, z, h, a) in enumerate(((0, 0, 6.0, 0), (-2.2, 1.0, 4.4, 14), (2.0, -1.2, 4.8, -12), (0.8, 2.2, 3.6, -20))):
            add(t.tool, (x - 0.5, y0, z - 0.5), (x + 0.5, y0 + h, z + 0.5), dm, f"stalk{k % 2}", rot=(a * 0.5, 0, a),
                origin=(x, y0, z), detail="groove", name=f"stalk_{k}")
            add(t.tool, (x - 1.4, y0 + h - 0.6, z - 0.15), (x + 1.4, y0 + h + 1.4, z + 0.15), dm, "leaf",
                rot=(a * 0.5, 45 * k, a), origin=(x, y0, z), name=f"leaf_{k}")
    elif kind == "fish":
        water = forge.M("pond", "C8ECFF", "8CCBF2", "5AA6E0", "3C80C0", "23538A")
        add(t.tool, (-6.0, y0, -6.0), (6.0, y0 + 1.8, 6.0), forge.STONE, "basin")
        add(t.tool, (-5.0, y0 + 1.0, -5.0), (5.0, y0 + 1.9, 5.0), water, "water")
        add(t.tool, (-2.6, y0 + 2.0, -1.0), (1.6, y0 + 3.6, 1.0), dm, "fish_body", rot=(0, 25, 0), origin=(0, y0 + 2.8, 0))
        add(t.tool, (1.4, y0 + 2.2, -0.2), (3.4, y0 + 3.4, 0.2), dm, "fish_tail", rot=(0, 25, 20), origin=(0, y0 + 2.8, 0))
    elif kind == "shell":
        t.cone_plates(t.tool, (0, y0 + 4.6, 0), 4.8, 40, 10, 0.6, dm, "shell", detail="hex")
    elif kind == "ink":
        add(t.tool, (-3.0, y0, -3.0), (3.0, y0 + 3.6, 3.0), forge.M("ink_pot", "6A6070", "4D4552", "37313B", "26222A",
                                                                         "151217"), "ink_pot")
        add(t.tool, (-2.4, y0 + 3.0, -2.4), (2.4, y0 + 3.7, 2.4), dm, "ink")
        add(t.tool, (-0.3, y0 + 3.0, -0.3), (0.3, y0 + 9.0, 0.3), forge.M("brush", "E9C895", "D4AC72", "B98F56",
                                                                            "94703F", "634A27"), "brush", rot=(0, 0, 18),
            origin=(0, y0 + 3.0, 0))
    elif kind == "crystal":
        for k, (x, z, h, rz, rx) in enumerate(((0, 0, 7.0, 0, 0), (-2.4, 1.0, 4.6, 18, -8), (2.4, -0.8, 5.2, -20, 10),
                                               (0.8, 2.4, 3.8, -8, -18), (-1.4, -2.2, 4.2, 10, 16))):
            w = 1.9 if k == 0 else 1.3
            add(t.tool, (x - w / 2, y0, z - w / 2), (x + w / 2, y0 + h, z + w / 2), dm, f"crystal{min(k, 1)}",
                rot=(rx, 45, rz), origin=(x, y0, z), detail="facet", emissive=glow is not None, name=f"crystal_{k}")
    elif kind == "ingot":
        for k, (x, y, z, a) in enumerate(((-1.6, 0, 0, 0), (1.6, 0, 0, 0), (0, 1.4, 0, 90))):
            add(t.tool, (x - 1.2, y0 + y, z - 2.4), (x + 1.2, y0 + y + 1.4, z + 2.4), dm, "ingot", rot=(0, a, 0),
                origin=(x, y0 + y, z), detail="sheen", name=f"ingot_{k}")
    elif kind == "relic":
        add(t.tool, (-2.0, y0, -2.0), (2.0, y0 + 1.2, 2.0), forge.GOLD, "relic_stand")
        add(t.tool, (-0.4, y0 + 1.0, -0.4), (0.4, y0 + 7.6, 0.4), dm, "relic_shaft")
        add(t.tool, (-1.8, y0 + 6.6, -0.5), (1.8, y0 + 8.0, 0.5), dm, "relic_head", detail="engrave")
    elif kind == "orb":
        t.gem(t.tool, (0, y0 + 4.0, 0), 4.2, dm, "orb", rot=(35, 45, 0), emissive=True)
        t.crescent(t.tool, (0, y0 + 4.0, 0), 4.2, 0.45, 0.4, forge.GOLD, "orb_ring", start=0, end=360, segs=10)
        add(t.tool, (-1.6, y0, -1.6), (1.6, y0 + 1.0, 1.6), forge.GOLD, "orb_stand")
    elif kind == "peach":
        peach = forge.M("peach", "FFE6D6", "FFBFA0", "F59672", "D26A4A", "8E3E26")
        t.gem(t.tool, (0, y0 + 2.8, 0), 4.0, peach if dm is None else peach, "peach", rot=(0, 45, 0), emissive=False)
        add(t.tool, (-0.3, y0 + 4.8, -0.3), (0.3, y0 + 6.0, 0.3), forge.M("stem", "8E6A48", "704F33", "543925", "352315",
                                                                           "1E140C"), "peach_stem")
        add(t.tool, (0.2, y0 + 5.4, -0.2), (2.6, y0 + 5.8, 0.2), forge.M("pleaf", "B4E58F", "86C95E", "62A83E",
                                                                          "47842B", "2B5419"), "peach_leaf",
            rot=(0, 0, 20), origin=(0.2, y0 + 5.6, 0))
    elif kind == "wings":
        for side in (1, -1):
            for k in range(3):
                add(t.tool, (side * 0.6 - 0.6, y0, -0.2), (side * 0.6 + 0.6, y0 + 6.0 - k, 0.2), dm, f"wing{k}",
                    rot=(0, 0, -side * (30 + 18 * k)), origin=(side * 0.6, y0, 0), name=f"wing_{side:+d}_{k}")
    elif kind == "tablet":
        add(t.tool, (-3.0, y0, -0.8), (3.0, y0 + 7.0, 0.8), dm, "tablet", detail="script", trim=forge.GOLD)


FRAME_KIND = ["wood", "jade", "metal", "jade", "metal"]     # painter v2 kind of each page's frame


def generator(level, name, block, drop):
    """A small shrine that still reads as its block at a glance (the core keeps the block's colours): a stepped
    plinth, a recessed core with a panel and a socketed emblem on every face, corner pillars with capitals, and a
    two-tier eave lid with lifted corners holding what the generator produces. Painter v2 materials."""
    page = min(4, (level - 1) // 15)
    body = Material(f"gen_body_{level}", *(_c(h) for h in texture_palette(block_names(block))), kind="stone")
    dm = Material(f"gen_drop_{level}", *(_c(h) for h in texture_palette(drop_names(drop))))
    frame = dataclasses.replace(PAGE_FRAME[page], kind=FRAME_KIND[page])
    gold = dataclasses.replace(forge.GOLD, kind="metal")
    glow = PAGE_GLOW[page]
    trim = gold if page >= 2 else frame

    def fn(t):
        add = t.add
        # stepped plinth
        add(t.tool, (-8.3, -8.3, -8.3), (8.3, -6.6, 8.3), frame, "plinth", hide=("down",))
        add(t.tool, (-7.6, -6.7, -7.6), (7.6, -6.0, 7.6), trim, "plinth_step", hide=("down",))
        # the recessed core in the block's own colours, a panel on each face
        add(t.tool, (-6.6, -6.1, -6.6), (6.6, 5.0, 6.6), body, "core", detail="panel", hide=("up", "down"))
        # an emblem on every face: a socket ring with a gem (glowing from the gold page on)
        for k, (c, facing) in enumerate((((0, -0.6, -6.75), "z"), ((0, -0.6, 6.75), "z"), ((6.75, -0.6, 0), "x"),
                                         ((-6.75, -0.6, 0), "x"))):
            t.roundel(t.tool, c, 2.3, 0.5, trim, "emblem", facing=facing, name=f"emblem_{k}")
            gem = glow if glow is not None else dm
            off = {"z": (0, 0, -0.3 if c[2] < 0 else 0.3), "x": (0.3 if c[0] > 0 else -0.3, 0, 0)}[facing]
            t.gem(t.tool, tuple(a + b for a, b in zip(c, off)), 1.6, gem, "emblem_gem", name=f"emblem_gem_{k}",
                  rot=(0, 0, 45) if facing == "z" else (45, 0, 0), emissive=glow is not None)
        # corner pillars with capitals
        for k, (x, z) in enumerate(((-7.0, -7.0), (7.0, -7.0), (-7.0, 7.0), (7.0, 7.0))):
            add(t.tool, (x - 1.2, -6.1, z - 1.2), (x + 1.2, 5.0, z + 1.2), frame, "pillar", name=f"pillar_{k}")
            add(t.tool, (x - 1.5, 4.2, z - 1.5), (x + 1.5, 5.2, z + 1.5), trim, "capital", name=f"capital_{k}")
        # two-tier eave lid with lifted corners
        add(t.tool, (-8.7, 5.1, -8.7), (8.7, 6.2, 8.7), frame, "eave")
        for k, (sx, sz) in enumerate(((-1, -1), (1, -1), (-1, 1), (1, 1))):
            add(t.tool, (sx * 8.7 - 1.2, 5.6, sz * 8.7 - 1.2), (sx * 8.7 + 1.2, 6.9, sz * 8.7 + 1.2), trim,
                "eave_corner", name=f"eave_corner_{k}")
        add(t.tool, (-6.4, 6.1, -6.4), (6.4, 7.1, 6.4), trim, "lid")
        add(t.tool, (-4.6, 7.0, -4.6), (4.6, 7.8, 4.6), frame, "dais")
        if page == 4:
            t.crescent(t.tool, (0, 14.5, 0), 6.0, 0.45, 0.35, gold, "halo", start=0, end=360, segs=12, facing="z")
        ornament(t, ORNAMENT.get(drop.lower().rstrip("_"), "orb"), dm, glow, 7.8)
        if glow is not None:
            return t.pulse([glow] + ([dm] if ORNAMENT.get(drop.lower(), "orb") in ("crystal", "orb") else []), 0.35)
    return fn


OVERLAY_COL = forge.MUTATIONS


def overlay(key):
    def fn(t):
        c = forge.G(f"ov_{key}", *OVERLAY_COL[key])
        add = t.add
        if key in ("golden", "immortal", "primordial"):
            for k, (x, z) in enumerate(((-8.8, -8.8), (8.8, -8.8), (-8.8, 8.8), (8.8, 8.8))):
                add(t.tool, (x - 0.5, -8.8, z - 0.5), (x + 0.5, 8.8, z + 0.5), forge.GOLD, "bracket", name=f"bracket_{k}")
                t.gem(t.tool, (x, 9.6, z), 1.2, c, "bracket_gem", name=f"bracket_gem_{k}")
        if key == "spiritbound":
            for k in range(8):
                a = 45 * k
                y = -6 + 1.6 * k
                x, z = 9.0 * math.sin(math.radians(a)), 9.0 * math.cos(math.radians(a))
                add(t.tool, (x - 1.4, y - 0.3, z - 0.3), (x + 1.4, y + 0.3, z + 0.3), c, "vine", rot=(0, a + 90, 25),
                    origin=(x, y, z), emissive=True, name=f"vine_{k}")
        if key == "celestial":
            for k, (x, z) in enumerate(((-8.6, -8.6), (8.6, -8.6), (-8.6, 8.6), (8.6, 8.6))):
                add(t.tool, (x - 0.8, 8.0, z - 0.8), (x + 0.8, 12.0, z + 0.8), c, "corner_crystal", rot=(0, 45, 0),
                    origin=(x, 8.0, z), detail="facet", emissive=True, name=f"corner_crystal_{k}")
        if key == "corrupted":
            for k in range(6):
                a = 60 * k
                x, z = 9.2 * math.sin(math.radians(a)), 9.2 * math.cos(math.radians(a))
                add(t.tool, (x - 0.6, -4 + 2 * (k % 3), z - 0.6), (x + 0.6, 2 + 2 * (k % 3), z + 0.6), c, "shard",
                    rot=(20, a, 25), origin=(x, 0, z), detail="facet", emissive=True, name=f"shard_{k}")
        if key == "voidborn":
            for k in range(12):
                a = 30 * k
                x, z = 10.0 * math.sin(math.radians(a)), 10.0 * math.cos(math.radians(a))
                add(t.tool, (x - 1.6, 4.0, z - 0.3), (x + 1.6, 4.6, z + 0.3), c, "void_ring", rot=(0, a + 90, 0),
                    origin=(x, 4.3, z), name=f"void_ring_{k}")
        if key == "immortal":
            for k, (x, z) in enumerate(((-8.8, -8.8), (8.8, -8.8), (-8.8, 8.8), (8.8, 8.8))):
                add(t.tool, (x - 0.35, 10.0, z - 0.35), (x + 0.35, 20.0, z + 0.35), c, "light_pillar", emissive=True,
                    name=f"light_pillar_{k}")
        if key in ("primordial", "immortal"):
            for k in range(12):
                a = 30 * k
                x, z = 8.6 * math.sin(math.radians(a)), 8.6 * math.cos(math.radians(a))
                add(t.tool, (x - 1.4, 17.0, z - 0.25), (x + 1.4, 17.5, z + 0.25), forge.GOLD if key == "immortal"
                    else forge.ELECTRUM, "halo", rot=(0, a + 90, 0), origin=(x, 17.25, z), emissive=True,
                    name=f"halo_{k}")
        return t.pulse([c], 0.45)
    return fn


def register(ids):
    """Adds the IDs to assets.yml (with models) and to the asset specification if missing."""
    yml = forge.ASSETS_YML.read_text(encoding="utf-8")
    spec_p = ROOT / "docs" / "ASSET_SPECIFICATION.md"
    spec = spec_p.read_text(encoding="utf-8")
    add_yml, add_spec = [], []
    for aid, placeholder, purpose in ids:
        if f"  {aid}:" not in yml:
            add_yml.append(f'  {aid}: {{placeholder: {placeholder}, model: ""}}')
        if f"`{aid}`" not in spec:
            add_spec.append(f"| `{aid}` | {purpose} | item model (item display) | {placeholder} | delivered |")
    if add_yml:
        yml = yml.replace("items:\n", "items:\n  # ---- 3D generators and mutation overlays (art/assets/generators.py) ----\n"
                          + "\n".join(add_yml) + "\n", 1)
        forge.ASSETS_YML.write_text(yml, encoding="utf-8")
    if add_spec:
        spec = spec.rstrip() + ("\n\n## 17. 3D generators (2026-12-14)\n\n`IslandManager.updateGenModel` shows each stack's "
                                "`gen.tier.<level>` model as an item display enclosing its block (the block stays for "
                                "interaction) and a mutated stack's `mutation.<key>.overlay`; config "
                                "`resource-pack.generator-models` (default true). Built by `art/assets/generators.py`.\n\n"
                                "| ID | Purpose | Kind | Placeholder | Status |\n|---|---|---|---|---|\n"
                                if "## 17. 3D generators" not in spec else "\n") + "\n".join(add_spec) + "\n"
        spec_p.write_text(spec, encoding="utf-8")


if __name__ == "__main__":
    ids = []
    for level, (name, block, drop) in enumerate(tiers(), start=1):
        forge.build(f"gen.tier.{level}", "generators", generator(level, name, block, drop), size=128,
                    display=NONE_DISPLAY)
        ids.append((f"gen.tier.{level}", block, f"{name}: 3D generator (tier {level})"))
    for key in forge.MUTATIONS:
        forge.build(f"mutation.{key}.overlay", "mutation_overlays", overlay(key), display=NONE_DISPLAY)
        ids.append((f"mutation.{key}.overlay", "GLASS", f"{key.title()} mutation overlay around a mutated generator"))
    register(ids)
    forge.write_registry()
