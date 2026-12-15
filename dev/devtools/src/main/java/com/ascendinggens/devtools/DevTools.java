package com.ascendinggens.devtools;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Locale;

/**
 * Dev-only helpers so scripts (dev/devenv.py over RCON) can drive the test player for in-game screenshots.
 * Only the server console / RCON may use them; a player can never run /agdev, even as op.
 *
 * /agdev sudo <player> <command...>           the player runs the command (opens plugin menus, uses techniques)
 * /agdev click <player> <slot> [left|right|shift_left|shift_right|middle]
 *                                             fires an InventoryClickEvent on the player's open menu, like a real click
 * /agdev close <player>                       closes the player's open menu
 * /agdev title <player>                       prints the open menu's title and filled slots (layout checks)
 * /agdev clear <player>                       removes nearby dropped items / leftover entities around the player
 * /agdev cast <player> [seconds]              casts the rod where the player looks; logs where technique pieces appear
 * /agdev e2e <player> [loop|verify]           end-to-end gameplay scenarios (see e2e/E2E)
 */
public final class DevTools extends JavaPlugin {
    private final ArmorPosePreview armorPreview = new ArmorPosePreview(this);

    @Override
    public void onDisable() {
        armorPreview.close();
    }

    @Override
    public void onEnable() {
        getLogger().warning("AscendingGensDevTools is a DEV-ONLY plugin. Never install it on a live server.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof ConsoleCommandSender) && !(sender instanceof RemoteConsoleCommandSender)) {
            sender.sendMessage("agdev is console/RCON only.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("usage: /agdev <sudo|click|close|title|clear> <player> ...");
            return true;
        }
        Player p = Bukkit.getPlayerExact(args[1]);
        if (p == null) {
            sender.sendMessage("player not online: " + args[1]);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "armorpose" -> {
                if (args.length != 3 || (!args[2].equals("on") && !args[2].equals("off"))) {
                    sender.sendMessage("usage: /agdev armorpose <player> on|off");
                } else if (args[2].equals("on")) {
                    armorPreview.start(p);
                    sender.sendMessage("Started Divine Ascendant torso preview for two minutes.");
                } else {
                    sender.sendMessage(armorPreview.stop(p.getUniqueId()) ? "Removed torso preview." : "No active preview.");
                }
            }
            case "e2e" -> {
                String suite = args.length > 2 ? args[2] : "loop";
                var e2e = new com.ascendinggens.devtools.e2e.E2E(this, p, suite);
                if (args.length > 3) e2e.loadSeconds = Integer.parseInt(args[3]);
                if (args.length > 4) e2e.loadAps = Double.parseDouble(args[4]);
                e2e.start();
                sender.sendMessage("e2e " + suite + " started for " + p.getName() + " (see plugins/AscendingGensDevTools/e2e.log)");
            }
            case "menucrawl" -> {
                String name = args.length > 2 ? args[2] : "run";
                new com.ascendinggens.devtools.e2e.MenuCrawl(this, p, name).start();
                sender.sendMessage("menucrawl " + name + " started for " + p.getName() + " (plugins/AscendingGensDevTools/menucrawl-" + name + ".txt)");
            }
            case "cast" -> {
                CastCheck.run(this, p, args.length > 2 ? Integer.parseInt(args[2]) : 20);
                sender.sendMessage("cast; result in the server log (CAST DONE)");
            }
            case "sudo" -> {
                String cmd = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                if (cmd.startsWith("/")) cmd = cmd.substring(1);
                boolean ok = p.performCommand(cmd);
                sender.sendMessage((ok ? "ran" : "failed") + ": /" + cmd + " as " + p.getName());
            }
            case "click" -> {
                if (args.length < 3) { sender.sendMessage("usage: /agdev click <player> <slot> [type]"); return true; }
                int slot = Integer.parseInt(args[2]);
                ClickType type = args.length > 3 ? ClickType.valueOf(args[3].toUpperCase(Locale.ROOT)) : ClickType.LEFT;
                InventoryView view = p.getOpenInventory();
                InventoryType.SlotType slotType = slot < view.getTopInventory().getSize()
                        ? InventoryType.SlotType.CONTAINER : InventoryType.SlotType.QUICKBAR;
                InventoryAction action = type.isShiftClick() ? InventoryAction.MOVE_TO_OTHER_INVENTORY
                        : type == ClickType.RIGHT ? InventoryAction.PICKUP_HALF : InventoryAction.PICKUP_ALL;
                InventoryClickEvent event = new InventoryClickEvent(view, slotType, slot, type, action);
                Bukkit.getPluginManager().callEvent(event);
                sender.sendMessage("clicked slot " + slot + " (" + type + ") in '" + view.getTitle() + "', cancelled=" + event.isCancelled());
            }
            case "close" -> {
                p.closeInventory();
                sender.sendMessage("closed");
            }
            case "title" -> {
                InventoryView view = p.getOpenInventory();
                StringBuilder sb = new StringBuilder("title='").append(view.getTitle()).append("' type=").append(view.getType());
                var top = view.getTopInventory();
                for (int i = 0; i < top.getSize(); i++) {
                    var item = top.getItem(i);
                    if (item != null && !item.getType().isAir()) sb.append("\n  ").append(i).append(": ").append(item.getType());
                }
                sender.sendMessage(sb.toString());
            }
            case "genrow" -> {
                // /agdev genrow <player> <firstTier> <count> [mutation|-] [perRow]: a review grid of generator stacks
                // on the player's own Domain, 2 blocks apart, starting 3 blocks east of the player
                var ag = (com.abyssalgens.AbyssalGens) Bukkit.getPluginManager().getPlugin("AscendingGens");
                var is = ag.islands().islandOfWorld(p.getWorld());
                if (is == null || args.length < 4) { sender.sendMessage("usage: /agdev genrow <player> <firstTier> <count> [mutation|-] [perRow] (on a Domain)"); return true; }
                int first = Integer.parseInt(args[2]), count = Integer.parseInt(args[3]);
                String mut = args.length > 4 && !args[4].equals("-") ? args[4] : null;
                int per = args.length > 5 ? Integer.parseInt(args[5]) : 10;
                var base = p.getLocation().getBlock().getRelative(3, 0, 0);
                int placed = 0;
                for (int i = 0; i < count; i++) {
                    var tier = ag.islands().settings().tier(first + i);
                    var b = base.getRelative((i % per) * 2, 0, (i / per) * 2);
                    b.getRelative(0, -1, 0).setType(org.bukkit.Material.SMOOTH_STONE, false);
                    var stack = ag.islands().placeGen(is, b, tier, 1);
                    if (stack != null) { stack.mutationKey = mut; placed++; }
                }
                sender.sendMessage("placed " + placed + " generator stacks");
            }
            case "clear" -> {
                int n = 0;
                for (var e : p.getNearbyEntities(32, 32, 32)) {
                    if (e instanceof org.bukkit.entity.Item) { e.remove(); n++; }
                }
                sender.sendMessage("removed " + n + " items");
            }
            default -> sender.sendMessage("unknown subcommand " + args[0]);
        }
        return true;
    }
}
