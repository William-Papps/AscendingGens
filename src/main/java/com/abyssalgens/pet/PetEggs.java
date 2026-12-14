package com.abyssalgens.pet;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.menu.EggMenu;
import com.abyssalgens.util.Text;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * The one Pet Egg at the lake (20A: a Dragon Egg on a podium): a big spinning egg (ItemDisplay), a click box (Interaction) and a
 * hologram (TextDisplay), all tagged. Clicking opens the hatch menu for the egg you picked in the
 * Egg Selector. Its position is saved in egg-locations.yml (key "pet-egg").
 */
public final class PetEggs implements Listener {

    /** The old row of 12 eggs ran from x -88 to -44 on z -38; the single egg stands in its middle. */
    public static final int ROW_X = -88, ROW_STEP = 4, ROW_END_X = -44, ROW_Z = -38, ROW_Y = 101;
    /** The egg stands on the Lake plaza (west of the warp spot). */
    public static final double DEFAULT_X = com.abyssalgens.world.SpawnBuilder.LPX - 5 + 0.5,
            DEFAULT_Z = com.abyssalgens.world.SpawnBuilder.LPZ + 0.5;
    private static final String PATH = "pet-egg";
    /** 20A: egg-locations.yml key that remembers where the podium was built ("world,x,y,z,version"). */
    private static final String PODIUM = "podium", PODIUM_VERSION = "v1";
    private static final float SCALE = 2.4f;
    /** The egg floats this high above the block it stands on (on top of the 2-block podium). */
    private static final double EGG_Y = 2.85;

    private final AbyssalGens plugin;
    private final NamespacedKey key;
    private final File file;
    private final List<ItemDisplay> spinning = new ArrayList<>();
    /**
     * The entities of the egg spawned now. Egg entities are persistent, and a chunk's entities load a moment after the
     * chunk: at startup removeAll() can miss the last run's egg, which then loaded beside the new one (one more egg on
     * every restart). Any tagged egg entity that isn't one of these is a leftover and is removed when it loads.
     */
    private final java.util.Set<java.util.UUID> current = new java.util.HashSet<>();
    private BukkitTask spinTask;
    private float angle;
    /** Where the podium stands now (set by spawnAll). */
    private Location podiumAt;

