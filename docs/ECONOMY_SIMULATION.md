# Economy Simulation

A reproducible 14-day simulation of the Abyssal Gens economy, used to find the problems in the original economy and to
tune the new one. **Nothing in the results is hard-coded**: the simulator reads the real configs, uses the plugin's own
economy formulas, and every number below is printed by `gradlew simulate`. The only fitted values are the ten segment
powers of the prestige cost curve (§4).

## 1. Reproduce

```
gradlew simulate                                                         # new economy  -> sim/results/new/summary.md
gradlew simulate --args="--config sim/baseline-config --label baseline --seeds 3 --sensitivity"   # original economy
gradlew simulate --args="--seeds 3 --label new --sensitivity"           # what this document shows
gradlew simulate --args="fit"        # re-fit gameplay.yml prestige.curve.powers (about 25 minutes)
gradlew simulate --args="catalog"    # enchant + prestige cost tables (sim/results/catalog.md)
gradlew simulate --args="respread"   # regenerate the unlock ladders in the yml files from Respread.java
gradlew test                         # includes a seeded 2-day simulation smoke test on the shipped configs
```

Options: `--config DIR --label NAME --out DIR --seeds N --days D --only id,id --sensitivity --no-ascension`. Seeds are 1000, 1001,
1002 …; the same seed always gives the same result (unit-tested). Outputs: `summary.md` and one hourly CSV per
archetype (median seed) with prestige, balances, multipliers, generators, slots, Overclock, enchant / tool / pet /
armor / ring progress, prestiges per minute and income per activity.

## 2. How it works (`sim/src/com/abyssalgens/sim`)

* **Same inputs.** `Cfg` loads `gameplay, config, selectors, enchants, generators, tools, pets, armor, rings,
  prestigeshop, store` with Bukkit's `YamlConfiguration` (the parser the plugin uses).
* **Same formulas.** Prestige costs, bulk prestige and slots come from `com.abyssalgens.economy` (`CurveConfig`,
  `PrestigeCurve`, `CostCurve`, `GenEconomy`) — the classes `Leveling` uses at runtime. Enchant chance caps,
  proc-boost caps, blast sizes, chain lengths, uptimes, charge meters and jackpot pity use `EnchantMath` and
  `Milestone`, shared with `RewardEngine` and the enchant menu. Fish luck uses `FishMath`. The original economy is
  simulated with `LegacyPrestige`, a line-by-line copy of the old `Leveling` formulas.
* **Expected value per action.** `Model.action` mirrors `RewardEngine.reward`: base unit x (1 + destruction units +
  jackpot units) + bonus procs, x BOOST x every global multiplier x Momentum x temporary effects (Overcharge uptime,
  charge-event uptime), with proc boosts, the cap, amplifiers, echo, XP scale and discovery handled as in the plugin.
  Rare events are expected values; Overcharge / charge uptimes use the closed forms in `EnchantMath`.
* **Randomness (seeded).** Ring drops and rolls, pet hatches (sampled individually until hatches get large, then
  expected counts) and the inefficient player's random purchases use the run's seed. The "lucky" archetype triples
  rare-event odds (rings, Huge pets, jackpots).
* **Time.** 30-second steps for 14 days. Each day has one active block, one AFK block (at an AFK pad or auto-fishing),
  and offline time (generators stop: `offline-generation: false`). Active players mine/farm at a fixed actions/s and
  fish a fixed share of each hour; AFK pads run at `1 + 0.5 x AFK level` actions/s (premium: level 10).
* **Decisions.** Every 5 simulated minutes the player (1) spends Pearls (island nodes and Pet Power when ≤30% of the
  balance, then hatches the best unlocked egg, forges 5 → 1 and equips the best pets), Shards (armor) and Prestige
  Points (cheapest Prestige Shop level); (2) gives fixed small Token budgets to enchants whose payout only reaches
  prestige indirectly (rod, Shard, Key and discovery enchants); (3) evaluates every Money and Token purchase
  (generators, generator upgrades, tools, Overclock, enchant levels, enchant prestige) by **payback time**: the
  prestige-weighted value of the extra income vs the prestige value of the currency spent, with each currency weighted
  by how much it is holding prestige back. It buys the best one while its payback is below the archetype's threshold
  (repeat up to 30 times), then (4) auto-prestiges with everything left (bulk, as the plugin does). Activities are
  split between mining and farming by solving which mix of Tokens and XP reaches the next prestiges fastest
  (bounded to 25-75%).
* **Recording.** Hourly snapshots; "meaningful moments" = a new ore or generator tier unlocked, or a purchase that
  raises the estimated prestige rate by ≥2%; "exhausted" = a system has nothing left to buy or unlock.

## 3. Archetypes

| Id | Active h/day | AFK h/day | Actions/s | Payback threshold | Fishing share | Paid | Notes |
|---|---:|---:|---:|---:|---:|---|---|
| casual | 1.5 | 0 | 6 | 2 h | 10% | no | 75% optimal choices |
| regular ("active player" target) | 4 | 4 | 8 | 6 h | 12% | no | 90% optimal |
| competitive ("competitive" target) | 8 | 10 | 10 | 12 h | 12% | no | optimal |
| optimized | 12 | 11 | 12 | 24 h | 12% | no | optimal |
| passive / AFK | 0.5 | 16 | 6 | 6 h | 10% | no | |
| premium | 4 | 4 | 8 | 6 h | 12% | **all** | top rank, every gamepass, AFK pads 10/10, +11 pet slots, ring slot, best perk tier, 15% booster uptime, abilities |
| competitive_premium | 8 | 10 | 10 | 12 h | 12% | **all** | as above |
| lucky | 4 | 4 | 8 | 6 h | 12% | no | rare events x3 |
| inefficient | 4 | 4 | 8 | 30 min | 25% | no | half of all purchases random |

