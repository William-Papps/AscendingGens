package com.abyssalgens.kit;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * When each player last claimed each kit (plugins/AscendingGens/kit-claims.yml). Saved straight after every claim
 * (written off the main thread, one write at a time, through a temp file), so a restart never resets a cooldown.
 * Kept apart from the player files, so /wipe doesn't reset kit cooldowns.
 */
public final class KitClaims {

    private final File file;
    private final Logger log;
    private final Map<UUID, Map<String, Long>> claims = new ConcurrentHashMap<>();
    private final Map<UUID, String> names = new ConcurrentHashMap<>();
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "AscendingGens-kit-claims");
        t.setDaemon(true);
        return t;
    });

    public KitClaims(File file, Logger log) {
        this.file = file;
        this.log = log;
    }

    public void load() {
        claims.clear();
        names.clear();
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection c = y.getConfigurationSection("claims");
        if (c != null) for (String k : c.getKeys(false)) {
            UUID id = uuid(k);
            ConfigurationSection per = c.getConfigurationSection(k);
            if (id == null || per == null) continue;
            Map<String, Long> map = new ConcurrentHashMap<>();
            for (String kit : per.getKeys(false)) map.put(kit, per.getLong(kit));
            claims.put(id, map);
        }
        ConfigurationSection n = y.getConfigurationSection("names");
        if (n != null) for (String k : n.getKeys(false)) {
            UUID id = uuid(k);
            if (id != null) names.put(id, n.getString(k, "?"));
        }
    }

    /** When this player last claimed this kit (ms), or null if never. */
    public Long last(UUID id, String kit) {
        Map<String, Long> map = claims.get(id);
        return map == null ? null : map.get(kit);
    }

    /** Every kit this player claimed and when. */
    public Map<String, Long> of(UUID id) {
        Map<String, Long> map = claims.get(id);
        return map == null ? Map.of() : Map.copyOf(map);
    }

    /** Records a claim and saves at once. */
    public void mark(UUID id, String name, String kit, long at) {
        claims.computeIfAbsent(id, k -> new ConcurrentHashMap<>()).put(kit, at);
        if (name != null) names.put(id, name);
        save();
    }

    /** Clears one kit (kit null = every kit). True if something was cleared. */
    public boolean reset(UUID id, String kit) {
        Map<String, Long> map = claims.get(id);
        if (map == null) return false;
        boolean changed = kit == null ? !map.isEmpty() : map.remove(kit) != null;
        if (kit == null) map.clear();
        if (map.isEmpty()) claims.remove(id);
        if (changed) save();
        return changed;
    }

    /** Builds the file now and writes it in the background (in order). */
    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(java.util.List.of("AscendingGens kit claims: when each player last claimed each kit (ms since 1970).",
                "Written by /kit. To reset someone: /kit reset <player> [kit|all]."));
        for (Map.Entry<UUID, Map<String, Long>> e : claims.entrySet()) {
            for (Map.Entry<String, Long> k : e.getValue().entrySet()) y.set("claims." + e.getKey() + "." + k.getKey(), k.getValue());
            String name = names.get(e.getKey());
            if (name != null) y.set("names." + e.getKey(), name);
        }
        String text = y.saveToString();
        if (io.isShutdown()) write(text);
        else io.execute(() -> write(text));
    }

    private void write(String text) {
        try {
            File dir = file.getAbsoluteFile().getParentFile();
            if (dir != null && !dir.exists() && !dir.mkdirs()) throw new IOException("can't create " + dir);
            File tmp = new File(dir, file.getName() + ".tmp");
            Files.writeString(tmp.toPath(), text, StandardCharsets.UTF_8);
            try {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not save " + file.getName(), e);
        }
    }

    /** Waits for pending writes (plugin disable). */
    public void flush() {
        io.shutdown();
        try {
            if (!io.awaitTermination(10, TimeUnit.SECONDS)) log.warning("Timed out saving " + file.getName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static UUID uuid(String s) {
        try { return UUID.fromString(s); } catch (IllegalArgumentException e) { return null; }
    }
}
