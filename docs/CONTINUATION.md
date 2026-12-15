# Continuation note (resume here)

Short and current. The full status table is in [VISUAL_OVERHAUL.md](VISUAL_OVERHAUL.md) ("Professional creative
overhaul"); the standards are [MODELLING_STANDARDS.md](MODELLING_STANDARDS.md), [UI_DESIGN_STANDARDS.md](UI_DESIGN_STANDARDS.md)
and [BUILDING_STANDARDS.md](BUILDING_STANDARDS.md).

## Pickaxes (2026-12-15, ready for owner review)

All 142 pickaxes are new sculptures with flat GUI icons: [PICKAXES.md](PICKAXES.md) (kit, build, bench, review sheets).
Hoes and rods still use the older kit and now look plain beside them.

## World replacement (2026-12-15, ready for owner review, not promoted)

Resume from [world/WORLD_REPLACEMENT.md](world/WORLD_REPLACEMENT.md): offline world toolkit (`worldforge/`), isolated
world lab (`dev/worldlab.py`), five islands, Domain sanctuary scenery (plugin: `DomainScenery`), integration copy (`dev/sectserver.py`, `run/server-sect`). The dev
world in `run/server` is untouched; nothing is promoted.

## Gameplay regression audit (2026-12-14)

Done: [REGRESSION_AUDIT_2026-12-14.md](REGRESSION_AUDIT_2026-12-14.md). Fixed: the Double Hook upgrade menu,
Pet Egg and NPC pile-ups, tags from before the AbyssalGens rename (`LegacyKeys`), doubled spawn labels, garbled
armour-menu symbols. With the Omnitool in hand, mining and farming work in Creative too and never break the real blocks;
a Creative player holding anything else builds (and does break them). After any
plugin change, rerun `e2e loop` and `agdev menucrawl` (expect `PROBLEMS 0`).

## Owner direction (2026-12-14)

Commercial (BuiltByBit / MCModels) quality. Quality over quantity: a few exceptional assets beat many mediocre ones.
Iterate each asset: references, concept, silhouette, build, texture, inspect in game, critique, refine, repeat.
Never call anything approved; use "Ready for owner review". Work autonomously; don't ask what to do next.

## Working loop

* Armour: `py art/armour/<family>/build.py`, sheet `py tools/objcubed/contact_sheet.py build/contact/<f>.png "art/armour/<f>/*.bbmodel"`
  (front three-quarter, front, back), export `py tools/objcubed/build_equipment.py <family>_`, in game
  `py dev/armor_lineup.py <name> <set>...`.
* Pack reload without a restart: `py resourcepack/zip-pack.py`, `py dev/devenv.py rcon "abyss pack"`, `py dev/rejoin.py`.
* Plugin change: `./gradlew build -x test`, `py dev/devenv.py rcon stop`, `py dev/devenv.py deploy`, start `py dev/devenv.py server`
  in the background, `py dev/rejoin.py`.
* Spawn rebuild: `rcon "abyss buildspawn"` then `rcon "abyss buildspawn confirm"`; wait with
  `until ! rcon "abyss buildspawn" | grep -q "already running"; do sleep 10; done`.
* Camera: `py dev/devenv.py key grave` toggles perspective (the dev client binds it to `), `key f1` hides the HUD,
  spectator for free cameras (`gamemode spectator DevTester`). Followers despawn in spectator.
* Dev profile edits: stop the server first (profiles are rewritten from memory on quit).

## Done to the new standard

Painter v2, Jade Talisman I–IV, Divine Ascendant I–IV, the jade tool collection, clean vanilla menus, the Hall of
Ascension (spawn landmark, `com.ascendinggens.world.Architecture`), v2 generators (75), the flapping phoenix follower,
spirit-wisp ambience, the Dragon's Descent dragon rebuilt in v2 (head with antlers and mane, round body segments,
limb segments, a tail fan).

## Next (in order)

1. Spawn recomposition: done (processional way, moon gate, towers, paifang gates, peaks, waterfalls). Review views:
   `py dev/world_views.py <prefix> spawn|mine|lake`. Mine and Lake recomposed too; next zone: the Farm
   (`farmZone` in SpawnBuilder; keep the flat field and its regrowth), then domains, AFK, crates, leaderboards.
2. Armour design passes (all 120 sets are on painter v2; overview `visual-review/armour/all-families-tier4.jpg`).
   Redesigned by hand so far: Jade Talisman, Divine Ascendant, Wanderer, Crimson Dragon, Moon Lotus, Cloud Walker,
   Outer Sect, Inner Sect, Sunfire Crane, Plum Blossom, Starfall, Apprentice, Herbalist, Golden Sutra (robe layer). `tools/objcubed/layer_robe.py` applies
   the robe recipe (contrasting under-robe with metal edges, robe flaps, roundels, under-robe trousers); always look
   at the result (it puts a centre panel on a family's own skirt instead of flaps). Next: the helms (Sunfire Crane done:
   a red-crowned kabuto; Outer Sect done: headband, ribbons, small guan), then the remaining families. Other rules: pauldron
   flanges, organised plates, one identity silhouette per family, robes painted as cloth (not lacquer).
   Painter v2 now paints "scales" (4x3 staggered, lit lip) and "weave" itself: eggs, pets, props, icons, forge,
   zones, companions and techniques that use them change on their next rebuild (look at them then). Overview of the
   16 families not yet passed: `visual-review/armour/remaining-families-tier4.jpg`; Azure Wind and Frost Sword
   now layered (cobalt and navy spines); next: Jade Tortoise (striped brown), Iron Wolf; Dao Sovereign's mortarboard is heavy.
3. Signature interfaces: runes and constellations done (art/ui/rune_gui.py, art/ui/constellation_gui.py; one font
   ascending:ui, add a row to GLYPHS in rune_gui.py per screen, plugin rebuild needed since assets.yml is in the jar).
   Next: cultivation, companion evolution. Draw around layouts.yml, sockets only where items sit, vanilla inventory.
4. Armour families in progression order at the new standard (each with its own silhouette and palette).
5. Remaining technique choreographies with v2 props; other companions animated.

## Owner decisions pending

* `generators.yml`: `drop-names` (dropped-item labels clutter dense fields) and the inherited `BUBBLE_POP` cycle
  particle; left unchanged.
* Existing servers keep their own `ambience.creatures` (sea creatures) until their config is updated.
