# Visual development status — 2026-12-14

The owner's reference archive is indexed in [references/art-direction/README.md](references/art-direction/README.md).
All 25 supplied images are preserved by category with source names and SHA-256 hashes.
Commercial reference pixels are not used in production textures.

## Jade Cloud family

Original artwork was made with the built-in imagegen tool and converted into working
Minecraft 1.21.11 textures and Java item models. Sources and reproducible conversion:
[art/jade-cloud](../art/jade-cloud/README.md). Pack: `resourcepack/AscendingGens-Pack.zip`.

| Asset | Geometry | Status |
|---|---:|---|
| Jade Cloud pickaxe | 175 relief cuboids | Implemented; inventory, first-person and third-person visually reviewed |
| Jade Cloud hoe | 132 relief cuboids | Implemented; inventory and showroom visually reviewed |
| Jade Cloud fishing rod | 123 relief cuboids | Implemented; inventory and showroom visually reviewed |
| Cast rod variant | 100 relief cuboids | Implemented; condition and model validated; live fishing transition not yet tested |

Actual client evidence: [visual-review/jade-cloud](visual-review/jade-cloud/README.md).
Initial inspection caused revisions to excessive gold relief thickness, first-person
scale and third-person orientation. These are additive prototypes, not final benchmark
approval or replacements for all five progression stages. Existing economy and tier
configuration remain unchanged. No deployment or publication was performed.

Remaining: sculpted geometry with stronger edge-on silhouettes, live rod casting,
left-hand views, hoe/rod hand transforms, progression-stage variants, and full gameplay
binding. Creature models and architectural builds remain pending.

Validation: `python art/jade-cloud/validate.py` verifies geometry/UV bounds, RGBA dimensions,
rod condition, packed bytes, pack SHA-1 and all archived reference hashes. `git diff --check`
passes. No plugin Java gameplay code changed.

## Jade Sentinel armour

Jade Talisman I now has an original four-piece set with worn equipment textures and
matching inventory models. The actual client review covered front, rear, angled,
inventory and Armour Sets menu views. It exposed an inventory texture lookup failure
that was corrected by providing separate textures in the item atlas.

See [ARMOUR_CATALOGUE.md](ARMOUR_CATALOGUE.md) for coverage and limitations and
[art/jade-sentinel](../art/jade-sentinel/README.md) for the ImageGen prompt and rebuild.

Wanderer I adds original flax and indigo travel clothes. Reviewed worn front and
back views and all four inventory models in the client. The bundled progression
configuration points to the new set. A normal player wear check is pending.

Divine Ascendant I adds an opal and electrum set with a modelled crown and four-frame
crystal pulse. Revised lateral plate angles, sleeve framing and boot crops after the
first client review. The installed client displayed the changed light intensity
and all four inventory models. See [the art source](../art/divine-ascendant/README.md)
and [Minecraft evidence](visual-review/divine-ascendant/).

**3D armour pipeline (2026-12-14).** Divine Ascendant I is now real worn 3D geometry: an original, editable
Blockbench model (`art/armour/divine_ascendant/`, ~210 cubes, most rotated) with a crowned, closed helm, a spoked
eclipse halo, arc-plate pauldrons, a sculpted cuirass with a crystal compass star, wing feathers and lotus tassets.
Body pieces render through obj³ core shaders (free, MIT, ported to 1.21.11), the helmet as a vanilla item model with
an animated halo glint and crystal pulse. Validated in game from all angles, in motion and in multiplayer; measured
at ~0.23 ms per visible wearer. Pipeline, measurements and open issues (shader-less clients):
[ARMOUR_RENDERING.md](ARMOUR_RENDERING.md). The display-entity torso rig is superseded. The remaining sets follow
the same pipeline. The Jade pickaxe has a separate sculpted prototype; the hoe and rod still use the original relief.

**Armour catalogue complete (2026-12-14).** All 120 armour sets (30 families x 4 tiers) are original worn 3D armour
through the same pipeline, in the eight progression stages of [ARMOUR_DESIGN_BIBLE.md](ARMOUR_DESIGN_BIBLE.md), with
editable Blockbench sources (`art/armour/<family>/`), animated helmets, 3D inventory icons, Blockbench contact sheets
and in-game lineups ([ARMOUR_CATALOGUE.md](ARMOUR_CATALOGUE.md)).

**Tool catalogue complete (2026-12-14).** All 420 tool looks (28 themes x pickaxe, hoe, rod x 5 tiers) and the four
/shop building tools are original 3D item models with editable Blockbench sources (`art/tools/`), staged per tier,
animated from the spiritual themes on, checked in the inventory, first and third person and on the ground
([TOOL_CATALOGUE.md](TOOL_CATALOGUE.md)).

