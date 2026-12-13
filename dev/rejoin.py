"""Waits for the dev server, restarts the isolated dev client and waits until DevTester has joined.

    py dev/rejoin.py

Only the isolated dev client (its command line names run/client) is stopped; other Minecraft clients are untouched.
"""
import re
import subprocess
import time

import devenv

LOG = devenv.ROOT / "run" / "server" / "logs" / "latest.log"


def joins():
    try:
        return LOG.read_text(encoding="utf-8", errors="replace").count("DevTester joined")
    except FileNotFoundError:
        return 0


def pack_server_up():
    import urllib.request
    try:
        with urllib.request.urlopen(f"http://127.0.0.1:{devenv.PACK_PORT}/AscendingGens-Pack.zip", timeout=3) as r:
            return r.status == 200
    except Exception:
        return False


def main():
    if not pack_server_up():
        raise SystemExit("the local pack server is down: start `py dev/devenv.py packserve` (in the background) first, "
                         "or the client gets no resource pack")
    for _ in range(300):
        if LOG.exists() and re.search(r"Done \(", LOG.read_text(encoding="utf-8", errors="replace")):
            break
        time.sleep(1)
    out = subprocess.run(["powershell", "-NoProfile", "-Command",
                          "(Get-CimInstance Win32_Process -Filter \"Name='javaw.exe'\" | Where-Object { $_.CommandLine "
                          "-like '*AscendingGens\\run\\client*' }).ProcessId"], capture_output=True, text=True).stdout
    for pid in out.split():
        subprocess.run(["taskkill", "/PID", pid], capture_output=True)
    time.sleep(8 if out.strip() else 0)
    n = joins()
    subprocess.Popen(["py", str(devenv.ROOT / "dev" / "devenv.py"), "client"], stdout=subprocess.DEVNULL,
                     stderr=subprocess.DEVNULL)
    for _ in range(120):
        if joins() > n:
            break
        time.sleep(2)
    time.sleep(20)       # resource pack download and reload
    print("DevTester joined")


if __name__ == "__main__":
    main()
