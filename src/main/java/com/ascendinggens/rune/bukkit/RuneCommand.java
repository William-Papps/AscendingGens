package com.ascendinggens.rune.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

/** /runes: the Runes menu. /runes roll [n|all] for keyboard users. Admin: /runes give <player> <rolls>. */
public final class RuneCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public RuneCommand(AbyssalGens plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length >= 3 && args[0].equalsIgnoreCase("give") && sender.hasPermission("abyssalgens.admin")) {
            @SuppressWarnings("deprecation") OfflinePlayer t = Bukkit.getOfflinePlayer(args[1]);
            long n = Long.parseLong(args[2]);
            plugin.runes().giveRolls(t.getUniqueId(), n);
            Text.send(plugin, sender, "<gray>Gave <white>" + n + "<gray> rune rolls to <white>" + args[1] + "<gray>.");
            return true;
        }
        if (!(sender instanceof Player p)) {
            Text.send(plugin, sender, "<red>Usage: /runes give <player> <rolls>");
            return true;
        }
        if (args.length >= 1 && args[0].equalsIgnoreCase("roll")) {
            if (!plugin.runes().unlocked(plugin.data().get(p.getUniqueId()))) {
                Text.send(plugin, p, plugin.realms().lockedMessage(Runes.FEATURE, "Spiritual Runes"));
                return true;
            }
            long n = args.length > 1 ? (args[1].equalsIgnoreCase("all") ? Long.MAX_VALUE : Long.parseLong(args[1])) : 1;
            int got = plugin.runes().roll(p, n, false).size();
            if (got == 0) Text.send(plugin, p, "<red>No stored rolls.");
            return true;
        }
        new RuneMenu(plugin, p).open();
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("roll", "give").stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("roll")) return List.of("1", "10", "all");
        return List.of();
    }
}
