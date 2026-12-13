"""Selector tiles: a 3D tile for every mine, farm and pond tier (selectors.yml) in its three states.

    py art/assets/zones.py

abyssal:zone/<ore|crop|fish>/<tier>_<locked|open|selected> (CustomModels.selectorTile), replacing the inherited flat
"Atlantis tiles". Ores are a stone chunk with crystal veins, crops a plant with its produce, fish (or the pond's
other catches) the catch on a lotus pad; colours are sampled from the tier's vanilla texture (colours only). Open is
the plain tile, selected adds a glowing gold ring, locked is the same tile in grey stone with a gold padlock.
"""
import math
import os
import pathlib
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = pathlib.Path(HERE).parents[1]
sys.path.insert(0, str(ROOT / "tools" / "objcubed"))
sys.path.insert(0, HERE)
from toolkit import ToolBuilder, ICON     # noqa: E402
from setkit import Material              # noqa: E402
import props as P                         # noqa: E402
from props import Sub, tone, GOLD, GLOW   # noqa: E402
from forge import M, G                    # noqa: E402
import generators as GEN                  # noqa: E402
from eggs import grey                     # noqa: E402

PACK = ROOT / "resourcepack" / "pack"
OUT = os.path.join(HERE, "zones")
SEL = ROOT / "src" / "main" / "resources" / "selectors.yml"
FISHY = ("carp", "fish", "koi", "eel", "salmon", "minnow", "perch", "ray", "shark", "trout", "loach", "gar", "pike",
         "sturgeon", "whale", "serpent", "dragon", "turtle", "squid", "crab", "jelly", "puffer", "cod")


