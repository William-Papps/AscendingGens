# Phase 28A: Performance pass 2

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`.

No configs change, and the resource pack is unchanged.

## What changed (every feature stays the same)
| What | Before | Now |
|---|---|---|
| **Farm re-sync** (fixes the crop view) | Phase 27A broke the old fix: anyone who had mined got the farm re-sent every 2 s (up to ~6,500 blocks each time) | Again only while your crops are regrowing (plus a safety pass every 30 s). Players are spread over the 2 s instead of all in one tick. |
| **Mine view** (on arrival, chunk loads, selector changes) | ~113,000 fake ore blocks per player. Every block of the 15-deep pit was read and sent again for each player. | Only blocks that can actually be seen are sent. That's the top of the mine, since buried blocks are covered by solid ones. That is roughly 10× fewer. |
| **Mine/farm block reads** | Every block read again, for every player, every time | Read once per chunk and remembered. Updated by itself when staff build there, when `/abyss buildspawn` or `fixzones` runs, and every 5 minutes. |
| **Fake block data** | A new block object for every single block sent | One shared copy per block type |
| **Sidebar** | All 15 lines re-parsed for every player every 0.5 s, all players in the same tick | A line is only re-parsed when a number in it changed. Players are spread over the 10 ticks. |
| **Tab header/footer** | Parsed separately for every player, 3× a second | Parsed once for everyone (it's the same text) |
| **Action bar** (every mined block, crop, fish, AFK payout) | Full text parse every time, and each version stored in the text cache | Built directly. Only an AFK or fishing tag is still parsed. |
| **Prestige boss bar, AFK boss bar** | Re-parsed up to 4×/s | Only when the text changed |
| **Text cache** | Filled up with one-off texts (action bars, proc lines, TPS) and then wiped | One-off texts skip it, so fixed texts (menus, lore) stay cached |
| **Anticheat movement check** | Read up to 30 blocks on every move/look packet (20/s per player) | Reuses the last result for look-around packets and for the previous position |
| **Generator drops** | Name text parsed for every gen every cycle, and the item rebuilt each time | Name built directly, and one ready-made item per tier |
| **Generator cycles** | Every island in the same tick every 5 s (a lag spike) | Spread over the 5 s. Each island still drops once per 5 s. |
| **Island saves** | All islands turned into file text on the main thread in one tick | A few islands per tick, and the text is made on the save thread |
| **Player autosave** | Every player saved in the same tick | 5 players per tick |
| **Pets** | Config read for every pet, 10× a second | Once per update |

## Test
- [ ] Mining: the ore shows as yours, mined blocks turn into bedrock for you only, and they come back. Walk away and back, and switch ore in the selector: the mine looks right everywhere.
- [ ] Look along the pit edges and walls: no stray plain stone where your ore should be.
- [ ] Farming: harvest, the crops regrow, and standing in the farm still looks right.
- [ ] The sidebar numbers still update (money, tokens, prestige, multi, Is Top).
- [ ] The tab header animates and the footer shows TPS/MSPT.
- [ ] The action bar shows gains, momentum ⚡, procs and the AFK tag as before.
- [ ] Gens still drop every 5 s with the "Name xCount" label, `/sell` works, and auto-sell works.
- [ ] Restart the server: islands and player data are saved.

## If it still lags
Install **spark** (`/plugins` on Minehut), run `/spark profiler start`, play for 5 minutes, then `/spark profiler stop`, and send me the link. It shows exactly what is using the time.
