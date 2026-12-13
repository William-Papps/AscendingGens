package com.abyssalgens.enchant;

import com.abyssalgens.currency.Reward;
import com.abyssalgens.economy.EnchantMath;
import com.abyssalgens.economy.Milestone;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One Omnitool enchant, loaded from enchants.yml.
 * Economy overhaul: every mechanic field (radius, links, duration, charge ...) and the level milestones live here, and
 * the lore explains what the enchant does, how often, and what the next milestone unlocks.
 */
public record Enchant(
        String id, String name, ToolMode mode, int tier, EnchantKind kind, Reward reward,
        int max, double cost, double increase,
        double value, double chance, double cap, double power, boolean flat,
        int prestige, Material icon, String key, String typeName, String desc, String symbol,
        Mechanics mech) {

    /**
     * Economy overhaul: the extra numbers some kinds need. growth > 1 = geometric level prices.
     * keys: key id -> level it unlocks at (KEY_FINDER).
     */
    public record Mechanics(double growth, double radius, int links, double spread, double duration, double actions,
                            double threshold, double charge, double procBoost, String target, double pity,
                            double pityMax, Map<String, Integer> keys, List<Milestone> milestones) {
        public static final Mechanics NONE = new Mechanics(0, 0, 0, 0, 0, 0, 0, 0, 1, null, 0, 1, Map.of(), List.of());

        public Mechanics {
            keys = keys == null ? Map.of() : Map.copyOf(keys);
            milestones = milestones == null ? List.of() : List.copyOf(milestones);
        }
    }

    /** 19B: the enchant's symbol in its colour, e.g. "<#4FC3F7>⛃</#4FC3F7>" (MiniMessage). */
    public String mark() {
        String c = EnchantSymbols.color(this);
        return "<" + c + ">" + symbol + "</" + c + ">";
    }

    public List<Milestone> milestones() { return mech.milestones(); }

    /** Max proc chance (%) at this level, milestones included. */
    public double capAt(int level) {
        return cap + Milestone.sum(milestones(), level, Milestone.Effect.CAP);
    }

    /** Proc chance (%) at this level, capped (before proc-chance boosts). */
    public double chanceAt(int level) {
        return EnchantMath.chanceAt(chance, level, capAt(level));
    }

    /** x power from milestones reached at this level. */
    public double milestonePower(int level) {
        return Milestone.product(milestones(), level, Milestone.Effect.POWER);
    }

    /** Extra repeats (second detonation, double jackpot, twin echo) reached at this level. */
    public int repeats(int level) {
        return (int) Milestone.sum(milestones(), level, Milestone.Effect.REPEAT);
    }

    public int radiusAt(int level) {
        return (int) Math.round(mech.radius() + Milestone.sum(milestones(), level, Milestone.Effect.RADIUS));
    }

    public int linksAt(int level) {
        return Math.min(EnchantMath.MAX_LINKS, mech.links() + (int) Milestone.sum(milestones(), level, Milestone.Effect.LINKS));
    }

    public double spreadAt(int level) {
        return Math.min(0.95, mech.spread() + Milestone.sum(milestones(), level, Milestone.Effect.SPREAD));
    }

    /** OVERCHARGE / CHARGE: seconds (or actions) the effect lasts at this level. */
    public double durationAt(int level) {
        double extra = Milestone.sum(milestones(), level, Milestone.Effect.DURATION);
        return (mech.actions() > 0 ? mech.actions() : mech.duration()) + extra;
    }

    /** CHARGE: meter gained per active action at this level. */
    public double chargePerAction(int level) {
        return mech.charge() * level * Milestone.product(milestones(), level, Milestone.Effect.CHARGE_RATE);
    }

    public double pityAt(int level) {
        return mech.pity() * Milestone.product(milestones(), level, Milestone.Effect.PITY);
    }

    /** EXPLOSION: blocks one blast pays at this level (radius-based, or the old fixed power). */
    public double blastBlocks(int level) {
        return mech.radius() > 0 ? EnchantMath.sphereBlocks(radiusAt(level)) * power : power;
    }

    /** Price of one specific level (level 1 = cost). */
    public double priceOf(int level) {
        if (mech.growth() > 1) return cost * Math.pow(mech.growth(), level - 1);
        return cost * (1 + increase * (level - 1));
    }

    /** Total price of buying `amount` levels on top of `current`, after a discount (0..1). O(1). */
    public double priceFor(int current, int amount, double discount) {
        if (amount <= 0) return 0;
        double total;
        if (mech.growth() > 1) {
            double g = mech.growth();
            total = cost * Math.pow(g, current) * Math.expm1(amount * Math.log(g)) / (g - 1);
        } else {
            // Sum of cost * (1 + inc * (l - 1)) for l = current+1 .. current+amount
            double sumOfSteps = (double) amount * current + (double) amount * (amount - 1) / 2.0;
            total = cost * amount + cost * increase * sumOfSteps;
        }
        total *= (1 - discount);
        return Double.isNaN(total) ? Double.POSITIVE_INFINITY : total;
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

    /** KEY_FINDER: the keys this level can find, worst first (key id -> unlock level). */
    public List<String> keysAt(int level) {
        List<String> out = new ArrayList<>();
        if (mech.keys().isEmpty()) {
            if (key != null) out.add(key);
            return out;
        }
        Map<String, Integer> sorted = new LinkedHashMap<>();
        mech.keys().entrySet().stream().sorted(Map.Entry.comparingByValue()).forEach(e -> sorted.put(e.getKey(), e.getValue()));
        for (Map.Entry<String, Integer> e : sorted.entrySet()) if (level >= e.getValue()) out.add(e.getKey());
        if (out.isEmpty() && key != null) out.add(key);
        return out;
    }

    /** "XP Enchant", "Token Enchant", "Jackpot Enchant" ... (enchants.yml "type:" overrides it). */
    public String type() {
        if (typeName != null && !typeName.isBlank()) return typeName;
        return switch (kind) {
            case BOOST, PROC_BONUS -> reward == null ? "Bonus" : switch (reward) {
                case XP -> "Insight";
                case TOKENS -> "Qi";
                case PEARLS -> "Spirit Pearl";
                case SHARDS -> "Soul Shard";
                case MONEY -> "Spirit Stones";
                case CREDITS -> "Celestial Jade";
            };
            case EXPLOSION, LAYER, CHAIN -> "Destruction";
            case MULTIPLIER, JACKPOT -> "Jackpot";
            case MULTI_CATCH -> "Catch";
            case LURE -> "Lure";
            case CHARITY -> "Charity";
            case OVERLOAD -> "Overload";
            case DISCOUNT -> "Discount";
            case MOMENTUM -> "Momentum";
            case KEY_FINDER -> "Key";
            case OVERCHARGE -> "Temporary Boost";
            case CHARGE -> tier >= 5 ? "Ultimate" : "Charge";
            case ECHO, AMPLIFY -> "Synergy";
            case DISCOVERY -> "Discovery";
            case LUCK -> "Luck";
            case HUNT, STORM, FORMATION -> "Destruction";
            case DEVOUR -> "Void";
            case JUDGMENT -> "Heaven";
            case DUALITY -> "Synergy";
            case STEP -> "Movement";
            case BLOSSOM -> "Growth";
            case RHYTHM -> "Rhythm";
            case REBIRTH -> "Temporary Boost";
            case JADE, ATTUNE -> "Rune";
            case PULSE -> "Generator";
            case CATALYST -> "Mutation";
            case BOND -> "Companion";
            case PATIENCE -> "Patience";
            case CHARM -> "Rarity";
        } + " Enchant";
    }

    /** What the enchant does in words (enchants.yml "desc:" overrides it). */
    public String description() {
        if (desc != null && !desc.isBlank()) return desc;
        String what = reward == null ? "rewards" : reward.displayName();
        boolean hoe = mode == ToolMode.HOE, rod = mode == ToolMode.ROD;
        return switch (kind) {
            case BOOST -> "Permanently increases the " + what + " you earn.";
            case PROC_BONUS -> "Now and then finds a bonus of " + what + ".";
            case EXPLOSION -> hoe ? "Sometimes sends a harvest wave across the field." : "Sometimes sets off a blast.";
            case LAYER -> hoe ? "Sometimes harvests a whole row of crops at once." : "Sometimes sweeps away a whole layer.";
            case MULTIPLIER -> "Sometimes multiplies everything from one " + (rod ? "catch" : hoe ? "harvest" : "block") + ".";
            case MULTI_CATCH -> "Sometimes reels in a whole bunch of fish at once.";
            case LURE -> "Fish bite faster.";
            case CHARITY -> "Sometimes shares part of your reward with everyone online.";
            case OVERLOAD -> "Sometimes rolls all your other enchants a second time.";
            case DISCOUNT -> "Makes this tool's enchants cheaper.";
            case MOMENTUM -> "Builds up the longer you keep using this tool.";
            case KEY_FINDER -> "Now and then finds a crate key.";
            case JACKPOT -> "Very rarely pays a huge jackpot.";
            case CHAIN -> "Sets off a chain of blasts.";
            case OVERCHARGE -> "Sometimes boosts every reward for a while.";
            case CHARGE -> "Fills up as you play; when full, a powerful event starts.";
            case ECHO -> "Sometimes repeats another enchant's proc.";
            case AMPLIFY -> "Makes a whole family of enchants stronger.";
            case DISCOVERY -> "Sometimes finds another activity's currency.";
            case LUCK -> "Rarer fish bite more often.";
            case HUNT -> "Sometimes summons a spirit wolf that hunts alongside you.";
            case FORMATION -> "Every action adds a sword; a full formation strikes.";
            case DEVOUR -> "Sometimes opens a void that swallows rewards and releases them multiplied.";
            case JUDGMENT -> "Rarely strikes with a payout that grows with your cultivation realm.";
            case STORM -> "While you keep working, lightning strikes on a rhythm.";
            case DUALITY -> "Alternating destruction and creation procs empower each other.";
            case STEP -> "Rewards you for moving between actions.";
            case BLOSSOM -> "Sometimes plants a blossom that grows with your work and pays when it opens.";
            case RHYTHM -> "Every few actions is a guaranteed perfect strike.";
            case REBIRTH -> "Expired effects of this tool may be reborn, stronger.";
            case JADE -> "Sometimes finds rune energy.";
            case PULSE -> "Sometimes sends a pulse to your Domain: your generators produce extra cycles at once.";
            case CATALYST -> "Sometimes stirs your generators: higher mutation chance for a while.";
            case BOND -> "Sometimes strengthens your bond: your companions' next abilities come sooner.";
            case ATTUNE -> "Pays more for every different rune you own.";
            case PATIENCE -> "The longer a fish took to bite, the more the catch pays.";
            case CHARM -> "Sometimes charms the water: your next catches are at least Rare.";
        };
    }

    /**
     * MiniMessage lines for the lore: the description, the Type, how often / how strong it is at this level, and its
     * milestones. enchantMulti = extra proc chance from Enchant Multi (0.15 = +15%), boostCap = proc-boost-cap.
     */
    public List<String> describe(int level, double enchantMulti) {
        return describe(level, enchantMulti, 2.0);
    }

    public List<String> describe(int level, double enchantMulti, double boostCap) {
        int shown = Math.max(1, level);
        List<String> lines = new ArrayList<>();
        for (String line : wrap(description(), 30)) lines.add("<gray>" + line);
        lines.add("");
        lines.add("<gray>Type: <white>" + type());
        if (kind.proc()) {
            double base = chanceAt(shown);
            String text = "<gray>Chance: <white>" + trim(base) + "%";
            if (enchantMulti > 0 && reward != Reward.CREDITS) {
                text += " <dark_gray>→ <aqua>" + trim(EnchantMath.boosted(base, 1 + enchantMulti, capAt(shown), boostCap)) + "%";
            }
            lines.add(text + " <dark_gray>(max " + trim(capAt(shown)) + "%)");
            if (base > 0 && base < 100) lines.add("<dark_gray>≈ once every " + Format.compact(Math.ceil(100 / base)) + " "
                    + (mode == ToolMode.ROD ? "catches" : mode == ToolMode.HOE ? "harvests" : "blocks"));
        }
        switch (kind) {
            case MOMENTUM -> lines.add("<gray>Builds up over: <white>" + trim(power) + " min");
            case EXPLOSION -> {
                if (mech.radius() > 0) lines.add("<gray>Blast: <white>radius " + radiusAt(shown) + " <dark_gray>("
                        + Format.compact(blastBlocks(shown)) + " blocks)" + (repeats(shown) > 0 ? " <gold>x" + (1 + repeats(shown)) : ""));
                else lines.add("<gray>Pays: <white>" + Format.compact(power) + " blocks");
            }
            case LAYER -> lines.add("<gray>Clears: <white>" + Format.compact(power * milestonePower(shown)) + " blocks");
            case CHAIN -> lines.add("<gray>Chain: <white>" + Format.compact(power * milestonePower(shown)) + " blocks a link, up to "
                    + linksAt(shown) + " links <dark_gray>(" + Math.round(spreadAt(shown) * 100) + "% to continue)");
            case JACKPOT -> lines.add("<gray>Pays: <gold>x" + Format.compact(power * milestonePower(shown)) + " <gray>the whole action"
                    + (repeats(shown) > 0 ? " <gold>twice" : ""));
            case OVERCHARGE -> lines.add("<gray>Effect: <white>x" + trim(power * milestonePower(shown)) + " rewards for "
                    + trim(durationAt(shown)) + (mech.actions() > 0 ? " actions" : "s"));
            case CHARGE -> {
                lines.add("<gray>Event: <white>x" + trim(power * milestonePower(shown)) + " rewards"
                        + (mech.procBoost() > 1 ? ", procs x" + trim(mech.procBoost()) : "") + " for " + trim(durationAt(shown)) + "s");
                double per = chargePerAction(shown);
                if (per > 0) lines.add("<dark_gray>Fills after ≈" + Format.compact(Math.ceil(mech.threshold() / per)) + " active actions");
            }
            case ECHO -> lines.add("<gray>Echo chance: <white>" + trim(Math.min(capAt(shown), chance * shown)) + "% <dark_gray>(when another enchant procs)");
            case AMPLIFY -> lines.add("<gray>Bonus: <white>+" + trim(value * shown * milestonePower(shown)) + "% <dark_gray>"
                    + (mech.target() == null ? "destruction" : mech.target().toLowerCase(java.util.Locale.ROOT)));
            case BOOST -> lines.add("<gray>Bonus: <white>+" + trim(value * shown * milestonePower(shown)) + "% " + (reward == null ? "" : reward.displayName()));
            case LUCK -> lines.add("<gray>Luck: <white>+" + trim(value * shown * milestonePower(shown)) + "%");
            case KEY_FINDER -> lines.add("<gray>Finds: <white>" + String.join(", ", keysAt(shown)));
            default -> { }
        }
        if (!milestones().isEmpty()) {
            lines.add("");
            lines.add("<#FFD54F>Milestones:");
            for (Milestone m : milestones()) {
                boolean got = level >= m.level();
                lines.add((got ? "<green>✔ " : "<dark_gray>✦ ") + "<white>Lv " + m.level() + " <gray>" + m.name()
                        + " <dark_gray>(" + milestoneText(m) + ")");
            }
        }
        return lines;
    }

    /** "+1 radius", "x1.5 power" ... */
    public static String milestoneText(Milestone m) {
        return switch (m.effect()) {
            case POWER -> "x" + trim(m.value()) + " power";
            case RADIUS -> "+" + trim(m.value()) + " radius";
            case LINKS -> "+" + trim(m.value()) + " links";
            case SPREAD -> "+" + Math.round(m.value() * 100) + "% chain";
            case DURATION -> "+" + trim(m.value()) + " duration";
            case CAP -> "+" + trim(m.value()) + "% max chance";
            case REPEAT -> "+" + trim(m.value()) + " repeat";
            case CHARGE_RATE -> "x" + trim(m.value()) + " charge speed";
            case PITY -> "x" + trim(m.value()) + " bad-luck protection";
        };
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

    static String trim(double value) {
        // 26E: tiny chances (key finders, credit finders) keep 3 significant figures instead of rounding to 0
        if (value > 0 && value < 1) {
            return new java.math.BigDecimal(value).round(new java.math.MathContext(3)).stripTrailingZeros().toPlainString();
        }
        return value >= 1000 ? Format.compact(value) : Format.full(Math.round(value * 1000) / 1000.0);
    }
}
