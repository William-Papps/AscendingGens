package com.ascendinggens.constellation;

import com.ascendinggens.profile.ProfileComponent;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Heavenly Constellations: paths of stars bought with star points. Star points are derived from prestige (never
 * stored, so they can't be duplicated); only the stars bought are saved. Pure and unit tested.
 */
public final class ConstellationCore {
    private ConstellationCore() {}

    /** A path: its stat, per-star bonus, the bonus for completing every star, star costs (in order). */
    public record Path(String key, String name, String color, String stat, double perStar, double completion, List<Integer> costs) {}

    public record Config(long startPrestige, long prestigePerPoint, long resetCooldownSeconds, double groupCap, List<Path> paths) {
        public Path get(String key) {
            for (Path p : paths) if (p.key().equals(key)) return p;
            return null;
        }

        public static Config parse(ConfigurationSection y) {
            List<Path> paths = new ArrayList<>();
            for (Map<?, ?> m : y.getMapList("paths")) {
                List<Integer> costs = new ArrayList<>();
                if (m.get("costs") instanceof List<?> l) for (Object o : l) costs.add(((Number) o).intValue());
                paths.add(new Path(String.valueOf(m.get("key")), String.valueOf(m.get("name")), String.valueOf(m.get("color")),
                        String.valueOf(m.get("stat")), ((Number) m.get("per-star")).doubleValue(), ((Number) m.get("completion")).doubleValue(), costs));
            }
            if (paths.isEmpty()) throw new IllegalArgumentException("constellations.yml: no paths");
            return new Config(y.getLong("start-prestige", 500_000), y.getLong("prestige-per-point", 50_000),
                    y.getLong("reset-cooldown-seconds", 3600), y.getDouble("group-cap", 5), paths);
        }
    }

    /** Stars bought per path (each path is bought in order, so a count is enough). */
    public static final class State {
        public final Map<String, Integer> stars = new HashMap<>();
        public long lastReset;

        public int stars(String path) { return stars.getOrDefault(path, 0); }
    }

    public static final ProfileComponent<State> COMPONENT = new ProfileComponent<>() {
        @Override public String key() { return "constellations"; }
        @Override public State fresh() { return new State(); }
        @Override public State read(ConfigurationSection in) {
            State s = new State();
            if (in == null) return s;
            ConfigurationSection st = in.getConfigurationSection("stars");
            if (st != null) for (String k : st.getKeys(false)) s.stars.put(k, Math.max(0, st.getInt(k)));
            s.lastReset = in.getLong("last-reset");
            return s;
        }
        @Override public void write(State s, ConfigurationSection out) {
            s.stars.forEach((k, v) -> out.set("stars." + k, v));
            out.set("last-reset", s.lastReset);
        }
    };

    /** Star points earned at a prestige. */
    public static long earned(Config c, long prestige) {
        if (prestige < c.startPrestige()) return 0;
        return 1 + (prestige - c.startPrestige()) / Math.max(1, c.prestigePerPoint());
    }

    public static long spent(Config c, State s) {
        long n = 0;
        for (Path p : c.paths()) for (int i = 0; i < Math.min(s.stars(p.key()), p.costs().size()); i++) n += p.costs().get(i);
        return n;
    }

    public static long available(Config c, State s, long prestige) { return Math.max(0, earned(c, prestige) - spent(c, s)); }

    /** Buys the next star of a path. Returns null on success, else the reason. */
    public static String buy(Config c, State s, String path, long prestige) {
        Path p = c.get(path);
        if (p == null) return "unknown path";
        int n = s.stars(path);
        if (n >= p.costs().size()) return "complete";
        int cost = p.costs().get(n);
        if (available(c, s, prestige) < cost) return "needs " + cost + " star point" + (cost == 1 ? "" : "s");
        s.stars.put(path, n + 1);
        return null;
    }

    /** Resets every star (free, with a cooldown). Returns null on success, else the reason. */
    public static String reset(Config c, State s, long now) {
        if (now - s.lastReset < c.resetCooldownSeconds() * 1000) return "resets again in " + ((c.resetCooldownSeconds() * 1000 - (now - s.lastReset)) / 1000 + 1) + "s";
        s.stars.clear();
        s.lastReset = now;
        return null;
    }

    /** stat -> bonus: per star, plus the completion bonus of complete paths. */
    public static Map<String, Double> bonuses(Config c, State s) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (Path p : c.paths()) {
            int n = Math.min(s.stars(p.key()), p.costs().size());
            if (n == 0) continue;
            double b = p.perStar() * n + (n == p.costs().size() ? p.completion() : 0);
            out.merge(p.stat(), b, Double::sum);
        }
        return out;
    }
}
