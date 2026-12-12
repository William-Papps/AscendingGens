# AscendingGens: Game design

**From Mortal to Divine.** Gens is the core gameplay. Cultivation is the progression. Spiritual techniques are the spectacle.

## The 30-second loop
1. Generators in your **Domain** produce drops. Sell them for **Money**.
2. Mine, farm and fish with your omnitool for **Qi**, XP, **Jade** and **Star Shards**.
3. Spend Money on generators and upgrades, Qi on **Spiritual Techniques**, Jade on Domain upgrades and spirit beasts.
4. **Ascend** (prestige) when you can afford it: everything pays more, new tiers unlock.
5. Ascensions raise your **cultivation realm**. Each new realm is a breakthrough moment and unlocks the next system.

New players see only step 1-4. Everything else arrives with realms (see PROGRESSION.md).

## Design pillars
- Simple to learn, satisfying to grind, deep over time.
- Every system feeds the generator / harvest / ascend loop. No disconnected minigames.
- Clear difference between ordinary progress (numbers go up), rare discoveries (announced, visual), and major
  breakthroughs (realms, tribulations).
- Spectacle is choreographed (anticipation, manifestation, impact, aftermath), never particle spam. Performance
  budgets and per-player animation settings are part of every effect.
- Fair for free players (DECISIONS D-006). Paid items are cosmetic.
- Good with a small population; more players add trading, showcases, rankings and shared events.

## Systems and where they come from
| System | Status | Built on |
|---|---|---|
| Generators, domains, collector, sell wands | Inherited | `island/` |
| Mining / farming / fishing zones, omnitool, selectors | Inherited | `gameplay/`, `tool/` |
| Ascension (prestige) curve, bulk ascension | Inherited (economy overhaul) | `economy/PrestigeCurve` |
| Spiritual Techniques (40 enchants, 16 mechanics) | Inherited mechanics, AscendingGens visuals in progress | `enchant/`, `gameplay/RewardEngine`, `ascendinggens/fx` |
| Cultivation realms | New | `ascendinggens/cultivation` |
| Central modifiers | New | `ascendinggens/modifier` |
| Spiritual runes | Planned (Phase 2) | ModifierEngine group "runes" |
| Heavenly tribulations | Planned (Phase 2) | Realms + fx |
| Generator mutations | Planned (Phase 2) | GenStack tier + mutation id |
| Dao mastery | Planned (Phase 2) | Activity counters -> milestone bonuses |
| Bloodlines | Planned (Phase 3) | ModifierEngine, one active |
| Spirit companions | Planned (Phase 3) | Existing pet system (eggs, merge, followers) |
| Divine artefacts | Planned (Phase 3) | Existing rings (slots, zones) + ActivationGuard |
| Heavenly constellations | Planned (Phase 4) | Star unlock tree, resource-pack menu |

## Terminology
See CLAUDE.md "Terminology". Familiar mechanics keep familiar words where renaming would confuse (Money, XP,
Level, Generators, Gen Slots).

## Critical design notes (things the brief asked us to push back on)
- **Too many systems at once.** 10+ progression layers on top of an already deep Gens economy (pets, rings, armor,
  perks, tools, prestige shop, overclock) risks bloat. Plan: new systems *absorb* old ones where they overlap
  (pets -> companions, rings -> artefacts, perks -> runes) instead of stacking beside them.
- **Multiplicative explosion.** The inherited economy already multiplies 15 sources. Every new system joins as one
  additive group (one factor), so its effect can be modelled and capped.
- **Season vs. permanence.** 14-day wipes clash with "hundreds of hours". See DECISIONS O-1.
- **Spirit Wolves / Phantom Step clones** as real entities per proc would not scale; they will be short-lived
  display entities under the fx budget, visible only to nearby players.
