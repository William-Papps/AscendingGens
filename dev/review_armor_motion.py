"""Capture real movement poses from the dedicated Windows Minecraft client."""
from contextlib import contextmanager
import ctypes
import time

import devenv


@contextmanager
def held_keys(*keys):
    hwnd = ctypes.c_void_p(devenv._client_window())
    user32 = ctypes.windll.user32
    try:
        for vk, scan in keys:
            user32.PostMessageW(hwnd, 0x0100, vk, 1 | (scan << 16))
        yield
    finally:
        for vk, scan in reversed(keys):
            user32.PostMessageW(hwnd, 0x0101, vk, 1 | (scan << 16) | (3 << 30))


def shot(name, *keys, settle=0.25):
    with held_keys(*keys):
        time.sleep(settle)
        devenv.cmd_shot(["divine-body-" + name])


W = (0x57, 0x11)
SHIFT = (0xA0, 0x2A)
CONTROL = (0x11, 0x1D)
SPACE = (0x20, 0x39)

if __name__ == "__main__":
    devenv.cmd_shot(["divine-body-front"])
    shot("crouch", SHIFT, W, settle=0.5)
    shot("walk", W)
    shot("run", W, CONTROL)
    shot("jump", SPACE, settle=0.12)
