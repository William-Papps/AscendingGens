# Starter gens + 1-week seasonal ranks

## Starter gens
- **Who gets them:** brand-new players get **10 tier-1 generators** 2 seconds after their first join, with a welcome message telling them to place them on their island (`/is`).
- **Who doesn't:** players who already had a data file before this update. You can't get them twice, and `/wipe` doesn't give them again.
- **Changing the amount (optional):** add this to `config.yml`, where 0 turns it off:
  ```yaml
  starter:
    generators: 10
  ```

## Seasonal ranks are now the real ranks, for 1 week
The old made-up seasonal ranks (Frostbite, Snowdrift, Blizzard, Glacier Lord) are gone. Crates now give the **real ranks** for **7 days**. A crate rank works exactly like a bought one: tag, chat colour, multis, and 9x hatching for the 2nd-best rank and up.

| Crate | 1-week ranks |
|---|---|
| Common | Tide |
| Rare | Tide, Coral |
| Epic | Coral, Riptide |
| Legendary | Riptide, Tsunami |
| Abyssal | Tsunami, Kraken |
| Monthly | Kraken, Leviathan (plus the permanent Tide/Coral from before) |

- **Which rank counts:** you always get the better of your permanent rank and any crate rank you have right now. When a crate rank runs out, your normal rank comes back.
- **Duplicates:** winning the same rank again adds another week. If your permanent rank is already that good or better, you get 3 Perk Tickets instead.
- **Where to see them:** `/crates` → **Seasonal Ranks** lists your crate ranks and the time left. `/store` → Ranks shows "⌛ You have it from a crate for …".
- **Buying while you have one:** buying a rank in /store is priced from your permanent rank. A crate rank never makes the upgrade cheaper.
- **Old seasonal ranks:** the old ones don't show or give a bonus any more.

## Note: crates.yml is replaced
`crates.yml` goes up to **v4**, so the plugin replaces it and saves your old one as `crates-old.yml`. If you had changed any weights, copy them back from the old file. To make crate ranks last longer, change `days: 7` on any `SEASONAL_RANK` line.

## Test
1. Upload the new jar and restart.
2. Join with an alt account that has never been on the server. It should get 10 tier-1 gens.
3. In `/crates`, right-click a crate to preview it: it should show "Tide Rank (1 week)" and so on. As an admin, take a seasonal rank from the preview, then check your tag in chat and `/crates` → Seasonal Ranks.
