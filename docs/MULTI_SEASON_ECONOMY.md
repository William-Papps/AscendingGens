# Multi-season economy (1 to 20 seasons)

> Owner brief (2026-12-13): paying supporters progress faster; dedicated free players gradually collect permanent
> benefits over several seasons. Judge the economy over 1, 3, 5, 10 and 20 seasons, not only the first. The current
> monetisation configuration is **not** changed by this work. Reproduce with
> `gradlew simulate --args="seasons 20 casual,regular,competitive"`; full tables in `sim/results/seasons/summary.md`.

## 1. Model

* A season is 14 days. Each season starts from zero (prestige, enchants, tools, pets, runes ...) but keeps
  **Celestial Jade** and the **permanent store perks** bought with it.
* Jade income per season (free player):
  * **fixed rewards**: milestones (600 per track) and the Collection Log (600), capped at 3,000 a season
    (`config.yml season-credits`); a player earns what their stats actually reach;
  * **Jade Finder** enchant procs (expected value from the simulator);
  * **GG waves**: 1 Jade per wave, 2 waves a day, while online.
* At the end of each season the player buys permanent perks in this order (prices from the live configs):
  4 Jade pet slots (500 each), ring slot pass (500), AFK pads 10 levels × 2 tools (1,000), ranks Disciple → Adept →
  Elder (2,500 together), Extra Pet Slot pass (1,500), Sage, Saint, Emperor (7,500 together), 9x hatch (3,000).
  **All permanent perks together: 18,000 Jade.**
* Every season uses the same random seed, so the difference between two seasons is only what the player owns.
* Two carry-over rules:
  * **intended**: everything bought stays; milestone and Collection Log rewards can be earned again each season
    (what the owner described);
  * **current `/wipe`**: what the inherited wipe keeps today: Jade, the rank and AFK pad levels stay; Jade pet slots
    and gamepasses are wiped; milestone claims are kept, so a milestone pays its Jade only once ever.

## 2. Results (day-14 prestige; "×" = against the same player's first season)

### Intended carry-over

| Player | Season 1 | Season 3 | Season 5 | Season 10 | Season 20 | Top rank after | Every perk after |
|---|---:|---:|---:|---:|---:|---:|---:|
| Casual (1.5 h/day) | 1.68K | 1.81K (×1.1) | 3.42K (×2.0) | 4.37K (×2.6) | 4.22K (×2.5) | season 11 | season 13 |
| Regular (4 h + 4 h AFK) | 99K | 572K (×5.8) | 1.26M (×12.7) | 1.71M (×17.3) | 1.71M (×17.3) | season 6 | season 7 |
| Competitive (8 h + 10 h AFK) | 1.33M | 3.38M (×2.5) | 3.85M (×2.9) | 4.41M (×3.3) | 4.41M (×3.3) | season 6 | season 7 |

Jade per season: casual about 1,280–1,540, regular about 2,860 (2,525 fixed, 320 Jade Finder, 9 GG), competitive about
2,600 (the competitive policy never buys Jade Finder because Jade has no prestige value to it).

Paid references (one season, regular hours): top rank only 295K, every paid purchase 2.53M.

### Current `/wipe` behaviour

| Player | Season 1 | Season 3 | Season 5 | Season 10 | Season 20 | Top rank after |
|---|---:|---:|---:|---:|---:|---:|
| Casual | 1.68K | 2.44K (×1.5) | 2.44K (×1.5) | 2.72K (×1.6) | 2.87K (×1.7) | not within 20 (Sage at 20) |
| Regular | 99K | 225K (×2.3) | 324K (×3.3) | 355K (×3.6) | 393K (×4.0) | season 11 |
| Competitive | 1.33M | 2.07M (×1.6) | 2.32M (×1.7) | 2.75M (×2.1) | 2.86M (×2.2) | season 15 |

With milestone claims kept forever, fixed Jade falls from about 2,400 to 600 a season after season 1 (only the
Collection Log repeats), and every Jade pet slot or gamepass is lost at the reset.

## 3. How long every permanent perk takes (normal play, no money)

