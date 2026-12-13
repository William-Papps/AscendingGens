# AscendingGens

A Paper 1.21.11 "gens" server plugin. It is an independent fork of the original Gens / Abyssal Gens plugin
(upstream: `XVixxyX`'s repository). **Never push to or modify the original Gens repository.** This repo's remote is
`William-Papps/AscendingGens`.

## Layout

* `src/main/java/com/abyssalgens/` — the inherited plugin code. Packages keep the old `com.abyssalgens` name (internal
  only); the plugin, jar (`AscendingGens-1.0.0.jar`) and data folder (`plugins/AscendingGens`) are AscendingGens.
  Permission nodes stay `abyssalgens.*` and pack namespaces stay `abyssal:` (internal, not visible to players).
* `src/main/java/com/ascendinggens/` — new AscendingGens systems. Put new work here.
  * `brand/` — `Brand` (name, tagline, palette: jade, gold, ivory, celestial purple) and the legacy data-folder move.
  * `modifier/` — `ModifierEngine`: flat / additive groups / multiplicative modifiers, activity scoping, temporary
    modifiers, group caps, source tracking, NaN/Infinity safety. `gameplay/Multipliers` evaluates through it.
  * `fx/` — technique animation framework: four stages (anticipation, manifestation, impact, aftermath), quality
    levels, effect/entity/particle budgets, load-based quality cap, activation guard, guaranteed cleanup and orphan
    sweep. `fx/bukkit/` holds the Paper side (`FxDriver`, `WorldFx`, `/fx quality|stats|test`).
  * `assets/` — the central asset registry (asset ID → placeholder / model / glyph, `assets.yml`).
  * `realm/` — cultivation realms over prestige (`realms.yml`), breakthrough animation, `/realm` menu.
  * `technique/` — spiritual techniques over enchant procs (`techniques.yml`); choreographies in
    `technique/bukkit/fx`, shared helpers in `FxKit`. RewardEngine reports procs via `Techniques.onAction`.
  * `showroom/` — `/showroom` registry; every system registers previews.
* `sim/src` — the economy simulator (`gradlew simulate`), its own source set, never in the jar.
* `resourcepack/` — the resource pack source and `build-pack.ps1`.
* `docs/` — economy audit/redesign/simulation, enchantment catalog, migration guide.
* `PHASE*_SETUP.md`, `*_SETUP.md` — the **inherited** Gens phase notes (Gens phases 1–45). They are not the
  AscendingGens roadmap phases below.
* `dev/` — local dev server, dev client launcher and screenshot tooling (see `dev/README.md`).

## Build and test

* JDK 21+. `gradlew build` compiles and runs the JUnit tests; the jar is `build/libs/AscendingGens-1.0.0.jar`.
* Resource pack: regenerate a part (e.g. `java resourcepack/icons/BoardGen.java resourcepack/pack .`), then
  `py resourcepack/zip-pack.py` re-zips `resourcepack/pack` into `AscendingGens-Pack.zip` + SHA-1. The old full
  `build-pack.ps1` would delete the 3D art made by the `art/` scripts, so it refuses to run (see its header).
* `gradlew simulate` runs the 14-day economy simulation.
* In-game checks: `py dev\devenv.py deploy`, run the server, launch the client, then script camera poses and
  screenshots (`look`, `sudo`, `shot`). Look at the screenshots before calling visual work done.
* Gameplay tests: `py dev\devenv.py e2e loop` (end-to-end through the real paths, dev/devtools `e2e/E2E.java`),
  `e2e verify` after a relog/restart, `kill` + `e2e crashcheck` for hard kills, `bots <n>` + `e2e multi|load` for
  multiplayer and load, `tour` for screenshots of every menu and animation. A world with mine/farm/pond:
  `rcon "abyss buildspawn confirm"` once.
* Economy diagnostics: `gradlew simulate --args="probe <archetype> <hour>"` (what each enchant contributes),
  `"probe prices"` (enchant prices vs. prestige cost), `SIM_TRACE=from,to` (purchase traces), `"respread reprice"`
  (enchant prices from the curve), `"fit ..."` (prestige curve), `"seasons 20"` (free players over many seasons:
  Celestial Jade income and permanent purchases).

## Technical first; artwork belongs to the visual workflow (2026-12-13)

**Build the game. Prepare the canvas.** Technical sessions (Claude) build gameplay, mechanics, animation logic,
persistence, performance, functional interfaces and developer tooling. Final artwork (the whole original resource
pack, textures, logos, GUI art, fonts, models, maps) comes from a **separate visual development session (Codex)**.

* Use simple, clearly temporary placeholders: vanilla items/blocks, plain chest menus, particles and display entities.
  Don't polish placeholders. Inherited or placeholder art is never the final identity.
* Never cut or simplify a gameplay or animation mechanic because its final art is missing (e.g. Dragon's Descent gets
  a real animated flight path, anticipation, impact and cleanup, with a replaceable placeholder model).
* **Every visual goes through a stable asset ID** in the central registry (`src/main/resources/assets.yml`, code in
  `com.ascendinggens.assets`). Gameplay code asks for an ID, never for a texture, model key, glyph or material.
* Every new asset ID is documented in **[`docs/ASSET_SPECIFICATION.md`](docs/ASSET_SPECIFICATION.md)** (the handover
  to the visual session: purpose, path, size, format, model/animation needs, GUI alignment, placeholder status).
  A unit test fails when an ID is missing from the registry or the specification.
* Every system gets developer showroom previews (`/showroom`), so new art can be checked in-game instantly.

### Ownership boundaries

| Area | Owner | Notes |
|---|---|---|
| `src/`, `sim/`, `dev/`, gameplay configs, `docs/` except the art docs | technical | |
| `src/main/resources/assets.yml` | shared contract | technical adds IDs and placeholders; visual fills in `model` / `glyph` values |
| `docs/ASSET_SPECIFICATION.md` | shared contract | technical writes requirements; visual updates status |
| `resourcepack/` (pack, generators, zip), `docs/ART_DIRECTION.md`, `docs/ASSET_INVENTORY.md`, `docs/visual-review/` | visual | technical sessions don't replace approved art |
| `art/` | visual | superseded procedural experiments from a technical session; the visual session may reuse or delete them |

## Development strategy: complete the functional game first (2026-12-13)

The owner authorised continuous development through the **entire** technical roadmap without pausing between
milestones. Loop per milestone: implement → validate (tests, dev client) → fix → update `IMPLEMENTATION_STATUS.md`
and `ASSET_SPECIFICATION.md` → commit and push → continue. Interrupt the owner only for credentials/permissions, a
genuine blocker, a decision that changes the approved design, a risk to player data or unrelated infrastructure, or
when the whole technical roadmap is done (then write the final visual handover: architecture, asset inventory, pack
integration, UI layouts, animation framework, showroom reference, local testing, remaining visual work, limitations,
recommended redesign order). No long progress reports in between; keep the status document current instead.

* Enchantments must become ~30–40 **mechanically distinct** effects: new proc behaviours and synergies, not only new
  names and animations on old maths.
* Interfaces: functional first, placeholder visuals, gameplay logic not tied to slot positions or artwork; layouts
  documented in the spec.
* Animations: infrastructure first and data-driven where practical (timing, models, colours, sounds configurable).
* Economy: configurable provisional values; no recursive reward loops, duplication or runaway exponentials.
* Showroom previews for every feature, plus developer profiles (early / mid / endgame) for fast review.
* World: functional placeholder areas only.
* Shared persistence for new systems: `com.ascendinggens.profile` (per-player profile files with typed components).

## Roadmap and status — read these first

* **[`docs/FEATURE_ROADMAP.md`](docs/FEATURE_ROADMAP.md)** — the approved roadmap (Phases 1–5), game identity
  ("From Mortal to Divine"; cultivation-anime themed; jade green, gold, ivory, celestial purple), economy philosophy,
  ethical-monetisation rules and working rules. Source of truth.
* **[`docs/IMPLEMENTATION_STATUS.md`](docs/IMPLEMENTATION_STATUS.md)** — what is done, partial and next, with exact
  continuation steps. Keep it current with every milestone.
* **[`docs/TECHNICAL_HANDOVER.md`](docs/TECHNICAL_HANDOVER.md)** — architecture, showroom reference, pack integration
  and redesign order for the visual workflow; **[`docs/DEPLOYMENT.md`](docs/DEPLOYMENT.md)** and
  **[`docs/OPERATIONS.md`](docs/OPERATIONS.md)** — running a real server.
* **[`docs/TECHNICAL_READINESS_REPORT.md`](docs/TECHNICAL_READINESS_REPORT.md)** — QA results, measurements and the
  prioritised open issues; **[`docs/DESIGN_REVIEW.md`](docs/DESIGN_REVIEW.md)** — every system reviewed.
* **[`docs/MULTI_SEASON_ECONOMY.md`](docs/MULTI_SEASON_ECONOMY.md)** and
  **[`docs/MINECRAFT_COMPLIANCE.md`](docs/MINECRAFT_COMPLIANCE.md)** — the owner's monetisation model over many seasons
  and the pre-launch compliance review. **Don't change monetisation config (ranks, Jade prices and sinks, store
  perks) without the owner's approval.**
