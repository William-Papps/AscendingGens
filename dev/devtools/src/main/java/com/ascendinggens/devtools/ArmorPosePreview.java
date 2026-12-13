package com.ascendinggens.devtools;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Isolated experiment for a rigid torso attachment using the unmodified Java client. */
final class ArmorPosePreview {
    private static final long PERIOD = 2;
    private static final int LIFETIME_UPDATES = 600;
    private final DevTools plugin;
    private final Map<UUID, Preview> previews = new HashMap<>();

    ArmorPosePreview(DevTools plugin) {
        this.plugin = plugin;
    }

    void start(Player player) {
        UUID id = player.getUniqueId();
        stop(id);
        ItemStack shell = new ItemStack(Material.PAPER);
        shell.editMeta(meta -> meta.setItemModel(new NamespacedKey("ascending", "divine_ascendant/torso_shell")));
        Location initial = player.getLocation();
        initial.setYaw(0);
        initial.setPitch(0);
        ItemDisplay display = player.getWorld().spawn(initial, ItemDisplay.class, entity -> {
            entity.setItemStack(shell);
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            entity.setPersistent(false);
            entity.setViewRange(0.55f);
            entity.setDisplayWidth(1.55f);
            entity.setDisplayHeight(1.4f);
            entity.setInterpolationDuration((int) PERIOD);
        });
        if (!player.addPassenger(display)) {
            display.remove();
            return;
        }
        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
            private int updates;
            private float previousYaw = Float.NaN;
            private boolean previousSneak;
            private double mountHeight = Double.NaN;

            @Override
            public void run() {
                if (++updates >= LIFETIME_UPDATES || !player.isOnline() || player.isDead()
                        || player.getWorld() != display.getWorld() || !display.isValid()
                        || display.getVehicle() != player || player.isSwimming()
                        || player.isGliding() || player.isInsideVehicle()) {
                    stop(id);
                    return;
                }
                // The client carries a passenger between network updates. Sampling
                // its absolute server position during a jump reintroduces mount lag.
                if (Double.isNaN(mountHeight)) mountHeight = display.getY() - player.getY();
                float yaw = player.getBodyYaw();
                boolean sneak = player.isSneaking();
                if (yaw != previousYaw || sneak != previousSneak) {
                    previousYaw = yaw;
                    previousSneak = sneak;
                    pose(display, yaw, sneak, mountHeight);
                }
            }
        }, PERIOD, PERIOD);
        previews.put(id, new Preview(display, task));
    }

    private static void pose(ItemDisplay display, float bodyYaw, boolean sneak, double mountHeight) {
        float yaw = (float) Math.toRadians(-bodyYaw);
        float lean = sneak ? 0.12f : 0;
        display.setInterpolationDelay(0);
        display.setTransformation(new Transformation(
                new Vector3f((float) Math.sin(yaw) * lean, (float) (1.16 - mountHeight), (float) Math.cos(yaw) * lean),
                new Quaternionf().rotateY(yaw).rotateX(sneak ? 0.45f : 0), new Vector3f(1),
                new Quaternionf()));
    }

    boolean stop(UUID id) {
        Preview preview = previews.remove(id);
        if (preview == null) return false;
        preview.task().cancel();
        preview.display().remove();
        return true;
    }

    void close() {
        for (UUID id : java.util.List.copyOf(previews.keySet())) stop(id);
    }

    private record Preview(ItemDisplay display, BukkitTask task) {}
}
