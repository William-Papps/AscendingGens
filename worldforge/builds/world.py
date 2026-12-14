"""Builds the whole replacement world (the five sect islands) and writes its region files in one pass.

    py worldforge/builds/world.py <world folder>        e.g. run/worldlab/sect  (writes <folder>/region)

The islands share region files, so they must always be written together. Nothing here touches a live server:
point it at a lab world or at the copy used for integration (docs/world/WORLD_REPLACEMENT.md).
"""
from __future__ import annotations

import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
sys.path.insert(0, str(Path(__file__).resolve().parent))
from wf import anvil, connect  # noqa: E402
import farm  # noqa: E402
import lake  # noqa: E402
import mine  # noqa: E402
import spawn  # noqa: E402
import treasure  # noqa: E402


def build_all(log=print) -> list:
    out = []
    for name, mod in (("spawn", spawn), ("mine", mine), ("farm", farm), ("lake", lake), ("treasure", treasure)):
        t0 = time.time()
        c = mod.build()
        connect.fix(c)
        out.append(c)
        log(f"{name}: {time.time() - t0:.0f}s")
    return out


if __name__ == "__main__":
    if len(sys.argv) < 2:
        raise SystemExit(__doc__)
    target = Path(sys.argv[1]).resolve()
    canvases = build_all()
    anvil.write_region_dir(canvases, target / "region")
    print("written to", target / "region")
