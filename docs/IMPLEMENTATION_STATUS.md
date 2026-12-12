# Implementation status

Progress against [`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md). Update this file with every milestone.

_Last updated: 2026-12-13_

## Phase 1 — Complete Core Identity

| Requirement | Status | Evidence / notes |
|---|---|---|
| Complete AscendingGens rebranding | **partial** | Done and checked in-game: plugin/jar/data folder renamed (old `plugins/AbyssalGens` moves automatically, tested on the dev server), `Brand` palette, chat prefix, welcome/ban/pack texts, menu title, store header, spawn holograms, every ocean UI accent recoloured to jade/gold (5 hex codes, ~500 uses), new animated sidebar logo (`BoardGen`: celestial jade tablet), tagline footer. Menu art (`GuiGen`, 17 backgrounds) reskinned to celestial temple stone, jade and gold; checked in-game (main menu, enchants). **Left:** ocean content names (ranks Tide…Leviathan, Pearls, Atlantis armour, sea-life ambience), permission nodes `abyssalgens.*` (kept on purpose). |
| Cultivation realms and ascension progression | **not started** | Progression is Prestige + Level (25 levels per prestige, `prestige.curve` in `gameplay.yml`). No realms, stages or ascension presentation. |
| Centralised modifier and multiplier framework | **done** | `com.ascendinggens.modifier.ModifierEngine`; `gameplay/Multipliers` evaluates every legacy source through it; unit tests in `ModifierEngineTest`. |
| Reusable spiritual technique animation engine | **done (framework)** | `com.ascendinggens.fx` (stages, quality, budgets, guard, cleanup); `/fx test` formation. No real technique uses it yet. |
| Initial collection of polished custom enchantments | **not started** | 40 mechanically distinct enchants exist (`enchants.yml` v24, `docs/ENCHANTMENT_CATALOG.md`) but they are ocean-named and have no technique animations. |
| Economy simulation tooling | **done** | `gradlew simulate` (`sim/src`), results in `sim/results`, write-up in `docs/ECONOMY_SIMULATION.md`. |
| Consistent interface design | **mostly done** | Sidebar, all 17 textured menu backgrounds and the UI accent colours use the jade / gold / ivory / celestial-purple identity (screenshots in-game). Item icons (IconGen, ZoneGen, Atlantis armour) still carry ocean motifs. |

## Tooling

| Item | Status |
|---|---|
| Local Paper 1.21.11 dev server (localhost only, offline mode, whitelist, RCON) | done — `dev/devenv.py setup/server` |
| Dev client launcher (installed 1.21.11, isolated game dir, auto-join) | done — `dev/devenv.py client` |
| Background screenshots, camera poses, sudo, GUI clicks | done — `shot [--corner]`, `look`, `sudo`, `agdev click`, `wait ready\|join` |
| Resource pack served locally and loaded by the client | done — `packserve` + `_patch_plugin_config` |
| Developer showroom | not started |
| Pack re-zip without the full build (`resourcepack/zip-pack.py`) | done |

## Phases 2–5

Not started.

## Known limitations

* The production spawn map is not in the repository. The dev server uses a flat world named `spawn`, so the mine,
  farm and pond regions from `gameplay.yml` are not built there.
* LuckPerms and Multiverse-Core are not installed on the dev server (both are soft dependencies).

## Continue from here

1. Phase 1 cultivation realms on top of prestige (next).
2. Phase 1 first polished techniques on the FX framework, with a showroom command to trigger each one.
3. Rebrand leftovers: ocean content names (ranks, zones, sea-life ambience, Atlantis armour) and item icons.
