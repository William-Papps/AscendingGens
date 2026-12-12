# Phase 44: Textured menus

Six menus now have a full **Atlantis background** instead of glass panes: **Tool Perks, Enchants, the compass Menu, Pets, Rings and the Ore / Crop / Fish Selectors**. Every button that was still a plain item has its own icon too.

Preview of all six (drawn offline from the real pack files and the game's own font): `docs/phase44-menus.png`

## What changed
**Every textured menu has:**
- carved deep-blue sea-stone walls with rippling light
- a gold frame with pearl corners
- a gold title banner, with the menu's name in readable bold gold letters
- a socket behind every button, and engraved tridents, shells and stars in the empty spots
- your own inventory restyled to match; the dark "Inventory" label sits on a pearl plaque, so it stays readable

Names and tooltips are unchanged: they're still the normal game tooltips.

| Menu | Background | New button icons |
|---|---|---|
| **Tool Perks** | a purple slot-machine cabinet: brass bulbs around the reel (they light up during a roll), a framed reel with a gold pay line, a ticket counter | Pity gauge (fills up as pity climbs, glows gold when the next roll is guaranteed), Perk Index, Confirmations, Roll Max, animation on/off, back arrow |
| **Enchants** | tool tabs on a gold chain, a framed tier rail, the enchant grid between two Atlantean columns, a sandy sea floor with kelp | Tier I-V stone plaques (the open tier glows in its colour), Keys, Abilities (your equipped ability's badge if you have one), Perks, the proc-message bell (on / off) |
| **Menu (compass)** | one coloured lane per row, a round gold frame for your head | a round emblem for each row (Getting Around, Your Island, Your Tool, Progress, Shops, Style, Help, Rings), glowing page dots |
| **Pets** | teal sockets for your pets, gold-framed sockets for the 8 pet slots | (already had their own icons) |
| **Rings** | a gold-framed row for your ring slots (it fits however many slots the server has), violet sockets for owned rings | (already had their own icons) |
| **Ore / Crop / Fish Selector** | sunlit water fading to the deep, with a rocky (ore), seagrass (crop) or coral (fish) sea floor | "How to read this" key; the zone tiles from Phase 43 |

## Who sees it
- **Players with the pack** see the textured menus.
- **Pack off** (`resource-pack.enabled: false`): the menus look exactly like before, with the glass panes.
- **Players who decline the pack:** the menu title shows a few small boxes before the name, and the empty spots have no glass. If that bothers you, set `resource-pack.required: true`.
- **1.20.6-1.21.3 players** (ViaBackwards) see the backgrounds, but some new button icons fall back to normal items.

## Install
1. **Pack first.** Upload the new `resourcepack/AbyssalGens-Pack.zip` (8.0 MB). If the host gives you a new link, put it in `config.yml` `resource-pack: url:`. Then set `resource-pack: sha1:` to `69fdd3e1aaed68d2cc34304406f48788eeed34bb`.
2. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
3. If the textures don't show up, run `/abyss pack`.

## Test
- [ ] **Compass menu:** a stone and gold background with **"Abyssal Gens"** on the banner. Each row has its own colour lane and round emblems on both ends. Your head is in the gold circle. The page dots glow. Check page 2 as well.
- [ ] **Enchants:** the tool tabs hang on the gold chain, and tiers I-V are stone plaques. Click a tier: its plaque lights up. The Keys tab, Abilities, Perks and the bell all have icons. Click the bell: it switches to the crossed-out bell.
- [ ] Click an enchant, go back, and change tool tab: the background stays.
- [ ] **Tool Perks:** the purple cabinet with brass bulbs. Roll once with the animation on: the bulbs light up in a chase, and the arrows point at the pay line. The pity gauge fills up as your pity climbs.
- [ ] Open Perks from the Pickaxe, Hoe and Fishing Rod: the title fits the banner each time ("Fishing Rod Perks" is the longest).
- [ ] **Pets:** your pets sit in teal sockets, and the 8 slots in the gold frame. Equip and unequip one.
- [ ] **Rings:** the ring slots sit inside the gold frame, with no gap and no extra socket.
- [ ] **Ore, Crop and Fish Selector:** each has its own sea floor, and the key book has its icon.
- [ ] In every menu, hover items: tooltips look normal. The "Inventory" label is readable. Nothing can be put into the empty sockets.
- [ ] Optional: set `resource-pack.enabled: false`, restart, and check that the menus go back to glass.
