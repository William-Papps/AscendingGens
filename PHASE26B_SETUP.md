# Phase 26B: Ring zone ranges, x5 ring cap, Shard and fishing enchant buffs

## Ring zones: every ring rolls a boost
Each ring you find now **rolls a random boost inside its zone's range**. Zone 1 gives the weakest rings, and every zone after it is stronger for **every** ring type: EXP, Money, Tokens, Pearls and Shards.

| Zone | Unforged ring rolls | Forged 4★ (best roll) |
|---|---|---|
| 1 | +5% to +25% | +50% |
| 5 | +8.2% to +40.8% | +81.6% |
| 9 | +13.3% to +66.5% | +133% |
| 13 | +21.7% to +108.5% | +217% |
| 18 | +40% to +200% | **+400% (x5)** |

- **High rolls are rarer.** Half of all rings land in the bottom quarter of the range. Set `boost.roll-curve: 1` in rings.yml to make every % equally likely.
- **Every ring shows its roll**, e.g. "Roll: Great 82/100 (zone: +5% - +25%)". A roll of 95 or more is labelled **PERFECT**.
- **Forge stars:** each star adds +25% of the ring's boost, so 4★ doubles it. Forging keeps the **best roll** you put in, and still the lowest zone.
- **x5 cap:** all your equipped rings on one reward stop at **+400% (x5)**. /rings shows **MAX** next to a reward that has hit it.
- **Equip Best** now skips rings that would go past the cap and fills those slots with other ring types.
- **Old rings:** existing rings are given the roll that keeps the boost they had, so none get weaker.

### What the menus show
- **Ring Zones header:** Zone 1 has the weakest rings, each zone is stronger for EXP, Money, Tokens, Pearls and Shards, and later zones also find more Pearl and Shard rings. It also shows the Zone 1 and Zone 18 ranges and the x5 cap.
- **Each zone:** its boost range, its best forged ring, and the chance of each ring type.
- **Bottom row:** each ring type's range in your current zone.

`/abyss givering <player> <type> <zone> [stars] [amount] [roll 0-100]` takes an optional roll; with no roll it rolls a random one.

## Enchant buffs (enchants.yml v17)
- **Pickaxe Shard enchants pay 3.5x more:** Shard Sprout 3 → 10.5, Crystal Roots 4.5 → 15.75, Shard Harvest 6.75 → 23.6, Prism Bloom 10.1 → 35.5, Shard Storm 15.2 → 53.2.
- **Fishing enchants are 6x stronger:** all 24 Pearl proc enchants and the 4 multi-catch enchants (Double Hook, Net Cast, Trawler, Kraken's Grasp). For example, Pearl Greed 2 → 12 and Heart of the Sea 810 → 4,860.
- **Not changed:**
  - lure enchants (they're a speed cap)
  - key finders, credit enchants and Overload (they're chances, not payouts)
  - Momentum

## Install
**Jar only:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart. The pack has not changed.

**Automatic file updates:** `rings.yml` (v3) and `enchants.yml` (v17) are replaced on startup. Your old files are kept as `rings-old.yml` and `enchants-old.yml`.

## Test
1. **Ring Zones:** run `/ringzones`. The header should talk about all 5 ring types and show the Zone 1 and Zone 18 ranges. Hover a zone to see its range, and check the bottom row.
2. **Old rings:** run `/rings`. Your old rings should have the same boost as before and now show a roll.
3. **New rings:** run `/abyss givering <you> money 1`. The ring should roll something between +5% and +25%.
4. **Cap:** run `/abyss givering <you> money 18 4 5 100`, then Equip Best. Money should stop at +400% (x5) with **MAX**, and the other slots should get other ring types.
5. **Forge:** forge two rings with different rolls. The result should show the higher roll.
6. **Enchants:** run `/enchants` with the pickaxe and the rod. Shard procs should be 3.5x and Pearl procs 6x what they were.
