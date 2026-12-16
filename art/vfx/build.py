"""Builds the whole VFX library into the resource pack and registers it.

    py art/vfx/build.py            everything (sprites, rigs, registry blocks, previews in build/vfx-preview)
    py art/vfx/build.py dragon     only the previews of one module while iterating (nothing is registered)

Outputs: resourcepack/pack/assets/ascending/{items,models/item,textures/item}/vfx/**, the `vfx:` block of
src/main/resources/assets.yml, the VFX table of docs/ASSET_SPECIFICATION.md, rigs in src/main/resources/vfx/rigs and
editable Blockbench sources in art/vfx/models. Run `py resourcepack/zip-pack.py` afterwards.
"""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import dragon      # noqa: E402
import emblems     # noqa: E402
import phoenix     # noqa: E402
import props       # noqa: E402
import sprites     # noqa: E402
import swords      # noqa: E402
import tribulation  # noqa: E402
import tribulation_models  # noqa: E402
from kit import Kit  # noqa: E402


def main():
    kit = Kit()
    sprites.build(kit)
    emblems.build(kit)
    props.previews(props.build(kit))
    rig = dragon.build(kit)
    dragon.previews(rig)
    dragon.set_palette(**dragon.AZURE)
    dragon.build(kit, "dragon_azure", "Call of the River Dragon: the azure river dragon").render("dragon_azure_head.png", yaw=40, pitch=18, zoom=None)
    dragon.set_palette(**dragon.GOLDEN)
    dragon.build(kit, "dragon_gold", "Dragon Gate Carp: the carp become a golden dragon").render("dragon_gold_head.png", yaw=40, pitch=18, zoom=None)
    dragon.set_palette(**tribulation_models.STORM_DRAGON)
    dragon.build(kit, "dragon_storm", "Core Formation breakthrough: the dragon of the storm").render("dragon_storm_head.png", yaw=40, pitch=18, zoom=None)
    tribulation_models.relight_rig("dragon_storm", 0.92)
    dragon.set_palette()
    tribulation_models.previews(tribulation.build(kit))
    swords.previews(swords.build(kit))
    phoenix.previews(phoenix.build(kit))
    kit.finish()


if __name__ == "__main__":
    main()
