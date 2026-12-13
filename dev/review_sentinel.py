"""Stage original armour in the isolated dev world; never edits player armour/data."""
import sys
import devenv

def command(value):
    print(devenv.rcon(value))

command('execute at DevTester run kill @e[type=minecraft:armor_stand,tag=ag_sentinel_review]')
command('execute at DevTester run summon minecraft:armor_stand 600 101 8 {Tags:["ag_sentinel_review"],NoGravity:1b,Invulnerable:1b,ShowArms:1b,Rotation:[180f,0f]}')
for part, slot in [('helmet','head'),('chestplate','chest'),('leggings','legs'),('boots','feet')]:
    item = ('minecraft:netherite_'+part+'[minecraft:item_model="ascending:jade_sentinel/'+part+'",'
            'minecraft:equippable={slot:"'+slot+'",asset_id:"ascending:jade_sentinel"}]')
    command('execute at DevTester run item replace entity @e[type=minecraft:armor_stand,tag=ag_sentinel_review,limit=1] armor.'+slot+' with '+item)
    if '--inventory' in sys.argv:
        command('give DevTester '+item)
command('tp DevTester 600.5 101 4.5 0 0')
