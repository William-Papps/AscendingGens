# Phase 8A – Enchant lore, Momentum in Tier 2, Enchant Multi, crop fix

## What's new
- **New enchant lore.** Every enchant now shows:
  - a short **description** of what it does,
  - its **Type**: XP Enchant, Token Enchant, Pearl Enchant, Credit Enchant, Jackpot Enchant, Explosive Enchant, Layer Enchant, Catch Enchant, Lure Enchant, Effect Enchant, Charity Enchant, Overload Enchant, Discount Enchant, Momentum Enchant or Key Enchant,
  - the **proc chance** for proc enchants,
  - level and price, as before.

  The "+X% XP" multi lines and the "≈ per proc right now" line are gone. To write your own text for any enchant, add `type: "..."` and/or `desc: "..."` to its line in `enchants.yml`.
- **Momentum is in Tier 2** for every tool, as the 9th enchant of that tier. It's no longer at the bottom of the GUI. A tier can now hold up to 10 enchants (5 on top, the rest centred below).
- **Enchant Multi.** A new stat that makes every enchant on a tool proc more often. It is **added up** from all sources and multiplies the proc chance: +15% Enchant Multi turns 2.5% into 2.875%.
  - **Epic, Legendary and Universal perks** now give Enchant Multi on top of their currency boosts: +5%, +10% and +15% at Tier I, scaled up with the perk tier (up to about +52% for a Tier V Universal).
  - Shown in the Omnitool menu under **Attributes → Enchant Multi**, and in every proc enchant's lore as `Chance: 2.5% → 2.875%`.
- **Crops no longer turn into grass.** Harvesting is now done per player: the real farm block never changes, so the server never sends "grass" to anyone.
  - You see an empty spot, then **your own crop** grows back after `regrow-seconds`.
  - Other players aren't affected by your harvests.

## Setup
1. Upload `build\libs\AbyssalGens-1.0.0.jar` and restart.
2. `enchants.yml` (v6) and `perks.yml` (v6) update themselves, and the old files are kept as `-old.yml`. Enchant levels and equipped perks are kept.

## Test checklist
- [ ] Enchant lores show a description, `Type: ... Enchant` and the chance, with no "+X% XP" lines.
- [ ] Tier 2 of every tool shows 9 enchants, including **Momentum**. Nothing appears at the bottom-centre any more.
- [ ] With an Epic+ perk equipped, Attributes shows **Enchant Multi**, and proc lores show `→` the higher chance.
- [ ] Break crops many times, quickly and slowly: they always regrow as your crop, never grass. Relogging doesn't show grass either.
