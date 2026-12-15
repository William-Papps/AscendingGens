# Hoe and fishing rod collections

281 original sculptures: 140 hoes and 140 rods (28 themes × 5 tiers, `tools.yml`) and the Builder's Hoe
(`tool.builder.hoe`). They belong to the [pickaxe collection](PICKAXES.md): same kit, same haft, palette and motif per
theme, their own silhouettes. Status: **ready for owner review**. Only art changed: ids, prices, multipliers, enchants,
tool behaviour and player data are untouched, and no plugin code was edited.

| Review | Hoes | Rods |
|---|---|---|
| Progression | [1](visual-review/hoes/progression-1.jpg) · [2](visual-review/hoes/progression-2.jpg) · [3](visual-review/hoes/progression-3.jpg) · [4](visual-review/hoes/progression-4.jpg) | [1](visual-review/rods/progression-1.jpg) · [2](visual-review/rods/progression-2.jpg) · [3](visual-review/rods/progression-3.jpg) · [4](visual-review/rods/progression-4.jpg) |
| Tier V, icons | [line-up](visual-review/hoes/lineup-tier-5.jpg) · [icons](visual-review/hoes/icons.png) | [line-up](visual-review/rods/lineup-tier-5.jpg) · [icons](visual-review/rods/icons.png) |
| In game (tiers III, V) | [A](visual-review/hoes/ingame-first-person-1.jpg) · [B](visual-review/hoes/ingame-first-person-2.jpg) · [upgrade menu](visual-review/hoes/ingame-upgrade-menu.png) | [A](visual-review/rods/ingame-first-person-1.jpg) · [B](visual-review/rods/ingame-first-person-2.jpg) · [casting](visual-review/rods/ingame-casting.jpg) · [third person](visual-review/rods/ingame-third-person.jpg) · [upgrade menu](visual-review/rods/ingame-upgrade-menu.png) |

## The shapes

| Theme | Hoe | Rod |
|---|---|---|
| Bamboo | forged plate lashed to a cane | cut cane with a cork float |
| Peach Blossom | fallen petal on a bent branch | forked, flowering branch |
| Willow | rake of withies with leaf tips | one withy arched over the water |
| Jade | fan of jade on a bi disc | ruyi sceptre, bi disc reel |
| Lotus | lily pad | nodding bloom, seed pod reel |
| Azure Cloud | breaking wave | cloud volute |
| Golden Crane | bowed crane, spoonbill blade | crane with the line in its bill |
| Violet Qi | one great amethyst | pole overgrown with crystals |
| Cinnabar | monk's moon spade, fire in its mouth | flame tip, elixir gourd reel |
| Emerald Serpent | two long fangs | viper coiled up the pole |
| Bronze Talisman | spade coin | bronze yoke with bells, cash coin reel |
| Mountain Spirit | cliff slab with a waterfall | root through a boulder, millstone reel |
| Mistveil | broad blade cut into bands of mist | broken pole of light, paper lantern |
| Gale Sword | war fan of swords | a long sword |
| Silver Moon | crescent cradling the full moon | crescent hook, full moon reel |
| Meteor Iron | sky iron with a molten edge | jagged iron, meteorite reel |
| Azure Sky | the roc's talons | leading bone of the roc's wing |
| Eclipse | black disc rolling in a fork | black sun reel, ring of fire at the tip |
| Qilin Horn | antler rake, gold-shod | the long horn |
| Spirit Fox | the fox's paw | tail tip, fox mask reel, shrine lantern |
| Thundercloud | cloud raining bolts | lightning bolt, war drum reel |
| Frostsoul | ice sheet with an icicle fringe | icicle pole, snowflake reel |
| Phoenix Flame | the phoenix's wing | one burning tail plume |
| Starsteel | fan of floating plates | pole in separate lengths |
| Heavenly Sun | half sun whose rays dig | dawn at the tip, sun reel |
| Jade Dragon | diving dragon breathing the blade | dragon along the pole, pearl on the line |
| Celestial Void | crescent falling into a hole | arch around a singularity |
| Eternal Dao | the two fish of the taiji | two strands wound into one, turning taiji reel |

## How it is made (`art/hoes_rods/`)

| File | Purpose |
|---|---|
| `kit.py` | the hafts of all 28 themes, hoe blades, dragon and serpent heads, poles, reels, guides, hanging lines |
| `hoes_*.py`, `rods_*.py` | one function per theme: `def jade(p, tier)` |
| `pose.py` | hand, ground and frame transforms |
| `make.py` | `py art/hoes_rods/make.py [hoe\|rod] [theme ...]`: Blockbench projects and pack files |

It imports the sculpting kit, palette and viewer from `art/pickaxes/`. Review: `py art/pickaxes/catalogue.py check hoe`
(or `rod`), `... sheets hoe`. In the client: `py dev/pickaxe_bench.py` (`hold`, `fp`, `swing`, and `cast` for rods at
water). Editable projects: `art/tools/<theme>/<theme>_hoe_<tier>.bbmodel` (generated: change the theme function for
anything lasting).

## Rods and the fishing line

* Parts named `line...` are the hanging line and lure. `<name>_cast` is the same model without them, switched by
  `minecraft:fishing_rod/cast`; the flat icon switches too (`_icon`, `_cast_icon`).
* `pose.py` solves the transforms from the tip of each rod: in first person the tip lies exactly where the game starts
  the line, in both hands, at the normal field of view. Flying, sprinting or another FOV setting moves the game's line a
  little off the tip, as it does with the vanilla rod.
* In third person the grip lies in the fist and the tip where the vanilla rod has it.

## In the pack

* Same layout as the pickaxes: flat 32×32 icon in the GUI, the sculpture elsewhere, up to three small textures.
* The inherited ids (`abyssal:<old>_hoe`, `abyssal:tool3d/<old>_rod_<tier>` ...) show the matching new tool.
* Heaviest: Frostsoul V hoe (about 1,600 faces) and Jade Dragon V rod (about 1,400); the average is about 700.
* The `legacy` overlay for 1.21.1-1.21.3 clients still has the old models (those versions can't use free rotations).
* Not covered: the Builder's Axe and Shovel (`art/tools/build_tools.py`, older kit) and the Christmas hoe and rod skins.
