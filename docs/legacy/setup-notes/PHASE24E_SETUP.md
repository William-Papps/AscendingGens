# Phase 24E: No stone tools, Netherite tools in /shop, no generator crate prizes

## No stone tools when you spawn
The stone tools don't come from AbyssalGens: the Omnitool starts as the wooden Driftwood skin. They come from **EssentialsX's newbie kit**, which gives every new player stone tools by default.
- **The real fix,** in `plugins/Essentials/config.yml`: find the `newbies:` section and set `kit: ''` (empty), so it reads:
  ```yaml
  newbies:
    kit: ''
  ```
  Then restart, or run `/essentials reload`.
- **AbyssalGens safeguard:** a new player's plain stone sword, shovel, pickaxe, axe and hoe are now removed 1 and 5 seconds after their first join. The Omnitool is never touched, even with the Coral skin, which is a stone tool underneath.

## /shop: Tools
- **A new Tools button** (the Netherite pickaxe) sits in the middle of the bottom row of `/shop`. The Water Bucket and Sell Wands moved over one spot each to make room.
- **On sale:** a Netherite **Pickaxe, Axe, Shovel and Hoe**, each with **Efficiency XXV** (instant breaking) and **Unbreakable**.
- **Price:** **$25,000** each, paid with Money. To change it, add this to `config.yml`:
  ```yaml
  shop:
    tool-price: 25000
  ```
- **Building only:** they're for building on your island. Only the Omnitool earns in the Mine, Farm and Lake.

## Crates (crates.yml version 7)
- **Removed:** the **"best generator you can afford"** prize, from every crate:
  - Common: 4
  - Rare: 8
  - Epic: 16
  - Legendary: 32
  - Abyssal: 64
- **Where the chance went:** the other prizes in each crate are a bit more likely now.
- **Monthly crate:** unchanged.
- **Your old file** is saved as `crates-old.yml`.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Essentials:** set `newbies: kit: ''` as shown above.
3. **Pack:** no change.

## Test
1. **New player:** join with an account that has never played (or an alt). You should have no stone tools, only the Omnitool.
2. **/shop → Tools:** buy a pickaxe. It should be Netherite, Efficiency XXV and Unbreakable, and break blocks on your island instantly.
3. **/crates:** preview each crate. There should be no "Generator (best you can afford)" prize.
