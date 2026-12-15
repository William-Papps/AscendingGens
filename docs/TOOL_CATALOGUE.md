# Tool catalogue (production checklist)

> **Pickaxes were rebuilt on 2026-12-15** with their own kit and icons: see [PICKAXES.md](PICKAXES.md). This page
> describes the hoes and rods (and the ids, which all three share).

**All 420 tool looks are original 3D item models (2026-12-14):** 28 themes × (pickaxe, hoe, rod) × 5 tiers, in
`tools.yml` order from the mortal Bamboo tools to the Eternal Dao. Source: `art/tools/build_tools.py` (one theme
table; every model is also an editable Blockbench project in `art/tools/<theme>/`). Kit: `tools/objcubed/toolkit.py`
(`ToolBuilder`, a `SetBuilder` with one bone, handheld and rod display transforms, cast models for rods).

| Tier | What it adds |
|---|---|
| I | the plain tool in the theme's materials and head shape |
| II | collar band, pommel cap (bamboo: twine nodes) |
| III | the theme's motif (blossoms, crystals, crescent, fox tail, dragon snout, taiji …), engraved head |
| IV | the second motif level, handle wraps, gem; gems pulse |
| V | the motif's crown (mount, spire, gem), pommel gem; spiritual themes glow and glint (animated texture) |

Themes: Bamboo, Peach Blossom, Willow, Jade, Lotus, Azure Cloud, Golden Crane, Violet Qi, Cinnabar, Emerald Serpent,
Bronze Talisman, Mountain Spirit, Mistveil, Gale Sword (blade heads), Silver Moon (crescent heads), Meteor Iron,
Azure Sky, Eclipse, Qilin Horn (horn heads), Spirit Fox, Thundercloud, Frostsoul, Phoenix Flame, Starsteel, Heavenly
Sun, Jade Dragon, Celestial Void, Eternal Dao. From Violet Qi on, tier IV–V glow.

## Integration

* `tools.yml` (v10): every entry's `model` is `ascending:tools/<theme>_<tool>`; nothing else changed.
* `tool-looks.yml` stages them: `ToolUpgrades.staged()` resolves `ascending:tools/<theme>_<tool>` to
  `ascending:tools/<theme>_<tool>_<tier>` (inherited `abyssal:` looks keep their `tool3d/` path).
* Rods switch to `<name>_cast` (no hanging line) while cast (vanilla `fishing_rod/cast` property).
* Rebuild: `py art/tools/build_tools.py [theme ...]`, `py art/tools/build_tools.py --config`, then
  `py resourcepack/zip-pack.py`. Review sheets: `py tools/objcubed/tool_sheet.py <theme>` →
  `build/contact/tools_<theme>.png` (rows pickaxe / hoe / rod, columns I–V).

## Validation

Checked in game (1.21.11): inventory icons (diagonal 3D, all themes sampled), first person (pickaxe, hoe, rod, whole
head in view after scaling), third person, and a dropped item. Review sheets for all 28 themes:
[docs/visual-review/tools/](visual-review/tools/).

## Remaining tool work

* Weapons and other special equipment: the repository has no weapon or axe/shovel tiers; the Omnitool covers
  mining, farming and fishing. Artefacts (`artefacts.yml`) and rings are in the wider creative roadmap.
* Per-theme bespoke heads beyond the three shape variants (blade, crescent, horn) would add further individuality.
