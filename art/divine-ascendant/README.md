# Divine Ascendant I

The built-in ImageGen prompt requested a flat eight-panel equipment sheet in
moon opal, pale electrum, midnight indigo, and icy periwinkle. The main motifs
are a compass star on the chest and an eclipse with constellation tracery
on the back. The original material sheet is `material-sheet.png`.

Run `java art/jade-sentinel/BakeSentinel.java divine_ascendant` and
`python resourcepack/zip-pack.py` at the repository root. The converter maps
the artwork to the humanoid layers and produces Java item models. The crown
uses angled plates and a four-frame interpolated texture on the crystal.
The crystal animation plays client-side through the item atlas.

`model: "ascending:divine_ascendant"` and `model-helmet: true` select this
equipment set in `armor.yml`. The latter tells Minecraft to render the item
model on the head so the outer crown plates are visible. Installed copies of
`armor.yml` need both settings for Divine Ascendant I.

`python dev/review_sentinel.py divine_ascendant` stages the set in the development
world. Front, angled, rear, inventory and pulse-frame evidence is under
`docs/visual-review/divine-ascendant/`.
