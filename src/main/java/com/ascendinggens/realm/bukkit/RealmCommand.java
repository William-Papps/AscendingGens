package com.ascendinggens.realm.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.ascendinggens.realm.RealmLadder;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

/** /realm [player]: opens the Cultivation menu, or (console / other player) prints where someone stands. */
public final class RealmCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public RealmCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 && sender instanceof Player p) {
            new CultivationMenu(plugin, p).open();
            return true;
        }
        Player target = args.length > 0 ? Bukkit.getPlayerExact(args[0]) : null;
        if (target == null) {
            Text.send(plugin, sender, "<red>Usage: /realm [player]");
            return true;
        }
        PlayerData data = plugin.data().get(target.getUniqueId());
        if (data == null) {
            Text.send(plugin, sender, "<red>No data for " + target.getName() + ".");
            return true;
        }
        RealmLadder.Position pos = plugin.realms().of(data);
        Text.send(plugin, sender, "<white>" + target.getName() + "<gray>: <" + pos.realm().color() + ">" + pos.label()
                + " <dark_gray>(Prestige " + Format.full(data.prestige()) + ", " + (int) (pos.progress() * 100) + "% to "
                + (pos.atTop() ? "the top" : pos.nextName()) + ")");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                .filter(n -> n.toLowerCase().startsWith(args[0].toLowerCase())).toList();
        return List.of();
    }
}
