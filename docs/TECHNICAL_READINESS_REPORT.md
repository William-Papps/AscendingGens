# Technical readiness report (2026-12-13)

Results of the extended QA session. Everything below was **measured or run**; estimates are marked as estimates.

Where things are:
- Branch: `dev/local-test-env`.
- Local dev server: Paper 1.21.11 on 127.0.0.1:25580.
- Clients:
  - The real test client is a Minecraft 1.21.11 install.
  - Up to 49 Mineflayer bots.
- Simulator: `gradlew simulate`, 10 seeds per archetype.

## 1. Summary

| Area | State | Evidence |
|---|---|---|
| Economy | **Re-tuned and evaluated.** The P10K jump and the "every enchant maxed on unlock" problem are fixed. The curve was re-fitted with casual players in the objective, and first prestiges are cheaper. | §2, `ECONOMY_SIMULATION.md` §5, `ECONOMY_CHANGELOG.md` |
| Systems design | Every system reviewed against the ten questions; the fixes made are marked per system, and the open concerns are listed. | `DESIGN_REVIEW.md` |
| Technique catalogue | 23 → **31 distinct mechanics**. Area and directional harvesting are now real, and there are six new interaction mechanics (generators, mutations, companions, runes, patience, rarity). **Every enchant that procs (43) now has a technique** with mastery, a showroom preview and replaceable asset IDs. | `DESIGN_REVIEW.md` |
| Runes | Odds verified statistically (2M rolls × 4 luck levels). The menu shows the real chance at your luck. Bulk rolls are fast. | `RuneMathTest`, `DESIGN_REVIEW.md` |
| Playable dev world | Mine, farm, fishing pond, AFK pads, Domains and warps, built reproducibly with one command. | `dev/README.md` |
| End-to-end tests | **28-step gameplay loop: 28/28 pass** through the real paths, plus verify after a relog and after a restart, and a hard-kill crash test. | §3 |
| Multiplayer | **11/11 pass** with 3 bots and the client (including Domain teams and witness blessings); rare-discovery broadcasts reach other players. | §4 |
| Exploit audit | 6 confirmed problems fixed, with regression tests where the logic is pure; no menu item extraction found. | §5 |
| Performance | Measured with 10, 25 and 50 real connections; JFR profile; generator scaling. The generator tick spike is fixed (36 ms → 1.65 ms at 1,000 stacks). | §6 |
| Persistence | Relog, clean restart and hard kill tested. A cross-store purchase is now saved together. | §3, §7 |
| Admin | 9 new `/agadmin` tools, an admin log, and a season reset that is dry-run only. | `OPERATIONS.md` |
| Onboarding | First-join chat captured from a fresh bot and fixed. The tutorial's `/sell` step now works for free players. | §8 |
| Creative handover | 7 developer profiles (including `complete`) and a one-command `tour` that screenshots 25 menus and 19 animations. | `TECHNICAL_HANDOVER.md` |
| Unit tests | **119 JUnit tests pass** (`gradlew build`), including new regression tests for the exploit fixes and the statistical rune test. | build |

## 2. Economy

What was wrong:
- **Every mid-game enchant cost less than one prestige's worth of Tokens and was maxed the moment it unlocked**
  (`gradlew simulate --args="probe prices"`). Token purchases involved no decisions, and enchants arrived as
  steps.
- **Bountiful** unlocks at P12,000 and amplified both farming temporaries. One purchase raised the regular player's
  prestige rate by +577%. That was the inherited "P10K jump", and it exists without the new systems too.
- New players reinvested everything in upgrades and didn't prestige for an hour or more.

What was done:
- Enchants unlocking at P150 or later are priced at 40 prestiges' worth of Tokens at their unlock, reproducibly via
  `Respread.reprice`.
