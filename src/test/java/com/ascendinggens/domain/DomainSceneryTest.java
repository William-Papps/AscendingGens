package com.ascendinggens.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainSceneryTest {

    private static final int PLOT_MIN = -2, PLOT_MAX = 2;

    /** A region file for region (rx, rz) from chunk coordinates -> payload. */
    private static byte[] region(int rx, int rz, Map<Long, byte[]> chunks) throws IOException {
        byte[] file = new byte[0];
        Map<Integer, byte[]> raw = new HashMap<>();
        for (var e : chunks.entrySet()) {
            int cx = (int) (e.getKey() >> 32), cz = (int) (long) e.getKey();
            if ((cx >> 5) != rx || (cz >> 5) != rz) continue;
            byte[] payload = e.getValue();
            byte[] data = new byte[5 + payload.length];
            DomainScenery.putInt(data, 0, payload.length + 1);
            data[4] = 2;
            System.arraycopy(payload, 0, data, 5, payload.length);
            raw.put((cx & 31) + (cz & 31) * 32, data);
        }
        // lay them out with a gap after each chunk, as a used region file has
        int sectors = 2;
        for (byte[] d : raw.values()) sectors += (d.length + 4095) / 4096 + 1;
        file = new byte[sectors * 4096];
        int at = 2;
        for (var e : raw.entrySet()) {
            int n = (e.getValue().length + 4095) / 4096;
            DomainScenery.putInt(file, e.getKey() * 4, (at << 8) | n);
            DomainScenery.putInt(file, 4096 + e.getKey() * 4, 1000 + e.getKey());
            System.arraycopy(e.getValue(), 0, file, at * 4096, e.getValue().length);
            at += n + 1;
        }
        return file;
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
    }

    private static byte[] payload(Random rng, int size) {
        byte[] b = new byte[size];
        rng.nextBytes(b);
        return b;
    }

    private static byte[] payloadOf(byte[] file, int rx, int rz, int cx, int cz) throws IOException {
        assertEquals(rx, cx >> 5);
        assertEquals(rz, cz >> 5);
        byte[] raw = DomainScenery.chunk(file, (cx & 31) + (cz & 31) * 32, true);
        return raw == null ? null : Arrays.copyOfRange(raw, 5, raw.length);
    }

    @Test
    void mergeKeepsEveryPlotChunkByteForByteAndTakesTheSceneryElsewhere() throws IOException {
        Random rng = new Random(7);
        Map<Long, byte[]> world = new HashMap<>(), scenery = new HashMap<>();
        for (int cx = -2; cx <= -1; cx++)
            for (int cz = -2; cz <= -1; cz++) world.put(key(cx, cz), payload(rng, 300 + rng.nextInt(9000)));
        world.put(key(-4, -4), payload(rng, 50));                  // an empty chunk a player once loaded
        world.put(key(-9, -9), payload(rng, 70));                  // one the scenery does not reach
        for (int cx = -6; cx <= -1; cx++)
            for (int cz = -6; cz <= -1; cz++) scenery.put(key(cx, cz), payload(rng, 200 + rng.nextInt(6000)));
        byte[] merged = DomainScenery.merge(region(-1, -1, world), region(-1, -1, scenery), -1, -1, PLOT_MIN, PLOT_MAX);

        assertEquals(0, merged.length % 4096);
        for (int cx = -6; cx <= -1; cx++) {
            for (int cz = -6; cz <= -1; cz++) {
                boolean plot = cx >= PLOT_MIN && cz >= PLOT_MIN;
                byte[] expected = plot ? world.get(key(cx, cz)) : scenery.get(key(cx, cz));
                assertArrayEquals(expected, payloadOf(merged, -1, -1, cx, cz), "chunk " + cx + "," + cz);
            }
        }
        assertArrayEquals(world.get(key(-9, -9)), payloadOf(merged, -1, -1, -9, -9));
        assertNull(payloadOf(merged, -1, -1, -20, -20));
        // merging again changes nothing
        assertArrayEquals(merged, DomainScenery.merge(merged, region(-1, -1, scenery), -1, -1, PLOT_MIN, PLOT_MAX));
    }

    @Test
    void aSceneryChunkInsideThePlotIsNeverUsed() throws IOException {
        Random rng = new Random(8);
        Map<Long, byte[]> scenery = new HashMap<>();
        scenery.put(key(0, 0), payload(rng, 400));
        scenery.put(key(5, 5), payload(rng, 400));
        byte[] merged = DomainScenery.merge(new byte[0], region(0, 0, scenery), 0, 0, PLOT_MIN, PLOT_MAX);
        assertNull(payloadOf(merged, 0, 0, 0, 0));
        assertNotNull(payloadOf(merged, 0, 0, 5, 5));
    }

    @Test
    void aDamagedPlotChunkStopsTheMerge() throws IOException {
        Random rng = new Random(9);
        Map<Long, byte[]> world = new HashMap<>(), scenery = new HashMap<>();
        world.put(key(1, 1), payload(rng, 400));
        scenery.put(key(5, 5), payload(rng, 400));
        byte[] broken = region(0, 0, world);
        DomainScenery.putInt(broken, (1 + 32) * 4, (9999 << 8) | 1);   // points outside the file
        assertThrows(IOException.class, () -> DomainScenery.merge(broken, region(0, 0, scenery), 0, 0, PLOT_MIN, PLOT_MAX));
    }

    @Test
    void installCopiesIntoANewWorldAndMergesIntoAnExistingOne(@TempDir Path dir) throws IOException {
        Random rng = new Random(10);
        Map<String, byte[]> shipped = new HashMap<>();
        Map<Long, byte[]> scenery = new HashMap<>();
        for (int cx = -6; cx <= 6; cx++)
            for (int cz = -6; cz <= 6; cz++)
                if (Math.max(Math.abs(cx), Math.abs(cz)) > 2) scenery.put(key(cx, cz), payload(rng, 300));
        for (String name : DomainScenery.FILES) {
            int[] r = DomainScenery.coords(name);
            shipped.put(name, region(r[0], r[1], scenery));
        }
        java.util.function.Function<String, InputStream> open = n -> new ByteArrayInputStream(shipped.get(n));

        Path fresh = dir.resolve("fresh");
        DomainScenery.install(fresh, open, PLOT_MIN, PLOT_MAX);
        for (String name : DomainScenery.FILES) assertTrue(Files.size(fresh.resolve("region").resolve(name)) > 8192);

        Path old = dir.resolve("old");
        Files.createDirectories(old.resolve("region"));
        Map<Long, byte[]> plot = new HashMap<>();
        for (int cx = -2; cx <= 2; cx++)
            for (int cz = -2; cz <= 2; cz++) plot.put(key(cx, cz), payload(rng, 2000));
        Map<String, byte[]> before = new HashMap<>();
        for (String name : DomainScenery.FILES) {
            int[] r = DomainScenery.coords(name);
            before.put(name, region(r[0], r[1], plot));
            Files.write(old.resolve("region").resolve(name), before.get(name));
        }
        DomainScenery.install(old, open, PLOT_MIN, PLOT_MAX);
        for (String name : DomainScenery.FILES) {
            int[] r = DomainScenery.coords(name);
            byte[] after = Files.readAllBytes(old.resolve("region").resolve(name));
            assertArrayEquals(before.get(name), Files.readAllBytes(old.resolve("region").resolve(name + ".pre-scenery")));
            assertFalse(Files.exists(old.resolve("region").resolve(name + ".scenery-tmp")));
            for (var e : plot.entrySet()) {
                int cx = (int) (e.getKey() >> 32), cz = (int) (long) e.getKey();
                if ((cx >> 5) == r[0] && (cz >> 5) == r[1]) assertArrayEquals(e.getValue(), payloadOf(after, r[0], r[1], cx, cz));
            }
            for (var e : scenery.entrySet()) {
                int cx = (int) (e.getKey() >> 32), cz = (int) (long) e.getKey();
                if ((cx >> 5) == r[0] && (cz >> 5) == r[1]) assertArrayEquals(e.getValue(), payloadOf(after, r[0], r[1], cx, cz));
            }
        }
    }

    @Test
    void theShippedSceneryIsCompleteAndStaysOutOfThePlot() throws IOException {
        int total = 0;
        for (String name : DomainScenery.FILES) {
            byte[] file;
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(DomainScenery.RESOURCE_DIR + name)) {
                assertNotNull(in, name + " is not in the jar: run py worldforge/builds/domain.py --ship");
                file = in.readAllBytes();
            }
            int[] r = DomainScenery.coords(name);
            for (int slot = 0; slot < 1024; slot++) {
                byte[] raw = DomainScenery.chunk(file, slot, true);
                if (raw == null) continue;
                int cx = r[0] * 32 + (slot & 31), cz = r[1] * 32 + (slot >> 5);
                boolean plot = cx >= PLOT_MIN && cx <= PLOT_MAX && cz >= PLOT_MIN && cz <= PLOT_MAX;
                assertFalse(plot, "the scenery has a chunk inside the plot: " + cx + "," + cz);
                assertTrue(Math.max(Math.abs(cx), Math.abs(cz)) <= 7, "chunk far from the plot: " + cx + "," + cz);
                total++;
            }
        }
        assertTrue(total >= 100, "only " + total + " scenery chunks");
        assertTrue(DomainScenery.fits(5, 100, -32, -32));
        assertFalse(DomainScenery.fits(5, 100, 160, 0));
        assertFalse(DomainScenery.fits(7, 100, -48, -48));
    }
}
