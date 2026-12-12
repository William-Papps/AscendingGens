# Phase 15A: Shard enchant fix, proc-only enchants, enchants up to P1M, XP nerf

The rest of your list comes in the next parts:
- **15B**: Ore, Crop and Fish selectors up to Prestige 1,000,000.
- **15C**: lower pet multis, and 36 eggs up to Prestige 1,000,000.
- **15D**: Tool Upgrades cut by 85% with 5 pages, and generator upgrades costing 2.5× more.
- **15E**: the Infinite Collector given in each player's inventory.

## Setup
1. Put the new `AbyssalGens.jar` in `plugins/` and restart the server.
2. `enchants.yml` is replaced by version 10 automatically. Your old file is kept as `enchants-old.yml`.
3. **Players keep every enchant level they own.** Every enchant id is the same.

## What changed
### Shard enchants work now
- **Before:** Shard enchants (Shard Sprout, Crystal Roots, Shard Harvest, Prism Bloom, Shard Storm) rolled their chance, but every proc paid **0 Shards**. Crops have no Shard value of their own, and a proc pays "Shard value × power".
- **Now:** a Shard proc pays `power × shards.per-crop × shards.tier-growth^(crop tier − 1)` Shards, then your Shard multis on top. These settings are in `gameplay.yml`.
  - For example, Shard Sprout on Wheat gives about 3 Shards per proc, and much more on higher crops.

### Enchants don't give multis any more
- Every always-on "+% Tokens / XP / Pearls" enchant (Token Greed, Green Thumb, Pearl Greed, Merchant's Eye and so on) is now a **proc**. It has a 2.5% chance at max level to pay a bonus.
- Every "multiply the whole reward" proc (Jackpot, Lucky Harvest, Lucky Catch, Mega Jackpot and so on) now pays a **bonus of the tool's main reward**:
  - Tokens for the pickaxe;
  - XP for the hoe;
  - Pearls for the rod.
- In `/multi`, Enchants no longer add anything.
- Each paying enchant pays **1.25× more** than the one before it on that tool: about 2× on the first, up to about 2,000× on the last.

### Enchants spread out to Prestige 1,000,000
Each requirement is now the old one raised to the power 1.2. Costs grow by the same factor.

| Before | After |
|---|---|
| P17 | P30 |
| P98 | P250 |
| P4,200 | P22,000 |
| P20,500 | P150,000 |
| P54,000 | P480,000 |
| P100,000 | **P1,000,000** |

### XP from enchants: 90% less
- XP from enchant procs (bonus XP procs, Sweep, Plow, Tractor and the other blasts and layers) is ×0.1.
- The XP from the crop itself is unchanged.
- To change it, edit `enchant-xp-scale: 0.1` in `gameplay.yml`. 1 means full XP, and 0 means none.

## Test checklist
- [ ] Buy Shard Sprout and farm. The proc shows in the action bar and you get Shards. The 60s summary lists "Shard Sprout".
- [ ] `/multi` → Enchants is x1 for every currency.
- [ ] Token Greed and Jackpot show as proc enchants (chance %) and give bonus Tokens when they proc.
- [ ] `/enchants`: the tiers now unlock much later (Tier 5 enchants up to P1,000,000).
- [ ] Farming XP from procs is much lower, while XP per crop is unchanged.
