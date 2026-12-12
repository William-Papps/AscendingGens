# Phase 29B: Flight stays on after teleports

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`.

No configs need changing.

## What changed
If a player can fly (for example with `/fly`), they keep flying after any teleport, including:
- `/spawn`
- `/is` and island visits
- warps
- portals
- moving between worlds

How it works:
- Flight is turned back on 1 tick after the teleport, and again 5 ticks after. The second pass catches plugins that turn flight off a moment later.
- If the player was in the air when they teleported, they keep hovering.
- It only restores flight for players who could fly before the teleport. It never gives flight to anyone new.
- It does nothing if the player's gamemode changed during the teleport.

To turn it off, add `keep-flight-on-teleport: false` to `config.yml`. It is on by default, and your existing config doesn't need the line.

## Test
- [ ] `/fly`, then `/spawn`: you are still flying.
- [ ] `/fly`, then go to your island and back (this changes worlds): you are still flying.
- [ ] A player without fly does not get it from teleporting.
