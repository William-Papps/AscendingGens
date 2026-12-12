package com.ascendinggens.dao;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** dao.yml parsed. All values provisional. */
public record DaoConfig(double afkFactor, int maxLevel, double baseXp, double growth, List<Dao> daos, List<Tier> tiers) {

    /**
     * A Dao: which activity grows it ({@code source}: mining, farming, selling, runes, generators, procs), the stat it
     * boosts and the bonus per level ({@code per-level}, fraction; for "rune_luck" it is added to rune luck).
     */
    public record Dao(String key, String name, String color, String source, String stat, double perLevel, double xpScale) {}

    /** Comprehension names by level: the highest tier whose {@code level} you reached. */
    public record Tier(int level, String name) {}

    public Dao dao(String key) {
        for (Dao d : daos) if (d.key().equals(key)) return d;
        return null;
    }

    public static DaoConfig parse(ConfigurationSection y) {
        List<Dao> daos = new ArrayList<>();
        for (Map<?, ?> m : y.getMapList("daos")) {
            daos.add(new Dao(String.valueOf(m.get("key")), String.valueOf(m.get("name")), String.valueOf(m.get("color")),
                    String.valueOf(m.get("source")), String.valueOf(m.get("stat")),
                    m.get("per-level") instanceof Number n ? n.doubleValue() : 0.01,
                    m.get("xp-scale") instanceof Number n2 ? n2.doubleValue() : 1));
        }
        List<Tier> tiers = new ArrayList<>();
        for (Map<?, ?> m : y.getMapList("tiers")) {
            tiers.add(new Tier(m.get("level") instanceof Number n ? n.intValue() : 0, String.valueOf(m.get("name"))));
        }
        if (daos.isEmpty()) throw new IllegalArgumentException("dao.yml: no daos");
        return new DaoConfig(y.getDouble("afk-factor", 0.25), y.getInt("max-level", 100), y.getDouble("base-xp", 100),
                y.getDouble("growth", 1.12), daos, tiers);
    }
}
