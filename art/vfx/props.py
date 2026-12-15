"""Prop and creature rigs of the smaller techniques: the golden lotus, the Celestial Jade crystal, the spirit cache
(two liveries) and the spirit wolf.

Rest poses: everything stands on y = 0 at the origin. The cache's front and the wolf's nose face +Z.
"""
import math

import numpy as np

import paint as P
import skins as S
from kit import RigBuilder
from motifs import petal
from paint import Canvas

D = 2.0

LOTUS_OUT = P.Ramp("B8560E", "F09A1E", "FFCF4E", "FFF6CC")
LOTUS_IN = P.Ramp("E08A1C", "FFC23C", "FFE690", "FFFDEE")
WISP = P.Ramp("1650A8", "3C94F0", "A4DCFF", "F4FCFF", haze="0C2A66")


# ---------------------------------------------------------------------------------------------------------- lotus
def petal_img(w, h, ramp, width=1.62, point=1.5, depth=0.8, hi=0.86):
    """One lotus petal standing up: broad in the lower middle, drawn to a point, a pale mid rib."""
    c = Canvas(w, h)
    a = h / w
    d = petal(c, 2 * a * 0.95, width, cx=0.0, cy=-a * 0.97, point=point)
    c.body(d, depth, lo=0.26, hi=hi, gamma=1.15)
    c.light(P.seg(c, 0, -a * 0.8, 0, a * 0.5, 0.0), 0.5, core=0.03, glow=0.12, mask=d < 0)
    return c.render(ramp, haze=None)


def lotus(kit):
    """Bones: core (the seed pod), in_0..5 and mid_0..7 (petals, lit: each a plane facing +Z a little out from the
    stem; the choreography turns them round the stem with ry and opens them with rx, to at most ~48 degrees)."""
    rig = RigBuilder(kit, "lotus", tex=128, density=D, purpose="Golden Lotus: the flower (seed pod and two whorls of petals)")
    core = rig.bone("core", (0, 0, 0))
    rig.box(core, (0, 1.5, 0), (3.4, 3.0, 3.4), S.plain(S.GOLD), name="pod")
    rig.box(core, (0, 3.2, 0), (4.4, 0.8, 4.4), S.plain(S.SUN), emissive=True, name="pod_rim")
    rig.box(core, (0, 3.8, 0), (2.8, 0.6, 2.8), S.glow(S.SUN), emissive=True, name="pod_heart")
    rig.box(core, (0, -1.6, 0), (1.2, 3.2, 1.2), S.plain(S.LEAF), name="stem")
    for k in range(6):
        b = rig.bone(f"in_{k}", (0, 0.6, 0), core, tier="MINIMAL" if k % 2 == 0 else "REDUCED", lit=True)
        rig.plane(b, (0, 0.6 + 4.2, 1.5), (5.0, 8.4), petal_img(10, 17, LOTUS_IN, depth=0.6, hi=0.95), axis="z", key="petal_in", name="petal")
    for k in range(8):
        b = rig.bone(f"mid_{k}", (0, 0.2, 0), core, tier="MINIMAL" if k % 2 == 0 else "REDUCED", lit=True)
        rig.plane(b, (0, 0.2 + 5.6, 2.4), (6.8, 11.2), petal_img(14, 22, LOTUS_OUT, width=1.7), axis="z", key="petal_mid", name="petal")
    rig.finish(placeholder="PINK_PETALS")
    return rig


