package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.menu.PetMenu;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/** /pets [equipbest|forgeall|hide|show] */
public final class PetCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public PetCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return true;
        }
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return true;
        String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        switch (sub) {
            case "equipbest", "best" -> {
                plugin.pets().equipBest(data);
                plugin.followers().refresh(player);
                Text.send(plugin, player, "<green>Equipped your best pets. <gray>Pet multi: <white>x<m> <#4FC3F7>Qi <dark_gray>| <white>x<mm> <#3DDC84>Spirit Stones",
                        Text.ph("m", Format.compact(plugin.pets().multi(data))),
                        Text.ph("mm", Format.compact(plugin.pets().moneyMulti(plugin.pets().multi(data)))));
            }
            case "forgeall", "forge" -> {
                int n = plugin.pets().forgeAll(data);
                plugin.followers().refresh(player);
                Text.send(plugin, player, n == 0 ? "<red>Nothing to forge yet." : "<gold>Forged <n> times<gray> and equipped your best pets.",
                        Text.ph("n", n));
            }
            case "hide", "show" -> {
                data.hidePets(sub.equals("hide"));
                plugin.followers().refresh(player);
                Text.send(plugin, player, "<gray>Floating pets are now <white><s></white>.", Text.ph("s", sub.equals("hide") ? "hidden" : "shown"));
            }
            default -> new PetMenu(plugin, player).open();
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        return args.length == 1 ? Targets.filter(List.of("equipbest", "forgeall", "hide", "show"), args[0]) : List.of();
    }
}
