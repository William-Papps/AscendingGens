#!/usr/bin/env python3
"""Integration copy of the gameplay dev server with the replacement world.

The copy lives in run/server-sect (ports 25582 / 25583), so the normal dev server and its world (run/server) stay
exactly as they are: that world is the recovery option. Nothing here is a promotion.

  py dev/sectserver.py setup          copy run/server (flushes it first if it is running), set the ports, install
                                      the new world's region files into the copy's spawn world
  py dev/sectserver.py world          rebuild the region files in the copy (the copy must be stopped)
  py dev/sectserver.py join           restart only the isolated dev client and join the copy
  py dev/sectserver.py <command> ...  any dev/devenv.py command against the copy: server, client, rcon, e2e, ...
"""
from __future__ import annotations

import shutil
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import devenv  # noqa: E402

SRC = devenv.RUN / "server"
SECT = devenv.RUN / "server-sect"
GAME_PORT, RCON_PORT = 25582, 25583
SKIP = {"session.lock", "logs", "crash-reports"}


def use() -> None:
    devenv.SERVER = SECT
    devenv.GAME_PORT = GAME_PORT
    devenv.RCON_PORT = RCON_PORT


def install_world() -> None:
    world = SECT / "spawn"
    for sub in ("region", "poi"):                       # old terrain and its stale points of interest
        if (world / sub).exists():
            shutil.rmtree(world / sub)
    subprocess.check_call([sys.executable, str(devenv.ROOT / "worldforge" / "builds" / "world.py"), str(world)])


def setup() -> None:
    if SECT.exists():
        raise SystemExit(f"{SECT} already exists; delete it yourself to start over")
    try:
        devenv.rcon("save-all flush", timeout=30)
        devenv.log("flushed the running dev server")
    except Exception:
        devenv.log("dev server not running, copying as is")

    def ignore(_dir, names):
        return [n for n in names if n in SKIP]
    shutil.copytree(SRC, SECT, ignore=ignore)
    devenv.set_props(SECT / "server.properties", {
        "server-port": str(GAME_PORT), "query.port": str(GAME_PORT), "rcon.port": str(RCON_PORT)})
    install_world()
    devenv.log(f"integration copy ready in {SECT}")


def join() -> None:
    import time
    use()
    out = subprocess.run(["powershell", "-NoProfile", "-Command",
                          "(Get-CimInstance Win32_Process -Filter \"Name='javaw.exe'\" | Where-Object { $_.CommandLine "
                          "-like '*AscendingGens\\run\\client*' }).ProcessId"], capture_output=True, text=True).stdout
    for pid in out.split():
        subprocess.run(["taskkill", "/PID", pid], capture_output=True)
    time.sleep(8 if out.strip() else 0)
    devenv.cmd_client([])
    for _ in range(90):
        try:
            if devenv.TEST_PLAYER in devenv.rcon("list", timeout=3):
                print("joined")
                return
        except (OSError, ConnectionError):
            pass
        time.sleep(2)
    raise SystemExit("the dev client did not join")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        print(__doc__)
        raise SystemExit(1)
    cmd = sys.argv[1]
    if cmd == "setup":
        setup()
    elif cmd == "world":
        install_world()
    elif cmd == "join":
        join()
    elif cmd in devenv.COMMANDS:
        use()
        devenv.COMMANDS[cmd](sys.argv[2:])
    else:
        print(__doc__)
        raise SystemExit(1)
