package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Leveling;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 *   /xp                    your XP and how many prestiges it buys
 *   /prestige              same info
 *   /prestige confirm      prestige as many times as your XP allows
 *   /prestige <amount>     prestige up to that many times
 */
public final class PrestigeCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public PrestigeCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (command.getName().equals("prestige") && args.length > 0 && ADMIN_ACTIONS.contains(args[0].toLowerCase(java.util.Locale.ROOT))
                && sender.hasPermission("abyssalgens.admin")) {
            return admin(sender, label, args);
        }
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " give|take|set <player> <amount>");
            return true;
        }
        PlayerData data = plugin.data().getOrLoad(player.getUniqueId(), player.getName());
        if (plugin.tutorial() != null) plugin.tutorial().trigger(player, "prestige"); // 16C
        Leveling leveling = plugin.leveling();
        int p = data.prestige();

        if (command.getName().equals("prestigeshop") || (args.length > 0 && args[0].equalsIgnoreCase("shop"))) {
            new com.abyssalgens.menu.PrestigeShopMenu(plugin, player).open();
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("auto")) {
            boolean on = !leveling.autoPrestige(data);
            data.autoPrestige(on);
            Text.send(plugin, player, on ? "<green>Auto prestige is ON. <gray>You prestige by yourself while farming, as many times as your level allows."
                    : "<red>Auto prestige is OFF. <gray>Use <white>/prestige max<gray> to prestige.");
            if (on) leveling.settle(player, data, false);
            return true;
        }
        if (args.length > 0 && (args[0].equalsIgnoreCase("costs") || args[0].equalsIgnoreCase("cost"))) {
            costs(player, data);
            return true;
        }
        // Phase 31: plain /prestige (and /prestige menu) opens the Prestige GUI; /level keeps the chat info
        if (command.getName().equals("prestige") && (args.length == 0 || args[0].equalsIgnoreCase("menu")
                || args[0].equalsIgnoreCase("gui"))) {
            new com.abyssalgens.menu.PrestigeMenu(plugin, player).open();
            return true;
        }
        if (p >= leveling.maxPrestige()) {
            Text.send(plugin, player, "<gold>You are at the max prestige (<max>)!", Text.ph("max", Format.full(leveling.maxPrestige())));
            return true;
        }
        long can = leveling.available(data);
        int need = leveling.levelFor(p);

        if (command.getName().equals("level") || args.length == 0) {
            Text.send(plugin, player, "<gray>Prestige <white><p> <dark_gray>· <#B388FF>Level <lvl>",
                    Text.ph("p", Format.full(p)), Text.ph("lvl", Format.full(data.level())));
            Text.send(plugin, player, "<gray>Next prestige needs <#B388FF>Level <need> <dark_gray>(<pct>%)",
                    Text.ph("need", Format.full(need)),
                    Text.ph("pct", Format.full(Math.floor(leveling.progress(data) * 1000) / 10)));
            Text.send(plugin, player, "<gray>Next level: <white><xp><dark_gray>/<white><cost> Insight",
                    Text.ph("xp", Format.compact(data.xp())), Text.ph("cost", Format.compact(leveling.xpForNext(data))));
            costLine(player, data, p);
            Text.send(plugin, player, "<gray>Auto prestige: " + (leveling.autoPrestige(data) ? "<green>ON" : "<red>OFF")
                    + " <dark_gray>(/prestige auto)");
            Text.send(plugin, player, "<gray>Prestige Points: <#FFB74D>✪ <pts> <dark_gray>(/pshop)",
                    Text.ph("pts", Format.full(data.prestigePoints())));
            if (can > 0) {
                Text.send(plugin, player, "<#5EE6B0>You can prestige <white><n></white> time<s> right now! <gray>Type <white>/prestige max",
                        Text.ph("n", Format.full(can)), Text.ph("s", can == 1 ? "" : "s"));
            } else {
                Text.send(plugin, player, "<gray>Farming gives the most Insight!");
            }
            return true;
        }

        long limit = Long.MAX_VALUE;
        if (!args[0].equalsIgnoreCase("confirm") && !args[0].equalsIgnoreCase("max")) {
            Double amount = Format.parse(args[0]);
            if (amount == null) {
                Text.send(plugin, player, "<red>Usage: /prestige [max | auto | amount]");
                return true;
            }
            limit = amount.longValue();
        }
        if (can <= 0) {
            if (!leveling.levelReady(data)) {
                Text.send(plugin, player, "<red>You need <#B388FF>Level <need><red> to prestige. <gray>(You are Level <lvl>)",
                        Text.ph("need", Format.full(need)), Text.ph("lvl", Format.full(data.level())));
            } else {
                Text.send(plugin, player, "<red>You can't afford the next prestige yet.");
            }
            costLine(player, data, p);
            return true;
        }
        leveling.prestige(player, data, limit, false);
        return true;
    }

    /** Phase 12A: what the next prestige costs, and what you have. */
    private void costLine(Player player, PlayerData data, int p) {
        Leveling leveling = plugin.leveling();
        double mc = leveling.moneyCost(p), tc = leveling.tokenCost(p);
        double m = data.get(com.abyssalgens.currency.Currency.MONEY), t = data.get(com.abyssalgens.currency.Currency.TOKENS);
        var tok = com.abyssalgens.currency.Currency.TOKENS;
        Text.send(plugin, player, "<gray>Prestige cost: " + (m >= mc ? "<green>" : "<red>") + "◆" + Format.compact(mc)
                + " <dark_gray>(you have ◆" + Format.compact(m) + ") <gray>+ " + (t >= tc ? "<green>" : "<red>")
                + tok.symbol() + Format.compact(tc) + " Qi <dark_gray>(you have " + Format.compact(t) + ")");
        Text.send(plugin, player, "<dark_gray>Spirit Stones comes from your gens, Qi from mining. <gray>/prestige costs <dark_gray>for more");
    }

    /** /prestige costs: what the next prestiges cost in Money and Tokens. */
    private void costs(Player player, PlayerData data) {
        Leveling leveling = plugin.leveling();
        int p = data.prestige();
        var tok = com.abyssalgens.currency.Currency.TOKENS;
        double m = data.get(com.abyssalgens.currency.Currency.MONEY), t = data.get(tok);
        Text.send(plugin, player, "<gradient:#7DF0C4:#B388FF><bold>Prestige Costs</bold></gradient> <gray>(you are Prestige <white>"
                + Format.full(p) + "<gray>)");
        Text.send(plugin, player, "<gray>You have <#3DDC84>◆" + Format.compact(m) + " <gray>and " + tok.tag() + tok.symbol() + Format.compact(t));
        if (p >= leveling.maxPrestige()) {
            Text.send(plugin, player, "<gold>You are at the max prestige!");
            return;
        }
        for (long n : new long[]{1, 10, 100, 1000, 10000, 100000}) { // economy overhaul: O(1) bulk prices
            if (p + n > leveling.maxPrestige()) break;
            double[] c = leveling.costFor(p, n);
            boolean can = m >= c[0] && t >= c[1];
            Text.send(plugin, player, " <dark_gray>• <white>Next " + Format.full(n) + (n == 1 ? " prestige" : " prestiges") + ": "
                    + (can ? "<green>" : "<red>") + "◆" + Format.compact(c[0]) + " <dark_gray>+ " + (can ? "<green>" : "<red>")
                    + tok.symbol() + Format.compact(c[1]));
        }
        Text.send(plugin, player, "<gray>One prestige at:");
        StringBuilder sb = new StringBuilder();
        for (int at : new int[]{100, 1000, 10000, 100000, 1000000}) {
            if (at > leveling.maxPrestige()) break;
            int q = Math.max(0, at - 1);
            if (!sb.isEmpty()) sb.append(" <dark_gray>| ");
            sb.append("<#B388FF>P").append(Format.compact(at)).append(" <#3DDC84>◆").append(Format.compact(leveling.moneyCost(q)))
                    .append(" ").append(tok.tag()).append(tok.symbol()).append(Format.compact(leveling.tokenCost(q)));
        }
        Text.send(plugin, player, " " + sb);
        long can = leveling.available(data);
        Text.send(plugin, player, can > 0 ? "<#5EE6B0>You can prestige <white>" + Format.full(can) + "<#5EE6B0> time" + (can == 1 ? "" : "s")
                + " right now. <gray>/prestige max" : "<gray>Prestiging also needs the Level (see /prestige).");
    }
    private static final List<String> ADMIN_ACTIONS = List.of("give", "take", "set");

    /** /prestige give|take|set <player> <amount> */
    private boolean admin(CommandSender sender, String label, String[] args) {
        String action = args[0].toLowerCase(java.util.Locale.ROOT);
        if (args.length < 3) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " " + action + " <player> <amount>");
            return true;
        }
        var target = Targets.find(args[1]);
        if (target == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[1]));
            return true;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[2].replace(",", ""));
        } catch (NumberFormatException e) {
            Double parsed = Format.parse(args[2]);
            if (parsed == null && !args[2].equals("0")) {
                Text.send(plugin, sender, "<red>Invalid amount.");
                return true;
            }
            amount = parsed == null ? 0 : (int) Math.min(Integer.MAX_VALUE, parsed);
        }
        String name = Targets.nameOf(target, args[1]);
        int max = plugin.leveling().maxPrestige();
        int[] result = new int[2];
        int value = amount;
        plugin.data().edit(target.getUniqueId(), name, data -> {
            int now = switch (action) {
                case "give" -> data.prestige() + value;
                case "take" -> data.prestige() - value;
                default -> value;
            };
            int before = data.prestige();
            result[1] = before;
            data.prestige(Math.max(0, Math.min(max, now)));
            // levels reset every prestige: keep the level within what the new prestige needs
            data.level(Math.min(data.level(), plugin.leveling().levelFor(data.prestige())));
            // the "1 generator slot every 3 prestiges" reward follows the prestige up and down
            int slots = plugin.leveling().genSlotsFor(data.prestige()) - plugin.leveling().genSlotsFor(before);
            data.genSlotsMax(Math.max(0, data.genSlotsMax() + slots));
            // prestiges given by an admin also give Prestige Points (taking prestige never takes points)
            long gained = plugin.leveling().pointsFor(data.prestige()) - plugin.leveling().pointsFor(before);
            if (gained > 0) data.prestigePoints(data.prestigePoints() + gained);
            result[0] = data.prestige();
        });
        Player online = target.getPlayer();
        if (online != null) {
            PlayerData onlineData = plugin.data().get(online.getUniqueId());
            if (onlineData != null) plugin.leveling().updateBar(online, onlineData, true);
            if (onlineData != null && plugin.rings() != null) plugin.rings().prestiged(online, onlineData, result[1], result[0]); // 25B
            if (plugin.realms() != null) plugin.realms().onPrestige(online, result[1], result[0], false); // AscendingGens
            plugin.tools().refresh(online);
            plugin.views().refresh(online);
        }
        Text.send(plugin, sender, "<gray>Done. <#5EE6B0><name><gray> is now <#B388FF>Prestige <p><gray>.",
                Text.ph("name", name), Text.ph("p", Format.full(result[0])));
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (!command.getName().equals("prestige")) return List.of();
        boolean admin = sender.hasPermission("abyssalgens.admin");
        if (args.length == 1) {
            List<String> options = new java.util.ArrayList<>(List.of("max", "costs", "auto", "shop", "1", "10", "100"));
            if (admin) options.addAll(ADMIN_ACTIONS);
            return Targets.filter(options, args[0]);
        }
        if (admin && args.length == 2 && ADMIN_ACTIONS.contains(args[0].toLowerCase(java.util.Locale.ROOT))) return Targets.onlineNames(args[1]);
        return List.of();
    }
}
