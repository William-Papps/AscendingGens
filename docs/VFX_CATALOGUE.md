# Technique animation catalogue

Every enchantment that procs has a technique (`techniques.yml`) and so an animation. This is the production
checklist for the cinematic overhaul on branch `vfx/enchant-cinematics`. Pipeline: [`VFX_PIPELINE.md`](VFX_PIPELINE.md).

**Status**

* **Benchmark**: code choreography on the new pipeline, tuned over several rounds of frame-by-frame review in game.
  These five set the standard.
* **Built**: code choreography on the new pipeline, played in game and reviewed on contact sheets (one or two
  rounds of fixes). Complete and in use, but not tuned to the depth of the benchmarks; see "Known weak spots".

Nothing is left on the old data-driven particle sequences: all 43 techniques have a maker in
`TechniqueFx.MAKERS`. (`fx-sequences.yml` and the `sequence:` keys in `techniques.yml` are still there as a fallback
for a technique without a maker; they are no longer reached.)

**Intensity** follows how often the enchant fires: *everyday* (under a second and a half, no obstruction),
*uncommon* (1–3 s, a model or a distinct shape), *rare* (3–6 s, large), *ultimate* (5–9 s, cinematic).
Probabilities, rewards and enchant IDs are untouched; an animation never pays anything.

**Passive enchants have no activation and so no animation**: Momentum (pickaxe, hoe), Still Water, Demolition
Expert, Green Thumb, Bountiful, Lure, Rune Attunement, Rare Bait. They change numbers continuously; there is no
moment to show, and inventing one would mean adding gameplay events.

Code: `technique/bukkit/fx/` — one class per benchmark, `PickaxeFx`, `HoeFx`, `RodFx`, `PropFx` for the rest.

## Pickaxe

| Technique (enchant id) | Fires | Intensity | Animation | Status |
|---|---|---|---|---|
| Qi Gathering (`token_greed`) | 5–15 % | everyday | Glint on the block, three motes arc into the cultivator, one pentatonic note per block | **Benchmark** |
| Thunder Palm (`explosive`) | 1–3 % | uncommon | A spectral palm print slams down with bolts and debris, ring the size of the blast | Built |
| Prospector (`wisdom_sprout`) | 2–8 % | everyday | Soul shards pop out, hover-spin, dart into the cultivator | Built |
| Key Finder (`pickaxe_common_keys`) | 0.1–0.5 % | uncommon | A key rises turning in a gold ring, flies to the cultivator | Built |
| Golden Lotus (`jackpot`) | 0.02–0.05 % | rare | A rigged bud rises turning, three whorls of petals unfold, light is drawn into the heart, a held beat, a golden wave, the petals let go (5.5 s) | Built |
| Jade Finder (`credit_finder`) | to 0.01 % | rare | The ground cracks with jade light, a rigged crystal is driven up on a pillar, spins down to a hang, rings, shatters; the jade flies to the miner | Built |
| Wind Slash (`shockwave`) | 0.4–0.8 % | uncommon | Wind gathers, a leaning crescent flies the 24-block line with streaks and dust | Built |
| Overcharge (`overcharge`) | 0.2–0.4 % | uncommon | Lightning coils up around the cultivator from a seal at the feet | Built |
| Chain Reaction (`chain_reaction`) | 0.5–1 % | uncommon | Blasts hop outwards, each linked to the next, quickening | Built |
| Echo (`echo`) | on other procs | everyday | Three ripples and a ghost of the last ring | Built |
| Treasure Hunter (`treasure_hunter`) | 1–2 % | uncommon | A rigged lacquer cache bursts from the ground, lands with a squash, the lid flies open, pearls fountain out and go to the miner | Built |
| Phantom Step (`phantom_step`) | on moving | everyday | Afterimage streaks ahead of the feet | Built |
| Spirit Wolves (`spirit_wolves`) | 0.2–0.4 % | uncommon | A rigged spirit wolf steps out of a flash, howls, gallops once round the rock face leaving spirit fire, and strikes | Built |
| Heavenly Tribulation (`heavenly_storm`) | every 6 s | everyday | One bolt, a ring, a cracked print | Built |
| Thousand Sword Formation (`sword_formation`) | every 100 actions | rare | Sky array, a ring of modelled swords, staggered volley on curved paths, light-sword rain, great sword finale | **Benchmark** |
| Heaven's Judgment (`heavens_judgment`) | 0.01–0.02 % | ultimate | Three stacked wheels to three bells, six quickening bolts, light cascades down the wheels, a held beam | **Benchmark** |
| Void Devourer (`void_devourer`) | 0.1 % | ultimate | A singularity in a tilted accretion disc, blocks and light spiral in, heartbeat, collapse, a beat of silence, release | Built |
| Creation and Destruction (`creation_destruction`) | on yin-yang procs | uncommon | Two orbs chase round a taiji, merge, burst half white half violet | Built |
| Dragon's Descent (`abyssal_surge`) | charge of 100,000 | ultimate | Storm gate, a ~22-block rigged dragon emerges, coils, rears and dives; beam, shockwaves, debris, dissolution | **Benchmark** |

