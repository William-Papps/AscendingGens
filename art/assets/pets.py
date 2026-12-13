"""Pets: an original 3D model for each of the 91 pets (13 eggs x 7), matching the pets' cultivation names.

    py art/assets/pets.py [pet_id ...]

The inherited models were sea creatures under new names (a squid for the Bamboo Mouse); these replace them at the same
paths: abyssal:pet/<id> (the follower, FIXED display, front +z) and abyssal:pet/<id>_icon (menus: the same model in a
centred three-quarter view). pet-looks.yml (how each pet moves and its size) is rewritten from the new models.

Creatures come from a small set of archetypes (fish, tadpole, frog, turtle, wisp, crab, quadruped, biped, bird,
insect, serpent, snail) driven by a spec per pet (palette, anatomy options, extras such as a lotus, clouds, frost or
lightning). Huge pets are their base pet with a crown, a halo and glowing motes. Editable sources: art/assets/pets/.
"""
import math
import os
import pathlib
import re
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = pathlib.Path(HERE).parents[1]
sys.path.insert(0, str(ROOT / "tools" / "objcubed"))
sys.path.insert(0, HERE)
from bbmodel import _rot_matrix, _to_world     # noqa: E402
from toolkit import ToolBuilder, ICON           # noqa: E402
import forge                                    # noqa: E402
from forge import M, GOLD, JADE, WHITE_JADE    # noqa: E402

PACK = ROOT / "resourcepack" / "pack"
LOOKS = ROOT / "src" / "main" / "resources" / "pet-looks.yml"
OUT = os.path.join(HERE, "pets")


def ramp(name, hexs, accent=None):
    r, g, b = int(hexs[0:2], 16), int(hexs[2:4], 16), int(hexs[4:6], 16)
    tones = []
    for f in (1.34, 1.15, 1.0, 0.76, 0.52):
        if f > 1:
            tones.append("%02X%02X%02X" % tuple(int(c + (255 - c) * (f - 1) * 1.1) for c in (r, g, b)))
        else:
            tones.append("%02X%02X%02X" % tuple(int(c * f) for c in (r, g, b)))
    return M(name, *tones, accent=accent)


EYE_DARK = M("eye_dark", "5A5A6A", "3A3A48", "22222E", "16161E", "0A0A10")
GLOW_EYE = M("eye_glow_p", "FFFFFF", "FFFBE0", "FFE9A0", "F2C24E", "B8861E")
HALO = M("pet_halo", "FFFFFF", "FFF7DA", "FFE7A0", "F2C55E", "BE8E2E")
CLOUD = M("pet_cloud", "FFFFFF", "F6FAFF", "E6EEF8", "C8D4E6", "98A8C0")
FROST = M("pet_frost", "FFFFFF", "EAF8FF", "C4EAFF", "8CCFF2", "4E9ED0")
SPARK = M("pet_spark", "FFFFFF", "FFFBD0", "FFF07A", "F2CF3A", "B89414")
PINK = M("pet_petal", "FFF2F8", "FFD6EA", "F7B2D4", "E08AB8", "A85E88")
LEAF = M("pet_leaf", "C8F0A8", "9AD878", "6EB850", "4C9036", "2E5E20")
COIN = M("pet_coin", "FFF6C8", "FBE08A", "E8BE52", "B8902E", "7A5C18")
STAR = M("pet_star", "FFFFFF", "FFFDE8", "FFF3B8", "F5D97A", "C9A646")
STONE = forge.STONE


def box(t, c, size, mat, key, rot=(0, 0, 0), origin=None, **kw):
    h = [s / 2 for s in size]
    t.add(t.tool, (c[0] - h[0], c[1] - h[1], c[2] - h[2]), (c[0] + h[0], c[1] + h[1], c[2] + h[2]), mat, key, rot=rot,
          origin=origin if origin is not None else c, **kw)


def pair(t, c, size, mat, key, rot=(0, 0, 0), origin=None, **kw):
    """The same box on both sides of x (c on +x; rotation mirrored)."""
    for sx in (1, -1):
        cc = (sx * c[0], c[1], c[2])
        o = None if origin is None else (sx * origin[0], origin[1], origin[2])
        box(t, cc, size, mat, key, rot=(rot[0], sx * rot[1], sx * rot[2]), origin=o, name=f"{key}_{sx:+d}", **kw)


def eyes(t, x, y, z, s=0.7, glow=False):
    pair(t, (x, y, z), (s, s, 0.3), GLOW_EYE if glow else EYE_DARK, "eye", emissive=glow)
    if not glow:
        pair(t, (x - s * 0.2, y + s * 0.2, z + 0.17), (s * 0.3, s * 0.3, 0.05), M("eye_hi", *["FFFFFF"] * 5), "eye_hi")


# ====================================================================== archetypes (front +z, ground y = 0)
def fish(t, P):
    L, H, W = P.get("size", (8.0, 3.6, 2.4))
    col, fin = P["col"], P.get("fin", P["col"])
    y = 4.0
    box(t, (0, y, 0), (W, H, L), col, "body", detail="scales")
    box(t, (0, y - 0.3, L / 2 + 0.6), (W * 0.8, H * 0.8, 1.6), col, "head")
    box(t, (0, y - 0.9, L / 2 + 1.5), (W * 0.5, 0.6, 0.4), EYE_DARK, "mouth")
    box(t, (0, y - H / 2 - 0.15, 0), (W * 0.7, 0.4, L * 0.8), P.get("belly", col), "belly")
    eyes(t, W * 0.4 + 0.02, y + 0.3, L / 2 + 0.9, 0.6)
    for sy in (1, -1):        # forked tail fin
        box(t, (0, y + sy * 1.0, -L / 2 - 1.4), (0.3, 1.0, 3.2), fin, "tail", rot=(sy * -35, 0, 0),
            origin=(0, y, -L / 2), name=f"tail_{sy:+d}")
    box(t, (0, y + H / 2 + 0.7, -0.4), (0.3, 1.6, L * 0.5), fin, "dorsal", rot=(-12, 0, 0), origin=(0, y + H / 2, 0))
    pair(t, (W / 2 + 0.6, y - 0.8, L / 4), (1.4, 0.3, 1.2), fin, "pectoral", rot=(0, 0, -30),
         origin=(W / 2, y - 0.8, L / 4))
    for k, (dx, dz, s) in enumerate(P.get("spots", [])):
        box(t, (dx, y + H / 2 + 0.05, dz), (s, 0.2, s * 1.2), P["spot"], "spot", name=f"spot_{k}")
    if P.get("barbels"):
        pair(t, (W * 0.3, y - 1.0, L / 2 + 2.0), (0.2, 0.2, 2.0), P.get("barbel", fin), "barbel", rot=(20, 20, 0),
             origin=(W * 0.3, y - 0.9, L / 2 + 1.2))
    if P.get("wings"):        # Sky Carp: wing fins and a cloud underneath
        pair(t, (W / 2 + 2.4, y + 0.6, 0.2), (4.6, 0.3, 2.6), P.get("wing", fin), "wing", rot=(0, 10, 25),
             origin=(W / 2, y + 0.4, 0.2))
    return {"head": (0, y + H / 2, L / 2 + 0.6), "hs": W, "back": (0, y + H / 2, 0)}


def ray(t, P):
    """A gliding ray of mist: a flat diamond body with broad wings and a long tail."""
    col = P["col"]
    y = 3.0
    box(t, (0, y, 0), (3.6, 1.4, 6.0), col, "body")
    for k in range(3):
        pair(t, (2.4 + k * 1.8, y, 0.4 - k * 0.5), (2.4, 0.6 - 0.1 * k, 5.0 - k * 1.2), col, f"wing{k}",
             rot=(0, 0, -6 - 4 * k), origin=(1.6, y, 0))
    box(t, (0, y, -6.0), (0.4, 0.4, 6.0), col, "tail")
    box(t, (0, y - 0.1, 3.6), (2.4, 0.9, 1.4), col, "head")
    eyes(t, 0.9, y + 0.5, 4.32, 0.5, glow=P.get("glow_eyes", False))
    t.cloud(t.tool, (0, y - 1.4, -1.0), 3.4, CLOUD, "mist", parts=3)
    return {"head": (0, y + 0.7, 3.6), "hs": 2.4, "back": (0, y + 0.7, 0)}


def tadpole(t, P):
    col = P["col"]
    y = 2.6
    box(t, (0, y, 1.0), (3.2, 2.6, 3.4), col, "head")
    for k in range(3):
        box(t, (0, y, -1.4 - 1.3 * k), (1.6 - 0.4 * k, 1.8 - 0.4 * k, 1.5), col, "tail", name=f"tail_{k}")
    box(t, (0, y + 0.2, -5.4), (0.2, 1.6, 2.4), P.get("fin", col), "fin", rot=(0, 15, 0), origin=(0, y, -4.4))
    eyes(t, 1.0, y + 0.6, 2.72, 0.6)
    if P.get("leaf"):         # a lily-pad hat
        t.disc(t.tool, (0, y + 1.6, 0.6), 1.5, 0.3, LEAF, "pad", steps=2, facing="y")
    return {"head": (0, y + 1.3, 1.0), "hs": 3.2, "back": (0, y + 1.3, 0)}


def frog(t, P):
    col, belly = P["col"], P.get("belly", P["col"])
    W = P.get("w", 5.4)
    y = 2.4
    box(t, (0, y, -0.4), (W, 3.4, 5.4), col, "body", detail="scales" if P.get("toad") else None)
    box(t, (0, y - 0.9, 0.4), (W - 0.8, 1.8, 4.8), belly, "belly")
    box(t, (0, y + 1.4, 2.6), (W - 0.4, 2.2, 3.0), col, "head")
    box(t, (0, y + 0.5, 4.1), (W - 1.4, 0.3, 0.2), EYE_DARK, "smile")
    for sx in (1, -1):        # bulging eyes
        box(t, (sx * (W / 2 - 0.9), y + 2.8, 2.8), (1.6, 1.4, 1.6), col, "eye_bump", name=f"eye_bump_{sx:+d}")
        box(t, (sx * (W / 2 - 0.9), y + 3.0, 3.62), (0.8, 0.8, 0.12), EYE_DARK, "eye_p", name=f"eye_p_{sx:+d}")
    pair(t, (W / 2 + 0.3, 0.8, -1.4), (1.6, 1.6, 4.2), col, "haunch")
    pair(t, (W / 2 + 0.4, 0.2, 1.4), (1.8, 0.4, 1.4), col, "foot_back")
    pair(t, (W / 2 - 0.6, 0.8, 2.8), (0.8, 1.6, 0.8), col, "arm")
    for k, (dx, dz) in enumerate(P.get("spots", [])):
        box(t, (dx, y + 1.75, dz), (1.0, 0.15, 1.0), P["spot"], "spot", name=f"spot_{k}")
    if P.get("coin"):         # the money toad: a coin in the mouth, sitting on a pile of coins
        t.disc(t.tool, (0, y + 0.4, 4.4), 1.3, 0.35, COIN, "coin_mouth", steps=2)
        for k in range(3):
            t.disc(t.tool, (0, 0.2 + 0.35 * k - 0.6, 0), 3.4 - 0.6 * k, 0.35, COIN, f"coin_pile{k}", steps=2, facing="y")
    return {"head": (0, y + 2.6, 2.6), "hs": W - 0.4, "back": (0, y + 1.7, -0.6)}


