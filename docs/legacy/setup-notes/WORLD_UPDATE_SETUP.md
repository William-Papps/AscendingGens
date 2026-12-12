# World update: new IP, spawn, Lake, AFK carpets, Pet Egg, pet slots

## Setup (do this once)
1. Drop the new `AbyssalGens.jar` into `plugins/` and restart. Don't use `/reload`.
2. As an op, run **`/abyss buildspawn confirm`**. This takes about 3–5 minutes. It rebuilds:
   - the **spawn** (without the pond, and with the sky logo);
   - the **Mine**, the **Farm** and the new **Lake** zone;
   - the **AFK carpets**, which are built by themselves at the end.

   It also moves:
   - the fishing area to the Lake;
   - the Fish Selector NPC and the Pet Egg to the Lake plaza;
   - all the warps (`/lake`, `/afk mine`, `/afk farm`).
3. Done. The old AFK square at 0, 600 is removed by itself.

> `/abyss buildafk` rebuilds only the AFK carpets. You won't normally need it.

## What changed
### Scoreboard
- The bottom line now reads **abyssalxgens.minehut.gg**. Your existing `config.yml` is updated by itself (config version 7).

### Spawn: now just a spawn
- The pond, the dock, the old pet egg row and the old mine roof and pillars are gone.
- What's left: the plaza, the island portal and three warp pads:
  - **Mine** (north);
  - **Farm** (east);
  - **Lake** (west, a new blue pad).
- **Look up**: a giant **✦ ABYSSAL GENS ✦** logo with the server IP floats about 50 blocks above the plaza.

### The Lake (`/lake`)
- A walled zone at **z ≈ -600** with:
  - a big round lake, about 100 blocks across, with a small island in the middle;
  - a sandy beach with palms;
  - a dock out over the water;
  - a meadow with trees, and hills around the edge.
- You arrive on a plaza on the south shore. There:
  - the **Fish Selector NPC** stands on the right;
  - the **Pet Egg** stands on the left.
- All fishing (Pearls, hotspot, fishing events) now happens at this lake.

### AFK zones (in the Mine and the Farm)
- **AFK Mining**: an 11×11 **red carpet** just behind where you arrive at the Mine.
- **AFK Farming**: a red carpet on the far west side of the Farm meadow.
- Stand on the carpet to earn while you're AFK. Your levels and earnings are the same as before (1/s, up to 6/s; procs +10% per level).
- Each carpet has an **Upgrade Anvil**. Right-click it to upgrade **that carpet only**: Mining in the Mine, Farming in the Farm. Upgrades cost 50 Credits each, as before, and the levels players already bought are kept.
- To get there:
  - `/afk mine` or `/afk farm`;
  - `/afk`, which opens `/warps`;
  - the **AFK Mining** and **AFK Farming** buttons in `/warps`.

### Pet Egg (at the Lake)
- The egg menu is redesigned, with a gold/pink/purple frame and egg-shaped hatch buttons (x1 / x3 / x10).
- **Hatching animation**: the egg cracks, pet icons spin past (fast, then slow), and it lands on your best pet. Everything you hatched is shown underneath, with buttons to go back or open `/pets`.

### Pet slots: only in `/store` now
- `/store` → **Gamepasses** has a **Pet Slot** button. It buys your next slot with Credits, one at a time, up to 8, and equips your best pets straight away.
  - Prices: 250 / 750 / 2,000 / 5,000, then **7,500 for the 8th slot**.
  - These can be changed in `pets.yml` under `slot-prices` and `extra-slot-price`.
- `/pets` no longer sells slots. A locked slot says "Buy it in the /store", and clicking it opens the store.
- The old one-off "Extra Pet Slot" gamepass is hidden. Anyone who already bought it keeps their slot.

## Test checklist
- [ ] The sidebar shows `abyssalxgens.minehut.gg`
- [ ] `/abyss buildspawn confirm` finishes, and the AFK pads message follows it
- [ ] At spawn: no pond. Look up and the logo is visible. The blue Lake pad sends you to the Lake.
- [ ] Lake: fish from the dock or the beach and Pearls come in. The Fish Selector and the Pet Egg are on the plaza.
- [ ] Pet Egg: hatch x1 and x10. The animation plays, the results show, and Back works.
- [ ] `/afk mine` and `/afk farm`: stand on the red carpet and the boss bar shows earnings
- [ ] The anvil in the Mine only shows Mining upgrades; the anvil in the Farm only shows Farming
- [ ] `/store` → Gamepasses → Pet Slot: buy one, and `/pets` shows one more open slot
