# Phase 30C: Milestones, Ring Boxes, store prices and the new /store

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`.
3. Start the server.

| File | What happens |
|---|---|
| `milestones.yml` | New file, created on start |
| `boosters.yml` | v2 → v3, replaced (old file backed up as `boosters-old.yml`) |
| `pets.yml` | v7 → v8, replaced (old file backed up as `pets-old.yml`) |
| `store.yml` | **Not replaced.** The new gamepass prices are written into your file once, so your `store-url` stays |

## Milestones
Edit them in `milestones.yml`. Every milestone shows its exact requirement and rewards in `/milestones`.

| Track | Milestones | Goals |
|---|---|---|
| Mining (blocks mined) | 20 | 10K, 50K, 100K, 150K … 1M, 1.5M, 2M, 2.5M, 3M, 4M, 5M |
| Farming (crops harvested) | 20 | same as Mining |
| Fishing (fish caught) | 20 | 1K, 5K, 10K, 25K, 50K, 100K, 150K … 600K, 700K, 800K, 900K, 1M |
| Prestige | 40 | every 250, from 250 to 10,000 |

**Credits:** exactly 8 per track, evenly spaced. Mining, Farming and Fishing pay on #3, 5, 8, 10, 13, 15, 18 and 20. Prestige pays on every 5th (#5, 10, … 40). The payouts in order are 100, 250, 250, 250, 500, 500, **750**, 1,000. That is 3,600 Credits per track and 14,400 in total.

> The 8th payout was "still needs to be set". I used **750** (between 500 and 1,000), placed 7th, so the last milestone pays 1,000. Change it in `milestones.yml` if you want another value.

**Every other milestone** gives a mix that grows in value further down each track:
- booster potions, from x2 15m up to x7.5 All Rewards
- Perk Tickets
- Shards
- Gen Slots
- Ring Boxes
- crate keys, from Common up to Abyssal

**Old claims:** the new tracks are saved under new names, so every player starts these milestones fresh. Anything already reached can be claimed straight away. Credits from the old milestones are kept. The old 5,000 Credit cap is gone.

## Ring Boxes (T1–T10)
A Ring Box is an item. Right-click it to get one random ring. Shift-right-click opens the whole stack.

| Tier | Ring |
|---|---|
| T1, T2 | Zone 1 / Zone 2 |
| T3, T4 | Zone 3 / Zone 4, roll 25+/100 |
| T5, T6 | Zone 5 / Zone 6, roll 50+ |
| T7 | Zone 7, 1★, roll 50+ |
| T8 | Zone 8, 1★, roll 75+ |
| T9 | Zone 9, 2★, roll 75+ |
| T10 | Zone 10, 2★, roll 90+ |

- The ring type is random, using the zone's weights.
- A ★ doubles the boost, the same as fusing.
- The ring is equipped if a slot is free.
- Milestones give low tiers early and T10 at Prestige 9,500 and 10,000.
- Admin command: `/abyss ringbox <player> <1-10> [amount]`.
- Ring Boxes look like coloured shulker boxes. There is no resource-pack texture yet.

## Store prices
The price shown is always the price charged.

| Package | Credits |
|---|---|
| Pet Slot (every slot, no scaling) | 500 |
| Each 2x global booster (Money, Tokens, Pearls, XP, Shards) | 500 |
| Each 3x global booster | 1,000 |
| 3x Everything | 1,250 |
| **2x Everything** (new) | 600 |
| Extra Ring Slot | 500 |
| 2x Money gamepass | 1,000 |
| 2x Tokens gamepass | 1,000 |
| +50% Pearls gamepass | 1,000 |

Ranks: the price shown is what you actually pay. If you already own a lower rank, that is the upgrade price, marked "(upgrade from …)".

## The new /store (styled after the video)
- **Home page:**
  - a gray frame with a pink band and the **Server Store** book;
  - five category icons: Credits, Ranks, Gamepasses, Global Boosters and Crate Keys. Each shows "Category: …", a description, "* Contains: N packages" and **CLICK ME**;
  - your Credits below them.
- **Category pages:** packages in a grid, a back arrow at the bottom-left, and your Credits at the bottom.
- **Every package shows:**
  - its name as "1x | Name", with its type underneath;
  - a description;
  - an **| Information** block with the price and the type (Permanent, Booster, Item);
  - **CLICK ME / Click to purchase this package!**
- Buying still takes two clicks: CLICK AGAIN to confirm.
- `/store` opens the home page. `/store credits|ranks|gamepasses|boosters|keys` opens a category directly.

## Test
- [ ] `/milestones`: Mining, Farming and Fishing show 20 milestones and Prestige shows 40. Hover a few: each shows its exact requirement and rewards.
- [ ] Claim a milestone, and use Claim All. The chat lists every reward. Potions, tickets, Gen Slots and Ring Boxes arrive as items.
- [ ] Right-click a Ring Box (`/abyss ringbox <you> 10`). You get a 2★ Zone 10 ring in `/rings`.
- [ ] `/store`: the home page looks like the video. Open each category and use the back arrow.
- [ ] Check the prices: Pet Slot 500, 2x boosters 500, 3x boosters 1,000, 2x Everything 600, 3x Everything 1,250, Ring Slot 500, and 2x Money, 2x Tokens and +50% Pearls at 1,000 each.
- [ ] Buy something: the Credits taken equal the price shown.
