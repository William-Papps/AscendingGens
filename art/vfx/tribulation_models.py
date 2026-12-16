"""Heavenly Tribulation: the solid things of the breakthroughs (lotus petals, cranes, earth pillars, the great seal) and
the storm dragon's colours.

    py art/vfx/tribulation_models.py         renders previews into build/vfx-preview/trib (nothing is registered)
"""
import math

import numpy as np
from PIL import Image

import light as L
import paint as P
import skins as S
from kit import NS, PACK, PREVIEW, RigBuilder, put_image
from light import GOLD_FIRE, Field
from tribulation import down, seal_print, stamp

# ====================================================================== Qi Awakening: lotus petals and spirit cranes


def petal_texture():
    """One lotus petal, root at the bottom: jade at the root, white at the belly, a warm lip, fine veins. It is light,
    not a leaf: you can see through it."""
    c = Field(48, 96)
    h = c.h / c.w
    y = (c.Y / h + 1) / 2
    yy = np.clip(y, 0, 1)
    w = 0.22 * (1 - yy) ** 2 + 2.05 * yy ** 0.8 * (1 - yy) ** 0.85 * (1 - 0.18 * yy)
    w = np.clip(w / w.max() * 0.97, 0, 1)
    x = np.abs(c.X) / np.maximum(w, 1e-3)
    inside = x <= 1
    vein = np.zeros(x.shape)
    for k in (0.0, 0.3, 0.58, 0.82):
        vein = np.maximum(vein, np.clip(1 - np.abs(x - k) / (0.05 + 0.02 * k), 0, 1) * (0.8 if k == 0 else 0.5))
    vein *= np.clip(1.1 - y, 0, 1)
    Y, X = down(c, y), down(c, np.clip(x, 0, 1))
    stops = [(0.0, "1FA77E"), (0.25, "46D6A6"), (0.55, "A8F8DC"), (0.82, "F2FFF8"), (1.0, "FFE9C8")]
    rgb = np.stack([np.interp(Y + X * 0.10 - 0.04, [s[0] for s in stops], [L.hexc(s[1])[i] for s in stops]) for i in range(3)], axis=-1)
    ve = down(c, np.where(inside, vein, 0))[..., None]
    rgb = rgb * (1 - 0.45 * ve) + L.hexc("22B48C") * 0.45 * ve
    edge = down(c, np.where(inside, np.clip((x - 0.86) / 0.14, 0, 1), 0))[..., None]
    rgb = rgb * (1 - edge) + 1.0 * edge
    return L.encode(rgb, down(c, inside) * (0.74 + 0.26 * edge[..., 0]))


class _Layers:
    """Soft-edged solid shapes painted over one another."""

    def __init__(self, c):
        self.c, self.rgb, self.a = c, np.zeros((c.h, c.w, 3)), np.zeros((c.h, c.w))

    def lay(self, dist, col, gain=1.0):
        cov = down(self.c, dist <= 0) * gain
        self.rgb = self.rgb * (1 - cov[..., None]) + col * cov[..., None]
        self.a = np.maximum(self.a, cov)


SNOW = np.array([0.95, 1.0, 0.99])


def wing(w, h, n, inner):
    """Half a crane's wing from above, the root on the left, the leading edge on top. The inner half is all white; the
    outer half fans into long primaries with dark jade tips."""
    c = Field(w, h)
    a = h / w
    q = _Layers(c)
    for k in range(n):
        t = k / (n - 1)
        if inner:
            x0, y0 = -0.92 + 1.84 * t, a * 0.62
            x1, y1 = x0 + 0.05 + 0.10 * t, -a * (0.55 + 0.35 * t)
            wa, wb = 0.19, 0.15
        else:
            x0, y0 = -0.95 + 1.0 * t, a * (0.66 - 0.04 * t)
            ang = math.radians(-84 + 72 * t ** 1.15)
            ln = a * 1.45 + (1.0 - a * 0.35) * t ** 1.4
            x1, y1 = min(0.95, x0 + math.cos(ang) * ln), max(-a * 0.95, y0 + math.sin(ang) * ln)
            wa, wb = 0.125, 0.075
        d = P.taper(c, x0, y0, x1, y1, wa, wb)
        along = np.clip(((c.X - x0) * (x1 - x0) + (c.Y - y0) * (y1 - y0)) / max(1e-6, (x1 - x0) ** 2 + (y1 - y0) ** 2), 0, 1)
        tone = (0.86 + 0.14 * down(c, np.clip(-d / 0.07, 0, 1)))[..., None]
        col = SNOW * tone
        if not inner:
            tip = down(c, np.clip((along - 0.60) / 0.12, 0, 1))[..., None]
            col = col * (1 - tip) + L.hexc("0C5A56") * tip
        line = down(c, np.abs(d) < 0.014)[..., None]
        col = col * (1 - line * 0.4) + L.hexc("5CCFB2") * line * 0.4
        q.lay(d, col)
    q.lay(P.seg(c, -0.97, a * 0.70, 0.97 if inner else 0.35, a * (0.70 if inner else 0.62), 0.11), SNOW)
    return L.encode(q.rgb, q.a * 0.93)


