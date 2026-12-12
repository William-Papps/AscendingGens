package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.menu.AbilityMenu;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/** 17A: /abilities opens the menu for the tool you're using; /abilities use fires the equipped one. */
public final class AbilityCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public AbilityCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return true;
        }
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return true;
        if (args.length > 0 && List.of("use", "activate", "fire").contains(args[0].toLowerCase(Locale.ROOT))) {
            String why = plugin.abilities().activate(player, data, data.mode());
            if (why != null) Text.send(plugin, player, "<red>" + why);
            return true;
        }
        new AbilityMenu(plugin, player, data.mode()).open();
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return Targets.filter(List.of("use"), args[0]);
        return List.of();
    }
}
