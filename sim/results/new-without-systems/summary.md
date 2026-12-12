# Simulation: new-without-systems

Config: `src/main/resources` (new prestige curve). 3 seeds per archetype, median shown (min - max in brackets).

## Prestige at the end of each day

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Regular / active (4h + 4h AFK, F2P) | 13 <sub>(32-47)</sub> | 109 <sub>(139-145)</sub> | 210 <sub>(275-287)</sub> | 350 <sub>(380-396)</sub> | 452 <sub>(465-489)</sub> | 580 <sub>(582-630)</sub> | 1.04K <sub>(1K-1.09K)</sub> | 1.44K <sub>(1.39K-1.54K)</sub> | 1.82K <sub>(1.72K-1.96K)</sub> | 2.12K <sub>(2.04K-2.39K)</sub> | 2.55K <sub>(2.42K-2.76K)</sub> | 2.95K <sub>(2.76K-3.2K)</sub> | 3.35K <sub>(3.17K-3.56K)</sub> | 3.68K <sub>(3.51K-3.88K)</sub> |
| Competitive (8h + 10h AFK, F2P) | 215 <sub>(144-181)</sub> | 485 <sub>(427-466)</sub> | 1.23K <sub>(903-1.25K)</sub> | 2.11K <sub>(1.93K-2.2K)</sub> | 2.96K <sub>(2.75K-3.13K)</sub> | 3.78K <sub>(3.54K-3.88K)</sub> | 4.56K <sub>(4.24K-4.68K)</sub> | 5.51K <sub>(4.84K-5.81K)</sub> | 7.12K <sub>(6.28K-7.49K)</sub> | 8.85K <sub>(8.08K-9.11K)</sub> | 10.2K <sub>(9.46K-10.46K)</sub> | 11.57K <sub>(10.84K-11.97K)</sub> | 22.15K <sub>(13.55K-28.37K)</sub> | 37.99K <sub>(30.15K-43.4K)</sub> |
| *Target: active* | 100 | 500 | 1.5K | 3K | 5K | 8K | 12K | 20K | 30K | 45K | 60K | 80K | 110K | 150K |
| *Target: competitive* | 500 | 2K | 5K | 12K | 25K | 50K | 85K | 125K | 190K | 280K | 400K | 550K | 750K | 1M |

## Prestiges per minute while online (median seed, average over the day)

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| regular | 0.03 | 0.2 | 0.21 | 0.29 | 0.21 | 0.27 | 0.95 | 0.84 | 0.79 | 0.62 | 0.9 | 0.84 | 0.82 | 0.69 |
| competitive | 0.2 | 0.25 | 0.69 | 0.81 | 0.79 | 0.76 | 0.72 | 0.88 | 1.49 | 1.6 | 1.25 | 1.27 | 9.79 | 14.67 |

## Combined multipliers (median seed)

| Archetype | Day | Money | Tokens | XP | Pearls | Gens owned / slots | Best gen tier | Overclock | Enchant levels | Pet multi | Armor lv |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| regular | 1 | x8.4 | x19.6 | x1.91 | x4.77 | 28 / 28 | 12 | 0 | 1,154 | x4.93 | 54 |
| regular | 3 | x551.11 | x1.52K | x58.38 | x71.51 | 57 / 57 | 28 | 0 | 4,560 | x13.73 | 1,031 |
| regular | 7 | x76.96K | x63.69K | x883.66 | x998.85 | 111 / 111 | 36 | 16 | 7,210 | x25.35 | 1,469 |
| regular | 14 | x9.11M | x3.8M | x10.41K | x14.22K | 202 / 202 | 43 | 30 | 7,210 | x62.99 | 1,913 |
| competitive | 1 | x529.52 | x1.14K | x68.99 | x22.87 | 58 / 58 | 28 | 0 | 4,060 | x10.42 | 929 |
| competitive | 3 | x74.29K | x35.64K | x939.51 | x275.89 | 120 / 120 | 37 | 18 | 5,210 | x21.61 | 1,412 |
| competitive | 7 | x8.9M | x1.21M | x12.68K | x3.17K | 225 / 225 | 45 | 32 | 5,210 | x46.75 | 1,869 |
| competitive | 14 | x30.93B | x392.55M | x882.68K | x124.14K | 680 / 680 | 57 | 55 | 7,260 | x163.32 | 2,648 |

