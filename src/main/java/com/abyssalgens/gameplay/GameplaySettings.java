package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Everything from gameplay.yml. */
public final class GameplaySettings {

    public static final List<String> AREAS = List.of("mine", "farm", "pond");
    /** "No cap" for prestige (kept well below Integer.MAX_VALUE so p + n never overflows). */
    public static final int UNLIMITED = 1_000_000_000;

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private final Map<String, Region> regions = new HashMap<>();

    public String world;
    public Material placeholder;
    public long mineRegenTicks;
    public int maxLayerBlocks;
    public long farmRegrowTicks;
    public int fishMinWait;
    public int fishMaxWait;
    public double maxLure;
    public boolean autoSwitch;
    public boolean actionbar;
    public boolean procMessages;

    public Material farmPlaceholder;
    public Material mineBase;
    public Material farmBase;

    public double prestigeCostCrops, prestigeMoneyStart, prestigeMoneyScale, prestigeMoneyPower,
            prestigeTokenStart, prestigeTokenScale, prestigeTokenPower;
    public int maxPrestige;
    /** 14A: ore/crop rewards x this; XP per level grows inside a prestige and gets harder at high prestige. */
    public double selectorScale, levelGrowth, xpHardnessScale, xpHardnessPower;
    /** 29A: XP per prestige uses hardness ^ xp-curve (0.5 = grows half as steeply as money/token costs). */
    public double xpCurve;
    public double prestigeMultiplier;
    /** 16A: each prestige costs ~growth x the last one at first, easing off (see Leveling.hardness). */
    public double hardnessGrowth, hardnessEase, tokenCostBlocks;
    /** 16A: Credit enchant procs pay a random amount in this range. */
    public int creditProcMin, creditProcMax;
    public double prestigeCreditReward;
    public int prestigeCreditEvery;
    public int fishIntervalTicks;
    public boolean eventsEnabled;
    public double eventEveryMin, eventEveryMax, eventMinutes;
    /** multiplier -> weight (x2 most common). */
    public final java.util.TreeMap<Double, Double> eventWeights = new java.util.TreeMap<>();
    public boolean hotspotEnabled;
    public double hotspotRadius, hotspotPearls;
    public int hotspotMoveSeconds;
    public double hotspotEveryMinutes, hotspotDurationMinutes;
    public boolean catchPopup;
    public double shardsPerCrop, shardsTierGrowth, enchantXpScale;
    public int prestigeSlotEvery;
    public int prestigePoints;
    public int prestigePointsEvery;
    public int prestigeSlotReward;
    public int firstLevel;
    public int levelStep;
    public boolean autoPrestigeDefault;
    /** Economy overhaul: prestige costs (gameplay.yml prestige.curve), slot curve and active-only mechanics. */
    public com.abyssalgens.economy.PrestigeCurve curve;
    public com.abyssalgens.economy.GenEconomy.SlotMode slotMode = com.abyssalgens.economy.GenEconomy.SlotMode.POWER;
    public double slotA = 2, slotB = 0.55;
    public boolean activeOnlyMomentum = true, activeOnlyCharge = true;
    public boolean progressBar;
    public boolean vanillaXpBar;