**Asset forge (2026-12-14).** `art/assets/forge.py` builds registry assets as small 3D item models with editable
Blockbench sources and fills their `model` in `assets.yml`: runes (48), realm emblems (10), mutation icons (7),
constellations (7), Dao (6), bloodlines (6) and divine artefacts (7). Review sheets: `docs/visual-review/assets/`
(`py tools/objcubed/asset_sheet.py <category> <columns>`).

**3D generators (2026-12-14).** `art/assets/generators.py` builds a model for each of the 75 generator tiers
(`gen.tier.<n>`: a shrine in the block's colours, framed by page in wood, jade, gold, crystal or celestial gold, with a
sculpted ornament for its drop) and an overlay for each mutation (`mutation.<key>.overlay`). `IslandManager`
shows them as item displays over each stack (the vanilla block stays for interaction; config
`resource-pack.generator-models`, default false since 2026-12-15 at the owner's request, so generators are their vanilla blocks; off without the pack). No generator values changed. Checked in game
on a Domain (`/agdev genrow <player> <firstTier> <count> [mutation] [perRow]` lays out a review grid).

**Spirit companions (2026-12-14).** `art/assets/companions.py`: each of the 7 companions in its 5 evolution stages
(`companion.<key>.s0..s4`) plus its menu icon. Stages add anatomy, not colour alone: the serpent grows fins, horns,
whiskers, claws, a mane and a pearl into a celestial dragon; the fox grows 1, 2, 3, 5 and 9 tails; the tiger gains a
collar, ruffs, then spirit wings and cloud paws as a white tiger; the tortoise gains a serpent, peaks and a shrine;
the Qilin's antlers and flames grow; the Void Spirit gains rings and a crown of shards. Celestial and Primordial
stages glow and wear a halo. Followers now face the way the player looks (item displays turn items 180 degrees;
`Companions` turns them back).

**Pets (2026-12-14).** The 91 pets had been renamed to cultivation creatures but still wore the inherited sea-creature
models (a squid for the Bamboo Mouse). `art/assets/pets.py` gives each its own original 3D model and menu icon at the
same paths (`abyssal:pet/<id>`, `_icon`), from twelve archetypes driven by a spec per pet (Jade Frog, Bamboo Mouse,
Sage Panda, Peach Monkey with its peach, Jade Golem, Money Toad on its coins, Jade Crane, Fallen Sect Elder, Thunder
Qilin, Frost White Tiger, Vermilion Phoenix, Celestial Dragon ...); Huge pets are crowned and haloed. It rewrites
`pet-looks.yml` (movement and size). `PetGen.java` now only makes eggs and the Dragon Egg, and the old full
`build-pack.ps1` refuses to run because it would delete `resourcepack/pack`.

**Eggs (2026-12-14).** `art/assets/eggs.py`: a 3D egg for each of the 13 eggs in its place's colours with its
ornament (lily pad and lotus, mist, bamboo, crescent and stars, blossoms, jade crystals, willow, reeds, a sealing
talisman, clouds, lightning, ice, a gold halo), the locked look in grey stone with a gold padlock, and the Dragon Egg
held by a golden claw on a lotus. `PetGen.java` is no longer needed for any pet art.

**Icons (2026-12-14).** `art/assets/props.py` is a library of 3D props (edict scrolls, calabash elixirs, rings, cash
coins, crystals, chests, talismans, gateways, pagodas, floating islands, lanterns, a luopan compass, hourglass, crown,
trophy, books, tools, arrows, bells, lotus, generators, banners, podium, anvil, scales, flames, stars, toggles) placed
at any size with `Sub(t, offset, scale)`. `art/assets/icons.py` builds the 52 main menu buttons, the rank vouchers
(which had pointed to models that did not exist since the ranks were renamed), timed rank vouchers, perk tickets, the
ability box, the generator slot voucher, the crate elixirs and the rings. Sheets: `asset_sheet.py <cat> <cols>
front_right` shows the menu side (`bbview.mjs` gained `front_right` / `front_left`).

**Menu icons of the AscendingGens systems (2026-12-14).** The 65 `ui.*` registry icons (cultivation stages and path,
navigation, runes, Dao, mutations, bloodlines, companions, artefacts, constellations, techniques, hub, collection) are
3D: built from the props (`icons.py ui`), or pointing at the system's own 3D art for hub and collection entries (a
rune, the Celestial Fox, a mutation, a bloodline banner, the Eye of Heaven, a constellation). `ui.common.filler` keeps
its glass pane.

