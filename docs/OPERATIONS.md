# Operations

Day-to-day running of an AscendingGens server: diagnosing problems, backups, recovery and seasons. Installing and
updating: [`DEPLOYMENT.md`](DEPLOYMENT.md).

## Staff commands (`/agadmin`, permission `abyssalgens.admin`)

Every use is appended to `plugins/AscendingGens/logs/admin.log`: time, sender, command.

| Command | Use it when |
|---|---|
| `/agadmin perf` | The server feels slow. It shows the tick average, 95th percentile and maximum (ms), TPS, heap, online players, Domains (loaded worlds, generator stacks), profiles in memory and unsaved, and the FX budget. |
| `/agadmin economy` | Checking pace: the prestige min, median and max of online players, realms, and Money and Tokens held. Compare with `docs/ECONOMY_SIMULATION.md`. |
| `/agadmin inspect <player>` | A player reports missing progress: realm, runes, Dao, essence, bloodlines, companions, artefacts, constellations, mutations, collection score. |
| `/agadmin modifiers <player> <stat>` | "My multiplier is wrong": every modifier on one stat (money, tokens, xp, generator_value, proc_chance, rune_luck ...) by source and group, with the group caps applied. |
| `/agadmin runes <player>` | Rune reports: kinds, lifetime and stored rolls, energy, upgrades, luck, bonuses, and the counts of Legendary and rarer runes. |
| `/agadmin domain <player>` | Generator reports: stacks, generators by tier, mutated stacks, whether the world is loaded or busy. |
| `/agadmin techniques` | Technique activations and animations played since the server started (per minute). |
| `/agadmin validate` | After editing configs: re-parses every AscendingGens config with the plugin's own parsers and checks caps, realm references, curve powers and that the mine, farm and pond regions exist. |
| `/agadmin backup` | Before risky changes: zips `players/`, `profiles/`, `islands/` and the configs to `backups/data-<time>.zip`. Domain worlds are not included. |
| `/agadmin reset <player> <system\|all>` | Clears one system (or all of them) for a player. A backup goes to `profiles/backups/` first. Note: resetting `collection` lets the player claim the milestones again (a refund). |
| `/agadmin restore <player>` | Restores the last good profile copy (`.yml.bak`). The player must be offline; the current file is backed up first. |
| `/agadmin season dryrun` | Lists what a season reset would touch. **Nothing is changed**, and there is deliberately no execute command (see below). |
| `/agadmin stats` | Online count and FX runtime. |

Other staff tools: `/wipe` (now also resets the AscendingGens profile, backed up first), `/prestige give|take|set`,
`/runes give`, `/fx quality`, `/anticheat`, `/staff`.

## Common problems

| Symptom | Look at | Usual cause, fix |
|---|---|---|
| TPS below 20 | `/agadmin perf` | Generator production is queued at 300 stacks per tick; 1,000 stacks cost about 0.03 ms of mean tick. Look at the players count, the FX budget (`/fx quality reduced`) and other plugins. |
| A player's bonuses look wrong | `/agadmin modifiers <p> <stat>` | A group at its cap, or an expired temporary bonus (Lotus, blessing). |
| "I lost my runes / companions" | `/agadmin inspect`, then `profiles/<uuid>.yml(.bak)`, `profiles/backups/` | A corrupted file is moved aside as `<uuid>.yml.corrupt-<time>` and the `.bak` is used. `/agadmin restore` brings back the last good copy. |
| Mine, farm or pond do nothing | `/agadmin validate` | The regions aren't set: build the world (`/abyss buildspawn confirm`) or set them with `/abyss setregion`. |
| Config change did nothing | console on reload; `/agadmin validate` | YAML error (the plugin keeps the defaults), or a `version:` bump replaced the file (the old one is kept as `<name>-old.yml`). |

## Backups and recovery

* **Automatic:**
  - Profiles are written atomically (temp file and move) every 60 s when changed, on quit and on shutdown; the
    previous good copy is kept as `.yml.bak`.
  - Player data is saved every `autosave-minutes` (5) and on quit.
  - A rune upgrade, which takes Tokens from player data and stores the level in the profile, saves both
    immediately. A hard kill was tested (`py dev\devenv.py e2e crashprep` / `kill` / `crashcheck`): cost and level
    stay together.
* **What a crash can lose:** at most 5 minutes of currencies and 1 minute of AscendingGens progress, never
  half of a purchase.
* **Daily:** `/agadmin backup`, plus a copy of the Domain world folders (`island_*`) with the server stopped.

## Store changes (2026-12-13)

* Ranks top out at ×2. Existing `store.yml` files are patched once (`patches.rank-multis-2x`); the log says so.
* The 2x Money, 2x Tokens and +50% Pearls gamepasses were removed. Players who own one get its Credits back once, on
  join (`retired-gamepasses`, logged as `Refunded ... for the retired gamepass ...`).
* On Tebex, delete any package that runs `abyss gamepass {player} double_money`, `double_tokens` or `pearl_boost`:
  those ids are refused now.

## Season Credits

Fixed rewards (milestones, Collection Log, any Credits prize in a crate or kit) give at most `season-credits.cap`
(3,000) Credits per player per season. When a new season starts, raise `season-credits.season` in `config.yml` by
one and run `/abyss reload`: everyone's allowance starts again. Credit Finder enchants, GG waves, webstore packs, `/pay`
and refunds are never capped. Domain Top Credits at the end of a season are given by hand (`credits give`).

## Seasons

There is no season reset command on purpose. Before one exists the owner has to decide what carries over:
- titles;
- the Collection Log;
- cosmetics;
- Credits and ranks, which are always kept.

`/agadmin season dryrun` shows the scope today:
- every player data file (prestige, currencies, enchants, tools);
- every AscendingGens profile;
- every Domain and its world.

When it is decided:
1. Implement the reset as a separate, backed-up, two-step command.
2. Test it on the dev server (`py dev\devenv.py`).
3. Run `/agadmin backup` and copy the worlds before using it live.

## Logs

* `logs/latest.log`: plugin warnings, such as corrupt profiles, failed saves and config fallbacks.
* `plugins/AscendingGens/logs/admin.log`: every `/agadmin` use.
* The anticheat's flags: `/anticheat`.
