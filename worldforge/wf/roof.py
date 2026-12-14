"""East-Asian roofs from a drawn cross-section.

A roof is described the way a builder draws it, not by a size parameter:

* `profile`: the roof's cross-section, one height per block going inward from the eave line, in HALF blocks
  (so [0, 0, 1, 2, 3, 5, 7, 9, 12] is a concave section: nearly flat at the eave, steep at the ridge).
* `lift` / `lift_run`: how many half blocks the eave rises at the corners, and over how many blocks.
* `flare`: how far the plan is pulled out diagonally at the corners (the flying eave).
* `kind`: "hip" (庑殿), "xieshan" (歇山, hip-and-gable), "gable" (悬山) or "tent" (攒尖, pyramidal).

The surface is emitted as slabs, stairs and full blocks at half-block precision, with an optional rib course
(alternate tile rows raised half a block), an under-eave soffit, hip ridges, a main ridge and gable walls.
All coordinates are local to the frame: x is the long axis (ridge direction), z the depth, y=0 is the eave plate.
"""
from __future__ import annotations

from dataclasses import dataclass, field

from . import blocks
from .blocks import bid


def family(base: str) -> dict:
    """full / slab / stairs / wall block names of a material."""
    out = {"full": base}
    stems = [base, base[:-1] if base.endswith("s") else base, base.replace("_planks", ""),
             base.replace("_block", ""), base.replace("tiles", "tile").replace("bricks", "brick")]
    for kind in ("slab", "stairs", "wall"):
        for s in stems:
            if blocks.exists(f"{s}_{kind}"):
                out[kind] = f"{s}_{kind}"
                break
    return out


@dataclass
class RoofStyle:
    tile: str = "dark_prismarine"
    rib: str | None = "dark_prismarine"         # material of the raised rib rows (None = no ribs)
    rib_period: int = 2
    soffit: str = "spruce_planks"               # under-eave layer (rafters)
    soffit_depth: int = 3                       # how many blocks in from the edge the soffit is laid
    fascia: str | None = None                   # the outermost eave course (None = same as tile)
    ridge: str = "polished_blackstone_bricks"   # main ridge and hip ridges
    hip: str | None = None                      # hip ridge material (None = ridge)
    gable: str = "calcite"                      # gable wall
    gable_trim: str = "mangrove_planks"         # bargeboard under the gable verge
    accent: str = "gold_block"


