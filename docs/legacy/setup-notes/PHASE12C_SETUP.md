# Phase 12C - Enchant Prestige

Drop the new `AbyssalGens.jar` into `plugins/` and restart. No config changes are needed.

## What can be prestiged
Every Token, Pearl or XP enchant that is a **boost** (e.g. Token Greed, Pearl Greed, Green Thumb) or a **bonus proc** (e.g. Token Finder, Pearl Finder, Enlightened Harvest).
Explosions, jackpots, effects, key finders, Credit and Shard enchants can't be prestiged.

## How it works
1. Max the enchant.
2. Open it (click it in `/omnitool`). The **★ Prestige Enchant** button (beacon) is at the bottom middle of the upgrade menu.
3. Pay the Tokens. The enchant goes back to **level 0** and is now **+25% stronger for good**.
4. Level it back up and repeat, up to **Prestige 5 (+125%)**.

| Prestige | Boost | Cost |
|---|---|---|
| P1 | +25% | 4x the cost to max the enchant |
| P2 | +50% | 16x |
| P3 | +75% | 64x |
| P4 | +100% | 256x |
| P5 | +125% | 1,024x |

- The cost is based on what that enchant costs to max from 0, so bigger enchants cost more to prestige.
- The +25% per prestige multiplies the enchant's own effect:
  - boosts: their % per level;
  - procs: the size of the bonus.

  So it only adds that enchant's currency.
- The button shows:
  - your stars (★★☆☆☆) and current boost;
  - the next prestige's cost;
  - **the cost to fully prestige (to P5)**;
  - the cost to **level it back up** each time, and the grand total.
- The enchant list shows the stars and "+X%" on every enchant that can be prestiged, and "★ Ready to prestige!" once it's maxed.
- `/wipe` resets enchant prestige too.

## Test checklist
- [ ] A prestigeable enchant shows ☆☆☆☆☆ in its lore
- [ ] Not maxed: the prestige button says "Max the enchant first"
- [ ] Maxed + enough Tokens: prestige → level 0, ★ +25%, more of that currency
- [ ] The button shows next cost, cost to P5, re-level cost and total
- [ ] Rejoin: prestige stars are kept
