package com.abyssalgens.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

/** A yml file in the plugin folder, copied from the jar on first run, with the jar copy as defaults. */
public final class ConfigFile {

    private final JavaPlugin plugin;
    private final String name;
    private final File file;
    private YamlConfiguration yaml = new YamlConfiguration();

    public ConfigFile(JavaPlugin plugin, String name) {
        this.plugin = plugin;
        this.name = name;
        this.file = new File(plugin.getDataFolder(), name);
    }

    /**
     * Like load(), but if the server's copy has a lower "version:" than the jar's, it is renamed to
     * name-old.yml and replaced by the jar copy (used when a file's layout changes completely).
     */
    public YamlConfiguration loadVersioned() {
        if (file.exists()) {
            int jarVersion = 1;
            try (InputStream in = plugin.getResource(name)) {
                if (in != null) jarVersion = YamlConfiguration.loadConfiguration(
                        new InputStreamReader(in, StandardCharsets.UTF_8)).getInt("version", 1);
            } catch (IOException ignored) {
                // keep 1
            }
            if (YamlConfiguration.loadConfiguration(file).getInt("version", 1) < jarVersion) {
                File backup = new File(plugin.getDataFolder(), name.replace(".yml", "-old.yml"));
                if ((!backup.exists() || backup.delete()) && file.renameTo(backup)) {
                    plugin.saveResource(name, true);
                    plugin.getLogger().info(name + " was replaced by the new version. Your old file is saved as " + backup.getName() + ".");
                }
            }
        }
        return load();
    }

    public YamlConfiguration load() {
        if (!file.exists()) plugin.saveResource(name, false);
        yaml = YamlConfiguration.loadConfiguration(file);
        try (InputStream in = plugin.getResource(name)) {
            if (in != null) {
                yaml.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)));
            }
        } catch (IOException ignored) {
            // defaults are optional
        }
        return yaml;
    }

    public YamlConfiguration get() {
        return yaml;
    }

    public void save() {
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save " + name, e);
        }
    }
}