def turtle(t, P):
    shell, skin = P["shell"], P["skin"]
    y = 2.0
    t.cone_plates(t.tool, (0, y + 3.0, 0), 4.4, 34, 8, 0.7, shell, "shell", detail="hex")
    t.disc(t.tool, (0, y - 0.1, 0), 4.6, 0.8, P.get("rim", shell), "rim", steps=2, facing="y")
    t.disc(t.tool, (0, y - 0.8, 0), 4.0, 0.8, skin, "plastron", steps=2, facing="y")
    box(t, (0, y - 0.2, 4.4), (1.6, 1.3, 2.0), skin, "neck")
    box(t, (0, y + 0.2, 5.8), (2.2, 1.8, 2.2), skin, "head")
    eyes(t, 0.75, y + 0.6, 6.92, 0.5)
    for x, z in ((2.8, 2.4), (-2.8, 2.4), (2.8, -2.4), (-2.8, -2.4)):
        box(t, (x, 0.8, z), (1.6, 1.8, 1.6), skin, "leg", name=f"leg_{x:+.0f}_{z:+.0f}")
    box(t, (0, y - 0.5, -4.8), (0.6, 0.5, 1.6), skin, "tail")
    if P.get("lotus"):
        t.lotus(t.tool, (0, y + 3.0, 0), 6, 2.0, 1.2, 50, PINK, "lotus", radius=0.4)
        t.gem(t.tool, (0, y + 3.6, 0), 0.9, HALO, "lotus_heart", rot=(0, 45, 0))
    if P.get("moss"):
        for k, (x, z) in enumerate(((1.6, 0.6), (-1.4, -1.2), (0.2, 1.8))):
            t.cloud(t.tool, (x, y + 2.2, z), 1.4, LEAF, "moss", parts=3, name=f"moss_{k}")
    if P.get("stars"):
        for k in range(5):
            a = 72 * k
            t.gem(t.tool, (2.4 * math.sin(math.radians(a)), y + 1.8, 2.4 * math.cos(math.radians(a))), 0.7, STAR,
                  "shell_star", name=f"shell_star_{k}")
    return {"head": (0, y + 1.1, 5.8), "hs": 2.2, "back": (0, y + 3.0, 0)}


def wisp(t, P):
    """Floating spirits: a soft body, big eyes, little arms and a trailing tail; shape options per spirit."""
    col, glow = P["col"], P.get("glow", True)
    y = 4.0
    kind = P.get("kind", "wisp")
    if kind == "ghost":
        t.cone_plates(t.tool, (0, y + 2.4, 0), 2.8, 70, 8, 0.4, col, "robe", detail="weave")
        box(t, (0, y + 2.6, 0), (3.2, 3.0, 3.2), col, "hood")
        box(t, (0, y + 2.4, 1.62), (2.2, 1.8, 0.1), EYE_DARK, "face")
        eyes(t, 0.6, y + 2.6, 1.72, 0.5, glow=True)
        pair(t, (2.0, y + 0.8, 0.6), (0.8, 2.4, 0.8), col, "sleeve", rot=(-30, 0, -15), origin=(1.6, y + 1.8, 0.6))
        return {"head": (0, y + 4.1, 0), "hs": 3.2, "back": (0, y + 3.0, 0)}
    if kind == "ink":         # ink-wash spirit: a dark ink head with brush-stroke tendrils
        box(t, (0, y + 1.0, 0), (4.0, 3.6, 3.6), col, "head")
        box(t, (0, y + 2.9, 0), (3.0, 0.6, 2.8), col, "crown")
        eyes(t, 1.0, y + 1.4, 1.82, 0.7, glow=True)
        for k in range(6):
            a = 60 * k + 30
            x, z = 1.4 * math.sin(math.radians(a)), 1.4 * math.cos(math.radians(a))
            box(t, (x, y - 1.6, z), (0.7, 3.8, 0.7), col, "tendril", rot=(25 * math.cos(math.radians(a)), 0,
                                                                            -25 * math.sin(math.radians(a))),
                origin=(x, y - 0.6, z), name=f"tendril_{k}")
            box(t, (x, y - 3.6, z), (0.9, 0.9, 0.9), P.get("tip", col), "tendril_tip", rot=(25 * math.cos(math.radians(a)), 0,
                                                                                         -25 * math.sin(math.radians(a))),
                origin=(x, y - 0.6, z), name=f"tip_{k}")
        return {"head": (0, y + 3.2, 0), "hs": 4.0, "back": (0, y + 3.0, 0)}
    if kind == "puff":        # a fluffy blossom puff
        t.cloud(t.tool, (0, y, 0), 5.0, col, "puff", alt=P.get("alt"), parts=5)
        eyes(t, 0.9, y + 0.3, 2.05, 0.6)
        for k in range(5):
            a = 72 * k
            t.add(t.tool, (-0.6, y + 2.2, -0.1), (0.6, y + 3.8, 0.1), PINK, "petal", rot=(30, a, 0),
                  origin=(0, y + 2.2, 0), name=f"petal_{k}")
        return {"head": (0, y + 2.6, 0), "hs": 4.0, "back": (0, y + 2.6, 0)}
    # the classic wisp: a rounded body with a curling tail
    box(t, (0, y, 0), (3.6, 3.4, 3.4), col, "body", emissive=glow)
    box(t, (0, y, 0), (2.8, 4.0, 2.8), col, "body_v", emissive=glow)
    box(t, (0, y, 0), (4.2, 2.6, 2.6), col, "body_h", emissive=glow)
    eyes(t, 0.8, y + 0.4, 2.0, 0.7)
    pair(t, (2.3, y - 0.4, 0.4), (1.0, 0.6, 0.6), col, "arm", rot=(0, 0, -25), origin=(1.8, y - 0.2, 0.4),
         emissive=glow)
    for k in range(3):
        box(t, (0, y - 1.4 - 0.4 * k, -1.8 - 1.0 * k), (1.6 - 0.4 * k, 1.2 - 0.3 * k, 1.4), col, "wisp_tail",
            emissive=glow, name=f"wisp_tail_{k}")
    top = P.get("top")
    if top == "petals":
        t.lotus(t.tool, (0, y + 1.8, 0), 5, 1.8, 1.0, 40, P.get("petal", PINK), "head_petal", radius=0.4)
    elif top == "lotus":
        t.lotus(t.tool, (0, y + 1.8, 0), 8, 2.0, 1.1, 55, PINK, "head_lotus", radius=0.6)
        t.gem(t.tool, (0, y + 2.4, 0), 0.8, HALO, "lotus_seed", rot=(0, 45, 0))
    elif top == "leaf":
        for k in range(3):
            t.add(t.tool, (-0.5, y + 1.8, -0.1), (0.5, y + 4.2, 0.1), LEAF, "bamboo_leaf", rot=(25, 120 * k, 0),
                  origin=(0, y + 1.8, 0), name=f"bamboo_leaf_{k}")
        box(t, (0, y + 2.6, 0), (0.6, 1.6, 0.6), M("bamboo", "D8F0A0", "B4D878", "8EBA52", "6A9236", "445E20"), "stalk")
    elif top == "pollen":
        for k in range(4):
            a = 90 * k + 45
            t.gem(t.tool, (2.6 * math.sin(math.radians(a)), y + 1.6, 2.6 * math.cos(math.radians(a))), 0.8, SPARK,
                  "pollen", name=f"pollen_{k}")
    elif top == "frost":
        for k in range(4):
            t.add(t.tool, (-0.3, y + 1.6, -0.3), (0.3, y + 3.6, 0.3), FROST, "frost_spike", rot=(20, 90 * k + 45, 0),
                  origin=(0, y + 1.6, 0), detail="facet", emissive=True, name=f"frost_spike_{k}")
    elif top == "star":
        for k in range(5):
            t.add(t.tool, (-0.4, y + 1.6, -0.15), (0.4, y + 3.6, 0.15), STAR, "star_ray", rot=(0, 0, 72 * k - 144),
                  origin=(0, y + 1.0, 0), emissive=True, name=f"star_ray_{k}")
    elif top == "mist":
        t.cloud(t.tool, (0, y + 1.8, -0.4), 2.6, CLOUD, "mist_cap", parts=3)
    return {"head": (0, y + 2.0, 0), "hs": 3.6, "back": (0, y + 2.0, 0)}


def crab(t, P):
    col = P["col"]
    y = 2.6
    box(t, (0, y, 0), (5.6, 2.2, 4.2), col, "carapace", detail=P.get("detail", "scales"))
    box(t, (0, y + 1.1, -0.2), (4.4, 0.6, 3.4), col, "carapace_top")
    for sx in (1, -1):
        for k in range(3):
            z = 1.2 - 1.2 * k
            box(t, (sx * 3.6, y - 0.8, z), (2.4, 0.5, 0.5), col, "leg", rot=(0, 0, sx * -35),
                origin=(sx * 2.6, y - 0.2, z), name=f"leg_{sx:+d}_{k}")
        box(t, (sx * 2.4, y + 0.2, 3.0), (0.8, 0.8, 2.0), col, "arm", rot=(0, sx * -25, 0), origin=(sx * 2.2, y, 2.0),
            name=f"arm_{sx:+d}")
        cw = P.get("claw", 1.0)
        box(t, (sx * 3.0, y + 0.5, 4.6), (1.8 * cw, 1.6 * cw, 2.4 * cw), P.get("claw_col", col), "claw",
            rot=(0, sx * -15, 0), name=f"claw_{sx:+d}")
        box(t, (sx * 3.0, y + 1.4 * cw, 5.4), (0.6, 0.6, 1.6), P.get("claw_col", col), "pincer", rot=(-20, 0, 0),
            origin=(sx * 3.0, y + 1.0, 4.8), name=f"pincer_{sx:+d}")
        box(t, (sx * 1.0, y + 1.8, 1.9), (0.4, 1.4, 0.4), col, "stalk", name=f"stalk_{sx:+d}")
        box(t, (sx * 1.0, y + 2.6, 1.9), (0.7, 0.7, 0.7), EYE_DARK, "eye", name=f"eye_{sx:+d}")
    if P.get("crystals"):
        for k, (x, z, h) in enumerate(((0, -0.4, 3.0), (1.4, 0.4, 2.0), (-1.4, 0.0, 2.4), (0.6, -1.4, 1.6))):
            t.add(t.tool, (x - 0.5, y + 1.2, z - 0.5), (x + 0.5, y + 1.2 + h, z + 0.5), P["crystals"], "crystal",
                  rot=(10, 45, 12 * (k - 1.5)), origin=(x, y + 1.2, z), detail="facet", emissive=True,
                  name=f"crystal_{k}")
    if P.get("stinger"):      # Mire Scorpion: a segmented tail arching forward over the back
        for k in range(5):
            a = -20 + 38 * k
            r = 3.0
            yy, zz = y + 1.0 + r * math.sin(math.radians(min(a + 20, 160))), -2.2 - r * math.cos(math.radians(min(a + 20, 160))) * 0.8
            box(t, (0, yy, zz), (1.2 - 0.12 * k, 1.0, 1.2), col, "tail_seg", rot=(a, 0, 0), name=f"tail_seg_{k}")
        t.gem(t.tool, (0, y + 3.6, 0.4), 0.9, P.get("sting", GLOW_EYE), "sting", rot=(45, 0, 0))
    return {"head": (0, y + 1.4, 1.6), "hs": 4.4, "back": (0, y + 1.4, 0)}


