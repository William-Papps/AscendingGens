"""Frame-rate benchmark for worn armour: 20 armour stands (tag da1load) cycle through armour states.

    py dev/armor_bench.py [rounds] [set] [states]     e.g. py dev/armor_bench.py 2 jade_talisman_1 none,full

Run with the dev client in game, F3 closed, vsync off. Each state is shown `rounds` times (interleaved, so drift
cancels), settles, then three F3 captures are taken. Writes run/shots/bench-sheet.png: one row per capture with the
state name, to read the fps values from.
"""
import sys
import time

from PIL import Image, ImageDraw

import devenv

S = "@e[type=armor_stand,tag=da1load]"
SLOTS = {"head": "helmet", "chest": "chestplate", "legs": "leggings", "feet": "boots"}
SET = "divine_ascendant_1"


def put(slot, item):
    devenv.rcon(f"execute as {S} run item replace entity @s armor.{slot} with {item}")


def state(name):
    for slot in SLOTS:
        put(slot, "air")
    if name == "vanilla":
        for slot, piece in SLOTS.items():
            put(slot, f"diamond_{piece}")
    if name in ("helmet", "full"):
        put("head", f'leather_helmet[item_model="ascending:{SET}/helmet",equippable={{slot:head}}]')
    if name in ("body", "full"):
        for slot in ("chest", "legs", "feet"):
            piece = SLOTS[slot]
            put(slot, f'leather_{piece}[equippable={{slot:{slot},asset_id:"ascending:{SET}_{piece}"}}]')


def main():
    global SET
    rounds = int(sys.argv[1]) if len(sys.argv) > 1 else 2
    SET = sys.argv[2] if len(sys.argv) > 2 else SET
    states = sys.argv[3].split(",") if len(sys.argv) > 3 else ["none", "vanilla", "helmet", "body", "full"]
    devenv.cmd_key(["f3"])
    rows = []
    for _ in range(rounds):
        for st in states:
            state(st)
            time.sleep(8)
            for k in range(3):
                path = devenv.ROOT / "run" / "shots" / f"bench-{st}-{len(rows)}.png"
                devenv.cmd_shot([path.stem])
                rows.append((st, path))
                time.sleep(2)
    devenv.cmd_key(["f3"])
    sheet = Image.new("RGB", (420, 26 * len(rows)), (0, 0, 0))
    d = ImageDraw.Draw(sheet)
    for i, (st, path) in enumerate(rows):
        sheet.paste(Image.open(path).crop((0, 0, 300, 26)), (120, 26 * i))
        d.text((6, 26 * i + 7), st, fill=(255, 255, 0))
    sheet = sheet.resize((840, 52 * len(rows)))
    sheet.save(devenv.ROOT / "run" / "shots" / "bench-sheet.png")
    print("bench-sheet.png", len(rows), "captures")


if __name__ == "__main__":
    main()
