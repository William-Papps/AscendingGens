# Economy overhaul — Changelog (before → after)

## Prestige (`gameplay.yml prestige`, `gameplay/Leveling.java`, `economy/*`)

| | Before | After |
|---|---|---|
| Money cost | `3.5 (1+P/10)^3.5 x hardness` (~P^8.75) | piecewise `2,000 (1+P/10)^(k_j+1)` |
| Token cost | `10 x best ore Tokens x prestige multi x hardness` | piecewise `1,500 (1+P/10)^k_j` |
| XP cost | `250 x best crop XP x prestige multi x (1+P/500)^0.3 x hardness^0.5` | piecewise `600 (1+P/10)^k_j` |
| Depends on the player's unlocks / multi | yes (cancelled them) | no |
| Levels per prestige | 20 + 5P (5,000,020 at P1M) | 25 |
| Bulk prestige | loop, 1 prestige per iteration; `available()` ≤1,000 iterations after every reward | closed form, O(log n), atomic; O(1) check after rewards |
| Multiplier | +1% per prestige | unchanged |
| Generator slots | +1 every 3 prestiges | `2 x P^0.55` |
| Preview in `/prestige` and `/prestige costs` | next 1 / 10 / 100 / 1,000 | + 10,000 and 100,000 |

| P | Money before | Money after | Tokens before | Tokens after | XP before | XP after | Slots before | Slots after |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 0 | 4 | 2.62K | 25 | 1.86K | 250 | 745.95 | 0 | 0 |
| 10 | 333 | 93.31K | 289 | 34.11K | 961.82 | 13.64K | 3 | 7 |
| 100 | 187.12M | 762.33M | 1.18M | 51.74M | 100.55K | 20.7M | 33 | 25 |
| 1K | 33.06Qa | 30.53T | 2.92T | 226.57B | 860.36M | 90.63B | 333 | 89 |
| 10K | 16.31Sp | 669.06Qa | 1.43Sx | 501.27T | 648.27T | 200.51T | 3.33K | 316 |
| 100K | 9Dc | 61.03Sx | 2.48Oc | 4.58Qi | 5.29Qi | 1.83Qi | 33.33K | 1.12K |
| 1M | 5.02Td | 12.48Oc | 4.38Dc | 93.61Sx | 44.28Sx | 37.44Sx | 333.33K | 3.99K |

## Content ladders

| | Before | After |
|---|---|---|
| Ores / crops | 38, P0 → P10K, x1.25 / x1.2 per tier | 38, P0 → P800K (geometric), x1.5 per tier |
| Fish | 45, P0 → P10K, x1.2 | 45, P0 → P800K, x1.42 |
| Generators | 75, **any tier at P0** | 75, gated P0 → P900K (geometric), `prestige-locks: true`; placement of gifted gens is gated too |
| Pet eggs | 13, P0 → P15K | 13, P0 → P700K |
| Ring zones | 18, P0 → P10K | 18, P0 → P800K |
| Enchants | 5 tiers, P0 → P10K | 5 tiers, P0 / P150-800 / P5K-20K / P80K-150K / P400K-500K |

## Enchantments (`enchants.yml` v23 → v24, `enchant/*`, `gameplay/RewardEngine.java`)

* 138 → 40 enchants; 1 dominant mechanic → 16 mechanics (see `docs/ENCHANTMENT_CATALOG.md`).
* New kinds: JACKPOT, CHAIN, OVERCHARGE, CHARGE, ECHO, AMPLIFY, DISCOVERY, LUCK. EXPLOSION now uses a sphere radius;
  KEY_FINDER unlocks better keys with levels; OVERLOAD retired.
* Level prices: arithmetic `cost x (1 + inc x (L-1))` → geometric `cost x growth^(L-1)` (old formula still supported).
* Milestones (new): 9 effects, tooltip + chat + sound.
* Global proc cap 2.5% → per-enchant caps (0.01% … 20%) and `proc-boost-cap: 2` on boosts.
* Enchant prestige: Token/Pearl/XP procs only → every paying or multiplying kind.
* `enchant-xp-scale` 0.1 → 1.
* Momentum and CHARGE meters: active play only (`gameplay.yml active-only`).
* Migration: one-time refund of all old levels and stars at the old prices.