**Technique art (2026-12-14).** `art/assets/techniques.py`: all 84 `technique.*` assets. Animation props shown by the
choreographies (Dragon's Descent head, body and tail; the Thunder Palm; the Wind Slash blade; Golden Lotus petal and
core; a spirit wolf; plum blossom; jade bi; a Celestial-stage phoenix; the flying sword; Heaven's seal; the void core;
the taiji; and an emblem prop for each tool technique) and menu icons (medallions, replaced on
2026-12-15 by the flat 16x16 enchant shop icons: `art/ui/enchant_icons.py`, UI_DESIGN_STANDARDS section 9).

**Buttons, perks, selector tiles (2026-12-14).** `icons.py buttons perks`: 95 pet, ring, perk-roll, settings,
milestone and Domain-top buttons, 6 ability badges and 46 perk cards. `art/assets/zones.py`: the 363 mine, farm and
pond selector tiles (stone with crystal veins, crops with their produce, catches on a lotus pad; selected adds a gold
ring, locked turns grey with a padlock). Interface chrome drawn for the textured menu backgrounds (slot frames,
roulette lights, pity meter, tier pips, placement numbers) waits for the interface redesign.

**Breakthrough (2026-12-14).** `fx.breakthrough.pillar` (a gold light column banded with rune rings) and
`fx.breakthrough.seal` (a jade-and-gold formation seal) are 3D; `BreakthroughFx` draws them as item displays when
they have models (the seal tipped flat, the pillar standing on the ground) and keeps the block-display look
otherwise. Checked in game (`/showroom realm breakthrough <realm>`).

**Sound design (2026-12-14).** 14 original sounds synthesised from scratch by `art/sounds/synth.py` (Karplus-Strong
zither plucks on an A minor pentatonic, struck temple bells, a blooming gong, noise thunder, rising qi swells, a
wooden-fish tap), encoded to OGG with ffmpeg into `assets/ascending/sounds/` with subtitles. The registry gained
`sounds:` (ID -> pack sound + vanilla fallback; `Assets.play`, `WorldFx.sound(String, ...)`), and the moments that
matter use them: breakthrough rise and bell, tribulation thunder, mutation spark and gong, companion evolution, egg
hatching and big hatches, realm stages, technique procs (one pluck, a phrase, or a phrase with a bell by weight) and
technique evolution, and every menu click. Levels checked (peaks about -1.5 dB); the client loads them without errors.

**World: the spawn valley (2026-12-14).** `SpawnBuilder` no longer builds the inherited reef canyon: the bowl is a
mountain-sect meadow (grass, moss and podzol with worn gravel and earth paths, flowers), cliffs are capped with grass
instead of sand, the reef spires are karst peaks crowned with pines, corals became cherry trees with fallen petals,
kelp became bamboo groves, palms became mountain pines (cherry trees ring the lake), sponge clumps became azalea
bushes and the floating glass bubbles became red spirit lanterns on chains. Built and checked on the dev server
(`/abyss buildspawn confirm`). The plaza, pads, zones and their gameplay are unchanged.

## Professional creative overhaul (owner brief of 2026-12-14)

The owner judged the earlier output not good enough for a commercial server. Standards now live in
[MODELLING_STANDARDS.md](MODELLING_STANDARDS.md), [UI_DESIGN_STANDARDS.md](UI_DESIGN_STANDARDS.md) and
[BUILDING_STANDARDS.md](BUILDING_STANDARDS.md). Everything made before this brief counts as **Prototype** until it is
redone to those standards. Status words: Placeholder, Prototype, Technically implemented, Visually reviewed, Needs
improvement, Ready for owner review, Blocked. Nothing is "approved" until the owner says so.

### Stage A: quality gate (benchmarks)

