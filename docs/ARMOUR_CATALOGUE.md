# Armour catalogue

| Set | Worn armour | Inventory | Review |
|---|---|---|---|
| Jade Talisman I | **Worn 3D** (obj³ + item-model helm): domed lamellar helm with gold cloud crest and wings, heart mirror, layered lamellar shoulder guards, talismans, sash, upturned toes; 126 cubes; animated jade glow | Four 3D models from the set's geometry | Blockbench views; worn in game from four angles, crouch/walk/run/jump, second player; ~0.12 ms per visible wearer |
| Wanderer I | Original flax hood, stitched jacket, patched trousers and wrapped boots | Four original models | Front and rear on a Minecraft 1.21.11 armour stand, and four pieces in the client inventory |
| Divine Ascendant I | **Worn 3D** (obj³ + item-model helm): crowned closed helm, spoked eclipse halo, arc-plate pauldrons, sculpted cuirass with crystal compass star, wing feathers, lotus tassets; ~210 cubes; animated halo glint and crystal pulse | Four 3D models from the set's geometry | Blockbench views; worn in game from six angles, crouch/walk/run/jump, second player; ~0.23 ms per visible wearer |
| Remaining 117 sets | Inherited appearances | Inherited appearances | Original 3D redesigns pending (pipeline: [ARMOUR_RENDERING.md](ARMOUR_RENDERING.md)) |

Jade Sentinel uses the vanilla humanoid silhouette. Cloud scrollwork and the
crossed collar distinguish the front and back, but added head or shoulder
geometry will be needed for sets whose rarity depends on a distinctive outline.
The in-game review did not exercise the progression purchase or wear loop with
a player at the Jade Talisman I tier.

Divine Ascendant I and Jade Talisman I are real worn 3D geometry (`renderer: obj3` in armor.yml); the earlier
flat Jade Sentinel textures (`ascending:jade_sentinel`) stay in the pack as the standard-armour fallback.

Evidence: [Jade Sentinel](visual-review/jade-sentinel/), [Wanderer](visual-review/wanderer/)
and [Divine Ascendant](visual-review/divine-ascendant/).
