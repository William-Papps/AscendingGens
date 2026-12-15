# Technique animation catalogue

Every enchantment that procs has a technique (`techniques.yml`) and so an animation. This is the production
checklist for the cinematic overhaul on branch `vfx/enchant-cinematics`. Pipeline: [`VFX_PIPELINE.md`](VFX_PIPELINE.md).

**Status**

* **Finished**: code choreography on the new pipeline, reviewed frame by frame in game.
* **Legacy code**: older code choreography (particles and placeholder displays); to be rebuilt.
* **Sequence**: data-driven placeholder from `fx-sequences.yml`; to be replaced.

**Intensity** follows how often the enchant fires: *everyday* (under a second, no obstruction), *uncommon*
(1–2 s, a model or a distinct shape), *rare* (3–5 s, large), *ultimate* (5–9 s, cinematic).
Probabilities, rewards and enchant IDs are untouched; an animation never pays anything.

Passive enchants have no proc and no animation: Momentum (all tools), Demolition Expert, Green Thumb, Bountiful,
Lure, Still Water, Rune Attunement, Rare Bait.

## Pickaxe

| Technique (enchant id) | Fires | Intensity | Animation | Status |
|---|---|---|---|---|
| Qi Gathering (`token_greed`) | 5–15 % | everyday | Glint on the block, three motes arc into the cultivator, one pentatonic note per block | **Finished** |
| Thunder Palm (`explosive`) | 1–3 % | uncommon | A spectral palm falls and stamps its print, bolts, ring the size of the blast | Legacy code |
| Prospector (`wisdom_sprout`) | 2–8 % | everyday | Soul shards pop out, hover-spin, dart into the armour | Sequence |
| Key Finder (`pickaxe_common_keys`) | 0.1–0.5 % | uncommon | A key rises turning in a gold ring, flies to the cultivator | Sequence |
| Golden Lotus (`jackpot`) | 0.02–0.05 % | rare | A bud grows, two rings of petals unfold, the core gathers light and releases a golden wave | Legacy code |
| Jade Finder (`credit_finder`) | to 0.01 % | rare | A Celestial Jade crystal erupts on a pillar of light, turns, shatters into motes | Sequence |
| Wind Slash (`shockwave`) | 0.4–0.8 % | uncommon | A crescent of wind flies the 24-block line, streaks and dust along it | Legacy code |
| Overcharge (`overcharge`) | 0.2–0.4 % | uncommon | Lightning coils up around the cultivator from a seal at the feet | Sequence |
| Chain Reaction (`chain_reaction`) | 0.5–1 % | uncommon | Blasts hop outwards, each linked to the next, quickening | Sequence |
| Echo (`echo`) | on other procs | everyday | Three ripples and a ghost of the last ring | Sequence |
| Treasure Hunter (`treasure_hunter`) | 1–2 % | uncommon | A spirit cache bursts from the ground, opens, pearls fountain out | Sequence |
| Phantom Step (`phantom_step`) | on moving | everyday | Afterimage ribbons along the step | Sequence |
| Spirit Wolves (`spirit_wolves`) | 0.2–0.4 % | uncommon | A spirit wolf appears, howls and circles the target | Sequence |
| Heavenly Tribulation (`heavenly_storm`) | every 6 s | everyday | A small storm cloud, one bolt, a cracked ring | Sequence |
| Thousand Sword Formation (`sword_formation`) | every 100 actions | rare | Sky array, a ring of modelled swords, staggered volley on curved paths, light-sword rain, great sword finale | **Finished** |
| Heaven's Judgment (`heavens_judgment`) | 0.01–0.02 % | ultimate | Three stacked wheels to three bells, six quickening bolts, light cascades down the wheels, a held beam | **Finished** |
| Void Devourer (`void_devourer`) | 0.1 % | ultimate | A singularity with an accretion disc, debris and light spiral in, implosion | Sequence |
| Creation and Destruction (`creation_destruction`) | on yin-yang procs | uncommon | Two orbs chase round a taiji, merge, burst half white half violet | Sequence |
| Dragon's Descent (`abyssal_surge`) | charge of 100,000 | ultimate | Storm gate, a ~22-block rigged dragon emerges, coils, rears and dives; beam, shockwaves, debris, dissolution | **Finished** |

## Hoe

