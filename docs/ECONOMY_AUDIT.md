# Abyssal Gens — Economy Audit (pre-overhaul)

This audit describes the economy as it was implemented on `main` before the `economy/progression-overhaul` branch.
The runtime code is treated as the source of truth; the configs are in `sim/baseline-config/` (an exact copy of the
original `src/main/resources/*.yml`) and the numbers below come from the original formulas (`Leveling.java`,
`RewardEngine.java`, `IslandSettings.java` …) and from the baseline simulation (`sim/results/baseline/summary.md`,
reproduced with `gradlew simulate --args="--config sim/baseline-config --label baseline --seeds 3 --sensitivity"`).

## 1. The reward pipeline (what actually multiplies what)

### One action (mined block, harvested crop, caught fish) — `gameplay/RewardEngine.reward`

```
reward(r) = unit(r, selected tier) x units(r) x mods.factor(r) x Multipliers.total(r)
            x momentum (main reward of the tool only) x allMulti (fishing event) x ability booster
            x pearlMulti (hotspot, Pearls only) x procMultiplier
units(r)  = 1 (base, 0 for Shards and for Tokens on the hoe) + EXPLOSION/LAYER/MULTI_CATCH units + PROC_BONUS units of r
XP only   : the proc part of the units is x enchant-xp-scale (0.1)
```

* `unit(r)` is the selected ore / crop / fish reward from `selectors.yml`, x `selectors.reward-scale` (0.5) for ores and
  crops. Hoe Tokens use the selected *ore's* Tokens. Shards use `shards.per-crop x 1.15^(tier-1)`.
* Procs roll independently per action (`rollProcs`). **Overload** sets a flag; the whole proc list is rolled a second
  time (Overload itself is skipped on the second pass, so no recursion — but several Overload enchants are redundant).
* Credits are never multiplied.

### Global multipliers — `gameplay/Multipliers.total` (all sources MULTIPLY)

Registration order (each is one `Source`): Prestige (`1 + P x 1%`, not Shards/Credits) · Admin · Permissions ·
Island Upgrades · Pets · Tools · Prestige Shop · Armor · Perks · Rings · Potions (crate potions) · Global Booster ·
Rank · Gamepasses. Inside some sources values **add**: pets add `(multi-1)` across equipped slots, rings add `%`
within a type, Prestige Shop levels add within one upgrade, island branches add `+15%` per node, potions take the
*best* active potion per reward (they do not stack). Enchant BOOST enchants multiply each other (none were configured).

There is **no double application**: generator Money uses `Multipliers.total(MONEY)` once (`IslandManager.multiplier`,
with an optional `prestige-boost: false` that divides the prestige part back out), and tool enchants / Momentum never
touch generator Money.

### Generator Money — `island/IslandManager.collect / sell / sellDrops`

`drops x value x drop-value-scale x sell-multiplier x Multipliers.total(MONEY of the seller) x gen speed`. The seller
is the team member on the island (owner first), so a team can route sales through its best-multiplied member (by
design, documented here because it is a 2-3x lever for teams).

## 2. Currency sources and sinks

| Currency | Sources (code) | Sinks |
|---|---|---|
| Money | Generators only (collector auto-sell, `/sell`, sell wands) | Generators, generator upgrades, tool upgrades, prestige |
| Tokens | Mining (ore Tokens + Token procs), hoe Token procs | Enchants, enchant prestige, prestige |
| XP | Farming (crop XP), ore XP while mining, procs x0.1 | Levels → prestige (20 + 5 x P levels per prestige) |
| Pearls | Fishing (fish x rarity, events, hotspot) | Pet eggs, pet upgrades, island upgrades |
| Shards | Pickaxe Shard procs only | Armor levels, Ring Finder |
| Prestige Points | 1 per 10 prestiges | Prestige Shop |
| Credits | Store packs, milestones, Credit procs (1-10, 1 in 10,000), crate duplicates, GG wave | Ranks, gamepasses, boosters, keys, perk rolls/saves, AFK upgrades, pet slots |

## 3. Prestige (original `Leveling.java`)

```
hardness(P) = (1 + P/20)^(20 x ln 1.3)                                     (~P^5.25)
Money(P)    = 3.5 x (1 + P/10)^3.5 x hardness(P)                          (~P^8.75)
Tokens(P)   = 10 x bestOreTokens(P) x (1 + P/100) x hardness(P)
XP band(P)  = 250 x bestCropXP(P) x (1 + P/100) x (1 + P/500)^0.3 x hardness(P)^0.5
levels(P)   = 20 + 5 x P        (5,000,020 levels per prestige at P1M)
```