| # | Benchmark | Status | Evidence | Known gaps |
|---|---|---|---|---|
| 1 | Mid-game armour: Jade Talisman I–IV (painter v2, rebuilt) | Ready for owner review | `visual-review/armour/jade_talisman-*.jpg` | waist area busy; vambraces plain |
| 2 | Endgame armour: Divine Ascendant I–IV (divine emperor) | Ready for owner review | `visual-review/armour/divine_ascendant-*.jpg` | crown board reads heavy from the side |
| 3 | Matching tools: Jade pickaxe, hoe and rod I–V (2026-12-15: all 28 themes resculpted, [PICKAXES.md](PICKAXES.md), [HOES_AND_RODS.md](HOES_AND_RODS.md)) | Ready for owner review | `visual-review/pickaxes/`, `visual-review/hoes/`, `visual-review/rods/` | axe/shovel/sword not in the catalogue (tools.yml has pickaxe, hoe, rod) |
| 4 | Generators: all 75 tiers rebuilt as v2 shrines (plinth, recessed block-coloured core, socketed emblems, pillars, eave lid) | Ready for owner review | `visual-review/assets/generators*.jpg` | dropped-item names (`generators.yml` drop-names) still clutter dense fields: owner decision; the per-cycle particle is the inherited BUBBLE_POP (`generators.yml`) |
| 5 | Animated companion: the phoenix follower flaps its wings (body + two wing parts pivoting at the shoulder, interpolated item displays) | Technically implemented | `visual-review/assets/companion_phoenix_flap.jpg` | phoenix geometry and texture predate painter v2; other six companions are still static |
| 6 | Dragon's Descent: v2 eastern dragon (antlered head, flame mane, open gold jaw with the pearl, round scaled segments, clawed limb segments, tail fan); jade/gold strike replaces vanilla explosion puffs | Ready for owner review | `visual-review/assets/dragons_descent_*.jpg` | the body has no undulation yet (segments follow the path rigidly) |
| 7 | Clean Minecraft-native menus | Visually reviewed | `visual-review/ui/native-menus-*.jpg` | the selector menu wasn't reviewed in game (the dev command didn't open it) |
| 8 | Premium rune interface: a purpose-built background (families on a jade orbit around a glowing heart, sockets only where items sit, gold roll buttons, vanilla inventory) | Ready for owner review | `visual-review/ui/rune-menu.jpg`, `constellations-ingame.jpg` | constellations done too (gold-linked star chains); cultivation and companion evolution still to design |
| 9 | Architectural landmark: Hall of Ascension complex and the recomposed spawn valley (processional way, jade moon gate, drum and bell towers, paifang gateways, karst peaks, waterfalls, sect hall and pagoda belfry rebuilt) | Ready for owner review | `visual-review/world/spawn-*.jpg` | the Mine, Farm and Lake zones are not yet recomposed; the moon gate ring is blocky at its size |

World zones recomposed (2026-12-14, Ready for owner review): the spawn valley (above), the Mine sanctuary (ledge,
peaks, Mine Temple, towers, paifang; `visual-review/world/mine-*.jpg`) and the Lake (island pagoda, water pavilion,
zig-zag bridge, natural shore, far cliffs with a waterfall; `visual-review/world/lake-*.jpg`). Next zone: the Farm.

All 120 armour sets now use painter v2 (`tools/objcubed/to_painter_v2.py` assigned material kinds by name and
replaced the stripe "lamellar" detail with "plates"): Prototype → Technically implemented. The two benchmarks and the
Wanderer were redesigned by hand; every other family still needs its own design pass.

### Continuation order

1. Stage A remainder: a v2 generator benchmark, a companion with animated parts, Dragon's Descent with a v2 dragon,
   and a purpose-built rune interface.
2. Stage B: the other 28 armour families (120 sets in total) with painter v2, each with its own identity
   (`art/armour/<family>/build.py`). The tools are done: all 28 themes, `art/pickaxes` and `art/hoes_rods`.
3. Stage C: technique choreographies (all 43), individually, with v2 props.
4. Stage D: generators, companions, pets, eggs, runes, artefacts and icons redone with painter v2.
5. Stage E: recompose the spawn valley (layered peaks, waterfalls, a paved approach, the portal as a jade moon gate,
   gardens), then the Mine, Farm, Lake, domains, AFK, crates and leaderboards, using
   `com.ascendinggens.world.Architecture`.
6. Stage F: signature interfaces (rune rolling, constellations, cultivation, companion evolution, reward reveals).
7. Stage G: polish, the Christmas skins and case, accessibility and performance passes.

### Earlier roadmap (before the 2026-12-14 brief)

Next on the creative roadmap (in this order):
1. World, part 2: the Farm's barns are granary halls (tiled hip roofs with upturned eaves) and its windmill a
   four-storey pagoda, the Lake dock ends in a roofed pavilion and the spawn plaza is a jade courtyard with stone
   lanterns, and a sect hall (terrace, gold name board, double eaves) and a bell tower stand north of the plaza
   clear of the pads and paths (done 2026-12-14). World part 2 is complete.
2. Technique choreographies: all 43 play in game with the 3D props facing correctly (QA sheet
   `docs/visual-review/assets/technique_tour.jpg`, captured 1.6 s into each); next, refine each choreography's
   timing and scale around its prop (several props appear later than the capture).
3. Interfaces: an original layout for each of the 17 textured menu backgrounds (`resourcepack/icons/GuiGen.java`,
   slot geometry fixed by the menus), the sidebar logo (`BoardGen.java`), then the interface chrome icons (slot
   frames, roulette lights, pity meter, tier pips, placement numbers).
4. Seasonal: the Christmas skins and case (`xmas3d.ps1`).
