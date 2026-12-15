#!/usr/bin/env python3
"""AscendingGens local development environment.

Everything runs on this machine. Nothing here talks to a production server.

    py dev/devenv.py setup              download Paper, write the dev server config (localhost only)
    py dev/devenv.py deploy             gradlew build + copy the plugin jar (and resource pack) into the dev server
    py dev/devenv.py server             run the dev server in the foreground (console in this terminal)
    py dev/devenv.py client             launch the installed 1.21.11 client (isolated game dir) straight into the dev server
    py dev/devenv.py rcon <command...>  run a console command on the running server and print the reply
    py dev/devenv.py shot <name> [--corner]  screenshot the dev client (F2) -> run/shots/<name>.png
                                        (--corner parks the menu cursor first so no tooltip covers the menu)
    py dev/devenv.py look x y z yaw pitch   teleport the test player there (camera pose for a shot)
    py dev/devenv.py sudo <command...>  make the test player run a command (opens plugin menus, etc.)
    py dev/devenv.py packserve          serve resourcepack/ on 127.0.0.1 so the server can send the pack
    py dev/devenv.py wait ready|join    block until the server answers RCON / the test player is in
    py dev/devenv.py burst <name> <n> <s>   n screenshots s seconds apart (animation sequences)

The server binds 127.0.0.1 only, runs offline-mode with a whitelist holding just the test player, and RCON
uses a random password stored in run/server/rcon.secret. The client uses its own game directory (run/client),
so your normal .minecraft settings, worlds and accounts are never touched.
"""
from __future__ import annotations

import ctypes
import hashlib
import json
import os
import secrets
import shutil
import socket
import struct
import subprocess
import sys
import re
import time
import urllib.request
import uuid
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RUN = ROOT / "run"
SERVER = RUN / "server"
CLIENT = RUN / "client"
SHOTS = RUN / "shots"
MC_VERSION = "1.21.11"
MC_HOME = Path(os.environ.get("APPDATA", "")) / ".minecraft"
TEST_PLAYER = os.environ.get("AG_TEST_PLAYER", "DevTester")
RCON_PORT = int(os.environ.get("AG_RCON_PORT", "25581"))  # 25565/25575 are often taken by other local servers
GAME_PORT = int(os.environ.get("AG_GAME_PORT", "25580"))
PACK_PORT = int(os.environ.get("AG_PACK_PORT", "8765"))
JAR_NAME = "AscendingGens-1.0.0.jar"


# ------------------------------------------------------------------ helpers
def log(msg: str) -> None:
    print(f"[devenv] {msg}", flush=True)


def download(url: str, dest: Path, sha1: str | None = None, sha256: str | None = None) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    tmp = dest.with_suffix(dest.suffix + ".part")
    with urllib.request.urlopen(url, timeout=60) as r, open(tmp, "wb") as f:
        shutil.copyfileobj(r, f)
    data = tmp.read_bytes()
    if sha1 and hashlib.sha1(data).hexdigest() != sha1:
        tmp.unlink()
        raise SystemExit(f"sha1 mismatch for {url}")
    if sha256 and hashlib.sha256(data).hexdigest() != sha256:
        tmp.unlink()
        raise SystemExit(f"sha256 mismatch for {url}")
    os.replace(tmp, dest)


def offline_uuid(name: str) -> str:
    """The UUID an offline-mode server gives a player (same as Java's UUID.nameUUIDFromBytes)."""
    h = bytearray(hashlib.md5(("OfflinePlayer:" + name).encode()).digest())
    h[6] = (h[6] & 0x0F) | 0x30
    h[8] = (h[8] & 0x3F) | 0x80
    return str(uuid.UUID(bytes=bytes(h)))


def set_props(path: Path, values: dict[str, str]) -> None:
    lines = path.read_text(encoding="utf-8").splitlines() if path.exists() else []
    seen = set()
    out = []
    for line in lines:
        key = line.split("=", 1)[0].strip() if "=" in line and not line.startswith("#") else None
        if key in values:
            out.append(f"{key}={values[key]}")
            seen.add(key)
        else:
            out.append(line)
    out += [f"{k}={v}" for k, v in values.items() if k not in seen]
    path.write_text("\n".join(out) + "\n", encoding="utf-8")


