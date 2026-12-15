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
  block debris, props. Choreographies combine these; they do not talk to entities directly.
* **Budgets and viewers** (`WorldFx`, `FxDriver`, `FxRuntime`): per-viewer quality (Minimal / Standard / Cinematic),
  reduced-flash, entity and particle budgets, load-based quality cap, guaranteed cleanup and orphan sweep.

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
* Rigs: `dragon.py`, `swords.py`, `phoenix.py`.

## Client rendering facts this pipeline is built around

1. **Displays are shaded by face direction even at full brightness.** Up faces draw at 100 %, north/south ~74 %,
   east/west ~50 %, down 40 %; a quad's direction is the axis nearest its normal when the model is baked.
   * Upright sprites are modelled lying back 42° (they bake as "up") and squashed 32× in height; `WorldFx.sprite`
     stands them up with a Y scale (`WorldFx.STAND`). They stay at 100 % from every side.
   * Discs seen from below are mirrored in Y (`Vfx.sky`), which turns the shading over.
   * **Lit bones** (`RigBuilder.bone(lit=True)`, `Rig.Bone#lit`): feather, flame and cloth planes of a rig get the
     same treatment per bone. They are bright while the bone's up axis is within ~50° of world up, so wings fold by
     sweeping back and beats are clamped (see `PhoenixRebirthFx`).
   * Boxes keep the client's shading; rig textures are painted lighter to compensate.
2. **A billboard turns its whole transformation to the camera, translation included.** A translated billboard
   moves in each viewer's own axes. `Actor#carry` moves billboards by interpolated teleport instead;
   `WorldFx.sprite` does this automatically for every non-fixed billboard.
3. **`ItemDisplayTransform.FIXED`** with the models' `display.fixed` rotation makes model axes equal display axes.
4. **Item models are limited to −16..32 units**: big bones are stored shrunk and scaled back by the rig.
5. **No opacity on item displays**: fades are three dissolve texture frames; loops are `.mcmeta` animations.
6. `JOML getNormalizedRotation` on a scaled matrix gives a wrong quaternion; `Actor.decompose` handles
   rotation × scale and mirrored matrices itself.

## Isolated dev environment and review

Other sessions share the machine, so this branch has its own server, world, client and ports:

```
. dev/vfxenv.sh                    # ports 25586 / 25587 / 8767, test player VfxTester
py dev/vfx_cycle.py [--art]        # build, deploy, restart only this worktree's server and client
py dev/fx_review.py <name> "showroom technique play <id> <radius> <stage> <distance>" --cam x y z yaw pitch --ticks N --every K
```

`fx_review.py` freezes the server tick, steps it and captures a frame per step: `run/review/<name>/frame_NNN.png`,
a contact sheet, an MP4 and a GIF. Review the frames, not only that the effect runs. Never use `dev/rejoin.py`
here (it targets the default ports). The pack zip and its SHA-1 are build outputs and are not committed on this
branch.

## Adding an animation

1. Paint what is missing in `art/vfx/` (asset IDs are generated: `vfx.<dir>.<name>`), run the build.
2. Write `technique/bukkit/fx/<Name>Fx.java` with `create(TechniqueCast)`; register it in `TechniqueFx`.
3. `py dev/vfx_cycle.py --art`, capture with `fx_review.py`, critique, iterate.
4. Update `VFX_CATALOGUE.md`.
