package com.abyssalgens.world;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.island.Island;
import com.abyssalgens.island.IslandManager;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 24F: nobody falls to their death when they join, and nobody loses their items.
 * <ul>
 *   <li>Island worlds are unloaded while empty, so a player who logged out on their island is put in the server's
 *   default world (the survival world) while their island loads, and could fall there. On join, anyone who is not
 *   in the spawn world, an island they can enter or a world in {@code safety.allowed-worlds} is moved to spawn
 *   at once. IslandListener still sends them back to their island spot a moment later.</li>
 *   <li>For {@code safety.join-protection-seconds} after joining, players take no damage at all.</li>
 *   <li>Falling into the void in any world that isn't an island (islands have their own rescue) sends the player
 *   to spawn instead of killing them.</li>
 *   <li>{@code safety.keep-inventory}: on death you keep your items and levels.</li>
 *   <li>Respawning in the survival world is redirected to spawn.</li>
 * </ul>
 */
public final class SafeJoin implements Listener {

    private final AbyssalGens plugin;
    private final Map<UUID, Long> joinedAt = new HashMap<>();

    public SafeJoin(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private IslandManager islands() {
        return plugin.islands();
    }

    private String spawnWorld() {
        return plugin.getConfig().getString("spawn-world.name", "spawn");
    }

    private Location spawn() {
        return islands() != null ? islands().spawn() : null;
    }

    /** Is this a world the player is allowed to be standing in when they join / respawn? */
    private boolean safeWorld(Player player, World world) {
        if (world == null) return false;
        if (world.getName().equals(spawnWorld())) return true;
        List<String> allowed = plugin.getConfig().getStringList("safety.allowed-worlds");
        if (allowed.contains(world.getName())) return true;
        IslandManager im = islands();
        if (im == null) return false;
        Island island = im.islandOfWorld(world);
        if (island != null) return im.canEnter(player, island);
        return world.getName().equals(im.settings().world) && player.hasPermission("abyssalgens.admin");
    }

    private boolean islandWorld(World world) {
        return islands() != null && islands().isIslandWorld(world);
    }

    // ================================================================= join

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        joinedAt.put(player.getUniqueId(), System.currentTimeMillis());
        player.setFallDistance(0);
        if (safeWorld(player, player.getWorld())) return;
        Location to = spawn();
        if (to == null || to.getWorld() == null || to.getWorld() == player.getWorld()) return;
        // a plain teleport during the join event: they're never seen standing in the survival world
        player.teleport(to);
        player.setFallDistance(0);
        player.setVelocity(new org.bukkit.util.Vector());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        joinedAt.remove(event.getPlayer().getUniqueId());
    }

    private boolean justJoined(Player player) {
        Long at = joinedAt.get(player.getUniqueId());
        if (at == null) return false;
        long window = Math.max(0, plugin.getConfig().getInt("safety.join-protection-seconds", 10)) * 1000L;
        if (System.currentTimeMillis() - at <= window) return true;
        joinedAt.remove(player.getUniqueId());
        return false;
    }

    // ================================================================= damage

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        boolean isVoid = event.getCause() == EntityDamageEvent.DamageCause.VOID;
        // islands rescue their own void falls (back to the island); everywhere else, back to spawn
        if (isVoid && !islandWorld(player.getWorld())) {
            event.setCancelled(true);
            Location to = spawn();
            player.setFallDistance(0);
            if (to != null) com.abyssalgens.util.Teleports.send(plugin, player, to);
            return;
        }
        if (justJoined(player)) {
            event.setCancelled(true);
            player.setFallDistance(0);
        }
    }

    // ================================================================= death + respawn

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        if (!plugin.getConfig().getBoolean("safety.keep-inventory", true)) return;
        event.setKeepInventory(true);
        event.getDrops().clear();
        event.setKeepLevel(true);
        event.setDroppedExp(0);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (safeWorld(player, event.getRespawnLocation().getWorld())) return;
        Location to = spawn();
        if (to != null && to.getWorld() != null) event.setRespawnLocation(to);
    }
}