# ------------------------------------------------------------------ server
def cmd_setup(_args: list[str]) -> None:
    SERVER.mkdir(parents=True, exist_ok=True)
    jar = SERVER / "paper.jar"
    if not jar.exists():
        api = f"https://fill.papermc.io/v3/projects/paper/versions/{MC_VERSION}/builds/latest"
        with urllib.request.urlopen(api, timeout=30) as r:
            build = json.load(r)
        dl = build["downloads"]["server:default"]
        log(f"downloading {dl['name']} ({dl['size'] // 1_000_000} MB) from papermc.io")
        download(dl["url"], jar, sha256=dl["checksums"]["sha256"])
    secret_file = SERVER / "rcon.secret"
    if not secret_file.exists():
        secret_file.write_text(secrets.token_urlsafe(24), encoding="utf-8")
    set_props(SERVER / "server.properties", {
        "server-ip": "127.0.0.1",          # localhost only: nobody else can join
        "server-port": str(GAME_PORT),
        "query.port": str(GAME_PORT),
        "online-mode": "false",            # lets the offline dev client join; safe because of the bind + whitelist
        "enforce-secure-profile": "false",
        "white-list": "true",
        "enforce-whitelist": "true",
        "enable-rcon": "true",
        "rcon.port": str(RCON_PORT),
        "rcon.password": secret_file.read_text(encoding="utf-8").strip(),
        "broadcast-rcon-to-ops": "false",
        "spawn-protection": "0",
        "max-players": "120",   # room for the dev/bots load tests
        "view-distance": "10",
        "simulation-distance": "8",
        "motd": "AscendingGens dev server",
        "allow-flight": "true",
        # The plugin's hubs live in a world named "spawn". A flat one keeps the showroom readable.
        "level-name": "spawn",
        "level-type": "minecraft\\:flat",
        "generate-structures": "false",
        "spawn-monsters": "false",
    })
    _patch_plugin_config()
    pid = offline_uuid(TEST_PLAYER)
    (SERVER / "whitelist.json").write_text(json.dumps([{"uuid": pid, "name": TEST_PLAYER}], indent=2))
    (SERVER / "ops.json").write_text(json.dumps(
        [{"uuid": pid, "name": TEST_PLAYER, "level": 4, "bypassesPlayerLimit": False}], indent=2))
    eula = SERVER / "eula.txt"
    if "eula=true" not in (eula.read_text() if eula.exists() else ""):
        log("NOTE: the Minecraft EULA (https://aka.ms/MinecraftEULA) is not accepted yet in run/server/eula.txt.")
        log("      Read it, then set eula=true there (or run: py dev/devenv.py setup --accept-eula).")
        if "--accept-eula" in _args:
            eula.write_text("# Accepted by the developer for this local dev server\neula=true\n")
            log("eula=true written")
    (SERVER / "plugins").mkdir(exist_ok=True)
    log(f"dev server ready in {SERVER} (test player {TEST_PLAYER} / {pid})")


def _patch_plugin_config() -> None:
    """Point the plugin's resource-pack block at the local pack server (exists after the plugin's first start)."""
    import re
    sha_file = ROOT / "resourcepack" / "AscendingGens-Pack.sha1.txt"
    for cfg in (SERVER / "plugins").glob("*/config.yml"):
        text = cfg.read_text(encoding="utf-8")
        m = re.search(r"^resource-pack:\n((?:[ \t]+.*\n)+)", text, re.M)
        if not m or not sha_file.exists():
            continue
        pack_zip = next((p.name for p in (ROOT / "resourcepack").glob("*-Pack.zip")), "AscendingGens-Pack.zip")
        block = m.group(1)
        block = re.sub(r"(?m)^(\s+enabled:).*$", r"\1 true", block, count=1)
        block = re.sub(r"(?m)^(\s+url:).*$", rf'\1 "http://127.0.0.1:{PACK_PORT}/{pack_zip}"', block, count=1)
        block = re.sub(r"(?m)^(\s+sha1:).*$", rf'\1 "{sha_file.read_text().strip()}"', block, count=1)
        cfg.write_text(text[:m.start(1)] + block + text[m.end(1):], encoding="utf-8")
        log(f"{cfg.relative_to(SERVER)}: resource pack -> local pack server (run `packserve`)")


