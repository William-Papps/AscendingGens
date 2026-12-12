# No hunger, Momentum in the tiers, perk fix and nerf, older versions

## Setup
1. Put the new `AbyssalGens.jar` in `plugins/` and restart the server. Don't use `/reload`.
2. `perks.yml` is replaced by version 8 automatically when the server starts. Your old file is kept as `perks-old.yml`. If you had edited perks, copy your edits back in.
3. To let **older Minecraft versions (1.20.6 and up)** join, install these two plugins. This can't be done from inside our plugin. On Minehut: Dashboard → **Plugins**, search for and install both, then restart.
   - **ViaVersion**
   - **ViaBackwards** (this is the one that lets clients *older* than the server join)

   > If players on older versions see the resource pack fail, that's expected: the pack is built for the current version. Everything else works.

## What changed
- **No hunger:** food never goes down. Players join with full food and saturation, and eating still works.
- **Momentum:** no longer a separate button at the bottom of the enchant menu. It's now in **Tier 1** of every tool (Pickaxe, Hoe, Rod), in the last free spot (bottom-right of the grid). Levels people already bought are kept.
- **Perks:**
  - **Universal (Heart of the Ocean) is now the best perk.** It used to give +195% of each currency, while some Legendaries gave +390%. Now it's higher than every Legendary in every stat.
  - **Every perk stat is 75% lower** (×0.25), including Enchant Multi. This applies straight away to perks players already have.

| Perk | Before | Now (Tier 1) |
|---|---|---|
| Common (e.g. Pebble Luck) | +16.25% | +4.06% |
| Legendary (e.g. Leviathan's Hoard) | +390% Tokens, +6.5% Enchant Multi | +97.5% Tokens, +1.63% Enchant Multi |
| Universal (Heart of the Ocean) | +195% each, +9.75% Enchant Multi | **+150% each**, +2.44% Enchant Multi |

Higher tiers still multiply these (T5 = ×3.5).

## Test checklist
- [ ] Sprint and jump for a while: the food bar stays full
- [ ] `/enchants` → Tier 1 shows Momentum in the grid, and nothing at the bottom middle
- [ ] Buy a Momentum level from Tier 1
- [ ] `/multi`: the Perks numbers are about a quarter of what they were
- [ ] The Perk Index shows Heart of the Ocean above the Legendaries
- [ ] With ViaVersion and ViaBackwards installed, join on a 1.20.6 or 1.21.x client
