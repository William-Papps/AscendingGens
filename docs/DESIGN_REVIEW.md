# Design review of every progression system (2026-12-13)

How each system works for a player, from the code, the simulator (`gradlew simulate`, `probe`) and the end-to-end
harness (`py dev\devenv.py e2e loop`). Numbers are from the 10-seed simulation in
[`ECONOMY_SIMULATION.md`](ECONOMY_SIMULATION.md) §5 unless stated otherwise. **Fixed** marks a problem this pass
fixed; **open** marks a remaining concern, also listed in [`TECHNICAL_READINESS_REPORT.md`](TECHNICAL_READINESS_REPORT.md).

Each system answers the same ten questions:

1. motivation
2. discovery
3. progression
4. reward frequency
5. variety
6. irrelevance risk
7. mandatory?
8. interactions
9. self-explanatory?
10. satisfying or tedious?

## Core loop

### Generators (Domain)

1. **Motivation:** the only Money source, which buys generator tiers, Overclock and tools.
2. **Discovery:** the first-join tutorial; `/domain create` (also `/is`).
3. **Progression:** buy generators, then upgrade them through 75 tiers; slots come from prestige.
4. **Reward frequency:** constant. A purchase happens at least every 90 seconds in the first hour (sim).
5. **Variety:** low on its own; mutations add some.
6. **Irrelevance risk:** never irrelevant; generators are always at least a third of the prestige currencies.
7. **Mandatory?** Yes, by design.
8. **Interactions:**
   - Mutations multiply stacks.
   - Generator value comes from Dao of Creation, bloodlines, companions, artefacts and constellations.
   - Verdant Pulse (new) adds production cycles.
9. **Self-explanatory?** Mostly. **Open (owner decision):** drops fall as real items while you stand on your
   Domain. A free player can only sell them with a Sell Wand; `/sell hand` and `/sell all` are rank perks. Auto-sell
   only works while you are away. A new player standing next to their generators sees items pile up and `/sell`
   says the Collector is empty. Proposal: let `/sell` also sell inventory drops for everyone. That removes a paid
   convenience, so it needs a decision.
10. **Satisfying or tedious?** Satisfying: holograms, mutation labels and frequent purchases.

### Mining, farming, fishing

1. **Motivation:** Tokens (mining), XP (farming) and Pearls (fishing) are the three prestige gates. Each tool has its
   own enchants.
2. **Discovery:** warps and the tutorial.
3. **Progression:** ore, crop and fish tiers unlock geometrically with prestige. Enchants follow.
4. **Reward frequency:** every action pays. Procs show as per-hit lines and technique animations.
5. **Variety:** improved this pass. Blasts and slashes now depend on position and on fresh ground (fixed), and
   fishing gained Still Water against Lure, Siren's Charm and Rune Attunement.
6. **Irrelevance risk:** fishing is the weakest. Pearls feed pets and Domain upgrades rather than prestige directly.
7. **Mandatory?** Mining and farming, yes; the simulator splits time to whichever currency is the bottleneck.
8. **Interactions:** techniques, Dao (one XP per action, fixed this pass), runes (energy per action), companions
   (XP and abilities), essence finds, artefact drops.
9. **Self-explanatory?** Yes.
10. **Satisfying or tedious?** Mining is the strongest loop. Fishing is AFK-friendly by design (auto-fishing).

### Prestige

1. **Motivation:** the +1% multiplier per prestige, unlocks and realms.
2. **Discovery:** the boss bar shows progress and the sidebar shows the next unlock.
3. **Progression:** a piecewise power curve, re-fitted this pass. The first 20 prestiges are cheaper (new
   `curve.early`).
4. **Reward frequency:**
   - First prestige within 5–15 minutes.
   - Regular players reach P19 at 3 hours and ~P1K on day 3.
   - Competitive players reach P10K on day 3.
5. **Variety:** n/a.
6. **Irrelevance risk:** none.
7. **Mandatory?** It is the spine of the game.
8. **Interactions:** realms, enchant unlocks, constellation points (from P500K).
9. **Self-explanatory?** Yes. `/prestige costs` shows the next 1 to 100,000.
10. **Satisfying or tedious?** The plateau-then-jump around P10K is gone (fixed: enchant repricing and Bountiful).

