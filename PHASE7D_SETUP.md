# Phase 7D – Prestige Shop

## What's new
- **Prestige Points (✪).** Every prestige gives **1 Prestige Point**, including auto and bulk prestiges and `/prestige give`.
  - Existing players start with **1 point for every prestige they already have**.
  - The prestige message, `/prestige`, and the scoreboard placeholder `<prestige_points>` show your points.
- **Prestige Shop: `/pshop`** (also `/prestigeshop`, `/pstore`, `/prestige shop`).
  - Three permanent multis: **Money Multi**, **Token Multi** and **Pearl Multi**.
  - Each gives **+x0.1 per level**, up to level 100 (**x11**).
  - Level 1 costs 1 ✪, and each level costs 8% more than the one before. Level 100 is about 2,000 ✪, and maxing one multi costs about 25,000 ✪ in total.
  - Left-click buys +1, right-click +10, shift-click as many as you can afford.
  - They show as **"Prestige Shop"** in `/multi` and multiply with everything else. Money Multi also boosts collector sales.

## Settings
- `prestigeshop.yml` is new. You can change the name, reward (MONEY/TOKENS/PEARLS/XP), icon, slot, per-level, max-level, base-cost and cost-growth for each upgrade, or add an XP Multi the same way.
- In `gameplay.yml`, `prestige.points-per-prestige: 1` sets how many points each prestige gives (the default is 1 if the key is missing).

## Admin
- `/abyss ppoints <player> <amount>` gives Prestige Points (a negative amount takes them).

## Setup
Upload `build\libs\AbyssalGens-1.0.0.jar` and restart. `prestigeshop.yml` is created automatically.

## Test checklist
- [ ] `/prestige` shows your Prestige Points, and existing players have one per prestige.
- [ ] A prestige gives +1 ✪ (with a chat line on manual prestige).
- [ ] `/pshop`: buy Money, Token and Pearl Multi with left, right and shift click. The cost rises and the multi goes up.
- [ ] `/multi` shows a "Prestige Shop" line, and earnings go up to match.
