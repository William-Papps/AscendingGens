# Building and environment standards

Applies to spawn, mine, farm, lake, personal domains, AFK, rune hall, crates, leaderboards and the showroom. Tooling:
`SpawnBuilder.java` and its components (moving into reusable architecture and terrain helpers).

Sources studied (2026-12-14):

* Read: The Level Design Book (blockout, massing, composition) and the WorldEdit docs (index and brushes).
* Pages only, no transcripts: two Bilibili Chinese-architecture tutorials. Their chapter structure (foundation and
  columns → brackets and beams → rafters and tiles → flying eaves → ridge → roof ornament → walls) and the roof-type
  list they teach were usable.
* Not accessible: the minecraft.net mega-builds article (timed out) and the YouTube "Build School: Roofs" video (no
  content loaded). Where a rule below comes from general architectural knowledge rather than these sources, it says so.

## 1. Workflow (in this order, never decoration-first)

1. Fix the functional boundaries: mine and farm surfaces, fishing spots, pads, NPCs, routes. They are never changed.
2. Composition plan: one dominant landmark per area, a secondary cluster, and background scenery. Mark sightlines from
   the arrival point.
3. Blockout the large masses (terrain and building volumes) in placeholder blocks. Judge them from player eye height
   at the arrival point.
4. Architecture prototypes from reusable components (roofs, bays, platforms, stairs, bridges).
5. Materials and structural detail.
6. Integrate terrain and architecture: foundations sit in the terrain, with retaining walls and stairs.
7. Vegetation and water.
8. Paths and player views.
9. Inspect in game: arrival view, walking route, grinding positions, three architectural angles, one overview. Use
   normal graphics, no shaders.

## 2. Composition

* **Hierarchy by contrast**: the landmark is the tallest and most distinctive mass, and the rest stay lower and
  simpler. One skyline anchor per cluster (a pagoda or a tower).
* **Sightline → approach → vista**: from arrival the player sees the landmark down a path; each area previews the next
  one. Don't rely on leading lines alone (the Level Design Book disputes them); put the landmark in the line of sight.
* **Three depths**: foreground (trees, lanterns, rocks by the path), middle ground (the buildings), background
  (layered peaks, floating islands, distant pagodas, fading in colour and detail).
* **Human scale**: break big masses into readable parts (bays, storeys, eaves). A huge monolith or an empty plaza
  doesn't read as grand.
* Plazas are sized for their use. Fill them with purpose (a fountain, a formation, stalls), not patterns.

## 3. Chinese architecture (component rules)

Build order: platform and columns → brackets and beams → eaves and roof → ridge and ornament → walls and windows.

* **Platform (台基)**: 1–3 blocks of stone or brick base with stairs, wider than the building by 2+ blocks.
* **Columns**: on plinths; a 2-block column rhythm with 3–5 block bays. The facade has an odd number of bays, the
  centre bay the widest. (General knowledge.)
* **Walls**: set back 1 block behind the column line (depth layer), with lattice windows (fences, trapdoors) and a
  dark lower panel.
* **Brackets (斗拱)**: one stepped corbel row under the eave (stairs or trapdoors) on every column. This makes the
  roof float. (General knowledge.)
* **Roof**: overhang 2–3 blocks past the walls. The **eave curve**: the eave line is flat in the middle third and
  rises 1 block per 1–2 blocks toward the corner; the corner tip lifts 2–3 blocks. The roof slope is shallower at the
  eave and steeper toward the ridge (concave). Types: hip (庑殿, the grandest), hip-and-gable (歇山, the default for
  halls), gable with projecting eaves (悬山, minor buildings), double eave (重檐, the landmark only), hexagonal or
  octagonal pavilions. (Roof proportions: general knowledge.)
* **Tiered towers**: each upper storey about 70–80% of the width of the one below, each with its own eave.
* **Ridge**: a raised ridge with end ornaments (鸱吻) and small figures on the hips.
* **Palette**: roof (dark deepslate tiles, or jade-turquoise prismarine/warped for celestial buildings), columns
  (stripped mangrove or crimson, red), walls (white or calcite plaster above a stone base), trim (gold or birch), base
  (stone bricks). 2–3 main blocks per building plus one accent.

## 4. Terrain

* Mountains are layered masses, not walls: overlapping peaks of different heights, set back behind each other.
  Karst pillars lean and taper.
* Cliffs: bands of stone types (stone, andesite, tuff, calcite) with grass or moss on the ledges, overhangs and
  recesses. Never a single vertical plane around an area.
* Shorelines: shallow water steps (1 → 2 → 4 deep), sand or gravel edges, rocks half submerged, reeds.
* Waterfalls drop from a notch in a cliff into a pool, with mist (particles) and splash rocks. Rivers widen and
  narrow.
* Offline sculpting replicates the WorldEdit brushes: heightmap smoothing (smooth), column settling (gravity),
  distance-field spheres and cylinders, percentage material patterns (`60% stone, 25% andesite, 15% tuff`), and masks
  that only touch exposed surfaces.

## 5. Vegetation

Custom trees, not saplings: a trunk with a taper and 2–4 branches, and canopy clusters of several blobs at different
heights. Large cherry trees as landmarks, pines on rocks, bamboo groves in clumps, flower beds in drifts. Vary sizes
and rotations, and never repeat the same tree side by side.

## 6. Player perspective and navigation

* Every route has a visible destination. Signs and portals sit inside the architecture (a gate, a pavilion), not
  floating.
* Paths are 3–5 wide, with worn edges (coarse dirt, gravel, moss) and steps where the height changes.
* Grinding positions keep their working view clear; decoration frames it, never blocks it.

## 7. Inspection checklist

Arrival view, walk each route, view from each grinding position, three angles on each landmark, an overview last.
Compare with the reference screenshots: silhouette density, roof curvature, layering, vegetation scale. Write down
the differences and fix them.

## Common mistakes seen in our own work

Four pillars under a flat roof; repeated identical buildings; flat patterned plazas; uniform grey cliff rings;
single-block walls with no depth; trees too small and too regular; roofs with no curve or overhang; decoration added
around an empty platform.
