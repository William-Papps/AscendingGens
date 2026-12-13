"""A library of small 3D props for icons (scrolls, elixir gourds, rings, coins, chests, gates, pagodas ...).

    from props import Sub, scroll, gourd, ...
    scroll(Sub(t), ribbon=RED)                    # full size, centred
    coin(Sub(t, (4, -4, 0), 0.45))                # a small badge in the lower right

Every prop is drawn around the origin within about +-7 units, facing +z (the front in menus). Sub(t, offset, scale)
places a prop anywhere at any size: it moves and scales the coordinates of the builder's primitives.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from forge import M, G, GOLD, SILVER, JADE, WHITE_JADE, STONE, NIGHT, BRONZE   # noqa: E402

WOOD = M("p_wood", "C8A070", "A88052", "88623A", "664626", "422C16")
DARKWOOD = M("p_darkwood", "8A5A3E", "6A422C", "4E301E", "362014", "1E120A")
PAPER = M("p_paper", "FFFBEF", "F3EBD5", "E4D8B8", "C6B791", "958866", accent="9A3A2A")
RED = M("p_red", "FF9A88", "E8604A", "C83A2A", "962A1E", "601A12")
LACQUER = M("p_lacquer", "E8705A", "C8483A", "A0302A", "76201C", "4A1210")
INK = M("p_ink", "5A5A6A", "3A3A48", "22222E", "16161E", "0A0A10")
GLOW = G("p_glow", "FFFFFF", "FFFBE0", "FFE9A0", "F2C24E", "B8861E")
LEAFG = M("p_leaf", "C8F0A8", "9AD878", "6EB850", "4C9036", "2E5E20")
ROOF = M("p_roof", "6AD0A8", "44AE88", "2E8C6A", "1E6A4E", "10442E")
WATER = M("p_water", "C8ECFF", "8CCBF2", "5AA6E0", "3C80C0", "23538A")


def tone(name, hexs, accent=None):
    r, g, b = int(hexs[0:2], 16), int(hexs[2:4], 16), int(hexs[4:6], 16)
    out = []
    for f in (1.34, 1.15, 1.0, 0.76, 0.52):
        out.append("%02X%02X%02X" % tuple(min(255, int(c + (255 - c) * (f - 1) * 1.1)) if f > 1 else int(c * f)
                                          for c in (r, g, b)))
    return M(name, *out, accent=accent)


class Sub:
    """The builder's primitives, moved by `offset` and scaled by `scale` (rotations unchanged)."""

    def __init__(self, t, offset=(0, 0, 0), scale=1.0):
        if isinstance(t, Sub):      # nested: compose with the parent's placement
            offset, scale, t = t.p(offset), t.s * scale, t.t
        self.t, self.o, self.s = t, offset, scale
        self.tool = t.tool

    def p(self, v):
        return tuple(self.o[i] + v[i] * self.s for i in range(3))

    def add(self, group, frm, to, mat, key, rot=(0, 0, 0), origin=None, **kw):
        o = None if origin is None else self.p(origin)
        self.t.add(group, self.p(frm), self.p(to), mat, key, rot=rot, origin=o, **kw)

    def gem(self, group, c, size, mat, key, **kw):
        self.t.gem(group, self.p(c), size * self.s, mat, key, **kw)

    def disc(self, group, center, radius, thick, mat, key, **kw):
        self.t.disc(group, self.p(center), radius * self.s, thick * self.s, mat, key, **kw)

    def cylinder(self, group, center, radius, length, mat, key, **kw):
        self.t.cylinder(group, self.p(center), radius * self.s, length * self.s, mat, key, **kw)

    def crescent(self, group, center, radius, thick, depth, mat, key, **kw):
        self.t.crescent(group, self.p(center), radius * self.s, thick * self.s, depth * self.s, mat, key, **kw)

    def cloud(self, group, c, size, mat, key, **kw):
        self.t.cloud(group, self.p(c), size * self.s, mat, key, **kw)

    def lotus(self, group, center, n, petal_len, petal_w, open_deg, mat, key, radius=0.6, **kw):
        self.t.lotus(group, self.p(center), n, petal_len * self.s, petal_w * self.s, open_deg, mat, key,
                     radius=radius * self.s, **kw)

    def cone_plates(self, group, apex, radius, pitch, n, thick, mat, key, **kw):
        self.t.cone_plates(group, self.p(apex), radius * self.s, pitch, n, thick * self.s, mat, key, **kw)

    def box(self, c, size, mat, key, rot=(0, 0, 0), origin=None, **kw):
        h = [v / 2 for v in size]
        self.add(self.tool, (c[0] - h[0], c[1] - h[1], c[2] - h[2]), (c[0] + h[0], c[1] + h[1], c[2] + h[2]), mat, key,
                 rot=rot, origin=origin if origin is not None else c, **kw)