- Bountiful went from +1% to +0.25% per level.
- The first 20 prestiges are cheaper (`prestige.curve.early`).
- The curve was re-fitted for regular, competitive and casual players.
- The simulator gained:
  - returning (4-day break) and unoptimized archetypes;
  - seed spreads;
  - first-session checkpoints;
  - `probe` (per-enchant contribution);
  - `SIM_TRACE` purchase traces.

Prestige at the end of each day (median of 10 seeds; final configuration):

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Casual (1.5h/day, F2P) | 6 | 17 | 48 | 117 | 185 | 267 | 338 | 424 | 502 | 603 | 804 | 1.07K | 1.38K | 1.71K |
| Regular / active (4h + 4h AFK, F2P) | 34 | 297 | 609 | 1.87K | 3.28K | 4.69K | 7.52K | 11.26K | 20.04K | 32.02K | 44.41K | 57.97K | 72.46K | 86.42K |
| Competitive (8h + 10h AFK, F2P) | 336 | 2.74K | 8.84K | 24.7K | 50.89K | 79.9K | 121.72K | 186.04K | 242.87K | 304.01K | 368.82K | 426.3K | 789.95K | 1.18M |
| Highly optimized (12h + 11h AFK, F2P) | 1.6K | 17.81K | 67.51K | 166.4K | 284.38K | 399.98K | 1.06M | 1.62M | 2.04M | 2.39M | 2.66M | 2.9M | 3.12M | 3.34M |
| Passive / AFK (0.5h + 16h AFK, F2P) | 14 | 61 | 114 | 178 | 251 | 325 | 397 | 465 | 528 | 615 | 745 | 872 | 986 | 1.14K |
| Premium (regular hours, every paid boost) | 757 | 6K | 27.33K | 64.94K | 127.98K | 219.72K | 320.97K | 417.71K | 931.01K | 1.4M | 1.73M | 1.97M | 2.23M | 2.46M |
| Competitive + every paid boost | 8.03K | 83.86K | 288.08K | 1.22M | 1.99M | 2.64M | 3.1M | 3.52M | 3.9M | 4.3M | 4.65M | 4.96M | 5.26M | 5.53M |
| Exceptionally lucky regular | 144 | 895 | 3.27K | 6.79K | 21.49K | 42.92K | 65.12K | 88.32K | 118.78K | 158.6K | 198.58K | 235.45K | 274.42K | 307.05K |
| Inefficient regular (poor purchases) | 45 | 288 | 505 | 981 | 2.46K | 4.02K | 6.66K | 9.84K | 14.99K | 22.8K | 31.63K | 40.86K | 49.47K | 59.78K |
| Regular who misses days 5-8 | 48 | 388 | 1.08K | 2.48K | 2.48K | 2.48K | 2.48K | 2.48K | 4.13K | 6.72K | 10.66K | 18.19K | 28.35K | 37.44K |
| Regular who ignores the optional systems | 53 | 361 | 745 | 1.74K | 2.82K | 3.98K | 5.03K | 7.07K | 9.67K | 12.64K | 18.63K | 24.82K | 31.8K | 38.73K |
| *Without the Phase 2-4 systems:* Casual (1.5h/day, F2P) | 5 | 16 | 36 | 89 | 128 | 167 | 214 | 271 | 319 | 367 | 408 | 452 | 498 | 544 |
| *Without the Phase 2-4 systems:* Regular / active (4h + 4h AFK, F2P) | 44 | 284 | 454 | 740 | 1.2K | 1.74K | 2.29K | 2.82K | 3.34K | 3.83K | 4.38K | 4.85K | 5.55K | 6.59K |
| *Without the Phase 2-4 systems:* Competitive (8h + 10h AFK, F2P) | 280 | 647 | 1.88K | 3.31K | 4.58K | 6.31K | 8.45K | 10.25K | 12.87K | 17.54K | 22.54K | 29K | 35.23K | 43.42K |
| *Target: active* | 100 | 500 | 1.5K | 3K | 5K | 8K | 12K | 20K | 30K | 45K | 60K | 80K | 110K | 150K |
| *Target: competitive* | 500 | 2K | 5K | 12K | 25K | 50K | 85K | 125K | 190K | 280K | 400K | 550K | 750K | 1M |

