# Continuation note (resume here)

Short and current. The full status table is in [VISUAL_OVERHAUL.md](VISUAL_OVERHAUL.md) ("Professional creative
overhaul"); the standards are [MODELLING_STANDARDS.md](MODELLING_STANDARDS.md), [UI_DESIGN_STANDARDS.md](UI_DESIGN_STANDARDS.md)
and [BUILDING_STANDARDS.md](BUILDING_STANDARDS.md).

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
   Redesigned by hand so far: Jade Talisman, Divine Ascendant, Wanderer, Crimson Dragon, Moon Lotus. Weakest next
   (flat pale box torsos): Cloud Walker, Outer Sect, Inner Sect, Sunfire Crane, Plum Blossom, Apprentice, Starfall,
   Golden Sutra, Herbalist. Recipe that works: a dark under-layer showing at the front, robe flaps, roundels
   instead of discs, pauldron flanges, organised plates, one identity silhouette per family.
3. Signature interfaces after runes (done): constellations, cultivation, companion evolution (art/ui/rune_gui.py
   is the template: draw around layouts.yml, sockets only where items sit, vanilla inventory below).
4. Armour families in progression order at the new standard (each with its own silhouette and palette).
5. Remaining technique choreographies with v2 props; other companions animated.

## Owner decisions pending

* `generators.yml`: `drop-names` (dropped-item labels clutter dense fields) and the inherited `BUBBLE_POP` cycle
  particle; left unchanged.
* Existing servers keep their own `ambience.creatures` (sea creatures) until their config is updated.
