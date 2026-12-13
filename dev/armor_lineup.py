"""In-game lineup of worn 3D armour sets: armour stands in a row, captured front and back from the dev client.

    py dev/armor_lineup.py <out-name> <set> [<set> ...]        e.g. py dev/armor_lineup.py wanderer wanderer_1 wanderer_2

Needs the dev server and client running (DevTester in game). The stands (tag lineup) stand on a plain review
platform in open sky over the isolated dev world (x 720, y 160, z 110; built on first use), facing north, tier I on
the left as seen from the front; DevTester is placed in front of / behind them with the HUD hidden. Writes run/shots/lineup-<out>-front.png
and -back.png, and a combined run/shots/lineup-<out>.png. Old lineup stands are removed first.
"""
import sys
import time

from PIL import Image

import devenv

X0, Y, Z = 720.5, 161, 110.5


def put(sel, slot, item):
    devenv.rcon(f"execute as {sel} run item replace entity @s armor.{slot} with {item}")


def main():
    out, sets = sys.argv[1], sys.argv[2:]
    devenv.rcon(f"tp DevTester {X0} {Y} {Z - 8} 0 8")      # load the site's chunks before summoning
    time.sleep(3)
    devenv.rcon(f"fill {X0 - 14:.0f} {Y - 1} {Z - 14:.0f} {X0 + 14:.0f} {Y - 1} {Z + 14:.0f} minecraft:smooth_stone")
    devenv.rcon("kill @e[type=armor_stand,tag=lineup]")
    gap = 2.2
    x_start = X0 - gap * (len(sets) - 1) / 2
    for i, name in enumerate(sets):
        tag = f"lineup_{i}"
        x = x_start + gap * (len(sets) - 1 - i)     # seen from the front (+x on the left), tier I sits left
        devenv.rcon(f"summon armor_stand {x:.2f} {Y} {Z} {{Tags:[lineup,{tag}],Rotation:[180f,0f],ShowArms:1b,"
                    f"NoBasePlate:1b,Pose:{{RightArm:[-10f,0f,10f],LeftArm:[-10f,0f,-10f]}}}}")
        sel = f"@e[type=armor_stand,tag={tag},limit=1]"
        put(sel, "head", f'leather_helmet[item_model="ascending:{name}/helmet",equippable={{slot:head}}]')
        for slot, piece in (("chest", "chestplate"), ("legs", "leggings"), ("feet", "boots")):
            put(sel, slot, f'leather_{piece}[equippable={{slot:{slot},asset_id:"ascending:{name}_{piece}"}}]')
    dist = 2.6 + 0.9 * len(sets)
    shots = []
    devenv.cmd_key(["f1"])
    for side, z, yaw in (("front", Z - dist, 0), ("back", Z + dist, 180)):
        devenv.rcon(f"tp DevTester {X0} {Y} {z:.2f} {yaw} 8")
        time.sleep(2.5)
        name = f"lineup-{out}-{side}"
        devenv.cmd_shot([name])
        shots.append(devenv.ROOT / "run" / "shots" / f"{name}.png")
    devenv.cmd_key(["f1"])
    def load(p):
        for _ in range(40):     # the client writes the PNG asynchronously: wait until it decodes
            try:
                im = Image.open(p)
                im.load()
                return im
            except Exception:
                time.sleep(0.5)
        raise SystemExit(f"screenshot never finished: {p}")
    ims = [load(p) for p in shots]
    w, h = ims[0].size
    crop = [im.crop((0, int(h * 0.12), w, int(h * 0.86))) for im in ims]
    sheet = Image.new("RGB", (w, sum(c.height for c in crop)))
    y = 0
    for c in crop:
        sheet.paste(c, (0, y))
        y += c.height
    sheet.save(devenv.ROOT / "run" / "shots" / f"lineup-{out}.png")
    print(f"lineup-{out}.png")


if __name__ == "__main__":
    main()