# ====================================================================== props
def scroll(S, ribbon=RED, seal=GOLD, paper=PAPER, ends=DARKWOOD, hourglass=False, key="scroll"):
    """A rolled imperial edict: paper roll, wooden ends, a ribbon band and a seal."""
    S.cylinder(S.tool, (0, 0, 0), 2.6, 11.0, paper, key + "_roll", axis="x", steps=3, detail="script")
    for sx in (1, -1):
        S.cylinder(S.tool, (sx * 6.2, 0, 0), 1.6, 1.4, ends, key + "_end", axis="x", steps=2, name=f"{key}_end_{sx:+d}")
        S.cylinder(S.tool, (sx * 7.1, 0, 0), 1.0, 0.6, seal, key + "_knob", axis="x", steps=2, name=f"{key}_knob_{sx:+d}")
    S.cylinder(S.tool, (0, 0, 0), 2.75, 1.6, ribbon, key + "_ribbon", axis="x", steps=3)
    S.box((0.6, -3.4, 2.4), (0.9, 3.4, 0.3), ribbon, key + "_tail", rot=(0, 0, 12), origin=(0.6, -1.8, 2.4))
    S.box((-0.6, -3.2, 2.4), (0.9, 3.0, 0.3), ribbon, key + "_tail2", rot=(0, 0, -14), origin=(-0.6, -1.8, 2.4))
    S.disc(S.tool, (0, 0, 2.9), 1.5, 0.6, seal, key + "_seal", steps=2, detail="engrave")
    if hourglass:
        S.box((4.6, -3.6, 2.6), (2.0, 0.4, 1.4), GOLD, key + "_hg_cap")
        S.box((4.6, -6.0, 2.6), (2.0, 0.4, 1.4), GOLD, key + "_hg_cap2")
        S.box((4.6, -4.8, 2.6), (0.9, 2.0, 0.9), G("p_sand", "FFFBE6", "FFEFAE", "FCD86B", "E5B23E", "B07F1C"),
              key + "_hg_sand", emissive=True)


def sphere(S, c, r, mat, key, layers=8, emissive=False):
    """A ball of thin stacked discs (smooth at icon size)."""
    for i in range(layers):
        u = -1 + (2 * i + 1) / layers
        rr = max(0.5, r * math.sqrt(max(0.0, 1 - u * u)))
        S.disc(S.tool, (c[0], c[1] + u * r, c[2]), rr, 2 * r / layers + 0.04, mat, key + str(i % 4), steps=3,
               facing="y", emissive=emissive, name=f"{key}_{i}")


def gourd(S, liquid, key="gourd", cork=WOOD):
    """An elixir calabash: a round lower bulb, a smaller upper bulb, a waist cord, a stopper and a tassel."""
    S_soft = M(liquid.name + "_s", *("%02X%02X%02X" % c[:3] for c in (liquid.light, liquid.light, liquid.base,
                                                                        liquid.base, liquid.shade)))
    sphere(S, (0, -2.6, 0), 4.4, S_soft, key + "_bulb", layers=9, emissive=True)
    sphere(S, (0, 3.0, 0), 2.7, S_soft, key + "_top", layers=6, emissive=True)
    S.disc(S.tool, (0, 0.9, 0), 2.5, 0.9, RED, key + "_cord", steps=2, facing="y")
    S.disc(S.tool, (0, 6.0, 0), 1.0, 0.8, S_soft, key + "_neck", steps=2, facing="y", emissive=True)
    S.box((0, 6.9, 0), (1.6, 1.2, 1.6), cork, key + "_cork")
    S.box((1.4, -0.4, 2.6), (0.4, 2.6, 0.3), RED, key + "_tassel", rot=(0, 0, -15), origin=(1.4, 0.9, 2.6))
    S.box((1.8, -1.9, 3.2), (0.9, 1.2, 0.6), GOLD, key + "_tassel_knot")
    return S_soft

