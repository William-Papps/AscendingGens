package com.ascendinggens.ui;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

/** What players read for the modifier stats of docs/STATS.md (configs and code use the short keys). */
public final class StatNames {

    private static final Map<String, String> NAMES = Map.ofEntries(
            Map.entry("money", "Spirit Stones"), Map.entry("tokens", "Qi"), Map.entry("pearls", "Spirit Pearls"),
            Map.entry("shards", "Soul Shards"), Map.entry("xp", "Insight"), Map.entry("rewards", "All rewards"),
            Map.entry("generator_value", "Generator value"), Map.entry("proc_chance", "Enchant chance"),
            Map.entry("mining", "Mining rewards"), Map.entry("farming", "Farming rewards"), Map.entry("fishing", "Fishing rewards"),
            Map.entry("afk_rewards", "AFK rewards"), Map.entry("essence_find", "Spirit Essence found"));

    private StatNames() {}

    /** "generator_value" -> "Generator value"; an unknown key is only tidied up ("rune_luck" -> "Rune luck"). */
    public static String of(String stat) {
        String name = NAMES.get(stat);
        if (name != null) return name;
        if (stat == null || stat.isEmpty()) return "";
        String s = stat.replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static String list(Collection<String> stats) {
        return stats.stream().map(StatNames::of).collect(Collectors.joining(", "));
    }
}
