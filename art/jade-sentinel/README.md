# Jade Sentinel armour

Jade Talisman I uses this original armour in AscendingGens. The set has four inventory
models and two 256 × 128 worn textures mapped to the vanilla humanoid equipment layers.
The visual direction pairs deep jade lamellar plates with ivory cloth, antique gold
fittings, cloud motifs and a charcoal sash.

The built-in imagegen prompt requested a flat orthographic material sheet with four
columns and two rows. The panels depict the front and back of the cuirass, sleeve,
trouser tasset, boot, helmet, jade scales and engraved gold. The original generated
sheet is `material-sheet.png`.

From the repository root, run `java art/jade-sentinel/BakeSentinel.java` followed by
`python resourcepack/zip-pack.py`. Reapply these generation steps after a full inherited
pack rebuild. Existing server configurations that still use `atl_prismarine_1` can
change the Jade Talisman I model to `"ascending:jade_sentinel"` after installing the
updated plugin and pack.

`python dev/review_sentinel.py` places a tagged armour stand at the dev review site.
Pass `--inventory` to give the four visual test items to DevTester as well.
