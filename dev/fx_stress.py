"""Load and cleanup check of the technique animations: many at once, then nothing may be left behind.

    . dev/vfxenv.sh
    py dev/fx_stress.py [count=40] [spread=16] [--seconds 14] [--shot name]

Runs `showroom technique storm <count> <spread>` as the test player (the techniques play as other players' would:
no per-player budget), samples `/fx stats` and the server's tick time once a second, then checks that no effect is
active, the fx entity counter is back to zero and no display entity is left in the loaded world.
--shot saves a client screenshot two seconds in (the dev screenshot folder).
"""
import re
import sys
import time

sys.path.insert(0, __import__("os").path.dirname(__import__("os").path.abspath(__file__)))
import devenv  # noqa: E402


def opt(name, default=None):
    if name in sys.argv:
        i = sys.argv.index(name)
        value = sys.argv[i + 1]
        del sys.argv[i:i + 2]
        return value
    return default


def displays():
    n = 0
    for kind in ("item_display", "block_display", "text_display"):
        out = devenv.rcon(f"execute if entity @e[type=minecraft:{kind}]")
        m = re.search(r"(\d+)", out.replace(",", ""))
        n += int(m.group(1)) if m and "passed" in out.lower() else 0
    return n


def main():
    seconds = int(opt("--seconds", "14"))
    shot = opt("--shot")
    count = sys.argv[1] if len(sys.argv) > 1 else "40"
    spread = sys.argv[2] if len(sys.argv) > 2 else "16"
    who = devenv.TEST_PLAYER
    before = displays()
    print("before:", devenv.rcon("fx stats").strip())
    print("display entities before:", before)
    devenv.rcon(f"agdev sudo {who} showroom technique storm {count} {spread}")
    worst = 0.0
    for s in range(seconds):
        time.sleep(1)
        stats = devenv.rcon("fx stats").strip()
        tick = devenv.rcon("tick query")
        m = re.search(r"Average time per tick: ([\d.]+)ms", tick)
        mspt = float(m.group(1)) if m else -1
        worst = max(worst, mspt)
        print(f"t+{s + 1:2d}s  mspt {mspt:5.1f}  {stats}")
        if shot and s == 1:
            devenv.cmd_shot([shot])
            print("screenshot:", devenv.SHOTS / f"{shot}.png")
    after = displays()
    stats = devenv.rcon("fx stats").strip()
    active = int(re.search(r"active (\d+)/", stats).group(1))
    entities = int(re.search(r"entities (\d+)/", stats).group(1))
    print("display entities after:", after)
    ok = active == 0 and entities == 0 and after <= before
    print(f"worst average tick {worst:.1f} ms | active {active} | fx entities {entities} | leftover displays {after - before}"
          f" | {'CLEAN' if ok else 'NOT CLEAN'}")
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
