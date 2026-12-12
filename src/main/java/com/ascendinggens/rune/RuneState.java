package com.ascendinggens.rune;

import com.ascendinggens.profile.ProfileComponent;
import org.bukkit.configuration.ConfigurationSection;

import java.util.HashMap;
import java.util.Map;

/** One player's runes (profile section "runes"). */
public final class RuneState {
    /** energy towards the next stored roll */
    public double energy;
    /** rolls banked, waiting to be used */
    public long rolls;
    /** lifetime rolls used (family unlocks, Dao of Fate) */
    public long totalRolls;
    /** rolls since the last pity-rarity-or-better rune */
    public long sincePity;
    public boolean auto;
    /** upgrade key -> level */
    public final Map<String, Integer> upgrades = new HashMap<>();
    /** "family.rarity" -> copies owned */
    public final Map<String, Long> copies = new HashMap<>();

    public int level(String upgrade) { return upgrades.getOrDefault(upgrade, 0); }

    public long copies(String family, String rarity) { return copies.getOrDefault(family + "." + rarity, 0L); }

    public static final ProfileComponent<RuneState> COMPONENT = new ProfileComponent<>() {
        @Override public String key() { return "runes"; }

        @Override public RuneState fresh() { return new RuneState(); }

        @Override public RuneState read(ConfigurationSection in) {
            RuneState s = new RuneState();
            if (in == null) return s;
            s.energy = Math.max(0, in.getDouble("energy"));
            s.rolls = Math.max(0, in.getLong("rolls"));
            s.totalRolls = Math.max(0, in.getLong("total-rolls"));
            s.sincePity = Math.max(0, in.getLong("since-pity"));
            s.auto = in.getBoolean("auto");
            ConfigurationSection u = in.getConfigurationSection("upgrades");
            if (u != null) for (String k : u.getKeys(false)) s.upgrades.put(k, Math.max(0, u.getInt(k)));
            ConfigurationSection c = in.getConfigurationSection("copies");
            if (c != null) for (String fam : c.getKeys(false)) {
                ConfigurationSection f = c.getConfigurationSection(fam);
                if (f == null) continue;
                for (String rar : f.getKeys(false)) {
                    long n = f.getLong(rar);
                    if (n > 0) s.copies.put(fam + "." + rar, n);
                }
            }
            return s;
        }

        @Override public void write(RuneState s, ConfigurationSection out) {
            out.set("energy", s.energy);
            out.set("rolls", s.rolls);
            out.set("total-rolls", s.totalRolls);
            out.set("since-pity", s.sincePity);
            out.set("auto", s.auto);
            s.upgrades.forEach((k, v) -> out.set("upgrades." + k, v));
            s.copies.forEach((k, v) -> {
                int dot = k.indexOf('.');
                if (dot > 0) out.set("copies." + k.substring(0, dot) + "." + k.substring(dot + 1), v);
            });
        }
    };
}
