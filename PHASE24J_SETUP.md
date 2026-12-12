# Phase 24J: The new compass menu

The compass (and `/menu`) now has **every useful feature**, over **2 pages**. Each button has its **own custom picture**: a rounded tile in its row's colour, with its own symbol. The compass itself is a **gold compass whose needle swings**.

## Page 1

| Row | Colour | Buttons |
|---|---|---|
| **Getting Around** | cyan | Warps · Spawn · The Mine · The Farm · The Lake · AFK Zones · Your Island |
| **Your Island** | green | Island Upgrades · Generator Shop · Your Generators (`/genmenu`) · Collector · Sell All · Gen Slots · Island Team |
| **Your Tool** | purple | Omnitool · Enchants · Selector · Abilities · Pets · Armor · Sell Wands |
| **Progress** | gold | Level · Prestige · Prestige Shop · Multipliers · Milestones · Crates · Booster Backpack |

## Page 2

| Row | Colour | Buttons |
|---|---|---|
| **Shops & Money** | orange | Shop · Store · Ranks · Gamepasses · Pay a Player · Balances · Player Vaults |
| **Style & Tops** | pink | Cosmetics · Cosmetic AH · Christmas Case · Leaderboards · Island Top |
| **Help & Settings** | grey | Tutorial · Settings (`/toggles`) · Fishing Minigame · All Commands · Island Help |

**New in the menu:** Spawn, Your Generators, Sell All, Abilities, Sell Wands, Booster Backpack, Ranks, Gamepasses, Pay a Player, Player Vaults, Cosmetics, Cosmetic AH, Christmas Case, Tutorial, Settings, Fishing Minigame and Island Help.

## Details
- **Row labels:** coloured glass on both ends of each row names the row, e.g. "Getting Around".
- **Every button shows:**
  - its row
  - what it does
  - its command
  - how to click it
- **Live info on some buttons:**
  - **Your Island:** your island's name, or "click to make one".
  - **Your Generators:** how many you've placed.
  - **Gen Slots:** used / max.
  - **Level and Prestige:** your current numbers.
  - **Balances and Pay a Player:** all your currencies.
- **AFK Zones:** left-click for AFK Mining, right-click for AFK Farming.
- **Pay a Player:** puts a clickable `/pay ` in chat, ready to finish typing.
- **Balances and All Commands** print to chat. The command list now includes the newer commands.
- **Your head** (top middle) shows all 5 currencies, your prestige and your level.
- **Bottom row:** ← Previous / Next → arrows, page dots (click to jump), and Close in the middle.
- **The title** shows the page: `✦ Abyssal Gens · 1/2`.
- **The hotbar compass's lore** lists the 7 row colours. Everyone's old compass is swapped for the new one automatically.
- **Pack off:** the buttons show normal Minecraft items instead (a compass, wheat, a chest...), so nothing ever looks broken.

## Install
1. **Pack:** the textures changed.
   - Upload the new `resourcepack/AbyssalGens-Pack.zip` to the same place as before.
   - In `config.yml`, update `resource-pack: sha1:` to `3a14f4be603327aaf2b70881654b5998b3d40609`.
   - If you forget, the plugin works out the right SHA-1 itself and tells admins on join (24B).
2. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.

## Test
1. **Compass:** join and look at the compass in slot 9. It should be gold, with a needle that swings a little.
2. **Page 1:** right-click it. Check the 4 coloured rows, the labels on the sides, and that each button opens the right thing.
3. **Page 2:** click **Next →** or the second page dot. Try Pay a Player (a clickable `/pay` in chat) and Balances (all 5 in chat).
4. **AFK Zones:** right-click it. You should go to AFK Farming.