def cmd_deploy(args: list[str]) -> None:
    if "--no-build" not in args:
        gradlew = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
        subprocess.run([str(gradlew), "build", "--console=plain", "-q"], cwd=ROOT, check=True)
    src = ROOT / "build" / "libs" / JAR_NAME
    dest = SERVER / "plugins" / JAR_NAME
    dest.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(src, dest)
    log(f"deployed {src.name} -> {dest}")
    tools = ROOT / "dev" / "devtools" / "build" / "libs" / "AscendingGensDevTools.jar"
    if tools.exists():
        shutil.copy2(tools, dest.parent / tools.name)
        log(f"deployed {tools.name} (dev-only helper)")
    _patch_plugin_config()
    log("restart the server to load it (py dev/devenv.py rcon stop, then start it again)")


def cmd_server(args: list[str]) -> None:
    if not (SERVER / "paper.jar").exists():
        raise SystemExit("run `py dev/devenv.py setup` first")
    mem = next((a.split("=", 1)[1] for a in args if a.startswith("--mem=")), "3G")
    cmd = ["java", f"-Xms1G", f"-Xmx{mem}", "-XX:+UseG1GC", "-Dfile.encoding=UTF-8",
           "-jar", "paper.jar", "--nogui"]
    log("starting: " + " ".join(cmd))
    raise SystemExit(subprocess.call(cmd, cwd=SERVER, stdin=subprocess.DEVNULL))


# ------------------------------------------------------------------ rcon
def rcon(command: str, timeout: float = 10.0) -> str:
    password = (SERVER / "rcon.secret").read_text(encoding="utf-8").strip()

    def packet(req_id: int, kind: int, body: str) -> bytes:
        payload = struct.pack("<ii", req_id, kind) + body.encode("utf-8") + b"\x00\x00"
        return struct.pack("<i", len(payload)) + payload

    def read(sock: socket.socket) -> tuple[int, str]:
        raw = b""
        while len(raw) < 4:
            chunk = sock.recv(4 - len(raw))
            if not chunk:
                raise ConnectionError("rcon closed")
            raw += chunk
        (length,) = struct.unpack("<i", raw)
        data = b""
        while len(data) < length:
            chunk = sock.recv(length - len(data))
            if not chunk:
                raise ConnectionError("rcon closed")
            data += chunk
        req_id, _kind = struct.unpack("<ii", data[:8])
        return req_id, data[8:-2].decode("utf-8", "replace")

    with socket.create_connection(("127.0.0.1", RCON_PORT), timeout=timeout) as s:
        s.sendall(packet(1, 3, password))
        rid, _ = read(s)
        if rid == -1:
            raise SystemExit("rcon: wrong password")
        s.sendall(packet(2, 2, command))
        _, body = read(s)
        return body


def cmd_rcon(args: list[str]) -> None:
    print(rcon(" ".join(args)))


def cmd_wait(args: list[str]) -> None:
    """wait ready: until RCON answers.  wait join: until the test player is online and has had time to load."""
    what = args[0] if args else "ready"
    timeout = float(args[1]) if len(args) > 1 else 180
    deadline = time.time() + timeout
    while time.time() < deadline:
        try:
            reply = rcon("list", timeout=3)
            if what == "ready" or TEST_PLAYER in reply:
                if what == "join":
                    time.sleep(12)  # chunks, resource pack and the join messages
                log(f"{what}: ok")
                return
        except (OSError, ConnectionError):
            pass
        time.sleep(2)
    raise SystemExit(f"timed out waiting for {what}")