def ring(S, gem, metal=GOLD, star=False, key="ring"):
    S.crescent(S.tool, (0, -0.6, 0), 4.6, 1.4, 1.6, metal, key + "_band", start=0, end=360, segs=12)
    S.box((0, 4.2, 0), (2.8, 1.4, 2.0), metal, key + "_setting", detail="engrave")
    S.gem(S.tool, (0, 5.6, 0), 2.8, gem, key + "_gem", rot=(45, 45, 0))
    if star:
        for k in range(4):
            S.box((0, 5.6, 0), (0.4, 5.6, 0.4), GLOW, key + "_star", rot=(0, 0, 45 * k), emissive=True,
                  name=f"{key}_star_{k}")


def coin(S, face=GOLD, key="coin", thick=1.2):
    """A round cash coin with a square hole."""
    S.disc(S.tool, (0, 0, 0), 6.0, thick, face, key, steps=3, detail="engrave")
    S.disc(S.tool, (0, 0, 0), 5.0, thick + 0.2, face, key + "_rim", steps=3)
    S.box((0, 0, 0), (2.4, 2.4, thick + 0.5), INK, key + "_hole")
    for k, (x, y) in enumerate(((0, 3.2), (0, -3.2), (3.2, 0), (-3.2, 0))):
        S.box((x, y, 0), (1.2, 1.2, thick + 0.4), face, key + "_mark", rot=(0, 0, 45), name=f"{key}_mark_{k}")


def crystal(S, mat, key="crystal", n=4):
    pos = [(0, 0, 7.0, 0, 0), (-2.4, 0.8, 4.8, 18, -8), (2.4, -0.6, 5.4, -18, 10), (0.8, 2.2, 4.0, -8, -18),
           (-1.2, -2.0, 4.2, 10, 16)][:n]
    for k, (x, z, h, rz, rx) in enumerate(pos):
        w = 2.2 if k == 0 else 1.5
        S.add(S.tool, (x - w / 2, -6.0, z - w / 2), (x + w / 2, -6.0 + h, z + w / 2), mat, key, rot=(rx, 45, rz),
              origin=(x, -6.0, z), detail="facet", emissive=True, name=f"{key}_{k}")
    S.disc(S.tool, (0, -6.2, 0), 3.4, 0.6, STONE, key + "_base", steps=2, facing="y")


def chest(S, body=LACQUER, trim=GOLD, key="chest", open_glow=None):
    S.box((0, -2.2, 0), (10.0, 6.0, 7.0), body, key + "_body", detail="engrave")
    S.box((0, 2.0, 0), (10.4, 2.6, 7.4), body, key + "_lid")
    for x in (-4.6, 4.6):
        S.box((x, -1.0, 0), (1.0, 8.6, 7.6), trim, key + "_strap", name=f"{key}_strap_{x:+.0f}")
    S.box((0, 0.4, 3.8), (2.0, 2.4, 0.4), trim, key + "_lock")
    if open_glow is not None:
        S.box((0, 3.6, 0), (8.6, 0.4, 5.6), open_glow, key + "_glow", emissive=True)


def talisman(S, paper=PAPER, ink=RED, key="talisman", glow=False):
    S.box((0, 0, 0), (5.0, 12.0, 0.4), paper, key, detail="script")
    S.box((0, 4.6, 0.25), (3.2, 1.4, 0.1), ink, key + "_head", emissive=glow)
    S.box((0, -1.0, 0.25), (0.6, 7.0, 0.1), ink, key + "_stroke", emissive=glow)


def gate(S, pillar=RED, roof=ROOF, key="gate"):
    """A paifang gateway: two pillars, a tiled roof, a name board."""
    for x in (-4.6, 4.6):
        S.box((x, -1.0, 0), (1.4, 12.0, 1.4), pillar, key + "_pillar", name=f"{key}_pillar_{x:+.0f}")
        S.box((x, -6.6, 0), (2.4, 1.2, 2.4), STONE, key + "_foot", name=f"{key}_foot_{x:+.0f}")
    S.box((0, 3.6, 0), (11.0, 1.0, 1.2), pillar, key + "_beam")
    S.box((0, 2.2, 0.4), (4.0, 2.2, 0.4), GOLD, key + "_board", detail="script")
    S.box((0, 5.8, 0), (14.0, 1.0, 3.6), roof, key + "_roof", detail="groove")
    for sx in (1, -1):
        S.box((sx * 7.0, 6.6, 0), (1.2, 1.0, 3.6), roof, key + "_eave", rot=(0, 0, sx * 25), origin=(sx * 6.4, 6.2, 0),
              name=f"{key}_eave_{sx:+d}")
    S.box((0, 6.6, 0), (11.0, 0.8, 2.0), roof, key + "_ridge")