def crane_body():
    """The side of a flying crane, beak to the right: stretched neck, red crown, trailing legs."""
    c = Field(128, 32)
    q = _Layers(c)
    teal = L.hexc("125E58")
    body = np.hypot((c.X + 0.10) / 0.34, c.Y / 0.115) - 1
    q.lay(np.minimum(P.seg(c, -0.40, -0.03, -0.96, -0.045, 0.011), P.seg(c, -0.40, -0.05, -0.93, -0.085, 0.011)), L.hexc("1C6E66"))
    q.lay(P.taper(c, -0.36, 0.0, -0.56, -0.015, 0.085, 0.03), teal)
    q.lay(body, SNOW * 0.94)
    q.lay(np.maximum(body, c.Y + 0.03), L.hexc("B6EBDD"))
    q.lay(P.polyline(c, [(0.12, 0.02), (0.36, 0.055), (0.58, 0.03), (0.74, 0.05)], 0.034), SNOW)
    q.lay(P.polyline(c, [(0.50, 0.02), (0.64, 0.028)], 0.02), teal)
    q.lay(np.hypot((c.X - 0.76) / 0.058, (c.Y - 0.055) / 0.044) - 1, SNOW)
    q.lay(np.hypot((c.X - 0.765) / 0.036, (c.Y - 0.083) / 0.02) - 1, L.hexc("F0443C"))
    q.lay(P.taper(c, 0.80, 0.05, 0.97, 0.03, 0.02, 0.004), L.hexc("2A8A7C"))
    return L.encode(q.rgb, q.a * 0.95)


def petal(kit):
    """A lotus petal as a curved leaf of six strips, root at the origin, pointing up, cupped towards +Z."""
    img = petal_texture()
    el, n = [], 6
    y, z, ln = 8.0, 8.0, 24.0 / n
    bend = [26, 15, 5, -6, -16, -26]           # degrees from upright, root to lip: it bellies out, then curls in
    for k in range(n):
        v1, v0 = 16 - 16 * k / n, 16 - 16 * (k + 1) / n

        def face(flip):
            u0, u1 = (16, 0) if flip else (0, 16)
            return {"uv": [u0, round(v0, 3), u1, round(v1, 3)], "texture": "#t", "tintindex": 0}
        o = [8, round(y, 4), round(z, 4)]
        el.append({"from": [2, o[1], o[2]], "to": [14, round(y + ln, 4), o[2]], "faces": {"south": face(False), "north": face(True)},
                   "shade": False, "light_emission": 15, "rotation": {"x": bend[k], "y": 0, "z": 0, "origin": o}})
        y += ln * math.cos(math.radians(bend[k]))
        z += ln * math.sin(math.radians(bend[k]))
    kit._light_model("trib/petal", el, img)
    kit.register("trib/petal", "Qi Awakening: one petal of the great lotus",
                 "light model, 6 bent strips, 1.5 blocks long and 0.75 wide, root at the origin, tint = opacity", "PINK_PETALS")
    kit.sheet.append(("trib/petal", img))


