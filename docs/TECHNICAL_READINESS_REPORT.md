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
| Unit tests | **120 JUnit tests pass** (`gradlew build`), including new regression tests for the exploit fixes, the statistical rune test and a guard on paid multipliers. | build |
| Monetisation | **Changed by the owner (2026-12-13):** ranks top out at ×2 (Disciple ×1.1 … Emperor ×2, was ×3), and the 2x Money, 2x Tokens and +50% Pearls gamepasses are gone (owners refunded in Credits). Credit sinks stay. | §2, `store.yml` |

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

Prestige at the end of each day (median of 10 seeds; refreshed after the 2026-12-13 store change):

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Casual (1.5h/day, F2P) | 6 | 15 | 28 | 75 | 130 | 199 | 317 | 415 | 508 | 622 | 848 | 1.13K | 1.42K | 1.76K |
| Regular / active (4h + 4h AFK, F2P) | 44 | 336 | 806 | 2.26K | 3.85K | 5.43K | 9.59K | 16.36K | 27.93K | 41.11K | 55.85K | 69.88K | 83.02K | 96.37K |
| Competitive (8h + 10h AFK, F2P) | 479 | 3.61K | 9.78K | 30.07K | 59.45K | 94.24K | 152.87K | 213.84K | 280.83K | 338.47K | 394.39K | 450.92K | 916.78K | 1.25M |
| Highly optimized (12h + 11h AFK, F2P) | 1.49K | 15.47K | 78.42K | 187.06K | 309.56K | 444.7K | 1.3M | 1.75M | 2.14M | 2.44M | 2.69M | 2.92M | 3.13M | 3.33M |
| Passive / AFK (0.5h + 16h AFK, F2P) | 15 | 54 | 100 | 151 | 214 | 295 | 379 | 462 | 550 | 642 | 774 | 938 | 1.09K | 1.26K |
| Regular with the top rank only | 234 | 1.19K | 3.45K | 6.78K | 13.13K | 32K | 49.6K | 69.02K | 87.7K | 116.74K | 158.71K | 204.5K | 247.32K | 288.26K |
| Premium (regular hours, every paid boost) | 997 | 4.73K | 21.49K | 61.51K | 116.6K | 216.12K | 310.16K | 423.44K | 966.57K | 1.39M | 1.74M | 2.01M | 2.26M | 2.48M |
| Competitive + every paid boost | 4.47K | 68.26K | 257.8K | 869.87K | 2.02M | 2.68M | 3.15M | 3.58M | 3.96M | 4.37M | 4.71M | 5.03M | 5.31M | 5.58M |
| Exceptionally lucky regular | 145 | 694 | 2.71K | 5.05K | 17.52K | 43.47K | 70.73K | 97.76K | 135.1K | 169.51K | 210.11K | 247.37K | 284.97K | 319.54K |
| Inefficient regular (poor purchases) | 31 | 272 | 746 | 1.87K | 3.22K | 4.47K | 6.59K | 9.78K | 17.05K | 27.66K | 37.98K | 48.32K | 60.31K | 73.29K |
| Regular who misses days 5-8 | 44 | 336 | 806 | 2.26K | 2.26K | 2.26K | 2.26K | 2.26K | 3.85K | 5.43K | 9.59K | 16.36K | 27.93K | 41.11K |
| Regular who ignores the optional systems | 40 | 292 | 561 | 1.39K | 2.33K | 3.4K | 4.55K | 6.27K | 8.86K | 11.25K | 15.27K | 22.33K | 30.19K | 37.75K |
| *Without the Phase 2-4 systems:* Casual (1.5h/day, F2P) | 5 | 16 | 36 | 89 | 128 | 167 | 214 | 271 | 319 | 367 | 408 | 452 | 498 | 544 |
| *Without the Phase 2-4 systems:* Regular / active (4h + 4h AFK, F2P) | 44 | 284 | 454 | 740 | 1.2K | 1.74K | 2.29K | 2.82K | 3.34K | 3.83K | 4.38K | 4.85K | 5.55K | 6.59K |
| *Without the Phase 2-4 systems:* Competitive (8h + 10h AFK, F2P) | 280 | 647 | 1.88K | 3.31K | 4.58K | 6.31K | 8.45K | 10.25K | 12.87K | 17.54K | 22.54K | 29K | 35.23K | 43.42K |
| *Target: active* | 100 | 500 | 1.5K | 3K | 5K | 8K | 12K | 20K | 30K | 45K | 60K | 80K | 110K | 150K |
| *Target: competitive* | 500 | 2K | 5K | 12K | 25K | 50K | 85K | 125K | 190K | 280K | 400K | 550K | 750K | 1M |

