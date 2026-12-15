package com.abyssalgens.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Brings an older config.yml up to date without touching the settings the owner changed. */
public final class ConfigUpgrade {

    private static final int CURRENT = 17;

    private ConfigUpgrade() {}

    public static void run(JavaPlugin plugin) {
        FileConfiguration config = plugin.getConfig();
        int version = config.getInt("config-version", 1);
        if (version >= CURRENT) return;

        YamlConfiguration jar;
        try (InputStream in = plugin.getResource("config.yml")) {
            if (in == null) return;
            jar = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (Exception e) {
            return;
        }
        if (version < 2) {
            // Rubies became Pearls, and the sidebar got a Multi line.
            if (config.contains("starting-balances.rubies")) {
                config.set("starting-balances.pearls", config.getDouble("starting-balances.rubies"));
                config.set("starting-balances.rubies", null);
            }
        }
        // v3: XP shown next to Prestige, one "Multi" line. v4: real Levels ("Lvl <level>").
        if (version < 4) config.set("scoreboard.lines", jar.getStringList("scoreboard.lines"));
        // v5: resource pack section
        if (!config.isConfigurationSection("resource-pack") && jar.isConfigurationSection("resource-pack")) {
            for (String key : jar.getConfigurationSection("resource-pack").getKeys(false)) {
                config.set("resource-pack." + key, jar.get("resource-pack." + key));
            }
        }
        // v6: Shards (starting balance + a sidebar line under Pearls)
        if (version < 6) {
            if (!config.contains("starting-balances.shards")) config.set("starting-balances.shards", 0);
            java.util.List<String> lines = new java.util.ArrayList<>(config.getStringList("scoreboard.lines"));
            boolean has = lines.stream().anyMatch(l -> l.contains("<shards>"));
            if (!has) {
                int at = -1;
                for (int i = 0; i < lines.size(); i++) if (lines.get(i).contains("<pearls>")) at = i + 1;
                String line = "<#FF5C8A>❖ <gray>Soul Shards: <#FF5C8A><shards>";
                if (lines.size() < 15) { // the sidebar holds 15 lines at most
                    if (at < 0) lines.add(line); else lines.add(at, line);
                    config.set("scoreboard.lines", lines);
                }
            }
        }
        // v7: new server address on the sidebar
        if (version < 7) {
            java.util.List<String> lines = new java.util.ArrayList<>(config.getStringList("scoreboard.lines"));
            lines.replaceAll(l -> l.replace("abyssalgens.minehut.gg", "abyssalxgens.minehut.gg"));
            config.set("scoreboard.lines", lines);
        }
        // v8: new players (and /wipe) start with 25k Money
        if (version < 8 && config.getDouble("starting-balances.money", 0) < 25000) config.set("starting-balances.money", 25000);
        // v9 (22C): your Island Top place and trophies on the sidebar, in place of the blank line under Multi
        if (version < 9) {
            java.util.List<String> lines = new java.util.ArrayList<>(config.getStringList("scoreboard.lines"));
            if (lines.stream().noneMatch(l -> l.contains("<istop_place>") || l.contains("<istop_trophies>"))) {
                String line = "<dark_gray>▪ <gray>Is Top: <gold><istop_place> <dark_gray>| <gold>🏆 <istop_trophies>";
                int multi = -1;
                for (int i = 0; i < lines.size(); i++) if (lines.get(i).contains("<money_multi>")) multi = i;
                int blank = -1;
                for (int i = Math.max(0, multi); i < lines.size(); i++) if (lines.get(i).isBlank()) { blank = i; break; }
                if (blank >= 0) lines.set(blank, line);
                else if (lines.size() < 15) lines.add(multi >= 0 ? multi + 1 : lines.size(), line);
                else plugin.getLogger().warning("config.yml: the sidebar is full, so the Island Top line was not added. "
                        + "Use <istop_place> and <istop_trophies> in scoreboard.lines to add it yourself.");
                config.set("scoreboard.lines", lines);
            }
        }
        // v10: the staff sections (26A staff-tools, 33A-33D staff-suite + reports) were never added to older files.
        // Add every missing key with its comments; keys the owner already has keep their values.
        // v11: v10 checked contains() with the jar defaults counted, so nothing was added. Run it again for real.
        if (version < 11) {
            for (String section : new String[]{"staff-tools", "staff-suite", "reports"}) addMissing(config, jar, section);
        }
        // v12 (34): ranks come from LuckPerms; rank-display.plugin-tag-fallback
        // v13 (35): rank-display.cosmetics-recolor (addMissing only adds the new key)
        // v14 (36): rank-display.animate
        if (version < 14) addMissing(config, jar, "rank-display");
        // v15 (42): the fish chances, Pearls and names were only code defaults; write them out so they can be changed
        if (version < 15) addMissing(config, jar, "fishing-luck");
        // v16 (45): the textured sidebar. Its switch, and the owner's Currencies / server address lines get the
        // [header] / [center] markers (they only matter while the texture is on)
        if (version < 16) {
            addMissing(config, jar, "scoreboard.texture");
            java.util.List<String> lines = new java.util.ArrayList<>(config.getStringList("scoreboard.lines"));
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line.stripLeading().startsWith("[")) continue;
                String plain = line.replaceAll("<[^>]*>", "").trim();
                if (plain.equalsIgnoreCase("Currencies")) lines.set(i, "[header]" + line);
                else if (plain.toLowerCase(java.util.Locale.ROOT).endsWith(".minehut.gg") && !plain.contains(" ")) lines.set(i, "[center]" + line);
            }
            config.set("scoreboard.lines", lines);
        }
        // v17: the currency lines get a <col> after their icon so the currency names line up
        if (version < 17) {
            java.util.List<String> lines = new java.util.ArrayList<>(config.getStringList("scoreboard.lines"));
            java.util.regex.Pattern currency = java.util.regex.Pattern.compile("<(money|tokens|pearls|shards|credits)>");
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line.contains("<col>") || !currency.matcher(line).find()) continue;
                java.util.regex.Matcher icon = java.util.regex.Pattern.compile("^((?:<[^>]*>)*[^<\\s]+) ").matcher(line);
                if (icon.find()) lines.set(i, icon.group(1) + "<col>" + line.substring(icon.end()));
            }
            config.set("scoreboard.lines", lines);
        }
        config.set("config-version", CURRENT);
        plugin.saveConfig();
        plugin.getLogger().info("config.yml was updated to version " + CURRENT + ".");
    }

    /** Copies every key under {@code path} that the jar has and the file doesn't, comments included. */
    private static void addMissing(FileConfiguration config, YamlConfiguration jar, String path) {
        if (!jar.contains(path)) return;
        java.util.List<String> keys = new java.util.ArrayList<>();
        keys.add(path);
        if (jar.isConfigurationSection(path)) {
            for (String key : jar.getConfigurationSection(path).getKeys(true)) keys.add(path + "." + key);
        }
        for (String full : keys) { // parents come before their children
            if (config.contains(full, true)) continue; // true = ignore the jar defaults Bukkit layers underneath
            if (jar.isConfigurationSection(full)) config.createSection(full);
            else config.set(full, jar.get(full));
            copyComments(config, jar, full);
        }
    }

    private static void copyComments(FileConfiguration config, YamlConfiguration jar, String path) {
        try {
            config.setComments(path, jar.getComments(path));
            config.setInlineComments(path, jar.getInlineComments(path));
        } catch (Throwable ignored) {
            // comments are nice to have only
        }
    }
}