Spread across seeds (min / 25% / median / 75% / max):

| Archetype | Day 3 | Day 7 | Day 10 | Day 14 |
|---|---:|---:|---:|---:|
| casual | 19 / 26 / **33** / 36 / 53 | 253 / 260 / **303** / 346 / 392 | 447 / 491 / **585** / 699 / 827 | 1.09K / 1.28K / **1.71K** / 1.92K / 2.08K |
| regular | 586 / 835 / **915** / 948 / 1.08K | 6.74K / 7.61K / **9.02K** / 10.66K / 11.34K | 26.44K / 32.02K / **37.44K** / 40.09K / 43.05K | 74.36K / 81.27K / **86.42K** / 88.06K / 90.29K |
| competitive | 6.93K / 7.65K / **8.99K** / 9.2K / 9.6K | 99.09K / 120.84K / **130.42K** / 144.34K / 157.43K | 271.33K / 299.01K / **306.42K** / 312.85K / 344.65K | 947.57K / 1.11M / **1.18M** / 1.22M / 1.29M |
| optimized | 65.71K / 67.51K / **71.13K** / 74.39K / 87.4K | 761.2K / 893.02K / **1.13M** / 1.15M / 1.24M | 2.27M / 2.31M / **2.39M** / 2.43M / 2.49M | 3.26M / 3.29M / **3.34M** / 3.36M / 3.4M |
| passive | 97 / 106 / **116** / 116 / 119 | 368 / 385 / **402** / 409 / 421 | 581 / 614 / **628** / 642 / 709 | 1.05K / 1.1K / **1.14K** / 1.19K / 1.3K |
| premium | 19.61K / 27K / **32.51K** / 35.39K / 39.79K | 274.11K / 293.81K / **316.94K** / 353.74K / 393.45K | 1.19M / 1.23M / **1.41M** / 1.52M / 1.66M | 2.26M / 2.32M / **2.46M** / 2.5M / 2.63M |
| competitive_premium | 287.2K / 296.22K / **328.44K** / 347.34K / 378.53K | 3.05M / 3.1M / **3.14M** / 3.18M / 3.24M | 4.18M / 4.28M / **4.3M** / 4.41M / 4.48M | 5.4M / 5.5M / **5.53M** / 5.63M / 5.71M |
| lucky | 2.33K / 2.6K / **2.85K** / 3.06K / 3.39K | 52.4K / 54.87K / **62.31K** / 67.66K / 72.59K | 136.78K / 147.26K / **157.25K** / 164.97K / 168.69K | 286.64K / 293.29K / **307.05K** / 309.84K / 315.89K |
| inefficient | 415 / 505 / **580** / 655 / 808 | 3.97K / 5.01K / **6.05K** / 6.36K / 7.03K | 13.07K / 17.23K / **21.61K** / 26.79K / 28.78K | 46.77K / 55.77K / **59.78K** / 67.38K / 79.91K |
| returning | 586 / 835 / **915** / 948 / 1.08K | 1.65K / 2.17K / **2.21K** / 2.42K / 2.48K | 4.62K / 4.72K / **5.42K** / 6.72K / 7.73K | 26.44K / 32.02K / **37.44K** / 40.09K / 43.05K |
| unoptimized | 564 / 581 / **729** / 795 / 901 | 4.52K / 4.58K / **4.78K** / 5.03K / 6.18K | 10.01K / 10.88K / **11.84K** / 12.8K / 18.51K | 31.27K / 33.55K / **38.73K** / 41.71K / 46.59K |

First session (median seed; prestige / purchases / longest wait between purchases):

Prestige / purchases made / longest wait between two purchases so far.

