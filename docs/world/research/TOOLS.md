# AI building tools for Minecraft worlds: research findings

Researched 2026-12-14. Question: which specialist AI building tools beat plain `build_temple()` procedural
code, and which can be integrated locally on Windows (Python 3.13, Node 24, JDK 21, Paper 1.21.11 dev server,
scripted real client) **without any paid API**.

Method: the three repositories were shallow-cloned and read (README, skill files, prompts, core source);
nothing from them was installed or executed. Web pages were read through a fetch tool that returns a summary
of each page. "Rules" are close paraphrases, not verbatim quotes. Unloadable pages are listed at the end.

| # | Tool | Free + local? | Verdict |
|---|---|---|---|
| 1 | minecraft-build-design (agent skill + `mcbuild` toolkit) | yes | adopt as the backbone |
| 2 | Moxel MCP | no (hosted, account + API key) | do not integrate |
| 3 | harrynull/mcbuild | renderer/DSL yes; agent needs an OpenRouter key | borrow the loop design |
| 4 | APT | no (OpenAI key, MC 1.17, no licence) | methodology only |
| 5 | GDMC wiki + GDPC | free, but needs a Fabric/NeoForge mod | reimplement the techniques |
| 6 | NVIDIA scene-prep blog | article | adopt inspect → author → validate |

## 1. minecraft-build-design (yimeng-YM)

https://github.com/yimeng-YM/minecraft-build-design, commit `e6b2b65` (2026-10-27), release 2.0.0.

**Licence:** MIT. Bundles three.js r185 (MIT) in the preview viewer and a Gradle wrapper (Apache-2.0). No
Mojang assets: `data/1.21.11/` holds block-state lists, registries, tags and measured per-state facts;
textures and names are read from the user's own client jar at run time. **Cost:** free, no API, no account.

**Files (97 tracked, about 1.9 MB):**

* Root: `SKILL.md`, `README.md`, `README.zh-CN.md`, `CHANGELOG.md`, `CONTRIBUTING.md`, `LICENSE.txt`,
  `THIRD_PARTY_NOTICES.md`; `.github/` (CI, packaging, skill validation).
* `references/*.md`: `api`, `delivery`, `design-guide`, `examples`, `intake`, `pitfalls`, `setup`,
  `site-and-location`, `style`, `video`, `workflow`.
* `scripts/mcb.py` (CLI), `requirements.txt`, `requirements-optional.txt`.
* `scripts/mcbuild/*.py` (package `mcbuild`): `analyze`, `browser`, `build`, `camera`, `cli`, `compat`,
  `config`, `doctor`, `fetch`, `harness`, `i18n`, `ingame`, `light`, `maps`, `materials`, `names`, `nature`,
  `nbt`, `plainassets`, `preview`, `project`, `registry`, `release`, `rotate`, `rules`, `scaffold`,
  `schematic`, `selftest`, `shapes`, `terrain`, `util`, `verify`, `videokit`, `world`.
* Under it: `data/1.21.11/` (gzipped JSON), `templates/` (`design.py`, `project.toml`), `web/` (three.js
  viewer, 758 KB minified bundle), `video/`, `harness/` (Fabric Gradle project), `vendor/atlas/` (anvil and
  Voxy readers, a prebuilt `AtlasVoxyReader.class`).

**Dependencies:**

| Capability | Needs |
|---|---|
| Core: design, rules pass, export, verify, materials, drawings, maps, preview page | Python 3.10+, numpy >= 1.24, Pillow >= 10.1 |
| Real textures in previews | a vanilla client jar of the version (found in launcher folders) |
| Headless preview screenshots | Playwright + Chromium (Python or Node) |
| Faster analysis | scipy (optional) |
| Real-client paste test | JDK 21, Litematica + MaLiLib, a display; downloads Gradle, Fabric, Minecraft |
| Voxy caches, making-of video | zstandard + Java 17; ffmpeg, edge-tts (neither needed here) |

CI covers Windows/macOS/Linux on Python 3.10 and 3.14. Python 3.15 is untested upstream; use 3.13.

### What the workflow prescribes

`SKILL.md` pipeline: cheap intake → real site data → decisions written down → design in code → automatic
checks → deliverables.

0. **Intake.** `mcb doctor --brief`, then one short round of questions for what is missing (what, where, which
   world, version). `mcb init` creates a project; the agent writes `artifacts/brief.md`: one line each for
   where, data, what, size, style, deliverables, constraints.
