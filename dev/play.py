"""Real input to the isolated dev client, without focusing it (play-testing through the game client itself).

    py dev/play.py key 1 e esc f           press keys (letters, digits, esc, f1-f5, shift, space, tab)
    py dev/play.py attack [n] [gap_s]      press the attack key n times (in the world: mines / harvests)
    py dev/play.py use [n] [gap_s]         press the use key n times (in the world: casts the rod, right-clicks)
    py dev/play.py hold <key> <seconds>    hold a key (attack / use / a letter)
    py dev/play.py slot <i> [rows] [right|shift]   click container slot i of an open chest menu (rows 1-6, default 6)
    py dev/play.py inv <i> [rows] [right|shift]    click player-inventory slot i (0-8 hotbar, 9-35 main) under a menu
    py dev/play.py click <x> <y> [right]   click at client pixels (menus)

The dev client's options bind attack to J and use to K (`py dev/play.py bind`): a click posted to an unfocused game
window only re-grabs the mouse, while posted keys go straight to the key mappings. Menu clicks are posted mouse
messages: an open screen takes them only while the client window is not minimised (a minimised fullscreen client
still renders and takes keys, but not menu clicks: use /agdev click there). `py dev/play.py unbind` restores the
mouse bindings. Only the dev client (run/client) is touched.
"""
import ctypes
import sys
import time

import devenv

U = ctypes.windll.user32
WM_KEYDOWN, WM_KEYUP, WM_MOUSEMOVE = 0x0100, 0x0101, 0x0200
WM_LBUTTONDOWN, WM_LBUTTONUP, WM_RBUTTONDOWN, WM_RBUTTONUP = 0x0201, 0x0202, 0x0204, 0x0205
GUI_SCALE = 2

VK = {"esc": (0x1B, 0x01), "tab": (0x09, 0x0F), "space": (0x20, 0x39), "shift": (0xA0, 0x2A), "enter": (0x0D, 0x1C),
      "f1": (0x70, 0x3B), "f2": (0x71, 0x3C), "f3": (0x72, 0x3D), "f5": (0x74, 0x3F)}
SCAN = {"q": 0x10, "w": 0x11, "e": 0x12, "r": 0x13, "t": 0x14, "y": 0x15, "u": 0x16, "i": 0x17, "o": 0x18, "p": 0x19,
        "a": 0x1E, "s": 0x1F, "d": 0x20, "f": 0x21, "g": 0x22, "h": 0x23, "j": 0x24, "k": 0x25, "l": 0x26,
        "z": 0x2C, "x": 0x2D, "c": 0x2E, "v": 0x2F, "b": 0x30, "n": 0x31, "m": 0x32}
for d in range(10):
    SCAN[str(d)] = 0x0B if d == 0 else 0x01 + d
ALIAS = {"attack": "j", "use": "k"}


def vk(name):
    name = ALIAS.get(name.lower(), name.lower())
    if name in VK:
        return VK[name]
    return (ord(name.upper()), SCAN[name])


def hwnd():
    return ctypes.c_void_p(devenv._client_window())


def down(h, name):
    v, s = vk(name)
    U.PostMessageW(h, WM_KEYDOWN, v, 1 | (s << 16))


def up(h, name):
    v, s = vk(name)
    U.PostMessageW(h, WM_KEYUP, v, 1 | (s << 16) | (1 << 30) | (1 << 31))


def press(h, name, hold=0.06):
    down(h, name)
    time.sleep(hold)
    up(h, name)


def client_size(h):
    class RECT(ctypes.Structure):
        _fields_ = [("l", ctypes.c_long), ("t", ctypes.c_long), ("r", ctypes.c_long), ("b", ctypes.c_long)]
    r = RECT()
    U.GetClientRect(h, ctypes.byref(r))
    if r.r - r.l > 0 and r.b - r.t > 0:
        return r.r - r.l, r.b - r.t
    # a minimised fullscreen client still renders (screenshots work) at the monitor's size
    U.SetProcessDPIAware()
    return U.GetSystemMetrics(0), U.GetSystemMetrics(1)


