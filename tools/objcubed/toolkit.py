"""Held tools as editable Blockbench models and vanilla item models (pickaxes, hoes, rods, weapons, artefacts).

    from toolkit import ToolBuilder
    t = ToolBuilder("jade_pickaxe_3", out_dir, kind="pickaxe")
    t.add(t.tool, (-0.7, -8, -0.7), (0.7, 4, 0.7), WOOD, "handle")
    t.finish(pack_dir, "ascending", "tools/jade_pickaxe_3")

A ToolBuilder is a SetBuilder (all its primitives, patterns and helpers) with one bone, "tool". Model the tool upright
around the origin: the handle along +y with the grip near y = -8 and the head near y = +8, the head's span along x.
finish() saves the .bbmodel and writes the item model (display transforms show it diagonally like a vanilla tool in
the hand, the GUI, on the ground and in frames), its texture (animated when an animation is given) and the item
definition; rods also get a `_cast` model (finish(cast_hide=[keys]) leaves those parts out) switched by the vanilla
fishing_rod/cast property.
"""
import json
import os
import pathlib

from bbmodel import BBModel
from pixelpaint import Atlas
from setkit import SetBuilder

HANDHELD = {
    "gui": {"rotation": [12, -24, -45], "translation": [0, 0, 0], "scale": [0.92, 0.92, 0.92]},
    "fixed": {"rotation": [0, 180, -45], "translation": [0, 0, 0], "scale": [1.0, 1.0, 1.0]},
    "ground": {"rotation": [0, 0, -45], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]},
    "head": {"rotation": [0, 180, -45], "translation": [0, 13, 7], "scale": [1, 1, 1]},
    "thirdperson_righthand": {"rotation": [0, -90, 10], "translation": [0, 3.5, 0.5], "scale": [0.72, 0.72, 0.72]},
    "thirdperson_lefthand": {"rotation": [0, 90, -10], "translation": [0, 3.5, 0.5], "scale": [0.72, 0.72, 0.72]},
    "firstperson_righthand": {"rotation": [0, -90, -20], "translation": [1.8, 1.6, 0.6], "scale": [0.44, 0.44, 0.44]},
    "firstperson_lefthand": {"rotation": [0, 90, 20], "translation": [1.8, 1.6, 0.6], "scale": [0.44, 0.44, 0.44]},
}
ROD = {
    "gui": {"rotation": [12, -24, -45], "translation": [0, 0, 0], "scale": [0.82, 0.82, 0.82]},
    "fixed": {"rotation": [0, 180, -45], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
    "ground": {"rotation": [0, 0, -45], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "head": {"rotation": [0, 180, -45], "translation": [0, 13, 7], "scale": [1, 1, 1]},
    "thirdperson_righthand": {"rotation": [0, 90, 10], "translation": [0, 3.5, 2.0], "scale": [0.66, 0.66, 0.66]},
    "thirdperson_lefthand": {"rotation": [0, -90, -10], "translation": [0, 3.5, 2.0], "scale": [0.66, 0.66, 0.66]},
    "firstperson_righthand": {"rotation": [0, 90, -20], "translation": [1.2, 0.6, 0.8], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, -90, 20], "translation": [1.2, 0.6, 0.8], "scale": [0.4, 0.4, 0.4]},
}


# icons and props (menu icons, artefacts, emblems, followers): GUI three-quarter view, held like a block
ICON = {
    "gui": {"rotation": [18, -32, 0], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1.0, 1.0, 1.0]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.45, 0.45, 0.45]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.4, 0.4, 0.4]},
    "thirdperson_lefthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.4, 0.4, 0.4]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
}


class ToolBuilder(SetBuilder):
    def __init__(self, name: str, out_dir: str, kind: str = "pickaxe", size: int = 64):
        # a SetBuilder with a single bone; the armour bones are not created
        self.name, self.out_dir, self.size, self.display, self.kind = name, out_dir, size, None, kind
        self.atlas = Atlas(size, size)
        self.model = BBModel(name, size, size)
        self.keys, self._painted = {}, set()
        self.tool = self.model.group("tool", (0, 0, 0))

    def finish(self, pack, ns, path, animation=None, frames=0, cast_hide=(), display=None):
        import sys
        sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
        from item_model import export_item_model
        m = self.model
        m.texture(self.name, self.atlas.image)
        m.cull_hidden()
        os.makedirs(self.out_dir, exist_ok=True)
        bb = os.path.join(self.out_dir, f"{self.name}.bbmodel")
        m.save(bb)
        anim_path = None
        if animation and frames:
            from PIL import Image
            strip = Image.new("RGBA", (self.size, self.size * frames))
            for f in range(frames):
                frame = self.atlas.image.copy()
                animation(f, frame)
                strip.paste(frame, (0, self.size * f))
            anim_path = os.path.join(self.out_dir, f"{self.name}_anim.png")
            strip.save(anim_path)
        display = display or (ROD if self.kind == "rod" else ICON if self.kind == "icon" else HANDHELD)
        pack = pathlib.Path(pack)
        if self.kind == "rod":
            items = {"model": {"type": "minecraft:condition", "property": "minecraft:fishing_rod/cast",
                               "on_true": {"type": "minecraft:model", "model": f"{ns}:item/{path}_cast"},
                               "on_false": {"type": "minecraft:model", "model": f"{ns}:item/{path}"}}}
        else:
            items = None
        info = export_item_model(bb, "tool", pack, ns, path, centre=(0, 0, 0), animation=anim_path, display=display,
                                 items_json=items)
        if self.kind == "rod":
            # the cast model: same rod without the hanging line and hook (the real line is drawn while cast)
            hidden = [c for c in self._all_cubes() if any(c.name.startswith(k) for k in cast_hide)]
            saved = [(c, dict(c.faces)) for c in hidden]
            for c in hidden:
                c.faces = {f: None for f in c.faces}
            cast_bb = os.path.join(self.out_dir, f"{self.name}_cast.bbmodel")
            m.save(cast_bb)
            export_item_model(cast_bb, "tool", pack, ns, f"{path}_cast", centre=(0, 0, 0), animation=anim_path,
                              display=display, items_json=False)
            os.remove(cast_bb)
            for c, faces in saved:
                c.faces = faces
        return info

    def _all_cubes(self):
        out = []

        def rec(g):
            for ch in g.children:
                if hasattr(ch, "children"):
                    rec(ch)
                else:
                    out.append(ch)
        rec(self.tool)
        return out