    public GameplaySettings(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "gameplay.yml");
    }

    public void load() {
        YamlConfiguration y = file.loadVersioned();
        world = y.getString("world", "spawn");
        regions.clear();
        for (String area : AREAS) {
            List<Integer> min = y.getIntegerList("regions." + area + ".min");
            List<Integer> max = y.getIntegerList("regions." + area + ".max");
            if (min.size() == 3 && max.size() == 3) {
                regions.put(area, Region.of(world, min.get(0), min.get(1), min.get(2), max.get(0), max.get(1), max.get(2)));
            } else {
                plugin.getLogger().warning("gameplay.yml: region '" + area + "' needs min: [x, y, z] and max: [x, y, z]");
            }
        }
        // Phase 10A (once): a mined block turns into bedrock for 1 second, then back into the ore;
        // a harvested crop shows an empty spot (never the grass underneath) until it regrows.
        if (y.getInt("patch", 0) < 1) {
            y.set("mine.placeholder", "BEDROCK");
            y.set("mine.regen-seconds", 1);
            String fp = y.getString("farm.placeholder", "AIR");
            if (fp == null || fp.toUpperCase(java.util.Locale.ROOT).contains("GRASS")) y.set("farm.placeholder", "AIR");
            y.set("patch", 1);
            file.save();
            plugin.getLogger().info("gameplay.yml: mined blocks now show bedrock for 1 second.");
        }
        Material ph = Material.matchMaterial(y.getString("mine.placeholder", "BEDROCK"));
        placeholder = ph != null && ph.isBlock() ? ph : Material.BEDROCK;
        mineRegenTicks = Math.max(1, Math.round(y.getDouble("mine.regen-seconds", 1) * 20));
        maxLayerBlocks = y.getInt("mine.max-layer-blocks", 3000);
        mineBase = block(y.getString("mine.base-block"), Material.STONE);
        farmRegrowTicks = Math.max(1, Math.round(y.getDouble("farm.regrow-seconds", 1) * 20));
        // (once) the farm shows real crops again: the real block is a walk-through plant (short grass) and a harvested
        // spot is empty. Undoes the 2026-12-11 full-block farm (PACKED_MUD / COARSE_DIRT).
        if (!y.getBoolean("patches.crop-farm", false)) {
            if ("PACKED_MUD".equalsIgnoreCase(y.getString("farm.base-block", ""))) y.set("farm.base-block", "SHORT_GRASS");
            if ("COARSE_DIRT".equalsIgnoreCase(y.getString("farm.placeholder", ""))) y.set("farm.placeholder", "AIR");
            y.set("patches.crop-farm", true);
            file.save();
            plugin.getLogger().info("gameplay.yml: the farm shows real crops again (base-block SHORT_GRASS, placeholder AIR).");
        }
        farmPlaceholder = block(y.getString("farm.placeholder"), Material.AIR);
        farmBase = block(y.getString("farm.base-block"), Material.SHORT_GRASS);        fishMinWait = Math.max(1, y.getInt("fishing.min-wait-ticks", 100));
        fishMaxWait = Math.max(fishMinWait, y.getInt("fishing.max-wait-ticks", 300));
        maxLure = Math.min(95, y.getDouble("fishing.max-lure-percent", 85));
        // Phase 7C: auto fishing, fishing events and the hotspot (defaults if the keys are missing)
        fishIntervalTicks = Math.max(10, y.getInt("fishing.auto-interval-ticks", 80));
        eventsEnabled = y.getBoolean("fishing.events.enabled", true);
        eventEveryMin = Math.max(1, y.getDouble("fishing.events.every-minutes-min", 20));
        eventEveryMax = Math.max(eventEveryMin, y.getDouble("fishing.events.every-minutes-max", 40));
        eventMinutes = Math.max(0.5, y.getDouble("fishing.events.duration-minutes", 5));
        eventWeights.clear();
        var weights = y.getConfigurationSection("fishing.events.chances");
        if (weights != null) {
            for (String key : weights.getKeys(false)) {
                try {
                    double w = weights.getDouble(key);
                    if (w > 0) eventWeights.put(Double.parseDouble(key.replace("x", "")), w);
                } catch (NumberFormatException ignored) { }
            }
        }
        if (eventWeights.isEmpty()) {
            eventWeights.put(2.0, 50.0);
            eventWeights.put(4.0, 30.0);
            eventWeights.put(6.0, 15.0);
            eventWeights.put(10.0, 5.0);
        }
        hotspotEnabled = y.getBoolean("fishing.hotspot.enabled", true);
        hotspotRadius = Math.max(1, y.getDouble("fishing.hotspot.radius", 12));
        hotspotMoveSeconds = Math.max(10, y.getInt("fishing.hotspot.move-seconds", 120));
        hotspotPearls = Math.max(1, y.getDouble("fishing.hotspot.pearl-multiplier", 3));
        // Phase 8C: the hotspot only runs for a while (every 30 min for 10 min), and catches pop a fish up
        hotspotEveryMinutes = Math.max(1, y.getDouble("fishing.hotspot.every-minutes", 45));
        hotspotDurationMinutes = Math.max(0.5, Math.min(hotspotEveryMinutes, y.getDouble("fishing.hotspot.duration-minutes", 10)));
        catchPopup = y.getBoolean("fishing.catch-popup", true);
        // Phase 9A: Shards per harvested crop (x tier-growth for every crop tier above Wheat)
        shardsPerCrop = Math.max(0, y.getDouble("shards.per-crop", 1));
        shardsTierGrowth = Math.max(1, y.getDouble("shards.tier-growth", 1.15));
        // 15A: XP from enchant procs x this (0.1 = 90% less)
        enchantXpScale = Math.max(0, y.getDouble("enchant-xp-scale", 0.1));
        autoSwitch = y.getBoolean("auto-switch", true);
        actionbar = y.getBoolean("reward-actionbar", true);
        procMessages = y.getBoolean("proc-messages", true);

        prestigeCostCrops = y.getDouble("prestige.cost-in-crops", 250);
        // Phase 12A/13: every prestige also costs Money and a little Tokens, on a slow curve
        prestigeMoneyStart = Math.max(0, y.getDouble("prestige.cost.money-start", 3.5));
        prestigeMoneyScale = Math.max(0.01, y.getDouble("prestige.cost.money-scale", 10));
        prestigeMoneyPower = Math.max(0, y.getDouble("prestige.cost.money-power", 3.5));
        prestigeTokenStart = Math.max(0, y.getDouble("prestige.cost.token-start", 2));
        prestigeTokenScale = Math.max(0.01, y.getDouble("prestige.cost.token-scale", 10));
        prestigeTokenPower = Math.max(0, y.getDouble("prestige.cost.token-power", 3));
        // 14A (once): prestige has no cap any more (old files said max: 100000)
        if (y.getInt("patch", 0) < 2) {
            y.set("prestige.max", 0);
            y.set("patch", 2);
            file.save();
            plugin.getLogger().info("gameplay.yml: prestige is now unlimited (prestige.max: 0).");
        }
        if (y.getInt("patch", 0) < 3) {
            y.set("prestige.multiplier-percent", 2.5);
            y.set("patch", 3);
            file.save();
            plugin.getLogger().info("gameplay.yml: each prestige now gives +2.5% (x1.025) instead of +10%.");
        }
        if (y.getInt("patch", 0) < 4) {
            y.set("prestige.multiplier-percent", 1.0);
            y.set("patch", 4);
            file.save();
            plugin.getLogger().info("gameplay.yml: each prestige now gives +1% (x1.01) instead of +2.5%.");
        }
        // (once) the Pearl Hotspot comes every 45 minutes and its ring is 4x bigger (radius 3 -> 12)
        if (y.getInt("patch", 0) < 5) {
            hotspotRadius = Math.max(1, y.getDouble("fishing.hotspot.radius", 3)) * 4;
            hotspotEveryMinutes = 45;
            hotspotDurationMinutes = Math.max(0.5, Math.min(hotspotEveryMinutes, hotspotDurationMinutes));
            y.set("fishing.hotspot.every-minutes", 45);
            y.set("fishing.hotspot.radius", hotspotRadius);
            y.set("patch", 5);
            file.save();
            plugin.getLogger().info("gameplay.yml: the Pearl Hotspot now comes every 45 minutes with a 4x bigger ring.");
        }
        // 29A (once): leveling grows half as steeply (XP only, money/token prestige costs are unchanged)
        if (y.getInt("patch", 0) < 6) {
            y.set("prestige.xp-curve", 0.5);
            if (y.getDouble("prestige.xp-hardness-power", 0.6) == 0.6) y.set("prestige.xp-hardness-power", 0.3);
            y.set("patch", 6);
            file.save();
            plugin.getLogger().info("gameplay.yml: leveling now needs much less XP at high prestiges (prestige.xp-curve: 0.5).");
        }
        // (once) every prestige costs 30% less Money (Tokens and XP unchanged)
        if (y.getInt("patch", 0) < 7) {
            double start = Math.max(0, y.getDouble("prestige.cost.money-start", 5)) * 0.7;
            y.set("prestige.cost.money-start", start);
            prestigeMoneyStart = start;
            y.set("patch", 7);
            file.save();
            plugin.getLogger().info("gameplay.yml: every prestige now costs 30% less Money (prestige.cost.money-start: " + start + ").");
        }
        xpCurve = Math.max(0, y.getDouble("prestige.xp-curve", 0.5));
        hardnessGrowth = Math.max(1, y.getDouble("prestige.hardness.growth", 1.3));
        hardnessEase = Math.max(1, y.getDouble("prestige.hardness.ease", 20));
        tokenCostBlocks = Math.max(0, y.getDouble("prestige.cost.token-blocks", 10));
        creditProcMin = Math.max(0, y.getInt("credit-procs.min", 1));
        creditProcMax = Math.max(creditProcMin, y.getInt("credit-procs.max", 10));
        int max = y.getInt("prestige.max", 0);
        maxPrestige = max <= 0 ? UNLIMITED : max;
        selectorScale = Math.max(0, y.getDouble("selectors.reward-scale", 0.5));
        levelGrowth = Math.max(0, y.getDouble("prestige.level-growth", 2));
        xpHardnessScale = Math.max(1, y.getDouble("prestige.xp-hardness-scale", 500));
        xpHardnessPower = Math.max(0, y.getDouble("prestige.xp-hardness-power", 0.6));
        prestigeMultiplier = y.getDouble("prestige.multiplier-percent", 10);
        prestigeCreditReward = y.getDouble("prestige.credit-reward", 5);
        prestigeCreditEvery = Math.max(1, y.getInt("prestige.credit-every", 25));
        prestigeSlotEvery = Math.max(1, y.getInt("prestige.gen-slot-every", 3));
        prestigePoints = Math.max(0, y.getInt("prestige.points-reward", 1));
        prestigePointsEvery = Math.max(1, y.getInt("prestige.points-every", 10));
        prestigeSlotReward = Math.max(0, y.getInt("prestige.gen-slot-reward", 1));
        firstLevel = Math.max(1, y.getInt("prestige.first-level", 20));
        levelStep = Math.max(1, y.getInt("prestige.level-step", 5));
        autoPrestigeDefault = y.getBoolean("prestige.auto-default", true);
        progressBar = y.getBoolean("prestige.progress-bar", true);
        vanillaXpBar = y.getBoolean("prestige.vanilla-xp-bar", true);
        curve = com.abyssalgens.economy.CurveConfig.parse(y.getConfigurationSection("prestige"));
        String slots = y.getString("prestige.slots.mode", "POWER");
        slotMode = "LINEAR".equalsIgnoreCase(slots) ? com.abyssalgens.economy.GenEconomy.SlotMode.LINEAR
                : com.abyssalgens.economy.GenEconomy.SlotMode.POWER;
        if (slotMode == com.abyssalgens.economy.GenEconomy.SlotMode.LINEAR) {
            slotA = prestigeSlotReward;
            slotB = prestigeSlotEvery;
        } else {
            slotA = Math.max(0, y.getDouble("prestige.slots.coefficient", 2));
            slotB = Math.max(0, Math.min(1, y.getDouble("prestige.slots.exponent", 0.55)));
        }
        activeOnlyMomentum = y.getBoolean("active-only.momentum", true);
        activeOnlyCharge = y.getBoolean("active-only.charge", true);
    }

    private static Material block(String name, Material fallback) {
        Material m = name == null ? null : Material.matchMaterial(name);
        return m != null && m.isBlock() ? m : fallback;
    }

    /**
     * Turns an old hay-block farm into the plant farm: every crop spot becomes the base block,
     * standing on rooted dirt so it can't pop off.
     */
    public int convertFarm() {
        Region farm = region("farm");
        org.bukkit.World w = org.bukkit.Bukkit.getWorld(world);
        if (farm == null || w == null) return 0;
        int changed = 0;
        for (int x = farm.minX(); x <= farm.maxX(); x++) {
            for (int z = farm.minZ(); z <= farm.maxZ(); z++) {
                for (int yy = farm.minY(); yy <= farm.maxY(); yy++) {
                    Block b = w.getBlockAt(x, yy, z);
                    Material t = b.getType();
                    // old farm blocks: hay (before the plants), moss carpet, short grass, and the packed mud of the full-block farm
                    if (t == farmBase || (t != Material.HAY_BLOCK && t != Material.MOSS_CARPET && t != Material.SHORT_GRASS && t != Material.PACKED_MUD)) continue;
                    Block below = b.getRelative(0, -1, 0);
                    if (!farmBase.isSolid() && !org.bukkit.Tag.DIRT.isTagged(below.getType())) below.setType(Material.ROOTED_DIRT, false);
                    b.setType(farmBase, false);
                    changed++;
                }
            }
        }
        return changed;
    }

    public Region region(String area) {
        return regions.get(area);
    }

    public boolean in(String area, Block block) {
        Region region = regions.get(area);
        return region != null && region.contains(block);
    }

    public boolean in(String area, Location location) {
        Region region = regions.get(area);
        return region != null && region.contains(location);
    }

    /** Sets a whole region at once and saves gameplay.yml (used by /abyss buildspawn). */
    public void setRegion(String area, org.bukkit.World world, int x1, int y1, int z1, int x2, int y2, int z2) {
        String base = "regions." + area.toLowerCase(Locale.ROOT);
        file.get().set(base + ".min", List.of(Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2)));
        file.get().set(base + ".max", List.of(Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2)));
        file.get().set("world", world.getName());
        file.save();
        load();
    }

    /** Sets one corner of a region and saves gameplay.yml. */
    public void setCorner(String area, int corner, Block block) {
        String path = "regions." + area.toLowerCase(Locale.ROOT) + "." + (corner == 1 ? "min" : "max");
        file.get().set(path, List.of(block.getX(), block.getY(), block.getZ()));
        file.get().set("world", block.getWorld().getName());
        file.save();
        load();
    }
}
