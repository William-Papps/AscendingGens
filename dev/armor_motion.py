"""Worn-armour motion check: DevTester wears a 3D set and is captured in front view standing, crouching, walking,
running and jumping on the review platform.

    py dev/armor_motion.py <set>          e.g. py dev/armor_motion.py wanderer_4

Writes run/shots/motion-<set>.png (five poses side by side). The set items are put on directly (the plugin re-equips
the player's own set on the next join/respawn).
"""
import sys
import time

from PIL import Image

import devenv
from review_armor_motion import held_keys, W, SHIFT, CONTROL, SPACE

X0, Y, Z = 720.5, 161, 96.5


def main():
    name = sys.argv[1]
    devenv.rcon(f"tp DevTester {X0} {Y} {Z} 180 10")
    time.sleep(2)
    devenv.rcon(f"fill {X0 - 14:.0f} {Y - 1} {Z - 24:.0f} {X0 + 14:.0f} {Y - 1} {Z + 14:.0f} minecraft:smooth_stone")
    devenv.rcon(f'item replace entity DevTester armor.head with leather_helmet[item_model="ascending:{name}/helmet",'
                f'equippable={{slot:head}}]')
    for slot, piece in (("chest", "chestplate"), ("legs", "leggings"), ("feet", "boots")):
        devenv.rcon(f'item replace entity DevTester armor.{slot} with leather_{piece}[equippable={{slot:{slot},'
                    f'asset_id:"ascending:{name}_{piece}"}}]')
    devenv.cmd_key(["f1"])
    devenv.cmd_key(["f5"])
    devenv.cmd_key(["f5"])
    time.sleep(1.5)
    poses = [("stand", (), 0.2), ("crouch", (SHIFT, W), 0.5), ("walk", (W,), 0.3), ("run", (W, CONTROL), 0.3),
             ("jump", (SPACE,), 0.12)]
    files = []
    for pose, keys, settle in poses:
        with held_keys(*keys):
            time.sleep(settle)
            devenv.cmd_shot([f"motion-{name}-{pose}"])
        files.append(devenv.ROOT / "run" / "shots" / f"motion-{name}-{pose}.png")
        devenv.rcon(f"tp DevTester {X0} {Y} {Z} 180 10")
        time.sleep(0.8)
    devenv.cmd_key(["f5"])
    devenv.cmd_key(["f1"])
    ims = [Image.open(f) for f in files]
    w, h = ims[0].size
    crops = [im.crop((int(w * 0.34), int(h * 0.12), int(w * 0.66), int(h * 0.95))) for im in ims]
    sheet = Image.new("RGB", (sum(c.width for c in crops), crops[0].height))
    x = 0
    for c in crops:
        sheet.paste(c, (x, 0))
        x += c.width
    sheet.save(devenv.ROOT / "run" / "shots" / f"motion-{name}.png")
    print(f"motion-{name}.png")


if __name__ == "__main__":
    main()
