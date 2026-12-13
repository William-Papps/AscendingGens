package com.ascendinggens.world;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.BlockFace;

/**
 * Reusable Chinese-architecture components for world builders (docs/BUILDING_STANDARDS.md): terraces with
 * balustrades and stairs, column-and-wall halls with set-back walls, bracket rows, and concave hip-and-gable roofs
 * with upturned flying corners and ridge ornaments. Coordinates are absolute; everything goes through a Placer so
 * the same components serve the spawn, the zones and future areas.
 *
 * Build order follows the craft: platform, columns, brackets and beams, roof, ridge and ornament, then walls.
 */
public final class Architecture {

    /** Writes blocks (the builder's own set/data, so it respects its batching and decoration rules). */
    public interface Placer {
        void set(int x, int y, int z, Material m);

        void data(int x, int y, int z, BlockData d);
    }

    /** A palette for one building: roof body, roof edge, ridge, columns, beam, wall, wall base, lattice, trim. */
    public record Palette(Material roof, Material eave, Material ridge, Material column, Material beam,
                          Material beamPaint, Material wall, Material wallBase, Material lattice, Material trim,
                          Material bracket) {}

    /** Celestial jade-roofed temple: teal tiles, red columns, white plaster, gold trim. */
    public static final Palette CELESTIAL = new Palette(Material.DARK_PRISMARINE, Material.PRISMARINE_BRICKS,
            Material.POLISHED_BLACKSTONE_BRICKS, Material.STRIPPED_MANGROVE_LOG, Material.STRIPPED_MANGROVE_WOOD,
            Material.WARPED_PLANKS, Material.WHITE_TERRACOTTA, Material.STRIPPED_DARK_OAK_WOOD,
            Material.DARK_OAK_TRAPDOOR, Material.GOLD_BLOCK, Material.DARK_OAK_STAIRS);

    /** Dark-tiled secondary buildings (sect halls, towers): deepslate tiles, blackstone ridges, red columns. */
    public static final Palette SECT = new Palette(Material.DEEPSLATE_TILES, Material.POLISHED_DEEPSLATE,
            Material.POLISHED_BLACKSTONE_BRICKS, Material.STRIPPED_MANGROVE_LOG, Material.STRIPPED_MANGROVE_WOOD,
            Material.WARPED_PLANKS, Material.WHITE_TERRACOTTA, Material.STRIPPED_DARK_OAK_WOOD,
            Material.DARK_OAK_TRAPDOOR, Material.GOLD_BLOCK, Material.DARK_OAK_STAIRS);

    /** Mountain sanctuaries (the Mine): patina-copper tiles, dark timber, calcite walls, spruce brackets. */
    public static final Palette MOUNTAIN = new Palette(Material.WAXED_OXIDIZED_CUT_COPPER, Material.WAXED_WEATHERED_CUT_COPPER,
            Material.POLISHED_BLACKSTONE_BRICKS, Material.STRIPPED_DARK_OAK_LOG, Material.STRIPPED_SPRUCE_WOOD,
            Material.WAXED_OXIDIZED_COPPER, Material.CALCITE, Material.STONE_BRICKS, Material.SPRUCE_TRAPDOOR,
            Material.GOLD_BLOCK, Material.SPRUCE_STAIRS);

    private final Placer p;

    public Architecture(Placer placer) {
        this.p = placer;
    }

    // ---------------------------------------------------------------- terraces

