package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.CaseMenu;
import com.abyssalgens.menu.CosmeticClearMenu;
import com.abyssalgens.menu.CosmeticsMenu;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Phase 18A:
 *   /cosmetics                    your cosmetics
 *   /cosmetics ah                 the cosmetic Auction House (18B)
 *   /cosmetics clear <player>     (admin) pick cosmetics to take from a player
 *   /case                         warp to the Christmas Case
 *   /case release | lock          (admin) open the case to players / lock it again
 *   /case open                    (admin) the case menu from anywhere
 *   /staff cosmetics              (Admin+) every cosmetic, unlocked
 */
public final class CosmeticCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public CosmeticCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        boolean admin = plugin.store().isAdmin(sender);
        String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        switch (command.getName()) {
            case "case" -> {
                if (sub.equals("resetwinners")) {
                    if (!admin) return noPerm(sender);
                    com.abyssalgens.cosmetic.Cosmetic set = null;
                    if (args.length > 1) {
                        set = plugin.cosmetics().byKey(args[1]);
                        if (set == null) {
                            Text.send(plugin, sender, "<red>No set called " + Text.MM.escapeTags(args[1]) + ".");
                            return true;
                        }
                    }
                    plugin.cosmetics().resetWinners(set);
                    Text.send(plugin, sender, "<#3DDC84>Cleared the winners of " + (set == null ? "every set" : set.styled(0)) + "<#3DDC84>.");
                    return true;
                }
                if (sub.equals("release") || sub.equals("lock")) {
                    if (!admin) return noPerm(sender);
                    boolean on = sub.equals("release");
                    plugin.cosmetics().release(on);
                    Text.send(plugin, sender, on ? "<#3DDC84>The Christmas Case is released! Players can open it now."
                            : "<red>The Christmas Case is locked for players again.");
                    if (on) {
                        plugin.getServer().sendMessage(Text.parse(plugin.getConfig().getString("prefix", "")
                                + "<gradient:#FF1744:#FFFFFF:#00E676><bold>❄ THE CHRISTMAS CASE IS OPEN! ❄</bold></gradient> "
                                + "<gray>Win animated Sets (Rank Style + Chat Color + Glow) and Christmas Omnitool skins! <white>/case"));
                    }
                    return true;
                }
                if (!(sender instanceof Player player)) return playersOnly(sender);
                if (sub.equals("open") && admin) {
                    new CaseMenu(plugin, player).open();
                    return true;
                }
                plugin.warps().warp(player, "case");
                return true;
            }
            case "ah" -> {
                if (!(sender instanceof Player player)) return playersOnly(sender);
                new com.abyssalgens.menu.CosmeticAhMenu(plugin, player, 0).open();
                return true;
            }
            case "staff" -> {
                if (!(sender instanceof Player player)) return playersOnly(sender);
                if (!sub.equals("cosmetics")) return staffSuite(player, sub, args); // 33A
                var data = plugin.data().get(player.getUniqueId());
                if (!plugin.cosmetics().allAccess(data)) {
                    Text.send(plugin, sender, "<red>You can't use that. <gray>Needs the " + plugin.staffTools().needs("cosmetics") + " permission.");
                    return true;
                }
                Text.send(plugin, sender, "<#FF5252>[Staff] <gray>You have every cosmetic unlocked. Wear any of them here.");
                new CosmeticsMenu(plugin, player).open();
                return true;
            }
            default -> {
                if (sub.equals("clear")) {
                    if (!admin) return noPerm(sender);
                    if (!(sender instanceof Player player)) return playersOnly(sender);
                    if (args.length < 2) {
                        Text.send(plugin, sender, "<red>Usage: /" + label + " clear <player>");
                        return true;
                    }
                    var target = Targets.find(args[1]);
                    if (target == null) {
                        Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[1]));
                        return true;
                    }
                    new CosmeticClearMenu(plugin, player, target.getUniqueId(), Targets.nameOf(target, args[1])).open();
                    return true;
                }
                if (!(sender instanceof Player player)) return playersOnly(sender);
                if (sub.equals("ah") || sub.equals("auction")) {
                    new com.abyssalgens.menu.CosmeticAhMenu(plugin, player, 0).open();
                    return true;
                }
                new CosmeticsMenu(plugin, player).open();
                return true;
            }
        }
    }

    private boolean noPerm(CommandSender sender) {
        Text.send(plugin, sender, "<red>You don't have permission.");
        return true;
    }

    private boolean playersOnly(CommandSender sender) {
        Text.send(plugin, sender, "<red>Players only.");
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        boolean admin = plugin.store().isAdmin(sender);
        switch (command.getName()) {
            case "case" -> {
                if (admin && args.length == 2 && args[0].equalsIgnoreCase("resetwinners")) {
                    List<String> keys = new java.util.ArrayList<>();
                    for (var c : plugin.cosmetics().all()) keys.add(c.key());
                    return Targets.filter(keys, args[1]);
                }
                return admin && args.length == 1 ? Targets.filter(List.of("release", "lock", "open", "resetwinners"), args[0]) : List.of();
            }
            case "ah" -> {
                return List.of();
            }
            case "staff" -> {
                if (args.length == 2 && List.of("tp", "bring", "spectate").contains(args[0].toLowerCase(Locale.ROOT))) return Targets.onlineNames(args[1]);
                if (args.length != 1) return List.of();
                List<String> opts = new java.util.ArrayList<>(List.of("menu", "mode", "spectate", "tp", "bring", "reports", "ac", "cosmetics"));
                if (plugin.staffTools() != null && plugin.staffTools().can(sender, "staffmenu")) opts.addAll(Targets.onlineNames(args[0]));
                return Targets.filter(opts, args[0]);
            }
            default -> {
                if (args.length == 1) return Targets.filter(admin ? List.of("ah", "clear") : List.of("ah"), args[0]);
                if (!admin) return List.of();
                if (args.length == 2 && args[0].equalsIgnoreCase("clear")) return Targets.onlineNames(args[1]);
                return List.of();
            }
        }
    }

    private boolean staffNoPerm(Player player, String tool) {
        Text.send(plugin, player, "<red>You can't use that. <gray>Needs the " + plugin.staffTools().needs(tool) + " permission.");
        return true;
    }

    /** 33A: /staff, /staff menu -> the control panel; /staff <player> -> that player's profile. */
    private boolean staffSuite(Player player, String sub, String[] args) {
        var st = plugin.staffTools();
        if (st == null || !st.can(player, "staffmenu")) {
            Text.send(plugin, player, "<red>Only staff can use this.");
            return true;
        }
        if (sub.isEmpty() || sub.equals("menu") || sub.equals("panel")) {
            new com.abyssalgens.menu.StaffPanelMenu(plugin, player).open();
            return true;
        }
        // 33C: the report queue, one report, the anti-cheat list
        if (sub.equals("reports") || (sub.equals("report") && args.length < 2)) {
            if (!st.can(player, "reports")) return staffNoPerm(player, "reports");
            new com.abyssalgens.menu.StaffReportsMenu(plugin, player, com.abyssalgens.menu.StaffReportsMenu.Filter.OPEN, 0).open();
            return true;
        }
        if (sub.equals("report")) {
            if (!st.can(player, "reports")) return staffNoPerm(player, "reports");
            try {
                com.abyssalgens.menu.StaffReportMenu.open(plugin, player, Integer.parseInt(args[1].replace("#", "")));
            } catch (NumberFormatException e) {
                Text.send(plugin, player, "<red>Usage: /staff report <number>");
            }
            return true;
        }
        // 33D: staff mode, spectator, teleports
        if (sub.equals("mode") || sub.equals("staffmode")) {
            if (!st.can(player, "staffmode")) return staffNoPerm(player, "staffmode");
            plugin.staffMode().toggle(player);
            return true;
        }
        if (sub.equals("spectate") || sub.equals("spec")) {
            if (!st.can(player, "spectate")) return staffNoPerm(player, "spectate");
            if (args.length >= 2) {
                Player t = org.bukkit.Bukkit.getPlayerExact(args[1]);
                if (t == null) { Text.send(plugin, player, "<red>" + args[1] + " isn't online."); return true; }
                com.abyssalgens.menu.StaffTeleportMenu.spectateFor(plugin, player, t);
            } else {
                plugin.staffMode().toggleSpectator(player);
            }
            return true;
        }
        if ((sub.equals("tp") || sub.equals("bring")) && args.length >= 2) {
            Player t = org.bukkit.Bukkit.getPlayerExact(args[1]);
            if (t == null) { Text.send(plugin, player, "<red>" + args[1] + " isn't online."); return true; }
            if (sub.equals("tp")) com.abyssalgens.menu.StaffTeleportMenu.teleportFor(plugin, player, t);
            else com.abyssalgens.menu.StaffTeleportMenu.bringFor(plugin, player, t);
            return true;
        }
        if (sub.equals("ac") || sub.equals("anticheat")) {
            if (!st.can(player, "acview")) return staffNoPerm(player, "acview");
            new com.abyssalgens.menu.StaffAcMenu(plugin, player, 0).open();
            return true;
        }
        var target = Targets.find(args[0]);
        if (target == null) {
            Text.send(plugin, player, "<red>" + args[0] + " has never joined. <gray>Usage: /staff [menu | <player> | cosmetics]");
            return true;
        }
        com.abyssalgens.menu.StaffProfileMenu.open(plugin, player, target.getUniqueId(), Targets.nameOf(target, args[0]));
        return true;
    }
}
