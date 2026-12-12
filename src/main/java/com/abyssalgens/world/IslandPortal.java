package com.abyssalgens.world;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.island.Island;
import com.abyssalgens.util.Text;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

/** Walking onto the purple pad at spawn (spawn-world.portal in config.yml) sends you to your island. */
public final class IslandPortal implements Listener {

    private final AbyssalGens plugin;

    public IslandPortal(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    // the portal spot, read from config.yml once (again after a reload), not on every step
    private Object readFrom;
    private int readTick;
    private boolean has;
    private int px, py, pz;
    private String world = "spawn";

    private boolean onPad(Location loc) {
        var config = plugin.getConfig();
        int now = org.bukkit.Bukkit.getCurrentTick();
        if (readFrom != config || now - readTick > 100 || now < readTick) { // also picks up /abyss buildspawn
            readFrom = config;
            readTick = now;
            ConfigurationSection p = config.getConfigurationSection("spawn-world.portal");
            has = p != null;
            if (has) {
                px = p.getInt("x");
                py = p.getInt("y");
                pz = p.getInt("z");
            }
            world = config.getString("spawn-world.name", "spawn");
        }
        if (!has || !loc.getWorld().getName().equals(world)) return false;
        return Math.abs(loc.getBlockX() - px) <= 1 && Math.abs(loc.getBlockZ() - pz) <= 1
                && loc.getBlockY() >= py && loc.getBlockY() <= py + 2;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo(), from = event.getFrom();
        if (to.getBlockX() == from.getBlockX() && to.getBlockY() == from.getBlockY() && to.getBlockZ() == from.getBlockZ()) return;
        if (!onPad(to) || onPad(from)) return; // only when stepping onto the pad
        Player player = event.getPlayer();
        Island island = plugin.islands().islandOf(player.getUniqueId());
        if (island == null) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.8f);
            Text.send(plugin, player, "<gray>You don't have an island yet! Make one with <#00E5FF>/is create <name><gray>.");
            return;
        }
        if (plugin.islands().isBusy(island)) {
            Text.send(plugin, player, "<gray>Your island is still being set up, one moment...");
            return;
        }
        player.playSound(player.getLocation(), Sound.BLOCK_PORTAL_TRAVEL, 0.25f, 1.6f);
        com.abyssalgens.util.Teleports.send(plugin, player, plugin.islands().home(island));
    }
}
