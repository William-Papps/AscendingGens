# Phase 16C: the new-player tutorial

This is part 3 of 3, the last part of this update.

## Setup
1. Put the new `AbyssalGens.jar` in `plugins/` and restart the server.
2. There's no config to change.
   - **New players** get the tutorial offered when they first join.
   - **Players who have already played** (any prestige, block, crop or fish) don't get the offer. They can start it with `/tutorial`.

## How it works
- About 3 seconds after a new player joins, they get a welcome message with two buttons: **[Start Tutorial]** and **[Skip]**.
- During the tutorial:
  - A **purple boss bar** at the top shows the step (for example "Tutorial 8/16 » Go to the Mine"), with a **direction arrow** (⬆ ➡ ⬇ ⬅ ...) and the **distance**, like "⬈ 42m".
  - A **floating sign with ▼ ▼ ▼** hangs over the place to go. Only that player sees it.
  - A short **particle trail** points the way.
- Each step finishes by itself when the player does it. Every step also has **[Skip this step]** and **[Quit tutorial]** buttons in chat.
- Progress is saved. If they log out halfway, it carries on next time.

## The 16 steps
| # | Step | Finishes when |
|---|---|---|
| 1 | Create your island (`/is`) | They're on their own island |
| 2 | Look at the Shop | `/shop` is opened |
| 3 | Buy a generator (`/gens`) | They have a generator |
| 4 | Place your generator (arrow to the island home) | It's placed |
| 5 | Stack your generators | A stack has 2 or more |
| 6 | Upgrade a generator | A generator is tier 2+ |
| 7 | Open your Collector | The Collector is opened |
| 8 | Go to the Mine (arrow) | They reach the mine |
| 9 | Mine 25 blocks for Tokens | 25 blocks are mined (shown as x/25) |
| 10 | Go to the Farm (arrow) | They reach the farm |
| 11 | Harvest 25 crops for XP | 25 crops are harvested |
| 12 | Learn about Prestige | `/prestige` is used |
| 13 | Go to the Lake (arrow) | They reach the lake |
| 14 | Catch 5 fish for Pearls | 5 fish are caught |
| 15 | Visit the Pet Egg (arrow) | The egg is opened |
| 16 | Look at your pets | `/pets` is opened |

At the end there's a "TUTORIAL DONE!" title and a short summary:
- generators give Money;
- mining gives Tokens;
- farming gives XP;
- fishing gives Pearls.

## Commands
| Command | What it does |
|---|---|
| `/tutorial` or `/tutorial start` | Starts it (again) from step 1 |
| `/tutorial next` | Skips the current step |
| `/tutorial skip` | Quits it |

Aliases: `/tut`, `/guide`.

## Test checklist
- [ ] Join with a fresh account (or `/wipe` yourself, then `/tutorial`). The welcome message shows Start / Skip.
- [ ] Start it: the boss bar shows step 1. Create an island and it moves on.
- [ ] Mine / Farm / Lake steps: the arrow and distance change as you turn and walk, and the floating ▼ sign is over the area.
- [ ] The count steps show progress (for example 12/25).
- [ ] [Skip this step] and [Quit tutorial] work. Relog in the middle and the boss bar comes back.
- [ ] Finishing shows the TUTORIAL DONE title.
