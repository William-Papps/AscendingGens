package com.ascendinggens.ui;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Menu layouts (layouts.yml): where each named element of an AscendingGens menu sits. Code asks
 * {@code Layouts.slot("runes", "roll", 48)}; the default is used when the file has no entry. A list-valued entry is a
 * run of slots for repeated elements (families, ladder steps). The visual redesign changes this file, not the code.
 * Server overrides: plugins/AscendingGens/layouts.yml.
 */
public final class Layouts {

    private static YamlConfiguration yaml = new YamlConfiguration();

    private Layouts() {}

    public static void load(JavaPlugin plugin) {
        YamlConfiguration y = new YamlConfiguration();
        try (var in = plugin.getResource("layouts.yml")) {
            if (in != null) y = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (Exception e) {
            plugin.getLogger().warning("layouts.yml can't be read: " + e.getMessage());
        }
        File override = new File(plugin.getDataFolder(), "layouts.yml");
        if (override.exists()) {
            YamlConfiguration o = YamlConfiguration.loadConfiguration(override);
            for (String k : o.getKeys(true)) if (!o.isConfigurationSection(k)) y.set(k, o.get(k));
        }
        yaml = y;
    }

    /** For tests and tools. */
    public static void use(YamlConfiguration y) { yaml = y; }

    public static int slot(String menu, String element, int def) {
        return yaml.getInt(menu + "." + element, def);
    }

    public static List<Integer> slots(String menu, String element, List<Integer> def) {
        List<Integer> l = yaml.getIntegerList(menu + "." + element);
        return l.isEmpty() ? def : new ArrayList<>(l);
    }

    public static int rows(String menu, int def) {
        return Math.max(1, Math.min(6, yaml.getInt(menu + ".rows", def)));
    }
}
