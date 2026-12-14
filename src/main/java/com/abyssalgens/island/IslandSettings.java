package com.abyssalgens.island;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Everything from islands.yml and generators.yml. Public fields, reloaded with /abyss reload. */
public final class IslandSettings {

    private final AbyssalGens plugin;
    private final ConfigFile islandsFile;
    private final ConfigFile gensFile;

    // islands.yml
    /** The old shared islands world (14E: only read to move old islands out of it). */
    public String world;
    /** 14E: each island's world is called prefix + owner id + creation time. */
    public String worldPrefix;
    public int teamMax, unloadSeconds;
    public int chunks, spacingChunks, gridWidth, height, buildHeight;
    public List<Material> layers = List.of();
    public Material rim, corners, collectorBlock;
    public boolean worldBorder, autosellDefault;
    /** Lay the sanctuary scenery around each Domain plot (outside the plot only). */
    public boolean scenery;
    public String collectorHologram;
    public int nameMin, nameMax;

    // generators.yml
    public int intervalSeconds;
    public boolean offlineGeneration, slotsByGenerators, prestigeBoost, holograms, prestigeLocks;
    public int maxStack, autoStackRadius;
    public double sellMultiplier;
    public Particle particle;
    public String hologram;
    public boolean dropNames;
    /** Phase 21: gens drop real items for the team to pick up (false = straight into the Collector, like 15E). */
    public boolean realDrops;
    public int perPage;
    public List<String> pageNames = List.of();
    private List<GenTier> tiers = List.of();

    public int pages() { return Math.max(1, (tiers.size() + perPage - 1) / perPage); }

    public String pageName(int page) {
        return page < pageNames.size() ? pageNames.get(page) : "Page " + (page + 1);
    }

    /** Economy overhaul: Generator Overclock (generators.yml overclock). */
    private final GenOverclock overclock;
    public GenOverclock overclock() { return overclock; }

    public IslandSettings(AbyssalGens plugin) {
        this.plugin = plugin;
        this.islandsFile = new ConfigFile(plugin, "islands.yml");
        this.gensFile = new ConfigFile(plugin, "generators.yml");
        this.overclock = new GenOverclock(plugin);
    }

    public void load() {
        YamlConfiguration y = islandsFile.load();
        world = y.getString("world", "islands");
        worldPrefix = y.getString("world-prefix", "island_");
        if (worldPrefix == null || !worldPrefix.matches("[a-z0-9_\\-]+")) worldPrefix = "island_";
        teamMax = Math.max(1, y.getInt("team.max-size", 3));
        unloadSeconds = Math.max(30, y.getInt("unload-after-seconds", 120));
        chunks = Math.max(1, y.getInt("plot.chunks", 5));
        spacingChunks = Math.max(chunks + 1, y.getInt("plot.spacing-chunks", 10));
        gridWidth = Math.max(1, y.getInt("plot.grid-width", 100));
        height = y.getInt("plot.height", 100);
        buildHeight = Math.max(1, y.getInt("plot.build-height", 64));
        List<Material> parsedLayers = new ArrayList<>();
        for (String s : y.getStringList("plot.layers")) {
            Material m = block(s, null);
            if (m != null) parsedLayers.add(m);
        }
        if (parsedLayers.isEmpty()) parsedLayers.add(Material.GRASS_BLOCK);
        layers = List.copyOf(parsedLayers);
        rim = block(y.getString("plot.rim"), layers.get(0));
        corners = block(y.getString("plot.corners"), rim);
        worldBorder = y.getBoolean("plot.world-border", true);
        scenery = y.getBoolean("plot.scenery", true);
        if ("CONDUIT".equalsIgnoreCase(y.getString("collector.block"))) {
            // Phase 4B: the collector is a hopper that drops have to fall into.
            y.set("collector.block", "HOPPER");
            islandsFile.save();
        }
        collectorBlock = block(y.getString("collector.block"), Material.HOPPER);
        autosellDefault = y.getBoolean("collector.autosell-default", true);
        collectorHologram = y.getString("collector.hologram", "<aqua>Infinite Collector");
        nameMin = y.getInt("names.min-length", 3);
        nameMax = y.getInt("names.max-length", 24);

        YamlConfiguration g = gensFile.loadVersioned();
        dropNames = g.getBoolean("settings.drop-names", true);
        realDrops = g.getBoolean("settings.real-drops", true);
        perPage = Math.max(1, Math.min(21, g.getInt("settings.per-page", 15)));
        pageNames = g.getStringList("settings.pages");
        intervalSeconds = Math.max(1, g.getInt("settings.interval-seconds", 5));
        offlineGeneration = g.getBoolean("settings.offline-generation", false);
        slotsByGenerators = !"STACKS".equalsIgnoreCase(g.getString("settings.slots-count", "GENERATORS"));
        // 14A (once): a generator stack holds at most 512
        if (g.getInt("patch", 0) < 1) {
            if (g.getInt("settings.max-stack", 0) <= 0) g.set("settings.max-stack", 512);
            g.set("patch", 1);
            gensFile.save();
            plugin.getLogger().info("generators.yml: generator stacks now hold at most 512.");
        }
        maxStack = Math.max(0, g.getInt("settings.max-stack", 512));
        autoStackRadius = Math.max(0, g.getInt("settings.auto-stack-radius", 0));
        prestigeBoost = g.getBoolean("settings.prestige-boost", true);
        // Phase 7A: every generator can be bought at any prestige (set true to bring the prestige locks back)
        prestigeLocks = g.getBoolean("settings.prestige-locks", false);
        sellMultiplier = g.getDouble("settings.sell-multiplier", 1.0);
        particle = particle(g.getString("settings.particle", "NONE"));
        holograms = g.getBoolean("settings.holograms", true);
        hologram = g.getString("settings.hologram", "<aqua>x<amount> <white><name>");
        // 15D: upgrading a generator to the next tier costs this many times more (buying is unchanged)
        upgradeCostMultiplier = Math.max(0, g.getDouble("settings.upgrade-cost-multiplier", 2.5));
        // Phase 31: every tier costs more on top of its listed price: x1, x1.2, x1.5, x1.9, x2.4 ... (each step is
        // price-scale-step bigger than the one before, so higher gens scale up faster). 0 = the listed prices.
        priceScaleStep = Math.max(0, g.getDouble("settings.price-scale-step", 0.1));
        // Every drop sells for its listed value x this (0.02 = 50x less). Missing from older files = 0.02.
        // (The 5x build used the key value-scale: 0.2; it's ignored now so files that got it still drop to 0.02.)
        valueScale = Math.max(0, g.getDouble("settings.drop-value-scale", 0.02));
        loadTiers(g.getMapList("tiers"));
        overclock.load(g.getConfigurationSection("overclock")); // economy overhaul
    }

