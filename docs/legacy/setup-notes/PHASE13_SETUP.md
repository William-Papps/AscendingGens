# Phase 13 - Prestige Shop reset, cheaper prestige curve, /prestige costs

Drop the new `AbyssalGens.jar` into `plugins/` and restart. No config edits are needed; the new costs are code defaults.

## Prestige costs fixed (were octillions)
The old cost followed the generator ladder. That broke because the gens' prestige column isn't used anymore, so even P2 cost about 2 Oc.
It's now one slow curve: **cost = start × (1 + prestige / scale) ^ power**

| Prestige | Money | Tokens |
|---|---|---|
| P0 → P1 | $5 | 2 |
| P10 | ~$56 | ~16 |
| P100 | ~$22K | ~2.7K |
| P1,000 | ~$52M | ~2.1M |
| P10,000 | ~$160B | ~2B |
| P100,000 | ~$500T | ~2T |

Tune it in `gameplay.yml` (add it under `prestige:` if your file doesn't have it):
```yaml
prestige:
  cost:
    money-start: 5      # Money for the first prestige (0 = Money free)
    money-scale: 10
    money-power: 3.5    # lower = cheaper late game
    token-start: 2
    token-scale: 10
    token-power: 3
```
(The old `money-cost-gens` / `token-cost-ores` keys are ignored now.)

## /prestige costs
Shows:
- your Money and Tokens;
- the total cost of the **next 1 / 10 / 100 / 1,000 prestiges** (green if you can afford it, red if not);
- what one prestige costs at **P100, P1K, P10K, P50K and P100K**;
- how many times you can prestige right now.

`/prestige` still shows the next cost and points to `/prestige costs`.

## Prestige Shop: Reset All Points
`/pshop` has a **Reset All Points** button (bottom middle). It sets every upgrade back to level 0 and gives back **every point you spent**, for free.
Click once to arm it (it turns into TNT), then click again within 5 seconds to confirm.

## Test checklist
- [ ] `/prestige` at P0: the next prestige costs $5 and 2 Tokens
- [ ] `/prestige costs` shows the list
- [ ] `/pshop` → Reset All Points (click twice): levels go to 0, points come back
