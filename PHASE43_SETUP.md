# Phase 43: Zone selector icons

Every zone in the **Ore, Crop and Fish Selectors** (38 ores, 38 crops, 45 fish) now has its own **Atlantis icon**. Each one also clearly shows whether that zone is **locked, unlocked or selected**.

## The icons
Each icon is a little underwater tile with the zone's item floating in it:
- **The water gets deeper tier by tier.** It starts as bright sunlit shallows and gets darker and bluer, ending in the purple-black abyss. Deep tiers get glowing specks.
- **Ores** sit on a rocky floor with glinting specks. **Crops** grow on a sandy bed with seagrass that glows deep down.
- **Each fishing zone has its own scene:**
  - **Shallows:** a sunlit sandy floor.
  - **Kelp Forest:** swaying kelp.
  - **Coral Reef:** colourful coral.
  - **Lagoon:** lily pads on the surface.
  - **Shipwreck:** a broken plank, a mast and gold coins.
  - **Open Ocean:** a far-off school of fish.
  - **Twilight Zone:** a faint jellyfish.
  - **Midnight Zone:** an anglerfish's glowing lure.
  - **The Abyss:** glowing cracks and red eyes in the dark.
- **The item** is the zone's real item, drawn by the player's own game (so the chest and conduit stay 3D). Blocks show their front face.

## Locked, unlocked, selected
| Look | Tile | Name and tooltip |
|---|---|---|
| **Selected** | a thick **gold rim** with a shine running round it, a **green ✔ badge** and twinkling corners | `✔ Name` in green; the tooltip starts with **✔ SELECTED** (you're mining / farming / fishing for this) |
| **Unlocked** | a **teal rim** with pearl corners | white name; **UNLOCKED** and **➜ Click to select** |
| **Locked** | **darkened**, with a grey rim and a **padlock** (you can still see the item) | `🔒 Name` in red; **🔒 LOCKED (Prestige N, you're P)** |

- **How to read this** (book, bottom-left) explains the three looks.
- The **Selected** button at the bottom shows your current zone's tile.
- **Without the pack**, or for players on 1.21.3 and older, the menu looks like before: real items, gray dye for locked and a glint on the selected one.
- If you change a tier's `icon:` in `selectors.yml`, that tier goes back to the plain item, so it never shows the wrong picture.

## Install
1. **Pack first.** Upload the new `resourcepack/AbyssalGens-Pack.zip` (7.5 MB) to the same place as before. In `config.yml`, set `resource-pack: sha1:` to `c660aed562f2ea8b81f9dc45f65fd5e25cd7f31c`.
2. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.

## Test
- [ ] Open the **Ore Selector**. Every ore is a tile with its block on it, and the water gets darker further down the list.
- [ ] Your current ore has the **gold rim and ✔**. Unlocked ones have a **teal rim**, and locked ones are **dark with a padlock**.
- [ ] Hover each kind. The first tooltip line says **✔ SELECTED**, **UNLOCKED** or **🔒 LOCKED** (with the prestige you need).
- [ ] Click an unlocked zone. The gold rim moves to it.
- [ ] Open the **Crop** and **Fish Selectors**. Fish zones have their own scenes (kelp, coral, the shipwreck...).
- [ ] The **chest** (Sunken Chest) and **conduit** show as small 3D models on their tiles.