def crane(kit):
    """The spirit crane's parts: body (beak +Z), inner and outer wing (+X side; the other side is the same part turned
    over)."""
    def plane(path, img, frm, to, faces, purpose, spec):
        kit._light_model(path, [{"from": frm, "to": to, "faces": faces, "shade": False, "light_emission": 15}], img)
        kit.register(path, purpose, spec, "FEATHER")
        kit.sheet.append((path, img))

    def f(*uv):
        return {"uv": list(uv), "texture": "#t", "tintindex": 0}
    plane("trib/crane_body", crane_body(), [8, 4, -8], [8, 12, 24], {"west": f(0, 0, 16, 16), "east": f(16, 0, 0, 16)},
          "Spirit crane: body", "light plane along Z (beak +Z), 2 blocks long, tint = opacity")
    for name, img, w, d in (("wing_in", wing(56, 48, 7, True), 14, 12), ("wing_out", wing(80, 56, 9, False), 20, 14)):
        # lying flat: hinge at the origin, +X outwards, the leading edge (image top) towards +Z
        plane(f"trib/crane_{name}", img, [8, 8, round(8 - d * 0.72, 3)], [8 + w, 8, round(8 + d * 0.28, 3)],
              {"up": f(0, 16, 16, 0), "down": f(0, 0, 16, 16)},
              f"Spirit crane: {'inner' if name == 'wing_in' else 'outer'} wing",
              f"light plane, hinge at the origin, {w / 16:.3f} blocks along +X, leading edge +Z, tint = opacity")


# ====================================================================== Foundation: pillars and the great seal
SLATE = S.ramp("1C2E34", "31494E", "4D6A6B", "789692", "B8D2C6")
JADE_STONE = S.ramp("0C4A3C", "167A5E", "25A67E", "62DDAE", "C6FFE6")
JADE_DEEP = S.ramp("0A3A34", "126656", "1B8E6C", "43C896", "A8F4D2")


def carved(r, panel=0):
    """Stone or jade: broad worn facets, a lit edge on top and one side, optionally a recessed panel."""
    base = S.plain(r)

    def fn(face, w, h):
        a = base(face, w, h)
        ys, xs = np.mgrid[0:h, 0:w]
        n = P.fbm(xs / 7.0 + w, ys / 11.0 + 3, 33, 2)
        mid = 3 if face == "up" else 1 if face == "down" else 2
        idx = np.where(n > 0.66, mid + 1, np.where(n < 0.34, mid - 1, mid))
        idx[:, 0], idx[:, -1] = min(4, mid + 1), max(0, mid - 1)
        idx[0, :] = 4
        idx[-1, :] = max(0, mid - 2)
        a[..., :3] = np.array(r, dtype=np.uint8)[idx]
        if panel and face not in ("up", "down") and w > 10 and h > 14:
            m = panel
            inner = (xs >= m) & (xs < w - m) & (ys >= m) & (ys < h - m)
            a[inner, :3] = np.array([int(v * 0.8) for v in r[0]], dtype=np.uint8)
            a[inner & ((xs == m) | (ys == m)), :3] = np.array([int(v * 0.5) for v in r[0]], dtype=np.uint8)
            a[inner & ((xs == w - m - 1) | (ys == h - m - 1)), :3] = np.array(r[3], dtype=np.uint8)
        return a
    return fn


def fret(r):
    """A band of square spirals (the thunder pattern of ritual bronze)."""
    motif = ["#########.", "........#.", ".######.#.", ".#....#.#.", ".#.##.#.#.", ".#.#..#.#.", ".#.####.#.", ".#......#.", ".########.", ".........."]

    def fn(face, w, h):
        a = carved(r)(face, w, h)
        if min(w, h) < 12:
            return a
        pad = (h - 10) // 2
        x0 = (w % 10) // 2
        for y in range(10):
            for x in range(x0, w - x0 - (w - 2 * x0) % 10):
                col = r[4] if motif[y][(x - x0) % 10] == "#" else r[0]
                a[pad + y, x, :3] = col
        return a
    return fn


def glyph_strip(names, w, h, heat):
    """A column of characters as light, for a pillar's panel."""
    c = Field(w, h)
    a, n = h / w, len(names)
    for k, g in enumerate(names):
        stamp(c, g, 0, a - (2 * k + 1) * a / n, min(1.75, 2 * a / n * 0.92), 0, 1.0)
    c.bloom(3, 0.7)
    return c.ramp(heat)


