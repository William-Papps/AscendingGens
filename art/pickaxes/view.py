"""Offline viewer for the exported item models (the real pack JSON and textures): turntables and first-person renders.

    py art/pickaxes/view.py sheet out.png jade_pickaxe_1 jade_pickaxe_2 ...      front, three-quarter and icon rows
    py art/pickaxes/view.py fp out.png jade_pickaxe_5 ...                        simulated first-person view

It only speeds up iteration; the real client has the last word.
"""
import json
import math
import os
import pathlib
import sys

import numpy as np
from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parents[2]
PACK = pathlib.Path(os.environ.get("AG_PACK", ROOT / "resourcepack" / "pack")) / "assets" / "ascending"

# texture corners (u1v1, u2v1, u2v2, u1v2) -> box corners
CORNERS = {
    "south": ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)), "north": ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)),
    "up": ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)), "down": ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0))}
NORMAL = {"south": (0, 0, 1), "north": (0, 0, -1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0),
          "down": (0, -1, 0)}


def rot(rx, ry, rz, order="zyx"):
    rx, ry, rz = (math.radians(a) for a in (rx, ry, rz))
    X = np.array([[1, 0, 0], [0, math.cos(rx), -math.sin(rx)], [0, math.sin(rx), math.cos(rx)]])
    Y = np.array([[math.cos(ry), 0, math.sin(ry)], [0, 1, 0], [-math.sin(ry), 0, math.cos(ry)]])
    Z = np.array([[math.cos(rz), -math.sin(rz), 0], [math.sin(rz), math.cos(rz), 0], [0, 0, 1]])
    return Z @ Y @ X if order == "zyx" else X @ Y @ Z


