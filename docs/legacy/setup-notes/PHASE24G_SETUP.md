# Phase 24G: Pickaxe Token enchants buffed

## What changed (enchants.yml version 14)
A Token enchant proc pays its **power × your ore's Token reward** (then your boosts). Token Greed had power 2, which is where the ~23 Tokens a proc came from.
- **Token Greed** now has power **870**, so the same proc pays about **10,000 Tokens**. That's about 435× more.
- **Each better Token enchant** pays **1.2×** the one before it, in prestige order:

| # | Enchant | Power |
|---|---|---|
| 1 | Token Greed | 870 |
| 2 | Token Magnet | 1,040 |
| 3 | Token Sense | 1,250 |
| 4 | Token Finder | 1,500 |
| 5 | Jackpot | 1,800 |
| 6 | Token Wisdom | 2,160 |
| 7 | Gem Vein | 2,600 |
| 8 | Token Vein | 3,120 |
| 9 | Token Hoarder | 3,740 |
| 10 | Treasure Hunter | 4,490 |
| 11 | Lucky Strike | 5,390 |
| 12 | Merchant's Eye | 6,460 |
| 13 | Token Scholar | 7,760 |
| 14 | Token Geyser | 9,310 |
| 15 | Token Enlightenment | 11,200 |
| 16 | Abyssal Greed | 13,400 |
| 17 | Gem Sense | 16,100 |
| 18 | Mega Jackpot | 19,300 |
| 19 | Sunken Treasure | 23,200 |
| 20 | Sunken Merchant | 27,800 |
| 21 | Token Tsunami | 33,400 |
| 22 | Deep Token Scholar | 40,000 |
| 23 | Leviathan's Greed | 48,000 |
| 24 | Poseidon's Fortune | 57,600 |

- **Unchanged:** proc chances, prices, prestige requirements, and the levels players own.
- **Also unchanged:** Explosion and Layer enchants (Explosive, Blast, Shockwave and the rest), the hoe, and the rod.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **enchants.yml:** it's replaced automatically because the version went up. Your old file is kept as a backup.
3. **Pack:** no change.

## Test
1. **Token Greed:** mine with Token Greed. A proc should pay about 10,000 Tokens where it used to pay 23.
2. **/enchants:** open it. The Token enchants' bonus numbers in the lore should be much higher, and go up 1.2× from one to the next.
