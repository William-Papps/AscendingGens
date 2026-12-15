package com.abyssalgens.world;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.gameplay.SelectorNpcs;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.noise.SimplexNoiseGenerator;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Builds the spawn as a sunken reef canyon: a sandy bowl ringed by tall jagged cliffs, a prismarine
 * mosaic plaza, a big crop field, a pond with palms and a dock, a mossy ore cave, giant corals, kelp,
 * brain-coral boulders, rock spires, floating bubbles and an island portal.
 * <p>
 * Pass 1 works column by column, a few chunks per tick (and clears whatever was there before).
 * Pass 2 places the big decorations, one per tick. Then the mine/farm/pond regions, NPCs,
 * labels and sea-life centre are updated to match.
 */
public final class SpawnBuilder {

    // ---- layout (walking surface: blocks at Y=100, players stand at Y=101) ----
    private static final int FLOOR = 100;
    private static final int EDGE = 200;                 // everything in -200..200 is rebuilt/cleared
    private static final int CEILING = 200, CEILING_HALF = 170;
    private static final int PORTAL_X = 0, PORTAL_Z = 30;
    /** AscendingGens: the sect hall (north-east) and the bell tower (north-west), clear of the paths and pads. */
    private static final int HALL_X = 56, HALL_Z = -52, TOWER_X = -52, TOWER_Z = -48;
    /** 14B: warp pads at spawn that send you to the Mine, Farm and Lake zones. */
    public static final int MINE_PAD_X = 0, MINE_PAD_Z = -60, FARM_PAD_X = 40, FARM_PAD_Z = 0, LAKE_PAD_X = -40, LAKE_PAD_Z = 0;

    // ---- the Lake zone (north) - a big round lake with a beach, a dock and the Pet Egg ----
    public static final int LX = 0, LZ = -600, LZONE = 110;
    private static final double LAKE_R = 50;
    /** Arrival plaza on the south shore. */
    public static final int LPX = LX, LPZ = LZ + 72;
    private static final int DOCK_Z1 = LZ + 34, DOCK_Z2 = LPZ - 7;

    // ---- 14B: the Mine zone (east) - a 101 x 75 x 15 pit (7x the old mine) in a cave ----
    public static final int MX = 600, MZ = 0, MZONE = 110;
    private static final int PIT_X1 = MX - 50, PIT_X2 = MX + 50, PIT_Z1 = MZ - 37, PIT_Z2 = MZ + 37, PIT_Y1 = 86;
    private static final int RIM = 5;
    // ---- 14B: the Farm zone (west) - a flat, round-ish field (7x the old farm) in a meadow ----
    public static final int FX = -600, FZ = 0, FZONE = 150;
    private static final double FARM_R = 98;
    private static final int FARM_BOX = 116;

    /** Pedestals for the Ore / Crop / Fish selector NPCs (block positions): mine zone, farm zone, lake zone. */
    // 25B: the 4th pedestal is the Ring Zones NPC, across the Mine warp from the Ore Selector
    // 25C: the 5th is the Ring Forger, beside the Mine warp arrival spot
    public static final int[][] PEDESTALS = {{MX + 5, PIT_Z2 + 9}, {FX + 5, FZ + 3}, {LPX + 5, LPZ}, {MX - 5, PIT_Z2 + 9},
            {MX - 5, PIT_Z2 + 14}};
    /** Where each NPC looks (block positions): the warp arrival spots. */
    public static final int[][] NPC_LOOK = {{MX, PIT_Z2 + 11}, {FX, FZ + 6}, {LPX, LPZ + 4}, {MX, PIT_Z2 + 11}, {MX, PIT_Z2 + 11}};
    /** Warp arrival spots: {x, z, yaw}. */
    public static final double[] MINE_WARP = {MX + 0.5, PIT_Z2 + 11.5, 180}, FARM_WARP = {FX + 0.5, FZ + 6.5, 180},
            LAKE_WARP = {LPX + 0.5, LPZ + 4.5, 180};

    private static final int CHUNKS_IN_FLIGHT = 3;
    private static boolean running;

    private final AbyssalGens plugin;
    private final World world;
    private final CommandSender sender;
    private final SimplexNoiseGenerator noise = new SimplexNoiseGenerator(20261204L);
    private final Deque<int[]> chunks = new ArrayDeque<>();
    private final Deque<Runnable> jobs = new ArrayDeque<>();
    private int inFlight, done, total, lastPercent;
    private BukkitTask task;

    private final BlockData palmLeaves;

    private SpawnBuilder(AbyssalGens plugin, World world, CommandSender sender) {
        this.plugin = plugin;
        this.world = world;
        this.sender = sender;
        Leaves l = (Leaves) Material.JUNGLE_LEAVES.createBlockData();
        l.setPersistent(true);
        palmLeaves = l;
    }

    public static boolean isRunning() {
        return running;
    }

    public static boolean start(AbyssalGens plugin, World world, CommandSender sender) {
        if (running) return false;
        running = true;
        new SpawnBuilder(plugin, world, sender).run();
        return true;
    }

