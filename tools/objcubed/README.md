# Custom 3D equipment pipeline (obj³ on Minecraft 1.21.11)

Real worn 3D armour for **unmodified vanilla clients**, without paid plugins.

| Piece | What it is |
|---|---|
| `upstream/` | [obj³ (objcubed)](https://github.com/JustJabka/obj-cubed) at upstream commit `ebdb136`, MIT (`upstream/LICENSE`, © Godlander / JustJabka). A Blockbench plugin that encodes model geometry into textures that core shaders rebuild in game. One downstream change: a scripting hook (`window.ObjCubedHeadless`) next to its test hook. |
| `port-1.21.11/` | Its core shaders for **1.21.11** (upstream targets 26.1.2–26.2). Change: armour faces are always identified by the fixed 64×32 humanoid UV layout (`bool arev = true;`), because 1.21.11 submits armour vertices in a different order than 26.1 and the vertex-order path scrambles the parts. Verified in game with MexBot's Druid set (local test only) and our test set. |
| `bbmodel.py` | Writes ordinary editable Blockbench projects (format 5.0, Generic Model) from Python: bone groups with pivots, free-rotated cubes, per-face UVs, embedded textures, and obj³ body-part tags. |
| `bbexport.mjs` | Automated export: starts the installed Blockbench with an isolated profile (`run/blockbench-profile`) and its debugging port, loads the vendored obj³ with file access granted only there, opens each model, runs the real obj³ exporter and quits. No dialogs, no clicks. |
| `test_armor.py` | Pipeline proof model: one colour per body part plus markers on the wearer's right. |

## Modelling conventions (obj³ armour)

* Groups named after body parts (`head`, `body`, `right_arm`, `left_arm`, `waist`, `right_leg`, `left_leg`,
  `right_foot`, `left_foot`) are tagged automatically by `bbmodel.py`. **Tags are required**: without them obj³
  anchors a part at its bounding box instead of the joint, and parts land in the wrong place.
* Pivot each group at its vanilla joint: head and body `(0, 24, 0)` (the neck), arms `(±5, 22, 0)`, legs and feet
  `(±1.9, 12, 0)`. The **waist rides the torso bone**, so its pivot is the neck `(0, 24, 0)` too.
* The model faces **north (-z)**; the wearer's **right is +x** (same as MythicArmors templates).
* Free rotations on any axis are fine (Generic Model format).
* Pieces: helmet = head; chestplate = body + both arms; leggings = both legs + waist; boots = both feet.

## Notes

* Core shaders don't run under Iris/OptiFine shader packs, and macOS on 1.21.6+ lacks the GL features used: those
  players see the encoded textures instead. See `docs/ARMOUR_RENDERING.md` for the fallback plan.
* Requires Blockbench desktop (installed with `winget install JannisX11.Blockbench`) and Node 20+.