| Archetype | 1 min | 5 min | 15 min | 30 min | 1 h | 3 h |
|---|---:|---:|---:|---:|---:|---:|
| casual | P0 / 8 / 30s | P0 / 17 / 60s | P3 / 60 / 60s | P3 / 137 / 60s | P6 / 256 / 90s | P17 / 562 / 5m |
| regular | P0 / 8 / 30s | P0 / 17 / 60s | P3 / 65 / 60s | P3 / 144 / 60s | P4 / 276 / 2m | P14 / 598 / 5.5m |
| competitive | P0 / 7 / 30s | P0 / 15 / 90s | P4 / 60 / 90s | P4 / 139 / 90s | P6 / 311 / 90s | P29 / 727 / 5m |
| optimized | P0 / 7 / 30s | P0 / 15 / 90s | P5 / 43 / 90s | P5 / 126 / 90s | P6 / 283 / 90s | P34 / 696 / 5.5m |
| passive | P0 / 7 / 30s | P0 / 14 / 60s | P3 / 46 / 60s | P6 / 89 / 60s | P6 / 152 / 60s | P7 / 245 / 30m |
| premium | P0 / 12 / 30s | P0 / 39 / 30s | P8 / 172 / 90s | P16 / 447 / 90s | P56 / 862 / 90s | P421 / 1421 / 6m |
| competitive_premium | P0 / 12 / 30s | P0 / 38 / 30s | P11 / 157 / 90s | P25 / 460 / 90s | P117 / 748 / 90s | P515 / 1137 / 6.5m |
| lucky | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 44 / 60s | P4 / 129 / 60s | P6 / 314 / 60s | P38 / 764 / 10.5m |
| inefficient | P0 / 7 / 30s | P0 / 18 / 30s | P0 / 37 / 60s | P5 / 93 / 90s | P7 / 204 / 90s | P19 / 446 / 15m |
| returning | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 56 / 60s | P3 / 135 / 90s | P4 / 295 / 90s | P18 / 636 / 5m |
| unoptimized | P0 / 7 / 30s | P0 / 15 / 90s | P3 / 64 / 90s | P3 / 145 / 90s | P5 / 302 / 90s | P19 / 667 / 5m |

Online time between meaningful moments (a new ore or generator tier, or an upgrade worth +2% prestige rate):

| Archetype | Moments | Median gap | 90th percentile gap | Longest gap | Purchases |
|---|---:|---:|---:|---:|---:|
| casual | 123 | 5m | 26m | 65m | 1430 |
| regular | 201 | 10m | 94m | 5.6h | 2785 |
| competitive | 247 | 5m | 95m | 17.4h | 4121 |
| optimized | 246 | 5m | 53m | 17.8h | 5410 |
| passive | 117 | 56m | 5.0h | 17.3h | 1595 |
| premium | 214 | 5m | 43m | 6.7h | 3624 |
| competitive_premium | 194 | 4m | 31m | 11.1h | 3037 |
| lucky | 197 | 7m | 75m | 6.6h | 2862 |
| inefficient | 196 | 10m | 90m | 6.9h | 2286 |
| returning | 179 | 10m | 62m | 4.9h | 2430 |
| unoptimized | 180 | 12m | 104m | 5.7h | 2739 |

Experience by player type, from the tables above and the first-session data:

| Player | What it looks like |
|---|---|
| Completely new | Starter generators and a clear next step in chat. The first prestige comes 5–15 minutes in. In the first hour a purchase comes at least every 60–90 s. |
| Casual (1.5 h/day) | Steady, without plateaus. Core Formation (P1K) around day 12. |
| Regular (4 h + AFK) | Follows the target shape, about 0.6× the target at day 14. Realm 5 by the end. |
| Highly active / optimized | P1M around day 7–8, 3.3M at day 14. |
| Competitive | Up to 2× ahead of the target on days 3–5, within 0.8–1.5× from day 7, 1.18M at day 14. Reaches Celestial Sovereign. |
| Mostly passive | About 1.1–1.4K at day 14. AFK pays little by design. |
| Joins days late | Same curve from their own day 0 (no seasonal catch-up, no global state to fall behind on). |
| Takes 4 days off | At day 14 about 40% of a regular player; nothing accrues offline. **Open:** consider "rested" bonus time. |
| Doesn't optimise | About 45% of a regular player (auto-rolls and milestone claims only). The systems matter but aren't mandatory. |

