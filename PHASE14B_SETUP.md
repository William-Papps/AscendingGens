# Phase 14B - 7x bigger Mine and Farm, /warps, /mine /farm /lake

## Setup
1. Drop the new `AbyssalGens.jar` into `plugins/` and restart.
2. **Run `/abyss buildspawn confirm`** once. It takes 2-4 minutes. It rebuilds the spawn and builds the two new zones.
3. That's all. The build sets the mine/farm regions, the warps, the spawn pads, the NPCs and the world border by itself.

Until you rebuild, `/mine`, `/farm` and `/lake` still work: they take you to the middle of the current areas.

## The new Mine (east, around x 600)
- The mine was too big to fit inside the spawn bowl, so it is now its own walled zone.
- A **101 x 75 x 15** pit. That's 7x the old 49 x 37 x 9 mine (about 114K blocks).
- It sits in a mossy cave with terraced rock walls full of ore veins.
- Around the pit:
  - a deepslate walkway with a minecart track;
  - timber posts with lanterns;
  - rock spires and amethyst geodes;
  - soul-lantern posts.
- Players arrive on a blackstone platform south of the pit. The **Ore Selector** NPC stands there.

## The new Farm (west, around x -600)
- Also its own walled zone, and **not a square**: a flat, round field with a wobbly, petal-shaped edge.
- About 28K crops. That's ~7x the old 65 x 65 field.
- Inside the field:
  - two crossing paths and a ring path split it into 8 plots;
  - a stone plaza with a fountain sits in the middle, where you arrive with the **Crop Selector**.
- Around the field:
  - an azalea hedge, then a path ring with lantern posts;
  - a flowery meadow with oak/birch trees and hay piles;
  - **two red barns** and a **windmill**;
  - grassy hills to the edge.
- To keep lag down, the farm's anti-glitch refresh now only re-sends the 80x80 area around each player.

## Spawn
- The old mine and farm spots are now plain reef floor with **warp pads**: the cyan pad north is the Mine, the green pad east is the Farm. Step on one to warp.
- The pond is "The Lake". The Fish Selector stays there.
- The world border is now big enough for all three areas. The spawn and each zone have their own invisible barrier walls.
- Falling into the void sends you to the **nearest warp**, not always spawn.

## Commands
| Command | What it does |
|---|---|
| `/warps` | Menu: Spawn, Mine, Farm, Lake, Your Island |
| `/warp <spawn\|mine\|farm\|lake>` | Warp there |
| `/mine` | Mine (alias `/mines`) |
| `/farm` | Farm (alias `/farms`) |
| `/lake` | Lake (aliases `/pond`, `/fishing`) |
| `/abyss setwarp <spawn\|mine\|farm\|lake>` | Admin: move a warp to where you stand |

Warps are saved in `config.yml` under `warps:`, and the pads under `warp-pads:`.

## Test checklist
- [ ] `/abyss buildspawn confirm` finishes with "Spawn finished!"
- [ ] `/mine` lands you on the platform; the whole pit shows your ore, and mining and regen work everywhere in it
- [ ] `/farm` lands you at the fountain; the field is round with paths, crops show and harvest everywhere, and regrow works
- [ ] `/lake` puts you on the dock; `/warps` menu works, including Your Island
- [ ] The cyan and green pads at spawn warp you
- [ ] The Ore and Crop Selector NPCs are in their zones and open the menus
