"""The celestial jade dragon of Dragon's Descent: a rig of parts that the plugin strings along a flight path.

Parts (each bone is one item model; the plugin instances `seg_*` many times along the spline):
    head  + jaw, whisker_l/_l2, whisker_r/_r2      the head rig (keyframed jaw, procedural whiskers)
    seg_n   neck segment with the long mane          seg_a   armoured body segment with dorsal spikes
    seg_b   the smaller joint segment that nests inside its neighbours (so bends never open a gap)
    leg_l/_r + foot_l/_r                             legs with clawed feet
    tail    the tapering end with its flame fan

Every part faces +Z with +Y up; its pivot is where the plugin places it on the path.
"""
import math

import numpy as np
from PIL import Image

import paint as P
import skins as S
from kit import RigBuilder, _mat, rasterise, rot_matrix, PREVIEW
from motifs import flames, tongue
from paint import Canvas, polygon

D = 2  # texture pixels per model unit


# ---------------------------------------------------------------------- skins
def faces(default, **per_face):
    def fn(face, w, h):
        return per_face.get(face, default)(face, w, h)
    return fn


def split(top, bottom, frac=0.5):
    """Side faces: `top` skin above, `bottom` skin below (boxes that show a back ridge above and a belly below)."""
    def fn(face, w, h):
        if face == "up":
            return top(face, w, h)
        if face == "down":
            return bottom(face, w, h)
        a, b = top(face, w, h), bottom(face, w, h)
        k = int(round(h * frac))
        a[k:] = b[k:]
        return a
    return fn


def belly(r):
    """Transverse belly plates: bands across the body, on the underside and on the lower flanks."""
    across = S.plates(r, ph=6, vertical=False)
    along = S.plates(r, ph=6, vertical=True)

    def fn(face, w, h):
        return across(face, w, h) if face in ("up", "down") else along(face, w, h)
    return fn


SCALE = S.scales(S.SPIRIT, 6, 5)
SCALE_DARK = S.scales(S.SPIRIT_DEEP, 6, 5)
PLATE = S.plain(S.SPIRIT)
PLATE_DARK = S.plain(S.SPIRIT_DEEP)
BELLY = belly(S.IVORY)
CAP = S.flat(0, S.SPIRIT_DEEP)
HORN = S.ridged(S.GOLD, 3)
CLAW = S.plain(S.IVORY)
GOLD = S.plain(S.GOLD)
SOCKET = S.flat(0, S.JADE_DARK)
MOUTH = S.flat(1, S.CRIMSON)


# ---------------------------------------------------------------------- painted planes (mane, fins, fans)
MANE = P.Ramp("0B6E62", "2CC8A8", "A4FBE2", "F4FFFC", haze="0A5A4E")
FIN = P.Ramp("0A4A3A", "1C9C74", "F0A01E", "FFF2BC", haze="072E26")


def _paint(w, h, draw, ramp, haze=None):
    c = Canvas(w, h)
    draw(c, h / w)
    return c.render(ramp, haze=haze)


def mane_img(w, h, seed, n=5, lean=-0.55, width=0.24):
    """Flame locks rising from the bottom edge and streaming backwards (image left = the dragon's back)."""
    def draw(c, a):
        d = flames(c, -0.5, 0.95, -a * 1.02, 1.9 * a, n, seed, lean=lean, width=width)
        c.body(d, width * 0.85, lo=0.2, hi=1.0)
    return _paint(w, h, draw, MANE)


def fan_img(w, h, seed, n=6, spread=1.5, width=0.17, length=1.75):
    """A fan of locks from the right edge sweeping to the left (cheek frills, brows, the tail fan)."""
    def draw(c, a):
        rnd = P.Rand(seed)
        d = np.full(c.X.shape, 1e9)
        for k in range(n):
            t = (k + 0.5) / n
            ang = -math.pi / 2 + (t - 0.5) * spread
            ln = length * (0.7 + 0.3 * math.sin(math.pi * t)) * rnd.range(0.85, 1.0)
            d = np.minimum(d, tongue(c, 0.96, (t - 0.5) * a * 0.8, ln, width, lean=rnd.range(-0.2, 0.2),
                                     curl=rnd.range(-0.4, 0.4), rot=ang))
        c.body(d, width * 0.8, lo=0.2, hi=1.0)
    return _paint(w, h, draw, MANE)


