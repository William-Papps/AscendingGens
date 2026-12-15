"""One iteration of the isolated VFX dev environment (source dev/vfxenv.sh first):

    py dev/vfx_cycle.py              build + deploy the plugin, restart the VFX server, restart the VFX client
    py dev/vfx_cycle.py --art        also rebuild the VFX art (art/vfx/build.py) and re-zip the pack first
    py dev/vfx_cycle.py --pack-only  art + pack + client restart only (no plugin build, no server restart)

Only this worktree's server (by its RCON port) and this worktree's client (by the pid in run/client/client.pid, checked
against its command line) are ever stopped. Other sessions' servers and clients are not touched.
"""
import os
import socket
import subprocess
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import devenv  # noqa: E402


def port_open(port):
    try:
        with socket.create_connection(("127.0.0.1", port), timeout=1):
            return True
    except OSError:
        return False


def stop_client():
    pidf = devenv.CLIENT / "client.pid"
    if not pidf.exists():
        return
    pid = pidf.read_text().strip()
    cmd = subprocess.run(["powershell", "-NoProfile", "-Command",
                          f"(Get-CimInstance Win32_Process -Filter 'ProcessId={pid}').CommandLine"],
                         capture_output=True, text=True).stdout
    if str(devenv.CLIENT) in cmd:
        subprocess.run(["taskkill", "/PID", pid, "/F"], capture_output=True)
        time.sleep(2)


def main():
    if devenv.GAME_PORT == 25580:
        raise SystemExit("source dev/vfxenv.sh first: this would act on the main dev server")
    art = "--art" in sys.argv or "--pack-only" in sys.argv
    server = "--pack-only" not in sys.argv
    if art:
        subprocess.run([sys.executable, str(devenv.ROOT / "art" / "vfx" / "build.py")], check=True)
        subprocess.run([sys.executable, str(devenv.ROOT / "resourcepack" / "zip-pack.py")], check=True)
    if server:
        devenv.cmd_deploy([a for a in sys.argv[1:] if a == "--no-build"])
        if port_open(devenv.RCON_PORT):
            devenv.rcon("stop")
        for _ in range(90):
            if not port_open(devenv.GAME_PORT):
                break
            time.sleep(1)
        time.sleep(2)
        log = open(devenv.RUN / "server-console.log", "w", encoding="utf-8")
        flags = 0x00000008 | 0x00000200 if os.name == "nt" else 0
        subprocess.Popen(["java", "-Xms1G", "-Xmx1500M", "-XX:+UseG1GC", "-Dfile.encoding=UTF-8", "-jar", "paper.jar", "--nogui"],
                         cwd=devenv.SERVER, stdin=subprocess.DEVNULL, stdout=log, stderr=subprocess.STDOUT, creationflags=flags)
        devenv.cmd_wait(["ready", "240"])
    else:
        devenv.rcon("abyss pack")
    stop_client()
    devenv.cmd_client([])
    devenv.cmd_wait(["join", "300"])
    devenv.rcon(f"gamemode creative {devenv.TEST_PLAYER}")
    devenv.rcon("time set noon")
    devenv.rcon("gamerule doDaylightCycle false")
    devenv.rcon("weather clear")


if __name__ == "__main__":
    main()
