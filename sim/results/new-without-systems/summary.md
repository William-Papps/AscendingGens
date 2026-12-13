# Simulation: new-without-systems

Config: `src/main/resources` (new prestige curve). 10 seeds per archetype, median shown (min - max in brackets).

## Prestige at the end of each day

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Casual (1.5h/day, F2P) | 5 <sub>(5-6)</sub> | 16 <sub>(12-15)</sub> | 36 <sub>(24-40)</sub> | 89 <sub>(64-94)</sub> | 128 <sub>(110-154)</sub> | 167 <sub>(145-211)</sub> | 214 <sub>(199-271)</sub> | 271 <sub>(247-319)</sub> | 319 <sub>(291-368)</sub> | 367 <sub>(332-408)</sub> | 408 <sub>(373-450)</sub> | 452 <sub>(407-496)</sub> | 498 <sub>(441-546)</sub> | 544 <sub>(485-589)</sub> |
| Regular / active (4h + 4h AFK, F2P) | 44 | 284 <sub>(250-267)</sub> | 454 <sub>(406-428)</sub> | 740 <sub>(551-628)</sub> | 1.2K <sub>(854-1.12K)</sub> | 1.74K <sub>(1.32K-1.74K)</sub> | 2.29K <sub>(1.94K-2.36K)</sub> | 2.82K <sub>(2.57K-2.95K)</sub> | 3.34K <sub>(3.15K-3.52K)</sub> | 3.83K <sub>(3.68K-4K)</sub> | 4.38K <sub>(4.16K-4.55K)</sub> | 4.85K <sub>(4.67K-5.04K)</sub> | 5.55K <sub>(5.16K-6.12K)</sub> | 6.59K <sub>(6.17K-7.12K)</sub> |
| Competitive (8h + 10h AFK, F2P) | 280 <sub>(228-294)</sub> | 647 <sub>(672-800)</sub> | 1.88K <sub>(1.71K-1.96K)</sub> | 3.31K <sub>(2.87K-3.35K)</sub> | 4.58K <sub>(3.97K-4.56K)</sub> | 6.31K <sub>(4.99K-6.18K)</sub> | 8.45K <sub>(6.79K-8.38K)</sub> | 10.25K <sub>(8.72K-10.43K)</sub> | 12.87K <sub>(10.46K-13.3K)</sub> | 17.54K <sub>(13.26K-18.42K)</sub> | 22.54K <sub>(18.16K-24.47K)</sub> | 29K <sub>(24.01K-32.14K)</sub> | 35.23K <sub>(31.1K-40.45K)</sub> | 43.42K <sub>(38.13K-47.32K)</sub> |
| *Target: active* | 100 | 500 | 1.5K | 3K | 5K | 8K | 12K | 20K | 30K | 45K | 60K | 80K | 110K | 150K |
| *Target: competitive* | 500 | 2K | 5K | 12K | 25K | 50K | 85K | 125K | 190K | 280K | 400K | 550K | 750K | 1M |

## Spread across seeds (prestige; min / 25% / median / 75% / max)

| Archetype | Day 3 | Day 7 | Day 10 | Day 14 |
|---|---:|---:|---:|---:|
| casual | 21 / 25 / **33** / 39 / 47 | 197 / 203 / **218** / 242 / 284 | 332 / 342 / **367** / 387 / 408 | 485 / 503 / **544** / 563 / 589 |
| regular | 353 / 400 / **428** / 444 / 482 | 1.91K / 1.96K / **2.03K** / 2.29K / 2.36K | 3.52K / 3.62K / **3.71K** / 3.81K / 4K | 6.17K / 6.28K / **6.59K** / 6.67K / 7.12K |
| competitive | 1.71K / 1.84K / **1.96K** / 1.97K / 2.02K | 6.79K / 7.56K / **7.95K** / 8.38K / 8.7K | 13.26K / 14.96K / **16.01K** / 17.54K / 18.42K | 38.13K / 41.81K / **43.42K** / 45.47K / 47.32K |

## First session (median seed; play time, AFK time counts as play)

Prestige / purchases made / longest wait between two purchases so far.

| Archetype | 1 min | 5 min | 15 min | 30 min | 1 h | 3 h |
|---|---:|---:|---:|---:|---:|---:|
| casual | P0 / 8 / 30s | P0 / 16 / 60s | P3 / 53 / 60s | P3 / 119 / 60s | P5 / 218 / 2m | P16 / 518 / 5m |
| regular | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 60 / 60s | P4 / 130 / 60s | P4 / 281 / 60s | P20 / 627 / 5.5m |
| competitive | P0 / 7 / 30s | P0 / 15 / 90s | P4 / 60 / 90s | P4 / 147 / 90s | P5 / 299 / 90s | P21 / 691 / 5m |

