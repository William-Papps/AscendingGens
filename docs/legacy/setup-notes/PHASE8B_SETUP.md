# Phase 8B – /multi GUI + Prestige Shop rework

## What changed

### /multi is now a GUI
- `/multi` (as a player) opens a 6-row menu. The console still gets the old text output.
- Top row: **Money / Tokens / Pearls / XP** buttons. Click one to see that currency's breakdown.
- The middle rows list every source of that multi: Prestige, Perks, Pets, Rank, Gamepasses, Tools,
  Prestige Shop, Potions, Seasonal Rank. Each one shows its value, what it is, and how to raise it.
- The tool enchant boosts are shown too, and slot 49 shows the total.
- `/multi <player>` still works for looking at someone else.

### Prestige Points: 1 every 10 prestiges
- You now get **1 ✪ every 10 prestiges** instead of 1 per prestige.
- Change it in `gameplay.yml`:
  ```yml
  prestige:
    points-reward: 1    # points given
    points-every: 10    # ... every this many prestiges
  ```
- `/prestige give|set` also gives the right amount of points.

### Prestige Shop upgrades: x1.025 per level, max 250
- Every level now **multiplies** the multi by x1.025: level 100 is about x11.8, and level 250 is about x480.
- Costs: 1 ✪ for levels 1–10, 2 ✪ for 11–20, and so on up to 25 ✪ for 241–250. Maxing one upgrade costs about 3,250 ✪.
- `prestigeshop.yml` is now **version 2**. The old file is backed up as `prestigeshop-old.yml` and replaced automatically.
  New keys: `multi-per-level`, `max-level`, `base-cost`, `cost-step`, `cost-every`.

## ⚠ One-time reset (automatic)
The first time each player's data loads on this version:
- all their Prestige Shop levels are reset to 0
- their Prestige Points are re-granted as `prestige / 10` (for example, P2,345 gets 234 ✪)

This runs once per player and is marked in their data file (`prestige-shop.version: 2`).

## Test checklist
1. `/multi` opens the GUI. Click each currency and check that the sources and total look right.
2. `/multi <otherplayer>` shows their numbers.
3. Check that an existing player's shop levels are reset to 0 and their points equal prestige ÷ 10.
4. `/pshop`: the header says "Every 10 prestiges give 1 ✪", and the lore shows "Next: x… (x1.025 per level)".
5. Buy with left click (+1), right click (+10) and shift click (max). Check that the cost goes up by 1 every 10 levels.
6. Prestige across a multiple of 10 (for example P19 → P20) and check that you get exactly 1 ✪.
7. Check that the Prestige Shop line in `/multi` matches the shop's "Now: x…".
