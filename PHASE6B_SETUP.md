# Phase 6B – Tool Upgrades Grid (like the video)

## Install
Upload `build\libs\AbyssalGens-1.0.0.jar` and restart. Nothing else to change: `tools.yml`, prices and player progress stay the same.

## How it works now
Right-click the Omnitool → **Tool Upgrades** opens **Pickaxe / Hoe / Rod Upgrades** (whichever mode you're in).

- **The grid** has 28 tools per page, and the 50 upgrades fit on 2 pages.
  - Every upgrade is its own tool, for example **Copper Pickaxe I, II, III, IV, V**, then **Iron Pickaxe I** …
  - The stack number on each item shows its tier (1–5).
- **Each tool's tooltip** (like the video):
  - `BUFF SKIN` and a line such as *"A Copper Pickaxe III that makes you gain more Tokens from mining."*
  - **Information:** `Buff » ⛃ x1.77 Multiplier` and `Price » $…`.
  - **OWNED** (click to wear its look), **NEXT UPGRADE** (click to buy), or **LOCKED** (*"Buy the pickaxe before this one first"*).
- **BUY BEST** (bottom middle) buys the next tools one by one until you can't afford the next one. Its tooltip shows your balance, how many you can buy and the next price.
- **Tabs on top:** Pickaxe, Hoe and Rod. Each shows the tool you're wearing, its multi and your upgrade count.
- **Bottom row:** back arrow (bottom left), page arrows on both sides of Buy Best, and the info book (bottom right).
- The menu opens on the page that holds your next upgrade.

## Test checklist
- [ ] Each tab opens with the right title (Pickaxe / Hoe / Rod Upgrades).
- [ ] Clicking the NEXT tool buys it; clicking a locked one says to buy the one before.
- [ ] BUY BEST buys several in a row and stops when money runs out.
- [ ] Clicking an owned tool changes your Omnitool's look.
- [ ] Page 2 shows upgrades 29–50.

## Next
- **6C:** perks like the video (tickets, pity, index, confirmations).
- **6D:** resource pack with real custom textures for every skin.
