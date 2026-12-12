package com.abyssalgens.util;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every plugin teleport goes through here. A player with a passenger (the head tag rides the player)
 * can't be teleported to another world, so the tag is taken off first; RankDisplay puts it back
 * (or makes a new one in the new world) a moment later.
 * <p>
 * 30B: the first /is go after joining used to fail when the island's world had just been loaded: the teleport
 * waited for the chunk to load, and RankDisplay put the head tag back on the player meanwhile, so the cross-world
 * teleport was refused (the second try worked because the chunk was loaded by then). Now the target chunk is
 * loaded first, the tags are taken off right before the teleport, RankDisplay leaves the player alone while a
 * teleport is in flight, and a teleport refused because of a passenger is retried.
 */
public final class Teleports {

    private static final int RETRIES = 2;
    private static final Set<UUID> IN_FLIGHT = ConcurrentHashMap.newKeySet();

    private Teleports() {}

    /** True while a teleport for this player is waiting to happen (RankDisplay must not re-mount the tag). */
    public static boolean teleporting(Player player) {
        return IN_FLIGHT.contains(player.getUniqueId());
    }

    /** Takes the head tag (and any other display passenger) off the player. */
    public static void detachTags(Player player) {
        for (Entity passenger : player.getPassengers()) {
            if (passenger instanceof TextDisplay) player.removePassenger(passenger);
        }
        if (player.isInsideVehicle()) player.leaveVehicle();
    }

    /** Teleports the player; tells them (and the console) if it still fails. */
    public static void send(Plugin plugin, Player player, Location to) {
        if (to == null || to.getWorld() == null) {
            Text.send((com.abyssalgens.AbyssalGens) plugin, player, "<red>That place isn't loaded right now. Try again in a moment.");
            plugin.getLogger().warning("Teleport for " + player.getName() + " failed: the target world is not loaded.");
            return;
        }
        UUID id = player.getUniqueId();
        IN_FLIGHT.add(id);
        detachTags(player);
        // load the target chunk first, so the teleport itself happens at once
        to.getWorld().getChunkAtAsync(to.getBlockX() >> 4, to.getBlockZ() >> 4, true).whenComplete((chunk, error) ->
                plugin.getServer().getScheduler().runTask(plugin, () -> attempt(plugin, player, to, 0)));
    }

    private static void attempt(Plugin plugin, Player player, Location to, int tries) {
        UUID id = player.getUniqueId();
        if (!player.isOnline() || to.getWorld() == null) {
            IN_FLIGHT.remove(id);
            return;
        }
        detachTags(player);
        player.teleportAsync(to, PlayerTeleportEvent.TeleportCause.PLUGIN).thenAccept(ok ->
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (Boolean.TRUE.equals(ok)) {
                        IN_FLIGHT.remove(id);
                        return;
                    }
                    // refused because something rides the player (or they are in a vehicle): free them and try again
                    boolean ridden = player.isOnline() && (!player.getPassengers().isEmpty() || player.isInsideVehicle());
                    if (ridden && tries < RETRIES) {
                        plugin.getServer().getScheduler().runTaskLater(plugin, () -> attempt(plugin, player, to, tries + 1), 2L);
                        return;
                    }
                    IN_FLIGHT.remove(id);
                    if (!player.isOnline()) return;
                    Text.send((com.abyssalgens.AbyssalGens) plugin, player, "<red>Couldn't teleport you. Try again in a moment.");
                    plugin.getLogger().warning("Teleport for " + player.getName() + " to " + to.getWorld().getName() + " "
                            + to.getBlockX() + " " + to.getBlockY() + " " + to.getBlockZ()
                            + " was refused (another plugin cancelled it, or the player has passengers).");
                }));
    }
}
