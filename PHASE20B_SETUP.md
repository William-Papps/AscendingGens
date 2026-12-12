# Phase 20B: pet revamp part 2 (3D pets, pet and egg textures, menu icons, 3D Dragon Egg)

## 3D pets that follow you
- **Every pet has its own 3D model:** 126 in all.
  - 7 pets for each of the 18 eggs.
  - Every Huge pet is its egg's Mythic pet, bigger, with a gold crown.
- **Themed eggs.** Each egg's pets match it:
  - Shallows: cod, frog, turtle.
  - Hadal Trench: anglerfish, vampire squid.
  - Volcanic Vent: magma crab, lava eel, vent worms.
  - Leviathan's Throne: the abyss herald, the leviathan, and more.
- **Your equipped pets follow you as these models.** The best 3 equipped pets follow you, the same as before.
- **How each pet moves:**
  - **Swimmers** (fish, whales, eels, turtles): float at shoulder height and wiggle their tail as they swim.
  - **Flyers** (birds, rays): fly with a bigger bob.
  - **Hoverers** (jellyfish, ghosts, plankton): drift gently.
  - **Walkers** (crabs, frogs, otters): walk on the ground behind you and hop while they move.
- **Following:** pets glide after you, turn to face where they're going, and face your way when you stand still. They never sink into the floor.
- **Size by rarity:** Commons are small and Mythics a bit bigger. Huge pets are about 1.7 blocks long.
- **Glow:** glowing parts (lava cracks, jellyfish lights, eyes) light up in the dark. Huge pets and Void-level forged pets also get a coloured outline, and forged pets still sparkle.
- **Name tag:** each pet's name and forge level float above it.
- **Without the pack:** pets fall back to the old spinning mini blocks.

## Pet and egg textures in the menus
- **Pet pictures:** every pet shows its own picture in:
  - /pets;
  - the egg menu;
  - Delete Pets;
  - the hatching animation.
- **Egg icons:** each of the 18 eggs has its own painted icon, for example waves, coral stripes, ship planks, glacier ice, lava veins, or the golden scales of Leviathan's Throne.
- **Locked eggs** show a greyed-out egg with a padlock.

## Menu icons
- **New button icons** in /pets, the egg menu, the Egg Selector, Delete Pets and Pet Upgrades. For example:
  - pet slots: empty, buy and locked;
  - the show-pets eye;
  - Equip Best;
  - the multi star;
  - the forge anvil;
  - the delete bin;
  - the how-to book;
  - Lucky Hatches;
  - the hatch-animation switch;
  - arrows, back, close, confirm and cancel.
- **Chance bars:** the bars under each pet in the egg menu are now gems in the rarity's colour. Delete Pets' "All Commons / All Uncommons ..." buttons use the same gems.
- **Unfound pets** show a dark "?" critter.

## 3D Dragon Egg
- **The egg on the lake podium is now a custom 3D Dragon Egg:**
  - dark purple shell with glowing magenta veins;
  - four gold claws holding it;
  - a gold ring at the base.
- It still spins and bobs.

## Pet name fix
- **Swapped names fixed:**
  - The **Legendary** pet in Leviathan's Throne is **Abyss Leviathan**.
  - The **Mythic** pet is **Poseidon's Steed**.
- **Automatic:** `pets.yml` is now v6 and replaces the old one by itself. The old file is kept as `pets-old.yml`.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:**
   1. Upload `resourcepack/AbyssalGens-Pack.zip` to mc-packs.net.
   2. In `config.yml`, set `resource-pack.url` to the new link and `resource-pack.sha1` to:
      `67aed671a179475f7a7969dce2d85d215a568c01`
   3. Run `/abyss reload` or restart.
   - The pack is now about 4.6 MB, mostly because of the 3D pets.

## Test
1. **Pets following you:** equip pets from a few different eggs, then walk, sprint, jump and stand still.
   - Fish should swim and wiggle.
   - Crabs and frogs should walk on the ground and hop.
   - Jellyfish and ghosts should hover.
   - Pets should face where they're going, and face your way when you stop.
2. **Huge pet:** give yourself one, e.g. `/abyss givepet <you> huge_leviathan`. Equip it and check it's bigger, crowned and outlined.
3. **/pets:** check every pet shows its picture and the bottom row has the new icons.
4. **Egg menu (right-click the Dragon Egg):**
   - check the egg icon, the pet pictures and the "?" for unfound pets;
   - check the gem chance bars;
   - check the info-row and bottom-row icons;
   - flip to a locked egg and check it shows the padlocked egg.
5. **Egg Selector:** unlocked eggs should be painted and locked ones grey with a padlock.
6. **Delete Pets:** check the rarity gems, the confirm screen icons, and the pet pictures.
7. **Dragon Egg:** go to `/lake` and check the podium egg is the 3D egg with gold claws and glowing veins.
8. **Toggles:** in `/toggles`, turning off **Show My Pets** should still hide them.

## If something looks off
These are optional `config.yml` settings. They are not in the file by default.
- **Pets walk backwards or sideways:** add
  ```yaml
  pets:
    model-yaw-offset: 180
  ```
  (try 180, 90 or -90).
- **Pets are too big or too small:** add `model-size: 1.2` (or 0.8, etc.) under the same `pets:` key.

## Coming next
- **19C:** proc messages showing how much each enchant gave, with a toggle in the enchant menu.
