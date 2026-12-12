# Phase 5D – Pets Rework

## Install
1. Upload `build\libs\AbyssalGens-1.0.0.jar` to `plugins/` and restart (not /reload).
2. `pets.yml` updates itself to version 2. Your old file is kept as `pets-old.yml`.
3. The 12 old eggs by the pond are removed automatically. **One big Pet Egg** now stands in the middle of the old egg row.
   - To move it: stand where you want it and type `/abyss egg`.
   - To put it back at the default spot: `/abyss eggs reset`.
4. Owned pets carry over. The old **Abyssal** forge level is now called **Void**, with the same x25 multi.

## The Pet Egg
- Right-click (or hit) the egg to open the hatch menu for **your selected egg**.
- **Egg Selector** (spyglass, bottom left): 18 eggs over 2 pages.
  - Click any egg you have the prestige for to swap to it.
  - Locked eggs show their required prestige.
  - By default you get the best egg you've unlocked.
- **Hatching:** x1, x3 or x10, paid with Pearls.
  - The top item shows your Golden, Rainbow and Void hatch chances and your Pet Power.

## The 18 eggs

| # | Egg | Prestige | # | Egg | Prestige |
|---|---|---|---|---|---|
| 1 | Shallows | 0 | 10 | **Pirate Cove** (new) | 1,300 |
| 2 | **Tide Pool** (new) | 5 | 11 | Open Ocean | 2,000 |
| 3 | Kelp Forest | 25 | 12 | **Storm Sea** (new) | 3,500 |
| 4 | **Seagrass Meadow** (new) | 60 | 13 | Frozen Sea | 5,000 |
| 5 | Coral Reef | 100 | 14 | Twilight Zone | 10,000 |
| 6 | **Pearl Bed** (new) | 200 | 15 | Midnight Zone | 20,000 |
| 7 | Lagoon | 300 | 16 | Volcanic Vent | 35,000 |
| 8 | **Mangrove Swamp** (new) | 500 | 17 | Sunken Temple | 60,000 |
| 9 | Shipwreck | 800 | 18 | Abyss | 100,000 |

Each new egg has 6 pets plus 1 Huge pet. Their prices and multis sit between the eggs on either side.

## Pet Upgrades (paid with Pearls)
Open them from the hatch menu (blaze powder, bottom right) or from `/pets` (slot next to Equip Best).
Click buys 1 level; shift-click buys as many levels as you can afford.

| Upgrade | Per level | Max level | Effect |
|---|---|---|---|
| **Pet Power** | +10% | 25 (+250%) | Boosts the bonus of all equipped pets. For example, x7 total becomes x13 at +100%. |
| **Golden Hatch** | +1% | 10 (10%) | Chance a hatched pet is born **Golden** (x3). |
| **Rainbow Hatch** | +0.4% | 10 (4%) | Chance a hatched pet is born **Rainbow** (x9). |
| **Void Hatch** | +0.1% | 10 (1%) | Chance a hatched pet is born **Void** (x25). |

- When a pet hatches, Void is checked first, then Rainbow, then Golden.
- Hatching a Void pet (or a Huge pet) is announced to the whole server.
- Costs grow each level. You can change them in `pets.yml` under `upgrades:`.

## Forge levels
Normal x1 → Golden x3 → Rainbow x9 → **Void x25** → Celestial x50.

## Test checklist
- [ ] Only one egg stands by the pond and the old row is gone.
- [ ] Clicking the egg opens your best unlocked egg.
- [ ] The Egg Selector swaps eggs, works on both pages, and blocks locked eggs.
- [ ] Hatching works, and Golden, Rainbow and Void hatches happen once you have those upgrades.
- [ ] Pet Power raises the Pet Multi shown in `/pets` and `/multi`.
- [ ] Old pets still show, and Abyssal pets now show as Void.