## Cultivation

### Realms

1. **Motivation:** identity ("From Mortal to Divine") and the system each realm unlocks.
2. **Discovery:** the breakthrough animation and a chat line per unlocked system with a clickable command
   (onboarding, previous pass).
3. **Progression:** nine realms at P0, 10, 100, 1K, 10K, 50K, 150K, 500K and 2M.
4. **Reward frequency:**

   | Player | Day 7 | Day 14 |
   |---|---|---|
   | Regular | Foundation / Core (realm 3) | Nascent Soul / Spirit Ascension (realm 5) |
   | Competitive | Spirit Ascension (realm 6) | Celestial Sovereign (realm 7) |
   | Casual | Qi Awakening / Foundation | Core Formation (realm 3) |

5. **Variety:** each realm adds a system.
6. **Irrelevance risk:** **open:** Immortal (P150K) and later realms are endgame-only for regular players in a 14-day
   season, so artefacts and constellations never reach them. That is a design choice; documented.
7. **Mandatory?** Realms are the unlock ladder.
8. **Interactions:** every Phase 2–4 system is gated here, and Heaven's Judgment scales with the realm.
9. **Self-explanatory?** Yes: `/realm` shows the ladder and what each realm unlocks.
10. **Satisfying or tedious?** Yes; the breakthrough and tribulation animations mark the moment.

### Heavenly tribulations

1. **Motivation:** spectacle, plus a blessing of +15% per tribulation realm for 120 s and Spirit Essence (5 × realm
   index).
2. **Discovery:** automatic on entering Foundation or a higher realm.
3. **Progression:** more waves in higher realms.
4. **Reward frequency:** about 7 per season at most.
5. **Variety:** an event, not a system.
6. **Irrelevance risk:** the blessing is short. It no longer applies to stockpiled generator sales (fixed).
7. **Mandatory?** No.
8. **Interactions:** witnesses get a 25% share. **Open:** this is untested with real second players (see the
   multiplayer section of the readiness report).
9. **Self-explanatory?** The title and chat explain it.
10. **Satisfying or tedious?** Satisfying.

### Spiritual techniques (enchant animations)

1. **Motivation:** the visual reward for procs, plus mastery stages I–IV.
2. **Discovery:** they play when you proc; `/techniques` lists them.
3. **Progression:** mastery at 100, 1,000 and 10,000 activations.
4. **Reward frequency:** at most one animation per action (throttled).
5. **Variety:** 17 animated techniques.
6. **Irrelevance risk:** none.
7. **Mandatory?** No; they are presentation.
8. **Interactions:** the Collection Log counts evolved techniques.
9. **Self-explanatory?** Yes.
10. **Satisfying or tedious?** The art is a placeholder.

## Phase 2

### Spiritual runes

1. **Motivation:** permanent percentage bonuses per family (+100% per family, +200% overall) and the hunt for
   Legendary to Primordial runes.
2. **Discovery:** they unlock at Qi Awakening (P10, within 1–2 hours), with a chat line and `/runes`.
3. **Progression:**
   - Energy per action becomes stored rolls.
   - Rolls can be automatic (1/s) or "roll all" (≤1,000).
   - Families unlock by total rolls (300 / 1,500 / 6,000 / 20,000 / 50,000 and the Immortal realm).
   - Stars come from duplicates.
   - Four Token upgrades.
4. **Reward frequency:** see the rune deep dive below.
5. **Variety:** collection, luck and stars.
6. **Irrelevance risk:**
   - Commons retire once luck reaches about ×3.6. The menu now says so (fixed).
   - Upgrades no longer max on day 2 (fixed, previous pass).
7. **Mandatory?** They are a large share of the new systems' ×12; an unoptimized player still gets automatic rolls.
8. **Interactions:**
   - Dao of Fate, the Celestial Fox, the Eye of Heaven, the Fate star path and the Void Serpent add luck.
   - The Book of Fate adds energy.
   - Mythic and better runes give essence.
   - Rune Attunement (new) rewards owning many different runes.
9. **Self-explanatory?** The family menu now shows the real chance at your luck, not only the base odds (fixed).
10. **Satisfying or tedious?** See the deep dive.