def pagoda(S, floors=3, wall=PAPER, roof=ROOF, key="pagoda"):
    y = -6.5
    S.box((0, y + 0.5, 0), (9.0, 1.0, 9.0), STONE, key + "_base")
    y += 1.0
    w = 6.4
    for k in range(floors):
        h = 3.0 - 0.3 * k
        S.box((0, y + h / 2, 0), (w, h, w), wall if k % 2 == 0 else RED, key + f"_floor{k % 2}", detail="engrave",
              name=f"{key}_floor_{k}")
        S.cone_plates(S.tool, (0, y + h + 1.2, 0), w / 2 + 1.8, 28, 4, 0.5, roof, key + "_roof", yaw0=45,
                      name=f"{key}_roof_{k}")
        y += h + 1.0
        w -= 1.4
    S.box((0, y + 1.0, 0), (0.5, 2.4, 0.5), GOLD, key + "_spire")
    S.gem(S.tool, (0, y + 2.4, 0), 0.8, GLOW, key + "_pearl")


def island(S, key="isle"):
    """A floating island: a rocky underside, grass top, a little pagoda and a waterfall."""
    S.cone_plates(S.tool, (0, -6.8, 0), 6.0, -40, 8, 1.0, STONE, key + "_rock", detail="patina")
    S.disc(S.tool, (0, -1.6, 0), 6.4, 1.4, LEAFG, key + "_grass", steps=3, facing="y")
    pagoda(Sub(S.t, S.p((0.6, 2.6, -0.6)), 0.55 * S.s), floors=2, key=key + "_pg")
    S.box((-4.2, -4.0, 3.4), (1.2, 5.0, 0.4), WATER, key + "_fall", emissive=False)
    S.cloud(S.tool, (-4.6, -6.0, 3.0), 2.4, M("p_cloud", "FFFFFF", "F6FAFF", "E6EEF8", "C8D4E6", "98A8C0"), key + "_mist",
            parts=3)


def lantern(S, body=RED, key="lantern"):
    S.box((0, 6.2, 0), (0.4, 1.4, 0.4), GOLD, key + "_hook")
    S.box((0, 5.2, 0), (3.6, 0.8, 3.6), GOLD, key + "_cap")
    S.disc(S.tool, (0, 1.0, 0), 4.0, 7.6, body, key + "_body", steps=3, facing="y", emissive=True, detail="groove")
    S.box((0, -3.2, 0), (3.6, 0.8, 3.6), GOLD, key + "_foot")
    for k in range(3):
        S.box((-0.8 + 0.8 * k, -5.0, 0), (0.3, 3.0, 0.3), GOLD, key + "_tassel", name=f"{key}_tassel_{k}")


def compass(S, key="luopan"):
    """A geomancer's compass (luopan): a square wooden plate, a printed dial and a needle, facing the front (+z)."""
    S.box((0, 0, 0), (12.0, 12.0, 1.2), DARKWOOD, key + "_plate", detail="engrave")
    S.disc(S.tool, (0, 0, 0.7), 5.4, 0.4, M("p_compass_face", "FFF4D8", "F2E2B4", "DCC58A", "B79E62", "7E6A3E",
                                           accent="9A3A2A"), key + "_face", steps=3, detail="script")
    S.disc(S.tool, (0, 0, 0.95), 2.2, 0.3, GOLD, key + "_hub", steps=2)
    S.box((0, 1.8, 1.2), (0.8, 4.6, 0.3), RED, key + "_needle_n", emissive=True)
    S.box((0, -1.8, 1.2), (0.8, 4.6, 0.3), SILVER, key + "_needle_s")
    for k, (x, y) in enumerate(((5.2, 5.2), (-5.2, 5.2), (5.2, -5.2), (-5.2, -5.2))):
        S.box((x, y, 0.7), (1.2, 1.2, 0.4), GOLD, key + "_corner", name=f"{key}_corner_{k}")

