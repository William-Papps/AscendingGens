# Phase 18E: Case layout, 5 Winners per set and set symbols

## The case menu
The case is now 6 rows with a red and green border. The sets are spread out, one row per rarity, with a label on the left showing that rarity's chance:

| Row | Sets |
|---|---|
| Common | Yellow, Green, Blue |
| Rare | Pink, Black, Gingerbread |
| Epic | Candy Cane, Frostbite, Holly |
| Legendary | Northern Lights, on its own in the middle |

- **Open a Case** is in the bottom middle.
- **Your Cosmetics** is in the bottom right.

## Winners
- **Hovering a set** shows **🏆 Winners:** with 5 spots, `#1 No one` … `#5 No one` to start.
- **Claiming a spot:** the first 5 different players to win that set from the case take the spots, in order. Their name shows on that spot forever.
- **The announcement:** chat says "*Player* claimed Winner #2 of the Blue Set! (3 spots left)".
- **What doesn't count:**
  - opens while the case is **locked** (so your admin test opens before `/case release` don't take spots);
  - a second win of the same set by the same player;
  - sets bought on the AH.
- **Where it's saved:** `plugins/AbyssalGens/cosmetic-winners.yml`.
- **Clearing it:** `/case resetwinners` clears every set; `/case resetwinners <set>` (for example `blue`) clears one.

## Set symbols (resource pack)
Each set has its own pixel-art symbol, used in the Case, the spin, `/cosmetics`, a set's options, the Cosmetic AH, My Listings, the sell screen and `/cosmetics clear`:

| Set | Symbol |
|---|---|
| Yellow | ⭐ Star |
| Green | ✚ Plus |
| Blue | 💎 Gem |
| Pink | ❤ Heart |
| Black | 🌙 Moon with stars |
| Gingerbread | Gingerbread man |
| Candy Cane | Candy cane |
| Frostbite | ❄ Snowflake |
| Holly | Holly leaves with berries |
| Northern Lights | Aurora waves with stars |

- **In `/cosmetics`:** sets you don't own still show as grey dye.
- **Pack off:** if `resource-pack.enabled` is false, the old item icons come back.

## Pack update needed
The pack was rebuilt, so its SHA-1 changed again:
- **File:** `resourcepack/AbyssalGens-Pack.zip`
- **New SHA-1:** `78a4b91b328f710af201657c9848b4edf5ff8277`

1. Upload the new zip.
2. In `config.yml` → `resource-pack`, set the new `url` (if it changed) and `sha1`.

## Test
1. Upload the pack, set the url/sha1, upload the jar and restart.
2. Right-click the case chest: sets in rows by rarity, each with its symbol. Hover one: **Winners #1–#5 No one**.
3. With the case released, win a set: a chat message says you claimed Winner #1, and the hover now shows your name.
4. Check the symbols in `/cosmetics` and `/cosmetics ah`.
5. `/case resetwinners` clears them.
