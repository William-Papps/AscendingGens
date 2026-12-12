# Phase 16A: prestige, selector, Credit enchant and perk announcement changes

Part 1 of 3 of this update:
- **16A** (this part): prestige, selectors, enchants and perk announcements.
- **16B**: pet opening, with a 9x open, an animation toggle and a 1 second delay.
- **16C**: the tutorial.

## Setup
1. Put the new `AbyssalGens.jar` in `plugins/` and restart the server.
2. These files update by themselves. The old copies are kept as `*-old.yml`.
   - `selectors.yml` is replaced by version 5.
   - `enchants.yml` is replaced by version 11.
3. `gameplay.yml` is **not** replaced. A one-time fix sets `prestige.multiplier-percent` to **1**.
   - The new settings work without being in the file. To tune them, copy them in from the jar's `gameplay.yml`:
     - `prestige.hardness.growth` / `ease`
     - `prestige.cost.token-blocks`
     - `credit-procs.min` / `max`

## What changed
### Prestige
- Each prestige now gives **+1%** (×1.01) instead of +2.5%.
  - P100 = ×2, P1,000 = ×11.
- Prestiges are **much harder**. Each one costs about **1.3×** the last one at first. The growth slowly eases off so high prestiges stay reachable. The XP, Money and Token costs all go up:

| Prestige | How much harder than P0 |
|---|---|
| P10 | ~×8 |
| P100 | ~×12,000 |
| P1,000 | ~×1 billion |

  - Want it harder or easier? Change `prestige.hardness.growth` (1.3) or `ease` (20; bigger means it stays at 1.3× for longer).
- The Token cost now follows the best ore you have unlocked, so it stays fair with the new ore rewards.
- Prestiges still give **0 Credits**. Credits only come from milestones, Credit enchants and the store.

### Auto-switch to the best ore, crop and fish
- When a prestige unlocks a better ore, crop or fish, you switch to it by yourself. You get a chat line, and the mine and farm update.
- New toggle in `/toggles`: **Auto Best Selector** (on by default).
  - It replaced the old "Charity Shares" toggle. Quiet mode doesn't turn it off.
- You can still pick a lower one in the selector. It stays picked until your next unlock.

### Selectors: 1.2× per tier
- Every ore, crop and fish pays **1.2× the one before it**: ×1, ×1.2, ×1.44 ...

| Selector | Before | Now |
|---|---|---|
| Leviathan Core (best ore) | 958M Tokens | 851 |
| Firefly Bush (best crop) | 1.9B XP | 1,700 |
| Leviathan Egg (best fish) | 958M Pearls | 3,050 |

- **The Beacon ore is gone.** Leviathan Core is now **Crying Obsidian**, because Beacons were laggy.

### Enchants
- **Credit enchants** (Credit Finder, Credit Seed, Credit Pearl, Credit Surge, Credit Grove, Credit Trench) now give **1-10 Credits**.
  - The chance is **1 in 10,000** at max level. Perks don't raise it.
  - A proc shows "+N Credits" in chat.
- **Removed every enchant that gave other players your currency:** Generous Tide, Sharecropper and Tide of Giving.

### Perk roll announcements
- Only rolls of the **best perk on each tool** (Heart of the Ocean, tiers I-V) are announced to the server. Legendary and lower rolls aren't announced any more. You still see your own roll.

## Test checklist
- [ ] `/multi` → Prestige shows +1% per prestige.
- [ ] `/prestige costs` shows much higher costs that grow fast at first.
- [ ] Prestige into a new ore or crop unlock (for example `/prestige set <you> 19`, then prestige once): you switch to Copper and Carrots by yourself.
- [ ] The Ore Selector shows Copper paying 1.2 Tokens. The last ore is Crying Obsidian.
- [ ] Credit Finder's lore says 1-10 Credits, max 0.01%.
- [ ] Generous Tide, Sharecropper and Tide of Giving are gone from the enchant menu.
- [ ] Rolling a Legendary perk doesn't announce it. Rolling Heart of the Ocean does.
