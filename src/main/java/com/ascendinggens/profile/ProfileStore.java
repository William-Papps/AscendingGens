package com.ascendinggens.profile;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * Shared persistence for AscendingGens systems: one YAML file per player ({@code profiles/<uuid>.yml}) holding one
 * section per {@link ProfileComponent}. Pure Java + Bukkit config API (no server needed), so it is unit tested.
 *
 * <ul>
 *   <li>Writes are atomic (temp file + move); the previous good file is kept as {@code <uuid>.yml.bak}.</li>
 *   <li>A file that can't be parsed is moved aside as {@code <uuid>.yml.corrupt-<time>} and the backup is tried; if
 *   that fails too the player starts fresh for those systems (logged loudly). Nothing is silently overwritten.</li>
 *   <li>Profiles load on join, save on quit, on autosave (dirty only) and on shutdown.</li>
 *   <li>{@code schema} records the profile format version for future migrations.</li>
 * </ul>
 */
public final class ProfileStore {

    public static final int SCHEMA = 1;

    private final File dir;
    private final Logger log;
    private final Map<String, ProfileComponent<?>> components = new LinkedHashMap<>();
    private final Map<UUID, Map<String, Object>> loaded = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> dirty = new ConcurrentHashMap<>();

    public ProfileStore(File dir, Logger log) {
        this.dir = dir;
        this.log = log;
    }

    public <S> void register(ProfileComponent<S> component) {
        if (components.putIfAbsent(component.key(), component) != null) {
            throw new IllegalStateException("profile component " + component.key() + " registered twice");
        }
    }

    public boolean isLoaded(UUID id) { return loaded.containsKey(id); }

    /** Diagnostics: {profiles in memory, profiles with unsaved changes}. */
    public int[] counts() { return new int[]{loaded.size(), (int) dirty.values().stream().filter(Boolean::booleanValue).count()}; }

    /** The player's state for a component (loads the profile if needed, e.g. for an offline player). */
    @SuppressWarnings("unchecked")
    public <S> S state(UUID id, ProfileComponent<S> component) {
        Map<String, Object> states = loaded.computeIfAbsent(id, this::readAll);
        return (S) states.computeIfAbsent(component.key(), k -> component.fresh());
    }

    /** Marks a player's profile as changed (it is written on the next autosave / quit). */
    public void markDirty(UUID id) { dirty.put(id, true); }

    /** Changes a state and marks it dirty in one step. */
    public <S> void edit(UUID id, ProfileComponent<S> component, Consumer<S> change) {
        change.accept(state(id, component));
        markDirty(id);
    }

    public void load(UUID id) { loaded.computeIfAbsent(id, this::readAll); }

    /** Writes and forgets a player (on quit). */
    public void unload(UUID id) {
        save(id);
        loaded.remove(id);
        dirty.remove(id);
    }

    /** Writes every dirty profile. Returns how many were written. */
    public int saveDirty() {
        int n = 0;
        for (UUID id : List.copyOf(dirty.keySet())) {
            if (save(id)) n++;
        }
        return n;
    }

    public void saveAll() {
        for (UUID id : List.copyOf(loaded.keySet())) save(id);
    }

    /**
     * Saves the player's profile and copies it to profiles/backups/&lt;uuid&gt;-&lt;time&gt;.yml (before resets, wipes,
     * restores). Returns the backup file, or null when there was nothing to back up.
     */
    public File backup(UUID id) {
        save(id);
        File f = file(id);
        if (!f.exists()) return null;
        try {
            File b = new File(dir, "backups/" + id + "-" + System.currentTimeMillis() + ".yml");
            java.nio.file.Files.createDirectories(b.getParentFile().toPath());
            java.nio.file.Files.copy(f.toPath(), b.toPath());
            return b;
        } catch (IOException e) {
            log.warning("Profile backup failed for " + id + ": " + e.getMessage());
            return null;
        }
    }

