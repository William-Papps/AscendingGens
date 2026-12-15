# Interface design standards

Applies to every chest menu, signature interface, scoreboard, boss bar, title and announcement. Colours come from
`ui-palette.yml`.

Sources studied (2026-12-14): Nielsen Norman Group *10 Usability Heuristics*, Game Accessibility Guidelines (basic and
intermediate), Xbox Accessibility Guideline 114 (UI context), MC GUI Designer docs (position calculation), Nexo glyph
documentation (custom GUIs), and the UI Peeps resource index.

## 1. Before designing a menu, write down

The player's goal, the information they need to decide, the primary action, secondary actions, how they navigate in
and out, and what deserves the most emphasis. If you can't fill this in, the menu isn't ready to lay out.

## 2. Default: Minecraft-native

* **Keep the vanilla chest background** for ordinary menus (shops, upgrades, settings, lists). Never decorate empty
  slots, and never put decorative panes that look clickable.
* Improve the menu with: original item icons, logical slot groups, short names, concise lore, readable prices and a
  clear "before → after" for upgrades.
* The player's own inventory and hotbar always stay unchanged.
* **No custom graphical backgrounds.** Every menu is a plain vanilla chest, the rune and constellation screens too: the
  owner had their artwork removed on 2026-12-15. Don't add one without asking the owner.

## 3. Heuristics applied to chest menus

| Heuristic | Rule here |
|---|---|
| Status visible | Page "2/5", cooldowns, "Owned" / "Equipped" in lore. Click feedback: a sound plus an immediate item change. |
| Speak the player's language | Player-facing names, never config IDs. One meaning per icon across all menus. |
| Control and freedom | Back in the bottom-left slot and Close in the bottom-centre on every menu. Closing never performs an action. |
| Consistency | Same slot for paging arrows (bottom row, slots 48 and 50), Back, Confirm, Info. Same icon means same action. |
| Error prevention | Cancel shift-click, number-key and drop on menu slots. Purchases over a threshold and destructive actions go through a confirm menu. Unavailable options are shown locked, with the reason. |
| Recognition, not recall | Cost, requirement and keybind are on the item itself. |
| Efficiency | Shift-click for x10 or max where it makes sense; right-click for the secondary action, stated in lore. |
| Minimalism | Lore of 3–6 lines: what it is, the number that matters, the action line. No paragraphs. |
| Error recovery | On failure, state the reason and the next step: "Need 1.2k Qi more — mine or sell to earn it." |
| Help | One "?" info item in a fixed slot (top-right) where a menu needs explaining. |

## 4. Lore layout (every item)

1. Name: rarity or theme colour, bold only for the name.
2. One-line description in grey.
3. Blank line.
4. Stats and values: label in grey, value in white or the palette value colour, change shown as `12 → 18`.
5. Blank line.
6. Action lines: `Left-click to buy`, `Right-click to preview` in the palette action colour.

Numbers use one abbreviation style everywhere (`1.2k`, `3.4M`, `5.6B`). Check that late-game values (1e15+) fit.

## 5. Accessibility

* High contrast between text and its background. Never rely on colour alone: a locked item also says "Locked" and
  why, and rarity is also written.
* Simple, clear language; define cultivation terms on first use in lore.
* No flicker or fast repeating patterns. Animated glyph backgrounds are subtle and can be turned off.
* Interactive items look interactive (an action line); decoration never does.
* The UI context changes only on the player's action (no menu opening unprompted), and every screen shows where the
  player is (the title names the menu and the parent, e.g. `Runes › Roll`).

## 6. Glyph backgrounds (not in use)

For reference only, see section 2.

* The background is a font glyph in the container title, offset with negative-space characters. `ascent` must never
  exceed `height`: the client rejects the whole font otherwise. Keep each bitmap at most 256×256, or split it.
* Use our own font namespace, never `minecraft:default`.
* Chest geometry (vanilla, verify in client): 176 px wide, slots 18 px apart, the first slot at (8, 18), the title at
  (8, 6). Gameplay code addresses slots by role, not by art position.
* Text on art must stay readable: no busy texture behind values.

