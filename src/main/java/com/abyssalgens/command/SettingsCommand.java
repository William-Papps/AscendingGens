package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.ToggleMenu;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** /toggles. (18A: /prefix is gone - Rank Styles and Chat Colors are cosmetics now, see /cosmetics.) */
public final class SettingsCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public SettingsCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Players only.");
            return true;
        }
        new ToggleMenu(plugin, player).open();
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        return List.of();
    }
}
