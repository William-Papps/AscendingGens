package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.InventoryHistory;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Phase 33A: confirm screen for restoring an inventory snapshot. One restore per screen, however fast you click. */
final class StaffRestoreMenu extends Menu {

    private final StaffUi.Target target;
    private final InventoryHistory.Snapshot snapshot;
    private boolean used;

    StaffRestoreMenu(AbyssalGens plugin, Player viewer, StaffUi.Target target, InventoryHistory.Snapshot snapshot) {
        super(plugin, viewer, 3, StaffUi.title("Confirm Restore"));
        this.target = target;
        this.snapshot = snapshot;
    }

    @Override
    protected void draw() {
        List<String> info = new ArrayList<>();
        info.add(StaffUi.LINE);
        info.add("<gray>Player: <white>" + target.name());
        info.add("<gray>Snapshot: <white>" + snapshot.reason.label + " <dark_gray>(" + StaffTools.date(snapshot.id) + ")");
        info.add("<gray>Items: <white>" + snapshot.itemCount() + " <gray>stacks");
        info.add("");
        info.add("<gray>Their current inventory is <white>replaced");
        info.add("<gray>and saved first as a <white>Before restore");
        info.add("<gray>snapshot, so this can be undone.");
        if (snapshot.reason == InventoryHistory.Reason.DEATH && !snapshot.kept) {
            info.add("");
            info.add("<gold>Their death drops still on the ground");
            info.add("<gold>or carried by online players are removed.");
        }
        info.add(StaffUi.LINE);
        set(13, Items.icon(Material.ENDER_CHEST, "<white><bold>Restore " + target.name() + "'s inventory?", info, false));

        set(11, Items.icon(Material.LIME_CONCRETE, "<green><bold>CONFIRM", List.of("<gray>Restore this snapshot now.")), e -> confirm());
        set(15, Items.icon(Material.RED_CONCRETE, "<red><bold>CANCEL", List.of("<gray>Back to the preview.")), e -> {
            click();
            new StaffInvMenu(plugin, viewer, target, snapshot).open();
        });
        fill(StaffUi.FRAME);
    }

    private void confirm() {
        if (used) return;
        used = true;
        if (!StaffUi.can(plugin, viewer, "invrestore")) {
            deny();
            StaffUi.noPerm(plugin, viewer, "invrestore");
            viewer.closeInventory();
            return;
        }
        InventoryHistory.RestoreResult r = plugin.invHistory().restore(viewer, target.id(), snapshot.id);
        viewer.closeInventory();
        if (!r.ok()) {
            deny();
            Text.send(plugin, viewer, "<red>" + r.message());
            return;
        }
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.8f, 1.2f);
        String details = snapshot.reason.label + " snapshot from " + StaffTools.date(snapshot.id)
                + (r.purged() > 0 ? ", removed " + r.purged() + " dropped items" : "");
        plugin.staffLog().log("RESTORE", viewer.getName(), target.name(), details);
        Text.send(plugin, viewer, "<green>Restored <white>" + target.name() + "<green>'s inventory <gray>(" + details + ")<green>.");
        Player t = target.online();
        if (t != null) Text.send(plugin, t, "<#FF5252>Staff restored your inventory.");
        plugin.staffTools().notifyStaff("<gray><staff> restored <white><target><gray>'s inventory (" + snapshot.reason.label + ").",
                net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("staff", viewer.getName()),
                net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("target", target.name()));
    }
}
