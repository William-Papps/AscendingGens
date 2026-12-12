package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.StoreMenu;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/** /store [credits|ranks|gamepasses|boosters], /ranks, /gamepasses */
public final class StoreCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public StoreCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return true;
        }
        String which = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : command.getName().toLowerCase(Locale.ROOT);
        StoreMenu.Tab tab = switch (which) {
            case "ranks", "rank" -> StoreMenu.Tab.RANKS;
            case "gamepasses", "gamepass", "passes" -> StoreMenu.Tab.GAMEPASSES;
            case "boosters", "booster", "boost", "global" -> StoreMenu.Tab.BOOSTERS;
            case "credits", "credit", "packs" -> StoreMenu.Tab.CREDITS;
            case "keys", "key", "crates", "items" -> StoreMenu.Tab.KEYS;
            default -> StoreMenu.Tab.HOME;
        };
        new StoreMenu(plugin, player, tab).open();
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        return args.length == 1 && command.getName().equalsIgnoreCase("store")
                ? Targets.filter(List.of("credits", "ranks", "gamepasses", "boosters", "keys"), args[0]) : List.of();
    }
}
