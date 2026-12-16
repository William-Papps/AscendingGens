# Heavenly Tribulation: the breakthrough ceremonies

What a player sees when they enter a new cultivation realm. This is presentation only: which prestige opens which realm
(`realms.yml`), the Tribulation Blessing, the witness share and the Spirit Essence are the rules that were there before.

## What plays when

| Moment | What happens |
|---|---|
| New realm | The realm's ceremony (8 to 17 s). Title, chat line, "✦ New:" lines and the announcement come at its reveal |
| New stage within a realm, by hand | One second of light at the feet (`Ceremonies.small`) |
| Ordinary prestige by hand | A small ring, at most every 3 s |
| Auto prestige | Nothing extra, unless it enters a new realm |

A bulk prestige that passes several realms plays only the highest one.

## The sequences

| Realm | Sequence | Identity | Character |
|---|---|---|---|
| Qi Awakening | `FirstBreath` (9.5 s) | Calm, daylight. Ground ripples like water, qi drifts into a closed lotus, it opens, two cranes rise round a column of light | 气 breath |
| Foundation Establishment | `HeavensSeal` (13 s) | Weight and earth. Eight inscribed pillars are driven up, lightning wakes them, chains close the ring, heaven's jade seal falls, leaves its print and shatters into light | 基 foundation |
| Core Formation | `GoldenPill` (16.5 s) | Fire and pressure. A burning wheel of three counter-turning rings, a sun beating in its hub, waves of violet lightning, the storm as a dragon that dives into the core, a held breath, the nova | 丹 elixir |
| Nascent Soul and above | `RisingRealm` | **Interim.** Formation, storm, one wave per `waves`, column of light, in the realm's colour | 婴 灵 仙 天 神 |
| any, short version | `Flourish` (3.3 s) | The character is written, one ring | the realm's |

Every realm shares one signature: **ink spreads in the air, heaven writes the realm's character in it stroke by stroke,
and the character flies into the cultivator. Only then is the realm named** (the reveal, `Stagecraft.glyphLands`): the title
has the same place on the screen and would cover the character.

Every sequence has three acts: anticipation (energy gathers), breakthrough (the trial and its strike), resolution (the new
realm is revealed and celebrated).

### Ideas for the five interim realms

| Realm | Motif |
|---|---|
| Nascent Soul 婴 | A giant seated figure of light opens its eyes behind the cultivator |
| Spirit Ascension 灵 | A river of spirits, cranes and a phoenix (the rig exists) leads up into the sky |
| Immortal 仙 | The heavenly gate: cloud stairs, two towers, doors that open onto gold |
| Celestial Sovereign 天 | Night; stars come out, are joined into constellations and turn around one point |
| Divinity 神 | An eclipse; nine dragons carry the sun |

## How it is built

```
Leveling.prestige → Realms.onPrestige → Tribulations.breakthrough   (rules: blessing, essence, witnesses)
                                          └ Ceremonies.begin         (who sees it, when it stops, dusk, reveal)
                                              ├ Scene.plan           (StagePlanner: where there is room)
                                              ├ Sequences.of(realm)  (which choreography)
                                              ├ Sequence.compose → Score → Choreography
                                              └ FxDriver.play(…, Audience)
```

All in `com.ascendinggens.tribulation`:

* `Score`: a timeline in absolute ticks with three acts and a reveal beat. Pure, unit tested.
* `Scene`: the stage. `at(forward, up, right)` is measured from where the cultivator stood, `stage(…)` from the ground
  under the set piece, `body()` is where they are now.
* `StagePlanner`: picks the direction. It keeps the way the player looks unless something blocks the view, then turns as
  little as needed. In a shaft the set piece comes close. Pure, unit tested.
* `Stagecraft`: the shared parts (rings, shockwaves, columns, mist, storm, bolts, arcs, inflow, handwriting, aura, props).
* `Ceremonies`: one per player, audience, dusk, early end, the small effects.
* `fx/bukkit/Light`: one piece of light with curves for size, opacity, movement and colour.

