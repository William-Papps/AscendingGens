# Phase 26C: Equal ring chances, bigger zones, fusing adds rings together

## Every ring type is equally likely
- **Every zone, same odds:** each zone now gives EXP, Money, Token, Pearl and Shard rings at **20% each**. The old weighting, where later zones gave more Pearl and Shard rings, is gone.
- **Where to see it:** the Ring Zones menu says so, and each zone lists the chances.

## Zone ranges
Zone 1 still rolls **+5% to +25%**. The best zone now rolls **+350% to +500%**. The zones in between go up evenly:

| Zone | A found ring rolls |
|---|---|
| 1 | +5% to +25% |
| 5 | +13.6% to +50.6% |
| 9 | +36.9% to +102% |
| 13 | +100% to +207% |
| 18 | **+350% to +500%** |

High rolls are still rarer. Every unforged ring shows its roll out of 100.

## Fusing adds rings together
The Ring Forge now **fuses** 2-4 rings of the same type into one ring:
- **Boost:** all of their boosts **added together**.
- **Stars:** one more than the most-starred ring put in. **5★ is the max**, and a 5★ ring can't be fused again.
- **Zone:** the highest zone put in.
- **No more luck:** the old random star odds are gone. The forge shows exactly what you'll get before you click.

Examples:
- 35% + 65% → ★ **100%**
- ★ 100% + ★ 125% → ★★ **225%**
- two 400% Money rings → ★ **800%**

## No cap
The x5 cap on all rings together is **removed**, so rings on one reward simply add up. If you want a cap back, set `max-total` in rings.yml (e.g. `max-total: 9900` = x100).

## Old rings
Every ring players already have is converted when they join, and none get weaker:
- **Unforged rings** keep their roll inside the new, bigger zone range. For example, an old Zone 18 ring becomes +350% to +500%.
- **Forged rings** count as 2 rings per star (base × 2 per star), the way fusing works now.

## Admin
`/abyss givering <player> <type> <zone> [stars] [amount] [boost %]`
- Example: `/abyss givering Steve money 18 0 2 400` gives 2 Money rings at +400%.
- With no boost, it rolls one in the zone's range and doubles it for each star.

## Install
**Jar only:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart. The pack has not changed.

`rings.yml` (now version 4) is replaced on startup, and your old one is kept as a backup.

## Test
1. **Zones:** run `/ringzones`. Each zone should show 20% for every ring type, and Zone 18 should show +350% to +500%.
2. **Fusing:** run `/abyss givering <you> money 18 0 2 400`, open `/forge`, and put both rings in. It should show ★ **+800%**. Fuse them.
3. **Stars add up:** fuse two 1★ rings. You should get a 2★ ring with both boosts added. A 5★ ring shouldn't be accepted by the forge.
4. **No cap:** equip a few big Money rings. `/rings` and `/multi` should add them all up, with no MAX.
5. **Old rings:** your existing rings should be at least as strong as before.
