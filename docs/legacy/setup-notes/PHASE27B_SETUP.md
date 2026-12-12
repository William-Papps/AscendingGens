# Phase 27B: Perk changes (Shards on the pickaxe, Enchant Multi on every perk)

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`. The resource pack is unchanged.
3. Start the server. perks.yml goes from v8 to v9 by itself, and the old file is backed up next to it.

Players keep the perks they have equipped. Perk ids are unchanged, so those perks pick up the new stats right away.

## What changed
### Pickaxe perks: XP → Shards
- Every pickaxe perk that gave XP now gives the same % of **Shards**. That includes Heart of the Ocean (pickaxe).
- Miner's Grit and Deep Focus got shard icons.
- Hoe and rod perks still give XP.

### Enchant Multi on every perk, every tool
Every perk now raises the proc chance of all enchants on its tool. Values at Tier 5 (★★★★★):

| Rarity    | Tier 1 | Tier 5 |
|-----------|--------|--------|
| Universal | +42.9% | **+150%** |
| Legendary | +35.7% | +125% |
| Epic      | +28.6% | +100% |
| Rare      | +21.4% | +75% |
| Uncommon  | +14.3% | +50% |
| Common    | +7.1%  | +25% |

Tiers 2–4 use the usual tier power (×1.5 / ×2 / ×2.75 of Tier 1).
Before this change only Epic and better perks had it, and the most was +8.5%.

## Test
1. Open Tool Perks → pickaxe in the perk index. No pickaxe perk should list XP, and Shards should show up instead.
2. Roll or equip a pickaxe perk with Shards. `/multi shards` should show it under "Perks".
3. Every perk on every tool should list `Enchant Multi`. A Universal ★5 should read +150%.
4. In the Enchant menu the attributes line should show the Enchant Multi going up, and procs should come noticeably more often.