Assumptions shared by all: perk (F2P Rare I: +54% Money/Tokens, +21% proc chance; paid Epic IV: +196%, +79%),
server-wide boosters x2.5 for 5% of the time (15% for paid), crate potions from Key Finder rates, one bought pet slot
for F2P (milestone Credits), no tool Ascend, no team (solo island), Pearl hotspot presence 50%.

## 3b. AscendingGens systems (Phase 2-4)

`sim/src/com/abyssalgens/sim/Ascension.java` (configs in `AscCfg`) simulates every system that changes income, with
the plugin's own pure classes: `RealmLadder` (feature unlocks), `RuneMath`, `DaoMath`, `MutationCore`,
`CollectionCore`, `ConstellationCore`. Bonuses combine like the `ModifierEngine`: additive inside a group, the group
capped, groups multiplied; the result multiplies the matching reward in `Model.global`, the per-tool stats
(`mining`, `farming`, `fishing`) and `afk_rewards` multiply the action like `RewardEngine`, `proc_chance` scales the
proc factor (still under the proc-boost cap), `generator_value`, mutations and the Jade Qilin scale generator money.
It has its own random stream, so `--no-ascension` reproduces the rest of a run exactly.

| System | Modelled as | Approximation |
|---|---|---|
| Realms | realm from prestige; each system starts at its realm | |
| Spiritual Runes | energy per action (AFK share, `rune_energy`), bank cap, auto-roll 1/s, "roll all" every 5 min; rarity probabilities of `RuneMath.rarity` with luck (`rune_luck`, upgrades), family weights and unlocks, stars from copies, mastery; upgrades bought with 3% of the Token balance per cycle, cheapest first | expected copies per family x rarity rounded at random; pity not modelled |
| Dao Mastery | XP per action (mining, farming), per proc, per collector sale (log10 of the sale), per rune found, per generator level bought | generator XP from the growth of (amount x tier) |
| Generator Mutations | one stack per generator tier, rolled once per production cycle like the plugin (`mutation_chance` scales the stack size), instability, collection bonus | upgrading moves generators to another tier's stack (the plugin keeps the mutation on an upgraded stack), so mutations are slightly undervalued |
| Spirit Essence | finds per action (`essence_find`), tribulations, Mythic+ runes, Collection Log milestones, the Void Spirit | expected values |
| Bloodlines, Companions | obtained with essence (cheapest first), mastery XP per action for active entries | active entries chosen hourly by the estimated prestige rate (indirect stats as tie-breakers) |
| Companion abilities | Phoenix burst (share of action rewards), Spirit Serpent strike (active only, share / N of the biggest reward), Jade Qilin (share of generator sales), Void Spirit finds | expected values |
| Divine Artefacts | rare drops from active actions (x luck for the lucky archetype), duplicates refine; Lotus of Eternity averaged over its cooldown while active; Mirror of Souls as an extra Echo (<= 50%) | |
| Constellations | star points from prestige, spent greedily by estimated value | |
| Collection Log | score from distinct runes, mutations, collection entries, techniques owned; milestone rewards and stat bonuses | a technique counts as evolved once its enchant is owned |
| Tribulation blessing | the plugin's bonus for 120 s after each tribulation realm | |

Not modelled: multiplayer witness blessings (needs a second player), the technique mastery stages (visual only).

## 4. Fitting the prestige curve

`Fit.java` runs coordinate descent on the ten segment powers of `prestige.curve.powers`, scoring the squared
log10 error of the **regular** player against the "active player" table and the **competitive** player against the
"competitive player" table at the end of each day, plus a smoothness penalty (0.6 x squared difference between
neighbouring segments). Start 9.61 → final 2.51 (`sim/results/fit.log`), powers
`[4.35, 3.89, 3.70, 3.39, 3.33, 3.80, 4.11, 4.29, 4.33, 4.33]` with Money one power steeper. Nothing else was fitted:
the remaining archetypes, the sensitivity runs and every other number are ordinary simulations of that config.

**Re-fit with the Phase 2-4 systems (2026-12-13).** After the simulator gained the AscendingGens systems (§3b) and
they were retuned (see `ECONOMY_CHANGELOG.md`), the curve was re-fitted from the previous powers: score 39.1 (the old
powers with the new systems) → 3.98 (`sim/results/fit-asc.log`) → 3.83 with finer steps (`fit-asc2.log`,
`gradlew simulate --args="fit src/main/resources <powers> 0.25,0.12,0.06"`). Shipped powers:
`[4.85, 4.14, 3.95, 3.39, 3.89, 3.98, 4.11, 4.11, 4.15, 4.15]`.

