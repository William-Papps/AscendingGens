"""Spirit companions: each of the 7 companions in its 5 evolution stages (Hatchling, Adept, Ascended, Celestial,
Primordial), plus its menu icon.

    py art/assets/companions.py [key ...]

Assets: companion.<key>.s<0-4> (the follower model; Companions.follow shows it as an item display at the player's
shoulder, scaled 0.5 + 0.12 per stage) and companion.<key> (menus; the Ascended stage). Every stage adds anatomy, not
only colour: the serpent grows fins, horns, whiskers, claws and a pearl on its way to a celestial dragon; the fox grows
1, 2, 3, 5 and 9 tails; the tortoise gains a serpent, peaks and a shrine on its shell. Celestial and Primordial stages
glow (animated textures) and wear a halo. Creatures face +z (their front), the way the follower looks.
"""
import math
import os
import pathlib
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import forge                                       # noqa: E402
from forge import M, G, GOLD, JADE, WHITE_JADE    # noqa: E402

TAIL_UP = 35          # tails rise behind the creature (+x rotation lifts a -z tail)
STAGES = ["hatchling", "adept", "ascended", "celestial", "primordial"]
EYE = G("eye_glow", "FFFFFF", "FFFBE0", "FFE9A0", "F2C24E", "B8861E")
HALO = G("halo_glow", "FFFFFF", "FFF7DA", "FFE7A0", "F2C55E", "BE8E2E")


def halo(t, s, c, r=3.2):
    """Celestial and Primordial stages: a gold ring behind the head."""
    if s >= 3:
        t.crescent(t.tool, c, r, 0.45, 0.35, HALO, "halo", start=0, end=360, segs=10, emissive=True)


def eyes(t, x, y, z, size=0.55, mat=EYE):
    for sx in (1, -1):
        t.add(t.tool, (sx * x - size / 2, y - size / 2, z - 0.2), (sx * x + size / 2, y + size / 2, z + 0.12), mat,
              "eye", emissive=True, name=f"eye_{sx:+d}")


def motes(t, s, mat, n=None, r=6.4, y=0.0):
    """Primordial: glowing motes circling the creature."""
    n = n or (4 if s == 4 else 0)
    for k in range(n):
        a = 360.0 * k / n + 20
        t.gem(t.tool, (r * math.cos(math.radians(a)), y + 1.2 * math.sin(math.radians(3 * a)), r * math.sin(math.radians(a))),
              0.8, mat, "mote", name=f"mote_{k}")


def leg(t, x, z, top, h, w, mat, key, hoof=None, rx=0):
    t.add(t.tool, (x - w / 2, top - h, z - w / 2), (x + w / 2, top, z + w / 2), mat, key, rot=(rx, 0, 0),
          origin=(x, top, z), name=f"{key}_{x:+.1f}_{z:+.1f}")
    if hoof is not None:
        t.add(t.tool, (x - w / 2 - 0.1, top - h - 0.1, z - w / 2 - 0.1), (x + w / 2 + 0.1, top - h + 0.6, z + w / 2 + 0.1),
              hoof, key + "_hoof", rot=(rx, 0, 0), origin=(x, top, z), name=f"{key}_hoof_{x:+.1f}_{z:+.1f}")


