# Phase 18H: Christmas Omnitool skins and no rarity line

## No more rarity line
- **Hovers:** the "Rarity: RARE" line is gone from every hover (the case, the spin, `/cosmetics`, a set's options).
- **The AH and `/cosmetics clear`:** they just say **Cosmetic Set** or **Omnitool Skin**.
- **The win message:** it doesn't say the rarity any more.
- **Still there:** Epic and Legendary wins (including skins) are still announced, and Northern Lights still has its glint.

## 3 Christmas skins (new case prizes)
| Skin | Tool | Look |
|---|---|---|
| **Candy Cane Hoe** | Hoe | A big red and white candy cane; the hook is the blade. Shown ~30% bigger in your hand. |
| **Rudolph Pickaxe** | Pickaxe | Rudolph: antlers make the pick head, his face (eyes and glowing red nose) where it meets the handle, with a gold band on the handle. Also ~30% bigger in hand. |
| **Christmas Lights Rod** | Fishing Rod | A green garland rod wrapped in red, yellow, blue and pink lights, a gold reel, and a red Christmas ornament as the lure. When cast, the line and ornament disappear like a normal rod. |

- **Chances:** the case now has **13 prizes**, each the same chance (~7.7%).
- **In the case:** the skins sit on their own row under the sets. Each has **5 Winner spots** like the sets.
- **Duplicates:** winning one again gives **another copy**, the same as sets.
- **Selling:** sell copies on `/ah`, the same way as sets.
- **Owners:** Admin+ staff own them all, like the sets.

## Wearing a skin
1. `/cosmetics`: the skins are on the row under the sets. Click one → **Wear It**.
2. Your Omnitool changes look in that mode (hoe, pickaxe or rod) straight away.
3. Your tool's level, tier, boosts and enchants don't change. Only the look does.
4. **Take Off** puts back your normal tool skin.

**Notes**
- You can wear one Christmas skin per mode, so a candy cane hoe and Rudolph pickaxe at the same time works.
- Selling your last copy takes the skin off.
- The skins need the resource pack. With `resource-pack.enabled: false` the tool keeps its normal look.

## Pack update needed
- **File:** `resourcepack/AbyssalGens-Pack.zip`
- **New SHA-1:** `f5ad5ca9563bb92b2b212fd18d94998a25083d2d`

1. Upload the new zip.
2. In `config.yml` → `resource-pack`, set the new `url` and `sha1`.

The zip still has all the old tool skins, the chest and the set symbols.

## Admin
`/case resetwinners candy_cane_hoe` (or `reindeer_pickaxe`, `lights_rod`) clears a skin's winners.

## Test
1. Upload the new pack and set the url/sha1, then upload the jar (delete the old one) and restart.
2. Right-click the case chest: 10 sets, then 3 skins below them, with no rarity lines and Winners on each.
3. `/cosmetics`: click the Candy Cane Hoe → **Wear It**. Switch to the hoe and check it's a big candy cane. Try the pickaxe and rod too, and cast the rod.
4. Sell a skin on `/ah` and buy it on another account.
