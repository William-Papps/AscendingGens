package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.WarpMenu;
import com.abyssalgens.util.Text;
import com.abyssalgens.world.Warps;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Phase 14B:
 *   /warps            the warp menu
 *   /warp <name>      spawn, mine, farm, lake
 *   /mine /farm /lake straight there
 */
public final class WarpCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public WarpCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Only players can warp.");
            return true;
        }
        String name = command.getName();
        if (name.equals("warps") || (name.equals("warp") && args.length == 0)) {
            new WarpMenu(plugin, player).open();
            return true;
        }
        if (name.equals("afk")) {
            // /afk mine | /afk farm, or the AFK zone picker (Phase 32)
            String pick = args.length == 0 ? "" : args[0].toLowerCase(java.util.Locale.ROOT);
            if (pick.startsWith("mine") || pick.startsWith("mining")) plugin.warps().warp(player, "afkmine");
            else if (pick.startsWith("farm")) plugin.warps().warp(player, "afkfarm");
            else new com.abyssalgens.menu.AfkPickMenu(plugin, player).open();
            return true;
        }
        String id = Warps.normalize(name.equals("warp") ? args[0] : name);
        if (id == null) {
            Text.send(plugin, player, "<red>Unknown warp. <gray>Warps: <white>spawn, mine, farm, lake, afkmine, afkfarm, case <dark_gray>(or /warps)");
            return true;
        }
        plugin.warps().warp(player, id);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (command.getName().equals("warp") && args.length == 1) return Targets.filter(Warps.IDS, args[0]);
        if (command.getName().equals("afk") && args.length == 1) return Targets.filter(List.of("mine", "farm"), args[0]);
        return List.of();
    }
}
