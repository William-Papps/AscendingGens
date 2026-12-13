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
binding. Armour, creature models, architectural builds and the broader attached roadmap
have not been implemented in this pass. Do not infer their completion from the references
or generated source art.

Validation: `python art/jade-cloud/validate.py` verifies geometry/UV bounds, RGBA dimensions,
rod condition, packed bytes, pack SHA-1 and all archived reference hashes. `git diff --check`
passes. No plugin Java gameplay code changed.
