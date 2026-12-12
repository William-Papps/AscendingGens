package com.ascendinggens.collect;

import com.ascendinggens.profile.ProfileComponent;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The shared core of collectible progression systems (bloodlines, companions, artefacts): config, per-player state
 * and maths. Pure and unit tested; each system adds its own behaviour on top (see the bukkit packages).
 */
public final class CollectionCore {
    private CollectionCore() {}

    /** One collectible. stats: stat id -> {base, per level}. ability: free-form parameters for the system. */
    public record Entry(String key, String name, String color, String desc, Map<String, double[]> stats,
                        Map<String, Object> ability) {}

    /** Active slots unlocked at a realm. */
    public record SlotStep(String realm, int slots) {}

    public record Stage(int level, String name) {}

    public record Config(String id, List<Entry> entries, List<SlotStep> slots, int maxLevel, double baseXp, double growth,
                         double xpPerAction, double afkFactor, String obtainMode, double essenceCost, double costGrowth,
                         double dropChance, int switchCooldownSeconds, double groupCap, List<Stage> stages) {

        public Entry get(String key) {
            for (Entry e : entries) if (e.key().equals(key)) return e;
            return null;
        }

        @SuppressWarnings("unchecked")
        public static Config parse(String id, ConfigurationSection y) {
            List<Entry> entries = new ArrayList<>();
            for (Map<?, ?> m : y.getMapList("entries")) {
                Map<String, double[]> stats = new LinkedHashMap<>();
                if (m.get("stats") instanceof Map<?, ?> sm) for (Map.Entry<?, ?> e : sm.entrySet()) {
                    if (e.getValue() instanceof List<?> l && l.size() >= 2) {
                        stats.put(String.valueOf(e.getKey()), new double[]{((Number) l.get(0)).doubleValue(), ((Number) l.get(1)).doubleValue()});
                    }
                }
                Map<String, Object> ability = m.get("ability") instanceof Map<?, ?> am ? new HashMap<>((Map<String, Object>) am) : Map.of();
                entries.add(new Entry(String.valueOf(m.get("key")), String.valueOf(m.get("name")), String.valueOf(m.get("color")),
                        m.get("desc") == null ? "" : String.valueOf(m.get("desc")), stats, ability));
            }
            if (entries.isEmpty()) throw new IllegalArgumentException(id + ".yml: no entries");
            List<SlotStep> slots = new ArrayList<>();
            for (Map<?, ?> m : y.getMapList("slots")) slots.add(new SlotStep(String.valueOf(m.get("realm")), ((Number) m.get("slots")).intValue()));
            List<Stage> stages = new ArrayList<>();
            for (Map<?, ?> m : y.getMapList("stages")) stages.add(new Stage(((Number) m.get("level")).intValue(), String.valueOf(m.get("name"))));
            return new Config(id, entries, slots, y.getInt("max-level", 50), y.getDouble("xp.base", 200), y.getDouble("xp.growth", 1.15),
                    y.getDouble("xp.per-action", 1), y.getDouble("xp.afk-factor", 0.25), y.getString("obtain.mode", "essence"),
                    y.getDouble("obtain.essence-cost", 50), y.getDouble("obtain.cost-growth", 2), y.getDouble("obtain.drop-chance", 0.000005),
                    y.getInt("switch-cooldown-seconds", 0), y.getDouble("group-cap", 2), stages);
        }
    }

    /** One player's collection: owned entries (level, xp), the active ones, the last switch time. */
    public static final class State {
        public final Map<String, Integer> level = new LinkedHashMap<>();
        public final Map<String, Double> xp = new HashMap<>();
        public final List<String> active = new ArrayList<>();
        public long lastSwitch;

        public boolean owns(String key) { return level.containsKey(key); }
    }

