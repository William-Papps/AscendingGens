# Phase 25D: Upgrade All in /genmenu, and XP enchants x3.75

## /genmenu: Upgrade All
There is a new **Upgrade All** button left of **Catch Up Lowest**.

- **While your generators are mixed tiers** it is grey and points you to Catch Up Lowest.
- **Once every generator is the same tier** it lights up and shows:
  - the tier they go to (e.g. "Coral Gen → Reef Gen"),
  - how many generators that is,
  - the cost for all of them, and how many tiers you can afford.
- **Click** moves every generator up 1 tier.
- **Right-click** moves them up as many tiers as your money (and prestige) allows.
- **All or nothing:** it only goes up a tier if you can pay for every generator, so they stay the same tier.
- **Locked tiers:** a tier that needs more prestige stops it, and it tells you which prestige you need.
- **At the highest tier** it says so.

## XP enchants pay 3.75x more
Every XP proc enchant on the hoe now has **3.75x its power** (20 enchants, all tiers).

| Enchant | Before | Now |
|---|---|---|
| Green Thumb | 2 | 7.5 |
| Lucky Harvest | 6 | 22.5 |
| Enlightened Harvest | 18 | 67.5 |
| Bountiful | 87 | 326.25 |
| Golden Field | 330 | 1,237.5 |
| Demeter's Gift | 650 | 2,437.5 |

- **Levels are kept:** players keep the levels they bought, and only the payout changes.
- **Momentum (hoe) is not changed.** It is a multiplier that builds up over time, not an XP proc. Tell me if you want it buffed too.
- **enchants.yml goes to version 16** and is replaced automatically. Your old file is kept as `enchants-old.yml`.

## Install
**Jar only:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart. The pack has not changed.

## Test
1. **Mixed tiers:** run `/genmenu` with gens of different tiers. Upgrade All should be grey. Use Catch Up Lowest.
2. **Same tier:** once they match, Upgrade All should show the cost. Click it and every stack should go up 1 tier.
3. **Right-click:** with plenty of money, right-click to go up several tiers at once.
4. **XP:** run `/enchants` holding the hoe. The XP enchants' "per proc" line should be 3.75x what it was, and farming XP should come in faster.