def cmd_look(args: list[str]) -> None:
    if len(args) < 5:
        raise SystemExit("look <x> <y> <z> <yaw> <pitch> [world]")
    x, y, z, yaw, pitch = args[:5]
    world = args[5] if len(args) > 5 else None
    if world:
        print(rcon(f"execute in {world} run tp {TEST_PLAYER} {x} {y} {z} {yaw} {pitch}"))
    else:
        print(rcon(f"tp {TEST_PLAYER} {x} {y} {z} {yaw} {pitch}"))


def cmd_sudo(args: list[str]) -> None:
    # agdev is the dev-only helper command from the AscendingGens DevTools plugin (dev/devtools).
    print(rcon(f"agdev sudo {TEST_PLAYER} " + " ".join(args)))


# ------------------------------------------------------------------ client
def _allowed(lib: dict) -> bool:
    rules = lib.get("rules")
    name = lib["name"]
    if name.endswith(("-arm64", "-x86")) or ":natives-windows-" in name:
        return False
    if not rules:
        return True
    ok = False
    for rule in rules:
        os_rule = rule.get("os", {})
        match = os_rule.get("name") in (None, "windows")
        if match:
            ok = rule["action"] == "allow"
    return ok


def _ensure_assets(version: dict) -> None:
    idx = version["assetIndex"]
    idx_path = MC_HOME / "assets" / "indexes" / f"{idx['id']}.json"
    if not idx_path.exists():
        log(f"downloading asset index {idx['id']}")
        download(idx["url"], idx_path, sha1=idx["sha1"])
    objects = json.loads(idx_path.read_text())["objects"]
    missing = []
    for obj in objects.values():
        h = obj["hash"]
        p = MC_HOME / "assets" / "objects" / h[:2] / h
        if not p.exists():
            missing.append((h, p))
    if missing:
        log(f"downloading {len(missing)} missing game assets from Mojang")
        with ThreadPoolExecutor(16) as pool:
            list(pool.map(lambda hp: download(
                f"https://resources.download.minecraft.net/{hp[0][:2]}/{hp[0]}", hp[1], sha1=hp[0]), missing))


def _write_client_defaults() -> None:
    CLIENT.mkdir(parents=True, exist_ok=True)
    opts = CLIENT / "options.txt"
    if not opts.exists():
        opts.write_text("\n".join([
            "pauseOnLostFocus:false",      # keep rendering while the dev client is in the background
            "onboardAccessibility:false",
            "skipMultiplayerWarning:true",
            "joinedFirstServer:true",
            "tutorialStep:none",
            "renderDistance:12",
            "guiScale:2",
            "narrator:0",
            "soundCategory_master:0.0",
            "fullscreen:false",
            "advancedItemTooltips:false",
        ]) + "\n")
    # servers.dat: one entry for the dev server with "accept server resource pack" set, so the pack loads unprompted.
    def tag_str(name: str, value: str) -> bytes:
        n, v = name.encode(), value.encode()
        return b"\x08" + struct.pack(">H", len(n)) + n + struct.pack(">H", len(v)) + v

    def tag_byte(name: str, value: int) -> bytes:
        n = name.encode()
        return b"\x01" + struct.pack(">H", len(n)) + n + struct.pack(">b", value)

    entry = tag_str("ip", f"localhost:{GAME_PORT}") + tag_str("name", "AscendingGens Dev") + tag_byte("acceptTextures", 1) + b"\x00"
    servers = b"\x09" + struct.pack(">H", 7) + b"servers" + b"\x0a" + struct.pack(">i", 1) + entry
    (CLIENT / "servers.dat").write_bytes(b"\x0a\x00\x00" + servers + b"\x00")


