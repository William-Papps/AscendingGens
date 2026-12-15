# Enchantment VFX pipeline

How the cinematic technique animations are made, played and reviewed. Branch `vfx/enchant-cinematics`.
The catalogue of animations and their status is [`VFX_CATALOGUE.md`](VFX_CATALOGUE.md).

## Decision: an in-house pipeline on vanilla display entities

Evaluated for Paper 1.21.11 / Java 21 / vanilla clients with a server resource pack:

| Tool | Verdict |
|---|---|
| BetterModel | Blockbench rigs on packet item displays; current releases need a newer Java than the server runs and bring their own pack generator and model lifecycle. Not adopted: it would be a second render system beside the asset registry. Its approach (one item display per bone, client interpolation) is what `Rig` / `RigInstance` do. |
| Photon, Effekseer | Modded-client / native renderers; nothing of theirs runs on a vanilla client. Used as method only: emitters over a timeline, layered rings, trails and flashes became the `Vfx` vocabulary. No source reused. |
| TimelineFX, ParticleLib, displaymotion | Small libraries around timelines, particle shapes and display interpolation; the existing `Choreography` / `FxRuntime` / `WorldFx` already cover them with budgets and cleanup. Not added. |
| Animated Java | Blockbench exporter to data packs. Not used at runtime; rigs are exported as `.bbmodel` (`art/vfx/models/`) so they open in Blockbench with their clips. |

Nothing external is bundled; all models, textures and choreographies are original. Sounds are layered vanilla sounds.

## Layers

* **Gameplay → presentation**: `Techniques.onAction` receives a proc and builds an immutable `TechniqueCast`
  (technique, caster, target, facing, magnitude, mastery stage). `TechniqueFx` maps a technique id to its
  choreography class; techniques without one fall back to their data-driven sequence in `fx-sequences.yml`.
  Nothing in `technique/bukkit/fx` pays, breaks or changes anything; an effect that is culled, over budget or
  disabled changes no outcome.
* **Choreography** (`fx/Choreography`): four stages (anticipation, manifestation, impact, aftermath), cues `at`
  a tick or `during` a span, each with a minimum quality.
* **Animation maths** (`fx/anim`): `Ease`, `Curve` (keyframes with easing), `Path3` (arc-length splines),
  `Frames` (orientation along a path).
* **Actors** (`fx/bukkit/Actor`): one display animated by a function of time, sampled every `step` ticks one step
  ahead so the client interpolates; removed at the end of its life. `Puppet` drives a whole rig the same way,
  `Serpent` lays a segmented rig along a path (the dragon).
* **Vocabulary** (`fx/bukkit/Vfx`): discs, sky discs, shockwaves, flashes, pillars, streaks, rising motes, embers,
  block debris, props; `flyTo` (a mote on a bowed path to a point, e.g. the caster), `pop`, `link` (a ribbon between
  two points), `fountain` (motes thrown up and out on ballistic arcs), `leap` (a card creature on an arc, nose along
  its path), `yaw`. Choreographies combine these; they do not talk to entities directly.
