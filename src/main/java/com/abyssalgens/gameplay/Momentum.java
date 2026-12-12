package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.enchant.Enchant;
import com.abyssalgens.tool.ToolMode;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Momentum enchant: each tool builds its own momentum while it is used. Time only counts while
 * actions keep coming (gaps up to GAP_MS), it pauses during longer breaks, and it resets after
 * momentum-reset-minutes without using that tool. Full momentum (power minutes) = 1 + value x level.
 */
public final class Momentum {

    /** Two actions closer than this count as "still going". Long enough for fishing bites. */
    private static final long GAP_MS = 45_000;

    private static final class State {
        long active;   // ms of activity built up
        long last;     // last action
    }

    private final AbyssalGens plugin;
    private final Map<UUID, Map<ToolMode, State>> states = new HashMap<>();

    public Momentum(AbyssalGens plugin) {
        this.plugin = plugin;
        load();
    }

    // ------------------------------------------------------------------ kept over a restart

    private java.io.File file() {
        return new java.io.File(plugin.getDataFolder(), "momentum.yml");
    }

    /** On shutdown: everyone's momentum is written down, with the time the server went off. */
    public void save() {
        org.bukkit.configuration.file.YamlConfiguration y = new org.bukkit.configuration.file.YamlConfiguration();
        long now = System.currentTimeMillis();
        y.set("saved-at", now);
        double reset = plugin.enchants() == null ? 5 : plugin.enchants().momentumResetMinutes();
        for (Map.Entry<UUID, Map<ToolMode, State>> e : states.entrySet()) {
            for (Map.Entry<ToolMode, State> t : e.getValue().entrySet()) {
                State s = t.getValue();
                if (s.active <= 0 || now - s.last > reset * 60_000) continue; // already reset
                String path = "players." + e.getKey() + "." + t.getKey().name();
                y.set(path + ".active", s.active);
                y.set(path + ".last", s.last);
            }
        }
        try {
            y.save(file());
        } catch (java.io.IOException ex) {
            plugin.getLogger().warning("Couldn't save momentum.yml: " + ex.getMessage());
        }
    }

    /** On startup: momentum comes back, and the time the server was off doesn't count toward its reset. */
    private void load() {
        java.io.File f = file();
        if (!f.exists()) return;
        org.bukkit.configuration.file.YamlConfiguration y = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(f);
        long downtime = Math.max(0, System.currentTimeMillis() - y.getLong("saved-at", System.currentTimeMillis()));
        org.bukkit.configuration.ConfigurationSection players = y.getConfigurationSection("players");
        int n = 0;
        if (players != null) for (String id : players.getKeys(false)) {
            UUID uuid;
            try { uuid = UUID.fromString(id); } catch (IllegalArgumentException ex) { continue; }
            org.bukkit.configuration.ConfigurationSection tools = players.getConfigurationSection(id);
            if (tools == null) continue;
            for (String mode : tools.getKeys(false)) {
                ToolMode m;
                try { m = ToolMode.valueOf(mode); } catch (IllegalArgumentException ex) { continue; }
                State s = new State();
                s.active = tools.getLong(mode + ".active");
                s.last = tools.getLong(mode + ".last") + downtime;
                states.computeIfAbsent(uuid, k -> new EnumMap<>(ToolMode.class)).put(m, s);
                n++;
            }
        }
        // read once: momentum only carries over a restart, never an older file
        if (!f.delete()) f.deleteOnExit();
        if (n > 0) plugin.getLogger().info("Momentum kept over the restart for " + n + " tool(s).");
    }

    /** Called on every action with this tool. */
    public void tick(UUID id, ToolMode mode) {
        long now = System.currentTimeMillis();
        State s = states.computeIfAbsent(id, k -> new EnumMap<>(ToolMode.class)).computeIfAbsent(mode, k -> new State());
        long gap = s.last == 0 ? 0 : now - s.last;
        if (gap > plugin.enchants().momentumResetMinutes() * 60_000) s.active = 0;
        else if (gap <= GAP_MS) s.active += gap;
        s.last = now;
    }

    /** 0..1: how far the momentum has built up (0 if reset by now). */
    public double progress(UUID id, ToolMode mode) {
        Enchant e = plugin.enchants().momentum(mode);
        Map<ToolMode, State> map = states.get(id);
        State s = map == null ? null : map.get(mode);
        if (e == null || s == null) return 0;
        if (System.currentTimeMillis() - s.last > plugin.enchants().momentumResetMinutes() * 60_000) return 0;
        double full = Math.max(1, e.power()) * 60_000;
        return Math.min(1, s.active / full);
    }

    /** The multiplier on this tool's main reward right now (1 = none). */
    public double multiplier(PlayerData data, UUID id, ToolMode mode) {
        Enchant e = plugin.enchants().momentum(mode);
        if (e == null) return 1;
        int level = data.enchant(e.id());
        if (level <= 0) return 1;
        return 1 + e.value() * level * progress(id, mode);
    }

    /** Minutes of activity built up. */
    public double minutes(UUID id, ToolMode mode) {
        Enchant e = plugin.enchants().momentum(mode);
        return e == null ? 0 : progress(id, mode) * Math.max(1, e.power());
    }

    /** Admin: sets this tool's momentum to a fraction (0..1) of full, starting now. False if the tool has no Momentum enchant. */
    public boolean set(UUID id, ToolMode mode, double fraction) {
        Enchant e = plugin.enchants().momentum(mode);
        if (e == null) return false;
        State s = states.computeIfAbsent(id, k -> new EnumMap<>(ToolMode.class)).computeIfAbsent(mode, k -> new State());
        s.active = Math.round(Math.max(0, Math.min(1, fraction)) * Math.max(1, e.power()) * 60_000);
        s.last = System.currentTimeMillis();
        return true;
    }

    public void forget(UUID id) {
        states.remove(id);
    }
}
