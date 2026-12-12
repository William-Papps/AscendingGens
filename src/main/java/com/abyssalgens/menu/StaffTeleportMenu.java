package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.staff.StaffMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Teleports;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Phase 33D: online players for staff movement. Left-click teleports to them, right-click spectates them
 * (turns on staff mode + spectator), shift-left-click brings them to you (Mod+).
 */
public final class StaffTeleportMenu extends Menu {

    private static final int PER_PAGE = 45;
    private final int page;

    public StaffTeleportMenu(AbyssalGens plugin, Player viewer, int page) {
        super(plugin, viewer, 6, StaffUi.title("Teleport"));
        this.page = Math.max(0, page);
    }

    @Override
    protected void draw() {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        players.remove(viewer);
        players.sort(Comparator.comparing(p -> p.getName().toLowerCase(java.util.Locale.ROOT)));
        int pages = Math.max(1, (players.size() + PER_PAGE - 1) / PER_PAGE);
        int from = Math.min(page, pages - 1) * PER_PAGE;
        boolean bring = StaffUi.can(plugin, viewer, "tphere");
        boolean spec = StaffUi.can(plugin, viewer, "spectate");
        for (int i = 0; i < PER_PAGE && from + i < players.size(); i++) {
            Player p = players.get(from + i);
            PlayerData data = plugin.data().get(p.getUniqueId());
            List<String> lore = new ArrayList<>();
            lore.add(StaffUi.LINE);
            lore.add("<gray>World: <white>" + p.getWorld().getName());
            lore.add("<gray>At: <white>" + p.getLocation().getBlockX() + " " + p.getLocation().getBlockY() + " " + p.getLocation().getBlockZ());
            lore.add("<gray>Ascension: <white>" + (data == null ? "?" : Format.full(data.prestige())));
            lore.add(StaffUi.LINE);
            lore.add("<yellow>Left-click <gray>teleport to them");
            if (spec) lore.add("<yellow>Right-click <gray>spectate them");
            if (bring) lore.add("<yellow>Shift-left-click <gray>bring them to you");
            set(i, StaffUi.head(p.getUniqueId(), "<white><bold>" + p.getName(), lore), e -> {
                if (e.isShiftClick() && e.isLeftClick()) bring(plugin, viewer, p);
                else if (e.isRightClick()) spectate(plugin, viewer, p);
                else teleport(plugin, viewer, p);
            });
        }
        if (page > 0) set(45, StaffUi.page(false, page, pages), e -> new StaffTeleportMenu(plugin, viewer, page - 1).open());
        if (page + 1 < pages) set(53, StaffUi.page(true, page, pages), e -> new StaffTeleportMenu(plugin, viewer, page + 1).open());
        set(49, StaffUi.back("the control panel"), e -> {
            click();
            new StaffPanelMenu(plugin, viewer).open();
        });
        fill(StaffUi.FRAME_DARK);
    }

    static void teleport(AbyssalGens plugin, Player staff, Player target) {
        if (!StaffUi.can(plugin, staff, "teleport")) {
            StaffUi.noPerm(plugin, staff, "teleport");
            return;
        }
        staff.closeInventory();
        Teleports.send(plugin, staff, target.getLocation());
        Text.send(plugin, staff, "<gray>Teleported to <white>" + target.getName() + "<gray>.");
    }

    static void spectate(AbyssalGens plugin, Player staff, Player target) {
        if (!StaffUi.can(plugin, staff, "spectate")) {
            StaffUi.noPerm(plugin, staff, "spectate");
            return;
        }
        staff.closeInventory();
        StaffMode mode = plugin.staffMode();
        if (staff.getGameMode() != GameMode.SPECTATOR) mode.toggleSpectator(staff); // turns staff mode on first
        if (staff.getGameMode() != GameMode.SPECTATOR) return;
        Teleports.send(plugin, staff, target.getLocation());
        Text.send(plugin, staff, "<gray>Spectating <white>" + target.getName() + "<gray>. <white>/staff spectate<gray> to stop, <white>/staff mode<gray> to leave staff mode.");
    }

    static void bring(AbyssalGens plugin, Player staff, Player target) {
        if (!StaffUi.can(plugin, staff, "tphere")) {
            StaffUi.noPerm(plugin, staff, "tphere");
            return;
        }
        staff.closeInventory();
        Teleports.send(plugin, target, staff.getLocation());
        Text.send(plugin, staff, "<gray>Brought <white>" + target.getName() + "<gray> to you.");
        Text.send(plugin, target, "<#FF5252>A staff member teleported you.");
        plugin.staffLog().log("TPHERE", staff.getName(), target.getName(), staff.getWorld().getName() + " "
                + staff.getLocation().getBlockX() + " " + staff.getLocation().getBlockY() + " " + staff.getLocation().getBlockZ());
    }

    /** For /staff tp|bring|spectate <player>. */
    public static void teleportFor(AbyssalGens plugin, Player staff, Player target) { teleport(plugin, staff, target); }
    public static void bringFor(AbyssalGens plugin, Player staff, Player target) { bring(plugin, staff, target); }
    public static void spectateFor(AbyssalGens plugin, Player staff, Player target) { spectate(plugin, staff, target); }

    /** What the staff mode hotbar opens. */
    public static StaffMode.Actions actions(AbyssalGens plugin) {
        return new StaffMode.Actions() {
            @Override public void teleportMenu(Player staff) { new StaffTeleportMenu(plugin, staff, 0).open(); }
            @Override public void profile(Player staff, Player target) {
                new StaffProfileMenu(plugin, staff, new StaffUi.Target(target.getUniqueId(), target.getName())).open();
            }
            @Override public void invsee(Player staff, Player target) {
                new StaffInvMenu(plugin, staff, new StaffUi.Target(target.getUniqueId(), target.getName()), null).open();
            }
            @Override public void panel(Player staff) { new StaffPanelMenu(plugin, staff).open(); }
        };
    }
}
