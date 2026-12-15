package com.abyssalgens.island;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Multipliers;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import com.abyssalgens.world.VoidGenerator;
import com.abyssalgens.world.WorldSetup;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.TileState;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Owns every island. Since 14E each island is its own void world (loaded when someone goes there,
 * unloaded again when it's been empty for a while), with a team of up to 3 and a /is upgrades tree.
 * Old islands from the shared "islands" world are copied into their own world once, at startup.
 * Everything here runs on the main thread except file writes.
 */
public final class IslandManager {

    private static final String ADMIN = "abyssalgens.admin";

    private final AbyssalGens plugin;
    private final IslandSettings settings;
    private final NamespacedKey genKey, collectorKey;
    /** 24D: how many generators one bundle item holds (missing = 1, a normal generator item). */
    private final NamespacedKey countKey;
    private final GenDrops drops;
    private final File folder;
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "AscendingGens-Islands");
        t.setDaemon(true);
        return t;
    });

    private final Map<UUID, Island> byOwner = new HashMap<>();
    private final Map<UUID, Island> byMember = new HashMap<>();
    private final Map<String, Island> byWorld = new HashMap<>();
    /** Islands being built, moved or deleted (by world name): nobody can use them yet. */
    private final Set<String> busy = new HashSet<>();
    /** Old islands waiting to be copied out of the shared world, one at a time. */
    private final Deque<Island> moveQueue = new ArrayDeque<>();
    private boolean moving;

    private BukkitTask generationTask, hologramTask, autosaveTask, unloadTask;

    public IslandManager(AbyssalGens plugin, IslandSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
        this.genKey = new NamespacedKey(plugin, "gen_tier");
        this.countKey = new NamespacedKey(plugin, "gen_count");
        this.collectorKey = new NamespacedKey(plugin, "collector_item");
        this.folder = new File(plugin.getDataFolder(), "islands");
        this.drops = new GenDrops(plugin, this);
    }

    public IslandSettings settings() { return settings; }

    // =================================================================== worlds

    /** The island's world if it's loaded (null if not: call {@link #loadWorld(Island)}). */
    public World world(Island island) {
        return island.worldName == null ? null : Bukkit.getWorld(island.worldName);
    }

    /** Loads (or creates) the island's own void world. Main thread. */
    public World loadWorld(Island island) {
        World world = world(island);
        if (world != null) return world;
        layScenery(island);
        WorldCreator creator = new WorldCreator(island.worldName)
                .generator(new VoidGenerator())
                .generateStructures(false);
        world = creator.createWorld();
        if (world == null) {
            plugin.getLogger().warning("Could not load the world of " + island.ownerName() + "'s domain (" + island.worldName + ").");
            return null;
        }
        WorldSetup.rules(world, plugin.getConfig().getLong("spawn-world.time", 6000));
        World spawn = spawn().getWorld();
        world.setDifficulty(spawn != null ? spawn.getDifficulty() : Difficulty.PEACEFUL);
        world.setSpawnLocation((int) Math.floor(island.homeX), (int) Math.floor(island.homeY), (int) Math.floor(island.homeZ));
        world.setAutoSave(true);
        island.lastUsed = System.currentTimeMillis();
        return world;
    }

    /**
     * AscendingGens: lays the sanctuary scenery under a Domain world that is about to be loaded (new Domains, and
     * once for each older one). Only files of a world that is not loaded are touched, the plot's chunks are carried
     * over byte for byte, and a failure leaves the Domain as it was (it is tried again at the next load).
     */
    private void layScenery(Island island) {
        if (!settings.scenery || island.scenery >= com.ascendinggens.domain.DomainScenery.VERSION || island.needsMove) return;
        if (island.worldName == null || !com.ascendinggens.domain.DomainScenery.fits(settings.chunks, settings.height, island.x0, island.z0)) return;
        Long unloaded = unloadedAt.get(island.worldName);
        if (unloaded != null && System.currentTimeMillis() - unloaded < 30_000L) return; // let its last save settle
        File dir = new File(Bukkit.getWorldContainer(), island.worldName);
        int plotMin = island.x0 >> 4, plotMax = plotMin + settings.chunks - 1;
        try {
            com.ascendinggens.domain.DomainScenery.install(dir.toPath(),
                    name -> plugin.getResource(com.ascendinggens.domain.DomainScenery.RESOURCE_DIR + name), plotMin, plotMax);
            island.scenery = com.ascendinggens.domain.DomainScenery.VERSION;
            island.markDirty();
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Could not lay the scenery around " + island.ownerName()
                    + "'s domain (" + island.worldName + "); the domain itself is unchanged.", e);
        }
    }

    /** When each Domain world was last unloaded in this run (its files are left alone for a moment after). */
    private final Map<String, Long> unloadedAt = new HashMap<>();

    /** The old shared world (only loaded while old islands are being moved out of it). */
    private World legacyWorld() {
        World world = Bukkit.getWorld(settings.world);
        if (world != null) return world;
        if (!new File(Bukkit.getWorldContainer(), settings.world).isDirectory()) return null;
        return new WorldCreator(settings.world).generator(new VoidGenerator()).generateStructures(false).createWorld();
    }

    public boolean isIslandWorld(World world) {
        return world != null && (byWorld.containsKey(world.getName()) || world.getName().equals(settings.world));
    }

    /** The island that owns this world (null for other worlds). */
    public Island islandOfWorld(World world) {
        return world == null ? null : byWorld.get(world.getName());
    }

    public Location spawn() {
        World spawn = Bukkit.getWorld(plugin.getConfig().getString("spawn-world.name", "spawn"));
        if (spawn == null) spawn = Bukkit.getWorlds().get(0);
        return spawn.getSpawnLocation().add(0.5, 0, 0.5);
    }

    private String newWorldName(UUID owner, long created) {
        return settings.worldPrefix + owner.toString().replace("-", "").substring(0, 16) + "_" + Long.toString(created, 36);
    }

    // =================================================================== plot

    /** The island whose plot contains this spot, or null. */
    public Island islandAt(World world, int x, int z) {
        Island island = islandOfWorld(world);
        if (island == null) return null;
        int size = settings.plotSize();
        if (x < island.x0 || z < island.z0 || x >= island.x0 + size || z >= island.z0 + size) return null;
        return island;
    }

    public Island islandAt(Location loc) {
        return islandAt(loc.getWorld(), loc.getBlockX(), loc.getBlockZ());
    }

    public Island islandAt(Block block) {
        return islandAt(block.getWorld(), block.getX(), block.getZ());
    }

    /** The island this player OWNS. */
    public Island island(UUID owner) { return byOwner.get(owner); }

    /** The island this player owns or is a team member of. */
    public Island islandOf(UUID player) {
        Island own = byOwner.get(player);
        return own != null ? own : byMember.get(player);
    }

    public Collection<Island> islands() { return byOwner.values(); }

    public boolean isBusy(Island island) { return busy.contains(island.worldName); }

    /** The island home. Loads the island's world if needed (null while the island is busy / can't load). */
    public Location home(Island island) {
        if (isBusy(island)) return null;
        World world = loadWorld(island);
        if (world == null) return null;
        island.lastUsed = System.currentTimeMillis(); // 30B: don't unload it while someone is on the way
        return new Location(world, island.homeX, island.homeY, island.homeZ, island.homeYaw, island.homePitch);
    }

    public void setHome(Island island, Location loc) {
        island.homeX = loc.getX();
        island.homeY = loc.getY();
        island.homeZ = loc.getZ();
        island.homeYaw = loc.getYaw();
        island.homePitch = loc.getPitch();
        island.markDirty();
        World world = world(island);
        if (world != null) world.setSpawnLocation(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }

    public boolean canBypass(Player player) {
        return player.hasPermission(ADMIN)
                && (player.getGameMode() == org.bukkit.GameMode.CREATIVE || player.getGameMode() == org.bukkit.GameMode.SPECTATOR);
    }

    /** May this player go to this island's world? Team members, and admins. */
    public boolean canEnter(Player player, Island island) {
        return island.isMember(player.getUniqueId()) || player.hasPermission(ADMIN);
    }

    /** Can this player change this block? Only the team, inside the build height. Admins in creative always can. */
    public boolean canBuild(Player player, Block block) {
        if (!isIslandWorld(block.getWorld())) return true;
        if (canBypass(player)) return true;
        Island island = islandAt(block);
        return island != null && island.isMember(player.getUniqueId()) && !isBusy(island)
                && block.getY() >= settings.minY() && block.getY() <= settings.maxY();
    }

    /** A generator or collector block (these have their own right-click menus). */
    public boolean isSpecial(Block block) {
        if (block == null) return false;
        Island island = islandAt(block);
        return island != null && (island.gen(block) != null || island.isCollector(block));
    }

    // =================================================================== team

    public int maxTeam() { return settings.teamMax; }

    /** Adds a member (call only when they have no island and the team has room). */
    public void addMember(Island island, UUID id, String name) {
        island.addMember(id, name);
        byMember.put(id, island);
        save(island);
    }

    /** Removes a member and sends them to spawn if they're on the island. */
    public void removeMember(Island island, UUID id) {
        island.removeMember(id);
        byMember.remove(id);
        save(island);
        Player online = Bukkit.getPlayer(id);
        if (online != null && islandOfWorld(online.getWorld()) == island) {
            com.abyssalgens.util.Teleports.send(plugin, online, spawn());
        }
    }

    /** Is anyone from this island's team online? */
    public boolean teamOnline(Island island) {
        if (Bukkit.getPlayer(island.owner()) != null) return true;
        for (UUID id : island.members().keySet()) if (Bukkit.getPlayer(id) != null) return true;
        return false;
    }

    /**
     * The online team player who gets auto-sell money (with their own Money multi): whoever is on the island
     * right now (the owner first), else the owner anywhere, else any online member. It used to always be the owner,
     * so a teammate playing on the island got nothing and their multi never counted.
     */
    private PlayerData seller(Island island) {
        World here = world(island);
        if (here != null) {
            Player owner = Bukkit.getPlayer(island.owner());
            if (owner != null && owner.getWorld() == here) {
                PlayerData d = plugin.data().get(owner.getUniqueId());
                if (d != null) return d;
            }
            for (UUID id : island.members().keySet()) {
                Player p = Bukkit.getPlayer(id);
                if (p != null && p.getWorld() == here) {
                    PlayerData d = plugin.data().get(id);
                    if (d != null) return d;
                }
            }
        }
        if (Bukkit.getPlayer(island.owner()) != null) return plugin.data().get(island.owner());
        for (UUID id : island.members().keySet()) {
            if (Bukkit.getPlayer(id) != null) {
                PlayerData d = plugin.data().get(id);
                if (d != null) return d;
            }
        }
        return null;
    }

    /** Called whenever a player earns Money / Tokens / Pearls: counts it for their island's /istop. */
    public void earned(UUID player, Currency currency, double amount) {
        if (currency != Currency.MONEY && currency != Currency.TOKENS && currency != Currency.PEARLS) return;
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, () -> earned(player, currency, amount));
            return;
        }
        Island island = islandOf(player);
        if (island != null && amount > 0 && Double.isFinite(amount)) island.addTotal(currency, amount);
    }

    // =================================================================== upgrades

    /** The island upgrades multiplier source for /multi and every reward. */
    public Multipliers.Source upgradeSource() {
        return new Multipliers.Source() {
            @Override public String name() { return "Domain Upgrades"; }
            @Override public double get(PlayerData data, Reward reward) {
                if (reward != Reward.MONEY && reward != Reward.TOKENS && reward != Reward.PEARLS) return 1;
                return IslandUpgrades.multi(islandOf(data.uuid()), reward);
            }
        };
    }

    public void setUpgrade(Island island, IslandUpgrades.Branch branch, int level) {
        island.upgrade(branch.id(), Math.max(0, Math.min(IslandUpgrades.LEVELS, level)));
        save(island);
    }

    // =================================================================== create / delete

    public Island create(Player player, String name) {
        long now = System.currentTimeMillis();
        Island island = new Island(player.getUniqueId(), player.getName(), name, -1, now);
        island.worldName = newWorldName(player.getUniqueId(), now);
        int half = settings.plotSize() / 2;
        island.x0 = -(settings.chunks / 2) * 16;
        island.z0 = island.x0;
        island.collector(0, Island.NO_COLLECTOR, 0); // 15E: the collector is an inventory item
        island.homeX = island.x0 + half + 0.5;
        island.homeY = settings.height + 1;
        island.homeZ = island.z0 + half + 4.5;
        island.homeYaw = 180f; // facing north, towards the collector
        island.loadAutosell(settings.autosellDefault);
        island.markDirty();

        World world = loadWorld(island);
        if (world == null) return null;
        byOwner.put(island.owner(), island);
        byWorld.put(island.worldName, island);
        busy.add(island.worldName);
        syncSlots(island);

        forEachChunk(world, island, origin -> buildChunk(world, island, origin), () -> {
            busy.remove(island.worldName);
            save(island);
            Player online = Bukkit.getPlayer(island.owner());
            if (online != null) {
                com.abyssalgens.util.Teleports.send(plugin, online, home(island));
                Text.send(plugin, online, "<#5EE6B0>Your domain <white><name></white> is ready! <gray>Buy generators with <#5EE6B0>/gens<gray>.",
                        Text.ph("name", island.name()));
            }
        });
        return island;
    }

    public void delete(Island island) {
        removeHolograms(island);
        // AscendingGens: a new Domain reuses the same plot coordinates, so its stacks must not inherit old mutations
        if (plugin.mutations() != null && island.owner() != null) plugin.mutations().forgetAll(island.owner());
        byOwner.remove(island.owner());
        byWorld.remove(island.worldName);
        for (UUID member : island.members().keySet()) byMember.remove(member);
        moveQueue.remove(island);
        PlayerData data = plugin.data().get(island.owner());
        if (data != null) data.genSlotsUsed(0);

        World world = world(island);
        String worldName = island.worldName;
        if (world != null) {
            Location spawn = spawn();
            for (Player p : new ArrayList<>(world.getPlayers())) p.teleport(spawn);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                World w = Bukkit.getWorld(worldName);
                if (w != null && !Bukkit.unloadWorld(w, false)) {
                    plugin.getLogger().warning("Could not unload deleted domain world " + worldName + " - delete its folder by hand.");
                    return;
                }
                deleteWorldFolder(worldName);
            }, 5L);
        } else {
            deleteWorldFolder(worldName);
        }
        File file = file(island.owner());
        io.execute(() -> {
            try {
                Files.deleteIfExists(file.toPath());
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Could not delete " + file.getName(), e);
            }
        });
    }

    private void deleteWorldFolder(String worldName) {
        if (worldName == null || worldName.isBlank()) return;
        File dir = new File(Bukkit.getWorldContainer(), worldName);
        if (!dir.isDirectory()) return;
        io.execute(() -> {
            try (Stream<Path> walk = Files.walk(dir.toPath())) {
                walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            } catch (IOException e) {
                plugin.getLogger().warning("Could not delete domain world folder " + dir + ": " + e.getMessage());
            }
        });
    }

    /** Loads each of the plot's chunks one per tick, runs {@code work} on it, then {@code done} once all finish. */
    private void forEachChunk(World world, Island island, Consumer<int[]> work, Runnable done) {
        int cx0 = island.x0 >> 4, cz0 = island.z0 >> 4;
        int total = settings.chunks * settings.chunks;
        AtomicInteger remaining = new AtomicInteger(total);
        int tick = 0;
        for (int dx = 0; dx < settings.chunks; dx++) {
            for (int dz = 0; dz < settings.chunks; dz++) {
                int cx = cx0 + dx, cz = cz0 + dz;
                Bukkit.getScheduler().runTaskLater(plugin, () -> world.getChunkAtAsync(cx, cz).thenAccept(chunk -> {
                    try {
                        work.accept(new int[]{cx << 4, cz << 4});
                    } catch (Throwable t) {
                        plugin.getLogger().log(Level.SEVERE, "Domain chunk task failed", t);
                    }
                    if (remaining.decrementAndGet() == 0) done.run();
                }), tick++);
            }
        }
    }

    private void buildChunk(World world, Island island, int[] origin) {
        int last = settings.plotSize() - 1;
        List<Material> layers = settings.layers;
        for (int x = origin[0]; x < origin[0] + 16; x++) {
            for (int z = origin[1]; z < origin[1] + 16; z++) {
                int lx = x - island.x0, lz = z - island.z0;
                boolean edgeX = lx == 0 || lx == last, edgeZ = lz == 0 || lz == last;
                for (int i = 0; i < layers.size(); i++) {
                    Material m = layers.get(i);
                    if (i == 0 && (edgeX || edgeZ)) m = edgeX && edgeZ ? settings.corners : settings.rim;
                    world.getBlockAt(x, settings.height - i, z).setType(m, false);
                }
            }
        }
    }

    // =================================================================== moving old islands (once)

    /** Starts copying old shared-world islands into their own worlds, one island at a time. */
    public void startMoves() {
        for (Island island : byOwner.values()) {
            if (island.needsMove && !moveQueue.contains(island)) {
                moveQueue.add(island);
                busy.add(island.worldName);
            }
        }
        if (!moveQueue.isEmpty()) {
            plugin.getLogger().info("Moving " + moveQueue.size() + " domains into their own worlds (one at a time)...");
        }
        nextMove();
    }

    private void nextMove() {
        if (moving) return;
        Island island = moveQueue.poll();
        if (island == null) {
            World legacy = Bukkit.getWorld(settings.world);
            if (legacy != null && legacy.getPlayers().isEmpty()) Bukkit.unloadWorld(legacy, true);
            return;
        }
        moving = true;
        World to = loadWorld(island);
        World from = legacyWorld();
        if (to == null) {
            busy.remove(island.worldName);
            moving = false;
            nextMove();
            return;
        }
        forEachChunk(to, island, origin -> {
            if (from != null) copyChunk(from, to, origin);
            else buildChunk(to, island, origin); // the old world is gone: give them a fresh plot (gens are put back below)
        }, () -> {
            for (GenStack s : island.gens()) to.getBlockAt(s.x(), s.y(), s.z()).setType(settings.tier(s.tier()).block(), false);
            if (island.hasCollector()) to.getBlockAt(island.collectorX, island.collectorY, island.collectorZ).setType(settings.collectorBlock, false);
            island.needsMove = false;
            busy.remove(island.worldName);
            save(island);
            plugin.getLogger().info("Moved " + island.ownerName() + "'s domain into its own world (" + island.worldName + ").");
            moving = false;
            nextMove();
        });
    }

    private void copyChunk(World from, World to, int[] origin) {
        from.getChunkAt(origin[0] >> 4, origin[1] >> 4); // load the source chunk too
        int minY = Math.max(from.getMinHeight(), settings.minY() - 2);
        int maxY = Math.min(from.getMaxHeight() - 1, settings.maxY() + 2);
        for (int x = origin[0]; x < origin[0] + 16; x++) {
            for (int z = origin[1]; z < origin[1] + 16; z++) {
                for (int y = minY; y <= maxY; y++) {
                    Block src = from.getBlockAt(x, y, z);
                    if (src.getType().isAir()) continue;
                    BlockState state = src.getState();
                    if (state instanceof TileState) {
                        try {
                            state.copy(new Location(to, x, y, z)).update(true, false);
                            continue;
                        } catch (Throwable ignored) {
                            // fall back to the plain block below
                        }
                    }
                    to.getBlockAt(x, y, z).setBlockData(src.getBlockData(), false);
                }
            }
        }
    }

    // =================================================================== generator items

    public ItemStack genItem(GenTier tier, int amount) {
        ItemStack item = Items.icon(tier.block(), "<#5EE6B0><bold><name>", List.of(
                "<gray>Tier <white><tier>",
                "<gray>Makes <white>1 <drop> <gray>every <white><secs>s",
                "<gray>Each drop sells for <#3DDC84>◆<value>",
                "",
                "<#2FBF8A>Place it on your domain <dark_gray>(/is)",
                "<#2FBF8A>Right-click a matching stack to add to it"
        ), true, Text.ph("name", tier.name()), Text.ph("tier", tier.level()), Text.ph("drop", tier.dropName()),
                Text.ph("secs", settings.intervalSeconds), Text.ph("value", Format.compact(tier.value())));
        item.editMeta(meta -> meta.getPersistentDataContainer().set(genKey, PersistentDataType.INTEGER, tier.level()));
        item.setAmount(Math.max(1, Math.min(amount, item.getMaxStackSize())));
        return item;
    }

    /** The generator tier this item places, or 0 if it isn't a generator item. */
    public int tierOf(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0;
        Integer tier = item.getItemMeta().getPersistentDataContainer().get(genKey, PersistentDataType.INTEGER);
        return tier == null ? 0 : tier;
    }

    /** Gives generator items; anything that doesn't fit drops at the player's feet. */
    public void give(Player player, GenTier tier, int amount) {
        for (ItemStack item : items(tier, amount)) {
            for (ItemStack left : player.getInventory().addItem(item).values()) {
                player.getWorld().dropItem(player.getLocation(), left);
            }
        }
    }

    // =================================================================== 24D: generator bundles

    /** The most one bundle holds: the most one placed stack can hold (generators.yml max-stack), else 512. */
    public int maxBundle() {
        return settings.maxStack > 0 ? settings.maxStack : 512;
    }

    /**
     * Items for this many generators: up to 64 is a normal stack (5 generators = a stack of 5). More than that is
     * bundles of up to 512 (one item that places them all at once), then one for the rest: 700 = 512 + 188.
     */
    public List<ItemStack> items(GenTier tier, int amount) {
        List<ItemStack> out = new java.util.ArrayList<>();
        int plainMax = tier.block().getMaxStackSize();
        if (amount <= plainMax) {
            if (amount > 0) out.add(genItem(tier, amount));
            return out;
        }
        while (amount > 0) {
            int n = Math.min(amount, maxBundle());
            amount -= n;
            out.add(n <= plainMax ? genItem(tier, n) : bundle(tier, n));
        }
        return out;
    }

    /** One item holding {@code count} generators of this tier. */
    public ItemStack bundle(GenTier tier, int count) {
        if (count <= 1) return genItem(tier, 1);
        ItemStack item = Items.icon(tier.block(), "<#5EE6B0><bold><name></bold> <white>×<count>", List.of(
                "<gray>Tier <white><tier>",
                "<gray>Holds <white><count> generators",
                "<gray>Each makes <white>1 <drop> <gray>every <white><secs>s",
                "<gray>Each drop sells for <#3DDC84>◆<value>",
                "",
                "<#2FBF8A>Place it to place all <count> at once",
                "<#2FBF8A>Right-click a matching stack to add them"
        ), true, Text.ph("name", tier.name()), Text.ph("tier", tier.level()), Text.ph("drop", tier.dropName()),
                Text.ph("secs", settings.intervalSeconds), Text.ph("value", Format.compact(tier.value())), Text.ph("count", Format.full(count)));
        item.editMeta(meta -> {
            meta.getPersistentDataContainer().set(genKey, PersistentDataType.INTEGER, tier.level());
            meta.getPersistentDataContainer().set(countKey, PersistentDataType.INTEGER, count);
        });
        return item;
    }

    /** Generators in one of these items: 1 for a normal generator item, the bundle's size for a bundle. */
    public int countOf(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 1;
        Integer n = item.getItemMeta().getPersistentDataContainer().get(countKey, PersistentDataType.INTEGER);
        return n == null || n < 1 ? 1 : n;
    }

    /** Every generator in this item stack (amount x what each item holds). */
    public long gensIn(ItemStack item) {
        return tierOf(item) <= 0 ? 0 : (long) item.getAmount() * countOf(item);
    }

    /** Takes {@code amount} generators out of the main hand, putting what's left back (re-bundled). */
    public void takeFromHand(Player player, int amount) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        int tier = tierOf(hand);
        if (tier <= 0) return;
        long left = Math.max(0, gensIn(hand) - amount);
        List<ItemStack> back = items(settings.tier(tier), (int) Math.min(Integer.MAX_VALUE, left));
        player.getInventory().setItemInMainHand(back.isEmpty() ? null : back.get(0));
        for (int i = 1; i < back.size(); i++) {
            for (ItemStack over : player.getInventory().addItem(back.get(i)).values()) {
                player.getWorld().dropItem(player.getLocation(), over);
            }
        }
    }

    // =================================================================== slots (always the owner's)

    public int used(Island island) {
        return settings.slotsByGenerators ? island.totalGenerators() : island.stackCount();
    }

    /** The owner's data (Gen Slots belong to the owner), or null when the owner is offline. */
    public PlayerData ownerData(Island island) {
        return plugin.data().get(island.owner());
    }

    /** How many generators can be added: to {@code target}, or as a new stack when target is null. */
    public int room(PlayerData data, Island island, GenStack target) {
        int free = data.genSlotsTotal() - used(island);
        int room;
        if (settings.slotsByGenerators) room = Math.max(0, free);
        else room = target != null || free > 0 ? Integer.MAX_VALUE : 0;
        if (settings.maxStack > 0) {
            int current = target == null ? 0 : target.amount();
            room = Math.min(room, Math.max(0, settings.maxStack - current));
        }
        return room;
    }

    public void syncSlots(Island island) {
        PlayerData data = plugin.data().get(island.owner());
        if (data != null) data.genSlotsUsed(used(island));
    }

    /** Called on join: keeps the scoreboard's Gen Slots in step with the island. */
    public void syncSlots(Player player) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        Island island = byOwner.get(player.getUniqueId());
        data.genSlotsUsed(island == null ? 0 : used(island));
        if (island != null) island.ownerName(player.getName());
        Island team = byMember.get(player.getUniqueId());
        if (team != null) team.memberName(player.getUniqueId(), player.getName());
    }

    // =================================================================== generator stacks

    public GenStack placeGen(Island island, Block block, GenTier tier, int amount) {
        block.setType(tier.block(), false);
        GenStack stack = new GenStack(block.getX(), block.getY(), block.getZ(), tier.level(), amount);
        island.addGen(stack);
        refreshHologram(stack);
        syncSlots(island);
        return stack;
    }

    public void addGenerators(Island island, GenStack stack, int amount) {
        stack.amount(stack.amount() + amount);
        island.markDirty();
        refreshHologram(stack);
        syncSlots(island);
    }

    /** Removes generators from a stack; the block disappears when it's empty. */
    public void removeGenerators(Island island, GenStack stack, int amount) {
        stack.amount(stack.amount() - amount);
        if (stack.amount() <= 0) {
            if (plugin.mutations() != null) plugin.mutations().forget(island.owner(), stack);   // AscendingGens
            island.removeGen(stack);
            removeHologram(stack);
            drops.forget(stack);
            World world = world(island);
            if (world != null) world.getBlockAt(stack.x(), stack.y(), stack.z()).setType(Material.AIR, false);
        } else {
            island.markDirty();
            refreshHologram(stack);
        }
        syncSlots(island);
    }

    /** Money to upgrade the whole stack by {@code levels} tiers, or -1 if it would pass the last tier. */
    public double upgradeCost(GenStack stack, int levels) {
        double cost = 0;
        for (int i = 0; i < levels; i++) {
            GenTier t = settings.tier(stack.tier() + i);
            if (t.isMax() || stack.tier() + i >= settings.maxTier()) return -1;
            cost += t.upgrade() * stack.amount();
        }
        return cost;
    }

    public void upgrade(Island island, GenStack stack, int levels) {
        stack.tier(Math.min(settings.maxTier(), stack.tier() + levels));
        if (plugin.bus() != null && island.owner() != null) {   // AscendingGens: Dao of Creation, mutations
            org.bukkit.entity.Player owner = org.bukkit.Bukkit.getPlayer(island.owner());
            World w = world(island);
            plugin.bus().publish(new com.ascendinggens.core.ActionBus.GeneratorEvent(owner, "upgrade", stack.tier(),
                    (long) levels * stack.amount(), w == null ? null : new org.bukkit.Location(w, stack.x() + 0.5, stack.y() + 0.5, stack.z() + 0.5)));
        }
        island.markDirty();
        World world = world(island);
        if (world != null) world.getBlockAt(stack.x(), stack.y(), stack.z()).setType(settings.tier(stack.tier()).block(), false);
        refreshHologram(stack);
    }

    /** A same-tier stack within auto-stack-radius of this block, or null. */
    public GenStack nearbyStack(Island island, Block block, int tier) {
        int r = settings.autoStackRadius;
        if (r <= 0) return null;
        GenStack best = null;
        double bestDist = Double.MAX_VALUE;
        for (GenStack s : island.gens()) {
            if (s.tier() != tier) continue;
            int dx = s.x() - block.getX(), dy = s.y() - block.getY(), dz = s.z() - block.getZ();
            if (Math.abs(dx) > r || Math.abs(dy) > r || Math.abs(dz) > r) continue;
            double d = dx * dx + dy * dy + dz * dz;
            if (d < bestDist) { bestDist = d; best = s; }
        }
        return best;
    }

    // =================================================================== collector / selling

    public double multiplier(PlayerData data) {
        double m = settings.sellMultiplier;
        if (data == null) return m;
        // AscendingGens: stored drops are priced without personal temporary bonuses (Lotus, blessing, potions)
        m *= plugin.multipliers().saleTotal(data);
        // AscendingGens: generator drop value (Dao of Creation, generator mutations ...)
        m *= plugin.multipliers().stat(data, "generator_value");
        if (!settings.prestigeBoost) m /= plugin.leveling().prestigeMultiplier(data.prestige());
        return m;
    }

    /** Generation speed factor from /is upgrades (1.75 at max). */
    public double speedFactor(Island island) {
        return 1 + IslandUpgrades.speed(island);
    }

    /** Money per minute from every generator on the island, with this player's multiplier. */
    public double perMinute(Island island, PlayerData data) {
        double perCycle = 0;
        for (GenStack s : island.gens()) perCycle += s.amount() * settings.tier(s.tier()).value();
        return perCycle * (60.0 / settings.intervalSeconds) * speedFactor(island) * multiplier(data);
    }

    public double storedValue(Island island, PlayerData data) {
        double total = 0;
        for (Map.Entry<Integer, Long> e : island.storage().entrySet()) {
            total += e.getValue() * settings.tier(e.getKey()).value();
        }
        return total * multiplier(data);
    }

    /** Sells one tier (or everything when tier is 0) from the collector. Returns the Money earned. */
    public double sell(Island island, PlayerData data, int tier) {
        return sell(island, data, tier, 1);
    }

    /** Sells gen drop items taken out of a chest (tier -> amount) for this player. Returns the Money earned. */
    public double sellDrops(Island island, PlayerData data, Map<Integer, Long> counts, double extra) {
        double total = 0;
        for (Map.Entry<Integer, Long> e : counts.entrySet()) total += e.getValue() * settings.tier(e.getKey()).value();
        total *= multiplier(data) * extra;
        if (total > 0) {
            data.add(Currency.MONEY, total);
            if (island != null) island.addEarned(total);
            if (plugin.bus() != null) {
                org.bukkit.entity.Player seller = org.bukkit.Bukkit.getPlayer(data.uuid());
                if (seller != null) plugin.bus().publish(new com.ascendinggens.core.ActionBus.Sale(seller, total));
            }
        }
        return total;
    }

    /** Same as {@link #sell(Island, PlayerData, int)} with an extra multiplier (Sell Wands). */
    public double sell(Island island, PlayerData data, int tier, double extra) {
        double total = 0;
        List<Integer> tiers = tier > 0 ? List.of(tier) : new ArrayList<>(island.storage().keySet());
        for (int t : tiers) total += island.takeStored(t) * settings.tier(t).value();
        total *= multiplier(data) * extra;
        if (total > 0) {
            data.add(Currency.MONEY, total);
            island.addEarned(total);
            if (plugin.bus() != null) {
                org.bukkit.entity.Player seller = org.bukkit.Bukkit.getPlayer(data.uuid());
                if (seller != null) plugin.bus().publish(new com.ascendinggens.core.ActionBus.Sale(seller, total));
            }
        }
        return total;
    }

    // =================================================================== tasks

    public void start() {
        stopTasks();
        // 28A: runs every tick for a different share of the islands; each island still generates once per interval
        genPeriod = (int) Math.max(1, settings.intervalSeconds * 20L);
        genTick = 0;
        generationTask = Bukkit.getScheduler().runTaskTimer(plugin, this::generate, 1L, 1L);
        hologramTask = Bukkit.getScheduler().runTaskTimer(plugin, this::updateHolograms, 20L, 40L);
        long save = Math.max(1, plugin.getConfig().getLong("autosave-minutes", 5)) * 60L * 20L;
        autosaveTask = Bukkit.getScheduler().runTaskTimer(plugin, this::saveDirty, save, save);
        unloadTask = Bukkit.getScheduler().runTaskTimer(plugin, this::unloadIdle, 600L, 600L);
    }

    private void stopTasks() {
        if (generationTask != null) generationTask.cancel();
        if (hologramTask != null) hologramTask.cancel();
        if (autosaveTask != null) autosaveTask.cancel();
        if (unloadTask != null) unloadTask.cancel();
    }

    private int genPeriod = 100, genTick;

    /**
     * Every interval: every gen's output goes straight into the island's Collector (the inventory item since 15E).
     * The gen speed upgrade adds extra cycles (e.g. +75% = 7 extra cycles every 4 ... spread evenly).
     */
    /**
     * AscendingGens performance: a Domain's production is queued and processed at most {@link #GEN_BUDGET} stacks per
     * tick across all Domains, so one huge Domain no longer costs one long tick per cycle (measured: ~36 ms at 1,000
     * stacks). The auto-sell price is worked out once per Domain per cycle instead of once per stack.
     */
    private static final int GEN_BUDGET = 300;
    private final java.util.ArrayDeque<GenJob> genJobs = new java.util.ArrayDeque<>();

    private static final class GenJob {
        final Island island;
        final int cycles;
        final java.util.Iterator<GenStack> stacks;
        final PlayerData seller;
        final double sellMulti;
        double sold;
        GenJob(Island island, int cycles, List<GenStack> stacks, PlayerData seller, double sellMulti) {
            this.island = island; this.cycles = cycles; this.stacks = stacks.iterator(); this.seller = seller; this.sellMulti = sellMulti;
        }
    }

    private void generate() {
        int slot = genTick++ % genPeriod;
        for (Island island : byOwner.values()) {
            if (island.gens().isEmpty() || Math.floorMod(island.owner().hashCode(), genPeriod) != slot || isBusy(island)) continue;
            if (!settings.offlineGeneration && !teamOnline(island)) continue;
            double c = island.genCarry + speedFactor(island);
            int cycles = (int) Math.floor(c);
            island.genCarry = c - cycles;
            if (cycles <= 0) continue;
            PlayerData seller = island.autosell() ? seller(island) : null;
            genJobs.add(new GenJob(island, cycles, new ArrayList<>(island.gens()), seller, seller == null ? 0 : multiplier(seller)));
        }
        int budget = GEN_BUDGET;
        while (budget > 0 && !genJobs.isEmpty()) {
            GenJob job = genJobs.peek();
            Island island = job.island;
            if (byOwner.get(island.owner()) != island) { genJobs.poll(); continue; }   // the Domain was deleted meanwhile
            World world = world(island);
            while (budget > 0 && job.stacks.hasNext()) {
                GenStack s = job.stacks.next();
                if (!island.hasGen(s)) continue;
                budget--;
                produce(island, s, job, world);
            }
            if (!job.stacks.hasNext()) {
                genJobs.poll();
                // one Sale per Domain per cycle for auto-sold drops (Dao of Fortune, Jade Qilin ...), like /sell
                if (job.sold > 0 && plugin.bus() != null && job.seller != null) {
                    Player p = Bukkit.getPlayer(job.seller.uuid());
                    if (p != null) plugin.bus().publish(new com.ascendinggens.core.ActionBus.Sale(p, job.sold));
                }
            }
        }
    }

    private void produce(Island island, GenStack s, GenJob job, World world) {
        int cycles = job.cycles;
        GenTier tier = settings.tier(s.tier());
        long count = (long) s.amount() * cycles;
        boolean loaded = world != null && world.isChunkLoaded(s.x() >> 4, s.z() >> 4);
        // AscendingGens: generator mutations (multiply this stack's drops, may mutate it)
        if (plugin.mutations() != null) count = plugin.mutations().onProduce(island, s, count, cycles, world, loaded);
        // Phase 21: real items on top of the gen for the team to pick up and /sell. While nobody is on the
        // island (chunk not loaded) or there's no room around the gen, it goes into the Collector instead.
        if (!(settings.realDrops && loaded && drops.drop(world, s, tier, count))) {
            if (job.seller != null) {
                double money = count * tier.value() * job.sellMulti;
                job.seller.add(Currency.MONEY, money);
                island.addEarned(money);
                job.sold += money;
            } else {
                collect(island, tier.level(), count);
            }
        }
        if (settings.particle != null && loaded) {
            world.spawnParticle(settings.particle, s.x() + 0.5, s.y() + 1.05, s.z() + 0.5, 4, 0.25, 0.1, 0.25, 0);
        }
    }

    /** Drops that reached the collector: sold right away with auto-sell (someone from the team online), else stored. */
    public void collect(Island island, int tierLevel, long count) {
        PlayerData data = island.autosell() ? seller(island) : null;
        if (data != null) {
            double money = count * settings.tier(tierLevel).value() * multiplier(data);
            data.add(Currency.MONEY, money);
            island.addEarned(money);
        } else {
            island.store(tierLevel, count);
        }
    }

    /** Unloads island worlds nobody has been in for a while (their gens keep going into the collector). */
    private void unloadIdle() {
        long now = System.currentTimeMillis();
        long after = settings.unloadSeconds * 1000L;
        for (Island island : byOwner.values()) {
            World world = world(island);
            if (world == null || isBusy(island)) continue;
            if (!world.getPlayers().isEmpty()) {
                island.lastUsed = now;
                continue;
            }
            if (now - island.lastUsed < after) continue;
            removeHolograms(island);
            unloadedAt.put(island.worldName, now);
            Bukkit.unloadWorld(world, true);
        }
    }

    public GenDrops drops() { return drops; }

    // =================================================================== collector item

    public ItemStack collectorItem() {
        ItemStack item = Items.icon(settings.collectorBlock, "<gradient:#7DF0C4:#F2C14E><bold>Infinite Collector</bold></gradient> <gray>(Place me)", List.of(
                "<gray>While nobody is on your domain,",
                "<gray>your gens' drops go in here (no limit).",
                "<gray>Sell them or turn on auto-sell.",
                "",
                "<#2FBF8A>Right-click your domain <gray>to place it",
                "<gray>(the item is used up)",
                "<#2FBF8A>Right-click the air <gray>to open it",
                "<dark_gray>Break the block to pick it back up · /collector"), true);
        item.editMeta(meta -> meta.getPersistentDataContainer().set(collectorKey, PersistentDataType.BYTE, (byte) 1));
        return item;
    }

    public boolean isCollectorItem(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(collectorKey, PersistentDataType.BYTE);
    }

    /** Removes the collector block and gives the player the item to place it somewhere else. */
    public void pickUpCollector(Island island, Player player) {
        World world = world(island);
        if (world != null && island.hasCollector()) {
            world.getBlockAt(island.collectorX, island.collectorY, island.collectorZ).setType(Material.AIR, false);
        }
        if (island.collectorHologram != null) island.collectorHologram.remove();
        island.collectorHologram = null;
        island.collector(0, Island.NO_COLLECTOR, 0);
        for (ItemStack left : player.getInventory().addItem(collectorItem()).values()) {
            player.getWorld().dropItem(player.getLocation(), left);
        }
    }

    public void placeCollector(Island island, Block block) {
        island.collector(block.getX(), block.getY(), block.getZ());
        save(island);
    }

    /** Takes the placed Collector block away (the hotbar item and the stored drops stay). */
    public void removeCollectorBlock(Island island) {
        World world = world(island);
        if (world != null && island.hasCollector()) {
            Block old = world.getBlockAt(island.collectorX, island.collectorY, island.collectorZ);
            if (old.getType() == settings.collectorBlock) old.setType(Material.AIR, false);
        }
        if (island.collectorHologram != null) island.collectorHologram.remove();
        island.collectorHologram = null;
        island.collector(0, Island.NO_COLLECTOR, 0);
        save(island);
    }

    /** Puts the island's Collector block here, removing it from where it was before. The item stays in the hotbar. */
    public void moveCollector(Island island, Block block) {
        World world = world(island);
        if (world != null && island.hasCollector()) {
            Block old = world.getBlockAt(island.collectorX, island.collectorY, island.collectorZ);
            if (old.getType() == settings.collectorBlock) old.setType(Material.AIR, false);
        }
        if (island.collectorHologram != null) island.collectorHologram.remove();
        island.collectorHologram = null;
        block.setType(settings.collectorBlock, false);
        island.collector(block.getX(), block.getY(), block.getZ());
        save(island);
        // the hologram task puts the hologram up within 2 seconds
    }

    // =================================================================== holograms

    private void updateHolograms() {
        for (Island island : byOwner.values()) {
            if (isBusy(island)) continue;
            World world = world(island);
            if (world == null) {
                island.collectorHologram = null;
                for (GenStack s : island.gens()) s.hologram = null;
                continue;
            }
            if (!island.hasCollector()) {
                // not placed: it's only the hotbar item
            } else if (world.isChunkLoaded(island.collectorX >> 4, island.collectorZ >> 4)) {
                // placed with the Collector item: keep the block and its hologram
                Block collector = world.getBlockAt(island.collectorX, island.collectorY, island.collectorZ);
                if (collector.getType() != settings.collectorBlock) collector.setType(settings.collectorBlock, false);
                if (island.collectorHologram == null || !island.collectorHologram.isValid()) {
                    island.collectorHologram = spawnText(world, island.collectorX, island.collectorY, island.collectorZ,
                            Text.parse(settings.collectorHologram));
                }
            } else {
                island.collectorHologram = null;
            }
            for (GenStack s : island.gens()) {
                boolean loaded = world.isChunkLoaded(s.x() >> 4, s.z() >> 4);
                if (loaded) {
                    // keeps gen blocks right when generators.yml changes a tier's block
                    Block b = world.getBlockAt(s.x(), s.y(), s.z());
                    Material want = settings.tier(s.tier()).block();
                    if (b.getType() != want) b.setType(want, false);
                }
                if (!settings.holograms) {
                    removeHologram(s);
                } else if (!loaded) {
                    s.hologram = null;
                } else if (s.hologram == null || !s.hologram.isValid()) {
                    s.hologram = spawnText(world, s.x(), s.y(), s.z(), hologramText(s));
                }
                if (loaded) updateGenModel(world, s);
                else { s.model = null; s.overlay = null; s.modelTier = -1; s.overlayKey = null; }
            }
        }
    }

    private net.kyori.adventure.text.Component hologramText(GenStack s) {
        GenTier tier = settings.tier(s.tier());
        net.kyori.adventure.text.Component base = Text.parse(settings.hologram, Text.ph("amount", Format.compact(s.amount())),
                Text.ph("name", tier.name()), Text.ph("tier", tier.level()));
        // AscendingGens: a mutated stack shows its mutation on the name line (an extra line would make the hologram
        // taller and collide with the name tags of the drops lying on the generator)
        return s.mutation == null ? base : base.append(Text.parse("<dark_gray> · " + s.mutation));
    }

    private TextDisplay spawnText(World world, int x, int y, int z, net.kyori.adventure.text.Component text) {
        Location loc = new Location(world, x + 0.5, y + 1.05, z + 0.5);
        return world.spawn(loc, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.text(text);
            d.setBillboard(Display.Billboard.CENTER);
            d.setAlignment(TextDisplay.TextAlignment.CENTER);
            d.setShadowed(true);
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            // AscendingGens: labels show only near the player and a little smaller, so a dense generator field doesn't
            // turn into a wall of overlapping text (docs/UI_DESIGN_STANDARDS.md, config ui.generator-label-*)
            d.setViewRange((float) plugin.getConfig().getDouble("ui.generator-label-range", 0.12));
            float sc = (float) plugin.getConfig().getDouble("ui.generator-label-scale", 0.8);
            d.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(),
                    new org.joml.Vector3f(sc, sc, sc), new org.joml.Quaternionf()));
        });
    }

    /**
     * AscendingGens (Verdant Pulse): the player's Domain produces {@code cycles} extra production cycles at its next
     * generation slot, through the normal path (collector, auto-sell, drops, mutations). False without a Domain.
     */
    public boolean pulse(UUID player, int cycles) {
        Island island = islandOf(player);
        if (island == null || island.gens().isEmpty() || cycles <= 0) return false;
        island.genCarry = Math.min(island.genCarry + cycles, 40);     // bounded: never more than 40 banked cycles
        return true;
    }

    /** Updates a stack's hologram text now (public for AscendingGens mutations). */
    public void refreshHologram(GenStack s) {
        if (s.hologram != null && s.hologram.isValid()) s.hologram.text(hologramText(s));
        // otherwise the hologram task spawns it within 2 seconds
    }

    private void removeHologram(GenStack s) {
        if (s.hologram != null) s.hologram.remove();
        s.hologram = null;
        removeGenModel(s);
    }

    // =================================================================== AscendingGens 3D generators
    // Each stack shows its tier's 3D model (asset gen.tier.<level>) as an item display enclosing the block, and a
    // mutated stack its mutation's overlay (asset mutation.<key>.overlay). Not saved: rebuilt with the hologram.

    private void updateGenModel(World world, GenStack s) {
        com.ascendinggens.assets.Assets assets = com.ascendinggens.assets.Assets.get();
        boolean on = assets != null && plugin.models().packOn() && plugin.getConfig().getBoolean("resource-pack.generator-models", false);
        GenTier tier = settings.tier(s.tier());
        String id = "gen.tier." + tier.level();
        if (!on || !hasModel(assets, id)) { removeGenModel(s); return; }
        if (s.model == null || !s.model.isValid() || s.modelTier != tier.level()) {
            if (s.model != null) s.model.remove();
            s.model = spawnModel(world, s, assets.item(id));
            s.modelTier = tier.level();
        }
        String ov = s.mutationKey == null ? null : "mutation." + s.mutationKey + ".overlay";
        if (ov == null || !hasModel(assets, ov)) {
            if (s.overlay != null) s.overlay.remove();
            s.overlay = null;
            s.overlayKey = null;
        } else if (s.overlay == null || !s.overlay.isValid() || !ov.equals(s.overlayKey)) {
            if (s.overlay != null) s.overlay.remove();
            s.overlay = spawnModel(world, s, assets.item(ov));
            s.overlayKey = ov;
        }
    }

    private static boolean hasModel(com.ascendinggens.assets.Assets assets, String id) {
        var a = assets.catalog().item(id);
        return a != null && a.hasModel();
    }

    private org.bukkit.entity.ItemDisplay spawnModel(World world, GenStack s, org.bukkit.inventory.ItemStack item) {
        // anchored just above the block (an entity inside a solid block is lit at level 0, i.e. black) and moved
        // down onto the block by its transformation
        Location loc = new Location(world, s.x() + 0.5, s.y() + 1.02, s.z() + 0.5);
        return world.spawn(loc, org.bukkit.entity.ItemDisplay.class, d -> {
            d.setPersistent(false);
            d.setItemStack(item);
            d.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(0, -0.52f, 0),
                    new org.joml.Quaternionf(), new org.joml.Vector3f(1, 1, 1), new org.joml.Quaternionf()));
            d.setItemDisplayTransform(org.bukkit.entity.ItemDisplay.ItemDisplayTransform.NONE);
            d.setViewRange(0.6f);
            d.setBrightness(null);
        });
    }

    private void removeGenModel(GenStack s) {
        if (s.model != null) s.model.remove();
        if (s.overlay != null) s.overlay.remove();
        s.model = null;
        s.overlay = null;
        s.modelTier = -1;
        s.overlayKey = null;
    }

    private void removeHolograms(Island island) {
        for (GenStack s : island.gens()) removeHologram(s);
        if (island.collectorHologram != null) island.collectorHologram.remove();
        island.collectorHologram = null;
    }

    // =================================================================== world border

    public void updateBorder(Player player) {
        if (!settings.worldBorder) return;
        Island island = islandAt(player.getLocation());
        if (island == null) {
            if (player.getWorldBorder() != null) player.setWorldBorder(null);
            return;
        }
        int size = settings.plotSize();
        WorldBorder border = Bukkit.createWorldBorder();
        border.setCenter(island.x0 + size / 2.0, island.z0 + size / 2.0);
        border.setSize(size);
        border.setWarningDistance(0);
        player.setWorldBorder(border);
    }

    // =================================================================== saving / loading

    private File file(UUID owner) {
        return new File(folder, owner + ".yml");
    }

    /** Placed gen value (shown in /is info). */
    public double value(Island island) {
        double v = 0;
        for (GenStack s : island.gens()) {
            GenTier t = settings.tier(s.tier());
            if (t != null) v += t.price() * Math.max(0, s.amount());
        }
        return v;
    }

    /** Copies the island file to wipes/ (before a wipe deletes it). */
    public void backup(Island island) {
        save(island);
        File src = file(island.owner());
        File dir = new File(plugin.getDataFolder(), "wipes");
        io.execute(() -> {
            try {
                if (!dir.exists()) dir.mkdirs();
                if (src.exists()) Files.copy(src.toPath(), new File(dir, "island-" + island.owner() + "-" + System.currentTimeMillis() + ".yml").toPath());
            } catch (IOException e) {
                plugin.getLogger().warning("Could not back up domain " + src.getName() + ": " + e.getMessage());
            }
        });
    }

    public void loadAll() {
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("Could not create " + folder);
            return;
        }
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;
        for (File f : files) {
            try {
                Island island = read(YamlConfiguration.loadConfiguration(f));
                if (byWorld.containsKey(island.worldName)) {
                    plugin.getLogger().warning(f.getName() + " uses a world that is already taken - skipped.");
                    continue;
                }
                byOwner.put(island.owner(), island);
                byWorld.put(island.worldName, island);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Could not load domain " + f.getName(), e);
            }
        }
        // team members (a player is only ever in one team, and never in one while owning an island)
        for (Island island : new ArrayList<>(byOwner.values())) {
            for (UUID member : new ArrayList<>(island.members().keySet())) {
                if (byOwner.containsKey(member) || byMember.containsKey(member)) {
                    island.removeMember(member);
                    continue;
                }
                byMember.put(member, island);
            }
        }
        plugin.getLogger().info("Loaded " + byOwner.size() + " domains.");
    }

    private Island read(YamlConfiguration y) {
        UUID owner = UUID.fromString(y.getString("owner", ""));
        int index = y.getInt("index", -1);
        long created = y.getLong("created");
        Island island = new Island(owner, y.getString("owner-name", "?"), y.getString("name", "Island"), index, created);
        String world = y.getString("world");
        if (world == null || world.isBlank()) {
            // 14E: an island from the shared world. Same coordinates, in its own world; blocks are copied over at startup.
            island.worldName = newWorldName(owner, created);
            island.x0 = (index % settings.gridWidth) * settings.spacing();
            island.z0 = (index / settings.gridWidth) * settings.spacing();
            island.needsMove = true;
        } else {
            island.worldName = world;
            island.x0 = y.getInt("plot.x");
            island.z0 = y.getInt("plot.z");
            island.needsMove = y.getBoolean("needs-move", false);
        }
        island.scenery = y.getInt("scenery", 0);
        island.homeX = y.getDouble("home.x");
        island.homeY = y.getDouble("home.y");
        island.homeZ = y.getDouble("home.z");
        island.homeYaw = (float) y.getDouble("home.yaw");
        island.homePitch = (float) y.getDouble("home.pitch");
        island.collectorX = y.getInt("collector.x");
        island.collectorY = y.getInt("collector.y");
        island.collectorZ = y.getInt("collector.z");
        island.loadAutosell(y.getBoolean("collector.autosell", settings.autosellDefault));
        island.loadEarned(y.getDouble("collector.earned"));
        ConfigurationSection storage = y.getConfigurationSection("collector.storage");
        if (storage != null) {
            for (String key : storage.getKeys(false)) {
                island.loadStorage(Integer.parseInt(key), storage.getLong(key));
            }
        }
        for (String line : y.getStringList("generators")) {
            String[] p = line.split(",");
            if (p.length != 5) continue;
            island.addGen(new GenStack(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()),
                    Integer.parseInt(p[2].trim()), Integer.parseInt(p[3].trim()), Integer.parseInt(p[4].trim())));
        }
        ConfigurationSection members = y.getConfigurationSection("members");
        if (members != null) {
            for (String key : members.getKeys(false)) {
                try {
                    island.addMember(UUID.fromString(key), members.getString(key, "?"));
                } catch (IllegalArgumentException ignored) {
                    // bad uuid: skip
                }
            }
        }
        ConfigurationSection totals = y.getConfigurationSection("totals");
        if (totals == null) {
            // islands from before 14E: start the Money board from what the collector has sold
            island.addTotal(Currency.MONEY, Math.max(0, island.earned()));
        } else {
            for (String key : totals.getKeys(false)) {
                try {
                    island.addTotal(Currency.valueOf(key.toUpperCase(Locale.ROOT)), totals.getDouble(key));
                } catch (IllegalArgumentException ignored) {
                    // unknown currency
                }
            }
        }
        ConfigurationSection ups = y.getConfigurationSection("upgrades");
        if (ups != null) {
            for (String key : ups.getKeys(false)) {
                if (IslandUpgrades.byId(key) != null) island.upgrade(key, Math.max(0, Math.min(IslandUpgrades.LEVELS, ups.getInt(key))));
            }
        }
        island.clean();
        if (island.needsMove) island.markDirty();
        return island;
    }

    /** The island's save file contents, taken on the main thread (turned into text on the save thread, 28A). */
    private YamlConfiguration write(Island island) {
        YamlConfiguration y = new YamlConfiguration();
        y.set("owner", island.owner().toString());
        y.set("owner-name", island.ownerName());
        y.set("name", island.name());
        y.set("index", island.index());
        y.set("created", island.created());
        y.set("world", island.worldName);
        y.set("plot.x", island.x0);
        y.set("plot.z", island.z0);
        if (island.needsMove) y.set("needs-move", true);
        if (island.scenery > 0) y.set("scenery", island.scenery);
        y.set("home.x", island.homeX);
        y.set("home.y", island.homeY);
        y.set("home.z", island.homeZ);
        y.set("home.yaw", island.homeYaw);
        y.set("home.pitch", island.homePitch);
        y.set("collector.x", island.collectorX);
        y.set("collector.y", island.collectorY);
        y.set("collector.z", island.collectorZ);
        y.set("collector.autosell", island.autosell());
        y.set("collector.earned", island.earned());
        for (Map.Entry<Integer, Long> e : island.storage().entrySet()) {
            y.set("collector.storage." + e.getKey(), e.getValue());
        }
        List<String> gens = new ArrayList<>();
        for (GenStack s : island.gens()) {
            gens.add(s.x() + "," + s.y() + "," + s.z() + "," + s.tier() + "," + s.amount());
        }
        y.set("generators", gens);
        for (Map.Entry<UUID, String> e : island.members().entrySet()) y.set("members." + e.getKey(), e.getValue());
        for (Map.Entry<Currency, Double> e : island.totals().entrySet()) y.set("totals." + e.getKey().name().toLowerCase(Locale.ROOT), e.getValue());
        for (Map.Entry<String, Integer> e : island.upgrades().entrySet()) y.set("upgrades." + e.getKey(), e.getValue());
        return y;
    }

    /** Saves in the background. The snapshot is taken now, on the main thread. */
    public void save(Island island) {
        YamlConfiguration snapshot = write(island);
        island.clean();
        File file = file(island.owner());
        // 28A: the YAML text is made on the save thread (the snapshot isn't touched again on the main thread)
        io.execute(() -> writeFile(file, snapshot.saveToString()));
    }

    /** 28A: dirty islands are saved a few per tick, not all in the same tick. */
    private void saveDirty() {
        List<Island> dirty = new ArrayList<>();
        for (Island island : byOwner.values()) if (island.dirty()) dirty.add(island);
        for (int i = 0; i < dirty.size(); i++) {
            Island island = dirty.get(i);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (island.dirty() && byOwner.get(island.owner()) == island) save(island);
            }, 1L + i / SAVES_PER_TICK);
        }
    }

    private static final int SAVES_PER_TICK = 5;

    private void writeFile(File file, String contents) {
        try {
            Files.createDirectories(file.getParentFile().toPath());
            File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
            Files.writeString(tmp.toPath(), contents, StandardCharsets.UTF_8);
            Files.move(tmp.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save " + file.getName(), e);
        }
    }

    public void shutdown() {
        stopTasks();
        for (Island island : byOwner.values()) {
            removeHolograms(island);
            if (island.dirty()) save(island);
        }
        io.shutdown();
        try {
            if (!io.awaitTermination(10, TimeUnit.SECONDS)) plugin.getLogger().warning("Domain saving timed out!");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
