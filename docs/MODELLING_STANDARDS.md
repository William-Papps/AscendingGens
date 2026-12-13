# Modelling and texturing standards

Applies to every armour set, tool, generator, companion, pet, prop and technique model. Tooling:
`tools/objcubed/setkit.py` (geometry), `tools/objcubed/pixelpaint2.py` (painter v2), `contact_sheet.py`
(Blockbench views), `dev/armor_lineup.py` (in-game lineup).

Sources studied (2026-12-14): Blockbench *Minecraft Style Guide* and *Overview & Tips*, Microsoft Learn *Entity Modeling
and Animation*, the blockbench-mcp-project README, the purchased MexBot Druid set (local study only, never copied),
and the owner's reference sheets (Samurai, Jade Set, Wraith Dynasty, Celestial, Phoenix Hunter).

## 1. Texture painting (painter v2)

Set `kind` on every new `Material` so painter v2 paints it. The v1 flat painter stays only for sets not yet redone.

* **Light from the top and the front.** The top face is brightest, a side face's top row is its lit rim, the bottom
  row is its darkest. Never darken all four edges equally (pillow shading); never light one side and shade the other
  regardless of form (pancake shading).
* **Hue-shifted five-step ramps**: rim, light, base, shade, deep. Highlights lean warm or yellow, shadows lean cool or
  blue. A value-only ramp looks dull.
* **Materials differ by how the shades cluster**, never by random noise:

| kind | how it reads |
|---|---|
| `metal` | vertical light→base→shade bands, a short specular streak under the rim, bounced light low on the far side |
| `jade` | translucent: a lit diagonal sheen top-left, a few two-texel inclusions, cool shade bottom-right |
| `stone` | like jade without sheen, sparse crack clusters |
| `lacquer` | smooth, one soft highlight line (leather, enamel, lacquered wood) |
| `cloth` | no metallic rim; fold columns (shade with a lit neighbour), dark hem |
| `wood` | broken horizontal grain |
| `paper` | flat and bright, crisp edge |
| `glow` | emissive: bright core, base surround |

* **Details are shapes, placed by rule**: `panel` (recessed panel), `rivets`, `scroll` (engraved cloud band),
  `plates` (overlapping lamellae with staggered seams), `seal` (talisman ink and seal), `slits`, `hem`, `facet`.
* **Gems are set, not stuck on**: a gold `roundel` socket with the gem sunk halfway. One-texel gem faces get their
  saturated base colour, never a white rim (a field of white dots reads as noise).
* **Value structure first.** Each set needs a dark layer (robe, leather), a mid layer (main plates) and a bright layer
  (trim, crest), plus one accent colour. Check it by squinting at the lineup screenshot.
* **One texel per model unit.** No detail finer than the texture allows (no texture mixels). A piece too narrow to
  show its painting (e.g. a 1-texel talisman) must be made wider, not given a denser texture.

## 2. Geometry

* **Silhouette first.** Each family needs one shape that identifies it at 20 blocks (a crest, horns, a halo, a hood,
  a cape). Check the lineup at distance before adding detail.
* **Round things are pixel circles**: `SetBuilder.roundel` (three axis-aligned boxes). Never overlap rotated squares
  for a disc: they read as a star or sawblade.
* **Curves from small angle steps**: shoulder lames about 25–30° apart, horns of 4–5 tapering segments. Big steps
  read as staircases.
* **Close shells**: a shoulder guard needs front and back flanges, otherwise it looks hollow from the front. Make them
  two overlapping lames, not one framed slab.
* **Don't frame everything.** A gold `trim` frame on every plate turns the armour into picture frames. Use trim on
  hero plates (breastplate, back plate) and give other plates a single gold lip or edge.
* **Restraint**: no random spikes, slabs or crystals for complexity. Every piece must belong to the design
  (protection, ornament, cultivation symbol).
* **No mixels**: avoid elements under about 0.4 units unless they are deliberate trims or lips.
* Face budget (obj³): about 280 on the torso and waist, 150 per limb, 600 on the head item model. `finish()` warns.

## 3. Tier evolution (four tiers per family)

I is the base kit. II gains one or two silhouette features. III gains a signature element (beast shoulders, a mask,
a halo). IV gains a spectacle element (an orbiting ring, a long banner, gem-tipped horns) plus animation. Tiers share
components but must never be recolours.

## 4. Animation (models and techniques)

* Pivot at the joint, not at the geometric centre. Bones are named snake_case, parent before child.
* Anticipation, then action, then follow-through and settle. Ease in and out; linear only for spin or orbit.
* Judge motion in game or from frames, never from one rest pose.

## 5. Inspection checklist (every asset, every batch)

1. Blockbench contact sheet (front three-quarter, front, back): silhouette, proportions, no hollow or floating parts.
2. In-game lineup at normal distance (`py dev/armor_lineup.py`) **and** a close player-height view.
3. Compare side by side with the matching reference sheet. Write down the concrete differences and fix them before
   moving on.
4. Squint test: is the value structure readable? Is there one clear accent?
5. Status in the catalogue is "Visually reviewed" or "Ready for owner review", never "approved", until the owner says so.

## Common mistakes seen in our own work

Horizontal stripe banding from repeated plate patterns; white one-texel gems; a gold frame on every plate; rotated
squares for discs; flat-topped box helmets; hollow arc pauldrons; armour with one material and no dark layer;
contact sheets that showed only the back.

## Tooling notes

* blockbench-mcp-project (Apache-2.0) drives a live Blockbench over MCP: cubes, painting, keyframes and screenshots.
  We already generate `.bbmodel` files directly and inspect them through Blockbench's own renderer (`bbview.mjs`), so
  it would only add live editing. Not installed; revisit if hand-sculpting becomes the bottleneck.
