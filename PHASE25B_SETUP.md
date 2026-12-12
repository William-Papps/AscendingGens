# Phase 25B: Rings, ring slots, 18 ring zones and the Ring Zones NPC

This is part 2 of the Rings update. **25C** comes next: the Ring Forge, `/forge`, the forger NPC and 100 Shard upgrades that lower the find chance to 1 in 1,750.

## Finding rings
- **Mining finds rings.** Every mine (one swing, blasts included) has a **1 in 2,500** chance. AFK mining counts too.
- **Five kinds of ring:** EXP, Money, Token, Pearl and Shard. Each one boosts its own reward.
- **A found ring is announced** with a title, a sound and a chat line. It goes straight into an empty slot if you have one.

## Ring boosts
A ring's boost depends on its zone, and on its stars once the forge arrives in 25C.

| Ring | Boost |
|---|---|
| Zone 1 | +5% |
| Zone 10 | +27.5% |
| Zone 18 | +47.5% |
| Zone 18, forged to 4★ (25C) | +142.5% |

- **Equipped rings add together.** Two +10% Money rings give +20% Money (x1.2).
- **In /multi:** ring boosts show as their own **Rings** line, multiplied with everything else.

## Ring slots
- **4 free slots**, plus a **5th slot** with the new **Extra Ring Slot** gamepass (2,000 Credits in `/gamepasses`).
- **The gamepass is added to your store.yml automatically.** Change its price there if you like.

## /rings
- **Top row:** your ring slots. Click a ring there to take it off.
- **Below:** every ring you own, strongest first. Click to equip, right-click to take one copy off.
- **Header:** your total boosts, your zone, the find chance and how many rings you have found.
- **Buttons:** Show (filter by type), Equip Best (your strongest rings), Ring Zones, Take All Off.

## 18 Ring Zones (/ringzones or the NPC)
Zones unlock as you prestige. Your rings come from your newest zone unless you pick an older one. Clicking a zone shows its odds and boosts.

| Zone | Prestige | EXP / Money / Token rings | Pearl rings | Shard rings |
|---|---|---|---|---|
| 1 | 0 | ~28% each | 10% | 5% |
| 5 | 11,000 | ~25% each | 15.9% | 7.9% |
| 10 | 62,500 | ~22% each | 23.2% | 11.6% |
| 14 | 140,000 | ~19% each | 29.1% | 14.6% |
| 18 | 250,000 | ~16% each | 35% | 17.5% |

The full list is in `rings.yml`. All zones: 0, 500, 2.5K, 6K, 11K, 17.5K, 25K, 35K, 47.5K, 62.5K, 80K, 100K, 120K, 140K, 165K, 190K, 220K and 250K.

- **New zones pick themselves.** Reaching a new zone's prestige tells you in chat, and your rings start coming from it.
- **Picking an older zone** turns that off until you click **Always Newest Zone**.
- **Every ring shows its zone** ("◆ Zone 3") in its colour, from cyan through purple and pink to gold.

## The Ring Zones NPC
- **Placed for you** on the first start, in the Mine across the warp from the Ore Selector (a purple "Ring Zones" villager).
- **Move it** by standing where you want it and running `/abyss npc rings`. `/abyss npcs` puts all four NPCs back on their pedestals.

## Custom textures
- **Rings:** a gold ring for each type, with an emerald, a hexagon token, a pearl, crystals and an EXP orb. Starred rings (25C) get an animated shine and orbiting stars.
- **Zones:** 18 swirling portals in each zone's colour, plus a grey locked one.
- **Menu buttons:** a ring box, empty and gamepass slots, filter, Equip Best, Take All Off and Always Newest.
- **Compass menu:** page 2 has a new **Rings** row with Your Rings and Ring Zones.

## Admin
- `/abyss givering <player> <xp|money|tokens|pearls|shards> <zone> [stars 0-4] [amount]` gives rings, starred ones included, for testing.

## Install
1. **Pack:** upload the new `resourcepack/AbyssalGens-Pack.zip` and set `sha1` to `7e93faa9e46ccbd770e0dd79d5815fea5b7206b9`.
2. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
3. **New file:** `rings.yml` is created on start (find chance, slots, boosts, zones and odds).

## Test
1. **Ring Zones NPC:** run `/mine`. The Ring Zones NPC should stand across from the Ore Selector. Right-click it to see the zones.
2. **Give yourself rings:** `/abyss givering <you> money 1`, then `/abyss givering <you> pearls 18 4`. Open `/rings`, equip both and check the header and `/multi` (a Rings line under Money and Pearls).
3. **Slots:** equip 4 rings. The 5th slot should show the gamepass lock. Then run `/abyss gamepass <you> ring_slot` and equip a 5th.
4. **Finding:** mine for a while. Expect about one ring every 2,500 mines.
5. **Zones:** `/prestige set <you> 500` (or reaching it) should announce Zone 2 in chat. Picking Zone 1 in `/ringzones` turns Always Newest off.
6. **Compass:** page 2 should have the Rings row with both buttons.
