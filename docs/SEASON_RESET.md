# Season reset

> Implemented 2026-12-13 to the owner's multi-season model (`MULTI_SEASON_ECONOMY.md`): every season starts from
> zero, but Celestial Jade and everything bought with money or Jade stays, and the season's Jade allowance can be
> earned again. Policy file: `src/main/resources/season-reset.yml`. Code: `com.ascendinggens.season`.
> The monetisation configuration was not changed.

## 1. What carries over (default policy)

Purchased entitlements are **always kept**: the code refuses to reset them even if the file says so.

| System | Default | Why |
|---|---|---|
| Celestial Jade | keep (purchased) | the currency players buy and save across seasons |
| Store rank (Disciple … Emperor) | keep (purchased) | 1-week crate ranks expire by themselves |
| Gamepasses (Extra Pet Slot, Extra Ring Slot, 9x Hatch) | keep (purchased) | permanent store items |
| Pet slots bought with Jade | keep (purchased) | permanent store items |
| AFK pad levels | keep (purchased) | bought with Jade |
| Cosmetics, settings | keep | not progression |
| Kit claims (cooldowns) | keep | resetting would allow a second claim |
| Global boosters still running | keep | bought with Jade, benefit everyone |
| Abilities (Monthly Crate) | keep — **owner review** | won with Jade-bought keys |
| Tool perk, unused Perk Tickets, Save Perks | keep — **owner review** | bought with Jade |
| Technique mastery (evolution stages) | keep — **owner review** | visual only; gives veterans a permanent goal after all perks are owned |
| Currencies (Spirit Stones, Qi, Spirit Pearls, Soul Shards) | reset to starting balances | seasonal |
| Prestige, levels, Insight, Prestige Points and shop, selections | reset | seasonal |
| Enchants, tools (levels, skins, stages, Ascends) | reset | seasonal |
| Domains (worlds, generators, upgrades, teams, player warps, mutations), Gen Slots, Overclock | reset | seasonal |
| Pets, pet index, armor, rings | reset | seasonal (bought slots stay) |
| Unopened crate keys, stored potions/boosters | reset — **owner review** | seasonal, but some keys were bought with Jade |
| Milestone claims | reset | the season's Jade allowance can be earned again |
| Stats (blocks, crops, fish, spent) | reset | season leaderboards |
| Starter generators | given again | each season starts the same |
| Momentum | reset | seasonal |
| Runes, Dao Mastery, bloodlines, companions, artefacts | reset — **owner review** | seasonal power; the economy was tuned on a fresh start |
| Spirit Essence, constellations, Collection Log claims | reset | seasonal (Collection Log Jade can be earned again) |
| Vault contents | reset — **owner review** | the number of vaults is a rank perk and stays; items inside are season items |
| Inventory, armour slots, ender chest | reset on each player's first join of the new season — **owner review** | season items |

Not touched by the reset: punishments, staff data, anticheat flags, staff inventory history, the Jade ledger, the
store and webstore, configs.

**Owner review:** each "review" default is a proposal. Change `action:` in `season-reset.yml` before the reset;
`/agadmin season plan` always shows the policy that will be used.

## 2. Running a reset

```
/agadmin season plan            dry run: the policy, counts, backup size; writes seasons/plan-season-<n>.txt
                                and prints a one-time confirmation code (valid 10 minutes)
/agadmin season confirm <code>  runs it
/agadmin season status          season number, last resets, backups, an unfinished reset
```

What `confirm` does, in order:
1. Checks the code: it must be the latest plan's code, unexpired, for the next season, and no reset may be unfinished.
   A code works once; a second `confirm` with it is refused. A finished season can't be reset again.
2. Kicks everyone and **blocks joins** until it is done.
3. Saves all player data, profiles, vaults, Momentum and every world.
4. Writes **one backup zip**: `backups/season-<n>-to-<n+1>-<time>.zip` (plugin data, every Domain world, the main
   world's player files with inventories and ender chests). Nothing is reset if the backup fails.
5. Writes the final standings for the season's rewards: `seasons/season-<n>-results.txt` (Domain Top, prestige,
   Spirit Stones top 10). Domain Top Celestial Jade is given by hand (`credits give`).
6. Records the reset as in progress in `season-state.yml`, then resets the players a few per tick, journaling each
   finished player.
7. Cleans up player warps, advances the season number (the season Jade allowance starts again), opens joins.

## 3. Recovery

* **Undo a reset:** `/agadmin season restore latest` (or a zip name), then stop and start the server. The restore runs
  at startup, before any world loads. Every file and folder it replaces is moved to `backups/pre-restore-<time>/`
  first, so a restore can be undone too. Each zip entry is checked before anything moves; if extraction fails,
  everything is put back. `/agadmin season restore cancel` unschedules it.
* **A crash during a reset:** at startup the unfinished reset is reported and joins stay blocked.
  `/agadmin season resume` continues with the players not done yet (done ones are skipped), or restore its backup.

## 4. Tests (2026-12-13, dev server only)

* Unit (`SeasonResetCoreTest`, `PlayerDataSeasonResetTest`): purchased entitlements can't be reset; missing systems
  are kept; codes are single-use, expire and are bound to one season; an in-progress reset survives a restart and
  blocks a second one; backup round trip with relative paths; an unsafe zip entry changes nothing; the shipped policy
  keeps every purchase and resets the seasonal state.
* In game on the isolated dev server (52 players, 1 Domain), with a test player holding the Emperor rank, 5,000 Jade,
  a gamepass, pet slots, AFK levels, an ability, Perk Tickets, prestige 777, enchants, keys, a milestone claim, a
  Collection Log claim, technique mastery, essence, a vault item and test items in the inventory and ender chest:
  * `e2e seasonprep` → `plan` → wrong code refused → `confirm` → reset in about 1 s → reused code refused;
  * `e2e seasoncheck` (6/6): season advanced; purchases kept; seasonal state reset; Domain world, vault and items gone;
    inventory and ender chest cleared on join; a milestone pays Jade again; results and backup written;
  * `restore latest` + restart → `e2e seasonrestored`: season 1, prestige, Jade, milestone claim, Domain world, vault,
    inventory and ender chest all back;
  * an unfinished reset (journal written, server restarted): reported at startup, join refused, `confirm` refused,
    `resume` finished it.
  * Afterwards the dev data was put back from a separate copy, and the 28-step gameplay loop passed again.
* Found and fixed during testing: the restore refused the server's relative world folder (now absolute paths, every
  entry checked before anything moves, rollback on failure); the season counter wasn't in the first backup (now
  saved before every backup, and a restore of an older zip resets it); the results used cached leaderboards (now
  read from the saved player files).

## 5. Before a real reset

1. Confirm or change the owner-review defaults in `season-reset.yml`.
2. Announce it (players should open their keys and use their potions; vault and inventory contents don't carry over).
3. Check free disk space for the backup (the plan shows its size), and copy the newest zip off the machine afterwards.
4. Give the Domain Top Celestial Jade from `seasons/season-<n>-results.txt`.