* **Shared creature helper**: `SpiritDragon.fly` lays any colour of the dragon rig along a path with the everyday
  poses (used by the River Dragon and the Dragon Gate Carp; Dragon's Descent has its own, richer setup).
* **Budgets and viewers** (`WorldFx`, `FxDriver`, `FxRuntime`): per-viewer quality (Minimal / Standard / Cinematic)
  separately for a player's own techniques and for everybody else's, reduced flash, sound volume (`FxPrefs`, stored in
  the profile, `/fx`); entity and particle budgets, load-based quality cap, guaranteed cleanup and orphan sweep.

## Art (`art/vfx/`, Python: numpy + Pillow)

`py art/vfx/build.py` paints every sprite and rig, writes the pack files under `assets/ascending/.../vfx/`, the
`vfx:` block of `assets.yml`, the VFX table in `ASSET_SPECIFICATION.md`, the rig data in
`src/main/resources/vfx/rigs/*.json` and previews in `build/vfx-preview/`. Then `py resourcepack/zip-pack.py`.

* `paint.py`: shapes painted as light fields and quantised into four-tone ramps; dissolve frames (`_f1.._f3`).
* `sprites.py`: the shared sprite library. Eleven colour families (jade, gold, azure, violet, fire, white, water,
  leaf, pink, blood, void), each with seal, shock ring, soft ring, flash star, burst, slash, orb, shard, pillar,
  bolt, ground streak, ribbon, crack decal and looping flame; plus formations, clouds, swords, feathers.
* `kit.py`: `Kit.sprite` (kinds flat / card / cross / pillar / tube) and `RigBuilder` (bones, boxes, rods, planes,
  clips, Blockbench export, software preview).
* `emblems.py`: sprites that belong to one idea (void hole and accretion disc, moons, lantern, golden ear, taiji,
  fish and koi, net, key, palm print, blossoms, lotus whorl, fox, Dragon Gate, jade coin, tide seal).
* Rigs: `dragon.py` (`set_palette` + `build(kit, name, purpose)` give the jade, azure and gold dragons from one
  model), `swords.py`, `phoenix.py`, `props.py` (lotus with lit petals, jade crystal, spirit cache in two liveries,
  spirit wolf).

### Sounds

`py art/vfx/sounds.py` synthesises the animation sounds (numpy, no samples; Vorbis through ffmpeg), adds their
events to the pack's `sounds.json` and their subtitles to `lang/en_us.json` without touching other entries, and
registers `vfx.sound.*` IDs in `assets.yml` and the specification. A choreography plays one with
`fx.sound("vfx.sound.roar", at, volume, pitch)`; each viewer's volume setting applies. Spectrograms for a sanity
check: `ffmpeg -i <ogg> -lavfi showspectrumpic=... out.png`. A spectrogram is not a listening test.

## Client rendering facts this pipeline is built around

1. **Displays are shaded by face direction even at full brightness.** Up faces draw at 100 %, north/south ~74 %,
   east/west ~50 %, down 40 %; a quad's direction is the axis nearest its normal when the model is baked.
   * Upright sprites are modelled lying back 42° (they bake as "up") and squashed 32× in height; `WorldFx.sprite`
     stands them up with a Y scale (`WorldFx.STAND`). They stay at 100 % from every side.
   * A card has a back (the mirror image, also lit as a floor), so a fixed card is seen from both sides. It is
     still a plane: **seen end on it is a line**. Anything that moves along the caster's line of sight (a fish
     leaping away from the angler) must come across the view instead, or be a billboard.
   * A card or billboard turned about its facing axis goes dark past ~50°; keep sways small. Turning about Y is free.
   * Discs seen from below are mirrored in Y (`Vfx.sky`), which turns the shading over.
   * **Lit bones** (`RigBuilder.bone(lit=True)`, `Rig.Bone#lit`): feather, flame and cloth planes of a rig get the
     same treatment per bone. They are bright while the bone's up axis is within ~50° of world up, so wings fold by
     sweeping back and beats are clamped (see `PhoenixRebirthFx`).
   * Boxes keep the client's shading; rig textures are painted lighter to compensate.
   * The shading follows the face's direction **in the model**, not in the world: a creature's back is drawn at
     100 % and its belly at 40 % however it is turned. One that flies overhead shows its dark belly unless it
     rolls; `Serpent.backOutward` turns the back away from the centre of its turns (the golden dragon coiling
     round the Dragon Gate).
2. **A billboard turns its whole transformation to the camera, translation included.** A translated billboard
   moves in each viewer's own axes. `Actor#carry` moves billboards by interpolated teleport instead;
   `WorldFx.sprite` does this automatically for every non-fixed billboard.
3. **`ItemDisplayTransform.FIXED`** with the models' `display.fixed` rotation makes model axes equal display axes.
4. **Item models are limited to −16..32 units**: big bones are stored shrunk and scaled back by the rig.
5. **No opacity on item displays**: fades are three dissolve texture frames; loops are `.mcmeta` animations.
   Looping sprites (the spirit flames, the fox) have **no** dissolve frames: `Vfx.dissolve` on one shows the
   missing-model cube. Shrink them away instead.
6. **A vanilla particle a block from the camera is a screen-sized blob.** `WorldFx.particle` does not send a
   particle to a viewer whose eyes are within 1.6 blocks of it (others still get it), so motes that fly to the
   cultivator can end in a burst at the chest without filling that player's screen.
