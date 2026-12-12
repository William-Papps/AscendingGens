# Pearl Hotspot: every 45 minutes, 4x bigger, always spawns

## What changed
- **Every 45 minutes** (was 30). It still lasts 10 minutes and moves around the pond every 2 minutes.
- **4x bigger ring:** the radius goes from 3 to **12** blocks, so the ring is much bigger and easier to fish in.
- **Fixed: announced but never showed up.** If nobody was near the pond when the hotspot started, the pond's chunks weren't loaded. The plugin skipped those spots, found no water, and announced the hotspot anyway with no ring or hologram. Now it loads the pond itself. It also accepts water under lily pads or plants, and if random spots keep missing, it uses the water closest to the middle of the pond. If the pond region really has no water, the console says so.

## Your gameplay.yml is updated automatically
On the first start, `gameplay.yml` goes to `patch: 5`. This sets `fishing.hotspot.every-minutes: 45` and multiplies your current `fishing.hotspot.radius` by 4 (3 becomes 12). It only happens once, so you can change them again afterwards.

## Test
1. Upload the new jar and restart.
2. Run `/abyss hotspot status`. It should say the next one comes in about 45 minutes.
3. Stand away from the pond, then run `/abyss hotspot start`. Go to the pond: the big ring and the hologram should be there.
