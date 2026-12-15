"""Builds the hoes and fishing rods: 28 themes x 5 tiers each, and the Builder's hoe.

    py art/hoes_rods/make.py [hoe|rod] [theme ...] [--tiers=1,5] [--pack=dir] [--models=dir]

Same output as art/pickaxes/build.py: Blockbench projects in art/tools/<theme>, item models, painted / energy / floating
textures, flat icons and item definitions in the pack. Rods also get a `_cast` model and icon without the hanging line.
Identifiers are the ones tools.yml already uses; the inherited abyssal: ids show the matching new tool.
"""
import importlib
import os
import pathlib
import sys
import time
from multiprocessing import Pool

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(HERE))
import kit                              # noqa: E402,F401  (puts art/pickaxes on the path)
import pose                             # noqa: E402
from build import INHERITED, THEMES     # noqa: E402
from sculpt import Pick                 # noqa: E402


def design(kind, theme):
    for mod in sorted(HERE.glob(f"{kind}s_*.py")):
        fn = getattr(importlib.import_module(mod.stem), theme, None)
        if fn is not None and fn.__module__ == mod.stem:
            return fn
    raise SystemExit(f"no {kind} design for {theme}")


def one(job):
    kind, theme, tier, pack, models = job
    t0, name = time.time(), f"{theme}_{kind}_{tier}" if tier else f"{theme}_{kind}"
    fn = design(kind, theme)
    for attempt in range(6):             # another tool may be zipping the pack: a locked file is free again in a moment
        try:
            p = Pick(name)
            fn(p, tier)
            p.build(models or str(ROOT / "art" / "tools" / theme))
            info = p.export(pack, "ascending", f"tools/{name}", getattr(pose, kind)(p))
            return f"{name}: {info} {time.time() - t0:.1f}s"
        except OSError:
            if attempt == 5:
                raise
            time.sleep(1.5)


def aliases(pack, kind, theme, tiers):
    """Every id that ever named this tool: the tier-less id of tools.yml (tier I) and the inherited abyssal: ids."""
    items, old = pack / "assets" / "ascending" / "items" / "tools", pack / "assets" / "abyssal" / "items"
    legacy = INHERITED[THEMES.index(theme)]
    for t in tiers:
        text = (items / f"{theme}_{kind}_{t}.json").read_text(encoding="utf-8")
        targets = [old / "tool3d" / f"{legacy}_{kind}_{t}.json"]
        if t == 1:
            targets += [items / f"{theme}_{kind}.json", old / f"{legacy}_{kind}.json"]
        for f in targets:
            f.parent.mkdir(parents=True, exist_ok=True)
            f.write_text(text, encoding="utf-8")


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    opt = dict(a[2:].split("=", 1) for a in sys.argv[1:] if a.startswith("--") and "=" in a)
    pack = pathlib.Path(opt.get("pack", ROOT / "resourcepack" / "pack"))
    tiers = [int(v) for v in opt.get("tiers", "1,2,3,4,5").split(",")]
    kinds = [a for a in args if a in ("hoe", "rod")] or ["hoe", "rod"]
    themes = [a for a in args if a not in ("hoe", "rod")]
    jobs = []
    for kind in kinds:
        for theme in themes or THEMES + (["builder"] if kind == "hoe" else []):
            jobs += [(kind, theme, t, pack, opt.get("models")) for t in (tiers if theme != "builder" else [0])]
    with Pool(min(6, os.cpu_count() or 2, len(jobs))) as pool:
        for line in pool.imap(one, jobs):
            print(line, flush=True)
    for kind in kinds:
        for theme in themes or THEMES:
            if theme in THEMES:
                aliases(pack, kind, theme, tiers)


if __name__ == "__main__":
    main()