def hourglass(S, key="hourglass"):
    for y in (6.0, -6.0):
        S.disc(S.tool, (0, y, 0), 3.6, 1.0, GOLD, key + "_cap", steps=3, facing="y", name=f"{key}_cap_{y:+.0f}")
    for k in range(3):
        a = 120 * k
        S.box((2.8 * math.sin(math.radians(a)), 0, 2.8 * math.cos(math.radians(a))), (0.6, 11.0, 0.6), GOLD,
              key + "_post", name=f"{key}_post_{k}")
    glass = M("p_glass2", "FFFFFF", "EEF6FF", "D8E8F8", "B8CCE4", "8AA0BC")
    S.disc(S.tool, (0, 2.8, 0), 2.2, 4.6, glass, key + "_top", steps=3, facing="y")
    S.disc(S.tool, (0, -2.8, 0), 2.2, 4.6, glass, key + "_bot", steps=3, facing="y")
    S.disc(S.tool, (0, -4.0, 0), 1.9, 2.0, G("p_sand2", "FFFBE6", "FFEFAE", "FCD86B", "E5B23E", "B07F1C"),
           key + "_sand", steps=3, facing="y", emissive=True)


def crown(S, mat=GOLD, gem=RED, key="crown"):
    """An imperial crown: a broad gold band and five tall pointed plates leaning outwards, each tipped by a pearl."""
    S.disc(S.tool, (0, -4.6, 0), 5.0, 0.6, RED, key + "_inside", steps=3, facing="y")
    S.disc(S.tool, (0, -3.6, 0), 5.8, 3.0, mat, key + "_band", steps=3, facing="y", detail="engrave")
    for k in range(5):
        a = 72 * k + 36
        x, z = 4.9 * math.sin(math.radians(a)), 4.9 * math.cos(math.radians(a))
        S.add(S.tool, (x - 1.7, -2.4, z - 0.45), (x + 1.7, 3.6, z + 0.45), mat, key + "_point", rot=(12, a, 0),
              origin=(x, -2.4, z), detail="engrave", name=f"{key}_point_{k}")
        tx, tz = x * 1.255, z * 1.255           # the plate's tip after its outward lean
        S.gem(S.tool, (tx, 4.1, tz), 1.6, M("p_pearl", "FFFFFF", "F8F6F0", "EAE4D6", "CCC2AE", "948870"),
              key + "_pearl", emissive=False, name=f"{key}_pearl_{k}")
    S.gem(S.tool, (0, -3.6, 5.9), 2.0, gem, key + "_front_gem", rot=(0, 0, 45))

def trophy(S, mat=GOLD, key="trophy"):
    S.box((0, -6.0, 0), (6.4, 1.2, 6.4), DARKWOOD, key + "_base")
    S.box((0, -4.6, 0), (1.4, 2.2, 1.4), mat, key + "_stem")
    S.disc(S.tool, (0, -3.2, 0), 2.4, 0.8, mat, key + "_foot", steps=2, facing="y")
    S.disc(S.tool, (0, 1.0, 0), 4.2, 6.6, mat, key + "_cup", steps=3, facing="y", detail="engrave")
    for sx in (1, -1):
        S.crescent(S.tool, (sx * 4.6, 1.6, 0), 1.8, 0.7, 0.7, mat, key + "_handle", start=-90 if sx > 0 else 90,
                   end=90 if sx > 0 else 270, segs=4, name=f"{key}_handle_{sx:+d}")
    S.gem(S.tool, (0, 1.6, 4.4), 1.4, GLOW, key + "_gem", rot=(0, 0, 45))


def book(S, cover=JADE, key="book", glow=False):
    S.box((0, 0, -1.2), (9.0, 11.6, 0.6), cover, key + "_back")
    S.box((0, 0, 1.2), (9.0, 11.6, 0.6), cover, key + "_front", detail="engrave")
    S.box((0.3, 0, 0), (8.4, 11.0, 2.0), PAPER, key + "_pages", detail="script")
    S.box((-4.7, 0, 0), (0.8, 11.6, 3.0), cover, key + "_spine")
    S.box((0, 0, 1.6), (4.0, 4.0, 0.3), GOLD, key + "_emblem", rot=(0, 0, 45), emissive=glow)


