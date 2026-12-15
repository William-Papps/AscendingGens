"""Motion review of one effect: plays it with the server tick frozen and steps through it, one capture per step.

    py dev/fx_review.py <name> "<showroom command>" [--cam x y z yaw pitch] [--ticks 180] [--every 2]
                        [--world minecraft:overworld] [--fps 10] [--first] [--keep-hud] [--pre 0] [--no-video]

    <showroom command>   what the test player runs, e.g. "showroom technique play dragons_descent 3 0"
    --cam                the camera pose (the test player is teleported there, in creative and flying)
    --ticks / --every    how many server ticks to cover and how many per frame
    --first              first person: the command runs from the camera pose (default: the caster stands at --at and
                         the camera is a second pose; without bots the caster is the camera, so --cam is the caster)
    --pre                ticks to let pass before the first capture

Outputs in run/review/<name>/: frame_000.png ..., sheet.png (contact sheet), <name>.mp4 and <name>.gif (ffmpeg).
Uses `/tick freeze` + `/tick step`: effects pause with the world (FxDriver), so every frame is exactly `every` ticks
after the last, however long a capture takes. The server is unfrozen again at the end, also on errors.
"""
import shutil
import subprocess
import sys
import time

sys.path.insert(0, __import__("os").path.dirname(__import__("os").path.abspath(__file__)))
import devenv  # noqa: E402
from PIL import Image, ImageDraw  # noqa: E402


def opt(name, n=1, default=None):
    if name not in sys.argv:
        return default
    i = sys.argv.index(name)
    vals = sys.argv[i + 1:i + 1 + n]
    return vals if n > 1 else vals[0]


def main():
    name, command = sys.argv[1], sys.argv[2]
    cam = opt("--cam", 5)
    ticks, every = int(opt("--ticks", default="180")), int(opt("--every", default="2"))
    world = opt("--world", default="minecraft:overworld")
    fps = int(opt("--fps", default=str(max(1, 20 // every))))
    pre = int(opt("--pre", default="0"))
    who = devenv.TEST_PLAYER
    out = devenv.RUN / "review" / name
    if out.exists():
        shutil.rmtree(out)
    out.mkdir(parents=True)

    devenv.rcon(f"gamemode creative {who}")
    if cam:
        devenv.rcon(f"execute in {world} run tp {who} {' '.join(cam)}")
        time.sleep(2.5)
    if "--keep-hud" not in sys.argv:
        devenv.cmd_key(["f1"])
    frames = []
    try:
        devenv.rcon("tick freeze")
        time.sleep(0.3)
        devenv.rcon(f"agdev sudo {who} {command}")
        if pre:
            devenv.rcon(f"tick step {pre}")
            time.sleep(pre * 0.05 + 0.4)
        n = ticks // every + 1
        for k in range(n):
            shot = devenv.SHOTS / f"_review_{k:03d}.png"
            devenv.cmd_shot([f"_review_{k:03d}"])
            dest = out / f"frame_{k:03d}.png"
            shutil.move(shot, dest)
            frames.append(dest)
            devenv.rcon(f"tick step {every}")
            time.sleep(every * 0.05 + 0.22)
    finally:
        devenv.rcon("tick unfreeze")
        if "--keep-hud" not in sys.argv:
            devenv.cmd_key(["f1"])

    # contact sheet: every frame small, with its tick
    ims = [Image.open(f).convert("RGB") for f in frames]
    cw, ch, cols = 480, 270, 6
    step = max(1, len(ims) // 48 + (1 if len(ims) % 48 else 0)) if len(ims) > 48 else 1
    picks = list(range(0, len(ims), step))
    sheet = Image.new("RGB", (cw * cols, ch * ((len(picks) + cols - 1) // cols)), (0, 0, 0))
    draw = ImageDraw.Draw(sheet)
    for j, k in enumerate(picks):
        x, y = (j % cols) * cw, (j // cols) * ch
        sheet.paste(ims[k].resize((cw, ch)), (x, y))
        draw.text((x + 6, y + 4), f"t{pre + k * every}", fill=(255, 255, 0))
    sheet.save(out / "sheet.png")
    ffmpeg = None if "--no-video" in sys.argv else shutil.which("ffmpeg")
    if ffmpeg:
        subprocess.run([ffmpeg, "-y", "-loglevel", "error", "-framerate", str(fps), "-i", str(out / "frame_%03d.png"),
                        "-vf", "scale=1280:-2", "-pix_fmt", "yuv420p", str(out / f"{name}.mp4")], check=False)
        subprocess.run([ffmpeg, "-y", "-loglevel", "error", "-framerate", str(fps), "-i", str(out / "frame_%03d.png"),
                        "-vf", "scale=640:-2:flags=lanczos,split[a][b];[a]palettegen=max_colors=128[p];[b][p]paletteuse",
                        str(out / f"{name}.gif")], check=False)
    print(out / "sheet.png")


if __name__ == "__main__":
    main()
