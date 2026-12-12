# Economy

The inherited economy was audited and overhauled before AscendingGens started. Full detail, formulas and
simulation results: `docs/legacy/economy/` (ECONOMY_AUDIT, ECONOMY_REDESIGN, ECONOMY_SIMULATION, ENCHANTMENT_CATALOG,
MIGRATION). This file is the current summary and the AscendingGens additions.

## Currencies
| Currency (key) | Earned from | Spent on |
|---|---|---|
| Money (`money`) | Generators (sell) | Generators, upgrades, Overclock, tool upgrades, Ascension |
| Qi (`tokens`) | Mining, hoe procs | Spiritual Techniques, technique prestige, Ascension |
| XP (`xp`) | Farming, mining | Levels -> Ascension |
| Jade (`pearls`) | Fishing | Spirit beast eggs and upgrades, Domain upgrades |
| Star Shards (`shards`) | Pickaxe procs | Armor, ring finder |
| Ascension Points | 1 per 10 Ascensions | Ascension Shop |
| Credits (`credits`) | Store, milestones, rare procs | Store items (see risks) |

## Reward pipeline
`reward = unit x units x enchant factor x Multipliers.total x momentum x temporary boosts x procs`.
`Multipliers.total` is now evaluated by the **ModifierEngine** (below). Generator Money uses `Multipliers.total(MONEY)` once.

## Modifier framework (AscendingGens)
`value = (base + SUM flat) x PRODUCT_groups (1 + SUM additive in group) x PRODUCT multiplicative`, clamped to
[0, 1e300], NaN -> 0. Modifiers carry a source id, stat, activity scope (ANY, MINING, GENERATORS, ...) and
optional expiry; groups can be capped. Every inherited source is one MULTIPLICATIVE modifier (product unchanged).
**Rule for new systems:** one ADDITIVE group per system (runes, bloodline, artefacts, Dao, companions), so each system
is one modelled factor, and a cap per group when a system can grow without bound.

## Risks in the inherited economy
1. **Spread between players is extreme.** Day 14 simulated: casual P1K vs competitive P1M vs optimised P2.3M. Fine
   for an idle game, bad for trading and rankings unless brackets/realms segment them.
2. **Paid advantages.** Ranks x gamepasses x boosters give 3-10x Ascension in the simulation (premium vs regular).
   Conflicts with D-006; see DECISIONS O-2.
3. **15 multiplicative sources.** Adding runes, bloodlines, artefacts, companions, Dao, constellations naively would
   multiply 6 more growing factors. Mitigated by the one-group-per-system rule and caps.
4. **AFK vs active.** AFK pads still pay; Momentum and charge meters are active-only. Passive players reach ~P1K by
   day 14. New systems should reward active play without punishing casual sessions.
5. **Late-season acceleration.** Competitive players' Ascensions/minute spike around day 5 and day 13-14 as ladders
   compound. Watch new multipliers in those windows.
6. **Double precision.** Balances are doubles capped at 1e300; fine for the current curve.
7. **Season wipes.** Everything is tuned to a 14-day reset (DECISIONS O-1).

## Simulation
`./gradlew simulate` runs 9 archetypes x 14 days x 3 seeds against `src/main/resources` (or `--config DIR`), output
in `sim/results/<label>/summary.md`. Not yet modelled: realm bonus, and every Phase 2+ system. Each new system
must add its factor to the simulator before its values are considered tuned.
