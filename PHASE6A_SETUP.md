# Phase 6A – Levels, Auto Prestige, Progress Bar, Head Tags

## Install
1. Upload `build\libs\AbyssalGens-1.0.0.jar` to `plugins/` and restart (not /reload).
2. `config.yml` updates its scoreboard lines by itself (config-version 4). The line now reads `Prestige: 12 | Lvl 74`.
3. Optional new settings go in `gameplay.yml` under `prestige:`. You don't need them unless you want to change something; the defaults are shown below.
   ```yaml
   first-level: 20       # Prestige 1 needs Level 20
   level-step: 5         # every next prestige needs 5 more levels (25, 30, 35 ...)
   auto-default: true    # auto prestige starts ON for everyone
   progress-bar: true    # boss bar at the top
   vanilla-xp-bar: true  # the green XP bar shows your Level
   ```
4. Optional, in `store.yml` under `nametag:`: `show-self: false` hides your own head tag from yourself.

## How it works now
- **XP becomes Levels.** Farming (and mining and fishing) still gives XP, and XP fills up **Levels**.
  - The scoreboard, the Omnitool and `/level` show your Level.
  - Your Level number appears on the vanilla green XP bar, and the bar fills towards your next Level.
- **Prestige needs a Level:**

  | Prestige | Level needed |
  |---|---|
  | 1 | 20 |
  | 2 | 25 |
  | 3 | 30 |
  | … | +5 each |

  Levels are never spent. A high Level can prestige many times at once.
- **Boss bar at the top** (purple): for example, `Prestige 12 ➜ 13 · Level 74/80 · 62%`. It turns green with **PRESTIGE READY** when you can prestige.
- **Auto prestige** (on by default): while farming you prestige by yourself, every prestige your Level allows at once.
  - Chat announces only every 10th prestige, so it doesn't spam.
  - `/prestige auto` turns it on or off for yourself.
- **Prestiging by hand** (bulk): `/prestige max` does every prestige you can, and `/prestige 10` does up to 10. `/prestige` or `/level` shows your Level, what you need, your % and your auto setting.
- **Head tag:** your rank, `✦ Prestige X • $money` float above every player's head. This tag already existed but was hidden from yourself; you now see your own too (press F5 to see it).

## Existing players
- Players keep their prestige. They start at the Level their prestige needed (P10 → Level 65).
- Any XP they had saved up is turned into Levels when they join. With auto prestige on, they may prestige straight away.
- `/prestige give|set` also raises the player's Level to match the new prestige.

## Pace
- Levels 0–20 take as long as one prestige used to.
- Each block of 5 levels after that takes the same farming as one prestige did before (about 250 crops of your best crop).

## Test checklist
- [ ] The scoreboard shows `Lvl`, the XP bar shows the level number, and the boss bar shows the %.
- [ ] Farming fills the level; at Level 20 you auto prestige to P1, and the next one asks for Level 25.
- [ ] `/prestige auto` off → the bar turns green and says READY → `/prestige max` does several at once.
- [ ] Check your own head tag in F5, and another player's.
- [ ] An old player joins with saved XP and gets the right level/prestige.

## Coming next
- **6B Tool Upgrades like your video:** every skin is its own item in a grid, locked until the one before is bought, with a **Buy Best** button.
- **6C Perks like your video:** Perk Tickets and a ticket shop, Pity Luck (guaranteed Epic+ after X rolls), a Perk Index with tiers I–V and chances, and per-rarity confirmations before a roll replaces your perk.
- **6D Resource pack:** custom textures for every pickaxe, hoe and rod skin.
