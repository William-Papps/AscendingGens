package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.crate.Crates;
import com.abyssalgens.menu.CrateMenu;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 *   /crates                                 open the crate menu
 *   /crates give <player> <key> <amount>    (admin) give keys, also usable from the console / store
 */
public final class CrateCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public CrateCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("give") && plugin.store().isAdmin(sender)) {
            give(sender, label, args);
            return true;
        }
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " give <player> <key> <amount>");
            return true;
        }
        plugin.data().getOrLoad(player.getUniqueId(), player.getName());
        new CrateMenu(plugin, player).open();
        return true;
    }

    private void give(CommandSender sender, String label, String[] args) {
        if (args.length < 3) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " give <player> <key> [amount]");
            return;
        }
        var target = Targets.find(args[1]);
        Crates.Key key = plugin.crates().key(args[2]);
        if (target == null || key == null) {
            Text.send(plugin, sender, "<red>Unknown player or key. Keys: <keys>",
                    Text.ph("keys", String.join(", ", plugin.crates().keys().stream().map(Crates.Key::id).toList())));
            return;
        }
        long amount = 1;
        if (args.length > 3) {
            try {
                amount = Long.parseLong(args[3]);
            } catch (NumberFormatException ignored) { }
        }
        long add = Math.max(1, amount);
        String name = Targets.nameOf(target, args[1]);
        plugin.data().edit(target.getUniqueId(), name, data -> plugin.crates().give(data, key, add));
        Text.send(plugin, sender, "<#00E5FF>Gave <name> <amount>x <key>.", Text.ph("name", name),
                Text.ph("amount", add), Text.ph("key", key.name()));
        Player online = target.getPlayer();
        if (online != null) {
            Text.send(plugin, online, "<gray>You received <white><amount>x " + key.styled() + "<gray>! Open it in <white>/crates",
                    Text.ph("amount", add));
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (!plugin.store().isAdmin(sender)) return List.of();
        if (args.length == 1) return Targets.filter(List.of("give"), args[0]);
        if (!args[0].equalsIgnoreCase("give")) return List.of();
        if (args.length == 2) return Targets.onlineNames(args[1]);
        if (args.length == 3) {
            return Targets.filter(plugin.crates().keys().stream().map(Crates.Key::id).toList(), args[2].toLowerCase(Locale.ROOT));
        }
        if (args.length == 4) return Targets.filter(List.of("1", "10", "64"), args[3]);
        return List.of();
    }
}
