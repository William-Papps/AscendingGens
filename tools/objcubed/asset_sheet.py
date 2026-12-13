"""Grid sheet of forged asset models from Blockbench (front three-quarter view), one per category.

    py tools/objcubed/asset_sheet.py <category> [columns] [angle]      -> build/contact/assets_<category>.png
"""
import pathlib
import subprocess
import sys

from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parents[2]


def main():
    cat = sys.argv[1]
    cols = int(sys.argv[2]) if len(sys.argv) > 2 else 8
    angle = sys.argv[3] if len(sys.argv) > 3 else "isometric_right"     # isometric_left: the front (+z) side
    models = sorted(str(p) for p in (ROOT / "art" / "assets" / cat).glob("*.bbmodel"))
    order = ROOT / "art" / "assets" / cat / "order.txt"        # optional: one model name per line
    if order.exists():
        rank = {n.strip(): i for i, n in enumerate(order.read_text(encoding="utf-8").split())}
        models.sort(key=lambda m: rank.get(pathlib.Path(m).stem, 10 ** 6))
    cap = ROOT / "build" / "contact" / "assets"
    cap.mkdir(parents=True, exist_ok=True)
    subprocess.run(["node", str(ROOT / "tools" / "objcubed" / "bbview.mjs"), str(cap), *models,
                    f"--angles={angle}", "--modes=textured"], check=True, stdout=subprocess.DEVNULL)
    ims = [(pathlib.Path(m).stem, Image.open(cap / f"{pathlib.Path(m).stem}-{angle}-textured.png").convert("RGBA"))
           for m in models]
    cell = 220
    rows = (len(ims) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * cell, rows * (cell + 14)), (34, 36, 44, 255))
    d = ImageDraw.Draw(sheet)
    for k, (name, im) in enumerate(ims):
        im.thumbnail((cell - 10, cell - 10))
        x, y = (k % cols) * cell, (k // cols) * (cell + 14)
        sheet.paste(im, (x + (cell - im.width) // 2, y + 14 + (cell - im.height) // 2), im)
        d.text((x + 4, y + 2), name[-28:], fill=(230, 220, 180, 255))
    out = ROOT / "build" / "contact" / f"assets_{cat.replace('/', '_')}.png"
    sheet.convert("RGB").save(out)
    print(out, sheet.size)


if __name__ == "__main__":
    main()
