# Custom 3D equipment pipeline (obj³ on Minecraft 1.21.11)

Real worn 3D armour for **unmodified vanilla clients**, without paid plugins.

| Piece | What it is |
|---|---|
| `upstream/` | [obj³ (objcubed)](https://github.com/JustJabka/obj-cubed) at upstream commit `ebdb136`, MIT (`upstream/LICENSE`, © Godlander / JustJabka). A Blockbench plugin that encodes model geometry into textures that core shaders rebuild in game. One downstream change: a scripting hook (`window.ObjCubedHeadless`) next to its test hook. |
| `port-1.21.11/` | Its core shaders for **1.21.11** (upstream targets 26.1.2–26.2). Change: armour faces are always identified by the fixed 64×32 humanoid UV layout (`bool arev = true;`), because 1.21.11 submits armour vertices in a different order than 26.1 and the vertex-order path scrambles the parts. Verified in game with MexBot's Druid set (local test only) and our test set. |
| `bbmodel.py` | Writes ordinary editable Blockbench projects (format 5.0, Generic Model) from Python: bone groups with pivots, free-rotated cubes, per-face UVs, embedded textures, and obj³ body-part tags. |
| `bbexport.mjs` | Automated export: starts the installed Blockbench with an isolated profile (`run/blockbench-profile`) and its debugging port, loads the vendored obj³ with file access granted only there, opens each model, runs the real obj³ exporter and quits. No dialogs, no clicks. |
| `build_equipment.py` | Exports every 3D set into the pack: obj³ for chestplate/leggings/boots (per-piece sub-models from `build/objcubed-pieces`), the helmet as a vanilla item model, the shader overlay `objcubed_75`. |
| `item_model.py` | Exports one bone group as a vanilla item model (the worn helmet), optionally with an animated texture strip. |
| `pixelpaint.py` | Atlas packer and flat pixel-art face painter (materials, trims, faceted crystals). |
| `bbview.mjs`, `bbcdp.mjs` | Blockbench view captures (five angles, textured and solid) and the shared remote-control helpers. |
| `test_armor.py` | Pipeline proof model: one colour per body part plus markers on the wearer's right. |

Full workflow, measurements and open issues: `docs/ARMOUR_RENDERING.md`.

```
py art/armour/divine_ascendant/build.py                        # all four tiers: geometry, UVs, texture, animation
py tools/objcubed/contact_sheet.py build/contact/divine_ascendant.png "art/armour/divine_ascendant/*.bbmodel"
py tools/objcubed/build_equipment.py --config divine_ascendant_  # export into resourcepack/pack + armor.yml
py resourcepack/zip-pack.py
```

## Modelling conventions (obj³ armour)

* Groups named after body parts (`head`, `body`, `right_arm`, `left_arm`, `waist`, `right_leg`, `left_leg`,
  `right_foot`, `left_foot`) are tagged automatically by `bbmodel.py`. **Tags are required**: without them obj³
  anchors a part at its bounding box instead of the joint, and parts land in the wrong place.
* Pivot each group at its vanilla joint: head and body `(0, 24, 0)` (the neck), arms `(±5, 22, 0)`, legs and feet
  `(±1.9, 12, 0)`. The **waist rides the torso bone**, so its pivot is the neck `(0, 24, 0)` too.
* The model faces **north (-z)**; the wearer's **right is +x** (same as MythicArmors templates).
* Free rotations on any axis are fine (Generic Model format).
* Pieces: helmet = head (exported as an item model); chestplate = body + both arms; leggings = both legs + waist;
  boots = both feet.
* Face budget: obj³ draws one armour layer per four faces of the busiest carrier box. `BBModel.cull_hidden()` drops
  buried faces; aim for <= ~280 faces on the torso and <= ~150 per limb.

## Notes

* Core shaders don't run under Iris/OptiFine shader packs, and macOS on 1.21.6+ lacks the GL features used: those
  players see the encoded textures on the body pieces (the item-model helmet is unaffected). See
  `docs/ARMOUR_RENDERING.md`.
* Requires Blockbench desktop (installed with `winget install JannisX11.Blockbench`) and Node 20+.
