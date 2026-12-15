"""The spirit swords of the Thousand Sword Formation: three blades for the ring and the great sword at its centre.

Each sword is one bone of the rig `swords` (so they share a texture and can be dissolved together). Rest pose: the
blade points up (+Y), the guard sits at the origin, the flat of the blade faces +-Z.
"""
import math

import numpy as np
from PIL import Image

import paint as P
import skins as S
from kit import RigBuilder
from motifs import blade
from paint import Canvas

D = 2.0


def blade_skin(r, glow, fuller=True):
    """A blade face: bright bevelled edges, a darker flat, a glowing fuller down the middle."""
    def fn(face, w, h):
        a = np.zeros((h, w, 4), dtype=np.uint8)
        a[..., 3] = 255
        if face in ("north", "south"):
            for x in range(w):
                e = min(x, w - 1 - x)
                idx = 4 if e == 0 else 3 if e == 1 else 2
                a[:, x, :3] = r[idx]
            if fuller and w >= 5:
                m = w // 2
                a[:, m - (1 if w % 2 == 0 else 0):m + 1, :3] = glow[3]
                a[::5, m - (1 if w % 2 == 0 else 0):m + 1, :3] = glow[4]
        else:
            a[..., :3] = r[4]
        return a
    return fn


def aura_img(w, h, ramp, width=0.34, tip=0.2):
    """The light around a blade: a soft sheath, brightest along the edges."""
    c = Canvas(w, h)
    a = h / w
    d = blade(c, -a * 0.96, a * 0.96, width, tip=tip)
    c.light(np.abs(d), 0.9, core=0.0, glow=0.42)
    c.cut(d + 0.10)
    return c.render(ramp)


def tassel_img(w, h, ramp):
    c = Canvas(w, h)
    a = h / w
    d = np.full(c.X.shape, 1e9)
    for k in range(3):
        x = (k - 1) * 0.42
        d = np.minimum(d, P.taper(c, x * 0.3, a * 0.9, x + 0.12 * math.sin(k * 2.1), -a * 0.9, 0.16, 0.05))
    c.body(d, 0.14, lo=0.35, hi=0.9)
    return c.render(ramp, haze=None)


def sword(rig, name, length, width, thick, steel, glow, guard, guard_w, grip_len, aura, tip_frac=0.16, tassel=None, tier="MINIMAL"):
    b = rig.bone(name, (0, 0, 0), tier=tier)
    tip = width / math.sqrt(2)
    body = length - width / 2
    skin = blade_skin(steel, glow)
    rig.box(b, (0, 1.0 + body / 2, 0), (width, body, thick), skin, name="blade")
    rig.box(b, (0, 1.0 + body, 0), (tip, tip, thick), skin, rot=(0, 0, 45), name="point")
    rig.box(b, (0, 0.4, 0), (guard_w, 1.6, thick + 1.4), S.plain(guard), name="guard")
    rig.box(b, (0, 0.4, 0), (guard_w * 0.42, 2.6, thick + 2.0), S.plain(guard), name="guard_boss")
    rig.box(b, (0, 1.0, 0), (1.6, 1.6, thick + 2.2), S.glow(glow), emissive=True, name="gem")
    rig.box(b, (0, -0.4 - grip_len / 2, 0), (1.5, grip_len, 1.5), S.banded(S.WOOD, guard, 3, 1), name="grip")
    rig.box(b, (0, -0.4 - grip_len - 0.9, 0), (2.4, 1.8, 2.4), S.plain(guard), name="pommel")
    if tassel is not None:
        rig.plane(b, (0, -0.4 - grip_len - 1.8 - 3.5, 0), (4, 7), tassel_img(8, 14, tassel), axis="z", emissive=False, name="tassel")
    px = (int(round((width + 5) * D)), int(round((length + 4) * D)))
    img = aura_img(px[0], px[1], aura, width=width / (width + 5), tip=tip_frac)
    rig.plane(b, (0, 1.0 + length / 2 + 0.6, 0), (width + 5, length + 4), img, axis="z", key=name + "_aura", name="aura")
    rig.plane(b, (0, 1.0 + length / 2 + 0.6, 0), (width + 5, length + 4), img, axis="x", key=name + "_aura", name="aura_side")
    return b


def build(kit):
    rig = RigBuilder(kit, "swords", tex=512, density=D, purpose="Thousand Sword Formation")
    # the jian: a straight scholar's sword, steel with an azure fuller
    sword(rig, "jian", 26, 3.0, 0.9, S.STEEL, S.AZURE, S.GOLD, 7.5, 6, P.AZURE.bright(170), tassel=P.BLOOD)
    # a broader war blade, pearl with a jade heart
    sword(rig, "blade", 23, 4.2, 1.0, S.PEARL, S.JADE, S.STEEL, 8.5, 5, P.JADE.bright(170))
    # a narrow needle of a sword, white and gold
    sword(rig, "needle", 29, 2.2, 0.8, S.WHITE, S.GOLD, S.GOLD, 6, 6.5, P.GOLD.bright(170), tassel=P.GOLD)
    # the great sword at the heart of the formation: wide, gold-hilted, runes of light down the blade
    g = sword(rig, "great", 40, 6.4, 1.4, S.STEEL, S.AZURE, S.GOLD, 15, 9, P.AZURE.bright(190), tassel=P.AZURE)
    for sx in (-1, 1):
        rig.box(g, (sx * 8.2, 1.6, 0), (2.2, 4.2, 2.6), S.plain(S.GOLD), rot=(0, 0, sx * -24), key="quillon", name="quillon")
    rig.finish(placeholder="IRON_SWORD")
    return rig


def previews(rig):
    from kit import PREVIEW
    rig.render(PREVIEW / "swords.png", yaw=25, pitch=10, size=(900, 600))