    /**
     * A stone terrace (台基): a rectangle raised h blocks with a polished edge course, a balustrade on top and a gap
     * in the balustrade at the front (+z side when frontZ > 0) for stairs.
     */
    public void terrace(int x0, int z0, int x1, int z1, int y0, int h, int gapHalf, boolean frontPlusZ) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            for (int y = y0; y < y0 + h; y++) p.set(x, y, z, edge
                    ? (y == y0 + h - 1 ? Material.POLISHED_ANDESITE : ((x + y + z) % 5 == 0 ? Material.MOSSY_STONE_BRICKS : Material.STONE_BRICKS))
                    : Material.STONE_BRICKS);
            p.set(x, y0 + h - 1, z, edge ? Material.POLISHED_ANDESITE : Material.SMOOTH_STONE);
            if (edge) {
                int front = frontPlusZ ? z1 : z0;
                int mid = (x0 + x1) / 2;
                boolean gap = z == front && Math.abs(x - mid) <= gapHalf;
                // a balustrade: posts every four blocks with a low rail between them (not crenellations)
                boolean post = Math.floorMod(x - x0, 4) == 0 && (z == z0 || z == z1) || Math.floorMod(z - z0, 4) == 0 && (x == x0 || x == x1);
                if (!gap) p.set(x, y0 + h, z, post ? Material.DIORITE_WALL : Material.DIORITE_SLAB);
            }
        }
    }

    /** A straight flight of stairs climbing from (x, y0, zStart) by `rise` blocks toward -z (dir -1) or +z (dir 1). */
    public void stairs(int cx, int halfW, int y0, int zStart, int rise, int dir, Material stair, Material fill) {
        BlockFace facing = dir < 0 ? BlockFace.NORTH : BlockFace.SOUTH;
        for (int k = 0; k < rise; k++) {
            int z = zStart + dir * k;
            for (int x = cx - halfW; x <= cx + halfW; x++) {
                for (int y = y0 - 1; y < y0 + k; y++) p.set(x, y, z, fill);
                Stairs s = (Stairs) stair.createBlockData();
                s.setFacing(facing);
                p.data(x, y0 + k, z, s);
            }
            // balustrade cheeks
            p.set(cx - halfW - 1, y0 + k, z, Material.STONE_BRICKS);
            p.set(cx + halfW + 1, y0 + k, z, Material.STONE_BRICKS);
            p.set(cx - halfW - 1, y0 + k + 1, z, Material.DIORITE_WALL);
            p.set(cx + halfW + 1, y0 + k + 1, z, Material.DIORITE_WALL);
        }
    }

    // ---------------------------------------------------------------- halls

    /**
     * A hall body: columns on a bay grid at the footprint's edge, walls set back one block behind the column line,
     * a dark base course, white plaster with lattice windows, a red beam ring and a painted band over the columns,
     * and a bracket row under the eaves. Returns the y just above the bracket row (where the roof starts).
     *
     * @param bay   bay width (column spacing)
     * @param doorHalf half-width of the open front door (front = +z side when frontPlusZ)
     */
    public int hall(int x0, int z0, int x1, int z1, int y, int height, int bay, int doorHalf, boolean frontPlusZ,
                    Palette pal) {
        int cx = (x0 + x1) / 2;
        // floor
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) p.set(x, y, z, Material.POLISHED_DEEPSLATE);
        // columns on the outer line, every `bay` blocks from the centre outwards
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
            if (!ex && !ez) continue;
            boolean onGrid = (ex && ez) || (ez && Math.floorMod(x - cx + bay / 2, bay) == 0) || (ex && Math.floorMod(z - z0, bay) == 0);
            if (!onGrid) continue;
            p.set(x, y, z, Material.POLISHED_ANDESITE);                  // plinth
            for (int k = 1; k <= height; k++) p.set(x, y + k, z, pal.column());
        }
        // set-back walls
        int wx0 = x0 + 1, wx1 = x1 - 1, wz0 = z0 + 1, wz1 = z1 - 1;
        int front = frontPlusZ ? wz1 : wz0;
        for (int x = wx0; x <= wx1; x++) for (int z = wz0; z <= wz1; z++) {
            boolean ex = x == wx0 || x == wx1, ez = z == wz0 || z == wz1;
            if (!ex && !ez) continue;
            for (int k = 1; k <= height; k++) {
                boolean door = z == front && Math.abs(x - cx) <= doorHalf && k <= Math.min(height - 2, 6);
                if (door) { p.set(x, y + k, z, Material.AIR); continue; }
                boolean post = (ex && ez) || (ez && Math.floorMod(x - cx + bay / 2, bay) == 0) || (ex && Math.floorMod(z - z0, bay) == 0);
                Material m;
                if (post) m = pal.column();
                else if (k <= 2) m = pal.wallBase();
                else if (k >= 4 && k <= height - 3) m = Material.DARK_OAK_FENCE;    // lattice window
                else m = pal.wall();
                p.set(x, y + k, z, m);
            }
        }
        // door frame: gold lintel and a name board
        for (int x = cx - doorHalf - 1; x <= cx + doorHalf + 1; x++) {
            int lintel = y + Math.min(height - 2, 6) + 1;
            p.set(x, lintel, front, pal.trim());
        }
        // beam ring and painted band over the column tops, then the bracket row
        int top = y + height;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
            if (!ex && !ez) continue;
            p.set(x, top + 1, z, pal.beam());
            p.set(x, top + 2, z, pal.beamPaint());
        }
        brackets(x0 - 1, z0 - 1, x1 + 1, z1 + 1, top + 2, pal);
        return top + 3;
    }

    /** One stepped corbel row (斗拱) around a rectangle: upside-down stairs facing inward, so the eave floats. */
    public void brackets(int x0, int z0, int x1, int z1, int y, Palette pal) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
            if (!ex && !ez) continue;
            BlockFace in = z == z0 ? BlockFace.SOUTH : z == z1 ? BlockFace.NORTH : x == x0 ? BlockFace.EAST : BlockFace.WEST;
            Stairs s = (Stairs) pal.bracket().createBlockData();
            s.setFacing(in);
            s.setHalf(Bisected.Half.TOP);
            p.data(x, y, z, s);
        }
    }

    /**
     * A tiered tower (楼阁): `storeys` square storeys shrinking by one block each, every storey with an eave skirt, and
     * a pyramidal hip roof on top. Returns the y of the top storey's floor (for a bell or a lamp inside it).
     */
    public int tower(int cx, int cz, int y, int half, int storeys, Palette pal) {
        return tower(cx, cz, y, half, storeys, 1, pal);
    }

    /** A tower whose storeys narrow by one block every `shrinkEvery` storeys (2 for a tall pagoda). */
    public int tower(int cx, int cz, int y, int half, int storeys, int shrinkEvery, Palette pal) {
        int floor = y;
        for (int k = 0; k < storeys; k++) {
            int h = Math.max(1, half - k / shrinkEvery);
            int roofY = hall(cx - h, cz - h, cx + h, cz + h, floor, 4, 2 * h, 0, true, pal);
            if (k < storeys - 1) {
                int top = eave(cx, cz, roofY, h + 2, h + 2, 2, pal);
                floor = top - 1;
            } else {
                roof(cx, cz, roofY, h + 2, h + 2, 0, pal);
                return floor + 1;
            }
        }
        return floor + 1;
    }

    /**
     * An open pavilion (亭): columns on plinths at the corners and on a bay grid, a beam ring, brackets and a roof, no
     * walls (a well house, a rest stop, a lookout). Returns the roof's ridge y.
     */
    public int pavilion(int cx, int cz, int y, int half, int height, Palette pal) {
        int x0 = cx - half, x1 = cx + half, z0 = cz - half, z1 = cz + half;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
            if (!ex && !ez) continue;
            boolean post = ex && ez;          // corner columns only: the sides stay open to the view
            if (post) {
                p.set(x, y, z, Material.CHISELED_STONE_BRICKS);
                for (int k = 1; k <= height; k++) p.set(x, y + k, z, pal.column());
            }
            p.set(x, y + height + 1, z, pal.beam());
            p.set(x, y + height + 2, z, pal.beamPaint());
        }
        brackets(x0 - 1, z0 - 1, x1 + 1, z1 + 1, y + height + 2, pal);
        return roof(cx, cz, y + height + 3, half + 2, half + 2, 0, pal);
    }

    /**
     * A paifang (牌坊): a ceremonial gateway over a path, two columns on plinths, a double lintel with a gold name
     * plaque and a small hip-and-gable roof with flying corners. spansX: the gate spans x (the path runs along z);
     * otherwise it spans z (the path runs along x), built through an axis-swapped placer.
     */
    public void paifang(int cx, int cz, boolean spansX, int y, int span, int height, Palette pal) {
        Architecture a = spansX ? this : swapped(cx, cz);
        Placer q = a.p;
        for (int s = -1; s <= 1; s += 2) {
            int x = cx + s * span;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) q.set(x + dx, y, cz + dz, Material.CHISELED_STONE_BRICKS);
            for (int k = 1; k <= height; k++) q.set(x, y + k, cz, pal.column());
            q.set(x, y + 1, cz - 1, Material.STONE_BRICK_STAIRS);
            q.set(x, y + 1, cz + 1, Material.STONE_BRICK_STAIRS);
        }
        for (int x = cx - span - 1; x <= cx + span + 1; x++) {
            q.set(x, y + height - 2, cz, pal.beam());
            q.set(x, y + height, cz, pal.beam());
            q.set(x, y + height + 1, cz, pal.beamPaint());
        }
        for (int x = cx - 1; x <= cx + 1; x++) q.set(x, y + height - 1, cz, pal.trim());          // the name plaque
        a.roof(cx, cz, y + height + 2, span + 2, 1, span - 1, pal);
    }

    /** This builder seen through a placer that swaps x and z about (cx, cz), turning stair facings to match. */
    private Architecture swapped(int cx, int cz) {
        Placer base = p;
        return new Architecture(new Placer() {
            public void set(int x, int y, int z, Material m) { base.set(cx + (z - cz), y, cz + (x - cx), m); }

            public void data(int x, int y, int z, BlockData d) {
                if (d instanceof org.bukkit.block.data.Directional dir) {
                    BlockFace f = dir.getFacing();
                    dir.setFacing(switch (f) {
                        case NORTH -> BlockFace.WEST;
                        case SOUTH -> BlockFace.EAST;
                        case EAST -> BlockFace.SOUTH;
                        case WEST -> BlockFace.NORTH;
                        default -> f;
                    });
                }
                base.data(cx + (z - cz), y, cz + (x - cx), d);
            }
        });
    }

    // ---------------------------------------------------------------- roofs

    /**
     * A concave hip-and-gable roof (歇山) over the rectangle centred on (cx, cz) with half sizes (hx, hz), eave at y0.
     * The slope is shallow at the eave (two blocks in per block up) and steep near the ridge (one in per one up); the
     * eave corners lift and throw a two-block flying tip out on the diagonal; the ridge runs along x and ends in gable
     * faces (ridgeHalf > 0) with gold ornaments. Returns the ridge's y.
     */
    public int roof(int cx, int cz, int y0, int hx, int hz, int ridgeHalf, Palette pal) {
        return roof(cx, cz, y0, hx, hz, ridgeHalf, 0, pal);
    }

    /** A lower eave skirt (腰檐) of a double-eave building: only the first `layers` layers, no ridge. */
    public int eave(int cx, int cz, int y0, int hx, int hz, int layers, Palette pal) {
        return roof(cx, cz, y0, hx, hz, 0, layers, pal);
    }

    private int roof(int cx, int cz, int y0, int hx, int hz, int ridgeHalf, int layers, Palette pal) {
        int[] insetZ = profile(hz);
        if (layers > 0) insetZ = java.util.Arrays.copyOf(insetZ, Math.min(layers, insetZ.length));
        int y = y0;
        for (int k = 0; k < insetZ.length; k++, y++) {
            int iz = insetZ[k];
            int ez = hz - iz;
            int ex = Math.max(ridgeHalf, hx - iz);
            if (ez < 0) break;
            // this layer covers from its own ring in to the next layer's ring, so shallow steps leave no holes
            int band = k + 1 < insetZ.length ? insetZ[k + 1] - iz : Integer.MAX_VALUE;
            for (int dx = -ex; dx <= ex; dx++) for (int dz = -ez; dz <= ez; dz++) {
                int ring = Math.min(ex - Math.abs(dx), ez - Math.abs(dz));
                if (ring >= band) continue;
                boolean gableFace = ex == ridgeHalf && hx - iz < ridgeHalf && Math.abs(dx) == ex && Math.abs(dz) < ez;
                boolean hip = (ex - Math.abs(dx)) == (ez - Math.abs(dz));          // the hip ridges (垂脊)
                Material m = gableFace ? pal.wall() : (k == 0 && ring == 0) || hip ? pal.eave() : pal.roof();
                p.set(cx + dx, y, cz + dz, m);
                if (k == 0 && ring == 0 && !(Math.abs(dx) == ex && Math.abs(dz) == ez)) {
                    // rafter ends under the eave edge: a dark line that gives the eave its thickness
                    Stairs st = (Stairs) pal.bracket().createBlockData();
                    st.setFacing(Math.abs(dz) == ez ? (dz < 0 ? BlockFace.SOUTH : BlockFace.NORTH)
                            : (dx < 0 ? BlockFace.EAST : BlockFace.WEST));
                    st.setHalf(Bisected.Half.TOP);
                    p.data(cx + dx, y - 1, cz + dz, st);
                }
            }
            if (k == 0) corners(cx, cz, y, ex, ez, pal);
            if (ez == 0) break;
        }
        if (layers > 0) return y;
        // ridge with ornaments
        int rx = Math.max(ridgeHalf, hx - insetZ[insetZ.length - 1]);
        if (rx <= 1) {             // a pyramidal roof: a finial instead of a ridge
            p.set(cx, y, cz, pal.ridge());
            p.set(cx, y + 1, cz, pal.trim());
            p.set(cx, y + 2, cz, Material.END_ROD);
            return y;
        }
        for (int dx = -rx; dx <= rx; dx++) p.set(cx + dx, y, cz, pal.ridge());
        for (int s = -1; s <= 1; s += 2) {
            p.set(cx + s * rx, y + 1, cz, pal.ridge());
            p.set(cx + s * rx, y + 2, cz, pal.trim());               // chiwen: the curled ridge-end ornament
            p.set(cx + s * (rx - 1), y + 2, cz, Material.GOLD_BLOCK);
        }
        p.set(cx, y + 1, cz, pal.trim());                            // the central pearl
        p.set(cx, y + 2, cz, Material.END_ROD);
        return y;
    }

    /** Upturned corners: the corner cell and its neighbours lift, and a flying tip reaches out on the diagonal. */
    private void corners(int cx, int cz, int y, int ex, int ez, Palette pal) {
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            int x = cx + sx * ex, z = cz + sz * ez;
            // the eave sweeps up toward the corner: three cells along each edge lift, the corner lifts twice
            for (int d = 1; d <= 3; d++) {
                p.set(x - sx * d, y + 1, z, pal.eave());
                p.set(x, y + 1, z - sz * d, pal.eave());
            }
            p.set(x, y + 1, z, pal.eave());
            p.set(x, y + 2, z, pal.eave());
            p.set(x + sx, y + 2, z + sz, pal.eave());                 // flying tip, out on the diagonal
            p.set(x + sx, y + 1, z + sz, pal.eave());
            p.set(x + sx, y + 3, z + sz, pal.trim());                 // gold tip ornament, sitting on the flying tip
        }
    }

    /** Concave profile: inset per layer from the eave (shallow) to the ridge (steep). */
    private static int[] profile(int hz) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        int inset = 0;
        int k = 0;
        while (inset <= hz) {
            out.add(inset);
            inset += k < 2 ? 2 : 1;
            k++;
        }
        if (out.get(out.size() - 1) != hz) out.add(hz);
        return out.stream().mapToInt(Integer::intValue).toArray();
    }
}
