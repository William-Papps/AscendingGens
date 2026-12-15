"""Display transforms of the pickaxe sculptures (the GUI uses the flat icon, so it has no entry here).

First person: the head is turned a little towards the player so its flank shows, and sits right of and below the
crosshair: high enough that the mining swing stays in view, far enough aside that the block stays visible. The widest
heads are scaled down a little (WIDE). Designs can adjust themselves with p.fp = dict(scale=, shift=, yaw=, lean=)."""

WIDE = {"golden_crane": .335, "spirit_fox": .325, "phoenix_flame": .325, "jade_dragon": .32, "celestial_void": .33,
        "eternal_dao": .33, "starsteel": .34, "heavenly_sun": .34, "meteor_iron": .34, "emerald_serpent": .34}


def displays(p):
    theme, _, tier = p.name.partition("_pickaxe")
    s = p.fp.get("scale", WIDE.get(theme, .35) if tier[1:] in ("3", "4", "5") else .35)
    dx, dy, dz = p.fp.get("shift", (0, 0, 0))
    turn, lean = p.fp.get("yaw", 25), p.fp.get("lean", -24)
    shift = [-.8 + dx, 3.8 + dy, -.8 + dz]
    # the game mirrors the left hand's translation and negates its y and z rotation
    return {
        "fixed": {"rotation": [0, 180, -45], "translation": [0, 0, 0], "scale": [.56] * 3},
        "ground": {"rotation": [0, 0, -45], "translation": [0, 2, 0], "scale": [.34] * 3},
        "head": {"rotation": [0, 180, -45], "translation": [0, 13, 7], "scale": [.6] * 3},
        "thirdperson_righthand": {"rotation": [0, -90, 10], "translation": [0, 5, 0.8], "scale": [.5] * 3},
        "thirdperson_lefthand": {"rotation": [0, 90, -10], "translation": [0, 5, 0.8], "scale": [.5] * 3},
        "firstperson_righthand": {"rotation": [0, -90 + turn, lean], "translation": shift, "scale": [s] * 3},
        "firstperson_lefthand": {"rotation": [0, 90 + turn, -lean], "translation": shift, "scale": [s] * 3},
    }
