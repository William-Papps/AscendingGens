# World replacement (resume here)

Assignment: replace the whole physical map with a professional cultivation world, **without changing gameplay**.
Status (2026-12-16, mine and farm reshaped on the owner's request, see "Round 3"): **all five islands built,
and installed on the dev server `run/server` on 2026-12-16 with the owner's approval** (world, plugin jar, `/abyss
fixzones`). The server as it was, old world included: `run/world-archive/2026-12-16-server-before-round3/` (local, a
verified full copy). To go back: stop the server and put `spawn/region`, `spawn/poi`, the plugin jar and
`plugins/AscendingGens/gameplay.yml` back from it, or the whole folder (that also rolls back player progress). No
public server has the new world.

## Rules that protect gameplay

* Only world files, `worldforge/`, `dev/worldlab*` and (later, if unavoidable) location/region config change. No
  plugin logic, rewards, prices or progression.
* **Every functional coordinate stays where it is**, so the new world is a drop-in replacement and
  `SpawnBuilder.applyLayout()` / `repairIfNeeded()` keep working. The constants (from `SpawnBuilder`, `AfkZone`):

| Thing | Where |
|---|---|
| Walking surface | blocks at y=100, players stand at y=101 |
| Spawn | (0.5, 101, 0.5) yaw 0 (looks +z) |
| Portal / pads | portal (0,30); mine pad (0,-60); farm pad (40,0); lake pad (-40,0) |
| Mine | centre (600,0); irregular ore basin `mine.PIT` (11,472 columns), y 86..100 of STONE, region box x 531..670, z -66..47; **bedrock at y=85** (`built()` checks (600,85,0)); warp (600.5, 48.5) yaw 180 |
| Farm | centre (-600,0); irregular field `farm.FIELD` (x -713..-489, z -110..112) on y=100 ground, crop layer y=101; region box x -716..-484, z -116..116; warp (-599.5, 6.5) yaw 180 |
| Lake | centre (0,-600), radius 50; region x -60..60, y 92..104, z -660..-540; plaza (0,-528); warp (0.5,-523.5) yaw 180; dock z -566..-535; egg podium (-5,101,-528) |
| NPCs (on the plain paving, feet at y=101; flat ground round them) | (605,46) (-595,3) (5,-528) (595,46) (595,51) |
| AFK pads | mining (600,63), anvil (607,63), warp (600.5,56.5); farming (-724,0), anvil (-724,-7), warp (-715.5,0.5); pad ±5, area ±10, keep ±12 clear |
| Containment | barrier ceiling y=200 and walls at ±170 around spawn; world border from the zone extents |

* Recovery copy of the old world, plugin data and the island world: `run/world-archive/2026-12-14-pre-replacement/`
  (local, not in git).

## Method (what replaced the old "build_temple()" approach)

* **worldforge/** writes Anvil region files offline (`wf/anvil.py`, block states validated against the 1.21.11 data
  report, neighbour states resolved in `wf/connect.py`). A whole island builds in about 8 seconds.
* Buildings are designed like buildings: dimensions, column grid, storey heights and the **roof cross-section as a
  drawn profile** are written at the top of each file (`builds/hall.py`), and `wf/roof.py` turns a profile into a
  hip, hip-and-gable, gable, tent or ring roof with corner lift, ribs, soffit, hips, ridge and gable walls.
* Terrain is composed from named landforms (`builds/spawn.py`: a peak list, flats, pools, falls), then
  `wf/terrain.py` breaks mountains into pillar bundles (Voronoi cells), paints rock by tone (strata, patches,
  streaks, joints, moss), cuts strata grooves and hangs vines.
* **The judge is the real client.** `dev/worldlab.py` runs an isolated Paper server with no gameplay plugin
  (ports 25590/25591) and takes contact sheets at chosen poses.

```
py dev/worldlab.py server            # once, in the background (setup: py dev/worldlab.py setup)
py dev/worldlab.py client            # restarts only the isolated dev client, joins the lab
py dev/worldlab.py unload bench
py worldforge/builds/spawn.py --world
py dev/worldlab.py load bench
py dev/worldlab.py views sp5 bench "arrival 0.5 102.6 0.5 0 -8" "peaks -100.5 150 60.5 -60 0"
```

Read `run/shots/<prefix>_sheet.jpg` (never the raw 2560×1440 shots). Research: `research/TOOLS.md`,
`research/TECHNIQUES.md`; reference images: `docs/references/world/` (local, see `REFERENCES.md`).

## Masterplan

Five floating sect islands in a cross (the Kaminari layout the owner pointed at), each with one landmark, at the
existing zone centres; warps stay teleports. Server view distance is 10 chunks, so every island carries its own
foreground, middle ground and background within about 160 blocks of where players stand.

| Island | File | Landmark and composition | Review rounds |
|---|---|---|---|
| Spawn (0,0) | `builds/spawn.py`, `hall.py` | walled precinct: gateway, bell and drum towers, pad pavilions, moon gates, two side halls, Hall of Ascension (three storeys, interior) on a marble podium; pillar peaks and two falls behind | 11 |
| Mine (600,0) | `builds/mine.py` | an irregular five-lobed ore basin with a kerb and walk that follow it, rock ledges behind the north lobes; grand stair, two terraces, seven-tier pagoda, two falls, side halls on east and west terraces, spirit crystals, the Crystal Circle (AFK) | 3 |
| Farm (-600,0) | `builds/farm.py` | irregular field in massive patches between winding paths, hedge, canal with four bridges, promenade, five rice terraces, round triple-eaved Hall of Abundant Harvest, the Harvest Pavilion (AFK) in a terrace amphitheatre | 3 |
| Lake (0,-600) | `builds/lake.py` | irregular shore, dock, pagoda on an islet, three-arched bridge, Waterside Hall between two falls | 1 |
| Treasure (0,600) | `builds/treasure.py` | replaces the closed Christmas cabin of the cosmetic case (`/case`): the case on a formation dais under a double-eaved pavilion on a round terrace; the arriving player looks through the pavilion at a fall and its pool on the same axis | 1 |
| Domains (each its own world) | `builds/domain.py` + `com.ascendinggens.domain.DomainScenery` | the plot as the inner court of a mountain terrace: promenade and balustrade round it, a massif with a fall to the north, a pagoda north-east, a pavilion west, a gate and stair south. See "Personal Domains" below | 2 |

Containment: invisible barrier walls two blocks inside every island rim and the old barrier ceiling at y=200
(`kit.contain`), because a floating island can be walked off.

## Checks and integration test (2026-12-15)

**Offline, before any server sees the world: `py worldforge/builds/check.py`** (must print `ALL CHECKS PASS`):

* the blocks the game depends on: free standing room on the three warp pads, the portal and every warp; the mine
  marker and the whole stone body of the basin with air above, no plain stone elsewhere in its region box; flat ground under all five NPCs; both AFK pads
  (carpet, anvil); the farm (32,954 crop blocks in the field, no crop-type block elsewhere in the farm region); the
  lake (7,451 surface blocks at y=100 in the pond region, nothing above), the dock, the case block;
* containment: a flood fill of everything a player can walk, jump, fall, swim or climb to from each warp never
  leaves an island. It found a real gap on the spawn island (a stream cut through the rim); the barrier ring is
  now measured on the finished blocks and is waterlogged where it crosses water.

**In the integration copy.** `py dev/sectserver.py setup` copies `run/server` to `run/server-sect` (ports
25582/25583) and replaces only `spawn/region` and `spawn/poi`; entities (NPCs, labels, holograms, the egg), player
data, plugin data and configs are copies of the originals. With the unchanged plugin jar:

* Startup: no errors; `repairIfNeeded` changed nothing; neither `SpawnBuilder` nor `CaseBuilder` rebuilt anything.
* `e2e loop`: all 28 steps pass (mining 60 blocks, farming 40 crops, fishing, generators, prestige, runes,
  companions, persistence). Note for the baseline: on the untouched `run/server` the step "generators: walk over
  the drops and /sell" currently fails, and it failed the same way in the copy, because **the test player's
  inventory is full (36 of 36 slots)** from earlier test runs, so drops cannot be picked up. After removing three
  junk stacks from the copy's test player it passes. Nothing in the game is wrong; the dev server's test player
  just needs its inventory emptied.
* `e2e verify` after a relog: pass. `e2e multi` with 9 bots: 11 of 11. `e2e load 60 8` (9 players mining):
  3.1 ms per tick on average, 5.6 ms worst, 20 TPS. `e2e crashprep`, hard kill, restart, `e2e crashcheck`: pass, no
  chunk errors. `agdev menucrawl`: `PROBLEMS 0`.
* Walked onto each warp pad and into the Domain portal with the real client: mine, farm, lake and Domain all
  arrive at their warps. `/case` arrives in front of the case; the plugin shows its 3D chest and hologram on the
  dais (`docs/visual-review/world-v2/integration-case.jpg`).
* Screenshots with the plugin (`integration-with-plugin.jpg`): NPCs on their pedestals, zone labels, AFK holograms
  and anvil, the Dragon Egg on its podium, per-player ore and crop views.
* Not tested: long-run fluid stability over days, more than 9 concurrent players, a season reset in the copy.

## Personal Domains (2026-12-15, owner approved changing the island generator)

A Domain is its own void world with a flat 80 x 80 plot (5 x 5 chunks, top at y=100) and a personal world border
on the plot's edge. Players build inside and only look at what is outside. So the sanctuary is **scenery outside
the plot only**; the plot, its layers, the build limits, generator placement, the collector and the border are
exactly as before (`buildChunk`, `canBuild`, `updateBorder` are unchanged).

* `py worldforge/builds/domain.py --ship` writes the scenery (13 x 13 chunks without the plot's 25) as four region
  files into `src/main/resources/domain-scenery/` (0.7 MB in the jar). `--world` writes a lab preview with a
  stand-in plot (`bench_domain`).
* `DomainScenery.install` lays those files under a Domain world **just before the world is loaded**
  (`IslandManager.loadWorld`): a new Domain gets copies; an existing Domain's region files are merged, and in the
  merge every chunk of the plot is carried over byte for byte (unit-tested). The originals stay beside them as
  `r.X.Z.mca.pre-scenery`. A failure leaves the Domain as it was and is retried at the next load. Each Domain
  records `scenery: 1` in its file; raising `DomainScenery.VERSION` re-lays a changed scenery.
* Only the standard plot gets it (5 chunks, height 100, corner at -32,-32); Domains moved from the old shared
  world and any other plot size stay plain. `plot.scenery: false` in `islands.yml` turns it off. Cost: about
  0.7 MB of disk per Domain and no tick time.
* The world border is drawn over everything beyond it, and vanilla's bright hatching lay across the whole view.
  The pack now carries a faint `textures/misc/forcefield.png` (one file; delete it to get vanilla back). Players
  without the pack see the vanilla hatching as they always did.
* Tested in the integration copy with the new jar: the existing test Domain got its scenery with its generators
  and collector in place; a newly created Domain has the plot block for block as before; `e2e loop` 28/28,
  `e2e multi` 11/11, `e2e load` 3.6 ms per tick; no errors in the log. **The new jar is only in
  `run/server-sect`; `run/server` still has the old one.**
* Not done: nothing under the plot (it still floats on its four layers, which cannot be seen from the plot), and
  the scenery is the same for every Domain.

## Review (honest state)

Works: the arrival views of all five islands are composed (landmark on the axis, framed, with peaks and falls
behind); the Hall of Ascension; the mine's pagoda and terraces; the round harvest hall; the lake with its islet.
Still weak: small roofs (pad pavilions, gateway) are coarse close up; blossom crowns are flat from above; the stone
bridge is heavy; tower bases are plain; the spawn precinct now has paths, hedged beds and lotus ponds, but the other islands' gardens are thin; mine,
farm, lake and treasure have had one or two review rounds against the spawn's twelve; no interiors outside the main hall; the island rims and undersides
have not been reviewed from other islands (they are too far apart to be seen at view distance 10).

## Next steps

1. Owner review of the copy (`py dev/sectserver.py server`, `py dev/sectserver.py join`), then more review rounds on
   the weak points above, island by island (lab loop per island: `py worldforge/builds/<island>.py --world` writes
   `run/worldlab/bench_<island>`; the spawn writes `bench`). After any change: `py worldforge/builds/check.py`.
2. Empty the dev test player's inventory on `run/server` so `e2e loop` is 28/28 there again (test state only).
3. Personal Domains are done (above); deploying the plugin jar to the live server lays the scenery under each
   Domain at its next load. Take a backup of the `island_*` world folders before the first start with the new jar.
4. Promotion, **only with the owner's approval**: stop the server, keep `spawn/region` and `spawn/poi` as the
   recovery copy, run `py worldforge/builds/check.py`, then `py worldforge/builds/world.py <server>/spawn`, start.
   Rolling back is putting the two folders back. Never run `/abyss buildspawn`, `buildafk` or `buildcase` on the
   new world: they would build the old structures into it.

## Round 3: the owner's changes (2026-12-16, ready for owner review)

Asked for: a bigger, differently outlined mine; a flat, huge but irregular farm; new selectors and stands; a normal
dragon egg; new AFK areas. Sheets: `docs/visual-review/world-v2/mine-round3.jpg`, `farm-round3.jpg`,
`stands-and-egg.jpg`.

* `wf/shape.py`: an outline drawn as a list of radii; `distance()` lets everything round a zone (kerb, walk, canal,
  terraces) follow it. Mine: 7,575 -> 11,472 ore columns. Farm: 28,088 -> 32,954 crops.
* Plugin: only `mine.base-block` (STONE) is ore now (`ActivityListener.mineable`, `MineViews`). Before, every block
  in the region box was, so the box had to be the pit. `SpawnBuilder.applyLayout` picks the basin's box in this world
  and the old square pit's in the old world. Rewards, prices and enchantments are unchanged.
* The five NPCs are mannequins with vanilla skins, dyed leather and vanilla tools; an old villager NPC is replaced
  where it stands when it loads. The Pet Egg is the vanilla dragon egg block (1.5 x) on a new altar (`PODIUM_VERSION`
  v2; the v1 podium is taken down automatically).
* AFK courts: any carpet, still 11 x 11, same anvils and warps; texts say "carpet" instead of "red carpet".
* `SpawnLabels`: labels from before the build stamps piled up (23 on the lake); only the newest on a spot is kept.
* Tests in the integration copy: `check.py` all pass; new suite `e2e zones` 28/28 (every corner of the mine and farm
  pays, scenery in the box doesn't break or pay, each NPC, the egg, both AFK carpets and anvils); `e2e loop` 28/28;
  `e2e verify` after a restart passes. Not rerun: `e2e multi`, `e2e load`.
* **After installing this world over another one, run `/abyss fixzones` once** (the mine's region box is larger).
* Never hard-kill a server on these worlds without checking the region files: one kill during a chunk save (12-16)
  damaged the copy, which was rebuilt with `sectserver.py world`.
* Later on 12-16 the owner asked for the selectors to stand on the ground with nothing round them: the five NPC
  stands are gone (`stands-and-egg.jpg` still shows them; now: `selectors-plain.jpg`) and `SelectorNpcs.standY`
  places every NPC on the lowest solid ground. After laying this world over one with stands, run `/abyss npcs`.
