package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 24I /pay: send any currency to an online player.
 *
 *   /pay <player> <amount>              Money
 *   /pay <player> <amount> <currency>   any currency
 *   /pay <currency> <player> <amount>   the same, currency first
 *
 * Same rules as /tokens pay (online players only, not yourself, you need enough).
 */
public final class PayCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public PayCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    /** money / bal / $, tokens / token, pearls / pearl / rubies, shards / shard, credits / credit. */
    static Currency parse(String text) {
        String t = text.toLowerCase(Locale.ROOT);
        return switch (t) {
            case "money", "bal", "balance", "$", "cash", "stones", "spiritstones", "◆" -> Currency.MONEY;
            case "tokens", "token", "qi" -> Currency.TOKENS;
            case "pearls", "pearl", "rubies", "ruby", "spiritpearls" -> Currency.PEARLS;
            case "shards", "shard", "soulshards" -> Currency.SHARDS;
            case "credits", "credit", "jade", "celestialjade" -> Currency.CREDITS;
            default -> null;
        };
    }

    private List<String> currencies() {
        List<String> list = new ArrayList<>();
        for (Currency c : Currency.values()) {
            if (CurrencyCommand.payable(plugin, c)) list.add(c == Currency.MONEY ? "money" : c.key());
        }
        return list;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        Currency currency = Currency.MONEY;
        String target, amount;
        if (args.length >= 3 && parse(args[0]) != null) {          // /pay tokens Steve 1k
            currency = parse(args[0]);
            target = args[1];
            amount = args[2];
        } else if (args.length >= 2) {                              // /pay Steve 1k [tokens]
            target = args[0];
            amount = args[1];
            if (args.length >= 3) {
                currency = parse(args[2]);
                if (currency == null) {
                    Text.send(plugin, sender, "<red>Unknown currency <white><c></white>. <gray>Use: " + String.join(", ", currencies()),
                            Text.ph("c", args[2]));
                    return true;
                }
            }
        } else {
            Text.send(plugin, sender, "<red>Usage: /" + label + " <player> <amount> [" + String.join("|", currencies()) + "]");
            Text.send(plugin, sender, "<gray>e.g. <white>/" + label + " Steve 1k tokens <gray>or <white>/" + label + " Steve 2.5m");
            return true;
        }
        return new CurrencyCommand(plugin, currency).send(sender, target, amount);
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (args.length == 1) {
            List<String> result = new ArrayList<>(Targets.onlineNames(args[0]));
            result.addAll(Targets.filter(currencies(), args[0]));
            return result;
        }
        boolean currencyFirst = parse(args[0]) != null;
        if (args.length == 2) return currencyFirst ? Targets.onlineNames(args[1]) : List.of("100", "1k", "1m");
        if (args.length == 3) return currencyFirst ? List.of("100", "1k", "1m") : Targets.filter(currencies(), args[2]);
        return List.of();
    }
}
