# Phase 17A - Tool Abilities

Phase 17A adds 6 tool abilities, 2 per tool. Phase **17B** comes next: the Monthly Crate (where players win abilities), `/keys give`, the Abyssal crate changes and crate previews. Until 17B is in, give abilities with the admin command below.

## The abilities
| Tool | Left | Right |
|---|---|---|
| Hoe | **XP Booster**: 2x XP for 30s, every 3 min | **Psycho Clone**: 5 clones of you farm for 15s, every 3 min |
| Pickaxe | **Token Booster**: 2x Tokens for 30s, every 3 min | **Dragon Fury**: enchants proc 3x more for 15s, every 3 min |
| Rod | **Tidal Wave**: fish bite 3x faster for 30s, every 5 min | **Luck of the Sea**: 7.5x Pearls per catch for 15s, every 3 min |

- You can equip **one ability per tool**. Both abilities of a tool share one cooldown, so swapping between them doesn't skip it.
- **Auto cast** (the Auto Abilities toggle, on by default): the equipped ability fires by itself the next time you earn something with that tool, once it's off cooldown. Turn it off to fire abilities yourself, either with the Status button or `/abilities use`.
- While an ability runs, a boss bar counts it down.
- **Psycho Clone:** 5 copies of you, with your skin and holding your hoe, circle you and farm. Each clone harvests twice a second, rolling all your hoe enchants and earning you XP, Money and everything else your crops give. You didn't give it a cooldown, so I set it to 3 minutes. That's easy to change below.
- Clones can't be hurt or interacted with, and they disappear when the ability ends or you log out.

## Where to find it
- **Omnitool menu:** the old **Attributes** button (bottom middle) is now **⚡ Abilities**. It opens the Abilities menu, which has the left and right ability, Status / Activate in the middle, the Auto Abilities toggle and an Attributes button with the old info.
- **Commands:** `/abilities` (aliases `/ability`, `/abil`) opens the menu, and `/abilities use` fires the equipped one.
- The Auto Abilities toggle is also in `/toggles`.
- Abilities are kept on `/wipe`, like other things paid for with real money.

## Admin
`/abyss ability <player> <id|all> [remove]`
ids: `xp_booster`, `psycho_clone`, `token_booster`, `dragon_fury`, `tidal_wave`, `luck_of_the_sea`

## Tuning (optional, config.yml)
None of this is required, since the defaults are built in. To change an ability's numbers, add:
```yaml
abilities:
  psycho_clone:
    duration: 15      # seconds it lasts
    cooldown: 180     # seconds from when it fires until it can fire again
    power: 5          # number of clones (for other abilities: the multiplier, e.g. 2 = 2x)
    harvest-ticks: 10 # how often each clone harvests (20 = once a second)
  tidal_wave:
    cooldown: 300
```
Then run `/abyss reload`.

## Test
1. Upload the new jar and restart.
2. `/abyss ability <you> all`
3. Open the Omnitool menu, click **⚡ Abilities**, and equip one ability per tool.
4. Mine, farm and fish: each ability should fire by itself with a boss bar, then show "Ready in…" in the menu.
5. Turn Auto Abilities off, wait for "is ready!", and use `/abilities use`.
