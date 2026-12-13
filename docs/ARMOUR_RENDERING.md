# Worn 3D armour on Paper 1.21.11 (vanilla clients)

**Decision (2026-12-14):** real worn 3D armour uses a free, in-repo pipeline:

* **Chestplate, leggings, boots:** [obj³](https://github.com/JustJabka/obj-cubed) (MIT), vendored in
  `tools/objcubed/upstream`, with our core-shader port for 1.21.11 (`tools/objcubed/port-1.21.11`, installed in the pack
  as the format-75 overlay `objcubed_75`). Geometry is encoded into the equipment layer textures; the shaders rebuild
  it on the vanilla armour boxes, so every part follows the game's own limb animation (walk, crouch, swim, attack), with
  no extra entities and no server pose updates.
* **Helmet:** a vanilla item model worn on the head (a head-slot item with no equipment asset renders as its item model,
  like a carved pumpkin). 1.21.11 block models take free x/y/z element rotations (JOML `rotationZYX`, the same order as
  Blockbench), so the sculpted helm keeps its geometry, renders cheaply and is also a true 3D inventory icon.
* **Animation:** texture animation (`.mcmeta`) on the helmet item model: free at render time.

Rejected: MythicArmors and the Armo converter (paid licences; the owner asked for no purchases), display-entity rigs
(visible lag, first-person obstruction: the Codex torso-shell harness, `agdev armorpose`, is superseded and stays a
dev-only experiment), flat texture overlays. CEM-S (MIT) is a fragment-shader raytracer and a candidate for effects,
not for armour.

## How a set is made

1. **Geometry** in a Python build script using `tools/objcubed/setkit.py` (`SetBuilder`: the nine bones at the
   vanilla joints, mirrored pieces, arc plates, discs, face culling, budget check, per-piece staging) over
   `bbmodel.py`, which writes an ordinary editable Blockbench project (`art/<set>/model/<set>.bbmodel`) with obj³
   body-part tags. Example: `art/jade-talisman/model/build_jade_talisman_1.py`. Conventions: `tools/objcubed/README.md`.
   Register the set in `SET_NAMES`, `SET_MODELS` (and `HELMET_ANIMATIONS`) in `build_equipment.py`.
2. **UVs and texture**: `tools/objcubed/pixelpaint.py` gives every face its own atlas rectangle and paints it from the
   set's materials (rim, light, base, shade, deep; trims; faceted emissive crystals). Mirrored pieces share rectangles.
3. **Inspect** in Blockbench: `node tools/objcubed/bbview.mjs <out-dir> <model.bbmodel>` captures textured and solid
   views from five angles. Open the `.bbmodel` in Blockbench to edit by hand.
4. **Export**: `py tools/objcubed/build_equipment.py` runs the real obj³ exporter in Blockbench for each body piece,
   installs the assets under `ascending:` (equipment `<set>_<piece>`), writes the helmet item model
   (`ascending:<set>/helmet`, animated when the build script writes a frame strip) and installs the shader overlay.
   Then `py resourcepack/zip-pack.py`.
5. **Configure** in `armor.yml`: `model: "ascending:<set>", renderer: obj3, icon: "ascending:<icons>"`.
   `Armor.java` then gives the body pieces their per-piece equipment assets (never dyed: obj³ reads the dye as data)
   and the helmet its item model.

## Validation of Divine Ascendant I (first set)

In game on the isolated dev server and client (1.21.11), as the player and on a second player seen from another
client:

* six viewing angles;
* crouch, walk, run and jump: every part follows its limb;
* the halo's travelling glint and the crystal pulse animating, day and night.

The purchased MexBot Druid set (local test only, never committed) rendered correctly through the same pipeline and
served as the quality and technique benchmark: rotated layered plates, deliberate UVs, emissive accents. Our model is
original.

## Performance

The obj³ cost grows linearly with the number of armour layers. Each layer carries four model faces per carrier box
(north, south, west and east; up and down can't be recovered on limb caps), so faces are the budget.
`dev/armor_bench.py` measures frame rate over 20 armour stands (RTX 2060, 1280×720, vsync off):

| 20 stands wearing | added frame time |
|---|---:|
| vanilla diamond | ~0 ms |
| DA1 helmet as obj³ (67 layers, superseded) | +3.6 ms |
| DA1 helmet as item model | +1.0 ms |
| DA1 chestplate, obj³ (70 layers) | +2.4 to +4.5 ms |
| DA1 leggings + boots, obj³ (30 layers) | +0.9 ms |
| **DA1 full set (current)** | **+4.7 ms (~0.23 ms per visible wearer)** |
| **Jade Talisman I full set (67 obj³ layers)** | **+2.4 ms (~0.12 ms per visible wearer)** |
| Wanderer IV (Mortal, 49 layers), at a ~500 fps baseline | +3.3 ms (~0.17 ms per wearer) |
| Cloud Walker IV (Soul-forged, 77 layers), at a ~500 fps baseline | +4.6 ms (~0.23 ms per wearer) |
| Divine Ascendant IV (Primordial, 115 layers, the heaviest set) | +8.6 ms (~0.43 ms per wearer) |

All 120 sets: Mortal sets use 13-59 obj³ layers, Immortal and Divine 14-100, Primordial 100-115. Pack size with all
armour: ~42 MB (each obj³ layer stores a full copy of the piece's model data; sharing one data texture per piece and
indexing layers by their tint would cut this roughly tenfold: an open optimisation).

Budget for new sets: ≤ ~280 faces on the busiest body box (body/torso), ≤ ~150 per limb. `bbmodel.cull_hidden()`
removes buried faces automatically; `hide=(...)` in the build scripts removes faces that are covered in every pose.
Players render only the wearers near them, so private islands cost nothing; crowded hubs are where it adds up.

## Open issues

* **Shader-less clients.** Core shaders don't run under Iris/OptiFine shader packs, and macOS on 1.21.6+ lacks the GL
  features obj³ uses: those players see the encoded data textures on the body pieces. The helmet (item model) is
  unaffected. The same limitation applies to MythicArmors. Possible fallbacks: a server-side opt-out that swaps sets
  to standard textured armour for everyone in a region, or a client setting via a separate "lite" pack. Not built yet.
* **Geometry animation on the body** (obj³ vertex frames) multiplies the data in every layer; keep body animation to
  texture effects until a shader-side procedural animation (per-face spin/pulse flag) is added to the port.
* Further cost reduction in the port: use the unused hat box as a second head carrier, and pack more faces per layer.