def pickaxe(S, head=SILVER, key="pick"):
    S.box((0, -1.0, 0), (1.2, 13.0, 1.2), WOOD, key + "_handle", rot=(0, 0, -45), origin=(0, 0, 0))
    S.crescent(S.tool, (2.6, 2.6, 0), 4.6, 2.0, 1.8, head, key + "_head", start=10, end=170, segs=5)
    S.box((3.7, 3.7, 0), (1.8, 1.8, 2.0), GOLD, key + "_collar", rot=(0, 0, 45))

def hoe(S, head=SILVER, key="hoe"):
    """A hoe: the handle rising to the upper left, a flat blade bent forward at its end."""
    S.box((0, 0, 0), (1.0, 14.0, 1.0), WOOD, key + "_handle", rot=(0, 0, 45), origin=(0, 0, 0))
    S.box((-4.6, 4.6, 0), (1.6, 1.6, 1.4), head, key + "_socket", rot=(0, 0, 45))
    S.box((-3.0, 6.4, 0), (5.2, 1.0, 3.0), head, key + "_blade", rot=(0, 0, -45), origin=(-4.6, 4.6, 0), detail="sheen")

def rod(S, key="rod"):
    S.box((0, 0, 0), (0.8, 14.0, 0.8), WOOD, key + "_pole", rot=(0, 0, -35), origin=(0, 0, 0))
    S.box((3.9, 0.0, 0), (0.15, 9.0, 0.15), PAPER, key + "_line")
    S.gem(S.tool, (3.9, -4.6, 0), 1.0, RED, key + "_float", rot=(0, 0, 45), emissive=False)


def arrow(S, mat=GOLD, key="arrow", direction=1):
    """A bold arrow pointing along +x (direction 1) or -x (-1): a shaft and a chevron head."""
    d = direction
    S.box((-0.8 * d, 0, 0), (9.6, 2.6, 1.6), mat, key + "_shaft", detail="engrave")
    for sy in (1, -1):
        # each head bar runs from the tip (6.4 d, 0) back and out at 45 degrees
        S.box((d * (6.4 - 2.3), sy * 2.3, 0), (7.0, 2.6, 1.8), mat, key + "_head", rot=(0, 0, -sy * d * 45),
              name=f"{key}_head_{sy:+d}")
    S.gem(S.tool, (d * 6.0, 0, 0), 1.6, GLOW, key + "_tip", rot=(0, 0, 45))


def cross(S, mat=RED, key="cross"):
    for a in (45, -45):
        S.box((0, 0, 0), (12.0, 3.0, 1.6), mat, key, rot=(0, 0, a), detail="engrave", name=f"{key}_{a:+d}")
    S.disc(S.tool, (0, 0, -0.4), 3.6, 0.8, GOLD, key + "_seal", steps=2)


def bell(S, mat=BRONZE, key="bell", muted=False):
    S.box((0, 6.0, 0), (2.4, 1.2, 1.0), mat, key + "_loop")
    S.cone_plates(S.tool, (0, 5.4, 0), 4.6, 62, 8, 0.6, mat, key + "_body", detail="engrave")
    S.disc(S.tool, (0, -3.4, 0), 4.8, 1.0, mat, key + "_lip", steps=3, facing="y")
    S.gem(S.tool, (0, -4.6, 0), 1.4, GOLD, key + "_clapper", emissive=False)
    if muted:
        cross(Sub(S.t, S.p((3.8, 3.8, 3.0)), 0.4 * S.s), key=key + "_mute")


def lotus_flower(S, mat=None, key="lotus"):
    petal = mat or M("p_petal", "FFF2F8", "FFD6EA", "F7B2D4", "E08AB8", "A85E88")
    S.disc(S.tool, (0, -4.6, 0), 6.4, 0.6, LEAFG, key + "_pad", steps=3, facing="y")
    S.lotus(S.tool, (0, -4.2, 0), 8, 5.4, 2.8, 58, petal, key + "_outer", radius=1.2)
    S.lotus(S.tool, (0, -3.8, 0), 6, 4.4, 2.2, 30, petal, key + "_inner", radius=0.5, yaw0=30)
    S.gem(S.tool, (0, -1.6, 0), 1.6, GLOW, key + "_heart", rot=(45, 45, 0))


