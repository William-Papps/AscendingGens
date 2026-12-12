package com.abyssalgens.sim;

import com.abyssalgens.economy.GenEconomy;
import com.abyssalgens.economy.Milestone;
import com.abyssalgens.economy.PrestigeCurve;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Every config the simulator needs, read from a plugin config folder (src/main/resources for the new economy,
 * sim/baseline-config for the original one) with the same YAML parser the plugin uses.
 */
final class Cfg {

    static final String[] MODES = {"pickaxe", "hoe", "rod"};
    static final String[] REWARDS = {"MONEY", "TOKENS", "PEARLS", "XP", "SHARDS"};

    record Tier(String id, int prestige, Map<String, Double> rewards) {
        double r(String reward) { return rewards.getOrDefault(reward, 0.0); }
    }

    record Ench(String id, String name, String mode, int tier, String kind, String reward, int max, double cost, double inc,
                double growth, double value, double chance, double cap, double power, boolean flat, int prestige,
                double radius, int links, double spread, double duration, double actions, double threshold,
                double charge, double procBoost, String target, double pity, double pityMax, List<Milestone> milestones) {
        /** Same formula as Enchant.priceFor (arithmetic inc, or geometric growth when set). */
        double price(int current, int amount) {
            if (amount <= 0) return 0;
            if (growth > 1) return cost * Math.pow(growth, current) * (Math.pow(growth, amount) - 1) / (growth - 1);
            double steps = (double) amount * current + (double) amount * (amount - 1) / 2.0;
            return cost * amount + cost * inc * steps;
        }
    }

    record GenT(int level, double value, double price, double upgrade, int prestige) {}

    record Egg(String id, int prestige, double price, List<double[]> pets /* {chance, multi} */) {}

    record Rank(String id, double price, Map<String, Double> multi, int petSlots, int genSlots) {}

    final boolean legacy;
    final File dir;

    // ---- gameplay
    double selectorScale, xpScale, shardsPerCrop, shardsTierGrowth;
    double multPercent;
    int pointsEvery, pointsReward;
    // legacy prestige
    double costInCrops, xpHardScale, xpHardPower, xpCurve, moneyStart, moneyScale, moneyPower, tokenBlocks, hardGrowth, hardEase;
    int firstLevel, levelStep;
    double levelGrowth;
    // new prestige
    PrestigeCurve curve;
    GenEconomy.SlotMode slotMode;
    double slotA, slotB;
    int defaultSlots;

    final Map<String, List<Tier>> tiers = new LinkedHashMap<>();
    final Map<String, List<Ench>> enchants = new LinkedHashMap<>();
    double maxProcChance, boostCap, momentumReset;

    // generators
    final List<GenT> gens = new ArrayList<>();
    double genInterval, valueScale, sellMulti;
    int maxStack;
    boolean genLocks;
    boolean overclock;
    double ocPer, ocBase, ocGrowth;
    int ocUnlock, ocMax;
    double ocPerDecade;

    // tools
    double toolBase, toolGrowthMax, ascendBonus, ascendCost;
    int toolLevels;
    final Map<String, Map<String, Double>> toolPer = new LinkedHashMap<>();

    // pets
    final List<Egg> eggs = new ArrayList<>();
    double[] forgeMult;
    int petFreeSlots, forgeCost;
    double moneyShare;
    final List<Double> petSlotWeights = new ArrayList<>();
    boolean storeAdditive = true;
    double petPowerPer, petPowerBase, petPowerGrowth;
    int petPowerMax;

    // armor
    int armorLevels;
    double armorBonusScale, armorBase, armorGrowth;
    final Map<String, Double> armorMax = new LinkedHashMap<>();

    // rings
    double ringFind, ringMinFirst, ringMaxFirst, ringMinLast, ringMaxLast, ringCurve;
    int ringFreeSlots, ringMaxStars;
    final List<Integer> ringZones = new ArrayList<>();

    // pshop
    record PUp(String reward, boolean enchant, double perLevel, int max, double baseCost, double costStep, int costEvery) {}
    final List<PUp> pshop = new ArrayList<>();