def quad(t, P):
    """A four-legged creature from body, head, ears, tail and options (antlers, mane, spines, wings, stripes ...)."""
    col = P["col"]
    belly = P.get("belly", col)
    bw, bh, bl = P.get("body", (3.6, 3.2, 6.0))
    hw, hh, hl = P.get("head", (3.2, 3.0, 3.0))
    lh, lw = P.get("legs", (2.6, 1.0))
    by = lh + bh / 2 - 0.4
    box(t, (0, by, 0), (bw, bh, bl), col, "body", detail=P.get("detail"))
    box(t, (0, by - bh / 2 + 0.4, 0.4), (bw - 0.6, 0.9, bl - 1.4), belly, "belly")
    hy = by + bh / 2 + P.get("head_lift", 0.4)
    hz = bl / 2 + hl / 2 - 0.8
    if P.get("neck"):
        box(t, (0, by + bh / 2 + 0.6, bl / 2 - 0.4), (hw * 0.55, P["neck"], hw * 0.6), col, "neck", rot=(20, 0, 0),
            origin=(0, by + bh / 2 - 0.4, bl / 2 - 0.4))
        hy += P["neck"] * 0.7
        hz += 0.6
    box(t, (0, hy, hz), (hw, hh, hl), col, "head", detail=P.get("head_detail"))
    sw, sh, sl = P.get("snout", (hw * 0.5, hh * 0.45, 1.4))
    if sl > 0:
        box(t, (0, hy - hh / 2 + sh / 2 + 0.1, hz + hl / 2 + sl / 2), (sw, sh, sl), P.get("muzzle", belly), "snout")
        box(t, (0, hy - hh / 2 + sh + 0.0, hz + hl / 2 + sl - 0.1), (sw * 0.45, 0.4, 0.3), P.get("nose", EYE_DARK), "nose")
    eyes(t, hw / 2 - 0.7, hy + 0.3, hz + hl / 2 + 0.05, P.get("eye", 0.7), glow=P.get("glow_eyes", False))
    ears = P.get("ears", "point")
    if ears == "point":
        pair(t, (hw / 2 - 0.6, hy + hh / 2 + 0.7, hz - 0.3), (1.0, 1.5, 0.5), col, "ear", rot=(0, 0, -10),
             origin=(hw / 2 - 0.6, hy + hh / 2, hz - 0.3))
    elif ears == "round":
        pair(t, (hw / 2 - 0.4, hy + hh / 2 + 0.4, hz - 0.3), (1.1, 1.0, 0.5), P.get("ear_col", col), "ear")
    elif ears == "long":
        pair(t, (hw / 2 - 0.7, hy + hh / 2 + 2.0, hz - 0.6), (0.9, 4.0, 0.5), col, "ear", rot=(-12, 0, -8),
             origin=(hw / 2 - 0.7, hy + hh / 2, hz - 0.6))
        pair(t, (hw / 2 - 0.7, hy + hh / 2 + 2.0, hz - 0.33), (0.5, 3.2, 0.05), PINK, "ear_in", rot=(-12, 0, -8),
             origin=(hw / 2 - 0.7, hy + hh / 2, hz - 0.6))
    elif ears == "small":
        pair(t, (hw / 2 - 0.4, hy + hh / 2 + 0.3, hz - 0.4), (0.8, 0.7, 0.4), col, "ear")
    for x, z in ((bw / 2 - lw / 2 - 0.1, bl / 2 - lw / 2 - 0.4), (bw / 2 - lw / 2 - 0.1, -bl / 2 + lw / 2 + 0.4)):
        pair(t, (x, lh / 2, z), (lw, lh + 0.4, lw), P.get("leg_col", col), "leg" + ("f" if z > 0 else "b"))
        if P.get("hooves"):
            pair(t, (x, 0.25, z), (lw + 0.15, 0.5, lw + 0.15), P["hooves"], "hoof" + ("f" if z > 0 else "b"))
    tail = P.get("tail", "thin")
    ty, tz = by + bh / 2 - 0.6, -bl / 2
    if tail == "thin":
        box(t, (0, ty + 0.2, tz - 1.8), (0.5, 0.5, 4.0), col, "tail", rot=(15, 0, 0), origin=(0, ty, tz))
    elif tail == "bushy":
        box(t, (0, ty + 0.4, tz - 2.2), (1.6, 1.6, 4.6), col, "tail", rot=(35, 0, 0), origin=(0, ty, tz), detail="fringe")
        box(t, (0, ty + 0.4, tz - 4.9), (1.7, 1.7, 1.0), P.get("tail_tip", belly), "tail_tip", rot=(35, 0, 0),
            origin=(0, ty, tz))
    elif tail == "puff":
        box(t, (0, ty + 0.4, tz - 0.6), (1.6, 1.6, 1.4), P.get("tail_tip", belly), "tail")
    elif tail == "thick":
        box(t, (0, ty - 0.6, tz - 2.0), (1.4, 1.0, 4.2), col, "tail", rot=(10, 0, 0), origin=(0, ty, tz))
    elif tail == "tuft":
        box(t, (0, ty, tz - 1.8), (0.5, 0.5, 3.6), col, "tail", rot=(25, 0, 0), origin=(0, ty, tz))
        box(t, (0, ty, tz - 4.0), (1.0, 1.0, 1.2), P.get("tail_tip", col), "tail_tip", rot=(25, 0, 0),
            origin=(0, ty, tz))
    for k, z in enumerate(P.get("stripes", [])):
        box(t, (0, by + 0.2, z), (bw + 0.1, bh - 0.3, 0.45), P["stripe"], "stripe", name=f"stripe_{k}")
    for k, (x, z) in enumerate(P.get("patches", [])):
        box(t, (x, by + bh / 2 + 0.05, z), (1.4, 0.15, 1.6), P["patch"], "patch", name=f"patch_{k}")
    if P.get("eye_patches"):  # the panda's eye patches and black ears and legs
        pair(t, (hw / 2 - 0.7, hy + 0.2, hz + hl / 2 + 0.01), (1.3, 1.2, 0.05), P["eye_patches"], "eye_patch")
    if P.get("mane"):
        box(t, (0, hy - 0.2, hz - hl / 2 - 0.2), (hw + 1.6, hh + 1.4, 1.6), P["mane"], "mane", detail="fringe")
        box(t, (0, hy + hh / 2 + 0.3, hz - 0.2), (hw + 0.4, 1.0, hl - 0.6), P["mane"], "mane_top", detail="fringe")
    if P.get("spines"):
        for k in range(10):
            a, row = (k % 5) * 36 - 72, k // 5
            x = (bw / 2) * math.sin(math.radians(a))
            box(t, (x, by + bh / 2 + 0.6, -bl / 2 + 1.2 + row * 2.4 + (k % 2) * 0.8), (0.4, 1.8, 0.4), P["spines"],
                "spine", rot=(-25, 0, -a * 0.8), origin=(x, by + bh / 2 - 0.2, 0), name=f"spine_{k}")
    if P.get("antlers"):
        n = P["antlers"]
        for sx in (1, -1):
            base = (sx * (hw / 2 - 0.6), hy + hh / 2, hz - 0.4)
            box(t, (base[0], base[1] + 1.6 + 0.3 * n, base[2]), (0.4, 3.2 + 0.6 * n, 0.4), P.get("antler", WHITE_JADE),
                "antler", rot=(-15, 0, sx * -18), origin=base, name=f"antler_{sx:+d}",
                emissive=P.get("antler_glow", False))
            for k in range(n):
                yy = base[1] + 1.4 + 1.0 * k
                box(t, (base[0] + sx * 0.9, yy + 0.6, base[2]), (0.3, 1.6, 0.3), P.get("antler", WHITE_JADE), "tine",
                    rot=(-20, 0, sx * -55), origin=(base[0] + sx * 0.2, yy, base[2]), name=f"tine_{sx:+d}_{k}",
                    emissive=P.get("antler_glow", False))
    if P.get("horn"):
        box(t, (0, hy + hh / 2 + 1.0, hz + 0.4), (0.5, 2.2, 0.5), P["horn"], "horn", rot=(25, 0, 0),
            origin=(0, hy + hh / 2, hz + 0.4))
    if P.get("wings"):
        for k in range(3):
            pair(t, (bw / 2 + 1.6 + 0.6 * k, by + 1.2 + 0.4 * k, -0.6 * k), (3.4 + 0.8 * k, 0.4, 1.4), P["wings"],
                 f"wing{k % 2}", rot=(0, 10, 25 + 18 * k), origin=(bw / 2, by + 1.0, 0))
    return {"head": (0, hy + hh / 2, hz), "hs": hw, "back": (0, by + bh / 2, 0), "feet": [(x, z) for x in
            (bw / 2 - lw / 2 - 0.1, -(bw / 2 - lw / 2 - 0.1)) for z in (bl / 2 - lw / 2 - 0.4, -bl / 2 + lw / 2 + 0.4)]}


