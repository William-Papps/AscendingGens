package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.island.IslandTrophies;
import com.abyssalgens.menu.IslandTopMenu;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** /istop - the trophy island top GUI (the console gets the top 10 in chat). Admins: /istop refresh. */
public final class IslandTopCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public IslandTopCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("refresh") && sender.hasPermission("abyssalgens.admin")) {
            plugin.trophies().refresh();
            Text.send(plugin, sender, "<green>Domain Top Points updated. <gray>(" + plugin.trophies().ranking().size() + " islands)");
            return true;
        }
        if (sender instanceof Player player) {
            new IslandTopMenu(plugin, player).open();
            return true;
        }
        List<IslandTrophies.Entry> top = plugin.trophies().ranking();
        Text.send(plugin, sender, "<#55FFFF><bold>Domain Top</bold> <gray>(Total Points, next update in "
                + plugin.trophies().nextIn() + ")");
        int max = IslandTrophies.MAX;
        for (int i = 0; i < Math.min(10, top.size()); i++) {
            var e = top.get(i);
            sender.sendMessage(Text.parse("<white>#" + (i + 1) + " <#55FFFF>" + e.island().name() + " <gray>(" + e.island().ownerName()
                    + ") <white>" + e.total() + "<dark_gray>/" + max + " <gray>Points"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        return args.length == 1 && sender.hasPermission("abyssalgens.admin")
                ? Targets.filter(List.of("refresh"), args[0]) : List.of();
    }
}
