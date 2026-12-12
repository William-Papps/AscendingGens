package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.menu.EnchantMenu;
import com.abyssalgens.util.Text;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 *   /omnitool                  gives the Omnitool back if missing, then opens its menu
 *   /omnitool take <player>    29D (LuckPerms node abyssalgens.staff.tooltake): takes a player's
 *                              Omnitool away until it is given back (stays taken through rejoins)
 *   /omnitool give <player>    29D: gives it back into their inventory
 */
public final class OmnitoolCommand implements TabExecutor {

    private static final String TOOL = "tooltake";

    private final AbyssalGens plugin;

    public OmnitoolCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (args.length > 0 && (args[0].equalsIgnoreCase("take") || args[0].equalsIgnoreCase("give"))
                && plugin.staffTools().can(sender, TOOL)) {
            takeOrGive(sender, label, args);
            return true;
        }
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Players only.");
            return true;
        }
        PlayerData data = plugin.data().getOrLoad(player.getUniqueId(), player.getName());
        if (data.toolTaken()) {
            Text.send(plugin, player, "<red>Your Omnitool was taken by staff. <gray>Ask a staff member to give it back.");
            return true;
        }
        plugin.tools().ensure(player);
        new EnchantMenu(plugin, player, data.mode()).open();
        return true;
    }

    private void takeOrGive(CommandSender sender, String label, String[] args) {
        boolean take = args[0].equalsIgnoreCase("take");
        if (args.length < 2) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " " + (take ? "take" : "give") + " <player>");
            return;
        }
        OfflinePlayer target = Targets.find(args[1]);
        if (target == null) {
            Text.send(plugin, sender, "<red>No player called <white>" + args[1] + "<red> has joined before.");
            return;
        }
        String name = Targets.nameOf(target, args[1]);
        boolean[] already = {false};
        plugin.data().edit(target.getUniqueId(), name, d -> {
            already[0] = d.toolTaken() == take;
            d.toolTaken(take);
        });
        Player online = target.getPlayer();
        if (online != null) {
            if (take) {
                plugin.tools().removeAll(online);
                online.closeInventory();
                Text.send(plugin, online, "<red>A staff member took your Omnitool.");
            } else {
                plugin.tools().ensure(online);
                Text.send(plugin, online, "<green>A staff member gave your Omnitool back.");
            }
        }
        if (already[0]) {
            Text.send(plugin, sender, "<gray>" + name + (take ? "'s Omnitool was already taken." : " already has their Omnitool."));
        } else if (take) {
            Text.send(plugin, sender, "<green>Took <white>" + name + "<green>'s Omnitool. <gray>/" + label + " give " + name + " gives it back"
                    + (online == null ? " <dark_gray>(offline: it's gone when they join)" : "."));
        } else {
            Text.send(plugin, sender, "<green>Gave <white>" + name + "<green> their Omnitool back"
                    + (online == null ? " <dark_gray>(offline: they get it when they join)" : "."));
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (!plugin.staffTools().can(sender, TOOL)) return List.of();
        if (args.length == 1) return Targets.filter(List.of("take", "give"), args[0].toLowerCase(Locale.ROOT));
        if (args.length == 2) return Targets.onlineNames(args[1]);
        return List.of();
    }
}