## Generators (`generators.yml` v5 → v6)

* `prestige-locks` false → true; tier prestiges re-spread to P900K.
* Generator Overclock (new): x1.08 generator Money per level, price 1e7 x 1.12^L, cap +25 levels per x10 prestige from
  P250, max 150. `/gens overclock [max]`, button in `/gens`, `Overclock` in `/multi`.

## Multipliers and sinks

| | Before | After |
|---|---|---|
| Tools max cost | 9.99e20 | 1e42 (`tools.yml` v8) |
| Armor cost growth | 1.0038 | 1.0062 (`armor.yml` v4) |
| Pet slots | every slot counts fully | best 4 x1, next 4 x0.5, rest x0.25 (`pets.yml` v10 `slot-weights`) |
| Rank x Gamepasses | multiply (x3 x 2 = x6) | add inside the store family (x4), `store.yml multi-stacking`; since 2026-12-13 ranks top out at x2 and no gamepass boosts a currency |

## Player-facing

* Enchant tooltips: what it does, how often (≈ once every N actions), blast size / chain / duration / charge, the
  milestone list, "≈ +X per proc right now", live charge meter.
* Action bar shows running effects (▲ Overcharge 12s …).
* Titles + sounds for effect starts, jackpots, milestones (toggle **Enchant Event Titles**); jackpot announcements
  (toggle **Jackpot Announcements**, `enchants.yml feedback.*`).
* Join message after the one-time migration (refund amount).

## Safety

* `PlayerData`: NaN / negative / Infinity can no longer be stored; NaN / Infinity costs are unaffordable.
* `Format.compact`: scientific notation past 1e96.
* `economy/Num` helpers.

## Tooling

* `sim/` — economy simulator (`gradlew simulate`), baseline configs, fitter, catalog generator, respread tool.
* `src/test/` — 30 JUnit tests (first tests in the project); `gradlew build` runs them.

## AscendingGens Phase 2-4 systems in the economy (2026-12-13)

The simulator now models runes, Dao, mutations, essence, bloodlines, companions, artefacts, constellations, the
Collection Log and the tribulation blessing (`docs/ECONOMY_SIMULATION.md` §3b). With the first provisional values they
multiplied every reward by x20-80 within a week (runes at their +1000% cap by day 3, Dao level ~430/600 by day 3,
mutations x10), and the regular player ended the season at P3.9M instead of ~P150K. Retuned:

| Setting | Before | After | Why |
|---|---|---|---|
| `runes.yml` group-cap / family-cap | 10.0 / 4.0 | 2.0 / 1.0 | one system should not outweigh the rest |
| rune powers (common ... primordial, %) | 0.5, 1.2, 3, 8, 20, 50, 120, 300 | 0.2, 0.5, 1.2, 3, 8, 20, 50, 120 | a single Legendary was worth +210% |
| star-step / Rune Mastery effect | 0.25 / 0.05 | 0.10 / 0.02 | |
| energy-per-roll | 40 | 100 | |
| Rune Bulk | max 20, +1 rune / level | max 10, +0.5 | 21 runes per roll made rare runes common |
| upgrade cost growth (luck / bulk / speed / mastery) | 1.32 / 1.55 / 1.40 / 1.45 | 3.2 / 300 / 7 / 4.4 | Token income grows ~10^24 over a season; the gentle growth maxed every upgrade on day 2 |
| Dao XP from mining / farming | blocks broken per action | 1 per action (`Daos.java`) | late-game explosions break thousands of blocks per action |
| `dao.yml` base-xp / growth | 100 / 1.12 | 200 / 1.08 | Dao levels spread over the season |
| Dao xp-scale fortune / fate / creation / destruction | 10 / 2 / 20 / 5 | 1 / 0.2 / 1 / 1 | |
| `mutations.yml` max-chance | 0.01 | 0.0005 per cycle | a large stack mutated every ~8 minutes |
| mutation multipliers | 1.5, 2, 3, 5, 6, 10, 20 | 1.25, 1.5, 2, 3, 3.5, 5, 8 | |
| mutation collection-cap | 1.0 | 0.5 | |
| bloodlines group-cap, main stats | 3.0, [0.15, +0.03/lv] | 1.0, [0.10, +0.015/lv] | |
| companions group-cap | 2.0 | 1.0 | |
| artefacts group-cap, stats | 3.0, e.g. money [0.2, +0.08] | 1.5, e.g. money [0.15, +0.05] | |
| constellations group-cap | 5.0 | 2.0 | |
| prestige curve powers | 4.35, 3.89, 3.70, 3.39, 3.33, 3.80, 4.11, 4.29, 4.33, 4.33 | 4.85, 4.14, 3.95, 3.39, 3.89, 3.98, 4.11, 4.11, 4.15, 4.15 | re-fitted with the systems in |