1. **Site data.** `[site]` source is `voxy`, `anvil` (a save folder or a bare folder of `r.X.Z.mca`),
   `schematic`, `flat` or `none`. `mcb site` writes `site.npz` and `site-map.png`. Read box: footprint plus 40
   to 80 blocks of context, from below the deepest foundation to above the tallest neighbour; up to about
   400 x 400. Read-only.
2. **Locate.** From F3+C text, coordinates, a fitted screenshot camera, or `mcb analyze` clusters. Origin,
   facing and reasoning go into the brief.
3. **Analyse and decide.** `mcb analyze --footprint WxD`: ground min/median/max, water and steep fractions,
   biome mix, clusters of player-placed blocks, flat candidates. Candidate score in `analyze.py`: cut-and-fill
   to the median height per cell + 4 x water fraction + 0.8 x vegetation fraction; windows touching builds or
   water are excluded. Decide footprint, orientation, how the build meets the ground, what must not be
   touched, and the style source (reference build statistics, photos, named palette, or biome).
4. **Design in code.** `design.py`: `B = Build(P.site())`, `F = B.frame(origin, turns)`. Design in a canonical
   orientation and rotate with `turns` (block states rotate too). Loop: `mcb design` (rules pass + drawings) →
   `export` → `verify` → `preview --shots` → look at drawings first, then 3 to 5 shots (overview, front, eye
   level, cut-away, player viewpoint) → fix. Order: massing, façades, interior, landscape.
5. **Verify.** `mcb verify` must pass; errors are design feedback to fix, not to silence.
6. **Deliver.** `.litematic` (+ Sponge v3 `.schem`), offline preview page, materials CSV, screenshots, guide;
   the reply states what was and was not verified. Scale tiers: small < 2k blocks; medium 2k to 30k (parts
   per wing/floor); large 30k to 300k (modules); huge > 300k (sector schematics, several sessions).

### What the toolkit ships

* **Design API:** `put`, `fill`, `clear`, `ground(lx, lz)`, `water_top`; composites (`door`, `bed`,
  `chest_pair`, `hanging_lantern`); shapes (`walls`, `pixel_circle`, `cylinder`, `sphere`, `dome`, gable / hip
  / pyramid / shed / flat roofs, `stair_flight`, `spiral_stair`, `arch`, `window_grid`, `foundation`,
  `pillar_down`, `level_pad`, `path`, `scatter`); nature (palm, round tree, conifer, bush, bamboo, flowers).
  **No curved or upturned-eave roof**: roofs are straight stair courses, so East-Asian roofs must be written
  on top of the Frame API.
* **Rules pass** after the script: stair corner shapes, pane/fence/wall/gate connections, waterlogging.
* **Block facts** per exact state, measured from the game: light, opacity, collision boxes, spawnable.
* **Terrain:** `ground_top` (includes trees and builds), `terrain_top` (ignores vegetation), `water_top`,
  `biome_at`, vectorised `heightmap(test)`.
* **Verification:** file decoded independently and compared with the design; valid states; connections and
  pairs; support (torches, lanterns, carpets, ladders, doors, plants on correct soil, gravity blocks); water
  and lava containment; every spawnable surface lit; walk test from `walk_start` to each target with real
  collision boxes (step <= 0.6, drop <= 3, 1.8 headroom); floating parts (26-connected components not
  touching terrain); overwritten player blocks.
* **Previews:** orthographic drawings without a browser (top, four elevations, per-layer plans); an offline
  three.js page with sky and block light, AO, day/night, layer cut; automatic views chosen by scoring sight
  lines and foreground clutter; headless shots through Playwright.
* **Export:** Litematica v7, Sponge v3 `.schem`, and `world.write_world` (a vanilla save from site + design).

### Installing as a project-level Claude Code skill

The repository root is the skill folder; the folder name must stay `minecraft-build-design`.

```
git clone https://github.com/yimeng-YM/minecraft-build-design .claude\skills\minecraft-build-design
py -3.13 -m pip install -r .claude\skills\minecraft-build-design\scripts\requirements.txt
py -3.13 .claude\skills\minecraft-build-design\scripts\mcb.py doctor
py -3.13 .claude\skills\minecraft-build-design\scripts\mcb.py selftest
```

* The clone is a nested git repository inside this one: ignore the path, add it as a submodule, or vendor a
  copy without `.git` (keep `LICENSE.txt` and `THIRD_PARTY_NOTICES.md`). Pin `e6b2b65` either way.
  README alternatives: `npx skills add yimeng-YM/minecraft-build-design`, or a release zip with SHA-256 sums.