## Prestiges per minute while online (median seed, average over the day)

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| casual | 0.06 | 0.12 | 0.22 | 0.59 | 0.43 | 0.43 | 0.52 | 0.63 | 0.53 | 0.53 | 0.46 | 0.49 | 0.51 | 0.51 |
| regular | 0.09 | 0.5 | 0.35 | 0.6 | 0.95 | 1.14 | 1.13 | 1.11 | 1.08 | 1.01 | 1.14 | 1 | 1.44 | 2.18 |
| competitive | 0.26 | 0.34 | 1.14 | 1.32 | 1.18 | 1.6 | 1.98 | 1.67 | 2.42 | 4.32 | 4.63 | 5.98 | 5.77 | 7.58 |

## Combined multipliers (median seed)

| Archetype | Day | Money | Tokens | XP | Pearls | Gens owned / slots | Best gen tier | Overclock | Enchant levels | Pet multi | Armor lv |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| casual | 1 | x2.89 | x3.68 | x1.32 | x2.83 | 24 / 24 | 7 | 0 | 227 | x1.2 | 3 |
| casual | 3 | x12.02 | x38.15 | x3.07 | x5.21 | 34 / 34 | 12 | 0 | 2,384 | x5.68 | 101 |
| casual | 7 | x381.76 | x1.38K | x48.52 | x70.28 | 57 / 58 | 28 | 0 | 3,850 | x9.12 | 894 |
| casual | 14 | x7.42K | x14.98K | x311.02 | x444.09 | 83 / 83 | 33 | 9 | 5,200 | x16.77 | 1,221 |
| regular | 1 | x18.96 | x77.02 | x6.98 | x7.33 | 36 / 36 | 17 | 0 | 2,662 | x8.32 | 171 |
| regular | 3 | x1.95K | x5.15K | x145.26 | x143.08 | 77 / 77 | 32 | 7 | 4,750 | x14.63 | 1,171 |
| regular | 7 | x908.75K | x435.74K | x2.93K | x3.29K | 160 / 160 | 41 | 25 | 5,900 | x36.97 | 1,667 |
| regular | 14 | x43.24M | x11.16M | x23K | x36.22K | 272 / 272 | 47 | 36 | 7,150 | x75.78 | 1,980 |
| competitive | 1 | x513.5 | x773.88 | x68.9 | x22.31 | 64 / 64 | 29 | 2 | 3,650 | x10.48 | 923 |
| competitive | 3 | x185.93K | x57.6K | x1.73K | x430.65 | 146 / 146 | 40 | 22 | 4,800 | x21.6 | 1,456 |
| competitive | 7 | x43.01M | x3.13M | x26.57K | x5.75K | 309 / 309 | 48 | 39 | 5,850 | x54.48 | 1,914 |
| competitive | 14 | x34.73B | x362.33M | x1M | x134.88K | 730 / 730 | 57 | 56 | 6,850 | x167.1 | 2,559 |

## Where prestige currencies came from (median seed; Money, Tokens and XP weighted equally)

| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |
|---|---:|---:|---:|---:|---:|
| casual | 31% | 39% | 0% | 30% | 0% |
| regular | 30% | 38% | 0% | 30% | 2% |
| competitive | 28% | 38% | 0% | 33% | 0% |

*Fishing pays Pearls (pets, island upgrades) and, with Sunken Chest, some Tokens. Money only comes from generators, so generators are always at least a third.

## Final multiplier breakdown, Tokens (median seed)

| Archetype | Prestige | Rank+Passes | Tools | Perk | Pets | Armor | Rings | Prestige Shop | Island | Temporary | Overclock | Ascension |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| casual | x6.44 | x1 | x3.41 | x1.54 | x16.77 | x2.03 | x3.34 | x1.25 | x1.45 | x2.15 | x1 | x1 |
| regular | x66.93 | x1 | x7.07 | x1.54 | x75.78 | x3.92 | x7.57 | x2.25 | x2.05 | x1.48 | x1 | x1 |
| competitive | x435.23 | x1 | x2.27 | x1.54 | x167.1 | x7.01 | x13.94 | x4.25 | x2.35 | x1.46 | x1 | x1 |

