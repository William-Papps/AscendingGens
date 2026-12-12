package com.abyssalgens.world;

import com.abyssalgens.AbyssalGens;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Lightable;
import org.bukkit.block.data.Orientable;
import org.bukkit.block.data.type.Candle;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.data.type.Leaves;

import java.util.Random;

/**
 * Phase 18D: the Christmas Case room - a closed, cosy winter cabin floating south of spawn (0, 100, 600).
 * Wooden walls with frosty windows, a beamed ceiling with hanging lanterns and fairy lights, a brick fireplace
 * with a wreath and candles, two decorated trees with presents, snowmen, candy-cane posts and a red carpet up
 * to the case chest in the middle. /abyss buildcase builds it again (it's also built once at startup).
 */
public final class CaseBuilder {

    public static final int CX = 0, CZ = 600, Y = 100;
    /** Walls at +-H, inside is +-(H-1); the ceiling is at Y + TOP. */
    private static final int H = 10, TOP = 9;

    private CaseBuilder() {}

    public static void build(AbyssalGens plugin, World w) {
        Random rng = new Random(600);
        // clear the space (also removes the old 18A snow island)
        for (int x = CX - 14; x <= CX + 14; x++)
            for (int z = CZ - 14; z <= CZ + 14; z++)
                for (int y = Y - 12; y <= Y + 16; y++) set(w, x, y, z, Material.AIR);

        shell(w, rng);
        floor(w);
        fireplace(w);
        lights(w, rng);

        // the case chest in the middle (the plugin swaps it for the custom 3D chest when the pack is on)
        BlockData chest = Material.CHEST.createBlockData();
        if (chest instanceof Directional dir) dir.setFacing(BlockFace.SOUTH);
        w.getBlockAt(CX, Y + 1, CZ).setBlockData(chest, false);
        // candy-cane posts with candles on the corners of the candy floor
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            for (int k = 1; k <= 2; k++) set(w, CX + c[0], Y + k, CZ + c[1], k == 1 ? Material.RED_CONCRETE : Material.WHITE_CONCRETE);
            set(w, CX + c[0], Y + 3, CZ + c[1], Material.RED_CONCRETE);
            candle(w, CX + c[0], Y + 4, CZ + c[1], Material.WHITE_CANDLE, 3);
        }

        // two trees in the back corners with presents under them
        tree(w, CX - 6, CZ - 6, 6, 3, rng);
        tree(w, CX + 6, CZ - 6, 6, 3, rng);
        presents(w, CX - 6, CZ - 6);
        presents(w, CX + 6, CZ - 6);

        // snowmen in the front corners
        snowman(w, CX - 7, CZ + 7, BlockFace.EAST);
        snowman(w, CX + 7, CZ + 7, BlockFace.WEST);

        // cosy corners on the sides: a sofa of red wool with white carpet "snow" cushions and a lamp
        for (int side : new int[]{-1, 1}) {
            int x = CX + side * 8;
            for (int dz = -1; dz <= 1; dz++) {
                set(w, x, Y + 1, CZ + dz, Material.RED_WOOL);
                set(w, x + side, Y + 1, CZ + dz, Material.RED_WOOL);
                set(w, x + side, Y + 2, CZ + dz, Material.RED_WOOL);
                set(w, x, Y + 2, CZ + dz, Material.WHITE_CARPET);
            }
            for (int dz : new int[]{-2, 2}) {
                set(w, x, Y + 1, CZ + dz, Material.SPRUCE_PLANKS);
                set(w, x, Y + 2, CZ + dz, Material.SPRUCE_FENCE);
                BlockData lantern = Material.LANTERN.createBlockData();
                if (lantern instanceof Lantern l) l.setHanging(false);
                w.getBlockAt(x, Y + 3, CZ + dz).setBlockData(lantern, false);
            }
        }

