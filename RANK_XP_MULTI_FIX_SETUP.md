# Rank XP multis + scoreboard Multi fix

## Rank XP multis
Store ranks now boost XP. The top rank gives x2.0, then each rank below gives 0.2 less:

| Rank | XP multi |
|---|---|
| Leviathan | x2.0 |
| Kraken | x1.8 |
| Tsunami | x1.6 |
| Riptide | x1.4 |
| Coral | x1.2 |
| Tide | x1.0 (no XP boost) |

- Your existing `plugins/AbyssalGens/store.yml` gets an `xp:` line added to each rank **once**, on the first start with this jar. The plugin writes `patches: rank-xp: true` at the bottom so it never runs again.
- After that you can change any rank's `xp:` value by hand and reload or restart.
- The /store rank buttons now list the XP multi next to Money, Tokens and Pearls. It also counts in `/multi` under "Rank".

## Scoreboard "Multi: x0" fix
The multiplier cache had a bug: the "never worked out yet" marker overflowed, so a player's cached totals stayed at 0. That's why the scoreboard showed `x0` while `/multi` (which lists each source on its own) looked right. Any reward that read the cached total could also have been multiplied by 0. Now the totals are always worked out the first time they're needed.

## Test
1. Upload the new jar and restart.
2. The scoreboard Multi line should show your real Money multi (with Leviathan, at least x3).
3. Open `/multi` and click XP: the Rank row should be x2.
4. Mine or farm for a bit and check that Tokens and XP go up as normal.
