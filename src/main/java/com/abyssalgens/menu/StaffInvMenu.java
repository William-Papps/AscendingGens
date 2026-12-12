package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.InventoryHistory;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 33A: a read-only view of an inventory: the player's live one (snapshot null) or a saved snapshot.
 * Rows 1-3 = the inventory, row 4 = the hotbar, row 5 = helmet, chestplate, leggings, boots and offhand.
 * Nothing here can be taken out; a snapshot is restored with the Restore button (own permission + confirm screen).
 */
final class StaffInvMenu extends Menu {

    private final StaffUi.Target target;
    private final InventoryHistory.Snapshot snapshot;

    StaffInvMenu(AbyssalGens plugin, Player viewer, StaffUi.Target target, InventoryHistory.Snapshot snapshot) {
        super(plugin, viewer, 6, StaffUi.title((snapshot == null ? "Inventory · " : "Snapshot · ") + target.name()));
        this.target = target;
        this.snapshot = snapshot;
    }

    @Override
    protected void draw() {
        ItemStack[] items;
        if (snapshot != null) {
            items = snapshot.contents();
        } else {
            Player t = target.online();
            if (t == null) {
                set(22, Items.icon(Material.BARRIER, "<red>" + target.name() + " went offline", List.of()));
                items = new ItemStack[InventoryHistory.SLOTS];
            } else {
                ItemStack[] live = t.getInventory().getContents();
                items = new ItemStack[InventoryHistory.SLOTS];
                for (int i = 0; i < Math.min(live.length, items.length); i++) items[i] = live[i] == null ? null : live[i].clone();
            }
        }
        // rows 1-3: inventory slots 9-35, row 4: hotbar 0-8
        for (int i = 9; i < 36; i++) put(i - 9, items[i]);
        for (int i = 0; i < 9; i++) put(27 + i, items[i]);
        // row 5: helmet 39, chest 38, legs 37, boots 36, offhand 40
        slot(36, items[39], "Helmet");
        slot(37, items[38], "Chestplate");
        slot(38, items[37], "Leggings");
        slot(39, items[36], "Boots");
        slot(41, items[40], "Offhand");
        set(40, Items.filler(Material.GRAY_STAINED_GLASS_PANE));
        for (int i = 42; i < 45; i++) set(i, Items.filler(Material.GRAY_STAINED_GLASS_PANE));

        if (snapshot == null) {
            set(45, StaffUi.back(target.name() + "'s profile"), e -> {
                click();
                new StaffProfileMenu(plugin, viewer, target).open();
            });
            set(49, Items.icon(Material.CLOCK, "<white><bold>Refresh", List.of("<gray>Shows what they carry now.")), e -> {
                click();
                redraw();
            });
        } else {
            set(45, StaffUi.back("the snapshot list"), e -> {
                click();
                new StaffSnapshotsMenu(plugin, viewer, target, snapshot.reason == InventoryHistory.Reason.DEATH, 0).open();
            });
            List<String> info = new ArrayList<>(StaffSnapshotsMenu.lore(snapshot));
            info.remove(info.size() - 1); // "click to preview"
            set(48, Items.icon(Material.BOOK, "<white><bold>" + snapshot.reason.label + " <gray>· " + StaffTools.date(snapshot.id), info, false));
            set(47, StaffUi.back(target.name() + "'s profile"), e -> {
                click();
                new StaffProfileMenu(plugin, viewer, target).open();
            });
            restoreButton();
        }
        fill(StaffUi.FRAME_DARK);
    }

    private void restoreButton() {
        boolean can = StaffUi.can(plugin, viewer, "invrestore");
        boolean online = target.online() != null;
        List<String> lore = new ArrayList<>();
        lore.add(StaffUi.LINE);
        lore.add("<gray>Replaces " + target.name() + "'s whole inventory");
        lore.add("<gray>with this snapshot. What they carry");
        lore.add("<gray>now is saved first (Before restore).");
        lore.add(StaffUi.LINE);
        if (snapshot.restored()) lore.add("<gold>Already restored by " + snapshot.restoredBy);
        else if (!can) lore.add("<red>Needs " + plugin.staffTools().needs("invrestore"));
        else if (!online) lore.add("<red>They must be online");
        else lore.add("<yellow>➜ Click to restore (asks to confirm)");
        boolean ready = can && online && !snapshot.restored();
        set(53, Items.icon(ready ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE, "<green><bold>Restore This Inventory", lore, ready), e -> {
            if (!ready) {
                deny();
                if (!can) StaffUi.noPerm(plugin, viewer, "invrestore");
                return;
            }
            click();
            new StaffRestoreMenu(plugin, viewer, target, snapshot).open();
        });
    }

    private void put(int slot, ItemStack item) {
        if (item != null && !item.getType().isAir()) set(slot, item);
    }

    private void slot(int slot, ItemStack item, String label) {
        if (item != null && !item.getType().isAir()) set(slot, item);
        else set(slot, Items.icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "<dark_gray>" + label + ": empty", List.of()));
    }
}
