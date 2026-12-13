package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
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
 * One instance per currency: /balance, /tokens, /rubies, /credits.
 *
 *   /tokens                          your balance
 *   /tokens <player>                 someone else's balance
 *   /tokens pay <player> <amount>    send some (not for Credits)
 *   /tokens give|take|set <player> <amount>   admin only
 */
public final class CurrencyCommand implements TabExecutor {

    private static final String ADMIN = "abyssalgens.admin";
    private static final List<String> ADMIN_ACTIONS = List.of("give", "take", "set");

    private final AbyssalGens plugin;
    private final Currency currency;

    public CurrencyCommand(AbyssalGens plugin, Currency currency) {
        this.plugin = plugin;
        this.currency = currency;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                Text.send(plugin, sender, "<red>Usage: /" + label + " <player>");
                return true;
            }
            PlayerData data = plugin.data().getOrLoad(player.getUniqueId(), player.getName());
            Text.send(plugin, sender, "<gray>Your " + amountTag() + currency.displayName() + "<gray> balance: " + amountTag() + "<amount>",
                    Text.ph("amount", currency.symbol() + Format.full(data.get(currency))));
            return true;
        }

        String action = args[0].toLowerCase(Locale.ROOT);
        if (action.equals("pay")) return pay(sender, label, args);
        if (action.equals("history") && currency == Currency.CREDITS && plugin.jadeLedger() != null) {
            // /jade history [player]: the Celestial Jade ledger (others' only for staff)
            if (args.length > 1 && sender.hasPermission(ADMIN)) {
                OfflinePlayer who = Targets.find(args[1]);
                if (who == null) { Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[1])); return true; }
                plugin.jadeLedger().show(sender, who.getUniqueId(), Targets.nameOf(who, args[1]), 15);
            } else if (sender instanceof Player p) {
                plugin.jadeLedger().show(sender, p.getUniqueId(), p.getName(), 15);
            } else {
                Text.send(plugin, sender, "<red>Usage: /" + label + " history <player>");
            }
            return true;
        }
        if (action.equals("top") || action.equals("leaderboard") || action.equals("lb")) {
            // 14G: /tokens top, /pearls top, /money top, /credits top
            var board = com.abyssalgens.leaderboard.Leaderboards.Board.parse(currency.key());
            if (board == null) Text.send(plugin, sender, "<red>There's no leaderboard for " + currency.displayName() + ".");
            else org.bukkit.Bukkit.dispatchCommand(sender, board.commands.get(0));
            return true;
        }
        if (ADMIN_ACTIONS.contains(action) && sender.hasPermission(ADMIN)) return admin(sender, label, action, args);

        // /tokens <player>
        OfflinePlayer target = Targets.find(args[0]);
        if (target == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[0]));
            return true;
        }
        String name = Targets.nameOf(target, args[0]);
        plugin.data().edit(target.getUniqueId(), name, data ->
                Text.send(plugin, sender, "<#5EE6B0><name><gray>'s " + amountTag() + currency.displayName() + "<gray> balance: " + amountTag() + "<amount>",
                        Text.ph("name", name), Text.ph("amount", currency.symbol() + Format.full(data.get(currency)))));
        return true;
    }

    /** 24I: Credits can be paid too unless config.yml pay.allow-credits is false. */
    public static boolean payable(AbyssalGens plugin, Currency currency) {
        if (currency == Currency.CREDITS) return plugin.getConfig().getBoolean("pay.allow-credits", true);
        return currency.payable();
    }

    private boolean pay(CommandSender sender, String label, String[] args) {
        if (args.length < 3) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " pay <player> <amount>");
            return true;
        }
        return send(sender, args[1], args[2]);
    }

    /** Sends some of this currency from the sender to an online player. Used by /tokens pay and /pay. */
    public boolean send(CommandSender sender, String targetName, String amountText) {
        String[] args = {"pay", targetName, amountText};
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Only players can pay.");
            return true;
        }
        if (!payable(plugin, currency)) {
            Text.send(plugin, sender, "<red>" + currency.displayName() + " cannot be traded.");
            return true;
        }
        Player target = plugin.getServer().getPlayerExact(args[1]);
        if (target == null) {
            Text.send(plugin, sender, "<red><name> is not online.", Text.ph("name", args[1]));
            return true;
        }
        if (target.equals(player)) {
            Text.send(plugin, sender, "<red>You can't pay yourself.");
            return true;
        }
        Double amount = Format.parse(args[2]);
        if (amount == null) {
            Text.send(plugin, sender, "<red>Invalid amount. Try 100, 1.5k or 2m.");
            return true;
        }
        PlayerData from = plugin.data().getOrLoad(player.getUniqueId(), player.getName());
        PlayerData to = plugin.data().getOrLoad(target.getUniqueId(), target.getName());
        if (!from.has(currency, amount)) {
            Text.send(plugin, sender, "<red>You don't have enough " + currency.displayName() + ".");
            return true;
        }
        from.set(currency, from.get(currency) - amount); // paying someone isn't "spending" (/spenttop)
        to.set(currency, to.get(currency) + amount); // not "earned" (doesn't count for /istop)
        String shown = currency.symbol() + Format.full(amount);
        Text.send(plugin, player, "<gray>You sent " + amountTag() + "<amount> <gray>to <#5EE6B0><name><gray>.",
                Text.ph("amount", shown), Text.ph("name", target.getName()));
        Text.send(plugin, target, "<#5EE6B0><name> <gray>sent you " + amountTag() + "<amount><gray>.",
                Text.ph("amount", shown), Text.ph("name", player.getName()));
        return true;
    }

    private boolean admin(CommandSender sender, String label, String action, String[] args) {
        if (args.length < 3) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " " + action + " <player> <amount>");
            return true;
        }
        OfflinePlayer target = Targets.find(args[1]);
        if (target == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[1]));
            return true;
        }
        Double amount = action.equals("set") && args[2].equals("0") ? Double.valueOf(0) : Format.parse(args[2]);
        if (amount == null) {
            Text.send(plugin, sender, "<red>Invalid amount. Try 100, 1.5k or 2m.");
            return true;
        }
        String name = Targets.nameOf(target, args[1]);
        double[] result = new double[1];
        plugin.data().edit(target.getUniqueId(), name, data -> {
            switch (action) {
                case "give" -> data.set(currency, data.get(currency) + amount); // not "earned"
                case "take" -> data.set(currency, data.get(currency) - amount);
                default -> data.set(currency, amount);
            }
            result[0] = data.get(currency);
        });
        Text.send(plugin, sender, "<gray>Done. <#5EE6B0><name><gray> now has " + amountTag() + "<amount><gray>.",
                Text.ph("name", name), Text.ph("amount", currency.symbol() + Format.full(result[0])));
        return true;
    }

    private String amountTag() {
        return currency.tag();
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>();
            if (payable(plugin, currency)) options.add("pay");
            if (currency != Currency.SHARDS) options.add("top");
            if (sender.hasPermission(ADMIN)) options.addAll(ADMIN_ACTIONS);
            List<String> result = new ArrayList<>(Targets.filter(options, args[0]));
            result.addAll(Targets.onlineNames(args[0]));
            return result;
        }
        if (args.length == 2) return Targets.onlineNames(args[1]);
        if (args.length == 3) return List.of("100", "1k", "1m");
        return List.of();
    }
}
