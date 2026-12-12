package com.abyssalgens.enchant;

import com.abyssalgens.currency.Reward;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/** One Omnitool enchant, loaded from enchants.yml. */
public record Enchant(
        String id, String name, ToolMode mode, int tier, EnchantKind kind, Reward reward,
        int max, double cost, double increase,
        double value, double chance, double cap, double power, boolean flat,
        int prestige, Material icon, String key, String typeName, String desc, String symbol) {

    /** 19B: the enchant's symbol in its colour, e.g. "<#4FC3F7>⛃</#4FC3F7>" (MiniMessage). */
    public String mark() {
        String c = EnchantSymbols.color(this);
        return "<" + c + ">" + symbol + "</" + c + ">";
    }

    /** Proc chance (%) at this level, capped. */
    public double chanceAt(int level) {
        return Math.min(cap, chance * level);
    }

    /** Price of one specific level (level 1 = cost). */
    public double priceOf(int level) {
        return cost * (1 + increase * (level - 1));
    }

    /** Total price of buying `amount` levels on top of `current`, after a discount (0..1). */
    public double priceFor(int current, int amount, double discount) {
        if (amount <= 0) return 0;
        // Sum of cost * (1 + inc * (l - 1)) for l = current+1 .. current+amount
        double sumOfSteps = (double) amount * current + (double) amount * (amount - 1) / 2.0;
        double total = cost * amount + cost * increase * sumOfSteps;
        return total * (1 - discount);
    }

    /** Most levels affordable with `tokens` (never more than `room`). */
    public int maxAffordable(int current, int room, double tokens, double discount) {
        int low = 0;
        int high = room;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (priceFor(current, mid, discount) <= tokens) low = mid; else high = mid - 1;
        }
        return low;
    }

    /** "XP Enchant", "Token Enchant", "Jackpot Enchant" ... (enchants.yml "type:" overrides it). */
    public String type() {
        if (typeName != null && !typeName.isBlank()) return typeName;
        return switch (kind) {
            case BOOST, PROC_BONUS -> reward == null ? "Bonus" : switch (reward) {
                case XP -> "XP";
                case TOKENS -> "Token";
                case PEARLS -> "Pearl";
                case SHARDS -> "Shard";
                case MONEY -> "Money";
                case CREDITS -> "Credit";
            };
            case EXPLOSION -> "Explosive";
            case LAYER -> "Layer";
            case MULTIPLIER -> "Jackpot";
            case MULTI_CATCH -> "Catch";
            case LURE -> "Lure";
            case CHARITY -> "Charity";
            case OVERLOAD -> "Overload";
            case DISCOUNT -> "Discount";
            case MOMENTUM -> "Momentum";
            case KEY_FINDER -> "Key";
        } + " Enchant";
    }

    /** What the enchant does in words (enchants.yml "desc:" overrides it). */
    public String description() {
        if (desc != null && !desc.isBlank()) return desc;
        String what = reward == null ? "rewards" : reward.displayName();
        boolean hoe = mode == ToolMode.HOE, rod = mode == ToolMode.ROD;
        return switch (kind) {
            case BOOST -> "Permanently increases the " + what + " you earn.";
            case PROC_BONUS -> "Now and then finds a big bonus of " + what + ".";
            case EXPLOSION -> hoe ? "Sometimes sends a harvest wave across the whole field."
                    : "Sometimes sets off a blast worth a pile of ores.";
            case LAYER -> hoe ? "Sometimes harvests a whole row of crops at once."
                    : "Sometimes sweeps away a whole layer of the mine.";
            case MULTIPLIER -> "Sometimes multiplies everything from one " + (rod ? "catch" : hoe ? "harvest" : "block") + ".";
            case MULTI_CATCH -> "Sometimes reels in a whole bunch of fish at once.";
            case LURE -> "Fish bite faster.";
            case CHARITY -> "Sometimes shares part of your reward with everyone online.";
            case OVERLOAD -> "Sometimes rolls all your other enchants a second time.";
            case DISCOUNT -> "Makes this tool's enchants cheaper.";
            case MOMENTUM -> "Builds up the longer you keep using this tool.";
            case KEY_FINDER -> "Now and then finds a crate key.";
        };
    }

    /**
     * MiniMessage lines for the lore: the description, the Type and, for procs, the chance.
     * enchantMulti = extra proc chance from Enchant Multi (0.15 = +15%).
     */
    public List<String> describe(int level, double enchantMulti) {
        int shown = Math.max(1, level);
        List<String> lines = new ArrayList<>();
        for (String line : wrap(description(), 30)) lines.add("<gray>" + line);
        lines.add("");
        lines.add("<gray>Type: <white>" + type());
        if (kind.proc()) {
            double base = chanceAt(shown);
            String text = "<gray>Chance: <white>" + trim(base) + "%";
            if (enchantMulti > 0) text += " <dark_gray>→ <aqua>" + trim(base * (1 + enchantMulti)) + "%";
            lines.add(text + " <dark_gray>(max " + trim(cap) + "%)");
        } else if (kind == EnchantKind.MOMENTUM) {
            lines.add("<gray>Builds up over: <white>" + trim(power) + " min");
        }
        return lines;
    }

    private static List<String> wrap(String text, int width) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && line.length() + word.length() + 1 > width) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }
    private static String trim(double value) {
        // 26E: tiny chances (key finders, credit finders) keep 3 significant figures instead of rounding to 0
        if (value > 0 && value < 1) {
            return new java.math.BigDecimal(value).round(new java.math.MathContext(3)).stripTrailingZeros().toPlainString();
        }
        return value >= 1000 ? Format.compact(value) : Format.full(Math.round(value * 1000) / 1000.0);
    }


}
