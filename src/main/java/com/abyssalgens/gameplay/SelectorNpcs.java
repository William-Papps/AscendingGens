package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.SelectorMenu;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Text;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Ore / Crop / Fish Selector, Ring Zones and Ring Forger NPCs without Citizens: player-shaped mannequins in the
 * clothes of their trade (vanilla skins, dyed leather, vanilla tools), tagged with what they open and saved with the
 * world. Older versions used villagers: one of those is replaced where it stands when it loads.
 */
public final class SelectorNpcs implements Listener {

    private static NamespacedKey key;

    private final AbyssalGens plugin;

    public SelectorNpcs(AbyssalGens plugin) {
        this.plugin = plugin;
        key = new NamespacedKey(plugin, "selector_npc");
        // NPCs in chunks that were already loaded when the plugin started
        Bukkit.getScheduler().runTask(plugin, () -> {
            for (World w : Bukkit.getWorlds()) for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class)) check(e);
        });
    }

    /** Removes an NPC that was placed again elsewhere; turns a villager NPC of an older version into its mannequin. */
    private void check(Entity e) {
        String type = typeOf(e);
        if (type == null || !e.isValid()) return;
        if (stale(plugin, e)) e.remove();
        else if (!(e instanceof Mannequin)) place(plugin, type, e.getLocation());
    }

    /**
     * Placing an NPC removes the old one only where its chunk's entities are loaded; a chunk's entities load a moment
     * after the chunk, so a rebuild could leave the old NPC standing in the new one (a stack of name tags). The NPC
     * placed last is remembered (config selector-npcs.&lt;type&gt;) and any other NPC of that type is removed when it loads.
     */
    private static boolean stale(AbyssalGens plugin, Entity e) {
        String type = typeOf(e);
        if (type == null) return false;
        String keep = plugin.getConfig().getString("selector-npcs." + type);
        return keep != null && !keep.equals(e.getUniqueId().toString());
    }

    @EventHandler
    public void onEntitiesLoad(org.bukkit.event.world.EntitiesLoadEvent event) {
        for (Entity e : event.getEntities()) if (typeOf(e) != null) Bukkit.getScheduler().runTask(plugin, () -> check(e));
    }

    /** The NPC types, in the order of SpawnBuilder.PEDESTALS. 25B: "rings" is the Ring Zones NPC in the Mine. */
    public static final String[] TYPES = {"ore", "crop", "fish", "rings", "forge"};   // 25C: "forge" = the Ring Forger

    /** The NPCs on their pedestals: in the Mine zone (Ore Selector + Ring Zones), in the Farm zone and by the pond. */
    public static void spawnDefaults(AbyssalGens plugin, World world) {
        for (int i = 0; i < TYPES.length; i++) placeDefault(plugin, world, TYPES[i]);
    }

    /** Puts one NPC on its pedestal, looking at the warp arrival spot. */
    public static Mannequin placeDefault(AbyssalGens plugin, World world, String type) {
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
    public static Mannequin place(AbyssalGens plugin, String type, Location at) {
        for (World w : Bukkit.getWorlds()) {
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class)) {
                if (type.equals(typeOf(e))) e.remove();
            }
        }
        Location loc = at.clone();
        if (loc.getYaw() == 0 && loc.getPitch() == 0) {
            // face the spawn centre
            double dx = 0.5 - loc.getX(), dz = 0.5 - loc.getZ();
            loc.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
        }
        loc.setPitch(0);
        Mannequin placed = loc.getWorld().spawn(loc, Mannequin.class, m -> {
            m.setImmovable(true);
            m.setGravity(false);
            m.setInvulnerable(true);
            m.setSilent(true);
            m.setCollidable(false);
            m.setPersistent(true);
            m.setRemoveWhenFarAway(false);
            m.setDescription(null);             // no "NPC" line under the name
            m.setCustomNameVisible(true);
            switch (type) {
                case "ore" -> dress(m, "<gradient:#7DF0C4:#F2C14E><bold>Ore Selector", "wide/kai", 0x2F5D50, 0x3A3F47,
                        Material.IRON_PICKAXE, Material.LANTERN);
                case "crop" -> dress(m, "<gradient:#3DDC84:#2FBF8A><bold>Crop Selector", "slim/sunny", 0x7FA650, 0xE8DCC0,
                        Material.IRON_HOE, Material.WHEAT);
                case "rings" -> dress(m, "<gradient:#FFD54F:#E879F9><bold>◎ Ring Zones ◎", "slim/noor", 0x6B3FA0, 0xE8DCC0,
                        Material.AMETHYST_SHARD, null);
                case "forge" -> dress(m, "<gradient:#FF8A3D:#FFD54F><bold>⚒ Ring Forger ⚒", "wide/efe", 0x8C4A2F, 0x2B2B2B,
                        Material.MACE, null);
                default -> dress(m, "<gradient:#5EE6B0:#3D5AFE><bold>Fish Selector", "wide/ari", 0x2E6F8E, 0xE8DCC0,
                        Material.FISHING_ROD, Material.COD);
            }
            m.getPersistentDataContainer().set(key, PersistentDataType.STRING, type);
        });
        plugin.getConfig().set("selector-npcs." + type, placed.getUniqueId().toString());
        plugin.saveConfig();
        // the old NPC's entities may have loaded while this one was spawned (before it was remembered): sweep again
        Bukkit.getScheduler().runTask(plugin, () -> {
            for (World w : Bukkit.getWorlds()) for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class)) if (stale(plugin, e)) e.remove();
        });
        return placed;
    }

    /** Name, one of the game's own player skins, a dyed robe (chest and legs, boots in the second colour) and tools. */
    private static void dress(Mannequin m, String name, String skin, int robe, int trim, Material hand, Material off) {
        m.customName(Text.parse(name));
        m.setProfile(ResolvableProfile.resolvableProfile()
                .skinPatch(b -> b.body(Key.key("minecraft", "entity/player/" + skin))
                        .model(skin.startsWith("slim") ? org.bukkit.profile.PlayerTextures.SkinModel.SLIM
                                : org.bukkit.profile.PlayerTextures.SkinModel.CLASSIC))
                .build());
        EntityEquipment eq = m.getEquipment();
        eq.setChestplate(dyed(Material.LEATHER_CHESTPLATE, robe));
        eq.setLeggings(dyed(Material.LEATHER_LEGGINGS, robe));
        eq.setBoots(dyed(Material.LEATHER_BOOTS, trim));
        eq.setItemInMainHand(new ItemStack(hand));
        if (off != null) eq.setItemInOffHand(new ItemStack(off));
    }

    private static ItemStack dyed(Material piece, int rgb) {
        ItemStack item = new ItemStack(piece);
        item.editMeta(LeatherArmorMeta.class, meta -> meta.setColor(Color.fromRGB(rgb)));
        return item;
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
