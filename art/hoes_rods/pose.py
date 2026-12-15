"""Display transforms of the hoes and rods (the GUI uses the flat icon, so it has no entry here).

Hoes are held like the pickaxes. Rods lean forward over the water; in first person the pole is placed so that its tip
meets the exact point where the game starts the fishing line (near plane x = 0.525, y = -0.1 of the half screen), and in
third person so that its tip is where the vanilla rod's tip is."""
import math

import numpy as np

from kit import HANG
from view import rot

ARM = np.array([.56, -.52, -.72])            # where the game puts the held item in front of the camera
HALF = math.tan(math.radians(35))            # half the height of the 70 degree hand view at distance 1
GRIP = -13.5                                 # the middle of a rod's grip on the model
FIST, VANILLA_TIP = np.array([0, -.03, .06]), np.array([0, .806, .254])          # in the third-person hand, in blocks


def hoe(p):
    s = p.fp.get("scale", .35)
    dx, dy, dz = p.fp.get("shift", (0, 0, 0))
    turn, lean = p.fp.get("yaw", 25), p.fp.get("lean", -22)
    shift = [-.8 + dx, 3.8 + dy, -.8 + dz]
    return {
        "fixed": {"rotation": [0, 180, -45], "translation": [0, 0, 0], "scale": [.56] * 3},
        "ground": {"rotation": [0, 0, -45], "translation": [0, 2, 0], "scale": [.34] * 3},
        "head": {"rotation": [0, 180, -45], "translation": [0, 13, 7], "scale": [.6] * 3},
        "thirdperson_righthand": {"rotation": [0, -90, 10], "translation": [0, 5, 0.8], "scale": [.5] * 3},
        "thirdperson_lefthand": {"rotation": [0, 90, -10], "translation": [0, 5, 0.8], "scale": [.5] * 3},
        "firstperson_righthand": {"rotation": [0, -90 + turn, lean], "translation": shift, "scale": [s] * 3},
        "firstperson_lefthand": {"rotation": [0, 90 + turn, -lean], "translation": shift, "scale": [s] * 3},
    }


def rod(p):
    s, depth = p.fp.get("scale", .32), p.fp.get("depth", 1.0)
    turn, lean = p.fp.get("yaw", 12), p.fp.get("lean", HANG)
    tip = np.array([p.tip[0], p.tip[1], 0.0]) / 16
    target = np.array([.525 * HALF * 16 / 9 * depth, -.1 * HALF * depth, -depth])
    right = target - rot(0, 90 + turn, -lean, order="xyz") @ (tip * s) - ARM
    # the game mirrors the left hand's translation and negates its y and z rotation
    side = np.array([-1, 1, 1])
    left = (target * side - rot(0, 90 - turn, -lean, order="xyz") @ (tip * s) - ARM * side) * side
    # third person: the grip lies in the fist and the tip where the vanilla rod's is, so turn and scale to fit both
    span = tip - np.array([0, GRIP / 16, 0])
    reach = VANILLA_TIP - FIST
    lift = round(math.degrees(math.atan2(reach[1], -reach[2]) - math.atan2(span[1], span[0])), 2)
    s3 = round(float(np.hypot(*reach[1:]) / np.hypot(*span[:2])), 3)
    end = VANILLA_TIP - rot(0, 90, lift, order="xyz") @ (tip * s3)
    r, q, e = ([round(float(v) * 16, 3) for v in w] for w in (right, left, end))
    return {
        "fixed": {"rotation": [0, 180, -45], "translation": [0, 0, 0], "scale": [.52] * 3},
        "ground": {"rotation": [0, 0, -45], "translation": [0, 2, 0], "scale": [.32] * 3},
        "head": {"rotation": [0, 180, -45], "translation": [0, 13, 7], "scale": [.6] * 3},
        "thirdperson_righthand": {"rotation": [0, 90, lift], "translation": e, "scale": [s3] * 3},
        "thirdperson_lefthand": {"rotation": [0, -90, -lift], "translation": e, "scale": [s3] * 3},
        "firstperson_righthand": {"rotation": [0, 90 + turn, -lean], "translation": r, "scale": [s] * 3},
        "firstperson_lefthand": {"rotation": [0, -90 + turn, lean], "translation": q, "scale": [s] * 3},
    }
