package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.island.GenTier;
import com.abyssalgens.island.Island;
import com.abyssalgens.menu.CollectorMenu;
import com.abyssalgens.menu.GeneratorShopMenu;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 *   /gens                              generator shop
 *   /gens give <player> <tier> [amount]  admin: free generator items
 *   /collector                         open your Infinite Collector from anywhere
 */
public final class GensCommand implements TabExecutor {

    private static final String ADMIN = "abyssalgens.admin";

    private final AbyssalGens plugin;

    public GensCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (command.getName().equals("gens") && args.length > 0 && args[0].equalsIgnoreCase("give")
                && sender.hasPermission(ADMIN)) {
            give(sender, args);
            return true;
        }
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return true;
        }
        // economy overhaul: /gens overclock [max]
        if (command.getName().equals("gens") && args.length > 0 && args[0].equalsIgnoreCase("overclock")) {
            var data = plugin.data().get(player.getUniqueId());
            if (data != null && args.length > 1 && args[1].equalsIgnoreCase("max")) {
                int bought = plugin.islands().settings().overclock().buy(data, Integer.MAX_VALUE);
                Text.send(plugin, player, bought > 0 ? "<gray>Overclock <white>+" + bought + "<gray> (level <white>" + data.genOverclock() + "<gray>)."
                        : "<red>You can't buy an Overclock level right now (Spirit Stones or your prestige cap).");
                return true;
            }
            new com.abyssalgens.menu.OverclockMenu(plugin, player).open();
            return true;
        }
        if (command.getName().equals("collector")) {
            Island island = plugin.islands().islandOf(player.getUniqueId());
            if (island == null) {
                Text.send(plugin, player, "<red>You need a domain first: <white>/is create <name>");
                return true;
            }
            new CollectorMenu(plugin, player, island).open();
            return true;
        }
        new GeneratorShopMenu(plugin, player).open();
        return true;
    }

    private void give(CommandSender sender, String[] args) {
        if (args.length < 3) {
            Text.send(plugin, sender, "<red>Usage: /gens give <player> <tier> [amount]");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            Text.send(plugin, sender, "<red><name> isn't online.", Text.ph("name", args[1]));
            return;
        }
        int tier, amount;
        try {
            tier = Integer.parseInt(args[2]);
            amount = args.length > 3 ? Integer.parseInt(args[3]) : 1;
        } catch (NumberFormatException e) {
            Text.send(plugin, sender, "<red>Tier and amount must be whole numbers.");
            return;
        }
        int max = plugin.islands().settings().maxTier();
        if (tier < 1 || tier > max || amount < 1 || amount > 2304) {
            Text.send(plugin, sender, "<red>Tier must be 1-<max> and amount 1-2304.", Text.ph("max", max));
            return;
        }
        GenTier genTier = plugin.islands().settings().tier(tier);
        plugin.islands().give(target, genTier, amount);
        Text.send(plugin, sender, "<gray>Gave <white><amount>x <tier></white> to <#5EE6B0><name><gray>.",
                Text.ph("amount", amount), Text.ph("tier", genTier.name()), Text.ph("name", target.getName()));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (!command.getName().equals("gens") || !sender.hasPermission(ADMIN)) return List.of();
        if (args.length == 1) return Targets.filter(List.of("give"), args[0]);
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) return Targets.onlineNames(args[1]);
        return List.of();
    }
}