### Adding a realm

1. Write `class X implements Sequence`: `distance()`, `height()`, optionally `dusk()` (the tick the sky starts to darken), `compose(scene)`.
2. Register it in `Sequences.BY_ID` and `BY_REALM`.
3. `SequencesTest` checks that it composes, that the name does not come before the strike, and that it is under 18 s.
4. Look at it: `/showroom tribulation play <realm>` and `spectate <realm>`, then film it (below).

### Rules learned from filming

* **Draw order.** The client sorts translucent quads by the distance of their *centre* and they hide what is drawn later
  behind them. Where two big lights overlap, the one behind must also have the more distant centre: lightning and columns
  stand 2 to 3 blocks behind the wheel, the storm's centre is well beyond the set piece.
* Light at less than 5% is not drawn (shader): it could not be seen, but it would cut holes in clouds and in lights behind.
* A sky column goes behind *everything* (`GoldenPill`: 9 blocks), lightning in front of it.
* Flat lights need at least 0.05 blocks between them.
* `Serpent` paths are world coordinates, everything else is relative to its anchor.
* Bright art on a bright sky is invisible. Ink behind the character and dusk solve that.
* Keep the cone around the crosshair clear near the player. Set pieces stand 12 to 18 blocks ahead.

## The glow shader

`resourcepack/pack/objcubed_75/assets/minecraft/shaders/core/rendertype_item_entity_translucent_cull.{vsh,fsh}` is
vanilla 1.21.11 plus *light texels*. A texel whose alpha is 16k − 3 is drawn unshaded at opacity k/16 and takes the item's
tint (custom model data colour 0) as colour times opacity. So one texture serves every colour, and things really fade.
Other texels draw as in vanilla. Only pack format 75 loads the override; other versions show the sprites as ordinary lit
items.

## Art

Everything is original and generated: `art/vfx/light.py` (painting with light), `calligraphy.py` (brush strokes authored by
hand), `tribulation.py` (sprites), `tribulation_models.py` (seal, pillar, shards, crane, petal). Build with
`py art/vfx/build.py`, then `py resourcepack/zip-pack.py`. IDs: `vfx.trib.*`, `vfx.rig.trib_*`, `vfx.rig.dragon_storm.*` in
`assets.yml` and `ASSET_SPECIFICATION.md`.

## What it never does

* Move the player, turn their camera, stop their mining, hurt them, give potion effects or block their clicks. Everything
  is a display entity.
* Change the world's time or weather. Dusk is `setPlayerTime` for the cultivator alone and is always reset.
* Delay or change rewards by what is shown. With ceremonies off, the blessing comes after 3 s.

It ends early, with full cleanup and the reveal still delivered, when the player quits, dies, changes world, walks more
than `leash` blocks away, or breaks through again.

Where there is no room (a cave, a shaft, a low room: less than 30% of the view is free) the short version plays at arm's
length instead.

## Settings

Players: `/fx breakthrough full|short|off`, plus the general `/fx own|others <quality>`, `/fx flash off`, `/fx volume`.

Server, `tribulations.yml` → `presentation`: `enabled`, `density`, `dark-sky`, `leash`, `spectators.radius`,
`spectators.quality`, `small.stage-up`, `small.prestige`, `sequences` (another sequence for a realm).

Bystanders see a ceremony at reduced quality within `spectators.radius`, never during their own, and only one at a time.

## Preview and filming

```
/showroom tribulation play <realm> [full|short]     your own
/showroom tribulation spectate <realm>              as a bystander sees it
/showroom tribulation small <realm> [stage|prestige]
/showroom tribulation stop                          cut short: tests the cleanup
/showroom realm breakthrough all                    every realm in a row
```

`. dev/tribenv.sh`, then `py dev/vfx_cycle.py [--art]` builds and restarts an isolated server and client, and
`py dev/fx_review.py <name> "showroom tribulation play <realm>" --cam 600.5 102 36.5 180 -14 --ticks 330 --every 4` films
it frame by frame into `run/review/<name>/`.

