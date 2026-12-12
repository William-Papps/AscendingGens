# Phase 9A – Shards currency, Shard enchants, Shard boosters, Prestige Shop upgrades

## Shards ❖ (new currency, farming only)
- Every crop you harvest pays Shards. Mining and fishing never do.
  - Wheat pays **1 Shard** per crop, and each higher crop tier pays **x1.15** more, so the 38th crop pays about 176.
  - You can change this in `gameplay.yml`:
    ```yml
    shards:
      per-crop: 1
      tier-growth: 1.15
    ```
  - The Crop Selector shows the Shards each crop pays.
- New command: `/shards` (alias `/shard`). It works like `/tokens`: balance, give, take, set and pay.
- The scoreboard gets a **Shards** line under Pearls, added automatically by the config.yml v6 upgrade. `<shards>` and `<shard_multi>` are new placeholders.
- Shards will be spent on **armor** in Phase 9B.
- Your **Prestige multi does NOT boost Shards**, so they stay rare. Shards are boosted by Shard enchants, the Prestige Shop, potions, global boosters, the seasonal rank and (in 9B) armor.

## Shard enchants (hoe, `enchants.yml` v7)
The XP proc enchant in each hoe tier became a Shard enchant. Each one is **1.5x stronger** than the one before it, and each maxes out at a **2.5% proc chance**.

| Tier | Was (XP) | Now (Shards) | Power (x base Shards) |
|---|---|---|---|
| 1 | Wisdom Sprout | **Shard Sprout** | 3 |
| 2 | Deep Roots | **Crystal Roots** | 4.5 |
| 3 | Harvest Rush | **Shard Harvest** | 6.75 |
| 4 | Sage | **Prism Bloom** | 10.1 |
| 5 | Ancient Knowledge | **Shard Storm** | 15.2 |

The enchant ids stayed the same, so **players keep the levels they already bought**. Those levels now pay Shards instead of XP.

## Shard boosters
- **Crates (`crates.yml` v2):**
  - Every key can now give a **Shards potion**: x1.5 for Common, up to x10 for Abyssal.
  - Rare keys and up can also give a **global booster**, such as 2x or 3x Shards, or 3x Everything from Legendary and Abyssal keys.
  - A global booster from a crate starts for everyone and is credited to the player who opened it.
  - New prize type: `{type: GLOBAL_BOOSTER, booster: shards_3x, minutes: 15, weight: 3}`.
- **Store (`boosters.yml` v2):**
  - New **2x Shards** (300 Credits) and **3x Shards** (550 Credits) global boosters.
  - **3x Everything** now includes Shards.
  - The tab is re-laid out with 2x on one row, 3x on the row below, and Everything at the bottom.
  - Console command: `abyss booster shards_3x {player}`.

## Prestige Shop (`prestigeshop.yml` v3)
There are two new upgrades, so the shop now has 5 in a row:
- **Shard Multi:** up to **x3 at level 250** (x1.0044 per level).
- **Enchant Multi:** up to **+75% at level 250** (+0.3% per level). It **adds** to the perk Enchant Multi and makes every enchant on every tool proc more. It shows in the Omnitool Attributes.

They cost the same as the other upgrades: 1 point for levels 1–10, then +1 every 10 levels. Levels already bought in Money, Tokens and Pearls are kept.

## /multi
- The GUI has a 5th currency button for **Shards**.
- `/multi shards` opens straight to the Shards breakdown. This works for every currency: `/multi tokens`, `/multi xp Steve`, and so on.

## Files replaced automatically (old copies saved as `-old.yml`)
`enchants.yml` (v7), `crates.yml` (v2), `boosters.yml` (v2), `prestigeshop.yml` (v3). `config.yml` is upgraded in place to v6.

## Test checklist
1. Farm and check that the action bar shows Shards and `/shards` goes up. Mining and fishing should give no Shards.
2. Check that the scoreboard has the Shards line.
3. Open the hoe enchants. Tier 1 should show **Shard Sprout** with "Type: Shard Enchant", and an old Wisdom Sprout level should carry over.
4. Run `/multi shards`. The Shards breakdown should open, Prestige should show x1, and the total should match.
5. Open `/pshop`. Buy Shard Multi and check that "Max: x3" shows, then check `/multi shards`. Buy Enchant Multi and check that the Omnitool Attributes Enchant Multi goes up.
6. Open `/store boosters`. Buy 2x Shards and check for the boss bar and x2 in `/multi shards`.
7. Run `/crates give <you> rare 50` and open them. Check that Shards potions show up, and maybe a global Shards booster.
