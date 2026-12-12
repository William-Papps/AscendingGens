package com.abyssalgens.ambience;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;

/** Stops players hurting, bucketing, leashing or naming the flying sea life. */
public final class AmbienceListener implements Listener {

    private final AmbienceManager ambience;

    public AmbienceListener(AmbienceManager ambience) {
        this.ambience = ambience;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (ambience.isAmbient(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (ambience.isAmbient(event.getRightClicked())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInteractAt(PlayerInteractAtEntityEvent event) {
        if (ambience.isAmbient(event.getRightClicked())) event.setCancelled(true);
    }
}
