# World build references: East-Asian / cultivation-sect temple complexes

Gathered 2026-12-14. Purpose: private visual comparison for the world build, and a licence check of free schematics.

* The images in the sub-folders are **publicly displayed preview images**, kept for private reference only. They stay
  the copyright of their authors. Do not publish them, do not put them in the resource pack or on the website.
* Nothing was purchased, no account was created, no schematic / world / zip file was downloaded.
* `manifest.json` lists every image (file, source page, image URL, credit, size, SHA-1) and everything that could not
  be retrieved.
* All block dimensions below are **estimates read from the screenshots** (block counting on perspective views is
  inexact; treat them as +-20 %). Block identifications are what the textures and colours show; where two blocks cannot
  be told apart at the available resolution, both are named.

## 1. What was retrieved

| # | Build | Folder | Images | Page |
|---|---|---|---|---|
| 1 | Kaminari full map (E-Magination) | `kaminari/` | 11 (7 gallery + 4 video stills) | retrieved |
| 2 | Floating Imperial Temple - Spawn (ZenBuilds) | `imperial-temple/` | 1 | retrieved (second plain request; the first got a Cloudflare 403) |
| 3 | Temple of Heavenly Dragon (130RED) | `heavenly-dragon/` | 4 | retrieved |
| 4 | The Peach Blossom Spring (EpicWork) | `peach-blossom/` | 5 (`05` is the same picture as `01`) | retrieved |
| 5 | Return Bridge (IcEraBbit) | `return-bridge/` | 16 | retrieved |
| 6 | Asian Epic Palace (McSky x Lubyonly), BuiltByBit | `asian-epic-palace/` | 0 from BuiltByBit | **not retrieved**: Cloudflare bot check (HTTP 403 through WebFetch and curl). Not circumvented. |
| 7 | YouTube video of the same build | `asian-epic-palace/` | 4 (max-res thumbnail + 3 auto stills) | retrieved; **transcript not obtainable** |
| 8 | Oriental Prison Mine 160x180 (Minecraft-Premade) | `oriental-prison-mine/` | 4 | retrieved |

Total: 45 images, 15.5 MB, largest file 1.3 MB. Five Kaminari PNGs and one WebP were converted to JPEG (quality 93).

Not retrieved:

* The BuiltByBit page of build 6 and its whole gallery (bot check).
* Two images embedded in the Return Bridge description (a banner and the author's map of the build, hosted on
  `sinaimg.cn`): HTTP 403 from the image host.
* The transcript of video 7: YouTube lists an auto-generated English caption track, but the public caption endpoint
  returned an empty body. Nothing about the spoken/shown content is invented below; the analysis uses the four stills.
* Planet Minecraft only shows one 800x450 picture for build 2; no larger variant exists at a public URL that answered.
* Planet Minecraft "large" pictures of builds 4 and 5 are 1280 px wide; that is the largest size the site serves.

## 2. Source facts and terms

### 2.1 Kaminari: Full map + parkour + bossarena

* URL: https://mcmodels.net/products/15352/kaminari-full-map-rise-of-the-machines-v3
* Author: Endesman / E-Magination (MCModels vendor, "Rise of the Machines" series). The cover picture also says
  "Licensed by VToku" and "Made for Model Engine & Minecraft Java".
* Price: USD 15.00 (also in a bundle with the boss model, USD 55.25). Published 2025-11-20, updated 2026-04-21.
* Size: 1200x1200, has interiors, "5 main locations", parkour between the islands, boss arena. File format and
  Minecraft version are not stated on the page. Product video: https://www.youtube.com/watch?v=g5lrhNyRKqk
  ("Kaminari: Full map render", 9 min 47 s; the stills show "Shaders (BSL)" and "Without shaders" segments).
* Terms: no product-specific licence. The MCModels general terms apply: "Purchases of assets from MC Models gives you
  license to use commercially in-game. You are prohibited from redistributing the resource unless given permission."
  The licence is "limited, revocable, non-exclusive, non-sublicensable and non-transferable"; it forbids sharing source
  files, re-selling, and claiming the assets as your own.
* Meaning for us: buying it would give a commercial in-game licence, but this document only uses its pictures as
  reference. Do not copy the build block-for-block from screenshots; use it for proportions, palette and technique.

### 2.2 Floating Imperial Temple - Spawn

