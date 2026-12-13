"""Stage original armour in the isolated dev world; never edits player armour/data."""
import argparse
import devenv

parser = argparse.ArgumentParser()
parser.add_argument("set", choices=("jade_sentinel", "wanderer"), nargs="?", default="jade_sentinel")
parser.add_argument("--inventory", action="store_true")
args = parser.parse_args()
material = "leather" if args.set == "wanderer" else "netherite"

def command(value):
    print(devenv.rcon(value))

command('execute at DevTester run kill @e[type=minecraft:armor_stand,tag=ag_sentinel_review]')
command('execute at DevTester run summon minecraft:armor_stand 600 101 8 {Tags:["ag_sentinel_review"],NoGravity:1b,Invulnerable:1b,ShowArms:1b,Rotation:[180f,0f]}')
for part, slot in [('helmet','head'),('chestplate','chest'),('leggings','legs'),('boots','feet')]:
    item = (f'minecraft:{material}_{part}[minecraft:item_model="ascending:{args.set}/{part}",'
            f'minecraft:equippable={{slot:"{slot}",asset_id:"ascending:{args.set}"}}]')
    command('execute at DevTester run item replace entity @e[type=minecraft:armor_stand,tag=ag_sentinel_review,limit=1] armor.'+slot+' with '+item)
    if args.inventory:
        command('give DevTester '+item)
command('tp DevTester 600.5 101 4.5 0 0')