7. `JOML getNormalizedRotation` on a scaled matrix gives a wrong quaternion; `Actor.decompose` handles
   rotation × scale and mirrored matrices itself.

### Where an effect stands

* Aim with `Vfx.ground(cast.target())`, never with the raw block: it returns the **water surface** over a lake, the
  **crop tops** in a field and the top of the solid block elsewhere.
* Fishing has no struck block: `Techniques.onAction` uses the **bobber** (`AutoFishing.hook`). The caster hears a far
  cast as if it were 8 blocks away (`WorldFx.ears`).
* Crops are one block deep and the farmer's eyes are only about 0.6 blocks above them. Anything lying flat is nearly
  edge-on: lean it towards the caster with `Vfx.dish`. Keep flat waves of everyday hoe techniques within
  `HoeFx.WAVE`; field-wide waves of set pieces run just below the crop tops.
* Upright pieces planted in a ring, or moving outwards, skip the caster's place with `Vfx.crosses`.
* Judge hoe effects in first person in the grown field (`--cam -594.5 101 -10.5 180 12`) and rod effects with
  `rcon "agdev cast VfxTester 75"` from `12 101 -548.5 180 2`, not on flat grass.

## Isolated dev environment and review

Other sessions share the machine, so this branch has its own server, world, client and ports:

```
. dev/vfxenv.sh                    # ports 25586 / 25587 / 8767, test player VfxTester
py dev/vfx_cycle.py [--art]        # build, deploy, restart only this worktree's server and client
py dev/fx_review.py <name> "showroom technique play <id> <radius> <stage> <distance>" --cam x y z yaw pitch --ticks N --every K
```

`fx_review.py` freezes the server tick, steps it and captures a frame per step: `run/review/<name>/frame_NNN.png`,
a contact sheet, an MP4 and a GIF (`--no-video` skips the last two). `py dev/fx_batch.py <name>
<id[:ticks[:distance[:radius[:stage]]]]>... [--cam ...] [--cols 8] [--zoom Z]` captures several techniques into one
sheet, a row each (`run/review/<name>.png`): the quick look at a whole batch, or at one quality tier after
`agdev sudo VfxTester fx quality minimal`. Rod techniques need water under the target: fill a pond in the test world
(`fill -20 -61 -38 20 -61 2 water`) and put the grass back afterwards. Review the frames, not only that the effect runs. Never use `dev/rejoin.py`
here (it targets the default ports). The pack zip and its SHA-1 are build outputs and are not committed on this
branch.

The isolated test world has the spawn, mine, farm and lake built (`abyss buildspawn confirm`, needed for
`py dev/devenv.py e2e loop`, which drives procs through the real reward path). Capture poses there: the mine
`--cam 600.5 102 36.5 180 -14` (targets 18-24 blocks ahead land on the ore field), the lake for rod techniques
around `0.5 101 -523.5` (water from z -540 southwards), the farm at `-599.5 101 6.5`. The old flat-grass poses
(`0.5 -58 -40.5`) only work in a fresh superflat world.

Load and cleanup: `py dev/fx_stress.py [count] [spread]` runs `showroom technique storm` (that many techniques at
once around a point ahead, played as other players' so the per-player budget does not hide the load), prints
`/fx stats` and the tick time every second, and fails unless no effect, no counted entity and no display entity is
left afterwards. `showroom technique storm 40` on its own is also the quickest look at many activations together.

## Adding an animation

1. Paint what is missing in `art/vfx/` (asset IDs are generated: `vfx.<dir>.<name>`), run the build.
2. Write `technique/bukkit/fx/<Name>Fx.java` with `create(TechniqueCast)`; register it in `TechniqueFx`.
3. `py dev/vfx_cycle.py --art`, capture with `fx_review.py`, critique, iterate.
   Things that have gone wrong more than once: a cue at a tick outside its stage (the builder throws and nothing
   plays), a puppet whose root bone's pivot is not at its feet (place it `pivot / 16 * scale` up), and vanilla
   `CLOUD` / `LAVA` particles close to the camera (they are huge and leave smoke; use sprites).
4. Update `VFX_CATALOGUE.md`.