def saturated(names):
    """(accent hex, body hex): the most saturated and the median colours of the first texture found."""
    import io
    from PIL import Image
    for n in names:
        for folder in ("block", "item"):
            try:
                data = GEN.jar().read(f"assets/minecraft/textures/{folder}/{n}.png")
            except KeyError:
                continue
            px = [p[:3] for p in Image.open(io.BytesIO(data)).convert("RGBA").getdata() if p[3] > 200]
            if not px:
                continue
            sat = sorted(px, key=lambda c: max(c) - min(c))
            lum = sorted(px, key=lambda c: sum(c))
            acc = sat[int(len(sat) * 0.9)]
            body = lum[len(lum) // 2]
            return "%02X%02X%02X" % acc, "%02X%02X%02X" % body
    return "8EC8FF", "8A8E96"


def tiers():
    text = SEL.read_text(encoding="utf-8")
    out = []
    for mode in ("ore", "crop", "fish"):
        sect = text.split(f"\n{mode}:\n", 1)[1]
        sect = re.split(r"\n[a-z]+:\n", sect, maxsplit=1)[0]
        for m in re.finditer(r'^  ([a-z0-9_]+): \{name: "([^"]+)", icon: ([A-Z_]+)(?:, block: ([A-Z_]+))?', sect, re.M):
            out.append((mode, m.group(1), m.group(2), m.group(3), m.group(4)))
    return out


def ore(S, acc, body):
    stone = tone("z_stone_" + body, body)
    for k, (x, y, z, s) in enumerate(((0, -4.0, 0, 8.0), (-3.4, -4.8, 2.4, 4.4), (3.6, -4.6, -2.0, 4.6))):
        S.box((x, y, z), (s, s * 0.6, s * 0.8), stone, "rock", rot=(0, 20 * k, 6 * (k - 1)), detail="patina",
              name=f"rock_{k}")
    crystal = G("z_crys_" + acc, *("%02X%02X%02X" % c[:3] for c in
                                    (tone("x", acc).rim, tone("x", acc).light, tone("x", acc).base, tone("x", acc).shade,
                                     tone("x", acc).deep)))
    P.crystal(Sub(S, (0, 0.6, 0), 1.0), crystal, key="ore_crystal", n=5)
    return crystal


def crop(S, acc, body, name):
    S.disc(S.tool, (0, -5.6, 0), 6.0, 1.6, tone("z_soil", "6A4A30"), "soil", steps=3, facing="y", detail="patina")
    leaf = tone("z_leaf", "6EB850")
    sapling = "sapling" in name.lower() or "bamboo" in name.lower()
    if sapling:
        S.box((0, -1.0, 0), (1.2, 9.0, 1.2), tone("z_trunk", "7A5A3A"), "trunk")
        P.sphere(S, (0, 4.2, 0), 3.8, tone("z_canopy_" + acc, acc), "canopy", layers=6)
        return None
    for k in range(5):
        a = 72 * k
        x, z = 2.4 * math.sin(math.radians(a)), 2.4 * math.cos(math.radians(a))
        S.box((x, -1.6, z), (0.6, 7.0, 0.6), leaf, "stalk", rot=(15 * math.cos(math.radians(a)), 0,
                                                             -15 * math.sin(math.radians(a))), origin=(x, -5.0, z),
              name=f"stalk_{k}")
        S.box((x * 1.4, 2.6, z * 1.4), (1.8, 2.8, 1.8), tone("z_prod_" + acc, acc), "produce", rot=(0, 45, 0),
              detail="weave", name=f"produce_{k}")
    for sx in (1, -1):
        S.box((sx * 2.4, -2.6, 0), (3.4, 0.4, 1.6), leaf, "leaf", rot=(0, 0, sx * 25), name=f"leaf_{sx:+d}")
    return None


def catch(S, acc, body, name):
    S.disc(S.tool, (0, -5.0, 0), 6.6, 0.6, tone("z_pad", "6EB850"), "pad", steps=3, facing="y")
    S.disc(S.tool, (0, -5.6, 0), 7.2, 0.6, P.WATER, "water", steps=3, facing="y")
    if any(w in name.lower() for w in FISHY):
        P.fish(Sub(S, (0, -1.0, 0), 0.8), col=tone("z_fish_" + acc, acc))
        return None
    gemm = G("z_catch_" + acc, *("%02X%02X%02X" % c[:3] for c in (tone("x", acc).rim, tone("x", acc).light,
                                                                     tone("x", acc).base, tone("x", acc).shade,
                                                                     tone("x", acc).deep)))
    P.lotus_flower(Sub(S, (0, -1.6, 0), 0.6))
    S.gem(S.tool, (0, 2.6, 0), 3.4, gemm, "catch_gem", rot=(35, 45, 0))
    return gemm


def build(mode, tid, name, icon, block, state):
    path = f"zone/{mode}/{tid}_{state}"
    t = ToolBuilder(f"{mode}_{tid}_{state}", os.path.join(OUT, mode), kind="icon", size=128)
    acc, body = saturated(GEN.block_names(block or icon) + GEN.drop_names(icon))
    locked = state == "locked"
    S = Sub(t)
    if locked:     # draw in grey: swap the builder's materials as they are added
        orig = t.add

        def add_grey(group, frm, to, mat, key, **kw):
            kw.pop("emissive", None)
            orig(group, frm, to, GREY.setdefault(mat.name, grey(mat)), key + "_l", **kw)
        t.add = add_grey
    glowing = {"ore": lambda: ore(S, acc, body), "crop": lambda: crop(S, acc, body, name),
               "fish": lambda: catch(S, acc, body, name)}[mode]()
    if locked:
        t.add = orig
        S.box((0, -1.6, 6.0), (5.0, 4.0, 2.0), GOLD, "lock_body", detail="engrave")
        S.crescent(S.tool, (0, 0.4, 6.0), 1.8, 0.7, 0.7, GOLD, "lock_shackle", start=0, end=180, segs=5)
        S.box((0, -1.8, 7.05), (0.7, 1.4, 0.15), P.INK, "lock_hole")
        anim = None
    else:
        mats = [glowing] if glowing is not None else []
        if state == "selected":
            for k in range(12):
                a = 30 * k
                x, z = 7.4 * math.sin(math.radians(a)), 7.4 * math.cos(math.radians(a))
                S.box((x, -6.4, z), (4.1, 0.7, 0.7), GLOW, "sel_ring", rot=(0, a + 90, 0), emissive=True,
                      name=f"sel_ring_{k}")
            mats.append(GLOW)
        anim = t.pulse(mats, 0.35) if mats else None
    a, f = anim if anim else (None, 0)
    t.finish(PACK, "abyssal", path, animation=a, frames=f, display=ICON)


GREY = {}

if __name__ == "__main__":
    only = sys.argv[1:]
    n = 0
    for mode, tid, name, icon, block in tiers():
        if only and mode not in only and tid not in only:
            continue
        for state in ("open", "selected", "locked"):
            build(mode, tid, name, icon, block, state)
            n += 1
    print(n, "tiles")
