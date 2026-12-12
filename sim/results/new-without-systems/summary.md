# Simulation: new-without-systems

Config: `src/main/resources` (new prestige curve). 10 seeds per archetype, median shown (min - max in brackets).

## Prestige at the end of each day

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Casual (1.5h/day, F2P) | 5 | 16 | 36 | 101 <sub>(77-82)</sub> | 149 <sub>(128-136)</sub> | 214 <sub>(168-198)</sub> | 269 <sub>(217-257)</sub> | 312 <sub>(263-308)</sub> | 363 <sub>(296-367)</sub> | 402 <sub>(336-412)</sub> | 443 <sub>(387-458)</sub> | 484 <sub>(424-503)</sub> | 529 <sub>(472-554)</sub> | 567 <sub>(515-601)</sub> |
| Regular / active (4h + 4h AFK, F2P) | 43 <sub>(39-54)</sub> | 279 <sub>(265-293)</sub> | 479 <sub>(443-451)</sub> | 794 | 1.37K | 1.89K | 2.44K | 2.98K <sub>(2.86K-2.94K)</sub> | 3.54K <sub>(3.39K-3.48K)</sub> | 4.07K <sub>(3.82K-4.06K)</sub> | 4.61K <sub>(4.32K-4.63K)</sub> | 5.1K <sub>(4.78K-5.26K)</sub> | 6.23K <sub>(5.38K-6.53K)</sub> | 7.17K <sub>(6.51K-7.59K)</sub> |
| Competitive (8h + 10h AFK, F2P) | 330 | 869 | 2.3K | 3.6K <sub>(3.27K-3.51K)</sub> | 4.69K <sub>(4.43K-4.72K)</sub> | 6.48K <sub>(5.99K-6.5K)</sub> | 8.69K <sub>(8K-8.82K)</sub> | 10.45K <sub>(9.72K-10.72K)</sub> | 13.18K <sub>(11.75K-13.94K)</sub> | 18.36K <sub>(16.2K-19.52K)</sub> | 24.15K <sub>(21.3K-26.63K)</sub> | 31.79K <sub>(27.7K-34.01K)</sub> | 39.6K <sub>(34.73K-41.94K)</sub> | 47.09K <sub>(42.67K-49.42K)</sub> |
| *Target: active* | 100 | 500 | 1.5K | 3K | 5K | 8K | 12K | 20K | 30K | 45K | 60K | 80K | 110K | 150K |
| *Target: competitive* | 500 | 2K | 5K | 12K | 25K | 50K | 85K | 125K | 190K | 280K | 400K | 550K | 750K | 1M |

## Spread across seeds (prestige; min / 25% / median / 75% / max)

| Archetype | Day 3 | Day 7 | Day 10 | Day 14 |
|---|---:|---:|---:|---:|
| casual | 21 / 25 / **32** / 33 / 45 | 204 / 217 / **252** / 269 / 275 | 336 / 372 / **391** / 402 / 412 | 515 / 534 / **567** / 590 / 601 |
| regular | 392 / 432 / **449** / 472 / 479 | 2.11K / 2.23K / **2.42K** / 2.44K / 2.6K | 3.69K / 3.85K / **4.02K** / 4.07K / 4.24K | 6.51K / 6.82K / **7.17K** / 7.39K / 7.59K |
| competitive | 1.95K / 2.03K / **2.08K** / 2.23K / 2.31K | 7.89K / 8.42K / **8.82K** / 8.97K / 9.1K | 16.2K / 17.77K / **19.13K** / 19.38K / 19.87K | 42.67K / 43.96K / **47.09K** / 47.88K / 49.42K |

## First session (median seed; play time, AFK time counts as play)

Prestige / purchases made / longest wait between two purchases so far.

| Archetype | 1 min | 5 min | 15 min | 30 min | 1 h | 3 h |
|---|---:|---:|---:|---:|---:|---:|
| casual | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 64 / 60s | P4 / 133 / 60s | P5 / 233 / 90s | P16 / 537 / 5m |
| regular | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 60 / 60s | P4 / 130 / 60s | P4 / 281 / 60s | P18 / 620 / 5m |
| competitive | P0 / 7 / 30s | P0 / 15 / 90s | P4 / 75 / 90s | P4 / 168 / 90s | P5 / 341 / 90s | P25 / 764 / 5m |

## Prestiges per minute while online (median seed, average over the day)

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| casual | 0.06 | 0.12 | 0.22 | 0.72 | 0.53 | 0.72 | 0.61 | 0.48 | 0.57 | 0.43 | 0.46 | 0.46 | 0.5 | 0.42 |
| regular | 0.09 | 0.49 | 0.42 | 0.66 | 1.2 | 1.09 | 1.14 | 1.12 | 1.17 | 1.1 | 1.13 | 1.02 | 2.36 | 1.96 |
| competitive | 0.31 | 0.5 | 1.32 | 1.21 | 1.01 | 1.66 | 2.04 | 1.63 | 2.53 | 4.79 | 5.36 | 7.08 | 7.24 | 6.93 |

## Combined multipliers (median seed)

