"""Contact sheet of armour sets from Blockbench: one column per set (e.g. a family's four tiers), front three-quarter
and back views, labelled.

    py tools/objcubed/contact_sheet.py docs/visual-review/armour/wanderer.png art/armour/wanderer/wanderer_*.bbmodel

Captures with bbview.mjs (the installed Blockbench, isolated profile) into build/contact/<name>-*.png.
"""
import glob
import pathlib
import subprocess
import sys

from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parents[2]
VIEWS = ("isometric_right", "north", "south")      # front three-quarter, front, back (armour faces north)


def main():
    out = pathlib.Path(sys.argv[1])
    models = []
    for a in sys.argv[2:]:
        models += sorted(glob.glob(a)) or [a]
    cap = ROOT / "build" / "contact"
    cap.mkdir(parents=True, exist_ok=True)
    subprocess.run(["node", str(ROOT / "tools" / "objcubed" / "bbview.mjs"), str(cap), "--angles=" + ",".join(VIEWS), "--modes=textured", *models], check=True,
                   stdout=subprocess.DEVNULL)
    cols = []
    for mpath in models:
        name = pathlib.Path(mpath).stem
        ims = [Image.open(cap / f"{name}-{v}-textured.png").convert("RGBA") for v in VIEWS]
        cols.append((name, ims))
    cw = max(max(i.width for i in ims) for _, ims in cols)
    rh = [max(ims[k].height for _, ims in cols) for k in range(len(VIEWS))]
    sheet = Image.new("RGBA", (cw * len(cols), 28 + sum(rh)), (34, 36, 44, 255))
    d = ImageDraw.Draw(sheet)
    for c, (name, ims) in enumerate(cols):
        d.text((c * cw + 8, 8), name, fill=(240, 230, 190, 255))
        y = 28
        for k, im in enumerate(ims):
            sheet.paste(im, (c * cw + (cw - im.width) // 2, y + (rh[k] - im.height) // 2), im)
            y += rh[k]
    scale = min(1.0, 1800 / sheet.width)
    if scale < 1:
        sheet = sheet.resize((int(sheet.width * scale), int(sheet.height * scale)), Image.LANCZOS)
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.convert("RGB").save(out)
    print(out, sheet.size)


if __name__ == "__main__":
    main()