* URL: https://www.planetminecraft.com/project/floating-imperial-temple-spawn/
* Author: ZenBuilds. Builders RoLLiB and _Xplore_, render by Sedovtop1st. Posted 2024-07-24, 100 % complete.
* Description: "some part of the city and the temple broke off from the land and began to exist separately".
* Download: none on the page (showcase only). Dimensions, version and terms: not stated.

### 2.3 Temple of Heavenly Dragon

* URL: https://www.minecraft-schematics.com/schematic/26248/
* Author: 130RED (links to a Patreon). Posted 2025-09-10. Category Towns, theme Asian, size "Huge".
* Map type Spawn / Lobby, 503x503 (285 Y), built on 1.21.4, supports 1.21 and higher, formats .litematic / .schem /
  world. Screenshots taken with Complementary Reimagined shaders.
* Price: "This creation is marked as 'non-free', meaning you'll need to make a payment or purchase a subscription to
  download it."
* Terms: none on the page. Site terms: "All schematics on this site are copyright their original authors."

### 2.4 The Peach Blossom Spring

* URL: https://www.planetminecraft.com/project/minecraftepicworkthe-peach-blossom-spring/
* Author: EpicWork (Chinese build team). Posted 2015-02-24. 3D Art category. Cinematic:
  https://www.youtube.com/watch?v=cgdUfGsTujs
* Description: a build after Tao Yuanming's "Peach Blossom Spring"; the team says the aim was atmosphere ("a
  three dimensional Chinese painting") rather than historical accuracy. The video used a modified SEUS 10.1 shader and
  a modified Faithful 32x pack.
* Download: none. Several commenters ask for one; none is offered. Terms: none.

### 2.5 Return Bridge

* URL: https://www.planetminecraft.com/project/return-bridge/
* Author: IcEraBbit (China). Finished 2015-09-02, posted 2015-11-07. A "Xianxia" project.
* Download: free, "Downloadable Map" through a Planet Minecraft mirror link to MediaFire. 10.4k downloads.
* Terms: **none**. A commenter asked "could i use this on a server?"; no answer from the author is visible.
  Classification: not clearly licensed.

### 2.6 / 2.7 Asian Epic Palace (McSky x Lubyonly)

* BuiltByBit URL (not readable): https://builtbybit.com/resources/asian-epic-palace-mcsky-x-lubyonly.98527/
* Video: https://www.youtube.com/watch?v=pSagb_fkHaU , title "Minecraft Asian Epic Palace - FREE Map & Schematic
  Download | McSky x Lubyonly", channel 天空藍mcsky, published 2026-03-16, 3 min 14 s.
* From the video description: the build is called Sanzu River Residence (三途川民居), a collaboration with Lubyonly;
  "Free Download Available", "Minecraft Java World Save Included", download on BuiltByBit under the same title, game
  version Java 1.20.x, recommended shader Photon V1.2a.
* Price / terms: free according to the video. The licence could not be read because the BuiltByBit page is behind a
  bot check. BuiltByBit free resources normally carry the site's "Free EULA"; its wording has to be read on the
  listing itself (see section 5.3). Until then: **not verified**.

### 2.8 Minecraft Oriental Prison Mine (160x180)

