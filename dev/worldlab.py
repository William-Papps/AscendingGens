#!/usr/bin/env python3
"""The world-building lab: a second, isolated Paper server with NO gameplay plugin (run/worldlab).

Worlds are written offline as region files by worldforge/ and inspected here with the real client, real block
models and real lighting. The gameplay dev server (run/server) and its world are never touched.

    py dev/worldlab.py setup            create run/worldlab from the dev server's Paper jar (no download)
    py dev/worldlab.py server           run the lab server in the foreground (start it in the background)
    py dev/worldlab.py client           restart the isolated dev client into the lab server
    py dev/worldlab.py rcon <command>   console command
    py dev/worldlab.py unload <world>   unload a lab world (its region files can then be replaced)
    py dev/worldlab.py load <world>     load it again
    py dev/worldlab.py look x y z yaw pitch [world]     camera pose (world defaults to "bench")
    py dev/worldlab.py shot <name>      screenshot -> run/shots/<name>.png
    py dev/worldlab.py views <prefix> <world> "<name> x y z yaw pitch" ...   several poses, plus a contact sheet

Ports 25590 (game) and 25591 (RCON), localhost only, whitelist DevTester.
"""
from __future__ import annotations

import json
import shutil
import subprocess
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import devenv  # noqa: E402

LAB = devenv.RUN / "worldlab"
GAME_PORT, RCON_PORT = 25590, 25591
DEFAULT_WORLD = "bench"


def _point_devenv_at_lab() -> None:
    devenv.SERVER = LAB
    devenv.GAME_PORT = GAME_PORT
    devenv.RCON_PORT = RCON_PORT


def rcon(command: str, timeout: float = 20.0) -> str:
    _point_devenv_at_lab()
    return devenv.rcon(command, timeout=timeout)


def setup() -> None:
    src = devenv.RUN / "server"
    LAB.mkdir(parents=True, exist_ok=True)
    for name in ("paper.jar", "eula.txt"):
        if not (LAB / name).exists():
            shutil.copy2(src / name, LAB / name)
    for name in ("cache", "libraries", "versions"):
        if not (LAB / name).exists() and (src / name).exists():
            shutil.copytree(src / name, LAB / name)
    secret = LAB / "rcon.secret"
    if not secret.exists():
        import secrets
        secret.write_text(secrets.token_urlsafe(24), encoding="utf-8")
    devenv.set_props(LAB / "server.properties", {
        "server-ip": "127.0.0.1",
        "server-port": str(GAME_PORT),
        "query.port": str(GAME_PORT),
        "online-mode": "false",
        "enforce-secure-profile": "false",
        "white-list": "true",
        "enforce-whitelist": "true",
        "enable-rcon": "true",
        "rcon.port": str(RCON_PORT),
        "rcon.password": secret.read_text(encoding="utf-8").strip(),
        "broadcast-rcon-to-ops": "false",
        "spawn-protection": "0",
        "max-players": "4",
        "view-distance": "10",          # the same as the gameplay server: judge the world as players see it
        "simulation-distance": "6",
        "motd": "AscendingGens world lab",
        "allow-flight": "true",
        "level-name": "lobby",
        "level-type": "minecraft\\:flat",
        "generate-structures": "false",
        "spawn-monsters": "false",
        "gamemode": "creative",
    })
    pid = devenv.offline_uuid(devenv.TEST_PLAYER)
    (LAB / "whitelist.json").write_text(json.dumps([{"uuid": pid, "name": devenv.TEST_PLAYER}], indent=2))
    (LAB / "ops.json").write_text(json.dumps(
        [{"uuid": pid, "name": devenv.TEST_PLAYER, "level": 4, "bypassesPlayerLimit": False}], indent=2))
    (LAB / "plugins").mkdir(exist_ok=True)
    jar = devenv.ROOT / "dev" / "worldlab" / "build" / "libs" / "AscendingGensWorldLab.jar"
    if not jar.exists():
        subprocess.check_call([str(devenv.ROOT / "gradlew.bat"), ":worldlab:jar", "-q"], cwd=devenv.ROOT)
    shutil.copy2(jar, LAB / "plugins" / jar.name)
    print(f"world lab ready in {LAB}")


