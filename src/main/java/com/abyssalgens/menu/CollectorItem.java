package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.island.Island;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.UUID;

/**
 * The Infinite Collector item. You only carry it while your island has no Collector placed:
 * right-click a block on your island to place it (the item is used up), break the block to get it back.
 * Generator drops go into the island's Collector storage either way. It can be moved around your
 * inventory freely, but not dropped or put into chests (so it can't be lost or copied).
 */
public final class CollectorItem implements Listener {

    /** Preferred hotbar slot (index) when it's given; any free slot is used if this one is taken. */
    public static final int SLOT = 7;

    private final AbyssalGens plugin;

    public CollectorItem(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private boolean is(ItemStack item) {
        return plugin.islands() != null && plugin.islands().isCollectorItem(item);
    }

    /** One Collector item while your island has none placed; none once it's placed (or if you have no island). */
    public void ensure(Player player) {
        if (plugin.islands() == null) return;
        Island island = plugin.islands().islandOf(player.getUniqueId());
        boolean want = island != null && !island.hasCollector();
        PlayerInventory inv = player.getInventory();
        boolean has = false;
        for (int i = 0; i < inv.getSize(); i++) {
            if (!is(inv.getItem(i))) continue;
            if (want && !has) has = true;
            else inv.setItem(i, null);
        }
        if (is(player.getItemOnCursor())) {
            if (want && !has) has = true;
            else player.setItemOnCursor(null);
        }
        if (!want || has) return;
        ItemStack current = inv.getItem(SLOT);
        if (current == null || current.getType().isAir()) inv.setItem(SLOT, plugin.islands().collectorItem());
        else inv.addItem(plugin.islands().collectorItem()); // a full inventory gets it on the next join/world change
    }

    /** Re-checks every online member of the island (after the Collector is placed or picked back up). */
    public void ensureTeam(Island island) {
        ensureLater(Bukkit.getPlayer(island.owner()));
        for (UUID id : island.members().keySet()) ensureLater(Bukkit.getPlayer(id));
    }

    private void ensureLater(Player player) {
        if (player == null) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> { if (player.isOnline()) ensure(player); }, 1L);
    }

    private void later(Player player) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> { if (player.isOnline()) ensure(player); }, 3L);
    }

    public void open(Player player) {
        Island island = plugin.islands().islandOf(player.getUniqueId());
        if (island == null) {
            Text.send(plugin, player, "<red>You need an island first: <white>/is create <name>");
            return;
        }
        player.playSound(player.getLocation(), Sound.BLOCK_CONDUIT_ACTIVATE, 0.5f, 1.5f);
        new CollectorMenu(plugin, player, island).open();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) { later(event.getPlayer()); }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) { later(event.getPlayer()); }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent event) { later(event.getPlayer()); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(this::is); // given back on respawn
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL) return;
        Player player = event.getPlayer();
        // a Sell Wand used in the air sells the collector
        if (event.getAction() == Action.RIGHT_CLICK_AIR && plugin.sellWands() != null && plugin.sellWands().isWand(event.getItem())) {
            if (event.getHand() == EquipmentSlot.HAND) plugin.sellWands().use(player, null);
            return;
        }
        if (!is(event.getItem())) return;
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() == Action.LEFT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_BLOCK) return;
        Block clicked = event.getClickedBlock();
        // generators keep their own right-click menu
        if (clicked != null && plugin.islands().isSpecial(clicked)) return;
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && clicked != null) {
            if (!place(player, clicked, event.getBlockFace())) {
                player.sendActionBar(Text.parse("<red>Place your Collector on your own island. <gray>(/is)"));
            }
            return;
        }
        open(player);
    }

    /** Places the Collector block next to the clicked block and uses up the item. False if this isn't your island. */
    private boolean place(Player player, Block clicked, BlockFace face) {
        var islands = plugin.islands();
        if (!islands.isIslandWorld(clicked.getWorld())) return false;
        Island island = islands.islandAt(clicked);
        if (island == null || !island.isMember(player.getUniqueId())) return false;
        Block target = clicked.getType().isAir() || clicked.isReplaceable() ? clicked : clicked.getRelative(face);
        if (!target.isReplaceable() || !islands.canBuild(player, target) || islands.islandAt(target) != island) {
            player.sendActionBar(Text.parse("<red>You can't place your Collector there."));
            return true;
        }
        islands.moveCollector(island, target);
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (is(hand)) player.getInventory().setItemInMainHand(null);
        ensureTeam(island); // team mates' copies go too
        player.playSound(target.getLocation(), Sound.BLOCK_CONDUIT_ACTIVATE, 0.6f, 1.4f);
        player.sendActionBar(Text.parse("<#00E5FF>Collector placed! <gray>Right-click it to open it · break it to pick it back up."));
        return true;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlace(BlockPlaceEvent event) {
        if (is(event.getItemInHand())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (!is(event.getItemDrop().getItemStack())) return;
        event.setCancelled(true);
        event.getPlayer().sendActionBar(Text.parse("<gray>Place it on your island instead: right-click a block there."));
    }

    /** Free to move inside your own inventory, but it can't go into chests or other menus. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        boolean ownOnly = event.getView().getTopInventory().getType() == InventoryType.CRAFTING;
        if (ownOnly) return;
        boolean outside = event.getClickedInventory() != null && event.getClickedInventory() != player.getInventory();
        boolean bad = false;
        if (outside && is(event.getCursor())) bad = true; // putting it into the chest
        if (!outside && is(event.getCurrentItem()) && event.isShiftClick()) bad = true; // shift-clicking it across
        if (outside && event.getClick() == ClickType.NUMBER_KEY && is(player.getInventory().getItem(event.getHotbarButton()))) bad = true;
        if (outside && event.getClick() == ClickType.SWAP_OFFHAND && is(player.getInventory().getItemInOffHand())) bad = true;
        if (bad) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!is(event.getOldCursor())) return;
        if (event.getView().getTopInventory().getType() == InventoryType.CRAFTING) return;
        int top = event.getView().getTopInventory().getSize();
        for (int raw : event.getRawSlots()) {
            if (raw < top) { event.setCancelled(true); return; }
        }
    }
}
