# Abyssal Gens — Phase 2: Omnitool, Enchants & Gameplay Loops

## What's new

| Feature | Details |
|---|---|
| **Omnitool** | Every player gets one automatically, in hotbar slot 1. It is unbreakable and **soulbound**: it can't be dropped, stored in chests, put in item frames, or lost on death. `/omnitool` gives it back if it goes missing. |
| **3 modes** | Pickaxe, Hoe and Fishing Rod. Press **F** (swap hands) to cycle modes, or use the menu. Hitting the mine or a crop switches mode automatically, and right-clicking at the pond switches to the rod. |
| **Menu** | **Shift + Right-Click** opens the menu: switch modes, open the enchant shop, buy perks, and see your progress. |
| **135 enchants** | 45 per mode, bought with Tokens. **Left-click** buys +1 level, **right-click** buys +10, **shift-click** buys as many as you can afford. Later enchants unlock with Prestige. |
| **15 perks** | 5 per mode, bought once with **Credits**. You can equip 1 per mode. |
| **Mine** | Blocks break instantly and turn into light-blue glass, then come back after 4 seconds. Pays mostly **Tokens**. |
| **Farm** | Fully grown crops harvest instantly and regrow after 3 seconds. Pays mostly **XP** (and Tokens at 1/10 of the mining rate). |
| **Pond** | Catches pay out instead of dropping items. It's the only source of **Rubies**. |
| **Selectors** | 12 Ore, 12 Crop and 12 Fish tiers. Your selected tier sets what everything pays, and higher tiers unlock with Prestige. |
| **Levels / Prestige** | You level up from XP. Prestige 1 needs level 20, P2 needs 25, P3 needs 30, and so on. Each prestige gives +10% to all rewards and some Credits. `/level`, `/prestige` |

## Install

1. In IntelliJ, run **Gradle → build**, then upload `build/libs/AbyssalGens-1.0.0.jar` to Minehut, replacing the old jar.
2. Restart the server. These new files appear in `plugins/AbyssalGens/`:
   - `enchants.yml`: all 135 enchants (prices, chances, powers)
   - `perks.yml`: the 15 perks
   - `selectors.yml`: ore, crop and fish tiers and their payouts
   - `gameplay.yml`: regions, regen speed, fishing speed and levelling
3. **Scoreboard:** your existing `config.yml` won't change automatically. To show Level and Prestige, add this line under the Gen Slots line in `scoreboard.lines`:
   ```yaml
   - "<dark_gray>▪ <gray>Level: <#B388FF><level> <dark_gray>· <gray>Prestige: <#B388FF><prestige>"
   ```
   Then run `/abyss reload`.

## Check the regions match your build

The default regions match the Phase 1 guide. If you built anything somewhere else, look at the corner block and run:
```
/abyss setregion mine 1     (look at one corner of the ore body)
/abyss setregion mine 2     (look at the opposite corner)
/abyss setregion farm 1     (a crop in one corner, crop layer only)
/abyss setregion farm 2
/abyss setregion pond 1     (bottom corner, below the water)
/abyss setregion pond 2     (top corner, a few blocks above the water)
```

## WorldGuard: let players break blocks in the mine and farm

In Phase 1 you set `build deny` for the whole world. The plugin handles mine and farm breaks itself, so you
only need to stop WorldGuard blocking them. Otherwise players see "Hey! You can't break that" in chat:
```
//pos1 -25,90,-130
//pos2 25,99,-80
/rg define mine
/rg flag mine block-break allow

//pos1 72,101,-40
//pos2 152,101,40
/rg define farm
/rg flag farm block-break allow
```

## The 3 Selector NPCs (Citizens)

Stand where you want each NPC and run the commands. `<p>` is Citizens' placeholder for the clicking player.
```
/npc create &b&lOre Selector
/npc skin Notch
/npc command add selector ore <p>
/npc lookclose

/npc create &a&lCrop Selector
/npc command add selector crop <p>
/npc lookclose

/npc create &3&lFish Selector --type DOLPHIN
/npc command add selector fish <p>
```
Citizens runs these commands from the console, which is allowed to open the menu for the player who clicked.
Players can also open the menus with `/selector ore|crop|fish` if you want a shortcut.

## Commands

| Command | Who | Does |
|---|---|---|
| `/omnitool` (`/tool`) | everyone | Get the Omnitool back and open its menu |
| `/enchants` | everyone | Enchant shop for your current mode |
| `/selector <ore\|crop\|fish>` | everyone | Selector menu |
| `/level` | everyone | Level, XP and next prestige requirement |
| `/prestige` then `/prestige confirm` | everyone | Prestige |
| `/selector <type> <player>` | op / console | Open a selector for someone (used by the NPCs) |
| `/abyss setregion <mine\|farm\|pond> <1\|2>` | op | Set a region corner |
| `/abyss reload` | op | Reload all yml files |

## Testing checklist (in **Survival**, because Creative players are ignored so staff can build)

1. Rejoin the server. You should be holding the Omnitool (pickaxe). Try to drop it with Q (it shouldn't drop) or put it in a chest (it shouldn't go in).
2. Press **F** and it should cycle Pickaxe → Hoe → Fishing Rod.
3. Mine in the mine. Blocks should break instantly, turn into glass, and return about 4 seconds later. The action bar should show something like `+1 ⛃ +2 $ +0.2 ✚`.
4. Run `/tokens give <you> 1m`, then Shift + Right-Click → Enchants → shift-click **Explosive** and **Token Greed**. Keep mining and you should see explosions and bigger payouts.
5. Harvest crops in the farm. They should regrow, and XP should rise. Run `/level` to check.
6. Fish in the pond. Each catch should give a chat message and Rubies.
7. Run `/credits give <you> 100`, then open Perks and buy **Tidal Miner**. Your token payouts should go up by 25%.
8. Click the NPCs. Selectors above your prestige should be locked.
9. Restart the server. Every enchant, perk and selection should still be there, and the mine should be fully restored.

## Balancing

Every number lives in the yml files, so you never need to recompile to rebalance. Run `/abyss reload` after editing.
- **Too much money or too many tokens?** Lower `rewards` in `selectors.yml`.
- **Enchants too cheap?** Raise `cost` and `inc` in `enchants.yml`. Never rename an `id` once players own it.
- **Levels too slow?** Lower `xp-base` or `xp-exponent` in `gameplay.yml`.
