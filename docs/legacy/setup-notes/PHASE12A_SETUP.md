# Phase 12A - Prestige costs Money + Tokens, Tokens-only pickaxe, bigger /wipe

Drop the new `AbyssalGens.jar` into `plugins/` and restart.
`enchants.yml` goes up to **version 8**. Your old file is saved as `enchants-old.yml` and the new one replaces it. Players keep their enchant levels because the ids are unchanged.

## Prestige now costs Money and a bit of Tokens
Every prestige still needs its Level. It now also **takes Money and Tokens** when you prestige.

| | how it's worked out | P0 | P100 | P1,000 |
|---|---|---|---|---|
| Money | 10 × price of the gen meant for that prestige × prestige multi | $2.5K | ~$4M | ~$7B |
| Tokens | 25 × Tokens of your best unlocked ore × prestige multi | 25 | ~840 | ~31K |

- "The gen meant for that prestige" uses the `prestige:` column in `generators.yml`, blended between tiers, so the cost climbs smoothly. You need gens to keep prestiging.
- The Token cost is only about 25 ores' worth, so a short bit of mining each prestige.
- `/prestige` shows the next cost next to what you have, with green for enough and red for not enough.
- The boss bar shows the slowest of Level, Money and Tokens. Once your Level is ready it changes to **"Level ready · Need $X ⛃Y"**.
- Auto prestige and `/prestige max` only prestige as many times as you can afford.
- Tune it in `gameplay.yml` under `prestige:`. Existing servers use the defaults until you add these keys; `0` turns that cost off.
  ```yaml
  money-cost-gens: 10
  token-cost-ores: 25
  ```

## Pickaxe gives no XP
- Ores no longer give XP (removed in code, so your `selectors.yml` doesn't need editing).
- The 6 pickaxe XP enchants are now Token enchants. Ids are unchanged, so levels are kept:
  - Experienced → **Token Sense**
  - Wisdom → **Token Wisdom**
  - Scholar → **Token Scholar**
  - Enlightenment → **Token Enlightenment**
  - Gem Sense → Gem Sense (Tokens)
  - Deep Scholar → **Deep Token Scholar**
- Higher Token boost enchants are now much stronger per level:

  | Enchant | Tier | Before | Now |
  |---|---|---|---|
  | Token Greed / Magnet / Sense | 1 | 0.5% | 0.5% |
  | Token Hoarder | 2 | 1% | 1.5% |
  | Merchant's Eye | 3 | 1.5% | 3% |
  | Token Scholar | 3 | new | 3.5% |
  | Abyssal Greed | 3 | 2% | 4% |
  | Sunken Merchant | 4 | 3% | 6% |
  | Deep Token Scholar | 4 | new | 7% |
  | Leviathan's Greed | 5 | 4% | 10% |

  Each Token proc enchant already pays more than the one before it.
- Farming is now the only source of XP.

## /wipe now also wipes
Pets, bought pet slots, **gamepasses** and armor. It still keeps the store rank, staff rank, seasonal ranks and Credits.

## Test checklist
- [ ] `/prestige`: shows the Money + Token cost; prestiging takes them
- [ ] Not enough Money: the boss bar says "Level ready · Need $…"
- [ ] Mining gives no XP; the pickaxe enchant menu has no XP enchants
- [ ] `/wipe <alt> confirm`: gamepasses gone too
