# Tool catalogue (production checklist)

28 themes × (pickaxe, hoe, rod) × 5 tiers, in `tools.yml` order from the mortal Bamboo tools to the Eternal Dao. All 420
looks were resculpted on 2026-12-15 and are ready for owner review: [PICKAXES.md](PICKAXES.md) and
[HOES_AND_RODS.md](HOES_AND_RODS.md) describe the art, the kit and the review sheets. This page keeps the ids they share.

## Integration

* `tools.yml` (v10): every entry's `model` is `ascending:tools/<theme>_<tool>`; nothing else changed.
* `tool-looks.yml` stages them: `ToolUpgrades.staged()` resolves `ascending:tools/<theme>_<tool>` to
  `ascending:tools/<theme>_<tool>_<tier>` (inherited `abyssal:` looks keep their `tool3d/` path).
* Rods switch to `<name>_cast` (no hanging line) while cast (vanilla `fishing_rod/cast` property).
* Rebuild: `py art/pickaxes/build.py`, `py art/hoes_rods/make.py`, then `py resourcepack/zip-pack.py`. Check every id:
  `py art/pickaxes/catalogue.py check [hoe|rod]`. `py art/tools/build_tools.py --config` points `tools.yml` at the ids.
* [docs/visual-review/tools/](visual-review/tools/) shows the replaced models of 2026-12-14.

## Remaining tool work

* Weapons and other special equipment: the repository has no weapon or axe/shovel tiers; the Omnitool covers
  mining, farming and fishing. Artefacts (`artefacts.yml`) and rings are in the wider creative roadmap.
* The Builder's Axe and Shovel and the Christmas hoe and rod skins still use the older models.