## Hoe

| Technique (enchant id) | Fires | Intensity | Animation | Status |
|---|---|---|---|---|
| Qi Seedling (`token_seedling`) | 5–12 % | everyday | A sprout pops from the crop and lets two motes go | Built |
| Sweep (`sweep`) | 2–4 % | everyday | A leaf-green crescent sweeps the row, leaves fly | Built |
| Spirit Touch (`spirit_touch`) | every 25th | everyday | A perfect ring, a star, one rising petal | Built |
| Spirit Bond (`hoe_common_keys`) | 0.25–0.5 % | uncommon | Two orbs rise in a double helix and join in a ring | Built |
| Fertilizer (`fertilizer`) | 0.3–0.6 % | uncommon | A wave of sprouts springs up in a widening circle | Built |
| Verdant Pulse (`credit_seed`) | 1–2 % | uncommon | Three heartbeat pulses from a leaf seal | Built |
| Blood Moon (`harvest_moon`) | on charge | rare | A blood moon rises behind the field in a glory of rays, a crimson wave and a ring of flames at its height | Built |
| Golden Harvest (`golden_harvest`) | 0.02–0.05 % | rare | A giant golden ear grows in three pushes, drinks light, bursts into a fountain and a rain of grain | Built |
| Seed Pouch (`seed_pouch`) | 1–2 % | uncommon | A star cracks open, a ring, seeds rise | Built |
| Eternal Blossom (`eternal_blossom`) | 0.3–0.5 % | uncommon | A blossom opens on the ground in two layers, petals drift up | Built |
| Combine Harvester (`combine_harvester`) | 0.2–0.4 % | uncommon | Golden crescents wheel out across the field | Built |
| Phoenix Rebirth (`phoenix_rebirth`) | 5–10 % of ended effects | rare | Ashes, eruption, a rigged phoenix rises turning, throws its wings open, blesses the field with one downstroke, departs | **Benchmark** |
| Harvest Festival (`demeters_gift`) | on charge | ultimate | A great seal, eighteen sky lanterns rise, nine rockets and a three-rocket finale overhead, gold drifts down | Built |

## Fishing rod

Everything stands on the water surface where the line went in (`RodFx.surface`).

| Technique (enchant id) | Fires | Intensity | Animation | Status |
|---|---|---|---|---|
| Spirit Pearl Greed (`ruby_greed`) | 5–15 % | everyday | Three pearls hop out of the water and skip to the angler | Built |
| Double Hook (`double_hook`) | 5–10 % | everyday | Two fish leap at once and cross in the air | Built |
| Moonlit Ripple (`moon_tide`) | every 20th | everyday | A small moon over the bobber, a thread of light, three slow ripples | Built |
| Feeding Frenzy (`feeding_frenzy`) | 1–2 % | uncommon | Six fish leap one after another round a ring, quickening | Built |
| Spirit Catalyst (`credit_pearl`) | 0.5–1 % | uncommon | Three spirits circle in, braid upwards, fuse; the pearl goes to the angler | Built |
| Net Cast (`net_cast`) | 1–2 % | uncommon | A net of light spins open, slaps down, is hauled in closing | Built |
| Riverbed Cache (`sunken_chest`) | 1–2 % | uncommon | A rigged drowned chest breaks the surface streaming water, rocks, opens on a hoard of Qi, sinks | Built |
| Jade Fortune (`jade_fortune`) | 1–2 % | uncommon | A jade coin stands up spinning on its edge, slows to show its face, rings, shatters | Built |
| Fox Spirit Charm (`siren_song`) | 3.3–5 % | uncommon | A fox spirit sits on the water, three charm waves and petals, gone | Built |
| Dragon Gate Carp (`pirates_booty`) | 0.05–0.1 % | rare | The Dragon Gate rises from the pond, a carp leaps into it, a golden dragon climbs out over the roof in a spiral and bursts in gold | Built |
| Call of the River Dragon (`leviathans_call`) | on charge | ultimate | Rings close on a great seal, the water bulges; a ~28-block azure dragon bursts out on a crowned column, spirals up, roars at the top (rain begins), dives back; a splash as tall as the trees | Built |

## Known weak spots (in rough order of value)

* **Sound.** Almost everything is layered vanilla sounds. Four original sounds are synthesised by
  `art/vfx/sounds.py` and used in the set pieces: `vfx.sound.howl` (Spirit Wolves), `vfx.sound.roar` (Dragon's
  Descent at the gate, River Dragon at the top), `vfx.sound.blade` (the sword ring locking), `vfx.sound.impact`
  (dragon, great sword and river dragon impacts). **They were checked by spectrogram only and have never been
  listened to.** Judge them in game; to drop one, blank its `sound:` value in `assets.yml` and the vanilla sound it
  replaced plays again. A phoenix cry, a void collapse and a water surge would be the next candidates.