## Pacing: online time between meaningful moments (new ore / gen tier unlocked, or an upgrade worth +2% prestige rate)

| Archetype | Moments | Median gap | 90th percentile gap | Longest gap | Purchases |
|---|---:|---:|---:|---:|---:|
| casual | 101 | 5m | 31m | 2.3h | 1276 |
| regular | 153 | 10m | 2.4h | 9.2h | 2201 |
| competitive | 183 | 9m | 2.3h | 15.6h | 3585 |

## When systems run out (median seed, days)

- **casual**: nothing exhausted
- **regular**: nothing exhausted
- **competitive**: nothing exhausted

## Enchant levels at the end of the season (median seed)

| Enchant | Max | regular | competitive |
|---|---:|---:|---:|
| pickaxe Qi Gathering | 300 | 300 ★5 | 300 ★5 |
| pickaxe Thunder Palm | 300 | 300 ★5 | 300 ★5 |
| pickaxe Prospector | 400 | 400 ★5 | 400 |
| pickaxe Momentum | 10 | 10 | 10 |
| pickaxe Key Finder | 500 | 500 | 500 |
| pickaxe Golden Lotus | 250 | 250 ★5 | 250 ★5 |
| pickaxe Credit Finder | 500 | 500 | 0 |
| pickaxe Wind Slash | 200 | 200 ★5 | 200 ★5 |
| pickaxe Overcharge | 200 | 200 ★5 | 200 ★5 |
| pickaxe Chain Reaction | 200 | 200 ★4 | 200 ★5 |
| pickaxe Echo | 200 | 0 | 200 |
| pickaxe Treasure Hunter | 200 | 0 | 200 |
| pickaxe Demolition Expert | 300 | 0 | 0 |
| pickaxe Dragon's Descent | 100 | 0 | 0 |
| pickaxe Phantom Step | 150 | 150 ★5 | 150 ★5 |
| pickaxe Spirit Wolves | 200 | 200 ★2 | 200 ★5 |
| pickaxe Heavenly Tribulation | 200 | 0 | 200 ★4 |
| pickaxe Thousand Sword Formation | 250 | 0 | 0 |
| pickaxe Heaven's Judgment | 200 | 0 | 0 |
| pickaxe Void Devourer | 150 | 0 | 0 |
| pickaxe Creation and Destruction | 100 | 0 | 0 |
| hoe Green Thumb | 400 | 400 ★5 | 400 ★5 |
| hoe Token Seedling | 240 | 240 ★5 | 240 ★5 |
| hoe Sweep | 200 | 200 ★5 | 200 ★5 |
| hoe Momentum | 10 | 10 | 10 |
| hoe Spirit Bond | 200 | 200 ★5 | 0 |
| hoe Fertilizer | 200 | 200 ★5 | 200 ★5 |
| hoe Verdant Pulse | 200 | 200 ★5 | 0 |
| hoe Blood Moon | 100 | 100 ★5 | 100 ★5 |
| hoe Golden Harvest | 250 | 250 ★4 | 250 ★5 |
| hoe Bountiful | 200 | 0 | 200 ★5 |
| hoe Seed Pouch | 200 | 0 | 200 |
| hoe Combine Harvester | 200 | 0 | 0 |
| hoe Harvest Festival | 100 | 0 | 0 |
| hoe Spirit Touch | 150 | 150 ★5 | 150 ★5 |
| hoe Eternal Blossom | 200 | 200 ★3 | 200 ★5 |
| hoe Phoenix Rebirth | 200 | 0 | 0 |
| rod Lure | 40 | 40 | 40 |
| rod Pearl Greed | 300 | 300 ★5 | 300 |
| rod Double Hook | 200 | 200 ★5 | 200 |
| rod Still Water | 100 | 100 ★5 | 100 |
| rod Rune Attunement | 200 | 200 ★5 | 0 |
| rod Rare Bait | 200 | 200 | 200 |
| rod Spirit Catalyst | 200 | 0 | 0 |
| rod Feeding Frenzy | 200 | 200 ★5 | 200 |
| rod Net Cast | 200 | 200 ★4 | 200 |
| rod Sunken Chest | 200 | 0 | 0 |
| rod Pirate's Booty | 250 | 0 | 0 |
| rod Siren's Charm | 150 | 0 | 0 |
| rod Leviathan's Call | 100 | 0 | 0 |
| rod Moon Tide | 150 | 150 ★5 | 150 |
| rod Jade Fortune | 200 | 200 ★2 | 0 |