    // store
    final List<Rank> ranks = new ArrayList<>();
    final Map<String, Map<String, Double>> passes = new LinkedHashMap<>();

    // fishing
    double fishInterval, maxLure;
    double[] rarityChance = new double[8], rarityPearls = new double[8];
    double eventEvery, eventDuration, eventAvg, hotEvery, hotDuration, hotMulti;

    // afk
    double afkBase = 1, afkPer = 0.5, afkProc = 10;
    int afkMax = 10;
    boolean afkActiveOnly;

    /** AscendingGens Phase 2-4 systems (null for the original economy or with --no-ascension). */
    final AscCfg asc;

    Cfg(File dir) {
        this.dir = dir;
        this.asc = AscCfg.load(dir);
        YamlConfiguration g = yml("gameplay.yml");
        legacy = !g.isConfigurationSection("prestige.curve");
        selectorScale = g.getDouble("selectors.reward-scale", 0.5);
        xpScale = g.getDouble("enchant-xp-scale", 0.1);
        shardsPerCrop = g.getDouble("shards.per-crop", 1);
        shardsTierGrowth = g.getDouble("shards.tier-growth", 1.15);
        multPercent = g.getDouble("prestige.multiplier-percent", 1);
        pointsEvery = Math.max(1, g.getInt("prestige.points-every", 10));
        pointsReward = g.getInt("prestige.points-reward", 1);
        costInCrops = g.getDouble("prestige.cost-in-crops", 250);
        xpHardScale = g.getDouble("prestige.xp-hardness-scale", 500);
        xpHardPower = g.getDouble("prestige.xp-hardness-power", 0.3);
        xpCurve = g.getDouble("prestige.xp-curve", 0.5);
        moneyStart = g.getDouble("prestige.cost.money-start", 3.5);
        moneyScale = g.getDouble("prestige.cost.money-scale", 10);
        moneyPower = g.getDouble("prestige.cost.money-power", 3.5);
        tokenBlocks = g.getDouble("prestige.cost.token-blocks", 10);
        hardGrowth = g.getDouble("prestige.hardness.growth", 1.3);
        hardEase = g.getDouble("prestige.hardness.ease", 20);
        firstLevel = g.getInt("prestige.first-level", 20);
        levelStep = g.getInt("prestige.level-step", 5);
        levelGrowth = g.getDouble("prestige.level-growth", 2);
        if (!legacy) {
            curve = com.abyssalgens.economy.CurveConfig.parse(g.getConfigurationSection("prestige"));
        }
        String sm = g.getString("prestige.slots.mode", "LINEAR").toUpperCase(Locale.ROOT);
        slotMode = sm.equals("POWER") ? GenEconomy.SlotMode.POWER : GenEconomy.SlotMode.LINEAR;
        if (slotMode == GenEconomy.SlotMode.LINEAR) {
            slotA = g.getDouble("prestige.gen-slot-reward", 1);
            slotB = g.getDouble("prestige.gen-slot-every", 3);
        } else {
            slotA = g.getDouble("prestige.slots.coefficient", 2);
            slotB = g.getDouble("prestige.slots.exponent", 0.5);
        }
        fishInterval = g.getDouble("fishing.auto-interval-ticks", 80) / 20.0;
        maxLure = g.getDouble("fishing.max-lure-percent", 85);
        eventEvery = (g.getDouble("fishing.events.every-minutes-min", 20) + g.getDouble("fishing.events.every-minutes-max", 40)) / 2;
        eventDuration = g.getDouble("fishing.events.duration-minutes", 5);
        ConfigurationSection ch = g.getConfigurationSection("fishing.events.chances");
        double wsum = 0, msum = 0;
        if (ch != null) for (String k : ch.getKeys(false)) {
            double w = ch.getDouble(k), m = Double.parseDouble(k.replace("x", ""));
            wsum += w;
            msum += w * m;
        }
        eventAvg = wsum > 0 ? msum / wsum : 1;
        hotEvery = g.getDouble("fishing.hotspot.every-minutes", 45);
        hotDuration = g.getDouble("fishing.hotspot.duration-minutes", 10);
        hotMulti = g.getDouble("fishing.hotspot.pearl-multiplier", 3);
        afkActiveOnly = g.getBoolean("active-only.momentum", false);

        YamlConfiguration c = yml("config.yml");
        defaultSlots = c.getInt("gen-slots.default", 20);
        String[] rar = {"common", "uncommon", "rare", "epic", "legendary", "mythic", "divine", "secret"};
        double[] defC = {70, 18, 8, 2.8, 0.9, 0.25, 0.04, 0.01}, defP = {1, 1.25, 1.75, 3, 5, 10, 25, 100};
        for (int i = 0; i < 8; i++) {
            rarityChance[i] = c.getDouble("fishing-luck.rarities." + rar[i] + ".chance", defC[i]);
            rarityPearls[i] = c.getDouble("fishing-luck.rarities." + rar[i] + ".pearls", defP[i]);
        }
        afkBase = c.getDouble("afk.base-per-second", 1);
        afkPer = c.getDouble("afk.per-second-per-level", 0.5);
        afkProc = c.getDouble("afk.proc-percent-per-level", 10);
        afkMax = c.getInt("afk.max-level", 10);

        loadSelectors();
        loadEnchants();
        loadGens();
        loadTools();
        loadPets();
        loadArmor();
        loadRings();
        loadPshop();
        loadStore();
    }