def pillar(kit):
    """An earth pillar, 9.5 blocks tall at scale 1, standing on its origin: slate shaft in a jade foot and capital, a
    panel with inscriptions on each side (bone `script`: light, shown when the pillar wakes)."""
    rig = RigBuilder(kit, "trib_pillar", tex=512, density=1.0, purpose="Foundation breakthrough: earth pillar")
    b = rig.bone("body", (0, 0, 0))
    jade, gold = carved(JADE_STONE), carved(S.GOLD)
    rig.box(b, (0, 4, 0), (34, 8, 34), jade, name="plinth")
    rig.box(b, (0, 10, 0), (29, 4, 29), gold, name="foot_band")
    rig.box(b, (0, 66, 0), (23, 108, 23), carved(SLATE, panel=4), name="shaft")
    rig.box(b, (0, 18, 0), (26, 8, 26), fret(JADE_DEEP), key="ring", name="ring_low")
    rig.box(b, (0, 115, 0), (26, 8, 26), fret(JADE_DEEP), key="ring", name="ring_high")
    rig.box(b, (0, 122, 0), (30, 6, 30), gold, name="cap_band")
    rig.box(b, (0, 129, 0), (36, 8, 36), jade, name="capital")
    rig.box(b, (0, 137, 0), (22, 8, 22), carved(JADE_DEEP), name="finial_base")
    rig.box(b, (0, 146, 0), (12, 12, 12), S.glow(JADE_STONE), rot=(0, 45, 0), emissive=True, name="finial")
    s = rig.bone("script", (0, 0, 0))
    strip = glyph_strip(("ji", "tian", "ling", "shen", "xian"), 48, 264, GOLD_FIRE)
    for k in range(4):
        rig.plane(s, (0, 66, 11.8), (15, 82), strip, axis="z", rot=(0, 90 * k, 0), origin=(0, 66, 0), key="strip", name=f"script_{k}")
    rig.finish(placeholder="POLISHED_DEEPSLATE", fade=False)
    return rig


def great_seal(kit):
    """The seal of heaven: a block of imperial jade 6 blocks wide with one corner mended in gold, a horned beast
    crouched on top for a handle, the character for foundation burning on its underside. Pivot: the middle of its foot."""
    rig = RigBuilder(kit, "trib_seal", tex=1024, density=1.0, purpose="Foundation breakthrough: the great seal of heaven")
    b = rig.bone("body", (0, 0, 0))
    jade, deep, gold = carved(JADE_STONE), carved(JADE_DEEP), carved(S.GOLD)
    rig.box(b, (0, 19, 0), (96, 34, 96), jade, name="block")
    rig.box(b, (0, 2, 0), (88, 4, 88), deep, name="foot")
    rig.box(b, (0, 36.5, 0), (99, 3, 99), gold, name="band")
    rig.box(b, (0, 41, 0), (84, 8, 84), fret(JADE_DEEP), name="step_1")
    rig.box(b, (0, 48, 0), (66, 6, 66), jade, name="step_2")
    rig.box(b, (42.4, 12, 42.4), (13, 21, 13), gold, name="mended_corner")
    for sx in (1, -1):
        rig.box(b, (0, 20, sx * 48.4), (70, 20, 1), fret(JADE_DEEP), key="panel_z", name="panel")
        rig.box(b, (sx * 48.4, 20, 0), (1, 20, 70), fret(JADE_DEEP), key="panel_x", name="panel")
    k = rig.bone("beast", (0, 51, 0))
    hide = S.scales(JADE_STONE, 6, 5)

    def rod(p0, p1, t, skin, key, name):
        rig.rod(k, p0, p1, t, skin, key=key, name=name, overlap=2)
    rig.box(k, (0, 62, -14), (30, 22, 26), hide, name="haunch")
    rig.box(k, (0, 70, 0), (24, 20, 24), hide, rot=(18, 0, 0), name="back")
    rig.box(k, (0, 64, 14), (26, 24, 20), hide, name="chest")
    rig.box(k, (0, 80, 20), (18, 16, 18), hide, rot=(-12, 0, 0), name="neck")
    rig.box(k, (0, 86, 31), (20, 15, 18), jade, name="head")
    rig.box(k, (0, 82, 43), (15, 10, 10), jade, name="snout")
    rig.box(k, (0, 76.5, 41), (12, 3, 12), gold, name="lip")
    rig.box(k, (0, 93, 28), (14, 4, 14), gold, name="brow")
    for sx in (1, -1):
        rig.box(k, (sx * 10.3, 87, 35), (1, 5, 6), S.glow(S.GOLD), key="eye", emissive=True, name="eye")
        rod((sx * 6, 94, 27), (sx * 12, 104, 16), 5, gold, "horn1", "horn")
        rod((sx * 12, 104, 16), (sx * 13, 112, 2), 3.6, gold, "horn2", "horn_tip")
        rig.box(k, (sx * 15, 57, 24), (10, 13, 18), hide, key="paw", name="paw")
        rig.box(k, (sx * 15, 53.5, 35), (11, 6, 8), gold, key="claws", name="claws")
        rig.box(k, (sx * 17, 58, -14), (8, 15, 20), hide, key="thigh", name="thigh")
    rod((0, 66, -26), (12, 80, -36), 9, hide, "tail1", "tail")
    rod((12, 80, -36), (6, 94, -34), 7, hide, "tail2", "tail")
    rod((6, 94, -34), (-8, 98, -28), 5, gold, "tail3", "tail_tip")
    for y, z in ((83, 4), (80, -8), (74, -20)):
        rig.box(k, (0, y, z), (4, 8, 9), gold, rot=(28, 0, 0), key="spine", name="spine")
    s = rig.bone("script", (0, 0, 0))
    rig.plane(s, (0, -0.15, 0), (86, 86), seal_print(), axis="y", name="script")
    rig.finish(placeholder="EMERALD_BLOCK", fade=False)
    return rig