def generator(S, body=JADE, ornament=GOLD, key="gen"):
    S.box((0, -1.0, 0), (10.0, 10.0, 10.0), body, key + "_body", detail="engrave")
    for k, (x, z) in enumerate(((-5.0, -5.0), (5.0, -5.0), (-5.0, 5.0), (5.0, 5.0))):
        S.box((x, -1.0, z), (1.4, 10.8, 1.4), GOLD, key + "_pillar", name=f"{key}_pillar_{k}")
    S.box((0, 4.4, 0), (9.0, 0.8, 9.0), GOLD, key + "_top")
    S.gem(S.tool, (0, 6.6, 0), 3.0, ornament, key + "_orb", rot=(35, 45, 0))


def fish(S, col=None, key="fish"):
    c = col or tone("p_koi", "F27A4E")
    S.box((0, 0, 0), (11.0, 4.6, 3.0), c, key + "_body", detail="scales")
    S.box((6.0, -0.4, 0), (2.4, 3.6, 2.6), c, key + "_head")
    for sy in (1, -1):
        S.box((-7.0, sy * 1.6, 0), (3.6, 1.4, 0.5), c, key + "_tail", rot=(0, 0, sy * 35), origin=(-5.4, 0, 0),
              name=f"{key}_tail_{sy:+d}")
    S.box((0, 3.0, 0), (5.0, 1.6, 0.5), c, key + "_fin", rot=(0, 0, -12))
    S.box((6.6, 0.4, 1.35), (0.8, 0.8, 0.3), INK, key + "_eye")
    S.box((6.6, 0.4, -1.35), (0.8, 0.8, 0.3), INK, key + "_eye_l")


def paw(S, mat=None, key="paw"):
    """A paw print on a jade medallion."""
    pad = mat or M("p_pawpad", "FFE6EE", "F8C4D4", "EE9AB4", "C8708E", "8A4A60")
    S.disc(S.tool, (0, 0, -0.6), 6.8, 1.0, JADE, key + "_medal", steps=3, detail="engrave")
    S.disc(S.tool, (0, 0, -0.6), 7.2, 0.8, GOLD, key + "_rim", steps=3)
    S.disc(S.tool, (0, -1.8, 0.4), 2.6, 1.2, pad, key + "_pad", steps=3)
    for k, (x, y) in enumerate(((-3.0, 1.4), (-1.1, 3.4), (1.1, 3.4), (3.0, 1.4))):
        S.disc(S.tool, (x, y, 0.4), 1.1, 1.2, pad, key + "_toe", steps=2, name=f"{key}_toe_{k}")

def banner(S, cloth=RED, key="banner"):
    S.box((0, 0, 0), (0.8, 15.0, 0.8), WOOD, key + "_pole")
    S.box((0, 6.6, 0), (8.0, 0.8, 0.8), GOLD, key + "_bar")
    S.box((0, 1.4, 0), (7.0, 9.6, 0.3), cloth, key + "_cloth", detail="fringe")
    S.box((0, 2.2, 0.25), (3.6, 3.6, 0.1), GOLD, key + "_emblem", rot=(0, 0, 45))


def podium(S, key="podium"):
    for k, (x, h, m) in enumerate(((0, 6.0, GOLD), (-4.0, 4.0, SILVER), (4.0, 3.0, BRONZE))):
        S.box((x, -6.0 + h / 2, 0), (3.8, h, 4.0), m, key + "_step", detail="engrave", name=f"{key}_step_{k}")
    S.gem(S.tool, (0, 1.6, 0), 1.8, GLOW, key + "_star", rot=(0, 0, 45))


def anvil(S, key="anvil"):
    iron = M("p_iron", "D8DCE2", "B4BAC4", "8E96A2", "68707C", "424852")
    S.box((0, -5.4, 0), (7.0, 2.0, 5.0), iron, key + "_foot")
    S.box((0, -3.2, 0), (3.4, 3.0, 3.0), iron, key + "_waist")
    S.box((0, -0.6, 0), (11.0, 2.6, 4.4), iron, key + "_face", detail="sheen")
    S.box((6.2, -0.4, 0), (2.4, 1.6, 2.4), iron, key + "_horn", rot=(0, 0, -15), origin=(5.4, -0.4, 0))


