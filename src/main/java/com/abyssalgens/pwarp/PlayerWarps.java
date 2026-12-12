package com.abyssalgens.pwarp;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.island.Island;
import com.abyssalgens.island.IslandManager;
import com.abyssalgens.store.RankPerks;
import com.abyssalgens.util.Teleports;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Public player warps (/pwarp). Anyone can visit them; a player sets them only on an island they belong to
 * (never in spawn, the Mine, the Farm or the Lake). How many each player may have comes from their rank's
 * store.yml perks.player-warps (or a LuckPerms node abyssalgens.pwarps.&lt;n&gt;). Visitors can look around but
 * not build, open chests or use gens (the island protection already blocks everyone outside the team).
 * Saved in plugins/AscendingGens/pwarps.yml.
 */
public final class PlayerWarps {

    public static final Pattern NAME = Pattern.compile("[a-z0-9_-]{3,16}");
    public static final Set<String> RESERVED = Set.of("set", "create", "delete", "del", "remove", "list", "menu", "help",
            "mine", "farm", "lake", "spawn", "warp", "warps", "admin", "staff");
    /** How long a visitor may enter an island world after clicking a warp (the teleport waits for the chunk). */
    private static final long PASS_MS = 15_000;

    /** One warp. visits = visitors from outside the island team. */
    public static final class Warp {
        final String id;
        final String name;
        final UUID owner;
        String ownerName;
        final UUID island;
        final String world;
        final double x, y, z;
        final float yaw, pitch;
        final long created;
        int visits;

        Warp(String name, UUID owner, String ownerName, UUID island, String world, double x, double y, double z,
             float yaw, float pitch, long created, int visits) {
            this.id = name.toLowerCase(Locale.ROOT);
            this.name = name;
            this.owner = owner;
            this.ownerName = ownerName;
            this.island = island;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
            this.created = created;
            this.visits = visits;
        }

        public String id() { return id; }
        public String name() { return name; }
        public UUID owner() { return owner; }
        public String ownerName() { return ownerName; }
        public UUID island() { return island; }
        public long created() { return created; }
        public int visits() { return visits; }
    }

    private record Pass(String world, long until) {}

    private final AbyssalGens plugin;
    private final File file;
    private final Map<String, Warp> warps = new LinkedHashMap<>();
    /** The owner's warp limit the last time they were online (so an offline owner's extra warps stay hidden). */
    private final Map<UUID, Integer> limits = new HashMap<>();
    private final Map<UUID, Pass> passes = new ConcurrentHashMap<>();
    /** visitor + warp -> last counted visit (a visit counts once per 10 minutes per visitor). */
    private final Map<String, Long> counted = new HashMap<>();

