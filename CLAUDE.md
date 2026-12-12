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
* `sim/src` — the economy simulator (`gradlew simulate`), its own source set, never in the jar.
* `resourcepack/` — the resource pack source and `build-pack.ps1`.
* `docs/` — economy audit/redesign/simulation, enchantment catalog, migration guide.
* `PHASE*_SETUP.md`, `*_SETUP.md` — the **inherited** Gens phase notes (Gens phases 1–45). They are not the
  AscendingGens roadmap phases below.
* `dev/` — local dev server, dev client launcher and screenshot tooling (see `dev/README.md`).

## Build and test

* JDK 21+. `gradlew build` compiles and runs the JUnit tests; the jar is `build/libs/AscendingGens-1.0.0.jar`.
* Resource pack: regenerate a part (e.g. `java resourcepack/icons/BoardGen.java resourcepack/pack .`), then
  `py resourcepack/zip-pack.py` re-zips `resourcepack/pack` into `AscendingGens-Pack.zip` + SHA-1. The full
  `build-pack.ps1` needs JDK 22+.
* `gradlew simulate` runs the 14-day economy simulation.
* In-game checks: `py dev\devenv.py deploy`, run the server, launch the client, then script camera poses and
  screenshots (`look`, `sudo`, `shot`). Look at the screenshots before calling visual work done.

## Art: original assets only (core requirement)

**We are reusing the engine, not the artwork.** Every custom graphical asset inherited from the original Gens pack
(GUIs, frames, buttons, icons, currency/rank/enchant icons, generator and item textures, sidebar, font glyphs, logos,
models, animations) must be replaced by an original AscendingGens design, and each interface gets its own layout.
Never recolour or lightly modify an inherited asset or keep an inherited layout with new colours. New art lives in the
`ascending` namespace and is generated from editable sources in `art/`.

* Rules, palette, motifs, interface principles, pipeline, QC loop: **[`docs/ART_DIRECTION.md`](docs/ART_DIRECTION.md)**
* What is replaced and what still needs replacing: **[`docs/ASSET_INVENTORY.md`](docs/ASSET_INVENTORY.md)**
* In-game screenshots of every major interface and graphic: `docs/visual-review/`
* Every new gameplay system ships with original art, verified in the dev client.

## Roadmap and status — read these first

* **[`docs/FEATURE_ROADMAP.md`](docs/FEATURE_ROADMAP.md)** — the approved roadmap (Phases 1–5), game identity
  ("From Mortal to Divine"; cultivation-anime themed; jade green, gold, ivory, celestial purple), economy philosophy,
  ethical-monetisation rules and working rules. Source of truth.
* **[`docs/IMPLEMENTATION_STATUS.md`](docs/IMPLEMENTATION_STATUS.md)** — what is done, partial and next, with exact
  continuation steps. Keep it current with every milestone.

Working rules in short: continue through the phases without asking between ordinary milestones; ask only for real
blockers, missing permissions, irreversible decisions or changes to the approved design. Commit and push meaningful
milestones. Economy numbers are provisional and configurable. No paid competitive advantages.
Never claim visual quality without looking at in-game screenshots.