    private void run() {
        int min = -EDGE >> 4, max = EDGE >> 4;
        for (int cx = min; cx <= max; cx++) {
            for (int cz = min; cz <= max; cz++) chunks.add(new int[]{cx, cz});
        }
        // 14B: the Mine and Farm zones
        addChunks(MX - MZONE, MZ - MZONE, MX + MZONE, MZ + MZONE);
        addChunks(FX - FZONE, FZ - FZONE, FX + FZONE, FZ + FZONE);
        addChunks(LX - LZONE, LZ - LZONE, LX + LZONE, LZ + LZONE);
        total = chunks.size();
        Text.send(plugin, sender, "<#5EE6B0>Building the spawn, the Mine, the Farm and the Lake in <white><world></white> (<total> chunks). This takes 3-5 minutes...",
                Text.ph("world", world.getName()), Text.ph("total", total));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::terrainTick, 1L, 1L);
    }

    private void addChunks(int x1, int z1, int x2, int z2) {
        for (int cx = x1 >> 4; cx <= x2 >> 4; cx++) {
            for (int cz = z1 >> 4; cz <= z2 >> 4; cz++) chunks.add(new int[]{cx, cz});
        }
    }

    // ================================================================== pass 1: terrain

    private void terrainTick() {
        while (inFlight < CHUNKS_IN_FLIGHT && !chunks.isEmpty()) {
            int[] c = chunks.poll();
            inFlight++;
            world.getChunkAtAsync(c[0], c[1]).whenComplete((chunk, error) -> {
                if (error == null && chunk != null) {
                    try {
                        ChunkSnapshot snap = chunk.getChunkSnapshot(false, false, false);
                        for (int lx = 0; lx < 16; lx++) {
                            for (int lz = 0; lz < 16; lz++) column(snap, (c[0] << 4) + lx, (c[1] << 4) + lz, lx, lz);
                        }
                    } catch (Throwable t) {
                        plugin.getLogger().severe("Spawn build failed in chunk " + c[0] + "," + c[1] + ": " + t);
                    }
                }
                inFlight--;
                done++;
                int percent = done * 100 / total;
                if (percent >= lastPercent + 20 && percent < 100) {
                    lastPercent = percent - percent % 20;
                    Text.send(plugin, sender, "<gray>Terrain: <#5EE6B0><p>%", Text.ph("p", lastPercent));
                }
                if (done == total) startDecorations();
            });
        }
    }

    private void column(ChunkSnapshot snap, int x, int z, int lx, int lz) {
        clear(snap, x, z, lx, lz);
        if (inMineZone(x, z)) { mineZone(x, z); return; }
        if (inFarmZone(x, z)) { farmZone(x, z); return; }
        if (inLakeZone(x, z)) { lakeZone(x, z); return; }
        if (Math.abs(x) > EDGE || Math.abs(z) > EDGE) return;
        if (Math.abs(x) <= CEILING_HALF && Math.abs(z) <= CEILING_HALF) set(x, CEILING, z, Material.BARRIER);
        // 14B: the world border is bigger now (it holds the zones too), so the spawn has its own invisible wall
        if (Math.max(Math.abs(x), Math.abs(z)) == CEILING_HALF) {
            for (int y = 60; y < CEILING; y++) set(x, y, z, Material.BARRIER);
            return;
        }

        double d = Math.sqrt((double) x * x + (double) z * z);
        double r = bowlRadius(x, z);
        int wall = wallTop(x, z);
        if (wall != Integer.MIN_VALUE) {
            buildWall(x, z, wall);
        } else if (d <= r) {
            floor(x, z, d, r);
        }
    }

    /** Removes everything a previous build left in this column (only looks at sections that had blocks). */
    private void clear(ChunkSnapshot snap, int x, int z, int lx, int lz) {
        int minH = world.getMinHeight();
        for (int y = 40; y <= CEILING; y++) {
            if (snap.isSectionEmpty((y - minH) >> 4)) {
                y = ((((y - minH) >> 4) + 1) << 4) + minH - 1; // skip the rest of this empty section
                continue;
            }
            if (!snap.getBlockType(lx, y, lz).isAir()) set(x, y, z, Material.AIR);
        }
    }

    // ---- the bowl and its cliff walls ----

    /** Radius of the sandy bowl in this direction (100-116 blocks). */
    private double bowlRadius(int x, int z) {
        double a = Math.atan2(z, x);
        return 108 + 8 * noise.noise(Math.cos(a) * 1.3 + 50, Math.sin(a) * 1.3 + 50);
    }

    /**
     * The valley's backdrop (docs/BUILDING_STANDARDS.md: layered peaks, not a uniform wall): a low ridge rising from
     * the rim, and distinct karst peaks standing behind it at different depths and heights. The tallest frame the
     * Hall of Ascension (south) and stand behind the Mine pad (north). Each peak: angle (degrees, atan2(z, x), so
     * south = 90), distance beyond the rim, height, base radius.
     */
    private static final double[][] PEAKS = {
            {58, 12, 90, 14}, {122, 12, 86, 14}, {90, 36, 104, 17}, {74, 26, 70, 12}, {106, 26, 74, 12},
            {18, 16, 64, 13}, {162, 16, 60, 13}, {-18, 14, 56, 12}, {198, 14, 62, 12},
            {-58, 18, 76, 14}, {-122, 18, 72, 14}, {-90, 32, 92, 16}, {35, 30, 52, 12}, {145, 30, 56, 12}};

    /** Top Y of the cliff at this column, or MIN_VALUE if there's no cliff here. Stepped every 2 blocks. */
    private int wallTop(int x, int z) {
        double d = Math.sqrt((double) x * x + (double) z * z);
        double t = d - bowlRadius(x, z);
        if (t <= 0 || t > 48) return Integer.MIN_VALUE;
        // the ridge: a gentle first slope, then a varied crest about 24-38 blocks up
        double h = Math.min(5 + t * 1.5 + 6 * noise.noise(x / 12.0, z / 12.0, 3),
                30 + 8 * noise.noise(x / 38.0 + 7, z / 38.0 + 7));
        for (double[] pk : PEAKS) {
            double a = Math.toRadians(pk[0]), rr = 112 + pk[1];
            double px = Math.cos(a) * rr, pz = Math.sin(a) * rr;
            double dist = Math.hypot(x - px, z - pz);
            double ang = Math.atan2(z - pz, x - px);
            double radius = pk[3] * (1 + 0.28 * noise.noise(Math.cos(ang) * 1.6 + pk[0], Math.sin(ang) * 1.6));
            if (dist >= radius) continue;
            // karst: steep sides (the outer 45% of the radius), a high rounded top
            double frac = Math.min(1, (1 - dist / radius) / 0.45);
            double ph = pk[2] * (0.35 + 0.65 * Math.sqrt(frac)) * (frac < 1 ? frac : 1) + 4 * noise.noise(x / 6.0, z / 6.0, 17);
            h = Math.max(h, ph);
        }
        int q = (int) (Math.floor(h / 2) * 2);
        if (noise.noise(x / 5.0, z / 5.0, 11) > 0.4) q++;
        return FLOOR + Math.max(1, q);
    }

    private boolean mossy(int x, int z) {
        return z < -50 && Math.abs(x) < 60;
    }

    private void buildWall(int x, int z, int top) {
        // grass only where the rock is nearly flat (a ledge or a peak top); a steep face shows bare strata
        int steep = 0;
        for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int n = wallTop(x + o[0], z + o[1]);
            if (n != Integer.MIN_VALUE) steep = Math.max(steep, n - top);
        }
        boolean sandCap = steep <= 1 && noise.noise(x / 7.0, z / 7.0, 5) > -0.5;
        boolean moss = mossy(x, z);
        for (int y = 94; y <= top; y++) {
            Material m;
            if (y == top) {
                m = sandCap ? (moss || noise.noise(x / 8.0, z / 8.0, 29) > 0.45 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK)
                        : rock(x, y, z, moss);
            } else if (y == top - 1 && sandCap && rnd(x, y, z) < 0.4) {
                m = Material.DIRT;
            } else {
                m = rock(x, y, z, moss);
            }
            set(x, y, z, m);
        }
    }

    private Material rock(int x, int y, int z, boolean moss) {
        if (moss) {
            return pick(x, y, z, Material.STONE, 45, Material.MOSSY_COBBLESTONE, 25, Material.ANDESITE, 20, Material.MOSS_BLOCK, 10);
        }
        // strata: bands about four blocks tall that wander a little, so a cliff reads as layered rock
        int band = Math.floorMod((y + (int) Math.round(4 * noise.noise(x / 23.0, z / 23.0, 41))) / 4, 4);
        return switch (band) {
            // one dominant rock per band with one partner, so strata read as layers rather than speckle
            case 0 -> pick(x, y, z, Material.STONE, 80, Material.ANDESITE, 20);
            case 1 -> pick(x, y, z, Material.ANDESITE, 75, Material.TUFF, 25);
            case 2 -> pick(x, y, z, Material.STONE, 70, Material.CALCITE, 30);
            default -> pick(x, y, z, Material.TUFF, 60, Material.STONE, 40);
        };
    }

    // ---- the bowl floor ----

    private void floor(int x, int z, double d, double r) {
        for (int y = 94; y < FLOOR; y++) set(x, y, z, pick(x, y, z, Material.DIRT, 60, Material.STONE, 40));

        if (warpPad(x, z)) return;
        if (plaza(x, z)) return;
        if (portalPad(x, z)) return;
        if (pedestal(x, z)) return;
        if (paved(x, z)) return;

        // AscendingGens: a mountain valley meadow; worn earth only along the ways, so the grass reads calm
        boolean worn = false;     // paths meet the grass with a crisp border; no scattered earth patches
        set(x, FLOOR, z, worn
                ? pick(x, FLOOR, z, Material.COARSE_DIRT, 45, Material.GRAVEL, 25, Material.ROOTED_DIRT, 15, Material.PACKED_MUD, 15)
                : noise.noise(x / 9.0, z / 9.0, 23) > 0.55 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
        // low grassy mounds with flowers away from paths and features
        if (!reserved(x, z) && d < r - 3) {
            double mound = noise.noise(x / 18.0, z / 18.0, 31);
            // (no raised mounds: they read as boxy bumps at player height)
            // flowers grow in drifts of one kind (planted, not scattered); short grass and ferns elsewhere
            double drift = noise.noise(x / 7.0, z / 7.0, 61);
            if (drift > 0.55 && rnd(x, FLOOR + 1, z) < 0.6) {
                double kind = noise.noise(x / 30.0, z / 30.0, 67);
                set(x, FLOOR + 1, z, kind > 0.3 ? Material.PINK_PETALS : kind > -0.2 ? Material.AZURE_BLUET
                        : kind > -0.5 ? Material.LILY_OF_THE_VALLEY : Material.CORNFLOWER);
            } else if (rnd(x, FLOOR + 1, z) < 0.06) {
                set(x, FLOOR + 1, z, rnd(x, FLOOR + 2, z) < 0.8 ? Material.SHORT_GRASS : Material.FERN);
            }
        }
    }

    /** Distance to the nearest way (the processional way, the three pad paths and the portal court ring). */
    private static double wayDistance(int x, int z) {
        double best = Double.MAX_VALUE;
        if (z >= 10 && z <= 50) best = Math.min(best, Math.max(0, Math.abs(x) - 3));          // processional way
        if (Math.abs(x) >= 10 && Math.abs(x) <= 38) best = Math.min(best, Math.max(0, Math.abs(z) - 2));   // east, west
        if (z <= -10 && z >= -58) best = Math.min(best, Math.max(0, Math.abs(x) - 2));        // north
        double court = Math.hypot(x - PORTAL_X, z - PORTAL_Z);
        best = Math.min(best, Math.max(0, Math.max(7.5 - court, court - 10.0)));
        return best;
    }

    /** Paves the ways: stone brick bodies with polished andesite borders and gravel shoulders. */
    private boolean paved(int x, int z) {
        double court = Math.hypot(x - PORTAL_X, z - PORTAL_Z);
        boolean inCourt = court < 10.5;
        boolean ring = court >= 7.5 && court <= 10.0;
        boolean way = !inCourt && z >= 10 && z <= 50 && Math.abs(x) <= 3;
        boolean side = (Math.abs(x) >= 10 && Math.abs(x) <= 38 && Math.abs(z) <= 2) || (z <= -10 && z >= -58 && Math.abs(x) <= 2);
        if (ring || way || side) {
            boolean border = ring ? (court > 9.4 || court < 8.1) : way ? Math.abs(x) == 3 : (Math.abs(x) >= 10 ? Math.abs(z) == 2 : Math.abs(x) == 2);
            Material m = border ? Material.POLISHED_ANDESITE
                    : (way && x == 0 && Math.floorMod(z, 6) == 0) ? Material.CHISELED_STONE_BRICKS
                    : pick(x, FLOOR, z, Material.STONE_BRICKS, 55, Material.MOSSY_STONE_BRICKS, 18,
                    Material.CRACKED_STONE_BRICKS, 12, Material.POLISHED_ANDESITE, 15);
            set(x, FLOOR, z, m);
            return true;
        }
        if (inCourt && court < 7.5) {                                   // the gate garden inside the ring
            set(x, FLOOR, z, court < 3.5 ? Material.POLISHED_ANDESITE : Material.MOSS_BLOCK);
            if (court >= 4.5 && court < 7.0 && rnd(x, FLOOR + 1, z) < 0.35)
                set(x, FLOOR + 1, z, pick(x, FLOOR + 1, z, Material.PINK_PETALS, 40, Material.SHORT_GRASS, 30, Material.LILY_OF_THE_VALLEY, 30));
            return true;
        }
        return false;
    }

    /** 14B: 5x5 pads at spawn: standing on one warps you to the Mine / Farm / Lake (see Warps). */
    private boolean warpPad(int x, int z) {
        int[][] pads = {{MINE_PAD_X, MINE_PAD_Z}, {FARM_PAD_X, FARM_PAD_Z}, {LAKE_PAD_X, LAKE_PAD_Z}};
        Material[][] mats = {
                {Material.LODESTONE, Material.POLISHED_DEEPSLATE, Material.POLISHED_ANDESITE},
                {Material.HAY_BLOCK, Material.MOSS_BLOCK, Material.POLISHED_ANDESITE},
                {Material.SEA_LANTERN, Material.PRISMARINE_BRICKS, Material.POLISHED_ANDESITE}};
        for (int i = 0; i < pads.length; i++) {
            int dx = x - pads[i][0], dz = z - pads[i][1];
            if (Math.abs(dx) > 2 || Math.abs(dz) > 2) continue;
            Material m;
            if (dx == 0 && dz == 0) m = mats[i][0];
            else if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) m = mats[i][1];
            else m = mats[i][2];
            set(x, FLOOR, z, m);
            return true;
        }
        return false;
    }

    // ================================================================== 14B: the Mine zone

    private static boolean inMineZone(int x, int z) {
        return Math.abs(x - MX) <= MZONE && Math.abs(z - MZ) <= MZONE;
    }

    private static boolean inPit(int x, int z) {
        return x >= PIT_X1 && x <= PIT_X2 && z >= PIT_Z1 && z <= PIT_Z2;
    }

    /** Blocks outside the pit (0 = inside the pit). */
    private static int rimDistance(int x, int z) {
        int dx = Math.max(PIT_X1 - x, x - PIT_X2), dz = Math.max(PIT_Z1 - z, z - PIT_Z2);
        return Math.max(0, Math.max(dx, dz));
    }

    private static boolean minePlatform(int x, int z) {
        return Math.abs(x - MX) <= 6 && z >= PIT_Z2 + RIM + 1 && z <= PIT_Z2 + RIM + 10;
    }

    /** How far out the cave goes (1 = cave wall). */
    private double caveDistance(int x, int z) {
        return Math.hypot((x - MX) / 92.0, (z - MZ) / 78.0) + 0.05 * noise.noise(x / 12.0, z / 12.0, 61);
    }

    private void mineZone(int x, int z) {
        if (Math.abs(x - MX) == MZONE || Math.abs(z - MZ) == MZONE) {
            for (int y = 60; y <= CEILING; y++) set(x, y, z, Material.BARRIER);
            return;
        }
        set(x, CEILING, z, Material.BARRIER);
        for (int y = 80; y < PIT_Y1 - 1; y++) set(x, y, z, deepRock(x, y, z));
        if (inPit(x, z)) {
            set(x, PIT_Y1 - 1, z, Material.BEDROCK);
            // one plain block; every player sees it as the ore they picked at the Ore Selector
            for (int y = PIT_Y1; y <= FLOOR; y++) set(x, y, z, plugin.gameplay().mineBase);
            return;
        }
        for (int y = PIT_Y1 - 1; y < FLOOR; y++) set(x, y, z, deepRock(x, y, z));
        int k = rimDistance(x, z);
        if (k <= RIM) { mineRim(x, z, k); return; }
        if (minePlatform(x, z)) { minePlatformColumn(x, z); return; }
        if (pedestal(x, z)) return;

        double d = caveDistance(x, z);
        if (d > 1) {
            // the sanctuary's wall: a steep rise, a walkable ledge eight blocks up (deep on the north side, where the
            // Mine Temple stands), then the ridge and distinct peaks (docs/BUILDING_STANDARDS.md: layered, not a ring)
            double t = (d - 1) * 85;
            int ledgeEnd = z < MZ - 60 ? 24 : 9;
            double h;
            if (t < 2.5) h = t * 3.2;
            else if (t < ledgeEnd) h = MINE_LEDGE;
            else h = Math.min(MINE_LEDGE + (t - ledgeEnd) * 2.8 + 5 * noise.noise(x / 9.0, z / 9.0, 63),
                    34 + 8 * noise.noise(x / 30.0, z / 30.0, 65));
            for (int[] pk : MINE_PEAKS) {
                double dist = Math.hypot(x - pk[0], z - pk[1]);
                double ang = Math.atan2(z - pk[1], x - pk[0]);
                double radius = pk[3] * (1 + 0.25 * noise.noise(Math.cos(ang) * 1.5 + pk[0], Math.sin(ang) * 1.5));
                if (dist >= radius) continue;
                double frac = Math.min(1, (1 - dist / radius) / 0.45);
                h = Math.max(h, pk[2] * (0.35 + 0.65 * Math.sqrt(frac)) * frac + 3 * noise.noise(x / 6.0, z / 6.0, 17));
            }
            boolean ledge = t >= 2.5 && t < ledgeEnd && h <= MINE_LEDGE + 0.01;
            if (ledge) {
                for (int y = FLOOR; y < FLOOR + MINE_LEDGE; y++) set(x, y, z, rock(x, y, z, false));
                boolean edge = t < 3.5;
                set(x, FLOOR + MINE_LEDGE, z, edge ? Material.POLISHED_ANDESITE
                        : noise.noise(x / 8.0, z / 8.0, 71) > 0.4 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
                if (edge) set(x, FLOOR + MINE_LEDGE + 1, z, Math.floorMod(x + z, 4) == 0 ? Material.DIORITE_WALL : Material.DIORITE_SLAB);
                return;
            }
            int top = FLOOR + Math.max(2, (int) h);
            for (int y = FLOOR; y <= top; y++) {
                double v = rnd(x, y, z);
                Material m = v < 0.025 ? pick(x, y + 7, z, Material.COAL_ORE, 30, Material.IRON_ORE, 25, Material.COPPER_ORE, 20,
                        Material.GOLD_ORE, 10, Material.LAPIS_ORE, 8, Material.DIAMOND_ORE, 4, Material.EMERALD_ORE, 3)
                        : y > top - 2 && noise.noise(x / 6.0, z / 6.0, 67) > 0.2 ? Material.MOSS_BLOCK
                        : rock(x, y, z, false);
                set(x, y, z, m);
            }
            return;
        }
        // the sanctuary garden around the field: grass with moss drifts and fern clumps (was grey rubble)
        boolean moss = noise.noise(x / 11.0, z / 11.0, 69) > 0.35;
        set(x, FLOOR, z, moss ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
        if (rnd(x, FLOOR + 1, z) < 0.07) set(x, FLOOR + 1, z, moss ? Material.FERN : Material.SHORT_GRASS);
    }

    /** The Mine sanctuary's ledge height and its peaks (x, z, height, base radius). */
    private static final int MINE_LEDGE = 8;
    private static final int[][] MINE_PEAKS = {
            {MX - 42, MZ - 100, 92, 13}, {MX + 38, MZ - 102, 88, 13}, {MX, MZ - 106, 100, 12},
            {MX + 104, MZ - 34, 72, 11}, {MX + 104, MZ + 38, 66, 11}, {MX - 104, MZ - 38, 70, 11},
            {MX - 104, MZ + 34, 64, 11}, {MX - 78, MZ + 92, 58, 12}, {MX + 78, MZ + 92, 60, 12}};

    private Material deepRock(int x, int y, int z) {
        return pick(x, y, z, Material.DEEPSLATE, 40, Material.TUFF, 20, Material.COBBLED_DEEPSLATE, 15,
                Material.STONE, 15, Material.SMOOTH_BASALT, 10);
    }

    /** Deepslate walkway around the pit with a minecart track and timber posts with lanterns. */
    private void mineRim(int x, int z, int k) {
        Material m;
        // a stone walkway around the field: polished edges, a chiselled centre line (was a mine-cart track)
        if (k == 1 || k == RIM) m = Material.POLISHED_ANDESITE;
        else if (k == 3) m = Material.CHISELED_STONE_BRICKS;
        else m = pick(x, FLOOR, z, Material.STONE_BRICKS, 60, Material.MOSSY_STONE_BRICKS, 20, Material.CRACKED_STONE_BRICKS, 20);
        set(x, FLOOR, z, m);
        boolean corner = Math.max(PIT_X1 - x, x - PIT_X2) > 0 && Math.max(PIT_Z1 - z, z - PIT_Z2) > 0;
        // stone lanterns every 12 blocks along the outer edge (were timber posts)
        if (k == RIM && !corner && Math.floorMod((z > PIT_Z2 || z < PIT_Z1) ? x - MX : z - MZ, 12) == 0
                && !(Math.abs(x - MX) <= 8 && z > PIT_Z2)) {
            set(x, FLOOR + 1, z, Material.STONE_BRICK_WALL);
            set(x, FLOOR + 2, z, Material.STONE_BRICK_WALL);
            set(x, FLOOR + 3, z, Material.LANTERN);
            set(x, FLOOR + 4, z, Material.STONE_BRICK_SLAB);
        }
    }

    /** Arrival platform south of the pit: blackstone with a sea-lantern inlay and the Ore Selector. */
    private void minePlatformColumn(int x, int z) {
        if (pedestal(x, z)) return;
        int dx = Math.abs(x - MX), dz = z - (PIT_Z2 + RIM + 1);
        Material m;
        // a stone forecourt with a jade line down its centre (was black blackstone with sea lanterns)
        if (dx == 6 || dz == 9) m = Material.POLISHED_ANDESITE;
        else if (dx == 0 && dz % 3 == 1) m = Material.VERDANT_FROGLIGHT;
        else if (dx == 0) m = Material.DARK_PRISMARINE;
        else m = pick(x, FLOOR, z, Material.STONE_BRICKS, 70, Material.MOSSY_STONE_BRICKS, 15, Material.CRACKED_STONE_BRICKS, 15);
        set(x, FLOOR, z, m);
        if ((dx == 6) && (dz == 0 || dz == 9)) {
            set(x, FLOOR + 1, z, Material.STONE_BRICK_WALL);
            set(x, FLOOR + 2, z, Material.LANTERN);
        }
    }

    // ================================================================== 14B: the Farm zone

    private static boolean inFarmZone(int x, int z) {
        return Math.abs(x - FX) <= FZONE && Math.abs(z - FZ) <= FZONE;
    }

    /** Radius of the field in this direction: a wobbly, petal-shaped circle (not a square). */
    private double farmEdge(int x, int z) {
        double a = Math.atan2(z - FZ, x - FX);
        return FARM_R + 9 * noise.noise(Math.cos(a) * 1.5 + 200, Math.sin(a) * 1.5 + 200) + 5 * Math.sin(3 * a + 0.7);
    }

    private static boolean farmPath(int x, int z, double r) {
        return Math.abs(x - FX) <= 1 || Math.abs(z - FZ) <= 1 || (r >= 48 && r < 50.6);
    }

    private void farmZone(int x, int z) {
        if (Math.abs(x - FX) == FZONE || Math.abs(z - FZ) == FZONE) {
            for (int y = 60; y <= CEILING; y++) set(x, y, z, Material.BARRIER);
            return;
        }
        set(x, CEILING, z, Material.BARRIER);
        for (int y = 94; y < FLOOR; y++) set(x, y, z, y < 97 ? Material.STONE : Material.DIRT);
        double r = Math.hypot(x - FX, z - FZ);
        double edge = farmEdge(x, z);

        if (r <= 7.5) { farmPlaza(x, z, r); return; }
        if (r < edge) {
            if (farmPath(x, z, r)) {
                set(x, FLOOR, z, Material.DIRT_PATH);
            } else {
                // a field of plants on rooted dirt; every player sees it as the crop they picked
                set(x, FLOOR, z, Material.ROOTED_DIRT);
                set(x, FLOOR + 1, z, plugin.gameplay().farmBase);
            }
            return;
        }
        if (r < edge + 1.3) {
            // azalea hedge around the field, open where the paths go through
            set(x, FLOOR, z, Material.GRASS_BLOCK);
            if (!(Math.abs(x - FX) <= 1 || Math.abs(z - FZ) <= 1)) {
                Leaves hedge = (Leaves) (rnd(x, FLOOR + 1, z) < 0.3 ? Material.FLOWERING_AZALEA_LEAVES : Material.AZALEA_LEAVES).createBlockData();
                hedge.setPersistent(true);
                data(x, FLOOR + 1, z, hedge);
            } else {
                set(x, FLOOR, z, Material.DIRT_PATH);
            }
            return;
        }
        if (r < edge + 5) {
            // gravel path around the hedge, lantern posts now and then
            set(x, FLOOR, z, pick(x, FLOOR, z, Material.DIRT_PATH, 60, Material.COARSE_DIRT, 25, Material.GRAVEL, 15));
            return;
        }
        // rice terraces (梯田) rising in rings around the field: four blocks deep, three high, mossy retaining walls,
        // flooded paddies on every other level; above them the slopes go on to natural peaks (was bare dirt hills)
        double hill = r - 134 - 5 * noise.noise(x / 25.0, z / 25.0, 71);
        if (hill > 0) {
            int level = (int) (hill / 4);
            double frac = hill - level * 4;
            if (level < 6) {
                int top = FLOOR + 3 * level;
                for (int y = FLOOR; y < top; y++) set(x, y, z, frac < 1 && y >= top - 3
                        ? pick(x, y, z, Material.MOSSY_STONE_BRICKS, 55, Material.STONE_BRICKS, 25, Material.MOSSY_COBBLESTONE, 20)
                        : rock(x, y, z, false));
                boolean paddy = level % 2 == 1 && frac >= 1.2 && frac < 3.4;
                if (paddy) {
                    set(x, top - 1, z, Material.CLAY);
                    set(x, top, z, Material.WATER);
                    if (rnd(x, top + 1, z) < 0.06) set(x, top + 1, z, Material.LILY_PAD);
                } else {
                    set(x, top, z, level == 0 ? Material.GRASS_BLOCK : frac < 1 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
                    if (frac >= 1 && rnd(x, top + 1, z) < 0.18) set(x, top + 1, z, Material.SHORT_GRASS);
                }
                return;
            }
            double over = hill - 24;
            int top = FLOOR + 18 + (int) Math.min(48, over * 2.2 + 4 * noise.noise(x / 8.0, z / 8.0, 73));
            for (int y = FLOOR; y <= top; y++) {
                set(x, y, z, y == top && over < 12 ? Material.GRASS_BLOCK : rock(x, y, z, false));
            }
            if (over < 12) meadowPlant(x, top + 1, z);
            return;
        }
        // meadow
        set(x, FLOOR, z, noise.noise(x / 9.0, z / 9.0, 75) > 0.55 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
        meadowPlant(x, FLOOR + 1, z);
    }

    private void meadowPlant(int x, int y, int z) {
        double v = rnd(x, y, z);
        if (v < 0.10) set(x, y, z, pick(x, y + 3, z, Material.FERN, 30, Material.POPPY, 12, Material.DANDELION, 12,
                Material.CORNFLOWER, 10, Material.OXEYE_DAISY, 10, Material.AZURE_BLUET, 10, Material.ALLIUM, 8, Material.LILY_OF_THE_VALLEY, 8));
    }

    /** Stone plaza in the middle of the field with a little fountain and the Crop Selector. */
    private void farmPlaza(int x, int z, double r) {
        if (pedestal(x, z)) return;
        if (r < 1.6) {
            set(x, FLOOR - 1, z, Material.STONE_BRICKS);
            set(x, FLOOR, z, Material.WATER);
            if (x == FX && z == FZ) {
                set(x, FLOOR - 1, z, Material.SEA_LANTERN);
            }
            return;
        }
        if (r < 2.6) {
            set(x, FLOOR, z, Material.MOSSY_STONE_BRICKS);
            set(x, FLOOR + 1, z, Material.MOSSY_STONE_BRICK_WALL);
            return;
        }
        set(x, FLOOR, z, r > 6.5 ? Material.STONE_BRICKS
                : pick(x, FLOOR, z, Material.STONE_BRICKS, 45, Material.MOSSY_STONE_BRICKS, 35, Material.CRACKED_STONE_BRICKS, 20));
    }

    // ================================================================== the Lake zone

    private static boolean inLakeZone(int x, int z) {
        return Math.abs(x - LX) <= LZONE && Math.abs(z - LZ) <= LZONE;
    }

    /** Radius of the lake in this direction (a wobbly circle, about 44-58). */
    private double lakeEdge(int x, int z) {
        double a = Math.atan2(z - LZ, x - LX);
        return LAKE_R + 6 * noise.noise(Math.cos(a) * 1.4 + 300, Math.sin(a) * 1.4 + 300) + 3 * Math.sin(2 * a + 1.3);
    }

    private static boolean lakeDock(int x, int z) {
        return Math.abs(x - LX) <= 1 && z >= DOCK_Z1 && z <= DOCK_Z2;
    }

    private void lakeZone(int x, int z) {
        if (Math.abs(x - LX) == LZONE || Math.abs(z - LZ) == LZONE) {
            for (int y = 60; y <= CEILING; y++) set(x, y, z, Material.BARRIER);
            return;
        }
        set(x, CEILING, z, Material.BARRIER);
        for (int y = 88; y < FLOOR; y++) set(x, y, z, y < 95 ? Material.STONE : Material.DIRT);
        double r = Math.hypot(x - LX, z - LZ);
        double edge = lakeEdge(x, z);

        // arrival plaza on the south shore
        double pr = Math.hypot(x - LPX, z - LPZ);
        if (pr <= 7.3) { lakePlaza(x, z, pr); return; }

        if (r < ISLAND_R + 1.5 * noise.noise(x / 5.0, z / 5.0, 87)) {
            // the island: a rocky shore rising to a grassy top where the pagoda stands
            boolean top = r < ISLAND_R - 2.5;
            set(x, FLOOR, z, top ? Material.STONE_BRICKS : pick(x, FLOOR, z, Material.ANDESITE, 40, Material.MOSSY_COBBLESTONE, 30, Material.STONE, 30));
            set(x, FLOOR + 1, z, top ? (noise.noise(x / 4.0, z / 4.0, 89) > 0.3 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK)
                    : rnd(x, FLOOR + 1, z) < 0.4 ? Material.MOSSY_COBBLESTONE : Material.AIR);
            return;
        }
        if (r < edge) {
            double fromShore = edge - r, fromIsland = r - ISLAND_R;
            int depth = (int) Math.min(7, 1 + Math.min(fromShore, fromIsland) / 3);
            int bottom = FLOOR - depth;
            set(x, bottom, z, pick(x, bottom, z, Material.SAND, 55, Material.GRAVEL, 20, Material.CLAY, 15, Material.MUD, 10));
            for (int y = bottom + 1; y <= FLOOR; y++) set(x, y, z, Material.WATER);
            double v = rnd(x, bottom, z);
            if (depth >= 3 && v < 0.04) {
                int h = 1 + (int) (rnd(x, bottom + 2, z) * (depth - 2));
                for (int y = 1; y <= h; y++) set(x, bottom + y, z, y == h ? Material.KELP : Material.KELP_PLANT);
            } else if (depth >= 2 && v < 0.14) {
                set(x, bottom + 1, z, Material.SEAGRASS);
            }
            if (!lakeDock(x, z) && fromShore < 6 && rnd(x, FLOOR + 1, z) < 0.03) set(x, FLOOR + 1, z, Material.LILY_PAD);
            if (lakeDock(x, z)) dock(x, z);
            if (Math.abs(x - LX) == 2 && z >= DOCK_Z1 && z <= DOCK_Z2 && Math.floorMod(z, 3) == 0) dockPost(x, z, bottom);
            return;
        }
        if (lakeDock(x, z)) {
            set(x, FLOOR, z, Material.SPRUCE_PLANKS);
            return;
        }
        if (r < edge + 7) {
            // a natural shore: grass down to the water, rock outcrops in clusters, reeds at the edge (was a sand ring)
            boolean rocks = noise.noise(x / 6.0, z / 6.0, 91) > 0.35;
            set(x, FLOOR - 1, z, Material.DIRT);
            set(x, FLOOR, z, rocks ? pick(x, FLOOR, z, Material.ANDESITE, 45, Material.MOSSY_COBBLESTONE, 35, Material.STONE, 20)
                    : noise.noise(x / 5.0, z / 5.0, 93) > 0.4 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
            if (rocks && rnd(x, FLOOR + 1, z) < 0.35) set(x, FLOOR + 1, z, pick(x, FLOOR + 1, z, Material.MOSSY_COBBLESTONE, 50, Material.ANDESITE, 50));
            else if (r < edge + 1.6 && rnd(x, FLOOR + 1, z) < 0.22) {
                int h = 1 + (int) (rnd(x, FLOOR + 2, z) * 3);
                for (int y = 1; y <= h; y++) set(x, FLOOR + y, z, Material.SUGAR_CANE);
            } else if (rnd(x, FLOOR + 1, z) < 0.08) set(x, FLOOR + 1, z, Material.FERN);
            return;
        }
        // hills all round; on the far (north) shore they rise straight behind the water as cliffs, with peaks
        double hill = r - (z < LZ - 20 ? 62 : 92) - 6 * noise.noise(x / 22.0, z / 22.0, 81);
        double peak = 0;
        for (int[] pk : LAKE_PEAKS) {
            double dist = Math.hypot(x - pk[0], z - pk[1]);
            if (dist < pk[3]) peak = Math.max(peak, pk[2] * Math.min(1, (1 - dist / pk[3]) / 0.45));
        }
        if (hill > 0 || peak > 0) {
            int top = FLOOR + (int) Math.max(peak, Math.min(z < LZ - 20 ? 46 : 40, hill * (z < LZ - 20 ? 1.6 : 1.15)
                    + 3 * noise.noise(x / 8.0, z / 8.0, 83)));
            boolean steep = peak > 0 || z < LZ - 20;
            for (int y = FLOOR; y <= top; y++) {
                set(x, y, z, y == top ? (steep && top - FLOOR > 30 ? rock(x, y, z, false) : Material.GRASS_BLOCK)
                        : y > top - 3 && !steep ? Material.DIRT : rock(x, y, z, false));
            }
            if (top > FLOOR) meadowPlant(x, top + 1, z);
            return;
        }
        // meadow around the beach
        set(x, FLOOR, z, noise.noise(x / 9.0, z / 9.0, 85) > 0.55 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
        if (Math.abs(x - LPX) <= 1 && z > LPZ) set(x, FLOOR, z, Material.DIRT_PATH);
        else meadowPlant(x, FLOOR + 1, z);
    }

    private void dock(int x, int z) {
        set(x, FLOOR, z, Material.SPRUCE_PLANKS);
        set(x, FLOOR + 1, z, Material.AIR);
        if (z == DOCK_Z1 && x == LX) set(x, FLOOR + 1, z, Material.LANTERN);
    }

    /** The sect hall: a raised stone terrace with steps, red-pillared white walls and a double-eaved tiled roof. */
    /**
     * The sect hall north-east of the plaza, a secondary building to the Hall of Ascension: a terrace with a stair, a
     * five-bay hall and a dark-tiled hip-and-gable roof (darker and lower than the landmark, so the hierarchy reads).
     */
    private void sectHall(int cx, int cz) {
        com.ascendinggens.world.Architecture a = architecture();
        int f = FLOOR;
        for (int x = cx - 13; x <= cx + 13; x++) for (int z = cz - 11; z <= cz + 11; z++)
            for (int y = f + 1; y <= f + 26; y++) set(x, y, z, Material.AIR);
        a.terrace(cx - 12, cz - 10, cx + 12, cz + 10, f + 1, 2, 4, true);
        a.stairs(cx, 3, f + 1, cz + 12, 2, -1, Material.STONE_BRICK_STAIRS, Material.STONE_BRICKS);
        var pal = com.ascendinggens.world.Architecture.SECT;
        int roofY = a.hall(cx - 9, cz - 6, cx + 9, cz + 6, f + 2, 7, 4, 1, true, pal);
        a.roof(cx, cz, roofY, 12, 9, 5, pal);
        for (int x = cx - 1; x <= cx + 1; x++) set(x, f + 11, cz + 7, Material.GOLD_BLOCK);       // name board
        set(cx, f + 3, cz - 3, Material.POLISHED_BLACKSTONE_BRICKS);                           // the altar
        set(cx, f + 4, cz - 3, Material.CANDLE);
        for (int s = -1; s <= 1; s += 2) {
            set(cx + s * 4, roofY - 1, cz + 8, Material.IRON_CHAIN);
            set(cx + s * 4, roofY - 2, cz + 8, Material.LANTERN);
        }
    }

    private com.ascendinggens.world.Architecture architecture() {
        return new com.ascendinggens.world.Architecture(new com.ascendinggens.world.Architecture.Placer() {
            public void set(int x, int y, int z, Material m) { SpawnBuilder.this.set(x, y, z, m); }

            public void data(int x, int y, int z, BlockData d) { SpawnBuilder.this.data(x, y, z, d); }
        });
    }

    /**
     * The landmark: the Hall of Ascension, straight ahead of the arrival point (spawn faces south). Three stepped
     * terraces with balustrades and a central stair, a seven-bay red-columned hall, a lower eave skirt, an upper
     * storey and a hip-and-gable roof with flying corners (docs/BUILDING_STANDARDS.md, Architecture components).
     */
    private void ascensionHall() {
        com.ascendinggens.world.Architecture a = new com.ascendinggens.world.Architecture(
                new com.ascendinggens.world.Architecture.Placer() {
                    public void set(int x, int y, int z, Material m) { SpawnBuilder.this.set(x, y, z, m); }

                    public void data(int x, int y, int z, BlockData d) { SpawnBuilder.this.data(x, y, z, d); }
                });
        var pal = com.ascendinggens.world.Architecture.CELESTIAL;
        int f = FLOOR;
        for (int x = -30; x <= 30; x++) for (int z = 46; z <= 102; z++)
            for (int y = f + 1; y <= f + 44; y++) set(x, y, z, Material.AIR);
        a.terrace(-27, 52, 27, 100, f + 1, 2, 5, false);
        a.terrace(-21, 58, 21, 96, f + 3, 2, 5, false);
        a.terrace(-16, 63, 16, 92, f + 5, 2, 5, false);
        a.stairs(0, 4, f + 1, 50, 2, 1, Material.STONE_BRICK_STAIRS, Material.STONE_BRICKS);
        a.stairs(0, 4, f + 3, 56, 2, 1, Material.STONE_BRICK_STAIRS, Material.STONE_BRICKS);
        a.stairs(0, 4, f + 5, 61, 2, 1, Material.STONE_BRICK_STAIRS, Material.STONE_BRICKS);
        // stone lanterns flanking the approach
        for (int s = -1; s <= 1; s += 2) for (int z : new int[]{46, 54, 60}) {
            int y = z < 52 ? f + 1 : z < 58 ? f + 3 : f + 5;
            set(s * 8, y, z, Material.STONE_BRICKS);
            set(s * 8, y + 1, z, Material.STONE_BRICK_WALL);
            set(s * 8, y + 2, z, Material.LANTERN);
            set(s * 8, y + 3, z, Material.STONE_BRICK_SLAB);
        }
        // the hall: seven bays, a lower eave skirt, an upper storey and the hip-and-gable roof
        int roofY = a.hall(-14, 67, 14, 83, f + 6, 9, 4, 1, false, pal);
        int skirtTop = a.eave(0, 75, roofY, 18, 12, 4, pal);
        int upper = a.hall(-10, 70, 10, 80, skirtTop - 1, 6, 4, 1, false, pal);
        a.roof(0, 75, upper, 14, 9, 6, pal);
        // the drum tower and the bell tower (鼓楼 / 钟楼) at the front corners of the first terrace, framing the stair
        for (int sx = -1; sx <= 1; sx += 2) {
            int top = a.tower(sx * 24, 55, f + 2, 2, 3, pal);
            set(sx * 24, top, 55, sx < 0 ? Material.NOTE_BLOCK : Material.BELL);
        }
        // the name board over the door and an altar inside
        for (int x = -2; x <= 2; x++) set(x, f + 15, 66, Material.GOLD_BLOCK);
        set(0, f + 7, 80, Material.POLISHED_BLACKSTONE_BRICKS);
        set(0, f + 8, 80, Material.GOLD_BLOCK);
        set(0, f + 9, 80, Material.END_ROD);
        // lanterns under the front eave
        for (int s = -1; s <= 1; s += 2) {
            set(s * 6, roofY - 1, 65, Material.IRON_CHAIN);
            set(s * 6, roofY - 2, 65, Material.LANTERN);
        }
    }

    /** Two waterfalls in the southern peaks either side of the Hall: rim positions (x, z) where they meet the valley. */
    private static final int[][] WATERFALLS = {{58, 92}, {-56, 94}};

    /**
     * A jade moon gate (月门) standing over the domain portal pad, so stepping through the circle takes you home:
     * an ivory inner rim, a dark jade ring, a pale jade outer rim, a gold keystone and stone footings.
     */
    private void moonGate(int cx, int cz) {
        int base = FLOOR + 1;
        double cy = base + 3.6;
        for (int x = -6; x <= 6; x++) for (int y = base; y <= base + 9; y++) {
            double d = Math.hypot(x, y + 0.5 - cy);
            if (d < 3.9 || d > 5.3) continue;
            Material m = d < 4.3 ? Material.POLISHED_DIORITE : d < 4.9 ? Material.DARK_PRISMARINE : Material.PRISMARINE_BRICKS;
            for (int z = cz - 1; z <= cz; z++) set(cx + x, y, z, m);
        }
        set(cx, (int) Math.round(cy + 4.7), cz - 1, Material.GOLD_BLOCK);
        set(cx, (int) Math.round(cy + 4.7), cz, Material.GOLD_BLOCK);
        set(cx, (int) Math.round(cy + 5.6), cz - 1, Material.LANTERN);
        for (int s = -1; s <= 1; s += 2) for (int x = 4; x <= 6; x++) for (int z = cz - 2; z <= cz + 1; z++) {
            set(cx + s * x, base, z, Material.CHISELED_STONE_BRICKS);
        }
    }

    /**
     * The Mine Temple on the north terrace, facing the arrival platform across the field: a stair cut into the rise,
     * a terrace, a seven-bay hall with an eave skirt, an upper storey and a patina-copper hip-and-gable roof.
     */
    private void mineTemple() {
        var a = architecture();
        var pal = com.ascendinggens.world.Architecture.MOUNTAIN;
        int ly = FLOOR + MINE_LEDGE, front = MZ - 83;
        for (int x = MX - 5; x <= MX + 5; x++) for (int z = front - 1; z <= MZ - 70; z++)
            for (int y = FLOOR + 1; y <= ly + 12; y++) set(x, y, z, Material.AIR);
        a.stairs(MX, 3, FLOOR + 1, MZ - 74, MINE_LEDGE, -1, Material.STONE_BRICK_STAIRS, Material.STONE_BRICKS);
        for (int x = MX - 16; x <= MX + 16; x++) for (int z = MZ - 104; z <= front; z++)
            for (int y = ly + 1; y <= ly + 34; y++) set(x, y, z, Material.AIR);
        a.terrace(MX - 15, MZ - 101, MX + 15, front, ly, 2, 4, true);
        int roofY = a.hall(MX - 13, MZ - 97, MX + 13, MZ - 87, ly + 1, 8, 4, 1, true, pal);
        int skirt = a.eave(MX, MZ - 92, roofY, 17, 9, 3, pal);
        int upper = a.hall(MX - 9, MZ - 95, MX + 9, MZ - 89, skirt - 1, 5, 4, 1, true, pal);
        a.roof(MX, MZ - 92, upper, 13, 7, 6, pal);
        for (int x = MX - 2; x <= MX + 2; x++) set(x, ly + 9, MZ - 86, Material.GOLD_BLOCK);
        for (int sx = -1; sx <= 1; sx += 2) {
            set(MX + sx * 6, roofY - 1, MZ - 85, Material.IRON_CHAIN);
            set(MX + sx * 6, roofY - 2, MZ - 85, Material.LANTERN);
        }
    }

    /** The lake's island (radius) and the peaks behind its far shore (x, z, height, radius). */
    private static final double ISLAND_R = 9.5;
    private static final int[][] LAKE_PEAKS = {{LX - 34, LZ - 92, 78, 16}, {LX + 30, LZ - 96, 86, 16}, {LX + 2, LZ - 104, 94, 15}};

    /**
     * The lake's landmarks: a two-storey water pavilion at the end of the dock, a zig-zag stone bridge (九曲桥) from it
     * to the island, a five-storey jade pagoda on the island and a waterfall pouring into the lake from the far cliffs.
     */
    private void lakeLandmarks() {
        var a = architecture();
        var pal = com.ascendinggens.world.Architecture.CELESTIAL;
        // the water pavilion
        for (int x = LX - 6; x <= LX + 6; x++) for (int z = DOCK_Z1 - 6; z <= DOCK_Z1 + 6; z++)
            for (int y = FLOOR + 1; y <= FLOOR + 22; y++) set(x, y, z, Material.AIR);
        for (int x = LX - 4; x <= LX + 4; x++) for (int z = DOCK_Z1 - 4; z <= DOCK_Z1 + 4; z++) {
            set(x, FLOOR - 1, z, Material.STONE_BRICKS);
            set(x, FLOOR, z, Material.POLISHED_ANDESITE);
        }
        a.tower(LX, DOCK_Z1, FLOOR, 3, 2, pal);
        // the zig-zag bridge to the island: three-wide stone decks with diorite rails, turning every few blocks
        int[][] legs = {{0, DOCK_Z1 - 5, DOCK_Z1 - 9}, {4, DOCK_Z1 - 9, DOCK_Z1 - 14}, {-4, DOCK_Z1 - 14, DOCK_Z1 - 19},
                {0, DOCK_Z1 - 19, LZ + (int) ISLAND_R - 1}};
        for (int[] leg : legs) for (int z = leg[1]; z >= leg[2]; z--) for (int dx = -2; dx <= 2; dx++) {
            int x = LX + leg[0] + dx;
            set(x, FLOOR - 1, z, Material.STONE_BRICKS);
            set(x, FLOOR, z, Math.abs(dx) == 2 ? Material.POLISHED_ANDESITE : Material.STONE_BRICKS);
            if (Math.abs(dx) == 2) set(x, FLOOR + 1, z, Math.floorMod(z, 3) == 0 ? Material.DIORITE_WALL : Material.DIORITE_SLAB);
        }
        for (int k = 0; k < legs.length - 1; k++) {     // the turns: open the rail where two legs meet
            int z = legs[k][2], x0 = Math.min(legs[k][0], legs[k + 1][0]) - 1, x1 = Math.max(legs[k][0], legs[k + 1][0]) + 1;
            for (int x = LX + x0; x <= LX + x1; x++) for (int dz = -2; dz <= 2; dz++) {
                set(x, FLOOR, z + dz, Material.STONE_BRICKS);
                set(x, FLOOR + 1, z + dz, Material.AIR);
            }
        }
        // the island pagoda
        a.tower(LX, LZ, FLOOR + 1, 4, 5, 2, pal);
        // the waterfall from the far cliffs and its stream into the lake
        int wz = LZ - 66;
        // the fall follows the real cliff: everything stays inside the rock (nothing hangs in the air), and the water
        // starts two blocks below the cliff top above the gorge
        int crest = FLOOR + 1;
        for (int y = FLOOR + 60; y > FLOOR; y--) if (world.getBlockAt(LX + 11, y, wz - 6).getType().isSolid()) { crest = y - 2; break; }
        for (int x = LX + 8; x <= LX + 14; x++) {
            boolean lining = x == LX + 8 || x == LX + 14;
            for (int z = wz - 6; z <= wz; z++) for (int y = FLOOR + 1; y <= crest + 2; y++) {
                if (!world.getBlockAt(x, y, z).getType().isSolid()) continue;
                if (lining) { if (rnd(x, y, z) < 0.5) set(x, y, z, Material.MOSS_BLOCK); continue; }
                set(x, y, z, z <= wz - 5 && y <= crest ? Material.WATER : Material.AIR);
            }
            for (int z = wz - 6; z <= LZ - (int) lakeEdge(LX + 11, LZ - 60) + 2; z++) {
                if (lining) continue;
                set(x, FLOOR - 1, z, Material.CLAY);
                set(x, FLOOR, z, Material.WATER);
                for (int y = FLOOR + 1; y <= FLOOR + 3; y++) if (z > wz) set(x, y, z, Material.AIR);
            }
        }
    }

    /** A crystal outcrop: amethyst columns of different heights capped with clusters, calcite at the foot. */
    private void crystals(int x, int z, Random r) {
        int n = 3 + r.nextInt(3);
        for (int k = 0; k < n; k++) {
            int dx = k == 0 ? 0 : r.nextInt(5) - 2, dz = k == 0 ? 0 : r.nextInt(5) - 2;
            int h = k == 0 ? 4 + r.nextInt(3) : 1 + r.nextInt(3);
            set(x + dx, FLOOR, z + dz, Material.CALCITE);
            for (int y = 1; y <= h; y++) set(x + dx, FLOOR + y, z + dz, y == h && k > 0 ? Material.BUDDING_AMETHYST : Material.AMETHYST_BLOCK);
            set(x + dx, FLOOR + h + 1, z + dz, Material.AMETHYST_CLUSTER);
        }
    }

    /** A stone lantern (石灯籠): a plinth, a post, a lit firebox and a cap. */
    private void stoneLantern(int x, int z) {
        int y = FLOOR + 1;
        set(x, y, z, Material.STONE_BRICK_WALL);
        set(x, y + 1, z, Material.STONE_BRICK_WALL);
        set(x, y + 2, z, Material.LANTERN);
        set(x, y + 3, z, Material.STONE_BRICK_SLAB);
    }

    /**
     * A waterfall: a gorge cut into the peak at the rim, a sheet of water down its back wall and a pool at its foot
     * with a mossy rim, lily pads and splash rocks.
     */
    private void waterfall(int wx, int wz) {
        double a = Math.atan2(wz, wx);
        double ox = Math.cos(a), oz = Math.sin(a), tx = -oz, tz = ox;     // outwards and along the rim
        // the gorge: three columns wide, cut from the rim into the peak; water on its back wall
        // a five-wide sheet of water from about 46 blocks up, in a gorge lined with moss
        int crest = FLOOR + 46;
        for (int depth = 0; depth <= 5; depth++) for (int w = -3; w <= 3; w++) {
            int x = (int) Math.round(wx + ox * depth + tx * w), z = (int) Math.round(wz + oz * depth + tz * w);
            int top = wallTop(x, z);
            if (top == Integer.MIN_VALUE) top = FLOOR + 30;
            boolean lining = Math.abs(w) == 3;
            for (int y = FLOOR + 1; y <= Math.min(top, crest + 2); y++) {
                if (lining) {
                    if (rnd(x, y, z) < 0.55) set(x, y, z, Material.MOSS_BLOCK);
                } else if (depth >= 4) {
                    set(x, y, z, y <= crest ? Material.WATER : rock(x, y, z, true));
                } else {
                    set(x, y, z, Material.AIR);
                }
            }
            if (!lining) {
                set(x, FLOOR, z, Material.WATER);
                set(x, FLOOR - 1, z, Material.STONE);
            }
        }
        // the pool at its foot
        int px = (int) Math.round(wx - ox * 4), pz = (int) Math.round(wz - oz * 4);
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            double r = Math.hypot(dx, dz) + 0.6 * noise.noise((px + dx) / 3.0, (pz + dz) / 3.0, 7);
            int x = px + dx, z = pz + dz;
            if (r < 4.2) {
                set(x, FLOOR - 2, z, Material.CLAY);
                set(x, FLOOR - 1, z, Material.WATER);
                set(x, FLOOR, z, Material.WATER);
                set(x, FLOOR + 1, z, Material.AIR);
                if (rnd(x, FLOOR + 1, z) < 0.12 && r > 2) set(x, FLOOR + 1, z, Material.LILY_PAD);
            } else if (r < 5.6) {
                set(x, FLOOR, z, pick(x, FLOOR, z, Material.MOSSY_COBBLESTONE, 35, Material.ANDESITE, 30, Material.MOSS_BLOCK, 35));
                if (rnd(x, FLOOR + 1, z) < 0.25) set(x, FLOOR + 1, z, pick(x, FLOOR + 1, z, Material.MOSSY_COBBLESTONE, 40,
                        Material.FERN, 30, Material.ANDESITE, 30));
            }
        }
    }

    /** A bell tower: a stone base, an open red-pillared belfry with a bronze bell, and a tiled roof. */
    private void bellTower(int cx, int cz) {
        com.ascendinggens.world.Architecture a = architecture();
        for (int x = cx - 7; x <= cx + 7; x++) for (int z = cz - 7; z <= cz + 7; z++)
            for (int y = FLOOR + 1; y <= FLOOR + 36; y++) set(x, y, z, Material.AIR);
        a.terrace(cx - 6, cz - 6, cx + 6, cz + 6, FLOOR + 1, 2, 2, true);
        a.stairs(cx, 1, FLOOR + 1, cz + 8, 2, -1, Material.STONE_BRICK_STAIRS, Material.STONE_BRICKS);
        int top = a.tower(cx, cz, FLOOR + 2, 4, 3, com.ascendinggens.world.Architecture.SECT);
        set(cx, top, cz, Material.BELL);
    }

    /** A roofed pavilion on the water at the end of the dock: four red posts, railings, a tiled roof, a lantern. */
    private void pavilion(int cx, int cz) {
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            set(cx + dx, FLOOR, cz + dz, Math.abs(dx) == 3 || Math.abs(dz) == 3 ? Material.STRIPPED_SPRUCE_LOG : Material.SPRUCE_PLANKS);
            for (int y = FLOOR + 1; y <= FLOOR + 9; y++) set(cx + dx, y, cz + dz, Material.AIR);
        }
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2)
            for (int y = 1; y <= 4; y++) set(cx + sx * 3, FLOOR + y, cz + sz * 3, Material.STRIPPED_MANGROVE_LOG);
        for (int d = -2; d <= 2; d++) {
            set(cx + d, FLOOR + 1, cz - 3, Material.SPRUCE_FENCE);                      // the lake side
            set(cx - 3, FLOOR + 1, cz + d, Material.SPRUCE_FENCE);
            set(cx + 3, FLOOR + 1, cz + d, Material.SPRUCE_FENCE);
            if (Math.abs(d) == 2) set(cx + d, FLOOR + 1, cz + 3, Material.SPRUCE_FENCE);  // the dock side stays open
        }
        hipRoof(cx, cz, FLOOR + 5, 4, 4, Material.DEEPSLATE_TILES);
        set(cx, FLOOR + 4, cz, Material.LANTERN);
        set(cx, FLOOR + 1, cz, Material.AIR);
    }

    private void dockPost(int x, int z, int bottom) {
        for (int y = bottom; y <= FLOOR; y++) set(x, y, z, Material.SPRUCE_LOG);
        set(x, FLOOR + 1, z, Material.SPRUCE_FENCE);
        if (Math.floorMod(z, 9) == 0) set(x, FLOOR + 2, z, Material.LANTERN);
    }

    /** Prismarine and spruce plaza where you arrive at the lake: the Fish Selector and the Pet Egg stand here. */
    private void lakePlaza(int x, int z, double r) {
        set(x, FLOOR - 1, z, Material.STONE_BRICKS);
        if (pedestal(x, z)) return;
        int ax = Math.abs(x - LPX), az = Math.abs(z - LPZ);
        Material m;
        // the spawn's stone language: a glowing heart, an ivory disc, a jade ring, stone flags, a polished border
        boolean spoke = ax == 0 || az == 0 || ax == az;
        if (r < 1.6) m = Material.PEARLESCENT_FROGLIGHT;
        else if (r < 2.8) m = Material.POLISHED_DIORITE;
        else if (r < 3.6) m = Material.DARK_PRISMARINE;
        else if (r < 6.3) m = spoke ? Material.POLISHED_ANDESITE : pick(x, FLOOR, z, Material.STONE_BRICKS, 75, Material.MOSSY_STONE_BRICKS, 25);
        else m = Material.POLISHED_ANDESITE;
        // the Pet Egg's dais (west side)
        if (Math.abs(x - (LPX - 5)) <= 1 && Math.abs(z - LPZ) <= 1) m = (x == LPX - 5 && z == LPZ) ? Material.CHISELED_STONE_BRICKS : Material.POLISHED_DIORITE;
        set(x, FLOOR, z, m);
        if (ax == 5 && az == 5) stoneLantern(x, z);
    }

    /** Prismarine mosaic plaza (radius 10) around the spawn point. */
    private boolean plaza(int x, int z) {
        double r = Math.sqrt((double) x * x + (double) z * z);
        if (r > 10.3) return false;
        int ax = Math.abs(x), az = Math.abs(z);
        Material m;
        // a calm stone court: a glowing heart, an ivory disc, a jade ring, stone flags with eight compass spokes,
        // a second jade ring and a polished border (was a teal-and-white checkerboard)
        boolean spoke = x == 0 || z == 0 || ax == az;
        if (r < 1.6) m = Material.PEARLESCENT_FROGLIGHT;
        else if (r < 3.0) m = Material.POLISHED_DIORITE;
        else if (r < 3.9) m = Material.DARK_PRISMARINE;
        else if (r < 8.5) m = spoke ? Material.POLISHED_ANDESITE
                : pick(x, FLOOR, z, Material.STONE_BRICKS, 70, Material.MOSSY_STONE_BRICKS, 15, Material.CRACKED_STONE_BRICKS, 15);
        else if (r < 9.3) m = Material.DARK_PRISMARINE;
        else m = Material.POLISHED_ANDESITE;
        set(x, FLOOR, z, m);
        // four stone lanterns on the diagonals
        if (ax == 6 && az == 6) {
            set(x, FLOOR + 1, z, Material.STONE_BRICK_WALL);
            set(x, FLOOR + 2, z, Material.LANTERN);
            set(x, FLOOR + 3, z, Material.STONE_BRICK_SLAB);
        }
        return true;
    }

    /** 5x5 purple pad south of the plaza. Standing on it takes you to your island (IslandPortal). */
    private boolean portalPad(int x, int z) {
        int dx = x - PORTAL_X, dz = z - PORTAL_Z;
        if (Math.abs(dx) > 2 || Math.abs(dz) > 2) return false;
        Material m;
        if (dx == 0 && dz == 0) m = Material.VERDANT_FROGLIGHT;         // a jade moon-gate threshold
        else if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) m = Material.PRISMARINE_BRICKS;
        else m = Material.POLISHED_DIORITE;
        set(x, FLOOR, z, m);
        return true;
    }

    private boolean pedestal(int x, int z) {
        for (int[] p : PEDESTALS) {
            if (Math.abs(x - p[0]) <= 1 && Math.abs(z - p[1]) <= 1) {
                set(x, FLOOR, z, Material.POLISHED_BLACKSTONE_BRICKS);
                if (x == p[0] && z == p[1]) set(x, FLOOR + 1, z, Material.POLISHED_BLACKSTONE);
                return true;
            }
        }
        return false;
    }

    /** Areas kept clear of dunes and decorations: plaza, paths, pads, portal, pedestals, the zones' fields. */
    private boolean reserved(int x, int z) {
        if (inMineZone(x, z)) return rimDistance(x, z) <= RIM + 3 || minePlatform(x, z)
                || com.abyssalgens.afk.AfkZone.reserved(x, z);
        if (inFarmZone(x, z)) return Math.hypot(x - FX, z - FZ) < farmEdge(x, z) + 6
                || com.abyssalgens.afk.AfkZone.reserved(x, z);
        if (inLakeZone(x, z)) return Math.hypot(x - LX, z - LZ) < lakeEdge(x, z) + 8
                || Math.hypot(x - LPX, z - LPZ) < 12 || (Math.abs(x - LPX) <= 3 && z > LPZ);
        if (x * x + z * z < 14 * 14) return true;
        if (wayDistance(x, z) <= 3) return true;                                         // ways and the portal court
        for (int[] w : WATERFALLS) if (Math.hypot(x - w[0], z - w[1]) < 9) return true;   // waterfall pools
        if (Math.abs(x - HALL_X) <= 13 && Math.abs(z - HALL_Z) <= 13) return true;      // the sect hall and its stair
        if (Math.abs(x) <= 36 && z >= 42 && z <= 104) return true;                       // the Hall of Ascension
        if (Math.abs(x - TOWER_X) <= 8 && Math.abs(z - TOWER_Z) <= 9) return true;     // the bell tower and its stair
        if (Math.abs(x - PORTAL_X) <= 6 && z >= PORTAL_Z - 6 && z <= PORTAL_Z + 7) return true;
        if (Math.abs(x - MINE_PAD_X) <= 6 && Math.abs(z - MINE_PAD_Z) <= 6) return true;
        if (Math.abs(x - FARM_PAD_X) <= 6 && Math.abs(z - FARM_PAD_Z) <= 6) return true;
        if (Math.abs(x - LAKE_PAD_X) <= 6 && Math.abs(z - LAKE_PAD_Z) <= 6) return true;
        if (Math.abs(z) <= 4 && x >= LAKE_PAD_X && x <= FARM_PAD_X) return true;   // east + west paths
        if (Math.abs(x) <= 4 && z >= MINE_PAD_Z && z <= PORTAL_Z) return true; // north + south paths
        for (int[] p : PEDESTALS) if (Math.abs(x - p[0]) <= 4 && Math.abs(z - p[1]) <= 4) return true;
        return false;
    }

    // ================================================================== pass 2: decorations

    private void startDecorations() {
        task.cancel();
        Random rng = new Random(424242L);
        List<int[]> used = new ArrayList<>();

        // the sect hall and the bell tower
        jobs.add(() -> sectHall(HALL_X, HALL_Z));
        jobs.add(this::ascensionHall);
        jobs.add(() -> bellTower(TOWER_X, TOWER_Z));

        // the pavilion at the end of the lake dock
        jobs.add(this::lakeLandmarks);

        // the domain portal is a jade moon gate over its pad; lanterns ring its court and line the processional way
        jobs.add(() -> moonGate(PORTAL_X, PORTAL_Z));
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(22.5 + 45 * k);
            int lx = PORTAL_X + (int) Math.round(Math.cos(a) * 11.5), lz = PORTAL_Z + (int) Math.round(Math.sin(a) * 11.5);
            jobs.add(() -> stoneLantern(lx, lz));
        }
        for (int z : new int[]{12, 17, 43, 47}) for (int sx = -1; sx <= 1; sx += 2) {
            int lx = sx * 5;
            jobs.add(() -> stoneLantern(lx, z));
        }
        for (int[] c : new int[][]{{-12, 14}, {12, 15}, {-13, 46}, {12, 45}}) {
            jobs.add(() -> cherry(c[0], FLOOR + 1, c[1], new Random(c[0] * 131L + c[1])));
        }
        for (int[] w : WATERFALLS) jobs.add(() -> waterfall(w[0], w[1]));
        // paifang gateways over the paths to the Mine (north), the Farm (east) and the Lake (west): wayfinding
        jobs.add(() -> architecture().paifang(0, -40, true, FLOOR, 4, 7, com.ascendinggens.world.Architecture.CELESTIAL));
        jobs.add(() -> architecture().paifang(26, 0, false, FLOOR, 4, 7, com.ascendinggens.world.Architecture.CELESTIAL));
        jobs.add(() -> architecture().paifang(-26, 0, false, FLOOR, 4, 7, com.ascendinggens.world.Architecture.CELESTIAL));

        // on the bowl floor
        floorJobs(rng, used, 9, 22, (x, z, r) -> spire(x, z, r));
        floorJobs(rng, used, 14, 12, (x, z, r) -> cherry(x, FLOOR + 1, z, r));
        floorJobs(rng, used, 10, 9, (x, z, r) -> bamboo(x, FLOOR + 1, z, r));
        // mossy boulders half sunk in the meadow (were white calcite heaps and mud blobs)
        floorJobs(rng, used, 9, 12, (x, z, r) -> blob(x, FLOOR - 1, z, 1.6 + r.nextDouble() * 1.4, 1.4 + r.nextDouble(), r,
                Material.ANDESITE, 35, Material.MOSSY_COBBLESTONE, 30, Material.STONE, 20, Material.MOSS_BLOCK, 15));
        floorJobs(rng, used, 6, 9, (x, z, r) -> blob(x, FLOOR, z, 2 + r.nextDouble(), 1.5 + r.nextDouble(), r,
                Material.FLOWERING_AZALEA_LEAVES, 45, Material.AZALEA_LEAVES, 35, Material.MOSS_BLOCK, 20));
        floorJobs(rng, used, 6, 10, (x, z, r) -> pine(x, FLOOR + 1, z, r));

        // ---- the Lake zone: palms around the beach, trees and lamp posts in the meadow ----
        for (int i = 0; i < 14; i++) {
            double a = Math.toRadians(i * (360.0 / 14) + 9 + rng.nextInt(12));
            jobs.add(() -> {
                // walk outwards until the beach, then put a palm on it
                for (double d = LAKE_R - 12; d < LAKE_R + 26; d += 0.5) {
                    int x = LX + (int) Math.round(Math.cos(a) * d), z = LZ + (int) Math.round(Math.sin(a) * d);
                    double rr = Math.hypot(x - LX, z - LZ);
                    if (rr > lakeEdge(x, z) + 8.5) {
                        if (Math.hypot(x - LPX, z - LPZ) < 14 || Math.abs(x - LX) <= 4) return; // keep the plaza and dock clear
                        cherry(x, FLOOR + 1, z, new Random(x * 31L + z));
                        return;
                    }
                }
            });
        }
        List<int[]> lakeUsed = new ArrayList<>();
        zoneJobs(rng, lakeUsed, 30, 9, this::lakeDecoSpot, (x, z, r) -> tree(x, FLOOR + 1, z, r));
        zoneJobs(rng, lakeUsed, 12, 12, this::lakeDecoSpot, (x, z, r) -> lampPost(x, z, false));

        // on top of the cliffs
        wallJobs(rng, 16, (x, y, z, r) -> pine(x, y, z, r));
        wallJobs(rng, 12, (x, y, z, r) -> bamboo(x, y, z, r));
        wallJobs(rng, 6, (x, y, z, r) -> blob(x, y - 1, z, 2 + r.nextDouble() * 1.5, 1.5 + r.nextDouble(), r,
                Material.FLOWERING_AZALEA_LEAVES, 45, Material.AZALEA_LEAVES, 35, Material.MOSS_BLOCK, 20));
        wallJobs(rng, 8, (x, y, z, r) -> cherry(x, y, z, r));

        // ---- 14B: Mine zone: rock spires and amethyst geodes on the cave floor ----
        List<int[]> mineUsed = new ArrayList<>();
        jobs.add(this::mineTemple);
        for (int[] t : new int[][]{{MX + 98, MZ - 6}, {MX - 98, MZ + 6}}) {
            jobs.add(() -> architecture().tower(t[0], t[1], FLOOR + MINE_LEDGE, 2, 3, com.ascendinggens.world.Architecture.MOUNTAIN));
        }
        jobs.add(() -> architecture().paifang(MX, PIT_Z2 + 3, true, FLOOR, 7, 8, com.ascendinggens.world.Architecture.MOUNTAIN));
        zoneJobs(rng, mineUsed, 8, 16, this::mineDecoSpot, (x, z, r) -> spire(x, z, r));
        zoneJobs(rng, mineUsed, 12, 10, this::mineDecoSpot, (x, z, r) -> crystals(x, z, r));
        zoneJobs(rng, mineUsed, 10, 12, this::mineDecoSpot, (x, z, r) -> stoneLantern(x, z));

        // ---- 14B: Farm zone: barn, windmill, trees, hay and lantern posts ----
        // the harvest pavilion over the well where players arrive, and paifang gates where the paths leave the field
        jobs.add(() -> architecture().pavilion(FX, FZ, FLOOR, 4, 6, com.ascendinggens.world.Architecture.CELESTIAL));
        for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int e = (int) Math.round(farmEdge(FX + dir[0] * 100, FZ + dir[1] * 100)) + 3;
            int gx = FX + dir[0] * e, gz = FZ + dir[1] * e;
            jobs.add(() -> architecture().paifang(gx, gz, dir[0] == 0, FLOOR, 3, 7, com.ascendinggens.world.Architecture.CELESTIAL));
        }
        jobs.add(() -> barn(FX, FZ - 124));
        jobs.add(() -> windmill(FX + 124, FZ));
        jobs.add(() -> barn(FX, FZ + 124));
        List<int[]> farmUsed = new ArrayList<>(List.of(new int[]{FX, FZ - 124}, new int[]{FX + 124, FZ}, new int[]{FX, FZ + 124}));
        zoneJobs(rng, farmUsed, 45, 9, this::farmDecoSpot, (x, z, r) -> tree(x, FLOOR + 1, z, r));
        zoneJobs(rng, farmUsed, 14, 7, this::farmDecoSpot, (x, z, r) -> hay(x, z, r));
        for (int i = 0; i < 24; i++) {
            double a = Math.toRadians(i * 15 + 7.5);
            double rr = FARM_R + 30; // placed on the path ring below
            int px = FX + (int) Math.round(Math.cos(a) * rr), pz = FZ + (int) Math.round(Math.sin(a) * rr);
            jobs.add(() -> {
                // walk inwards until the path ring around the hedge
                double ang = Math.atan2(pz - FZ, px - FX);
                for (double d = FARM_R + 25; d > 50; d -= 0.5) {
                    int x = FX + (int) Math.round(Math.cos(ang) * d), z = FZ + (int) Math.round(Math.sin(ang) * d);
                    double r = Math.hypot(x - FX, z - FZ);
                    if (r < farmEdge(x, z) + 3.5) { lampPost(x, z, false); return; }
                }
            });
        }

        // floating spirit lanterns (were bubbles)
        for (int i = 0; i < 26; i++) {
            double a = rng.nextDouble() * Math.PI * 2, dist = Math.sqrt(rng.nextDouble()) * 115;
            int bx = (int) (Math.cos(a) * dist), bz = (int) (Math.sin(a) * dist), by = 112 + rng.nextInt(55);
            double br = 1.8 + rng.nextDouble() * 3.4;
            jobs.add(() -> lantern(bx, by, bz, br));
        }

        Text.send(plugin, sender, "<gray>Terrain done. Placing <#5EE6B0><n></#5EE6B0> cherry trees, bamboo, peaks, pines and lanterns...",
                Text.ph("n", jobs.size()));
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (int i = 0; i < 2 && !jobs.isEmpty(); i++) {
                try {
                    jobs.poll().run();
                } catch (Throwable t) {
                    plugin.getLogger().warning("Spawn decoration failed: " + t);
                }
            }
            if (jobs.isEmpty()) finish();
        }, 1L, 1L);
    }

    private interface FloorJob { void place(int x, int z, Random r); }
    private interface WallJob { void place(int x, int y, int z, Random r); }

    private void floorJobs(Random rng, List<int[]> used, int count, int spacing, FloorJob job) {
        for (int n = 0; n < count; n++) {
            for (int attempt = 0; attempt < 300; attempt++) {
                double a = rng.nextDouble() * Math.PI * 2, dist = 16 + rng.nextDouble() * 100;
                int x = (int) Math.round(Math.cos(a) * dist), z = (int) Math.round(Math.sin(a) * dist);
                if (dist > bowlRadius(x, z) - 6 || reservedNear(x, z, 4) || tooClose(used, x, z, spacing)) continue;
                used.add(new int[]{x, z});
                long seed = rng.nextLong();
                jobs.add(() -> job.place(x, z, new Random(seed)));
                break;
            }
        }
    }

    private interface Spot { int[] next(Random rng); }

    private void zoneJobs(Random rng, List<int[]> used, int count, int spacing, Spot spot, FloorJob job) {
        for (int n = 0; n < count; n++) {
            for (int attempt = 0; attempt < 300; attempt++) {
                int[] p = spot.next(rng);
                if (p == null || tooClose(used, p[0], p[1], spacing)) continue;
                used.add(p);
                long seed = rng.nextLong();
                jobs.add(() -> job.place(p[0], p[1], new Random(seed)));
                break;
            }
        }
    }

    /** A free spot on the mine's cave floor (between the rim and the cave wall). */
    private int[] mineDecoSpot(Random rng) {
        int x = MX - MZONE + rng.nextInt(MZONE * 2), z = MZ - MZONE + rng.nextInt(MZONE * 2);
        double d = caveDistance(x, z);
        if (d > 0.93 || reservedNear(x, z, 9)) return null;
        return new int[]{x, z};
    }

    /** A free spot in the meadow around the farm (not on the hedge, path or hills). */
    private int[] farmDecoSpot(Random rng) {
        int x = FX - FZONE + 4 + rng.nextInt(FZONE * 2 - 8), z = FZ - FZONE + 4 + rng.nextInt(FZONE * 2 - 8);
        double r = Math.hypot(x - FX, z - FZ);
        if (r < farmEdge(x, z) + 9 || r > 124) return null;
        return new int[]{x, z};
    }

    /** A free spot in the meadow around the lake (not on the beach, plaza, path or hills). */
    private int[] lakeDecoSpot(Random rng) {
        int x = LX - LZONE + 4 + rng.nextInt(LZONE * 2 - 8), z = LZ - LZONE + 4 + rng.nextInt(LZONE * 2 - 8);
        double r = Math.hypot(x - LX, z - LZ);
        if (r < lakeEdge(x, z) + 11 || r > 90 || reservedNear(x, z, 5)) return null;
        return new int[]{x, z};
    }

    private void wallJobs(Random rng, int count, WallJob job) {
        for (int n = 0; n < count; n++) {
            for (int attempt = 0; attempt < 100; attempt++) {
                double a = rng.nextDouble() * Math.PI * 2;
                double dist = 0;
                int x = 0, z = 0;
                // walk outwards from the bowl edge a few blocks onto the cliff
                double base = 108 + 8 * noise.noise(Math.cos(a) * 1.3 + 50, Math.sin(a) * 1.3 + 50);
                dist = base + 3 + rng.nextDouble() * 18;
                x = (int) Math.round(Math.cos(a) * dist);
                z = (int) Math.round(Math.sin(a) * dist);
                int top = wallTop(x, z);
                if (top == Integer.MIN_VALUE || (Math.abs(x) < 40 && z < -56)) continue;
                int fx = x, fz = z, fy = top + 1;
                long seed = rng.nextLong();
                jobs.add(() -> job.place(fx, fy, fz, new Random(seed)));
                break;
            }
        }
    }

    private boolean reservedNear(int x, int z, int r) {
        return reserved(x, z) || reserved(x + r, z) || reserved(x - r, z) || reserved(x, z + r) || reserved(x, z - r);
    }

    private static boolean tooClose(List<int[]> used, int x, int z, int spacing) {
        for (int[] u : used) {
            int dx = u[0] - x, dz = u[1] - z;
            if (dx * dx + dz * dz < spacing * spacing) return true;
        }
        return false;
    }

    // ---- structures ----





    /** A cherry tree: a leaning trunk, a broad pink crown and fallen petals (was a giant coral). */
    private void coral(int x, int y, int z, Random r) { cherry(x, y, z, r); }

    private void cherry(int x, int y, int z, Random r) {
        Leaves pink = (Leaves) Material.CHERRY_LEAVES.createBlockData();
        pink.setPersistent(true);
        int height = 5 + r.nextInt(4);
        double a = r.nextDouble() * Math.PI * 2;
        int tx = x, tz = z;
        for (int i = 0; i < height; i++) {
            double lean = i * 0.25;
            tx = x + (int) Math.round(Math.cos(a) * lean);
            tz = z + (int) Math.round(Math.sin(a) * lean);
            setDeco(tx, y + i, tz, Material.CHERRY_LOG);
        }
        int cy = y + height;
        double rad = 3.2 + r.nextDouble() * 1.4;
        int R = (int) Math.ceil(rad);
        for (int dx = -R - 1; dx <= R + 1; dx++) {
            for (int dy = -2; dy <= R - 1; dy++) {
                for (int dz = -R - 1; dz <= R + 1; dz++) {
                    double d = Math.sqrt(dx * dx * 0.8 + dy * dy * 2.2 + dz * dz * 0.8)
                            + 0.7 * noise.noise((tx + dx) / 2.0, (cy + dy) / 2.0, (tz + dz) / 2.0);
                    if (d <= rad && world.getBlockAt(tx + dx, cy + dy, tz + dz).getType().isAir())
                        dataDeco(tx + dx, cy + dy, tz + dz, pink);
                }
            }
        }
        for (int k = 0; k < 7; k++) {          // petals on the ground under the crown
            int px = tx + r.nextInt(7) - 3, pz = tz + r.nextInt(7) - 3;
            if (world.getBlockAt(px, y, pz).getType().isAir() && world.getBlockAt(px, y - 1, pz).getType().isSolid())
                setDeco(px, y, pz, Material.PINK_PETALS);
        }
    }

    /** A clump of bamboo with leafy tops (was a kelp stalk). */
    private void kelp(int x, int y, int z, Random r) { bamboo(x, y, z, r); }

    private void bamboo(int x, int y, int z, Random r) {
        int stalks = 4 + r.nextInt(5);
        for (int s = 0; s < stalks; s++) {
            int bx = x + r.nextInt(5) - 2, bz = z + r.nextInt(5) - 2;
            if (!world.getBlockAt(bx, y, bz).getType().isAir()) continue;
            int h = 8 + r.nextInt(9);
            for (int i = 0; i < h; i++) {
                org.bukkit.block.data.type.Bamboo b = (org.bukkit.block.data.type.Bamboo) Material.BAMBOO.createBlockData();
                b.setLeaves(i >= h - 2 ? org.bukkit.block.data.type.Bamboo.Leaves.LARGE
                        : i >= h - 4 ? org.bukkit.block.data.type.Bamboo.Leaves.SMALL : org.bukkit.block.data.type.Bamboo.Leaves.NONE);
                dataDeco(bx, y + i, bz, b);
            }
        }
    }

    /** A mountain pine: a straight trunk under tiers of spruce boughs (was a palm). */
    private void palm(int x, int y, int z, Random r) { pine(x, y, z, r); }

    private void pine(int x, int y, int z, Random r) {
        Leaves needles = (Leaves) Material.SPRUCE_LEAVES.createBlockData();
        needles.setPersistent(true);
        int height = 7 + r.nextInt(6);
        for (int i = 0; i < height; i++) setDeco(x, y + i, z, Material.SPRUCE_LOG);
        int tiers = 3 + r.nextInt(2);
        for (int t = 0; t < tiers; t++) {
            int ty = y + height - 2 - t * 2;
            int rad = 1 + t;
            for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > rad + 1) continue;
                if (dx == 0 && dz == 0) continue;
                if (world.getBlockAt(x + dx, ty, z + dz).getType().isAir()) dataDeco(x + dx, ty, z + dz, needles);
            }
        }
        dataDeco(x, y + height, z, needles);
        dataDeco(x, y + height + 1, z, needles);
    }

    /** A floating spirit lantern: red glass round a glowing core, gold caps and a hanging cord (was a glass bubble). */
    private void bubble(int cx, int cy, int cz, double radius) { lantern(cx, cy, cz, radius); }

    private void lantern(int cx, int cy, int cz, double size) {
        int h = size > 3.5 ? 3 : 2;
        for (int dy = 0; dy < h; dy++) {
            set(cx, cy + dy, cz, Material.SHROOMLIGHT);
            for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) set(cx + o[0], cy + dy, cz + o[1], Material.RED_STAINED_GLASS);
            for (int[] o : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) set(cx + o[0], cy + dy, cz + o[1], Material.DARK_OAK_FENCE);
        }
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            set(cx + dx, cy - 1, cz + dz, Material.WAXED_CUT_COPPER_SLAB);
            set(cx + dx, cy + h, cz + dz, Material.WAXED_CUT_COPPER_SLAB);
        }
        set(cx, cy + h + 1, cz, Material.IRON_CHAIN);
        set(cx, cy + h + 2, cz, Material.IRON_CHAIN);
        set(cx, cy - 2, cz, Material.RED_WOOL);
        set(cx, cy - 3, cz, Material.YELLOW_WOOL);
    }

    /** Lumpy half-buried ellipsoid: brain coral, mud rocks or sponge. */
    private void blob(int cx, int cy, int cz, double rxz, double ry, Random r, Object... mats) {
        int R = (int) Math.ceil(rxz + 1), RY = (int) Math.ceil(ry + 1);
        double seed = r.nextDouble() * 100;
        for (int dx = -R; dx <= R; dx++) {
            for (int dz = -R; dz <= R; dz++) {
                for (int dy = -1; dy <= RY; dy++) {
                    double v = (dx * dx + dz * dz) / (rxz * rxz) + (dy * dy) / (ry * ry);
                    if (v < 1 + 0.3 * noise.noise((cx + dx) / 2.5 + seed, (cy + dy) / 2.5, (cz + dz) / 2.5)) {
                        setDeco(cx + dx, cy + dy, cz + dz, pick(cx + dx, cy + dy, cz + dz, mats));
                    }
                }
            }
        }
    }

    /** A tapered karst peak with grassy ledges and a pine on top (was a sandstone reef spire). */
    private void spire(int cx, int cz, Random r) {
        double r0 = 3 + r.nextDouble() * 3;
        int height = 14 + r.nextInt(28);
        int R = (int) Math.ceil(r0 + 2);
        for (int dy = 0; dy <= height; dy++) {
            int y = FLOOR + 1 + dy;
            double frac = dy / (double) height;
            double rad = r0 * (1 - 0.5 * frac);
            for (int dx = -R; dx <= R; dx++) {
                for (int dz = -R; dz <= R; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz) + 0.9 * noise.noise((cx + dx) / 3.0, y / 4.0, (cz + dz) / 3.0);
                    if (dist > rad) continue;
                    boolean cap = dy >= height - 1 || (dy % 7 == 6 && dist > rad - 1.2);
                    setDeco(cx + dx, y, cz + dz, cap
                            ? pick(cx + dx, y, cz + dz, Material.GRASS_BLOCK, 55, Material.MOSS_BLOCK, 30, Material.CALCITE, 15)
                            : rock(cx + dx, y, cz + dz, false));
                }
            }
        }
        pine(cx, FLOOR + 2 + height, cz, r);
    }



    // ---- 14B: zone structures ----

    /** Fence (or deepslate wall) post with a lantern on top. */
    private void lampPost(int x, int z, boolean mine) {
        set(x, FLOOR + 1, z, mine ? Material.DEEPSLATE_BRICK_WALL : Material.SPRUCE_FENCE);
        set(x, FLOOR + 2, z, mine ? Material.DEEPSLATE_BRICK_WALL : Material.SPRUCE_FENCE);
        set(x, FLOOR + 3, z, mine ? Material.SOUL_LANTERN : Material.LANTERN);
    }

    /** Oak or birch tree with a round crown (leaves never decay). */
    private void tree(int x, int y, int z, Random r) {
        boolean birch = r.nextDouble() < 0.35;
        Material log = birch ? Material.BIRCH_LOG : Material.OAK_LOG;
        Leaves leaves = (Leaves) (birch ? Material.BIRCH_LEAVES : r.nextDouble() < 0.2 ? Material.FLOWERING_AZALEA_LEAVES : Material.OAK_LEAVES).createBlockData();
        leaves.setPersistent(true);
        int height = 5 + r.nextInt(4);
        for (int i = 0; i < height; i++) set(x, y + i, z, log);
        int cy = y + height - 1;
        double rad = 2.4 + r.nextDouble() * 1.1;
        int R = (int) Math.ceil(rad);
        for (int dx = -R; dx <= R; dx++) {
            for (int dy = -1; dy <= R; dy++) {
                for (int dz = -R; dz <= R; dz++) {
                    if (dx == 0 && dz == 0 && dy <= 0) continue;
                    double d = Math.sqrt(dx * dx + dy * dy * 1.4 + dz * dz) + 0.6 * noise.noise((x + dx) / 2.0, (cy + dy) / 2.0, (z + dz) / 2.0);
                    if (d <= rad && world.getBlockAt(x + dx, cy + dy, z + dz).getType().isAir()) data(x + dx, cy + dy, z + dz, leaves);
                }
            }
        }
    }

    /** A little pile of hay bales. */
    private void hay(int x, int z, Random r) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (r.nextDouble() < 0.75) set(x + dx, FLOOR + 1, z + dz, Material.HAY_BLOCK);
            }
        }
        set(x, FLOOR + 2, z, Material.HAY_BLOCK);
        if (r.nextBoolean()) set(x + 1, FLOOR + 2, z, Material.HAY_BLOCK);
    }

    /** A granary hall: a stone platform, red pillars, white walls and a dark tiled roof with upturned eaves (was a barn). */
    private void barn(int cx, int cz) {
        int hx = 5, hz = 4, wall = 5;
        for (int dx = -hx - 3; dx <= hx + 3; dx++) {
            for (int dz = -hz - 3; dz <= hz + 3; dz++) {
                for (int y = FLOOR + 1; y <= FLOOR + 16; y++) set(cx + dx, y, cz + dz, Material.AIR);
                boolean base = Math.abs(dx) <= hx + 1 && Math.abs(dz) <= hz + 1;
                set(cx + dx, FLOOR, cz + dz, base ? Material.STONE_BRICKS : Material.COARSE_DIRT);
                if (base) set(cx + dx, FLOOR + 1, cz + dz, Math.abs(dx) <= hx && Math.abs(dz) <= hz
                        ? Material.SPRUCE_PLANKS : Material.STONE_BRICK_SLAB);
            }
        }
        int fl = FLOOR + 1;
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                boolean edgeX = Math.abs(dx) == hx, edgeZ = Math.abs(dz) == hz;
                if (!edgeX && !edgeZ) continue;
                for (int y = 1; y <= wall; y++) {
                    boolean door = edgeX && Math.abs(dz) <= 1 && y <= 3;
                    if (door) continue;
                    boolean pillar = (edgeX && edgeZ) || (edgeZ && Math.abs(dx) % 3 == 2) || (edgeX && Math.abs(dz) == 2);
                    Material m = y == wall ? Material.STRIPPED_DARK_OAK_LOG
                            : pillar ? Material.STRIPPED_MANGROVE_LOG
                            : (y == 3 && edgeZ) ? Material.SPRUCE_TRAPDOOR : Material.WHITE_TERRACOTTA;
                    set(cx + dx, fl + y, cz + dz, m);
                }
            }
        }
        hipRoof(cx, cz, fl + wall + 1, hx + 2, hz + 2, Material.DEEPSLATE_TILES);
        for (int dz = -hz + 1; dz <= hz - 1; dz++) {
            set(cx - 3, fl + 1, cz + dz, Material.HAY_BLOCK);
            if (dz % 2 == 0) set(cx - 3, fl + 2, cz + dz, Material.HAY_BLOCK);
        }
        set(cx + 3, fl + 1, cz - hz + 1, Material.BARREL);
        set(cx + 3, fl + 1, cz + hz - 1, Material.COMPOSTER);
        set(cx, fl + wall - 1, cz, Material.LANTERN);
        for (int s = -1; s <= 1; s += 2) set(cx + s * (hx + 1), fl + 3, cz + (s > 0 ? 2 : -2), Material.LANTERN);
    }

    /**
     * A hip roof: layers stepping in by one, the eave layer's corners turned up one block, a ridge and gold finials.
     * hx/hz are the eave half-extents.
     */
    private void hipRoof(int cx, int cz, int y0, int hx, int hz, Material tile) {
        int layer = 0;
        while (hx - layer >= 1 && hz - layer >= 0) {
            int ex = hx - layer, ez = hz - layer;
            for (int dx = -ex; dx <= ex; dx++)
                for (int dz = -ez; dz <= ez; dz++)
                    if (Math.abs(dx) == ex || Math.abs(dz) == ez || ez == 0) set(cx + dx, y0 + layer, cz + dz, tile);
            if (layer == 0) for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2)
                set(cx + sx * ex, y0 + 1, cz + sz * ez, tile);                 // upturned eave corners
            layer++;
        }
        int top = y0 + layer;
        int rx = Math.max(1, hx - layer);
        for (int dx = -rx; dx <= rx; dx++) set(cx + dx, top, cz, Material.POLISHED_BLACKSTONE_BRICKS);
        set(cx - rx, top + 1, cz, Material.GOLD_BLOCK);
        set(cx + rx, top + 1, cz, Material.GOLD_BLOCK);
    }

    /** A four-storey pagoda tower with jade-tiled eaves and a gold spire (was a windmill). */
    private void windmill(int cx, int cz) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                for (int y = FLOOR + 1; y <= FLOOR + 32; y++) set(cx + dx, y, cz + dz, Material.AIR);
                set(cx + dx, FLOOR, cz + dz, Math.abs(dx) <= 5 && Math.abs(dz) <= 5 ? Material.STONE_BRICKS : Material.COARSE_DIRT);
            }
        }
        int y = FLOOR + 1;
        int[] rads = {3, 3, 2, 2};
        for (int f = 0; f < rads.length; f++) {
            int rad = rads[f];
            for (int h = 0; h < 4; h++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    for (int dz = -rad; dz <= rad; dz++) {
                        if (Math.abs(dx) != rad && Math.abs(dz) != rad) continue;
                        boolean corner = Math.abs(dx) == rad && Math.abs(dz) == rad;
                        Material m = corner ? Material.STRIPPED_MANGROVE_LOG
                                : h == 2 && (dx == 0 || dz == 0) ? Material.SPRUCE_TRAPDOOR : Material.WHITE_TERRACOTTA;
                        if (f == 0 && h < 3 && dx == -rad && dz == 0) m = Material.AIR;   // the door facing the field
                        set(cx + dx, y + h, cz + dz, m);
                    }
                }
            }
            y += 4;
            int ex = rad + 2;
            for (int dx = -ex; dx <= ex; dx++) for (int dz = -ex; dz <= ex; dz++)
                if (Math.abs(dx) > rad - 1 || Math.abs(dz) > rad - 1) set(cx + dx, y, cz + dz, Material.PRISMARINE_BRICKS);
            for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
                set(cx + sx * ex, y + 1, cz + sz * ex, Material.PRISMARINE_BRICKS);
                set(cx + sx * ex, y, cz + sz * ex, Material.GOLD_BLOCK);
                set(cx + sx * ex, y - 1, cz + sz * ex, Material.LANTERN);
            }
            for (int dx = -rad + 1; dx <= rad - 1; dx++) for (int dz = -rad + 1; dz <= rad - 1; dz++)
                set(cx + dx, y, cz + dz, Material.SPRUCE_PLANKS);
            y += 1;
        }
        hipRoof(cx, cz, y, 2, 2, Material.PRISMARINE_BRICKS);
        for (int i = 0; i < 4; i++) set(cx, y + 3 + i, cz, Material.GOLD_BLOCK);
        set(cx, y + 7, cz, Material.LIGHTNING_ROD);
    }

    private void portalSpire(int x, int z, int height, Random r) {
        for (int i = 0; i < height; i++) {
            int w = i < height / 2 ? 2 : 1;
            int ox = (int) Math.round(Math.sin(i * 0.6) * 0.6);
            for (int dx = 0; dx < w; dx++) {
                for (int dz = 0; dz < w; dz++) {
                    set(x + dx + ox, FLOOR + 1 + i, z + dz, pick(x + dx, FLOOR + i, z + dz,
                            Material.OBSIDIAN, 40, Material.CRYING_OBSIDIAN, 30, Material.PURPLE_STAINED_GLASS, 30));
                }
            }
        }
    }

    // ================================================================== layout (regions + warps)

    /**
     * Points the mine/farm/lake regions, every warp and the spawn pads at the built zones. Used at the end
     * of a build, by /abyss fixzones, and on startup when the saved spots don't match what's built.
     */
    public static void applyLayout(AbyssalGens plugin, World world) {
        var g = plugin.gameplay();
        if (basin(world)) g.setRegion("mine", world, BASIN[0], PIT_Y1, BASIN[1], BASIN[2], FLOOR, BASIN[3]);
        else g.setRegion("mine", world, PIT_X1, PIT_Y1, PIT_Z1, PIT_X2, FLOOR, PIT_Z2);
        g.setRegion("farm", world, FX - FARM_BOX, FLOOR + 1, FZ - FARM_BOX, FX + FARM_BOX, FLOOR + 1, FZ + FARM_BOX);
        // fishing ("pond" region) is the big lake now
        int lr = (int) Math.ceil(LAKE_R + 10);
        g.setRegion("pond", world, LX - lr, FLOOR - 8, LZ - lr, LX + lr, FLOOR + 4, LZ + lr);

        // 14B: warps (/warps, /mine, /farm, /lake) and the spawn pads
        var warps = plugin.warps();
        warps.set("spawn", new Location(world, 0.5, FLOOR + 1, 0.5, 0, 0));
        warps.set("mine", new Location(world, MINE_WARP[0], FLOOR + 1, MINE_WARP[1], (float) MINE_WARP[2], 0));
        warps.set("farm", new Location(world, FARM_WARP[0], FLOOR + 1, FARM_WARP[1], (float) FARM_WARP[2], 0));
        warps.set("lake", new Location(world, LAKE_WARP[0], FLOOR + 1, LAKE_WARP[1], (float) LAKE_WARP[2], 0));
        warps.setPad("mine", MINE_PAD_X, FLOOR + 1, MINE_PAD_Z);
        warps.setPad("farm", FARM_PAD_X, FLOOR + 1, FARM_PAD_Z);
        warps.setPad("lake", LAKE_PAD_X, FLOOR + 1, LAKE_PAD_Z);
        plugin.afkZone().setWarps(world);

        plugin.getConfig().set("spawn-world.portal.x", PORTAL_X);
        plugin.getConfig().set("spawn-world.portal.y", FLOOR + 1);
        plugin.getConfig().set("spawn-world.portal.z", PORTAL_Z);
        plugin.saveConfig();
        // 28A: the zones may have just been (re)built: work out where the mine / farm blocks are again
        if (plugin.views() != null) plugin.views().invalidate();
    }

    /** The box round the irregular mine basin of the world made by worldforge (mine.PIT.box): x1, z1, x2, z2. */
    private static final int[] BASIN = {531, -66, 670, 47};

    /** True if this world has the worldforge mine: its bedrock floor runs past the square pit's north edge. */
    private static boolean basin(World world) {
        return world.getBlockAt(MX, PIT_Y1 - 1, PIT_Z1 - 8).getType() == Material.BEDROCK;
    }

    /** True if the zones have been built in this world (the mine pit's bedrock floor is there). */
    public static boolean built(World world) {
        return world.getBlockAt(MX, PIT_Y1 - 1, MZ).getType() == Material.BEDROCK;
    }

    /**
     * Startup check: if the zones are built but the saved regions or warps point somewhere else
     * (lost or old config files), puts them back. Returns true if anything was fixed.
     */
    public static boolean repairIfNeeded(AbyssalGens plugin, World world) {
        if (world == null || !built(world)) return false;
        var g = plugin.gameplay();
        boolean ok = world.getName().equals(g.world)
                && g.region("mine") != null && g.region("mine").contains(new Location(world, MX, FLOOR, MZ))
                && g.region("farm") != null && g.region("farm").contains(new Location(world, FX, FLOOR + 1, FZ))
                && g.region("pond") != null && g.region("pond").contains(new Location(world, LX, FLOOR, LZ))
                && plugin.getConfig().isConfigurationSection("warps.mine")
                && plugin.getConfig().isConfigurationSection("warps.farm")
                && plugin.getConfig().isConfigurationSection("warps.lake")
                && plugin.getConfig().isConfigurationSection("warp-pads.mine")
                && plugin.getConfig().isConfigurationSection("warps.afkmine");
        if (ok) return false;
        applyLayout(plugin, world);
        return true;
    }

    // ================================================================== finish

    private void finish() {
        task.cancel();
        running = false;
        String name = world.getName();
        world.setSpawnLocation(0, FLOOR + 1, 0);
        world.getWorldBorder().setCenter(0.5, 0.5);
        // 14B: big enough for the spawn and both zones (each zone and the spawn have their own barrier walls)
        world.getWorldBorder().setSize(Math.max(MX + MZONE, -(FX - FZONE)) * 2 + 64);

        applyLayout(plugin, world);

        SelectorNpcs.spawnDefaults(plugin, world);
        plugin.petEggs().resetPositions();
        labels();
        plugin.ambience().setCenter(new Location(world, 0.5, 122, 0.5));
        for (org.bukkit.entity.Player p : world.getPlayers()) plugin.views().refresh(p);
        Text.send(plugin, sender, "<green><bold>Spawn finished!</bold> <gray>Mine, Farm and Lake regions, NPCs, the Pet Egg and the domain portal are set up in <white><world></white>.",
                Text.ph("world", name));
        // the AFK pads live inside the Mine and the Farm
        plugin.afkZone().build(sender);
    }

    private void labels() {
        NamespacedKey key = new NamespacedKey(plugin, "spawn_label");
        for (TextDisplay old : world.getEntitiesByClass(TextDisplay.class)) {
            if (old.getPersistentDataContainer().has(key, PersistentDataType.BYTE)) old.remove();
        }
        // stamp this build's labels: an older label whose entities load later is removed then (SpawnLabels)
        labelBuild = System.currentTimeMillis();
        plugin.getConfig().set(SpawnLabels.CONFIG, labelBuild);
        plugin.saveConfig();
        label(key, PORTAL_X + 0.5, FLOOR + 4.5, PORTAL_Z + 0.5, "<gradient:#B388FF:#7C4DFF><bold>DOMAIN PORTAL</bold></gradient><newline><gray>Step on the pad to go to your domain");
        label(key, MINE_PAD_X + 0.5, FLOOR + 4.5, MINE_PAD_Z + 0.5, "<gradient:#7DF0C4:#F2C14E><bold>⛏ THE MINE</bold></gradient><newline><gray>Step on the pad, or type <white>/mine");
        label(key, FARM_PAD_X + 0.5, FLOOR + 4.5, FARM_PAD_Z + 0.5, "<gradient:#3DDC84:#2FBF8A><bold>🌾 THE FARM</bold></gradient><newline><gray>Step on the pad, or type <white>/farm");
        label(key, MX + 0.5, FLOOR + 9, PIT_Z2 + 3.5, "<gradient:#7DF0C4:#F2C14E><bold>⛏ THE MINE</bold></gradient><newline><gray>Mine for <#4FC3F7>Qi<newline><dark_gray>/warps to leave");
        label(key, FX + 0.5, FLOOR + 6, FZ + 0.5, "<gradient:#3DDC84:#2FBF8A><bold>🌾 THE FARM</bold></gradient><newline><gray>Farm for <#B388FF>Insight<newline><dark_gray>/warps to leave");
        label(key, LAKE_PAD_X + 0.5, FLOOR + 4.5, LAKE_PAD_Z + 0.5, "<gradient:#5EE6B0:#3D5AFE><bold>🎣 THE LAKE</bold></gradient><newline><gray>Step on the pad, or type <white>/lake");
        label(key, LPX + 0.5, FLOOR + 7, LPZ - 3.5, "<gradient:#5EE6B0:#3D5AFE><bold>🎣 THE LAKE</bold></gradient><newline><gray>Fish for <#C77DFF>Spirit Pearls<newline><gray>Hatch pets at the <#D500F9>Dragon Egg<newline><dark_gray>/warps to leave");
        // (no plaza label: from the arrival point it floated across the Hall of Ascension; the sky logo carries the name)
        skyLogo(key);
    }

    /** The big AscendingGens logo high above spawn: look up to see it. */
    private void skyLogo(NamespacedKey key) {
        world.spawn(new Location(world, 0.5, FLOOR + 52, 0.5), TextDisplay.class, d -> {
            d.text(Text.parse("<gradient:#7DF0C4:#2FBF8A:#F2C14E:#A57BFF><bold>✦ ASCENDING GENS ✦</bold></gradient><newline>"
                    + "<#F4EBD9><italic>From Mortal to Divine"));
            d.setBillboard(Display.Billboard.CENTER);
            d.setAlignment(TextDisplay.TextAlignment.CENTER);
            d.setShadowed(true);
            d.setDefaultBackground(false);
            d.setBackgroundColor(org.bukkit.Color.fromARGB(0, 0, 0, 0));
            d.setBrightness(new Display.Brightness(15, 15));
            d.setViewRange(4f);
            d.setPersistent(true);
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(12f, 12f, 12f), new AxisAngle4f()));
            d.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        });
    }

    private void label(NamespacedKey key, double x, double y, double z, String text) {
        world.spawn(new Location(world, x, y, z), TextDisplay.class, d -> {
            d.text(Text.parse(text));
            d.setBillboard(Display.Billboard.CENTER);
            d.setAlignment(TextDisplay.TextAlignment.CENTER);
            d.setShadowed(true);
            d.setPersistent(true);
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(1.6f, 1.6f, 1.6f), new AxisAngle4f()));
            d.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
            d.getPersistentDataContainer().set(SpawnLabels.buildKey(plugin), PersistentDataType.LONG, labelBuild);
        });
    }

    /** The stamp of the labels placed by this build (see SpawnLabels). */
    private long labelBuild;

    // ================================================================== helpers

    private void set(int x, int y, int z, Material m) {
        world.getBlockAt(x, y, z).setType(m, false);
    }

    private void data(int x, int y, int z, BlockData d) {
        world.getBlockAt(x, y, z).setBlockData(d, false);
    }

    /** Decorations never overwrite the plaza, paths, farm, pond or mine. */
    private void setDeco(int x, int y, int z, Material m) {
        if (y <= FLOOR + 2 && reserved(x, z)) return;
        set(x, y, z, m);
    }

    private void dataDeco(int x, int y, int z, BlockData d) {
        if (y <= FLOOR + 2 && reserved(x, z)) return;
        data(x, y, z, d);
    }

    /** Deterministic 0..1 random per block, so rebuilding gives the same result. */
    private static double rnd(int x, int y, int z) {
        long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L;
        h ^= (h >>> 33);
        h *= 0xff51afd7ed558ccdL;
        h ^= (h >>> 33);
        return (h >>> 11) * 0x1.0p-53;
    }

    /** Weighted random pick: pick(x,y,z, MAT_A, weightA, MAT_B, weightB, ...). */
    private static Material pick(int x, int y, int z, Object... pairs) {
        double totalWeight = 0;
        for (int i = 1; i < pairs.length; i += 2) totalWeight += ((Number) pairs[i]).doubleValue();
        double roll = rnd(x, y, z) * totalWeight;
        for (int i = 0; i < pairs.length; i += 2) {
            roll -= ((Number) pairs[i + 1]).doubleValue();
            if (roll < 0) return (Material) pairs[i];
        }
        return (Material) pairs[0];
    }
}
