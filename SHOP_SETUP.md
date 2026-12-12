# Menu Compass, /shop and Sell Wands

## Setup
Drop the new `AbyssalGens.jar` into `plugins/` and restart. There's nothing to build or configure.

## ✦ Menu Compass
- Every player gets a glowing **compass in the far-right hotbar slot (slot 9)**. It's given on join, respawn and world change.
  - If something was already in that slot, it's moved into your inventory, or dropped if your inventory is full.
- It **can't be moved, dropped, swapped or lost on death**.
- **Right- or left-click** it (or click it in your inventory) to open the menu. `/menu` (or `/compass`) opens the same menu.
- The menu has a button for every feature. Each button shows what the feature does and its command, and clicking it runs the command:
  - **Getting around:** Warps, Mine, Farm, Lake, AFK Zone, Island, Island Upgrades
  - **Shops & tool:** Shop, Generator Shop, Collector, Enchants, Omnitool, Selector, Pets
  - **Progress:** Prestige, Prestige Shop, Level, Multipliers, Armor, Crates, Milestones
  - **More:** Leaderboards, Island Top, Island Team, Store, Gen Slots, Shards, Balances
- The top head shows your balances, prestige and level.
- **All Commands** (the book) prints the whole command list in chat.

## /shop
`/shop` (also `/buy`) has these sections:

| Section | What | Price |
|---|---|---|
| Generators | opens the normal `/gens` shop | as before |
| Blocks | 28 building blocks (grass, stone, bricks, planks, concrete…) | **$10 each** |
| Decoration | 28 items (lanterns, torches, chests, plants, fences, doors…) | **$25 each** |
| Water Bucket | 1 water bucket | **$250** |
| Sell Wands | see below | Pearls |

In Blocks and Decoration: **left-click** buys 1, **right-click** 16 and **shift-click** 64. Anything that doesn't fit in your inventory drops at your feet.

## Sell Wands
Buy them at `/shop` → Sell Wands, or with `/sellwands`.

| Wand | Price (Pearls) |
|---|---|
| 1x | 1M |
| 2x | 100B |
| 3x | 10T |
| 4x | 1Qa |
| 5x | 100Qa |

- Every wand has **10 uses**. The uses left are shown in its lore, and the wand breaks after the last one.
- The sale pays **your Money multi × the wand's multi**. A 3x wand with a x40 Money multi sells at x120.
- **Right-click your island's Collector**: sells everything stored in it.
- **Right-click a chest or barrel on your island**: sells the generator drops inside it.
- A use is only spent if something actually sold. An empty Collector or chest costs nothing.
- Works for island owners and team members, and only on your own island.
- Wand sales count toward your island's Money total (`/istop`) like normal selling.

> **Note:** generator drops only ever go into the Collector, because normal hoppers ignore them. That means chests will normally have no drops in them, and the **Collector is the main thing to use a wand on**. If you want drops to reach chests too, that's a change to how drops work.

## Test checklist
- [ ] Join: the compass is in slot 9. Try to drop it, move it, swap it with F, and number-key it: none of that works.
- [ ] Die: the compass doesn't drop and is back after respawn
- [ ] Right-click the compass: the menu opens, and the buttons run their commands
- [ ] The All Commands book prints the list in chat
- [ ] `/shop`: Generators opens the gen shop; buy blocks at 1/16/64; buy decoration; buy a water bucket
- [ ] Buy a 1x wand (-1M Pearls). Let the Collector fill, right-click it with the wand: Money arrives and it shows 9/10 uses
- [ ] A 5x wand pays 5 times what a 1x wand pays on the same Collector amount
- [ ] With an empty Collector, the wand says it's empty and keeps its uses
- [ ] Off your island, the wand says to use it on your own island
