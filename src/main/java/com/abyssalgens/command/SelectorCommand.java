package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.SelectorMenu;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 *   /selector <ore|crop|fish>            open a selector for yourself
 *   /selector <ore|crop|fish> <player>   console/admin: open it for someone (used by Citizens NPCs)
 */
public final class SelectorCommand implements TabExecutor {

    private static final List<String> TYPES = List.of("ore", "crop", "fish");

    private final AbyssalGens plugin;

    public SelectorCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        ToolMode mode = args.length > 0 ? ToolMode.fromSelector(args[0]) : null;
        if (mode == null) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " <ore|crop|fish> [player]");
            return true;
        }
        Player target;
        if (args.length > 1) {
            if (!sender.hasPermission("abyssalgens.admin")) {
                Text.send(plugin, sender, "<red>You can only open selectors for yourself.");
                return true;
            }
            target = plugin.getServer().getPlayerExact(args[1]);
            if (target == null) {
                Text.send(plugin, sender, "<red><name> is not online.", Text.ph("name", args[1]));
                return true;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            Text.send(plugin, sender, "<red>Usage: /" + label + " <ore|crop|fish> <player>");
            return true;
        }
        plugin.data().getOrLoad(target.getUniqueId(), target.getName());
        new SelectorMenu(plugin, target, mode).open();
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (args.length == 1) return Targets.filter(TYPES, args[0]);
        if (args.length == 2 && sender.hasPermission("abyssalgens.admin")) return Targets.onlineNames(args[1]);
        return List.of();
    }
}
