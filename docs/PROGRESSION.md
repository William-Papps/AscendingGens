# Progression

## Ascension and realms
The Ascension count (the inherited prestige number) is the backbone: each Ascension costs Money + Qi + a band of XP
levels and gives +1% to all rewards, Ascension Points and Gen Slots (see `docs/legacy/economy/ECONOMY_REDESIGN.md`).

Realms are derived from the Ascension count (`realms.yml`, DECISIONS D-004):

| # | Realm | Starts at Ascension | Unlocks | Bonus |
|---|---|---:|---|---:|
| 1 | Mortal | 0 | Generators, Spiritual Techniques | - |
| 2 | Qi Awakening | 10 | Spiritual Runes | +10% |
| 3 | Foundation Establishment | 100 | Dao Mastery | +10% |
| 4 | Core Formation | 1,000 | Spirit Companions | +15% |
| 5 | Nascent Soul | 5,000 | Generator Mutations | +15% |
| 6 | Spirit Ascension | 25,000 | Bloodlines | +20% |
| 7 | Immortal | 100,000 | Divine Artefacts | +20% |
| 8 | Celestial Sovereign | 400,000 | Heavenly Constellations | +25% |
| 9 | Divinity | 1,000,000 | Divine Ascension (endless layers) | +25% |

Each realm has 9 layers (I-IX) spaced geometrically, so every layer is the same relative step. After Divinity,
layers continue forever (each needs x1.5 the Ascensions of the last). Bonuses add up into one "Realm" multiplier.

Simulated 14-day outcomes with the inherited economy (`docs/legacy/economy/ECONOMY_SIMULATION.md`): casual ~P1K
(Core Formation), regular ~P140K (Immortal), competitive ~P1M (Divinity), highly optimised ~P2.3M (Divinity III).

## Breakthroughs
Crossing into a new realm: title, chat summary (bonus, unlocks), server announcement, breakthrough animation
(short version if the player has seen that realm before). Phase 2 turns major breakthroughs into Heavenly
Tribulations (an accessible, skippable event, never a combat check).

## Feature unlock ids
`generators, techniques, runes, dao, companions, mutations, bloodlines, artefacts, constellations,
divine_ascension`. Code checks `plugin.realms().unlocked(data, "runes")`. Inherited gates (ore/crop/fish/egg/ring
prestige requirements) stay as they are.

## Open questions
Unlock timing depends on the season model (DECISIONS O-1). A permanent-progression model would move unlocks earlier
and make them survive resets.
