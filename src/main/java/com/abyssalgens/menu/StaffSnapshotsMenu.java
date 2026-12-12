package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.InventoryHistory;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Phase 33A: a player's inventory snapshots (or only their deaths), newest first. Click one to preview it. */
final class StaffSnapshotsMenu extends Menu {

    private static final int PER_PAGE = 45;
    private final StaffUi.Target target;
    private final boolean deathsOnly;
    private final int page;

    StaffSnapshotsMenu(AbyssalGens plugin, Player viewer, StaffUi.Target target, boolean deathsOnly, int page) {
        super(plugin, viewer, 6, StaffUi.title((deathsOnly ? "Deaths · " : "Snapshots · ") + target.name()));
        this.target = target;
        this.deathsOnly = deathsOnly;
        this.page = Math.max(0, page);
    }

    @Override
    protected void draw() {
        List<InventoryHistory.Snapshot> list = new ArrayList<>();
        for (InventoryHistory.Snapshot s : plugin.invHistory().of(target.id())) {
            if (!deathsOnly || s.reason == InventoryHistory.Reason.DEATH) list.add(s);
        }
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        int from = Math.min(page, pages - 1) * PER_PAGE;
        for (int i = 0; i < PER_PAGE && from + i < list.size(); i++) {
            InventoryHistory.Snapshot s = list.get(from + i);
            set(i, Items.icon(icon(s.reason), "<white><bold>" + s.reason.label + " <gray>· " + StaffTools.date(s.id), lore(s),
                    s.reason == InventoryHistory.Reason.DEATH && !s.restored()), e -> {
                click();
                new StaffInvMenu(plugin, viewer, target, s).open();
            });
        }
        if (list.isEmpty()) set(22, Items.icon(Material.STRUCTURE_VOID, "<gray>Nothing saved yet",
                List.of(deathsOnly ? "<gray>No deaths saved." : "<gray>No snapshots saved.")));
        if (page > 0) set(45, StaffUi.page(false, page, pages), e -> new StaffSnapshotsMenu(plugin, viewer, target, deathsOnly, page - 1).open());
        if (page + 1 < pages) set(53, StaffUi.page(true, page, pages), e -> new StaffSnapshotsMenu(plugin, viewer, target, deathsOnly, page + 1).open());
        set(48, StaffUi.back(target.name() + "'s profile"), e -> {
            click();
            new StaffProfileMenu(plugin, viewer, target).open();
        });
        Player online = target.online();
        set(50, Items.icon(Material.WRITABLE_BOOK, "<green><bold>Save a Snapshot Now", List.of(
                StaffUi.LINE, "<gray>Saves what they carry right now.",
                StaffUi.LINE, online != null ? "<yellow>➜ Click to save" : "<red>Only while they're online")), e -> {
            Player t = target.online();
            if (t == null) {
                deny();
                return;
            }
            plugin.invHistory().take(t, InventoryHistory.Reason.MANUAL, null, false, viewer.getName());
            click();
            Text.send(plugin, viewer, "<green>Saved a snapshot of <white>" + t.getName() + "<green>'s inventory.");
            redraw();
        });
        fill(StaffUi.FRAME_DARK);
    }

    static List<String> lore(InventoryHistory.Snapshot s) {
        List<String> lore = new ArrayList<>();
        lore.add(StaffUi.LINE);
        lore.add("<gray>Saved: <white>" + StaffTools.date(s.id));
        lore.add("<gray>Why: <white>" + s.reason.label + (s.by.isEmpty() ? "" : " <dark_gray>(" + s.by + ")"));
        lore.add("<gray>Items: <white>" + s.itemCount() + " <gray>stacks");
        if (s.reason == InventoryHistory.Reason.DEATH) {
            lore.add("");
            lore.add("<gray>World: <white>" + s.world);
            lore.add("<gray>Position: <white>" + (int) Math.floor(s.x) + " " + (int) Math.floor(s.y) + " " + (int) Math.floor(s.z));
            lore.add("<gray>Cause: <white>" + s.cause);
            lore.add(s.kept ? "<gray>Items: <green>kept <dark_gray>(keep-inventory)" : "<gray>Items: <red>dropped");
        }
        if (s.restored()) {
            lore.add("");
            lore.add("<gold>Restored by " + s.restoredBy + " <dark_gray>(" + StaffTools.date(s.restoredAt) + ")");
        }
        lore.add(StaffUi.LINE);
        lore.add("<yellow>➜ Click to preview");
        return lore;
    }

    private static Material icon(InventoryHistory.Reason r) {
        return switch (r) {
            case DEATH -> Material.SKELETON_SKULL;
            case LOGOUT -> Material.OAK_DOOR;
            case PRE_RESTORE -> Material.TOTEM_OF_UNDYING;
            case MANUAL -> Material.WRITABLE_BOOK;
            default -> Material.CLOCK;
        };
    }
}