    public static ProfileComponent<State> component(String key) {
        return new ProfileComponent<>() {
            @Override public String key() { return key; }
            @Override public State fresh() { return new State(); }
            @Override public State read(ConfigurationSection in) {
                State s = new State();
                if (in == null) return s;
                ConfigurationSection o = in.getConfigurationSection("owned");
                if (o != null) for (String k : o.getKeys(false)) {
                    s.level.put(k, Math.max(1, o.getInt(k + ".level", 1)));
                    s.xp.put(k, Math.max(0, o.getDouble(k + ".xp")));
                }
                for (String a : in.getStringList("active")) if (s.owns(a) && !s.active.contains(a)) s.active.add(a);
                s.lastSwitch = in.getLong("last-switch");
                return s;
            }
            @Override public void write(State s, ConfigurationSection out) {
                s.level.forEach((k, v) -> {
                    out.set("owned." + k + ".level", v);
                    out.set("owned." + k + ".xp", s.xp.getOrDefault(k, 0.0));
                });
                out.set("active", new ArrayList<>(s.active));
                out.set("last-switch", s.lastSwitch);
            }
        };
    }

    // ------------------------------------------------------------------ maths

    /** Active slots at a realm index (realmIndexOf maps realm keys to indices). */
    public static int slots(Config c, int realmIndex, java.util.function.ToIntFunction<String> realmIndexOf) {
        int n = 0;
        for (SlotStep st : c.slots()) if (realmIndex >= realmIndexOf.applyAsInt(st.realm())) n = Math.max(n, st.slots());
        return n;
    }

    public static double xpFor(Config c, int level) { return c.baseXp() * Math.pow(c.growth(), Math.max(0, level - 1)); }

    /** Adds mastery XP to an owned entry; returns levels gained. */
    public static int addXp(Config c, State s, String key, double amount) {
        if (!s.owns(key) || amount <= 0 || !Double.isFinite(amount)) return 0;
        int lv = s.level.get(key);
        if (lv >= c.maxLevel()) return 0;
        double xp = s.xp.getOrDefault(key, 0.0) + amount;
        int gained = 0;
        while (lv < c.maxLevel() && xp >= xpFor(c, lv)) { xp -= xpFor(c, lv); lv++; gained++; }
        if (lv >= c.maxLevel()) xp = 0;
        s.level.put(key, lv);
        s.xp.put(key, xp);
        return gained;
    }

    /** The bonus of one stat of an entry at a level: base + perLevel x (level - 1). */
    public static double bonus(Entry e, String stat, int level) {
        double[] v = e.stats().get(stat);
        return v == null || level <= 0 ? 0 : v[0] + v[1] * (level - 1);
    }

    /** stat -> summed bonus of the ACTIVE entries. */
    public static Map<String, Double> activeBonuses(Config c, State s) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (String k : s.active) {
            Entry e = c.get(k);
            if (e == null) continue;
            int lv = s.level.getOrDefault(k, 0);
            for (String stat : e.stats().keySet()) out.merge(stat, bonus(e, stat, lv), Double::sum);
        }
        return out;
    }

    /** Essence cost of obtaining the n-th entry (n = number already owned). */
    public static double cost(Config c, int owned) { return c.essenceCost() * Math.pow(c.costGrowth(), owned); }

    /** Equip (or unequip if already active). Returns null on success, or the reason it can't. */
    public static String toggle(Config c, State s, String key, int slots, long now) {
        if (!s.owns(key)) return "not owned";
        if (s.active.contains(key)) {
            s.active.remove(key);
            if (c.switchCooldownSeconds() > 0) s.lastSwitch = now;    // resting one also starts the switch cooldown
            return null;
        }
        // every activation waits for the cooldown (rest-then-activate must not skip it); the first one ever is free
        if (c.switchCooldownSeconds() > 0 && s.lastSwitch > 0 && now - s.lastSwitch < c.switchCooldownSeconds() * 1000L) {
            return "cooldown " + ((c.switchCooldownSeconds() * 1000L - (now - s.lastSwitch)) / 1000 + 1) + "s";
        }
        if (slots <= 0) return "no slots";
        if (s.active.size() >= slots) s.active.remove(0);       // the oldest active one makes room
        s.active.add(key);
        s.lastSwitch = now;
        return null;
    }

    /** Evolution stage name for a level. */
    public static String stage(Config c, int level) {
        String n = c.stages().isEmpty() ? "" : c.stages().get(0).name();
        for (Stage st : c.stages()) if (level >= st.level()) n = st.name();
        return n;
    }

    /** Evolution stage index (0-based) for a level. */
    public static int stageIndex(Config c, int level) {
        int i = 0;
        for (int k = 0; k < c.stages().size(); k++) if (level >= c.stages().get(k).level()) i = k;
        return i;
    }
}