    public PetEggs(AbyssalGens plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "pet_egg");
        this.file = new File(plugin.getDataFolder(), "egg-locations.yml");
    }

    // ------------------------------------------------------------------ placing

    /** Respawns the egg at its saved (or default) spot. Also removes the old row of eggs. */
    public void spawnAll() {
        World world = spawnWorld();
        if (world == null) return;
        removeAll();
        Location at = saved();
        if (at == null) {
            world.getChunkAt((int) Math.floor(DEFAULT_X) >> 4, (int) Math.floor(DEFAULT_Z) >> 4).load();
            at = new Location(world, DEFAULT_X, ROW_Y, DEFAULT_Z);
        }
        ensurePodium(at);
        spawn(at);
        startSpin();
        // entities of a just-loaded chunk arrive a moment later, so sweep the podium again
        Location podium = at;
        podiumAt = at.clone();
        clearOldEggs();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            clearStrays(podium);
            clearOldEggs();
            clearStaleEggs();
        }, 60L);
    }

    /** Moves the egg to this location and remembers it (the podium moves with it). */
    public void move(Location at) {
        YamlConfiguration yaml = new YamlConfiguration();
        if (file.exists()) yaml.set(PODIUM, YamlConfiguration.loadConfiguration(file).getString(PODIUM));
        yaml.set(PATH + ".world", at.getWorld().getName());
        yaml.set(PATH + ".x", at.getBlockX() + 0.5);
        yaml.set(PATH + ".y", (double) at.getBlockY());
        yaml.set(PATH + ".z", at.getBlockZ() + 0.5);
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save egg-locations.yml: " + e.getMessage());
        }
        spawnAll();
    }

    /** Forgets the moved position so the egg goes back to its default spot by the pond. */
    public void resetPositions() {
        if (file.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            YamlConfiguration keep = new YamlConfiguration();
            keep.set(PODIUM, yaml.getString(PODIUM));
            try {
                keep.save(file);
            } catch (IOException e) {
                plugin.getLogger().warning("Could not save egg-locations.yml: " + e.getMessage());
            }
        }
        spawnAll();
    }

    // ------------------------------------------------------------------ 20A: the podium

    /** Builds the podium under the egg, once per spot (an older podium somewhere else is taken down first). */
    private void ensurePodium(Location base) {
        YamlConfiguration yaml = file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
        String want = base.getWorld().getName() + "," + base.getBlockX() + "," + base.getBlockY() + "," + base.getBlockZ()
                + "," + PODIUM_VERSION;
        String have = yaml.getString(PODIUM);
        if (want.equals(have)) return;
        if (have != null) {
            String[] p = have.split(",");
            World w = p.length >= 4 ? Bukkit.getWorld(p[0]) : null;
            if (w != null) {
                try {
                    Location old = new Location(w, Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
                    old.getChunk().load();
                    for (Object[] b : podium()) {
                        org.bukkit.block.Block block = old.clone().add((int) b[0], (int) b[1], (int) b[2]).getBlock();
                        if (block.getType() == ((org.bukkit.block.data.BlockData) b[3]).getMaterial()) block.setType(Material.AIR, false);
                    }
                } catch (NumberFormatException ignored) { }
            }
        }
        base.getChunk().load();
        for (Object[] b : podium()) {
            org.bukkit.block.Block block = base.clone().add((int) b[0], (int) b[1], (int) b[2]).getBlock();
            // never breaks anything that was built there
            if (!block.getType().isAir() && !block.isReplaceable()) continue;
            block.setBlockData((org.bukkit.block.data.BlockData) b[3], false);
        }
        yaml.set(PODIUM, want);
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save egg-locations.yml: " + e.getMessage());
        }
    }

    /**
     * The podium, relative to the block the egg stands on: a 5x5 blackstone base with steps on every side, a
     * purpur middle step, crying obsidian under the egg and blackstone posts with amethyst on the 4 corners.
     * Each entry is {dx, dy, dz, BlockData}.
     */
    private static List<Object[]> podium() {
        List<Object[]> out = new ArrayList<>();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int ax = Math.abs(dx), az = Math.abs(dz);
                if (ax == 2 && az == 2) {
                    out.add(new Object[]{dx, 0, dz, Material.CHISELED_POLISHED_BLACKSTONE.createBlockData()});
                    out.add(new Object[]{dx, 1, dz, Material.POLISHED_BLACKSTONE_WALL.createBlockData()});
                    out.add(new Object[]{dx, 2, dz, Material.AMETHYST_CLUSTER.createBlockData()});
                } else if (ax == 2 || az == 2) {
                    out.add(new Object[]{dx, 0, dz, stairs(Material.POLISHED_BLACKSTONE_BRICK_STAIRS, dx, dz)});
                } else {
                    out.add(new Object[]{dx, 0, dz, Material.POLISHED_BLACKSTONE_BRICKS.createBlockData()});
                    if (ax == 1 && az == 1) out.add(new Object[]{dx, 1, dz, Material.PURPUR_SLAB.createBlockData()});
                    else if (ax == 1 || az == 1) out.add(new Object[]{dx, 1, dz, stairs(Material.PURPUR_STAIRS, dx, dz)});
                    else out.add(new Object[]{dx, 1, dz, Material.CRYING_OBSIDIAN.createBlockData()});
                }
            }
        }
        return out;
    }

    /** A step that rises towards the middle of the podium. */
    private static org.bukkit.block.data.BlockData stairs(Material m, int dx, int dz) {
        org.bukkit.block.data.type.Stairs s = (org.bukkit.block.data.type.Stairs) m.createBlockData();
        org.bukkit.block.BlockFace face = Math.abs(dz) > Math.abs(dx)
                ? (dz > 0 ? org.bukkit.block.BlockFace.NORTH : org.bukkit.block.BlockFace.SOUTH)
                : (dx > 0 ? org.bukkit.block.BlockFace.WEST : org.bukkit.block.BlockFace.EAST);
        s.setFacing(face);
        return s;
    }

    /** 16C: where the Pet Egg stands (for the tutorial arrow). */
    public Location location() {
        Location at = saved();
        if (at != null) return at;
        World world = spawnWorld();
        return world == null ? null : new Location(world, DEFAULT_X, ROW_Y, DEFAULT_Z);
    }

    public void shutdown() {
        if (spinTask != null) spinTask.cancel();
        spinTask = null;
    }

    private Location saved() {
        if (!file.exists()) return null;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        if (!yaml.isConfigurationSection(PATH)) return null;
        World w = Bukkit.getWorld(yaml.getString(PATH + ".world", ""));
        if (w == null) return null;
        return new Location(w, yaml.getDouble(PATH + ".x"), yaml.getDouble(PATH + ".y"), yaml.getDouble(PATH + ".z"));
    }

    private World spawnWorld() {
        return Bukkit.getWorld(plugin.getConfig().getString("spawn-world.name", "spawn"));
    }

    /** Removes every tagged egg entity, including the old 12-egg row and any eggs moved elsewhere before. */
    private void removeAll() {
        spinning.clear();
        current.clear();
        World world = spawnWorld();
        if (world != null) {
            for (int x = ROW_X; x <= ROW_END_X + 16; x += 16) world.getChunkAt(x >> 4, ROW_Z >> 4).load();
            Location at = saved();
            if (at != null) at.getChunk().load();
            // old per-egg positions from Phase 4C
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            for (String id : yaml.getKeys(false)) {
                World w = Bukkit.getWorld(yaml.getString(id + ".world", ""));
                if (w != null) w.getChunkAt((int) Math.floor(yaml.getDouble(id + ".x")) >> 4,
                        (int) Math.floor(yaml.getDouble(id + ".z")) >> 4).load();
            }
        }
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (e.getPersistentDataContainer().has(key, PersistentDataType.STRING)) e.remove();
            }
        }
        // 21B: leftovers from older egg versions (untagged displays, armor stands, dropped eggs) on the podium
        if (world != null) {
            Location at = saved();
            if (at == null) at = new Location(world, DEFAULT_X, ROW_Y, DEFAULT_Z);
            clearStrays(at);
        }
    }

    /** 21B: when the podium's chunk loads its entities again, sweep leftovers off it. */
    @EventHandler
    public void onEntitiesLoad(org.bukkit.event.world.EntitiesLoadEvent event) {
        Location at = podiumAt;
        if (at == null || at.getWorld() != event.getWorld()) return;
        if (event.getChunk().getX() != at.getBlockX() >> 4 || event.getChunk().getZ() != at.getBlockZ() >> 4) return;
        Bukkit.getScheduler().runTask(plugin, () -> clearStrays(at));
    }

    /** Leftover egg entities from an earlier run (see {@link #current}), wherever their chunk loads. */
    @EventHandler
    public void onStaleEggLoad(org.bukkit.event.world.EntitiesLoadEvent event) {
        if (current.isEmpty()) return;
        for (Entity e : event.getEntities()) {
            if (isEgg(e) && !current.contains(e.getUniqueId())) Bukkit.getScheduler().runTask(plugin, e::remove);
        }
    }

    /** Removes every tagged egg entity in loaded chunks that isn't part of the egg spawned now. */
    private void clearStaleEggs() {
        if (current.isEmpty()) return;
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (isEgg(e) && !current.contains(e.getUniqueId())) e.remove();
            }
        }
    }

    /** 21C: old egg holograms from earlier versions, wherever their chunk loads. */
    @EventHandler
    public void onEntitiesLoadOld(org.bukkit.event.world.EntitiesLoadEvent event) {
        for (Entity e : event.getEntities()) {
            if (e instanceof TextDisplay t && isOldHologram(t)) {
                Bukkit.getScheduler().runTask(plugin, () -> removeOldEgg(t));
            }
        }
    }

    /** Removes every old egg hologram in loaded chunks, plus the old egg and click box beside each. */
    private void clearOldEggs() {
        for (World w : Bukkit.getWorlds()) {
            for (TextDisplay t : w.getEntitiesByClass(TextDisplay.class)) {
                if (isOldHologram(t)) removeOldEgg(t);
            }
        }
    }

    private boolean isOldHologram(TextDisplay t) {
        if (isEgg(t)) return false;
        String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(t.text());
        return plain.contains("Spirit Egg") || plain.contains("Pick any egg in the Egg Selector")
                || (plain.contains("Pet Egg") && plain.contains("Pearls"));
    }

    private void removeOldEgg(TextDisplay hologram) {
        if (!hologram.isValid()) return;
        NamespacedKey pet = new NamespacedKey(plugin, "pet_follower");
        for (Entity e : hologram.getWorld().getNearbyEntities(hologram.getLocation(), 3, 5, 3)) {
            if (e == hologram || e instanceof Player || isEgg(e)) continue;
            if (e.getPersistentDataContainer().has(pet)) continue;
            if (e instanceof ItemDisplay || e instanceof Interaction || e instanceof org.bukkit.entity.ArmorStand) e.remove();
        }
        hologram.remove();
    }

    /** Removes every display, armor stand and dropped item over the podium that isn't a pet following a player. */
    private void clearStrays(Location base) {
        NamespacedKey pet = new NamespacedKey(plugin, "pet_follower");
        Location mid = base.clone().add(0, EGG_Y, 0);
        for (Entity e : mid.getWorld().getNearbyEntities(mid, 3.5, 4.5, 3.5)) {
            if (e instanceof Player || isEgg(e)) continue;
            if (e.getPersistentDataContainer().has(pet)) continue;
            if (e instanceof Display || e instanceof org.bukkit.entity.ArmorStand
                    || e instanceof org.bukkit.entity.Item || e instanceof Interaction) {
                e.remove();
            }
        }
    }

    private void spawn(Location base) {
        World w = base.getWorld();
        Location center = base.clone();
        center.setYaw(0);
        center.setPitch(0);

        ItemDisplay display = w.spawn(center.clone().add(0, EGG_Y, 0), ItemDisplay.class, d -> {
            d.setItemStack(eggItem());
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(),
                    new Vector3f(SCALE, SCALE, SCALE), new AxisAngle4f()));
            d.setGlowing(true);
            d.setGlowColorOverride(org.bukkit.Color.fromRGB(0xD500F9));
            d.setBrightness(new Display.Brightness(15, 15));
            d.setPersistent(true);
            tag(d);
        });
        spinning.add(display);

        w.spawn(center.clone(), Interaction.class, i -> {
            // covers the whole podium, so clicking any part of it opens the menu
            i.setInteractionWidth(5.2f);
            i.setInteractionHeight(4.6f);
            i.setResponsive(true);
            i.setPersistent(true);
            tag(i);
        });

        w.spawn(center.clone().add(0, EGG_Y + 1.9, 0), TextDisplay.class, t -> {
            t.text(Text.parse("<gradient:#D500F9:#7C4DFF:#5EE6B0><bold>✦ Dragon Egg ✦</bold></gradient><newline>"
                    + "<gray>Hatch pets with <#C77DFF>◉ Spirit Pearls<newline>"
                    + "<gray>" + plugin.pets().eggs().size() + " eggs to pick from in the <white>Egg Selector<newline>"
                    + "<yellow>➜ Right-click the egg"));
            t.setBillboard(Display.Billboard.CENTER);
            t.setAlignment(TextDisplay.TextAlignment.CENTER);
            t.setShadowed(true);
            t.setBackgroundColor(org.bukkit.Color.fromARGB(90, 0, 0, 0));
            t.setPersistent(true);
            tag(t);
        });
    }

    /** 20A: the egg on the podium is a Dragon Egg; 20B: the pack's own 3D dragon egg when the pack is on. */
    private ItemStack eggItem() {
        return plugin.models().apply(new ItemStack(Material.DRAGON_EGG), plugin.models().dragonEgg());
    }

    private void tag(Entity e) {
        e.getPersistentDataContainer().set(key, PersistentDataType.STRING, PATH);
        current.add(e.getUniqueId());
    }

    private boolean isEgg(Entity e) {
        return e.getPersistentDataContainer().has(key, PersistentDataType.STRING);
    }

    /** Slow spin and bob, interpolated by the client so it looks smooth. */
    private void startSpin() {
        if (spinTask != null) spinTask.cancel();
        spinTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            angle += (float) Math.toRadians(60);
            float bob = (float) (Math.sin(angle / 2) * 0.15);
            spinning.removeIf(d -> !d.isValid());
            for (ItemDisplay d : spinning) {
                if (!d.getChunk().isLoaded()) continue;
                // 20A: end-portal sparkles swirling around the dragon egg
                Location at = d.getLocation();
                if (!at.getNearbyPlayers(32).isEmpty()) {
                    at.getWorld().spawnParticle(Particle.PORTAL, at, 24, 0.55, 0.6, 0.55, 0.35);
                    at.getWorld().spawnParticle(Particle.REVERSE_PORTAL, at.clone().add(0, -0.4, 0), 6, 0.9, 0.2, 0.9, 0.01);
                    at.getWorld().spawnParticle(Particle.END_ROD, at.clone().add(0, 0.9, 0), 2, 0.4, 0.3, 0.4, 0.01);
                }
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(20);
                d.setTransformation(new Transformation(new Vector3f(0, bob, 0), new Quaternionf().rotateY(angle),
                        new Vector3f(SCALE, SCALE, SCALE), new Quaternionf()));
            }
        }, 20L, 20L);
    }

    // ------------------------------------------------------------------ clicks

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(PlayerInteractEntityEvent event) {
        if (!isEgg(event.getRightClicked())) return;
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) return;
        open(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onHit(PrePlayerAttackEntityEvent event) {
        if (!isEgg(event.getAttacked())) return;
        event.setCancelled(true);
        open(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (isEgg(event.getEntity())) event.setCancelled(true);
    }

    private void open(Player player) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null || plugin.pets().eggs().isEmpty()) return;
        new EggMenu(plugin, player, plugin.pets().selectedEgg(data)).open();
    }
}
