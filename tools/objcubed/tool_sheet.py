"""Contact sheet of a tool theme from Blockbench: rows pickaxe / hoe / rod, columns tiers I-V (one front view each).

    py tools/objcubed/tool_sheet.py <theme> [<theme> ...]      -> build/contact/tools_<theme>.png
"""
import pathlib
import subprocess
import sys

from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parents[2]


def main():
    cap = ROOT / "build" / "contact" / "tools"
    cap.mkdir(parents=True, exist_ok=True)
    for theme in sys.argv[1:]:
        models = [str(ROOT / "art" / "tools" / theme / f"{theme}_{k}_{t}.bbmodel")
                  for k in ("pickaxe", "hoe", "rod") for t in range(1, 6)]
        subprocess.run(["node", str(ROOT / "tools" / "objcubed" / "bbview.mjs"), str(cap), *models,
                        "--angles=north", "--modes=textured"], check=True, stdout=subprocess.DEVNULL)
        cells = [[Image.open(cap / f"{theme}_{k}_{t}-north-textured.png").convert("RGBA") for t in range(1, 6)]
                 for k in ("pickaxe", "hoe", "rod")]
        cw = max(im.width for row in cells for im in row)
        rh = [max(im.height for im in row) for row in cells]
        sheet = Image.new("RGBA", (cw * 5, 24 + sum(rh)), (34, 36, 44, 255))
        d = ImageDraw.Draw(sheet)
        d.text((6, 6), f"{theme}: pickaxe / hoe / rod, tiers I-V", fill=(240, 230, 190, 255))
        y = 24
        for r, row in enumerate(cells):
            for c, im in enumerate(row):
                sheet.paste(im, (c * cw + (cw - im.width) // 2, y + (rh[r] - im.height) // 2), im)
            y += rh[r]
        scale = min(1.0, 1500 / sheet.width)
        if scale < 1:
            sheet = sheet.resize((int(sheet.width * scale), int(sheet.height * scale)), Image.LANCZOS)
        out = ROOT / "build" / "contact" / f"tools_{theme}.png"
        sheet.convert("RGB").save(out)
        print(out, sheet.size)


if __name__ == "__main__":
    main()