def biped(t, P):
    """Small upright figures: imps, golems, monkeys, apes, disciples and elders."""
    col, kind = P["col"], P.get("kind", "imp")
    lh = P.get("legs", 2.4)
    tw, th, td = P.get("torso", (3.6, 3.6, 2.4))
    hs = P.get("head", 3.0)
    ty = lh + th / 2
    hy = lh + th + hs / 2 - 0.2
    if kind in ("elder", "hermit"):
        t.cone_plates(t.tool, (0, lh + th, 0), 2.8, 72, 8, 0.4, P["robe"], "robe", detail="weave")
        box(t, (0, ty + 0.4, 0), (tw, th - 0.8, td), P["robe"], "torso", detail="weave")
        box(t, (0, ty - 0.4, 0), (tw + 0.1, 0.6, td + 0.1), P.get("sash", GOLD), "sash")
    else:
        pair(t, (tw / 2 - 0.8, lh / 2, 0), (1.2, lh, 1.2), P.get("leg_col", col), "leg")
        box(t, (0, ty, 0), (tw, th, td), col, "torso", detail=P.get("detail"))
        if P.get("belly"):
            box(t, (0, ty - 0.2, td / 2 + 0.05), (tw - 1.2, th - 1.2, 0.1), P["belly"], "belly_patch")
    aw = P.get("arm_w", 1.0)
    pair(t, (tw / 2 + aw / 2, ty - 0.2 - P.get("arm_drop", 0), 0.2), (aw, th + P.get("arm_extra", 0), aw),
         P.get("arm_col", P.get("robe", col) if kind in ("elder", "hermit") else col), "arm", rot=(-15, 0, -8),
         origin=(tw / 2 + aw / 2, ty + th / 2 - 0.4, 0.2))
    box(t, (0, hy, 0.2), (hs, hs, hs), P.get("head_col", col), "head", detail=P.get("head_detail"))
    face = P.get("face")
    if face:
        box(t, (0, hy - 0.3, 0.2 + hs / 2 + 0.03), (hs - 0.8, hs - 1.0, 0.1), face, "face")
    eyes(t, hs / 2 - 0.8, hy + 0.2, 0.2 + hs / 2 + 0.1, 0.6, glow=P.get("glow_eyes", False))
    if kind == "imp":
        pair(t, (hs / 2 - 0.5, hy + hs / 2 + 0.6, 0.2), (0.5, 1.4, 0.5), P.get("horn", STONE), "horn", rot=(0, 0, -20),
             origin=(hs / 2 - 0.5, hy + hs / 2, 0.2))
    elif kind == "golem":
        t.gem(t.tool, (0, ty + 0.4, td / 2 + 0.1), 1.4, P.get("core", HALO), "core", rot=(0, 0, 45))
        pair(t, (tw / 2 + 0.2, ty + th / 2 + 0.1, 0), (1.6, 1.0, 2.2), col, "shoulder")
    elif kind == "monkey":
        box(t, (0, lh * 0.6, -1.8), (0.5, 0.5, 4.0), col, "tail", rot=(30, 0, 0), origin=(0, lh, -1.0))
        pair(t, (hs / 2 + 0.3, hy + 0.2, 0.2), (0.6, 1.2, 1.0), P.get("face", col), "ear_m")
        if P.get("peach"):
            t.gem(t.tool, (0, ty - 0.4, td / 2 + 1.2), 1.8, M("peach_p", "FFE6D6", "FFBFA0", "F59672", "D26A4A", "8E3E26"),
                  "peach", rot=(0, 45, 0), emissive=False)
            box(t, (0, ty + 0.6, td / 2 + 1.2), (0.8, 0.2, 0.5), LEAF, "peach_leaf")
    elif kind == "ape":
        box(t, (0, hy + hs / 2 + 0.2, 0.2), (hs - 0.6, 0.5, hs - 0.6), col, "ape_crest")
    elif kind == "skeleton":
        for k in range(3):
            box(t, (0, ty + 1.0 - 0.9 * k, td / 2 + 0.05), (tw - 0.8, 0.35, 0.1), EYE_DARK, "rib", name=f"rib_{k}")
        box(t, (0, ty - th / 2 + 0.4, 0), (tw + 0.2, 0.8, td + 0.2), P.get("sash", M("sash_r", "E87A6A", "C85A4A",
                                                                                       "A03E30", "782A20", "4E1810")),
            "sash")
    elif kind == "elder":
        box(t, (0, hy - hs / 2 - 0.8, 0.2 + hs / 2), (hs - 1.2, 2.2, 0.4), WHITE_JADE, "beard", detail="fringe")
        box(t, (0, hy + hs / 2 + 0.3, 0.2), (1.2, 0.8, 1.2), P.get("sash", GOLD), "topknot")
        box(t, (tw / 2 + 1.0, ty + 0.4, 1.0), (0.4, th + lh + 2.0, 0.4), M("staff", "C8A070", "A88052", "88623A", "664626",
                                                                          "422C16"), "staff")
        t.gem(t.tool, (tw / 2 + 1.0, ty + th / 2 + lh / 2 + 1.6, 1.0), 1.0, GLOW_EYE, "staff_gem")
    elif kind == "hermit":
        t.cone_plates(t.tool, (0, hy + hs / 2 + 1.4, 0.2), 3.0, 30, 8, 0.4, P.get("hat", M("straw", "F2E0A6", "DCC482",
                                                                                          "BCA060", "947A42", "5E4C26")),
                      "hat", detail="thatch")
        box(t, (tw / 2 + 1.0, ty + 1.0, 1.0), (0.3, th + lh + 2.6, 0.3), M("reed", "C8D8A0", "A6BC7C", "84985A",
                                                                          "62723E", "3E4824"), "staff")
        t.gem(t.tool, (tw / 2 + 1.0, ty + th / 2 + lh / 2 + 2.6, 1.0), 1.2, GLOW_EYE, "lantern", rot=(0, 45, 0))
    return {"head": (0, hy + hs / 2, 0.2), "hs": hs, "back": (0, lh + th, 0)}


