# Phase 23A: ability copies, Monthly crate changes, Player Vaults

Your request is split into three parts:
- **23A (this one):** ability copies, the Monthly crate changes, and Player Vaults.
- **23B (next):** fishing luck. Fish rarities from Common to Secret, a server announcement for Secret catches, and 3D block fish that pop out of the water showing their rarity and Pearls.
- **23C (after that):** fishing minigames. Each is worth about 2 minutes of fishing and scales with your multi.

## Abilities: duplicates are copies, not Credits
- **A duplicate ability no longer turns into Credits.** If you right-click an **Ability Voucher** for an ability you already own, nothing is used up. It stays in your inventory as a **copy** you can trade or give to a player who doesn't have it.
- **The Ability Crate** still picks an ability you don't own yet. Once you own all 6, it gives a voucher copy of a random ability to trade, instead of Credits.
- **The same goes for** `prizes-as-items: false`: a duplicate ability gives a voucher copy, not Credits.

## Monthly crate (crates.yml version 6)
The chances still add up to exactly 100%:

| Prize | Chance |
|---|---|
| 1,000 Credits | 0.5% |
| 2,750 Credits (new) | 0.1% |
| 1-week Tsunami (3rd highest rank, new) | 1% |
| 1-week Riptide (4th highest rank, new) | 2% |

- **Removed:**
  - the 50, 150 and 500 Credits prizes;
  - the 1-week **Leviathan** and **Kraken** ranks.
- **Where the freed chance went:** the OP potions, Shards and the 25 Perk Tickets prize are a bit more likely.
- **Unchanged:** Abilities (12%), global boosters, and the permanent Tide and Coral ranks.

`crates.yml` is now version 6. Your old file is saved as `crates-old.yml`.

## Player Vaults (/pv)
- **`/pv`** opens your vaults (also `/pvs`, `/vault` and `/vaults`). **`/pv 3`** opens vault 3 straight away.
- **Each vault holds 54 slots.** Better ranks open more vaults:

| Rank | Vaults |
|---|---|
| No rank | 1 |
| Tide | 2 |
| Coral | 3 |
| Riptide | 4 |
| Tsunami | 5 |
| Kraken | 7 |
| Leviathan | 10 |
| Admins | 10 |

- **1-week ranks from crates count too.** When a rank runs out, the extra vaults lock but **keep their items**, and they open again when you get the rank back.
- **The `/pv` menu** shows each vault, how full it is, and which rank unlocks the locked ones.
- **Admins:** `/pv <number> <player>` opens another player's vault, even when they're offline.
- **The Omnitool, the Collector and locked armor can't be put in a vault,** the same as chests.
- **Saved in** `plugins/AbyssalGens/vaults/<uuid>.yml`. `/wipe` does **not** empty vaults.
- **Settings:** the `vaults:` section of `config.yml` sets `default`, `admin` and `ranks`. Older configs don't have it and use the numbers above.
- **If another vault plugin also uses `/pv`,** use `/vault`, or remove the other plugin.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change. Keep SHA-1 `39267e99eacfbd0aa8a425cad1c1df4c8dcdef5f`.

## Test
1. **Ability copy:** with an ability you own, take its voucher from a Monthly crate preview (admins can right-click a crate in `/crates` and take a prize). Right-click the voucher: it should say you own it and stay in your inventory. Give it to a player without that ability and have them claim it.
2. **Monthly preview:** check 1,000 Credits shows 0.5% and 2,750 Credits 0.1%, the 1-week ranks are Tsunami and Riptide, and there's no Leviathan or Kraken.
3. **Vaults:** `/pv`. Check the number of open vaults matches your rank. Put items in vault 1, close it, rejoin, and check they're still there.
4. **Locked vault:** click a locked vault and check it says which rank you need.
5. **Admin:** `/pv 1 <player>` opens their vault.
