# Phase 14A - Balance, enchant layout, unlimited prestige, perks, 512 gen stacks

Drop the new `AbyssalGens.jar` into `plugins/` and restart. These files update by themselves:
- `enchants.yml` → v9
- `perks.yml` → v7
- `prestigeshop.yml` → v4

Each old file is kept as `<name>-old.yml`.

One-time changes are also made to your existing files:
- `gameplay.yml`: the prestige cap is removed (`prestige.max: 0`).
- `generators.yml`: stacks are capped at 512.

Everyone keeps their enchant levels and perks.

## Enchant balance (enchants.yml v9)
- **XP enchants: half as strong.** Boost % and bonus size are both halved.
- **Token and Pearl enchants: 35% weaker** (x0.65).
- **Hoe:** all 9 Token enchants are now **XP enchants**. They keep their levels and get new names, e.g. Token Harvest → Harvest Wisdom, Coin Crop → Knowledge Crop, Cash Crop → Ripe Wisdom.
- **Farming gives no Tokens at all.** Crops only pay XP, plus Shards from the Shard enchants.

## Enchant menu layout
- Every tier of every tool uses **the same 9 spots**: 5 on top and 4 below. The **Key Finder** sits in the middle spot below.
- Inside a tier, enchants are always sorted the same way: boosts, bonus procs, blast/catch, layer, jackpot, then the rest.
- There is now one Key Finder in each tier:

  | Key Finder | Tier | Needs |
  |---|---|---|
  | Common | 1 | — |
  | Rare | 2 | P50 |
  | Epic | 3 | P4,200 |
  | Legendary | 4 | P20,500 |
  | Abyssal | 5 | P54,000 |

- The Keys tab is gone.
- **Momentum** has its own button at the **bottom-middle** of the menu, on every tab.

## Selectors
- Ores and crops pay **half** of what they used to. Change this with `gameplay.yml` → `selectors.reward-scale: 0.5`. Fish are not changed.
- The Crop Selector no longer lists Shards or Tokens.
- Selector items show the **base** stats, so they read the same at any multi. Your multis still apply when you mine or farm.

## Prestige and levels
- **No prestige cap.** `prestige.max: 0` means unlimited. `/prestige costs` now also shows the cost at P1M.
- **Each level costs more XP than the one before it.** The last level of a prestige costs 3x the first (`level-growth: 2`).
- **High prestiges take more XP:** about x6 at P10K and about x24 at P100K (`xp-hardness-scale: 500`, `xp-hardness-power: 0.6`).

## Prestige Shop is additive
- Levels inside one upgrade **add up** instead of multiplying: +x0.025 per level, so level 250 is **x7.25** (it was about x480).
- Shard Multi still tops out at x3.
- You can change the amount per level with `add-per-level` in prestigeshop.yml.

## Perks (perks.yml v7)
- Every perk stat is **35% lower**.
- Perk Tickets cost **2.5x** as much: 13, 113 and 250 Credits for 1, 10 and 25 tickets.

## Generators
- One placed stack holds at most **512** generators (`generators.yml` → `settings.max-stack`).
- Bigger stacks that already exist stay as they are, but you can't add more to them.

## Test checklist
- [ ] `/enchants` on Hoe: no Token enchants, and the old ones are XP enchants with your levels kept
- [ ] Every tier on all 3 tools has its Key Finder in the same middle spot; Momentum is at the bottom middle
- [ ] Farming gives XP only, with no Tokens on the action bar
- [ ] Crop Selector lists no Shards or Tokens, and the numbers stay the same with a higher multi
- [ ] Level bar fills more slowly as you level up inside a prestige
- [ ] `/pshop` shows "+0.025x per level, adds up"
- [ ] Perk tickets cost 13 Credits, and perk stats are lower
- [ ] Placing a gen onto a stack of 512 is refused