* The profile goes to `~/.mcbuild/config.json`; set `MCBUILD_HOME` to a folder under `dev/` to contain it.
  `doctor` and `selftest` were **not run** in this research.

### Security notes

* Network only in `fetch.py` (Mojang piston servers, the `bmclapi2.bangbang93.com` mirror on request,
  `api.modrinth.com`); it refuses without `--yes` and checks hashes. `mcb ingame` makes Gradle download
  Fabric and Minecraft. `mcb video narrate` sends text to Microsoft TTS. The core path makes no network calls.
* `subprocess` for java, node, ffmpeg, gradle and `npm root -g` (`shell=True` on Windows, fixed arguments).
  `design.py` runs through `runpy` in-process with full privileges; it is the agent's own code.
* Opaque artefacts: a prebuilt `.class`, `gradle-wrapper.jar`, the minified viewer bundle.
* `mcb find-data` scans launcher folders, saves, waypoints and screenshots; avoid it and set `[site]` by hand.
* The skill text tells the agent to ask before installs, downloads or opening a game window. Nothing in it
  asks the agent to bypass permissions or send data anywhere.

### Compatibility with Windows + Paper 1.21.11

* Windows is a first-class target; bundled block data is exactly Java 1.21.11.
* Input: `source = "anvil"` on the Paper world or its `region` folder. Run `save-all flush` first; the docs
  only promise reading during play for Voxy and Bobby caches.
* Output: Sponge v3 `.schem` (WorldEdit / FAWE), or read the design in our own dev tooling. Whether
  `write_world` output loads as a Paper world was not tested. The Fabric harness is unnecessary here.
* Limits: a per-build tool with a site box of a few hundred blocks. It grades, paths and plants, but has **no
  terrain generator** (no noise, erosion, rivers).

### Techniques worth adopting

From `design-guide.md`, `style.md`, `pitfalls.md`, `delivery.md`:

1. Program before form: list spaces with sizes. Storey height 4 to 5 including the floor; corridors >= 2 wide
   in big builds; grand doors 2 x 3; a 4-block storey needs 4 steps plus a landing.
2. Massing first, checked from afar and from the usual player viewpoint; then façades, interior, landscape.
3. One main volume, secondary volumes, small elements. Never equal-sized boxes.
4. Roof overhang 1 (small) or 2 (big, stylised); slab ridge caps.
5. Wall recipe: darker base course 1 high, posts at corners and every 3 to 5 blocks, infill, top beam;
   recessed or framed windows; sills and lintels from stairs, slabs, trapdoors.
6. Every wall plane gets at least one offset element; flat one-layer walls read as cardboard.
7. Palette: 2 to 3 main materials, 1 accent, 1 light source, 1 to 2 plants. Contrast: base darkest, walls
   lightest and largest, frame mid/dark, roof dark or saturated, accent small.
8. Mix 10 to 30 % of a sibling block for texture; never randomise corners, frames or eaves.
9. One `PAL` dict addressed by role; never repeat block ids in code.
10. Pixel circles: diameter >= 7 reads round, 5 reads as a rounded square.
11. Terrain fit: gentle slope → floor 1 above the highest ground point, foundation down per column; steeper →
    terraces, retaining walls, stair flights; yard → cut and fill with a blended margin of 3; shore → plinth
    or stilts, deck 1 above water; over water → piles every 3 to 4 blocks; neighbours → distance >= 3.
12. Natural ground must ignore trees and existing builds. Light every 8 to 10 blocks of walkable surface;
    hollow roofs and attics are dark rooms, fill or light them.
13. Temples and halls: axis, symmetry, entrance hierarchy, tall interior, window rhythm. Homes: asymmetry.
14. Planting in groups of 3 to 5; trees frame views, never block the entrance; rocks anchor corners.
15. Chinese palette row: stone-brick or polished-andesite base; white terracotta or calcite walls; stripped
    mangrove or crimson columns with dark oak; deepslate-tile or blackstone stair roofs with curved corners;
    spruce trapdoor lattices; lanterns on chains; cherry, bamboo, lily pads, rocks.
16. Read block statistics of a reference build, not the picture (three visual guesses were wrong in the
    fishing-hut example). A camera placed by formula can sit inside a hill; always look at the shots.

## 2. Moxel (moxel.gg)

Pages read: `/`, `/docs`, `/pricing`, `/ai`.

