# Phase 15B: Ore, Crop and Fish selectors up to Prestige 1,000,000

## Setup
1. Put the new `AbyssalGens.jar` in `plugins/` and restart the server.
2. `selectors.yml` is replaced by version 4 automatically. Your old file is kept as `selectors-old.yml`.

## What changed
All 38 ores, 38 crops and 45 fish now unlock spread out from **Prestige 0 to Prestige 1,000,000**, where before they stopped at P100,000.
- The new requirement is the old one raised to the power 1.2. That keeps the early game close to how it was and stretches the late game out to 1M.
- Ores and crops still unlock at the same prestiges.
- What each tier pays is unchanged. It just takes longer to reach the top tiers.

| Selector | Before | After |
|---|---|---|
| Copper / Carrots | P12 | P20 |
| Iron | P68 | P160 |
| Squid (fish) | P250 | P750 |
| Diamond | P1,550 | P6,700 |
| Netherite | P50,000 | P440,000 |
| Leviathan Core / Firefly Bush / Leviathan Egg (last) | P100,000 | **P1,000,000** |

If a player had picked a tier they haven't reached under the new numbers, they're switched to their best unlocked tier automatically. Nothing is lost: it comes back once they reach that prestige.

## Test checklist
- [ ] Ore Selector NPC: the last ore shows Prestige 1,000,000, and the early ores unlock as listed above.
- [ ] Do the same check for the Crop Selector and the Fish Selector.
- [ ] A player above P20 but below P160 can pick Copper but not Iron.
- [ ] Mining, farming and fishing still pay what the selected tier says.