def load(name, frame=0):
    m = json.loads((PACK / "models" / "item" / "tools" / f"{name}.json").read_text())
    tex = {}
    for k, ref in m["textures"].items():
        if k == "particle":
            continue
        im = np.array(Image.open(PACK / "textures" / f"{ref.split(':')[1]}.png").convert("RGBA")).astype(float)
        s = im.shape[1]
        f = frame % (im.shape[0] // s)
        tex["#" + k] = im[f * s:(f + 1) * s]
    quads = []
    for e in m["elements"]:
        box = np.array([e["from"], e["to"]], float)
        R, o = np.eye(3), np.zeros(3)
        if "rotation" in e:
            q = e["rotation"]
            R, o = rot(q["x"], q["y"], q["z"]), np.array(q["origin"], float)
        for f, d in e["faces"].items():
            P = np.array([[box[c[i]][i] for i in range(3)] for c in CORNERS[f]])
            P = (P - o) @ R.T + o - 8
            quads.append((P, R @ np.array(NORMAL[f], float), d["uv"], tex[d["texture"]], e.get("light_emission", 0)))
    return quads, m


L1 = np.array([.2, 1, -.7]) / np.linalg.norm([.2, 1, -.7])
L2 = np.array([-.2, 1, .7]) / np.linalg.norm([-.2, 1, .7])


def raster(quads, project, size, bg=None, ss=2):
    """project(P, N) -> (screen xy, depth, 1/w, normal) for the four corners of a face."""
    W, H = size[0] * ss, size[1] * ss
    col = np.zeros((H, W, 4))
    if bg is not None:
        col[...] = bg
    zb = np.full((H, W), 1e9)
    for P, N, uv, tex, em in quads:
        S, z, iw, n = project(P, N)
        S = S * ss
        if np.min(iw) <= 0:
            continue
        e1, e2 = S[1] - S[0], S[3] - S[0]
        if e1[0] * e2[1] - e1[1] * e2[0] <= 1e-6:          # back-facing
            continue
        shade = 1.0 if em else min(1.0, .4 + .6 * (max(0, n @ L1) + max(0, n @ L2)))
        UV = np.array([(uv[0], uv[1]), (uv[2], uv[1]), (uv[2], uv[3]), (uv[0], uv[3])], float)
        for tri in ((0, 1, 2), (0, 2, 3)):
            A, B, C = S[tri[0]], S[tri[1]], S[tri[2]]
            x0, x1 = int(max(0, min(A[0], B[0], C[0]))), int(min(W, max(A[0], B[0], C[0]) + 2))
            y0, y1 = int(max(0, min(A[1], B[1], C[1]))), int(min(H, max(A[1], B[1], C[1]) + 2))
            den = (B[0] - A[0]) * (C[1] - A[1]) - (C[0] - A[0]) * (B[1] - A[1])
            if x0 >= x1 or y0 >= y1 or abs(den) < 1e-9:
                continue
            X, Y = np.meshgrid(np.arange(x0, x1) + .5, np.arange(y0, y1) + .5)
            b = ((X - A[0]) * (C[1] - A[1]) - (C[0] - A[0]) * (Y - A[1])) / den
            c = ((B[0] - A[0]) * (Y - A[1]) - (X - A[0]) * (B[1] - A[1])) / den
            a = 1 - b - c
            ins = (a >= -1e-6) & (b >= -1e-6) & (c >= -1e-6)
            if not ins.any():
                continue
            i, j, k = tri
            w = a * iw[i] + b * iw[j] + c * iw[k]
            zz = (a * z[i] * iw[i] + b * z[j] * iw[j] + c * z[k] * iw[k]) / w
            u = (a * UV[i][0] * iw[i] + b * UV[j][0] * iw[j] + c * UV[k][0] * iw[k]) / w
            v = (a * UV[i][1] * iw[i] + b * UV[j][1] * iw[j] + c * UV[k][1] * iw[k]) / w
            s = tex.shape[0]
            t = tex[np.clip((v / 16 * s).astype(int), 0, s - 1), np.clip((u / 16 * s).astype(int), 0, s - 1)]
            ok = ins & (zz < zb[y0:y1, x0:x1]) & (t[..., 3] > 25)
            if ok.any():
                sub = col[y0:y1, x0:x1]
                sub[ok, :3] = t[ok, :3] * shade
                sub[ok, 3] = 255
                zb[y0:y1, x0:x1][ok] = zz[ok]
    im = Image.fromarray(np.clip(col, 0, 255).astype(np.uint8), "RGBA")
    return im.resize(size, Image.BOX) if ss > 1 else im


def ortho(quads, angles, size, scale, ss=2, centre=(0, 0, 0)):
    R = rot(*angles, order="xyz")

    def pr(P, N):
        Q = (P - np.array(centre)) @ R.T
        S = np.stack([size[0] / 2 + Q[:, 0] * scale, size[1] / 2 - Q[:, 1] * scale], 1)
        return S, -Q[:, 2], np.ones(4), R @ N
    return raster(quads, pr, size, ss=ss)


def first_person(quads, disp, size=(854, 480), bg=(120, 150, 190, 255), ss=1, swing=0.0):
    """Minecraft's right-hand view: the display transform, the hand offset (0.56, -0.52, -0.72), a 70 degree fov."""
    d = disp["firstperson_righthand"]
    R = rot(*d["rotation"], order="xyz")
    tr, sc = np.array(d["translation"]) / 16, np.array(d["scale"])
    foc = size[1] / 2 / math.tan(math.radians(35))
    q = math.sqrt(swing)
    sw, sw2 = math.sin(swing * swing * math.pi), math.sin(q * math.pi)
    arm = np.array([.56 - .4 * math.sin(q * math.pi), -.52 + .2 * math.sin(q * math.tau),
                    -.72 - .2 * math.sin(swing * math.pi)])
    A = rot(0, 45 - sw * 20, 0) @ rot(0, 0, -sw2 * 20) @ rot(-sw2 * 80, 0, 0) @ rot(0, -45, 0)

    def pr(P, N):
        Q = ((P / 16 * sc) @ R.T + tr) @ A.T + arm
        z = -Q[:, 2]
        iw = np.where(z > .05, 1 / np.maximum(z, .05), -1)
        S = np.stack([size[0] / 2 + Q[:, 0] * foc * iw, size[1] / 2 - Q[:, 1] * foc * iw], 1)
        return S, z, iw, A @ R @ N
    return raster(quads, pr, size, bg=bg, ss=ss)


def icon_of(name):
    return Image.open(PACK / "textures" / "item" / "tools" / f"{name}_icon.png").convert("RGBA")


def sheet(names, out, cell=(300, 330), scale=7.6, views=((0, 0, 0), (12, 38, 0)), icons=True, cols=None, frame=0):
    cols = cols or len(names)
    rows = math.ceil(len(names) / cols)
    ch = cell[1] * len(views) + (100 if icons else 0) + 16
    im = Image.new("RGBA", (cell[0] * cols, ch * rows), (38, 40, 50, 255))
    d = ImageDraw.Draw(im)
    for i, n in enumerate(names):
        x, y = (i % cols) * cell[0], (i // cols) * ch
        q, _ = load(n, frame)
        for v, ang in enumerate(views):
            im.alpha_composite(ortho(q, ang, cell, scale, centre=(-.5, -.5, 0)), (x, y + v * cell[1]))
        if icons:
            ic, iy = icon_of(n), y + cell[1] * len(views)
            im.alpha_composite(Image.new("RGBA", (96, 96), (139, 139, 139, 255)), (x + 20, iy))
            im.alpha_composite(ic.resize((96, 96), Image.NEAREST), (x + 20, iy))
            im.alpha_composite(Image.new("RGBA", (36, 36), (139, 139, 139, 255)), (x + 136, iy + 30))
            im.alpha_composite(ic, (x + 138, iy + 32))
        d.text((x + 6, y + 4), n, fill=(240, 230, 190, 255))
    im.convert("RGB").save(out)
    print(out, im.size)


def fp(names, out, swing=0.0, cols=3):
    ims = []
    for n in names:
        q, m = load(n)
        ims.append(first_person(q, m["display"], swing=swing))
    w, h = ims[0].size
    cols = min(cols, len(ims))
    im = Image.new("RGB", (w * cols, h * math.ceil(len(ims) / cols)))
    for i, a in enumerate(ims):
        im.paste(a.convert("RGB"), ((i % cols) * w, (i // cols) * h))
    if im.width > 1700:
        im = im.resize((1700, im.height * 1700 // im.width), Image.LANCZOS)
    im.save(out)
    print(out, im.size)


if __name__ == "__main__":
    {"sheet": sheet, "fp": fp}[sys.argv[1]](sys.argv[3:], sys.argv[2])