    private double upgradeCostMultiplier = 2.5;
    private double priceScaleStep = 0.1;
    private double valueScale = 0.02;

    /** Phase 31: the extra price factor for the tier at this 0-based index (0.1: 1, 1.2, 1.5, 1.9, 2.4 ...). */
    public double priceScale(int index) {
        return 1 + priceScaleStep * (index * (index + 1) / 2.0 + index);
    }

    private void loadTiers(List<Map<?, ?>> raw) {
        // Never skip a tier (that would renumber every tier after it): bad blocks fall back to stone.
        List<Map<?, ?>> valid = new ArrayList<>(raw);
        for (Map<?, ?> m : raw) {
            if (block(str(m, "block"), null) == null) {
                plugin.getLogger().warning("generators.yml: '" + m.get("block") + "' is not a placeable block - using STONE.");
            }
        }
        List<GenTier> list = new ArrayList<>();
        for (int i = 0; i < valid.size(); i++) {
            Map<?, ?> m = valid.get(i);
            Material block = block(str(m, "block"), Material.STONE);
            Material drop = Material.matchMaterial(str(m, "drop"));
            if (drop == null || !drop.isItem()) drop = block;
            double price = num(m, "price", 0) * priceScale(i);
            double upgrade = -1;
            if (i + 1 < valid.size()) {
                upgrade = m.containsKey("upgrade") ? num(m, "upgrade", 0) * priceScale(i)
                        : Math.max(0, num(valid.get(i + 1), "price", 0) * priceScale(i + 1) - price);
                upgrade *= upgradeCostMultiplier;
            }
            list.add(new GenTier(i + 1, str(m, "name"), block, drop, pretty(drop),
                    num(m, "value", 1) * valueScale, price, upgrade, prestigeLocks ? (int) num(m, "prestige", 0) : 0));
        }
        if (list.isEmpty()) {
            list.add(new GenTier(1, "Sandstone Generator", Material.SANDSTONE, Material.SAND, "Sand", valueScale, 250, -1, 0));
        }
        tiers = List.copyOf(list);
    }

    public List<GenTier> tiers() { return tiers; }

    /** Tier by level (1-based), clamped into range so a shortened yml never breaks old islands. */
    public GenTier tier(int level) {
        return tiers.get(Math.max(1, Math.min(level, tiers.size())) - 1);
    }

    public int maxTier() { return tiers.size(); }

    public int plotSize() { return chunks * 16; }
    public int spacing() { return spacingChunks * 16; }
    public int minY() { return height - layers.size() + 1; }
    public int maxY() { return height + buildHeight; }

    // ---- parsing helpers ----

    private static String str(Map<?, ?> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : String.valueOf(v);
    }

    private static double num(Map<?, ?> m, String key, double def) {
        Object v = m.get(key);
        if (v instanceof Number n) return n.doubleValue();
        try {
            return v == null ? def : Double.parseDouble(String.valueOf(v));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static Material block(String name, Material def) {
        if (name == null) return def;
        Material m = Material.matchMaterial(name);
        return m != null && m.isBlock() && !m.isAir() ? m : def;
    }

    private Particle particle(String name) {
        if (name == null || name.equalsIgnoreCase("NONE")) return null;
        Particle p = Registry.PARTICLE_TYPE.get(NamespacedKey.minecraft(name.toLowerCase(Locale.ROOT)));
        if (p == null || p.getDataType() != Void.class) {
            plugin.getLogger().warning("generators.yml: particle '" + name + "' can't be used - particles disabled.");
            return null;
        }
        return p;
    }

    private static String pretty(Material m) {
        String[] words = m.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }
}
