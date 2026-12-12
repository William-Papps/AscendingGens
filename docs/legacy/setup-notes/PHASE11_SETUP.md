# Phase 11 - Mine ore fix, Shards from enchants only, soulbound armor

Drop the new `AbyssalGens.jar` into `plugins/` and restart. No config changes needed.

## Ores turning into stone after a break
After the BEDROCK second, the block now comes back as the ore you have selected (Coal and every other ore).
The cause: when a mine block changes, the server also re-sends the real blocks around it (stone), which covered up your ore.
The plugin now re-sends your ore for the broken block and every mine block within 2 of it, twice:
- right after the break, then again 6 ticks later;
- right after the regrow, then again 6 ticks later.

## Shards come only from Shard enchants
Harvesting a crop no longer pays Shards by itself. Shards only come from a Shard enchant proc:
- Shard Sprout, Crystal Roots, Shard Harvest, Prism Bloom, Shard Storm.

A proc pays the same amount as before:
- power × the crop tier's Shard value × your Shard multis.
- Lucky Harvest style multipliers still multiply it.

Explosion and layer procs don't add Shards.

## Soulbound armor
- Each piece has Curse of Binding, so it can't be taken off (the curse is hidden in the tooltip).
- Every second the plugin checks each player:
  - If an armor slot isn't their set, the set is put back.
  - Any copy in the inventory, offhand or cursor is deleted.
  - This also covers creative mode.
- Armor pieces can't be dropped, never spawn as items, and are not dropped on death.

## Multis on hover
Hovering over any worn piece shows:
- ✦ Soulbound
- Money / XP / Tokens / Shards multis it gives right now, plus the max of each
- your levels bought out of the total, and your set number

The lore updates every time you level up in /armor.

## Test checklist
- [ ] Select Coal, break ore: bedrock for 1s, then coal again (also the blocks around it)
- [ ] Farm without Shard enchants: no Shards. With one: Shards only when it procs
- [ ] Try to take armor off (survival and creative), drag, shift-click, number keys, drop: it stays on
- [ ] Hover over a piece: soulbound line and the 4 multis
