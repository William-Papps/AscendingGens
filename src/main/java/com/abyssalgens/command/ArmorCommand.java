package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.ArmorMenu;
import com.abyssalgens.menu.ArmorSetsMenu;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** /armor [sets] */
public final class ArmorCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public ArmorCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return true;
        }
        plugin.data().getOrLoad(player.getUniqueId(), player.getName());
        if (args.length > 0 && args[0].equalsIgnoreCase("sets")) new ArmorSetsMenu(plugin, player).open();
        else new ArmorMenu(plugin, player).open();
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        return args.length == 1 ? Targets.filter(List.of("sets"), args[0]) : List.of();
    }
}
