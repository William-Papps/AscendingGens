package com.abyssalgens.world;

import com.abyssalgens.AbyssalGens;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * 29B: players who could fly (/fly) keep flying after a teleport. Changing worlds (spawn <-> islands) resets
 * flight for survival players, and some plugins turn it off on teleport, so it is turned back on a tick later.
 * Off with config.yml keep-flight-on-teleport: false.
 */
public final class FlightKeeper implements Listener {

    private final AbyssalGens plugin;

    public FlightKeeper(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        Player p = e.getPlayer();
        if (!p.getAllowFlight() || !plugin.getConfig().getBoolean("keep-flight-on-teleport", true)) return;
        boolean flying = p.isFlying();
        GameMode mode = p.getGameMode();
        Runnable restore = () -> {
            if (!p.isOnline() || p.isDead() || p.getGameMode() != mode || p.getAllowFlight()) return;
            p.setAllowFlight(true);
            if (flying) p.setFlying(true);
        };
        // twice: right after the teleport, and once more for plugins that turn it off a tick later
        Bukkit.getScheduler().runTaskLater(plugin, restore, 1);
        Bukkit.getScheduler().runTaskLater(plugin, restore, 5);
    }
}
