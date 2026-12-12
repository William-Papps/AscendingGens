# Phase 17B - Monthly Crate, /keys give, Abyssal changes, crate preview

## Monthly Crate
A new key, `monthly`, and **the only place to win Abilities**.
- **Getting keys:** buy them in **/store → Credits tab** for **⛃ 1,000 Credits** each (click twice to confirm). Admins can give them with `/keys give`, so your Minehut store can sell them too.
- **Prizes:**

  | Prize | Chance |
  |---|---|
  | OP potions: x7.5 All (60m), x10 Money / Tokens / Pearls / Shards (45m), x5 XP (45m) | about 37% |
  | Shards: 10K / 100K / 1M | about 13% |
  | Credits: 50 / 150 / 500 | about 16% |
  | Global boosters: Everything 3x (15m) or Shards 3x (30m) | 3% (low) |
  | **A random Ability you don't own yet** | 12% |
  | Higher seasonal ranks: Blizzard / Glacier Lord | 9% |
  | The 2 lowest permanent ranks: Tide / Coral | 9% |
  | 25 Perk Tickets | 1% |

- If you win an ability you already have, or you already own every ability, you get **⛃ 250 Credits** instead. The same goes for a permanent rank when you already have that rank or a better one.
- Winning an ability or a permanent rank is announced to the whole server.

## /keys give
`/keys give <player> <key> <amount>`, for example `/keys give Steve monthly 3`. It also works as `/crates give`.
- Anyone with a staff rank of **Admin or higher** can use it, as well as ops.
- Key ids: `common`, `rare`, `epic`, `legendary`, `abyssal`, `monthly`.
- For your Minehut store, make the product run: `keys give {player} monthly 1`

## Abyssal Crate changes
- The x5 All and x10 All potions are gone.
- New: **x7.5 Money**, **x7.5 Tokens** and **x7.5 Pearls** potions (20m each).
- The x10 Shards potion is now **x7.5 Shards**.

## Crate preview
In `/crates`:
- **Left-click** opens 1 key.
- **Shift-left** opens 10.
- **Shift-right** opens all of them.
- **Right-click** opens a preview of every prize with its chance.

**Admins and up** (staff rank Admin or higher, or op) can **click any prize in the preview to take it** for free, without using a key.

## Note: crates.yml is replaced
`crates.yml` goes up to **v3**, so the plugin replaces it and saves your old one as `crates-old.yml`. If you had changed the season, the seasonal ranks or any weights, copy them back from the old file.

To change anything about the Monthly Crate (price, prizes, chances), edit `keys.monthly` in `crates.yml` and run `/abyss reload`. The duplicate payout is `duplicate-credits` at the top of the file.

## Test
1. Upload the new jar and restart.
2. `/keys give <you> monthly 5`
3. `/crates`: right-click the Monthly Crate to see the preview, and take a prize there as an admin. Then left-click to open one.
4. Check /store → Credits tab for the Monthly Crate key button.
5. Right-click the Abyssal Crate to check its new x7.5 potions.
