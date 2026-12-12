# Phase 25C: The Ring Forge, /forge, the Ring Forger NPC and Ring Finder upgrades

This is the last part of the Rings update (25A swapped the enchants, 25B added rings and zones).

## The Ring Forge (`/forge`, or the Ring Forger NPC)
Put **2 to 4 rings of the same type** in the forge (all Money, all Pearl...) and forge them into **one ring with stars**.

| Rings put in | Stars |
|---|---|
| 2 | 1★ |
| 3 | 1★ (70%) or 2★ (30%) |
| 4 | 1★ 40%, 2★ 30%, 3★ 20%, 4★ 10% |

- **Zone:** the new ring keeps the **lowest zone** you put in, so forge rings of the same zone together.
- **Forging again:** starred rings can go back in. The new ring always has **at least one more star than the fewest stars put in**, so two 3★ rings always make a 4★.
- **Max stars:** 4★ rings can't be forged any further, so the forge hides them.
- **Boost per star:** each star adds +50% of the ring's base boost. A Zone 18 ring goes from +47.5% to +142.5% at 4★.
- **The forge menu:**
  - Four forge slots on top, then the anvil (its lore shows the exact star odds), then a preview of the most likely result.
  - Your rings are below. Once one is in, only rings of that type show.
- **Equipped rings:** spare copies are used first, and a ring marked "⚠ Uses an equipped copy" comes off you when forged.
- **Forging:** three hammer blows, then a title shows the new ring. A 4★ ring gets a bigger effect.
- **Odds are editable** in `rings.yml` under `forge.odds`.

## The Ring Forger NPC
- **Placed for you** on the first start, beside the Mine warp on the same side as the Ring Zones NPC (an orange "Ring Forger" weaponsmith).
- **Move it** with `/abyss npc forge`. `/abyss npcs` puts all five NPCs back.

## Ring Finder upgrades (Shards)
- **100 levels.** They lower the ring find chance evenly from **1 in 2,500 to 1 in 1,750** (7.5 per level).
- **Cost:** 1,000 Shards for level 1, then each level costs 1.1x the last. Level 100 costs about 12.5M; all 100 cost about 138M.
- **Where:** the **Ring Finder** button in `/rings` and in `/forge`. Click buys 1, right-click buys 10, shift-click buys as many as you can afford.
- **Settings:** max level, best chance, cost and growth are under `finder` in `rings.yml`.
- **/wipe** resets the Ring Finder level along with rings.

## Other changes
- **`/rings`** has two new buttons: Ring Forge and Ring Finder.
- **Compass menu:** the Rings row (page 2) now has Your Rings, Ring Zones and **Ring Forge**. Your Rings also shows your find chance.
- **Textures:** the forge (a hot ring on an anvil, and a cold grey one when you can't forge), forge slots, the Ring Finder magnifier and the compass tile.
- **rings.yml version 2:** it is replaced automatically and your old one is kept as `rings-old.yml`. Copy over anything you changed.

## Install
1. **Pack:** upload the new `resourcepack/AbyssalGens-Pack.zip` and set `sha1` to `7190f59751455dd8d0c04067b7baebb8de99f3a0`.
2. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.

## Test
1. **NPC:** run `/mine`. The Ring Forger should stand beside the warp. Right-click it.
2. **Forge 2:** `/abyss givering <you> money 5 0 4`, then put 2 in the forge. The anvil should say 1★ 100%. Forge them and you should get a Zone 5 1★ Money Ring.
3. **Forge 4:** put the other 2 in with 2 more (`/abyss givering <you> money 5 0 2`). The odds should show 1-4★.
4. **Types:** with a Money ring in, only Money rings should show below.
5. **Forging again:** `/abyss givering <you> pearls 18 3 2` and forge both. It must give 4★.
6. **Ring Finder:** `/shards give <you> 1000000`, then click the Ring Finder button. The find chance should drop from 2,500 toward 1,750.