| Prestige | hardness | Money / prestige | Tokens / prestige | XP / prestige |
|---:|---:|---:|---:|---:|
| 0 | 1 | 4 | 25 | 250 |
| 10 | 8.4 | 333 | 289 | 962 |
| 100 | 1.2e4 | 1.9e8 | 1.2e6 | 1.0e5 |
| 1,000 | 9.1e8 | 3.3e16 | 2.9e12 | 8.6e8 |
| 10,000 | 1.5e14 | 1.6e25 | 1.4e21 | 6.5e14 |
| 100,000 | 2.6e19 | 9.0e33 | 2.5e27 | 5.3e18 |
| 1,000,000 | 4.5e24 | 5.0e42 | 4.4e33 | 4.4e22 |

Findings:

1. **Unlocks and the prestige multiplier cancel themselves.** Token and XP costs are multiplied by the player's best
   unlocked ore / crop *and* by the prestige multiplier. Unlocking a better ore raised the next prestige's Token cost by
   exactly the ore's reward increase, and the 1%-per-prestige multiplier was divided back out of both costs. Only
   non-prestige multipliers (enchants, pets, tools …) made Tokens/XP prestiges faster.
2. **A polynomial wall.** Money cost grows ~P^8.75 while every content ladder ends at P10,000 (last ore, crop, fish,
   enchant, ring zone; last egg at P15,000). Past P10,000 income only grows with prestige (x P) and slots (x P), so the
   time per prestige grows ~P^6.75: P100,000 is practically unreachable and P1,000,000 impossible.
3. **Front-loaded speed.** Generators had `prestige-locks: false` (any tier buyable at P0). With money as the dominant
   prestige cost (at P1,000 money is 10,000x the Token cost in units), a player who reinvests Money into the top
   generators in the first hours races through the early prestiges. The reported "P2,000 on day one" matches the
   baseline simulation of a competitive player with every paid boost (median P1.57K on day 1, P4.7K on day 3).
4. **Bulk prestige iterates on the main thread.** `Leveling.prestige` paid one prestige per loop iteration and
   `Leveling.available` (called from `settle` after *every* reward) looped up to 1,000 prestiges with two `pow`
   calls and a tier scan each — up to ~6,000 `pow` per mined block once a player could afford many prestiges.
5. **Generator slots** were `1 every 3 prestiges`: 333,333 slots at P1M (`GenEconomy` test pins this).

## 4. Enchantments (original `enchants.yml` v23)

* 3 tools x (40 enchants + 5 Key Finders + Momentum). On the pickaxe **24 of 40** were the same mechanic: a
  `PROC_BONUS` Token proc, 0.0025-0.005% chance per level capped at 2.5%, with `power` rising x1.2 per enchant
  (870 → 57,600). The hoe repeated this with XP, the rod with Pearls. EXPLOSION and LAYER were also just
  "+power units" (no radius / shape difference), and five Credit enchants were identical.
* Expected value: the 24 pickaxe Token procs together add `0.025 x 341,490 = 8,537` units per block (19,209 with
  enchant prestige 5) — an always-on x19,000 Token multiplier assembled from interchangeable parts.
* Decision-making: every proc had the same 2.5% cap and linear chance per level, and prices were set so that
  "cheapest first, in order" was always optimal (Token Greed L1000 costs 9.9M Tokens for +21.75 units/block).
* `enchant-xp-scale: 0.1` cut every hoe destruction/XP proc by 90%, so the hoe's 13 XP procs were mostly cosmetic.
* Momentum accrued on AFK pads, so the best "active play" enchant rewarded idling.

## 5. Generators

* 75 tiers, value x1.92 per tier, price x(1 + 0.1 x (i(i+1)/2 + i)) on top of the listed ladder, upgrades x2.5.
* With `prestige-locks: false` the whole ladder was open on day one; money income was bounded only by slots
  (20 + rank + P/3). The Leviathan generator costs 2.9e29 for 4.6e21 per 5 s — a 9.8-year base payback that a x1e6
  Money multiplier turns into ~5 minutes.
* `offline-generation: false`: generators only run while a team member is online (AFK at the pad counts).

## 6. Multiplier sources at endgame (original values)

