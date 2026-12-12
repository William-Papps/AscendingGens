package com.ascendinggens.rune;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** runes.yml, parsed (Bukkit config API only; unit tested). All numbers are provisional. */
public record RuneConfig(double energyPerAction, double afkEnergyFactor, double energyPerRoll, long maxStoredRolls,
                         int autoRollIntervalTicks, int maxRollsPerClick, long pityRolls, String pityRarity,
                         double groupCap, double familyCap, double starStep, int maxStars,
                         List<Rarity> rarities, List<Family> families, Map<String, Upgrade> upgrades,
                         String upgradeCurrency) {

    /** A rarity: 1 in {@code odds} per rune before luck; {@code power} = percent bonus of one copy. */
    public record Rarity(String key, String name, String color, double odds, double power, boolean announce, int index) {}

    /**
     * A rune family: what it boosts (reward stat ids: money, tokens, pearls, shards, xp), how often it is picked among
     * unlocked families, and how it unlocks (a realm key and/or a number of lifetime rolls).
     */
    public record Family(String key, String name, String color, List<String> stats, double weight, String unlockRealm,
                         long unlockRolls) {}

    /** An upgrade: level 0..max, cost(level) = cost * growth^level, {@code effect} per level. */
    public record Upgrade(String key, String name, int max, double cost, double growth, double effect) {
        public double costAt(int level) { return cost * Math.pow(growth, level); }
    }

    public Rarity rarity(String key) {
        for (Rarity r : rarities) if (r.key().equals(key)) return r;
        return null;
    }

    public Family family(String key) {
        for (Family f : families) if (f.key().equals(key)) return f;
        return null;
    }

    public static RuneConfig parse(ConfigurationSection y) {
        List<Rarity> rarities = new ArrayList<>();
        int i = 0;
        for (Map<?, ?> m : y.getMapList("rarities")) {
            rarities.add(new Rarity(s(m, "key"), s(m, "name"), s(m, "color"), d(m, "odds", 1), d(m, "power", 1),
                    Boolean.TRUE.equals(m.get("announce")), i++));
        }
        if (rarities.isEmpty()) throw new IllegalArgumentException("runes.yml: no rarities");
        for (int k = 1; k < rarities.size(); k++) {
            if (rarities.get(k).odds() < rarities.get(k - 1).odds()) throw new IllegalArgumentException("runes.yml: rarities must get rarer in order");
        }
        List<Family> families = new ArrayList<>();
        for (Map<?, ?> m : y.getMapList("families")) {
            List<String> stats = new ArrayList<>();
            if (m.get("stats") instanceof List<?> l) for (Object o : l) stats.add(String.valueOf(o));
            Map<?, ?> unlock = m.get("unlock") instanceof Map<?, ?> u ? u : Map.of();
            families.add(new Family(s(m, "key"), s(m, "name"), s(m, "color"), stats, d(m, "weight", 1),
                    unlock.get("realm") == null ? null : String.valueOf(unlock.get("realm")),
                    unlock.get("rolls") instanceof Number n ? n.longValue() : 0));
        }
        if (families.isEmpty()) throw new IllegalArgumentException("runes.yml: no families");
        Map<String, Upgrade> upgrades = new LinkedHashMap<>();
        ConfigurationSection us = y.getConfigurationSection("upgrades");
        if (us != null) for (String k : us.getKeys(false)) {
            ConfigurationSection u = us.getConfigurationSection(k);
            if (u == null) continue;
            upgrades.put(k, new Upgrade(k, u.getString("name", k), u.getInt("max", 10), u.getDouble("cost", 1000),
                    u.getDouble("growth", 1.5), u.getDouble("effect", 0.1)));
        }
        for (String need : List.of("luck", "bulk", "speed", "mastery")) {
            if (!upgrades.containsKey(need)) throw new IllegalArgumentException("runes.yml: missing upgrade " + need);
        }
        return new RuneConfig(y.getDouble("energy-per-action", 1), y.getDouble("afk-energy-factor", 0.25),
                y.getDouble("energy-per-roll", 40), y.getLong("max-stored-rolls", 500),
                y.getInt("auto-roll-interval-ticks", 20), y.getInt("max-rolls-per-click", 1000),
                y.getLong("pity.rolls", 1000), y.getString("pity.rarity", "legendary"),
                y.getDouble("group-cap", 10), y.getDouble("family-cap", 4), y.getDouble("star-step", 0.25),
                y.getInt("max-stars", 10), rarities, families, upgrades, y.getString("upgrade-currency", "TOKENS"));
    }

    private static String s(Map<?, ?> m, String k) { return m.get(k) == null ? null : String.valueOf(m.get(k)); }

    private static double d(Map<?, ?> m, String k, double def) {
        return m.get(k) instanceof Number n ? n.doubleValue() : def;
    }
}
