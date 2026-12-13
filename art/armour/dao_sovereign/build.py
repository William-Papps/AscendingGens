"""Dao Sovereign I-IV (Divine): master of the Dao. Builds all four tiers as Blockbench models.

    py art/armour/dao_sovereign/build.py

I: imperial crown (a flat board with bead strings), black and white robe with imperial gold trim, a taiji on the chest,
   gold sash, wide sleeves, imperial shoulder mantle.
II: + bead curtains front and back, jade pendants on the belt, gold-rimmed pauldrons.
III: + a ring of the eight bagua trigrams floating behind the back with a taiji at its heart, a larger crown board,
     fuller bead curtains.
IV: + an inner gold ring, a glowing taiji; a glint runs around the trigrams in turn.
Divine: the Dao itself, rotating glints. Design bible: docs/ARMOUR_DESIGN_BIBLE.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "tools", "objcubed"))
from setkit import SetBuilder, Material, _c, HEAD, BODY, ARM_R, LEG_R      # noqa: E402

BLACK = Material("imperial_black", _c("5C5A66"), _c("403E4A"), _c("2C2A34"), _c("1E1C24"), _c("100F14"),
                 accent=_c("E2B84C"), kind="lacquer")
WHITE = Material("imperial_white", _c("FFFFFF"), _c("F6F5F2"), _c("E7E5DF"), _c("C9C6BC"), _c("97948A"),
                 accent=_c("E2B84C"), kind="cloth")
GOLD = Material("imperial_gold", _c("FFF4C0"), _c("F8DC78"), _c("E2B84C"), _c("B28C2E"), _c("735A1A"), accent=_c("8A6A1E"), kind="metal")
JADE = Material("jade", _c("C4F5DE"), _c("86DDB8"), _c("52BE92"), _c("36926E"), _c("1E5F47"), kind="jade")
BEAD = Material("bead", _c("FFFFFF"), _c("F2F0EA"), _c("DAD6CA"), _c("B4AE9E"), _c("7E796A"), kind="lacquer")
TAIJI = Material("taiji", _c("FFFFFF"), _c("FFFFFF"), _c("FFFFFF"), _c("FFFFFF"), _c("FFFFFF"), kind="lacquer")
TAIJI_GLOW = Material("taiji_glow", _c("FFFFFF"), _c("FFFFFF"), _c("FFFFFF"), _c("FFFFFF"), _c("FFFFFF"), kind="glow")
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV"}
TRIGRAMS = ["111", "110", "101", "100", "011", "010", "001", "000"]     # 1 solid, 0 broken (top to bottom)


def paint_taiji(s, key):
    """Paints a taiji (yin-yang) into the north/south faces of `key`, transparent outside the circle."""
    img = s.atlas.image
    rects, _ = s.keys[key]
    for face in ("north", "south"):
        if face not in rects:
            continue
        x0, y0, w, h = rects[face]
        for j in range(h):
            for i in range(w):
                u, v = (i + 0.5) / w * 2 - 1, (j + 0.5) / h * 2 - 1
                r2 = u * u + v * v
                if r2 > 1.0:
                    img.putpixel((x0 + i, y0 + j), (0, 0, 0, 0))
                    continue
                # yin (dark) on the left half, with the S-curve made by two half-size circles
                dark = u < 0
                if (u * u + (v + 0.5) ** 2) < 0.25:
                    dark = False
                if (u * u + (v - 0.5) ** 2) < 0.25:
                    dark = True
                if (u * u + (v + 0.5) ** 2) < 0.03:
                    dark = True
                if (u * u + (v - 0.5) ** 2) < 0.03:
                    dark = False
                if r2 > 0.82:
                    col = (226, 184, 76, 255)
                else:
                    col = (28, 26, 34, 255) if dark else (250, 249, 244, 255)
                img.putpixel((x0 + i, y0 + j), col)


def paint_trigram(s, key, code):
    img = s.atlas.image
    rects, _ = s.keys[key]
    for face in ("north", "south"):
        if face not in rects:
            continue
        x0, y0, w, h = rects[face]
        rows = [1 + int((h - 2) * k / 3 + 0.5) for k in range(3)]
        for k, bit in enumerate(code):
            j = rows[k]
            for i in range(1, w - 1):
                if bit == "0" and abs(i - (w - 1) / 2) < 0.8:
                    continue
                img.putpixel((x0 + i, y0 + j), (28, 26, 34, 255))


def taiji(s, group, c, size, key, glow=False, mirror_into=None):
    h = size / 2
    s.add(group, (c[0] - h, c[1] - h, c[2] - 0.15), (c[0] + h, c[1] + h, c[2] + 0.15), TAIJI_GLOW if glow else TAIJI,
          key, emissive=glow, mirror_into=mirror_into, hide=("east", "west", "up", "down"), uv_scale=4.0)
    paint_taiji(s, key)


def bead_string(s, group, top, n, key, name, spacing=0.75):
    x, y, z = top
    for k in range(n):
        s.gem(group, (x, y - spacing * k, z), 0.5, BEAD if k % 2 == 0 else JADE, key, emissive=False,
              name=f"{name}_{k}")


def build(tier):
    s = SetBuilder(f"dao_sovereign_{tier}", HERE, display=f"Dao Sovereign {ROMAN[tier]}")
    add, H, B, RA, LA, W, RL, LL, RF, LF = (s.add, s.head, s.body, s.r_arm, s.l_arm, s.waist, s.r_leg, s.l_leg,
                                            s.r_foot, s.l_foot)
    # ------------------------------------------------------------------ head: imperial crown with bead curtains
    s.wrap(H, HEAD, 29.0, 32.4, 0.5, BLACK, "crown_body", detail="engrave")
    s.wrap(H, HEAD, 28.6, 29.4, 0.7, GOLD, "crown_rim", detail="engrave")
    bw, bd = (5.2, 6.6) if tier < 3 else (6.0, 7.6)
    add(H, (-bw, 33.4, -bd), (bw, 34.0, bd), BLACK, "crown_board", rot=(6, 0, 0), origin=(0, 33.7, 0), trim=GOLD)
    add(H, (-0.6, 32.3, -0.6), (0.6, 33.5, 0.6), GOLD, "crown_post")
    add(H, (-6.2, 31.0, -0.2), (6.2, 31.4, 0.2), JADE, "crown_pin")
    strings = {1: 2, 2: 4, 3: 6, 4: 6}[tier]
    for side_z, sign in ((-bd + 0.2, -1), (bd - 0.2, 1)):
        if tier == 1 and sign > 0:
            continue
        for k in range(strings):
            x = -bw + 0.8 + (2 * bw - 1.6) * k / max(1, strings - 1)
            y_top = 33.3 + (6 * (side_z) / 100)
            bead_string(s, H, (x, 33.2 - sign * 0.6, side_z), 4 if tier < 3 else 5, "bead",
                        f"bead_{'f' if sign < 0 else 'b'}{k}")

    # ------------------------------------------------------------------ body
    s.wrap(B, BODY, 12.3, 24.1, 0.3, BLACK, "robe")
    add(B, (-4.45, 12.6, -2.8), (-0.5, 24.0, -2.45), WHITE, "robe_white", detail="cloud", hide=("south",))
    add(B, (-0.7, 12.6, -2.85), (0.7, 24.6, -2.5), GOLD, "robe_seam")
    taiji(s, B, (2.1, 19.4, -2.9), 3.4, "chest_taiji", glow=tier == 4)
    s.wrap(B, BODY, 22.8, 24.8, 0.85, GOLD, "imperial_collar", detail="cloud")
    if tier >= 3:
        R = 6.6
        for k in range(8):
            a = 90 - 45 * k
            px, py = R * math.cos(math.radians(a)), 18.8 + R * math.sin(math.radians(a))
            add(B, (px - 1.5, py - 1.3, 3.4), (px + 1.5, py + 1.3, 3.7), GOLD, f"bagua{k}", rot=(0, 0, a - 90),
                origin=(px, py, 3.55), hide=("east", "west", "up", "down"), uv_scale=3.0)
            paint_trigram(s, f"bagua{k}", TRIGRAMS[k])
        taiji(s, B, (0, 18.8, 3.6), 4.0, "back_taiji", glow=tier == 4)
        if tier == 4:
            s.crescent(B, (0, 18.8, 3.4), 3.0, 0.45, 0.35, GOLD, "inner_ring", start=0, end=360, segs=10)

    # ------------------------------------------------------------------ arms: wide imperial sleeves, mantle
    s.wrap(RA, ARM_R, 15.0, 24.1, 0.3, BLACK, "sleeve", mirror_into=LA)
    add(RA, (3.0, 11.6, -3.4), (9.2, 16.0, 3.4), WHITE, "wide_sleeve", rot=(0, 0, -5), origin=(6.1, 16.0, 0),
        trim=GOLD, hide=("up",), mirror_into=LA)
    s.arc_plate(RA, (5.4, 21.4, 0), 3.2, -10, 3.8, 0.6, 5.8, BLACK if tier < 2 else GOLD, "mantle",
                detail="cloud", edge=GOLD if tier < 2 else BLACK, mirror_into=LA)
    if tier >= 2:
        s.arc_plate(RA, (5.4, 21.4, 0), 3.6, -42, 3.4, 0.55, 5.4, BLACK, "mantle_low", detail="cloud", edge=GOLD,
                    mirror_into=LA)

    # ------------------------------------------------------------------ waist
    s.wrap(W, BODY, 11.8, 13.4, 0.65, GOLD, "sash", detail="cloud")
    add(W, (-4.2, 3.6, -2.75), (4.2, 12.2, -2.35), BLACK, "robe_front", rot=(-4, 0, 0), origin=(0, 12.2, -2.55),
        trim=GOLD, hide=("south",))
    add(W, (-4.2, 3.6, 2.35), (4.2, 12.2, 2.75), BLACK, "robe_back", rot=(4, 0, 0), origin=(0, 12.2, 2.55),
        trim=GOLD, hide=("north",))
    if tier >= 2:
        for k, x in enumerate((-2.6, 2.6)):
            add(W, (x - 0.12, 8.6, -3.25), (x + 0.12, 11.8, -3.05), GOLD, "pendant_cord", name=f"pendant_cord_{k}")
            add(W, (x - 0.8, 7.2, -3.3), (x + 0.8, 8.8, -3.0), JADE, "pendant", detail="engrave", name=f"pendant_{k}")

    # ------------------------------------------------------------------ legs and feet
    s.wrap(RL, LEG_R, 4.3, 12.0, 0.3, WHITE, "trousers", mirror_into=LL, hide=("up",))
    s.wrap(RF, LEG_R, 0.5, 4.6, 0.5, BLACK, "boot", mirror_into=LF, z_front=-2.85, hide=("down",))
    add(RF, (-0.65, -0.3, -3.25), (4.45, 0.6, 2.6), GOLD, "sole", mirror_into=LF)
    add(RF, (0.6, 0.5, -3.6), (3.2, 2.0, -2.8), GOLD, "toe_cap", detail="cloud", mirror_into=LF)
    glint = [f"bagua{k}" for k in range(8)] if tier >= 3 else ["crown_rim"]

    def animate(f, frame):
        k = 0.5 - 0.5 * math.cos(2 * math.pi * f / 12)
        if "chest_taiji" in s.keys and tier == 4:
            pass
        if tier >= 3:                     # the glint walks around the eight trigrams
            key = f"bagua{(f * 8 // 12) % 8}"
            for rect in s.keys[key][0].values():
                s.tint(frame, rect, (255, 250, 220), 0.5)
        for rect in s.keys["crown_rim"][0].values():
            s.tint(frame, rect, (255, 250, 220), 0.25 * k)
    return s.finish(animation=animate, frames=12)


if __name__ == "__main__":
    for t in (1, 2, 3, 4):
        build(t)