The paid result was measured: **premium with regular hours ends at about 2.5M, 29× a F2P regular player.** This
comes from the inherited store (rank ×3, gamepasses ×2, AFK pads, extra slots, perks, boosters). It conflicts with the
roadmap's ethical monetisation rule ("no paid competitive advantages"). It was **not changed: it is an owner
decision** (first open issue in §10).

## 3. End-to-end gameplay tests

`py dev\devenv.py e2e loop` drives a real connected client through the plugin's real paths:
- `Player#breakBlock`, which fires the BlockBreakEvent, the anti-cheat checks, the per-player mine views and the
  RewardEngine;
- `performCommand`;
- a real fishing hook with auto-fishing.

| Step | Result |
|---|---|
| New player reset, starting money, Omnitool | PASS |
| Create the Domain, teleport home, place generators | PASS |
| Generators produce drops; walk over them and `/sell` (what the tutorial says) | PASS (failed before the `/sell` fix) |
| Mining in the mine region (60 breaks, real path); techniques activate naturally | PASS |
| Generators auto-sell while the owner is away | PASS |
| Farming (real crops), fishing (real hook) | PASS |
| `/prestige max`; Qi Awakening unlocks runes; rune energy from mining; rolling | PASS |
| Foundation: Dao grows from mining | PASS |
| Companions: obtain with essence, activate, gain mastery | PASS |
| Mutations (forced): state, hologram label | PASS. The natural chance is covered by unit tests and the simulator; a natural mutation takes hours. |
| Artefacts: drop, activate, the Lotus raises the money factor | PASS |
| The six new interaction enchants and Wind Slash at max level, farming, fishing and mining with no errors | PASS |
| Collection Log: the first claim pays; a second claim of the same milestone is refused | PASS |
| Snapshot → disconnect and reconnect → `e2e verify` | PASS (identical) |
| Snapshot → clean server restart → `e2e verify` | PASS (identical) |
| Rune upgrade → **hard kill** of the server process → restart → `e2e crashcheck` | PASS (level and cost consistent). It would have failed before this pass. |

Not automated: placing generators by hand from an item (the harness uses the Domain API), menu click flows (covered
by earlier scripted screenshots), trading through the auction house.

## 4. Multiplayer (Mineflayer bots and the client)

| Check | Result |
|---|---|
| Resetting another player leaves this one untouched (data isolation) | PASS |
| A normal player can't use any of 11 staff or dev commands: `agadmin`, `showroom`, `prestige set`, `runes give`, `abyss give`, `wipe`, `dao set`, `eco`, `fx test`, `agdev` | PASS (no change to anyone's data) |
| Another player can't enter someone's Domain (teleport, `/is warp`, `/is visit`) | PASS |
| `/pay` moves exactly 250; refuses negative, NaN, Infinity, self and 1e308 | PASS |
| Two players buy in the same tick; each pays their own price | PASS |
| All players mine at once (simultaneous enchant activations) | PASS |
| Disconnect right after a purchase: cost and upgrade both on disk | PASS |
| Rare-discovery broadcast reaches the other players | PASS (bot chat log: "DevTester discovered a Legendary Qi Rune!") |
| Domain teams: `/is invite` → `/is accept` → the member can enter the shared Domain | PASS |
| Tribulation witnesses: a player next to someone's tribulation receives the blessing share | PASS (blessing group on the witness's money) |

Not tested: auction-house trades between two players, shared building on a team Domain.

## 5. Exploit and security audit

An adversarial read of the code, then fixes:

| Finding | Severity | Fix |
|---|---|---|
| The Lotus, the tribulation blessing and crate potions (60 s bonuses) applied to a collector stockpiled for days | High | Generator-drop sales are priced without personal temporary bonuses (`Multipliers.saleTotal`) |
| Mutation chance multiplied by splitting into many small stacks, then merging onto the mutated one | Medium | The chance is per Domain; generators added later dilute the mutation (regression tests) |
| Deleting a Domain kept the mutations (a new Domain reuses the coordinates) | Medium | `delete()` forgets them |
| Bloodline switch cooldown skipped by resting first | Medium | The cooldown applies to every activation (regression test) |
| `/agadmin reset all` restored the `.bak` on the next load | Medium | Wipe removes the `.bak` too |
| `/wipe` left all new-system progress, and rune bonuses applied below their realm | Medium | `/wipe` resets the profile (backed up); rune bonuses require the realm |
| The Lotus kept working after being unequipped | Low | Checked on every evaluation |
| Rune upgrade: Tokens and level saved by different autosaves (a crash refund) | Medium (crash-only) | Both saved at once; hard-kill tested |
| A Phoenix Rebirth boost lost after one action; Duality compounding jackpots | Logic | Fixed |
| Player vaults: the vault saved on close but the player's inventory later (a crash duplication, inherited) | Low | The player's data is saved when the vault closes |
| An admin `collection` reset refunds milestone claims | Info | The command now warns the admin |

Verified safe:
- **Menus:** every menu cancels all click and drag types (shift-click, number keys, offhand, double-click collect,
  drop).
- **Currency input:** rejects NaN, Infinity, negatives and zero.
- **No recursive reward loops:** companion and Lotus payouts and the new interaction enchants don't re-enter the
  reward pipeline.
- **Permissions:** staff commands check permissions both in `plugin.yml` and in code.

Remaining:
- `ascendinggens.showroom` is full economy admin; never grant it on a live server.
- An admin `reset collection` refunds milestone claims.
- Relogging resets the Spirit Serpent's strike counter (low).
- Relogging resets the Spirit Serpent's strike counter (low).

## 6. Performance (measured)

Every player mined in the mine at 8 actions per second through the real BlockBreakEvent path. The tick time is from
Paper (the last 100 ticks); the heap limit is 3 GB.

| Players | Idle mean tick | Mining mean tick | Mining p95 | TPS | Heap |
|---:|---:|---:|---:|---:|---:|
| 10 | 3.4 ms | 3.7 ms | 4.5 ms | 20.0 | ~0.9 GB |
| 25 | 6.0 ms | 6.2 ms | 8.9 ms | 20.0 | ~0.9 GB |
| 50 | 10.6 ms | 12.3 ms | 17.6 ms | 20.0 | ~0.4–0.8 GB |

- **Per action** about 0.004 ms. A JFR profile under 50-player load (local, nothing uploaded) has
  `RewardEngine.reward` in 0.35% of main-thread samples.
- **Per player (idle)** about 0.2 ms, including vanilla player ticking; the plugin's sidebar and rank display are
  about 1.5% of main-thread samples.
- **Generators, measured before and after the fix:**

  | | Mean tick | Worst tick |
  |---|---:|---:|
  | 1,002 stacks on one online Domain, before | +0.2 ms | ~36 ms every 5 s |
  | 1,002 stacks on one online Domain, after | +0.03 ms | 1.65 ms |

  Two causes. Each Domain was processed in a single tick, and auto-sell re-evaluated the owner's full sale
  multiplier for every stack. Production is now queued at most 300 stacks per tick across all Domains, and the
  price is worked out once per Domain per cycle.
- **Estimate (not measured):** 100 players at this rate is roughly 22–25 ms mean tick by linear extrapolation. It
  was not run, because the dev machine's free memory (about 2 GB next to the owner's own Minecraft client and
  servers) doesn't leave room for 100 bots safely.
- **Cleanup:** FX runtime stats show every started animation finished, with no orphans removed. Display entities are
  `persistent=false` and swept on start.