**What it is:** a hosted toolbox and 3D view for AI clients; the user brings the model. The MCP server is
remote (`https://moxel.gg/mcp`, Streamable HTTP) with browser OAuth or an API key (`mx_live_…`). The "local
MCP" is a Node 20+ file that still calls the account with `MOXEL_API_KEY`; it only adds saving exports to
disk, importing local schematics and stdio transport. Maps are stored in the account, not on the PC.

| Plan | Price | Storage | Tool calls/day | Blocks/day | Terrain per call |
|---|---|---|---|---|---|
| Free | $0, no card | 150 MB, 3 worlds | 150 | 1M | 256 x 256 |
| Builder | $7.99/mo | 1 GB | 1,000 | 10M | 1000 x 1000 |
| Pro | $19.99/mo | 5 GB | 4,000 | 50M | 3000 x 3000 |
| Studio / Network | $49.99 / $199.99 | 20 / 100 GB | fair use | unlimited | 8000 / 12000 square |

An account is required on every plan.

**Tools** (docs list 55; `/ai` says 58):

* Architecture: `polygon` (extrude any footprint), `roof`, `arch`, `staircase`, `tree`, `place_schematic`.
  Roof styles are undocumented; nothing mentions East-Asian or curved roofs.
* Build: `place_blocks`, `fill`, `clear`, `sphere`, `cylinder`, `line`, `replace_blocks`, `clone_region`,
  `run_script` (sandboxed JavaScript), `undo`, `redo`; every edit accepts `preview: true`. Block arguments can
  be materials: weighted mixes, gradients, noise patches, patterns, deterministic per position.
* Terrain: `generate_terrain`, `terrain` (ground under and around a build), `carve_path` (roads, rivers and
  canals following the land, with bridges), `flatten` (level and blend), `forest`, `scatter`, custom biomes.
* Seeing: `render` (overview sheets or 12 views, cutaways, labels), `photo` (close-up on a marker, point or
  box), `view_slice` (one layer as text), `get_blocks`, `render_map`. References: `list_references`,
  `view_reference`; sketches reach the AI with world coordinates and a zone grid (processing not described).
* Import `.schem`, `.litematic`, `.nbt`; export Java world, the same three, `.mcfunction`, Bedrock formats.

**Compatibility:** exports target Java 26.2 (26.3 optional); our server is 1.21.11. A newer-version schematic
may not load in a 1.21.11 WorldEdit and 26.x-only blocks would not exist. Not tested.

