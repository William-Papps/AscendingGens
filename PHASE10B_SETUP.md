# Phase 10B - Staff ranks, /setrank, /wipe, Island Top

Drop the new `AbyssalGens.jar` into `plugins/` and restart. A new `staff.yml` is created; nothing else needs editing.

## Staff ranks (staff.yml)
Ranks, lowest to highest: **helper, mod, srmod, admin, manager, dev, owner**.
- Every staff tag is an animated gradient (owner is a rainbow), shown in chat, Tab, the scoreboard `<rank>` line and above the head.
- Staff chat messages use the same animated gradient (turn it off per rank with `chat: false`).
- A staff rank is shown **instead of** the store rank. The store rank's multis still apply.
- Change names, symbols or colours in `staff.yml`. These ranks only change how players look; give staff their permissions with LuckPerms as usual.

## Prestige in the rank colours (every rank)
- Chat: the `✦prestige` and the player name use that player's rank colours, animated: staff rank first, then store rank. Players without a rank keep the old purple/white.
- Tab and the head tag: the prestige and name are drawn in the rank colours. This works with your existing `store.yml` with no edits.

## /setrank <player> <rank>  (abyssalgens.admin)
| rank | does |
|---|---|
| `helper` … `owner` | set a staff rank |
| `tide` … `leviathan` (store ranks) | set the store rank |
| `nostaff` | remove the staff rank |
| `member` | remove the store rank |
| `none` | remove both |
Tab-completes players and ranks. Works on offline players and from the console.

## /wipe <player> [confirm]  (abyssalgens.admin)
1. `/wipe Steve` shows what will be wiped.
2. `/wipe Steve confirm` within 30 seconds runs the wipe.

**Wiped:** money, tokens, pearls, shards, XP, levels, prestige, prestige points and shop, enchants, tool upgrades, perks, pets, armor, keys, potions, stats and gen slots. **Their island is deleted.**
**Kept:** store rank, staff rank, gamepasses, seasonal ranks, Credits, and bought pet slots.
A backup of their data file (and island) is saved first to `plugins/AbyssalGens/wipes/`. To undo a wipe, stop the server and copy the backup back into place.

## Island Top
`/istop` (also `/islandtop`, `/topislands`, `/is top`) opens a GUI that ranks islands by the **$ value of every generator placed on them** (shop price × amount, stacks included).
- Top 17 are shown as heads; #1-#3 get gold, silver and bronze.
- Click a head to visit that island.
- The bottom star shows your place, your value, and how much you need to pass the next island.
- From the console, `/istop` prints the top 10.

## Test checklist
- [ ] `/setrank <you> owner`: rainbow tag in chat, Tab and above your head; chat text animated; prestige in rainbow
- [ ] `/setrank <you> tide` then `/setrank <you> nostaff`: store rank shows, and prestige uses its colours
- [ ] `/setrank <you> none`: back to default
- [ ] `/wipe <alt>`, then `/wipe <alt> confirm`: stats reset, ranks kept, file in `wipes/`
- [ ] `/istop` and `/is top`: ranking shows, clicking a head visits the island
