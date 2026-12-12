package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Text;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 *   /genslots [player]                     view slots
 *   /genslots add|set <player> <amount>    admin: change max slots
 *   /genslots setused <player> <amount>    admin: fix the used count (Phase 3 tracks this automatically)
 */
public final class GenSlotsCommand implements TabExecutor {

    private static final String ADMIN = "abyssalgens.admin";
    private static final List<String> ADMIN_ACTIONS = List.of("add", "set", "setused");

    private final AbyssalGens plugin;

    public GenSlotsCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                Text.send(plugin, sender, "<red>Usage: /" + label + " <player>");
                return true;
            }
            show(sender, plugin.data().getOrLoad(player.getUniqueId(), player.getName()), "Your");
            return true;
        }

        String action = args[0].toLowerCase(Locale.ROOT);
        if (ADMIN_ACTIONS.contains(action) && sender.hasPermission(ADMIN)) {
            if (args.length < 3) {
                Text.send(plugin, sender, "<red>Usage: /" + label + " " + action + " <player> <amount>");
                return true;
            }
            OfflinePlayer target = Targets.find(args[1]);
            if (target == null) {
                Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[1]));
                return true;
            }
            int amount;
            try {
                amount = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                Text.send(plugin, sender, "<red>Amount must be a whole number.");
                return true;
            }
            String name = Targets.nameOf(target, args[1]);
            plugin.data().edit(target.getUniqueId(), name, data -> {
                switch (action) {
                    case "add" -> data.genSlotsMax(data.genSlotsMax() + amount);
                    case "set" -> data.genSlotsMax(amount);
                    default -> data.genSlotsUsed(amount);
                }
                show(sender, data, name + "'s");
            });
            return true;
        }

        OfflinePlayer target = Targets.find(args[0]);
        if (target == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[0]));
            return true;
        }
        String name = Targets.nameOf(target, args[0]);
        plugin.data().edit(target.getUniqueId(), name, data -> show(sender, data, name + "'s"));
        return true;
    }

    private void show(CommandSender sender, PlayerData data, String owner) {
        Text.send(plugin, sender, "<gray><owner> Gen Slots: <#00E5FF><used><dark_gray>/<#00B4FF><max>",
                Text.ph("owner", owner), Text.ph("used", data.genSlotsUsed()), Text.ph("max", data.genSlotsTotal()));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (args.length == 1) {
            List<String> result = new ArrayList<>();
            if (sender.hasPermission(ADMIN)) result.addAll(Targets.filter(ADMIN_ACTIONS, args[0]));
            result.addAll(Targets.onlineNames(args[0]));
            return result;
        }
        if (args.length == 2 && sender.hasPermission(ADMIN)) return Targets.onlineNames(args[1]);
        return List.of();
    }
}
