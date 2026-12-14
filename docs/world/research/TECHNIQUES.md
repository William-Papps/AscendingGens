# World-building techniques handbook (research, 2026-12-14)

Purpose: block-level, reproducible rules for a programmatically generated (Python + numpy) Minecraft Java 1.21 "cultivation sect" map: palaces,
pagodas, mountains, floating islands, water, trees. Scale assumed: 1 block = 1 m.

**How to read the tags.** Every rule ends with a tag.

* `[S:xxx]` = taken from a page that was actually fetched; the key is in "Sources" at the end.
* `[GK]` = general architectural / builder / source-code knowledge, **not** confirmed by a fetched page. Verify before relying on exact numbers.
* `[D]` = my own derivation or implementation suggestion built on the tagged sources (untested).
* `[snippet]` = only seen in a search-result summary; the page itself could not be opened.

Several requested sources turned out to be thin or blocked; see "Not accessible / thin sources" before trusting coverage. In particular: no transcript
of the YouTube video could be obtained, and worldpainter.guide is mostly stubs.

## 1. Terrain

### 1.1 Workflow order used by heightmap-based terraformers

1. **Broad landforms first, detail later.** The only finished worldpainter.guide chapter starts with the Height tool at brush radius ~120 and says to
   block in the big shapes before any detail `[S:WPG-raise]`.