    private YamlConfiguration yml(String name) {
        return YamlConfiguration.loadConfiguration(new File(dir, name));
    }

    private void loadSelectors() {
        YamlConfiguration y = yml("selectors.yml");
        for (String[] pair : new String[][]{{"pickaxe", "ore"}, {"hoe", "crop"}, {"rod", "fish"}}) {
            List<Tier> list = new ArrayList<>();
            ConfigurationSection s = y.getConfigurationSection(pair[1]);
            if (s != null) for (String id : s.getKeys(false)) {
                Map<String, Double> r = new LinkedHashMap<>();
                ConfigurationSection rs = s.getConfigurationSection(id + ".rewards");
                if (rs != null) for (String k : rs.getKeys(false)) {
                    double v = rs.getDouble(k);
                    if (!pair[0].equals("rod")) v *= selectorScale;
                    r.put(k.toUpperCase(Locale.ROOT), v);
                }
                r.remove("SHARDS");
                list.add(new Tier(id, s.getInt(id + ".prestige", 0), r));
            }
            list.sort((a, b) -> Integer.compare(a.prestige(), b.prestige()));
            tiers.put(pair[0], list);
        }
    }

    private void loadEnchants() {
        YamlConfiguration y = yml("enchants.yml");
        maxProcChance = y.getDouble("max-proc-chance", 2.5);
        boostCap = y.getDouble("proc-boost-cap", 1000);
        momentumReset = y.getDouble("momentum-reset-minutes", 5);
        for (String mode : MODES) {
            List<Ench> list = new ArrayList<>();
            for (Map<?, ?> m : y.getMapList(mode)) {
                String kind = str(m, "kind", "").toUpperCase(Locale.ROOT);
                List<Milestone> ms = new ArrayList<>();
                if (m.get("milestones") instanceof List<?> l) for (Object o : l) {
                    if (o instanceof Map<?, ?> mm) {
                        Milestone.Effect e = Milestone.Effect.parse(str(mm, "effect", ""));
                        if (e != null) ms.add(new Milestone((int) num(mm, "level", 1), e, num(mm, "value", 1), str(mm, "name", "")));
                    }
                }
                double cap = Math.min(maxProcChance, num(m, "cap", maxProcChance));
                list.add(new Ench(str(m, "id", "?"), str(m, "name", "?"), mode, (int) num(m, "tier", 1), kind,
                        str(m, "reward", null) == null ? null : str(m, "reward", null).toUpperCase(Locale.ROOT),
                        (int) num(m, "max", 1000), num(m, "cost", 100), num(m, "inc", 0.02), num(m, "growth", 0),
                        num(m, "value", 0), num(m, "chance", 0), cap, num(m, "power", 1), Boolean.TRUE.equals(m.get("flat")),
                        (int) num(m, "prestige", 0), num(m, "radius", 0), (int) num(m, "links", 0), num(m, "spread", 0),
                        num(m, "duration", 0), num(m, "actions", 0), num(m, "threshold", 0), num(m, "charge", 0),
                        num(m, "proc-boost", 1), str(m, "target", null), num(m, "pity", 0), num(m, "pity-max", 1), ms));
            }
            enchants.put(mode, list);
        }
    }