Before the fit, the redesign went through these measured iterations (all in this branch's history of `sim/`):
1. power-curve unlock spacing + plain power cost → run-away to P4e8 (unlock density grows every decade);
2. geometric unlock spacing + logarithmic Overclock cap → stable, but tools/armor maxed by day 2-4 and paid players
   10x ahead → tools 1e42, armor 1.0062, store ADD, pet slot weights;
3. Treasure Hunter / Seed Pouch made pets/armor explode at P20K → cut to 60 / 15;
4. knot-by-knot calibration over-corrected (walls then run-aways) → whole-season fit with smoothness.

## 5. Results — prestige at the end of each day (median of 3 seeds)

### New economy (2026-12-13: Phase 2-4 systems, repriced enchants, onboarding ramp, re-fitted curve; median of 10 seeds)

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Casual (1.5h/day, F2P) | 6 | 15 | 46 | 111 | 177 | 275 | 367 | 444 | 546 | 697 | 951 | 1.23K | 1.48K | 1.83K |
| Regular / active (4h + 4h AFK, F2P) | 59 | 405 | 992 | 2.08K | 3.51K | 5.26K | 9.36K | 15.95K | 26.53K | 37.09K | 49.66K | 62.29K | 76.04K | 87.97K |
| Competitive (8h + 10h AFK, F2P) | 397 | 2.89K | 7.16K | 18.7K | 44.69K | 83K | 141.22K | 205.91K | 263.96K | 320.53K | 382.56K | 443.77K | 894.77K | 1.25M |
| Highly optimized (12h + 11h AFK, F2P) | 1.43K | 13.16K | 70.37K | 170.82K | 294.96K | 423.01K | 1.2M | 1.72M | 2.12M | 2.45M | 2.71M | 2.94M | 3.15M | 3.36M |
| Passive / AFK (0.5h + 16h AFK, F2P) | 13 | 60 | 132 | 217 | 306 | 395 | 473 | 548 | 631 | 770 | 922 | 1.06K | 1.21K | 1.36K |
| Premium (regular hours, every paid boost) | 1.27K | 6.57K | 28.43K | 59.7K | 102.56K | 193.49K | 303.45K | 422.38K | 977.07K | 1.43M | 1.76M | 2.05M | 2.31M | 2.53M |
| Competitive + every paid boost | 9.11K | 84.07K | 276.48K | 976.15K | 1.93M | 2.61M | 3.08M | 3.5M | 3.87M | 4.29M | 4.66M | 4.98M | 5.27M | 5.54M |
| Exceptionally lucky regular | 167 | 802 | 3.19K | 6.3K | 18.67K | 40.42K | 63.37K | 91.71K | 129.47K | 164.04K | 203.15K | 236.62K | 273.5K | 307.56K |
| Inefficient regular (poor purchases) | 80 | 400 | 1.11K | 2.41K | 3.89K | 5.86K | 9.4K | 14.63K | 23.3K | 32.76K | 41.94K | 52.15K | 62.35K | 73.61K |
| Regular who misses days 5-8 | 57 | 399 | 1.14K | 2.56K | 2.56K | 2.56K | 2.56K | 2.56K | 3.81K | 5.27K | 8.82K | 13.46K | 24.49K | 37.28K |
| Regular who ignores the optional systems | 55 | 385 | 956 | 1.97K | 2.92K | 3.85K | 4.89K | 6.9K | 9.56K | 13.01K | 19.82K | 26.85K | 34.05K | 42.15K |
| *Without the Phase 2-4 systems:* Casual (1.5h/day, F2P) | 5 | 16 | 36 | 101 | 149 | 214 | 269 | 312 | 363 | 402 | 443 | 484 | 529 | 567 |
| *Without the Phase 2-4 systems:* Regular / active (4h + 4h AFK, F2P) | 43 | 279 | 479 | 794 | 1.37K | 1.89K | 2.44K | 2.98K | 3.54K | 4.07K | 4.61K | 5.1K | 6.23K | 7.17K |
| *Without the Phase 2-4 systems:* Competitive (8h + 10h AFK, F2P) | 330 | 869 | 2.3K | 3.6K | 4.69K | 6.48K | 8.69K | 10.45K | 13.18K | 18.36K | 24.15K | 31.79K | 39.6K | 47.09K |
| *Target: active* | 100 | 500 | 1.5K | 3K | 5K | 8K | 12K | 20K | 30K | 45K | 60K | 80K | 110K | 150K |
| *Target: competitive* | 500 | 2K | 5K | 12K | 25K | 50K | 85K | 125K | 190K | 280K | 400K | 550K | 750K | 1M |

Spread across the 10 seeds (min / 25% / median / 75% / max):

| Archetype | Day 3 | Day 7 | Day 10 | Day 14 |
|---|---:|---:|---:|---:|
| casual | 20 / 26 / **39** / 41 / 46 | 285 / 303 / **354** / 382 / 401 | 509 / 558 / **697** / 758 / 900 | 1.17K / 1.58K / **1.83K** / 2.05K / 2.56K |
| regular | 590 / 889 / **1.14K** / 1.25K / 1.35K | 6.64K / 8.52K / **9.93K** / 11.2K / 13.63K | 27.58K / 32.34K / **37.28K** / 43.31K / 47.59K | 72.81K / 81.73K / **87.97K** / 100.26K / 106.01K |
| competitive | 7.16K / 9.49K / **10.24K** / 10.79K / 12.64K | 133.82K / 141.57K / **153.39K** / 162.88K / 167.47K | 302.67K / 307.81K / **333.71K** / 350.81K / 359.5K | 1.05M / 1.23M / **1.25M** / 1.35M / 1.4M |
| optimized | 69.05K / 71.94K / **73.09K** / 77.35K / 86.49K | 837.25K / 997.08K / **1.15M** / 1.24M / 1.32M | 2.34M / 2.35M / **2.41M** / 2.48M / 2.51M | 3.28M / 3.31M / **3.36M** / 3.4M / 3.43M |
| passive | 110 / 117 / **123** / 132 / 144 | 387 / 416 / **461** / 493 / 511 | 627 / 650 / **765** / 812 / 901 | 1.14K / 1.31K / **1.36K** / 1.42K / 1.56K |
| premium | 23.43K / 28.43K / **32.25K** / 34.69K / 44.63K | 291.4K / 315.17K / **325.8K** / 367.9K / 385.19K | 1.34M / 1.36M / **1.44M** / 1.59M / 1.65M | 2.45M / 2.47M / **2.53M** / 2.56M / 2.64M |
| competitive_premium | 261.68K / 282.2K / **315.12K** / 345.71K / 366.01K | 3.04M / 3.06M / **3.11M** / 3.17M / 3.22M | 4.19M / 4.24M / **4.29M** / 4.39M / 4.42M | 5.45M / 5.45M / **5.54M** / 5.57M / 5.63M |
| lucky | 2.43K / 2.6K / **2.71K** / 2.98K / 3.21K | 54.85K / 59.78K / **63.04K** / 68.47K / 70.28K | 141.34K / 147.54K / **164.04K** / 166.27K / 173.16K | 294.39K / 299.89K / **307.56K** / 318.69K / 324.07K |
| inefficient | 546 / 578 / **707** / 840 / 1.11K | 4.47K / 6.88K / **7.71K** / 8.12K / 9.4K | 12.97K / 26.08K / **27.78K** / 30.03K / 33.56K | 57.46K / 64.89K / **73.61K** / 74.75K / 84.45K |
| returning | 590 / 889 / **1.14K** / 1.25K / 1.35K | 1.49K / 1.96K / **2.56K** / 2.83K / 3.23K | 4.42K / 4.82K / **6.51K** / 7.62K / 9.04K | 27.58K / 32.34K / **37.28K** / 43.31K / 47.59K |
| unoptimized | 592 / 611 / **698** / 869 / 1.03K | 4.28K / 4.46K / **4.86K** / 5.36K / 6.67K | 10.34K / 10.58K / **13.01K** / 16.5K / 19.62K | 32.42K / 33.76K / **42.15K** / 47.75K / 50.77K |

First session (median seed; prestige / purchases / longest wait between purchases):

Prestige / purchases made / longest wait between two purchases so far.

| Archetype | 1 min | 5 min | 15 min | 30 min | 1 h | 3 h |
|---|---:|---:|---:|---:|---:|---:|
| casual | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 51 / 60s | P4 / 123 / 60s | P5 / 215 / 2m | P15 / 513 / 5m |
| regular | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 64 / 60s | P3 / 151 / 60s | P4 / 315 / 60s | P21 / 704 / 5.5m |
| competitive | P0 / 7 / 30s | P0 / 15 / 90s | P4 / 44 / 90s | P4 / 131 / 90s | P5 / 282 / 90s | P26 / 713 / 5.5m |
| optimized | P0 / 7 / 30s | P0 / 15 / 90s | P4 / 38 / 90s | P4 / 117 / 90s | P6 / 262 / 90s | P21 / 665 / 5.5m |
| passive | P0 / 7 / 30s | P0 / 15 / 60s | P3 / 44 / 60s | P5 / 80 / 60s | P5 / 125 / 2m | P6 / 212 / 14m |
| premium | P0 / 11 / 30s | P0 / 38 / 30s | P8 / 171 / 90s | P17 / 465 / 90s | P98 / 839 / 90s | P569 / 1173 / 7m |
| competitive_premium | P0 / 12 / 30s | P0 / 39 / 30s | P11 / 187 / 2m | P23 / 481 / 2m | P117 / 825 / 2m | P737 / 1186 / 7m |
| lucky | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 59 / 60s | P4 / 146 / 60s | P7 / 333 / 60s | P56 / 804 / 5.5m |
| inefficient | P0 / 9 / 30s | P0 / 20 / 60s | P0 / 37 / 60s | P5 / 101 / 60s | P6 / 215 / 60s | P22 / 535 / 5m |
| returning | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 56 / 60s | P3 / 135 / 90s | P4 / 295 / 90s | P21 / 696 / 5.5m |
| unoptimized | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 56 / 60s | P3 / 135 / 90s | P4 / 295 / 90s | P20 / 694 / 5.5m |

Reading it:
* **Regular** follows the target shape now (no plateau then jump): day 7 9.4K (12K), day 10 37K (45K), day 14 88K
  (150K, 0.6x). Seeds spread +-20%.
* **Competitive** is 1.5-1.8x ahead on days 4-8 and on target from day 10 (1.25M at day 14).
* **Casual** 1.8K (was 0.6K), **passive** 1.4K: short-session and AFK players progress at a reasonable pace per hour.
* **Optional systems** (unoptimized player: auto-roll and milestone claims only) reach 48% of a regular player; without
  the Phase 2-4 systems at all a regular player would reach 7.2K. The systems are core progression, but ignoring
  their decisions is not crippling.
* **A 4-day break** (returning) leaves the player at 42% of a regular player at day 14 (nothing accrues offline).
* **Paid boosts:** premium at regular hours reaches 2.5M (29x the F2P regular). This conflicts with the roadmap's
  "no paid competitive advantages" rule; see the readiness report.
* **First session:** the first prestige comes between minute 5 and 15, a purchase at least every 90 s in the first hour.

### Original economy (baseline)

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Casual (1.5h/day, F2P) | 27 | 39 | 54 | 109  | 152  | 188  | 222  | 257  | 292  | 326  | 358  | 388  | 415  | 442  |
| Regular / active (4h + 4h AFK, F2P) | 105  | 283  | 441  | 555  | 649  | 736  | 820  | 901  | 977  | 1.04K  | 1.12K  | 1.19K  | 1.25K  | 1.33K  |
| Competitive (8h + 10h AFK, F2P) | 310  | 639  | 830  | 1K  | 1.15K  | 1.29K  | 1.44K  | 1.59K  | 1.72K  | 1.85K  | 1.99K  | 2.12K  | 2.24K  | 2.35K  |
| Highly optimized (12h + 11h AFK, F2P) | 471  | 837  | 1.13K  | 1.42K  | 1.67K  | 1.91K  | 2.13K  | 2.35K  | 2.56K  | 2.79K  | 3.05K  | 3.29K  | 3.59K  | 3.95K  |
| Passive / AFK (0.5h + 16h AFK, F2P) | 93  | 226  | 329  | 400  | 460  | 513  | 561  | 610  | 657  | 702  | 747  | 790  | 829  | 870  |
| Premium (regular hours, every paid boost) | 630 | 1.13K | 1.74K | 2.27K | 2.69K | 3.27K | 4.04K | 5.04K | 6.33K  | 7.95K  | 11.65K  | 17.42K  | 20.78K  | 23.18K  |
| Competitive + every paid boost | 1.57K  | 2.84K  | 4.74K  | 9.54K  | 21.73K  | 26.66K  | 30.06K  | 32.62K  | 34.7K  | 36.5K  | 38.09K  | 39.52K  | 40.8K  | 41.99K  |
| Exceptionally lucky regular | 177  | 393  | 538  | 643  | 742  | 832  | 923  | 1K  | 1.08K  | 1.16K  | 1.23K  | 1.31K  | 1.38K  | 1.46K  |
| Inefficient regular (poor purchases) | 115  | 283 | 422 | 527  | 609  | 683  | 752  | 818  | 883  | 953  | 1.01K  | 1.07K  | 1.13K  | 1.19K  |
| *Target: active* | 100 | 500 | 1.5K | 3K | 5K | 8K | 12K | 20K | 30K | 45K | 60K | 80K | 110K | 150K |
| *Target: competitive* | 500 | 2K | 5K | 12K | 25K | 50K | 85K | 125K | 190K | 280K | 400K | 550K | 750K | 1M |
| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |

Reading it:
* **The opening is slower for normal players** (casual D1 27 → 5, regular D1 105 → 62; competitive equal at 310)
  while strong players are faster in raw count (optimized D1 471 → 1.06K) — but raw counts are on a different scale
  now: the best F2P player ends day 1 at 0.05% of their season-end prestige (baseline: 12%), and a paid whale at
  0.2% (baseline: 3.7%), with generators, tools and armor nowhere near maxed. **It accelerates instead of stalling**: the baseline competitive player gains ~130 prestiges per
  day at the end of the season; the new one gains 100,000-450,000.
* **Day-14 targets are met** by the two fitted archetypes: regular 143K (target 150K), competitive 1.0M (target 1M).
  Mid-season the curve is lumpier than the targets (regular is 2-3x behind on days 4-9 and catches up on days
  10-14; competitive is 1.5-3x ahead on days 5-10) — the deviation the fit could not remove without walls.
* **Better players go further, without running away**: highly optimized 2.35M, lucky regular 326K. Past P800K-900K
  (the last unlocks) the curve keeps rising, so the extra pace comes from skill, not from a broken loop.
* Casual (1.5 h/day) reaches ~1K and passive/AFK players ~1K: deliberately far behind (AFK pads pay little and build
  no Momentum or charge). See §9.

## 6. Prestiges per minute while online (new, median seed)

Sections 6-10 are from the original redesign run (before the Phase 2-4 systems). The current tables for every section
are in `sim/results/new/summary.md` (regenerated by `gradlew simulate --args="--seeds 3 --label new --sensitivity"`).


| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| casual | 0.06 | 0.02 | 0.11 | 0.29 | 0.69 | 0.44 | 0.93 | 0.93 | 0.77 | 0.72 | 0.81 | 0.68 | 2.31 | 2.47 |
| regular | 0.13 | 0.64 | 0.8 | 2.15 | 1.79 | 1.77 | 1.97 | 4.46 | 6.38 | 24.71 | 60.6 | 46.9 | 48.96 | 96.06 |
| competitive | 0.29 | 1.45 | 2.26 | 5.38 | 54.95 | 74.24 | 60.89 | 46.31 | 39.89 | 44.31 | 33.28 | 27.53 | 124.18 | 412.24 |
| optimized | 0.77 | 5.23 | 79.03 | 98.74 | 70.28 | 52.42 | 459.04 | 283.22 | 182.95 | 130.46 | 107.03 | 89.37 | 79.57 | 67.84 |
| passive | 0.01 | 0.04 | 0.05 | 0.05 | 0.09 | 0.09 | 0.07 | 0.07 | 0.07 | 0.05 | 0.06 | 0.1 | 0.12 | 0.11 |
| premium | 2.21 | 7.05 | 66.33 | 201.21 | 240.86 | 193.26 | 148.84 | 740.87 | 916.78 | 527.71 | 390.05 | 300.77 | 262.94 | 228.2 |
| competitive_premium | 6.26 | 176.03 | 213.67 | 978.44 | 408.75 | 263.16 | 209.29 | 173.72 | 145.88 | 132.85 | 117.92 | 101.09 | 95.55 | 86.18 |
| lucky | 0.18 | 0.86 | 2 | 2.31 | 2.33 | 2.31 | 13.12 | 125.43 | 114.67 | 111.18 | 88.22 | 84.09 | 66.24 | 65.71 |
| inefficient | 0.04 | 0.41 | 0.57 | 1.23 | 1.89 | 1.77 | 1.88 | 1.77 | 3.58 | 5.12 | 4.78 | 35.81 | 48.01 | 43.24 |

The baseline's F2P rates *fall* all season (competitive 0.29 → 0.10 per minute). The new rates grow from fractions
of a prestige per minute to hundreds per minute — with dips while a player sits in a long segment before the next
unlocks, which is where the mid-season lumpiness comes from.

## 7. Time to reach a prestige (days)

| Archetype | P1K | P10K | P100K | P1M |
|---|---:|---:|---:|---:|
| regular (F2P) | 3.0 | 9.0 | 13.0 | - |
| premium (regular hours, all paid) | 0.3 | 2.1 | 3.2 | 8.1 |
| competitive (F2P) | 1.2 | 3.3 | 5.2 | 13.3 |
| competitive + all paid | 0.2 | 1.0 | 1.2 | 3.2 |
| highly optimized (F2P) | 0.5 | 2.1 | 2.5 | 6.5 |
| *baseline regular* | 9.1 | - | - | - |
| *baseline premium* | 1.3 | 10.2 | - | - |
| *baseline competitive + all paid* | 0.5 | 4.0 | - | - |

## 8. Multipliers, sources and systems (new, median seed)

### Combined multipliers (selected)

| Archetype | Day | Money | Tokens | XP | Pearls | Gens owned / slots | Best gen tier | Overclock | Enchant levels | Pet multi | Armor lv |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| regular | 1 | x49.4 | x103.44 | x12.42 | x15.8 | 39 / 39 | 21 | 0 | 3,121 | x6.74 | 374 |
| regular | 3 | x16.32K | x18.75K | x349.51 | x434.67 | 96 / 96 | 35 | 12 | 6,560 | x18.2 | 1,178 |
| regular | 7 | x9.25M | x3.37M | x11.68K | x18.32K | 222 / 222 | 45 | 32 | 6,760 | x58.29 | 1,803 |
| regular | 14 | x3.64T | x78.72B | x12.01M | x20.32M | 1,387 / 1,387 | 64 | 69 | 9,160 | x307.9 | 2,961 |
| competitive | 1 | x791.12 | x1.82K | x81.85 | x39.34 | 66 / 66 | 30 | 3 | 4,060 | x8.75 | 943 |
| competitive | 3 | x4.25M | x492.42K | x8.27K | x2.09K | 219 / 219 | 44 | 31 | 4,760 | x35.85 | 1,673 |
| competitive | 7 | x9.19T | x22.65B | x23.03M | x2.66M | 1,735 / 1,735 | 66 | 74 | 7,110 | x307.9 | 2,989 |
| competitive | 14 | x1.68Qa | x677.41B | x628.82M | x17.64M | 4,013 / 4,013 | 75 | 91 | 7,410 | x561.7 | 3,612 |
| optimized | 1 | x22.71K | x30.17K | x520.53 | x226.21 | 112 / 112 | 36 | 16 | 4,760 | x17.65 | 1,238 |
| optimized | 3 | x937.74B | x5.24B | x7.14M | x768.64K | 1,248 / 1,248 | 63 | 67 | 6,960 | x228.93 | 2,792 |
| optimized | 7 | x2.01Qa | x1.15T | x655.23M | x19.26M | 4,132 / 4,132 | 75 | 91 | 7,410 | x561.7 | 3,642 |
| optimized | 14 | x17.94Qa | x4.72T | x3.42B | x56.98M | 6,410 / 6,410 | 75 | 100 | 7,410 | x561.7 | 4,086 |
| premium | 1 | x1.5M | x2.17M | x3.03K | x3.31K | 162 / 162 | 36 | 16 | 6,760 | x44.29 | 1,639 |
| premium | 3 | x507.68B | x31.93B | x2.33M | x3.75M | 713 / 713 | 56 | 55 | 8,410 | x319.52 | 2,717 |
| premium | 7 | x3.9Qa | x33.29T | x626.91M | x709.3M | 2,522 / 2,522 | 70 | 81 | 9,410 | x778.94 | 3,762 |
| premium | 14 | x422.53Qa | x1.03Qa | x16.8B | x5.87B | 5,958 / 5,958 | 75 | 98 | 9,610 | x1.05K | 4,645 |
| competitive_premium | 1 | x707.21M | x103.92M | x112.45K | x19.28K | 325 / 325 | 47 | 36 | 5,410 | x91.64 | 2,158 |
| competitive_premium | 3 | x3.48Qa | x5.05T | x615.29M | x31.23M | 2,570 / 2,571 | 70 | 81 | 7,210 | x778.94 | 3,672 |
| competitive_premium | 7 | x624.98Qa | x180.9T | x21.2B | x294.65M | 6,581 / 6,581 | 75 | 100 | 7,410 | x1.05K | 4,635 |
| competitive_premium | 14 | x1.48Qi | x310.25T | x37.56B | x412.74M | 7,838 / 7,838 | 75 | 104 | 7,410 | x1.05K | 4,800 |

Multipliers evolve from x1 to x1e9-x1e15 over the season (no fixed "x10 non-prestige multiplier").

### Final Token multiplier by source

| Archetype | Prestige | Rank+Passes | Tools | Perk | Pets | Armor | Rings | Prestige Shop | Island | Temporary | Overclock |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Archetype | Prestige | Rank+Passes | Tools | Perk | Pets | Armor | Rings | Prestige Shop | Island | Temporary | Overclock |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| casual | x11.11 | x1 | x3.91 | x1.54 | x23.55 | x2.16 | x2.21 | x1.5 | x1.6 | x2.15 | x1 |
| regular | x1.43K | x1 | x16.39 | x1.54 | x307.9 | x10.74 | x18.99 | x6.98 | x2.5 | x1.99 | x1 |
| competitive | x10.01K | x1 | x2.37 | x1.54 | x561.7 | x21.98 | x40.89 | x7.25 | x2.5 | x2.02 | x1 |
| optimized | x23.54K | x1 | x3.49 | x1.54 | x561.7 | x37.45 | x48.35 | x7.25 | x2.5 | x2.02 | x1 |
| passive | x10.66 | x1 | x4.38 | x1.54 | x29.82 | x2.4 | x3.15 | x1.5 | x1.6 | x1.67 | x1 |
| premium | x20.29K | x4 | x24.13 | x2.96 | x1.05K | x70.66 | x45.93 | x7.25 | x2.5 | x2.86 | x1 |
| competitive_premium | x33.58K | x4 | x3.49 | x2.96 | x1.05K | x84.33 | x48.6 | x7.25 | x2.5 | x2.86 | x1 |
| lucky | x3.26K | x1 | x21.05 | x1.54 | x415.9 | x13.47 | x31.35 | x7.25 | x2.5 | x2.02 | x1 |
| inefficient | x721.46 | x1 | x13.06 | x1.54 | x228.93 | x8.71 | x13.89 | x5.25 | x2.5 | x1.89 | x1 |

### Where the prestige currencies came from (Money, Tokens, XP weighted equally)

New:

| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |
|---|---:|---:|---:|---:|---:|
| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |
|---|---:|---:|---:|---:|---:|
| casual | 29% | 38% | 0% | 33% | 0% |
| regular | 30% | 36% | 0% | 33% | 1% |
| competitive | 27% | 39% | 0% | 33% | 0% |
| optimized | 27% | 40% | 0% | 33% | 0% |
| passive | 11% | 23% | 0% | 33% | 33% |
| premium | 26% | 39% | 0% | 33% | 1% |
| competitive_premium | 27% | 39% | 0% | 33% | 1% |
| lucky | 31% | 35% | 0% | 33% | 1% |
| inefficient | 15% | 51% | 0% | 33% | 1% |

Baseline:

| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |
|---|---:|---:|---:|---:|---:|
| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |
|---|---:|---:|---:|---:|---:|
| casual | 32% | 34% | 0% | 33% | 0% |
| regular | 28% | 30% | 0% | 33% | 9% |
| competitive | 28% | 30% | 0% | 33% | 8% |
| optimized | 28% | 32% | 0% | 33% | 7% |
| passive | 2% | 2% | 0% | 33% | 63% |
| premium | 10% | 12% | 0% | 33% | 45% |
| competitive_premium | 11% | 13% | 0% | 33% | 43% |
| lucky | 28% | 30% | 0% | 33% | 9% |
| inefficient | 28% | 30% | 0% | 33% | 8% |

*Fishing pays Pearls (pets, island upgrades) and some Tokens via Sunken Chest; Money only comes from generators.
In the baseline a paid AFK pad earned 43% of a competitive whale's prestige currencies; now AFK pads are ~1% for
active players (Momentum and charge meters are active-only) — still the main source for the passive archetype.

### Pacing: online time between meaningful moments

| Archetype | Moments | Median gap | 90th percentile gap | Longest gap | Purchases |
|---|---:|---:|---:|---:|---:|
| Archetype | Moments | Median gap | 90th percentile gap | Longest gap | Purchases |
|---|---:|---:|---:|---:|---:|
| casual | 107 | 5m | 27m | 108m | 1159 |
| regular | 179 | 10m | 115m | 6.4h | 2454 |
| competitive | 200 | 9m | 101m | 35.6h | 4247 |
| optimized | 213 | 6m | 53m | 21.7h | 6088 |
| passive | 101 | 48m | 4.7h | 22.0h | 1352 |
| premium | 177 | 5m | 42m | 7.8h | 2508 |
| competitive_premium | 160 | 4m | 26m | 12.9h | 4291 |
| lucky | 177 | 9m | 118m | 12.1h | 2535 |
| inefficient | 178 | 13m | 114m | 5.8h | 1990 |

Median gaps of 5-13 minutes match "meaningful upgrade every 5-15 minutes". The long tails (6-36 h of online time) are
the mid-season slumps in §6, mostly AFK hours where nothing unlocks.

### When systems are exhausted (days)

- **casual**: nothing exhausted
- **regular**: nothing exhausted
- **competitive**: prestige shop maxed d6.1; every enchant unlocked d12.3; last egg unlocked d13.1; last ore unlocked d13.2; last ring zone d13.2; all generator tiers unlocked d13.3
- **optimized**: prestige shop maxed d3.2; every enchant unlocked d6.2; last egg unlocked d6.3; last ore unlocked d6.3; last ring zone d6.3; all generator tiers unlocked d6.4
- **passive**: nothing exhausted
- **premium**: prestige shop maxed d4.0; tools maxed d7.0; every enchant unlocked d7.1; every enchant maxed d7.1; last egg unlocked d7.2; all generator tiers unlocked d8.0; last ore unlocked d8.0; last ring zone d8.0
- **competitive_premium**: prestige shop maxed d1.3; every enchant unlocked d3.1; last egg unlocked d3.1; all generator tiers unlocked d3.1; last ore unlocked d3.1; last ring zone d3.1; armor d11.3
- **lucky**: prestige shop maxed d9.1
- **inefficient**: nothing exhausted

In the baseline, generator tiers were all open on day 1 and tools / armor were maxed on days 1-4. Now no F2P
archetype runs out of content before day 6 (highly optimized) / day 12 (competitive); regular and casual players
never do. Enchant levels (see `sim/results/new/summary.md`) are mostly maxed by day 14, often with 5 prestige stars.

## 9. Sensitivity (competitive player whose active play is k times more efficient)

New:

| k | D1 | D3 | D7 | D14 |
|---:|---:|---:|---:|---:|
| x1 | 375 | 4.03K | 213.33K | 1.01M |
| x2 | 611 | 86.6K | 782.03K | 2.23M |
| x3 | 2.5K | 275.16K | 1.84M | 2.73M |
| x5 | 6.42K | 710.02K | 2.48M | 3.33M |


Baseline:

| k | D1 | D3 | D7 | D14 |
|---:|---:|---:|---:|---:|
| x1 | 260 | 773 | 1.43K | 2.32K |
| x2 | 429 | 1.17K | 2.2K | 4.16K |
| x3 | 570 | 1.57K | 2.94K | 8.37K |
| x5 | 784 | 2.19K | 5.51K | 21.26K |


A 2-5x more efficient strategy is worth 2.2-3.3x the prestige by day 14 and 20-175x mid-season: optimisation is
rewarded strongly while the run-away of the first redesign iteration is gone.

## 10. Free-to-play vs paid

* An all-in paying player (every rank, pass, slot and AFK upgrade, the best perk tier) reaches each milestone **about
  4x sooner** than a free player with the same hours (P100K: day 3.2 vs 13.0; P1M: 3.2 vs 13.3 for competitive). In
  the baseline the same player was 7-8x sooner and ended with 17x the prestige.
* Why it is still large: the target pacing is strongly accelerating (prestige grows ~time^3.5), so *any* constant
  multiplier shortens every milestone. The paid stack is x4 Money/Tokens (rank + passes), x1.9 perk, ~x1.9 pets,
  x6 AFK pad speed and x1.4 temporary boosts.
* Levers if this is too strong (all configurable, re-run the simulation after changing them): lower rank multipliers
  in `store.yml`, steeper `pets.yml slot-weights`, lower `afk.per-second-per-level` / `proc-percent-per-level` in
  `config.yml`. None were applied beyond §5 of the redesign because each reduces a product players paid for.

## 11. Limitations

* Expected-value model: no individual block geometry, no anti-cheat limits beyond the chosen actions/s, no reaction
  time, no queueing for the AFK pad, no hotspot movement. Jackpots, Overcharge and charge events are expected values.
* Purchase AI: a payback heuristic, not a true optimum (the inefficient player can beat a strict one early). Indirect
  enchants get fixed budgets. No tool Ascend, no enchant DISCOUNT, no team islands (a team's best seller multi), no
  trading, no Credit spending by F2P players, no crates beyond potion uptime, no milestone rewards.
* Pets are modelled by egg weights and forging; hatch-chance upgrades are ignored. Rings: fusion = sum of the best 6
  rolls of a type per slot.
* Archetype hours, action rates, perk tiers and booster uptimes are assumptions (§3) — change them in
  `Archetype.java` and re-run.
* The mid-season curve deviates from the targets by up to ~3x (§5); the fit trades that for a smooth cost curve.