def spikes_img(w, h, n=2):
    """Back-swept dorsal blades: dark jade, the leading edge lit gold."""
    def draw(c, a):
        for k in range(n):
            x0 = -0.98 + k * (1.9 / n)
            tip = (x0 + 0.04, a * (0.94 - 0.2 * (k % 2)))
            pts = [(x0 + 1.9 / n * 0.98, -a), (x0 + 0.22, -a), tip]
            d = polygon(c, pts)
            c.body(d, 0.16, lo=0.2, hi=0.56)
            c.light(P.seg(c, pts[0][0], pts[0][1], tip[0], tip[1]), 1.0, core=0.015, glow=0.085, mask=(d <= 0.02))
    return _paint(w, h, draw, FIN, haze=None)


def teeth_img(w, h):
    a = np.zeros((h, w, 4), dtype=np.uint8)
    ivory = np.array(S.IVORY, dtype=np.uint8)
    for x in range(w):
        t = x % 4
        depth = h if t in (1, 2) else h - 2
        if t == 3:
            continue
        a[0:depth, x, :3] = ivory[3] if t == 1 else ivory[2]
        a[0:depth, x, 3] = 255
        a[0, x, :3] = ivory[1]
    return Image.fromarray(a, "RGBA")


def flip_v(img):
    return img.transpose(Image.FLIP_TOP_BOTTOM)


def flip_h(img):
    return img.transpose(Image.FLIP_LEFT_RIGHT)


# ---------------------------------------------------------------------- the rig
DARK, TRIM, NOSE = S.JADE_DARK, S.GOLD, S.JADE


def set_palette(spirit=S.SPIRIT, deep=S.SPIRIT_DEEP, dark=S.JADE_DARK, trim=S.GOLD, horn=S.GOLD, nose=S.JADE,
                mane=P.Ramp("0B6E62", "2CC8A8", "A4FBE2", "F4FFFC", haze="0A5A4E"), fin=P.Ramp("0A4A3A", "1C9C74", "F0A01E", "FFF2BC", haze="072E26")):
    """Recolours the rig for the next build(): the body scales, the darker plates, the trim (whiskers, lips, bands,
    eyes), the horns, and the painted mane and fins. Called with no arguments it restores the jade dragon."""
    globals().update(SCALE=S.scales(spirit, 6, 5), SCALE_DARK=S.scales(deep, 6, 5), PLATE=S.plain(spirit), PLATE_DARK=S.plain(deep),
                     CAP=S.flat(0, deep), HORN=S.ridged(horn, 3), GOLD=S.plain(trim), SOCKET=S.flat(0, dark), DARK=dark, TRIM=trim, NOSE=nose,
                     MANE=mane, FIN=fin)


AZURE = dict(spirit=S.ramp("0E2E6A", "1A56A8", "2C84DC", "68B8F4", "C8ECFF"), deep=S.ramp("0A2250", "124088", "1E66B8", "3E96E0", "90D0F8"),
             dark=S.ramp("071A3A", "0D2E62", "154A8C", "2D74BC", "6FB4E8"), trim=S.ramp("5A6A8A", "94A4C4", "C4D4EC", "E8F2FF", "FFFFFF"),
             horn=S.ramp("5A6A8A", "94A4C4", "C4D4EC", "E8F2FF", "FFFFFF"), nose=S.ramp("0A1E48", "10347A", "1A52A8", "3482D8", "86C4F4"),
             mane=P.Ramp("0B3E8E", "2C88E8", "A4DCFF", "F4FCFF", haze="0A2E6E"), fin=P.Ramp("0A2A5A", "1C64B4", "9CE0F4", "F0FFFF", haze="07203E"))
