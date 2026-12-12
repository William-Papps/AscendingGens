# Island Top: trophies

`/istop` now ranks islands by **trophies** instead of having separate Money, Tokens and Pearls boards.

## How trophies work
- **Money**, **Tokens** and **Pearls** each have **100 earning goals**. Every goal your island's team reaches is worth **1 trophy**, so the most you can have is **300**.
- Goals are based on everything the team has **earned** (mining, farming, fishing, gens and so on). Spending doesn't lose trophies.
- The goals get bigger smoothly from the first to the last one:

| Currency | First goal | Last goal (100th) |
|---|---|---|
| Money | $1K | $1e63 |
| Tokens | ⛃100 | ⛃1e60 |
| Pearls | ◉1K | ◉1e63 |

## The board updates every 15 minutes
- The ranking is worked out again **every 15 minutes**, and also 10 seconds after the server starts.
- When a different island takes **#1**, it's announced in chat.
- **Your own trophies are live.** The top 3 icons (Money, Tokens, Pearls) show what you have right now and your next goal. The Your Island star shows "Trophies right now" when you've gained some that will count at the next update.
- The clock in the bottom right shows the time until the next update. Click it to refresh the menu.

## Commands
- `/istop` (or `/is top`) opens the board. From the console it lists the top 10 in chat.
- `/istop refresh` (admin, `abyssalgens.admin`) updates the board straight away.

## Changing it (optional, in config.yml)
```yaml
trophies:
  update-minutes: 15        # how often the board updates
  announce-new-top: true    # broadcast a new #1 island
  money:  { first: 1000, last: 1.0E63 }
  tokens: { first: 100,  last: 1.0E60 }
  pearls: { first: 1000, last: 1.0E63 }
```
Run `/abyss reload` (or restart) after changing these.

## Test
1. Upload the new jar and restart.
2. Run `/istop`. You should see three trophy icons at the top, the islands ranked by 🏆 with a per-currency count in their lore, your place at the bottom, and the update clock.
3. Earn enough to pass your next goal. The top icon goes up straight away. Then run `/istop refresh` as an admin, and the board count should update too.
