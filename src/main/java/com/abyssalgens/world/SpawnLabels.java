package com.abyssalgens.world;

import com.abyssalgens.AbyssalGens;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * The zone labels a spawn build places (SpawnBuilder) are persistent text displays. A rebuild removes the old ones it
 * can see, but a chunk's entities load a moment after the chunk, so a label from an earlier build could survive next to
 * the new one (two texts printed over each other). Each build stamps its labels and remembers the stamp
 * (spawn-world.label-build); a label with another stamp is removed when its chunk loads.
 */
public final class SpawnLabels implements Listener {

    static final String CONFIG = "spawn-world.label-build";

    private final AbyssalGens plugin;
    private final NamespacedKey label, build;

    public SpawnLabels(AbyssalGens plugin) {
        this.plugin = plugin;
        this.label = new NamespacedKey(plugin, "spawn_label");
        this.build = new NamespacedKey(plugin, "spawn_label_build");
    }

    static NamespacedKey buildKey(AbyssalGens plugin) { return new NamespacedKey(plugin, "spawn_label_build"); }

    /** True for a spawn label that belongs to an earlier build than the current one. */
    boolean stale(Entity e) {
        if (!(e instanceof TextDisplay) || !e.getPersistentDataContainer().has(label, PersistentDataType.BYTE)) return false;
        long current = plugin.getConfig().getLong(CONFIG, 0);
        if (current == 0) return false;      // built before stamps existed: nothing to compare against
        Long stamp = e.getPersistentDataContainer().get(build, PersistentDataType.LONG);
        return stamp == null || stamp != current;
    }

    @EventHandler
    public void onLoad(EntitiesLoadEvent event) {
        for (Entity e : event.getEntities()) {
            if (stale(e)) Bukkit.getScheduler().runTask(plugin, e::remove);
        }
    }
}
