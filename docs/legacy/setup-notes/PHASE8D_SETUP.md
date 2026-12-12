# Phase 8D – Global Boosters

## What it does
- A **global booster** gives **every player** a multi for a limited time.
- When one starts, everyone online gets:
  - a big title: **🌍 GLOBAL BOOSTER** with "3x Money for 30:00 · thanks Name!"
  - a chat message and a sound
  - a **boss bar** that stays up the whole time, for example `🌍 Global 3x Money · by Name · 24:13 left`, with a draining bar.
    Each running booster gets its own bar. Players who join later see the bars too.
- Buying a booster that's already running **adds** 30 more minutes to it.
- Different boosters **multiply**. For example, 2x Money plus 3x Everything gives 6x Money.
- Time left is saved when the server stops, and the timer continues after a restart.
- Boosters show in `/multi` as the **Global Booster** line.

## Default boosters (`boosters.yml`, new file)
| id | Boost | Length | Price (Credits) |
|---|---|---|---|
| `money_2x` / `money_3x` | 2x / 3x Money | 30 min | 250 / 450 |
| `tokens_2x` / `tokens_3x` | 2x / 3x Tokens | 30 min | 250 / 450 |
| `pearls_2x` / `pearls_3x` | 2x / 3x Pearls | 30 min | 250 / 450 |
| `xp_2x` / `xp_3x` | 2x / 3x XP | 30 min | 250 / 450 |
| `everything_3x` | 3x Money, Tokens, Pearls and XP | 30 min | 1,500 |

You can change any of these, or add more: each booster has a name, reward (MONEY/TOKENS/PEARLS/XP/ALL), multiplier, minutes, price, icon and slot.

## Buying them
- **In game:** `/store` has a new **Global Boosters** tab (the beacon at the top right). You can also open it with `/store boosters`.
  Click a booster, then click again to confirm. It's paid with Credits.
- **Real money (Minehut store / Tebex):** make the package run this console command:
  ```
  abyss booster everything_3x {player}
  ```
  Any booster id works. You can add minutes at the end, for example `abyss booster money_3x {player} 60`.

## Admin commands
| Command | What it does |
|---|---|
| `/abyss booster <id> [player] [minutes]` | Starts or extends a booster, credited to that name |
| `/abyss booster stop <id\|all>` | Stops one booster or all of them |
| `/abyss booster list` | Shows what's running and all the ids |

## Test checklist
1. Open `/store` and check that the four tabs are there, with the Global Boosters tab showing 9 boosters.
2. Give yourself Credits (`/credits give <you> 5000`) and buy **2x Money**. Check for the title, chat message, sound and boss bar.
3. Check that `/multi` → Money shows **Global Booster x2** and the total doubled.
4. Buy 2x Money again. The bar's time should go up by 30 minutes, and the multi should stay x2.
5. Run `/abyss booster everything_3x Tester`. A second bar should appear, and Money should now be x6.
6. Rejoin and check that you still see both bars.
7. Restart the server and check that the boosters come back with the time they had left.
8. Run `/abyss booster stop all`. The bars should disappear and the multis go back to normal.
9. Run `/abyss booster xp_2x Someone 1` and wait a minute to check that it ends by itself with an "ended" chat message.
