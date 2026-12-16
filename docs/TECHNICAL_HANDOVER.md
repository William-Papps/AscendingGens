# Technical handover to the visual workflow

State of AscendingGens at the end of the technical roadmap pass (2026-12-13), written for the visual development
session that will replace every placeholder. Read with:

* [`IMPLEMENTATION_STATUS.md`](IMPLEMENTATION_STATUS.md) — per-system status and what was checked in-game.
* [`ASSET_SPECIFICATION.md`](ASSET_SPECIFICATION.md) — every asset ID: purpose, size, format, placeholder, status.
* [`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md) — the approved design and identity ("From Mortal to Divine").
* [`DEPLOYMENT.md`](DEPLOYMENT.md), [`OPERATIONS.md`](OPERATIONS.md), [`../dev/README.md`](../dev/README.md) — running it.
* [`DESIGN_REVIEW.md`](DESIGN_REVIEW.md), [`TECHNICAL_READINESS_REPORT.md`](TECHNICAL_READINESS_REPORT.md) — the QA pass
  (2026-12-13): what every system does for a player, measurements, open issues.

## 1. Status in one table

| Phase | State |
|---|---|
| 1 Core identity | Rebrand, 9 cultivation realms with breakthrough animation, modifier engine, FX engine, techniques, economy simulator, menus: **functional** |
| 2 Signature gameplay | Spiritual Runes, Heavenly Tribulations, Generator Mutations, Dao Mastery, 17 animated techniques / new enchant mechanics: **functional** |
| 3 Expanded progression | Bloodlines, Spirit Companions (followers), Divine Artefacts (incl. Lotus), Evolving Techniques (mastery stages I–IV): **functional** |
| 4 Advanced progression | Heavenly Constellations, 9 realms with feature unlocks, Domains (wording + functional worlds), `/ascend` hub, Collection Log: **functional**; world environments and final presentation: **visual workflow** |
| 5 Launch preparation | Admin tooling, persistence/recovery, exploit review, performance pass, onboarding, deployment guide, economy simulation of every system: **done (first pass)**; mid-season pacing: open |

Everything is playable with vanilla placeholders. Nothing needs art to work, and no art change needs a code change.

## 2. Architecture

```
com.abyssalgens.*        inherited Gens plugin (currencies, tools, enchants, Domains/generators, pets, store ...)
com.ascendinggens.*      new systems
  brand/                 name, palette, legacy data-folder move
  modifier/              ModifierEngine: every bonus is a Modifier on a stat (docs/STATS.md), groups capped
  fx/, fx/bukkit/        choreography engine (4 stages, quality, budgets, cleanup) + data-driven FxSequences
  assets/                the asset registry (assets.yml): ID -> placeholder material / model key / glyph
  ui/                    AscendMenu (layout-driven menus), Layouts (layouts.yml), UiItems, Hub (/ascend)
  profile/               ProfileStore: per-player typed components, atomic save, .bak, quarantine
  core/                  ActionBus (every mined/farmed/fished action, sales, generator events), Commands
  realm/                 realms over prestige, features unlocked per realm, breakthrough, /realm
  technique/             techniques over enchant procs, mastery and evolution, choreographies
  rune/ dao/ mutation/ tribulation/ collect/ constellation/   the Phase 2–4 systems
  devtools/              developer profiles, /agadmin
  showroom/              /showroom registry
```

Data flow of one action: the inherited `RewardEngine` rolls rewards → `Multipliers` asks the `ModifierEngine` for
each stat (runes, Dao, mutations, bloodlines, companions, artefacts, constellations, collection, blessings ... each
a capped group) → enchant procs fire → `Techniques.onAction` counts mastery and plays at most one animation → the
`ActionBus` publishes a `GameAction` that runes (energy), Dao (xp), companions (xp), essence and others listen to.
No listener feeds back into the reward pipeline, so there are no recursive reward loops.

## 3. Asset inventory

* **New AscendingGens assets:** `src/main/resources/assets.yml` — 197 item assets and 12 glyph assets, every
  one documented in `ASSET_SPECIFICATION.md` (sections 2–13). `AssetContractTest` fails the build if the two drift.
  All are `placeholder` / `not delivered`.
* **Inherited art** (namespace `abyssal`, still shipped in the pack): [`ASSET_INVENTORY.md`](ASSET_INVENTORY.md).
  All of it is to be replaced; nothing inherited is the final identity.
* `art/` holds superseded procedural experiments from a technical session; reuse or delete freely.

## 4. Resource-pack integration

1. Item art: add `assets/ascending/items/<path>.json`, `models/item/<path>.json`, `textures/item/<path>.png`, then set
   `model: "ascending:<path>"` on the ID in `assets.yml`. The plugin sets the `item_model` component; the placeholder
   material stays the base item.
2. Glyphs (menu backgrounds, bars, inline icons): a bitmap provider in an `ascending:*` font, registered under
   `glyphs:` in `assets.yml` (`font`, `char`, `width`, `top`). The font also needs the space provider
   (U+F801–F808 negative, U+F811–F818 positive advances).
3. Evolution variants: a technique model can have `<asset>.s1` … `.s3`; they are used automatically when registered.
4. Re-zip with `py resourcepack/zip-pack.py`, publish URL + SHA-1 in `config.yml` (`resource-pack`).
5. Check in-game with `/showroom` (section 7) using the dev client (section 8).

Conventions (pack format, sizes, menu geometry, display-entity orientation, glyph ascent) are in
`ASSET_SPECIFICATION.md` §1 and are binding: the plugin positions things by them.

## 5. UI layouts

Every AscendingGens menu is an `AscendMenu` whose elements are placed by name from `src/main/resources/layouts.yml`
(menu id → element → slot or list of slots). A redesign moves elements there; gameplay never refers to a slot number.
Menus: `cultivation`, `runes`, `rune_family`, `dao`, `mutations`, `bloodlines`, `companions`, `artefacts`, `hub`,
`constellations`, `techniques`, `collection`. Each has a background glyph slot `gui.<menu id>.background` (176 px
wide × (114 + 18 × rows) tall), and the slot maps are listed per system in the specification. The inherited menus
(shop, enchants, pets ...) keep their own `gui-skins.yml` system.

## 6. Animation framework

* **Code choreographies** (`fx/`): four stages — anticipation, manifestation, impact, aftermath — with per-stage
  durations, three quality levels (MINIMAL, REDUCED, FULL; players and load can lower them), budgets for active
  effects / display entities / particles, an activation guard, guaranteed cleanup and an orphan sweep.
  Examples: `tribulation.sequence.GoldenPill`, `DragonsDescentFx` (flight path, evolution stages).
* **Data-driven sequences** (`fx-sequences.yml`): cue lists (spawn model, move, particles, sound, light, remove) with
  timings, colours, scales, sounds and asset IDs in YAML. 12 techniques use them; new ones need no code.
* Models are display entities built from asset IDs, scaled and rotated with client interpolation. Model each at a
  natural 1-block size, centred on its origin, facing +Z. Evolution stages scale data-driven models +15% per stage.
* Commands: `/fx quality`, `/fx stats`, `/fx test`.

## 7. Showroom reference

`/showroom` (permission `ascendinggens.showroom`; tab completion lists every entry):

| Category | Entries |
|---|---|
| `realm` | `breakthrough <realm\|all>` |
| `tribulation` | `play <realm>` |
| `technique` | `play <id> [radius] [stage 0-3]`, `all` |
| `rune` | `discover <rarity> <family>`, `menu`, `rolls <n>` |
| `dao` | `set <dao> <level>` |
| `mutation` | `force <mutation\|none>` (look at a generator) |
| `domain` | `generator [tier] [amount]` (place a stack on your Domain) |
| `essence` | `give [n]` |
| `interface` | `cultivation`, `dao`, `mutations`, `hub`, `constellations`, `techniques`, `collection`, `bloodlines`, `companions`, `artefacts` |
| `profile` | `apply <new\|early\|mid\|late\|end\|complete\|reset>`: become a new / early / mid / late / endgame player, or one with **every collectible owned and maxed** (`complete`), in one command |
| `fx` | `formation` |

Every enchant that procs has a technique: 43 in total, 26 of them generated in the QA pass from per-mechanic
templates (specification section 14). The always-on enchants never proc and have none.

Techniques: `qi_gathering`, `thunder_palm`, `wind_slash`, `golden_lotus`, `dragons_descent` (code) and
`phantom_step`, `spirit_touch`, `moon_tide`, `spirit_wolves`, `heavenly_storm`, `eternal_blossom`, `jade_fortune`,
`phoenix_rebirth`, `sword_formation`, `heavens_judgment`, `void_devourer`, `creation_destruction` (data-driven).

## 8. Local development and testing

`dev/devenv.py` runs a localhost-only Paper server (game port 25580, RCON 25581) and the installed 1.21.11 client
as `DevTester`, serves the pack from `http://127.0.0.1:8765`, and scripts camera poses and screenshots:

```powershell
py dev\devenv.py deploy
py dev\devenv.py server
py dev\devenv.py client
py dev\devenv.py sudo showroom profile apply end
py dev\devenv.py look 0.5 -60 10.5 180 -18
py dev\devenv.py sudo showroom technique play dragons_descent 3 3
py dev\devenv.py shot dragon
```

Full command list in `dev/README.md`. Screenshots land in `run/shots/`.

**One command for the whole visual review:** `py dev\devenv.py tour complete` opens and screenshots every menu (the 11
AscendingGens menus and 14 inherited ones) and plays and screenshots every technique at its last evolution stage, the
breakthrough and a tribulation, with an index (`run/shots/tour-index.md`) giving the in-game command for each. After
replacing art, run it again and compare.

Testing the game itself: `py dev\devenv.py e2e loop` (28 gameplay steps through the real paths), `e2e verify` after a
relog or restart, `bots <n>` with `e2e multi` / `e2e load` (see `dev/README.md`).

## 9. Remaining visual work

1. The complete original resource pack: every ID in `ASSET_SPECIFICATION.md` (items, display-entity models, glyphs).
2. Menu backgrounds for the 12 AscendingGens menus and a consistent restyle of the inherited menus.
3. Technique models and their evolution variants (start with Dragon's Descent: serpent → jade → golden → primordial).
4. Realm emblems, breakthrough pillar and seal, tribulation formation.
5. Companion follower models, artefact and bloodline icons, constellation star-map.
6. Logo, sidebar, fonts, chat/boss-bar presentation (inherited interim recolours are to go).
7. World: spawn, mine, farm, lake environments and the Domain starting plot (the functional builders stay usable).
8. The names were changed to the cultivation theme on 2026-12-13 (`ASSET_SPECIFICATION.md` §15); redraw the
   inherited ocean models behind them, the spawn build and its sea-life ambience.

## 10. Known limitations

* Economy numbers are provisional (`ECONOMY_SIMULATION.md`, multi-season: `MULTI_SEASON_ECONOMY.md`).
* Not tested in-game: Dao/rune energy from real mining (the dev world has no mine region), multiplayer witness
  blessings with two real clients, a full season.
* Drops piling on a generator without a collector show their name tags near the generator hologram (inherited).
* The production spawn map is not in the repository; LuckPerms/Multiverse are not on the dev server.
* Package names stay `com.abyssalgens`, permissions `abyssalgens.*`, pack namespace `abyssal:` for inherited art and
  internal world names `island_*` (not visible to players).

Text colours can be remapped without code in `ui-palette.yml`; the entry point for the visual session is
[`VISUAL_OVERHAUL_BRIEF.md`](VISUAL_OVERHAUL_BRIEF.md). The season reset (`SEASON_RESET.md`) clears inventories,
vaults and Domains between seasons; art tied to those (Domain builds, items) is seasonal, art tied to ranks,
gamepasses, cosmetics and technique evolution is permanent.

## 11. Recommended redesign order

1. **Pack foundation:** fonts and the space provider, one menu background (the `/ascend` hub) to prove the glyph
   pipeline end to end, then the shared UI parts (`ui.common.*`).
2. **Cultivation identity:** realm emblems, cultivation menu, breakthrough and tribulation effects — what every
   player sees first.
3. **Signature techniques:** Dragon's Descent (all four stages), Golden Lotus, Thunder Palm, then the data-driven ones.
4. **System menus and icons** in unlock order: runes → Dao → mutations → bloodlines → companions → artefacts →
   constellations → collection, techniques.
5. **Companion and artefact models.**
6. **World environments**, then replacing the remaining inherited art and ocean names.
