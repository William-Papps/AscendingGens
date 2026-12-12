# CLAUDE.md: AscendingGens working context

Read `docs/IMPLEMENTATION_STATUS.md` first: it says what is done and what is next. Keep it current at every milestone.

## Rules
- Work only in this repository (`William-Papps/AscendingGens`). Never push to or modify `XVixxyX/Gens`.
- Scan for secrets before every push (`gitleaks protect --staged`). Never commit server credentials, Tebex keys,
  resource-pack URLs with tokens, or player data.
- Do not claim visual quality without looking at it in a Minecraft client. Mark visuals "not reviewed in a client".
- Do not report a feature as complete unless players can reach it, it persists, it is configurable, it integrates with
  the economy and it was run on a server. Partial work is listed as partial in IMPLEMENTATION_STATUS.
- Ethical monetisation: no paid gameplay advantages, no paid random rolls, no stamina. See docs/DECISIONS.md D-006.
- Economy pacing, season length, resets and long-term multiplier scaling are NOT approved: keep values configurable,
  document assumptions in docs/DECISIONS.md, check changes with `./gradlew simulate`.
- Small focused commits. Run targeted tests; full build before pushing.

## Layout
- `src/main/java/com/abyssalgens/` - the inherited Gens plugin (main class `com.abyssalgens.AbyssalGens`). The Java
  package keeps its old name on purpose (one mechanical rename later, see DECISIONS D-002).
- `src/main/java/com/ascendinggens/` - new AscendingGens systems:
  - `modifier/` central ModifierEngine (flat / additive groups / multiplicative, sources, expiry). `Multipliers`
    evaluates through it; new systems register a `ModifierProvider` on `plugin.multipliers().engine()`.
  - `fx/` technique animation framework (Choreography of 4 stages, Quality, FxRuntime budgets, ActivationGuard).
    `fx/bukkit/` FxDriver (tick task, entity/particle budgets, player quality, orphan sweep), WorldFx helpers, /fx.
  - `cultivation/` realms over the Ascension (prestige) count: RealmLadder (pure), Realms service, /realm,
    BreakthroughFx.
- Configs: `src/main/resources/*.yml` (versioned via `ConfigFile.loadVersioned`; bump `version:` to replace on servers).
- `sim/` economy simulator (`./gradlew simulate`, see docs/ECONOMY.md).

## Terminology (player-facing)
Prestige -> **Ascension** (command `/prestige` still works), Tokens -> **Qi**, Pearls -> **Jade**,
Shards -> **Star Shards**, Islands -> **Domains**, enchants -> **Spiritual Techniques**, leaderboards ->
**Heavenly Rankings**. Config keys and data keys keep their old names (`tokens`, `pearls`, `prestige`, `island`).

## Testing
- Unit tests: `./gradlew test` (JUnit 5). Pure logic lives in Bukkit-free classes so it can be tested.
- Server run: Paper 1.21.11 jar + `eula=true`; drive it through console commands piped into stdin.
  `forceload add 0 0` then `fx test world 0 -60 0 headless` exercises entity spawn and cleanup without a player.