def cmd_client(args: list[str]) -> None:
    vdir = MC_HOME / "versions" / MC_VERSION
    version = json.loads((vdir / f"{MC_VERSION}.json").read_text())
    libs_root = MC_HOME / "libraries"
    cp = []
    for lib in version["libraries"]:
        if not _allowed(lib):
            continue
        art = lib.get("downloads", {}).get("artifact")
        if not art:
            continue
        p = libs_root / art["path"]
        if not p.exists():
            log(f"downloading missing library {art['path']}")
            download(art["url"], p, sha1=art["sha1"])
        cp.append(str(p))
    cp.append(str(vdir / f"{MC_VERSION}.jar"))
    _ensure_assets(version)
    _write_client_defaults()
    natives = CLIENT / "natives"
    natives.mkdir(parents=True, exist_ok=True)
    join = None if "--no-join" in args else f"localhost:{GAME_PORT}"
    width = next((a.split("=", 1)[1] for a in args if a.startswith("--width=")), "1280")
    height = next((a.split("=", 1)[1] for a in args if a.startswith("--height=")), "720")
    cmd = [
        "javaw" if os.name == "nt" else "java", "-Xms1G", f"-Xmx{os.environ.get('AG_CLIENT_MEM', '3G')}",
        f"-Djava.library.path={natives}", f"-Dorg.lwjgl.system.SharedLibraryExtractPath={natives}",
        f"-Djna.tmpdir={natives}", f"-Dio.netty.native.workdir={natives}",
        "-Dminecraft.launcher.brand=ascendinggens-devenv", "-Dminecraft.launcher.version=1",
        "-cp", os.pathsep.join(cp), version["mainClass"],
        "--username", TEST_PLAYER, "--version", MC_VERSION, "--gameDir", str(CLIENT),
        "--assetsDir", str(MC_HOME / "assets"), "--assetIndex", version["assetIndex"]["id"],
        "--uuid", offline_uuid(TEST_PLAYER).replace("-", ""), "--accessToken", "0",
        "--clientId", "0", "--xuid", "0", "--versionType", "release",
        "--width", width, "--height", height,
    ]
    if join:
        cmd += ["--quickPlayMultiplayer", join]
    logf = open(CLIENT / "client-console.log", "w", encoding="utf-8")
    flags = 0x00000008 | 0x00000200 if os.name == "nt" else 0  # DETACHED_PROCESS | CREATE_NEW_PROCESS_GROUP
    proc = subprocess.Popen(cmd, cwd=CLIENT, stdout=logf, stderr=subprocess.STDOUT, creationflags=flags)
    (CLIENT / "client.pid").write_text(str(proc.pid))
    log(f"client started (pid {proc.pid}) as {TEST_PLAYER}" + (f", joining {join}" if join else ""))


# ------------------------------------------------------------------ screenshots
def _client_window() -> int:
    if os.name != "nt":
        raise SystemExit("screenshots are implemented for Windows only")
    pid = int((CLIENT / "client.pid").read_text())
    user32 = ctypes.windll.user32
    found = []
    WNDENUMPROC = ctypes.WINFUNCTYPE(ctypes.c_bool, ctypes.c_void_p, ctypes.c_void_p)

    def cb(hwnd, _):
        wpid = ctypes.c_ulong()
        user32.GetWindowThreadProcessId(ctypes.c_void_p(hwnd), ctypes.byref(wpid))
        if wpid.value == pid and user32.IsWindowVisible(ctypes.c_void_p(hwnd)):
            cls = ctypes.create_unicode_buffer(64)
            user32.GetClassNameW(ctypes.c_void_p(hwnd), cls, 64)
            if cls.value.startswith("GLFW"):
                found.append(hwnd)
        return True

    user32.EnumWindows(WNDENUMPROC(cb), 0)
    if not found:
        raise SystemExit("dev client window not found (is it running? py dev/devenv.py client)")
    return found[0]


def _press(hwnd: int, vk: int, scan: int) -> None:
    user32 = ctypes.windll.user32
    down = 1 | (scan << 16)
    up = 1 | (scan << 16) | (1 << 30) | (1 << 31)
    user32.PostMessageW(ctypes.c_void_p(hwnd), 0x0100, vk, down)   # WM_KEYDOWN
    time.sleep(0.05)
    user32.PostMessageW(ctypes.c_void_p(hwnd), 0x0101, vk, up)     # WM_KEYUP


