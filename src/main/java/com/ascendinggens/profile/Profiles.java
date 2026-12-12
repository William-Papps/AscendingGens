package com.ascendinggens.profile;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.io.File;

/** Paper lifecycle for the {@link ProfileStore}: load on join, save on quit, autosave dirty profiles every minute. */
public final class Profiles implements Listener {

    private final ProfileStore store;
    private int task = -1;

    public Profiles(Plugin plugin) {
        this.store = new ProfileStore(new File(plugin.getDataFolder(), "profiles"), plugin.getLogger());
        Bukkit.getPluginManager().registerEvents(this, plugin);
        task = Bukkit.getScheduler().runTaskTimer(plugin, store::saveDirty, 1200L, 1200L).getTaskId();
        for (var p : Bukkit.getOnlinePlayers()) store.load(p.getUniqueId());   // /reload safety
    }

    public ProfileStore store() { return store; }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent e) { store.load(e.getPlayer().getUniqueId()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) { store.unload(e.getPlayer().getUniqueId()); }

    public void shutdown() {
        if (task != -1) Bukkit.getScheduler().cancelTask(task);
        store.saveAll();
    }
}