    private void loadGens() {
        YamlConfiguration y = yml("generators.yml");
        genInterval = y.getDouble("settings.interval-seconds", 5);
        valueScale = y.getDouble("settings.drop-value-scale", 0.02);
        sellMulti = y.getDouble("settings.sell-multiplier", 1);
        maxStack = y.getInt("settings.max-stack", 512);
        genLocks = y.getBoolean("settings.prestige-locks", false);
        double step = y.getDouble("settings.price-scale-step", 0.1);
        double upMult = y.getDouble("settings.upgrade-cost-multiplier", 2.5);
        List<Map<?, ?>> raw = y.getMapList("tiers");
        for (int i = 0; i < raw.size(); i++) {
            Map<?, ?> m = raw.get(i);
            double scale = 1 + step * (i * (i + 1) / 2.0 + i);
            double price = num(m, "price", 0) * scale;
            double up = -1;
            if (i + 1 < raw.size()) {
                double nscale = 1 + step * ((i + 1) * (i + 2) / 2.0 + i + 1);
                up = (m.containsKey("upgrade") ? num(m, "upgrade", 0) * scale : Math.max(0, num(raw.get(i + 1), "price", 0) * nscale - price)) * upMult;
            }
            gens.add(new GenT(i + 1, num(m, "value", 1) * valueScale, price, up, genLocks ? (int) num(m, "prestige", 0) : 0));
        }
        overclock = y.getBoolean("overclock.enabled", false);
        ocPer = y.getDouble("overclock.multiplier-per-level", 1.1);
        ocBase = y.getDouble("overclock.base-cost", 1e9);
        ocGrowth = y.getDouble("overclock.cost-growth", 1.5);
        ocUnlock = y.getInt("overclock.unlock-prestige", 0);
        ocPerDecade = y.getDouble("overclock.levels-per-decade", 25);
        ocMax = y.getInt("overclock.max-level", 0);
    }

    private void loadTools() {
        YamlConfiguration y = yml("tools.yml");
        toolBase = y.getDouble("settings.base-cost", 1000);
        double maxCost = y.getDouble("settings.max-cost", 0);
        toolLevels = y.getMapList("pickaxe").size() * 5;
        toolGrowthMax = maxCost > toolBase ? Math.pow(maxCost / toolBase, 1.0 / (toolLevels - 1)) : y.getDouble("settings.cost-growth", 2.9);
        ascendBonus = y.getDouble("ascend.bonus-per-ascend", 0.25);
        ascendCost = y.getDouble("ascend.cost-multiplier", 3);
        for (String mode : MODES) {
            Map<String, Double> per = new LinkedHashMap<>();
            ConfigurationSection s = y.getConfigurationSection("settings." + mode);
            if (s != null) for (String k : s.getKeys(false)) per.put(k.toUpperCase(Locale.ROOT), s.getDouble(k));
            toolPer.put(mode, per);
        }
    }

    private void loadPets() {
        YamlConfiguration y = yml("pets.yml");
        petFreeSlots = y.getInt("settings.free-slots", 3);
        forgeCost = y.getInt("settings.forge-cost", 5);
        moneyShare = y.getDouble("settings.money-share", 0.25);
        for (double w : y.getDoubleList("settings.slot-weights")) petSlotWeights.add(w);
        List<Map<?, ?>> lv = y.getMapList("forge-levels");
        forgeMult = new double[lv.size()];
        for (int i = 0; i < lv.size(); i++) forgeMult[i] = num(lv.get(i), "multiplier", 1);
        petPowerPer = y.getDouble("upgrades.power.per-level", 5);
        petPowerBase = y.getDouble("upgrades.power.base-cost", 500);
        petPowerGrowth = y.getDouble("upgrades.power.cost-growth", 3.2);
        petPowerMax = y.getInt("upgrades.power.max-level", 25);
        ConfigurationSection es = y.getConfigurationSection("eggs");
        if (es != null) for (String id : es.getKeys(false)) {
            List<double[]> pets = new ArrayList<>();
            ConfigurationSection ps = es.getConfigurationSection(id + ".pets");
            if (ps != null) for (String p : ps.getKeys(false)) pets.add(new double[]{ps.getDouble(p + ".chance"), ps.getDouble(p + ".multi")});
            eggs.add(new Egg(id, es.getInt(id + ".prestige"), es.getDouble(id + ".price"), pets));
        }
    }

