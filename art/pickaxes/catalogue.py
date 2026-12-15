"""Review sheets and integrity check of the tool collections.

    py art/pickaxes/catalogue.py check [hoe|rod]     every id of tools.yml / tool-looks.yml / assets.yml resolves
    py art/pickaxes/catalogue.py sheets [hoe|rod]    docs/visual-review/<kind>s: progression pages, tier V, all icons

Without a kind: the pickaxes.
"""
import json
import math
import re
import sys

from PIL import Image, ImageDraw, ImageFont

import build
import view

ROOT, PACK = view.ROOT, view.ROOT / "resourcepack" / "pack" / "assets"
SINGLES = {"pickaxe": ("ascending:tools/builder_pickaxe", "abyssal:xmas_reindeer_pickaxe"), "hoe": ("ascending:tools/builder_hoe",),
           "rod": ()}
BG = (30, 32, 41, 255)


def check(kind="pickaxe"):
    bad, n, quads = [], 0, []

    def item(ref):
        ns, path = ref.split(":")
        f = PACK / ns / "items" / f"{path}.json"
        if not f.exists():
            bad.append(f"no item definition {ref}")
            return
        for m in set(re.findall(r'"model": ?"([^"]+)"', f.read_text(encoding="utf-8"))):
            model(m)

    def model(ref):
        ns, path = ref.split(":")
        f = PACK / ns / "models" / f"{path}.json"
        if not f.exists():
            bad.append(f"no model {ref}")
            return
        d = json.loads(f.read_text(encoding="utf-8"))
        for t in d["textures"].values():
            tn, tp = t.split(":")
            png = PACK / tn / "textures" / f"{tp}.png"
            if not png.exists():
                bad.append(f"no texture {t}")
                continue
            w, h = Image.open(png).size
            if h != w and not png.with_suffix(".png.mcmeta").exists():
                bad.append(f"{t}: strip without mcmeta")
        keys = set(d["textures"])
        for e in d.get("elements", ()):
            if min(e["from"] + e["to"]) < -16 or max(e["from"] + e["to"]) > 32:
                bad.append(f"{ref}: element outside -16..32")
            if any(face["texture"][1:] not in keys for face in e["faces"].values()):
                bad.append(f"{ref}: unknown texture key")
        if "elements" in d:
            quads.append((sum(len(e["faces"]) for e in d["elements"]), ref))
    res = ROOT / "src" / "main" / "resources"
    tools = re.findall(rf'model: "([a-z]+:[^"]*_{kind})"', (res / "tools.yml").read_text(encoding="utf-8"))
    assert len(tools) == 28, len(tools)
    staged = re.findall(rf'- "([a-z]+:[^"]*_{kind})"', (res / "tool-looks.yml").read_text(encoding="utf-8"))
    for ref in tools + staged:
        n += 1
        item(ref)
        ns, path = ref.split(":")
        for t in range(1, 6):
            n += 1
            item(f"abyssal:tool3d/{path}_{t}" if ns == "abyssal" else f"{ref}_{t}")
    for ref in SINGLES[kind]:
        n += 1
        item(ref)
    for b in bad:
        print("BAD", b)
    print(f"{n} ids checked, {len(bad)} problems; heaviest model: {max(quads)}")
    return not bad


def font(size):
    try:
        return ImageFont.truetype("arial.ttf", size)
    except OSError:
        return ImageFont.load_default()


def render(name, size, scale, angle=(12, 34, 0), centre=(-.5, 1, 0)):
    if "_rod" in name:          # rods use the whole height a model may have
        scale, centre = scale * .86, (1, -.5, 0)
    return view.ortho(view.load(name)[0], angle, size, scale, centre=centre)


def sheets(kind="pickaxe"):
    OUT = ROOT / "docs" / "visual-review" / f"{kind}s"
    OUT.mkdir(parents=True, exist_ok=True)
    title = {t: t.replace("_", " ").title() for t in build.THEMES}
    cw, ch = 250, 262
    for page in range(4):
        themes = build.THEMES[page * 7:page * 7 + 7]
        im = Image.new("RGBA", (120 + cw * 5, 34 + ch * 7), BG)
        d = ImageDraw.Draw(im)
        for t in range(5):
            d.text((120 + cw * t + cw // 2 - 20, 8), f"Tier {'I II III IV V'.split()[t]}", font=font(17), fill=(240, 222, 170))
        for r, th in enumerate(themes):
            y = 34 + r * ch
            d.line((0, y, im.width, y), fill=(52, 55, 68))
            d.multiline_text((10, y + ch // 2 - 22), f"{page * 7 + r + 1}\n" + title[th].replace(" ", "\n"), font=font(17),
                             fill=(240, 222, 170))
            for t in range(5):
                n = f"{th}_{kind}_{t + 1}"
                im.alpha_composite(render(n, (cw, ch), 5.9), (120 + cw * t, y))
                im.alpha_composite(view.icon_of(n).resize((64, 64), Image.NEAREST), (120 + cw * t + 4, y + ch - 68))
        im.convert("RGB").save(OUT / f"progression-{page + 1}.jpg", quality=90)
        print(f"progression-{page + 1}")
    cols, cw, ch = 7, 270, 300
    im = Image.new("RGBA", (cw * cols, 40 + ch * 4), BG)
    d = ImageDraw.Draw(im)
    d.text((12, 8), f"AscendingGens {kind}s: the 28 tools at tier V, from mortal bamboo to the Eternal Dao", font=font(20),
           fill=(240, 222, 170))
    for i, th in enumerate(build.THEMES):
        x, y = i % cols * cw, 40 + i // cols * ch
        im.alpha_composite(render(f"{th}_{kind}_5", (cw, ch - 20), 6.4), (x, y))
        d.text((x + cw // 2 - len(title[th]) * 4, y + ch - 22), title[th], font=font(16), fill=(214, 216, 226))
    im.convert("RGB").save(OUT / "lineup-tier-5.jpg", quality=92)
    names = [f"{th}_{kind}_{t}" for th in build.THEMES for t in range(1, 6)] + {
        "pickaxe": ["builder_pickaxe", "reindeer_pickaxe"], "hoe": ["builder_hoe"], "rod": []}[kind]
    s = 72
    im = Image.new("RGBA", (s * 20, s * math.ceil(len(names) / 20)), (139, 139, 139, 255))
    for i, n in enumerate(names):
        im.alpha_composite(view.icon_of(n).resize((64, 64), Image.NEAREST), (i % 20 * s + 4, i // 20 * s + 4))
    im.convert("RGB").save(OUT / "icons.png")
    print("lineup-tier-5, icons")


if __name__ == "__main__":
    what, which = sys.argv[1], (sys.argv[2:] or ["pickaxe"])[0]
    if what == "check":
        sys.exit(0 if check(which) else 1)
    sheets(which)