| Player | Top rank (Emperor) | Every permanent perk (18,000 Jade) |
|---|---|---|
| Casual | 11 seasons (~5 months) | 13 seasons (~6 months) |
| Regular | 6 seasons (~3 months) | 7 seasons (~3.5 months) |
| Competitive | 6 seasons | 7 seasons |
| Regular, current `/wipe` | 11 seasons | rank + AFK only (11 seasons); slots and passes can't be kept |

Purchases happen at season end in the model; buying mid-season (as soon as Jade allows) would shift each step up to
one season earlier.

## 4. Is every season worthwhile?

**Dedicated free players (intended rules): yes for about seven seasons, then it levels off.**
* Seasons 2–7 each end well above the last one (regular: ×2.4, ×2.4, ×1.7, ×1.3 ...): the long-term goal works.
* A regular free player passes the **top-rank-only payer** in season 3 (572K vs 295K) and ends at 1.71M once
  everything is owned, about 2/3 of the **all-in payer** (2.53M, who also has the best perk tier and boosters).
  Paying supporters stay faster; free players close most of the gap over time, matching the brief.
* After season 7 nothing permanent is left to buy: Jade piles up (about 2,850 a season, 38K banked by season 20 for a
  regular) and only consumables remain (Monthly Crate keys, Perk Tickets, boosters). Long-term players will want a
  new permanent goal; ideas for the owner: seasonal cosmetics and titles bought with Jade, a "veteran" badge per
  completed season, or cosmetic upgrades of owned ranks. None was added.

**New free players in a later season: worthwhile for themselves, not competitive on the leaderboards.**
* A newcomer's first season is the same in every season (first prestige after 5–15 minutes, a purchase every
  60–90 s in the first hour, 99K at day 14 for regular hours).
* But veterans of 7+ seasons end the season 17× ahead with the same hours (1.71M vs 99K), and all-in payers 26×.
  On prestige and Domain leaderboards a newcomer can't compete for several seasons.
* Options for the owner (none applied, they change the design): separate first-season ("Mortal") leaderboards or
  Domain Top brackets; a catch-up boost for accounts in their first one or two seasons; leaderboards on
  boost-independent stats. Separately, `MINECRAFT_COMPLIANCE.md` finding A applies here.

**Returning free players:** keep their Jade and perks, so a player who skipped seasons comes back at the level they
left. Within a season, a 4-day break costs about 57% of that season's result (single-season model), because nothing
accrues offline.

**Casual players** gain least (×2.5 at best) because most of their perks (AFK pads, Gen Slots) need hours they don't
play; they still reach every perk in about 13 seasons.

## 5. Season reset: decisions needed (owner)

The season reset itself doesn't exist yet (only `/agadmin season dryrun`). The model shows that the inherited
`/wipe` rules don't match the intended business model:

| Item | `/wipe` today | Intended model (needs approval) |
|---|---|---|
| Celestial Jade | kept | kept |
| Rank (bought or Jade) | kept | kept |
| AFK pad levels | kept | kept |
| Jade pet slots, gamepasses (pet slot, ring slot, 9x hatch) | **wiped** | kept |
| Milestone claims | **kept** (Jade only once ever) | reset each season (Jade every season, up to the cap) |
| Collection Log claims | reset (profiles wiped) | reset |
| `season-credits.season` | manual | raised by the reset |
| Perk Tickets, perks, abilities, pets, rings, armour | wiped | wiped (season items) |

When approved, the reset should be implemented as a separate, backed-up, two-step command (see `OPERATIONS.md`).

## 6. Limits of the model

* One seed per season; the casual results move by about ±15 % between neighbouring states (path effects), so
  read casual seasons 10–20 as "about 4.2–4.4K".
* Consumables bought with surplus Jade (Perk Tickets, Monthly Crate keys, boosters) aren't modelled: the free
  player keeps the Rare I perk; abilities from Monthly Crates are paid-archetype only.
* The 11 Monthly Crate keys from milestones aren't modelled as income.
* GG waves assume 2 store purchases a day while the player is online.