@dataclass
class Roof:
    a: int                      # half length along x: eave columns run -a..a
    b: int                      # half depth along z
    profile: list[int]          # cross-section, half blocks per block inward from the eave
    kind: str = "hip"
    lift: int = 6               # corner rise in half blocks
    lift_run: int = 8           # blocks over which the eave rises toward a corner
    lift_power: float = 2.0
    flare: int = 3              # length of the corner horn along the diagonal (0 = none)
    horn_rise: int = 2          # half blocks the horn climbs per diagonal step
    bulge: int = 3              # the last `bulge` eave columns at each corner reach one block further out
    ridge_crest: bool = True
    gable_inset: int = 6        # xieshan: distance from the end eave to the gable wall
    gable_overhang: int = 1     # how far the upper roof projects past the gable wall
    ring: int | None = None     # only the outer `ring` blocks of the roof (a lower eave around a storey)
    light: bool = False         # small roofs: hips are a raised rib instead of a ridge wall, low ridge, no horn tips
    style: RoofStyle = field(default_factory=RoofStyle)

    # ---------------------------------------------------------------- geometry
    def _p(self, d: int) -> int:
        p = self.profile
        if d <= 0:
            return p[0]
        if d >= len(p) - 1:
            return p[-1] + (d - (len(p) - 1)) * max(2, p[-1] - p[-2])
        return p[d]

    def _dists(self, x: int, z: int) -> tuple[int, int]:
        return self.a - abs(x), self.b - abs(z)

    def _lift(self, e: float) -> int:
        c = max(0.0, 1.0 - e / self.lift_run)
        return int(round(self.lift * c ** self.lift_power))

    def _inside(self, dx: int, dz: int) -> bool:
        d = min(dx, dz)
        if d >= 0:
            return True
        if self.kind == "gable" or self.flare <= 0:
            return False
        if dx < 0 and dz < 0:                       # the horn: a 2-wide diagonal
            return abs(dx - dz) <= 1 and max(-dx, -dz) <= self.flare
        return d == -1 and max(dx, dz) < self.bulge

    def column(self, x: int, z: int):
        """(lo, top, facing, d, tag) in half blocks, or None outside the roof.
        lo is the surface height at the outer edge of the column and top at the inner edge.
        tag: "" | "hip" | "horn"."""
        dx, dz = self._dists(x, z)
        kind = self.kind
        if kind == "gable" and dx < 0:
            return None
        if not self._inside(dx, dz):
            return None
        gx = self.a - self.gable_inset          # |x| of the gable wall (xieshan)
        side_ok = kind in ("hip", "tent") or (kind == "xieshan" and abs(x) > gx + self.gable_overhang)
        if dx < 0 and dz < 0:
            k = max(-dx, -dz)
            h = self._p(0) + self.lift + self.horn_rise * k
            return h, h, ("north" if z > 0 else "south"), -k, "horn"
        if side_ok and dx < dz:
            d, e, facing = dx, dz, ("west" if x > 0 else "east")
        else:
            d, e, facing = dz, (dx if side_ok else None), ("north" if z > 0 else "south")
        if kind == "xieshan" and not side_ok:
            # the upper roof between the gables: its eave still lifts toward the corners
            e = dx if dz < self.gable_inset - self.gable_overhang else None
        if self.ring is not None and d > self.ring:
            return None
        lift = self._lift(max(e, 0)) if e is not None else 0
        lo, top = self._p(d) + lift, self._p(d + 1) + lift
        if d < 0:
            lo = top = self._p(0) + lift
        tag = "hip" if side_ok and d >= 0 and 0 <= dz - dx <= 1 else ""
        return lo, top, facing, d, tag

    def height(self) -> int:
        """Ridge height in half blocks."""
        return self._p((min(self.a, self.b) if self.kind in ("hip", "tent") else self.b) + 1)

    # ---------------------------------------------------------------- emission
    def build(self, f, y: int = 0) -> None:
        st = self.style
        tile, rib, soff = family(st.tile), family(st.rib or st.tile), family(st.soffit)
        fascia = family(st.fascia) if st.fascia else None
        hipf = family(st.hip or st.ridge)
        reach = self.flare + 1
        cols = {}
        for x in range(-self.a - reach, self.a + reach + 1):
            for z in range(-self.b - reach, self.b + reach + 1):
                c = self.column(x, z)
                if c:
                    lo, top, facing, d, tag = c
                    along = x if facing in ("north", "south") else z
                    is_rib = st.rib is not None and along % st.rib_period == 0 and tag == "" and not self.light
                    bump = 1 if is_rib else 0
                    cols[(x, z)] = (lo + bump, top + bump, facing, d, tag, is_rib)
        for (x, z), (lo, top, facing, d, tag, is_rib) in cols.items():
            fam = rib if is_rib else tile
            if fascia and d <= 0 and tag != "horn":
                fam = fascia
            if tag == "horn":
                fam = tile if self.light else hipf
            # watertight: reach down to the lowest neighbouring surface
            nmin = top
            for nx, nz in ((x + 1, z), (x - 1, z), (x, z + 1), (x, z - 1)):
                n = cols.get((nx, nz))
                if n:
                    nmin = min(nmin, n[1])
            base = max(min(lo, top - 1, nmin), top - 6)
            if tag == "horn":
                base = top - 2
            stair = facing if (top - lo == 2 and lo % 2 == 0 and base == lo and tag == "") else None
            self._halves(f, x, y, z, base, top, fam, stair)
            if tag == "horn":
                continue
            if 0 <= d <= st.soffit_depth:
                self._halves(f, x, y, z, base - 2, base, soff, None, soft=True)
            elif d < 0:
                self._halves(f, x, y, z, base - 1, base, soff, None, soft=True)
            if tag == "hip":
                if self.light:
                    self._halves(f, x, y, z, top, top + 1, rib, None)
                else:
                    self._halves(f, x, y, z, top, top + 2, hipf, None)
        self._horn_tips(f, y, cols)
        if self.kind == "xieshan":
            self._gables(f, y)
        if self.ring is None:
            self._ridge(f, y)

    def _horn_tips(self, f, y, cols) -> None:
        """The last block of each corner horn carries an accent finial."""
        if self.flare <= 0 or self.kind == "gable" or self.light:
            return
        st = self.style
        for sx in (-1, 1):
            for sz in (-1, 1):
                x, z = sx * (self.a + self.flare), sz * (self.b + self.flare)
                c = cols.get((x, z))
                if c:
                    f.set(x, y + (c[1] + 1) // 2, z, st.accent)

    def _gables(self, f, y) -> None:
        st = self.style
        gx = self.a - self.gable_inset
        skirt = self._p(self.gable_inset - self.gable_overhang)        # where the side skirt meets the wall
        wall, trim = family(st.gable), family(st.gable_trim)
        for sx in (-1, 1):
            x = sx * gx
            for z in range(-self.b + 1, self.b):
                under = self._p(self.b - abs(z))                        # underside of the upper roof here
                if under <= skirt:
                    continue
                self._halves(f, x, y, z, skirt - 2, under - 2, wall, None)
                self._halves(f, x, y, z, max(skirt - 2, under - 4), under, trim, None, soft=True)
            apex = self._p(self.b) - 2
            if apex - skirt >= 8:                                       # a gold emblem hung in the gable
                ey = y + (skirt + apex) // 4
                for dz, dy in ((0, 0), (0, 1), (-1, 0), (1, 0), (0, -1)):
                    f.set(x + sx, ey + dy, dz, st.accent if (dz, dy) == (0, 0) else st.gable_trim)
            # the bargeboard: one course under the verge, on the outer edge of the upper roof
            xv = sx * (gx + self.gable_overhang)
            for z in range(-self.b + 1, self.b):
                dz = self.b - abs(z)
                lo, top = self._p(dz), self._p(dz + 1)
                if lo <= skirt:
                    continue
                self._halves(f, xv, y, z, lo - 2, min(lo, top - 1), trim, None, soft=True)

    def _ridge(self, f, y) -> None:
        st = self.style
        rf = family(st.ridge)
        if self.kind in ("hip", "tent"):
            half = self.a - self.b
            top = self._p(min(self.a, self.b) + 1)
        elif self.kind == "xieshan":
            half = self.a - self.gable_inset + self.gable_overhang
            top = self._p(self.b + 1)
        else:
            half = self.a
            top = self._p(self.b + 1)
        if half <= 0:
            # a tent roof: a stacked finial on the apex
            for k, b in enumerate([rf["full"], rf.get("wall", rf["full"]), st.accent, "lightning_rod"]):
                f.set(0, y + top // 2 + k, 0, b)
            return
        if self.light:                                      # a low ridge with a small upturn at each end
            for x in range(-half, half + 1):
                self._halves(f, x, y, 0, top - 1, top + 1, rf, None)
            for sx in (-1, 1):
                self._halves(f, sx * half, y, 0, top + 1, top + 2, rf, None)
            return
        for x in range(-half, half + 1):
            self._halves(f, x, y, 0, top - 1, top + 2, rf, None)
            if self.ridge_crest and "wall" in rf and abs(x) < half - 1:
                f.set(x, y + (top + 2 + 1) // 2, 0, rf["wall"])
        # ridge ends (chiwen): rising inward-curling stacks
        for sx in (-1, 1):
            x = sx * half
            self._halves(f, x, y, 0, top + 2, top + 5, rf, None)
            self._halves(f, x - sx, y, 0, top + 2, top + 3, rf, None)
            f.set(x, y + (top + 5 + 1) // 2, 0, f"{rf['stairs']}[facing={'east' if sx > 0 else 'west'},half=bottom]"
                  if "stairs" in rf else rf["full"])
        f.set(0, y + (top + 2 + 1) // 2, 0, st.accent)

    @staticmethod
    def _halves(f, x, y, z, u0: int, u1: int, fam: dict, stair_facing, soft: bool = False) -> None:
        """Fills the half-block range [u0, u1) of a column with a material (full blocks, slabs or one stair)."""
        put = f.soft if soft else f.set
        if u1 <= u0:
            return
        if stair_facing and u1 - u0 == 2 and u0 % 2 == 0 and "stairs" in fam:
            put(x, y + u0 // 2, z, f"{fam['stairs']}[facing={stair_facing},half=bottom]")
            return
        for cy in range(u0 // 2, (u1 + 1) // 2):
            low, high = u0 <= 2 * cy < u1, u0 <= 2 * cy + 1 < u1
            if (low and high) or ((low or high) and "slab" not in fam):
                put(x, y + cy, z, fam["full"])
            elif low:
                put(x, y + cy, z, f"{fam['slab']}[type=bottom]")
            elif high:
                put(x, y + cy, z, f"{fam['slab']}[type=top]")
