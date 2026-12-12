# Phase 20A: pet revamp part 1 (eggs, Dragon Egg podium, egg menu, deleting pets, hide pets) + effect enchants removed

## Effect enchants removed
- **Gone:** the 7 potion-effect enchants.
  - Pickaxe: Haste, Swiftness, Conduit Core.
  - Hoe: Fleet Foot, Spring Step.
  - Rod: Dolphin's Grace, Conduit Blessing.
- **Refund:** players who bought them get back every Token they spent, the next time they join. They see a chat message about it.
- **Automatic:** `enchants.yml` is now v13 and replaces the old one by itself. The old file is kept as `enchants-old.yml`.

## 18 eggs, 0 to 250,000 prestige
- **Fewer eggs:** there are now **18 eggs** instead of 36.
- **Prestige spacing:** the same smooth curve as the enchants. The early gaps are small and they grow steadily.
- **Pearl prices:** matched to what fishing pays at each egg's prestige, ending at **100T** for the last egg.

| # | Egg | Prestige | Pearls per hatch |
|---|---|---|---|
| 1 | Shallows | 0 | 110 |
| 2 | Tide Pool | 870 | 3.1K |
| 3 | Kelp Forest | 3,500 | 39K |
| 4 | Seagrass Meadow | 7,800 | 240K |
| 5 | Coral Reef | 14,000 | 1.5M |
| 6 | Pearl Bed | 22,000 | 8.1M |
| 7 | Lagoon | 31,000 | 33M |
| 8 | Mangrove Swamp | 42,000 | 150M |
| 9 | Shipwreck | 55,000 | 570M |
| 10 | Open Ocean | 70,000 | 2.5B |
| 11 | Hurricane Seas | 87,000 | 11B |
| 12 | Glacier Bay | 105,000 | 37B |
| 13 | Hadal Trench | 125,000 | 150B |
| 14 | Bioluminescent Bay | 145,000 | 500B |
| 15 | Volcanic Vent | 170,000 | 2T |
| 16 | Atlantis | 195,000 | 7.9T |
| 17 | The Abyss | 220,000 | 26T |
| 18 | Leviathan's Throne | 250,000 | 100T |

### Pets
- **7 pets per egg,** each with a **rarity:**

  | Rarity | Chance per hatch |
  |---|---|
  | Common | 40% |
  | Uncommon | 25% |
  | Rare | 16.5% |
  | Epic | 10% |
  | Legendary | 6% |
  | Mythic | 2% |
  | Huge | 0.5% |

- **Strength:** the best pet goes from x1.2 in the first egg to about x216 in the last. That is the same range as before, spread over 18 eggs.
- **Old pets carry over:** pets from the 18 removed eggs turn into the pet of the **same rarity** from the new egg closest in strength.
  - Golden, Rainbow, Void and Celestial levels are kept, and so are equipped pets.
  - This happens the next time each player joins, with a chat message.
- **Automatic:** `pets.yml` is now v5 and replaces the old one by itself. The old file is kept as `pets-old.yml`.

## Dragon Egg on a podium
- **The egg at the lake is now a Dragon Egg** on a podium:
  - a 5x5 blackstone base with steps on every side;
  - a purpur step;
  - crying obsidian under the egg;
  - blackstone posts with amethyst on the 4 corners.
- **Effects:** it spins and bobs with portal sparkles around it, and has a new hologram.
- **Clicking:** you can click anywhere on the podium to open the menu.
- **Built automatically:** the podium builds itself when the server starts, under wherever the egg is.
  - It only fills empty spots, so it never breaks anything.
  - If you move the egg with `/abyss egg`, the old podium is taken down and a new one is built under the egg.

## Egg menu (right-click the egg)
- **Top: the egg.** Price per hatch, your Pearls, how many hatches you can afford, the prestige needed, and pets found.
- **Middle: the 7 pets.** Each shows its rarity, boost, % chance ("1 in N") and how many you own, broken down by Golden/Rainbow/... level.
  - Pets you haven't found yet show as **???**, but you still see their rarity, boost and chance.
- **Chance bar:** under each pet is a pane in its rarity colour. The number on the pane is its % chance.
- **Info row:**
  - **How Pets Work:** hatch, equip, boost, forge, clean up.
  - **Lucky Hatches:** your Golden/Rainbow/Void hatch chances and Pet Power. Click it to upgrade them.
  - **Your Pets:** your multi, equipped slots, and pets owned out of the max.
  - **Next Egg:** when the next egg unlocks and how many prestiges you still need.
- **Hatch x1 / x3 / x9 buttons.** Each shows the cost, and how many more Pearls you need if you can't afford it.
- **◀ ▶ arrows** flip to the previous or next egg. Locked eggs can be opened just to look at their pets.
- **Egg Selector:** all 18 eggs on one page, in order, each showing its price, prestige, best pet, Huge pet and pets found.

## Deleting pets (/pets, Delete Pets button)
- **Marking pets.** The menu shows your pets, weakest first. You mark pets first, then confirm.
  - **One by one:** left-click marks 1 more copy, right-click unmarks 1, and shift-click marks or unmarks every copy.
  - **All of a rarity:** click All Commons, All Uncommons, All Rares, and so on up to All Huge Pets. Click again to unmark them.
  - **Below a multi:** click the button, then type a multi in chat (e.g. `25`, `2.5` or `1.5k`). Every pet weaker than that gets marked. Type `cancel` to stop.
  - **Forged Pets switch:** by default the bulk buttons skip Golden and higher pets. Turn the switch on to include them.
- **Equipped pets are never deleted.**
- **Confirm screen:** it shows how many of each rarity will go, and the strongest pets marked. Nothing is deleted until you click **Yes**.

## Hide pets (/toggles)
- **Show My Pets:** hides or shows your own pets. This is also the button in /pets.
- **Show Other Players' Pets (new):** hides everyone else's pets for you only. Good for busy spots.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change. Keep the 19B pack, SHA-1 `5a27e127b30e6017b7d2c2ba2ce46b519a95adcc`.

## Test
1. **Enchants:** open the enchant menu on each tool. The effect enchants should be gone. If you had any, check you got the "Tokens back" message.
2. **Podium:** go to `/lake` and check the Dragon Egg stands on its podium.
3. **Egg menu:** right-click the egg. Read through it, flip eggs with the arrows, and hatch x1.
4. **Egg Selector:** check all 18 eggs are on one page.
5. **Delete Pets:**
   - mark a few pets by hand;
   - try **All Commons**;
   - try **Below a Multi** (type a number);
   - confirm and check the right pets went;
   - check an equipped pet can't be marked.
6. **Toggles:** in `/toggles`, turn off **Show Other Players' Pets** with someone else nearby. Their pets should vanish for you.

## Coming next
- **20B:** custom textures for every pet, for the eggs, and for the /pets and egg menus. The pets that follow you will be the actual custom pets.
- **19C:** proc messages, with a toggle in the enchant menu.
