package com.ascendinggens.cultivation;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

/** /realm: your realm, layer, progress to the next layer and realm, and what the next realm unlocks. /realm list: all realms. */
public final class RealmCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public RealmCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Realms realms = plugin.realms();
        RealmLadder ladder = realms.ladder();
        if (args.length > 0 && args[0].equalsIgnoreCase("list")) {
            Text.send(plugin, sender, "<gradient:#3FBF8F:#E8C15A><bold>Cultivation Realms");
            for (RealmLadder.Realm r : ladder.realms()) {
                String unlocks = r.unlocks().isEmpty() ? "" : " <dark_gray>· <gray>" + String.join(", ", r.unlocks().stream().map(FeatureNames::name).toList());
                Text.send(plugin, sender, "<" + r.color() + ">" + r.name() + " <dark_gray>· <gray>Ascension <white>"
                        + Format.full(r.threshold()) + unlocks);
            }
            return true;
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Usage: /realm list");
            return true;
        }
        PlayerData data = plugin.data().getOrLoad(p.getUniqueId(), p.getName());
        RealmLadder.Position pos = realms.position(data);
        long a = data.prestige();
        Text.send(plugin, p, "<dark_gray>✦ <gray>Realm: <realm> <dark_gray>(Ascension <white><a></white>)",
                Text.ph("realm", Text.parse(realms.label(data))), Text.ph("a", Format.full(a)));
        if (pos.nextAt() > 0) {
            long need = Math.max(0, pos.nextAt() - a);
            String what = pos.nextIsRealm() ? "<" + ladder.realm(pos.realmIndex() + 1).color() + ">" + ladder.realm(pos.realmIndex() + 1).name()
                    : "Layer " + RealmLadder.roman(pos.layer() + 1);
            Text.send(plugin, p, "<gray>Next: <what> <gray>in <white><n></white> Ascension<s>",
                    Text.ph("what", Text.parse(what)), Text.ph("n", Format.full(need)), Text.ph("s", need == 1 ? "" : "s"));
        }
        if (pos.realmIndex() + 1 < ladder.realms().size()) {
            RealmLadder.Realm next = ladder.realm(pos.realmIndex() + 1);
            if (!next.unlocks().isEmpty()) {
                Text.send(plugin, p, "<gray><name> unlocks: <#7FE0B0><list>", Text.ph("name", next.name()),
                        Text.ph("list", String.join(", ", next.unlocks().stream().map(FeatureNames::name).toList())));
            }
        }
        double bonus = ladder.bonus(a);
        if (bonus > 0) Text.send(plugin, p, "<gray>Realm bonus: <#E8C15A>x<b> <gray>to all rewards", Text.ph("b", Format.compact(1 + bonus)));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return args.length == 1 ? List.of("list") : List.of();
    }
}
