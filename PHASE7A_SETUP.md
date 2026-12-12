# Phase 7A – Fixes & quick changes

## What's new
- **Smooth head tag.** The rank / prestige / money text now *rides* the player, so the client moves it with you. It no longer lags behind or slides after you. You can change its height with `nametag.offset` in `store.yml` (default `0.55`).
- **Prestige in chat**, just left of your name and in your rank's colours: `[Rank] ✦12 Name » hi`.
  - The look is `chat.prestige-format` in `store.yml` (`<p>` = the number).
  - Old `store.yml` files work automatically, so you don't need to edit anything.
- **Generator Shop has no prestige locks.** Anyone can buy (and upgrade/add) any tier if they have the money. The shop opens on the page with the best gen you can afford.
  - To bring the locks back, set `settings.prestige-locks: true` in `generators.yml`.
- **Levels reset every prestige.**
  - Prestige 1 still needs Level 20, then 25, 30 and so on, but your Level goes back to 0 each time. Extra XP carries over.
  - Each prestige takes about the same time as before.
  - `/prestige max` and auto prestige still chain several prestiges if you have the XP.
  - **Existing players** are converted once on join: their progress toward the next prestige is kept as the same %.
- **+1 Generator Slot every 3 prestiges.**
  - Existing players get the slots for the prestiges they already have, once.
  - `/prestige give|take|set` adds or removes these slots to match.
  - Settings: `prestige.gen-slot-reward` and `prestige.gen-slot-every` in `gameplay.yml`.
- **Farm crops no longer turn into grass** after you break them. They grow back as your selected crop. (A race between the real block update and your own crop view caused it; mine ores had the same fix.)
- **Area enchants are virtual.** Explosion and layer procs still pay for every block they would hit, but they no longer break anything, so the mine and farm stay full.
- **Perks only give stats now** (`perks.yml` version 5, which updates itself; the old file is kept as `perks-old.yml`).
  - No more explosion size, proc chance, extra catch or lure.
  - Every perk keeps its id, rarity and tier, so equipped perks stay equipped. They now give currency boosts instead.
- **Plain click switches the tool** in the Omnitool menu. You no longer need to shift-click a mode tab: one click switches your Omnitool and shows its enchants.

## Setup
1. Upload `build\libs\AbyssalGens-1.0.0.jar` and restart.
2. Nothing else is required. `perks.yml` updates itself. The new keys in `store.yml`, `gameplay.yml` and `generators.yml` have built-in defaults, so your edited files keep working.

## Test checklist
- [ ] Walk, sprint and fly: the head tag stays locked above heads with no delay. After `/spawn` or another teleport it comes back within a moment.
- [ ] Chat shows `✦<prestige>` left of your name in your rank's colours.
- [ ] `/gens`: every tier can be bought with enough money, with no "Requires Prestige".
- [ ] Prestige: your Level drops to 0, and the boss bar shows `Level 0/25` and so on.
- [ ] Every 3rd prestige gives "+1 Generator Slot", and the scoreboard slot max goes up.
- [ ] Break crops: they regrow as your crop, not grass.
- [ ] An explosion or layer proc pays out but leaves the blocks in place.
- [ ] `/perks` Perk Index: every perk shows only currency boosts.
- [ ] In the Omnitool menu, a normal click on the Hoe or Rod tab switches your tool.