## 7. HUD: scoreboard, boss bars, titles

* Sidebar: up to 8 lines, label in grey and value in white; the most important resource first.
* Boss bars only for timed or global events. At most one at a time per player.
* Titles for milestones only (breakthrough, rare drop), never for routine actions. Action bar for routine feedback.

## 8. Inspection checklist

Open the **fully populated** menu in the dev client (early, mid and endgame profiles) and check: slot alignment,
every button, navigation in and out, tooltips, large numbers, GUI scales 2–4, readability, and the visual hierarchy.
Screenshot it with `shot --corner`. Never review an empty GUI texture file on its own.

## Common mistakes

A coloured frame and background on every menu; decorative panes in empty slots; colour-only state; inconsistent Back
positions; lore paragraphs; different number formats in different menus; menus opening without a player action.

## 9. Flat menu icons, and the enchantment shop (2026-12-15)

Menu icons are flat 16x16 pixel art, not 3D models or medallions. The enchant icons are the model for the rest:

* Drawn by hand as text grids in `art/ui/enchant_grids.txt`; `py art/ui/enchant_icons.py` adds the outline and writes
  textures, models and item definitions (`sheet` renders only the review sheets into `run/previews/`).
* 14x14 drawing area with a 1 px dark outline, light from the top left, 2-3 colour ramps of 4 steps from the shared
  palette, transparent background. One object per icon, no frames. It must be recognisable in grey and different from
  every other icon by shape, not colour.
* Judge them at actual size on the slot colour, side by side, then in the game at GUI scales 2-4.
* State is a small badge in the bottom right corner: green arrow = you can buy a level, gold star = max level, padlock
  and grey = locked. No badge = too expensive. The name colour and the last lore lines say the same in words.
* Base items with a built-in glint (End Crystal, Nether Star) need the glint turned off under a flat picture.

The shop (`menu/EnchantMenu`): tools on top, every enchant of the tool on one page in unlock order (pages only past 28),
the other menus, the filter, proc messages and Qi at the bottom. Left-click +1, shift-click as many as you can afford,
right-click the upgrade page (`EnchantUpgradeMenu`: +1 to +250, Max, enchant prestige, proc message). Tooltip order:
one sentence, level, numbers `now → next`, next milestone, cost, actions (`com.ascendinggens.enchant.EnchantTooltip`, which
must follow RewardEngine's formulas). A new enchant needs a grid, its ID in `EnchantIcons.SHOP_ART` and, if its first
description sentence is long, a line in `EnchantTooltip.SUMMARY`; `EnchantShopTest` checks all of it.

## 10. Every other menu (2026-12-15)

The owner asked for the enchant shop's simplicity everywhere. All ordinary menu icons are flat now:

* `art/ui/menu_icons.py` maps each pack item to one picture: a vanilla item where one says it best (`mc:chest`), else a
  drawing (`menu_grids.txt`, `pet_grids.txt`, `enchant_grids.txt`) with optional colour ramps, badges, pixel digits or a
  progress bar. To change an icon, change its line and run the script. 3D models are for the world, not for slots: runes,
  realm emblems and companions show the flat picture in menus and the model outside (`display_context`).
* Pets are face portraits. Huge = a crown; equipped = a green tick; marked for deletion = a red cross (left corner, so the
  stack count stays readable).
* `Items.tidy` removes decorative rules and doubled blank lines from every tooltip: write content only.
* A glint means "selected" or "active", never decoration. Flat pictures with badges have none (`CustomModels.FLAT`).
* No coloured panes as frames or fillers, no flashing rings, no icon repeated as a label. The main menu has four rows of
  seven everyday buttons and a "More" page; nothing is listed twice.
* The rune and constellation screens are plain chests too; their background art and its scripts were removed.
* Perks (2026-12-16): four rows. Your perk on top; lock, roll and Roll Max in the row that becomes the reel during a roll;
  tickets and Save Perks below; index, confirmations and the animation switch at the bottom. Pity is a line on the Roll
  button. Gold tickets roll, purple tickets are for sale. The chasing lights around the reel are gone.
