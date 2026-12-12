package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.RingZoneMenu;
import com.abyssalgens.menu.RingsMenu;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** 25B: /rings [zones|forge] and /ringzones. 25C: /forge. */
public final class RingCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public RingCommand(AbyssalGens plugin) {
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
        if (command.getName().equalsIgnoreCase("forge") || (args.length > 0 && args[0].equalsIgnoreCase("forge"))) {
            new com.abyssalgens.menu.ForgeMenu(plugin, player).open();   // 25C
            return true;
        }
        boolean zones = command.getName().equalsIgnoreCase("ringzones")
                || (args.length > 0 && args[0].toLowerCase(java.util.Locale.ROOT).startsWith("zone"));
        if (zones) new RingZoneMenu(plugin, player).open();
        else new RingsMenu(plugin, player).open();
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        return args.length == 1 && command.getName().equalsIgnoreCase("rings") ? Targets.filter(List.of("zones", "forge"), args[0]) : List.of();
    }
}