GOLDEN = dict(spirit=S.ramp("B45A0A", "EC8E16", "FFBA34", "FFDE74", "FFF8D4"), deep=S.ramp("9A4608", "D47A12", "FFA82A", "FFD264", "FFF2C0"),
              dark=S.ramp("4A1408", "86241C", "B4442C", "D87A48", "F4B080"), trim=S.CRIMSON, horn=S.IVORY, nose=S.CRIMSON,
              mane=P.Ramp("9C1C08", "F25A18", "FFB22E", "FFF7CC", haze="6E1206"), fin=P.Ramp("A8560C", "F0A01E", "FFD95E", "FFFCE4", haze="7A3A08"))


def build(kit, name="dragon", purpose="Dragon's Descent: the celestial jade dragon"):
    rig = RigBuilder(kit, name, tex=512, density=D, purpose=purpose)
    eye = S.eye(TRIM)

    # ------------------------------------------------------------ head (the neck joint is the pivot)
    head = rig.bone("head", (0, 0, 0))
    rig.box(head, (0, 0.5, 7), (16, 13, 15), SCALE, name="skull")
    rig.box(head, (0, 5.2, 14), (12, 5, 14), PLATE, rot=(14, 0, 0), name="forehead")
    rig.box(head, (0, 7.6, 3), (10, 2.4, 9), PLATE_DARK, name="crown")
    rig.box(head, (0, -0.6, 23.5), (11, 7.6, 18), faces(split(PLATE, S.plain(DARK), 0.55)), name="snout")
    rig.box(head, (0, 3.5, 24), (4.6, 2.2, 17), PLATE_DARK, rot=(5, 0, 0), name="bridge")
    rig.box(head, (0, 1.2, 33), (13, 6.6, 5), S.plain(NOSE, edge=True), name="nose")
    rig.box(head, (0, -3.0, 34.2), (7, 2.4, 3), GOLD, name="nose_lip")
    for sx in (1, -1):
        side = "l" if sx > 0 else "r"
        rig.box(head, (sx * 8.8, -1.6, 5), (3.4, 9.5, 10), SCALE_DARK, key="cheek", name="cheek_" + side)
        rig.box(head, (sx * 4.3, 5.0, 33), (3.4, 2.2, 4.4), PLATE_DARK, key="nostril", name="nostril_" + side)
        # gold lip line along the upper jaw
        rig.box(head, (sx * 5.75, -4.1, 24), (0.9, 1.3, 19), GOLD, key="lip", name="lip_" + side)
        # eye: a dark socket under a heavy brow, the eye itself glowing
        rig.box(head, (sx * 8.05, 3.6, 13.5), (0.5, 5, 7.5), SOCKET, key="socket", name="socket_" + side)
        rig.box(head, (sx * 8.35, 3.7, 14), (0.5, 3.2, 5), eye, key="eye", emissive=True, name="eye_" + side)
        rig.box(head, (sx * 6.8, 6.9, 14.5), (5, 2.4, 10), PLATE_DARK, rot=(-12, 0, sx * -8), key="brow",
                name="brow_" + side)
        rig.plane(head, (sx * 9.3, 9.5, 7), (17, 9), fan_img(34, 18, 17, n=3, spread=0.7, width=0.2, length=1.8), axis="x",
                  rot=(0, sx * -14, 10), origin=(sx * 9.3, 6, 15), key="brow_hair", name="brow_hair_" + side)
        rig.box(head, (sx * 10, 4.5, -1), (1.2, 4.5, 7), PLATE, rot=(0, sx * -32, 0), origin=(sx * 8.5, 4.5, 2),
                key="ear", name="ear_" + side)
        # antlers: one connected beam sweeping up and back, with two tines
        p0, p1, p2, p3 = (sx * 4.6, 7.5, 5), (sx * 7.2, 14.5, -3.5), (sx * 9.4, 19, -13), (sx * 9.8, 24.5, -20.5)
        rig.rod(head, p0, p1, 3.0, HORN, key="antler_0", name="antler_0_" + side, overlap=1)
        rig.rod(head, p1, p2, 2.5, HORN, key="antler_1", name="antler_1_" + side, overlap=1)
        rig.rod(head, p2, p3, 1.8, HORN, key="antler_2", name="antler_2_" + side, overlap=0.6)
        rig.rod(head, p1, (sx * 5.6, 22.5, -5.5), 1.8, HORN, key="tine_a", name="tine_a_" + side)
        rig.rod(head, p2, (sx * 13.5, 25, -12), 1.5, HORN, key="tine_b", name="tine_b_" + side)
        # upper fangs and tooth rows
        rig.box(head, (sx * 4.4, -6.4, 30), (1.6, 4.4, 1.6), CLAW, key="fang", name="fang_" + side)
        rig.plane(head, (sx * 5.2, -5.6, 22), (12, 2.5), teeth_img(24, 5), axis="x", key="teeth", emissive=False,
                  name="teeth_" + side)
        # cheek frill: a fan of spirit hair behind the jaw
        rig.plane(head, (sx * 10.8, -0.5, -4), (19, 16), fan_img(38, 32, 5), axis="x", rot=(0, sx * -18, 0),
                  origin=(sx * 10.8, -0.5, 5.5), key="frill", name="frill_" + side)
    rig.plane(head, (0, 14, -3), (22, 12), mane_img(44, 24, 11, n=5), axis="x", key="head_mane", name="mane")
    rig.box(head, (0, -3.4, 5), (9, 3, 6), S.glow(S.EMBER), emissive=True, name="throat")

    jaw = rig.bone("jaw", (0, -4.5, 2), head)
    rig.box(jaw, (0, -7.4, 13), (9.6, 3.0, 22), split(PLATE_DARK, BELLY, 0.4), name="jaw")
    rig.box(jaw, (0, -7.2, 26.3), (8.4, 2.6, 6), PLATE_DARK, rot=(-14, 0, 0), origin=(0, -7.2, 23.5), name="chin")
    rig.box(jaw, (0, -5.6, 14), (4.4, 0.8, 19), MOUTH, name="tongue")
    for sx in (1, -1):
        side = "l" if sx > 0 else "r"
        rig.box(jaw, (sx * 3.6, -4.2, 27.2), (1.4, 3.4, 1.4), CLAW, key="fang_low", name="fang_low_" + side)
        rig.plane(jaw, (sx * 4.4, -4.9, 16), (12, 2.5), flip_v(teeth_img(24, 5)), axis="x", key="teeth_low",
                  emissive=False, name="teeth_low_" + side)
    rig.plane(jaw, (0, -12.5, 14), (15, 8), flip_v(mane_img(30, 16, 23, n=4, lean=-0.5, width=0.22)), axis="x", key="beard",
              name="beard")

    for sx in (1, -1):
        side = "l" if sx > 0 else "r"
        w1 = rig.bone("whisker_" + side, (sx * 6.5, 0, 32), head, tier="REDUCED")
        rig.box(w1, (sx * 13.5, 0, 32), (14, 1.5, 1.5), S.plain(TRIM, edge=False), key="whisker", emissive=True,
                name="whisker")
        w2 = rig.bone("whisker_" + side + "2", (sx * 20.5, 0, 32), w1, tier="REDUCED")
        rig.box(w2, (sx * 27.5, 0, 32), (14, 1.0, 1.0), S.plain(TRIM, edge=False), key="whisker2", emissive=True,
                name="whisker_tip")
        rig.box(w2, (sx * 35, 0, 32), (2, 2, 2), S.glow(TRIM), key="whisker_bead", emissive=True, name="whisker_bead")

    # ------------------------------------------------------------ body segments
    def segment(name, z, length, grow, crest, tier="MINIMAL"):
        b = rig.bone(name, (0, 0, z), tier=tier)
        rig.box(b, (0, 0, z), (15 + grow, 9 + grow, length), faces(SCALE, north=CAP, south=CAP), key=name + "_a",
                name="flank")
        rig.box(b, (0, 0, z), (10 + grow, 14 + grow, length), faces(split(SCALE_DARK, BELLY, 0.5), north=CAP, south=CAP),
                key=name + "_b", name="spine_belly")
        if crest is not None:
            img, hh = crest
            rig.plane(b, (0, (14 + grow) / 2 + hh / 2 - 0.6, z), (img.size[0] / D, hh), img, axis="x", key=name + "_crest",
                      name="crest")
        return b

    segment("seg_n", -22, 14, 0, (mane_img(34, 26, 31, n=4), 13))
    segment("seg_a", -40, 14, 0, (spikes_img(28, 18), 9))
    seg_b = segment("seg_b", -56, 14, -1.6, None)
    for sx in (1, -1):
        # a band of spirit light around each joint
        rig.box(seg_b, (sx * 6.75, 0, -56), (0.4, 6.6, 1.4), S.plain(TRIM, edge=False), key="band", emissive=True, name="band")

    # ------------------------------------------------------------ legs
    for sx in (1, -1):
        side = "l" if sx > 0 else "r"
        hip = (sx * 6.5, -2, -40)
        knee = (sx * 11.5, -10.5, -45)
        ankle = (sx * 11.5, -18.5, -40.5)
        leg = rig.bone("leg_" + side, hip, tier="REDUCED")
        rig.box(leg, (sx * 7.6, -2.5, -40.5), (4, 7, 7.5), SCALE, key="shoulder", name="shoulder")
        rig.rod(leg, hip, knee, (4.6, 5.6), SCALE, key="thigh", name="thigh", overlap=1.5)
        rig.rod(leg, knee, ankle, (3.4, 3.6), SCALE_DARK, key="shin", name="shin", overlap=1.2)
        rig.plane(leg, (sx * 13.6, -8.5, -49), (11, 9), fan_img(22, 18, 41, n=4, width=0.2), axis="x", key="tuft",
                  name="tuft")
        foot = rig.bone("foot_" + side, ankle, leg, tier="REDUCED")
        rig.box(foot, (ankle[0], ankle[1] - 0.6, ankle[2] + 0.6), (5.6, 2.6, 5.4), PLATE_DARK, key="palm", name="palm")
        for k, dx in enumerate((-2.0, 0, 2.0)):
            cb = (ankle[0] + dx, ankle[1] - 0.6, ankle[2] + 2.6)
            rig.rod(foot, cb, (cb[0] + dx * 0.5, cb[1] - 2.6, cb[2] + 5.2), (1.3, 1.7), CLAW, key="claw", name=f"claw_{k}")
        cb = (ankle[0], ankle[1] - 0.4, ankle[2] - 1.6)
        rig.rod(foot, cb, (cb[0], cb[1] - 2.4, cb[2] - 4), (1.3, 1.7), CLAW, key="claw_back", name="claw_back")

    # ------------------------------------------------------------ tail
    tail = rig.bone("tail", (0, 0, -70))
    rig.box(tail, (0, 0, -77), (8, 8, 15), faces(split(SCALE, BELLY, 0.62), north=CAP, south=CAP), name="tail_root")
    rig.box(tail, (0, 0, -89), (5, 5, 12), faces(split(SCALE_DARK, BELLY, 0.62), north=CAP), name="tail_tip")
    fan = fan_img(56, 48, 61, n=7, spread=1.7, width=0.15)
    rig.plane(tail, (0, 0, -104), (28, 24), fan, axis="x", key="tail_fan", name="fan_v")
    rig.plane(tail, (0, 0, -104), (24, 28), fan.transpose(Image.ROTATE_270), axis="y", key="tail_fan_h", name="fan_h")

    # ------------------------------------------------------------ clips (the plugin blends these on the head rig)
    rig.clip("idle", 40, {
        "jaw": {"rx": [[0, 4], [20, 9, "IN_OUT_SINE"], [40, 4, "IN_OUT_SINE"]]},
    }, loop=True)
    rig.clip("roar", 30, {
        "jaw": {"rx": [[0, 4], [5, -4, "OUT_QUAD"], [10, 38, "OUT_BACK"], [22, 34, "IN_OUT_SINE"], [30, 6, "IN_OUT_CUBIC"]]},
        "head": {"rx": [[0, 0], [5, 10, "OUT_QUAD"], [10, -22, "OUT_BACK"], [22, -18, "IN_OUT_SINE"], [30, 0, "IN_OUT_CUBIC"]]},
    })
    rig.clip("bite", 8, {
        "jaw": {"rx": [[0, 30], [3, 44, "OUT_QUAD"], [8, 0, "IN_CUBIC"]]},
    })
    rig.finish(placeholder="DRAGON_HEAD")
    return rig


