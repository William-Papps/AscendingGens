# Phase 5A – Real crops, 38 ores/crops, scoreboard, commands, right-click menu

## Install
1. Put `build/libs/AbyssalGens-1.0.0.jar` in `plugins/` and restart.
2. What updates by itself on first start:
   - `selectors.yml` is replaced. Your old copy is saved as `selectors-old.yml`.
   - The scoreboard lines in `config.yml` are updated.
   - Your farm's hay blocks are turned into plants. No rebuild is needed, but `/abyss buildspawn confirm` also works.

## What changed
- **The farm is real plants now, not blocks.** You can walk through them, and everyone sees the crop they picked. The 38 crops are:
  - Wheat, Carrots, Potatoes, Beetroots, Sweet Berries
  - 12 flowers
  - Fern and 2 mushrooms
  - 8 saplings and a Mangrove Propagule
  - Pink Petals, Wildflowers, Cactus Flower
  - Nether Wart, 2 fungi
  - Eyeblossom, Torchflower, Firefly Bush
- **38 ores and 38 crops** unlock at exactly the **same prestiges**: tier 2 at P12, tier 3 at P68 ... tier 38 at P100,000. The top tiers pay the same as before. Fish stay at 45.
  - Anyone whose selected ore or crop was removed is moved to their best unlocked tier automatically.
- **Scoreboard:** the XP line is gone. XP now shows as `Prestige: 12 | 3.4K Lvls`, and the money multi line is just called `Multi`.
- **Omnitool:** a plain **Right-Click** opens the menu.
  - At the pond, right-click still switches to the rod and casts.
  - Doors, chests and buttons still open normally.
- **Admin commands** (op only; these also work from console):

  | Command | What it does |
  |---|---|
  | `/tokens give <player> <amount>` | Gives Tokens. |
  | `/money give <player> <amount>` | Gives Money. |
  | `/pearls give <player> <amount>` | Gives Pearls. |
  | `/credits give <player> <amount>` | Gives Credits. |
  | `/prestige give <player> <amount>` | Adds prestiges. |

  Every one also has `take` and `set`, e.g. `/prestige set <player> 500`. Amounts can be written like `1.5k`, `2m` or `1e12`.

## Quick test
1. Walk through the farm. You should see your crop as a plant and not get stuck on anything.
2. Run `/prestige set <you> 100000` and open the Crop Selector. Pick Firefly Bush, and the whole farm should turn into firefly bushes for you.
3. Right-click with the Omnitool away from the pond and the menu should open. At the pond it should cast.