    private void loadArmor() {
        YamlConfiguration y = yml("armor.yml");
        armorLevels = y.getMapList("sets").size() * 4 * y.getInt("levels-per-piece", 10);
        armorBonusScale = y.getDouble("bonus-scale", 1);
        armorBase = y.getDouble("base-cost", 25);
        armorGrowth = y.getDouble("cost-growth", 1.0038);
        for (String r : REWARDS) armorMax.put(r, y.getDouble("max-multi." + r.toLowerCase(Locale.ROOT), 1));
    }

    private void loadRings() {
        YamlConfiguration y = yml("rings.yml");
        ringFind = y.getDouble("find-chance", 1750);
        ringFreeSlots = y.getInt("free-slots", 4);
        ringMinFirst = y.getDouble("boost.first-zone.min");
        ringMaxFirst = y.getDouble("boost.first-zone.max");
        ringMinLast = y.getDouble("boost.last-zone.min");
        ringMaxLast = y.getDouble("boost.last-zone.max");
        ringCurve = y.getDouble("boost.roll-curve", 2);
        ringMaxStars = y.getInt("max-stars", 5);
        for (Map<?, ?> m : y.getMapList("zones")) ringZones.add((int) num(m, "prestige", 0));
    }

    private void loadPshop() {
        YamlConfiguration y = yml("prestigeshop.yml");
        ConfigurationSection s = y.getConfigurationSection("upgrades");
        if (s != null) for (String id : s.getKeys(false)) {
            ConfigurationSection u = s.getConfigurationSection(id);
            boolean ench = "ENCHANT".equalsIgnoreCase(u.getString("type", "MULTI"));
            int max = u.getInt("max-level", 250);
            double per = u.contains("add-per-level") ? u.getDouble("add-per-level")
                    : u.contains("max-multi") ? (u.getDouble("max-multi") - 1) / max
                    : u.getDouble("max-bonus", 0) / max;
            pshop.add(new PUp(ench ? null : u.getString("reward", "MONEY").toUpperCase(Locale.ROOT), ench, per, max,
                    u.getDouble("base-cost", 1), u.getDouble("cost-step", 1), u.getInt("cost-every", 10)));
        }
    }

    private void loadStore() {
        YamlConfiguration y = yml("store.yml");
        storeAdditive = "ADD".equalsIgnoreCase(y.getString("multi-stacking", "MULTIPLY")); // missing (original files) = old behaviour
        ConfigurationSection rs = y.getConfigurationSection("ranks");
        if (rs != null) for (String id : rs.getKeys(false)) {
            Map<String, Double> m = new LinkedHashMap<>();
            for (String r : REWARDS) m.put(r, rs.getDouble(id + "." + r.toLowerCase(Locale.ROOT), 1));
            ranks.add(new Rank(id, rs.getDouble(id + ".price"), m, rs.getInt(id + ".perks.pet-slots"), rs.getInt(id + ".perks.gen-slots")));
        }
        ConfigurationSection gp = y.getConfigurationSection("gamepasses");
        if (gp != null) for (String id : gp.getKeys(false)) {
            Map<String, Double> m = new LinkedHashMap<>();
            for (String r : REWARDS) m.put(r, gp.getDouble(id + "." + r.toLowerCase(Locale.ROOT), 1));
            passes.put(id, m);
        }
    }

    static String str(Map<?, ?> m, String k, String def) {
        Object v = m.get(k);
        return v == null ? def : String.valueOf(v);
    }

    static double num(Map<?, ?> m, String k, double def) {
        return m.get(k) instanceof Number n ? n.doubleValue() : def;
    }
}