# ====================================================================== Spirit Serpent -> celestial dragon
def serpent(t, s):
    body = [M("serpent0", "BDF2E6", "86D9C8", "4DB6AC", "2F8A80", "17564F", accent="2F8A80"),
            M("serpent1", "B8F0E4", "7ED6C4", "44AFA4", "2A8077", "144E48", accent="1E6A62"),
            M("serpent2", "B4EEF0", "74CFDA", "3EA6B8", "277C90", "134D5E", accent="1C6274"),
            M("serpent3", "D6F4FF", "9ED8F2", "64B4E4", "3C88C2", "1E5486", accent="D8B450"),
            M("serpent4", "FFFFFF", "E6F6FF", "BCE4F5", "86C2E0", "4C8CB8", accent="E8C460")][s]
    belly = M("serpent_belly", "FFF6DC", "F2E2B4", "DCC58A", "B79E62", "7E6A3E") if s < 4 else GOLD
    fin = [None, JADE, JADE, GOLD, GOLD][s]
    n = 6 + s
    pts = []
    for i in range(n):
        z = 3.6 - i * 1.25
        x = 2.0 * math.sin(i * 0.85)
        y = 0.9 * math.cos(i * 0.7) - 0.6
        pts.append((x, y, z))
    for i, (x, y, z) in enumerate(pts):
        w = max(0.9, 2.5 - i * (1.4 / n))
        if i + 1 < n:
            nx, ny, nz = pts[i + 1]
        else:
            px, py, pz = pts[i - 1]
            nx, ny, nz = x + (x - px), y + (y - py), z + (z - pz)
        yaw = math.degrees(math.atan2(nx - x, nz - z))
        pitch = -math.degrees(math.atan2(ny - y, math.hypot(nx - x, nz - z)))
        L = 1.7
        t.add(t.tool, (x - w / 2, y - w / 2, z - L / 2), (x + w / 2, y + w / 2, z + L / 2), body, "seg",
              rot=(pitch, yaw, 0), origin=(x, y, z), detail="scales", name=f"seg_{i}")
        t.add(t.tool, (x - w / 2 + 0.25, y - w / 2 - 0.2, z - L / 2 + 0.1), (x + w / 2 - 0.25, y - w / 2 + 0.3, z + L / 2 - 0.1),
              belly, "belly", rot=(pitch, yaw, 0), origin=(x, y, z), name=f"belly_{i}")
        if fin is not None and 0 < i < n - 1 and i % 2 == 1:
            t.add(t.tool, (x - 0.15, y + w / 2 - 0.2, z - 0.6), (x + 0.15, y + w / 2 + 0.9 + 0.1 * s, z + 0.5), fin,
                  "fin", rot=(pitch - 20, yaw, 0), origin=(x, y, z), name=f"fin_{i}")
    tail = pts[-1]
    if s >= 2:   # a tail tuft
        t.add(t.tool, (tail[0] - 0.2, tail[1] - 0.2, tail[2] - 2.4), (tail[0] + 0.2, tail[1] + 1.6, tail[2] - 0.4),
              GOLD if s >= 3 else JADE, "tail_tuft", rot=(-30, 0, 0), origin=tail)
    hx, hy, hz = pts[0][0], pts[0][1] + 0.8, pts[0][2] + 1.6
    t.add(t.tool, (hx - 1.5, hy - 1.1, hz - 1.4), (hx + 1.5, hy + 1.2, hz + 1.4), body, "head", detail="scales")
    t.add(t.tool, (hx - 1.0, hy - 1.0, hz + 1.2), (hx + 1.0, hy + 0.4, hz + 3.0), body, "snout")
    t.add(t.tool, (hx - 0.9, hy - 1.5, hz + 1.0), (hx + 0.9, hy - 0.9, hz + 2.8), belly, "jaw")
    eyes(t, 0.9, hy + 0.55, hz + 1.42, 0.6)
    if s >= 2:   # horns and whiskers
        for sx in (1, -1):
            t.add(t.tool, (hx + sx * 0.8 - 0.25, hy + 0.9, hz - 1.0), (hx + sx * 0.8 + 0.25, hy + 3.2 + 0.4 * s, hz - 0.5),
                  GOLD if s >= 3 else belly, "horn", rot=(-35, 0, sx * -15), origin=(hx + sx * 0.8, hy + 1.0, hz - 0.7),
                  name=f"horn_{sx:+d}")
            t.add(t.tool, (hx + sx * 1.0 - 0.1, hy - 0.5, hz + 2.4), (hx + sx * 1.0 + 0.1, hy - 0.3, hz + 3.8 + 0.2 * s),
                  GOLD if s >= 3 else belly, "whisker", rot=(15, sx * 25, 0), origin=(hx + sx * 1.0, hy - 0.4, hz + 2.4),
                  name=f"whisker_{sx:+d}")
    if s >= 3:   # claws and a cloud mane
        for i, sx in ((1, 1), (1, -1), (4, 1), (4, -1)):
            x, y, z = pts[i]
            t.add(t.tool, (x + sx * 1.0 - 0.35, y - 2.4, z - 0.35), (x + sx * 1.0 + 0.35, y, z + 0.35), body, "claw_leg",
                  rot=(20, 0, sx * 25), origin=(x + sx * 1.0, y, z), name=f"leg_{i}_{sx:+d}")
            t.gem(t.tool, (x + sx * 2.0, y - 2.2, z + 0.4), 0.7, GOLD, "claw", emissive=False, name=f"claw_{i}_{sx:+d}")
        t.cloud(t.tool, (hx, hy + 0.6, hz - 1.6), 2.6, WHITE_JADE, "mane", parts=4)
    if s >= 3:   # the dragon's pearl
        t.gem(t.tool, (hx, hy - 1.6, hz + 4.0), 1.4 + 0.3 * (s - 3), G("pearl", "FFFFFF", "F4FCFF", "DDF2FF", "B4DCF2", "7EB2D6"),
              "pearl", rot=(45, 45, 0))
    halo(t, s, (hx, hy + 0.6, hz - 2.0), 3.0)
    motes(t, s, HALO)
    if s >= 2:
        return t.pulse([EYE, HALO] + ([fin] if s >= 3 else []), 0.35)


