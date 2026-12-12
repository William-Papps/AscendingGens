# Phase 5C – Perk Rolls

## Install
1. Upload `build\libs\AbyssalGens-1.0.0.jar` to `plugins/` and restart (not /reload).
2. `perks.yml` updates itself to version 3. Your old file is kept as `perks-old.yml`.
3. Players who bought perks in the old system get **5 free rolls for each perk they owned**.

## How it works
- Right-click the Omnitool, then click the **◆ Perk Rolls** emerald (bottom right).
- **Buying rolls** (bottom row, paid with Credits):

  | Pack | Price | Saving |
  |---|---|---|
  | 1 roll | 5 Credits | – |
  | 10 rolls | 45 Credits | 5 Credits |
  | 25 rolls | 100 Credits | 25 Credits |

- **Rolling:** click the **green dye** in the middle. The reel spins, slows down and stops on your perk under the ▼ arrow. Each roll uses one roll from your total, and rolls work on any tool.
- **Your first perk** for a tool is equipped automatically.
- **After that**, choose:
  - **Equip New Perk** (green) to swap to the new perk.
  - **Keep Current Perk** (red) to throw the new one away.

  Rolling again also throws away a new perk you haven't equipped. A waiting perk is saved if you close the menu.
- **Animation toggle:** the clock/barrier in the bottom-right corner turns the spin off, so results show instantly.
- **All Perks & Chances:** the book shows every perk for the tool with its rarity chance, its tier 1 and tier 5 values, and the tier chances.
- **Broadcast:** rolling a Legendary or Universal perk is announced to the whole server.

## Rarities (per roll)

| Rarity | Perks per tool | Chance |
|---|---|---|
| Common | 3 | 45% |
| Uncommon | 3 | 27% |
| Rare | 3 | 15% |
| Epic | 3 | 8.5% |
| Legendary | 2 | 4% |
| Universal | 1 | 0.5% |

## Tiers

| Tier | Chance | Power |
|---|---|---|
| 1 | 40% | x1 |
| 2 | 28% | x1.5 |
| 3 | 18% | x2 |
| 4 | 10% | x2.75 |
| 5 | 4% | x3.5 |

For example, the common hoe perk **Pocket Change** gives +25% Money at tier 1 and +87.5% at tier 5.

## What perks boost
- **Pickaxe perks:** mostly Tokens. **Hoe perks:** Money and XP. **Rod perks:** Pearls.
- **Currency perks** (Money / Tokens / Pearls / XP) count everywhere and show in `/multi` as **Perks**.
- **Tool-only perks** work only while using that tool: proc chance, bigger explosions/layers, extra catches and faster lure.

## Admin
- Edit perks, prices and chances in `perks.yml`, then run `/abyss reload`.
- Give rolls: `/abyss perkrolls <player> <amount>` (a negative amount takes rolls away).

## Test checklist
- [ ] Buy 1, 10 and 25 rolls. Credits go down and rolls go up.
- [ ] Roll with the animation on, then off.
- [ ] The first roll equips automatically; the next ones give the Equip/Keep choice.
- [ ] The perk shows in the Omnitool lore and its boost shows in `/multi`.
- [ ] Close the menu mid-spin, reopen it, and check the result is still there.
