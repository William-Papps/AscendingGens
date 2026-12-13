package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.RewardEngine;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/** /multi [money|tokens|pearls|xp|shards] [player] - every multiplier with where it comes from. */
public final class MultiCommand implements TabExecutor {

    private static final Reward[] SHOWN = com.abyssalgens.menu.MultiMenu.SHOWN;

    private final AbyssalGens plugin;

    public MultiCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (args.length > 0 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("reset"))
                && plugin.store().isAdmin(sender)) {
            return set(sender, label, args);
        }
        PlayerData data;
        String name;
        // optional currency first: /multi shards [player]
        Reward pick = null;
        if (args.length > 0) {
            pick = currency(args[0]);
            if (pick != null) args = java.util.Arrays.copyOfRange(args, 1, args.length);
        }
        if (args.length > 0) {
            OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[0]);
            if (target == null) {
                Text.send(plugin, sender, "<red>Player not found.");
                return true;
            }
            data = plugin.data().getOrLoad(target.getUniqueId(), target.getName());
            name = target.getName();
        } else if (sender instanceof Player player) {
            data = plugin.data().getOrLoad(player.getUniqueId(), player.getName());
            name = player.getName();
        } else {
            Text.send(plugin, sender, "<red>Usage: /multi <player>");
            return true;
        }
        if (data == null) {
            Text.send(plugin, sender, "<red>No data for that player.");
            return true;
        }
        // Players get the GUI (8B); the console still gets the text version below.
        if (sender instanceof Player viewer) {
            new com.abyssalgens.menu.MultiMenu(plugin, viewer, data.uuid(), name, pick).open();
            return true;
        }

        sender.sendMessage(Text.parse("<dark_gray><st>                                        "));
        sender.sendMessage(Text.parse("<gradient:#7DF0C4:#B388FF><bold><name>'s Multipliers</bold></gradient> <dark_gray>(all multiply together)",
                Text.ph("name", name)));
        for (Reward r : SHOWN) {
            if (pick != null && r != pick) continue;
            double total = plugin.multipliers().total(data, r);
            sender.sendMessage(Text.parse(" " + r.tag() + r.symbol() + " <white><bold>" + r.displayName() + " Multi</bold> " + r.tag() + "x<total>",
                    Text.ph("total", Format.compact(total))));
            StringBuilder parts = new StringBuilder();
            for (Map.Entry<String, Double> e : plugin.multipliers().breakdown(data, r).entrySet()) {
                if (e.getValue() == 1) continue;
                if (!parts.isEmpty()) parts.append(" <dark_gray>× ");
                parts.append("<gray>").append(e.getKey()).append(" <white>x").append(Format.compact(e.getValue()));
            }
            if (!parts.isEmpty()) sender.sendMessage(Text.parse("    " + parts));
        }
        sender.sendMessage(Text.parse(" "));
        sender.sendMessage(Text.parse(" <gray>Omnitool enchants & perks on top:"));
        for (ToolMode mode : ToolMode.values()) {
            RewardEngine.Mods mods = plugin.rewards().mods(data, mode);
            StringBuilder parts = new StringBuilder();
            for (Reward r : SHOWN) {
                double f = mods.factor(r);
                if (f <= 1) continue;
                if (!parts.isEmpty()) parts.append(" ");
                parts.append(r.tag()).append(r.symbol()).append(" x").append(Format.compact(f));
            }
            sender.sendMessage(Text.parse("  <dark_gray>• <white>" + mode.display() + ": " + (parts.isEmpty() ? "<dark_gray>none" : parts.toString())));
        }
        sender.sendMessage(Text.parse("<dark_gray><st>                                        "));
        return true;
    }

    /** The highest multi /multi set accepts. */
    static final double MAX_SET = 1_000_000;

    /**
     * Admins: /multi set <player> <money|tokens|pearls|xp|shards|all> <multi> gives an extra "Admin" multi that
     * multiplies with the rest (saved; 1 or /wipe removes it). /multi reset <player> [type|all] removes it.
     */
    private boolean set(CommandSender sender, String label, String[] args) {
        boolean reset = args[0].equalsIgnoreCase("reset");
        if (args.length < (reset ? 2 : 4)) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " set <player> <money|tokens|pearls|xp|shards|all> <multi>"
                    + " <gray>or <red>/" + label + " reset <player> [type|all]");
            return true;
        }
        OfflinePlayer target = Targets.find(args[1]);
        if (target == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[1]));
            return true;
        }
        String name = Targets.nameOf(target, args[1]);
        String type = args.length > 2 ? args[2].toLowerCase(java.util.Locale.ROOT) : "all";
        List<Reward> rewards;
        if (type.equals("all")) rewards = List.of(SHOWN);
        else {
            Reward r = currency(type);
            if (r == null) {
                Text.send(plugin, sender, "<red>Unknown multi <white>" + Text.MM.escapeTags(args[2])
                        + "<red>. Use money, tokens, pearls, xp, shards or all.");
                return true;
            }
            rewards = List.of(r);
        }
        double multi = 1;
        if (!reset) {
            try {
                multi = Double.parseDouble(args[3].toLowerCase(java.util.Locale.ROOT).replace("x", ""));
            } catch (NumberFormatException e) {
                multi = -1;
            }
            if (!(multi > 0) || multi > MAX_SET || Double.isNaN(multi)) {
                Text.send(plugin, sender, "<red>The multi must be a number above 0 and up to " + Format.compact(MAX_SET) + ", e.g. <white>2<red> or <white>1.5<red>.");
                return true;
            }
        }
        double value = multi;
        plugin.data().edit(target.getUniqueId(), name, d -> {
            for (Reward r : rewards) d.adminMulti(r, value);
            plugin.multipliers().invalidate(d);
        });
        String what = rewards.size() > 1 ? "every" : rewards.get(0).tag() + rewards.get(0).displayName() + "<gray>";
        if (value == 1) {
            Text.send(plugin, sender, "<#3DDC84>Removed <white>" + name + "<#3DDC84>'s admin multi <gray>(" + what + " multi)<#3DDC84>.");
        } else {
            Text.send(plugin, sender, "<#3DDC84>Set <white>" + name + "<#3DDC84>'s admin " + what + " <#3DDC84>multi to <white>x"
                    + Format.compact(value) + "<#3DDC84>. <gray>It multiplies with their other multis (see /" + label + " " + name + ").");
        }
        Player online = target.getPlayer();
        if (online != null && online != sender) {
            Text.send(plugin, online, value == 1 ? "<gray>An admin removed your admin multi."
                    : "<#3DDC84>An admin gave you a <white>x" + Format.compact(value) + " <#3DDC84>" + what + " <#3DDC84>multi!");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        boolean admin = plugin.store().isAdmin(sender);
        if (admin && args.length >= 2 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("reset"))) {
            if (args.length == 2) return Targets.onlineNames(args[1]);
            if (args.length == 3) return Targets.filter(List.of("money", "tokens", "pearls", "xp", "shards", "all"), args[2]);
            if (args.length == 4 && args[0].equalsIgnoreCase("set")) return Targets.filter(List.of("1.5", "2", "3", "5", "10"), args[3]);
            return List.of();
        }
        if (args.length == 1) {
            List<String> out = new java.util.ArrayList<>(Targets.filter(List.of("money", "tokens", "pearls", "xp", "shards"), args[0]));
            if (admin) out.addAll(Targets.filter(List.of("set", "reset"), args[0]));
            out.addAll(Targets.onlineNames(args[0]));
            return out;
        }
        return args.length == 2 && currency(args[0]) != null ? Targets.onlineNames(args[1]) : List.of();
    }

    private static Reward currency(String arg) {
        Reward r = switch (arg.toLowerCase(java.util.Locale.ROOT)) {
            case "money", "balance", "bal", "$", "stones", "spiritstones" -> Reward.MONEY;
            case "token", "tokens", "qi" -> Reward.TOKENS;
            case "pearl", "pearls", "spiritpearls" -> Reward.PEARLS;
            case "xp", "exp", "insight" -> Reward.XP;
            case "shard", "shards", "soulshards" -> Reward.SHARDS;
            default -> null;
        };
        return r;
    }
}
