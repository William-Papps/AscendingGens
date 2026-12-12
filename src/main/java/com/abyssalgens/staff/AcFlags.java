package com.abyssalgens.staff;

import com.abyssalgens.AbyssalGens;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Phase 33C: anti-cheat flags kept per player for staff review (profile -> Anti-Cheat, panel -> Anti-Cheat).
 * Every time a player goes over a check's alert level it's recorded here, even when the chat alert was held back.
 * Saved in anticheat-flags.yml every minute when something changed.
 */
public final class AcFlags {

    public record Flag(String check, double vl, String detail, long at, String world, int x, int y, int z) {}

    /** A flag plus whose it was, for the server-wide list. */
    public record Owned(UUID id, String name, Flag flag) {}

    private static final int PER_PLAYER = 50;

    private final AbyssalGens plugin;
    private final File file;
    private final Map<UUID, List<Flag>> flags = new ConcurrentHashMap<>();
    private final Map<UUID, String> names = new ConcurrentHashMap<>();
    private volatile boolean dirty;
    private BukkitTask task;

    public AcFlags(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "anticheat-flags.yml");
        load();
    }

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection s = y.getConfigurationSection("players");
        if (s == null) return;
        for (String k : s.getKeys(false)) {
            UUID id;
            try { id = UUID.fromString(k); } catch (IllegalArgumentException e) { continue; }
            names.put(id, s.getString(k + ".name", "?"));
            List<Flag> list = Collections.synchronizedList(new ArrayList<>());
            for (Map<?, ?> m : s.getMapList(k + ".flags")) {
                list.add(new Flag(str(m.get("check")), dbl(m.get("vl")), str(m.get("detail")), (long) dbl(m.get("at")),
                        str(m.get("world")), (int) dbl(m.get("x")), (int) dbl(m.get("y")), (int) dbl(m.get("z"))));
            }
            flags.put(id, list);
        }
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> { if (dirty) save(false); }, 1200L, 1200L);
    }

    public void stop() {
        if (task != null) task.cancel();
        if (dirty) save(true);
    }

    /** Called by the anti-cheat on the main thread. */
    public void record(Player p, String check, double vl, String detail) {
        Location l = p.getLocation();
        names.put(p.getUniqueId(), p.getName());
        List<Flag> list = flags.computeIfAbsent(p.getUniqueId(), k -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (list) {
            // the same check again within 10 seconds just updates the last entry (no spam)
            if (!list.isEmpty()) {
                Flag last = list.get(list.size() - 1);
                if (last.check().equals(check) && System.currentTimeMillis() - last.at() < 10_000) {
                    list.set(list.size() - 1, new Flag(check, Math.max(vl, last.vl()), detail, last.at(),
                            last.world(), last.x(), last.y(), last.z()));
                    dirty = true;
                    return;
                }
            }
            list.add(new Flag(check, vl, detail, System.currentTimeMillis(),
                    l.getWorld() == null ? "?" : l.getWorld().getName(), l.getBlockX(), l.getBlockY(), l.getBlockZ()));
            while (list.size() > PER_PLAYER) list.remove(0);
        }
        dirty = true;
    }

    /** Newest first. */
    public List<Flag> of(UUID id) {
        List<Flag> list = flags.get(id);
        if (list == null) return List.of();
        List<Flag> out;
        synchronized (list) { out = new ArrayList<>(list); }
        Collections.reverse(out);
        return out;
    }

    /** Every player's flags since this time, newest first. */
    public List<Owned> recent(long since) {
        List<Owned> out = new ArrayList<>();
        for (Map.Entry<UUID, List<Flag>> e : flags.entrySet()) {
            synchronized (e.getValue()) {
                for (Flag f : e.getValue()) if (f.at() >= since) out.add(new Owned(e.getKey(), names.getOrDefault(e.getKey(), "?"), f));
            }
        }
        out.sort((a, b) -> Long.compare(b.flag().at(), a.flag().at()));
        return out;
    }

    public void clear(UUID id) {
        if (flags.remove(id) != null) dirty = true;
    }

    private void save(boolean sync) {
        dirty = false;
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(List.of("AscendingGens anti-cheat flags for staff review (33C). Last " + PER_PLAYER + " per player."));
        for (Map.Entry<UUID, List<Flag>> e : flags.entrySet()) {
            List<Map<String, Object>> out = new ArrayList<>();
            synchronized (e.getValue()) {
                for (Flag f : e.getValue()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("check", f.check());
                    m.put("vl", Math.round(f.vl() * 10) / 10.0);
                    m.put("detail", f.detail());
                    m.put("at", f.at());
                    m.put("world", f.world());
                    m.put("x", f.x());
                    m.put("y", f.y());
                    m.put("z", f.z());
                    out.add(m);
                }
            }
            if (out.isEmpty()) continue;
            y.set("players." + e.getKey() + ".name", names.getOrDefault(e.getKey(), "?"));
            y.set("players." + e.getKey() + ".flags", out);
        }
        String text = y.saveToString();
        Runnable write = () -> {
            synchronized (file) {
                try {
                    Files.writeString(file.toPath(), text, StandardCharsets.UTF_8);
                } catch (IOException ex) {
                    plugin.getLogger().log(Level.WARNING, "Could not save anticheat-flags.yml", ex);
                }
            }
        };
        if (sync || !plugin.isEnabled()) write.run();
        else Bukkit.getScheduler().runTaskAsynchronously(plugin, write);
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o); }
    private static double dbl(Object o) { return o instanceof Number n ? n.doubleValue() : 0; }
}
