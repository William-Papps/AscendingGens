package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Items;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/**
 * The menu compass: always in the far-right hotbar slot, can't be moved or dropped.
 * Right- or left-click it to open the {@link MainMenu}.
 */
public final class MenuCompass implements Listener {

    public static final int SLOT = 8;

    private final AbyssalGens plugin;
    private final NamespacedKey key;

    public MenuCompass(AbyssalGens plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "menu_compass");
    }

    public boolean isCompass(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    private ItemStack build() {
        ItemStack item = Items.icon(Material.COMPASS, "<gradient:#7DF0C4:#B388FF><bold>✦ Menu</bold></gradient> <gray>(Right-click)", List.of(
                "<gray>Every feature and command",
                "<gray>on the server, in one place.",
                "",
                "<#5EE6B0>▍ <gray>Getting Around  <#3DDC84>▍ <gray>Your Domain",
                "<#B388FF>▍ <gray>Your Tool  <#FFC83D>▍ <gray>Progress",
                "<#FF8A3D>▍ <gray>Shops & Spirit Stones  <#FF6FB0>▍ <gray>Style & Tops",
                "<#90A4AE>▍ <gray>Help & Settings",
                "",
                "<dark_gray>Also: /menu"), true);
        item.editMeta(m -> m.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1));
        // 24J: the pack's gold compass with a swinging needle (abyssal:menu_compass), no enchant glint with it
        String model = plugin.models().crateItem("menu_compass");
        if (model != null) {
            plugin.models().apply(item, model);
            item.editMeta(m -> m.setEnchantmentGlintOverride(false));
        }
        return item;
    }

    /** Puts the compass in slot 9 (moving whatever was there) and removes any extra copies. */
    public void ensure(Player player) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            if (i != SLOT && isCompass(inv.getItem(i))) inv.setItem(i, null);
        }
        ItemStack current = inv.getItem(SLOT);
        if (isCompass(current)) {
            // 24J: an older compass (no picture, or the pack was switched on/off) is swapped for the current one
            ItemStack fresh = build();
            if (!current.isSimilar(fresh)) inv.setItem(SLOT, fresh);
            return;
        }
        if (current != null && !current.getType().isAir()) {
            inv.setItem(SLOT, null);
            for (ItemStack left : inv.addItem(current).values()) player.getWorld().dropItemNaturally(player.getLocation(), left);
        }
        inv.setItem(SLOT, build());
    }

    private void later(Player player) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> { if (player.isOnline()) ensure(player); }, 2L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) { later(event.getPlayer()); }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) { later(event.getPlayer()); }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent event) { later(event.getPlayer()); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(this::isCompass);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL) return;
        if (!isCompass(event.getItem())) return;
        event.setCancelled(true);
        new MainMenu(plugin, event.getPlayer()).open();
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (isCompass(event.getItemDrop().getItemStack())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        if (isCompass(event.getMainHandItem()) || isCompass(event.getOffHandItem())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        boolean hit = isCompass(event.getCurrentItem()) || isCompass(event.getCursor());
        if (event.getClick() == ClickType.NUMBER_KEY) hit |= event.getHotbarButton() == SLOT
                || isCompass(player.getInventory().getItem(event.getHotbarButton()));
        if (event.getClick() == ClickType.SWAP_OFFHAND) hit |= isCompass(player.getInventory().getItemInOffHand());
        if (!hit) return;
        event.setCancelled(true);
        // clicking the compass in your own inventory opens the menu too
        if (isCompass(event.getCurrentItem()) && event.getClickedInventory() == player.getInventory()) {
            Bukkit.getScheduler().runTask(plugin, () -> new MainMenu(plugin, player).open());
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (isCompass(event.getOldCursor())) event.setCancelled(true);
    }
}
