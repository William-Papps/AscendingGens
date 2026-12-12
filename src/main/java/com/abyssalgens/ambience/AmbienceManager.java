package com.abyssalgens.ambience;

import com.abyssalgens.AbyssalGens;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.PufferFish;
import org.bukkit.entity.TropicalFish;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Sea creatures that "swim" through the air above spawn.
 * Each one has AI off, is invulnerable and silent, and is moved along its own
 * looping circular path with a gentle up/down bob, facing the way it travels.
 * They are not saved to disk; they're respawned on every start and whenever
 * their chunk is loaded again.
 */
public final class AmbienceManager {

    private final AbyssalGens plugin;
    private final NamespacedKey key;
    private final List<Swimmer> swimmers = new ArrayList<>();
    private BukkitTask task;
    private World world;
    private Location center;

    public AmbienceManager(AbyssalGens plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "ambience");
    }

    public void start() {
        stop();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("ambience");
        if (section == null || !section.getBoolean("enabled", true)) return;

        world = Bukkit.getWorld(section.getString("world", "spawn"));
        if (world == null) {
            plugin.getLogger().warning("Ambience world '" + section.getString("world") + "' is not loaded - no flying sea life.");
            return;
        }
        center = new Location(world,
                section.getDouble("center.x"), section.getDouble("center.y", 118), section.getDouble("center.z"));
        purgeLeftovers();

        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (Map<?, ?> map : section.getMapList("creatures")) {
            EntityType type;
            try {
                type = EntityType.valueOf(String.valueOf(map.get("type")).toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Unknown ambience creature: " + map.get("type"));
                continue;
            }
            int count = (int) num(map, "count", 1);
            for (int i = 0; i < count; i++) {
                double radius = between(random, num(map, "radius-min", 10), num(map, "radius-max", 30));
                double height = between(random, num(map, "height-min", 0), num(map, "height-max", 10));
                double speed = between(random, num(map, "speed-min", 0.5), num(map, "speed-max", 1.0));
                if (random.nextBoolean()) speed = -speed; // half of them swim the other way round
                double bob = num(map, "bob", 1.0);
                swimmers.add(new Swimmer(type, radius, height, speed, bob, random.nextDouble(360), random.nextDouble(360)));
            }
        }

        long interval = Math.max(1, section.getLong("update-ticks", 2));
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> tick(interval), 1L, interval);
        plugin.getLogger().info("Spawned " + swimmers.size() + " flying sea creatures.");
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (Swimmer swimmer : swimmers) {
            if (swimmer.entity != null) swimmer.entity.remove();
        }
        swimmers.clear();
    }

    /** Moves the circle's centre to a new spot and saves it to config.yml. */
    public void setCenter(Location location) {
        plugin.getConfig().set("ambience.world", location.getWorld().getName());
        plugin.getConfig().set("ambience.center.x", round(location.getX()));
        plugin.getConfig().set("ambience.center.y", round(location.getY()));
        plugin.getConfig().set("ambience.center.z", round(location.getZ()));
        plugin.saveConfig();
        start();
    }

    public int count() { return swimmers.size(); }

    public boolean isAmbient(Entity entity) {
        return entity.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    // ------------------------------------------------------------------

    private void tick(long interval) {
        for (Swimmer s : swimmers) {
            s.angle = (s.angle + s.speed * interval) % 360;
            double rad = Math.toRadians(s.angle);
            double x = center.getX() + Math.cos(rad) * s.radius;
            double z = center.getZ() + Math.sin(rad) * s.radius;
            double y = center.getY() + s.height + Math.sin(Math.toRadians(s.angle * 3 + s.bobOffset)) * s.bob;

            // Yaw: Minecraft faces (-sin(yaw), cos(yaw)), which for a circle is the angle itself.
            float yaw = (float) (s.speed >= 0 ? s.angle : s.angle + 180);
            double horizontalStep = Math.max(0.01, Math.abs(Math.toRadians(s.speed * interval) * s.radius));
            float pitch = Double.isNaN(s.lastY) ? 0 : (float) -Math.toDegrees(Math.atan2(y - s.lastY, horizontalStep));
            s.lastY = y;

            Location target = new Location(world, x, y, z, yaw, pitch);
            if (s.entity == null || !s.entity.isValid()) {
                // Only (re)spawn if the chunk is loaded - never force-load chunks.
                if (!world.isChunkLoaded(target.getBlockX() >> 4, target.getBlockZ() >> 4)) continue;
                s.entity = spawn(s.type, target);
            } else {
                s.entity.teleport(target);
            }
        }
    }

    private Entity spawn(EntityType type, Location location) {
        Class<? extends Entity> cls = type.getEntityClass();
        if (cls == null || !type.isSpawnable()) return null;
        return spawnAs(location, cls);
    }

    private <T extends Entity> T spawnAs(Location location, Class<T> cls) {
        return world.spawn(location, cls, this::configure);
    }

    private void configure(Entity entity) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        entity.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        entity.setPersistent(false);
        entity.setInvulnerable(true);
        entity.setSilent(true);
        entity.setGravity(false);
        if (entity instanceof LivingEntity living) {
            living.setAI(false);
            living.setRemoveWhenFarAway(false);
            living.setCollidable(false);
            living.setCanPickupItems(false);
        }
        if (entity instanceof TropicalFish fish) {
            TropicalFish.Pattern[] patterns = TropicalFish.Pattern.values();
            DyeColor[] colors = DyeColor.values();
            fish.setPattern(patterns[random.nextInt(patterns.length)]);
            fish.setBodyColor(colors[random.nextInt(colors.length)]);
            fish.setPatternColor(colors[random.nextInt(colors.length)]);
        }
        if (entity instanceof Axolotl axolotl) {
            Axolotl.Variant[] variants = Axolotl.Variant.values();
            axolotl.setVariant(variants[random.nextInt(variants.length)]);
        }
        if (entity instanceof PufferFish puffer) {
            puffer.setPuffState(random.nextInt(3));
        }
    }

    /** Removes creatures left over from a crash (they normally aren't saved at all). */
    private void purgeLeftovers() {
        for (World w : Bukkit.getWorlds()) {
            for (Entity entity : w.getEntities()) {
                if (isAmbient(entity)) entity.remove();
            }
        }
    }

    private static double num(Map<?, ?> map, String key, double fallback) {
        Object value = map.get(key);
        return value instanceof Number n ? n.doubleValue() : fallback;
    }

    private static double between(ThreadLocalRandom random, double min, double max) {
        return max <= min ? min : random.nextDouble(min, max);
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private static final class Swimmer {
        final EntityType type;
        final double radius, height, speed, bob, bobOffset;
        double angle;
        double lastY = Double.NaN;
        Entity entity;

        Swimmer(EntityType type, double radius, double height, double speed, double bob, double angle, double bobOffset) {
            this.type = type;
            this.radius = radius;
            this.height = height;
            this.speed = speed;
            this.bob = bob;
            this.angle = angle;
            this.bobOffset = bobOffset;
        }
    }
}