def click(h, x, y, right=False, shift=False):
    lp = (int(y) << 16) | (int(x) & 0xFFFF)
    U.PostMessageW(h, WM_MOUSEMOVE, 0, lp)
    time.sleep(0.08)
    if shift:
        down(h, "shift")
        time.sleep(0.05)
    U.PostMessageW(h, WM_RBUTTONDOWN if right else WM_LBUTTONDOWN, 0x0002 if right else 0x0001, lp)
    time.sleep(0.06)
    U.PostMessageW(h, WM_RBUTTONUP if right else WM_LBUTTONUP, 0, lp)
    if shift:
        time.sleep(0.05)
        up(h, "shift")
    time.sleep(0.1)


def chest_origin(h, rows):
    w, hh = client_size(h)
    gw, gh = w // GUI_SCALE, hh // GUI_SCALE
    image_h = 114 + rows * 18
    return (gw - 176) // 2, (gh - image_h) // 2


def slot_xy(h, i, rows):
    left, top = chest_origin(h, rows)
    r, c = divmod(i, 9)
    return (left + 8 + c * 18 + 8) * GUI_SCALE, (top + 18 + r * 18 + 8) * GUI_SCALE


def inv_xy(h, i, rows):
    left, top = chest_origin(h, rows)
    base = top + 18 + rows * 18 + 13          # the player inventory label gap
    if i < 9:
        return (left + 8 + i * 18 + 8) * GUI_SCALE, (base + 3 * 18 + 4 + 8) * GUI_SCALE
    r, c = divmod(i - 9, 9)
    return (left + 8 + c * 18 + 8) * GUI_SCALE, (base + r * 18 + 8) * GUI_SCALE


def bind():
    opts = devenv.ROOT / "run" / "client" / "options.txt"
    text = opts.read_text(encoding="utf-8")
    text = text.replace("key_key.attack:key.mouse.left", "key_key.attack:key.keyboard.j")
    text = text.replace("key_key.use:key.mouse.right", "key_key.use:key.keyboard.k")
    opts.write_text(text, encoding="utf-8")
    print("attack -> J, use -> K (takes effect when the dev client starts)")


def unbind():
    opts = devenv.ROOT / "run" / "client" / "options.txt"
    text = opts.read_text(encoding="utf-8")
    text = text.replace("key_key.attack:key.keyboard.j", "key_key.attack:key.mouse.left")
    text = text.replace("key_key.use:key.keyboard.k", "key_key.use:key.mouse.right")
    opts.write_text(text, encoding="utf-8")
    print("attack -> left mouse, use -> right mouse (takes effect when the dev client starts: py dev/rejoin.py)")


def main(a):
    if not a:
        raise SystemExit(__doc__)
    cmd = a[0]
    if cmd == "bind":
        return bind()
    if cmd == "unbind":
        return unbind()
    h = hwnd()
    if cmd == "key":
        for k in a[1:]:
            press(h, k)
            time.sleep(0.15)
    elif cmd in ("attack", "use"):
        n = int(a[1]) if len(a) > 1 else 1
        gap = float(a[2]) if len(a) > 2 else 0.3
        for _ in range(n):
            press(h, cmd)
            time.sleep(gap)
    elif cmd == "hold":
        down(h, a[1])
        time.sleep(float(a[2]))
        up(h, a[1])
    elif cmd in ("slot", "inv"):
        i = int(a[1])
        rows = int(a[2]) if len(a) > 2 and a[2].isdigit() else 6
        x, y = (slot_xy if cmd == "slot" else inv_xy)(h, i, rows)
        click(h, x, y, right="right" in a, shift="shift" in a)
    elif cmd == "click":
        click(h, int(a[1]), int(a[2]), right="right" in a)
    else:
        raise SystemExit(__doc__)


if __name__ == "__main__":
    main(sys.argv[1:])