* URL: https://www.minecraft-premade.com/downloads/minecraft-oriental-prison-mine-160x180/
* Seller: Minecraft-Premade (the builder is not named; the render carries an "NH" watermark). Released 2023-05-24.
* Price: USD 5.00. Format: .schematic. 160x180, mine area 40x40, a spawn room and a shop inside the two towers.
* Terms: the site terms only cover accounts and payment ("Any purchase made from Minecraft-Premade is
  non-refundable."). No usage licence is stated.

## 3. Architectural analysis

### 3.1 Kaminari (most important reference)

Pictures: `01` cover (2762 px), `02` top-down map, `03` arena axis, `04` arena through cherry canopies, `05` palace
island in cloud, `06` overgrown mountain village, `07` gate island, `08`-`11` video stills (`10`, `11` are without
shaders and show the true block colours).

**Overall composition (from the map, 1 px = 1 block).** Five floating islands on a 1200x1200 canvas, arranged as a
cross around a small central garden island, joined by thin parkour / bridge lines of 150-250 blocks:

| Island | Footprint (blocks) | Content |
|---|---|---|
| West: palace city | about 380 x 480 terrain, compound about 270 x 300 | walled palace on an east-west axis, D-shaped (horseshoe) double gallery wall on the east end, red processional way, 20+ roofed volumes, water court in the north-west, round pavilion terrace in the south-west |
| Centre: garden | about 110 x 270 | one small hall, flower fields, two rows of cherry trees |
| North: mountain | about 330 x 240 | grey peak, one long hall with ponds, gate (picture `07`) |
| East: boss arena | ring about 420 across | square arena platform about 90 x 90 with a round disc about 65 across, surrounded by four islands (two cross-plan temple islands about 200 x 150, one long hall island about 70 x 180, one entry island), all tied to the platform with rope bridges |
| South: village | about 330 x 270 | 6-8 dark-roofed halls on terraces, ponds, stairs, heavy overgrowth (picture `06`) |

Each island has one job and one landmark. The islands are far enough apart that every one reads as a silhouette
against sky, and close enough that the next landmark is always visible.

**Hero temple (arena axis, `01`, `03`).** Strictly symmetrical. About 85-95 blocks wide across the lower wings, body
about 45 wide, about 85-95 tall from podium to finial.

* Podium: two plain stepped terraces, 8-10 high, pale sandstone / smooth quartz, almost no detail. The calm base makes
  the busy roofs readable.
* Ground storey: white-grey stone piers (calcite / diorite / quartz, light grey trim) carrying everything above, red
  columns, and one round-arched red door about 11 wide and 13 high with a nested gold-brown arch above it.
* Roof stack: five tiers. Only 2-4 blocks of dark wall (deepslate / blackstone / dark wood with small glowing lattice
  windows) show between tiers: the roofs take about two thirds of the height.
* Every eave has a 3-4 block thick layered fascia: alternating one-block courses of dark brown, gold-yellow and cream
  (dark oak / spruce, yellow terracotta or stripped bamboo / birch, sandstone). This "bracket band" is the signature
  detail of the whole map and appears on every building.
* Roof surfaces are a light mint teal on the hero building and a darker teal on the side buildings. Without shaders
  (`10`, `11`) they are a saturated teal with visible horizontal courses: oxidized cut copper and / or prismarine
  bricks for the light tiers, dark prismarine or warped planks for the dark tiers (not separable at this resolution).
  Stairs and slabs are laid in diagonal courses so the slope shows a tile rhythm.
* Gables: each tier carries small triangular dormer gables with ivory pediments and a gold motif, placed left and
  right, plus a central bowed (undulating, karahafu-like) gable over the entrance that is repeated on two tiers. The
  gables break every long eave line into 3-5 parts.
* Crown: the top roof turns into a steep truncated pyramid with ivory vertical ribs, antler-shaped ivory finials on
  both sides and a central spire with a blue and red jewel. Ivory = bone block / quartz / birch.
* Side wings: two-tier wings on both sides are cantilevered over the void on dark stone brackets. Their eave corners
  turn up by 3-4 blocks over the last 5-6 blocks of the eave.

**Arena platform.** A square box about 90 wide. Top: sandstone border, concentric rings (white disc, then orange, red
and brown terracotta rings). Sides: red lacquer wall with a recessed gold lattice grid, cream cap course, stone base.
It is deliberately simpler than the temple behind it.

**Side temples (`03` left and right, `04`).** Asymmetrical piles of 3-4 storeys, about 35-45 tall. Dark teal roofs
with brown ridge beams and stepped bargeboards; walls of dark grey stone with stepped stone buttresses; vertical red
banners with cream borders; blue gem accents; rows of small gold lattice windows; long low galleries connecting to
neighbouring roofs. A huge stone arch cantilever carries part of the left temple.

**Palace city (`05`, `11`).** The D-shaped enclosure is a double gallery: two concentric curved teal roofs, between
them a cream band and a window arcade with gold lattice. Inside, hipped roofs with a steep upper slope that flattens
towards the eave, dark brown hip ridges and cream ridge caps. A red carpet stair rises on the axis to the throne hall.
Yellow, light blue and red ribbon swags hang between roofs. Behind the compound stands a two-tier red gate of 60+
blocks height with columns about 6 thick, a teal roof and a row of curled ridge ornaments.

**Gate island (`07`).** A two-roofed ceremonial gate about 75 wide. Four red front columns about 3 x 3 and 22-25
tall with gold bands and carved cloud brackets (red and dark red: red nether brick / red terracotta / mangrove). Two
bracket cornices 4-5 thick. Low-pitch teal roofs with the ends turned up 2-3 blocks. An attic storey with a gridded
window band between the roofs, three ivory pediments on the lower roof. Hanging banners in orange, teal, red and
yellow, vines, and a small red torii nested on the axis below. Stone stair with solid abutments on the axis.

**Terrain.** Islands are flat or gently terraced on top and taper below into an inverted, lobed cone about half as
deep as the island is wide. Cliff faces are a grey gradient (stone, andesite, cobblestone, tuff, light grey) with a
white lip (calcite / diorite) under the grass. The texture is not noise: it is drawn as horizontal, swirling contour
bands 1-3 blocks high, like strata, and the lobes overhang. The palace island has pale cliffs with vertical fluting.
Thin blue waterfalls drop from the rims. Green vine ropes hang as catenary swags below and between islands.

**Ivory spires.** Curved, tapering white tusks or ribs, 20-60 tall and 3-6 thick, rise from the island rims and lean
inward around the arena like a rib cage; on the gate island they fan outward like wings. They frame views and make
the islands unmistakably fantasy without adding more buildings.

**Vegetation.** Giant cherry trees 35-50 tall with S-curved dark trunks 4-6 thick and wide, flat, cloud-shaped
canopies 40-60 across (cherry leaves / pink). On the palace and village islands the canopies are lilac-purple and cut
into separate bonsai pads. Green bonsai trees with thick spiralled trunks (about 35 tall) flank the gate. Conifers
are custom layered cones 15-30 tall, plus narrow cypress columns about 5 wide, mixing dark and light leaves. Round
bright-green shrubs sit on terraces. Moss and vines cover the village roofs.

**Lanterns and atmosphere.** The negative space above the arena is filled with floating sky lanterns: six to eight
giant paper globes 15-20 across (glowing cream body, orange ribs in a panel pattern, red tassels 6-10 long) and
dozens of small 3 x 3 x 5 lanterns at staggered heights forming an arc. They give depth cues, warm light and motion
to an empty sky. Renders use warm low sun, volumetric cloud and haze (BSL).

**Why it looks professional.**

1. One axis, one hero. The temple sits on the axis and is framed symmetrically by the arena, two cherry trees, two
   side temples and the rib spires.
2. A six-colour palette used everywhere: teal roofs, gold-brown bracket bands, dark walls, red accents, ivory
   ornaments, grey-white stone. No building introduces a new colour.
3. Roof-dominant proportions: many thin tiers, little wall.
4. Every long line is broken (gables, dormers, banners) and every surface has depth (recessed walls, projecting
   brackets, cantilevers).
5. Plain podiums and plain arena under ornate roofs: detail is concentrated, not spread evenly.
6. Terrain is designed (contour bands, lobed undersides, white lip), not noise.
7. Trees and lanterns are sized to the buildings, so nothing looks like a vanilla tree next to a 90-block temple.

### 3.2 Floating Imperial Temple - Spawn

One 800x450 render (`01`), so details are coarse.

* **Composition:** a main island with a pyramidal cluster of towers, ringed by a dozen broken-off fragment islets at
  different heights; warm cloud fog hides all undersides. About 8-10 roofed structures; three dominant towers.
* **Buildings:** tall, plain, pale masonry shafts (white / light grey: quartz, calcite, diorite or white concrete), 20
  to 30 high, crowned by pagoda tops with red roofs, dark eave lines and yellow-gold corner accents. The tallest
  pagoda at the back has about seven tiers. Lower left: a terraced village of red-roofed two-storey houses.
* **Roofs:** short, strongly flared tiers; each tier is only 2-3 blocks high with a 2-block overhang; corners tipped
  with gold.
* **Landmarks:** a huge pink cherry tree (canopy of stacked cloud pads, 40+ across) on its own island, a circular
  white platform with a grid floor (about 35 across), a dragon statue on a dark rock in the foreground, a giant sword
  planted in a far islet.
* **Terrain:** islets are bundles of vertical grey columns (basalt-like), flat grass tops.
* **Vegetation:** many small yellow-green round trees (ginkgo / autumn look) that contrast with the red roofs.
* **Lesson:** white shafts + red roofs + yellow foliage is a three-colour scheme that reads at any distance. The
  fragment islets sell the "broke off from the land" story cheaply.

### 3.3 Temple of Heavenly Dragon

Pictures: `01` overview, `02` main temple, `03` slope with stairs, `04` cliff, waterfall and lake.

* **Composition:** 503x503 and 285 high. One central mountain crowned by a colossal temple, about a dozen satellite
  islets in a ring, all in a pale misty lake. Rope bridges join the islets. 40+ small pagodas and stupas (2-4 tiers,
  5-9 wide) are sprinkled over the slopes at every height, which gives scale and a lived-in look.
* **Main temple:** a cross-shaped cluster: a central tower and four corner towers. Walls are near-black vertical
  shafts 40-50 high with vertical ribs (deepslate / blackstone / basalt), with almost no windows. All colour is in
  the roofs.
* **Roofs:** orange-brown to brick-red with a woven texture (cut copper family and / or granite, red sandstone and
  acacia; the flat tops are green patina panels with grey railings, which suggests copper). Three stacked tiers per
  tower, each 4-5 high with a 3-4 block overhang, dense brackets below. The top roof is a concave hip-and-gable:
  steep at the ridge, flaring out, with four horn-like corner finials rising 10+ blocks and a central spire.
* **Detail:** a small lantern hangs on a chain from every eave corner; rows of warm lights sit under every eave.
* **Terrain:** dark blue-grey rock (deepslate, stone, andesite, tuff) in vertical streaks and pillars, mossy ledges,
  zigzag stairs lit by lanterns, a stone arch with a dragon-head rock, waterfalls through arches, a wooden rope
  bridge over a pale shallow lake.
* **Vegetation:** very dense. Custom bamboo 15-25 tall in lime, azalea and flowering azalea masses, dark conifers,
  pink accents. Green covers perhaps 60 % of the mountain; buildings peek out of it.
* **Lesson:** dark walls + one warm roof colour + saturated green. Verticality comes from shafts and rock pillars.
  The swarm of tiny pagodas is a cheap way to make a mountain feel inhabited.

### 3.4 The Peach Blossom Spring

Pictures: `01` (= `05`) harbour street, `02` lake, `03` cliff statue, `04` hillside village. Built in 2015 (pre-1.9
block set), so it shows what composition achieves with few blocks.

* **Composition:** a Chinese landscape painting: karst peaks, a lake, a village climbing the slopes, one tall pagoda
  as the vertical accent, a ring-shaped fort as the secondary accent. Nothing is on a grid; every house follows the
  contour.
* **Buildings:** 30+ small two-storey timber houses, 7-11 wide, many on stilts. A seven-tier slim pagoda about 55-60
  tall. A circular courtyard building about 45 across. A covered arch bridge with gold lattice that spans a gap and
  frames the view (`02`). A white giant figure about 60 tall carved into a cliff (`03`).
* **Roofs:** dark purple-brown (nether brick stairs and slabs), simple hip-and-gable, modest upturn of 1-2 blocks.
* **Walls:** dark wood frames (spruce / dark oak) with white infill panels; yellow wooden lattice balustrades with
  square meander patterns; white stone lanterns on stair landings.
* **Accents:** red lanterns in vertical strings on every house, a long red ribbon swag across the harbour.
* **Terrain:** pale yellow and white peaks (sandstone / end stone, quartz / snow) terraced in one-block contour steps
  with grass and dirt patches; grey-white cliffs on the right in `04`; waterfalls on several terraces; deep blue lake
  with a canopied boat.
* **Vegetation:** Huangshan-style pines: thin crooked trunks, flat horizontal leaf pads, leaning out from cliffs,
  15-30 tall. Peach trees: dark trunks, canopies of pink wool mixed with pink stained glass, which makes them airy.
* **Lesson:** atmosphere comes from landscape first. Small simple houses repeated along contours, one tall accent,
  two tree species with strong characteristic silhouettes, and one accent colour (red) are enough.

### 3.5 Return Bridge

Pictures: `01`-`04` renders of the whole build, `05`-`16` in-game shader shots of halls, courts and gardens.

* **Composition:** a single idea: a colossal three-arch humpback bridge rising from the sea with a palace city on
  its deck. The halls step up the slope in terraces to a pagoda at the apex, so the whole build has a pyramidal
  outline (`02`). Strict symmetry about a central cascade and stair flanked by tall conifers.
* **Bridge:** pale stone spandrels with enormous inlaid characters and jade-green round medallions; arches about 60
  wide; red parapet wall with a yellow tiled coping along the whole length.
* **Buildings:** about 20-25 halls, mostly 2-3 storeys, in axial courtyards; one square seven-storey pagoda about 25
  wide and 70 tall (`03`, `06`, `08`).
* **Roofs:** yellow glazed look built from sandstone stairs and slabs (`05` shows the slab stepping clearly), dark
  wood undersides with two or three courses of upside-down stairs as brackets, raised hip ridges, small gold ridge
  ends. The slope is concave and the corners rise 2-3 blocks. Eaves overhang 3-4 blocks.
* **Walls:** red columns and red panels, dark lattice windows backlit warm, blue-green painted beam bands under the
  eaves (`16`).
* **Bases:** grey brick podiums 3-5 high with white balustrades and wide white stairs (`14`); light grey paved
  courts with lawns and rectangular pools (`10`, `12`).
* **Vegetation:** custom conifers 25-35 tall with drooping boughs, large round-crowned broadleaf trees, bamboo
  clumps, red flowers. Planting is formal near the axis and loose in the side gardens.
* **Lesson:** the classic imperial scheme: yellow roof, red body, white-grey base, green trees. A terraced, stepped
  arrangement of ordinary halls becomes monumental through repetition and a single apex.

### 3.6 Asian Epic Palace / Sanzu River Residence (stills only)

Pictures: `01` thumbnail (day), `02`-`04` automatic stills. Four small pictures, so this is a partial reading.

* **Character:** an extremely ornate Japanese-fantasy bathhouse town, not a calm temple.
* **Roofs:** pale yellow (birch / bamboo planks or sandstone family) with very thick, layered, wave-shaped
  bargeboards: bowed gables nested inside each other, 3-5 blocks thick, and one huge ski-jump eave that sweeps out
  15+ blocks (`03`, `04`).
* **Walls:** dark timber frames with polychrome infill in pink, magenta, purple and white; red lantern dots; lattice
  windows. A tall round multi-tier tower in dark wood stands behind the main gable. White cloud sculptures float in
  the sky.
* **Night (`04`):** hundreds of lantern posts and glowing facade panels; the build is designed to be seen lit.
* **Ground:** terraced grass in one-block steps, a moat, wooden decks.
* **Lesson:** useful for bowed-gable construction and for lighting density. Its colour count is far too high for a
  readable sect complex; take the technique, not the palette.

### 3.7 Oriental Prison Mine (small, cheap, simple)

Pictures: `01` render, `02`-`04` in-game.

* **Composition:** 160x180. Two identical three-tier towers behind a 40x40 mine pit, a torii on the axis, floating
  rock arches around the rim.
* **Towers:** about 11 x 11 and 25 tall. Red timber frame, white panels, trapdoor / ladder lattice windows, rough
  stone plinth of stacked stairs. Roofs are grey stone-brick slabs with a shallow pitch, little curvature and thin
  eaves.
* **Other:** red torii with a dark green curved cap, red ball lanterns floating with tassels, white paper lanterns.
* **Terrain:** mushroom-shaped overhanging rocks, white-grey with orange-brown strata caps, golden dry grass (a warm
  biome grass tint).
* **Lesson (mostly negative):** a strict three-colour scheme and a tinted biome make even a simple build pleasant,
  but flat thin roofs, wall-dominant proportions and vanilla-scale trees are exactly what separates this from 3.1.

## 4. Lessons across the references

**Palette.** Every strong reference uses one roof colour, one body colour, one base colour and one or two accents:

| Build | Roof | Body | Base / rock | Accent |
|---|---|---|---|---|
| Kaminari | teal (copper / prismarine) | dark stone and wood | grey-white stone | red, gold-brown bands, ivory |
| Imperial Temple | red | white shafts | grey columns | yellow foliage, gold |
| Heavenly Dragon | orange-brown (copper) | near-black shafts | blue-grey rock | lantern orange, bamboo green |
| Peach Blossom | purple-brown | dark frame, white panels | pale yellow / white karst | red lanterns, pink blossom |
| Return Bridge | yellow | red | white-grey | jade green, blue beam bands |

For this project (jade, gold, ivory, celestial purple) the Kaminari scheme maps almost directly: jade-teal roofs, gold
bracket bands, ivory ornaments and spires, dark walls, purple tree canopies.

**Proportions.**

* Roofs dominate. Between tiers show 2-4 blocks of wall, not 6-8.
* Eaves overhang 3-4 blocks on halls of 20-45 width; the eave fascia is 3-4 blocks thick and layered.
* Hero buildings are 80-95 tall on plain podiums 8-10 high; secondary halls 35-45; houses 10-15; filler pagodas 5-9
  wide.
* Gate columns are 3 x 3 and 22-25 tall; a 1 x 1 post never carries a big roof.

**Roof construction.**

* Concave profile: steep at the ridge (full blocks / stairs), flattening to slabs at the eave.
* Corner upturn: over the last 5-6 blocks the eave rises 2-4 blocks in slab steps; dramatic buildings add a finial
  that continues the curve another 5-10 blocks.
* Hip ridges and main ridges are a different, darker or lighter block, one block proud of the surface.
* Long eaves are interrupted by dormer gables or a central bowed gable every 10-15 blocks.
* A bracket band under every eave: alternating courses and upside-down stairs, two or three courses deep.
* Roof surfaces show a course rhythm (diagonal stair / slab lines), never one flat plane.

**Facade depth.** Columns stand 1-2 blocks in front of the wall, windows are recessed lattice with light behind,
upper storeys step back, wings cantilever on brackets. Podiums and arena floors stay plain.

**Terrain.**

* Floating islands: flat or terraced top, white lip under the grass, lobed inverted cone below, about half as deep
  as wide, with overhangs.
* Rock texture is directional: horizontal contour bands (Kaminari), vertical columns (Imperial Temple, Heavenly
  Dragon) or one-block terrace steps (Peach Blossom). Random block noise appears in none of them.
* Two to four related rock blocks in a gradient, darker downward.
* Waterfalls from rims, vine swags below, rope bridges between islands.

**Vegetation.** Custom trees only. Three recurring forms: giant blossom trees with curved trunks and cloud-pad
canopies (35-50 tall), layered conifers and narrow cypress columns (15-35), and flat-padded cliff pines. Plus bamboo
masses and round shrubs. Tree size scales with the buildings.

**Atmosphere.** Lanterns everywhere: at eave corners, in strings, and floating in the sky to fill empty space.
Banners and ribbon swags add colour without adding buildings. Cloud or fog hides island undersides and the void.

## 5. Free schematics: licence check

Strict rule used: a candidate only counts as usable when its terms explicitly allow the use. "Free download" alone is
not a licence. No file was downloaded; formats and contents come from the listings and repository file lists.

### 5.1 Clearly licensed

| Candidate | Author | Format / version | Terms (quoted) | Commercial server | Modification | Attribution | Download |
|---|---|---|---|---|---|---|---|
| **More Chinese Structures** https://github.com/Silicon23/MoreChineseStructures and https://modrinth.com/datapack/more-chinese-structures | Silicon23 | vanilla data pack with 143 structure `.nbt` files, MC 1.21 / 1.21.1 | MIT licence file in the repository: "Permission is hereby granted, free of charge, to any person obtaining a copy ... to deal in the Software without restriction" | yes | yes | keep the MIT copyright and permission notice with copies of the files; a line in the server credits is good practice | direct, no login |
| **Talek's Better Forest (Just Better Forest)** https://modrinth.com/datapack/taleks-better-forest | Talek | data pack with structure-based custom trees, MC 26.x | licence field on Modrinth: CC0-1.0 | yes | yes | none required | direct, no login |
| **Arboria: Biome Enhancement** https://modrinth.com/datapack/arboria | (Modrinth team) | world generation data pack, improved trees, boulders; current versions MC 26.x | licence field on Modrinth: MIT | yes | yes | keep the MIT notice | direct, no login |
| **4 Biome Free Assets - Starter Build Pack** https://mcmodels.net/products/14674/4-biomes-assets-free | Durtaf | world file, WorldEdit schematics, Axiom blueprints | "Free to use on unlimited servers"; "Resale or redistribution is not permitted"; plus the MCModels licence (commercial in-game use) | yes | for own use yes; not to resell | none stated; may not be claimed as your own | free, needs an MCModels account |
| **Structure Pack for MCEdit or WorldPainter** https://www.planetminecraft.com/project/treepack-3095300/ | Dark_Alpha_ | legacy `.schematic` (MC 1.7 era): oaks, pines, dark-oak pines, rocks, spikes | "You can use this pack any way you like."; credit: "you don't have to give me credits" | not named, but the grant is unrestricted | yes | none | Planet Minecraft download |

Notes:

* More Chinese Structures is the only East-Asian **building** set with a clean open licence. Its file list holds
  `sky_palace` (4 pieces), `tower` (3 large pieces), `castle` (2), 11 temples and shrines, Hui / Ganlan / Yaodong /
  Yurt villages (60+ pieces), Buddha statues and a fleet. It is survival world-generation content: modest in size and
  detail, far below the references in section 3. It is useful as editable filler (village houses, small temples) and
  as a legal base to rework, not as a centrepiece. Structure `.nbt` loads through structure blocks or `/place
  template`; converting to `.schem` needs a tool.
* The Modrinth-only entries (Talek's Better Forest, Arboria) state their licence in the Modrinth licence field and
  have no repository. The 26.x files may need an older release or a conversion for a 1.21.11 server. Arboria may
  define trees as generator features rather than as placeable templates.
* The Durtaf pack is medieval / natural (snow, desert, mangrove, meadow): rocks, terrain pieces and vegetation are
  the usable part.
* The Dark_Alpha_ pack is old and generic; only the rocks and conifers are relevant.

### 5.2 Open licence, but not directly usable

| Candidate | Licence | Problem |
|---|---|---|
| Ancient Structures: Chinese https://github.com/Dawn-of-Time-Project/aschinese (pagoda, temple, tulou, fort; 10 structures, MC 1.20.1) | GPL-3.0 | built with Dawn of Time mod blocks, not vanilla; copyleft terms |
| Ancient Structures: Edo Japan data pack https://modrinth.com/datapack/ancient-structures-edo-japan-dp | MIT (Modrinth field) | same mod blocks |
| Cherry Blossom Grotto https://modrinth.com/mod/cherry-blossom-grotto | CC0-1.0 on Modrinth; the GitHub repository has no licence file | Forge mod for 1.19 with its own blocks |
| Eastward Journeys https://modrinth.com/mod/eastward-journeys | CC-BY-4.0 | Forge mod 1.20.4 |
| Shrines Structures https://modrinth.com/mod/shrines | MPL-2.0 | Forge mod |

A general GitHub search (schematic repositories under CC0, CC-BY and MIT) found tools and redstone machines, but no
repository of East-Asian builds or of tree schematics with a licence.

### 5.3 Not clearly licensed (do not use without written permission)

| Candidate | Why |
|---|---|
| Return Bridge (Planet Minecraft, free world download) | no terms; a commenter's question about server use is unanswered |
| Asian Epic Palace / Sanzu River Residence (BuiltByBit, free) | licence unreadable: BuiltByBit blocks automated access |
| Other free BuiltByBit builds, for example The Green Pagoda (https://builtbybit.com/resources/the-green-pagoda.116393/) and Large Japanese Pagoda (https://builtbybit.com/resources/large-japanese-pagoda.113788/) | search results show "EULA: Free EULA", but the EULA text could not be read. Second-hand summaries say it covers unlimited projects owned by the licence holder, requires attribution and puts modified versions under the same terms. **Unverified**: the owner should read the EULA on each listing (login needed) before use. |
| Free, Japanese Spawn (Planet Minecraft, CleanSwipe) https://www.planetminecraft.com/project/free-japanese-spawn/ | "free" in the title, no terms |
| Custom Tree Repository (lentebriesje) https://www.planetminecraft.com/project/native-trees-of-europe-template-repository-1779952/ | no terms on the page as fetched |
| minecraft-schematics.com, theme "Asian" (many free Japanese castles, temples) | site terms: "All schematics on this site are copyright their original authors." No licence is granted. Download needs a login. |
| createmod.com schematics (China inspired temple, Asian dynasty, Japanese temple) | uploaders only license the site; no licence to users; Create-mod format |
| minecraft-premade.com free spawns | no usage licence; none is East-Asian |
| Paid items seen along the way (Temple Island by RedixBuilds, Simple Japanese Spawn, BuiltByBit oriental spawns, MCModels Japan lobbies) | not free; several BuiltByBit ones state "Use on any projects you own with attribution" |

### 5.4 Conclusion

* **No free, showpiece-quality East-Asian palace, temple or floating-island schematic with a clear commercial
  licence was found.**
* Clearly usable: More Chinese Structures (MIT) for small editable Chinese buildings; Talek's Better Forest (CC0),
  Arboria (MIT), Durtaf's free asset pack and the Dark_Alpha_ pack for trees and rocks.
* The most promising unverified source is BuiltByBit's free section (including build 6). It needs a person to log in
  and read the Free EULA on each listing.
* The reference builds 1, 3 and 8 are paid; buying build 1 would include a commercial in-game licence under the
  MCModels terms.
