# Visual development status — 2026-12-13

The owner's reference archive is indexed in [references/art-direction/README.md](references/art-direction/README.md).
All 25 supplied images are preserved by category with source names and SHA-256 hashes.
Commercial reference pixels are not used in production textures.

## Jade Cloud family

Original artwork was made with the built-in imagegen tool and converted into working
Minecraft 1.21.11 textures and Java item models. Sources and reproducible conversion:
[art/jade-cloud](../art/jade-cloud/README.md). Pack: `resourcepack/AscendingGens-Pack.zip`.

| Asset | Geometry | Status |
|---|---:|---|
| Jade Cloud pickaxe | 175 relief cuboids | Implemented; inventory, first-person and third-person visually reviewed |
| Jade Cloud hoe | 132 relief cuboids | Implemented; inventory and showroom visually reviewed |
| Jade Cloud fishing rod | 123 relief cuboids | Implemented; inventory and showroom visually reviewed |
| Cast rod variant | 100 relief cuboids | Implemented; condition and model validated; live fishing transition not yet tested |

Actual client evidence: [visual-review/jade-cloud](visual-review/jade-cloud/README.md).
Initial inspection caused revisions to excessive gold relief thickness, first-person
scale and third-person orientation. These are additive prototypes, not final benchmark
approval or replacements for all five progression stages. Existing economy and tier
configuration remain unchanged. No deployment or publication was performed.

Remaining: sculpted geometry with stronger edge-on silhouettes, live rod casting,
left-hand views, hoe/rod hand transforms, progression-stage variants, and full gameplay
binding. Creature models and architectural builds remain pending.

Validation: `python art/jade-cloud/validate.py` verifies geometry/UV bounds, RGBA dimensions,
rod condition, packed bytes, pack SHA-1 and all archived reference hashes. `git diff --check`
passes. No plugin Java gameplay code changed.

## Jade Sentinel armour

Jade Talisman I now has an original four-piece set with worn equipment textures and
matching inventory models. The actual client review covered front, rear, angled,
inventory and Armour Sets menu views. It exposed an inventory texture lookup failure
that was corrected by providing separate textures in the item atlas.

See [ARMOUR_CATALOGUE.md](ARMOUR_CATALOGUE.md) for coverage and limitations and
[art/jade-sentinel](../art/jade-sentinel/README.md) for the ImageGen prompt and rebuild.

Wanderer I adds original flax and indigo travel clothes. Reviewed worn front and
back views and all four inventory models in the client. The bundled progression
configuration points to the new set. A normal player wear check is pending.

Divine Ascendant I adds an opal and electrum set with a modelled crown and four-frame
crystal pulse. Revised lateral plate angles, sleeve framing and boot crops after the
first client review. The installed client displayed the changed light intensity
and all four inventory models. See [the art source](../art/divine-ascendant/README.md)
and [Minecraft evidence](visual-review/divine-ascendant/).

**3D armour pipeline (2026-12-14).** Divine Ascendant I is now real worn 3D geometry: an original, editable
Blockbench model (`art/armour/divine_ascendant/`, ~210 cubes, most rotated) with a crowned, closed helm, a spoked
eclipse halo, arc-plate pauldrons, a sculpted cuirass with a crystal compass star, wing feathers and lotus tassets.
Body pieces render through obj³ core shaders (free, MIT, ported to 1.21.11), the helmet as a vanilla item model with
an animated halo glint and crystal pulse. Validated in game from all angles, in motion and in multiplayer; measured
at ~0.23 ms per visible wearer. Pipeline, measurements and open issues (shader-less clients):
[ARMOUR_RENDERING.md](ARMOUR_RENDERING.md). The display-entity torso rig is superseded. The remaining sets follow
the same pipeline. The Jade pickaxe has a separate sculpted prototype; the hoe and rod still use the original relief.

**Armour catalogue complete (2026-12-14).** All 120 armour sets (30 families x 4 tiers) are original worn 3D armour
through the same pipeline, in the eight progression stages of [ARMOUR_DESIGN_BIBLE.md](ARMOUR_DESIGN_BIBLE.md), with
editable Blockbench sources (`art/armour/<family>/`), animated helmets, 3D inventory icons, Blockbench contact sheets
and in-game lineups ([ARMOUR_CATALOGUE.md](ARMOUR_CATALOGUE.md)).

**Tool catalogue complete (2026-12-14).** All 420 tool looks (28 themes x pickaxe, hoe, rod x 5 tiers) and the four
/shop building tools are original 3D item models with editable Blockbench sources (`art/tools/`), staged per tier,
animated from the spiritual themes on, checked in the inventory, first and third person and on the ground
([TOOL_CATALOGUE.md](TOOL_CATALOGUE.md)). Next on the creative roadmap: generators and mutations, spirit companions,
pets and eggs, runes, artefacts, vouchers, currency icons, the remaining inherited art, enchant and breakthrough
animations, sound, interfaces and the world.
