package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.store.Store;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /setrank <player> <rank>
 *   rank = a staff rank (staff.yml: helper, mod, srmod, admin, manager, dev, owner)
 *        | a store rank (store.yml: disciple ... emperor)
 *        | nostaff (remove the staff rank) | member (remove the store rank) | none (remove both)
 */
public final class SetRankCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public SetRankCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!sender.hasPermission("abyssalgens.admin")) {
            Text.send(plugin, sender, "<red>You don't have permission.");
            return true;
        }
        Store store = plugin.store();
        if (args.length < 2) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " <player> <rank>");
            Text.send(plugin, sender, "<gray>Staff: <white>" + String.join(", ", store.staffRanks().stream().map(Store.StaffRank::id).toList()));
            Text.send(plugin, sender, "<gray>Store: <white>" + String.join(", ", store.ranks().stream().map(Store.Rank::id).toList())
                    + " <dark_gray>| <gray>nostaff, member, none");
            return true;
        }
        var target = Targets.find(args[0]);
        if (target == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[0]));
            return true;
        }
        String name = Targets.nameOf(target, args[0]);
        String id = args[1].toLowerCase(Locale.ROOT);
        Store.StaffRank staff = store.staffRank(id);
        Store.Rank rank = store.rank(id);
        String result;
        switch (id) {
            case "none" -> {
                plugin.data().edit(target.getUniqueId(), name, d -> { d.staffRank(null); store.setRank(d, null); });
                result = "<gray>no rank";
            }
            case "nostaff" -> {
                plugin.data().edit(target.getUniqueId(), name, d -> d.staffRank(null));
                result = "<gray>no staff rank";
            }
            case "member", "nodonor" -> {
                plugin.data().edit(target.getUniqueId(), name, d -> store.setRank(d, null));
                result = "<gray>no store rank";
            }
            default -> {
                if (staff != null) {
                    plugin.data().edit(target.getUniqueId(), name, d -> d.staffRank(staff.id()));
                    result = staff.styled();
                } else if (rank != null) {
                    plugin.data().edit(target.getUniqueId(), name, d -> store.setRank(d, rank));
                    result = rank.styled();
                } else {
                    Text.send(plugin, sender, "<red>Unknown rank '<id>'. <gray>Type /" + label + " to see them.", Text.ph("id", id));
                    return true;
                }
            }
        }
        Text.send(plugin, sender, "<#5EE6B0>Set <white><name></white>'s rank: " + result, Text.ph("name", name));
        Player online = target.getPlayer();
        if (online != null && !online.equals(sender)) {
            Text.send(plugin, online, "<gray>Your rank was set to " + result + "<gray>.");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (!sender.hasPermission("abyssalgens.admin")) return List.of();
        if (args.length == 1) return Targets.onlineNames(args[0]);
        if (args.length == 2) {
            List<String> ids = new ArrayList<>();
            plugin.store().staffRanks().forEach(s -> ids.add(s.id()));
            plugin.store().ranks().forEach(r -> ids.add(r.id()));
            ids.addAll(List.of("nostaff", "member", "none"));
            return Targets.filter(ids, args[1]);
        }
        return List.of();
    }
}