**Verdict: not usable entirely free and locally.** The free tier is real, but it is a cloud service: builds
and reference images live on a third party, it needs an account and a key (the owner's decision), and it has
daily quotas and a version mismatch. Do not integrate.

**Ideas worth copying:** (1) a `preview` flag on every edit; (2) footprint extrusion from any polygon instead
of boxes; (3) terrain edited under and around each building with blended flattening, never globally; (4) one
path tool for roads and rivers that follows the land and bridges gaps; (5) materials as values (mix, gradient,
noise patch, pattern); (6) named markers as camera targets, plus a text slice view beside image views.

## 3. harrynull/mcbuild

https://github.com/harrynull/mcbuild, commit `34ce863` (2026-07-10). Inspired by APT, written from scratch.

**Licence:** MIT for the code. It bundles 1,170 vanilla blockstate JSONs and 1,012 block textures extracted
from the client (`src/mcbuild/assets/`, `NOTICE.md`); those are Mojang's and must not be committed to or
redistributed from our repository. **Cost:** the agent needs `OPENROUTER_API_KEY` (paid). The renderer, DSL,
exporter and an offline `--fake-llm` demo need no key. **Dependencies:** Python >= 3.11; `openai`, `numpy`,
`pillow`, `nbtlib`, `rich`, `rich-pixels`, `typer`, `python-dotenv`, `websockets`; `uv`. Live building needs
its NeoForge **1.21.1** mod.

**Architecture:**

```
prompt → LLM writes a blueprint (sandboxed Python DSL) → interpreter → sparse voxel grid
       → software renderer → contact sheet of the views the model asked for
       → vision LLM critiques and calls a tool (edit / inspect / query / finish) → loop → .schem
```

* `dsl/`: AST-whitelist sandbox (imports stripped, no `_` attributes, banned builtins, 2,000,000-line and 10 s
  budget), in-process; its stated threat model is model accidents, not an adversary. Grid limits: 4,000,000
  blocks, 512 extent. Export: Sponge v3, DataVersion 3953 (1.21.1). Live mode: WebSocket on 127.0.0.1:8765
  plus a `/build <prompt>` mod command, no authentication.

**Blueprint format:** a Python program over injected primitives, y-up integers, block names with optional
`[state]`. Condensed from the worked examples in `dsl/REFERENCE.md`:

```python
walls(0, 0, 8, 6, 0, 4, "cobblestone", thickness=1)     # x1, z1, x2, z2, y1, y2
floor(0, 0, 8, 6, 0, "oak_planks")
clear(3, 1, 0, 4, 3, 0)                                  # doorway
gable_roof(-1, -1, 9, 7, 5, "spruce_planks", ridge_axis="x", overhang=1)
wall = weighted_block({"stone_bricks": 0.7, "cracked_stone_bricks": 0.2, "mossy_stone_bricks": 0.1})
with mirror('x', at=0):
    fill(2, 0, -1, 6, 3, 1, wall)                        # one wing, mirrored
set_block(3, 1, 0, "oak_stairs[facing=south,half=bottom,shape=straight]")
```

Also `set_blocks`, `get_block`, `hollow_box`, `line`, `cylinder`, `sphere`, `dome`, `pyramid`, `cone`,
`hip_roof`, `scatter`, `frame`, `window_grid`, and the transforms `translate`, `rotate_y`.

**Renderer:**

* Pure Python (numpy + Pillow): no GPU, browser, game or LLM. Headless on Windows.
  `build_contact_sheet(grid, view_specs)` takes a `VoxelGrid`.
* Orthographic z-buffer triangle rasteriser with a 1024 px shadow map and shading by face orientation; fixed
  dimetric views (four yaws) and a free camera; mid-plane cutaways, arbitrary slices, a top-down view; up to
  8 views on one labelled sheet with stats (dims, bounds, block count, top 10 materials).
* Real 16 x 16 vanilla textures (bundled). Cubes plus hard-coded templates for stairs, slabs, walls, fences,
  gates, trapdoors, doors, panes; other stateful blocks render as cubes. Silhouettes are correct, not
  pixel-exact. Cap 200,000 exposed blocks.

**Iterative visual feedback loop (the valuable part):**

* First response = short design brief (dimensions, footprint, palette, 2 to 4 key features) **and** a complete
  blueprint.
* Every build call names the views it wants back (1 to 8); nothing is rendered automatically.
* Edits: full rebuild; `str_replace` on the accumulated source, rerunning the whole program so helpers and
  variables survive (can be staged without a render); `edit_region`, clearing one box with the rest frozen.
* `inspect` (extra render, free camera) and `query` (ASCII plan of a slice with legend, block at a point,
  material histogram, current source) are free; only successful builds spend the edit budget.
* Finish gate: `finish` is rejected until a text slice query and a cutaway of the **current** build have been
  seen; any edit resets the gate.
* Critique prompt: name the 2 to 3 biggest defects with coordinates from the reported bounds, fix the biggest.
  With a reference image: the 3 biggest discrepancies in massing, roof shape, palette, opening rhythm.
* Reference mode starts with a written analysis: width:depth:height, storey count, roof type per mass,
  materials mapped to blocks, 3 to 5 distinctive features. Errors return line-mapped tracebacks.

**Compatibility and reuse:** Windows fine. The NeoForge mod is irrelevant to Paper; the `.schem` works through
WorldEdit/FAWE. Registry and schematic target 1.21.1 names. **Name clash:** this package and the skill's
toolkit are both `mcbuild`; never put both on one `sys.path`. Reusable standalone: rasteriser and contact
sheet (about 1,300 lines), the text queries (`agent/query.py`, 148 lines), tool schemas and prompts as a
design reference. The skill's drawings and preview already render with our own client jar and exact 1.21.11
states, so this renderer is optional.

**Techniques worth adopting:**

1. The designer chooses the views for every build; at least one, at most 8.
2. Looking is free, building is budgeted: inspect and query before spending an edit.
3. Text ground truth beats small renders for placement and interiors: ASCII plan per storey, point lookups,
   material histograms.
4. No "finished" without a cutaway and a text slice of the current state.
5. Critique = the 2 to 3 biggest defects with coordinates; fix the biggest first.
6. Phases: foundation → shell → roof → openings → interior → weathering.
7. Ordinary buildings: irregular footprints (L, T, cross), offset towers, uneven window spacing; weather large
   surfaces with weighted mixes.
8. Keep one accumulated source and patch it; never deltas that lose context.

## 4. APT (spearsheep/APT-Architectural-Planning-LLM-Agent)

Commit `333d1f0` (2024-11-30), 7 files: `README.md`, `agent.py`, `actions.py`, `llmAlgorithms.py`,
`memory.py`, two notebooks. Paper: arXiv 2411.17255 (Chen and Gao).

**Licence:** none in the repository, so no reuse rights. **Cost:** OpenAI key required (GPT-4o chat,
`text-embedding-3-large`). **Dependencies:** LangChain, Chroma, Mineflayer driven from Python, Prismarine
viewer; tested by the authors on Minecraft 1.17 opened to LAN. **Security:** `llmAlgorithms.py` contains a
hard-coded OpenAI API key (line 614): do not use or copy it. Model output is run with plain `exec()`. A
`fixJson` module is imported but missing, so the code does not run as published. **Not compatible** with
Paper 1.21.11; do not run it.

**Methodology:**

1. **Input:** text, a reference image, or both.
2. **Layout synopsis** (`intepretText` / `intepretImage`): the model rewrites the request into three parts:
   components and their positions relative to the whole (compass terms, relative distances); the dimensional
   layout (length, width, height); a description of purpose and design plus the most logical construction
   sequence, noting that building some parts first can block access to others. Images get the same treatment.
3. **Blueprint generation:** synopsis + one retrieved past plan → Python that returns `layout`, a list of
   `(block_type, start_pos.offset(x, y, z))` tuples, generated with loops, no `air`, no component missed. A
   second prompt derives the structure's size from the code.
4. **Memory:** successful description → blueprint pairs in a vector store; the nearest one is injected with
   the instruction to use it only if relevant, heavily if it matches.
5. **Reflection:** the bot stands at four points (N, S, E, W) at 2 x the larger horizontal dimension from the
   centre, looks at the centre at mid height, and screenshots. Description + current code + four images go
   back; the model returns a reflection (why the result differs, visually or syntactically) and corrected
   code. In the code a human triggers it by answering whether the build succeeded; up to 3 reattempts.

Paper results as summarised by the fetch tool: simple house 97.8 %, watchtower 96.7 %, two-floor mansion
81.4 %, village house from a reference image 47.5 %; memory raised average scores by 47.3 %, reflection without
memory by 12.8 %. Stated weakness: the agent reproduced items from a reference image but not its 3D structure.

**Techniques worth adopting:**

1. Never go from prompt to code. Write the synopsis first: components with relative positions, overall
   dimensions, build order.
2. For a reference image, extract the same synopsis in text and keep it as the checklist.
3. Vetted examples beat self-critique: keep a library of approved blueprints and component functions and start
   from the closest one. A folder matched by description is enough; no embedding API needed.
4. Standard inspection rig: four cardinal views at 2 x the largest footprint dimension, aimed at mid height.
5. Reflection input is always the triple: intended description, current code, images of the result.
6. Do not expect a model to recover 3D structure from one picture; decompose into masses and dimensions first.

## 5. GDMC wiki and GDPC

### GDMC (gendesignmc.wikidot.com)

The wiki (CC BY-SA 3.0) is the hub of the settlement-generation competition: yearly pages, submission methods,
a research list. The 2026 competition used Minecraft **1.21.11**. The wiki has almost no technique tutorials;
the techniques below come from papers it links, read through the ar5iv mirrors.

**Judging** (each 0 to 10; 5 = unclear whether a human or an AI made it): adaptation to terrain, functionality
from an embodied perspective, narrative, visual aesthetics. Aesthetics is described as mostly avoiding simple
design errors that are obvious to a human but not to an algorithm.

**Recurring judge feedback** (arXiv 2108.02955): do not flatten a big grid and build on top; no plazas on tall
pillars or floating foundation platforms; do not bridge a puddle; paths must be walkable across height
changes; tree removal leaves floating leaves and hard edges; handle lava, flooding, unsupported sand and
lighting; template repetition and empty interiors are the commonest aesthetic failures; a wall far from the
village reads wrong; a 300 x 300 map suits a village, not a city.

**2022 winning generator** (arXiv 2309.10871, decentralised iterative planning):

* Terrain analysis into 2D feature maps: height, slope, water, existing structures. Trees are removed from the
  height map into a separate tree map. Local wood types are recorded for material choice.
* The settlement is planned on an in-memory blueprint (roads, plots, walls) before any block is placed. The
  first road piece goes on the flattest spot.
* Each step, independent agents add a structure or skip: find locations meeting constraints, score a random
  subset with a fitness function, take the best. Parameters: activation step and interval, max plots, max
  distance from roads, water-only, inside/outside the wall, distance to own kind, slope limit and weight.
  Default 60 steps; stopping at any step still yields a valid settlement.
* Road agents extend and split roads, add links that shorten A* travel between random points, bridge water.
* Wall: convex hull of the plots, pushed outward, corners joined by weighted A*, widened into a band; top
  heights smoothed with a Savitzky-Golay filter; periodic towers.
* Buildings: one generator per type fitted to its plot; "cell" buildings tile same-size modules chosen by
  neighbour heights (a cell higher than its neighbours becomes a tower). Zoning by a small economy simulation.
* Farms follow contours: seed blobs grown by morphological dilation over same-height free cells.
* Jury criticism: floating foundation platforms, odd furnishing, materials not adapted to the biome.

### GDPC (gdpc.readthedocs.io, github.com/avdstaaij/gdpc)

**Licence:** MIT. **Cost:** free. **Install:** `py -m pip install gdpc`, Python 3.8+.

**Hard dependency:** the GDMC HTTP Interface mod (github.com/Niels-NTG/gdmc_http_interface, MIT), a
**Fabric / NeoForge** mod (v1.8.4 for Minecraft 1.21.11) serving REST on `localhost:9000`: `/blocks`,
`/chunks`, `/heightmap`, `/biomes`, `/structure`, `/commands`, `/buildarea`, `/entities`, `/players`. It runs
on a Fabric or NeoForge server; there is **no Paper/Bukkit plugin**. The stable GDPC docs state support for
GDMC-HTTP >= 1.6.0, < 2.0.0 and Minecraft 1.21.4; block rotation and world slices depend on per-version data.

**API:**

* `Editor`: `placeBlock`, `getBlock`, `getBuildArea`, `runCommand`; optional buffering (one request per
  flush) and block caching.
* `WorldSlice` (`editor.loadWorldSlice(rect, cache=True)`): snapshot of an XZ rectangle over full height with
  blocks, biomes and numpy heightmaps `WORLD_SURFACE`, `MOTION_BLOCKING`, `MOTION_BLOCKING_NO_LEAVES`,
  `OCEAN_FLOOR` (values one above the top block). Snapshots go stale.
* `geometry` (20 functions): cuboids (solid, hollow, wireframe, checkered, striped), rects, lines, cylinders,
  spheres, ellipsoids, with "fitting" variants and a `replace` filter; a block list acts as a random palette.
* Transforms: `Transform(translation, rotation 0-3, flip)`, composed with `@`; `editor.pushTransform()` nests
  and reverts; rotation and flip also rewrite `facing` / `half` states.

**Usefulness for Paper:** low as a dependency: it needs a second, modded server or client and copying regions
across. The wiki also warns the interface is slow, times out during saves, and that fluids, sand and block
updates overwrite placements in a live world. The design is small enough to reimplement.

### Techniques worth adopting

1. Build feature maps once in numpy: ground height without trees, slope, water mask, reserved mask, tree mask.
   Paper exposes the same four heightmap types through the Bukkit `HeightMap` enum.
2. Plan the whole site on 2D maps (roads, plots, walls, reserved cells) before placing a block.
3. Place by scored candidates: filter by constraints (slope, distance to road, distance to own kind, water),
   score a random subset, take the best, reserve the cells.
4. Roads by A* over the height map; add links where they shorten travel; bridge only real water bodies.
5. Enclosures: convex hull, offset outward, A* between corners, smoothed top profile, towers at intervals.
6. Clear whole trees (logs and leaves) inside footprints and paths.
7. Never flatten the whole area; no decks on tall pillars; foundations must look grounded.
8. Fields and gardens grow along contours over same-height cells.
9. Vary buildings by module substitution driven by neighbours, not palette swaps; furnish interiors.
10. Write each structure once at the origin and place it through a transform stack that rotates block states.
11. Treat a terrain snapshot as stale after your own edits; reload before re-analysing.

## 6. NVIDIA blog: AI agents preparing 3D scenes for simulation

An orchestrating coding agent (Codex or Claude) with specialised subagents turns a Blender scene into a
simulation-ready OpenUSD world.

* **Inspection through tools:** a Blender MCP server; an inspection subagent inventories objects, hierarchy,
  transforms, materials, cameras, lights and metadata and reports counts and what is missing (example: 142
  objects, 37 materials, no labels, no collision meshes). Specific geometric queries are not detailed.
* **Specialised authoring tools:** OpenUSD operations for hierarchy, labels and sensors; ovphysx for collision
  and rigid bodies; ovrtx for rendering and sensors; a material agent writing a schema-validated JSON file.
  Whatever later steps rely on is authored into the USD scene (the shared contract).
* **Visual preflight:** renders from review viewpoints and from the robot's own cameras, plus segmentation and
  lidar passes, against a fixed list: targets visible, labels on visible objects, materials render correctly,
  lighting plausible, camera not clipped, scale plausible. Output is a QA report file. On failure the
  orchestrator sends specific subagents back (camera orientation, clipping, occluders) and re-renders.
* **Validation gate:** coded findings (FAIL / WARN with rule ids) split into auto-fixable and needs-review;
  mechanical fixes are applied and validation rerun; ambiguous items pause for a human.
* **Advice:** start with one bottleneck, one subagent, one tool, one validation gate.

**Transferable rules:**

1. Inventory before editing: a counted site report (heights, water, structures, gaps) is the first artefact.
2. One intermediate representation is the contract (voxel design + site grid, with part names and markers).
3. Author through narrow tools (roof, foundation, path, planting) with their own checks, not raw block loops.
4. Two validation layers: rule checks with stable ids and severities, and a fixed visual checklist on renders
   from review viewpoints **and** from player eye level on the approach path.
5. A visual failure is routed to its cause and re-rendered, never argued away.
6. Mechanical fixes are automatic; taste and intent go to a human.
7. The target is "meets the contract", not "the file exported".

## Recommended combination

**Pick: `minecraft-build-design` as the local backbone, the loop discipline of harrynull/mcbuild on top,
GDMC-style site planning in our own numpy code, and the real client as the final gate. Skip Moxel, GDPC as a
dependency, and the APT code.**

Why: it is the only candidate that is free, MIT, offline, Windows-tested and carries exact 1.21.11 block data;
it reads a Paper world's region files and writes a format Paper tooling can paste. It replaces the weak parts
of the old approach with machinery (rules pass, measured block facts, a verifier for support, lighting,
walkability and floating parts, drawings and textured previews). Its gaps are covered by ideas that cost
nothing to reimplement: loop discipline (mcbuild), plan-before-code and a vetted example library (APT), site
planning (GDMC), validation gates (NVIDIA).

Integration outline:

1. Install the skill under `.claude/skills/minecraft-build-design` pinned to `e6b2b65`; set `MCBUILD_HOME`
   inside `dev/`; run `doctor` and `selftest`; `[site] source = "anvil"` on the dev world after
   `save-all flush`. Do not use `find-data`, `fetch`, `ingame` or `video`.
2. Per build: site inventory → written brief and layout synopsis → massing only → drawings and shots →
   façades → interior → landscape, with `mcb verify` in every round.
3. Add the missing vocabulary as our own module on the Frame API: curved upturned-eave roofs, bracket sets,
   raised stone platforms with stairs, moon gates, lattice windows. Keep each approved component as a library
   entry and start new buildings from the closest one.
4. Finish gate: no build is done without a cutaway, a per-storey text plan, and real-client screenshots at eye
   level on the approach and from the four diagonals.
5. For settlement scale, write the feature maps, scored placement and A* roads ourselves; hand each chosen
   plot to the per-build loop.
6. Paste through the `.schem` or our own dev tooling; validate with the existing `dev\devenv.py` tooling.

Limits of this pick: none of the six sources carries East-Asian form knowledge beyond one palette row and one
worked pagoda example. The tools fix process (real terrain, verification, seeing the result); the vocabulary
must still be built and approved component by component. No free local tool reviewed here generates
world-scale terrain.

## Not loaded, not read, not tested

* `arxiv.org/pdf/2309.10871` came back as an unreadable binary PDF; the ar5iv HTML mirror was used instead.
* Yates 2021 thesis (Poisson disc + A*, linked from the GDMC research list): connection refused. Not read.
* GDPC index pages and the GitHub README gave only link lists; the sub-pages `world-slice`, `transformation`,
  `building-shapes`, `improving-editor-performance`, `installation` and `api/gdpc.geometry` were read; the
  overview pages on vectors, the build area, advanced blocks and module structure were not.
* GDMC judges' instruction document (per-criterion questions): not found.
* Moxel docs give one-line tool descriptions without parameters; roof styles, render output format and where
  scripts execute are undocumented there. `/connect`, `/models` and the benchmarks page were not read.
* Nothing was executed: `mcb doctor` / `selftest`, the mcbuild renderer, and every statement about loading
  schematics into Paper 1.21.11 come from reading source and docs, not from a test run.