        // warp spot: just south of the chest, looking at it
        Location warp = new Location(w, CX + 0.5, Y + 1, CZ + 6.5, 180f, 10f);
        plugin.warps().set("case", warp);
        plugin.cosmetics().setCaseBlock(new Location(w, CX, Y + 1, CZ));
    }

    /** Walls, windows, ceiling beams, a snowy roof and an icy base. */
    private static void shell(World w, Random rng) {
        for (int dx = -H; dx <= H; dx++) {
            for (int dz = -H; dz <= H; dz++) {
                int x = CX + dx, z = CZ + dz;
                boolean wallX = Math.abs(dx) == H, wallZ = Math.abs(dz) == H;
                // base under the floor: stone and packed ice, snow roof on top
                set(w, x, Y - 1, z, rng.nextInt(3) == 0 ? Material.PACKED_ICE : Material.STONE_BRICKS);
                set(w, x, Y + TOP + 1, z, Material.SNOW_BLOCK);
                if (!wallX && !wallZ && rng.nextInt(4) == 0) setLayer(w, x, Y + TOP + 2, z, 1 + rng.nextInt(3));
                // ceiling: spruce with dark oak beams every 4 blocks
                set(w, x, Y + TOP, z, Math.floorMod(dx, 4) == 0 ? Material.STRIPPED_DARK_OAK_LOG : Material.SPRUCE_PLANKS);
                if (!wallX && !wallZ) continue;
                int along = wallX ? dz : dx;
                boolean pillar = Math.abs(along) == H || Math.floorMod(along, 5) == 0;
                for (int k = 1; k < TOP; k++) {
                    Material m;
                    if (pillar) m = Material.STRIPPED_SPRUCE_LOG;
                    else if (k == 1) m = Material.DARK_OAK_PLANKS;                     // skirting
                    else if (k == TOP - 1) m = Material.DARK_OAK_PLANKS;               // top trim
                    else if (k >= 3 && k <= 6 && Math.abs(along) % 5 != 0 && !(dz == -H && Math.abs(dx) <= 4))
                        m = (k == 3 || k == 6) ? Material.SPRUCE_PLANKS : Material.LIGHT_BLUE_STAINED_GLASS; // frosty windows
                    else m = Material.SPRUCE_PLANKS;
                    set(w, x, Y + k, z, m);
                }
                // snow on the window sills outside
                if (!pillar) {
                    int ox = x + Integer.signum(dx) * (wallX ? 1 : 0), oz = z + Integer.signum(dz) * (wallZ ? 1 : 0);
                    BlockData sill = Material.SPRUCE_SLAB.createBlockData();
                    if (sill instanceof org.bukkit.block.data.type.Slab s) s.setType(org.bukkit.block.data.type.Slab.Type.TOP);
                    w.getBlockAt(ox, Y + 2, oz).setBlockData(sill, false);
                    setLayer(w, ox, Y + 3, oz, 2);
                }
            }
        }
        // icicles hanging under the base and off the roof edge
        for (int i = 0; i < 50; i++) {
            int dx = rng.nextInt(H * 2 + 1) - H, dz = rng.nextInt(H * 2 + 1) - H;
            int len = 1 + rng.nextInt(4);
            for (int k = 1; k <= len; k++) set(w, CX + dx, Y - 1 - k, CZ + dz, k == len ? Material.BLUE_ICE : Material.PACKED_ICE);
        }
        // the roof pillars stick up with a lantern on each corner
        for (int[] c : new int[][]{{-H, -H}, {H, -H}, {-H, H}, {H, H}}) {
            set(w, CX + c[0], Y + TOP + 2, CZ + c[1], Material.STRIPPED_SPRUCE_LOG);
            BlockData lantern = Material.LANTERN.createBlockData();
            if (lantern instanceof Lantern l) l.setHanging(false);
            w.getBlockAt(CX + c[0], Y + TOP + 3, CZ + c[1]).setBlockData(lantern, false);
        }
    }

    /** Spruce floor, candy-cane square round the chest, red carpet to the warp spot, snowy rug edges. */
    private static void floor(World w) {
        int in = H - 1;
        for (int dx = -in; dx <= in; dx++) {
            for (int dz = -in; dz <= in; dz++) {
                int x = CX + dx, z = CZ + dz;
                Material m;
                if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) m = ((dx + dz) & 1) == 0 ? Material.RED_CONCRETE : Material.WHITE_CONCRETE;
                else if (Math.abs(dx) == 3 && Math.abs(dz) <= 3 || Math.abs(dz) == 3 && Math.abs(dx) <= 3) m = Material.GOLD_BLOCK;
                else m = ((dx & 1) == 0) ? Material.SPRUCE_PLANKS : Material.DARK_OAK_PLANKS;
                set(w, x, Y, z, m);
                // red carpet runner from the warp spot to the case, white "snow" carpet along the walls
                if (dx == 0 && dz >= 4 && dz <= in) set(w, x, Y + 1, z, Material.RED_CARPET);
                else if ((Math.abs(dx) == in || Math.abs(dz) == in) && ((dx + dz) % 3 != 0)) set(w, x, Y + 1, z, Material.WHITE_CARPET);
            }
        }
    }

    /** A brick fireplace on the back wall with a fire, mantel, candles and a wreath. */
    private static void fireplace(World w) {
        int back = CZ - H + 1; // just inside the north wall
        for (int dx = -3; dx <= 3; dx++) {
            for (int k = 1; k < TOP; k++) {
                for (int z = back; z <= back + 1; z++) {
                    boolean opening = Math.abs(dx) <= 1 && k <= 2;
                    set(w, CX + dx, Y + k, z, opening ? Material.AIR : (k <= 3 ? Material.BRICKS : Material.STONE_BRICKS));
                }
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            set(w, CX + dx, Y, back, Material.NETHERRACK);
            set(w, CX + dx, Y, back + 1, Material.NETHERRACK);
            BlockData fire = Material.CAMPFIRE.createBlockData();
            if (fire instanceof Directional d) d.setFacing(BlockFace.SOUTH);
            if (fire instanceof Lightable l) l.setLit(true);
            w.getBlockAt(CX + dx, Y + 1, back).setBlockData(fire, false);
            set(w, CX + dx, Y + 1, back + 1, Material.AIR);
        }
        // mantel with candles and stockings hanging under it
        for (int dx = -3; dx <= 3; dx++) {
            BlockData log = Material.STRIPPED_DARK_OAK_LOG.createBlockData();
            if (log instanceof Orientable o) o.setAxis(org.bukkit.Axis.X);
            w.getBlockAt(CX + dx, Y + 3, back + 2).setBlockData(log, false);
        }
        candle(w, CX - 3, Y + 4, back + 2, Material.RED_CANDLE, 3);
        candle(w, CX - 1, Y + 4, back + 2, Material.GREEN_CANDLE, 2);
        candle(w, CX + 1, Y + 4, back + 2, Material.GREEN_CANDLE, 2);
        candle(w, CX + 3, Y + 4, back + 2, Material.RED_CANDLE, 3);
        set(w, CX - 2, Y + 2, back + 2, Material.RED_WOOL);   // stockings
        set(w, CX + 2, Y + 2, back + 2, Material.RED_WOOL);
        set(w, CX - 2, Y + 1, back + 2, Material.WHITE_WOOL);
        set(w, CX + 2, Y + 1, back + 2, Material.WHITE_WOOL);
        // wreath above the mantel
        for (int dx = -1; dx <= 1; dx++) {
            for (int k = 5; k <= 7; k++) {
                if (dx == 0 && k == 6) {
                    set(w, CX, Y + k, back + 2, Material.RED_WOOL); // the bow
                    continue;
                }
                leaf(w, CX + dx, Y + k, back + 2);
            }
        }
        set(w, CX - 1, Y + 7, back + 2, Material.REDSTONE_BLOCK); // berries
        set(w, CX + 1, Y + 5, back + 2, Material.REDSTONE_BLOCK);
    }

    /** Fairy lights along the walls, garland at the top, hanging lanterns and hidden light blocks. */
    private static void lights(World w, Random rng) {
        int in = H - 1;
        Material[] bulbs = {Material.PEARLESCENT_FROGLIGHT, Material.OCHRE_FROGLIGHT, Material.VERDANT_FROGLIGHT, Material.SEA_LANTERN, Material.SHROOMLIGHT};
        for (int dx = -in; dx <= in; dx++) {
            for (int dz = -in; dz <= in; dz++) {
                if (Math.abs(dx) != in && Math.abs(dz) != in) continue;
                int x = CX + dx, z = CZ + dz;
                if (Math.abs(dx) <= 3 && dz == -in) continue; // the fireplace
                // garland under the ceiling, a bulb every 3rd block
                if (Math.floorMod(dx + dz, 3) == 0) set(w, x, Y + TOP - 1, z, bulbs[Math.floorMod(dx * 7 + dz * 3, bulbs.length)]);
                else leaf(w, x, Y + TOP - 1, z);
            }
        }
        // hanging lanterns between the beams
        Material chain = chain();
        for (int[] p : new int[][]{{-6, 0}, {6, 0}, {-6, 6}, {6, 6}, {0, 6}, {0, -5}}) {
            set(w, CX + p[0], Y + TOP - 1, CZ + p[1], chain);
            BlockData lantern = Material.LANTERN.createBlockData();
            if (lantern instanceof Lantern l) l.setHanging(true);
            w.getBlockAt(CX + p[0], Y + TOP - 2, CZ + p[1]).setBlockData(lantern, false);
        }
        // a big lantern right above the case
        set(w, CX, Y + TOP - 1, CZ, chain);
        set(w, CX, Y + TOP - 2, CZ, chain);
        BlockData soul = Material.LANTERN.createBlockData();
        if (soul instanceof Lantern l) l.setHanging(true);
        w.getBlockAt(CX, Y + TOP - 3, CZ).setBlockData(soul, false);
        // invisible light so the room is bright everywhere
        for (int dx = -8; dx <= 8; dx += 4) {
            for (int dz = -8; dz <= 8; dz += 4) {
                Block b = w.getBlockAt(CX + dx, Y + 5, CZ + dz);
                if (b.getType() != Material.AIR) continue;
                BlockData light = Material.LIGHT.createBlockData();
                if (light instanceof Levelled lv) lv.setLevel(13);
                b.setBlockData(light, false);
            }
        }
    }

    private static void presents(World w, int tx, int tz) {
        Material[][] gifts = {{Material.RED_WOOL, Material.WHITE_CARPET}, {Material.LIME_WOOL, Material.RED_CARPET},
                {Material.BLUE_WOOL, Material.YELLOW_CARPET}, {Material.YELLOW_WOOL, Material.RED_CARPET},
                {Material.MAGENTA_WOOL, Material.WHITE_CARPET}, {Material.LIGHT_BLUE_WOOL, Material.WHITE_CARPET}};
        int[][] spots = {{-4, 1}, {4, 1}, {-3, 3}, {3, 3}, {0, 4}, {-1, 4}, {1, 4}, {-4, -1}, {4, -1}};
        int i = 0;
        for (int[] s : spots) {
            int x = tx + s[0], z = tz + s[1];
            if (w.getBlockAt(x, Y + 1, z).getType() != Material.AIR || w.getBlockAt(x, Y + 2, z).getType() != Material.AIR) continue;
            Material[] g = gifts[i++ % gifts.length];
            set(w, x, Y + 1, z, g[0]);
            set(w, x, Y + 2, z, g[1]);
        }
    }

    private static void snowman(World w, int x, int z, BlockFace facing) {
        set(w, x, Y + 1, z, Material.SNOW_BLOCK);
        set(w, x, Y + 2, z, Material.SNOW_BLOCK);
        BlockData head = Material.CARVED_PUMPKIN.createBlockData();
        if (head instanceof Directional d) d.setFacing(facing);
        w.getBlockAt(x, Y + 3, z).setBlockData(head, false);
        set(w, x, Y + 4, z, Material.RED_CARPET); // a little red hat
    }

    /** A snowy spruce cone with lights and a star on top. */
    private static void tree(World w, int x, int z, int height, int radius, Random rng) {
        for (int k = 1; k <= 2; k++) set(w, x, Y + k, z, Material.SPRUCE_LOG);
        int leafStart = Y + 2;
        int layers = height - 1;
        Material[] lights = {Material.RED_STAINED_GLASS, Material.GLOWSTONE, Material.SHROOMLIGHT, Material.LIGHT_BLUE_STAINED_GLASS, Material.SEA_LANTERN};
        for (int i = 0; i < layers; i++) {
            int y = leafStart + i;
            double r = radius * (1 - i / (double) layers) + 0.6;
            if (i % 2 == 1) r -= 0.5; // zig-zag edge like a real fir
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > r) continue;
                    boolean edge = d > r - 1.1;
                    if (dx == 0 && dz == 0 && i < layers - 1) {
                        set(w, x, y, z, Material.SPRUCE_LOG);
                        continue;
                    }
                    if (edge && rng.nextInt(4) == 0) set(w, x + dx, y, z + dz, lights[rng.nextInt(lights.length)]);
                    else leaf(w, x + dx, y, z + dz);
                }
            }
        }
        int top = leafStart + layers;
        set(w, x, top, z, Material.GOLD_BLOCK);
        set(w, x, top + 1, z, Material.END_ROD);
    }

    /** Chains were renamed IRON_CHAIN in 1.21.9. */
    private static Material chain() {
        Material m = Material.getMaterial("IRON_CHAIN");
        if (m == null) m = Material.getMaterial("CHAIN");
        return m == null ? Material.SPRUCE_FENCE : m;
    }

    private static void leaf(World w, int x, int y, int z) {
        BlockData leaf = Material.SPRUCE_LEAVES.createBlockData();
        if (leaf instanceof Leaves l) l.setPersistent(true);
        w.getBlockAt(x, y, z).setBlockData(leaf, false);
    }

    private static void candle(World w, int x, int y, int z, Material type, int count) {
        BlockData candle = type.createBlockData();
        if (candle instanceof Candle cd) cd.setCandles(count);
        if (candle instanceof Lightable l) l.setLit(true);
        w.getBlockAt(x, y, z).setBlockData(candle, false);
    }

    private static void setLayer(World w, int x, int y, int z, int layers) {
        BlockData snow = Material.SNOW.createBlockData();
        if (snow instanceof org.bukkit.block.data.type.Snow s) s.setLayers(Math.max(1, Math.min(layers, s.getMaximumLayers())));
        w.getBlockAt(x, y, z).setBlockData(snow, false);
    }

    private static void set(World w, int x, int y, int z, Material m) {
        Block b = w.getBlockAt(x, y, z);
        if (b.getType() != m) b.setType(m, false);
    }
}
