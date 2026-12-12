# Phase 31: Pet, ring, gen and ascend rebalance, plus the /prestige GUI

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`. Delete the old jar.
3. Start the server.

| File | What happens |
|---|---|
| `pets.yml` | v8 → v9, replaced (old file backed up as `pets-old.yml`) |
| `rings.yml` | v5 → v6, replaced (backup `rings-old.yml`) |
| `tools.yml` | v6 → v7, replaced (backup `tools-old.yml`) |
| `generators.yml` | **Not replaced.** The new price scaling is built into the plugin. To change it, add `price-scale-step: 0.1` under `settings:` |

## Pets
- **5 eggs removed:** Bioluminescent Bay, Volcanic Vent, Atlantis, Abyss and Leviathan's Throne, the 5 strongest. 13 eggs are left. The best Mythic is now x12.5 and the best Huge x21.1, down from x54.75 and x95.25.
- Players' pets from those eggs turn into the Hadal Trench pet of the same rarity on their next join. They keep their forge level.
- **The last egg (Hadal Trench) unlocks at Prestige 15,000.** Every egg moved down on a smooth curve:

| Egg | Prestige | Pearls |
|---|---|---|
| Shallows | 0 | 110 |
| Tide Pool | 100 | 5.4K |
| Kelp Forest | 420 | 100K |
| Seagrass Meadow | 940 | 860K |
| Coral Reef | 1,700 | 7.3M |
| Pearl Bed | 2,600 | 52M |
| Lagoon | 3,800 | 270M |
| Mangrove Swamp | 5,100 | 1.6B |
| Shipwreck | 6,700 | 7.5B |
| Open Ocean | 8,400 | 42B |
| Hurricane Seas | 10,000 | 240B |
| Glacier Bay | 13,000 | 980B |
| Hadal Trench | 15,000 | 5T |

- **Forging:** Golden x1.5, Rainbow x2, Void x2.5, Celestial x3. They were x2, x3.5, x6 and x10.
- **Pet Power upgrade:** +5% per level, so +125% at max (25 levels). It was +10% per level.

## Rings
- **Zones max out at Prestige 17,500.** The 18 zones unlock in even steps of about 1,030 prestiges. They used to go up to 100,000.
- **Every ring is 20% weaker:**
  - Zone 1 rolls +8% to +40% (was +10% to +50%).
  - Zone 18 rolls +560% to +800% (was +700% to +1,000%).
- Rings players already own are scaled down by 20% once, on their next join.

## Gen prices
Each gen's price is multiplied by a factor that grows as you go up the list. The factor increases 0.1 faster at every step, so higher gens scale up much more.

| Gen # | 1 | 2 | 3 | 4 | 5 | 6 | 10 | 15 | 30 | 75 |
|---|---|---|---|---|---|---|---|---|---|---|
| Price x | 1 | 1.2 | 1.5 | 1.9 | 2.4 | 3.0 | 6.4 | 12.9 | 47.4 | 286 |

Upgrading a gen costs the gap between the two new prices x2.5, the same as before.

## Ascend
Each Ascend multiplies every tool upgrade price by 3: x3, x9, x27, x81 … It was x5 per Ascend.

## /prestige GUI
Plain `/prestige` now opens a menu instead of chat lines:
- **Head:** your Prestige, Level, prestige multi and Prestige Points.
- **Level Progress:** the Level the next prestige needs, your Level, a % bar, and XP to the next level.
- **PRESTIGE:** the Money and Tokens cost, with what you have and a ✔ or ✘ beside each, and the Level check.
  - Left-click: prestige once.
  - Right-click: prestige as many times as you can.
- **Prestige Costs:** the cost of the next 1, 10, 100 and 1,000 prestiges.
- **Prestige Rewards:** what each prestige gives.
- **Auto Prestige:** click to turn it on or off.
- **Prestige Shop:** opens /pshop.

`/prestige max`, `/prestige auto`, `/prestige costs`, `/pshop` and `/level` still work.

## Test
- [ ] `/pets` eggs: there are 13 eggs, and Hadal Trench is the last one, at Prestige 15,000.
- [ ] A pet from a removed egg turned into a Hadal Trench pet.
- [ ] Forged pets show the lower multis. Pet Power shows +5% per level.
- [ ] `/ringzones`: zone 18 is at 17,500. An existing ring's boost is 20% lower.
- [ ] `/gens`: higher gens cost more than before. Gen 2 costs 1.2x its old price and gen 3 costs 1.5x.
- [ ] The Ascend cost in Tool Upgrades is x3 per Ascend.
- [ ] `/prestige` opens the GUI. Try prestiging, the auto prestige toggle and the shop button.
