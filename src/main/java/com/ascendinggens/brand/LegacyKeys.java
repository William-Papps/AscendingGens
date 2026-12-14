package com.ascendinggens.brand;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

/**
 * The plugin was renamed from AbyssalGens to AscendingGens (Phase 1 rebrand), and a plugin's {@link NamespacedKey}s take
 * its name: every tag written before the rename reads {@code abyssalgens:<key>}, the code now asks for
 * {@code ascendinggens:<key>}. Without this, a server upgrading from Abyssal Gens loses what those tags identify: the
 * Omnitool, generator and collector items, crate keys, vouchers and boosters in inventories, and the NPCs, the Pet Egg
 * and the labels in the world (they stop answering clicks and are never cleaned up).
 *
 * <p>Each old key is moved to the plugin's namespace with its value (the value types the plugin writes, plus the other
 * primitive types and nested containers), once: on a player's join (their own tags, inventory, armour and ender chest),
 * on any inventory that opens (vaults, chests), when an item is picked up, and on entities when their chunk's entities
 * load. Registered first, at the lowest priority, so every other handler already sees the new keys.</p>
 */
public final class LegacyKeys implements Listener {

    public static final String LEGACY_NAMESPACE = "abyssalgens";

    @SuppressWarnings({"rawtypes"})
    private static final List<PersistentDataType> TYPES = List.of(PersistentDataType.STRING, PersistentDataType.INTEGER,
            PersistentDataType.LONG, PersistentDataType.BYTE, PersistentDataType.DOUBLE, PersistentDataType.FLOAT,
            PersistentDataType.SHORT, PersistentDataType.BYTE_ARRAY, PersistentDataType.INTEGER_ARRAY,
            PersistentDataType.LONG_ARRAY);

    private final Plugin plugin;

    public LegacyKeys(Plugin plugin) {
        this.plugin = plugin;
        // what is loaded already (spawn chunks, a /reload with players online)
        Bukkit.getScheduler().runTask(plugin, () -> {
            for (World w : Bukkit.getWorlds()) for (Entity e : w.getEntities()) entity(e);
            for (Player p : Bukkit.getOnlinePlayers()) player(p);
        });
    }

    /**
     * Moves every {@code abyssalgens:} key of this container (and of containers nested in it) into {@code namespace}.
     * A key already present in the new namespace wins (the old one is just dropped). Returns whether anything changed.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean migrate(PersistentDataContainer pdc, String namespace) {
        boolean changed = false;
        for (NamespacedKey old : new ArrayList<>(pdc.getKeys())) {
            if (old.getNamespace().equals(LEGACY_NAMESPACE)) {
                NamespacedKey now = new NamespacedKey(namespace, old.getKey());
                if (!pdc.has(now)) {
                    if (pdc.has(old, PersistentDataType.TAG_CONTAINER)) {
                        PersistentDataContainer inner = pdc.get(old, PersistentDataType.TAG_CONTAINER);
                        migrate(inner, namespace);
                        pdc.set(now, PersistentDataType.TAG_CONTAINER, inner);
                    } else {
                        for (PersistentDataType t : TYPES) {
                            if (pdc.has(old, t)) {
                                pdc.set(now, t, pdc.get(old, t));
                                break;
                            }
                        }
                    }
                }
                pdc.remove(old);
                changed = true;
            } else if (pdc.has(old, PersistentDataType.TAG_CONTAINER)) {
                PersistentDataContainer inner = pdc.get(old, PersistentDataType.TAG_CONTAINER);
                if (migrate(inner, namespace)) {
                    pdc.set(old, PersistentDataType.TAG_CONTAINER, inner);
                    changed = true;
                }
            }
        }
        return changed;
    }

    /** True when the container holds an old key at its top level (a cheap check before copying item meta). */
    static boolean hasLegacy(PersistentDataContainer pdc) {
        for (NamespacedKey k : pdc.getKeys()) if (k.getNamespace().equals(LEGACY_NAMESPACE)) return true;
        return false;
    }

    private String ns() { return plugin.getName().toLowerCase(java.util.Locale.ROOT); }

    /** Migrates an item in place; returns whether it changed. */
    public boolean item(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (!hasLegacy(meta.getPersistentDataContainer())) return false;
        migrate(meta.getPersistentDataContainer(), ns());
        item.setItemMeta(meta);
        return true;
    }

    private void inventory(Inventory inv) {
        ItemStack[] contents = inv.getContents();
        boolean changed = false;
        for (ItemStack it : contents) changed |= item(it);
        if (changed) inv.setContents(contents);
    }

    private void player(Player p) {
        migrate(p.getPersistentDataContainer(), ns());
        inventory(p.getInventory());
        inventory(p.getEnderChest());
    }

    private void entity(Entity e) {
        if (hasLegacy(e.getPersistentDataContainer())) migrate(e.getPersistentDataContainer(), ns());
        if (e instanceof Item drop) {
            ItemStack stack = drop.getItemStack();
            if (item(stack)) drop.setItemStack(stack);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) { player(event.getPlayer()); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onOpen(InventoryOpenEvent event) { inventory(event.getInventory()); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPickup(EntityPickupItemEvent event) {
        ItemStack stack = event.getItem().getItemStack();
        if (item(stack)) event.getItem().setItemStack(stack);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity e : event.getEntities()) entity(e);
    }
}
