# Phase 32: AFK zone picker

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`. Delete the old jar.
3. Start the server.

No config files change.

## What's new
Two ways now open a small **AFK Zones** menu instead of warping you straight to the mine:
- the **AFK Zones** button in the compass menu;
- plain `/afk`.

The menu has three buttons:

| Button | What it does |
|---|---|
| **AFK Mining** (pickaxe) | Warps you to the mine AFK zone and shows your AFK Mining level |
| **AFK Farming** (hoe) | Warps you to the farm AFK zone and shows your AFK Farming level |
| **Back** | Returns to the compass menu |

`/afk mine` and `/afk farm` still warp you straight there.

## Test
- [ ] Compass, then AFK Zones: the picker opens.
- [ ] Click AFK Mining: you land at the mine AFK pad.
- [ ] Click AFK Farming: you land at the farm AFK pad.
- [ ] Back returns to the compass menu.
- [ ] Plain `/afk` opens the same picker.