| Source | Money | Tokens | XP | Notes |
|---|---:|---:|---:|---|
| Prestige (P10K) | x101 | x101 | x101 | cancelled in Token/XP costs (finding 1) |
| Rank (Leviathan) x Gamepasses | x6 | x6 | x2 | rank x passes multiply (paid) |
| Tools (maxed, 0 ascends) | x16 | x24 | x16 | max cost 9.99e20 Money - maxed within days |
| Pets | x(1 + 0.25·b) | up to x1.96K | - | slots ADD: 14 slots (paid) = 3.5x a 4-slot player |
| Armor (maxed) | x137 | x84 | x252 | last level ~2B Shards: maxed in 2-4 days by strong players |
| Rings | up to ~x49 per slot type | | | zones end at P10K |
| Prestige Shop | x7.25 | x7.25 | - | +75% proc chance |
| Perk (Universal V) | x4.75 | x4.75 | - | Credit rolls |
| Island upgrades | x2.5 | x2.5 | - | Pearls |
| Potions / boosters | x5 / x3 | | | temporary |

## 7. Activities, AFK and dominant strategies

* AFK pads paid 1 → 6 actions/s and up to +100% proc chance (`AfkZone`, upgrades bought with **Credits**), and
  Momentum built on the pad. Active mining is limited by the player (~8-12 breaks/s, anti-cheat allows 24/s), so a
  Credit-upgraded AFK pad matched active play while asleep.
* Fishing paid only Pearls; the hotspot and events multiply it. Pearls only reach prestige via pets/island upgrades.
* Dominant strategy: Money → top generators → Money (no prestige gate), Tokens → cheapest Token proc in list order.

## 8. Numerical safety

* `PlayerData.set` used `Math.max(0, amount)` — `Math.max(0, NaN)` is NaN, so a NaN reward poisoned a balance forever.
* `Format.compact` ran out of suffixes at 1e93 ("1000000Tg" at 1e99).
* Costs that overflow to Infinity were compared with `>=` (fails closed by accident); no explicit guard.
* Bulk enchant pricing (`Enchant.priceFor`) was closed-form and correct; tool and prestige bulk paths looped.

## 9. Exploit / loop review

* **Recursion**: Overload never re-rolls itself; no enchant triggers another enchant. Safe, but redundant.
* **Duplicate multipliers**: none found (see §1).
* **Bulk purchase rounding**: prestige bulk paid exact per-prestige costs; enchant `priceFor` and `maxAffordable`
  are exact; no negative-price paths.
* **Feedback loops**: Money → generators → Money was the only unbounded loop (no prestige gate, linear slots).
* **Gifted generators**: generator items could be traded and placed with no prestige check (moot while locks were off,
  a bypass once locks are on — fixed in the overhaul).
* **Teams**: auto-sell pays the member on the island with their own Money multi.

## 10. Spreadsheet vs code

* `Abyssal-Gens-Economy.xlsx` has formulas without cached values: every computed cell opens blank until recalculated.
* It assumes a fixed x10 non-prestige multiplier for "grind estimates"; the simulation shows the real non-prestige
  multiplier going from x1 to x1e5+ within days.
* The Prestige Scale sheet stops at P10,000; the code has no cap and costs keep growing as above.
* It lists "Tool BOOST enchants" — the original enchants.yml had no BOOST enchants (v10 removed every multi enchant).
* Island upgrades are hard-coded in `IslandUpgrades.java` (+15% per node), as the sheet says.

## 11. Baseline simulation (original configs, 3 seeds)

Prestige at the end of selected days (median; full table in `sim/results/baseline/summary.md` and
`docs/ECONOMY_SIMULATION.md`):

| Archetype | D1 | D3 | D7 | D14 |
|---|---:|---:|---:|---:|
| Regular (F2P) | 105 | 441 | 820 | 1.33K |
| Competitive (F2P) | 310 | 830 | 1.44K | 2.35K |
| Highly optimized (F2P) | 471 | 1.13K | 2.13K | 3.95K |
| Premium (regular hours, every paid boost) | 630 | 1.74K | 4.04K | 23.2K |
| Competitive + every paid boost | 1.57K | 4.74K | 30.1K | 42.0K |

Prestiges per minute *fall* through the season for every F2P archetype (the wall in §3), while paid boosts give 10-18x
the prestige — the opposite of the intended "slow start, accelerating finish".
