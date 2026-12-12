# Phase 24C: Enchant order

## What changed
- **Sorted by prestige requirement:** in the Omnitool enchant menu, every tier of every tool now lists its enchants from the **lowest prestige requirement to the highest**. They go left to right along the top row, then left to right along the bottom row.
- **No gaps:** the enchants fill the slots in order. The Key Finder no longer has a fixed spot in the middle of the bottom row; it sits in prestige order like every other enchant.
- **Ties:** enchants with the same prestige requirement keep their order from `enchants.yml`.
- **The Keys tab** is sorted the same way.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change.

## Test
1. **Order:** open `/enchants` and go through Tier 1 to 5 for the Pickaxe, Hoe and Rod. The 🔒 prestige requirements should go up from left to right, top row then bottom row.
2. **No gaps:** check there are no empty spots between enchants. A tier with 9 enchants leaves only the last bottom-right slot empty, and Pickaxe Tier 2 fills all 10.
3. **Buying:** click an enchant and buy a level, as before.
