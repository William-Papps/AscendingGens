# AscendingGens

**From Mortal to Divine.** A cultivation-themed Minecraft Gens server: proven Gens gameplay (generators, mining,
farming, fishing, prestige) with layered incremental progression and choreographed "spiritual technique" spectacle.

> Gens is the core gameplay. Cultivation is the progression. Spiritual techniques are the spectacle.

## Stack

- Paper **1.21.11** plugin, Java 21, Gradle (wrapper included). Optional soft-depends: LuckPerms, Multiverse-Core.
- Player data: one YAML file per player (`plugins/AscendingGens/players/`), written on a background thread with
  temp-file + atomic move. Domains (player plots) each live in their own world.
- Economy simulator in `sim/` (separate source set, never packed into the jar).

## Build, test, run

```bash
./gradlew build            # jar: build/libs/AscendingGens-1.0.0.jar (runs the unit tests)
./gradlew test             # unit tests only
./gradlew simulate         # 14-day economy simulation -> sim/results/new/summary.md
```

Local test server: download Paper 1.21.11, put the jar in `plugins/`, accept the Minecraft EULA, start it.
`/fx test` (op) plays the animation framework test; `/realm` shows your cultivation realm.

## Documentation

| File | What it is |
|---|---|
| `CLAUDE.md` | Short context for development sessions: conventions, where things live, rules |
| `docs/IMPLEMENTATION_STATUS.md` | **What is done, partial, next, known bugs** (keep current) |
| `docs/GAME_DESIGN.md` | The vision, core loop, systems and terminology |
| `docs/PROGRESSION.md` | Realms, feature unlocks, how new layers feed the loop |
| `docs/ECONOMY.md` | Current economy, risks, modifier stacking rules, simulation |
| `docs/TECHNIQUES.md` | Spiritual techniques (custom enchants) and the animation framework |
| `docs/ARCHITECTURE.md` | Code structure, reusable systems, persistence, performance |
| `docs/ART_DIRECTION.md` | Palette, typography, UI language, world and VFX direction |
| `docs/FEATURE_ROADMAP.md` | Phases 0-5 |
| `docs/DECISIONS.md` | Confirmed, provisional and open decisions |
| `docs/PLAYER_COMMANDS.md`, `docs/STAFF_COMMANDS.md` | Command references (inherited; being updated) |
| `docs/legacy/` | The original Abyssal Gens setup notes and economy audit/redesign (historical reference) |

## Origin and attribution

AscendingGens is built on the **Abyssal Gens** plugin (original repository `XVixxyX/Gens`, used with the owner's
permission). The git history is preserved for attribution. The original repository is never pushed to or modified
from here. The original repository had no license file; this one is private and all rights are reserved by the
owner. Third-party art in `resourcepack/` was inherited and its licensing must be confirmed before commercial use
(see `docs/DECISIONS.md`).