| Archetype | Day | Money | Tokens | XP | Pearls | Gens owned / slots | Best gen tier | Overclock | Enchant levels | Pet multi | Armor lv |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| casual | 1 | x2.75 | x3.16 | x1.55 | x2.07 | 24 / 24 | 7 | 0 | 242 | x1.14 | 5 |
| casual | 3 | x29.39 | x84.33 | x4.96 | x10.57 | 33 / 34 | 13 | 0 | 2,610 | x5.68 | 82 |
| casual | 7 | x868.61 | x2.92K | x88.05 | x95.39 | 63 / 63 | 29 | 1 | 4,560 | x12.95 | 998 |
| casual | 14 | x11K | x19.15K | x266.3 | x329.84 | 85 / 85 | 33 | 9 | 6,710 | x19.94 | 1,249 |
| regular | 1 | x19.09 | x97.42 | x5.97 | x7.44 | 35 / 35 | 16 | 0 | 2,870 | x9.24 | 155 |
| regular | 3 | x3.04K | x8.59K | x213.47 | x181.57 | 79 / 79 | 32 | 8 | 5,760 | x16.27 | 1,164 |
| regular | 7 | x1.34M | x714.37K | x3.81K | x5.15K | 165 / 165 | 41 | 25 | 7,210 | x44.29 | 1,689 |
| regular | 14 | x78.3M | x22.72M | x30.18K | x51.7K | 284 / 284 | 47 | 37 | 8,460 | x87.51 | 2,003 |
| competitive | 1 | x952.22 | x1.53K | x117.31 | x45.82 | 68 / 68 | 30 | 4 | 4,060 | x9.08 | 966 |
| competitive | 3 | x654.04K | x163.12K | x3.11K | x791.55 | 161 / 161 | 41 | 25 | 5,210 | x26.2 | 1,517 |
| competitive | 7 | x89.16M | x5.25M | x37.48K | x7.39K | 313 / 313 | 48 | 39 | 6,260 | x63.24 | 1,928 |
| competitive | 14 | x53.42B | x618.14M | x1.34M | x179.75K | 763 / 763 | 58 | 57 | 7,260 | x170.88 | 2,581 |

## Where prestige currencies came from (median seed; Money, Tokens and XP weighted equally)

| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |
|---|---:|---:|---:|---:|---:|
| casual | 30% | 36% | 0% | 33% | 0% |
| regular | 31% | 36% | 0% | 33% | 1% |
| competitive | 28% | 39% | 0% | 33% | 0% |

*Fishing pays Pearls (pets, island upgrades) and, with Sunken Chest, some Tokens. Money only comes from generators, so generators are always at least a third.

## Final multiplier breakdown, Tokens (median seed)

| Archetype | Prestige | Rank+Passes | Tools | Perk | Pets | Armor | Rings | Prestige Shop | Island | Temporary | Overclock | Ascension |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| casual | x6.67 | x1 | x3.49 | x1.54 | x19.94 | x2.07 | x3.32 | x1.25 | x1.45 | x2.15 | x1 | x1 |
| regular | x72.75 | x1 | x7.4 | x1.54 | x87.51 | x4.01 | x9.16 | x2.25 | x2.2 | x1.72 | x1 | x1 |
| competitive | x471.88 | x1 | x2.37 | x1.54 | x170.88 | x7.17 | x15.75 | x4.28 | x2.35 | x1.85 | x1 | x1 |

## Pacing: online time between meaningful moments (new ore / gen tier unlocked, or an upgrade worth +2% prestige rate)

| Archetype | Moments | Median gap | 90th percentile gap | Longest gap | Purchases |
|---|---:|---:|---:|---:|---:|
| casual | 90 | 6m | 30m | 112m | 1156 |
| regular | 158 | 10m | 2.4h | 8.6h | 2220 |
| competitive | 175 | 8m | 3.7h | 16.7h | 3561 |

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
| pickaxe Spirit Wolves | 200 | 200 ★4 | 200 ★5 |
| pickaxe Heavenly Tribulation | 200 | 0 | 200 ★4 |
| pickaxe Thousand Sword Formation | 250 | 0 | 0 |
| pickaxe Heaven's Judgment | 200 | 0 | 0 |
| pickaxe Void Devourer | 150 | 0 | 0 |
| pickaxe Creation and Destruction | 100 | 0 | 0 |
| hoe Green Thumb | 400 | 400 ★5 | 400 ★5 |
| hoe Token Seedling | 240 | 240 ★5 | 240 ★5 |
| hoe Sweep | 200 | 200 ★5 | 200 ★5 |
| hoe Momentum | 10 | 10 | 10 |
| hoe Key Finder | 500 | 500 | 500 |
| hoe Fertilizer | 200 | 200 ★5 | 200 ★5 |
| hoe Credit Seed | 500 | 500 | 0 |
| hoe Blood Moon | 100 | 100 ★5 | 100 ★5 |
| hoe Golden Harvest | 250 | 250 ★4 | 250 ★5 |
| hoe Bountiful | 200 | 0 | 200 ★5 |
| hoe Seed Pouch | 200 | 0 | 200 |
| hoe Combine Harvester | 200 | 0 | 0 |
| hoe Harvest Festival | 100 | 0 | 0 |
| hoe Spirit Touch | 150 | 150 ★5 | 150 ★5 |
| hoe Eternal Blossom | 200 | 200 ★4 | 200 ★5 |
| hoe Phoenix Rebirth | 200 | 0 | 0 |
| rod Lure | 40 | 40 | 40 |
| rod Pearl Greed | 300 | 300 ★5 | 300 |
| rod Double Hook | 200 | 200 ★5 | 200 |
| rod Momentum | 10 | 10 | 10 |
| rod Key Finder | 500 | 500 | 0 |
| rod Rare Bait | 200 | 200 | 200 |
| rod Credit Pearl | 500 | 500 | 0 |
| rod Feeding Frenzy | 200 | 200 ★5 | 200 |
| rod Net Cast | 200 | 200 ★4 | 200 |
| rod Sunken Chest | 200 | 0 | 0 |
| rod Pirate's Booty | 250 | 0 | 0 |
| rod Siren Song | 150 | 0 | 0 |
| rod Leviathan's Call | 100 | 0 | 0 |
| rod Moon Tide | 150 | 150 ★5 | 150 |
| rod Jade Fortune | 200 | 200 ★4 | 0 |

