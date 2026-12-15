# Pickaxe collection

142 original sculptures: 28 themes × 5 tiers (`tools.yml`), the Builder's Pickaxe (`tool.builder.pickaxe`) and the
Rudolph Christmas skin. Status: **ready for owner review**. Only art changed: ids, prices, multipliers, enchants,
tool behaviour and player data are untouched, and no plugin code was edited for it.

Review: [progression 1](visual-review/pickaxes/progression-1.jpg) · [2](visual-review/pickaxes/progression-2.jpg) ·
[3](visual-review/pickaxes/progression-3.jpg) · [4](visual-review/pickaxes/progression-4.jpg) ·
[tier V line-up](visual-review/pickaxes/lineup-tier-5.jpg) · [icons](visual-review/pickaxes/icons.png) ·
in game: [first person A](visual-review/pickaxes/ingame-first-person-1.jpg),
[B](visual-review/pickaxes/ingame-first-person-2.jpg) (tiers III and V),
[upgrade menu](visual-review/pickaxes/ingame-upgrade-menu.png)

## Design rules

* One identity per theme, readable from the silhouette: a crane's bill, a fox mask with one tail per step up to nine, a
  black sun with a burning rim, a dragon breathing a jade blade. Themes never share a head.
* The long beak points away from the player; the other side is a different counterweight.
* Tiers: I plain and humble; II better fittings and the first ornament; III the theme's signature; IV light moving in
  the engravings, hanging ornaments; V a crown and pieces that float. Later themes start where earlier ones end.
* One model unit is one texel. Blades are thin at the edge and thick at the spine; ramps have six hue-shifted steps;
  light comes from the top left.

## How it is made (`art/pickaxes/`)

| File | Purpose |
|---|---|
| `sculpt.py` | the kit: vector shapes, painters (blade, wood, wrap, scales, feather, crystal, stone ...), thickness, meshing, animation, icon |
| `palette.py`, `parts.py` | colour ramps; shafts, grips, tassels, talismans, leaves, shards |
| `t1_mortal.py` ... `t7_festival.py` | one function per theme: `def jade(p, tier)` |
| `display.py` | hand, ground and frame transforms (first person is tuned here) |
| `build.py` | `py art/pickaxes/build.py [theme ...]`: Blockbench projects and pack files |
| `view.py` | offline turntable and simulated first-person view |
| `catalogue.py` | `check` (every id resolves) and `sheets` (the review images) |

Editable Blockbench projects: `art/tools/<theme>/<theme>_pickaxe_<tier>.bbmodel`. They are generated: a hand edit is lost
on the next build of that theme, so change the theme function for anything lasting.

In the client: `py dev/pickaxe_bench.py` (own server and client profile, see its header). Then `py resourcepack/zip-pack.py`.

## In the pack

* `ascending:tools/<theme>_pickaxe_<tier>` picks by `minecraft:display_context`: a flat 32×32 icon in the GUI, the
  sculpture everywhere else. The icon is drawn from the same design at icon scale, without the floating pieces.
* Three small textures per model: painted (32 or 64 px), `_glow` (animated energy, 16 or 32 frames) and `_float` (drifting
  pieces: copies at three heights, one visible per frame). No entities, no shaders, no server work.
* The inherited ids (`abyssal:<old>_pickaxe`, `abyssal:tool3d/<old>_pickaxe_<tier>`) show the matching new pickaxe, so an
  item that still carries one keeps working. `abyssal:xmas_reindeer_pickaxe` shows the new skin.
* Heaviest model: Jade Dragon V, about 1,700 faces; the average is about 600.
* The `legacy` overlay for 1.21.1–1.21.3 clients still has the old models (those versions can't use free rotations).

Hoes and rods match this collection: [HOES_AND_RODS.md](HOES_AND_RODS.md) (`art/hoes_rods/`).
