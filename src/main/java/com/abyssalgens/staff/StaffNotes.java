package com.abyssalgens.staff;

import com.abyssalgens.AbyssalGens;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/** Phase 33A: private staff notes per player, saved in plugins/AscendingGens/staff-notes.yml. */
public final class StaffNotes {

    /** One note. id is unique per player (the time it was written). */
    public record Note(long id, String by, String text) {}

    private final AbyssalGens plugin;
    private final File file;
    private final Map<UUID, List<Note>> notes = new ConcurrentHashMap<>();

    public StaffNotes(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "staff-notes.yml");
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection s = y.getConfigurationSection("notes");
        if (s == null) return;
        for (String k : s.getKeys(false)) {
            UUID id;
            try { id = UUID.fromString(k); } catch (IllegalArgumentException e) { continue; }
            List<Note> list = new ArrayList<>();
            for (Map<?, ?> m : s.getMapList(k)) {
                Object at = m.get("at");
                list.add(new Note(at instanceof Number n ? n.longValue() : 0, String.valueOf(m.get("by")), String.valueOf(m.get("text"))));
            }
            notes.put(id, list);
        }
    }

    /** Oldest first. */
    public List<Note> of(UUID id) {
        List<Note> list = notes.get(id);
        return list == null ? List.of() : List.copyOf(list);
    }

    public void add(UUID id, String by, String text) {
        long at = System.currentTimeMillis();
        List<Note> list = notes.computeIfAbsent(id, k -> new ArrayList<>());
        for (Note n : list) if (n.id() >= at) at = n.id() + 1;
        list.add(new Note(at, by, text));
        save();
    }

    public boolean remove(UUID id, long noteId) {
        List<Note> list = notes.get(id);
        if (list == null || !list.removeIf(n -> n.id() == noteId)) return false;
        save();
        return true;
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(List.of("AscendingGens staff notes (33A). Written in /staff -> player -> Staff Notes."));
        for (Map.Entry<UUID, List<Note>> e : notes.entrySet()) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Note n : e.getValue()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("at", n.id());
                m.put("by", n.by());
                m.put("text", n.text());
                out.add(m);
            }
            if (!out.isEmpty()) y.set("notes." + e.getKey(), out);
        }
        try {
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not save staff-notes.yml", ex);
        }
    }
}
