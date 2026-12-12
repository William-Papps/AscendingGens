# Phase 25A: Shard enchants move to the pickaxe, Token enchants on the farm

This is the first part of the Rings update. **25B** (rings, ring slots, the 18 zones and the ring zone NPC) and **25C** (the ring forge, `/forge`, the forger NPC and ring upgrades) come next.

## Shard enchants are now on the pickaxe (one per tier)

| Tier | Enchant | Power | Prestige |
|---|---|---|---|
| 1 | Shard Sprout | 3 | 0 |
| 2 | Crystal Roots | 4.5 | 13,000 |
| 3 | Shard Harvest | 6.75 | 59,000 |
| 4 | Prism Bloom | 10.13 | 75,000 |
| 5 | Shard Storm | 15.19 | 175,000 |

- **Players keep their levels:** anyone who had levels in these on their hoe now has the same levels on their pickaxe.
- **Shards now come from mining.** A Shard proc pays the same as before, but it scales with your selected **ore** tier instead of your crop tier.
- **Updated text:** /armor, the compass menu, armor.yml and gameplay.yml now say Shards come from mining.

## The farm gets Token enchants in their place

These pay **4/10 of the pickaxe Token enchant with the same prestige requirement**, valued at your **selected ore**. So they pay 40% of what that mining enchant would.

| Tier | Enchant | Power | Matches (pickaxe) | Prestige |
|---|---|---|---|---|
| 1 | Token Seedling | 600 | Token Finder 1,500 | 0 |
| 2 | Token Roots | 1,500 | Token Hoarder 3,740 | 13,000 |
| 3 | Token Orchard | 4,480 | Token Enlightenment 11,200 | 59,000 |
| 4 | Token Blossom | 6,440 | Gem Sense 16,100 | 75,000 |
| 5 | Token Rain | 16,000 | Deep Token Scholar 40,000 | 175,000 |

- **Same rules as the Shard enchants they replaced:** chance, max level, prices and prestige requirements.
- **Only these enchants pay Tokens on the farm.** Crops still give no Tokens on their own, and blasts and layers don't either.
- **Custom icons:** each new enchant has its own (a sprout, crystals, a tree, a flower and a rain cloud, in Token blue).
- **Live payout:** the enchant menu's "≈ per proc right now" line now shows the real amount, for these and for the Shard enchants.

## Install
1. **Pack:** upload the new `resourcepack/AbyssalGens-Pack.zip` (new enchant icons). Set `sha1` to `67ac857ba9ec953e47b146dc5f9a4967915f6f44`.
2. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
3. **enchants.yml:** it goes to version 15 and is replaced automatically. Your old file is kept as a backup.

## Test
1. **Pickaxe:** run `/enchants` holding the pickaxe. Each tier should have its Shard enchant. If you had Shard levels on your hoe, they should be there.
2. **Mining Shards:** mine with a Shard enchant and check that Shards come in.
3. **Farm Tokens:** switch the Omnitool to the hoe and run `/enchants`. The Token enchants should be where the Shard ones were, and a proc should give Tokens while farming.
