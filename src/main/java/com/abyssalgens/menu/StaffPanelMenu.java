package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.ChatPrompt;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Phase 33A: /staff menu - the staff control panel. */
public final class StaffPanelMenu extends Menu {

    public StaffPanelMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 5, StaffUi.title("Control Panel"));
    }

    @Override
    protected void draw() {
        StaffTools st = plugin.staffTools();
        int staffOnline = 0;
        for (Player p : Bukkit.getOnlinePlayers()) if (st.isStaff(p)) staffOnline++;

        set(4, StaffUi.head(viewer.getUniqueId(), StaffUi.TITLE + viewer.getName(), List.of(
                StaffUi.LINE,
                "<gray>Players online: <white>" + Bukkit.getOnlinePlayers().size(),
                "<gray>Staff online: <white>" + staffOnline,
                "<gray>Vanished: " + (st.vanished(viewer.getUniqueId()) ? "<green>yes" : "<red>no"),
                "<gray>Staff chat: " + (st.staffChatOn(viewer.getUniqueId()) ? "<green>on" : "<red>off"),
                StaffUi.LINE)));

        set(20, Items.icon(Material.PLAYER_HEAD, "<#FF5252><bold>Online Players", List.of(
                StaffUi.LINE,
                "<gray>Pick a player to open their",
                "<gray>profile: notes, punishments,",
                "<gray>inventory history and deaths.",
                StaffUi.LINE,
                "<yellow>➜ Click to open"), false), e -> {
            click();
            new StaffPlayersMenu(plugin, viewer, 0).open();
        });

        set(22, Items.icon(Material.NAME_TAG, "<#FF5252><bold>Find a Player", List.of(
                StaffUi.LINE,
                "<gray>Type any name, online or offline.",
                "<dark_gray>Also: /staff <player>",
                StaffUi.LINE,
                "<yellow>➜ Click to type a name"), false), e -> ChatPrompt.ask(plugin, viewer,
                "<#FF5252>Which player? <gray>Type their name.", name -> {
                    OfflinePlayer op = StaffUi.find(name.trim());
                    if (op == null) {
                        Text.send(plugin, viewer, "<red>Nobody called <white>" + name + "<red> has played here.");
                        return;
                    }
                    new StaffProfileMenu(plugin, viewer, new StaffUi.Target(op.getUniqueId(),
                            op.getName() == null ? name : op.getName())).open();
                }, () -> new StaffPanelMenu(plugin, viewer).open()));

        // 33C: reports + anti-cheat
        int open = plugin.reports().openCount();
        boolean canReports = StaffUi.can(plugin, viewer, "reports");
        set(21, Items.icon(open > 0 ? Material.RED_BANNER : Material.WHITE_BANNER, "<#FF5252><bold>Reports <gray>(" + open + " open)", List.of(
                StaffUi.LINE, "<gray>Player reports from /report.", "<gray>Claim them, add notes, resolve.",
                StaffUi.LINE, canReports ? "<yellow>➜ Click to open the queue" : "<red>Needs " + st.needs("reports")), open > 0), e -> {
            if (!canReports) {
                deny();
                StaffUi.noPerm(plugin, viewer, "reports");
                return;
            }
            click();
            new StaffReportsMenu(plugin, viewer, StaffReportsMenu.Filter.OPEN, 0).open();
        });
        int flags24 = plugin.acFlags().recent(System.currentTimeMillis() - 86_400_000L).size();
        boolean canAc = StaffUi.can(plugin, viewer, "acview");
        set(23, Items.icon(Material.REDSTONE_TORCH, "<#FF5252><bold>Anti-Cheat <gray>(" + flags24 + " in 24h)", List.of(
                StaffUi.LINE, "<gray>Every anti-cheat flag from the", "<gray>last 24 hours. Click one to open", "<gray>that player's profile.",
                StaffUi.LINE, canAc ? "<yellow>➜ Click to open" : "<red>Needs " + st.needs("acview")), false), e -> {
            if (!canAc) {
                deny();
                StaffUi.noPerm(plugin, viewer, "acview");
                return;
            }
            click();
            new StaffAcMenu(plugin, viewer, 0).open();
        });

        List<String> logLore = new ArrayList<>(List.of(StaffUi.LINE,
                "<gray>Every punishment, note and",
                "<gray>inventory restore, newest first.",
                "<dark_gray>Also saved in staff-log.txt",
                StaffUi.LINE));
        logLore.add(StaffUi.can(plugin, viewer, "stafflog") ? "<yellow>➜ Click to open" : "<red>Needs " + st.needs("stafflog"));
        set(24, Items.icon(Material.WRITABLE_BOOK, "<#FF5252><bold>Staff Log", logLore, false), e -> {
            if (!StaffUi.can(plugin, viewer, "stafflog")) {
                deny();
                StaffUi.noPerm(plugin, viewer, "stafflog");
                return;
            }
            click();
            new StaffLogMenu(plugin, viewer, 0).open();
        });

        boolean vanished = st.vanished(viewer.getUniqueId());
        set(30, Items.icon(vanished ? Material.ENDER_EYE : Material.ENDER_PEARL,
                "<white><bold>Vanish: " + (vanished ? "<green>ON" : "<red>OFF"), List.of(
                        StaffUi.LINE, "<gray>Hide from players (not from staff).",
                        StaffUi.LINE, StaffUi.can(plugin, viewer, "vanish") ? "<yellow>➜ Click to toggle" : "<red>Needs " + st.needs("vanish")),
                vanished), e -> {
            if (!StaffUi.can(plugin, viewer, "vanish")) {
                deny();
                StaffUi.noPerm(plugin, viewer, "vanish");
                return;
            }
            click();
            boolean on = st.toggleVanish(viewer);
            Text.send(plugin, viewer, on ? "<green>You are vanished." : "<red>You are visible again.");
            redraw();
        });

        boolean chat = st.staffChatOn(viewer.getUniqueId());
        set(32, Items.icon(chat ? Material.LIME_DYE : Material.GRAY_DYE,
                "<white><bold>Staff Chat: " + (chat ? "<green>ON" : "<red>OFF"), List.of(
                        StaffUi.LINE, "<gray>When on, everything you type", "<gray>goes to staff chat.",
                        "<dark_gray>/s <message> always works.", StaffUi.LINE, "<yellow>➜ Click to toggle"), chat), e -> {
            if (!StaffUi.can(plugin, viewer, "chat")) {
                deny();
                StaffUi.noPerm(plugin, viewer, "chat");
                return;
            }
            click();
            st.toggleStaffChat(viewer.getUniqueId());
            redraw();
        });

        // 33D: staff mode + teleport
        boolean inMode = plugin.staffMode().active(viewer.getUniqueId());
        boolean canMode = StaffUi.can(plugin, viewer, "staffmode");
        set(31, Items.icon(inMode ? Material.NETHERITE_HELMET : Material.IRON_HELMET,
                "<white><bold>Staff Mode: " + (inMode ? "<green>ON" : "<red>OFF"), List.of(
                        StaffUi.LINE,
                        "<gray>Saves your inventory, location and",
                        "<gray>game mode, then gives you the staff",
                        "<gray>hotbar: teleport, inspect, inventory,",
                        "<gray>freeze, vanish, spectator.",
                        "<gray>Everything comes back when you leave",
                        "<gray>(or log in again after a disconnect).",
                        "<dark_gray>/staff mode",
                        StaffUi.LINE,
                        canMode ? "<yellow>➜ Click to turn " + (inMode ? "off" : "on") : "<red>Needs " + st.needs("staffmode")), inMode), e -> {
            if (!canMode) {
                deny();
                StaffUi.noPerm(plugin, viewer, "staffmode");
                return;
            }
            click();
            viewer.closeInventory();
            plugin.staffMode().toggle(viewer);
        });
        boolean canTp = StaffUi.can(plugin, viewer, "teleport");
        set(13, Items.icon(Material.ENDER_EYE, "<#FF5252><bold>Teleport & Spectate", List.of(
                StaffUi.LINE, "<gray>Teleport to a player, spectate them", "<gray>or bring them to you.",
                "<dark_gray>/staff tp <player> · /staff bring <player>", "<dark_gray>/staff spectate",
                StaffUi.LINE, canTp ? "<yellow>➜ Click to pick a player" : "<red>Needs " + st.needs("teleport")), false), e -> {
            if (!canTp) {
                deny();
                StaffUi.noPerm(plugin, viewer, "teleport");
                return;
            }
            click();
            new StaffTeleportMenu(plugin, viewer, 0).open();
        });

        set(40, Items.icon(Material.BARRIER, "<red><bold>Close", List.of()), e -> viewer.closeInventory());
        fill(StaffUi.FRAME);
    }
}