def cmd_key(args: list[str]) -> None:
    """Send a key to the dev client without focusing it: f1 (hide HUD), f2 (screenshot), esc, e (inventory)."""
    keys = {"f1": (0x70, 0x3B), "f2": (0x71, 0x3C), "f3": (0x72, 0x3D), "f5": (0x74, 0x3F), "esc": (0x1B, 0x01), "e": (0x45, 0x12), "grave": (0xC0, 0x29)}
    hwnd = _client_window()
    for k in args:
        if k.lower() == "reload":
            # F3+T reloads local packs without restarting the isolated client.
            user32 = ctypes.windll.user32
            user32.PostMessageW(ctypes.c_void_p(hwnd), 0x0100, 0x72, 1 | (0x3D << 16))
            try:
                time.sleep(0.1)
                _press(hwnd, 0x54, 0x14)
            finally:
                user32.PostMessageW(ctypes.c_void_p(hwnd), 0x0101, 0x72,
                                    1 | (0x3D << 16) | (1 << 30) | (1 << 31))
            continue
        _press(hwnd, *keys[k.lower()])
        time.sleep(0.1)


def cmd_shot(args: list[str]) -> None:
    names = [a for a in args if not a.startswith("--")]
    name = names[0] if names else time.strftime("shot-%H%M%S")
    shots_dir = CLIENT / "screenshots"
    before = set(shots_dir.glob("*.png")) if shots_dir.exists() else set()
    hwnd = _client_window()
    if "--corner" in args:
        # park the menu cursor in the top-left corner so no tooltip covers the menu (menus only: in the world a
        # mouse move turns the camera)
        ctypes.windll.user32.PostMessageW(ctypes.c_void_p(hwnd), 0x0200, 0, (4 << 16) | 4)   # WM_MOUSEMOVE
        time.sleep(0.25)
    _press(hwnd, 0x71, 0x3C)  # F2
    deadline = time.time() + 10
    while time.time() < deadline:
        new = (set(shots_dir.glob("*.png")) if shots_dir.exists() else set()) - before
        if new:
            src = max(new, key=lambda p: p.stat().st_mtime)
            last = -1
            for _ in range(50):     # let the game finish writing the file: wait for a stable, non-empty size
                time.sleep(0.2)
                size = src.stat().st_size
                if size > 0 and size == last:
                    break
                last = size
            SHOTS.mkdir(parents=True, exist_ok=True)
            dest = SHOTS / f"{name}.png"
            shutil.copy2(src, dest)
            print(dest)
            return
        time.sleep(0.1)
    raise SystemExit("no screenshot appeared (is the client in a world or a menu?)")


# ------------------------------------------------------------------ resource pack
def cmd_packserve(_args: list[str]) -> None:
    import http.server
    import functools
    handler = functools.partial(http.server.SimpleHTTPRequestHandler, directory=str(ROOT / "resourcepack"))
    log(f"serving resourcepack/ on http://127.0.0.1:{PACK_PORT}/")
    http.server.ThreadingHTTPServer(("127.0.0.1", PACK_PORT), handler).serve_forever()


def cmd_burst(args: list[str]) -> None:
    """burst <name> <count> <interval-seconds>: a sequence of shots (animations) -> <name>-01.png ..."""
    name, count, interval = args[0], int(args[1]), float(args[2])
    for i in range(count):
        start = time.time()
        cmd_shot([f"{name}-{i + 1:02d}"])
        time.sleep(max(0.0, interval - (time.time() - start)))