def shards(kit):
    """Broken pieces of the great seal (two of jade, one of gold)."""
    rig = RigBuilder(kit, "trib_shard", tex=256, density=1.5, purpose="Foundation breakthrough: pieces of the great seal")
    for i, (r, parts) in enumerate(((JADE_STONE, [((0, 0, 0), (14, 9, 11), (0, 0, 0)), ((5, 5, 2), (8, 8, 7), (20, 30, 0)), ((-5, -3, 1), (8, 7, 8), (0, 25, 30))]),
                                    (JADE_DEEP, [((0, 0, 0), (8, 18, 7), (0, 0, 14)), ((3, -6, 1), (7, 8, 8), (0, 35, 0))]),
                                    (S.GOLD, [((0, 0, 0), (9, 8, 9), (0, 0, 0)), ((3, 4, -2), (6, 7, 6), (30, 20, 0))]))):
        b = rig.bone(f"s{i}", (0, 0, 0))
        for k, (c, size, rot) in enumerate(parts):
            rig.box(b, c, size, carved(r), rot=rot, name=f"part_{k}")
    rig.finish(placeholder="EMERALD", fade=False)
    return rig


# ====================================================================== Core Formation: the storm dragon
STORM_DRAGON = dict(spirit=S.ramp("1E1650", "3A2A8C", "5C48C8", "9C88F4", "ECE4FF"), deep=S.ramp("140E3C", "2A1C70", "4634A4", "7C66E0", "D0C4FF"),
                    dark=S.ramp("0C0828", "1C1250", "32247C", "5844B8", "A898F0"), trim=S.ramp("B45A0A", "F09A1C", "FFC440", "FFE488", "FFFCE4"),
                    horn=S.ramp("A8560C", "EC9A20", "FFC848", "FFE89A", "FFFCE8"), nose=S.ramp("140E3C", "2A1C70", "4634A4", "7C66E0", "D0C4FF"),
                    mane=P.Ramp("5A2AC0", "A070FF", "E0C8FF", "FFFFFF", haze="3A1A8A"), fin=P.Ramp("3A1C98", "8A5CF4", "FFC440", "FFF6D0", haze="20105A"))


def relight_rig(name, opacity):
    """Turns a built rig's textures into light texels: a creature of light you can see through."""
    base = PACK / "assets" / NS / "textures" / "item" / "vfx" / "rig"
    for f in [base / f"{name}.png"] + [base / f"{name}_f{i}.png" for i in (1, 2, 3)]:
        if f.exists():
            put_image(L.relight(Image.open(f).copy(), opacity), f)


def build(kit):
    petal(kit)
    crane(kit)
    return [pillar(kit), great_seal(kit), shards(kit)]


def previews(rigs):
    p, s, _ = rigs
    p.render("trib/pillar.png", yaw=30, pitch=12, size=(500, 900))
    s.render("trib/seal.png", yaw=35, pitch=20)
    s.render("trib/seal_under.png", yaw=30, pitch=-35)


if __name__ == "__main__":
    import tribulation as T

    class _Dry:
        """A kit that writes nothing: previews only."""
        sheet = []

        def __getattr__(self, name):
            return lambda *a, **k: None
    (PREVIEW / "trib").mkdir(parents=True, exist_ok=True)
    T.preview(["petal", "body", "wing_in", "wing_out"], {"petal": petal_texture, "body": crane_body, "wing_in": lambda: wing(56, 48, 7, True),
                                                         "wing_out": lambda: wing(80, 56, 9, False)}, "qi_parts.png")
    previews([pillar(_Dry()), great_seal(_Dry()), shards(_Dry())])
