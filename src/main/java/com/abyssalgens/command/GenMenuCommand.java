package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.island.Island;
import com.abyssalgens.menu.GenListMenu;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** 24D: /genmenu opens every generator stack on your island (upgrade all, pick up all). */
public final class GenMenuCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public GenMenuCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Players only.");
            return true;
        }
        Island island = plugin.islands().islandOf(player.getUniqueId());
        if (island == null) {
            Text.send(plugin, player, "<red>You don't have an island yet. <gray>Make one: <white>/is create <name>");
            return true;
        }
        new GenListMenu(plugin, player, island).open();
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        return List.of();
    }
}