# ====================================================================== Phoenix
def phoenix(t, s):
    plume = [M("ph0", "FFC8A0", "FFA070", "F27A4E", "C25632", "84341A"),
             M("ph1", "FFB890", "FF8A5C", "EE5E34", "B83E20", "7A2410"),
             G("ph2", "FFE2A0", "FFB45C", "FF8030", "DE501E", "98300E"),
             G("ph3", "FFF2C0", "FFD070", "FFA03C", "F06A24", "B0400E"),
             G("ph4", "FFFFFF", "FFF4D0", "FFDC8A", "FFB048", "E07A20")][s]
    body = M("ph_body" + str(s), "FFB088", "F08458", "D85C36", "A63E22", "6A2412") if s < 4 else \
        M("ph_body4", "FFF6E0", "FFE2B0", "F8C27A", "E09A48", "A86A26")
    tip = GOLD if s >= 1 else plume
    t.add(t.tool, (-1.6, -1.6, -2.4), (1.6, 1.6, 2.0), body, "body", detail="scales")
    t.add(t.tool, (-1.4, -1.0, 1.4), (1.4, 1.6, 3.2), body, "chest", detail="scales")
    t.add(t.tool, (-1.1, 1.4, 2.0), (1.1, 3.6, 4.2), body, "head")
    t.add(t.tool, (-0.45, 2.0, 4.1), (0.45, 2.7, 5.4), GOLD, "beak", rot=(15, 0, 0), origin=(0, 2.4, 4.1))
    eyes(t, 0.7, 2.9, 4.22, 0.5)
    for k in range(1 + s):            # crest feathers
        a = -40 + 18 * k
        t.add(t.tool, (-0.2, 3.2, 2.8), (0.2, 5.2 + 0.4 * s, 3.4), plume if k % 2 else tip, "crest" + str(k % 2),
              rot=(a, 0, 0), origin=(0, 3.4, 3.1), emissive=s >= 2, name=f"crest_{k}")
    nf = 3 + s
    part = PART[0]
    for k in range(nf if part != "body" else 0):     # wings: feathers fanning up and out
        length = 3.4 + 0.9 * k + 0.4 * s
        spread = 18 + (110 - 18) * k / max(1, nf - 1)
        frm, to, rot, org = (1.2, 0.2, -0.6 + 0.25 * k), (1.2 + length, 1.0, 0.6 + 0.25 * k), (0, 18, spread * 0.45), \
            (1.2, 0.6, 0.0)
        mat, glow = (plume if k % 2 == 0 else body), (s >= 2 and k % 2 == 0)
        if part is None:
            t.add(t.tool, frm, to, mat, "wing" + str(k % 2), rot=rot, origin=org, emissive=glow, mirror_into=t.tool,
                  name=f"wing_{k}")
        else:   # an animated wing part: its root (the shoulder) at the model origin, so it flaps about the root
            f2, t2 = [a - b for a, b in zip(frm, org)], [a - b for a, b in zip(to, org)]
            if part == "wing_l":
                f2[0], t2[0], rot = -t2[0], -f2[0], (rot[0], -rot[1], -rot[2])
            t.add(t.tool, tuple(f2), tuple(t2), mat, "wing" + str(k % 2), rot=rot, origin=(0, 0, 0), emissive=glow,
                  name=f"wing_{k}")
    if part in ("wing_r", "wing_l"):
        return t.flicker([plume], 0.45) if s >= 2 else None
    nt = 3 + s                        # tail plumes
    for k in range(nt):
        a = -25 + 50 * k / max(1, nt - 1)
        length = 5.0 + 0.8 * s + (1.2 if k == nt // 2 else 0)
        t.add(t.tool, (-0.45, -0.6, -2.0 - length), (0.45, -0.2, -2.0), plume, "tail",
              rot=(-12, a, 0), origin=(0, -0.4, -2.0), emissive=s >= 2, name=f"tail_{k}")
        if s >= 1:
            t.add(t.tool, (-0.7, -0.75, -2.0 - length - 0.9), (0.7, -0.05, -2.0 - length + 0.5), tip, "tail_eye",
                  rot=(-12, a, 0), origin=(0, -0.4, -2.0), emissive=s >= 2, name=f"tail_eye_{k}")
    for sx in (0.7, -0.7):
        t.add(t.tool, (sx - 0.2, -3.2, 0.0), (sx + 0.2, -1.4, 0.4), GOLD, "talon", name=f"talon_{sx:+.1f}")
    halo(t, s, (0, 3.0, 1.6), 3.0)
    motes(t, s, plume)
    if s >= 2:
        return t.flicker([plume], 0.45)
    return t.pulse([EYE], 0.3)


PART = [None]     # None: the whole creature; "body", "wing_r", "wing_l": the animated follower's parts
WING_ROOT = (1.2, 0.6, 0.0)     # where the wing parts attach to the body (model units, +x = the creature's left side)
ANIMATED = {"phoenix": ("body", "wing_r", "wing_l")}


def parted(fn, s, part):
    def build(t):
        PART[0] = part
        try:
            return fn(t, s)
        finally:
            PART[0] = None
    return build


def register_parts():
    """companion.<key>.s<n>.<part> IDs (animated follower parts) in assets.yml and the specification."""
    yml = forge.ASSETS_YML.read_text(encoding="utf-8")
    spec_p = forge.ROOT / "docs" / "ASSET_SPECIFICATION.md"
    spec = spec_p.read_text(encoding="utf-8")
    rows = []
    for key, parts in ANIMATED.items():
        for s in range(5):
            anchor = next(l for l in yml.splitlines() if l.startswith(f"  companion.{key}.s{s}:"))
            add = [f'  companion.{key}.s{s}.{p}: {{placeholder: FEATHER, model: ""}}' for p in parts
                   if f"  companion.{key}.s{s}.{p}:" not in yml]
            if add:
                yml = yml.replace(anchor + "\n", anchor + "\n" + "\n".join(add) + "\n", 1)
            for p in parts:
                if f"| `companion.{key}.s{s}.{p}` |" not in spec:
                    rows.append(f"| `companion.{key}.s{s}.{p}` | {key.replace('_', ' ').title()} follower part "
                                f"({p.replace('_', ' ')}, stage {s}); wings pivot at the model origin | item model "
                                f"(animated item display) | delivered |")
    forge.ASSETS_YML.write_text(yml, encoding="utf-8")
    if rows:
        spec = spec.rstrip() + "\n" + "\n".join(rows) + "\n"
        spec_p.write_text(spec, encoding="utf-8")


# ====================================================================== Celestial Fox (1, 2, 3, 5, 9 tails)
def fox(t, s):
    fur = [M("fox0", "FFD9A8", "F8B878", "E8944A", "B86E30", "7A461A", accent="FFF2DC"),
           M("fox1", "FFE0B0", "FAC080", "EEA04E", "C07A34", "80501C", accent="FFF4E0"),
           M("fox2", "FFF0CC", "FCDCA0", "F2C072", "CE9848", "8E6428", accent="FFFFFF"),
           M("fox3", "FFFFFF", "F8F6F0", "EAE4D6", "CCC2AE", "948870", accent="F6D480"),
           M("fox4", "FFFFFF", "F6FAFF", "E4ECFA", "C4D0EA", "8E9CC0", accent="A8D4FF")][s]
    cream = M("fox_cream", "FFFFFF", "FFF8EE", "F6EAD6", "DCCCAE", "A8987A")
    tipm = cream if s < 2 else G("fox_tip" + str(s), *(["FFFFFF", "FFF6DA", "FFE8A8", "F4CC6A", "BC9432"] if s < 4 else
                                                       ["FFFFFF", "EAF6FF", "C4E4FF", "8EC4F5", "5294D8"]))
    t.add(t.tool, (-1.6, -1.2, -3.0), (1.6, 1.6, 2.4), fur, "body")
    t.add(t.tool, (-1.2, -1.4, -0.6), (1.2, 0.2, 2.6), cream, "chest")
    t.add(t.tool, (-1.7, 0.6, 2.0), (1.7, 3.6, 4.8), fur, "head")
    t.add(t.tool, (-0.8, 0.8, 4.6), (0.8, 2.0, 6.4), cream, "snout")
    t.add(t.tool, (-0.3, 1.6, 6.2), (0.3, 2.1, 6.6), M("nose", "5A4A44", "3E3230", "2C2220", "1E1614", "100A08"), "nose")
    eyes(t, 0.85, 2.6, 4.82, 0.55)
    for sx in (1, -1):
        t.add(t.tool, (sx * 1.1 - 0.6, 3.2, 2.6), (sx * 1.1 + 0.6, 5.2 + 0.2 * s, 3.4), fur, "ear", rot=(-8, 0, sx * -12),
              origin=(sx * 1.1, 3.4, 3.0), name=f"ear_{sx:+d}")
        t.add(t.tool, (sx * 1.1 - 0.35, 3.5, 3.38), (sx * 1.1 + 0.35, 4.8 + 0.2 * s, 3.5), cream, "ear_in",
              rot=(-8, 0, sx * -12), origin=(sx * 1.1, 3.4, 3.0), name=f"ear_in_{sx:+d}")
    for x, z in ((1.0, 1.4), (-1.0, 1.4), (1.0, -2.2), (-1.0, -2.2)):
        leg(t, x, z, -0.6, 3.6, 0.9, fur, "leg", hoof=cream)
    tails = [1, 2, 3, 5, 9][s]
    for k in range(tails):
        a = 0 if tails == 1 else -55 + 110 * k / (tails - 1)
        L = 5.0 + 0.4 * s
        w = 0.9 if tails < 5 else 0.7
        t.add(t.tool, (-w, 0.6 - w, -3.0 - L), (w, 0.6 + w, -3.0), fur, "tail", rot=(TAIL_UP, a, 0),
              origin=(0, 0.6, -3.0), detail="fringe", name=f"tail_{k}")
        t.add(t.tool, (-w - 0.05, 0.55 - w, -3.0 - L - 1.8), (w + 0.05, 0.65 + w, -3.0 - L), tipm, "tail_tip",
              rot=(TAIL_UP, a, 0), origin=(0, 0.6, -3.0), emissive=s >= 2, name=f"tail_tip_{k}")
    if s >= 2:
        t.gem(t.tool, (0, 3.0, 4.82), 0.7, HALO, "brow_mark", rot=(0, 0, 45))
    halo(t, s, (0, 3.2, 1.6), 3.0)
    motes(t, s, tipm)
    if s >= 2:
        return t.pulse([tipm, HALO], 0.4)


# ====================================================================== Heavenly Tiger
def tiger(t, s):
    fur = [M("tig0", "FFC888", "F8A458", "E88030", "B05C1C", "703A10", accent="2A1E18"),
           M("tig1", "FFC07C", "F89A48", "E67424", "AC5214", "6E320A", accent="221812"),
           M("tig2", "FFD49A", "FAB468", "EE9440", "B86C24", "784414", accent="1A1210"),
           M("tig3", "FFFFFF", "F4F4F6", "E2E2E8", "C2C2CC", "8A8A96", accent="26283A"),
           M("tig4", "FFFFFF", "FBF8EE", "F0EAD6", "D6CCAE", "A0946E", accent="C89A34")][s]
    cream = M("tig_cream", "FFFFFF", "FBF6EE", "F0E6D6", "D2C4AA", "9C8E72")
    stripe = M("tig_stripe" + str(s), *(["3A2A20", "2A1E16", "1E1510", "140E0A", "0A0604"] if s < 4 else
                                        ["F2D488", "E2B84C", "C2962E", "8E6A1C", "5A420E"]))
    eye = EYE if s < 3 else G("tig_eye", "FFFFFF", "E4F6FF", "A8DEFF", "64B6F2", "2E80C8")
    t.add(t.tool, (-2.0, -1.4, -3.6), (2.0, 2.0, 2.6), fur, "body")
    t.add(t.tool, (-1.6, -1.6, -0.6), (1.6, 0.0, 2.8), cream, "belly")
    t.add(t.tool, (-2.1, 0.6, 2.2), (2.1, 3.8, 5.0), fur, "head")
    t.add(t.tool, (-1.2, 0.6, 4.8), (1.2, 2.2, 6.2), cream, "muzzle")
    t.add(t.tool, (-0.4, 1.9, 6.0), (0.4, 2.4, 6.4), M("tnose", "E6A0A0", "C47C7C", "9C5A5A", "723E3E", "4A2626"), "nose")
    eyes(t, 1.0, 2.8, 5.02, 0.6, eye)
    for sx in (1, -1):
        t.add(t.tool, (sx * 1.5 - 0.6, 3.6, 3.0), (sx * 1.5 + 0.6, 4.6, 3.8), fur, "ear", name=f"ear_{sx:+d}")
    for x, z in ((1.3, 1.6), (-1.3, 1.6), (1.3, -2.6), (-1.3, -2.6)):
        leg(t, x, z, -0.6, 3.6, 1.3, fur, "leg", hoof=cream if s < 3 else (GOLD if s == 4 else cream))
    tl = 4.0 + 0.5 * s
    t.add(t.tool, (-0.45, 0.6, -3.6 - tl), (0.45, 1.4, -3.6), fur, "tail", rot=(TAIL_UP, 0, 0), origin=(0, 1.0, -3.6))
    for k in range(2):
        t.add(t.tool, (-0.5, 0.55, -3.6 - tl * (0.35 + 0.3 * k)), (0.5, 1.45, -3.6 - tl * (0.35 + 0.3 * k) + 0.5),
              stripe, "tail_stripe", rot=(TAIL_UP, 0, 0), origin=(0, 1.0, -3.6), name=f"tail_stripe_{k}")
    t.add(t.tool, (-0.5, 0.55, -3.6 - tl - 1.4), (0.5, 1.45, -3.6 - tl), stripe if s < 3 else HALO, "tail_tip",
          rot=(TAIL_UP, 0, 0), origin=(0, 1.0, -3.6), emissive=s >= 3)
    for k, z in enumerate((-2.8, -1.4, 0.0, 1.4)[: 2 + min(s, 2)]):     # stripes over the back and flanks
        t.add(t.tool, (-2.05, -0.2, z), (2.05, 2.05, z + 0.45), stripe, "stripe", name=f"stripe_{k}")
    for sx in (1, -1):                                                  # forehead stripes
        t.add(t.tool, (sx * 0.9 - 0.3, 3.2, 3.0), (sx * 0.9 + 0.3, 3.85, 4.6), stripe, "head_stripe", name=f"head_stripe_{sx:+d}")
    if s >= 1:                                                          # cheek ruffs
        for sx in (1, -1):
            t.add(t.tool, (sx * 2.0 - 0.5, 0.8, 2.6), (sx * 2.0 + 0.5, 2.6, 4.4), cream, "ruff", rot=(0, sx * 15, 0),
                  origin=(sx * 2.0, 1.7, 3.5), name=f"ruff_{sx:+d}")
    if s >= 1:   # a gold collar with a bell talisman
        t.add(t.tool, (-1.9, 0.4, 2.0), (1.9, 1.1, 2.6), GOLD, "collar")
        t.gem(t.tool, (0, 0.2, 2.75), 0.8, HALO if s >= 2 else GOLD, "collar_gem", emissive=s >= 2)
    if s >= 2:   # brow mark (the king character as a stripe)
        t.add(t.tool, (-0.9, 3.0, 5.02), (0.9, 3.25, 5.12), M("brow", "3A2E26", "2A201A", "1E1612", "140E0C", "0A0606"), "brow")
    if s >= 3:   # cloud paws and small spirit wings
        for x, z in ((1.3, 1.6), (-1.3, 1.6), (1.3, -2.6), (-1.3, -2.6)):
            t.cloud(t.tool, (x, -4.3, z), 1.4, WHITE_JADE, "paw_cloud", parts=3, name=f"paw_cloud_{x:+.0f}_{z:+.0f}")
        for k in range(2 + (s - 3) * 2):
            t.add(t.tool, (1.6, 1.4, -1.6 + 0.6 * k), (1.6 + 3.2 + 0.8 * k, 1.9, -0.6 + 0.6 * k),
                  WHITE_JADE if k % 2 == 0 else HALO, "spirit_wing" + str(k % 2), rot=(0, 15, 25 + 15 * k),
                  origin=(1.6, 1.6, -1.0), mirror_into=t.tool, emissive=k % 2 == 1, name=f"spirit_wing_{k}")
    halo(t, s, (0, 3.2, 1.6), 3.2)
    motes(t, s, HALO)
    if s >= 2:
        return t.pulse([eye, HALO], 0.35)


# ====================================================================== Ancient Tortoise (Black Tortoise at the top)
def tortoise(t, s):
    shell = [M("sh0", "C8DCA0", "A2BE78", "7E9C56", "5C7A3C", "3A4E24", accent="5C7A3C"),
             M("sh1", "B6D69A", "8EBA72", "6A9A50", "4C7638", "2E4C20", accent="3A5E2A"),
             M("sh2", "9ED8B4", "72BE92", "4C9C72", "347A56", "1E4E36", accent="2A6448"),
             M("sh3", "7AC0A4", "52A082", "367E64", "245C48", "123A2C", accent="D6B24E"),
             M("sh4", "C4F5DE", "86DDB8", "52BE92", "36926E", "1E5F47", accent="E2B84C")][s]
    skin = M("tskin" + str(min(s, 3)), *(["D8D2A8", "BAB282", "989060", "746C44", "4C462A"] if s < 3 else
                                         ["B6C8C0", "92A89E", "70887E", "52665E", "323E3A"]))
    rim = GOLD if s >= 3 else M("shell_rim", "E6D8A8", "CCB880", "AA965C", "82703E", "544624")
    t.cone_plates(t.tool, (0, 3.4, 0), 5.0, 32, 8, 0.8, shell, "shell", detail="hex")
    t.disc(t.tool, (0, -0.2, 0), 5.2, 0.9, rim, "shell_rim", steps=2, facing="y")
    t.disc(t.tool, (0, -1.0, 0), 4.6, 1.0, skin, "plastron", steps=2, facing="y")
    t.add(t.tool, (-0.9, -0.8, 4.0), (0.9, 0.6, 6.0), skin, "neck", rot=(-15, 0, 0), origin=(0, -0.2, 4.0))
    t.add(t.tool, (-1.3, -0.2, 5.6), (1.3, 1.8, 8.0), skin, "head", detail="scales")
    eyes(t, 0.9, 1.1, 8.02, 0.55)
    for x, z in ((3.2, 2.6), (-3.2, 2.6), (3.2, -2.6), (-3.2, -2.6)):
        t.add(t.tool, (x - 1.0, -3.0, z - 1.0), (x + 1.0, -0.6, z + 1.0), skin, "leg", detail="scales",
              name=f"leg_{x:+.0f}_{z:+.0f}")
    t.add(t.tool, (-0.4, -0.8, -6.4), (0.4, -0.2, -4.6), skin, "tail")
    if s >= 1:   # moss and a jade stud on the crown
        t.gem(t.tool, (0, 3.6, 0), 1.2 + 0.2 * s, JADE if s < 3 else HALO, "crown_gem", rot=(0, 45, 0), emissive=s >= 2)
    if s >= 2:   # the companion serpent coiling over the shell (the Black Tortoise)
        snake = M("coil", "6A6A7E", "4E4E62", "383848", "262634", "141420") if s < 4 else \
            M("coil4", "E8F4FF", "BCD8F0", "8CB6E0", "5E8CC0", "345E8E")
        for k in range(7):
            a = 30 + 40 * k
            r = 4.6 - 0.25 * k
            x, z = r * math.sin(math.radians(a)), r * math.cos(math.radians(a))
            y = 0.6 + 0.45 * k
            t.add(t.tool, (x - 0.6, y - 0.6, z - 1.2), (x + 0.6, y + 0.6, z + 1.2), snake, "coil", rot=(0, a + 90, 0),
                  origin=(x, y, z), detail="scales", name=f"coil_{k}")
        t.add(t.tool, (-0.8, 4.2, -1.4), (0.8, 5.4, 0.6), snake, "coil_head", rot=(0, 160, 0), origin=(0, 4.8, -0.4))
        t.add(t.tool, (-0.9, 4.75, -0.3), (0.9, 5.05, -0.1), EYE, "coil_eyes", emissive=True, rot=(0, 160, 0),
              origin=(0, 4.8, -0.4))
    if s >= 3:   # peaks: a small mountain range on the shell
        for k, (x, z, h) in enumerate(((2.4, -1.0, 2.2), (-2.2, -1.4, 1.8), (1.0, 1.6, 1.6))):
            t.cone_plates(t.tool, (x, 2.2 + h, z), 1.2, 58, 4, 0.5, M("peak", "E6EEF0", "C6D2D6", "A2B2B8", "7E8E96",
                                                                         "52606A"), "peak", name=f"peak_{k}",
                          yaw0=45)
    if s >= 4:   # a tiny shrine on the summit
        t.add(t.tool, (-0.8, 5.0, -0.8), (0.8, 6.2, 0.8), GOLD, "shrine")
        t.cone_plates(t.tool, (0, 7.2, 0), 1.6, 30, 4, 0.4, M("shrine_roof", "6AD0A8", "44AE88", "2E8C6A", "1E6A4E",
                                                               "10442E"), "shrine_roof", yaw0=45)
    halo(t, s, (0, 1.0, 9.4), 2.4)
    motes(t, s, HALO, r=7.0)
    if s >= 2:
        return t.pulse([EYE, HALO] + ([JADE] if s == 2 else []), 0.35)


# ====================================================================== Jade Qilin
def qilin(t, s):
    hide = [M("qi0", "D6F4E4", "AEE2C8", "82C8A6", "5CA282", "38705A", accent="5CA282"),
            M("qi1", "C4F2DC", "92DCB8", "60C090", "409A6E", "246A4A", accent="3A8C62"),
            M("qi2", "B9F5DC", "74D9B2", "3FAE8A", "2A8068", "16503F", accent="2A8068"),
            M("qi3", "A8F0D4", "62D0A4", "34A27C", "24785C", "124A38", accent="D8B450"),
            M("qi4", "FFFFFF", "F0FBF4", "D6F2E2", "AEDCC4", "76AE92", accent="E2B84C")][s]
    flame = [M("qfl0", "FFF0D0", "F8DCA0", "E8BE70", "C0944A", "84622A"),
             G("qfl1", "FFF4D8", "FFE0A0", "FFC060", "E89838", "A8681C"),
             G("qfl2", "F0FFF8", "C0FFE6", "7CF0C4", "3CCB98", "188E66"),
             G("qfl3", "FFFFF0", "FFF0B0", "FFD86A", "F2B030", "B07A14"),
             G("qfl4", "FFFFFF", "F2FFFA", "C8FFEA", "86F0CC", "3CC498")][s]
    t.add(t.tool, (-1.6, -1.0, -3.0), (1.6, 1.8, 2.6), hide, "body", detail="scales")
    t.add(t.tool, (-1.0, 1.0, 2.0), (1.0, 4.4, 3.6), hide, "neck", rot=(25, 0, 0), origin=(0, 1.2, 2.6), detail="scales")
    t.add(t.tool, (-1.3, 3.8, 3.0), (1.3, 5.8, 5.4), hide, "head")
    t.add(t.tool, (-0.8, 3.9, 5.2), (0.8, 5.0, 6.8), hide, "snout")
    eyes(t, 0.8, 5.0, 5.42, 0.5)
    for x, z in ((1.0, 1.8), (-1.0, 1.8), (1.0, -2.4), (-1.0, -2.4)):
        leg(t, x, z, -0.6, 4.2, 0.75, hide, "leg", hoof=GOLD if s >= 1 else M("hoof", "6A5A4A", "4E4236", "3A3028",
                                                                               "28201A", "16120E"))
    na = [1, 2, 2, 3, 3][s]                          # antlers: tines grow with the stage
    for sx in (1, -1):
        base = (sx * 0.7, 5.6, 3.8)
        t.add(t.tool, (base[0] - 0.22, 5.6, base[2] - 0.22), (base[0] + 0.22, 7.6 + 0.4 * s, base[2] + 0.22),
              GOLD if s >= 2 else WHITE_JADE, "antler", rot=(-20, 0, sx * -20), origin=base, name=f"antler_{sx:+d}")
        for k in range(na):
            y = 6.4 + 0.8 * k
            t.add(t.tool, (base[0] - 0.18, y, base[2] - 0.18), (base[0] + 0.18, y + 1.4, base[2] + 0.18),
                  GOLD if s >= 2 else WHITE_JADE, "tine", rot=(-20 + 35 * (k % 2 * 2 - 1), 0, sx * -55),
                  origin=(base[0] + sx * 0.4 * (k + 1), y, base[2] - 0.3 * k), name=f"tine_{sx:+d}_{k}")
    nm = 3 + s                                       # mane flames along the neck and back
    for k in range(nm):
        z = 3.2 - 1.2 * k
        y = 4.6 - 0.55 * k if k < 3 else 1.8
        t.add(t.tool, (-0.25, y, z - 0.6), (0.25, y + 1.4 + 0.15 * s, z + 0.4), flame, "mane", rot=(-30, 0, 0),
              origin=(0, y, z), emissive=s >= 1, name=f"mane_{k}")
    for k in range(1 + min(s, 3)):                   # tail flame
        t.add(t.tool, (-0.35, 0.6, -6.2 + 0.4 * k), (0.35, 1.4, -3.0), flame, "tail_flame", rot=(-25 - 12 * k, 0, 0),
              origin=(0, 1.0, -3.0), emissive=s >= 1, name=f"tail_flame_{k}")
    if s >= 3:   # flame curls at the knees
        for x, z in ((1.0, 1.8), (-1.0, 1.8), (1.0, -2.4), (-1.0, -2.4)):
            t.add(t.tool, (x - 0.2, -2.6, z - 1.2), (x + 0.2, -1.6, z + 0.2), flame, "knee_flame", rot=(-25, 0, 0),
                  origin=(x, -2.0, z), emissive=True, name=f"knee_flame_{x:+.0f}_{z:+.0f}")
    halo(t, s, (0, 5.2, 2.4), 3.0)
    motes(t, s, flame)
    if s >= 1:
        return t.flicker([flame], 0.4)


# ====================================================================== Void Spirit
def void_spirit(t, s):
    core = [G("vo0", "E8DCFF", "CDB6F8", "A88AE8", "7E60C4", "54388E"),
            G("vo1", "F0E6FF", "D8C4FF", "B494F5", "8A64D8", "5C3AA4"),
            G("vo2", "F6F0FF", "E0D0FF", "BE9EFF", "9268EC", "6038B8"),
            G("vo3", "FFFFFF", "ECE0FF", "CCB4FF", "A47EF5", "7048CC"),
            G("vo4", "FFFFFF", "F6F2FF", "E4DAFF", "C4B0FF", "9A80EC")][s]
    robe = M("void_robe" + str(min(s, 3)), *(["5A4A7A", "443862", "322A4C", "221C36", "141022"] if s < 4 else
                                             ["E8E2F6", "C8BEE4", "A498CC", "7C70AA", "50467A"]))
    t.cone_plates(t.tool, (0, 4.6, 0), 3.6, 68, 8, 0.5, robe, "robe", detail="weave")
    t.add(t.tool, (-1.8, 1.6, -1.8), (1.8, 5.2, 1.8), robe, "hood", detail="weave")
    t.add(t.tool, (-1.3, 2.2, 1.7), (1.3, 4.4, 1.85), M("void_face", "2A2040", "1E1630", "140E22", "0C0816", "06040C"),
          "face")
    eyes(t, 0.6, 3.4, 1.95, 0.55, core)
    t.gem(t.tool, (0, 0.6, 0), 2.4 + 0.35 * s, core, "core", rot=(35, 45, 0))
    n = s + 2                                        # orbiting shards
    for k in range(n):
        a = 360.0 * k / n
        r = 4.2 + 0.3 * s
        x, z = r * math.cos(math.radians(a)), r * math.sin(math.radians(a))
        y = 1.2 + 1.2 * math.sin(math.radians(2 * a))
        t.add(t.tool, (x - 0.35, y - 1.0, z - 0.35), (x + 0.35, y + 1.0, z + 0.35), core, "shard", rot=(20, a, 30),
              origin=(x, y, z), detail="facet", emissive=True, name=f"shard_{k}")
    for k in range(2 + s):                           # trailing wisps below the robe
        a = 360.0 * k / (2 + s) + 15
        x, z = 1.6 * math.cos(math.radians(a)), 1.6 * math.sin(math.radians(a))
        t.add(t.tool, (x - 0.3, -4.2 - 0.3 * s, z - 0.3), (x + 0.3, -0.8, z + 0.3), robe, "wisp", rot=(0, 0, 12),
              origin=(x, -0.8, z), name=f"wisp_{k}")
    if s >= 2:
        t.crescent(t.tool, (0, 0.6, 0), 5.6, 0.4, 0.3, core, "ring", start=0, end=360, segs=10, facing="x",
                   emissive=True)
    if s >= 3:
        t.crescent(t.tool, (0, 0.6, 0), 6.2, 0.4, 0.3, GOLD if s == 4 else core, "ring2", start=0, end=360, segs=10,
                   emissive=s < 4)
    if s >= 4:   # a crown of shards
        for k in range(5):
            a = 72 * k
            x, z = 1.4 * math.cos(math.radians(a)), 1.4 * math.sin(math.radians(a))
            t.add(t.tool, (x - 0.25, 5.2, z - 0.25), (x + 0.25, 7.0, z + 0.25), HALO, "crown", rot=(0, a, 10),
                  origin=(x, 5.2, z), emissive=True, name=f"crown_{k}")
    return t.pulse([core], 0.35 + 0.05 * s)


CREATURES = {"spirit_serpent": serpent, "phoenix": phoenix, "celestial_fox": fox, "heavenly_tiger": tiger,
             "ancient_tortoise": tortoise, "jade_qilin": qilin, "void_spirit": void_spirit}


def staged(fn, s):
    return lambda t: fn(t, s)


def register(keys):
    """Adds companion.<key>.s<n> to assets.yml (after companion.<key>) and the specification, if missing."""
    yml = forge.ASSETS_YML.read_text(encoding="utf-8")
    spec_p = forge.ROOT / "docs" / "ASSET_SPECIFICATION.md"
    spec = spec_p.read_text(encoding="utf-8")
    rows = []
    for key in keys:
        anchor = next(l for l in yml.splitlines() if l.startswith(f"  companion.{key}:"))
        add = [f'  companion.{key}.s{s}: {{placeholder: {anchor.split("placeholder: ")[1].split(",")[0]}, model: ""}}'
               for s in range(5) if f"  companion.{key}.s{s}:" not in yml]
        if add:
            yml = yml.replace(anchor + "\n", anchor + "\n" + "\n".join(add) + "\n", 1)
        for s in range(5):
            if f"| `companion.{key}.s{s}` |" not in spec:
                rows.append(f"| `companion.{key}.s{s}` | {key.replace('_', ' ').title()}, {STAGES[s].title()} stage "
                            f"(follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |")
    forge.ASSETS_YML.write_text(yml, encoding="utf-8")
    if rows:
        head = ("\n\n## 18. Spirit companion stages (2026-12-14)\n\n`Companions.follow` shows "
                "`companion.<key>.s<stage>` at the player's shoulder (falls back to `companion.<key>`). Built by "
                "`art/assets/companions.py`; creatures face +z.\n\n| ID | Purpose | Kind | Status |\n|---|---|---|---|\n")
        spec = spec.rstrip() + (head if "## 18. Spirit companion stages" not in spec else "\n") + "\n".join(rows) + "\n"
        spec_p.write_text(spec, encoding="utf-8")


if __name__ == "__main__":
    keys = sys.argv[1:] or list(CREATURES)
    register(keys)
    for key in keys:
        fn = CREATURES[key]
        for s in range(5):
            forge.build(f"companion.{key}.s{s}", "companions", staged(fn, s), size=128)
        forge.build(f"companion.{key}", "companions", staged(fn, 2), size=128)
        for part in ANIMATED.get(key, ()):
            for s in range(5):
                forge.build(f"companion.{key}.s{s}.{part}", "companion_parts", parted(fn, s, part), size=128)
        print(key, "done")
    register_parts()
    forge.write_registry()
