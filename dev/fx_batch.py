"""Motion review of several techniques at once: one compact sheet, a row of evenly spaced frames per technique.

    py dev/fx_batch.py <name> <id[:ticks[:distance[:radius[:stage]]]]> ... [--cam x y z yaw pitch] [--cols 8] [--zoom 2]

--zoom crops the middle of each frame (2 = the central half) so small effects fill their cell.

Each technique is captured with dev/fx_review.py (frames in run/review/<name>_<id>/); the sheet is
run/review/<name>.png. Use fx_review.py on its own for the full frame-by-frame sheet and the video of one effect.
"""
import subprocess
import sys

sys.path.insert(0, __import__("os").path.dirname(__import__("os").path.abspath(__file__)))
import devenv  # noqa: E402
from PIL import Image, ImageDraw  # noqa: E402


def main():
    args = sys.argv[1:]
    cam = ["0.5", "-58", "-40.5", "0", "-16"]
    cols = 8
    if "--cam" in args:
        i = args.index("--cam")
        cam = args[i + 1:i + 6]
        del args[i:i + 6]
    zoom = 1.0
    if "--zoom" in args:
        i = args.index("--zoom")
        zoom = float(args[i + 1])
        del args[i:i + 2]
    if "--cols" in args:
        i = args.index("--cols")
        cols = int(args[i + 1])
        del args[i:i + 2]
    name, specs = args[0], args[1:]
    cw, ch = 400, 225
    rows = []
    for spec in specs:
        parts = spec.split(":")
        tid = parts[0]
        ticks = int(parts[1]) if len(parts) > 1 and parts[1] else 80
        dist = parts[2] if len(parts) > 2 and parts[2] else "14"
        radius = parts[3] if len(parts) > 3 and parts[3] else "3"
        stage = parts[4] if len(parts) > 4 and parts[4] else "0"
        every = max(1, ticks // 40)
        sub = f"{name}_{tid}"
        subprocess.run([sys.executable, __file__.replace("fx_batch.py", "fx_review.py"), sub,
                        f"showroom technique play {tid} {radius} {stage} {dist}", "--cam", *cam,
                        "--ticks", str(ticks), "--every", str(every), "--no-video"], check=True, stdout=subprocess.DEVNULL)
        frames = sorted((devenv.RUN / "review" / sub).glob("frame_*.png"))
        picks = [frames[round(k * (len(frames) - 1) / (cols - 1))] for k in range(cols)]
        def cell(f):
            im = Image.open(f).convert("RGB")
            w, h = im.size
            if zoom > 1:
                im = im.crop((int(w / 2 - w / zoom / 2), int(h / 2 - h / zoom / 2), int(w / 2 + w / zoom / 2), int(h / 2 + h / zoom / 2)))
            return im.resize((cw, ch))
        rows.append((tid, every, [(int(f.stem.split("_")[1]) * every, cell(f)) for f in picks]))
    sheet = Image.new("RGB", (cw * cols, ch * len(rows)), (0, 0, 0))
    draw = ImageDraw.Draw(sheet)
    for r, (tid, every, cells) in enumerate(rows):
        for k, (tick, im) in enumerate(cells):
            sheet.paste(im, (k * cw, r * ch))
            draw.text((k * cw + 5, r * ch + 3), f"{tid} t{tick}" if k == 0 else f"t{tick}", fill=(255, 255, 0))
    out = devenv.RUN / "review" / f"{name}.png"
    sheet.save(out)
    print(out)


if __name__ == "__main__":
    main()
