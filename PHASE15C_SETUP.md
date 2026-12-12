# Phase 15C: 36 pet eggs up to Prestige 1,000,000, and lower pet multis

## Setup
1. Put the new `AbyssalGens.jar` in `plugins/` and restart the server.
2. `pets.yml` is replaced by version 3 automatically. Your old file is kept as `pets-old.yml`.
3. **Players keep every pet they own.** All 18 old eggs and their pets keep their ids. Old pets use the new, lower multis straight away.

## What changed
### 36 eggs, Prestige 0 to 1,000,000
- The Egg Selector now has **4 pages** (9 eggs each).
- The 18 old eggs are still there, in the same order.
- There's a **new egg after each old one**:

| | | |
|---|---|---|
| Sandbar | Rocky Shore | Estuary |
| Seaweed Bay | Sunlit Reef | Pearl Grotto |
| Tropical Isles | Bermuda Triangle | Kraken Reef |
| Hurricane Seas | Glacier Bay | Aurora Sea |
| Hadal Trench | Bioluminescent Bay | Coral Kingdom |
| Atlantis | Poseidon's Court | **Leviathan's Throne** (the new last egg) |

- Each new egg has 6 pets plus a Huge pet.
- Unlocks grow evenly from egg to egg. Examples:

| Egg | Unlocks at |
|---|---|
| Shallows | P0 |
| Tide Pool | P7 |
| Coral Reef (old #5) | P30 |
| Open Ocean | P4,580 |
| The Abyss | P698,000 |
| Leviathan's Throne | **P1,000,000** |

- Hatch prices grow from 110 Pearls (Shallows) to 1e17 Pearls (Leviathan's Throne).

### Lower pet multis
- The best normal pet in the first egg is now **x1.2**, and it grows about 16% per egg, up to **x216** in Leviathan's Throne.
- Inside each egg, the common pets are about 55% of the best one. Huge pets are 1.75× the best normal pet.
- Forging (Golden x3, up to Celestial x50) and Pet Power work as before.

| Pet | Before | Now |
|---|---|---|
| Turtle (Shallows best) | x1.5 | x1.2 |
| Blue Whale (Open Ocean best) | ~x29 | x23.4 |
| Poseidon's Steed (Abyss best) | x1,000 | x187 |
| Huge Poseidon's Steed | x1,750 | x326 |

## Test checklist
- [ ] Pet Egg: the Egg Selector shows 4 pages and 36 eggs. The last egg is Leviathan's Throne at P1,000,000.
- [ ] Hatch from a new egg (for example Sandbar at P5). The pet lands in `/pets` and floats as a mini block.
- [ ] Your old pets are still there, with lower multis. `/multi` → Pets is lower.
- [ ] Forging and equipping still work.
