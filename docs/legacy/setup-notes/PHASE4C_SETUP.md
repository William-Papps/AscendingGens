# Phase 4C – Pets

## Install
1. Put `build/libs/AbyssalGens-1.0.0.jar` in `plugins/` and restart.
2. A new `pets.yml` is created. It holds the eggs, pets, chances, prices, slots and forge levels.
3. The 12 eggs spawn by themselves in a row on the **north shore of the pond** (around x -88 → -44, z -38).
   - **Already built your spawn?** That spot may have dunes or decorations. You have two options:
     - Stand where an egg should go and run `/abyss egg <id>`. Ids: shallows, kelp_forest, coral_reef, lagoon, shipwreck, open_ocean, frozen_sea, twilight_zone, midnight_zone, volcanic_vent, sunken_temple, the_abyss.
     - Or rebuild with `/abyss buildspawn confirm`. That now also builds a prismarine walkway with a lantern under each egg and a "PET EGGS" sign.

## How it works
- **Hatching:** right-click (or hit) an egg to open its menu.
  - The menu shows every pet's chance. Pets you haven't found yet show as **???**.
  - Hatch x1, x3 or x10 with **Pearls**.
  - Eggs unlock from **Prestige 1 to Prestige 100,000**. Prices go from 110 to about 960 Trillion Pearls.
- **12 eggs, each with 6 pets and 1 Huge pet:**
  - The normal pets have chances of 40 / 25 / 17 / 10 / 6 / 2.
  - Huge pets are 0.25–0.5%, are 175% as strong as the egg's best pet, and are announced to the whole server.
- **What pets boost:** **Tokens and Money**.
  - Equipped pets add together: x3 + x5 = x7.
  - The pet total multiplies with everything else. It shows as "Pets" in `/multi`.
- **Forging:** 5 of the same pet turn into 1 of the next level.

  | Level | Multiplier |
  |---|---|
  | Normal | x1 |
  | Golden | x3 |
  | Rainbow | x9 |
  | Abyssal | x25 |
  | Celestial | x50 |

  The best pet (x1,000) reaches **x50,000** at Celestial.
- **8 pet slots:**
  - 3 are free.
  - 4 are bought with Credits (250 / 750 / 2,000 / 5,000).
  - 1 comes from the Store gamepass (Phase 4D).
- **Floating pets:** your 3 best equipped pets float behind you. Forged pets glow, and Rainbow ones cycle colours. They can be hidden in `/pets` or with `/pets hide`.
- Players can hold at most 250 pets (changeable in `pets.yml`).

## Commands
| Command | What it does |
|---|---|
| `/pets` | Your pets. Left-click to equip, right-click to unequip, shift-click to forge. Buttons for Equip Best, Forge All, buying slots and hiding pets. |
| `/pets equipbest`, `/pets forgeall`, `/pets hide`, `/pets show` | Shortcuts for the same actions. |
| `/abyss eggs` | Respawns all eggs. |
| `/abyss eggs reset` | Puts every egg back in the default row by the pond. |
| `/abyss egg <id>` | Moves one egg to where you stand. Positions are saved in `egg-locations.yml`. |
| `/abyss givepet <player> <pet> [level 0-4] [amount]` | Gives a pet, for testing or prizes. |

## Quick test
1. `/pearls give <you> 1e6`, then make sure you're at Prestige 1 or higher.
2. Right-click the Shallows Egg and hatch x10. Your first pets are equipped automatically.
3. Run `/multi`. Tokens and Money should show a "Pets" multiplier.
4. `/abyss givepet <you> turtle 0 25`, then use Forge All in `/pets`. You should get Golden/Rainbow Turtles and see them glow above you.
5. `/credits give <you> 1000`, then buy a slot in `/pets`.
