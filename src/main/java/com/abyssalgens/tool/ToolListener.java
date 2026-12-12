package com.abyssalgens.tool;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Region;
import org.bukkit.Bukkit;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Soulbound rules (can't drop, store, lose on death), quick mode switching with F,
 * and the Right-Click menu (the rod still casts at the pond). (20A: the potion-effect enchants are gone.)
 */
public final class ToolListener implements Listener {

    private final AbyssalGens plugin;
    private final ToolManager tools;

    public ToolListener(AbyssalGens plugin) {
        this.plugin = plugin;
        this.tools = plugin.tools();
    }

    // ---- giving the tool ----

    @EventHandler(priority = EventPriority.NORMAL)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) tools.ensure(player);
        });
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) tools.ensure(player);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(tools::isTool);
    }

    // ---- soulbound ----

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (tools.isTool(event.getItemDrop().getItemStack())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getType() == InventoryType.CRAFTING) return; // just the player's own inventory
        if (!(event.getWhoClicked() instanceof Player player)) return;

        boolean intoTop = event.getClickedInventory() == top;
        if (event.isShiftClick() && tools.isTool(event.getCurrentItem())) {
            event.setCancelled(true);
        } else if (intoTop && tools.isTool(event.getCursor())) {
            event.setCancelled(true);
        } else if (intoTop && event.getClick() == ClickType.NUMBER_KEY
                && tools.isTool(player.getInventory().getItem(event.getHotbarButton()))) {
            event.setCancelled(true);
        } else if (intoTop && event.getClick() == ClickType.SWAP_OFFHAND
                && tools.isTool(player.getInventory().getItemInOffHand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!tools.isTool(event.getOldCursor())) return;
        int topSize = event.getView().getTopInventory().getSize();
        if (event.getView().getTopInventory().getType() == InventoryType.CRAFTING) return;
        for (int raw : event.getRawSlots()) {
            if (raw < topSize) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFrame(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof ItemFrame)) return;
        ItemStack hand = event.getPlayer().getInventory().getItem(event.getHand());
        if (tools.isTool(hand)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (tools.isTool(event.getPlayerItem())) event.setCancelled(true);
    }

    // ---- mode switching + menu ----

    /** F (swap hands) cycles Pickaxe -> Hoe -> Rod. */
    @EventHandler(ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        boolean mainIsTool = tools.isTool(event.getOffHandItem());   // item moving to the off hand
        boolean offIsTool = tools.isTool(event.getMainHandItem());   // item moving to the main hand
        if (!mainIsTool && !offIsTool) return;
        event.setCancelled(true);
        if (mainIsTool) {
            PlayerData data = plugin.data().get(event.getPlayer().getUniqueId());
            if (data != null) tools.setMode(event.getPlayer(), data.mode().next(), true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        if (!tools.isHolding(player)) return;
        // Generators and the collector open their own menus.
        if (action == Action.RIGHT_CLICK_BLOCK && plugin.islands().isSpecial(event.getClickedBlock())) return;

        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        Region pond = plugin.gameplay().region("pond");
        boolean atPond = pond != null && pond.near(player.getLocation(), 4);

        if (!player.isSneaking()) {
            // Doors, chests, buttons ... still work normally.
            if (action == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null
                    && event.getClickedBlock().getType().isInteractable()) return;
            if (atPond) {
                // At the pond: switch to the rod, then right-click casts like normal.
                if (data.mode() != ToolMode.ROD && plugin.gameplay().autoSwitch) {
                    event.setCancelled(true);
                    tools.setMode(player, ToolMode.ROD, true);
                }
                return;
            }
        }
        // Right-click anywhere else (or Shift + Right-Click anywhere) opens the Omnitool menu.
        event.setCancelled(true);
        new com.abyssalgens.menu.EnchantMenu(plugin, player, data.mode()).open();
    }
}