def cmd_kill(args: list[str]) -> None:
    """kill: hard-kills the DEV server (crash test). Only the process listening on the dev game port whose command
    line runs paper.jar is touched, so other Minecraft servers on this machine are never affected."""
    out = subprocess.run(["netstat", "-ano", "-p", "TCP"], capture_output=True, text=True).stdout
    pids = {line.split()[-1] for line in out.splitlines()
            if f"127.0.0.1:{GAME_PORT} " in line and "LISTENING" in line}
    if not pids:
        raise SystemExit(f"no process is listening on 127.0.0.1:{GAME_PORT}")
    for pid in pids:
        cmd = subprocess.run(["powershell", "-NoProfile", "-Command",
                              f"(Get-CimInstance Win32_Process -Filter 'ProcessId={pid}').CommandLine"],
                             capture_output=True, text=True).stdout
        if "paper.jar" not in cmd:
            raise SystemExit(f"pid {pid} on port {GAME_PORT} is not the dev Paper server; not killing it")
        subprocess.run(["taskkill", "/PID", pid, "/F"], check=False, capture_output=True)
        log(f"hard-killed the dev server (pid {pid})")


def cmd_bots(args: list[str]) -> None:
    """bots <n> [seconds=900] [prefix=Bot]: whitelists and starts n Mineflayer bots (dev/bots, `npm install` there
    once) against the dev server; their events go to run/bots.log. `bots stop` ends them."""
    pidf = RUN / "bots.pid"
    if args and args[0] == "stop":
        if pidf.exists():
            subprocess.run(["taskkill", "/PID", pidf.read_text().strip(), "/T", "/F"], capture_output=True)
            pidf.unlink()
            log("bots stopped")
        return
    n = int(args[0]) if args else 1
    seconds = args[1] if len(args) > 1 else "900"
    prefix = args[2] if len(args) > 2 else "Bot"
    for i in range(1, n + 1):
        rcon(f"whitelist add {prefix}{i:02d}")
    logf = open(RUN / "bots.log", "w", encoding="utf-8")
    flags = subprocess.CREATE_NO_WINDOW if os.name == "nt" else 0
    proc = subprocess.Popen(["node", str(ROOT / "dev" / "bots" / "bots.js"), str(n), prefix, seconds, "127.0.0.1", str(GAME_PORT)],
                            cwd=ROOT / "dev" / "bots", stdout=logf, stderr=subprocess.STDOUT, stdin=subprocess.PIPE, creationflags=flags)
    pidf.write_text(str(proc.pid))
    log(f"started {n} bots (pid {proc.pid}), events in run/bots.log")


TOUR_MENUS = [  # (file name, command) - AscendingGens menus first, then the main inherited ones
    ("hub", "ascend"), ("cultivation", "realm"), ("runes", "runes"), ("dao", "dao"), ("mutations", "mutations"),
    ("bloodlines", "bloodlines"), ("companions", "companions"), ("artefacts", "artefacts"),
    ("constellations", "constellations"), ("techniques", "techniques"), ("collection", "collection"),
    ("enchants", "enchants"), ("gens", "gens"), ("shop", "shop"), ("pets", "pets"), ("prestigeshop", "prestigeshop"),
    ("crates", "crates"), ("milestones", "milestones"), ("leaderboards", "leaderboards"), ("store", "store"),
    ("toggles", "toggles"), ("abilities", "abilities"), ("rings", "rings"), ("cosmetics", "cosmetics"), ("menu", "menu"),
]


