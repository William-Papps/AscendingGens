package com.abyssalgens.staff;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Phase 33B: punishment categories with their escalation ladders (punish.yml). */
public final class PunishCategories {

    /** One rung of a ladder. length: ms, 0 = permanent, -1 = none (WARN / KICK). */
    public record Step(String action, long length) {
        public String describe() {
            return switch (action) {
                case "WARN" -> "Warning";
                case "KICK" -> "Kick";
                default -> (action.equals("MUTE") ? "Mute" : "Ban") + " "
                        + (length == 0 ? "(permanent)" : "for " + StaffTools.formatDuration(length));
            };
        }
    }

    public record Category(String id, String name, Material icon, String color, String description, String reason, List<Step> steps) {
        /** The step for a player who already has this many offenses here (past the end, the last step repeats). */
        public Step next(int previous) {
            return steps.get(Math.min(previous, steps.size() - 1));
        }
    }

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private final Map<String, Category> categories = new LinkedHashMap<>();
    private int forgetDays = 90;

    public PunishCategories(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "punish.yml");
        load();
    }

    public void load() {
        YamlConfiguration y = file.loadVersioned();
        categories.clear();
        forgetDays = Math.max(0, y.getInt("forget-after-days", 90));
        ConfigurationSection cs = y.getConfigurationSection("categories");
        if (cs == null) return;
        for (String id : cs.getKeys(false)) {
            ConfigurationSection c = cs.getConfigurationSection(id);
            if (c == null) continue;
            List<Step> steps = new ArrayList<>();
            for (Map<?, ?> m : c.getMapList("steps")) {
                String action = String.valueOf(m.get("action")).toUpperCase(Locale.ROOT);
                if (!List.of("WARN", "KICK", "MUTE", "BAN").contains(action)) {
                    plugin.getLogger().warning("punish.yml " + id + ": unknown action '" + action + "' (WARN, KICK, MUTE or BAN).");
                    continue;
                }
                long length = -1;
                if (action.equals("MUTE") || action.equals("BAN")) {
                    Object d = m.get("duration");
                    length = d == null ? 0 : StaffTools.parseDuration(String.valueOf(d));
                    if (length < 0) {
                        plugin.getLogger().warning("punish.yml " + id + ": bad duration '" + d + "', using permanent.");
                        length = 0;
                    }
                }
                steps.add(new Step(action, length));
            }
            if (steps.isEmpty()) {
                plugin.getLogger().warning("punish.yml: category " + id + " has no steps - skipped.");
                continue;
            }
            Material icon = Material.matchMaterial(c.getString("icon", "PAPER"));
            String key = id.toLowerCase(Locale.ROOT);
            categories.put(key, new Category(key, c.getString("name", id), icon == null || !icon.isItem() ? Material.PAPER : icon,
                    c.getString("color", "#FF5252"), c.getString("description", ""), c.getString("reason", c.getString("name", id)),
                    Collections.unmodifiableList(steps)));
        }
    }

    public List<Category> all() { return List.copyOf(categories.values()); }
    public Category get(String id) { return categories.get(id); }

    /** Offenses older than this (ms) don't count. 0 = forever. */
    public long forgetAfterMs() { return forgetDays * 86_400_000L; }
}