Result (median of 3 seeds): competitive P1.11M and regular P90K at day 14 (targets 1M / 150K). Still open: the regular
player is 2-4x behind the target on days 4-10 because of the inherited unlock ladder's jump after P10K.

## Economy overhaul, second pass (2026-12-13, QA session)

Findings (sim `probe` diagnostics, `SIM_TRACE` purchase traces):

* **Every mid-game enchant was maxed the moment it unlocked.** From P150 on, all levels of an enchant cost less than
  one prestige's worth of Tokens (often 1/1000). Token purchases were no decisions and enchants arrived as steps,
  which made the jump after P10K. `gradlew simulate --args="probe prices"` prints the table.
* **Bountiful** (P12,000) amplified both hoe temporaries (+1%/level each, multiplicative): one purchase raised the
  regular player's prestige rate by +577% and caused the "P10K jump" (it exists without the new systems too).
* New players prestiged for the first time after 60-90 minutes when they spent everything on upgrades.

| Change | Before | After |
|---|---|---|
| Price of enchants unlocking at P >= 150 (`Respread.reprice`, reproducible) | 1e-4 .. 1 prestiges' worth of Tokens for every level | 40 prestiges' worth at the unlock prestige; level 1 stays cheap (max and growth unchanged). Enchant prestige costs follow. |
| Bountiful | +1% per level | +0.25% per level (max ~x2 instead of ~x7 on hoe XP) |
| First prestiges (`prestige.curve.early`, new) | full price | P0 costs 15%, ramping linearly to 100% at P20 |
| Prestige curve powers (re-fitted for regular, competitive and casual pace) | 4.85, 4.14, 3.95, 3.39, 3.89, 3.98, 4.11, 4.11, 4.15, 4.15 | 4.23, 4.51, 4.07, 3.76, 3.77, 3.61, 3.61, 3.48, 3.40, 3.40 |
| Fit objective | regular + competitive | + casual (half weight; target = the active table at the same play time) |
| Sim: shopping cadence | every 5 min | every 30 s for the first 2 h of play (and prestige first), then every 5 min |
| Generator mutation chance | per stack (splitting into many small stacks multiplied it) | per Domain (min(max-chance, base x all generators)) shared out by stack size |
| Mutation multiplier | whole stack, also generators added later | full only for the generators in the stack when it mutated: 1 + (m - 1) x mutated / amount |
| Collector / auto-sell / /sell pricing | every multiplier incl. Lotus, tribulation blessing, crate potions | personal temporary bonuses left out (`Multipliers.NOT_FOR_SALES`) |

Results: `docs/ECONOMY_SIMULATION.md` §5 and `docs/TECHNICAL_READINESS_REPORT.md`.

Upgrading a server: `enchants.yml` is version 27 (replaced automatically, the old file kept as `enchants-old.yml`).
`gameplay.yml` keeps version 2 on purpose (a replacement would drop the regions a world build wrote into it): copy
`prestige.curve.powers` and the new `prestige.curve.early` block by hand.
