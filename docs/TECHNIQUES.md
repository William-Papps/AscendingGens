# Spiritual Techniques

Techniques are the custom enchants. **Mechanics** (what a proc pays) live in `enchants.yml` + `RewardEngine`
(16 mechanics, see `docs/legacy/economy/ENCHANTMENT_CATALOG.md`). **Visuals** live in `com.ascendinggens.technique`
on the animation framework (`com.ascendinggens.fx`). A technique is one enchant id with one `TechniqueVisual`.

## Animation framework
- `Choreography`: immutable script; four stages in order (ANTICIPATION, MANIFESTATION, IMPACT, AFTERMATH), each with
  a length in ticks, and `Cue`s (at / during a stage window, every N ticks, minimum Quality).
- `Quality`: FULL / REDUCED / MINIMAL per viewer (`/fx quality`, or `off`). An effect plays at the best quality any
  viewer asked for, capped by server load (`FxRuntime.loadCap`, from the average fx time per tick).
- Budgets (`config.yml fx:`): max active effects (64), per player (3), display entities (400), particles per tick
  (4000), view distance (48). Over budget = no visual; **rewards never depend on visuals**.
- Safety: entities are non-persistent, visible only to the effect's viewers, tagged and swept on chunk load,
  removed by guaranteed cleanup (finish, cancel, error, quit, plugin disable). A cue that throws stops only its effect.
- `ActivationGuard`: max nesting depth, no repeated id in one chain, minimum gap per (player, technique). Used by
  `Techniques` now and by artefacts/companions later to prevent loops.
- `WorldFx` helpers: `spawn` (budgeted display entities), `particle` (quality-scaled, budgeted, viewers only),
  `sound` (viewers only), `group`. `FxKit`: boxes, rotated boxes, `morph` (interpolated transform), `glide`
  (interpolated teleport), particle `line`, jagged `bolt`, `ring`.
- Mastery: `Techniques.mastery(level, max)` gives 0-3 at level/max 25% / 50% / 85% (configurable). Visuals evolve per tier.

## Implemented
| Technique (enchant id) | Mechanic | Look | Status |
|---|---|---|---|
| Golden Lotus (`explosive`) | EXPLOSION | Bud rises from the ore, 8-24 petals open in 1-3 rings, gold pod flares, light ring over the blast radius | Runs on server; **not reviewed in a client** |
| Wind Slash (`shockwave`) | LAYER | Crescent blade (7 display segments, 1-3 blades) flies 9 blocks across the mine with an air wake | Runs on server; **not reviewed in a client** |
| Thunder Palm (`chain_reaction`) | CHAIN | Jagged bolt hops block to block (one hop per chain link), forks at higher mastery, violet at divine | Runs on server; **not reviewed in a client** |
| Dragon's Descent (`abyssal_surge`) | CHARGE ultimate | Storm ring, segmented dragon (8-20 segments, horns from mastery 2) spirals down and dives, shock ring, tail-first dissolve | Runs on server; **not reviewed in a client** |

Renamed only (no custom visual yet): Qi Gathering (`token_greed`), Soul Echo (`echo`), Divine Formation
(`overcharge`), Jade Fortune (`jackpot`).

## Planned catalogue (target 30-40)
Mapping onto existing mechanics first (so balance stays modelled), then new mechanics where a concept needs one.

| Concept | Planned slot | Notes |
|---|---|---|
| Spirit Touch | pickaxe DISCOVERY (`treasure_hunter`) | hand of light lifts a hidden treasure |
| Divine Formation | `overcharge` | formation circle drawn under the player for the duration |
| Soul Echo | `echo` | translucent after-image repeats the last technique |
| Jade Fortune | `jackpot` | jade coins rain; big ones announced |
| Phoenix Rebirth | hoe CHARGE (`harvest_moon`) | phoenix sweeps the farm in a ring of fire |
| Eternal Blossom | hoe OVERCHARGE (`fertilizer`) | spirit tree grows and sheds petals while active |
| Spirit Wolves | hoe LAYER (`combine_harvester`) | wolf spirits run rows of the farm |
| Thousand Sword Formation | hoe CHARGE (`demeters_gift`) or new | floating sword ring, swords fall on clusters |
| Void Devourer | rod CHARGE (`leviathans_call`) | singularity with accretion ring pulls fish/drops in |
| Heavenly Tribulation | realm breakthrough event (Phase 2) | successive bolts and meteors, skippable |
| Heaven's Judgment | new late-tier pickaxe mechanic | enormous beam from the sky |
| Creation and Destruction | new mechanic | blocks dissolve to motes and reform, bonus payout |
| Phantom Step | rod CHAIN (`net_cast`) | mirrored clones cast with you |
Remaining inherited enchants (Lure, Rare Bait, Momentum, Key Finders, Credit finders, Amplifiers) get themed names
and small icons, not big animations (they proc constantly or are passive).

## Quality bar (from the brief)
Each major technique needs a distinct silhouette, intentional timing across the four stages, layered sound, and
an evolution path. No "same particles, different colour". Visual review in a real client is required before a
technique is called finished.