## Where prestige currencies came from (median seed; Money, Tokens and XP weighted equally)

| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |
|---|---:|---:|---:|---:|---:|
| regular | 30% | 36% | 0% | 33% | 1% |
| competitive | 15% | 51% | 0% | 33% | 1% |

*Fishing pays Pearls (pets, island upgrades) and, with Sunken Chest, some Tokens. Money only comes from generators, so generators are always at least a third.

## Final multiplier breakdown, Tokens (median seed)

| Archetype | Prestige | Rank+Passes | Tools | Perk | Pets | Armor | Rings | Prestige Shop | Island | Temporary | Overclock | Ascension |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| regular | x37.78 | x1 | x6.17 | x1.54 | x62.99 | x3.68 | x6.88 | x1.9 | x2.05 | x1.7 | x1 | x1 |
| competitive | x380.88 | x1 | x2.27 | x1.54 | x163.32 | x7.69 | x13.72 | x4 | x2.35 | x1.82 | x1 | x1 |

## Pacing: online time between meaningful moments (new ore / gen tier unlocked, or an upgrade worth +2% prestige rate)

| Archetype | Moments | Median gap | 90th percentile gap | Longest gap | Purchases |
|---|---:|---:|---:|---:|---:|
| regular | 129 | 10m | 2.1h | 11.0h | 1549 |
| competitive | 147 | 8m | 4.9h | 17.4h | 2205 |

## When systems run out (median seed, days)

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
| pickaxe Chain Reaction | 200 | 0 | 200 ★5 |
| pickaxe Echo | 200 | 0 | 200 |
| pickaxe Treasure Hunter | 200 | 0 | 200 |
| pickaxe Demolition Expert | 300 | 0 | 0 |
| pickaxe Dragon's Descent | 100 | 0 | 0 |
| pickaxe Phantom Step | 150 | 150 ★5 | 150 ★5 |
| pickaxe Spirit Wolves | 200 | 0 | 200 ★5 |
| pickaxe Heavenly Tribulation | 200 | 0 | 200 ★5 |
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
| hoe Golden Harvest | 250 | 0 | 250 ★5 |
| hoe Bountiful | 200 | 0 | 200 ★5 |
| hoe Seed Pouch | 200 | 0 | 200 |
| hoe Combine Harvester | 200 | 0 | 0 |
| hoe Harvest Festival | 100 | 0 | 0 |
| hoe Spirit Touch | 150 | 150 ★5 | 150 ★5 |
| hoe Eternal Blossom | 200 | 0 | 200 ★5 |
| hoe Phoenix Rebirth | 200 | 0 | 0 |
| rod Lure | 40 | 40 | 40 |
| rod Pearl Greed | 300 | 300 ★5 | 300 |
| rod Double Hook | 200 | 200 ★5 | 200 |
| rod Momentum | 10 | 10 | 10 |
| rod Key Finder | 500 | 500 | 0 |
| rod Rare Bait | 200 | 200 | 200 |
| rod Credit Pearl | 500 | 500 | 0 |
| rod Feeding Frenzy | 200 | 200 ★5 | 200 |
| rod Net Cast | 200 | 0 | 200 |
| rod Sunken Chest | 200 | 0 | 0 |
| rod Pirate's Booty | 250 | 0 | 0 |
| rod Siren Song | 150 | 0 | 0 |
| rod Leviathan's Call | 100 | 0 | 0 |
| rod Moon Tide | 150 | 150 ★5 | 150 |
| rod Jade Fortune | 200 | 0 | 0 |