# ---------------------------------------------------------------------- preview: the dragon strung along a curve
def frame(pos, fwd, up=(0, 1, 0), roll=0.0, scale=1.0):
    """A 4x4 placing a part at pos, facing fwd (the same convention the plugin uses: +Z forward, +Y up)."""
    f = np.array(fwd, dtype=float)
    f /= np.linalg.norm(f)
    u = np.array(up, dtype=float)
    x = np.cross(u, f)
    if np.linalg.norm(x) < 1e-6:
        x = np.array([1.0, 0, 0])
    x /= np.linalg.norm(x)
    y = np.cross(f, x)
    rot = np.stack([x, y, f], axis=1) @ rot_matrix((0, 0, math.degrees(roll)))
    return _mat(rot, np.array(pos, dtype=float), scale)


def assemble(rig, curve, n=20, spacing=12.0, jaw=8.0, phase=0.0):
    """Quads of a whole dragon along curve(d) -> (pos, tangent), d in model units from the head."""
    quads = []
    pos, tan = curve(0.0)
    rig.part_quads(rig.by_name("head"), frame(pos, tan, scale=1.2), {"jaw": (jaw, 0, 0),
                   "whisker_l": (0, 50, 10), "whisker_l2": (0, 30, 0), "whisker_r": (0, -50, -10), "whisker_r2": (0, -30, 0)},
                   quads)
    d = 3.0
    for i in range(n):
        t = i / (n - 1)
        scale = 0.82 + 0.26 * math.sin(math.pi * min(1.0, t * 1.6) * 0.5) if t < 0.62 else 1.08 * (1 - (t - 0.62) / 0.38) ** 0.9 + 0.26
        name = "seg_n" if i < 5 and i % 2 == 0 else "seg_b" if i % 2 else "seg_a"
        d += spacing * scale
        pos, tan = curve(d)
        m = frame(pos, tan, scale=scale)
        rig.part_quads(rig.by_name(name), m, None, quads)
        if i in (4, 12):
            for side in ("l", "r"):
                leg = rig.by_name("leg_" + side)
                off = np.array(leg.pivot) - np.array([0, 0, -40])
                rig.part_quads(leg, m @ _mat(None, off), {"leg_" + side: (20 * math.sin(phase + i), 0, 0)}, quads)
    d += spacing * 0.3
    pos, tan = curve(d)
    rig.part_quads(rig.by_name("tail"), frame(pos, tan, scale=0.62), None, quads)
    return quads