def cmd_tour(args: list[str]) -> None:
    """tour [profile=complete] [--no-menus] [--no-fx]: screenshots every menu and previews every animation (techniques
    at their last evolution stage, breakthrough, tribulation) into run/shots/tour-*.png with an index
    (run/shots/tour-index.md). For the visual review; the profile is applied to the test player first."""
    profile = next((a for a in args if not a.startswith("--")), "complete")
    shots: list[tuple[str, str]] = []
    print(rcon(f"agdev sudo {TEST_PLAYER} showroom profile apply {profile}"))
    time.sleep(2)
    if "--no-menus" not in args:
        for name, cmd in TOUR_MENUS:
            rcon(f"agdev sudo {TEST_PLAYER} {cmd}")
            time.sleep(1.5)
            cmd_shot([f"tour-menu-{name}", "--corner"])
            shots.append((f"tour-menu-{name}.png", f"/{cmd}"))
            rcon(f"agdev close {TEST_PLAYER}")
            time.sleep(0.4)
    if "--no-fx" not in args:
        ids = re.findall(r"(?m)^  ([a-z_]+): \{name:", (ROOT / "src" / "main" / "resources" / "techniques.yml").read_text(encoding="utf-8"))
        # an open field (the farm), facing along it: techniques play a few blocks ahead of the player
        rcon(f"execute in minecraft:overworld run tp {TEST_PLAYER} -600.5 103 60.5 180 -5")
        time.sleep(2)
        for tid in ids:
            rcon(f"agdev sudo {TEST_PLAYER} showroom technique play {tid} 3 3")
            time.sleep(2.6)
            cmd_shot([f"tour-fx-{tid}"])
            shots.append((f"tour-fx-{tid}.png", f"/showroom technique play {tid} 3 3"))
            time.sleep(3.5)
        for name, cmd in [("breakthrough", "showroom realm breakthrough immortal"), ("tribulation", "showroom tribulation play immortal")]:
            rcon(f"agdev sudo {TEST_PLAYER} {cmd}")
            time.sleep(3.2)
            cmd_shot([f"tour-fx-{name}"])
            shots.append((f"tour-fx-{name}.png", "/" + cmd))
            time.sleep(6)
    index = SHOTS / "tour-index.md"
    lines = [f"# Visual tour ({time.strftime('%Y-%m-%d %H:%M')}, profile `{profile}`)", "", "| Screenshot | How to see it in-game |", "|---|---|"]
    lines += [f"| ![]({f}) `{f}` | `{c}` |" for f, c in shots]
    index.write_text("\n".join(lines) + "\n", encoding="utf-8")
    log(f"tour: {len(shots)} screenshots, index {index}")


def cmd_e2e(args: list[str]) -> None:
    """e2e [loop|verify] [player] [--timeout=s]: runs an end-to-end suite (dev/devtools e2e/E2E) and waits for it."""
    pos = [a for a in args if not a.startswith("--")]
    suite = pos[0] if pos else "loop"
    extras = " ".join(pos[1:])           # e.g. `e2e load 60 8` = 60 s at 8 actions/s per player
    player = TEST_PLAYER
    timeout = int(next((a.split("=", 1)[1] for a in args if a.startswith("--timeout=")), "600"))
    logf = SERVER / "plugins" / "AscendingGensDevTools" / "e2e.log"
    start = logf.stat().st_size if logf.exists() else 0
    print(rcon(f"agdev e2e {player} {suite} {extras}".strip()))
    deadline = time.time() + timeout
    seen = start
    while time.time() < deadline:
        if logf.exists() and logf.stat().st_size > seen:
            with open(logf, encoding="utf-8", errors="replace") as f:
                f.seek(seen)
                chunk = f.read()
            seen += len(chunk.encode("utf-8"))
            for line in chunk.splitlines():
                print(line)
                if line.startswith("E2E DONE"):
                    raise SystemExit(0 if " fail=0 " in line + " " else 1)
        time.sleep(1)
    raise SystemExit("e2e: timed out")


COMMANDS = {
    "setup": cmd_setup, "deploy": cmd_deploy, "server": cmd_server, "client": cmd_client,
    "rcon": cmd_rcon, "e2e": cmd_e2e, "kill": cmd_kill, "bots": cmd_bots, "tour": cmd_tour, "shot": cmd_shot, "key": cmd_key, "look": cmd_look, "sudo": cmd_sudo, "wait": cmd_wait, "burst": cmd_burst,
    "packserve": cmd_packserve,
}

if __name__ == "__main__":
    if len(sys.argv) < 2 or sys.argv[1] not in COMMANDS:
        print(__doc__)
        raise SystemExit(1)
    COMMANDS[sys.argv[1]](sys.argv[2:])