    /** Forgets a player's in-memory state without saving (after a restore, the file is read again on next use). */
    public void wipeMemory(UUID id) {
        loaded.remove(id);
        dirty.remove(id);
    }

    /** Forgets a player's in-memory state without saving (admin reset); the file is deleted too. */
    public void wipe(UUID id) {
        loaded.remove(id);
        dirty.remove(id);
        File f = file(id);
        if (f.exists() && !f.delete()) log.warning("Could not delete " + f);
        // and the last-good copy: otherwise the next load would fall back to it and restore the wiped profile
        File bak = new File(dir, id + ".yml.bak");
        if (bak.exists() && !bak.delete()) log.warning("Could not delete " + bak);
    }

    /**
     * Season reset: clears these component sections for one player (online or not) and writes the profile. The
     * last-good copy (.bak) is replaced by the new file too, so a later fallback can't bring the old season back.
     * Returns false if the profile couldn't be written.
     */
    public boolean resetComponents(UUID id, java.util.Set<String> keys) {
        Map<String, Object> states = loaded.computeIfAbsent(id, this::readAll);
        for (String k : keys) states.remove(k);
        dirty.put(id, true);
        if (!save(id)) return false;
        File f = file(id), bak = new File(dir, id + ".yml.bak");
        try {
            if (f.exists()) Files.copy(f.toPath(), bak.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.warning("Could not refresh " + bak.getName() + ": " + e.getMessage());
        }
        return true;
    }

    // ------------------------------------------------------------------ io

    File file(UUID id) { return new File(dir, id + ".yml"); }

    private Map<String, Object> readAll(UUID id) {
        Map<String, Object> states = new ConcurrentHashMap<>();
        YamlConfiguration y = parse(file(id), id);
        if (y == null) y = parse(new File(dir, id + ".yml.bak"), id);
        if (y == null) y = new YamlConfiguration();
        for (ProfileComponent<?> c : components.values()) {
            try {
                Object s = c.read(y.getConfigurationSection(c.key()));
                if (s != null) states.put(c.key(), s);
            } catch (RuntimeException e) {
                log.severe("profiles/" + id + ".yml: section '" + c.key() + "' is unreadable (" + e + "); that system starts fresh for this player.");
            }
        }
        return states;
    }

    private YamlConfiguration parse(File f, UUID id) {
        if (!f.exists()) return null;
        try {
            YamlConfiguration y = new YamlConfiguration();
            y.load(f);
            return y;
        } catch (Exception e) {
            File aside = new File(dir, f.getName() + ".corrupt-" + System.currentTimeMillis());
            log.severe("Profile " + f.getName() + " can't be read (" + e.getMessage() + "); moved to " + aside.getName());
            if (!f.renameTo(aside)) log.severe("... and could not be moved aside");
            return null;
        }
    }

    /** Writes one player's profile atomically. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public boolean save(UUID id) {
        Map<String, Object> states = loaded.get(id);
        if (states == null) return false;
        YamlConfiguration y = new YamlConfiguration();
        y.set("schema", SCHEMA);
        y.set("saved", System.currentTimeMillis());
        for (ProfileComponent c : components.values()) {
            Object s = states.get(c.key());
            if (s == null) continue;
            ConfigurationSection sec = y.createSection(c.key());
            c.write(s, sec);
        }
        try {
            Files.createDirectories(dir.toPath());
            File target = file(id), tmp = new File(dir, id + ".yml.tmp");
            Files.writeString(tmp.toPath(), y.saveToString(), StandardCharsets.UTF_8);
            if (target.exists()) Files.copy(target.toPath(), new File(dir, id + ".yml.bak").toPath(), StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicNotSupported) {
                Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            dirty.remove(id);
            return true;
        } catch (IOException e) {
            log.severe("Could not save profile " + id + ": " + e.getMessage());
            return false;
        }
    }
}
