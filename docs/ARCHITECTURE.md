# Architecture

## Overview
One Paper plugin (`AscendingGens`, main class `com.abyssalgens.AbyssalGens`). Inherited systems are in
`com.abyssalgens.*` (about 250 classes, 49k lines); new systems in `com.ascendinggens.*`. Everything runs on the main
thread except file I/O (single background writer per store).

## Inherited systems (reused as-is unless noted)
| Area | Package | Notes |
|---|---|---|
| Player data | `data/DataManager`, `PlayerData` | YAML per player, async single-thread writer, atomic save (AscendingGens), dirty tracking, offline edit |
| Config | `config/ConfigFile`, `ConfigUpgrade` | Versioned yml: bumping `version:` replaces the server copy (old one kept as `-old.yml`) |
| Economy maths | `economy/` | Closed-form prestige curve, bulk purchase, `Num` NaN/Infinity guards. Bukkit-free and unit tested |
| Rewards | `gameplay/RewardEngine`, `Multipliers` | Per-action pipeline, 16 enchant mechanics, proc rolls; Multipliers -> ModifierEngine |
| Activities | `gameplay/ActivityListener`, `RegenManager`, `MineViews` | Mine/farm per-player block views, regen |
| Domains | `island/` | One world per domain, generators (`GenStack` with TextDisplay hologram), collector, upgrades, teams |
| Menus | `menu/` (75 menus) | Shared `Menu` base, `GuiSkins` |
| Pets, rings, armor, perks, crates, kits, store, staff, anticheat, leaderboards, vaults, warps | respective packages | Pets -> future companions; rings -> future artefacts |

## AscendingGens systems
| System | Package | Pure core (tested) | Bukkit layer |
|---|---|---|---|
| Modifiers | `ascendinggens.modifier` | `ModifierEngine`, `ModifierSet`, `Modifier` | via `Multipliers.engine()` |
| Animation | `ascendinggens.fx` | `Choreography`, `FxRuntime`, `ActivationGuard`, `Quality` | `fx.bukkit.FxDriver`, `WorldFx`, `FxKit`, `/fx` |
| Realms | `ascendinggens.cultivation` | `RealmLadder` | `Realms`, `RealmCommand`, `BreakthroughFx` |
| Techniques | `ascendinggens.technique` | - | `Techniques` + one class per visual |

Pattern for every new system: a Bukkit-free core with unit tests, a thin service wired in `AbyssalGens.onEnable`,
a versioned yml, a modifier provider (one ADDITIVE group) if it affects rewards, and feature-gating through
`Realms.unlocked`.

## Persistence rules
- New per-player fields go in `PlayerData` + `DataManager` load/serialize (see `realmSeen`). Keep keys namespaced
  (`cultivation.*`, `runes.*`).
- Reward transactions: compute, re-check, then apply in one main-thread step (as `Leveling.prestige` does). Random
  rolls are decided before anything is shown, so an animation can never change an outcome.
- Migrations: per-player version flag (`economy.version` pattern), run once on join.

## Performance
- Multiplier totals cached 10 ticks per player.
- fx: per-tick cost measured; quality auto-drops above `slow-tick-ms`; entities budgeted; client-side interpolation
  instead of per-tick teleports where possible.
- Known heavy paths to watch: generator ticking across many domains (one world each), hologram updates.

## Testing
`./gradlew test` (JUnit 5, 53 tests). Server checks: headless Paper with console commands via stdin
(see CLAUDE.md). No client-side rendering is available in the dev environment.