# ---------------------------------------------------------------------------------------------------------- crystal
def facet(r):
    """A crystal face: a bright edge down one side, a darker one down the other, a pale streak inside."""
    def fn(face, w, h):
        a = np.zeros((h, w, 4), dtype=np.uint8)
        a[..., 3] = 255
        if face in ("up", "down"):
            a[..., :3] = r[4] if face == "up" else r[1]
            return a
        for x in range(w):
            t = x / max(1, w - 1)
            idx = 4 if x == 0 else 1 if x == w - 1 else 3 if t < 0.4 else 2
            a[:, x, :3] = r[idx]
        if w >= 4:
            for y in range(h):
                if (y * 3 // max(1, h)) % 2 == 0 and y % 2 == 0:
                    a[y, 1 + (y % max(1, w - 2)), :3] = r[4]
        return a
    return fn


def prism(rig, bone, cx, cy, cz, width, height, skin, key, lean=(0, 0, 0)):
    """An eight-sided crystal with a point at each end: two crossed boxes, stepped in to the tips."""
    origin = (cx, cy, cz)
    for turn in (0, 45):
        rot = (lean[0], turn, lean[2])
        rig.box(bone, (cx, cy, cz), (width, height, width), skin, rot=rot, origin=origin, key=f"{key}_body", emissive=True, name=f"{key}_body_{turn}")
        for sgn in (1, -1):
            rig.box(bone, (cx, cy + sgn * (height / 2 + width * 0.22), cz), (width * 0.68, width * 0.44, width * 0.68), skin, rot=rot, origin=origin,
                    key=f"{key}_step", emissive=True, name=f"{key}_step_{turn}_{sgn}")
            rig.box(bone, (cx, cy + sgn * (height / 2 + width * 0.58), cz), (width * 0.34, width * 0.36, width * 0.34), skin, rot=rot, origin=origin,
                    key=f"{key}_tip", emissive=True, name=f"{key}_tip_{turn}_{sgn}")


def crystal(kit):
    """One bone: a tall crystal of Celestial Jade with two smaller ones grown from its foot."""
    rig = RigBuilder(kit, "crystal", tex=128, density=D, purpose="Jade Finder: a crystal of Celestial Jade")
    b = rig.bone("crystal", (0, 0, 0))
    prism(rig, b, 0, 0, 0, 4.6, 10.5, facet(S.JADE), "main")
    prism(rig, b, 3.3, -3.6, 0.6, 2.4, 5.0, facet(S.SPIRIT), "side_a", lean=(0, 0, -26))
    prism(rig, b, -2.9, -4.2, -0.8, 2.0, 4.0, facet(S.SPIRIT_DEEP), "side_b", lean=(10, 0, 30))
    rig.box(b, (0, 0, 0), (2.0, 7.0, 2.0), S.glow(S.SPIRIT), emissive=True, name="heart")
    rig.finish(placeholder="EMERALD")
    return rig


# ---------------------------------------------------------------------------------------------------------- cache
def cache(kit, name, purpose, wood, trim, light, placeholder):
    """Bones: base, lid (hinged along the back edge: rx -100 throws it open)."""
    rig = RigBuilder(kit, name, tex=128, density=D, purpose=purpose)
    base = rig.bone("base", (0, 0, 0))
    rig.box(base, (0, 4.0, 0), (14, 6.4, 10), S.banded(wood, trim, 7, 1), name="chest")
    rig.box(base, (0, 7.0, 0), (12.4, 0.6, 8.4), S.glow(light), emissive=True, name="hoard")
    for sx in (-1, 1):
        for sz in (-1, 1):
            rig.box(base, (sx * 6.7, 3.9, sz * 4.7), (1.6, 7.8, 1.6), S.plain(trim), key="post", name=f"post_{sx}_{sz}")
            rig.box(base, (sx * 6.2, 0.4, sz * 4.2), (2.4, 0.8, 2.4), S.plain(trim), key="foot", name=f"foot_{sx}_{sz}")
    rig.box(base, (0, 5.0, 5.3), (3.0, 3.4, 0.8), S.plain(trim), name="lock_plate")
    rig.box(base, (0, 5.0, 5.8), (1.4, 1.4, 0.6), S.glow(light), emissive=True, name="lock_gem")
    lid = rig.bone("lid", (0, 7.3, -5.0), base)
    rig.box(lid, (0, 8.5, 0), (14.6, 2.4, 10.6), S.banded(wood, trim, 7, 1), name="lid")
    rig.box(lid, (0, 10.2, 0), (12.2, 1.2, 8.2), S.plain(wood), name="lid_crown")
    rig.box(lid, (0, 11.0, 0), (14.6, 0.8, 2.2), S.plain(trim), name="lid_ridge")
    for sx in (-1, 1):
        rig.box(lid, (sx * 7.6, 11.4, 0), (1.4, 1.6, 2.6), S.plain(trim), rot=(0, 0, sx * -28), key="lid_horn", name=f"lid_horn_{sx}")
    rig.finish(placeholder=placeholder)
    return rig


# ---------------------------------------------------------------------------------------------------------- wolf
def tuft_img(w, h, ramp, n=4, seed=1, lean=0.5):
    """A crest of spirit flame: tongues rising from the bottom edge, leaning back (to the left)."""
    c = Canvas(w, h)
    a = h / w
    rnd = P.Rand(seed)
    d = np.full(c.X.shape, 1e9)
    for k in range(n):
        x = -0.75 + 1.5 * (k + 0.5) / n
        top = a * rnd.range(0.35, 0.92)
        d = np.minimum(d, P.taper(c, x, -a, x - lean * (top + a) * 0.5, top, 0.30, 0.02))
    c.body(d, 0.16, lo=0.4, hi=1.0)
    return c.render(ramp, haze=None)


def wolf(kit):
    """Bones: body, head (child), jaw (child of head), tail (child), leg_fl leg_fr leg_bl leg_br (children).
    A lean wolf of pale spirit stuff with a crest of blue flame; the nose points to +Z."""
    rig = RigBuilder(kit, "wolf", tex=256, density=D, purpose="Spirit Wolves: the spirit wolf")
    fur, dark, eye = S.plain(S.PEARL), S.plain(S.STEEL), S.glow(S.AZURE)
    body = rig.bone("body", (0, 9, 0))
    rig.box(body, (0, 9.6, 3.2), (6.6, 7.2, 7.6), fur, name="chest")
    rig.box(body, (0, 9.2, -3.6), (5.4, 5.8, 7.2), fur, name="loin")
    rig.box(body, (0, 12.9, 3.4), (3.4, 1.4, 6.4), dark, name="withers")
    rig.box(body, (0, 12.0, -3.4), (2.6, 0.8, 6.4), dark, name="back")
    rig.plane(body, (0, 16.0, 2.5), (11, 5), tuft_img(22, 10, WISP, n=5, seed=7), axis="x", key="crest", name="crest")
    rig.plane(body, (0, 14.2, -4.0), (8, 3.6), tuft_img(16, 8, WISP, n=4, seed=3), axis="x", key="crest_b", name="crest_back")

    head = rig.bone("head", (0, 11.6, 6.2), body)
    rig.box(head, (0, 12.8, 8.0), (4.6, 5.0, 4.6), fur, rot=(-30, 0, 0), origin=(0, 11.6, 6.2), name="neck")
    rig.box(head, (0, 15.2, 10.6), (5.6, 5.0, 5.2), fur, name="skull")
    rig.box(head, (0, 14.5, 15.0), (3.0, 2.4, 4.4), fur, name="muzzle")
    rig.box(head, (0, 15.2, 17.0), (1.3, 0.9, 0.8), dark, name="nose")
    for sx in (-1, 1):
        rig.box(head, (sx * 1.9, 18.6, 9.4), (1.5, 2.8, 1.0), dark, rot=(0, 0, sx * -12), key="ear", name=f"ear_{sx}")
        rig.box(head, (sx * 2.85, 16.0, 12.2), (0.3, 1.0, 1.5), eye, key="eye", emissive=True, name=f"eye_{sx}")
        rig.box(head, (sx * 3.1, 14.0, 9.4), (0.8, 2.6, 2.6), fur, key="ruff", name=f"ruff_{sx}")
    jaw = rig.bone("jaw", (0, 13.4, 12.8), head)
    rig.box(jaw, (0, 13.0, 14.9), (2.4, 0.9, 4.0), dark, name="jaw")

    tail = rig.bone("tail", (0, 10.6, -7.0), body)
    rig.box(tail, (0, 10.6, -10.4), (2.4, 2.4, 7.0), fur, name="tail")
    rig.box(tail, (0, 10.6, -14.6), (1.6, 1.6, 2.4), dark, name="tail_tip")
    rig.plane(tail, (0, 11.4, -12.0), (10, 5), tuft_img(20, 10, WISP, n=4, seed=11, lean=0.9), axis="x", key="tail_wisp", name="tail_wisp")

    for nm, sx, z in (("leg_fl", 1, 4.6), ("leg_fr", -1, 4.6), ("leg_bl", 1, -5.6), ("leg_br", -1, -5.6)):
        leg = rig.bone(nm, (sx * 2.3, 7.4, z), body, tier="REDUCED" if sx < 0 else "MINIMAL")
        rig.box(leg, (sx * 2.3, 5.6, z), (2.1, 4.4, 2.6), fur, key="thigh", name="thigh")
        rig.box(leg, (sx * 2.3, 2.2, z + 0.2), (1.6, 3.4, 1.8), fur, key="shin", name="shin")
        rig.box(leg, (sx * 2.3, 0.5, z + 0.7), (2.0, 1.0, 2.8), dark, key="paw", name="paw")
    rig.finish(placeholder="WOLF_SPAWN_EGG")
    return rig


def build(kit):
    rigs = {
        "lotus": lotus(kit),
        "crystal": crystal(kit),
        "cache": cache(kit, "cache", "Treasure Hunter: the buried spirit cache (lacquer and gold)", S.CRIMSON, S.GOLD, S.SUN, "CHEST"),
        "cache_river": cache(kit, "cache_river", "Riverbed Cache: the chest from the river bed (drowned wood and jade)", S.WOOD, S.JADE, S.SPIRIT, "TRAPPED_CHEST"),
        "wolf": wolf(kit),
    }
    return rigs


def previews(rigs):
    for name, rig in rigs.items():
        rig.render(f"{name}.png", yaw=35, pitch=18, size=(600, 450))
