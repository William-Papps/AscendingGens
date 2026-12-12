# Phase 14F - Milestones

Drop the new `AbyssalGens.jar` into `plugins/` and restart. Nothing to configure.

## /milestones
Aliases: `/milestone`, `/ms`, `/achievements`. Add a category to jump straight to it, e.g. `/milestones fishing`.

- The main menu has 4 categories: **Mining**, **Farming**, **Fishing** and **Prestige**.
  - Each shows how many you've claimed, your stat, the next goal, and how many are ready.
  - The sunflower in the middle claims everything that's ready, across all categories.
- Each category has **40 milestones**.
  - **Barrier** = not claimed. It glows when it's reached and can be claimed: click it.
  - **Green stained glass** = claimed.
  - Hover any milestone for your progress: amount / goal, %, a progress bar, how many to go, and how far you are from the last goal.
  - The side panel has the category info, **Claim All** and Back.

## Goals
Each goal is about x1.4 the one before, rounded to tidy numbers.

| Category | Counts | #1 | #40 |
|---|---|---|---|
| Mining | blocks mined | 100 | 50M |
| Farming | crops harvested | 100 | 50M |
| Fishing | fish caught | 10 | 2M |
| Prestige | your prestige | 1 | 1M |

Mining, farming and fishing use the stats the plugin already tracked, so players get credit for what they've already done.

## Rewards: Credits, 5,000 max
| Milestones | Credits each |
|---|---|
| #1-10 | 10 |
| #11-20 | 20 |
| #21-30 | 35 |
| #31-40 | 60 |

- That's 1,250 per category, so **all 160 together give exactly 5,000 Credits**. There's also a hard cap of 5,000 in the code.
- Claimed milestones are **kept on /wipe** (like Credits), so a wipe can't be used to farm them again.

## Reminder
Every 30 seconds, players who've reached a **new** milestone get one clickable chat message: "You have N milestones to claim. /milestones". It doesn't repeat for the same ones, and you don't get one just for joining.

## Test checklist
- [ ] `/milestones`: 4 categories with progress; hover shows your stats
- [ ] Mine 100 blocks: Mining #1 glows, click it: +10 Credits and it turns into green glass
- [ ] Claim All gives everything that's ready; the Credits total shows x / 5,000
- [ ] The chat reminder shows once when a new milestone is reached
- [ ] After `/wipe`, claimed milestones stay claimed
