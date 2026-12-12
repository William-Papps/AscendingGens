package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.tool.ToolMode;
import io.papermc.paper.event.packet.PlayerChunkLoadEvent;
import io.papermc.paper.math.Position;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPlaceEvent;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Everyone sees the mine as the ore they picked, and the farm as the crop they picked.
 * The real blocks stay plain (stone / grass); each player is sent fake copies of their own block,
 * whenever the chunk reaches them, they change selection, or a block grows back.
 * <p>
 * 28A (performance): the real mine and farm never change any more (27A made mining per player too), so where
 * their blocks are is worked out once per chunk and reused. Blocks buried inside the mine (solid all round) are
 * not sent, since nobody can see them. Mine and farm harvests are kept apart, so having mined doesn't keep the
 * farm re-sync running, and the re-sync is spread over the ticks instead of all players at once.
 */
public final class MineViews implements Listener {

    private final AbyssalGens plugin;

    public MineViews(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private GameplaySettings s() {
        return plugin.gameplay();
    }

    // ------------------------------------------------------------------ shared block data

    /** BlockData is never changed after it is made here, so one copy per material is shared by every packet. */
    private final Map<Material, BlockData> dataCache = new EnumMap<>(Material.class);

    private BlockData data(Material m) {
        return dataCache.computeIfAbsent(m, Material::createBlockData);
    }

    /** The block this player should see instead of `real`, or null to leave it alone. */
    private BlockData shown(PlayerData data, Block real, boolean mine) {
        Material type = real.getType();
        if (mine) {
            if (type.isAir() || type == s().placeholder || type == Material.BEDROCK) return null;
            Tier tier = plugin.selectors().selected(data, ToolMode.PICKAXE);
            return tier.block() == null || tier.block() == type ? null : data(tier.block());
        }
        if (type != s().farmBase) return null;
        return crop(data);
    }

    /** The crop this player sees on the farm (never the plain base block). */
    private BlockData crop(PlayerData data) {
        Tier tier = plugin.selectors().selected(data, ToolMode.HOE);
        Material m = tier.block() == null || tier.block() == s().farmBase ? Material.WHEAT : tier.block();
        return grown(m);
    }

    private final Map<Material, BlockData> grownCache = new HashMap<>();

    /** Crops are shown fully grown (wheat age 7, berry bush with berries, 4 pink petals ...). */
    private BlockData grown(Material m) {
        return grownCache.computeIfAbsent(m, mat -> {
            BlockData d = mat.createBlockData();
            if (d instanceof org.bukkit.block.data.Ageable a) a.setAge(a.getMaximumAge());
            if (d instanceof org.bukkit.block.data.type.FlowerBed bed) bed.setFlowerAmount(bed.getMaximumFlowerAmount());
            // corals (and the propagule) would show a block of water around them
            if (d instanceof org.bukkit.block.data.Waterlogged w) w.setWaterlogged(false);
            if (d instanceof org.bukkit.block.data.Hangable h) h.setHanging(false);
            return d;
        });
    }

    private BlockData mineEmpty() {
        Material m = s().placeholder;
        return data(m == null ? Material.BEDROCK : m);
    }

    private BlockData emptySpot() {
        Material m = s().farmPlaceholder;
        // never show the plain base (grass) as the "harvested" look
        if (m == null || m == s().farmBase || m == Material.SHORT_GRASS || m == Material.TALL_GRASS) m = Material.AIR;
        return data(m);
    }

    // ------------------------------------------------------------------ per-player harvests

    // Phase 8A/10A (farm) and 27A (mine): the real block never changes; each player sees an empty spot for a while
    // after taking it, then their own block again. 28A: one map for the mine and one for the farm.
    private final Map<UUID, Map<Long, Long>> mineHarvested = new HashMap<>();
    private final Map<UUID, Map<Long, Long>> farmHarvested = new HashMap<>();

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | ((long) y & 0xFFF);
    }

    private static long key(Block b) {
        return key(b.getX(), b.getY(), b.getZ());
    }

    /** True while `key` is taken in this map; a finished entry is dropped. */
    private static boolean live(Map<Long, Long> map, long key, long now) {
        if (map == null) return false;
        Long until = map.get(key);
        if (until == null) return false;
        if (until > now) return true;
        map.remove(key);
        return false;
    }

