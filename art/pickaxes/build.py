"""Builds the pickaxe collection: 28 themes x 5 tiers, the Builder's pickaxe and the Rudolph skin.

    py art/pickaxes/build.py [theme ...] [--tiers=1,5] [--pack=dir]

Writes art/tools/<theme>/<theme>_pickaxe_<tier>.bbmodel (editable Blockbench projects) and, for the pack, the item
model, its painted / energy / floating textures, the flat inventory icon and the item definition that picks the icon
in the GUI and the sculpture everywhere else. Identifiers are the ones tools.yml already uses.
"""
import importlib
import pathlib
import sys
import time

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(HERE))
from sculpt import Pick                 # noqa: E402
from display import displays            # noqa: E402

THEMES = ["bamboo", "peach_blossom", "willow", "jade", "lotus", "azure_cloud", "golden_crane", "violet_qi", "cinnabar",
          "emerald_serpent", "bronze_talisman", "mountain_spirit", "mistveil", "gale_sword", "silver_moon",
          "meteor_iron", "azure_sky", "eclipse", "qilin_horn", "spirit_fox", "thundercloud", "frostsoul",
          "phoenix_flame", "starsteel", "heavenly_sun", "jade_dragon", "celestial_void", "eternal_dao"]


# the inherited Abyssal looks in the same catalogue order: their item ids now show the matching new pickaxe
INHERITED = ["driftwood", "coral", "kelp", "prismarine", "pearl", "glacier", "gilded", "amethyst", "magma", "leviathan",
             "sunken_bronze", "barnacle", "seafoam", "riptide", "moonlit", "abyssal_iron", "sapphire", "obsidian",
             "kraken_bone", "siren", "stormcaller", "frostbite", "hydrothermal", "bioluminescent", "atlantean", "tidelord",
             "void_current", "eternal_abyss"]


SINGLES = ["builder", "reindeer"]        # one look each: the shop's Builder's Pickaxe and the Christmas skin


def aliases(pack, theme, tiers):
    """Every id that ever named this pickaxe: the tier-less id of tools.yml (tier I) and the inherited abyssal: ids."""
    items = pack / "assets" / "ascending" / "items" / "tools"
    old = pack / "assets" / "abyssal" / "items"
    legacy = INHERITED[THEMES.index(theme)]
    for t in tiers:
        text = (items / f"{theme}_pickaxe_{t}.json").read_text(encoding="utf-8")
        targets = [old / "tool3d" / f"{legacy}_pickaxe_{t}.json"]
        if t == 1:
            targets += [items / f"{theme}_pickaxe.json", old / f"{legacy}_pickaxe.json"]
        for f in targets:
            f.parent.mkdir(parents=True, exist_ok=True)
            f.write_text(text, encoding="utf-8")


def design(theme):
    for mod in sorted(HERE.glob("t[0-9]_*.py")):
        fn = getattr(importlib.import_module(mod.stem), theme, None)
        if fn is not None and fn.__module__ == mod.stem:
            return fn
    raise SystemExit(f"no design for {theme}")


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    opt = dict(a[2:].split("=", 1) for a in sys.argv[1:] if a.startswith("--") and "=" in a)
    pack = pathlib.Path(opt.get("pack", ROOT / "resourcepack" / "pack"))
    tiers = [int(v) for v in opt.get("tiers", "1,2,3,4,5").split(",")]
    for theme in args or THEMES + SINGLES:
        for attempt in range(6):        # another tool may be zipping the pack: a locked file is free again in a moment
            try:
                one(theme, tiers, pack, opt)
                break
            except OSError:
                if attempt == 5:
                    raise
                time.sleep(1.5)


def one(theme, tiers, pack, opt):
    fn = design(theme)
    for tier in (tiers if theme not in SINGLES else [0]):
        t0 = time.time()
        name = f"{theme}_pickaxe_{tier}" if tier else f"{theme}_pickaxe"
        p = Pick(name)
        fn(p, tier)
        out = pathlib.Path(opt["models"]) if "models" in opt else ROOT / "art" / "tools" / theme
        p.build(str(out))
        info = p.export(pack, "ascending", f"tools/{name}", displays(p))
        print(f"{name}: {info} {time.time() - t0:.1f}s", flush=True)
    if theme in THEMES:
        aliases(pack, theme, tiers)
    elif theme == "reindeer":           # the skin's own id (Cosmetics: abyssal:xmas_<skin>)
        items = pack / "assets"
        (items / "abyssal" / "items" / "xmas_reindeer_pickaxe.json").write_text(
            (items / "ascending" / "items" / "tools" / "reindeer_pickaxe.json").read_text(encoding="utf-8"),
            encoding="utf-8")


if __name__ == "__main__":
    main()
