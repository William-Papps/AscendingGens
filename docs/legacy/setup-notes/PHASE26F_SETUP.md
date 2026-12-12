# Phase 26F: Rings 2x stronger, zones spread evenly from Prestige 0 to 100,000

## Every ring is 2x stronger
| Zone | Unlocks at | A found ring rolls |
|---|---|---|
| 1 | Prestige 0 | +10% to +50% |
| 5 | 23,500 | +27.2% to +101% |
| 9 | 47,100 | +73.8% to +205% |
| 13 | 70,600 | +201% to +414% |
| 18 | **100,000** | **+700% to +1,000%** |

- **Rings players already have are doubled too.** A +400% ring becomes +800%, and a 2★ +225% ring becomes +450%. This happens once, the next time each player joins.
- **Fusing works the same:** 2 rings add together for +1 star, up to 5★.

## Zones unlock in even steps
The 18 zones now unlock about every **5,900 prestiges**, from 0 to **100,000** (it used to go up to 250,000):

0 · 5,900 · 11,800 · 17,600 · 23,500 · 29,400 · 35,300 · 41,200 · 47,100 · 52,900 · 58,800 · 64,700 · 70,600 · 76,500 · 82,400 · 88,200 · 94,100 · 100,000

**Lower zones:** players below 250k may now be in a lower zone than before (e.g. Prestige 6,000 was Zone 4 and is now Zone 2), but their rings still count for full value. Anyone at 100k or more has all 18 zones.

## Install
**Jar only:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart. The pack has not changed.

**Automatic file update:** `rings.yml` goes to version 5. It is replaced on startup, and your old file is kept as a backup.

## Test
1. **Zones:** run `/ringzones`. Zone 1 should show +10% to +50%, Zone 18 should show +700% to +1,000% at Prestige 100,000, and each zone should be about 5,900 prestiges after the last.
2. **Your rings:** run `/rings`. Every ring you had should show double its old boost.
3. **No second doubling:** rejoin. Your rings should *not* double again.
4. **New rings:** run `/abyss givering <you> money 1`. It should roll between +10% and +50%.
