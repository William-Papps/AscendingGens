# Phase 22C: Island Top 2

## How trophies work now
- **Three races:** **Money**, **Tokens** and **Pearls** earned by each island's team. It counts everything the team earns: mining, farming, fishing, gens and so on.
- **Trophies per race:** **#1 gets 100 trophies**, #2 gets 99, #3 gets 98, and so on down to #100, who gets 1. An island needs to have earned something in a race to be in it.
- **Max 300 trophies:** you only get 300 by being #1 in all three races.
- **The Island Top ranks islands by total trophies.** If two islands tie, the one that earned more Money goes first.
- **The board updates every 5 minutes** (it was 15). Set `trophies.update-minutes` in `config.yml` to change it.
- **Replaces the old system:** the old 100 earning goals per currency are gone, so `trophies.<currency>.first/last` in `config.yml` no longer do anything.

## /istop
- **Shows the top 12 on a podium:** #1 on top, #2 and #3 below it, then #4 to #12.
- **Custom textures with the pack:**
  - #1, #2 and #3 are gold, silver and bronze cups with their number; the gold cup has a moving shine.
  - #4 to #12 are numbered medals.
  - The tabs are trophy cups in each currency's colour.
  - The info book and the update hourglass have their own pictures too.
  - Without the pack, each island shows its owner's head.
- **Tabs at the top:** **Overall Trophies**, **Money Race**, **Tokens Race** and **Pearls Race**. A race tab shows the top 12 by that currency, with how much they earned and the trophies it gives them.
- **Hover an island** to see its owner, team, total trophies, and for each race its place, its trophies and how much it earned.
- **Your Island** (your head, bottom middle) shows:
  - your place and trophies;
  - your place in each race, and how much more you need to earn to pass the island above you;
  - how many trophies you need to pass the next island overall.
- **Admins:** `/istop refresh` updates the board right away.

## Scoreboard
- **A new sidebar line:** `▪ Is Top: #3 | 🏆 245`. It shows "Unranked" until your island has trophies, and "No island" if you have none.
- **Existing servers get it automatically:** your `config.yml` gets the line once, in place of the blank line under Multi. Your other lines stay as they are.
- **Placeholders:** `<istop_place>` and `<istop_trophies>`. Use them anywhere in `scoreboard.lines`.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** upload `resourcepack/AbyssalGens-Pack.zip`, and set the new SHA-1 in `config.yml`:
   `39267e99eacfbd0aa8a425cad1c1df4c8dcdef5f`

## Test
1. **Refresh:** run `/istop refresh`, then `/istop`. Check the podium shows the cups and medals, and hover an island.
2. **Race tabs:** click Money, Tokens and Pearls. #1 should say 100 trophies, #2 99, and so on.
3. **Totals:** on Overall, check each island's trophies equal its three race trophies added together.
4. **Your Island:** hover your head at the bottom and check your places and the "Earn ... more to pass" lines.
5. **Scoreboard:** check the sidebar shows your Is Top place and trophies.
