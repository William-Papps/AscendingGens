# World replacement (resume here)

Assignment: replace the whole physical map with a professional cultivation world, **without changing gameplay**.
Status: **in progress, benchmark stage. Nothing is promoted: the gameplay dev server (`run/server`) still runs the
old world.** Promotion needs the owner's approval.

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
| Mine | centre (600,0); pit x 550..650, y 86..100, z -37..37 of STONE; **bedrock at y=85** (`built()` checks (600,85,0)); warp (600.5, 48.5) yaw 180 |
| Farm | centre (-600,0); round field radius 98 on y=100 ground, crop layer y=101; region box x -716..-484, z -116..116; warp (-599.5, 6.5) yaw 180 |
| Lake | centre (0,-600), radius 50; region x -60..60, y 92..104, z -660..-540; plaza (0,-528); warp (0.5,-523.5) yaw 180; dock z -566..-535; egg podium (-5,101,-528) |
| NPC pedestals | (605,46) (-595,3) (5,-528) (595,46) (595,51) |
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

Four floating sect islands in a cross (the Kaminari layout the owner pointed at), each with one landmark, at the
existing zone centres; warps stay teleports. Server view distance is 10 chunks, so every island must carry its own
foreground, middle ground and background within about 160 blocks of where players stand.

| Island | Landmark | State |
|---|---|---|
| Spawn (0,0) | Hall of Ascension, three storeys, on a marble podium, karst massif and two falls behind | benchmark, round 10 |
| Mine (600,0) | mountain sanctuary around the pit | not started |
| Farm (-600,0) | terraced gardens around the round field | not started |
| Lake (0,-600) | spirit lake, waterfront hall, bridges | not started |
| Domains | plugin-generated plots (`islands.yml`), needs a no-gameplay-change approach | not started |

## Benchmark review (round 10, `docs/visual-review/world-v2/`)

The spawn is now a walled sect precinct: gateway (paifang) with bell and drum towers inside it, the round arrival
court, pad pavilions on the cross axis ending in moon gates, two side halls, the forecourt, and the Hall of Ascension
(with a nave, dais and gilded screen inside) on its marble podium; behind it pillar peaks, two falls into pools seen
through the south moon gates, great lanterns over the court.
Works: arrival view, forecourt view of the hall, the peaks and falls, the aerial composition, the interior.
Still weak: small roofs (pavilion, paifang) are coarse close up; tower base is plain; blossom crowns are flat from
above; the lawn inside the precinct is empty between the buildings; no containment/barriers yet; the rim of the
island and the outer gardens have had no design pass.

## Next steps

1. Spawn polish: small roofs, precinct gardens, island rim, barriers.
2. Compare against the reference sheets again, fix the biggest gap, repeat.
3. Mine, farm and lake islands with the same kit (constants above), AFK pads, plazas.
4. Integration in a **copy** of the dev server: new region files, entities restored by the plugin
   (`abyss buildspawn` must not be run on it; check `repairIfNeeded`), then `e2e loop`, `e2e verify`, menucrawl,
   mining/farming/fishing/generator checks.
5. Owner review before any promotion.
