# Modifier stats

Every AscendingGens bonus goes through the central modifier engine (`Multipliers.engine()`, `com.ascendinggens.modifier`)
as a modifier on a named **stat**. Systems register a `ModifierProvider`; normally ADDITIVE in their own group, and each
group is capped (`engine.capGroup`). The total of a stat is `(flat) x product over groups (1 + sum of the group)`.

| Stat | Read at | Effect of the factor |
|---|---|---|
| `money`, `tokens`, `pearls`, `shards`, `xp`, `credits` | `Multipliers.total` (every reward) | multiplies that reward |
| `generator_value` | `IslandManager.multiplier` (every generator sale / auto-sell) | multiplies generator drop value |
| `proc_chance` | `RewardEngine` (procFactor) | multiplies every proc chance (still capped by proc-boost-cap) |
| `mining`, `farming`, `fishing` | `RewardEngine` (roll.temp) | multiplies every reward of that tool |
| `afk_rewards` | `RewardEngine` (AFK-pad actions only) | multiplies AFK-pad rewards |
| `rune_luck` | `Runes.luck` | factor − 1 is added to the rune luck multiplier |
| `rune_energy` | `Runes` (energy per action) | multiplies rune energy |
| `mutation_chance` | `Mutations.onProduce` | multiplies the chance a stack mutates |
| `mirror_chance` | `RewardEngine` (after ECHO) | factor − 1 = chance (max 50%) to repeat the biggest proc once more |
| `essence_find` | `Essence` | multiplies the Spirit Essence find chance |

Groups in use: `runes`, `dao`, `mutations`, `blessing`, `bloodline`, `companion`, `artefact`, `constellation`, plus the
inherited multiplicative sources (prestige, ranks, pets, boosters …).

**No loops:** systems never call the reward pipeline themselves; bonuses only change factors, and the few direct
grants (companion abilities, essence) are fixed fractions of the triggering action, never re-entering it.
