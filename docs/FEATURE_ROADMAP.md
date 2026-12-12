# AscendingGens — Feature Roadmap

> The approved product roadmap, recorded from the project owner's brief (2026-12-13). This is the source of truth for
> what to build. Progress against it lives in [`IMPLEMENTATION_STATUS.md`](IMPLEMENTATION_STATUS.md).

AscendingGens is an original cultivation-anime-inspired Minecraft Gens server.

**Tagline: From Mortal to Divine.**

Core identity: **Gens is the core gameplay. Cultivation is the progression. Spiritual techniques are the spectacle.**

## Phase 1 — Complete Core Identity

Audit the existing Phase 1 implementation against these requirements and finish anything missing:

- Complete AscendingGens rebranding.
- Cultivation realms and ascension progression.
- Centralised modifier and multiplier framework.
- Reusable spiritual technique animation engine.
- Initial collection of polished custom enchantments.
- Economy simulation tooling.
- Consistent interface design.

The animation framework alone does not constitute completed enchantments.

## Phase 2 — Signature Gameplay

### Spiritual Runes

A Roblox-incremental-inspired rune system featuring:

- Rune Luck.
- Rune Bulk.
- Rune Speed.
- Rune Mastery.
- Multiple unlockable rune families.
- Stacking or mastery progression through duplicate runes.
- Extremely rare rune discoveries.
- Automatic and bulk rolling.
- Beautiful thematic interfaces and discovery animations.

Runes provide meaningful progression bonuses and are obtained through gameplay.

### Heavenly Tribulations

Major cultivation breakthroughs trigger spectacular visual events: celestial lightning, spiritual formations, gathering
energy, heavenly beams and transformation sequences. Ascension must feel significant rather than simply clicking a
prestige button.

### Generator Mutations

Collectible generator variants: Golden, Spiritbound, Celestial, Corrupted, Voidborn, Immortal, Primordial.
Mutations provide production bonuses, unique appearances and collection opportunities.

### Dao Mastery

Passive mastery progression through normal gameplay:

- Dao of Earth — mining.
- Dao of Life — farming.
- Dao of Fortune — selling.
- Dao of Fate — rune rolling.
- Dao of Creation — generator upgrades.
- Dao of Destruction — enchantment activations.

Players progress naturally without managing unnecessary additional systems.

### Spiritual Techniques

Expand the custom enchantment catalogue towards an eventual target of 30–40 genuinely distinct techniques.

Initial techniques: Qi Gathering, Spirit Touch, Jade Fortune, Wind Slash, Soul Echo, Golden Lotus, Spirit Wolves,
Thunder Palm, Phantom Step, Phoenix Rebirth, Eternal Blossom, Thousand Sword Formation, Dragon's Descent,
Void Devourer, Heavenly Tribulation, Divine Formation, Heaven's Judgment, Creation and Destruction.

Each major technique must have unique gameplay behaviour, intentional animation choreography, sound design and a
recognisable visual identity. Use custom models, display entities, interpolated movements, geometric particle effects
and resource-pack assets where appropriate. **No generic particle spam.**

## Phase 3 — Expanded Progression

### Spiritual Bloodlines

Collectible, interchangeable bloodlines with unique specialisations and mastery progression:

- Azure Dragon — generator production.
- Golden Phoenix — farming.
- Heavenly Tiger — technique power.
- Ancient Tortoise — passive production.
- Void Serpent — rune progression.
- Celestial Emperor — cultivation progression.

### Spirit Companions

Custom-model spiritual companions with distinct abilities, mastery and visual evolution. Candidates: spiritual serpent
evolving into a celestial dragon, phoenix, celestial fox, heavenly tiger, ancient tortoise, jade qilin, void spirit.
Companions participate in gameplay through meaningful abilities, not only generic multipliers.

### Divine Artefacts

Rare collectible equipment with limited active slots and unique effects:

- Celestial Hourglass — accelerates generator production.
- Emperor's Seal — bonus sale rewards.
- Mirror of Souls — duplicates technique activations.
- Lotus of Eternity — temporary resource empowerment.
- Eye of Heaven — rare discovery bonuses.
- Primordial Core — generator mutation bonuses.
- Book of Fate — additional rune rolls.

Prevent recursive reward loops between systems.

### Evolving Techniques

Major techniques visually evolve at mastery milestones (e.g. Dragon's Descent: small spiritual serpent → jade dragon →
golden celestial dragon → primordial dragon). Expand rune families, collection milestones and cultivation progression.

## Phase 4 — Advanced Progression and Presentation

### Heavenly Constellations

A constellation upgrade tree with individually unlockable stars and constellation completion bonuses. Paths: Fortune,
Creation, Destruction, Fate, Spirit, Eternity, Divinity. A beautiful, usable interface compatible with normal
Minecraft controls.

### Cultivation Realms

Provisional major milestones (smaller stages exist between them):

1. Mortal — generators and basic techniques.
2. Qi Awakening — spiritual runes.
3. Foundation Establishment — Dao mastery.
4. Core Formation — spirit companions.
5. Nascent Soul — generator mutations.
6. Spirit Ascension — bloodlines.
7. Immortal — divine artefacts.
8. Celestial Sovereign — constellations.
9. Divinity — advanced ascension progression.

### World Design

A professional cultivation-inspired environment: floating mountains, eastern fantasy temples, cherry blossom forests,
waterfalls, jade architecture, celestial palaces, spiritual formations, dragon sanctuaries, heavenly and void
environments. Personal player plots are called **Domains**. Preserve the functional flat mining and farming areas the
existing gameplay needs. Avoid generic rectangular buildings, repetitive architecture, unnatural terrain and empty
platforms with random decorations. Prototype and visually inspect architecture before building whole maps.

### Visual Presentation

Custom resource-pack assets, professional interfaces, custom companion models, generator appearances, evolving
enchantment animations, thematic sounds, consistent typography and colours, cosmetic variations.
**Primary colours: jade green, gold, ivory and celestial purple.**

## Phase 5 — Launch Preparation

Economy simulations and balancing, progression pacing evaluation, multiplayer performance optimisation, particle and
display-entity budgets, duplication and exploit prevention, player onboarding, administrative tooling, persistence and
recovery validation, deployment documentation, comprehensive gameplay testing.

## Economy philosophy

Satisfying incremental progression with increasingly powerful upgrades, meaningful rare discoveries and substantial
long-term growth, all through the centralised modifier framework. Final pacing, season length, reset rules and exact
multiplier values are **undecided**: use provisional configurable values, document assumptions, and never lock in an
unapproved economy model.

## Ethical monetisation

The game stays competitively fair for free players. Allowed: alternative technique animations, generator skins,
companion skins, Domain themes, cosmetic auras, titles, optional supporter memberships. **Not allowed:** paid
competitive advantages, paid rune luck, paid random rolls, intentionally frustrating progression.

## Local development and visual testing

Development moved from the cloud to a local Windows machine so it can be tested in a real Minecraft client: a local
dev server, a dev client that joins it, developer commands that trigger each technique, in-game screenshots and
animation sequences, review of models, resource packs, maps and interfaces. A developer showroom with every technique,
companion, generator mutation and other key visual is encouraged. **Never claim visual quality from a successful
compile alone.** See [`../dev/README.md`](../dev/README.md).

## Working rules

* Proceed through the phases without asking between ordinary milestones; make reasonable, reversible decisions.
* Interrupt the owner only for genuine blockers, missing permissions, irreversible decisions or fundamental changes to
  the approved game design.
* Work sequentially, validate, update documentation, commit and push meaningful milestones.
* Keep [`IMPLEMENTATION_STATUS.md`](IMPLEMENTATION_STATUS.md) current: completed, partial, remaining, known
  limitations and exact continuation steps.
* Don't re-audit completed work or needlessly rewrite the existing Gens framework.
* All work stays in the AscendingGens repository. **Never touch the original Gens repository.**
