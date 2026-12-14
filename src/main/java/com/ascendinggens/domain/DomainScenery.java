package com.ascendinggens.domain;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Function;

/**
 * The sanctuary around a Domain plot: terrain, falls, a pagoda, a gate and a promenade that the owner only ever
 * looks at (the personal world border stands on the plot's edge).
 *
 * <p>The scenery is a set of region files made offline by {@code worldforge/builds/domain.py} and shipped in the jar
 * ({@code domain-scenery/r.X.Z.mca}). It holds no chunk of the plot. {@link #install} lays it under a Domain world
 * <b>while that world is not loaded</b>: a region file that does not exist yet is copied; one that does is merged,
 * and in the merge every chunk of the plot is carried over byte for byte, so nothing a player built, placed or
 * stored can change. The original file is kept beside it as {@code .pre-scenery}.
 *
 * <p>Pure Java on files (no Bukkit), so it is unit-tested.
 */
public final class DomainScenery {

    /** Raise when the shipped scenery changes: Domains with a lower number get the new one at their next load. */
    public static final int VERSION = 1;
    /** The plot the shipped scenery was built around (islands.yml: plot.chunks, plot.height). */
    public static final int PLOT_CHUNKS = 5, PLOT_HEIGHT = 100;
    public static final String RESOURCE_DIR = "domain-scenery/";
    public static final String[] FILES = {"r.-1.-1.mca", "r.-1.0.mca", "r.0.-1.mca", "r.0.0.mca"};

    private static final int SECTOR = 4096, HEADER = 2 * SECTOR, SLOTS = 1024;

    private DomainScenery() {}

    /** The scenery only fits the standard plot: 5 x 5 chunks centred on the origin, top layer at y=100. */
    public static boolean fits(int chunks, int height, int x0, int z0) {
        int corner = -(PLOT_CHUNKS / 2) * 16;
        return chunks == PLOT_CHUNKS && height == PLOT_HEIGHT && x0 == corner && z0 == corner;
    }

    /**
     * Lays the scenery under the world in {@code worldFolder}. The world must not be loaded.
     *
     * @param template opens a shipped file by name (null if it is missing)
     * @param plotMin  first chunk coordinate of the plot on both axes
     * @param plotMax  last chunk coordinate of the plot on both axes
     * @throws IOException if a file cannot be read or written, or an existing region file is damaged where the
     *                     plot is. Files already finished stay; calling it again is safe.
     */
    public static void install(Path worldFolder, Function<String, InputStream> template, int plotMin, int plotMax)
            throws IOException {
        Path region = worldFolder.resolve("region");
        Files.createDirectories(region);
        for (String name : FILES) {
            byte[] shipped;
            try (InputStream in = template.apply(name)) {
                if (in == null) throw new IOException("the scenery file " + name + " is missing from the plugin");
                shipped = in.readAllBytes();
            }
            int[] r = coords(name);
            Path target = region.resolve(name);
            byte[] result = shipped;
            if (Files.exists(target) && Files.size(target) > 0) {
                byte[] existing = Files.readAllBytes(target);
                result = merge(existing, shipped, r[0], r[1], plotMin, plotMax);
                Path backup = region.resolve(name + ".pre-scenery");
                if (!Files.exists(backup)) Files.write(backup, existing);
            } else {
                result = merge(new byte[0], shipped, r[0], r[1], plotMin, plotMax);
            }
            Path tmp = region.resolve(name + ".scenery-tmp");
            Files.write(tmp, result);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    static int[] coords(String name) {
        String[] p = name.split("\\.");
        return new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2])};
    }

    /**
     * A region file with the existing file's chunks of the plot (and any chunk the scenery does not have) and the
     * scenery's chunks everywhere else. The scenery's own chunks inside the plot, if it had any, are never used.
     */
    static byte[] merge(byte[] existing, byte[] scenery, int rx, int rz, int plotMin, int plotMax) throws IOException {
        byte[][] chunks = new byte[SLOTS][];
        int[] stamps = new int[SLOTS];
        int sectors = 2;
        for (int slot = 0; slot < SLOTS; slot++) {
            int cx = rx * 32 + (slot & 31), cz = rz * 32 + (slot >> 5);
            boolean plot = cx >= plotMin && cx <= plotMax && cz >= plotMin && cz <= plotMax;
            byte[] own = chunk(existing, slot, plot);
            byte[] data = own;
            int stamp = own == null ? 0 : stamp(existing, slot);
            if (!plot) {
                byte[] shipped = chunk(scenery, slot, true);
                if (shipped != null) {
                    data = shipped;
                    stamp = stamp(scenery, slot);
                }
            }
            if (data == null) continue;
            chunks[slot] = data;
            stamps[slot] = stamp;
            sectors += (data.length + SECTOR - 1) / SECTOR;
        }
        byte[] out = new byte[sectors * SECTOR];
        int at = 2;
        for (int slot = 0; slot < SLOTS; slot++) {
            byte[] data = chunks[slot];
            if (data == null) continue;
            int n = (data.length + SECTOR - 1) / SECTOR;
            if (n > 255) throw new IOException("chunk too large for a region file");
            putInt(out, slot * 4, (at << 8) | n);
            putInt(out, SECTOR + slot * 4, stamps[slot]);
            System.arraycopy(data, 0, out, at * SECTOR, data.length);
            at += n;
        }
        return out;
    }

    /**
     * The raw bytes of one chunk (length, compression type, payload), or null if the file has none there.
     * A damaged entry throws when {@code strict} (the plot must never be lost quietly) and counts as absent otherwise.
     */
    static byte[] chunk(byte[] file, int slot, boolean strict) throws IOException {
        if (file.length < HEADER) {
            if (file.length != 0 && strict) throw new IOException("region file shorter than its header");
            return null;
        }
        int entry = getInt(file, slot * 4);
        if (entry == 0) return null;
        int offset = entry >>> 8, count = entry & 0xFF;
        long start = (long) offset * SECTOR;
        boolean ok = offset >= 2 && count > 0 && start + 5 <= file.length;
        int length = ok ? getInt(file, (int) start) : 0;
        ok = ok && length > 0 && 4L + length <= (long) count * SECTOR && start + 4 + length <= file.length;
        if (!ok) {
            if (strict) throw new IOException("damaged chunk entry " + slot + " in a region file");
            return null;
        }
        byte[] data = new byte[4 + length];
        System.arraycopy(file, (int) start, data, 0, data.length);
        return data;
    }

    private static int stamp(byte[] file, int slot) {
        return getInt(file, SECTOR + slot * 4);
    }

    static int getInt(byte[] b, int i) {
        return ((b[i] & 0xFF) << 24) | ((b[i + 1] & 0xFF) << 16) | ((b[i + 2] & 0xFF) << 8) | (b[i + 3] & 0xFF);
    }

    static void putInt(byte[] b, int i, int v) {
        b[i] = (byte) (v >>> 24);
        b[i + 1] = (byte) (v >>> 16);
        b[i + 2] = (byte) (v >>> 8);
        b[i + 3] = (byte) v;
    }
}
