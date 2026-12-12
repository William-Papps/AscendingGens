# AbyssalXGens: better rank perks, rank commands, player warps, kits v2

Every number and node is in PLAYER_COMMANDS.md. This file covers what changes on the server and how to test it.

## Install

1. Upload the new `AbyssalGens-1.0.0.jar` and restart. There's no resource pack change.
2. On the first start the plugin updates your files once:
   - **`store.yml`:** each rank gets a `perks:` block, and a `default-perks:` block is added for players with no rank. Your multis, prices and colours stay. It's marked done under `patches.rank-perks`.
   - **`kits.yml`:** a version 1 file gets the new kit rewards. Cooldowns stay. The file goes to version 2 and isn't touched again after that.
   - **`pwarps.yml`:** a new file for player warps.
3. Check the console for these lines: `kits.yml: new rewards for the kits [...] (version 2)`.

## What changed for players

- **New rank commands:** `/fly`, `/feed`, `/nick`, `/fix hand|all`, `/enderchest`, `/craft`, `/sell hand`, `/sell all`. Without the rank, each one says which rank it needs.
- **`/sell` on its own now sells only the Collector.** Inventory drops need `/sell hand` (Tide+), `/sell all` (Riptide+), or a Sell Wand.
- **Player warps:** `/pwarps` and `/pwarp`. Warps can only be set on your own island, and visitors can't build or open anything there.
- **Pet slots:** rank slots go on top of the 8 you can buy (up to 14). In `/pets`, click the Pet Slots name tag to see slots 9-14.
- **Pet and ring storage limits.**
  - No rank: 50 pets and 15 rings. Ranks get more.
  - When storage is full, hatching stops, and mining doesn't find new rings. A message says so, at most once a minute for rings.
  - Players already over the limit keep everything.
  - Ring Boxes still open even when storage is full.
- **Extra gen slots from the rank:** they show in `/genslots` and the gen menus, and they go away if the rank runs out. Bought slots are never touched.
- **`/store` → Ranks:** each rank now lists its vaults, warps, pet slots, storage, gen slots, commands and kit.

## Test checklist (Minehut)

1. **No rank:** join with a player who has no rank.
   - `/fly` and `/fix hand` say "you need Tide".
   - `/pwarps` opens the menu (empty is fine).
   - `/pwarp set test` on your island says player warps come with ranks.
2. **Tide:** `lp user <you> parent add tide`, then wait 2 seconds.
   - `/fly` works. `/feed` works.
   - `/nick Test_Nick` changes your name in chat and tab. Hovering the name in chat shows the real name. `/nick off` puts it back.
   - `/genslots` shows 15 more slots.
   - `/pets` shows 2 more slots.
   - `/sell hand` while holding gen drops sells them. `/sell all` says you need Riptide.
3. **Player warps (still Tide):**
   - On your island: `/pwarp set shop`. In spawn, `/pwarp set x` is refused.
   - With a second account, `/pwarp shop` gets you onto the island. Try to break a block or open a chest: it's blocked.
   - A third `/pwarp set` on Tide is refused (Tide has 2).
4. **Rank runs out:** `lp user <you> parent remove tide`.
   - Within 2 seconds flight turns off with a message, and the extra gen slots and pet slots go.
5. **Kit:** `lp user <you> parent add kraken`, then `/kit claim`. You get 40 Common, 30 Rare, 25 Epic and 20 Legendary keys, 1 Monthly Crate, and a 10 Perk Ticket voucher.
6. **Nodes:**
   - `lp user <you> permission set abyssalgens.command.fly false` turns `/fly` off even on Kraken.
   - `lp user <you> permission set abyssalgens.pwarps.20 true` gives 20 warps.
   - `lp user <you> permission set abyssalgens.command.pay false` blocks `/pay`.
7. **Store:** `/store` → Ranks. Each rank shows the new perk lines, its commands and its kit.

## Notes

- **EssentialsX:** if it's installed, it may own `/fly`, `/feed`, `/nick`, `/fix`, `/enderchest` and `/craft`. Add them to Essentials' `disabled-commands`, or use `/abyssalgens:fly` and the like.
- **`pets.yml` `max-pets` is no longer used.** Pet storage now comes from `store.yml` `perks.pet-storage` (`default-perks` for no rank).
- **The offline test harness** covers 538 checks: kits v1 → v2, every rank's perks, the LuckPerms nodes, every command node in plugin.yml, nick rules, the fly take-away, and player warp rules and saving. The island teleport, the menus and the item effects (`/fix`, `/ec`, `/craft`, `/sell hand`) need an in-game test.
