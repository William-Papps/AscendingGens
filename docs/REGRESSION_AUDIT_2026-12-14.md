# Gameplay regression audit (2026-12-14)

The visual overhaul was compared with the last technical version, commit `7e54fe4e` (13 Dec, before the visual session).
Every gameplay system was then played on the local dev server through the dev client.

## How it was compared

* **Code.** `git diff 7e54fe4e HEAD` was read for `src/`, `sim/`, `dev/` and every config. All 47 Java and config
  changes were reviewed. Economy and progression configs are unchanged; the remaining config differences are look
  fields only:
  * `armor.yml`: `model`, `renderer`, `icon`
  * `tools.yml`: `model`
  * `pet-looks.yml`: model sizes and movement styles
  * `config.yml`: ambience creatures, `ui.*` and `resource-pack.generator-models`
* **Menus.** `/agdev menucrawl` was run on both builds from the same data. It opens 47 player menus, clicks every
  button once (613 on the endgame profile) and records where each click leads and any server error.
  * The layouts and click destinations are identical between the two builds.
  * The only differences are the plain titles that replaced the textured ones, and glass fillers no longer being drawn.
* **End-to-end suites.** Each was run on the current build:
  * `loop`: 28/28
  * `verify` after a relog and after a restart
  * `crashprep`, then a hard kill, then `crashcheck`
  * `multi` with 3 bots: 11/11 across two runs (the disconnect check kicks one bot)
  * `seasonprep` → reset → `seasoncheck` 6/6 → restore → `seasonrestored`
  * `genload 1000`
* **In the client.** Real input to the dev client (`dev/play.py`):
  * Mining, farming and fishing.
  * Placing a generator, right-clicking a stack, and upgrading it.
  * The Mine, Farm and Lake warp pads, the Domain portal and the AFK carpet, by walking onto them.
  * The Dragon Egg and hatching, and the Ore Selector and Ring Zones NPCs.
  * Buying enchant levels.
  * Every result was checked on screen and in the balances.

## What was broken, why, and the fix

| Problem | Cause | Fix | Verified |
|---|---|---|---|
| The Double Hook upgrade menu didn't open (server exception on click). The enchant couldn't be upgraded. | The enchant-prestige panel describes the boost by the enchant's reward currency; multi-catch enchants have none. Inherited from the original economy overhaul. | `EnchantUpgradeMenu` describes it as "its effect" / "power". | The crawl clicks it: the menu opens, 0 problems. |
| Pet Egg piled up: 154 eggs, click boxes and labels on one spot. | Egg entities are persistent, and a chunk's entities load after the chunk. Each start removed what it could see, missed the old egg and spawned a new one. | `PetEggs` remembers the current egg's entities and removes any other egg entity when it loads. | After a restart: 1 display, 1 click box, 1 label. Right-click opens the egg menu; a hatch works. |
| Selector NPCs piled up: 23 Fish Selectors. Old Ring NPCs answered no clicks. | Placing an NPC removed the old one only where its entities were loaded (spawn rebuilds). | `SelectorNpcs` remembers the NPC placed last (config `selector-npcs.<type>`) and removes other copies on load and right after placing. | Mine 5 → 3 NPCs, lake 23 → 1. Ore Selector and Ring Zones open from a client click. |
| Items and entities tagged before the rename were not recognised. Affects the Omnitool, generator, collector, key and voucher items, the NPCs and the egg. | The AbyssalGens → AscendingGens rename (Phase 1) changed every tag from `abyssalgens:<key>` to `ascendinggens:<key>`. An upgraded server would lose what those tags mark, against the migration guide's "no lost paid items". | `LegacyKeys` moves old keys to the new namespace with their values: on join (player, inventory, ender chest), on inventory open, on pickup, and on entity load. `LegacyKeysTest`. | The old-tag Ring NPCs in the dev world were migrated, recognised as copies and removed. |
| Doubled "THE LAKE" label text. | Same entity-load timing, during a spawn rebuild. | Spawn labels carry their build's stamp; an older label is removed when it loads (`SpawnLabels`). | Takes effect from the next `abyss buildspawn`. The dev world's existing duplicate stays until then. |
| Garbled symbols in the armour menus and sidebar migration ("â–", "âœ”", "ðŸ†"). | UTF-8 source text once decoded as cp1252. Inherited from the original commit. | Text repaired; `TextEncodingTest` scans sources and configs. | The crawl shows "❖ Soul Shards". |

## Things that looked broken but were not

* **Mining and farming paid nothing in the first e2e run.** Screenshot and art work had left the test player in
  Creative, and Creative skips the gameplay loops by design (staff can build). This is probably what made the game
  look broken. Every e2e suite now switches the test player to Survival first.
* **Fishing (one run).** The harness cast straight down onto a 1-deep ledge next to the new lake island. It now casts
  into water at least 3 deep. Fishing from the dock in the client pays Spirit Pearls.
* **`/sell` after load testing.** The leftover 100,000-generator test grid auto-sold to 2.9e24 Spirit Stones, so a
  small sale no longer changed the balance. The test Domain was deleted and recreated.
* **Lotus "refused".** Its 15-minute cooldown lives in memory, so a second loop run inside 15 minutes sees it resting.
  The harness now reports this as a skip.
* **Dao XP after a relog.** Generators and auto-sales feed the Daos of Creation and Fortune while online. Verify now
  allows Dao XP to grow.

## Visual systems and performance

* **3D generator models.** 1,076 stacks with the owner present: 6.2 ms mean tick with the models, 4.4 ms without. That
  is about 1.7 µs per stack per tick, from tracking one extra display entity per stack. Owner away: 1.5 ms. This is a
  cost, not a fault. `resource-pack.generator-models: false` turns the models off.
* **Animations.** `/fx stats` after the suites shows every animation finished, none failed, no orphans. Dragon's
  Descent was played over air and over water with no errors.
* **Menus.** No glass fillers any more. Every click in a menu is still cancelled (`MenuListener`), and the crawl
  confirms every click was cancelled.

## Open items (not regressions)

* `Sidebar line 7 is too wide for the textured sidebar (about 150 px, max 145)`. The sidebar texture may not line up
  with a long Domain Top line (visual).
* The dev world keeps one older "THE LAKE" label until the next `abyss buildspawn`.

## Tools added

* `/agdev menucrawl <player> <name>`: the menu crawl. Output is `plugins/AscendingGensDevTools/menucrawl-<name>.txt`;
  diff two runs.
* `py dev/play.py`: keys, hotbar, attack, use, walking and menu clicks for the dev client.
  * Run `py dev/play.py bind` once: it binds attack to J and use to K, since posted mouse clicks only re-grab an
    unfocused window.
  * `py dev/play.py unbind` restores the mouse bindings.
* `py dev/devenv.py look` teleports in the spawn world. On a Domain, pass the world:
  `look x y z yaw pitch minecraft:island_<id>`.