    private boolean isMined(Player player, Block block) {
        return live(mineHarvested.get(player.getUniqueId()), key(block), System.currentTimeMillis());
    }

    private boolean isFarmed(Player player, Block block) {
        return live(farmHarvested.get(player.getUniqueId()), key(block), System.currentTimeMillis());
    }

    /** True if this player mined this mine block / harvested this crop and it hasn't come back yet. */
    public boolean isHarvested(Player player, Block block) {
        return isMined(player, block) || isFarmed(player, block);
    }

    private static void mark(Map<UUID, Map<Long, Long>> all, Player player, Block block, long ticks) {
        all.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>()).put(key(block), System.currentTimeMillis() + ticks * 50);
    }

    /**
     * Harvests one farm crop for this player (their own view only; the real block never changes).
     * The empty spot is sent straight away and again a tick later; the crop comes back after regrow-seconds.
     * Used by the player's own hoe and by Psycho Clones.
     */
    public boolean harvestFor(Player player, Block block) {
        if (block.getType() != s().farmBase || plugin.regen().isPending(block) || isFarmed(player, block)) return false;
        long ticks = s().farmRegrowTicks;
        mark(farmHarvested, player, block, ticks);
        showHarvested(player, block);
        var scheduler = Bukkit.getScheduler();
        scheduler.runTask(plugin, () -> {
            if (player.isOnline()) showHarvested(player, block);
        });
        scheduler.runTaskLater(plugin, () -> {
            if (player.isOnline()) showCrops(player, java.util.List.of(block));
        }, ticks + 1);
        scheduler.runTaskLater(plugin, () -> {
            if (player.isOnline() && !isFarmed(player, block)) showCrops(player, java.util.List.of(block));
        }, ticks + 6);
        return true;
    }

    /**
     * 27A: mines one mine block for this player only, like farm harvests: the real block never changes, so
     * nobody else sees it break. The player sees the placeholder for mine-regen ticks, then their ore again.
     */
    public boolean mineFor(Player player, Block block) {
        if (isMined(player, block)) return false;
        long ticks = s().mineRegenTicks;
        mark(mineHarvested, player, block, ticks);
        player.sendBlockChange(block.getLocation(), mineEmpty());
        var scheduler = Bukkit.getScheduler();
        scheduler.runTask(plugin, () -> {
            if (!player.isOnline()) return;
            // the cancelled break makes the client show the real block (and sometimes its neighbours) again
            java.util.List<Block> around = new java.util.ArrayList<>(27);
            Region mine = s().region("mine");
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        Block n = block.getRelative(dx, dy, dz);
                        if (mine == null || mine.contains(n)) around.add(n);
                    }
            showMine(player, around);
        });
        scheduler.runTaskLater(plugin, () -> {
            if (player.isOnline()) showMine(player, java.util.List.of(block));
        }, ticks + 1);
        scheduler.runTaskLater(plugin, () -> {
            if (player.isOnline() && !isMined(player, block)) showMine(player, java.util.List.of(block));
        }, ticks + 6);
        return true;
    }

    /** 27A: what this player should see on one mine block right now (their ore, or the placeholder after mining it). */
    public BlockData mineView(Player player, PlayerData data, Block b) {
        if (isMined(player, b)) return mineEmpty();
        BlockData fake = shown(data, b, true);
        return fake != null ? fake : b.getBlockData();
    }

    /** 27A: shows ONE player their own view of these mine blocks. */
    public void showMine(Player player, Collection<Block> blocks) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null || !inWorld(player)) return;
        Map<Position, BlockData> changes = new HashMap<>();
        for (Block b : blocks) {
            if (b.getType().isAir()) continue;
            changes.put(Position.block(b.getX(), b.getY(), b.getZ()), mineView(player, data, b));
        }
        send(player, changes);
    }

    public void forget(Player player) {
        mineHarvested.remove(player.getUniqueId());
        farmHarvested.remove(player.getUniqueId());
        lastHeal.remove(player.getUniqueId());
    }

    /** What this player should see on one farm block right now. */
    public BlockData farmView(Player player, PlayerData data, Block b) {
        if (isFarmed(player, b)) return emptySpot();
        return b.getType() == s().farmBase ? crop(data) : b.getBlockData();
    }

    // ------------------------------------------------------------------ 28A: where the real blocks are

    /** Real block positions inside one chunk of a region (packed), their types, and (mine) whether they can be seen. */
    private record Spots(int[] packed, Material[] types, boolean[] exposed) {
        static final Spots EMPTY = new Spots(new int[0], new Material[0], new boolean[0]);
    }

    private static final int Y_OFFSET = 4096;
    private final Map<Long, Spots> mineSpots = new HashMap<>();
    private final Map<Long, Spots> farmSpots = new HashMap<>();

    /** The settings the spots were worked out with: any change (reload, new regions) works them out again. */
    private record Stamp(Region mine, Region farm, Material placeholder, Material farmBase, String world) { }
    private Stamp stamp;

    private void checkStamp() {
        Stamp now = new Stamp(s().region("mine"), s().region("farm"), s().placeholder, s().farmBase, s().world);
        if (!now.equals(stamp)) {
            stamp = now;
            mineSpots.clear();
            farmSpots.clear();
        }
    }

    /** Forget every worked-out spot (the zones were rebuilt). */
    public void invalidate() {
        mineSpots.clear();
        farmSpots.clear();
    }

    private static long chunkKey(int cx, int cz) {
        return (long) cx << 32 | (cz & 0xFFFFFFFFL);
    }

    /** The real mine (or farm) blocks in this loaded chunk, worked out on first use. */
    private Spots spots(World world, Region r, boolean mine, int cx, int cz) {
        Map<Long, Spots> cache = mine ? mineSpots : farmSpots;
        long ck = chunkKey(cx, cz);
        Spots sp = cache.get(ck);
        if (sp != null) return sp;
        int minX = Math.max(r.minX(), cx << 4), maxX = Math.min(r.maxX(), (cx << 4) + 15);
        int minZ = Math.max(r.minZ(), cz << 4), maxZ = Math.min(r.maxZ(), (cz << 4) + 15);
        if (minX > maxX || minZ > maxZ) {
            cache.put(ck, Spots.EMPTY);
            return Spots.EMPTY;
        }
        Material placeholder = s().placeholder, base = s().farmBase;
        int cap = (maxX - minX + 1) * (maxZ - minZ + 1) * (r.maxY() - r.minY() + 1);
        int[] packed = new int[cap];
        Material[] types = new Material[cap];
        boolean[] exposed = mine ? new boolean[cap] : null;
        int n = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = r.minY(); y <= r.maxY(); y++) {
                    Material type = world.getType(x, y, z);
                    boolean keep = mine ? !(type.isAir() || type == placeholder || type == Material.BEDROCK) : type == base;
                    if (!keep) continue;
                    packed[n] = ((y + Y_OFFSET) << 8) | ((x & 15) << 4) | (z & 15);
                    types[n] = type;
                    if (mine) exposed[n] = !solid(world, cx, cz, x + 1, y, z) || !solid(world, cx, cz, x - 1, y, z)
                            || !solid(world, cx, cz, x, y + 1, z) || !solid(world, cx, cz, x, y - 1, z)
                            || !solid(world, cx, cz, x, y, z + 1) || !solid(world, cx, cz, x, y, z - 1);
                    n++;
                }
            }
        }
        sp = new Spots(java.util.Arrays.copyOf(packed, n), java.util.Arrays.copyOf(types, n),
                mine ? java.util.Arrays.copyOf(exposed, n) : null);
        cache.put(ck, sp);
        return sp;
    }

    /** A real block nobody can see through (a block in an unloaded chunk counts as see-through, to be safe). */
    private static boolean solid(World world, int cx, int cz, int x, int y, int z) {
        if (((x >> 4) != cx || (z >> 4) != cz) && !world.isChunkLoaded(x >> 4, z >> 4)) return false;
        return world.getType(x, y, z).isOccluding();
    }

    /** A real block in or next to the mine / farm changed (staff building, water): work those chunks out again. */
    private void changed(Block b) {
        if (!b.getWorld().getName().equals(s().world)) return;
        if (touches(s().region("mine"), b)) forgetAround(mineSpots, b);
        if (touches(s().region("farm"), b)) forgetAround(farmSpots, b);
    }

    private static boolean touches(Region r, Block b) {
        return r != null && b.getX() >= r.minX() - 1 && b.getX() <= r.maxX() + 1 && b.getY() >= r.minY() - 1
                && b.getY() <= r.maxY() + 1 && b.getZ() >= r.minZ() - 1 && b.getZ() <= r.maxZ() + 1;
    }

    private static void forgetAround(Map<Long, Spots> cache, Block b) {
        Set<Long> keys = new HashSet<>();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) keys.add(chunkKey((b.getX() + dx) >> 4, (b.getZ() + dz) >> 4));
        keys.forEach(cache::remove);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        changed(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        changed(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        changed(event.getToBlock());
    }

    // ------------------------------------------------------------------ farm re-sync

    private static final int HEAL_RADIUS = 40;
    /** Ticks between two re-syncs of one player (players are spread over these ticks). */
    private static final int HEAL_EVERY = 40;
    /** A crop that grew back in the last few seconds still counts, so the re-sync runs once more after it. */
    private static final long HEAL_GRACE_MS = 4_000;
    /** Safety: forget the worked-out spots every 5 minutes (catches edits made without events, like WorldEdit). */
    private static final int SPOTS_REFRESH_TICKS = 6_000;
    private final Map<UUID, Long> lastHeal = new HashMap<>();
    private org.bukkit.scheduler.BukkitTask healTask;
    private int healTick;

    /**
     * Every 2 seconds, players near the farm are sent the farm exactly as it should look for them
     * (their crop, or an empty spot where they just harvested). Anything the client got wrong in between
     * (a late re-send of the real grass after a break, a lag spike) is fixed by this.
     * 28A: runs every tick for a different share of the players, so they aren't all done in the same tick.
     */
    public void startHeal() {
        if (healTask != null) healTask.cancel();
        healTask = Bukkit.getScheduler().runTaskTimer(plugin, this::healStep, 1L, 1L);
    }

    private void healStep() {
        int tick = healTick++;
        if (tick > 0 && tick % SPOTS_REFRESH_TICKS == 0) invalidate();
        int slot = tick % HEAL_EVERY;
        Region farm = s().region("farm");
        long now = System.currentTimeMillis();
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            if (Math.floorMod(id.hashCode(), HEAL_EVERY) != slot) continue;
            // finished harvests are dropped here, so they don't pile up or keep the re-sync running
            prune(mineHarvested, id, now);
            Map<Long, Long> pending = prune(farmHarvested, id, now - HEAL_GRACE_MS);
            if (farm == null || !inWorld(player)) continue;
            Location loc = player.getLocation();
            if (loc.getX() < farm.minX() - 24 || loc.getX() > farm.maxX() + 24
                    || loc.getZ() < farm.minZ() - 24 || loc.getZ() > farm.maxZ() + 24) continue;
            PlayerData data = plugin.data().get(id);
            if (data == null) continue;
            // only while they have crops regrowing (or harvested lately), plus a safety pass every 30 seconds
            // for anyone just standing in the farm
            Long lastFull = lastHeal.get(id);
            if (pending == null && lastFull != null && now - lastFull < 30_000) continue;
            lastHeal.put(id, now);
            healFarm(player, data, farm, loc, now);
        }
    }

    /** Drops harvests that finished before `before`. Returns what's left, or null if nothing is. */
    private static Map<Long, Long> prune(Map<UUID, Map<Long, Long>> all, UUID id, long before) {
        Map<Long, Long> map = all.get(id);
        if (map == null) return null;
        map.values().removeIf(until -> until <= before);
        if (map.isEmpty()) {
            all.remove(id);
            return null;
        }
        return map;
    }

    /** 14B: the farm is big, so only the part around the player is re-sent. */
    private void healFarm(Player player, PlayerData data, Region farm, Location loc, long now) {
        int px = loc.getBlockX(), pz = loc.getBlockZ();
        int x1 = Math.max(farm.minX(), px - HEAL_RADIUS), x2 = Math.min(farm.maxX(), px + HEAL_RADIUS);
        int z1 = Math.max(farm.minZ(), pz - HEAL_RADIUS), z2 = Math.min(farm.maxZ(), pz + HEAL_RADIUS);
        if (x1 > x2 || z1 > z2) return;
        checkStamp();
        World world = player.getWorld();
        Map<Long, Long> harvested = farmHarvested.get(player.getUniqueId());
        BlockData crop = crop(data), empty = emptySpot();
        Map<Position, BlockData> changes = new HashMap<>();
        for (int cx = x1 >> 4; cx <= x2 >> 4; cx++) {
            for (int cz = z1 >> 4; cz <= z2 >> 4; cz++) {
                if (!world.isChunkLoaded(cx, cz)) continue;
                Spots sp = spots(world, farm, false, cx, cz);
                int bx = cx << 4, bz = cz << 4;
                for (int p : sp.packed()) {
                    int x = bx + ((p >> 4) & 15), z = bz + (p & 15);
                    if (x < x1 || x > x2 || z < z1 || z > z2) continue;
                    int y = (p >>> 8) - Y_OFFSET;
                    changes.put(Position.block(x, y, z), live(harvested, key(x, y, z), now) ? empty : crop);
                }
            }
        }
        send(player, changes);
    }

    private boolean inWorld(Player player) {
        return player.getWorld().getName().equals(s().world);
    }

    // ------------------------------------------------------------------ sending

    /** Re-sends the whole mine and farm to this player (after they change selection). */
    public void refresh(Player player) {
        if (!inWorld(player)) return;
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        Map<Position, BlockData> changes = new HashMap<>();
        collect(changes, data, player, player.getWorld(), s().region("mine"), true, null);
        collect(changes, data, player, player.getWorld(), s().region("farm"), false, null);
        send(player, changes);
    }

    /** Blocks that just came back: show each nearby player their own version. */
    public void refreshBlocks(Collection<Block> blocks) {
        if (blocks.isEmpty()) return;
        World world = blocks.iterator().next().getWorld();
        Region mine = s().region("mine");
        // Phase 11: a block change also makes the server re-send the REAL blocks around it (stone),
        // which covered the fake ore up (coal turning into stone). So mine blocks within 2 of each
        // changed block are re-sent as well.
        java.util.Set<Block> all = new java.util.LinkedHashSet<>(blocks);
        if (mine != null) {
            for (Block b : blocks) {
                if (!mine.contains(b)) continue;
                for (int dx = -2; dx <= 2; dx++)
                    for (int dy = -2; dy <= 2; dy++)
                        for (int dz = -2; dz <= 2; dz++) {
                            Block n = b.getRelative(dx, dy, dz);
                            if (mine.contains(n) && !plugin.regen().isPending(n)) all.add(n);
                        }
            }
        }
        for (Player player : world.getPlayers()) {
            PlayerData data = plugin.data().get(player.getUniqueId());
            if (data == null) continue;
            Map<Position, BlockData> changes = new HashMap<>();
            for (Block b : all) {
                boolean inMine = mine != null && mine.contains(b);
                BlockData fake = shown(data, b, inMine);
                if (inMine && isMined(player, b)) fake = mineEmpty();     // 27A: they mined it themselves
                if (fake != null) changes.put(Position.block(b.getX(), b.getY(), b.getZ()), fake);
            }
            send(player, changes);
        }
    }

    /** Re-sends these mine blocks (and their neighbours) next tick and again a few ticks later. */
    public void refreshSoon(Collection<Block> blocks) {
        if (blocks.isEmpty()) return;
        var list = java.util.List.copyOf(blocks);
        Bukkit.getScheduler().runTask(plugin, () -> refreshBlocks(list));
        Bukkit.getScheduler().runTaskLater(plugin, () -> refreshBlocks(list), 6L);
    }

    /** Shows ONE player their own crop on these farm blocks (after their harvest regrows). */
    public void showCrops(Player player, Collection<Block> blocks) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null || !inWorld(player)) return;
        Map<Position, BlockData> changes = new HashMap<>();
        for (Block b : blocks) changes.put(Position.block(b.getX(), b.getY(), b.getZ()), farmView(player, data, b));
        send(player, changes);
    }

    /** Shows ONE player an empty spot where they just harvested (the real block never changes). */
    public void showHarvested(Player player, Block block) {
        player.sendBlockChange(block.getLocation(), emptySpot());
    }

    @EventHandler
    public void onChunk(PlayerChunkLoadEvent event) {
        Player player = event.getPlayer();
        if (!inWorld(player)) return;
        Chunk chunk = event.getChunk();
        Region mine = s().region("mine"), farm = s().region("farm");
        boolean hasMine = mine != null && overlaps(mine, chunk), hasFarm = farm != null && overlaps(farm, chunk);
        if (!hasMine && !hasFarm) return;
        // one tick later, so the real chunk has definitely reached the client first
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || !inWorld(player)) return;
            PlayerData data = plugin.data().get(player.getUniqueId());
            if (data == null) return;
            Map<Position, BlockData> changes = new HashMap<>();
            if (hasMine) collect(changes, data, player, chunk.getWorld(), mine, true, chunk);
            if (hasFarm) collect(changes, data, player, chunk.getWorld(), farm, false, chunk);
            send(player, changes);
        });
    }

    private static boolean overlaps(Region r, Chunk chunk) {
        int x1 = chunk.getX() << 4, z1 = chunk.getZ() << 4;
        return r.maxX() >= x1 && r.minX() <= x1 + 15 && r.maxZ() >= z1 && r.minZ() <= z1 + 15;
    }

    /**
     * Everything this viewer should see in the region (or the part of it in `only`): their ore / crop, or the
     * placeholder / empty spot where they mined or harvested.
     */
    private void collect(Map<Position, BlockData> out, PlayerData data, Player viewer, World world, Region r, boolean mine, Chunk only) {
        if (r == null || !world.getName().equals(s().world)) return;
        checkStamp();
        int cx1 = only != null ? only.getX() : r.minX() >> 4, cx2 = only != null ? only.getX() : r.maxX() >> 4;
        int cz1 = only != null ? only.getZ() : r.minZ() >> 4, cz2 = only != null ? only.getZ() : r.maxZ() >> 4;
        long now = System.currentTimeMillis();
        Map<Long, Long> harvested = viewer == null ? null : (mine ? mineHarvested : farmHarvested).get(viewer.getUniqueId());
        BlockData empty = mine ? mineEmpty() : emptySpot();
        Material oreType = null;
        BlockData fakeBlock;
        boolean buriedHidden = false;
        if (mine) {
            oreType = plugin.selectors().selected(data, ToolMode.PICKAXE).block();
            fakeBlock = oreType == null ? null : data(oreType);
            // 28A: with a solid placeholder and a solid ore, a block with solid blocks all round can never be seen
            Material placeholder = s().placeholder == null ? Material.BEDROCK : s().placeholder;
            buriedHidden = placeholder.isOccluding() && (oreType == null || oreType.isOccluding());
        } else {
            fakeBlock = crop(data);
        }
        boolean checkRegen = plugin.regen().hasPending();
        for (int cx = cx1; cx <= cx2; cx++) {
            for (int cz = cz1; cz <= cz2; cz++) {
                if (!world.isChunkLoaded(cx, cz)) continue;
                Spots sp = spots(world, r, mine, cx, cz);
                int[] packed = sp.packed();
                int bx = cx << 4, bz = cz << 4;
                for (int i = 0; i < packed.length; i++) {
                    int p = packed[i];
                    int x = bx + ((p >> 4) & 15), z = bz + (p & 15), y = (p >>> 8) - Y_OFFSET;
                    if (checkRegen && plugin.regen().isPending(world.getBlockAt(x, y, z))) continue;
                    BlockData fake;
                    if (harvested != null && live(harvested, key(x, y, z), now)) {
                        fake = empty;
                    } else if (mine) {
                        if (fakeBlock == null || oreType == sp.types()[i]) continue;   // they see the real block
                        if (buriedHidden && !sp.exposed()[i]) continue;                  // buried: can't be seen
                        fake = fakeBlock;
                    } else {
                        fake = fakeBlock;
                    }
                    out.put(Position.block(x, y, z), fake);
                }
            }
        }
    }

    private static void send(Player player, Map<Position, BlockData> changes) {
        if (!changes.isEmpty()) player.sendMultiBlockChange(changes);
    }
}
