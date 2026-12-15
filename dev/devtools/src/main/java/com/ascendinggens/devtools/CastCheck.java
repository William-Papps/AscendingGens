package com.ascendinggens.devtools;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.tool.ToolMode;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * /agdev cast &lt;player&gt; [seconds]: casts the Omnitool rod where the player looks, through the real auto-fishing, and logs
 * where the pieces of the technique animations stand: how far from the bobber, how far from the player, and how high
 * over the water. Real catches, real procs.
 */
final class CastCheck {
    private CastCheck() {}

    static void run(JavaPlugin host, Player p, int seconds) {
        AbyssalGens ag = (AbyssalGens) Bukkit.getPluginManager().getPlugin("AscendingGens");
        ag.tools().setMode(p, ToolMode.ROD, false);
        ag.tools().ensure(p);
        int slot = ag.tools().findSlot(p);
        if (slot >= 0 && slot < 9) p.getInventory().setHeldItemSlot(slot);
        FishHook hook = p.launchProjectile(FishHook.class);
        hook.setVelocity(p.getEyeLocation().getDirection().multiply(1.5));
        ag.autoFishing().cast(p, hook);
        Set<UUID> seen = new HashSet<>();
        int[] n = new int[4];                     // pieces, nearer to the bobber, below the surface, ticks
        double[] far = {0, 99};                   // furthest from the bobber, lowest over the water
        Bukkit.getScheduler().runTaskTimer(host, task -> {
            n[3]++;
            if (n[3] > seconds * 20 || !hook.isValid() || !p.isOnline()) {
                task.cancel();
                host.getLogger().info(String.format(Locale.ROOT, "CAST DONE pieces=%d at-bobber=%d below-surface=%d furthest=%.1f lowest=%.2f player-to-bobber=%.1f %s",
                        n[0], n[1], n[2], far[0], far[1], hook.getLocation().distance(p.getLocation()), ag.fx().stats()));
                return;
            }
            Location h = hook.getLocation();
            Block w = h.getBlock();
            for (int i = 0; i < 3 && w.getType() != Material.WATER; i++) w = w.getRelative(0, -1, 0);
            while (w.getRelative(0, 1, 0).getType() == Material.WATER) w = w.getRelative(0, 1, 0);
            double surface = w.getY() + 0.88;
            for (Entity e : p.getWorld().getNearbyEntities(h, 60, 40, 60)) {
                if (!(e instanceof ItemDisplay) || e.getTicksLived() > 2 || !seen.add(e.getUniqueId())) continue;
                Location l = e.getLocation();
                double dh = Math.hypot(l.getX() - h.getX(), l.getZ() - h.getZ()), dp = Math.hypot(l.getX() - p.getX(), l.getZ() - p.getZ());
                n[0]++;
                if (dh < dp) n[1]++;
                if (l.getY() < surface - 0.2) n[2]++;
                far[0] = Math.max(far[0], dh);
                far[1] = Math.min(far[1], l.getY() - surface);
            }
        }, 1L, 1L);
    }
}