Spread across seeds (min / 25% / median / 75% / max):

| Archetype | Day 3 | Day 7 | Day 10 | Day 14 |
|---|---:|---:|---:|---:|
| casual | 23 / 25 / **31** / 34 / 39 | 250 / 290 / **317** / 340 / 351 | 480 / 526 / **622** / 685 / 729 | 1.2K / 1.46K / **1.76K** / 1.86K / 2.14K |
| regular | 749 / 791 / **921** / 1.19K / 1.24K | 7.54K / 8.41K / **9.08K** / 9.59K / 18.15K | 35.27K / 37.83K / **41.11K** / 42.9K / 57.27K | 85.3K / 90.97K / **96.37K** / 97.12K / 133.88K |
| competitive | 7.28K / 7.86K / **9.12K** / 9.45K / 10.88K | 132.95K / 140.11K / **144.88K** / 152.87K / 156.3K | 300.65K / 314.02K / **327.06K** / 333.98K / 346.54K | 1.05M / 1.17M / **1.25M** / 1.28M / 1.3M |
| optimized | 72.44K / 76.08K / **78.42K** / 85.78K / 88.42K | 889.67K / 1.09M / **1.18M** / 1.22M / 1.3M | 2.32M / 2.38M / **2.43M** / 2.44M / 2.45M | 3.3M / 3.31M / **3.33M** / 3.37M / 3.39M |
| passive | 100 / 111 / **122** / 128 / 134 | 375 / 381 / **411** / 429 / 443 | 578 / 633 / **649** / 722 / 752 | 1.07K / 1.22K / **1.26K** / 1.32K / 1.35K |
| ranked | 2.73K / 2.95K / **3.45K** / 3.69K / 4.17K | 31.58K / 41.93K / **49.6K** / 58.29K / 61.57K | 88.55K / 100.02K / **131.76K** / 145.75K / 160.99K | 253.58K / 256.19K / **288.26K** / 297.03K / 337.81K |
| premium | 16.3K / 19.95K / **24.34K** / 31.88K / 41.02K | 258.71K / 298.67K / **325.05K** / 354.95K / 369.8K | 1.11M / 1.3M / **1.43M** / 1.52M / 1.6M | 2.33M / 2.42M / **2.48M** / 2.53M / 2.62M |
| competitive_premium | 257.8K / 315.44K / **334.27K** / 346.34K / 377.87K | 3.05M / 3.09M / **3.18M** / 3.21M / 3.24M | 4.24M / 4.33M / **4.37M** / 4.39M / 4.52M | 5.47M / 5.54M / **5.58M** / 5.63M / 5.73M |
| lucky | 2.41K / 2.54K / **2.82K** / 3.02K / 3.2K | 57.55K / 62.59K / **67.78K** / 70.34K / 74.05K | 148.73K / 160.54K / **167.32K** / 169.51K / 172.14K | 293.88K / 310.44K / **319.54K** / 320.88K / 321.38K |
| inefficient | 507 / 577 / **669** / 746 / 817 | 4.62K / 5.82K / **6.59K** / 7.59K / 8.81K | 18.49K / 21.35K / **27.66K** / 30.68K / 33.12K | 60.2K / 65.24K / **73.29K** / 76.53K / 79.89K |
| returning | 749 / 791 / **921** / 1.19K / 1.24K | 1.88K / 1.96K / **2.41K** / 2.57K / 3.05K | 4.68K / 4.82K / **5.33K** / 5.82K / 9.53K | 35.27K / 37.83K / **41.11K** / 42.9K / 57.27K |
| unoptimized | 561 / 564 / **713** / 834 / 872 | 3.98K / 4.44K / **4.73K** / 4.88K / 5.68K | 9.77K / 10.39K / **11.25K** / 13.35K / 16.74K | 32.82K / 34.41K / **37.75K** / 40.5K / 49.09K |

First session (median seed; prestige / purchases / longest wait between purchases):

