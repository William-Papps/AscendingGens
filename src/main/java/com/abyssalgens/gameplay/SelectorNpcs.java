package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.SelectorMenu;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

/**
 * Ore / Crop / Fish Selector NPCs without Citizens: frozen, invulnerable villagers tagged with the
 * selector they open. They are saved with the world like any other mob.
 */
public final class SelectorNpcs implements Listener {

    private static NamespacedKey key;

    private final AbyssalGens plugin;

    public SelectorNpcs(AbyssalGens plugin) {
        this.plugin = plugin;
        key = new NamespacedKey(plugin, "selector_npc");
    }

    /** The NPC types, in the order of SpawnBuilder.PEDESTALS. 25B: "rings" is the Ring Zones NPC in the Mine. */
    public static final String[] TYPES = {"ore", "crop", "fish", "rings", "forge"};   // 25C: "forge" = the Ring Forger

    /** The NPCs on their pedestals: in the Mine zone (Ore Selector + Ring Zones), in the Farm zone and by the pond. */
    public static void spawnDefaults(AbyssalGens plugin, World world) {
        for (int i = 0; i < TYPES.length; i++) placeDefault(plugin, world, TYPES[i]);
    }

    /** Puts one NPC on its pedestal, looking at the warp arrival spot. */
    public static Villager placeDefault(AbyssalGens plugin, World world, String type) {
        int i = java.util.Arrays.asList(TYPES).indexOf(type);
        int[] p = com.abyssalgens.world.SpawnBuilder.PEDESTALS[i];
        int[] look = com.abyssalgens.world.SpawnBuilder.NPC_LOOK[i];
        // 14B: the Ore / Crop NPCs stand in their zones, looking at the warp arrival spot
        double dx = look[0] - p[0], dz = look[1] - p[1];
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        if (yaw == 0) yaw = 0.01f; // 0 would mean "face the spawn centre"
        // the first three always had a pedestal (top at y 101); the Ring Zones one may stand on the plain floor
        double y = i < 3 ? 102 : standY(world, p[0], p[1]);
        return place(plugin, type, new Location(world, p[0] + 0.5, y, p[1] + 0.5, yaw, 0));
    }

    /** The first spot (from y 112 down) with solid ground and two free blocks above it. */
    private static double standY(World world, int x, int z) {
        for (int y = 112; y > 90; y--) {
            var ground = world.getBlockAt(x, y - 1, z);
            if (ground.getType().isSolid() && world.getBlockAt(x, y, z).isPassable() && world.getBlockAt(x, y + 1, z).isPassable()) return y;
        }
        return 101;
    }

    /** Removes the existing NPC of this type (in loaded chunks) and spawns a new one here. */
    public static Villager place(AbyssalGens plugin, String type, Location at) {
        for (World w : Bukkit.getWorlds()) {
            for (Villager v : w.getEntitiesByClass(Villager.class)) {
                if (type.equals(typeOf(v))) v.remove();
            }
        }
        Location loc = at.clone();
        if (loc.getYaw() == 0 && loc.getPitch() == 0) {
            // face the spawn centre
            double dx = 0.5 - loc.getX(), dz = 0.5 - loc.getZ();
            loc.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
        }
        loc.setPitch(0);
        return loc.getWorld().spawn(loc, Villager.class, v -> {
            v.setAI(false);
            v.setInvulnerable(true);
            v.setSilent(true);
            v.setCollidable(false);
            v.setPersistent(true);
            v.setRemoveWhenFarAway(false);
            v.setCustomNameVisible(true);
            switch (type) {
                case "ore" -> {
                    v.customName(Text.parse("<gradient:#00F5FF:#0066FF><bold>Ore Selector"));
                    v.setProfession(Villager.Profession.TOOLSMITH);
                }
                case "crop" -> {
                    v.customName(Text.parse("<gradient:#3DDC84:#00B4FF><bold>Crop Selector"));
                    v.setProfession(Villager.Profession.FARMER);
                }
                case "rings" -> {
                    v.customName(Text.parse("<gradient:#FFD54F:#E879F9><bold>◎ Ring Zones ◎"));
                    v.setProfession(Villager.Profession.CLERIC);
                }
                case "forge" -> {
                    v.customName(Text.parse("<gradient:#FF8A3D:#FFD54F><bold>⚒ Ring Forger ⚒"));
                    v.setProfession(Villager.Profession.WEAPONSMITH);
                }
                default -> {
                    v.customName(Text.parse("<gradient:#00E5FF:#3D5AFE><bold>Fish Selector"));
                    v.setProfession(Villager.Profession.FISHERMAN);
                }
            }
            v.setVillagerLevel(5);
            v.getPersistentDataContainer().set(key, PersistentDataType.STRING, type);
        });
    }

    private static String typeOf(Entity entity) {
        return key == null ? null : entity.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(PlayerInteractEntityEvent event) {
        String type = typeOf(event.getRightClicked());
        if (type == null) return;
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (type.equals("rings")) {
            new com.abyssalgens.menu.RingZoneMenu(plugin, event.getPlayer()).open();
            return;
        }
        if (type.equals("forge")) {
            new com.abyssalgens.menu.ForgeMenu(plugin, event.getPlayer()).open();
            return;
        }
        ToolMode mode = ToolMode.fromSelector(type);
        if (mode != null) new SelectorMenu(plugin, event.getPlayer(), mode).open();
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (typeOf(event.getEntity()) != null) event.setCancelled(true);
    }
}
