# Tool skins, Collector placing, rank tag fix

## 1. A new skin for every tool upgrade
Each of the 28 tool upgrades (pickaxe, hoe and rod) now has its own skin. Tools 1-10 keep their old skins. Tools 11-28 get 18 new themes:
sunken_bronze, barnacle, seafoam, riptide, moonlit, abyssal_iron, sapphire, obsidian, kraken_bone, siren, stormcaller, frostbite, hydrothermal, bioluminescent, atlantean, tidelord, void_current, eternal_abyss. From sapphire on, the skins have gem accents.

**Setup:**
1. Upload the new `resourcepack/AbyssalGens-Pack.zip` to the same place as before.
2. In `config.yml` under `resource-pack`, set `sha1: b3f99fbfc6380f30ce6a0591b574a1e59d171d64`. If you rebuild the pack yourself, use the SHA-1 that `build-pack.ps1` prints.
3. Drop in the new jar. `tools.yml` goes up to **v4**, so it is replaced automatically and your old file is saved as `tools-old.yml`. If you had edited tool costs, copy them back over.
4. `resource-pack.enabled` must be `true`, or tools show as plain vanilla items.

Your own art still comes first: a skin in `resourcepack/custom/tools/` (or set in `custom-models.yml`) overrides the built-in one for that tool.

## 2. Placing the Infinite Collector
The Collector is no longer stuck in your inventory. You only carry the item until you place it:
- **Place it:** hold the item and right-click a block on your own island. The Collector block and its hologram appear there, and the item is used up. Your team mates' copies disappear too.
- **Open it:** right-click the placed block, or use `/collector`.
- **Move it:** break the block and the item comes back, then place it again somewhere else. Nothing in storage is lost.
- While you carry it, you can move it anywhere in your inventory, but you can't drop it or put it in a chest.
- If your island has no Collector placed, you get the item back on join, respawn or world change. Islands that already have one placed don't give the item.
- Generator drops go into the Collector's storage whether it's placed or not.
- Only island members can place or break it, and only inside the island border.

## 3. Rank tags
Before, if you had a staff rank, it replaced your store rank in chat and in the tab list, so it looked like the rank you bought did nothing. Now both show: `[Staff] [Rank]`. Players without a staff rank see only their store rank, as before.

**Test:** give yourself the top store rank with `/abyss setrank <you> <rank>`, then type in chat. Both tags should appear.