## 7. Persistence and recovery

- **Clean restart, relog:** state identical (`e2e verify`).
- **Hard kill:** no loss of a purchase's consistency (`crashprep` / `kill` / `crashcheck`). Worst-case loss is the
  autosave interval: 5 min of currencies, 1 min of profile progress.
- **Invalid files:** a profile that can't be parsed is moved aside as `.corrupt-<time>` and the `.bak` is used.
  `/agadmin validate` re-parses every config.
- **Config migration:** a version bump replaces the file and keeps `<name>-old.yml`. `gameplay.yml` deliberately
  keeps its version (a replacement would drop the regions a world build wrote into it).
- **Asset registry changes:** `AssetContractTest` keeps the registry and the specification in sync. Unknown IDs fall
  back to placeholders.

## 8. Onboarding

From a brand-new bot's first-join chat:
- Fixed: a migration notice ("ECONOMY UPDATE …") was shown to new players.
- Fixed: the welcome said "Place them on your island: /is". It now gives the next steps: `/domain create`, `/mine`,
  `/prestige`, `/ascend`.
- Fixed: the tutorial's "walk over the drops, then `/sell`" didn't work for free players. Plain `/sell` now sells
  picked-up drops too; `sell.inventory-for-everyone: false` restores the old rule.

Feature discovery:
- Every realm breakthrough announces the systems it opens, with a clickable command.
- `/ascend` lists every system with its lock state.

## 9. What was not verified in-game

- Natural generator mutations (hours); natural artefact drops (rare).
- Auction-house trading; shared building on a team Domain.
- 100+ players (memory on the dev machine).
- The final art. All visuals are placeholders behind asset IDs.

## 10. Prioritised open issues

1. **Owner decision: paid competitive advantage.** Premium players at regular hours reach about 29× a F2P player
   (inherited rank and gamepass multipliers). This conflicts with the roadmap's monetisation rule.
2. **Owner decision: `/sell` for everyone** (done, reversible). It makes the `sell.all` rank perk redundant.
3. **Regular players end the season at about 0.6× the target** (0.6–0.8× from day 7 on), while competitive
   players are up to 2× ahead on days 3–5. The targets themselves are provisional: decide whether the targets or
   the curve should move.
4. **Done:** generator processing is spread over ticks (300 stacks per tick); the worst tick at 1,000 stacks fell
   from 36 ms to 1.65 ms. Auto-sales now also publish a sale event: Dao of Fortune and the Jade Qilin respond to
   auto-sold generator income, as the simulator assumed.
5. **Constellations (P500K) and artefacts (P150K) are unreachable for regular players in a 14-day season.** A design
   call: lower the thresholds or accept them as endgame.
6. **Bloodlines** have one slot all season; a second slot at Divinity could be worth it.
7. **A 4-day break** leaves a player at 40% of a regular player. Consider rested time or catch-up.
8. **Generated technique animations:** the 26 techniques added this pass use template sequences and placeholder
   models. They're functional previews for the visual redesign.
9. **Colours are literal hex values throughout the code;** `Brand` holds the palette but nothing uses it. A recolour
   must search for hex values.
10. Not automated: auction-house trades, shared building on a team Domain.
11. Low: the Spirit Serpent's strike counter resets on relog.

## 11. How to reproduce

```powershell
.\gradlew build                                                         # 119 unit tests
.\gradlew simulate --args="--seeds 10 --label new --sensitivity"        # economy (sim/results/new/summary.md)
py dev\devenv.py setup ; py dev\devenv.py deploy ; py dev\devenv.py server ; py dev\devenv.py client
py dev\devenv.py rcon "abyss buildspawn confirm"                       # once: mine, farm, pond, warps
py dev\devenv.py e2e loop                                               # 28 steps
py dev\devenv.py bots 9 ; py dev\devenv.py e2e multi ; py dev\devenv.py e2e load 60 8
py dev\devenv.py tour complete                                          # screenshots of every menu and animation
```
