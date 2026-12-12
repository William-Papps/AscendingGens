# Phase 10A – Island teleport, crop regrow, bedrock mine

## 1. Going to your island
**Likely cause:** the floating name tag above each player's head (added in 7A) rides the player as a *passenger*. Paper won't teleport a player who has a passenger into another world, and the islands world is a different world from spawn. That means `/is`, `/is home`, the purple island pad and `/is visit` could silently do nothing.

**Fix:**
- Every teleport in the plugin now goes through one helper. It takes the head tag off first, then teleports, and the tag comes back by itself a moment later.
- This covers `/is`, `/is home`, `/is visit`, the island pad, the void rescue, deleting an island and the spawn void rescue.
- Teleports from other plugins (`/spawn`, `/warp`, `/tp` …) are covered too: the tag is taken off the moment a player types any command.
- If the islands world was unloaded by another plugin, it's loaded again before teleporting.
- If a teleport still fails, the player gets a message, and the console logs a warning with the reason. Send me that line if it ever shows up.

## 2. Crops never turn into grass
- When you harvest a crop, you now see an **empty spot**. It's sent in the same tick as Paper's re-send of the real grass, so the grass never shows, and it's sent again one tick later.
- After `regrow-seconds`, it comes back as **the same crop you're farming**. The crop is sent twice to be safe.
- **Safety net:** every 2 seconds, everyone near the farm is re-sent the farm exactly as it should look for them: their crop everywhere, except empty spots they just harvested. Anything that still slips through is fixed within 2 seconds.
- If your crop selection somehow has no block, it shows Wheat instead of grass.
- `farm.placeholder` can never be grass any more. If it was set to a grass block, it's changed to `AIR`.

## 3. Mining: bedrock for a second, then back
A mined block now turns into **bedrock for 1 second**, then back into the ore you're mining. Explosions and layers do the same.

Your `gameplay.yml` is updated once by itself:
- `mine.placeholder: BEDROCK`
- `mine.regen-seconds: 1`
- `patch: 1` is added, so the update only happens once.

Your regions and other settings aren't touched. You can change the block or the time afterwards, and it won't be changed back.

## Test checklist
1. Run `/is`. You should land on your island. Also try `/is home`, the purple pad at spawn and `/is visit <player>`, and check that your head tag comes back on the island.
2. Run `/spawn` (or your server's spawn command) from the island. It should work, and the tag should come back.
3. Farm for a while, sweeping quickly. Harvested spots should be empty, then come back as your crop, never grass. Then stand still for a few seconds and check that no grass shows anywhere.
4. Switch crops at the Crop Selector, then farm. They should regrow as the new crop.
5. Mine a block. It should turn into bedrock for about 1 second, then back into your ore. Check that explosions and layers do the same.