### Generator mutations

1. **Motivation:** a ×1.25 to ×8 multiplier on a whole stack, plus collection bonuses.
2. **Discovery:** they unlock at Nascent Soul (P10K) with a chat line; `/mutations`.
3. **Progression:** random, about one per ~3 hours for a large Domain (max-chance 0.0005 per cycle).
4. **Reward frequency:** rare by design. Each one is announced, and Immortal and Primordial mutations are broadcast.
5. **Variety:** yes; you choose which stack to grow.
6. **Irrelevance risk:**
   - Fixed: splitting into many small stacks used to multiply the chance; it is now per Domain.
   - Fixed: generators added to a mutated stack used to inherit the full multiplier; they now dilute it.
   - Fixed: deleting a Domain kept the mutations.
7. **Mandatory?** No.
8. **Interactions:** the Primordial Core, the Spirit Catalyst (new) and constellations raise the chance.
9. **Self-explanatory?** The hologram shows the mutation, and the effective multiplier when diluted.
10. **Satisfying or tedious?** Yes.

### Dao mastery

1. **Motivation:** passive +1% per level to one stat per Dao (six Daos, up to +100% each).
2. **Discovery:** it unlocks at Foundation (P100); `/dao`.
3. **Progression:** XP from what you already do, now one XP per action rather than per block (fixed: explosions
   levelled it in hours).
4. **Reward frequency:** a level every few minutes early, slowing down. Regular players reach about 370 of 600 total
   levels by day 14.
5. **Variety:** low; it is a passive bar.
6. **Irrelevance risk:** never irrelevant (linear per level).
7. **Mandatory?** No action is needed; it grows by itself.
8. **Interactions:**
   - Dao of Fortune grows from sales.
   - Dao of Creation grows from generators.
   - Dao of Fate grows from runes.
9. **Self-explanatory?** Yes.
10. **Satisfying or tedious?** Fine as a background bar. **Open:** there is no choice involved (a "focus" Dao
    could add one).

## Phase 3

### Spiritual bloodlines

1. **Motivation:** one active bloodline with large stat bonuses (up to +85%).
2. **Discovery:** they unlock at Spirit Ascension (P50K); bought with Spirit Essence.
3. **Progression:** mastery from actions, 50 levels.
4. **Reward frequency:** a new bloodline every few hours of essence.
5. **Variety:** a real choice of which stat to push.
6. **Irrelevance risk:** only one slot all season, so the other five only count towards the collection. **Open:** a
   second slot at Divinity is worth considering.
7. **Mandatory?** No.
8. **Interactions:** fixed: the switch cooldown could be skipped by resting the active bloodline first.
9. **Self-explanatory?** Yes.
10. **Satisfying or tedious?** Yes.

### Spirit companions and companion evolution

1. **Motivation:** a visible follower with stats and abilities (strike, burst, sale share, finds); the model evolves
   through five stages.
2. **Discovery:** they unlock at Core Formation (P1K); bought with essence.
3. **Progression:** mastery from actions, 60 levels.
4. **Reward frequency:** abilities trigger every 40 actions or 60 s.
5. **Variety:** yes.
6. **Irrelevance risk:** none.
7. **Mandatory?** No.
8. **Interactions:**
   - Spirit Bond (new) brings their abilities closer.
   - Ability payouts never re-enter the reward pipeline.
   - **Open:** relogging resets the strike counter (low impact).
9. **Self-explanatory?** Yes.
10. **Satisfying or tedious?** Yes.

### Divine artefacts

1. **Motivation:** rare drops with strong effects; the Lotus is an activated +100%.
2. **Discovery:** they unlock at Immortal (P150K).
3. **Progression:** duplicates refine an artefact up to level 10.
4. **Reward frequency:** about 2 drops per active day.
5. **Variety:** the Lotus timing is a real decision.
6. **Irrelevance risk:** endgame-only for regular players.
7. **Mandatory?** No.
8. **Interactions:**
   - Fixed: the Lotus applied to stockpiled collector sales.
   - Fixed: the Lotus kept working after it was unequipped.
9. **Self-explanatory?** Yes.
10. **Satisfying or tedious?** Yes.