Prestige / purchases made / longest wait between two purchases so far.

| Archetype | 1 min | 5 min | 15 min | 30 min | 1 h | 3 h |
|---|---:|---:|---:|---:|---:|---:|
| casual | P0 / 7 / 30s | P0 / 15 / 90s | P3 / 68 / 90s | P4 / 128 / 90s | P5 / 208 / 90s | P15 / 506 / 5m |
| regular | P0 / 8 / 30s | P0 / 17 / 60s | P3 / 58 / 60s | P4 / 135 / 60s | P4 / 242 / 60s | P18 / 585 / 5.5m |
| competitive | P0 / 7 / 30s | P0 / 15 / 90s | P4 / 75 / 90s | P4 / 168 / 90s | P5 / 341 / 90s | P31 / 768 / 5m |
| optimized | P0 / 7 / 30s | P0 / 15 / 90s | P4 / 73 / 90s | P5 / 175 / 90s | P5 / 361 / 90s | P25 / 758 / 5m |
| passive | P0 / 7 / 30s | P0 / 15 / 60s | P4 / 47 / 60s | P6 / 83 / 90s | P6 / 136 / 90s | P6 / 249 / 10m |
| ranked | P0 / 10 / 30s | P0 / 40 / 30s | P5 / 117 / 30s | P6 / 230 / 30s | P7 / 486 / 30s | P115 / 1229 / 5m |
| premium | P0 / 12 / 30s | P0 / 51 / 30s | P9 / 163 / 60s | P14 / 415 / 60s | P31 / 914 / 60s | P478 / 1621 / 5m |
| competitive_premium | P0 / 11 / 30s | P0 / 46 / 30s | P8 / 103 / 90s | P12 / 370 / 90s | P62 / 766 / 90s | P546 / 1416 / 5m |
| lucky | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 68 / 60s | P5 / 150 / 60s | P7 / 334 / 60s | P40 / 835 / 5m |
| inefficient | P0 / 8 / 30s | P0 / 18 / 90s | P0 / 36 / 90s | P4 / 90 / 90s | P5 / 171 / 2m | P17 / 356 / 6m |
| returning | P0 / 8 / 30s | P0 / 17 / 60s | P3 / 58 / 60s | P4 / 135 / 60s | P4 / 242 / 60s | P18 / 585 / 5.5m |
| unoptimized | P0 / 7 / 30s | P0 / 16 / 60s | P3 / 60 / 60s | P4 / 130 / 60s | P4 / 281 / 60s | P17 / 586 / 5.5m |

Online time between meaningful moments (a new ore or generator tier, or an upgrade worth +2% prestige rate):

| Archetype | Moments | Median gap | 90th percentile gap | Longest gap | Purchases |
|---|---:|---:|---:|---:|---:|
| casual | 123 | 5m | 20m | 72m | 1524 |
| regular | 194 | 10m | 72m | 7.7h | 2760 |
| competitive | 216 | 7m | 83m | 19.3h | 3608 |
| optimized | 241 | 6m | 50m | 14.9h | 5452 |
| passive | 121 | 40m | 5.8h | 12.7h | 1601 |
| ranked | 213 | 6m | 90m | 6.5h | 3202 |
| premium | 205 | 5m | 39m | 6.5h | 3409 |
| competitive_premium | 200 | 4m | 28m | 10.8h | 3377 |
| lucky | 198 | 8m | 92m | 8.4h | 2833 |
| inefficient | 196 | 10m | 80m | 5.9h | 2498 |
| returning | 180 | 10m | 65m | 5.0h | 2271 |
| unoptimized | 188 | 10m | 99m | 6.3h | 2737 |

Experience by player type, from the tables above and the first-session data:

| Player | What it looks like |
|---|---|
| Completely new | Starter generators and a clear next step in chat. The first prestige comes 5–15 minutes in. In the first hour a purchase comes at least every 60–90 s. |
| Casual (1.5 h/day) | Steady, without plateaus. Core Formation (P1K) around day 12. |
| Regular (4 h + AFK) | Follows the target shape: 0.8–0.9× the target on days 7–12, 0.64× at day 14 (96K). Realm 5 by the end. |
| Highly active / optimized | P1M around day 7–8, 3.3M at day 14. |
| Competitive | Up to 2.5× ahead of the target on days 3–5, 1.2–1.8× from day 7, 1.25M at day 14. Reaches Celestial Sovereign. |
| Mostly passive | About 1.1–1.35K at day 14. AFK pays little by design. |
| Joins days late | Same curve from their own day 0 (no seasonal catch-up, no global state to fall behind on). |
| Takes 4 days off | At day 14 about 43% of a regular player; nothing accrues offline. **Open:** consider "rested" bonus time. |
| Doesn't optimise | About 39% of a regular player (auto-rolls and milestone claims only). The systems matter but aren't mandatory. |

