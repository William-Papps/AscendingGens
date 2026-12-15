#!/usr/bin/env python3
"""The tool bench: every pickaxe, hoe and rod in the real client, on its own server and its own client profile.

Uses the world lab server (dev/worldlab.py: no gameplay plugin, port 25590) and a separate client folder
(run/client-picks) that loads resourcepack/pack directly, so it never touches the gameplay dev server, its client or
the published pack zip.

    py dev/pickaxe_bench.py pack                     zip resourcepack/pack for the bench client (then: reload)
    py dev/pickaxe_bench.py server                   run the lab server in the foreground (start it in the background)
    py dev/pickaxe_bench.py client                   start the bench client and join
    py dev/pickaxe_bench.py reload                   pack + F3+T in the bench client
    py dev/pickaxe_bench.py stop                     stop the bench client and the lab server
    py dev/pickaxe_bench.py rcon <command>
    py dev/pickaxe_bench.py hold <name> [glint] [left]   put a tool in the hand (jade_pickaxe_5, jade_hoe_5, jade_rod_5)
    py dev/pickaxe_bench.py cast <name> <out> [left]   cast a rod (stand at water first): line in, line out
    py dev/pickaxe_bench.py fp <out> <name> ...      a first-person contact sheet -> run/shots/<out>.jpg
    py dev/pickaxe_bench.py swing <name> <out> [n]   frames of the mining swing
    py dev/pickaxe_bench.py shot <name>
"""
import os
import subprocess
import sys
import time
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import devenv    # noqa: E402
import worldlab  # noqa: E402

PICKS = devenv.RUN / "client-picks"
devenv.CLIENT = PICKS
worldlab._point_devenv_at_lab()
PACK = devenv.ROOT / "resourcepack" / "pack"
P = devenv.TEST_PLAYER


def pack():
    out = PICKS / "resourcepacks" / "bench.zip"
    out.parent.mkdir(parents=True, exist_ok=True)
    data = out.with_suffix(".part")
    with zipfile.ZipFile(data, "w", zipfile.ZIP_DEFLATED, compresslevel=1) as z:
        for f in sorted(PACK.rglob("*")):
            if f.is_file():
                z.write(f, f.relative_to(PACK).as_posix())
    for _ in range(20):
        try:
            data.replace(out)
            return
        except PermissionError:       # the client has the old zip open: overwrite its bytes instead
            try:
                out.write_bytes(data.read_bytes())
                data.unlink()
                return
            except PermissionError:
                time.sleep(.5)
    raise SystemExit("bench.zip is locked")


def client():
    pack()
    src = devenv.RUN / "client" / "options.txt"
    lines = [l for l in src.read_text(encoding="utf-8").splitlines()
             if not l.startswith(("resourcePacks:", "incompatibleResourcePacks:", "fullscreen:", "guiScale:", "chatVisibility:"))]
    lines += ['resourcePacks:["vanilla","file/bench.zip"]', "fullscreen:false", "guiScale:2", "chatVisibility:2"]
    text = "\n".join(lines).replace("key_key.attack:key.mouse.left", "key_key.attack:key.keyboard.j")
    text = text.replace("key_key.use:key.mouse.right", "key_key.use:key.keyboard.k")     # posted keys reach an unfocused game
    (PICKS / "options.txt").write_text(text + "\n", encoding="utf-8")
    worldlab.wait_ready()
    devenv.cmd_client([])
    for _ in range(90):
        if worldlab.online():
            time.sleep(6)
            print("joined")
            return
        time.sleep(2)
    raise SystemExit("the bench client did not join")


def stop():
    pid = (PICKS / "client.pid").read_text().strip()
    subprocess.run(["taskkill", "/PID", pid], capture_output=True)
    time.sleep(3)
    print(worldlab.rcon("stop"))


KEYS = {"J": 0x24, "K": 0x25}        # attack and use in the bench profile, with their scan codes


def press(key, down=True):
    import ctypes
    h = ctypes.c_void_p(devenv._client_window())
    up = 0 if down else (1 << 30) | (1 << 31)
    ctypes.windll.user32.PostMessageW(h, 0x0100 if down else 0x0101, ord(key), 1 | (KEYS[key] << 16) | up)


def swing(name, out, n=6):
    """n frames of a mining swing (attack is bound to J in the bench profile)."""
    hold(name)
    time.sleep(1.2)
    for k in range(int(n)):          # a swing lasts six ticks: press attack, then catch it a little later each time
        press("J")
        time.sleep(.02 + k * .05)
        devenv.cmd_shot([f"{out}-{k}"])
        press("J", False)
        time.sleep(.6)


def use():
    press("K")
    time.sleep(.08)
    press("K", False)


def cast(name, out, *flags):
    """The rod before the cast, with the line in the water, and after reeling in."""
    hold(name, *flags)
    time.sleep(1.2)
    devenv.cmd_shot([f"{out}-ready"])
    use()
    time.sleep(1.6)
    devenv.cmd_shot([f"{out}-cast"])
    use()
    time.sleep(1.2)
    devenv.cmd_shot([f"{out}-reeled"])


def hold(name, *flags):
    slot = "weapon.offhand" if "left" in flags else "weapon.mainhand"
    other = "weapon.mainhand" if "left" in flags else "weapon.offhand"
    glint = ",enchantment_glint_override=true" if "glint" in flags else ""
    model = name if ":" in name else f"ascending:tools/{name}"
    base = "fishing_rod" if "_rod" in name else "netherite_hoe" if "_hoe" in name else "netherite_pickaxe"
    worldlab.rcon(f"item replace entity {P} {other} with air")
    return worldlab.rcon(f'item replace entity {P} {slot} with {base}[item_model="{model}"{glint}]')


def fp(out, *names):
    from PIL import Image
    ims = []
    for n in names:
        hold(n)
        time.sleep(1.1)
        devenv.cmd_shot([f"bench-{n}"])
        ims.append(Image.open(devenv.SHOTS / f"bench-{n}.png").convert("RGB"))
    w, h = ims[0].size
    cols = min(4, len(ims))
    sheet = Image.new("RGB", (w // 2 * cols, h // 2 * -(-len(ims) // cols)))
    for i, im in enumerate(ims):
        sheet.paste(im.resize((w // 2, h // 2), Image.LANCZOS), (i % cols * (w // 2), i // cols * (h // 2)))
    p = devenv.SHOTS / f"{out}.jpg"
    sheet.save(p, quality=90)
    print(p, sheet.size)


if __name__ == "__main__":
    cmd, rest = (sys.argv[1:2] or [""])[0], sys.argv[2:]
    if cmd == "server":
        worldlab.server(["--mem=1G"])
    elif cmd == "rcon":
        print(worldlab.rcon(" ".join(rest)))
    elif cmd == "reload":
        pack()
        devenv.cmd_key(["reload"])
    elif cmd == "shot":
        devenv.cmd_shot(rest)
    elif cmd == "key":
        devenv.cmd_key(rest)
    elif cmd in ("pack", "client", "stop"):
        {"pack": pack, "client": client, "stop": stop}[cmd]()
    elif cmd == "hold":
        print(hold(*rest))
    elif cmd in ("swing", "cast"):
        {"swing": swing, "cast": cast}[cmd](*rest)
    elif cmd == "fp":
        fp(*rest)
    else:
        raise SystemExit(__doc__)