## Phase 4

### Heavenly constellations

1. **Motivation:** a star tree for the endgame.
2. **Discovery:** points start at P500K.
3. **Progression:** one point per 50K prestige.
4. **Reward frequency:** competitive players get about 70 points by day 14. **Regular players get none.**
5. **Variety:** a choice of paths.
6. **Irrelevance risk:** **open:** unreachable for regular players in a 14-day season. Lowering `start-prestige`
   to about 100K would let them taste it; that is a design call.
7. **Mandatory?** No.
8. **Interactions:** the group cap is now +200%.
9. **Self-explanatory?** Yes.
10. **Satisfying or tedious?** Yes.

### Collection milestones (Collection Log)

1. **Motivation:** one score over everything collectible, with essence, roll and stat rewards.
2. **Discovery:** `/collection` and the `/ascend` hub.
3. **Progression:** 7 milestones (5 to 90).
4. **Reward frequency:** regular players reach a score of about 56 by day 14, so 5 of 7 milestones.
5. **Variety:** it rewards breadth.
6. **Irrelevance risk:** none.
7. **Mandatory?** No.
8. **Interactions:** a claim is checked and recorded before it pays (tested in-game: no double claim).
   **Open:** an admin reset of `collection` refunds the claims.
9. **Self-explanatory?** Yes.
10. **Satisfying or tedious?** Yes.

## Technique catalogue audit (Workstream 3)

An independent read of `enchants.yml` and `RewardEngine` found **23 distinct mechanics among 52 enchants**. 29 were
re-numbered copies:
- three identical Key Finders;
- three identical Credit finders;
- three identical Momentums;
- two identical Echoes;
- "area" and "directional" enchants that paid a fixed number of blocks wherever you were.

Changes this pass:

| Change | Mechanic | Replaces (id kept, levels carry over) |
|---|---|---|
| **Area harvesting is real** | Blasts pay for the share of the blast that is real, unbroken (for you) ore or crops. Edges and mined-out spots pay less. | EXPLOSION (Thunder Palm, Harvest Wave ...) |
| **Directional harvesting is real** | Wind Slash and Sweep pay for the unbroken blocks in the line you face (24 / 4 x tier). | LAYER |
| Verdant Pulse (PULSE) | **Generator interaction:** extra production cycles for your Domain, at most once a minute | hoe Credit Seed |
| Spirit Catalyst (CATALYST) | **Mutation interaction:** +50% mutation chance for 2 minutes | rod Credit Pearl |
| Spirit Bond (BOND) | **Companion interaction:** your companions' next abilities come sooner, plus essence | hoe Key Finder |
| Rune Attunement (ATTUNE) | **Rune interaction:** +1% fishing rewards per distinct rune, up to +40% | rod Key Finder |
| Still Water (PATIENCE) | **Conditional:** a catch pays more the longer the bite took (it trades off against Lure) | rod Momentum |
| Siren's Charm (CHARM) | **Rarity control:** the next 8 catches are at least Rare | Siren Song (a copy of Echo) |

Bug fixes:
- **Phoenix Rebirth:** the reborn ×1.5 now lasts the whole reborn run, not just its first action. The description
  said 30%; the real maximum is 10%.
- **Duality:** it no longer multiplies jackpot, judgment or void-release units (a proc compounding a proc).
- **Descriptions** now match the runtime for Thunder Palm, Wind Slash, Sweep, the Sword Formation, Demolition,
  the Void Devourer and Jade Fortune.
- **Caps:**
  - Spirit Wolves and Jade Fortune had caps they could never reach.
  - Heaven's Judgment reached its cap at level 40 of 200.

**Result: 31 distinct mechanics** (the 23, plus the six new kinds, plus area and directional now being real). None
of the new ones pays through the reward roll's proc units:
- Pulse pays through the Domain's own production.
- Catalyst only changes a stat.
- Bond advances companion timers.
- Attunement, Still Water and Charm change the roll's multiplier or rarity.

So none can be echoed, mirrored or compounded. The end-to-end loop exercises all of them at max level with no
errors. The simulator models Pulse, Attunement and Still Water; Catalyst, Bond and Charm don't change prestige
currencies.

