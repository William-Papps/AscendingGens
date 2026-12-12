# Phase 40: Island Top restyle

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-1.0.0.jar` to `/plugins` and delete the old jar.
3. Start the server.

No config or resource pack changes.

## What changed
`/istop` now looks like your screenshot, using Money, Tokens and Pearls.

**The menu**
- It's called **Island Top** and has gray glass panes.
- The top 12 islands show as their owners' heads: #1–#7 on row 2 and #8–#12 on row 3.
- Each head's stack count is its place.
- The medal and cup textures on the places are gone, so the heads show like in the picture. The tab, info and clock buttons keep their pack icons.

**Hovering an island shows its card:**
```
[!] Island: Shmilly11 (#1)
────────────────
Total Points:
 - 298 Points
────────────────
Members:
 - Shmilly11 (Leader)
 - Ioannou113 (Member)
────────────────
Stats:
 - Money Earned: 100 Points
   ($307.2T Money, 1st)

 - Tokens Earned: 99 Points
   (1.6M Tokens, 2nd)

 - Pearls Earned: 99 Points
   (293.8K Pearls, 2nd)
────────────────
```
- Islands only have a Leader (the owner) and Members, so those are the two roles shown.
- An island with no earnings in a stat shows `0 Points` and `unranked`.

**"Trophies" are now called "Points"** in `/istop`, the new #1 broadcast and the console list. The scoring hasn't changed:
- In each stat, 1st gets 100 Points, 2nd 99, down to 100th with 1.
- 300 Points is the most an island can have.
- The scoreboard line still shows the 🏆 number.

**Bottom rows**
- Row 5 has the tabs: Total Points, Money Earned, Tokens Earned and Pearls Earned. A tab sorts the board by that stat, and the card then also shows the island's overall place.
- Row 6 has:
  - **How Points Work** (book)
  - **Your Island**: your card plus a "To Move Up" section with how much more you need to pass the island ahead in each stat and overall
  - **Next Update** (clock, click to refresh)

## Test
- [ ] `/istop` opens with gray panes, and the top islands are heads on rows 2 and 3.
- [ ] Hovering a head shows the card above, with the right members and numbers.
- [ ] Each tab re-sorts the heads, and the header shows that stat's place.
- [ ] Your Island shows your card and the To Move Up lines. A player with no island sees "You don't have an island yet".
- [ ] `/istop refresh` (admin) says "Island Top Points updated".