2. **Heightmap source.** Generate in World Machine / Gaea (commercial; World Machine's free tier is limited to about 1024x1024) or Azgaar's Fantasy
   Map Generator (free; export monochrome heightmap, blur 5-7) `[S:PS-gen]`. World Machine forum recipe: PNG height output, resolution about 100 px
   per km of extent (4096 px for a 40 km terrain), then WorldPainter import with Ctrl+M `[S:WM]`. Consequence `[D]`: one pixel = one block, so a 40 km
   eroded terrain is compressed about 10:1 horizontally. That compression is what makes erosion gullies and ridges readable at Minecraft scale; do the
   same when synthesising heightmaps offline (simulate at 4-10x coarser cell size).
3. **Import mapping.** Do not map the image to the full height range. Map the brightest value to about y=120 so there is headroom to sculpt peaks by
   hand and fewer import artefacts; set the low end by eye so beaches land at water level; example world height -128..320, water level 0 `[S:PS-gen]`.
   Scripting equivalent: `wp.createWorld().fromHeightMap(h).scale(100).shift(0,0).fromLevels(0,65535).toLevels(lo,hi).withWaterLevel(62)`
   `[S:WP-api]`. Use **16-bit** heightmaps: slope filters "work well only with 16-bit heightmaps or manually sculpted terrain" because 8-bit terraces
   the slopes `[S:WP-api]`.
4. **Keep materials for last.** Mark regions with biomes/annotations first, paint terrain materials as late as possible `[S:PS-gen]`.
5. **Materials by slope and height (global operations / filters).** Reproducible recipe `[S:PS-gen]`:
   * "Hills" material where height 1..90 and slope > 35 degrees (no feathering: feathering corrupts beaches).
   * "Rocky" material where height 1..140 and slope > 45 degrees.
   * "Rocky Mountain" material for heights 140..250 `[S:PS-custom]`.
   * Snow/frost from about y=120 upward via a slope-aware frost script `[S:PS-gen]`.

   The filter primitives are `aboveLevel`, `belowLevel`, `aboveDegrees`, `belowDegrees`, `onlyOnTerrain/Layer/Biome`, `exceptOn...`, `feather()`
   `[S:WP-api]`. Offline `[D]`: slope = atan(|grad h|) on the float heightmap (before rounding to blocks), then threshold exactly as above.
6. **Masks from the erosion tool.** Any greyscale image can drive a terrain type or a layer: `wp.applyHeightMap(mask).applyToTerrain()...` or
   `.applyToLayer(layer).fromLevels(a,b).toLevels(0,15)`; continuous layers take 0..15 (8 = about 50 %) `[S:WP-api]`. Use flow / deposition / wear
   masks for gravel in gullies, moss on deposits, bare rock on wear `[GK]`.
7. **Rivers and paths before trees**, so trees do not spawn on them `[S:PS-custom]`.
8. **Objects (trees, rocks) as custom object layers**, density painted by intensity (section 4.4) `[S:WP-obj]`.

### 1.2 Brushes (what to replicate)

* WorldPainter custom brush = square 8-bit greyscale PNG, white = full effect, black = none, ideally odd size (301x301 recommended; max useful 601x601
  because max radius is 300), **must fade to black at every edge** or raising terrain leaves a cliff ring. Mountain heightmaps are explicitly
  suggested as brush stamps `[S:WP-brush][S:WP-faq]`. Offline `[D]`: keep a library of 20-40 eroded "mountain stamps" (cut from a simulated heightmap,
  multiplied by a radial smoothstep falloff), place them rotated/scaled/mirrored with max-blend, then run a light erosion pass over the composite to
  hide seams.
* Axiom Sculpt Draw pulls existing surface blocks outward along the **surface normal** (so the result keeps the local material), strength 0..5
  exponential; high strength gives overhangs and spikes; "Mask Y" restricts growth to +Y for gentle top-surface changes; "Denoise" on for natural, off
  for rocky `[S:AX-sculpt]`.
* Axiom Distort = domain distortion with simplex noise: each block is fetched from a position offset by a noise vector whose average length is the
  "distance" (2 = about 2 blocks; non-integers allowed), with edge blending `[S:AX-dist]`. Offline `[D]`: `out[p] = in[p + d * simplex3(p / scale)]`,
  d = 1.5..4, scale = 12..40, weight to 0 at region edge.
* Axiom Roughen: opposite of smooth; counts exposed faces per block and adds/removes blocks until a target face count (1..4) is reached for a given
  ratio of the surface `[S:AX-rough]`.
* Axiom Shatter: subtracts (or fills with a block) along **Voronoi cell edges**; parameters noise scale, crack width, 3D or single-axis `[S:AX-shat]`.
  Single-axis shatter = vertical jointing, good for columnar cliffs `[D]`.
* Axiom Rock: noise blob + Gaussian blur (sigma 0..5; 2 is standard = about 4 blocks reach, 5 = about 10 blocks) + "meld" 0..3 that blends the blob
  into existing terrain at the brush edge `[S:AX-rock]`. Offline `[D]`: sphere SDF + noise * noisiness, add to a density field, Gaussian-blur the
  density (sigma 2), threshold at 0.5.

### 1.3 WorldEdit operations and what they do

* `//smooth [iterations] [mask]` works on the **heightmap** of the selection (so it cannot keep caves/overhangs); the mask selects which blocks count
  as terrain, e.g. `//smooth 1 grass_block,dirt,stone` `[S:WE-region][S:WE-cmd]`. Implementation: Gaussian kernel, size 5, sigma 1.0, applied
  `iterations` times to the column heights, then columns are stretched/compressed to the new height `[GK, from WorldEdit source]`.
* `//naturalize`: "dirt layers on top of rock" `[S:WE-cmd]`; exact rule: top exposed block grass, next 3 dirt, stone below `[GK, from WorldEdit
  source]`.
* `/brush gravity [radius] [-h height]`: drops every block in the brush column to the lowest free spot `[S:WE-brush]`. Use after roughening to remove
  floating crumbs `[D]`.
* `/brush morph size minErodeFaces erodeIter minDilateFaces dilateIter`; `/brush erode` and `/brush dilate` are presets `[S:WE-cmd]`. Algorithm: erode
  removes a solid block when at least N of its 6 neighbours are air; dilate fills an air block when at least N neighbours are solid (copying the most
  common neighbour); presets erode = (2,1,5,1), dilate = (5,1,2,1) `[GK, from WorldEdit source; verify]`.
* `/brush heightmap [-efr] <image> [radius] [intensity]` = stamp an image heightmap (erase, flatten-limit, randomise flags) `[S:WE-cmd]`; `/brush
  raise|lower <shape>` are deform brushes with `y-=1` / `y+=1` `[S:WE-brush]`.
* `/brush snowsmooth` and `//snowsmooth [-l n]`: smooth using snow layers (1/8 block steps) over n snow blocks `[S:WE-cmd]`. Axiom "Smoothsnow" does
  the same with 1..8 layers and never replaces terrain `[S:AX-ops]`.
* `//hollow [thickness]` uses Manhattan distance for the shell `[S:WE-cmd]`. `//line`, `//curve` (spline through convex selection points, `-h` = tube)
  for ridgelines, roots, branches, eave curves `[S:WE-region]`.
* `//forest [type] [density]`, `/forestgen [size] [type] [density]`: density 0..100, default 5, = chance per column of attempting a tree
  `[S:WE-region][S:WE-gen]`. `//flora` scatters grass/flowers like an overlay `[S:WE-region]`.

### 1.4 `//generate` and `//deform` (replicable offline)

Semantics. `//generate`: evaluate the expression for every block; value > 0 means "set". Coordinates are normalised to -1..1 over the selection unless
`-r` (world), `-o` (placement origin) or `-c` (selection centre, 1 block = 1 unit); `-h` keeps only blocks that touch the outside (shell)
`[S:WE-gen]`. `//deform`: the expression **rewrites x,y,z to the coordinate each block is fetched from** (inverse mapping), so `y-=1` moves terrain up
by one `[S:WE-region]`. Flags `-r -o -c`, plus `-l` to fetch from the clipboard `[S:WE-cmd]`.

Functions available `[S:WE-expr]`: Java math set, `rotate(x,y,angle)`, `swap(x,y)`, `random()`, `randint(n)`,
`perlin(seed,x,y,z,freq,octaves,persistence)`, `voronoi(seed,x,y,z,freq)`, `ridgedmulti(seed,x,y,z,freq,octaves)`, `query/queryRel/queryAbs`, buffers;
`^` is power; loops capped at 256 iterations.

Examples from the documentation `[S:WE-gen][S:WE-region]`:

```
//g stone (0.75-sqrt(x^2+y^2))^2+z^2 < 0.25^2                      torus (ring / arch stock)
//g -h oak_log (0.5+sin(atan2(x,z)*8)*0.2)*(sqrt(x*x+z*z)/0.5)^(-2)-1.2 < y   gnarled hollow trunk with 8 buttresses
//g -h glass cos(sqrt(x^2+z^2)*5)/2<y                              radial ripple surface
//g stone -(z^2/12)+(y^2/4)-(x^2/12)>-0.03                         hyperboloid (waisted pillar / hourglass rock)
//deform y+=0.2*sin(x*10)                                          bumpy terrain
//deform swap(x,y)                                                 lay selection on its side
```

Composed from the documented functions (untested, check signs in game) `[D]`:

```
dome            //g -h stone x^2+y^2+z^2<1 && y>-0.02
moon arch       //g stone (0.75-sqrt(x^2+y^2))^2+z^2<0.2^2 && y>0          upper half of the torus
mountain        //g stone y < -1 + 2*max(0,1-sqrt(x^2+z^2))^1.5*(0.55+0.45*ridgedmulti(7,x,0,z,2,4))
karst pillar    //g stone sqrt(x^2+z^2) < (0.35+0.15*perlin(3,x,y,z,2,3,0.5))*(1-0.5*((y+1)/2)^3)
island underside//g stone y > -1+ (sqrt(x^2+z^2))^0.6*(0.8+0.5*perlin(5,x,0,z,3,3,0.5)) && y<0.9
noise uplift    //deform -r y-=8*perlin(11,x/48,0,z/48,1,4,0.5)
twist           //deform rotate(x,z,(y+1)*pi/4)                              quarter turn over the height
taper to 60 %   //deform x/=1-0.2*(y+1); z/=1-0.2*(y+1)
arch-bend       //deform y+=0.5*x^2                                          centre stays, ends drop
overhang lean   //deform x+=0.25*(y+1)^2                                     cliff top leans toward -x
```

The gnarled-trunk formula above is the general recipe for **flared trunks and rock spires**: radius grows as `(height)^(-1/2)` toward the base and is
modulated by `sin(k*angle)` for k buttress roots `[S:WE-gen][D]`.

### 1.5 Mountain shape rules

* Base outline lumpy, never a circle/oval; only "partial symmetry" `[S:WHT]`.
* Until the summit, levels must **rise faster than they spread**: step in 1 block while rising 2-4+; wide low steps read as a hill `[S:WHT]`.
* Never more than ~7 identical blocks in a straight line on organic terrain; vary step runs randomly between 1, 2 and 3 blocks to avoid a staircase
  `[S:EC]`.
* At large scale round everything; jagged peaks only on small features; soften even sheer cliffs `[S:WHT]`.
* Sweeping contour lines per layer; closer contours = steeper `[S:EC]`.
* Reference palettes by zone (WorldPainter relative weights) `[S:PS-custom]`:
  * Rocky (slopes > 45 deg, y 90-140): stone 650, andesite 100, cobblestone 55, light-grey concrete powder 50, gravel 38, dirt 20, coal ore 5, iron
    ore 5, mossy cobblestone 2.
  * Rocky Mountain (y 140-250, "blobs" mode): stone 10, andesite 5, diorite 5, coal ore 1.
  * Hills: coarse dirt 3, stone 3, grass block 3, andesite 2, gravel 1.
  * Spruce floor (blobs): podzol 3, coarse dirt 3, grass block 3.

## 2. Cliffs and materials

* **Order: outline/shape first, then gradient.** For a taller cliff enlarge the connected patches instead of adding block types `[snippet:
  palettinator]`. PearlescentMoon's method per a transcription: shape, then jagged edges, then a deepslate / tuff / cobblestone / stone / andesite
  gradient with the **darker blocks where the rock dips inward** (less light) `[snippet: medium transcription]`.
* **60 / 30 / 10 split**: about 60 % main block, 30 % transition blocks, 10 % accent/shadow; blackstone never above ~10 % `[S:MGB]`. One main block +
  2-3 blend blocks + a detail layer, in **patches, not bands** `[S:EC]`.
* **Sequences** `[S:MGB]`: full: stone, andesite, tuff, cobblestone, deepslate, polished deepslate, blackstone. Short: stone, tuff, deepslate.
  Mountain cliff: stone, andesite, gravel, tuff, cobblestone, deepslate.
* **Where the dark goes** `[S:MGB]`: light on exposed upper faces and outside; transition through the middle ~30 %; dark on the lowest ~10 % plus
  recesses, cracks, under ledges and behind buttresses. Cave mouths: bright at the entrance, dark inside. Avoid clean horizontal layers; use irregular
  vertical patches, ledges and erosion lines; shaped clusters beat single scattered blocks. Test a 7x7 swatch in the real lighting.
* **Band recipes with percentages** `[S:BB]` (3-5 blocks per band when the wall is short, six bands above 16 blocks, overlap adjacent bands by at
  least 1 block, scatter 10-20 % tuff through transition bands):
  * Deepslate to stone: deepslate | 60 deepslate / 40 cobbled deepslate | 30 cobbled deepslate / 50 stone / 20 tuff | 70 stone / 30 cobblestone.
  * Stone to dirt (cliff foot / talus): stone | 60 stone / 40 cobblestone | 30 cobblestone / 50 gravel / 20 coarse dirt | 20 gravel / 80 dirt.
  * Deepslate to white rock (good for "jade mountain" limestone): deepslate | 50 deepslate / 50 tuff | 40 tuff / 40 calcite / 20 diorite | 70 calcite
    / 30 diorite.
  * Stone to basalt: stone | 50 stone / 50 blackstone | 70 blackstone / 30 basalt.
* **Detail layer** for stone cliffs: moss carpet, glow lichen, vines, hanging roots `[S:EC]`.
* **Overhangs**: decide the angle first and draw it as a line; darker blocks on the wall under it; moss and mossy cobblestone to green it; let dirt
  hang over the stone lip for depth `[snippet: planetminecraft tutorial]`. WorldPainter makes overhangs/arches with the Custom Cave/Tunnel layer:
  floor and ceiling each "fixed level", "fixed depth below surface" or "mirror of terrain", plus noise (range, scale, roughness) and quarter-circle
  walls (bottom/top width; both = half the cave height gives a round tunnel) `[S:WP-cave]`.
* **Axiom Autoshade** = pick blocks from a dark-to-light list by computed light: sun direction (or point lights), ambient occlusion (less exposed =
  darker), bounce light, dithering between neighbours `[S:AX-ops]`. Offline `[D]`: for every exposed block compute `L = 0.6*max(0,n.sun) + 0.4*AO`
  where n = density-gradient normal and AO = fraction of air in a radius-3 ball; quantise L to the gradient list with +-0.08 dither. This reproduces
  "dark where it dips inward" automatically and is the single biggest fix for uniform grey noise cliffs.
* **Strata** `[D, combining S:MGB + S:AX-shat + GK]`: assign the block by `band = floor((y + 6*perlin2(x/60,z/60) + 0.25*x*tilt) / thickness)` with
  thickness varying 3-8 per band (hash of band index), alternating hard bands (stone/andesite, protrude 1 block) and soft bands
  (tuff/cobblestone/gravel, recessed 1 block). Then apply the light-based gradient on top with lower weight, so strata read at distance and shading
  reads up close. Cut 1-wide vertical joints with single-axis Voronoi edges every 8-20 blocks.
* **Noise painting** for texture: simplex with octaves/lacunarity/gain, Worley (W1..W3 weights), Voronoi edges (cracks, tiles), metaballs, with
  per-block thresholds on the 0..1 noise value; "3D" mode so vertical faces get texture too, anisotropic scale to stretch patches vertically or
  horizontally `[S:AX-noise]`. Paint only surface blocks (blocks adjacent to air/liquid) and restrict by angle (e.g. angle 90 range 10) or Y via masks
  `[S:AX-mask]`. Gradients between two points: nearest (hard), linear or bezier (ease in/out) interpolation, plane or sphere shaped `[S:AX-grad]`.
* WorldEdit masks/patterns that express the same ideas `[S:WE-mask][S:WE-pat]`: `#surface` (exposed blocks), `>stone` / `<air` (above/below), `~x`
  (adjacent), `%30` (random 30 %), `=expr` (e.g. `=y<64`), `##tag`; weighted patterns `60%stone,25%andesite,15%tuff` (weights are relative, need not
  sum to 100); `^[state]` / `^type` to retype stairs/slabs while keeping orientation; `#clipboard@[x,y,z]` tiling.

## 3. Water

* **Depth profiles** `[S:EC]`: pond 1-3 deep and small; lake 1-3 at the shore, much deeper in the middle, oval or crescent; river 1-2 at the edges
  with the deepest line in a central channel. Bed materials: sand, clay, stone, gravel. Offline `[D]`: depth = clamp(k * distance-to-shore ^ 0.7),
  thalweg meandering inside the channel.
* **River carving presets** (WorldPainter ground-cover layer with negative thickness = digs) `[S:PS-river][S:WP-faq]`: stream depth 2 / width 1, sheer
  edges; small river depth 3 / width 4, linear edge profile; river depth 7 / width 4; wide river depth 7 / width 10. Then lower the terrain under the
  river layer once at 50 % for the valley.
* **Riverbed mix** (relative): gravel 35, coarse dirt 35, mossy cobblestone 15, podzol 10, cobblestone 5. **Riverbank mix**: coarse dirt 4, gravel 2,
  podzol 1, mossy cobblestone 1 `[S:PS-river]`.
* Default sea level 62; shore water should reach at least ~15 deep toward the map edge when blending into vanilla ocean on pre-1.19 worlds
  `[S:WP-faq]`.
* **Waterfalls** `[S:EC]`: one source at the lip; widen the plunge pool, ring it with gravel, moss carpet on the rocks; "make the base messier than
  the top". Plan the route before placing water because it spreads off edges `[S:MHOW]`. Ice blocks can stand in for a fall that must not reach the
  ground `[snippet: floating-island build]`. Builder practice `[GK]`: fall width 3-7 with 1-2 offset strands rather than one sheet; lip notch 1 deep
  so the water is "in" the rock; rock horns splitting the fall; behind-the-fall recess 1-2 deep in dark blocks; at the base a mist zone of white
  stained glass / cobweb / powder snow / white carpet scattered on the pool; mossy cobblestone, moss, dripleaf, glow lichen on the wet walls; bubble
  columns or campfire smoke for spray.
* **Bridges** `[S:MHB-bridge]`: round arch soffit height above springing = sqrt(r^2 - d^2) (r = half width, d = offset from the arch centre); deck
  camber = 2*(1-(2x/L-1)^2) blocks, with a stair wherever the deck rises one block; arch ring 1-2 blocks thick; in a multi-arch bridge the centre arch
  is widest (weight 1 + 0.6*(1 - distance to centre / half length)), piers 3 wide. A moon / drum bridge is a single high round arch so that arch +
  reflection form a circle; zigzag bridges and round moon gates belong to scholar gardens `[S:MHB-bridge][S:MHB-garden]`.
* Garden vocabulary: scholar garden = rockeries (Taihu stones), ponds, pavilions, covered corridors, white walls, round gates, decorative windows;
  stroll garden = pond with islands, path, bridges, stone lanterns, clipped shrubs, tea house; zen garden = few large stones in groups (Ryoan-ji: 15
  stones in 5 groups) on raked gravel `[S:MHB-garden]`.

## 4. Vegetation

### 4.1 Big custom trees

* Three parts: trunk, branches, canopy; skeleton first (single-block lines with curves and twists), then thicken, then leaves `[S:LAS][S:4NP]`.
* **Conservation of wood**: total cross-section stays roughly constant from base to tips; the trunk just splits `[S:LAS]`. Offline `[D]`: child radii
  r1^2 + r2^2 = parent r^2 (e.g. 3 -> 2.4 + 1.8), stop at radius < 0.6 (then use fence / wall / fence-gate as twig).
* **Roots**: wider base needs more roots, a 1-wide trunk needs none; logs rise 2-3 blocks up the trunk at the base then run into the ground; put more
  root mass on the side **opposite the lean** `[S:LAS][S:DL-tree]`. Mangrove roots / muddy mangrove roots add volume `[S:DL-tree]`.
* **Trunk**: big tree base 3x3 excluding roots; lean = shift 1 block sideways at height 4 and again 2 blocks later; first branches from height 3 on a
  small tree `[S:DL-tree]`.
* **Branches**: different heights, lengths and sizes; never symmetric; on a leaning tree most branches go toward the lean and one goes opposite;
  stairs and slabs at bends to fake thickness; fences on the trunk as twigs `[S:DL-tree]`.
* **Canopy**: one clump per branch end: ring of leaves around the last log, expand outward, then build up as a dome stepping in 1 per layer; widest at
  the branch; more leaves above the branch than below; merge clumps, then add/remove by eye; circle footprints, never squares `[S:DL-tree]`. Leaves
  sit at branch ends, not on the trunk `[S:4NP]`. Loose, fluffy round clumps, bigger clumps on thicker branches; mixing two leaf types is fine
  `[S:LAS]`.
* **Conifer**: straight conical trunk, barely visible roots, branches shorten upward, leaves built top-down, one layer wider each step with gaps
  between whorls `[S:LAS]`.
* **Numbers to start from** `[D/GK]`: hero tree height 25-45, trunk radius 2-3.5 at breast height flaring to 2x at ground over the lowest 4-6 blocks
  (use the `r ~ h^-0.5` flare of section 1.4); first fork at 35-45 % of height; 3-5 primary limbs at 35-60 degrees from vertical, each forking 1-2
  more times with +-25 degrees jitter; 8-20 canopy blobs, ellipsoids radius 3-6 horizontally and 0.6x that vertically, flattened underneath, each
  perturbed by 3D noise and with 10-20 % random holes on the surface; total crown width about 0.8-1.2x tree height for broadleaf. Vary every tree by
  seed; vanilla-size trees only as understory.

### 4.2 Cherry, pine, bamboo for the sect `[GK unless tagged]`

* Cherry: dark twisting trunk (cherry log is dark outside / pink inside; dark oak or spruce logs read stronger), low first fork (25-35 % of height),
  wide flat crown (width 1.3-1.6x height), cherry leaves with 10-20 % pink / white stained glass or pink wool-terracotta accents at the fringe
  `[S:DL-tree for the wool/terracotta/glass mix]`, pink petals ground cover under the drip line. A spore blossom hidden in the crown gives falling
  particles `[S:DL-tree]`.
* Huangshan-style pine: bare leaning trunk, 3-5 **flat horizontal pads** of leaves (radius 3-5, 1-2 thick) at the ends of long near-horizontal
  branches, growing out of cliff ledges.
* Bamboo: clumps not grids: 5-25 stems per clump within radius 2-4, heights 8-16 with age variation, clump spacing by Poisson disc 5-9 blocks, podzol
  / moss / leaf litter floor; for "giant" bamboo use green-ish logs or bamboo block columns with azalea / jungle leaf tufts on the top third.

### 4.3 Ground cover

Palettes (base / blend / detail) `[S:EC]`: grassy hill = grass block / coarse dirt, podzol, rooted dirt, dirt path / leaf litter, bush, wildflowers,
short grass. Snowy slope = snow block / snow layers, powder snow, calcite, packed ice. Swamp edge = mud / packed mud, clay, coarse dirt, muddy
mangrove roots. Volcanic = blackstone / basalt, tuff, gravel, magma. Use a dirt layer under grass (2 deep) `[S:EC]`.

### 4.4 Placement at scale

* WorldPainter custom object layer: bo2 / bo3 / nbt / schem / schematic; per-object relative frequency; random rotation and mirroring on by default;
  density follows painted intensity `[S:WP-obj][S:WP-faq]`.
* Densities that worked `[S:PS-custom]`: spruce forest 1 object per 50 blocks at 50 % intensity (dense), oak 1 per 100 at 50 %; paint intensity 50 at
  the forest edge, 75 inside, 100 in the core; boulders and foliage layers at ~8 %.
* Offline `[D]`: Poisson-disc sample with radius from a density map (edge sparse, core dense), 5-12 tree variants per species, random rotation (4) x
  mirror (2), reject on slope > 40 degrees, on water, on paths; sink the trunk 1-2 blocks into slopes ("extend foundation").

## 5. Chinese architecture proportions

### 5.1 The system

* Three stacked parts: raised platform, timber frame (columns + bracket zone), big roof; width emphasised over height; bilateral symmetry on a
  south-facing axis; halls around courtyards; front-facing buildings outrank side-facing ones and central courtyards outrank peripheral ones
  `[S:WK-cn][S:KABIR]`.
* Columns come in even numbers, so bays are odd (3, 5, 7, 9, 11) with the door in the centre bay; nine bays were reserved for imperial buildings
  `[S:WK-cn]`.
* Roof rank, low to high: flush gable (yingshan), overhanging gable (xuanshan), hip-and-gable (xieshan), hip (wudian); "double-eave" versions outrank
  single; pyramidal (cuanjian) roofs for pavilions; ridgeless rolled roofs (juanpeng) for lesser / garden buildings. The tutorial states hip = highest
  grade, hip-and-gable next, the two gable types for dwellings `[S:GS-intro]`; only the emperor could use hip roofs `[S:WK-cn]`; the rest of the order
  is `[GK]`.
* Colours by rank: yellow glazed roofs imperial, blue for the Temple of Heaven, green roofs (bamboo, youth, longevity), red columns and walls for
  imperial buildings, black often on pagodas; commoners grey tile and plain wood/white wall `[S:WK-cn]`; green for princes and temples, grey tile for
  commoners `[GK]`.

### 5.2 Module numbers

* Song (Yingzao fashi, 1103): timber module *cai* in 8 grades; cai section 15 x 10 *fen* `[S:CMU][S:KABIR]`.
* Qing (Gongbu Gongcheng Zuofa, 1734): module = *doukou* (bracket mortise width). Column diameter 6 doukou; column height at most 60 doukou = **10
  diameters** `[S:KABIR]`. Bracket-set spacing (*zan*) 11 doukou; central bay (mingjian) 7 zan = 77 doukou, next bays (cijian) 66, end bays (shaojian)
  55 `[S:CMU]`. So column height : central bay : next bay : end bay = 60 : 77 : 66 : 55 = **1 : 1.28 : 1.10 : 0.92** `[D]`.
* **Bracket zone height / column height**: Tang about 1/2 (Nanchan temple: 162 cm brackets on 367 cm columns = 1 : 2.23), Song to Yuan 1/3 to 1/4,
  Ming-Qing 1/5, while intermediate bracket sets grow from 1-2 per bay to 4-8 `[S:KABIR]`.
* **Roof slope**: Tang / Liao halls about 18-19 degrees overall (Nanchan, Fengguo) and strongly curved; Ming-Qing roofs steeper and straighter,
  reaching about 45 degrees at the top `[S:KABIR]`.
* **Roof curve, Qing "jujia"**: equal horizontal purlin steps x; successive rises 0.5x, 0.7x, 0.8x, 0.9x from eave to ridge `[S:KABIR]` (the commonly
  quoted Qing series is 0.5, 0.65, 0.75, 0.9 `[GK]`).
* **Roof curve, Song "juzhe"**: first fix the total rise H (ridge above eave purlin), then lower each purlin below the straight eave-ridge line: the
  first below the ridge by H/10, each further one by half the previous amount ("folding in half") `[snippet: architecturasinica]`. H = 1/3 of the
  eave-to-eave span for palace halls, about 1/4 for lesser halls `[GK]`.
* Song corner columns stand slightly taller than the centre ones (2 cun for a 3-bay hall) and lean inward, so the eave line already rises toward the
  corners; Qing columns are equal and vertical `[S:KABIR]`.
* **Eave overhang** `[GK]`: Qing rule: eave projection (shangchu) = 0.3 x eave-column height for halls without brackets, 21 doukou + bracket
  projection with brackets; platform edge (xiachu) projects 2/3 to 4/5 of the eave projection so drips fall outside the platform. Tang halls project
  much more (Foguang East Hall: roughly 4 m eave on 5 m columns, about 0.8 column height).
* Measured anchors: Hall of Supreme Harmony 65 x 37 m, about 30 m above the square, 11 x 5 bays, three-tier marble terrace, double-eave hip roof
  `[S:WK-taihe][S:MHB-asia]` (hall about 27 m + terrace about 8 m `[GK]`). Foguang East Hall 34 x 17.66 m, peripheral columns 508 cm
  `[S:WK-cn][S:KABIR]`.

### 5.3 Translation to blocks

Two worked scales from a Chinese builder tutorial series:

* **Small hall (5-bay overhanging gable)** `[S:GS-5bay]`: platform 1 block; column height ~8; bays **7, 7, 9, 7, 7** with the rule "side bay width <=
  column height; centre bay exempt"; tie beam 2 blocks tall (planks below, stairs above); cross beams at 2.5 blocks using slab pairs to get half-block
  offsets; purlins on the beams; rafters run straight between purlins and only change slope **at** a purlin.
* **Palace hall (11-bay double-eave hip-and-gable, Song style)** `[S:GS-hall]`: column 3 blocks thick (cross-shaped, treated as the module); bays
  centre **31**, next **21**, end **9**; depth bays 9, 21, 31, 21, 9; eave column height **21** = the secondary bay width (so the bay frame is
  square); three-tier platform; flat board over the tie beam, then brackets; lower eave (aisle) depth 9; lower eave brackets 5-tier, upper 7-tier;
  bracket arm tier ~4 blocks tall at this scale; whole building built as one quarter and mirrored.

Recommended generator presets `[D from 5.2 + 5.3]` (H = column height, all in blocks):

| Element | Small hall | Main hall | Palace hall |
|---|---|---|---|
| Column height H / thickness | 6 / 1 | 9 / 1 (2 at centre bay) | 14-21 / 2-3 |
| Bays (centre, next, end) | 7, 5, - | 9-11, 8-9, 7 | 1.3H, 1.1H, 0.9H |
| Platform height / projection past columns | 1 / 2 | 2-3 / 3 | 5-9 in 3 tiers, each tier steps in 2-3 |
| Bracket zone (Qing 1/5 H ... Tang 1/2 H) | 1 | 2-3 | 4-7 |
| Eave overhang past column line | 2-3 | 3-5 | 5-8 |
| Roof rise (eave to ridge) | 0.8-1.0 H | 1.0-1.3 H | 1.2-1.5 H upper roof |
| Double eave: lower roof depth / gap to upper eave | - | 3-4 / 3-4 | 6-9 / 5-8 |

Checks: platform + column + brackets should be at most half of the total height on a major hall (the roof is the building); eave line should clear the
platform edge by >= 1 block in plan; never let a bay be taller than wide except in towers and pagodas.

### 5.4 Pagodas

* Odd storey counts: 3, 5, 7, 13; plan square, hexagonal or octagonal (older four-sided, later eight-sided) `[S:MHB-pag][S:WK-cn]`.
* Fogong (Yingxian) timber pagoda, 1056: 67.31 m tall on a 4 m stone platform, 10 m steeple, octagonal, **5 visible storeys + 4 hidden mezzanines**
  expressed outside as balcony (pingzuo) bands, **double eave on the first storey**, 54 bracket types `[S:WK-fogong]` (base diameter about 30 m, so
  height about 2.2x base `[GK]`).
* Japanese pagodas: 3 or 5 storeys (typically 3 x 3 bays per storey `[GK]`); "teigen" = eave length reduction per storey; older pagodas taper more and
  carry a larger finial, later ones are steeper with shorter finials; To-ji is 54 m `[S:WK-jp]` (finial about 1/4-1/3 of the total height on early
  pagodas `[GK]`).
* Parametric model `[S:MHB-pag]`: storey widths from bottom width W0 to top = 55 % of W0 with a profile f(u), u = k/(n-1): straight, "bullet" (narrows
  mostly near the top) or concave (narrows mostly near the bottom); widths always change by 2 (1 per side). Worked example: widths **11, 9, 9, 7, 7**,
  each storey 4 layers tall, roof overhang 3 (eave edge 5.5 + 3 = 8.5 from the centre), 2 bracket tiers, corner lift 2; the next storey starts on
  layer 9 and the roof below stops 2 blocks short of its wall. Options: taller ground storey, storey height shrinking with width, balcony with railing
  per storey, stone plinth, finial (sorin / gourd / jewel) with rings.
* For a 60-90 block hero pagoda `[D]`: 7 storeys, W0 = 25-31, top 50-55 %, storey height 7-8 shrinking to 5-6, eave overhang 5 shrinking to 3, ground
  storey +3 with a double eave, balcony band (2 blocks: bracket ring + railing) between storeys, finial 12-15 % of total height.

## 6. Roof construction, block by block

### 6.1 Height field then block choice (the core algorithm)

The mchistorybuilder generators define a roof as a **height in half-blocks per ring**, then map heights to blocks. Ring r = distance inward from the
eave edge (r = 0 is the outermost row) `[S:MHB-asia][S:MHB-pag]`:

```
slope      q(r) = 1/2 + p * r * (1 - h * (1 - r / R))      p = pitch in blocks per ring: 0.5 shallow, 1 normal,
                                                            1.5 steep, 2 very steep;  h = 0.12 * curve;  R = last ring
corner     lift(d) = c * (1 - d / D)^2                     d = distance along the eave to the nearest corner,
                                                            D = half the side length, c = corner curve in blocks
height     Q = q(r) + lift(d)   rounded to the nearest 0.5
block      Q ends in .5  -> bottom slab in layer floor(Q)
           Q whole       -> full block; if the neighbour one ring inward is a full layer higher -> stair, high side in
           eave corner with lift >= 0.75 -> stair with the HIGH SIDE FACING OUT (the curl)
brackets   upside-down stairs under the eave, one ring per tier, each tier one block further out, top tier touching
           the roof
```

Worked eave edge of the pagoda example (c = 2, D = 8), values from the page for d = 0, 1, 2, 4, 8, the rest computed from its formula
`[S:MHB-pag][D]`:

```
d (from corner)   0     1     2     3     4     5     6     7     8 (mid-side)
Q                2.5   2.0   1.5   1.5   1.0   1.0   0.5   0.5   0.5
block           slab  full  slab  slab  full  full  slab  slab  slab
layer            +2    +1    +1    +1    +0    +0    +0    +0    +0

side view of the eave edge (corner at left; _ = bottom slab, # = full block or stair):
 +2  _
 +1  . # _ _
 +0  . . . . # # _ _ _ ...
```

So the upturn occupies the outer half of each side and rises 2 blocks over 8; halfway along the side it is zero `[S:MHB-pag]`. Build order: corners
(curl) first, then toward the middle of each side; storey order posts, walls, brackets, roof `[S:MHB-pag][S:MHB-asia]`.

### 6.2 Pitch vocabulary in blocks `[S:MCW-roof][S:MHB-roof]`

```
22.5 deg  alternate bottom slab / top slab                    (1 up per 2 run)   eave zone
~35 deg   repeating slab, upside-down stair, stair            (5 up per 7 run)   middle zone
45 deg    stairs                                              (1 up per 1 run)   upper zone
63 deg    full block under each stair ("double blocks")       (2 up per 1 run)   ridge zone / steep towers
```

A Chinese roof is concave, so use them **in that order from eave to ridge**. With four equal purlin steps the Qing coefficients 0.5 / 0.7 / 0.8 / 0.9
give `[D from S:KABIR]`:

```
ridge                                              #
                                              # #          step 4: 0.9 (stairs, a block under every 5th-10th)
                                        # #                step 3: 0.8 (stairs with a slab every 4-5)
                              _ # _ #                      step 2: 0.7 (slab, stair, stair pattern)
          _ _ - - _ _ - -                                  step 1: 0.5 (bottom slab / top slab alternation)
eave  _ _
      |<-- overhang -->|<------------- half span ------------->|
```

Other pitch rules: stairs always face their high side to the ridge; ridge row is a block or slab row; odd span for a single-block ridge, even span =
2-wide ridge or centre line; roof width S = span + 2 x overhang, rows per side ceil(S/2) `[S:MHB-roof]`. Inhabited roofs should be 1-2 storeys tall;
split or break roofs over ~15 blocks span so each rise is 5-7 blocks, or (for a palace) keep the big rise and break it with the double eave
`[S:MCW-roof][D]`.

### 6.3 Layering: why previous roofs looked thin

Real section, as reproduced by the builder tutorials `[S:GS-5bay][S:GS-hall]`:

```
              tile course: slabs alternating up/down, OR stairs laid as tiles; full-block ridge ribs if scale allows
           ~~~~~~~~~~~~~~~~~~~~~
          sheathing (light planks, e.g. birch) only where visible between rafters
        ///////////////////////  rafters (spruce); they stay straight between purlins and bend only AT a purlin
   ====   flying-rafter ends in a darker wood (dark oak), 1 block beyond the rafter ends
  [##]    eave strip (lianyan): an inverted-triangle strip closing the rafter ends (upside-down stairs work)
 first tile row = FULL blocks, not slabs (slab seams show at the edge)
        O  purlin          O  purlin          O ridge purlin
       [bracket zone]     beams (slab pairs give half-block offsets)
        |  column
```

Rules:

* Tile method A, stairs as tiles with slab edge / ridge / centre lines: classic, but adjoining runs at different heights join badly. Method B, slabs
  as tiles (alternating upper and lower slabs in a staggered pattern): shows tile layers and the eave-tile / drip-tile edge best, but needs a large
  roof. Mix: stairs to fix small roofs, slabs to buffer between stair runs; very large roofs can be full blocks `[S:GS-intro][S:GS-5bay]`.
* Frame first: edge lines and ridge lines define the shape; then the centre line (2 wide on even lengths), which also sets the curvature; then
  diagonal ridges from the eave corners following the centre-line curve; then tiles; then flying eaves; then ridge detail and ridge beasts
  `[S:GS-intro]`.
* Flying-eave corner sized as a square (3x3, 5x5, up to 10x10 for a gentle curve on a big hall); draw the curve first `[S:GS-intro]`.
* Official-style eaves are very gentle: do **not** climb the eave edge in visible half-slab staircases along the whole side; the lift belongs to the
  corners / hip-ridge ends (Song-style: upturned ridge ends only) `[S:GS-hall]`.
* Hip ridges are built in two segments with a reserved spot for the ridge beast; tile heights differ along it `[S:GS-hall]`.
* Gable end of an overhanging-gable roof: extend the rafters/purlins past the wall to carry a barge board (bofeng); length by taste `[S:GS-5bay]`.
  Hip-and-gable gable (shanhua) is open or closed, with a red barge board and a hanging "fish" ornament at the apex `[S:GS-intro]`.
* When stairs cannot span a gap between frame members use anvils, then cobblestone walls or fences `[S:GS-5bay]`.
* Brackets `[S:GS-hall]`: never attach brackets straight to columns or walls on Tang/Song work: column grid, flat board, bracket layer, roof frame.
  Large capital block on the column axis, then per tier one transverse arm (parallel to the wall) and one projecting arm (outward); each projection
  step moves the eave purlin out by one arm. Corner sets project three ways (front, side, diagonal). Song counts "puzuo" = projection steps + 3; Qing
  counts "cai" = 2 x steps + 1. Minecraft reduction `[S:MHB-pag]`: 1-3 rings of upside-down stairs, each one block further out, all round or only
  above the posts.
* Minimum thickness target `[D/GK]`: eave fascia 2 blocks tall (dark rafter-end row + tile-edge row) on anything wider than 9; 3 (bracket row + rafter
  row + tile row) on halls; underside always a different, darker material than the tile; ridge at least 1 block above the tile surface with end
  ornaments 2-3 blocks tall on main halls.

### 6.4 Roof types

* Hip (wudian): 1 main ridge + 4 hip ridges `[S:GS-intro]`. Hip ridges on a plain stair roof form automatically where the two stair runs meet at 45
  degrees `[S:MHB-roof]`.
* Hip-and-gable (xieshan / irimoya): a hip roof on four sides with a gable integrated on two opposing sides; **nine ridges**: 1 main, 4 vertical (down
  the gable slopes), 4 diagonal (at the corners); the gable sits over the core, the hipped skirt over the surrounding aisle `[S:WK-hip]`. Generator
  `[D/GK]`: build a gable roof over the core (inset from the end walls by one bay or about 1/4-1/3 of the depth), build a hipped skirt from the eave
  up to the height where it meets the gable roof (roughly the lower 1/3-1/2 of the rise), close the two triangles with a recessed wall (1 block behind
  the barge board).
* Double eave: an extra eave below the main roof `[S:WK-hip]`. Lower eave is a lean-to skirt over the aisle: starts under the upper bracket zone, runs
  6-9 blocks at palace scale `[S:GS-hall]`, with its own corner lift.
* Pyramidal (cuanjian) for 3-, 4-, 6-, 8-sided and round pavilions, finial on top `[S:GS-intro]`. Tower roof model: width per layer = base width x
  profile(height), base = diameter + 2 x overhang; stairs where a block touches the layer above (high side to the centre), slabs further out
  `[S:MHB-tower]`.
* Simple "pagoda" curl on a small roof: lay a slab edge first, and at each corner a block with a slab on top `[S:MHB-roof]`.

### 6.5 Palettes

* Classic set: red posts (mangrove planks or red terracotta), white walls, dark tile roof (deepslate tiles; also blackstone), gold finial, dark oak
  fence railings; presets also use green tiles or a copper roof `[S:MHB-pag][S:MHB-asia]`. Dark oak / spruce / deepslate are the usual dark roof
  materials `[S:MHB-tower]`.
* Assign per part: roof, ridge and roof edge, columns, beams and wood, walls, base stone (six slots) `[S:MHB-asia]`.
* 1.21 block suggestions `[GK]`:
  * Grey tile: deepslate tile stairs/slabs/walls, polished blackstone brick, cobbled deepslate for the weathered 10-15 %, tuff brick for lighter
    courses.
  * Imperial yellow: bamboo mosaic stairs/slabs (best yellow with stair + slab shapes), smooth sandstone, cut sandstone, yellow terracotta as the
    full-block core; ridge in gold block / raw gold sparingly.
  * Green glaze: waxed weathered or oxidized cut copper stairs/slabs, dark prismarine, warped planks set; blue (heaven): prismarine brick, blue / cyan
    terracotta.
  * Columns and beams: mangrove (planks, stripped logs, fences, trapdoors), red nether brick for dark red, red terracotta / concrete; painted beam
    band above columns in warped + dark prismarine + lapis accents + gold.
  * Walls: white terracotta, calcite, smooth quartz, diorite; lattice windows in mangrove / spruce trapdoors and fences, bamboo fence; paper screens
    in white stained glass panes or birch trapdoors.
  * Platforms: white marble = smooth quartz, calcite, diorite, polished diorite; balustrade = diorite / quartz walls with stone-button or lantern
    caps; grey stone = stone bricks, andesite, polished tuff.

## 7. Facades and detail

* A bay = one structural interval; show every column on the facade and recess the wall plane **1 block behind the column face**; put the tie beam and
  bracket zone forward again. That gives 3 depth planes before the roof `[D]`, consistent with the frame hierarchy in `[S:GS-hall]` (walls only
  enclose; the frame carries).
* Tie beam two blocks tall (planks + stairs) under the bracket zone `[S:GS-5bay]`; two tie beams between column heads for Tang style, single-tier
  brackets between columns `[S:GS-tang]`.
* Japanese house detail vocabulary that transfers: platform extends 2 past the walls, posts every 3 blocks, walls 5 tall, trapdoor panels and
  shutters, a row of contrasting slabs lining the eave, garden wall with its own little tiled roof (stairs + slabs), round 3x3 gate opening
  `[S:DL-house]`.
* Storey stacking: each upper storey steps in 1 block per side (width changes by 2) `[S:MHB-pag]`; castles / keeps sit on a battered stone base that
  flares at the bottom and steepens at the top `[S:MHB-asia]`.
* Courtyard house (siheyuan) reference plan: 27 x 31 overall, main hall at the back 8 deep and 5 layers tall, side wings 6 wide and 4 tall, south hall
  5 deep, courtyard 13 x 14, gate in the south-east corner behind a screen wall; eave on layer 7, ridge on layer 11 `[S:MHB-asia]`.
* Gates: paifang with 1, 3 or 5 openings and small roofs; torii types (curved myojin, straight shinmei, ryobu with legs); rows of torii with set
  spacing; one- and two-storey temple gates `[S:MHB-pag]`.
* Thickness reads as weight: avoid thin walls, floors, lips and beams `[S:LDB-mass]`. Avoid stairs flights longer than 12-16 steps without a landing;
  long tall flights read monumental (use that on the sect's main approach) `[S:LDB-metrics]`.
* Do not copy real measurements blindly: build at the player's scale, big spaces must feel big while being smaller than reality, and stay internally
  consistent `[S:LDB-metrics]`. Corridors at least 2x player width `[S:LDB-metrics]` (so 2-3 blocks minimum, 5+ for ceremonial paths `[D]`).
* Lighting as detail: lit entrances and exits, light implies paths `[S:LDB-way]`; lanterns in underside caves of floating islands glow through
  openings `[S:MHOW]`.

## 8. Composition

* **Spatial composition over shot composition**: design the 3D arrangement of masses for many viewpoints; "the player never plays your screenshot".
  Leading lines are rejected as a tool; use sightlines and wayfinding `[S:LDB-comp]`.
* **Hierarchy by contrast**, always relative to the surroundings `[S:LDB-comp]`: height (a tall tower among low roofs), density (an open court ringed
  by tight buildings), orientation (one element rotated off the grid), shape (a round hall among rectangles). Bigger, more unusual masses read as more
  important; the most important programme should shape the space around it `[S:LDB-mass]`. The most important space gets the main set piece.
* **Landmarks** must be unique, memorable and useful for orientation; tall landmarks work when placed in the distance with a wide sightline; frame
  them through gates/doorways `[S:LDB-comp][S:LDB-way]`.
* **Vista and approach**: give an exceptionally deep overview of the next area before a complex space, reached by a deliberate approach path
  `[S:LDB-comp]`.
* **Lynch's five**: paths, edges, districts (areas with shared character), nodes (junctions/squares), landmarks `[S:LDB-way]`. Give each sect district
  its own roof colour, terrain material and vegetation `[D]`.
* **Attention**: players look where they move, do not look up unless something draws the eye, and notice contrast in colour, shape, light and motion
  `[S:LDB-way]`. So put motion (waterfalls, banners, particles) and light at the things that must be seen, and place the summit palace on the axis of
  approach rather than overhead `[D]`.
* **Massing**: additive massing (many articulated volumes) feels human-scaled; subtractive / continuous massing feels monolithic. High readability =
  simple shapes in clear groups `[S:LDB-mass]`. Use articulated halls on a monolithic mountain `[D]`.
* Chinese site logic to combine with the above: south-facing axis, water in front, mountain behind, screen wall facing the gate, rank rising along the
  axis `[S:WK-cn]`. Monastery order: gate, hall of the heavenly kings, great hall, accommodation at the sides `[S:WK-cn]`.
* Floating islands `[S:MHOW]`: the underside is half the build (no "pancake"); uneven foundation heights; solid mixed stone core, not a hollow shell;
  gaps and overhangs; hanging vines; cliffs, caves and hanging gardens underneath; build at y 120-150 with 50+ blocks of clearance; small central
  lake; waterfalls off the edge. Shape recipe `[D/GK]`: top = low-relief heightfield; underside depth = 0.8-1.4 x radius at the core falling as (1 -
  r/R)^0.6, multiplied by ridged noise, plus 3-7 stalactite cones (radius 2-5, length 8-25) and 2-3 broken-off satellite rocks; strata and light-based
  gradient as in section 2, darkest at the bottom tips; roots, hanging roots, vines and dripstone under the rim.

## 9. The video (Axiom guide)

`https://www.youtube.com/watch?v=1QF-aSqWukU` = "Axiom Full Guide: Minecraft's BEST Building Mod", channel Ash's Den, published 2025-01-07, 1 h 51 min
`[S:YT]`. **Transcript not obtainable** (the caption track returned empty; three transcript services returned nothing or 403), so nothing here is from
the spoken content. The description's chapter list is a checklist of pro tooling `[S:YT]`: builder mode (move, clone, stack, smear, extrude, erase,
symmetry); editor tools: box / freehand / lasso / magic select, **tool masks** (39:25), painter, **noise painter** (57:15), script brush, **gradient
painter** (1:03:02), freehand draw, **sculpt draw**, **rock** (1:07:04), weld, melt, stamp, shape, path, floodfill, fluid ball, **elevation**
(1:26:44), **slope**, **smooth**, **distort**, **roughen**, **shatter**, extrude, modify; operations: fill, replace, type replace, **autoshade**
(1:44:38), drain, waterlog, smoothsnow, simulate gravity, hollow, fill gaps, colour field. What those tools do is taken from the Axiom documentation
and folded into sections 1.2 and 2 `[S:AX-*]`.

## 10. Not accessible / thin sources

* **worldpainter.guide**: loads, but Brushes, Mountain tool, Painting Mountains, Adding Forests, Default Layers, Custom Object Layers, Custom Ground
  Cover, Default / Custom Materials, Global Operations and Import From Height Map all say only "This page is not finished". Only "Raising Terrain" has
  content; WorldPainter facts here come from the official trac wiki and a third-party workflow page.
* **YouTube transcript**: not obtainable (section 9).
* **mchistorybuilder.com**: reachable, but it is a set of parametric generators (91 tools), not surveyed historical plans. No fixed plan of a specific
  Asian building exists as text; the palace tool has no Asian palaces, the bridge tool no Asian presets; per-layer tables render client-side and were
  not readable. Formulas and worked examples come from its pagoda, Asian buildings, roof, tower-roof, bridge and garden pages.
* **book.leveldesignbook.com**: loaded; it has no text on silhouettes, parti or verticality (several sections are TODO stubs) and argues against
  leading-line / shot composition.
* Blocked (403): planetminecraft.com (all tutorials), web.archive.org, medium.com (PearlescentMoon transcription), subscription.packtpub.com
  (octagonal pagoda), architecturasinica.org, youtubetotranscript.com. 405: sportskeeda.com. Timeout: minecraft.net landscaping article. 404:
  minecraft.wiki Tutorial:Architectural_styles. Auth wall: Heritage Science paper on Ming-Qing proportions. Empty: scispace PDF, palettinator (JS
  only), a Google Docs terraforming export.
* Loaded but without the requested numbers: Wikipedia Dougong, Yingzao Fashi, Ancient Chinese wooden architecture; grabcraft pagoda (layers are
  images; only size 16 x 21 x 16); gamersky tutorials (key steps are images, only captions readable).
* Weakest-evidence areas, tagged `[GK]` / `[D]` above: eave overhang ratios, hip-and-gable setbacks, waterfall dressing, tree dimensions, 1.21
  palettes.

## Sources

* WorldPainter: WPG-raise https://worldpainter.guide/raising-terrain.html (index https://worldpainter.guide/introduction) | WP-brush
  https://www.worldpainter.net/trac/wiki/CustomBrushes | WP-obj .../trac/wiki/CustomObjects | WP-faq .../trac/wiki/FAQ | WP-api
  .../trac/wiki/Scripting/API | WP-cave .../trac/wiki/CavesAndTunnels
* PS-gen / PS-custom / PS-river https://polystruct.github.io/creative/worldpainter/generation.html , .../custom.html , .../rivers.html | WM
  https://forum.world-machine.com/t/how-to-export-world-machine-maps-into-worldpainter/4722
* WorldEdit (base https://worldedit.enginehub.org/en/latest/): WE-brush usage/tools/brushes/ | WE-gen usage/generation/ | WE-expr
  usage/other/expressions/ | WE-region usage/regions/regionops/ | WE-mask usage/general/masks/ | WE-pat usage/general/patterns/ | WE-cmd commands/ |
  WE-clip usage/clipboard/
* Axiom (base https://axiomdocs.moulberry.com/): AX-rock tools/drawing/rock.html | AX-sculpt tools/drawing/sculptdraw.html | AX-elev
  tools/heightmap/elevation.html | AX-slope tools/heightmap/slope.html | AX-dist, AX-rough, AX-shat tools/manipulation/distort.html, roughen.html,
  shatter.html | AX-noise, AX-grad tools/painting/noisepainter.html, gradientpainter.html | AX-mask editor/windows/toolmasks.html | AX-ops
  editor/mainmenubar/operations.html
* YT https://www.youtube.com/watch?v=1QF-aSqWukU (title, description, chapters only)
* mchistorybuilder (base https://mchistorybuilder.com/en/): MHB-pag pagode/ | MHB-asia aziatisch/ | MHB-roof zadeldak/ | MHB-tower dak/ | MHB-bridge
  bruggen/ | MHB-garden tuinen/
* Level Design Book (base https://book.leveldesignbook.com/process/): LDB-comp blockout/massing/composition | LDB-mass blockout/massing | LDB-way
  blockout/wayfinding | LDB-metrics blockout/metrics | LDB-typ layout/typology
* MCW-roof https://minecraft.wiki/w/Tutorial:Roof_construction_guidelines
* Gamersky builder tutorials (Chinese): GS-5bay https://www.gamersky.com/handbook/201707/923446.shtml (+ _2.._4) | GS-hall .../201605/757398.shtml (+
  _2.._4) | GS-intro .../201408/456592.shtml (+ _2, _3) | GS-tang .../201706/921460.shtml
* EC https://ender-chest.com/building/minecraft-terraforming-landscaping-guide | BB https://blockblend.app/guides/minecraft-terrain-gradients | MGB
  https://minecraftgradient.blog/deepslate-to-stone-gradient/ | WHT
  https://minecraft.wonderhowto.com/how-to/terraform-your-minecraft-world-with-natural-looking-mountains-0135554
* DL-tree / DL-house https://diamondlobby.com/minecraft/how-to-build-custom-tree-in-minecraft/ , .../how-to-build-japanese-house-minecraft/ | LAS
  https://lasagnaes.github.io/howTo | 4NP https://www.4netplayers.com/en/blog/minecraft/minecraft-build-your-own-trees | MHOW
  https://minecraft.how/blog/post/how-to-build-floating-island
* KABIR https://ejournal.um.edu.my/index.php/jdbe/article/download/5319/3112/12123 (Kabir 2012, after Liang Sicheng 1984) | CMU
  https://www.andrew.cmu.edu/user/ramesh/projects/fengshui/construction/index.html
* Wikipedia: WK-hip https://en.wikipedia.org/wiki/East_Asian_hip-and-gable_roof | WK-taihe .../Hall_of_Supreme_Harmony | WK-fogong
  .../Pagoda_of_Fogong_Temple | WK-jp .../Japanese_pagoda | WK-cn .../Chinese_architecture