    public PlayerWarps(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "pwarps.yml");
        load();
        Bukkit.getScheduler().runTaskTimer(plugin, this::refreshLimits, 200L, 1200L);
    }

    // ------------------------------------------------------------------ saving

    private void load() {
        warps.clear();
        limits.clear();
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection s = y.getConfigurationSection("warps");
        if (s != null) {
            for (String key : s.getKeys(false)) {
                ConfigurationSection w = s.getConfigurationSection(key);
                if (w == null) continue;
                try {
                    Warp warp = new Warp(w.getString("name", key), UUID.fromString(w.getString("owner", "")),
                            w.getString("owner-name", "?"), UUID.fromString(w.getString("island", "")), w.getString("world", ""),
                            w.getDouble("x"), w.getDouble("y"), w.getDouble("z"), (float) w.getDouble("yaw"),
                            (float) w.getDouble("pitch"), w.getLong("created"), w.getInt("visits"));
                    warps.put(warp.id, warp);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("pwarps.yml: skipped the broken warp '" + key + "'.");
                }
            }
        }
        ConfigurationSection l = y.getConfigurationSection("limits");
        if (l != null) {
            for (String key : l.getKeys(false)) {
                try {
                    limits.put(UUID.fromString(key), l.getInt(key));
                } catch (IllegalArgumentException ignored) { }
            }
        }
    }

    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Warp w : warps.values()) {
            String p = "warps." + w.id + ".";
            y.set(p + "name", w.name);
            y.set(p + "owner", w.owner.toString());
            y.set(p + "owner-name", w.ownerName);
            y.set(p + "island", w.island.toString());
            y.set(p + "world", w.world);
            y.set(p + "x", w.x);
            y.set(p + "y", w.y);
            y.set(p + "z", w.z);
            y.set(p + "yaw", (double) w.yaw);
            y.set(p + "pitch", (double) w.pitch);
            y.set(p + "created", w.created);
            y.set(p + "visits", w.visits);
        }
        for (Map.Entry<UUID, Integer> e : limits.entrySet()) y.set("limits." + e.getKey(), e.getValue());
        try {
            y.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Couldn't save pwarps.yml: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ limits

    /** How many warps this player may have (their rank's player-warps, or abyssalgens.pwarps.&lt;n&gt;). */
    public int limit(Player p) {
        PlayerData data = plugin.data().get(p.getUniqueId());
        return plugin.store().perks().amount(data, RankPerks.Amount.PLAYER_WARPS);
    }

    /** Remembers each online owner's limit, so warps past it are hidden while they're offline too. */
    private void refreshLimits() {
        boolean changed = false;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (owned(p.getUniqueId()).isEmpty()) continue;
            int n = limit(p);
            Integer before = limits.put(p.getUniqueId(), n);
            if (before == null || before != n) changed = true;
            for (Warp w : owned(p.getUniqueId())) {
                if (!p.getName().equals(w.ownerName)) {
                    w.ownerName = p.getName();
                    changed = true;
                }
            }
        }
        if (changed) save();
    }

    private int knownLimit(UUID owner) {
        Player p = Bukkit.getPlayer(owner);
        if (p != null) return limit(p);
        return limits.getOrDefault(owner, 0);
    }

    // ------------------------------------------------------------------ reading

    public Warp get(String name) {
        return name == null ? null : warps.get(name.toLowerCase(Locale.ROOT));
    }

    /** This player's warps, oldest first. */
    public List<Warp> owned(UUID owner) {
        List<Warp> out = new ArrayList<>();
        for (Warp w : warps.values()) if (w.owner.equals(owner)) out.add(w);
        out.sort(Comparator.comparingLong(w -> w.created));
        return out;
    }

    /** False for a warp past the owner's current limit (their rank ran out): hidden until they have room again. */
    public boolean active(Warp w) {
        List<Warp> mine = owned(w.owner);
        int index = mine.indexOf(w);
        return index >= 0 && index < knownLimit(w.owner);
    }

    /** The island a warp stands on, or null if the warp no longer works (island gone or moved, setter left the team). */
    public Island islandOf(Warp w) {
        IslandManager islands = plugin.islands();
        if (islands == null) return null;
        Island island = islands.island(w.island);
        if (island == null || !w.world.equals(island.worldName()) || !island.isMember(w.owner)) return null;
        return island;
    }

    /** Every warp that works and is active, most visited first. Broken warps are removed on the way. */
    public List<Warp> listed() {
        cleanUp();
        List<Warp> out = new ArrayList<>();
        for (Warp w : warps.values()) if (active(w)) out.add(w);
        out.sort(Comparator.comparingInt((Warp w) -> w.visits).reversed().thenComparing(w -> w.id));
        return out;
    }

    /** Removes warps whose island is gone, moved to another world, or that the setter no longer belongs to. */
    public int cleanUp() {
        if (plugin.islands() == null) return 0;
        int removed = 0;
        for (var it = warps.values().iterator(); it.hasNext(); ) {
            if (islandOf(it.next()) == null) {
                it.remove();
                removed++;
            }
        }
        if (removed > 0) save();
        return removed;
    }

    public int count() { return warps.size(); }

    // ------------------------------------------------------------------ changing

    /** Why this can't be a warp name, or null. */
    public String nameProblem(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (!NAME.matcher(lower).matches()) return "Warp names are 3-16 letters, numbers, _ or -.";
        if (RESERVED.contains(lower)) return "That name is taken by a command. Pick another.";
        if (warps.containsKey(lower)) return "There's already a warp called " + lower + ".";
        return null;
    }

    /** Sets a warp where the player stands. Returns an error line, or null when it was made. */
    public String set(Player p, String name) {
        IslandManager islands = plugin.islands();
        Island island = islands == null ? null : islands.islandAt(p.getLocation());
        if (island == null || !island.isMember(p.getUniqueId())) {
            return "You can only set a player warp on your own domain. <gray>(Not in spawn, the Mine, the Farm or the Lake.)";
        }
        if (islands.isBusy(island)) return "Your domain is busy right now. Try again in a moment.";
        int limit = limit(p);
        if (limit <= 0) return "Player warps are a rank perk. <gray>See <white>/store<gray>.";
        List<Warp> mine = owned(p.getUniqueId());
        if (mine.size() >= limit) {
            return "You have " + mine.size() + "/" + limit + " player warps. <gray>Delete one with <white>/pwarp delete <name><gray>"
                    + " or get a higher rank <dark_gray>(/store)<gray>.";
        }
        String problem = nameProblem(name);
        if (problem != null) return problem;
        Location l = p.getLocation();
        Block feet = l.getBlock();
        if (!safe(feet)) return "Stand on solid ground (not in water or lava) to set a warp.";
        Warp w = new Warp(name, p.getUniqueId(), p.getName(), island.owner(), island.worldName(), l.getX(), l.getY(), l.getZ(),
                l.getYaw(), l.getPitch(), System.currentTimeMillis(), 0);
        warps.put(w.id, w);
        limits.put(p.getUniqueId(), limit);
        save();
        return null;
    }

    /** May this sender delete this warp? Its owner, the island's owner, and admins. */
    public boolean canDelete(org.bukkit.command.CommandSender sender, Warp w) {
        if (plugin.store().isAdmin(sender)) return true;
        if (!(sender instanceof Player p)) return false;
        return w.owner.equals(p.getUniqueId()) || w.island.equals(p.getUniqueId());
    }

    public void delete(Warp w) {
        warps.remove(w.id);
        save();
    }

    // ------------------------------------------------------------------ visiting

    private static final Set<Material> HARMFUL = Set.of(Material.FIRE, Material.SOUL_FIRE, Material.SWEET_BERRY_BUSH,
            Material.POWDER_SNOW, Material.COBWEB, Material.END_PORTAL, Material.NETHER_PORTAL, Material.MAGMA_BLOCK,
            Material.CACTUS, Material.CAMPFIRE, Material.SOUL_CAMPFIRE, Material.WITHER_ROSE, Material.POINTED_DRIPSTONE);

    /**
     * Something to stand on, room for the head, no liquid or harmful blocks. The feet block may be a slab, carpet
     * or path (standing on it), but not a full block (someone built over the warp).
     */
    static boolean safe(Block feet) {
        Block head = feet.getRelative(0, 1, 0), below = feet.getRelative(0, -1, 0);
        if (feet.isLiquid() || head.isLiquid() || !head.isPassable() || feet.getType().isOccluding()) return false;
        if (HARMFUL.contains(feet.getType()) || HARMFUL.contains(head.getType()) || HARMFUL.contains(below.getType())) return false;
        return below.getType().isSolid() || !feet.isPassable();
    }

    /** Sends the player to the warp. Returns an error line, or null when they're on their way. */
    public String visit(Player p, Warp w) {
        if (!active(w)) return "That warp is switched off (its owner's rank ran out).";
        Island island = islandOf(w);
        if (island == null) {
            delete(w);
            return "That warp doesn't exist any more.";
        }
        IslandManager islands = plugin.islands();
        Location home = islands.home(island); // loads the world and keeps it loaded for a moment
        if (home == null) return "That domain is busy right now. Try again in a moment.";
        World world = home.getWorld();
        Location to = new Location(world, w.x, w.y, w.z, w.yaw, w.pitch);
        if (islands.islandAt(to) != island) {
            delete(w);
            return "That warp doesn't exist any more.";
        }
        if (!safe(to.getBlock())) return "That warp isn't safe right now (something is in the way). Tell " + w.ownerName + ".";
        boolean member = island.isMember(p.getUniqueId());
        if (!member) {
            passes.put(p.getUniqueId(), new Pass(world.getName(), System.currentTimeMillis() + PASS_MS));
            String key = p.getUniqueId() + "|" + w.id;
            long now = System.currentTimeMillis();
            Long last = counted.get(key);
            if (last == null || now - last > 600_000) {
                counted.put(key, now);
                w.visits++;
                save();
            }
        }
        p.setFallDistance(0);
        Teleports.send(plugin, p, to);
        p.playSound(p.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.5f, 1.2f);
        Text.send(plugin, p, "<gray>Warping to <#5EE6B0><warp><gray> on <white><domain><gray>'s domain"
                        + (member ? "." : ". <dark_gray>(Visitors can look around but not build.)"),
                Text.ph("warp", w.name), Text.ph("island", island.ownerName()));
        return null;
    }

    /** IslandListener: a player who just used a public warp into this island world may enter it. */
    public boolean hasPass(Player p, World world) {
        Pass pass = passes.get(p.getUniqueId());
        if (pass == null) return false;
        if (System.currentTimeMillis() > pass.until()) {
            passes.remove(p.getUniqueId());
            return false;
        }
        return pass.world().equals(world.getName());
    }
}