| Technique (enchant id) | Fires | Intensity | Animation | Status |
|---|---|---|---|---|
| Qi Seedling (`token_seedling`) | 5–12 % | everyday | A sprout pops from the crop and lets two motes go | Sequence |
| Sweep (`sweep`) | 2–4 % | everyday | A leaf-green crescent sweeps the row | Sequence |
| Spirit Touch (`spirit_touch`) | every 25th | everyday | A perfect ring, a star, one rising petal | Sequence |
| Spirit Bond (`hoe_common_keys`) | 0.25–0.5 % | uncommon | Two orbs rise in a double helix and join | Sequence |
| Fertilizer (`fertilizer`) | 0.3–0.6 % | uncommon | A wave of sprouts springs up in a widening circle | Sequence |
| Verdant Pulse (`credit_seed`) | 1–2 % | uncommon | Three heartbeat pulses from a leaf seal | Sequence |
| Blood Moon (`harvest_moon`) | on charge | rare | A blood moon rises behind the field, a crimson wave at its height | Sequence |
| Golden Harvest (`golden_harvest`) | 0.02–0.05 % | rare | A giant golden ear grows from the ground and bursts into a fountain of grain | Sequence |
| Seed Pouch (`seed_pouch`) | 1–2 % | uncommon | A crystal seed cracks open, shards rise | Sequence |
| Eternal Blossom (`eternal_blossom`) | 0.3–0.5 % | uncommon | A blossom opens on the ground, petals drift | Sequence |
| Combine Harvester (`combine_harvester`) | 0.2–0.4 % | uncommon | A wheel of blades spins out across the field | Sequence |
| Phoenix Rebirth (`phoenix_rebirth`) | 5–10 % of ended effects | rare | Ashes, eruption, a rigged phoenix rises turning, throws its wings open, blesses the field with one downstroke, departs | **Finished** |
| Harvest Festival (`demeters_gift`) | on charge | ultimate | Sky lanterns rise in a wide ring, fireworks overhead, a great seal | Sequence |

## Fishing rod

| Technique (enchant id) | Fires | Intensity | Animation | Status |
|---|---|---|---|---|
| Spirit Pearl Greed (`ruby_greed`) | 5–15 % | everyday | Pearls hop out of the water in little arcs | Sequence |
| Double Hook (`double_hook`) | 5–10 % | everyday | Two fish leap in crossing arcs | Sequence |
| Moonlit Ripple (`moon_tide`) | every 20th | everyday | A small moon over the water, three ripples | Sequence |
| Feeding Frenzy (`feeding_frenzy`) | 1–2 % | uncommon | Fish leap one after another in a ring | Sequence |
| Spirit Catalyst (`credit_pearl`) | 0.5–1 % | uncommon | Three orbs spiral into a seal and rise as a helix | Sequence |
| Net Cast (`net_cast`) | 1–2 % | uncommon | A net of light opens over the water and hauls in | Sequence |
| Riverbed Cache (`sunken_chest`) | 1–2 % | uncommon | A chest surfaces dripping, opens, qi bursts out | Sequence |
| Jade Fortune (`jade_fortune`) | 1–2 % | uncommon | A jade rune seal stands up turning like a coin, shatters | Sequence |
| Fox Spirit Charm (`siren_song`) | 3.3–5 % | uncommon | A spirit fox sits over the water, flicks its tails, a charm wave | Sequence |
| Dragon Gate Carp (`pirates_booty`) | 0.05–0.1 % | rare | A carp leaps through a standing gate and leaves it as a golden dragon | Sequence |
| Call of the River Dragon (`leviathans_call`) | on charge | ultimate | An azure dragon spirals up out of the water, roars, dives back | Sequence |

## Assets still to make for the rows above

Sprites: palm print, taiji, void hole and accretion disc, moon (blood, silver), sprout, golden ear, lantern, fish,
net, key. Rigs: lotus (gold, pink), spirit cache, jade crystal, wolf, fox, carp; azure and gold recolours of the
dragon rig.

## Still open on the finished five

* Custom synthesised sounds (currently layered vanilla sounds).
* `FxPrefs` (own / others' quality, reduced flash, volume) is written but not yet stored in profiles or exposed in
  `/fx`.
* Load test with many simultaneous activations; disconnect / world-unload / shutdown cleanup re-validated on the
  new actors.

## Continuation point

Work through the tables top to bottom by intensity (ultimate and rare first), one batch of assets plus
choreographies at a time: paint, write `<Name>Fx`, register in `TechniqueFx`, capture with `dev/fx_review.py`,
critique, commit. Remove a technique's `sequence:` only once its code choreography is finished.

### State at the last stop (2026-12-16)

* `art/vfx/emblems.py` adds the idea-specific sprites (void hole and accretion disc, blood and silver moon, lantern,
  golden ear, sprout, taiji, fish, koi, net, key, palm print); they are built and registered.
* `VoidDevourerFx` and `BloodMoonFx` are written and compile but are **not registered in `TechniqueFx` and have not
  been seen in game**: both techniques still play their sequence. Next: add them to `TechniqueFx.MAKERS`
  (`void_devourer`, `harvest_moon`), `py dev/vfx_cycle.py --art`, then
  `py dev/fx_batch.py batch1 void_devourer:120 harvest_moon:124` and review the frames before calling them finished.
* `WorldFx.block` now gives debris blocks a fixed daylight brightness; re-check the debris of Dragon's Descent and
  Heaven's Judgment in the same capture run.
* `dev/fx_batch.py` (new, untested): one compact sheet for several techniques.