* **Production standards (read before any visual work):** [`docs/MODELLING_STANDARDS.md`](docs/MODELLING_STANDARDS.md)
  (painter v2 materials, geometry rules, tier evolution, inspection), [`docs/UI_DESIGN_STANDARDS.md`](docs/UI_DESIGN_STANDARDS.md)
  (Minecraft-native menus by default, signature interfaces only where purposeful), [`docs/BUILDING_STANDARDS.md`](docs/BUILDING_STANDARDS.md)
  (composition-first world workflow, Chinese roof and terrain rules). Dev pack loop without a restart:
  `py resourcepack/zip-pack.py`, `py dev/devenv.py rcon "abyss pack"`, `py dev/rejoin.py`.
* **[`docs/VISUAL_OVERHAUL_BRIEF.md`](docs/VISUAL_OVERHAUL_BRIEF.md)** — entry point for the visual session.
* **[`docs/SEASON_RESET.md`](docs/SEASON_RESET.md)** — the season reset (`/agadmin season ...`, `season-reset.yml`):
  purchased entitlements are always kept; never run it on real data without the owner.

**Status 2026-12-13:** technical development is paused; the visual session (Codex) has taken over the creative and
visual overhaul. Technical sessions resume only when the owner asks.

Working rules in short: continue through the phases without asking between ordinary milestones; ask only for real
blockers, missing permissions, irreversible decisions or changes to the approved design. Commit and push meaningful
milestones. Economy numbers are provisional and configurable. No paid competitive advantages.
Never claim visual quality without looking at in-game screenshots.