def bird(t, P):
    col = P["col"]
    lh = P.get("legs", 1.2)
    bw, bh, bl = P.get("body", (3.0, 3.0, 4.6))
    by = lh + bh / 2
    box(t, (0, by, 0), (bw, bh, bl), col, "body", detail=P.get("detail", "scales"))
    box(t, (0, by - 0.4, 1.0), (bw - 0.6, bh - 0.8, bl - 1.6), P.get("breast", col), "breast")
    neck = P.get("neck", 0)
    hy, hz = by + bh / 2 + 0.6 + neck, bl / 2 + 0.2
    if neck:
        box(t, (0, by + bh / 2 + neck / 2, bl / 2 - 0.3), (1.0, neck + 0.8, 1.0), P.get("neck_col", col), "neck")
    hs = P.get("head", 2.2)
    box(t, (0, hy, hz), (hs, hs, hs), P.get("head_col", col), "head")
    bk = P.get("beak", (0.8, 0.6, 1.4))
    box(t, (0, hy - 0.2, hz + hs / 2 + bk[2] / 2), bk, P.get("beak_col", GOLD), "beak")
    eyes(t, hs / 2 - 0.5, hy + 0.3, hz + hs / 2 + 0.05, 0.5, glow=P.get("glow_eyes", False))
    if P.get("crest"):
        for k in range(P.get("crest_n", 3)):
            box(t, (0, hy + hs / 2 + 0.9, hz - 0.3 - 0.5 * k), (0.3, 2.0, 0.5), P["crest"], "crest", rot=(-30 - 15 * k, 0, 0),
                origin=(0, hy + hs / 2, hz - 0.3), name=f"crest_{k}", emissive=P.get("crest_glow", False))
    if P.get("cap"):
        box(t, (0, hy + hs / 2 + 0.1, hz), (hs - 0.6, 0.3, hs - 0.6), P["cap"], "cap")
    wing = P.get("wing_col", col)
    if P.get("spread"):
        n = P.get("feathers", 4)
        for k in range(n):
            ln = 3.0 + 1.0 * k
            pair(t, (bw / 2 + ln / 2, by + 0.6, 0.6 - 0.5 * k), (ln, 0.4, 1.2), wing if k % 2 == 0 else P.get("wing2", wing),
                 f"wing{k % 2}", rot=(0, 12 + 6 * k, 18 + 12 * k), origin=(bw / 2, by + 0.4, 0.4),
                 emissive=P.get("wing_glow", False) and k % 2 == 0)
    else:
        pair(t, (bw / 2 + 0.15, by + 0.2, -0.6), (0.4, bh - 0.6, bl - 0.6), wing, "wing_fold", rot=(-10, 0, 0),
             origin=(bw / 2, by, 0))
    nt = P.get("tail_n", 3)
    for k in range(nt):
        a = 0 if nt == 1 else -20 + 40 * k / (nt - 1)
        if P.get("fork"):
            a = -25 if k % 2 == 0 else 25
        ln = P.get("tail_len", 3.0) * (1.2 if k == nt // 2 and P.get("plumes") else 1)
        box(t, (0, by + 0.6, -bl / 2 - ln / 2 + 0.4), (0.8, 0.35, ln), P.get("tail_col", wing), "tail",
            rot=(-15, a, 0), origin=(0, by + 0.6, -bl / 2 + 0.4), name=f"tail_{k}",
            emissive=P.get("tail_glow", False))
    pair(t, (0.7, lh / 2, 0.3), (0.35, lh + 0.2, 0.35), P.get("leg_col", GOLD), "leg")
    pair(t, (0.7, 0.15, 0.8), (0.6, 0.3, 1.0), P.get("leg_col", GOLD), "foot")
    return {"head": (0, hy + hs / 2, hz), "hs": hs, "back": (0, by + bh / 2, 0)}


def insect(t, P):
    col, kind = P["col"], P.get("kind", "beetle")
    y = 2.0 if kind not in ("butterfly", "moth") else 3.6
    box(t, (0, y, 0.2), (2.2, 1.8, 2.0), col, "thorax")
    box(t, (0, y + 0.2, 1.8), (1.8, 1.6, 1.4), P.get("head_col", col), "head")
    eyes(t, 0.75, y + 0.5, 2.52, 0.6, glow=P.get("glow_eyes", False))
    pair(t, (0.5, y + 1.8, 2.6), (0.15, 1.8, 0.15), col, "antenna", rot=(40, 0, -20), origin=(0.4, y + 1.0, 2.2))
    if kind != "butterfly" and kind != "moth":
        for k, z in enumerate((1.0, 0.2, -0.6)):
            box(t, (1.9, y - 0.6, z), (2.0, 0.3, 0.3), P.get("leg_col", col), "leg", rot=(0, 0, -40),
                origin=(1.0, y - 0.2, z), mirror_into=None, name=f"leg_r_{k}")
            box(t, (-1.9, y - 0.6, z), (2.0, 0.3, 0.3), P.get("leg_col", col), "leg", rot=(0, 0, 40),
                origin=(-1.0, y - 0.2, z), name=f"leg_l_{k}")
    if kind == "beetle":
        box(t, (0, y + 0.3, -1.6), (3.2, 2.2, 4.0), P.get("shell", col), "shell", detail=P.get("shell_detail", "sheen"))
        box(t, (0, y + 1.42, -1.6), (0.15, 0.1, 4.0), EYE_DARK, "shell_seam")
        if P.get("horn"):
            box(t, (0, y + 1.6, 2.6), (0.4, 2.0, 0.4), P["horn"], "horn", rot=(30, 0, 0), origin=(0, y + 0.8, 2.4))
        if P.get("crystals"):
            for k, (x, z) in enumerate(((0.8, -1.0), (-0.8, -2.0), (0.2, -2.8))):
                t.add(t.tool, (x - 0.4, y + 1.2, z - 0.4), (x + 0.4, y + 3.0, z + 0.4), P["crystals"], "crystal",
                      rot=(10, 45, 15 * (k - 1)), origin=(x, y + 1.2, z), detail="facet", emissive=True,
                      name=f"crystal_{k}")
    elif kind in ("butterfly", "moth"):
        box(t, (0, y - 0.2, -1.6), (1.2, 1.2, 3.4), col, "abdomen")
        w1, w2 = P["wing"], P.get("wing2", P["wing"])
        glow = P.get("wing_glow", False)
        pair(t, (2.8, y + 1.4, 0.4), (4.6, 0.2, 3.6), w1, "wing_up", rot=(0, -15, -25), origin=(0.6, y + 0.4, 0.4),
             detail="patina" if kind == "moth" else None, emissive=glow)
        pair(t, (2.2, y - 0.2, -1.8), (3.4, 0.2, 3.0), w2, "wing_low", rot=(0, 25, -10), origin=(0.6, y, -0.8),
             emissive=glow)
        for k, (x, z, g) in enumerate(P.get("dots", [])):
            pair(t, (x, y + 1.55 + x * math.tan(math.radians(25)) * 0.0, z), (0.9, 0.12, 0.9), g, "wing_dot",
                 rot=(0, -15, -25), origin=(0.6, y + 0.4, 0.4), emissive=True)
        if kind == "moth":
            box(t, (0, y + 0.6, 1.0), (2.4, 0.9, 1.0), P.get("fuzz", WHITE_JADE), "fuzz", detail="fringe")
    elif kind == "mantis":
        box(t, (0, y + 0.8, -0.4), (1.2, 1.4, 1.0), col, "neck")
        box(t, (0, y - 0.1, -2.2), (1.6, 1.4, 3.8), col, "abdomen", detail="scales")
        for sx in (1, -1):
            box(t, (sx * 1.1, y + 1.0, 2.4), (0.6, 0.6, 2.6), col, "raptor", rot=(-35, 0, 0), origin=(sx * 1.1, y + 0.6, 1.4),
                name=f"raptor_{sx:+d}")
            box(t, (sx * 1.1, y + 2.0, 3.6), (0.5, 0.5, 2.0), col, "raptor_hand", rot=(60, 0, 0),
                origin=(sx * 1.1, y + 1.8, 3.4), name=f"raptor_hand_{sx:+d}")
        pair(t, (0.6, y + 0.9, -1.8), (1.4, 0.15, 3.8), P.get("wing", col), "wing_m", rot=(0, 6, -8))
    elif kind == "cricket":
        box(t, (0, y - 0.1, -1.8), (2.0, 1.6, 3.2), col, "abdomen", detail="stripes")
        for sx in (1, -1):
            box(t, (sx * 1.3, y + 1.0, -1.4), (0.6, 0.9, 3.6), col, "jump_thigh", rot=(-35, 0, 0), origin=(sx * 1.3, y, 0),
                name=f"jump_thigh_{sx:+d}")
            box(t, (sx * 1.3, y - 0.4, -3.4), (0.35, 0.35, 3.0), col, "jump_shin", rot=(40, 0, 0),
                origin=(sx * 1.3, y + 1.4, -2.6), name=f"jump_shin_{sx:+d}")
        pair(t, (0.5, y + 1.0, -1.4), (1.0, 0.15, 3.6), P.get("wing", col), "wing_c", rot=(0, 4, -12))
    elif kind == "firefly":
        box(t, (0, y - 0.1, -1.4), (1.6, 1.4, 2.4), col, "abdomen")
        box(t, (0, y - 0.2, -3.2), (2.0, 1.8, 1.8), P["lantern"], "lantern", emissive=True)
        pair(t, (1.4, y + 1.1, -0.6), (2.6, 0.15, 1.6), P.get("wing", WHITE_JADE), "wing_f", rot=(0, -20, -30),
             origin=(0.5, y + 0.8, -0.2))
    return {"head": (0, y + 1.0, 1.8), "hs": 1.8, "back": (0, y + 1.2, -0.6)}


def serpent(t, P):
    col, belly = P["col"], P.get("belly", P["col"])
    n = P.get("n", 8)
    w0 = P.get("w", 2.2)
    pts = []
    for i in range(n):
        z = 3.4 - i * 1.15
        x = 1.8 * math.sin(i * 0.9)
        y = P.get("lift", 1.0) + (0.6 * math.cos(i * 0.7) if P.get("float") else 0) + w0 / 2
        pts.append((x, y, z))
    for i, (x, y, z) in enumerate(pts):
        w = max(0.7, w0 - i * (w0 * 0.6 / n))
        nx, ny, nz = pts[i + 1] if i + 1 < n else (2 * x - pts[i - 1][0], 2 * y - pts[i - 1][1], 2 * z - pts[i - 1][2])
        yaw = math.degrees(math.atan2(nx - x, nz - z))
        box(t, (x, y, z), (w, w, 1.6), col, "seg", rot=(0, yaw, 0), detail="scales", name=f"seg_{i}")
        box(t, (x, y - w / 2 + 0.1, z), (w - 0.4, 0.3, 1.4), belly, "belly", rot=(0, yaw, 0), name=f"belly_{i}")
        if P.get("gems") and i % 2 == 1:
            t.gem(t.tool, (x, y + w / 2 + 0.2, z), 0.7, P["gems"], "back_gem", name=f"back_gem_{i}")
        if P.get("moss") and i % 3 == 1:
            t.cloud(t.tool, (x, y + w / 2, z), 1.2, LEAF, "moss", parts=3, name=f"moss_{i}")
    hx, hy, hz = pts[0][0], pts[0][1] + 0.6, pts[0][2] + 1.6
    hw = w0 + 0.4
    box(t, (hx, hy, hz), (hw, hw * 0.75, 2.4), col, "head", detail="scales")
    box(t, (hx, hy - 0.5, hz + 1.6), (hw * 0.7, hw * 0.4, 1.2), col, "snout")
    eyes(t, hw / 2 - 0.4, hy + 0.3, hz + 1.22, 0.55, glow=P.get("glow_eyes", False))
    if P.get("dragon"):
        for sx in (1, -1):
            box(t, (hx + sx * 0.7, hy + 1.6, hz - 1.0), (0.4, 2.4, 0.4), GOLD, "horn", rot=(-35, 0, sx * -15),
                origin=(hx + sx * 0.7, hy + 0.6, hz - 0.6), name=f"horn_{sx:+d}")
            box(t, (hx + sx * 0.9, hy - 0.6, hz + 3.0), (0.15, 0.15, 2.6), GOLD, "whisker", rot=(10, sx * 25, 0),
                origin=(hx + sx * 0.9, hy - 0.6, hz + 1.8), name=f"whisker_{sx:+d}")
        t.cloud(t.tool, (hx, hy + 0.6, hz - 1.8), 2.2, P.get("mane", WHITE_JADE), "mane", parts=4)
        for i in (1, 4):
            x, y, z = pts[i]
            pair(t, (abs(x) * 0 + 1.4, y - 1.2, z), (0.5, 1.8, 0.5), col, "claw_leg", rot=(15, 0, -25),
                 origin=(1.0, y - 0.3, z))
        t.gem(t.tool, (hx, hy - 1.2, hz + 3.6), 1.3, M("pearl_p", "FFFFFF", "F4FCFF", "DDF2FF", "B4DCF2", "7EB2D6"),
              "pearl", rot=(45, 45, 0))
    return {"head": (hx, hy + hw * 0.4, hz), "hs": hw, "back": (0, pts[2][1] + w0 / 2, pts[2][2])}


def snail(t, P):
    shell, body = P["shell"], P["body"]
    box(t, (0, 0.8, 0.6), (2.2, 1.6, 6.0), body, "foot")
    box(t, (0, 2.4, 3.2), (1.8, 2.4, 1.6), body, "neck")
    for sx in (1, -1):
        box(t, (sx * 0.5, 4.2, 3.4), (0.3, 1.6, 0.3), body, "stalk", rot=(15, 0, sx * -12), origin=(sx * 0.5, 3.4, 3.4),
            name=f"stalk_{sx:+d}")
        box(t, (sx * 0.7, 5.0, 3.6), (0.6, 0.6, 0.6), EYE_DARK, "eye", name=f"eye_{sx:+d}")
    for k, (r, y, z) in enumerate(((3.0, 3.6, -0.4), (2.2, 4.2, -0.2), (1.4, 4.7, 0.0), (0.7, 5.0, 0.1))):
        t.disc(t.tool, (0, y, z), r, 2.4 - 0.3 * k, shell, f"shell{k}", steps=3, facing="x", detail="engrave")
    if P.get("gem"):
        t.gem(t.tool, (1.3, 5.0, 0.1), 0.9, P["gem"], "shell_gem")
        t.gem(t.tool, (-1.3, 5.0, 0.1), 0.9, P["gem"], "shell_gem_l")
    return {"head": (0, 3.6, 3.2), "hs": 1.8, "back": (0, 6.4, -0.4)}


ARCH = {"fish": fish, "ray": ray, "tadpole": tadpole, "frog": frog, "turtle": turtle, "wisp": wisp, "crab": crab,
        "quad": quad, "biped": biped, "bird": bird, "insect": insect, "serpent": serpent, "snail": snail}
MOVE = {"fish": "swim", "ray": "fly", "tadpole": "swim", "frog": "walk", "turtle": "walk", "wisp": "hover",
        "crab": "walk", "quad": "walk", "biped": "walk", "bird": "fly", "insect": "hover", "serpent": "walk",
        "snail": "walk"}


# ====================================================================== extras (lotus, clouds, frost, sparks, crown ...)
def crown(t, a, mat=GOLD):
    x, y, z = a["head"]
    r = max(1.0, a["hs"] * 0.42)
    for k in range(5):
        ang = 72 * k
        px, pz = x + r * math.sin(math.radians(ang)), z + r * math.cos(math.radians(ang))
        t.add(t.tool, (px - 0.35, y, pz - 0.35), (px + 0.35, y + 1.4 + 0.5 * (k % 2), pz + 0.35), mat, "crown_spike",
              rot=(0, ang, 0), origin=(px, y, pz), name=f"crown_{k}")
    t.disc(t.tool, (x, y + 0.2, z), r + 0.4, 0.5, mat, "crown_band", steps=2, facing="y")
    t.gem(t.tool, (x, y + 0.6, z + r + 0.3), 0.8, M("crown_gem", "FFF0F0", "FFB8B8", "F27272", "C84040", "8A2020"),
          "crown_gem")


def extras(t, P, a, huge):
    x, y, z = a["back"]
    hx, hy, hz = a["head"]
    if P.get("clouds"):
        for k, (fx, fz) in enumerate(a.get("feet", [(1.4, 1.0), (-1.4, -1.0)])[:4]):
            t.cloud(t.tool, (fx, 0.2, fz), 1.6, CLOUD, "foot_cloud", parts=3, name=f"foot_cloud_{k}")
    if P.get("sparks"):
        for k in range(3):
            bx = x + (k - 1) * 1.6
            t.add(t.tool, (bx - 0.2, y + 0.6, z - 0.2), (bx + 0.2, y + 2.2, z + 0.2), SPARK, "spark", rot=(0, 0, 25 * (1 - 2 * (k % 2))),
                  origin=(bx, y + 0.6, z), emissive=True, name=f"spark_{k}")
            t.add(t.tool, (bx - 0.2, y + 2.0, z - 0.2), (bx + 0.2, y + 3.2, z + 0.2), SPARK, "spark2",
                  rot=(0, 0, -25 * (1 - 2 * (k % 2))), origin=(bx, y + 2.0, z), emissive=True, name=f"spark2_{k}")
    if P.get("frost"):
        for k in range(4):
            bx, bz = x + 1.2 * math.sin(k * 1.7), z + 1.4 * math.cos(k * 1.7)
            t.add(t.tool, (bx - 0.3, y - 0.2, bz - 0.3), (bx + 0.3, y + 1.6 + 0.4 * (k % 2), bz + 0.3), FROST, "frost",
                  rot=(15 * math.sin(k), 45, 15 * math.cos(k)), origin=(bx, y, bz), detail="facet", emissive=True,
                  name=f"frost_{k}")
    if P.get("blossoms"):
        for k in range(3):
            bx, bz = x + (k - 1) * 1.2, z + 0.8 * (k % 2)
            t.lotus(t.tool, (bx, y, bz), 5, 1.0, 0.8, 60, PINK, "blossom", radius=0.2, name=f"blossom_{k}")
    if P.get("lantern"):
        t.add(t.tool, (hx - 0.1, hy, hz - 0.1), (hx + 0.1, hy + 1.6, hz + 0.1), M("cord", "C84A3A", "A8382A",
                                                                                     "882A1E", "641E14", "40120C"), "cord")
    if P.get("halo") or huge:
        t.crescent(t.tool, (hx, hy + 0.4, hz - a["hs"] / 2 - 0.6), max(1.8, a["hs"] * 0.8), 0.4, 0.3, HALO, "halo",
                   start=0, end=360, segs=10, emissive=True)
    if huge:
        crown(t, a)
        for k in range(4):
            ang = 90 * k + 45
            t.gem(t.tool, (6.0 * math.cos(math.radians(ang)), y + 0.6 * (k % 2), 6.0 * math.sin(math.radians(ang))), 0.8,
                  HALO, "mote", name=f"mote_{k}")


# ====================================================================== the pets (by egg)
def C(h, name=None, accent=None):
    return ramp(name or "c" + h, h, accent=accent)


SPECS = {
    # Village Pond
    "cod": {"a": "fish", "col": C("A8B4A0"), "fin": C("8A9A86"), "belly": C("E4E8D8"), "size": (6.4, 2.8, 2.0)},
    "salmon": {"a": "fish", "col": C("C8D2DC"), "fin": C("AEB8C4"), "belly": C("F2F4F6"), "barbels": True,
               "size": (8.0, 3.4, 2.4)},
    "tadpole": {"a": "tadpole", "col": C("5E7A58"), "fin": C("7E9C74"), "leaf": True},
    "frog": {"a": "frog", "col": C("4CB088"), "belly": C("D8F0C8"), "spot": C("2E8064"),
             "spots": [(1.2, -1.2), (-1.0, 0.2), (0.4, 0.8)]},
    "tropical_fish": {"a": "fish", "col": C("F6F2EA"), "fin": C("F4A070"), "belly": C("FFFFFF"), "spot": C("E85A2E"),
                      "spots": [(0.4, 1.6, 1.4), (-0.4, -0.6, 1.8), (0.3, -2.4, 1.2)], "barbels": True,
                      "barbel": GOLD, "size": (8.6, 3.6, 2.6)},
    "turtle": {"a": "turtle", "shell": C("5E9A6E", accent="3E7050"), "skin": C("8EB89A"), "lotus": True},
    # Spirit Spring
    "barnacle": {"a": "wisp", "col": C("D8EAF2"), "top": "mist", "glow_flag": True},
    "hermit_crab": {"a": "crab", "col": C("9A9890"), "detail": "patina"},
    "starfish": {"a": "wisp", "col": C("FFD88A"), "top": "petals", "petal": C("FFB070"), "glow_flag": True},
    "sea_urchin": {"a": "quad", "col": C("9A7A5E"), "belly": C("D8C2A6"), "body": (4.4, 2.8, 5.0),
                   "head": (2.8, 2.4, 2.2), "legs": (1.2, 0.9), "ears": "small", "tail": "none",
                   "snout": (1.0, 0.9, 1.2), "spines": C("5E4632")},
    "anemone": {"a": "wisp", "col": C("FFE0EE"), "top": "lotus", "glow_flag": True},
    "octopus": {"a": "wisp", "kind": "ink", "col": C("3A3C48"), "tip": C("6A7CA0"), "glow_flag": True},
    # Bamboo Grove
    "squid": {"a": "quad", "col": C("A89884"), "belly": C("E8DCC8"), "body": (2.6, 2.2, 4.2), "head": (2.4, 2.2, 2.2),
              "legs": (1.0, 0.7), "ears": "round", "ear_col": C("E8B8B0"), "tail": "thin", "snout": (1.0, 0.9, 1.0),
              "nose": PINK},
    "pufferfish": {"a": "bird", "col": C("9A7458"), "breast": C("E8D4B8"), "head_col": C("7A5A44"), "beak_col": C("3E3630"),
                   "cap": C("5A4232"), "body": (2.6, 2.6, 3.6), "head": 2.0, "beak": (0.6, 0.5, 0.8), "legs": 1.0},
    "kelp_sprite": {"a": "wisp", "col": C("B8E89A"), "top": "leaf", "glow_flag": True},
    "sea_pickle": {"a": "insect", "kind": "firefly", "col": C("4A4038"), "lantern": M("lantern_glow", "FFFBE0", "FFEBA0",
                                                                                    "FFC85A", "F29A2E", "B0601A")},
    "glow_squid": {"a": "insect", "kind": "mantis", "col": C("6ECB8A"), "wing": C("B8F0C8"), "glow_eyes": True},
    "axolotl": {"a": "quad", "col": C("F2F2EE"), "belly": C("F8F8F4"), "body": (4.4, 4.0, 5.2), "head": (4.0, 3.6, 3.2),
                "legs": (2.0, 1.4), "leg_col": C("2A2A2E"), "ears": "round", "ear_col": C("2A2A2E"), "tail": "puff",
                "snout": (1.6, 1.2, 0.8), "eye_patches": C("2A2A2E"), "muzzle": C("F8F8F4")},
    # Moonlit Meadow
    "grass_shrimp": {"a": "insect", "kind": "cricket", "col": C("7EA84E", accent="5A8034"), "wing": C("A8C878")},
    "pipefish": {"a": "serpent", "col": C("6AA850"), "belly": C("D8E8A8"), "n": 8, "w": 1.6, "lift": 0.0},
    "seahorse": {"a": "insect", "kind": "butterfly", "col": C("5A6A9A"), "wing": C("9AC8F0"), "wing2": C("C8E4FF"),
                 "dots": [(3.0, 0.6, FROST), (2.0, -0.4, FROST)]},
    "cuttlefish": {"a": "quad", "col": C("C8C8D0"), "belly": C("F4F4F8"), "body": (2.8, 2.8, 4.8), "head": (2.4, 2.4, 2.4),
                   "legs": (3.2, 0.7), "ears": "point", "tail": "puff", "snout": (1.1, 1.0, 1.2), "hooves": C("6A6A74"),
                   "patches": [(0.8, 0.4), (-0.6, -1.0), (0.2, 1.4)], "patch": C("F8F8FC")},
    "dugong": {"a": "quad", "col": C("8890B8"), "belly": C("D8DCF0"), "body": (3.2, 3.2, 5.6), "head": (2.6, 2.6, 2.6),
               "legs": (3.8, 0.8), "neck": 1.4, "ears": "point", "tail": "puff", "snout": (1.2, 1.1, 1.4),
               "hooves": C("4E5478"), "antlers": 2, "antler": STAR, "antler_glow": True, "glow_flag": True},
    "manatee": {"a": "quad", "col": C("F4F2F8"), "belly": C("FFFFFF"), "body": (3.4, 3.4, 4.0), "head": (3.2, 3.0, 2.8),
                "legs": (1.4, 1.1), "ears": "long", "tail": "puff", "snout": (1.2, 1.0, 0.8), "nose": PINK,
                "halo": True, "glow_flag": True},
    # Peach Blossom
    "tube_critter": {"a": "insect", "kind": "beetle", "col": C("8A4A5A"), "shell": C("F2A8C8"), "shell_detail": "patina"},
    "brain_blob": {"a": "wisp", "kind": "puff", "col": C("FFE4F0"), "alt": C("FFD0E4"), "glow_flag": False},
    "bubble_buddy": {"a": "wisp", "col": C("FFF0A8"), "top": "pollen", "glow_flag": True},
    "fire_fan": {"a": "insect", "kind": "moth", "col": C("6A2A2A"), "wing": C("D84A3A", accent="8A2018"),
                 "wing2": C("F27A4E"), "fuzz": C("F4E0C8"), "dots": [(3.2, 0.6, SPARK)]},
    "horn_snail": {"a": "biped", "kind": "monkey", "col": C("A0745A"), "face": C("F2D2B8"), "belly": C("E8C8A8"),
                   "legs": 2.0, "torso": (3.2, 3.2, 2.2), "head": 2.8, "peach": True},
    "reef_dolphin": {"a": "quad", "col": C("F2B8C8"), "belly": C("FFF2F6"), "body": (3.0, 2.8, 5.2), "head": (3.0, 2.8, 2.6),
                     "legs": (2.4, 0.9), "ears": "point", "tail": "bushy", "tail_tip": C("FFFFFF"), "snout": (1.4, 1.1, 1.8),
                     "blossoms": True},
    # Jade Vein
    "oyster": {"a": "biped", "kind": "imp", "col": C("9A9C94", accent="6E706A"), "detail": "patina", "legs": 1.6,
               "torso": (3.0, 2.6, 2.4), "head": 2.8, "horn": JADE, "glow_eyes": True, "glow_flag": True},
    "giant_clam": {"a": "insect", "kind": "beetle", "col": C("4A4A56"), "shell": C("6A6478"), "crystals": C("B48CF5"),
                   "horn": C("6A6478")},
    "pearl_snail": {"a": "snail", "shell": C("4CB088", accent="2E8064"), "body": C("D8E8D0"), "gem": HALO},
    "nacre_crab": {"a": "crab", "col": C("A8C8E0"), "detail": "facet", "crystals": FROST, "claw": 1.2},
    "pearl_diver": {"a": "biped", "kind": "golem", "col": C("3FAE8A", accent="2A8068"), "detail": "engrave", "legs": 2.6,
                    "torso": (4.6, 4.0, 3.0), "head": 2.8, "arm_w": 1.6, "arm_extra": 0.8, "core": HALO,
                    "glow_eyes": True},
    "pearl_eel": {"a": "serpent", "col": C("E4E2F0"), "belly": C("FFFFFF"), "gems": C("B8C8F0"), "n": 9, "w": 2.0,
                  "glow_eyes": True},
    # Willow River
    "lily_frog": {"a": "frog", "col": C("7A8A4A"), "belly": C("D8D4A8"), "toad": True, "w": 6.0, "spot": C("5A6A36"),
                  "spots": [(1.6, -1.4), (-1.4, -0.6)]},
    "duckling": {"a": "bird", "col": C("D8A050"), "breast": C("F4E8D0"), "head_col": C("2E7A5A"), "wing_col": C("C87838"),
                 "beak": (1.2, 0.5, 1.2), "beak_col": C("E87A3A"), "crest": C("E8783A"), "crest_n": 2, "legs": 0.8},
    "otter": {"a": "quad", "col": C("7A5A42"), "belly": C("D8C0A0"), "body": (3.0, 2.6, 6.0), "head": (2.8, 2.4, 2.4),
              "legs": (1.2, 1.0), "ears": "small", "tail": "thick", "snout": (1.4, 1.0, 1.0), "muzzle": C("E8D4B8")},
    "mud_crab": {"a": "crab", "col": C("B87A3E"), "detail": "patina", "claw_col": C("D89A52"), "claw": 1.3},
    "flamingo": {"a": "bird", "col": C("D8DCE4"), "breast": C("F4F6FA"), "neck": 3.0, "legs": 4.2, "leg_col": C("9A9CA4"),
                 "beak": (0.5, 0.5, 2.6), "beak_col": C("D8B040"), "crest": C("8A8C98"), "crest_n": 2, "tail_n": 3},
    "pelican": {"a": "bird", "col": C("F4F6F4"), "breast": C("FFFFFF"), "neck": 3.4, "legs": 4.0, "leg_col": C("4A4A4A"),
                "beak": (0.5, 0.5, 2.4), "beak_col": C("8A9A8A"), "cap": C("E83A3A"), "wing_col": C("F0F2F0"),
                "tail_col": JADE, "neck_col": C("3A3A3E"), "spread": True, "feathers": 4, "wing2": JADE},
    # Misty Marsh
    "mudskipper": {"a": "quad", "col": C("6A7A4A"), "belly": C("E8B84A"), "body": (2.8, 1.8, 5.4), "head": (2.4, 1.8, 2.2),
                   "legs": (0.9, 0.8), "ears": "none", "tail": "thin", "snout": (1.4, 0.8, 0.8),
                   "patches": [(0.6, 1.0), (-0.6, -1.2)], "patch": C("E8B84A")},
    "fiddler_crab": {"a": "crab", "col": C("4A3A3A"), "stinger": True, "sting": SPARK, "claw": 1.1},
    "archerfish": {"a": "frog", "col": C("3A2A5A"), "belly": C("E8D84A"), "spot": C("F2D24A"), "toad": True,
                   "spots": [(1.4, -1.0), (-1.2, -0.2), (0.6, 0.6), (-0.4, -1.6)]},
    "bog_turtle": {"a": "turtle", "shell": C("4A5A3A", accent="2E3A24"), "skin": C("7A6A4A"), "moss": True},
    "swamp_witch": {"a": "biped", "kind": "hermit", "col": C("C8B89A"), "robe": C("4A5A4A", accent="2E3A2E"),
                    "sash": C("8A6A3A"), "legs": 1.0, "torso": (3.2, 4.0, 2.4), "head": 2.6, "face": C("D8C8A8")},
    "crocodile": {"a": "serpent", "col": C("4A6A3A", accent="2E4A24"), "belly": C("B8B488"), "n": 10, "w": 2.8,
                  "moss": True, "glow_eyes": True},
    # Fallen Sect
    "ship_rat": {"a": "quad", "col": C("7A7068"), "belly": C("C8BCB0"), "body": (2.8, 2.4, 4.4), "head": (2.4, 2.2, 2.4),
                 "legs": (1.0, 0.7), "ears": "round", "ear_col": C("E8B0A8"), "tail": "thin", "snout": (1.0, 0.9, 1.2),
                 "nose": PINK},
    "pirate_parrot": {"a": "bird", "col": C("2A2A34"), "breast": C("3A3A48"), "beak_col": C("F2C24A"), "cap": C("F2C24A"),
                      "body": (2.8, 3.0, 4.0), "tail_n": 2},
    "skeleton_mate": {"a": "biped", "kind": "skeleton", "col": C("E8E4D8"), "legs": 2.6, "torso": (3.2, 3.4, 1.8),
                      "head": 3.0, "arm_w": 0.7, "glow_eyes": True, "glow_flag": True},
    "drowned_sailor": {"a": "wisp", "kind": "ghost", "col": C("C8D8E0"), "glow_flag": True},
    "ghost_captain": {"a": "biped", "kind": "elder", "col": C("C8D0D8"), "robe": C("5A5A7A", accent="3A3A5A"),
                      "sash": GOLD, "legs": 1.0, "torso": (3.4, 4.2, 2.4), "head": 2.8, "face": C("D8DCE8"),
                      "glow_eyes": True, "glow_flag": True},
    "treasure_mimic": {"a": "frog", "col": C("E2B84C", accent="B28C2E"), "belly": C("F8E2A0"), "toad": True, "w": 6.0,
                       "coin": True, "spot": C("B28C2E"), "spots": [(1.4, -1.2), (-1.2, -0.4)]},
    # Cloud Peak
    "seagull": {"a": "bird", "col": C("3A4A6A"), "breast": C("F4F6FA"), "spread": True, "feathers": 3, "fork": True,
                "tail_n": 2, "tail_len": 4.0, "beak_col": C("3A3A3E"), "beak": (0.5, 0.4, 0.8), "clouds": False},
    "flying_fish": {"a": "fish", "col": C("E86A3A"), "fin": C("FFF2E8"), "belly": C("FFE8D0"), "wings": True,
                    "wing": CLOUD, "barbels": True, "barbel": GOLD, "spot": C("FFFFFF"), "spots": [(0.3, 0.8, 1.2)]},
    "manta_ray": {"a": "ray", "col": C("C8D4E8"), "glow_eyes": True},
    "sea_lion": {"a": "quad", "col": C("E8D8B0"), "belly": C("F8F0E0"), "body": (4.0, 3.6, 6.0), "head": (3.4, 3.2, 3.0),
                 "legs": (2.6, 1.2), "ears": "small", "tail": "tuft", "tail_tip": CLOUD, "mane": CLOUD,
                 "snout": (1.6, 1.2, 1.2), "clouds": True},
    "orca": {"a": "quad", "col": C("F4F6FA"), "belly": C("FFFFFF"), "body": (5.0, 4.2, 7.0), "head": (3.8, 3.4, 3.2),
             "legs": (2.4, 1.6), "ears": "round", "tail": "puff", "tail_tip": CLOUD, "snout": (2.0, 1.4, 1.4),
             "horn": GOLD, "clouds": True, "patches": [(1.0, 1.0), (-1.2, -1.6), (0.4, -0.2)], "patch": C("B8C8E8"),
             "glow_flag": True},
    "blue_whale": {"a": "bird", "col": C("3A6AC8"), "breast": C("C8DCFF"), "head_col": C("2E58B0"), "spread": True,
                   "feathers": 5, "wing2": C("8AB4F5"), "crest": GOLD, "crest_n": 3, "tail_n": 5, "tail_len": 4.4,
                   "body": (3.4, 3.4, 5.0), "head": 2.6, "glow_flag": True},
    # Thunder Peak
    "gale_gull": {"a": "bird", "col": C("8A9AB8"), "breast": C("E4ECF8"), "spread": True, "feathers": 3, "fork": True,
                  "tail_n": 2, "beak_col": C("F2D24A"), "sparks": True, "body": (2.6, 2.6, 3.8), "head": 2.0},
    "hurricane_seas_thunder_eel": {"a": "quad", "col": C("C89A4A"), "belly": C("F4E8C8"), "body": (2.4, 2.2, 6.0),
                                   "head": (2.4, 2.0, 2.4), "legs": (1.0, 0.8), "ears": "small", "tail": "bushy",
                                   "tail_tip": SPARK, "snout": (1.1, 0.9, 1.0), "sparks": True, "glow_eyes": True},
    "hurricane_seas_squall_shark": {"a": "quad", "col": C("6A7488"), "belly": C("C8D0DC"), "body": (3.4, 3.2, 6.0),
                                    "head": (3.0, 2.8, 2.8), "legs": (2.6, 1.1), "ears": "point", "tail": "bushy",
                                    "tail_tip": C("C8D0DC"), "snout": (1.6, 1.2, 1.8), "sparks": True,
                                    "glow_eyes": True},
    "cyclone_ray": {"a": "bird", "col": C("6A5040"), "breast": C("E8D8C0"), "head_col": C("F2EEE6"), "spread": True,
                    "feathers": 4, "wing2": C("8A6A52"), "beak_col": C("F2C24A"), "beak": (0.8, 0.9, 1.0),
                    "sparks": True, "glow_eyes": True, "tail_n": 3},
    "storm_whale": {"a": "quad", "col": C("E89A3A", accent="2A1E18"), "belly": C("F8F0E4"), "body": (4.2, 3.6, 6.8),
                    "head": (3.8, 3.4, 3.0), "legs": (2.6, 1.4), "ears": "small", "tail": "tuft", "tail_tip": SPARK,
                    "snout": (2.0, 1.2, 1.2), "stripes": [-2.4, -0.8, 0.8, 2.4], "stripe": C("2A2A3A"), "sparks": True,
                    "glow_eyes": True, "glow_flag": True},
    "tempest_drake": {"a": "quad", "col": C("4A78C8"), "belly": C("C8DCF8"), "body": (3.4, 3.2, 6.0),
                      "head": (2.8, 2.6, 2.8), "legs": (3.2, 0.9), "neck": 1.4, "ears": "point", "tail": "tuft",
                      "tail_tip": SPARK, "snout": (1.4, 1.1, 1.6), "hooves": GOLD, "antlers": 2, "antler": GOLD,
                      "detail": "scales", "sparks": True, "glow_eyes": True, "glow_flag": True},
    # Frozen Summit
    "krill": {"a": "wisp", "col": C("D8F0FF"), "top": "frost", "glow_flag": True},
    "ice_fish": {"a": "quad", "col": C("F6F8FC"), "belly": C("FFFFFF"), "body": (3.0, 3.0, 4.0), "head": (2.8, 2.6, 2.6),
                 "legs": (1.4, 1.0), "ears": "long", "tail": "puff", "snout": (1.1, 0.9, 0.8), "nose": PINK,
                 "frost": False},
    "glacier_bay_penguin": {"a": "quad", "col": C("F4F8FF"), "belly": C("FFFFFF"), "body": (3.0, 2.8, 5.2),
                            "head": (3.0, 2.8, 2.6), "legs": (2.4, 0.9), "ears": "point", "tail": "bushy",
                            "tail_tip": FROST, "snout": (1.4, 1.1, 1.8), "frost": True},
    "glacier_bay_walrus": {"a": "biped", "kind": "ape", "col": C("F2F4F8"), "face": C("8A9AB0"), "belly": C("FFFFFF"),
                           "legs": 2.2, "torso": (4.6, 4.2, 3.0), "head": 3.0, "arm_w": 1.6, "arm_extra": 1.6,
                           "arm_drop": 0.8, "glow_eyes": True},
    "glacier_bay_narwhal": {"a": "quad", "col": C("E8F0FA"), "belly": C("FFFFFF"), "body": (3.4, 3.4, 6.0),
                            "head": (2.8, 2.8, 2.8), "legs": (3.8, 0.9), "neck": 1.6, "ears": "point", "tail": "puff",
                            "snout": (1.3, 1.1, 1.4), "hooves": C("8AA0C0"), "antlers": 3, "antler": FROST,
                            "antler_glow": True, "frost": True, "glow_flag": True},
    "polar_bear": {"a": "quad", "col": C("F6F6FA", accent="2E3448"), "belly": C("FFFFFF"), "body": (4.2, 3.6, 6.6),
                   "head": (3.8, 3.4, 3.0), "legs": (2.6, 1.4), "ears": "small", "tail": "tuft", "tail_tip": FROST,
                   "snout": (2.0, 1.2, 1.2), "stripes": [-2.4, -0.8, 0.8, 2.4], "stripe": C("2E3448"),
                   "frost": True, "glow_eyes": True, "glow_flag": True},
    # Celestial Palace
    "snailfish": {"a": "wisp", "col": C("E8E0FF"), "top": "star", "glow_flag": True},
    "amphipod": {"a": "insect", "kind": "butterfly", "col": C("3A3A7A"), "wing": C("8A9AF5"), "wing2": C("C8B4FF"),
                 "wing_glow": True, "dots": [(3.0, 0.6, STAR), (2.2, -0.6, STAR)], "glow_flag": True},
    "sea_pig": {"a": "quad", "col": C("F2F0E8"), "belly": C("FFFFFF"), "body": (3.4, 3.2, 5.6), "head": (3.0, 2.8, 2.8),
                "legs": (2.8, 1.1), "ears": "point", "tail": "bushy", "tail_tip": HALO, "snout": (1.4, 1.1, 1.6),
                "hooves": GOLD, "clouds": True, "halo": True, "glow_flag": True},
    "trench_crab": {"a": "turtle", "shell": C("3A3A7A", accent="2A2A5A"), "skin": C("C8C8E8"), "rim": GOLD,
                    "stars": True, "glow_flag": True},
    "dumbo_octopus": {"a": "bird", "col": C("E8502E"), "breast": C("FFC870"), "head_col": C("F06A3A"), "spread": True,
                      "feathers": 5, "wing2": C("FFB040"), "wing_glow": True, "crest": SPARK, "crest_n": 4,
                      "crest_glow": True, "tail_n": 5, "tail_len": 5.0, "plumes": True, "tail_col": C("FFB040"),
                      "tail_glow": True, "body": (3.2, 3.2, 4.6), "glow_flag": True},
    "trench_leviathan": {"a": "serpent", "col": C("E8F0FF"), "belly": GOLD, "n": 10, "w": 2.4, "dragon": True,
                         "float": True, "lift": 2.0, "glow_eyes": True, "glow_flag": True},
}
# Huge pets: the base pet, crowned
HUGE = {"huge_turtle": "turtle", "huge_octopus": "octopus", "huge_axolotl": "axolotl", "huge_manatee": "manatee",
        "huge_reef_dolphin": "reef_dolphin", "huge_pearl_eel": "pearl_eel", "huge_pelican": "pelican",
        "huge_crocodile": "crocodile", "huge_treasure_mimic": "treasure_mimic", "huge_blue_whale": "blue_whale",
        "huge_tempest_drake": "tempest_drake", "huge_polar_bear": "polar_bear",
        "huge_trench_leviathan": "trench_leviathan"}
GLOW_ANIM = {HALO, SPARK, FROST, STAR, GLOW_EYE}


def bounds(t):
    lo, hi = [1e9] * 3, [-1e9] * 3
    for c in t._all_cubes():
        m = _rot_matrix(c.rotation)
        for i in range(8):
            p = tuple((c.to if (i >> k) & 1 else c.frm)[k] for k in range(3))
            w = _to_world(p, c.origin, m)
            for k in range(3):
                lo[k], hi[k] = min(lo[k], w[k]), max(hi[k], w[k])
    return lo, hi


def gui_display(lo, hi):
    """A three-quarter GUI view, scaled and centred on the model's bounds."""
    rx, ry = 20, -35
    size = [hi[k] - lo[k] for k in range(3)]
    s = min(1.6, 14.0 / max(size[1] * 1.08, math.hypot(size[0], size[2]) * 0.98))
    c = [(hi[k] + lo[k]) / 2 * s for k in range(3)]
    # vanilla: p -> T + Rx*Ry*(s*p); centre the bounds' middle
    cy_, sy_ = math.cos(math.radians(ry)), math.sin(math.radians(ry))
    x1, z1 = cy_ * c[0] + sy_ * c[2], -sy_ * c[0] + cy_ * c[2]
    cx_, sx_ = math.cos(math.radians(rx)), math.sin(math.radians(rx))
    y2, z2 = cx_ * c[1] - sx_ * z1, sx_ * c[1] + cx_ * z1
    d = dict(ICON)
    d["gui"] = {"rotation": [rx, ry, 0], "translation": [round(-x1, 3), round(-y2, 3), round(-z2, 3)],
                "scale": [round(s, 4)] * 3}
    d["fixed"] = {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}
    d["ground"] = {"rotation": [0, 180, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]}
    d["head"] = {"rotation": [0, 0, 0], "translation": [0, 8, 0], "scale": [1, 1, 1]}
    return d


def build(pid):
    base = HUGE.get(pid, pid)
    P = SPECS[base]
    huge = pid in HUGE
    for size in (128, 256):
        t = ToolBuilder(pid, OUT, kind="icon", size=size)
        try:
            a = ARCH[P["a"]](t, P)
            extras(t, P, a, huge)
            break
        except ValueError as e:      # atlas full: retry larger
            if size == 256:
                raise
    used = [m for _, (_, m) in t.keys.items()]
    glow = [m for m in GLOW_ANIM if m in used]
    for k, (_, m) in t.keys.items():
        if m.name.startswith(("lantern_glow",)) and m not in glow:
            glow.append(m)
    anim = t.pulse(glow, 0.35) if glow else (None, 0)
    lo, hi = bounds(t)
    # never coplanar with the ground plane below the anchor: nothing to do (followers float or stand on blocks)
    t.finish(PACK, "abyssal", f"pet/{pid}", animation=anim[0], frames=anim[1], display=gui_display(lo, hi))
    icon_model = PACK / "assets" / "abyssal" / "models" / "item" / "pet" / f"{pid}_icon.json"
    icon_model.write_text('{"parent": "abyssal:item/pet/' + pid + '"}\n', encoding="utf-8")
    old_icon = PACK / "assets" / "abyssal" / "textures" / "item" / "pet" / f"{pid}_icon.png"
    if old_icon.exists():
        old_icon.unlink()
    size = [(hi[k] - lo[k]) / 16 for k in range(3)]
    return {"move": "fly" if P.get("float") else MOVE[P["a"]], "top": round(hi[1] / 16, 4), "bottom": round(lo[1] / 16, 4),
            "length": round(max(size), 4), "glow": bool(P.get("glow_flag", False))}


def pet_ids():
    ids = []
    for line in open(ROOT / "src" / "main" / "resources" / "pets.yml", encoding="utf-8"):
        m = re.match(r'^      ([a-z0-9_]+): \{name: "([^"]+)", rarity: ([A-Z]+)', line)
        if m:
            ids.append(m.group(1))
    return ids


def write_looks(looks):
    text = LOOKS.read_text(encoding="utf-8")
    for pid, L in looks.items():
        line = (f"  {pid}: {{move: {L['move']}, top: {L['top']}, bottom: {L['bottom']}, length: {L['length']}, "
                f"glow: {'true' if L['glow'] else 'false'}}}")
        text, n = re.subn(r"^  " + re.escape(pid) + r": \{[^}]*\}$", line, text, flags=re.M)
        if not n:
            text = text.replace("pets:\n", "pets:\n" + line + "\n", 1)
    text = re.sub(r"^# Made by resourcepack/pets/PetGen.java.*$",
                  "# Made by art/assets/pets.py together with the pet models - don't edit by hand.", text, flags=re.M)
    LOOKS.write_text(text, encoding="utf-8")


if __name__ == "__main__":
    ids = sys.argv[1:] or pet_ids()
    missing = [p for p in ids if HUGE.get(p, p) not in SPECS]
    if missing:
        sys.exit(f"no spec for {missing}")
    looks = {}
    for pid in ids:
        looks[pid] = build(pid)
        print(pid, looks[pid])
    write_looks(looks)
    pathlib.Path(OUT, "order.txt").write_text("\n".join(pet_ids()) + "\n", encoding="utf-8")