def previews(rig):
    def s_curve(d):
        # a lazy S through the air, the head slightly raised
        def p(dd):
            z = -dd
            return np.array([40 * math.sin(dd / 62.0), 22 * math.cos(dd / 48.0) - 6, z])
        a, b = p(d), p(d + 0.5)
        return a, a - b

    def coil(d):
        def p(dd):
            ang = dd / 60.0
            return np.array([70 * math.sin(ang), -dd * 0.32, 70 * math.cos(ang) - 70])
        a, b = p(d), p(d + 0.5)
        return a, a - b

    for name, curve, yaw, pitch in (("dragon_side", s_curve, 62, 14), ("dragon_front", s_curve, 18, 10),
                                    ("dragon_coil", coil, 30, 28)):
        rasterise(assemble(rig, curve), rig.image, yaw, pitch, (1400, 800)).save(PREVIEW / f"{name}.png")
    head = rig.by_name("head")
    for name, yaw, pitch, jaw in (("dragon_head_side", 90, 5, 6), ("dragon_head_34", 35, 15, 30), ("dragon_head_front", 0, 8, 30)):
        q = rig.part_quads(head, np.eye(4), {"jaw": (jaw, 0, 0), "whisker_l": (0, 40, 8), "whisker_l2": (0, 30, 0),
                                             "whisker_r": (0, -40, -8), "whisker_r2": (0, -30, 0)})
        rasterise(q, rig.image, yaw, pitch, (900, 700)).save(PREVIEW / f"{name}.png")
