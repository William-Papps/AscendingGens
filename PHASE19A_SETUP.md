# Phase 19A: wipe abilities, 25k start, everything up to Prestige 250k

Your list is split into three parts. This is the first:
- **19A (this one):** wipe abilities, 25k starting Money, and enchants, selectors and eggs spread evenly up to P250k.
- **19B:** custom textures for enchants, abilities and perks, a new perk roll, and a symbol for every enchant.
- **19C:** proc messages showing what each enchant gives you, with a toggle in the enchant menu.

## /wipe removes abilities
- `/wipe <player>` now also takes away every ability and the ones equipped on each tool.
- If the player is online, any running ability (Psycho Clones too) stops and its cooldown is cleared.
- They're still kept: ranks and Credits.

## Start with $25,000
- **New players** start with **$25,000**, and so does anyone who gets **wiped**.
- `config.yml` updates itself: `starting-balances.money` becomes 25000.
  - If you had already set it higher, your value is kept.

## Everything spread evenly up to Prestige 250k
- Before, unlocks went up to P1M, packed close together early with huge jumps at the end.
- Now every list ends at **P250,000** on a smooth curve. The gaps start small and grow steadily, with no big jumps.

**Ores and crops** (38, same prestiges for both):
P0, 180, 730, 1.6k, 2.9k, 4.6k, 6.6k, 8.9k, 12k, 15k, 18k, 22k, 26k, 31k, 36k, 41k, 47k, 53k, 59k, 66k, 73k, 81k, 88k, 97k, 105k, 115k, 125k, 135k, 145k, 155k, 165k, 175k, 185k, 200k, 210k, 225k, 235k, 250k.

**Fish** (45):
P0, 130, 520, 1.2k, 2.1k, 3.2k, 4.6k, 6.3k, 8.3k, 10k, 13k, 16k, 19k, 22k, 25k, 29k, 33k, 37k, 42k, 47k, 52k, 57k, 63k, 68k, 74k, 81k, 87k, 94k, 100k, 110k, 115k, 125k, 130k, 140k, 150k, 160k, 165k, 175k, 185k, 195k, 205k, 215k, 230k, 240k, 250k.

**Enchants** (each tool):
- Tier 1 is still P0.
- Tier 2 starts at P260.
- Tier 3 starts at P21k.
- Tier 4 starts at P75k.
- Tier 5 starts at P160k.
- The last enchant is at P250k.

**Eggs** (36): P0, 200, 820, 1.8k, 3.3k, 5.1k, 7.3k, 10k ... 210k, 220k, 235k, 250k.

**Prices:** each enchant's Token cost and each egg's Pearl price now match what a player earns at the new prestige.
- Things that moved later cost more.
- Things that moved earlier cost less.
- For example, the last egg was P1M and 1e17 Pearls; it is now P250k and 5.5e16.

**Existing players:**
- Enchant levels they already bought are kept.
- If their selected ore, crop or fish now needs a higher prestige, they use their best unlocked one until they reach it.

## Install (jar only)
1. Delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. These files replace themselves with the new versions, and your old ones are kept as `-old.yml`:
   - `enchants.yml` (v12)
   - `selectors.yml` (v6)
   - `pets.yml` (v4)
3. No new resource pack this time. Keep the one from the Atlantic armor update.

## Test
1. Wipe a test player with `/wipe <player>` and then `/wipe <player> confirm`. Check that:
   - their abilities are gone in `/abilities`;
   - they have $25,000.
2. Join with a brand-new account (or check a new player). They should start with $25,000.
3. Open the ore, crop and fish selectors, the enchant menu and the egg selector. Check the prestige numbers match the lists above and end at P250,000.