**Techniques for every enchant that procs.** All 43 enchants that proc now have a technique, 26 of them added in this
pass. Each has mastery stages, a showroom preview and its own `technique.<id>.icon` / `.core` asset IDs, through
data-driven sequences generated from per-mechanic templates (`fx-sequences.yml`, specification section 14).
`/techniques` is paged. The 9 always-on enchants never proc, so they have no technique.

**Open:**
- The remaining duplicates are by role: one Key Finder, one Credit finder, and Momentum on the pickaxe and hoe.
- Proposals from the audit not done yet:
  - Everbloom: duplication; a crop that skips regrowth.
  - Fallow Field: a crop pays more the longer its plot went unharvested.
  - Perfect Reel: a timing skill.
  - Qi Haste: utility.

## Rune system deep dive (Workstream 4)

**Odds are honest.** `RuneMath.probabilities` is exactly what a roll uses: from the rarest rarity down, each takes
`min(1, luck / odds)` of what is left, and Common gets the rest. A 2-million-roll test at luck 1, 2.5, 8 and 40
matches it within 5 standard errors (`RuneMathTest`). The family menu shows both the base odds and the real chance
at your luck.

Real chance per rune:

| Rarity | luck x1 | luck x2 | luck x4 | luck x8 | luck x15 |
|---|---:|---:|---:|---:|---:|
| Common (1 in 1) | 69.1% | 38.1% | 0 | 0 | 0 |
| Uncommon (1 in 4) | 25.0% | 50.0% | 76.2% | 52.5% | 10.9% |
| Rare (1 in 20) | 5.0% | 10.0% | 20.0% | 40.0% | 75.0% |
| Epic (1 in 120) | 1/120 | 1.7% | 3.3% | 6.7% | 12.5% |
| Legendary (1 in 1,000) | 1/1,000 | 1/500 | 1/250 | 1/125 | 1.5% |
| Mythic (1 in 12,000) | 1/12,000 | 1/6,000 | 1/3,000 | 1/1,500 | 1/800 |
| Divine (1 in 200,000) | 1/200,000 | 1/100,000 | 1/50,000 | 1/25,000 | 1/13,333 |
| Primordial (1 in 5,000,000) | 1/5,000,000 | 1/2,500,000 | 1/1,250,000 | 1/625,000 | 1/333,333 |

Progression by stage (simulator, median):

| | Day 3 | Day 7 | Day 14 |
|---|---:|---:|---:|
| Regular: distinct runes | 16 | 24 | 31 |
| Regular: rolls used | 4K | 15K | 43K |
| Competitive: distinct runes | 24 | 39 | 42 |
| Competitive: rolls used | 15K | 62K | 170K |

| Question | Answer |
|---|---|
| Do commons become meaningless? | They stop dropping once luck passes ~×3.6 (day 2–4). Their value stays, because stars come from copies already owned, and the menu says "no longer drops". This is intended "outgrowing" progression. |
| Are rare runes unobtainable? | Legendaries come within the first day. Mythics come by mid-season. Divines are a late-season find for active players. A Primordial is a once-a-season chase: about 1/333K per rune at luck ×15; a top player rolls hundreds of thousands of runes a season. That is intended as the chase, and it is announced server-wide. |
| Do upgrades become obsolete? | No longer. Since the previous pass the costs track Token growth, so upgrades are still being bought on day 10+. |
| Are bulk rolls efficient? | Yes. A max-bulk "roll all" (1,000 rolls × 6 runes) takes well under 250 ms (`RuneMathTest.largeBulkRollsStayFast`). Rolling is capped per click and automatic rolling is 1/s. |
| Economy interaction | All rune bonuses together are capped at +200% per reward (group `runes`); one family at +100%. |
| Monetisation | No paid rune luck, rolls or energy anywhere (`store.yml` checked). Ranks top out at ×2 and no gamepass boosts a currency (2026-12-13, guarded by `ConfigAndSimulationTest.paidRanksAndGamepassesStayMinimal`). Free Credits: at most 3,000 a season from fixed rewards, plus Credit Finder and GG waves; crates and ranks give none (`SeasonCreditsTest`). |

Locked families show what unseals them in `/runes` (a realm and/or lifetime rolls).