`/tick freeze` (which the filming tool uses) stops the effects but not the Bukkit scheduler, so in a film the blessing's
chat line comes too early. In real time it comes 1.5 s after the reveal.

## State on 2026-12-16

Checked in a real 1.21.11 client on an isolated server, unless it says otherwise:

| Check | Result |
|---|---|
| `gradlew build` | 179 tests pass |
| Three authored sequences, the interim one, the short one, the small lights | filmed in the mine; also farm (Qi), lake (Core), a closed 9 × 6 × 9 room (short version) |
| A real prestige into a realm | title, chat and announcement once, at the reveal; blessing 1.5 s later |
| Broken off by walking away (teleport), world change, quitting, a second breakthrough | nothing left behind; the announcement still comes once, when quitting too |
| Death | in the code, not seen: `/kill` did nothing on the test server |
| Lowest quality with flashes off | same story, fewer pieces |
| Bystander | sees it at reduced quality, keeps their own sky |
| 12 bots entering Core Formation together | entity cap reached (900; 41 small pieces skipped), effects 7 ms per tick at the peak, server tick about 14 ms, all cleaned up |
| One ceremony alone | at most 169 entities |
| `devenv.py e2e loop` (mining, farming, fishing, generators, prestige, realms, saving) | 28 of 28 steps pass, no exceptions in the log |

**Not checked:** nobody has listened to the sound mix, only the timing is known to be right. No client below 1.21.11 and no
Bedrock client was tried. Frame rate on a weak computer was not measured.

**Known limits.** Nascent Soul and above share one interim sequence. Where two lights overlap from an unusual angle (a
bystander behind the set piece), one can cut a hole in the other. A player who looks away during the ceremony misses part
of it: the stage does not follow the camera.

## Merging

Dry-run merges on 2026-12-16: no conflicts with `visual-overhaul` or `main`. The merge with `feature/story-ui` was also done
once for real in a throwaway checkout by the rules below: it built, all tests passed, and its realm notification (emblem and
name on the crosshair) was looked at in the game together with the ceremonies.

| Branch | What to do |
|---|---|
| `feature/story-ui`, `feature/sect-wars`, `feature/arc-trials` | This branch carries an early copy of the shared story UI contract (commit be4cdc2f). The final one is in `feature/story-ui` (its `STORY_UI_HANDOVER.md`). In `present/`, `storyui/`, `STORY_UI_API.md`, `ui-palette.yml` and `StageQueueTest` take **their** version. In `Leveling` keep their `restackBar` and `hidesPrestigeBar`. The calls used here (`StoryUi.breakthrough`, `Presentation.hold/release`, `Priority.TRIBULATION`) exist there |
| `feature/arc-trials` | `FxPrefs`, `FxCommand`: both add a setting; keep both |
| `feature/chronicle-engine`, `feature/shattered-heaven-story` | `Realms`: keep this branch's version and add their two events. `PrestigeChange` goes at the top of `onPrestige`. `RealmBreakthrough` goes in `breakthrough`, with `Math.max(90, ticks + 90)` as its length, `ticks` being what `tribulations().breakthrough(...)` returns. `trialTicks` is no longer needed |

After merging: `py resourcepack/zip-pack.py` (the zip and its SHA-1 are not committed here, so without it players see no
ceremony art), then `gradlew build`.

A server that already has its own `tribulations.yml` needs no change: the new `presentation` section has defaults in the
code. `waves.ticks-between` is no longer read. The old `BreakthroughFx` is gone.

Shared files touched: `Leveling` (the prestige title and sound are left out when a ceremony plays), `Realms`,
`RealmShowroom`, `FxDriver`, `FxPrefs`, `FxCommand`, `Actor`, `SpiritDragon` (now public), `assets.yml`,
`ASSET_SPECIFICATION.md`, `art/vfx/kit.py`, `art/vfx/build.py`, and the pack's item shader.
