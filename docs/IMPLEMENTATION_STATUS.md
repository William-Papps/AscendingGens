# Implementation status

_Last updated: 2026-12-12._ Keep this current at every milestone.

## Current focus
Phase 1 (core identity): signature techniques on the animation framework, store made cosmetic-only, content rebrand.

## Completed (validated)
| Feature | Validation |
|---|---|
| Independent repo, secrets scan, builds without machine-specific paths | gitleaks clean; `./gradlew build` on Linux JDK 21 |
| Baseline game boots on Paper 1.21.11 | Headless server run: plugin enables, 40 enchants load, no errors |
| Central modifier engine; `Multipliers` evaluates through it with identical results | 10 unit tests incl. legacy-product equivalence |
| Technique animation framework (4 stages, quality levels, budgets, load cap, activation guard, guaranteed cleanup, orphan sweep, `/fx quality|stats|test`) | 7 unit tests; headless server: test effect spawns 8 display entities, all removed, no errors |
| Crash-safe player saves (temp file + atomic move) | Server run |
| Cultivation realms: 9 realms x 9 layers over Ascension, realm bonus in /multi, `/realm`, `/realm list`, `<realm>` sidebar line, breakthrough title/chat/broadcast | 6 unit tests; `/realm list` on a running server |

## Partially implemented
| Feature | What's missing |
|---|---|
| Breakthrough effect (`BreakthroughFx`) | Runs and cleans up; **not reviewed in a Minecraft client**. Full Heavenly Tribulation (Phase 2) still to build. |
| Rebrand | Done: plugin name, data folder, core terms (Ascension/Qi/Jade/Star Shards/Domains), sidebar, prefix, store/scoreboard titles. Remaining: ocean-themed content names (75 generators, 38 ores, 38 crops, 45 fish, 40 enchants, ranks Tide..Leviathan, 252 pets), lower-case "tokens/pearls/island" in some messages, resource pack branding, command docs. |
| Feature unlocks | Realm -> feature ids defined in realms.yml and checked by `Realms.unlocked`; only Generators and Techniques exist yet, others say "coming soon". |

## Not started (by phase)
- Phase 1: signature techniques (first 3-4 on the new framework), interface style guide applied to menus, economy sim extended to realms/new modifiers, store made cosmetic-only (decision O-2).
- Phase 2: spiritual runes (luck/bulk/speed/mastery, families), heavenly tribulations, generator mutations, Dao mastery, more techniques.
- Phase 3: bloodlines, spirit companions (build on the existing pet system), divine artefacts (build on rings), more rune families, evolving animations.
- Phase 4: constellations, endgame, domain themes and environments, resource pack, cosmetics, UI polish.
- Phase 5: balancing, performance testing with bots, exploit review, onboarding, ops tooling, deployment docs.

## Known bugs / risks
- Several smaller YAML stores still save in place (pet eggs, momentum, kits, staff notes, warps, auction): a crash mid-write can corrupt them. Player and domain files are safe.
- Store sells gameplay advantages and random rolls (see DECISIONS O-2). Must change before launch.
- Generators only produce while a team member is online (`offline-generation: false`).
- Pre-existing deprecation warnings at compile time.

## Technical limitations
- No Minecraft client in the development environment: animations, menus, builds and the resource pack cannot be visually reviewed here. Visual work is marked "not reviewed in a client" until checked by a person or a client-capable setup.
- No multi-player load testing yet.
- Economy uses `double` (max ~1e308, capped at 1e300). Fine for the current curve (~1e42 at P1M); revisit if endgame numbers must go beyond.

## Design assumptions (provisional)
See `docs/DECISIONS.md` (D-002 to D-010).

## Pending decisions
See `docs/DECISIONS.md` "Open": season model (O-1), paid products (O-2), Minecraft version (O-3), address (O-4), art licensing (O-5).

## Next steps (in order)
1. Signature techniques: Wind Slash, Thunder Palm, Golden Lotus, Dragon's Descent on the fx framework, wired into the enchant engine's proc events with the ActivationGuard.
2. Store/Credits ethical rework (behind a config switch, needs O-2).
3. Content rebrand batch 1: ranks, generator pages and generator names.
4. Spiritual runes (Phase 2) on the ModifierEngine (group "runes").