def scales(S, key="scales"):
    S.box((0, -1.0, 0), (0.8, 11.0, 0.8), GOLD, key + "_post")
    S.box((0, -6.4, 0), (5.0, 1.0, 3.0), GOLD, key + "_base")
    S.box((0, 4.4, 0), (11.0, 0.6, 0.6), GOLD, key + "_beam")
    for sx in (1, -1):
        S.box((sx * 5.2, 1.6, 0), (0.15, 5.4, 0.15), GOLD, key + "_chain", name=f"{key}_chain_{sx:+d}")
        S.disc(S.tool, (sx * 5.2, -1.2, 0), 2.6, 0.6, GOLD, key + "_pan", steps=2, facing="y", name=f"{key}_pan_{sx:+d}")
    coin(Sub(S.t, S.p((5.2, 0.2, 0)), 0.25 * S.s), key=key + "_coin")


def coin_stack(S, face=GOLD, key="stack"):
    for k in range(4):
        S.disc(S.tool, (0.3 * (k % 2), -5.0 + 1.3 * k, 0), 4.6, 1.2, face, key + str(k % 2), steps=3, facing="y",
               detail="engrave", name=f"{key}_{k}")
    coin(Sub(S.t, S.p((2.4, 2.6, 1.6)), 0.55 * S.s), face=face, key=key + "_top")


def flame(S, mat=None, key="flame"):
    """A spirit flame: a teardrop silhouette (a round base and a diamond tip) with a bright core in front."""
    outer = mat or G("p_flame_out", "FFD8A0", "FFA860", "F27A2E", "C8501A", "86300C")
    core = G("p_flame_core", "FFFFFF", "FFFBE0", "FFF0A0", "FFD860", "E8A830")
    S.disc(S.tool, (0, -2.0, 0), 4.6, 3.0, outer, key + "_base", steps=3, emissive=True)
    S.box((0, 1.6, 0), (6.4, 6.4, 2.8), outer, key + "_tip", rot=(0, 0, 45), emissive=True)
    S.disc(S.tool, (0, -2.2, 1.0), 2.8, 2.0, core, key + "_core", steps=3, emissive=True)
    S.box((0, 0.6, 1.0), (3.8, 3.8, 1.8), core, key + "_core_tip", rot=(0, 0, 45), emissive=True)
    for sx in (1, -1):
        S.box((sx * 4.6, -0.6, -0.4), (2.4, 2.4, 1.6), outer, key + "_lick", rot=(0, 0, 45), emissive=True,
              name=f"{key}_lick_{sx:+d}")
    S.disc(S.tool, (0, -6.2, 0), 4.6, 1.2, BRONZE, key + "_bowl", steps=3, facing="y", detail="engrave")

def star(S, mat=None, key="star"):
    m = mat or G("p_star", "FFFFFF", "FFF6CC", "FFE27A", "F2BE3C", "B8861E")
    for k in range(5):
        S.box((0, 3.4, 0), (2.8, 6.6, 1.8), m, key + "_ray", rot=(0, 0, 72 * k), origin=(0, 0, 0), emissive=True,
              name=f"{key}_ray_{k}")
        S.gem(S.tool, (-6.4 * math.sin(math.radians(72 * k)), 6.4 * math.cos(math.radians(72 * k)), 0), 1.4, m,
              key + "_tip", rot=(0, 0, 45 + 72 * k), name=f"{key}_tip_{k}")
    S.disc(S.tool, (0, 0, 0.4), 2.8, 2.4, GOLD, key + "_core", steps=3)
    S.gem(S.tool, (0, 0, 1.4), 2.0, M("p_star_gem", "FFF0F0", "FFB8B8", "F27272", "C84040", "8A2020"), key + "_gem")

def toggle(S, on=True, key="toggle"):
    S.box((0, 0, 0), (11.0, 5.4, 2.4), DARKWOOD, key + "_track", detail="engrave")
    knob = G("p_on", "E8FFF2", "B4F5D2", "6EE0A6", "3CB87A", "1E7A4E") if on else M("p_off", "FFD8D0", "F2A08E",
                                                                                     "D86A52", "A84A36", "6E2A1E")
    S.box((2.8 if on else -2.8, 0, 1.0), (4.2, 4.2, 1.6), knob, key + "_knob", emissive=on)
