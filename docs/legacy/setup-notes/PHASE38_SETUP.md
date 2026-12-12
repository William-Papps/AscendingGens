# Phase 38: store ranks are LuckPerms groups

(Phase 37 has been undone. Cosmetics work the same as after Phase 36.)

## Install
1. Stop the server.
2. **Back up first.** Download `plugins/LuckPerms` and `plugins/AbyssalGens` from the Minehut File Manager.
3. Upload `build/libs/AbyssalGens-1.0.0.jar` to `/plugins` and delete the old jar.
4. Start the server.

No yml files are replaced.

## What changed
The store ranks (**Tide, Coral, Riptide, Tsunami, Kraken, Leviathan**) are LuckPerms groups now. LuckPerms decides who has which store rank, and the multipliers and perks follow the player's LuckPerms group.

**The groups are created automatically.** On start, the plugin creates the LuckPerms groups `tide`, `coral`, `riptide`, `tsunami`, `kraken` and `leviathan` if they're missing. If you want a store rank tied to a group with a different name, add `group: <name>` under that rank in `store.yml`.

**Where store ranks come from:**

| Where | What happens in LuckPerms |
|---|---|
| A crate gives a permanent rank | The player is added to that group |
| A crate gives a timed rank (1 week) | A **temporary** group. A second one adds another week |
| Buying a rank in `/store` | The player is added to that group |
| `/abyss setrank <player> <rank\|none>` | Sets that group (`none` removes their store rank) |

A permanent store rank always replaces the old one, so a player only ever has one. **None of their other groups (staff and so on) are touched.**

**You can also just use LuckPerms:**
```
lp user <player> parent add kraken            (give Kraken)
lp user <player> parent remove kraken         (take it away)
lp user <player> parent addtemp tsunami 7d    (Tsunami for a week)
```
Changes take effect within 2 seconds, and the player gets a message like "Your rank is now Kraken". Multipliers update straight away.

**Existing ranks move over automatically.** The first time each player joins after the update, the rank the plugin saved for them (and any timed crate rank, with the time left) is added to LuckPerms. Nothing is removed, so if you already gave someone a higher rank in LuckPerms, that one counts. The console logs each move, for example `Moved the store rank of <uuid> into LuckPerms (kraken)`. Players who never join again keep their old rank in the plugin's file until they do join.

**Offline players:** the plugin keeps a copy of each player's LuckPerms store rank, so `/abyss setrank` and leaderboards still work while they're offline.

If LuckPerms is ever removed, the plugin goes back to keeping the ranks itself.

## Test
- [ ] Start the server. `/lp listgroups` shows tide, coral, riptide, tsunami, kraken and leviathan.
- [ ] Join on an account that had a store rank. `/lp user <you> parent info` now shows that group, and the console logged the move.
- [ ] `/abyss setrank <you> kraken`. `parent info` shows **kraken** only (the old store group is gone), and your staff group is still there.
- [ ] `/lp user <you> parent remove kraken`. Within 2 seconds you get "You no longer have a store rank", and `/multi` no longer shows the rank multi.
- [ ] `/lp user <you> parent add tide`. Within 2 seconds "Your rank is now Tide", and the multis match Tide.
- [ ] Open a crate rank prize (a 1-week rank). `parent info` shows it as temporary with about 7 days left. A second one makes it about 14 days.
- [ ] Buy a rank in `/store`. The LuckPerms group changes to it.
- [ ] Restart the server. Ranks are still right.
