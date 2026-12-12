package com.ascendinggens.dao;

import com.ascendinggens.profile.ProfileComponent;
import org.bukkit.configuration.ConfigurationSection;

import java.util.HashMap;
import java.util.Map;

/** One player's Dao progress (profile section "dao"): XP into the current level and the level, per Dao. */
public final class DaoState {
    public final Map<String, Double> xp = new HashMap<>();
    public final Map<String, Integer> level = new HashMap<>();

    public int level(String dao) { return level.getOrDefault(dao, 0); }

    public double xp(String dao) { return xp.getOrDefault(dao, 0.0); }

    public static final ProfileComponent<DaoState> COMPONENT = new ProfileComponent<>() {
        @Override public String key() { return "dao"; }
        @Override public DaoState fresh() { return new DaoState(); }
        @Override public DaoState read(ConfigurationSection in) {
            DaoState s = new DaoState();
            if (in == null) return s;
            for (String k : in.getKeys(false)) {
                s.level.put(k, Math.max(0, in.getInt(k + ".level")));
                s.xp.put(k, Math.max(0, in.getDouble(k + ".xp")));
            }
            return s;
        }
        @Override public void write(DaoState s, ConfigurationSection out) {
            for (String k : s.level.keySet()) {
                out.set(k + ".level", s.level(k));
                out.set(k + ".xp", s.xp(k));
            }
            for (String k : s.xp.keySet()) if (!s.level.containsKey(k)) out.set(k + ".xp", s.xp(k));
        }
    };
}