Paid players (measured after the owner's store change of 2026-12-13: ranks top out at ×2, no gamepass boosts a
currency, the 2x Money / 2x Tokens / +50% Pearls passes were removed and their owners are refunded in Credits on join):

| Player at regular hours | Day 14 | vs F2P regular |
|---|---:|---:|
| F2P | 96K | 1× |
| Top rank (Emperor) only | 288K | 3.0× |
| Every paid purchase (top rank, Credit pet slots, AFK pads maxed, best perk tier, more boosters) | 2.48M | 26× |

The rank alone is ×2 on Money, Tokens, Pearls and XP plus its perks (+6 pet slots, +50 Gen Slots, +30% fishing luck);
because the prestige curve compounds, ×2 becomes about 3× the prestige. Most of the all-in gap comes from the
Credit purchases the owner chose to keep as Credit sinks (pets ×1.05K vs ×229, perk ×2.96 vs ×1.54, temporary
boosts ×2.86 vs ×1.44, AFK pads).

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
- **3D generator models (visual overhaul, measured 2026-12-14):** 1,076 stacks with the owner present: 6.2 ms mean
  tick with the models, 4.4 ms without (about 1.7 µs per stack per tick, one more tracked display entity per stack);
  owner away 1.5 ms. `resource-pack.generator-models: false` turns them off. See `REGRESSION_AUDIT_2026-12-14.md`.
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

1. **Done (owner decision, 2026-12-13):** ranks top out at ×2 and the currency gamepasses are gone (refunded). The
   top rank alone ends at 3× a F2P regular player; an all-in buyer at 26× through Credit purchases kept on purpose.
   **Tebex:** delete any package that runs `abyss gamepass {player} double_money|double_tokens|pearl_boost` (those
   ids are refused now).
2. **Owner decision: `/sell` for everyone** (done, reversible). It makes the `sell.all` rank perk redundant.
3. **Regular players end the season at about 0.64× the target** (0.8–0.9× on days 7–12), while competitive
   players are up to 2.5× ahead on days 3–5. The targets themselves are provisional: decide whether the targets or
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
9. **Done:** every text colour can be remapped from `ui-palette.yml` (172 colours, applied in `Text.parse`); a test
   keeps the file complete. Particle colours stay in the FX configs.
10. Not automated: auction-house trades, shared building on a team Domain.
11. **Done:** the strike companion's counter is kept in the profile (survives relogs and restarts).
12. **Done: season reset** (`SEASON_RESET.md`): backup, dry run with a one-time code, journal, resume and restore,
    tested on the dev server. Owner-review defaults (abilities, tool perks, technique mastery, crate items, runes, Dao,
    bloodlines, companions, artefacts, vault contents, inventories) are listed there.
13. **Multi-season economy and compliance:** see `MULTI_SEASON_ECONOMY.md` (free players own every permanent perk
    after 7 seasons at regular hours, 13 casual) and `MINECRAFT_COMPLIANCE.md` (paid gameplay advantages and paid
    random rewards need an owner decision before launch). `/jade history` added.

## 11. How to reproduce

```powershell
.\gradlew build                                                         # 120 unit tests
.\gradlew simulate --args="--seeds 10 --label new --sensitivity"        # economy (sim/results/new/summary.md)
py dev\devenv.py setup ; py dev\devenv.py deploy ; py dev\devenv.py server ; py dev\devenv.py client
py dev\devenv.py rcon "abyss buildspawn confirm"                       # once: mine, farm, pond, warps
py dev\devenv.py e2e loop                                               # 28 steps
py dev\devenv.py bots 9 ; py dev\devenv.py e2e multi ; py dev\devenv.py e2e load 60 8
py dev\devenv.py tour complete                                          # screenshots of every menu and animation
```
