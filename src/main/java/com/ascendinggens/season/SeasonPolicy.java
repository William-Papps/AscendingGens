package com.ascendinggens.season;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * What a season reset keeps and resets (season-reset.yml). Purchased entitlements are always kept, whatever the file
 * says; a system missing from the file is kept (never reset silently).
 */
public final class SeasonPolicy {

    /** Purchased entitlements: always kept. */
    public static final Set<String> PERMANENT = Set.of("celestial-jade", "store-rank", "gamepasses", "pet-slots", "afk-pads");

    /** Every system the reset knows how to keep or reset, in report order. */
    public static final List<String> SYSTEMS = List.of(
            "celestial-jade", "store-rank", "gamepasses", "pet-slots", "afk-pads",
            "cosmetics", "settings", "abilities", "tool-perks", "technique-mastery", "kit-claims", "global-boosters",
            "currencies", "prestige", "enchants", "tools", "domains", "generators", "pets", "armor", "rings", "crate-items",
            "milestones", "stats", "starter", "momentum", "runes", "dao", "essence", "mutations", "bloodlines", "companions",
            "artefacts", "constellations", "collection-log", "vault-contents", "inventories");

    /** Systems that live in the AscendingGens profile: system -> profile component keys. */
    public static final Map<String, List<String>> PROFILE_KEYS = Map.ofEntries(
            Map.entry("runes", List.of("runes")), Map.entry("dao", List.of("dao")), Map.entry("essence", List.of("essence")),
            Map.entry("mutations", List.of("mutations")), Map.entry("bloodlines", List.of("bloodlines")),
            Map.entry("companions", List.of("companions", "companion-strikes")), Map.entry("artefacts", List.of("artefacts")),
            Map.entry("constellations", List.of("constellations")), Map.entry("collection-log", List.of("collection")),
            Map.entry("technique-mastery", List.of("technique_mastery")));

    public record Entry(String system, boolean reset, boolean permanent, boolean review, String note) {}

    private final Map<String, Entry> entries;

    private SeasonPolicy(Map<String, Entry> entries) { this.entries = Collections.unmodifiableMap(entries); }

    public static SeasonPolicy load(YamlConfiguration y, Consumer<String> warn) {
        Map<String, Entry> out = new LinkedHashMap<>();
        ConfigurationSection s = y.getConfigurationSection("systems");
        for (String sys : SYSTEMS) {
            ConfigurationSection e = s == null ? null : s.getConfigurationSection(sys);
            boolean permanent = PERMANENT.contains(sys);
            String action = e == null ? "keep" : e.getString("action", "keep");
            if (e == null) warn.accept("season-reset.yml: '" + sys + "' is missing; it will be KEPT.");
            boolean reset = "reset".equalsIgnoreCase(action);
            if (!reset && !"keep".equalsIgnoreCase(action)) {
                warn.accept("season-reset.yml: '" + sys + "' has action '" + action + "' (keep or reset); it will be KEPT.");
            }
            if (reset && permanent) {
                warn.accept("season-reset.yml: '" + sys + "' is a purchased entitlement and is always KEPT (reset refused).");
                reset = false;
            }
            out.put(sys, new Entry(sys, reset, permanent, e != null && e.getBoolean("review", false), e == null ? "" : e.getString("note", "")));
        }
        if (s != null) for (String k : s.getKeys(false)) if (!out.containsKey(k)) warn.accept("season-reset.yml: unknown system '" + k + "' ignored.");
        return new SeasonPolicy(out);
    }

    public boolean resets(String system) { Entry e = entries.get(system); return e != null && e.reset(); }

    public Set<String> resetSystems() {
        Set<String> out = new LinkedHashSet<>();
        for (Entry e : entries.values()) if (e.reset()) out.add(e.system());
        return out;
    }

    public List<Entry> entries() { return new ArrayList<>(entries.values()); }

    /** Profile component keys to clear. */
    public Set<String> profileKeys() {
        Set<String> out = new LinkedHashSet<>();
        for (var e : PROFILE_KEYS.entrySet()) if (resets(e.getKey())) out.addAll(e.getValue());
        return out;
    }
}
