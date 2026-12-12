# Phase 14E - Island worlds, teams, /istop, /is upgrades

Drop the new `AbyssalGens.jar` into `plugins/` and restart.

## 1. Every island is its own world
- A new island gets its own void world, named `island_<owner id>_<time>`, with the plot in the middle.
- An island world is **loaded when someone goes there** and **unloaded after 2 minutes empty**. While it's unloaded, its generators keep going straight into the collector, as before.
- If you log out on your island, you're put back on your island when you log in.
- Deleting an island (`/is delete`, or `/wipe`) deletes its world folder too.

### Old islands are moved automatically
On the first start, every island from the old shared `islands` world is copied into its own world:
- one island at a time, about 2 seconds each;
- same coordinates, so homes, gens and the collector stay where they were;
- chests, hoppers and the rest of their contents come along;
- entities (armor stands, item frames) are **not** copied.

While an island is being moved, `/is home` says "still being set up". The console logs `Moved <name>'s island into its own world` for each island.

When all of them are done, the old `islands` world is unloaded. You can delete its folder once you've checked a few islands.

## 2. Islands are private
- `/is visit` is gone, and clicking an island in `/istop` no longer teleports you.
- Any teleport into someone else's island world is cancelled with "You can't teleport to other players' islands". That includes `/tp`, `/tpa`, Essentials homes, and anything else.
- Only the team and admins (`abyssalgens.admin`) can go in.

## 3. Teams (max 3, owner included)
| Command | Who | |
|---|---|---|
| `/is invite <player>` | owner | invite (clickable Accept / Deny, lasts 60 s) |
| `/is accept` / `/is deny` | invited player | |
| `/is team` | team | list members, with who's online |
| `/is kick <player>` | owner | remove a member (sent to spawn if on the island) |
| `/is leave` | member | leave the team |

- You can't join a team if you own an island or are already on a team.
- Members can build, open the collector (the money goes to whoever sells), upgrade gens, pick them up, and use `/is home`.
- **Gen Slots are the owner's.** Placing or adding generators needs the owner online.
- Auto-sell pays the owner if they're online, otherwise an online member.
- Only the owner can rename, set the home, invite, kick or delete.
- Team size is `team.max-size: 3` in `islands.yml`.

## 4. /istop: Money, Tokens or Pearls earned
- Three boards: **Money Earned**, **Tokens Earned** and **Pearls Earned**. Switch with the tabs at the top of the GUI, or use `/istop tokens` or `/istop pearls`.
- An island's score is everything its team earns while on the team: mining, farming, fishing, generators, crates and the rest.
- Admin `/money give`, `/tokens give` and `/pay` don't count.
- Old islands start their Money board at what their collector had already sold. Tokens and Pearls start at 0.

## 5. /is upgrades: a Pearl skill tree
There are four branches, each a path of 10 nodes climbing up the menu. A node needs the one below it.

| Branch | Per node | Maxed |
|---|---|---|
| Money | +15% | **x2.5** |
| Tokens | +15% | **x2.5** |
| Pearls | +15% | **x2.5** |
| Gen Speed | +7.5% | **+75%** |

- Node costs (about x12.9 each): 100K, 1.29M, 16.7M, 215M, 2.78B, 35.9B, 464B, 5.99T, 77.4T, then **1Qa** Pearls for the 10th. Every branch has the same prices.
- Anyone on the team can buy with their own Pearls. The whole team gets a message.
- The Money, Tokens and Pearls multis count for everyone on the team, everywhere. They show in `/multi` as "Island Upgrades".
- Gen Speed adds extra generation cycles. At +75% that's 7 extra drops for every 4 cycles, spread out. `/is info` and the gen menu include it.

## Test checklist
- [ ] Restart: the console shows old islands being moved, and `/is home` lands where your island was, with gens working
- [ ] `/is create` on a fresh player: a new world is built and you're teleported there
- [ ] `/tp` to someone else's island as a normal player: blocked
- [ ] Invite, accept, build as a member; kick and leave; a 4th invite says "team full"
- [ ] `/istop`: tabs switch between Money / Tokens / Pearls; earning raises your island's score
- [ ] `/is upgrades`: buy Money I, and `/multi` shows Island Upgrades x1.15. Locked nodes can't be bought
- [ ] Leave your island for 2+ minutes: the world unloads (`/mv list` or the console) and gens still fill the collector
