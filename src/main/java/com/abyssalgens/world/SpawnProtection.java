package com.abyssalgens.world;

import com.abyssalgens.AbyssalGens;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Protects the spawn world without WorldGuard: no building, no damage, no hunger.
 * Mining and farming still work because ActivityListener handles those breaks itself.
 * Ops in Creative can build (the Omnitool never breaks the world, not even then). Turn off with spawn-world.protect: false in config.yml.
 */
public final class SpawnProtection implements Listener {

    private final AbyssalGens plugin;

    public SpawnProtection(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private boolean protectedWorld(World world) {
        return plugin.getConfig().getBoolean("spawn-world.protect", true)
                && world.getName().equals(plugin.getConfig().getString("spawn-world.name", "spawn"));
    }

    private boolean bypass(Player player) {
        return player.hasPermission("abyssalgens.admin") && player.getGameMode() == GameMode.CREATIVE;
    }

    private boolean blocked(Player player) {
        return protectedWorld(player.getWorld()) && !bypass(player);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (blocked(player) || protectedWorld(player.getWorld()) && plugin.tools().isHolding(player)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlace(BlockPlaceEvent event) {
        if (blocked(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (blocked(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (blocked(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        if (!blocked(event.getPlayer())) return;
        if (event.getAction() == Action.PHYSICAL) event.setCancelled(true);
        else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) event.setUseInteractedBlock(Event.Result.DENY);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !protectedWorld(player.getWorld())) return;
        event.setCancelled(true);
        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            player.setFallDistance(0);
            // 14B: back to the closest warp (the Mine / Farm zones are far from spawn)
            org.bukkit.Location back = plugin.warps().nearest(player.getLocation());
            com.abyssalgens.util.Teleports.send(plugin, player, back != null ? back : player.getWorld().getSpawnLocation().add(0.5, 0, 0.5));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player && protectedWorld(player.getWorld())
                && event.getFoodLevel() < player.getFoodLevel()) {
            event.setCancelled(true);
        }
    }
}
