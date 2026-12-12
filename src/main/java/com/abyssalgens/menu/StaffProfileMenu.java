package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.InventoryHistory;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 33A: one staff page per player: notes, punishment history, current inventory, inventory snapshots and
 * death logs. Every screen opened from here has a Back button that returns to this profile.
 */
public final class StaffProfileMenu extends Menu {

    private final StaffUi.Target target;

    StaffProfileMenu(AbyssalGens plugin, Player viewer, StaffUi.Target target) {
        super(plugin, viewer, 6, StaffUi.title(target.name()));
        this.target = target;
    }

    /** /staff <player> */
    public static void open(AbyssalGens plugin, Player viewer, java.util.UUID id, String name) {
        new StaffProfileMenu(plugin, viewer, new StaffUi.Target(id, name)).open();
    }

    @Override
    protected void draw() {
        StaffTools st = plugin.staffTools();
        Player online = target.online();
        OfflinePlayer op = Bukkit.getOfflinePlayer(target.id());
        int[] prestige = {-1};
        if (online != null && plugin.data().get(target.id()) != null) prestige[0] = plugin.data().get(target.id()).prestige();
        else plugin.data().edit(target.id(), target.name(), d -> prestige[0] = d.prestige());

        List<String> info = new ArrayList<>();
        info.add(StaffUi.LINE);
        info.add(online != null ? "<green>● Online <dark_gray>(" + online.getWorld().getName() + ", "
                + online.getLocation().getBlockX() + " " + online.getLocation().getBlockY() + " " + online.getLocation().getBlockZ() + ")"
                : "<red>● Offline");
        info.add("<gray>Ascension: <white>" + (prestige[0] < 0 ? "?" : Format.full(prestige[0])));
        if (op.getFirstPlayed() > 0) info.add("<gray>First joined: <white>" + StaffTools.date(op.getFirstPlayed()));
        if (online == null && op.getLastSeen() > 0) info.add("<gray>Last seen: <white>" + StaffTools.date(op.getLastSeen()));
        info.add("");
        var mute = st.mute(target.id());
        var ban = st.ban(target.id());
        info.add("<gray>Muted: " + (mute == null ? "<green>no" : "<gold>yes <dark_gray>(" + (mute.permanent() ? "permanent" : StaffTools.formatDuration(mute.left()) + " left") + ")"));
        info.add("<gray>Banned: " + (ban == null ? "<green>no" : "<red>yes <dark_gray>(" + (ban.permanent() ? "permanent" : StaffTools.formatDuration(ban.left()) + " left") + ")"));
        info.add("<gray>Warnings: <white>" + st.warnings(target.id()));
        info.add(StaffUi.LINE);
        info.add("<dark_gray>" + target.id());
        set(4, StaffUi.head(target.id(), StaffUi.TITLE + target.name(), info));

        // notes
        int notes = plugin.staffNotes().of(target.id()).size();
        button(19, Material.BOOK, "Staff Notes", "notes", List.of(
                "<gray>Private notes staff left", "<gray>about this player.", "", "<gray>Notes: <white>" + notes),
                () -> new StaffNotesMenu(plugin, viewer, target, 0).open());

        // punishments
        var hist = st.history(target.id());
        button(21, Material.IRON_BARS, "Punishment History", "history", List.of(
                "<gray>Every warning, kick, mute", "<gray>and ban, newest first.", "", "<gray>Records: <white>" + hist.size()),
                () -> new StaffHistoryMenu(plugin, viewer, target, 0).open());

        // live inventory
        button(23, Material.CHEST, "Current Inventory", "invsee", List.of(
                "<gray>What they carry right now:", "<gray>inventory, armor and offhand.", "",
                online != null ? "<green>Online" : "<red>Only while they're online"),
                () -> {
                    if (target.online() == null) {
                        deny();
                        return;
                    }
                    new StaffInvMenu(plugin, viewer, target, null).open();
                });

        // snapshots + deaths
        List<InventoryHistory.Snapshot> snaps = plugin.invHistory().of(target.id());
        int deaths = 0;
        for (InventoryHistory.Snapshot s : snaps) if (s.reason == InventoryHistory.Reason.DEATH) deaths++;
        button(25, Material.ENDER_CHEST, "Inventory Snapshots", "invhistory", List.of(
                "<gray>Saved every few minutes, on", "<gray>logout, on death and before", "<gray>every restore.", "",
                "<gray>Snapshots: <white>" + snaps.size(),
                snaps.isEmpty() ? "<dark_gray>None yet" : "<gray>Newest: <white>" + StaffTools.date(snaps.get(0).id)),
                () -> new StaffSnapshotsMenu(plugin, viewer, target, false, 0).open());
        button(30, Material.SKELETON_SKULL, "Death Logs", "invhistory", List.of(
                "<gray>Every death with the world,", "<gray>position, cause and the items", "<gray>they had.", "",
                "<gray>Deaths saved: <white>" + deaths),
                () -> new StaffSnapshotsMenu(plugin, viewer, target, true, 0).open());

        // 33B: punish by category
        int offenses = 0;
        for (var c : plugin.punishCategories().all()) offenses += st.offenses(target.id(), c.id());
        button(28, Material.ANVIL, "Punish", "punish", List.of(
                "<gray>Pick what they did. Each category", "<gray>shows their offenses and exactly", "<gray>what happens next.", "",
                "<gray>Counted offenses: <white>" + offenses),
                () -> new StaffPunishMenu(plugin, viewer, target).open());

        // 33C: reports about this player + their anti-cheat flags
        int openReports = 0, allReports = 0;
        for (var r : plugin.reports().all()) {
            if (!r.target.equals(target.id())) continue;
            allReports++;
            if (r.open()) openReports++;
        }
        StaffReportsMenu.Filter reportFilter = openReports > 0 ? StaffReportsMenu.Filter.OPEN : StaffReportsMenu.Filter.RESOLVED;
        button(32, openReports > 0 ? Material.RED_BANNER : Material.WHITE_BANNER, "Reports", "reports", List.of(
                "<gray>Reports other players made", "<gray>about them.", "",
                "<gray>Open: <white>" + openReports, "<gray>All time: <white>" + allReports),
                () -> new StaffReportsMenu(plugin, viewer, reportFilter, target, 0).open());
        var flags = plugin.acFlags().of(target.id());
        button(34, Material.REDSTONE_TORCH, "Anti-Cheat", "acview", List.of(
                "<gray>Every time they went over an", "<gray>anti-cheat alert level, with", "<gray>the check, VL and position.", "",
                "<gray>Flags saved: <white>" + flags.size(),
                flags.isEmpty() ? "<green>Clean" : "<gray>Last: <white>" + flags.get(0).check() + " <dark_gray>(" + StaffTools.date(flags.get(0).at()) + ")"),
                () -> new StaffAcMenu(plugin, viewer, target, 0).open());

        // 33D: movement + freeze (online only)
        if (online != null) {
            Player on = online;
            button(37, Material.ENDER_PEARL, "Teleport To", "teleport", List.of("<gray>Go to where they are."),
                    () -> StaffTeleportMenu.teleport(plugin, viewer, on));
            button(39, Material.SPYGLASS, "Spectate", "spectate", List.of("<gray>Staff mode + spectator,", "<gray>at their position.",
                    "<dark_gray>/staff spectate to stop"), () -> StaffTeleportMenu.spectate(plugin, viewer, on));
            button(41, Material.LEAD, "Bring Here", "tphere", List.of("<gray>Teleport them to you."),
                    () -> StaffTeleportMenu.bring(plugin, viewer, on));
            boolean frozen = st.frozen(target.id());
            button(43, frozen ? Material.BLUE_ICE : Material.PACKED_ICE, frozen ? "Unfreeze" : "Freeze", "freeze", List.of(
                    frozen ? "<#00E5FF>They are frozen." : "<gray>They can't move or use", frozen ? "" : "<gray>commands until unfrozen."),
                    () -> {
                        String why = st.cantPunish(viewer, target.id(), target.name());
                        Player t = target.online();
                        if (why != null || t == null) {
                            deny();
                            com.abyssalgens.util.Text.send(plugin, viewer, "<red>" + (why != null ? why : target.name() + " went offline."));
                            return;
                        }
                        boolean now = st.toggleFreeze(t);
                        st.notifyStaff("<white><by> " + (now ? "<#00E5FF>froze" : "<#3DDC84>unfroze") + " <white><name>",
                                com.abyssalgens.util.Text.ph("by", viewer.getName()), com.abyssalgens.util.Text.ph("name", t.getName()));
                        redraw();
                    });
        }

        set(49, StaffUi.back("the control panel"), e -> {
            click();
            new StaffPanelMenu(plugin, viewer).open();
        });
        set(45, StaffUi.back("online players"), e -> {
            click();
            new StaffPlayersMenu(plugin, viewer, 0).open();
        });
        fill(StaffUi.FRAME);
    }

    private void button(int slot, Material icon, String name, String tool, List<String> body, Runnable open) {
        boolean ok = StaffUi.can(plugin, viewer, tool);
        List<String> lore = new ArrayList<>();
        lore.add(StaffUi.LINE);
        lore.addAll(body);
        lore.add(StaffUi.LINE);
        lore.add(ok ? "<yellow>➜ Click to open" : "<red>Needs " + plugin.staffTools().needs(tool));
        set(slot, Items.icon(icon, "<#FF5252><bold>" + name, lore, false), e -> {
            if (!ok) {
                deny();
                StaffUi.noPerm(plugin, viewer, tool);
                return;
            }
            click();
            open.run();
        });
    }
}