def server(args: list[str]) -> None:
    mem = next((a.split("=", 1)[1] for a in args if a.startswith("--mem=")), "2G")
    cmd = ["java", "-Xms512M", f"-Xmx{mem}", "-XX:+UseG1GC", "-Dfile.encoding=UTF-8", "-jar", "paper.jar", "--nogui"]
    raise SystemExit(subprocess.call(cmd, cwd=LAB, stdin=subprocess.DEVNULL))


def wait_ready(timeout: float = 180) -> None:
    deadline = time.time() + timeout
    while time.time() < deadline:
        try:
            rcon("list", timeout=3)
            return
        except (OSError, ConnectionError):
            time.sleep(2)
    raise SystemExit("the lab server did not answer RCON")


def online() -> bool:
    try:
        return devenv.TEST_PLAYER in rcon("list", timeout=3)
    except (OSError, ConnectionError):
        return False


def client() -> None:
    """Restarts only the isolated dev client (its command line names run\\client) and joins the lab server."""
    _point_devenv_at_lab()
    wait_ready()
    out = subprocess.run(["powershell", "-NoProfile", "-Command",
                          "(Get-CimInstance Win32_Process -Filter \"Name='javaw.exe'\" | Where-Object { $_.CommandLine "
                          "-like '*AscendingGens\\run\\client*' }).ProcessId"], capture_output=True, text=True).stdout
    for pid in out.split():
        subprocess.run(["taskkill", "/PID", pid], capture_output=True)
    time.sleep(8 if out.strip() else 0)
    devenv.cmd_client([])
    for _ in range(90):
        if online():
            break
        time.sleep(2)
    else:
        raise SystemExit("the client did not join the lab server")
    time.sleep(10)
    print("joined the lab")


def look(x, y, z, yaw, pitch, world: str = DEFAULT_WORLD) -> None:
    rcon(f"execute in minecraft:{world} run tp {devenv.TEST_PLAYER} {x} {y} {z} {yaw} {pitch}")


def shot(name: str) -> Path:
    _point_devenv_at_lab()
    devenv.cmd_shot([name])
    return devenv.SHOTS / f"{name}.png"


def views(prefix: str, world: str, poses: list[str], settle: float = 4.0, sheet: bool = True) -> Path | None:
    """Each pose is "<name> x y z yaw pitch". Spectator, HUD hidden; returns the contact sheet."""
    from PIL import Image
    _point_devenv_at_lab()
    rcon(f"gamemode spectator {devenv.TEST_PLAYER}")
    devenv.cmd_key(["f1"])
    files = []
    try:
        for k, pose in enumerate(poses):
            name, *p = pose.split()
            look(*p[:5], world=world)
            time.sleep(settle + (4 if k == 0 else 0))
            files.append(shot(f"{prefix}_{name}"))
    finally:
        devenv.cmd_key(["f1"])
    if not sheet or not files:
        return None
    cw, ch = 800, 450
    cols = 2
    img = Image.new("RGB", (cw * cols, ch * ((len(files) + cols - 1) // cols)))
    for k, f in enumerate(files):
        img.paste(Image.open(f).convert("RGB").resize((cw, ch)), ((k % cols) * cw, (k // cols) * ch))
    out = devenv.SHOTS / f"{prefix}_sheet.jpg"
    img.save(out, quality=88)
    print(out)
    return out


def main() -> None:
    args = sys.argv[1:]
    if not args:
        raise SystemExit(__doc__)
    cmd, rest = args[0], args[1:]
    if cmd == "setup":
        setup()
    elif cmd == "server":
        server(rest)
    elif cmd == "client":
        client()
    elif cmd == "rcon":
        print(rcon(" ".join(rest)))
    elif cmd in ("load", "unload"):
        print(rcon(f"lab {cmd} {rest[0] if rest else DEFAULT_WORLD}"))
    elif cmd == "look":
        look(*rest[:5], world=rest[5] if len(rest) > 5 else DEFAULT_WORLD)
    elif cmd == "shot":
        print(shot(rest[0]))
    elif cmd == "views":
        views(rest[0], rest[1], rest[2:])
    else:
        raise SystemExit(__doc__)


if __name__ == "__main__":
    main()
