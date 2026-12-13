# Wanderer I armour

The original built-in ImageGen material sheet uses unbleached flax, faded indigo
and walnut. The prompt called for eight panels in a flat grid, including a
diagonal lapel, mountain insignia, rolled cuffs, patched trousers, wraps and a
cloth hood. The source is `material-sheet.png`.

Run `java art/jade-sentinel/BakeSentinel.java wanderer` from the repository root,
then `python resourcepack/zip-pack.py`. The converter uses a single boot and
trouser leg from the paired artwork to match Minecraft's mirrored UVs.

The bundled configuration uses `ascending:wanderer` for Wanderer I. Existing
server copies of `armor.yml` can replace `atl_castaway_1` for that set once the
updated plugin and pack are installed. `python dev/review_sentinel.py wanderer`
stages a tagged display stand in the isolated development world.