* **Golden dragon (Dragon Gate Carp)** reads bronze rather than gold. The client darkens flank and belly faces
  of every display, and darkened yellow is brown. A warmer palette and rolling its back outward
  (`Serpent.backOutward`, also used by the river dragon) helped; it is still the least convincing of the three
  dragons. Next thing to try: a
  body built from lit planes (scales as bright "up" quads) instead of boxes.
* **Phantom Step** was moved ahead of the feet after it proved invisible in first person; not re-captured since.
* **Fox, fish, koi, moon, gate** are painted sprites, not rigs. They read well at their size and duration; a rigged
  fox or carp would be the next step up.
* **Everyday effects** were checked from a standing first-person pose three blocks from the target (nothing
  blocks the view; particles are no longer sent into the viewer's own face). Still owed: playing them at real
  proc rates while mining, farming and fishing, for repetition and sound fatigue.
* **Mastery stages** (0–3 scale the set pieces up) were only viewed at stage 0.

## Viewer settings, budgets, cleanup

* Per player, stored in the profile (`fx_prefs`, kept across seasons): quality for their own techniques and for
  other players' (Cinematic / Standard / Minimal / Off), reduced flash, sound volume. `/fx`, `/fx quality`,
  `/fx own`, `/fx others`, `/fx flash`, `/fx volume`.
* Each viewer is sent the effect at their own quality; beyond `detail-distance` one level lower; beyond
  `view-distance` not at all (ultimates further). Budgets: effects server-wide and per player, display entities
  (low-priority effects stop at 60 %), particles per tick, a load cap that lowers quality when fx time per tick
  rises. See the header of `FxDriver`.
* Repeated procs: `TechniqueThrottle` plays one animation per action (the most important technique that fired),
  honours each technique's `cooldown-ticks` and a per-player gap that ultimates ignore. When a player's budget
  (three effects) or the server's is full, a more important effect replaces the least important one running
  instead of being dropped (`FxRuntime.makeRoom`). None of this touches rewards: they are paid before any of it
  runs.
* Cleanup: effects of a player who quits are cancelled, a world unload cancels its effects, plugin shutdown removes
  everything, and tagged orphan entities are swept on start and on chunk load.

## Measured on the dev server (2026-12-16, one client, Paper 1.21.11)

| Check | How | Result |
|---|---|---|
| 40 techniques at once, 16-block spread | `py dev/fx_stress.py 40 16` | 598 of 900 display entities at the peak, none refused; fx time 4–7 ms per tick for two seconds (the load cap dropped new effects to Minimal, then Standard, as designed); server tick at most 9.1 ms; all gone after 9 s |
| Other players' effects off | `/fx others off`, storm of 20 | none played |
| Priority in a player's budget | wind slash, wolves, sword formation, then Dragon's Descent | the dragon played; the wolves (least important) made room |
| Caster quits during an ultimate | `kick` two seconds in | no effect, no counted entity, no display entity left |
| Server stops during an ultimate | `stop` three seconds in, restart | no warning on disable, no display entity after the restart, orphan sweep found nothing |
| Quality tiers | `fx_batch` at Minimal for all 43 techniques, at Standard for eight set pieces | every technique keeps its main shape at Minimal (Prospector and Qi Seedling showed only dust and were fixed: one shard, the sprout); Standard adds debris, embers, secondary rings |
| Mastery stage 3 | Dragon's Descent, Sword Formation, Golden Lotus, Phoenix Rebirth, River Dragon | all play complete at the larger scale |
| First person | standing three blocks from the target, ten everyday effects | nothing blocks the view; near-camera particle blobs removed |
| Real gameplay path | `py dev/devenv.py e2e loop` (mining, farming and fishing through the reward engine, enchants at max level) | 27 of 27 steps pass; 20 animations started by real procs, all finished, none failed; no fx error in the server log |
| In the real mine | Dragon's Descent, Sword Formation, Heaven's Judgment, Void Devourer against the mine and its mountains | all read clearly against the scenery |
| In the field, farmer's eye height | all 10 hoe techniques of their own plus Blood Moon and Phoenix Rebirth, standing in full-grown wheat | were buried in the crops; now stand on the crop tops and face the farmer |
| On the lake, a real line | `agdev cast` from the shore, 75 s of real catches (bobber 12 blocks out), 34 animations | 715 pieces, none below the water's surface; all centred on the bobber (the River Dragon's rain spreads wider) |

Not exercised: a world unloading under a playing effect (the handler cancels that world's effects; the dev server
has one world), real multi-client load, and client frame rate, which was only watched, not measured.

## Continuation point

1. Standard-tier sheets for the techniques outside the eight that were checked (Minimal is done for all).
2. Play the everyday effects at real proc rates while mining, farming and fishing; load test with bots
   (`dev/devenv.py bots <n>`, `e2e load`) while watching `/fx stats` and the client's frame rate.
3. Sound pass (see above).
4. Then per-technique polish, rare and ultimate first, with `dev/fx_review.py <name> "<showroom command>"` for the
   full frame sheet and video of one effect.
