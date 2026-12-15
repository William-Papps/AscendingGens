package com.ascendinggens.enchant;

import com.abyssalgens.currency.Reward;
import com.abyssalgens.economy.EnchantMath;
import com.abyssalgens.economy.Milestone;
import com.abyssalgens.enchant.Enchant;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The words of the enchantment shop (presentation only): a one-line summary of an enchant and its numbers
 * "now → after one more level". The numbers use the same formulas as RewardEngine and change nothing.
 */
public final class EnchantTooltip {

    private static final int WRAP = 34;

    private EnchantTooltip() {}

    /** One number of an enchant, e.g. ("Chance", "0.12%"). */
    public record Stat(String label, String value) {}

    /** Player-side factors: enchant prestige (1 = none), extra proc chance (0.15 = +15%) and the proc-boost cap. */
    public record Factors(double prestige, double enchantMulti, double boostCap) {
        public static final Factors NONE = new Factors(1, 0, 2);
    }

    // ------------------------------------------------------------------ what it does

    /** Shop wording where the first sentence of the enchants.yml description isn't short and clear on its own. */
    private static final Map<String, String> SUMMARY = Map.ofEntries(
            Map.entry("jackpot", "Very rarely a block pays a huge jackpot."),
            Map.entry("overcharge", "Supercharges your pickaxe: every reward is boosted for a while."),
            Map.entry("demolition", "Strengthens every destruction enchant."),
            Map.entry("abyssal_surge", "Mining calls the dragon. When it descends, rewards and procs surge."),
            Map.entry("phantom_step", "Keep moving: each block you walk adds to your next reward."),
            Map.entry("spirit_wolves", "Summons spirit wolves that hunt beside you for 20 actions."),
            Map.entry("heavenly_storm", "Lightning strikes every 6 seconds while you keep mining."),
            Map.entry("sword_formation", "Every action adds a sword. At 100 swords the formation strikes."),
            Map.entry("heavens_judgment", "A rare strike that grows with your cultivation realm."),
            Map.entry("void_devourer", "Swallows half of your next 40 actions, then pays them back multiplied."),
            Map.entry("creation_destruction", "Destruction and creation procs empower each other when they alternate."),
            Map.entry("green_thumb", "Always on: more Insight from every harvest."),
            Map.entry("hoe_common_keys", "Your companions' next ability comes sooner, and you find Spirit Essence."),
            Map.entry("fertilizer", "For a while, your harvests pay much more."),
            Map.entry("harvest_moon", "Harvest by hand to raise the moon, then Insight and procs surge."),
            Map.entry("spirit_touch", "Every 25th harvest is a perfect touch that pays extra."),
            Map.entry("golden_harvest", "Very rarely a golden crop pays a huge jackpot."),
            Map.entry("bountiful", "Strengthens Fertilizer, Blood Moon and Harvest Festival."),
            Map.entry("eternal_blossom", "Plants a blossom that grows as you harvest, then pays out."),
            Map.entry("phoenix_rebirth", "When a hoe boost ends, it may be reborn stronger."),
            Map.entry("demeters_gift", "Harvest to start the festival, then Insight and procs surge."),
            Map.entry("lure", "Fish bite faster."),
            Map.entry("double_hook", "Sometimes reels in extra fish."),
            Map.entry("momentum_rod", "The longer a fish takes to bite, the more it pays."),
            Map.entry("rod_common_keys", "Every different rune you own raises your fishing rewards."),
            Map.entry("lucky_catch", "Rarer fish and bigger Spirit Pearl multis."),
            Map.entry("credit_pearl", "Raises your generators' mutation chance for a while."),
            Map.entry("feeding_frenzy", "The fish go wild: more Spirit Pearls for a while."),
            Map.entry("pirates_booty", "Very rarely a carp leaps the Dragon Gate: a huge catch."),
            Map.entry("siren_song", "Charms the water: your next 8 catches are at least Rare."),
            Map.entry("leviathans_call", "Catches call the River Dragon. When it wakes, rewards and procs surge."),
            Map.entry("moon_tide", "Every 20th catch rides the ripple and pays extra."),
            Map.entry("jade_fortune", "Fishes up rune energy for your rune rolls."));

    /** One short sentence for the shop; the full description is on the upgrade page. */
    public static String summary(Enchant e) {
        String own = SUMMARY.get(e.id());
        if (own != null) return own;
        String text = e.description().strip();
        int end = text.indexOf(". ");
        if (end > 0) text = text.substring(0, end);
        int colon = text.indexOf(": ");
        if (colon >= 20) text = text.substring(0, colon);        // "what it does: the details"
        text = text.replaceAll("\\s*\\([^)]*\\)", "");
        return text.endsWith(".") ? text : text + ".";
    }

    public static List<String> wrap(String text, String color) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && line.length() + word.length() + 1 > WRAP) {
                out.add(color + line);
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) out.add(color + line);
        return out;
    }

    // ------------------------------------------------------------------ its numbers

    /** The benefit lines: "Label: now → next"; only the present numbers at max level, the first level's when not owned. */
    public static List<String> benefits(Enchant e, int level, Factors f) {
        List<Stat> now = stats(e, Math.max(1, level), f);
        List<Stat> next = level > 0 && level < e.max() ? stats(e, level + 1, f) : now;
        List<String> out = new ArrayList<>();
        for (int i = 0; i < now.size(); i++) {
            String before = now.get(i).value(), after = next.get(i).value();
            out.add("<gray>" + now.get(i).label() + ": <white>" + before
                    + (before.equals(after) ? "" : " <dark_gray>→ <green>" + after));
        }
        return out;
    }

    /** What the enchant gives at this level (1 or more). Same labels in the same order at every level. */
    public static List<Stat> stats(Enchant e, int level, Factors f) {
        int l = Math.max(1, level);
        double pf = f.prestige() * e.milestonePower(l);
        double share = Math.min(1, l / (double) Math.max(1, e.max()));
        String unit = e.mode() == ToolMode.ROD ? "fish" : e.mode() == ToolMode.HOE ? "crops" : "blocks";
        String action = e.mode() == ToolMode.ROD ? "catches" : e.mode() == ToolMode.HOE ? "harvests" : "blocks";
        String reward = e.reward() == null ? "" : " " + e.reward().displayName();
        List<Stat> s = new ArrayList<>();
        if (e.kind().proc()) {
            double chance = e.chanceAt(l);
            if (f.enchantMulti() > 0 && e.reward() != Reward.CREDITS) {
                chance = EnchantMath.boosted(chance, 1 + f.enchantMulti(), e.capAt(l), f.boostCap());
            }
            s.add(new Stat("Chance", num(chance) + "%"));
        }
        switch (e.kind()) {
            case BOOST -> s.add(new Stat("Bonus", "+" + num(e.value() * l * pf) + "%" + reward));
            case PROC_BONUS -> {
                if (!e.flat()) s.add(new Stat("Reward", num(e.power() * pf) + "x" + reward));
            }
            case EXPLOSION -> {
                s.add(new Stat("Blast radius", String.valueOf(e.radiusAt(l))));
                s.add(new Stat("Pays up to", num(e.blastBlocks(l) * pf * (1 + e.repeats(l))) + " " + unit));
            }
            case LAYER -> s.add(new Stat("Pays up to", num(e.power() * pf) + " " + unit));
            case CHAIN -> {
                s.add(new Stat(e.mode() == ToolMode.ROD ? "Each haul" : "Each blast", num(e.power() * pf) + " " + unit));
                s.add(new Stat("Chain", "up to " + e.linksAt(l) + " (" + Math.round(e.spreadAt(l) * 100) + "% each)"));
            }
            case JACKPOT -> s.add(new Stat("Jackpot", "x" + num(e.power() * pf * (1 + e.repeats(l)))));
            case JUDGMENT -> s.add(new Stat("Payout", "x" + num(e.power() * pf)));
            case OVERCHARGE -> {
                s.add(new Stat("Boost", "x" + num(e.power() * pf) + " rewards"));
                s.add(new Stat("Lasts", num(e.durationAt(l)) + (e.mech().actions() > 0 ? " " + action : "s")));
            }
            case CHARGE -> {
                s.add(new Stat("Boost", "x" + num(e.power() * pf) + " rewards"
                        + (e.mech().procBoost() > 1 ? ", x" + num(e.mech().procBoost()) + " procs" : "")));
                s.add(new Stat("Lasts", num(e.durationAt(l)) + "s"));
                double per = e.chargePerAction(l);
                if (per > 0) s.add(new Stat("Fills after", Format.compact(Math.ceil(e.mech().threshold() / per)) + " " + action));
            }
            case ECHO -> {
                s.add(new Stat("Echo chance", num(e.chanceAt(l)) + "%"));
                s.add(new Stat("Echoes", String.valueOf(1 + e.repeats(l))));
            }
            case AMPLIFY, DUALITY -> s.add(new Stat("Bonus", "+" + num(e.value() * l * pf) + "%"));
            case DISCOVERY -> s.add(new Stat("Find", num(e.power() * pf) + "x" + reward));
            case LUCK -> s.add(new Stat("Luck", "+" + num(e.value() * l * e.milestonePower(l)) + "%"));
            case LURE -> s.add(new Stat("Bite speed", "+" + num(e.value() * l) + "%"));
            case MULTI_CATCH -> s.add(new Stat("Extra fish", "+" + num(e.power() * pf)));
            case MULTIPLIER -> s.add(new Stat("Multiplier", "x" + num(e.power())));
            case DISCOUNT -> s.add(new Stat("Discount", num(e.value() * l) + "%"));
            case MOMENTUM -> {
                s.add(new Stat("At full power", "x" + num(1 + e.value() * l) + reward));
                s.add(new Stat("Builds up over", num(e.power()) + " min"));
            }
            case KEY_FINDER -> s.add(new Stat("Best key", bestKey(e.keysAt(l))));
            case HUNT -> {
                s.add(new Stat("Pack", "up to " + e.linksAt(l) + " wolves"));
                s.add(new Stat("Each wolf", num(e.power() * pf) + " " + unit));
            }
            case FORMATION -> s.add(new Stat("Strike",
                    num(e.power() * pf * share * Math.max(2, e.mech().threshold())) + " " + unit));
            case DEVOUR -> s.add(new Stat("Releases", "x" + num(e.power() * pf)));
            case STORM -> s.add(new Stat("Each strike", num(e.power() * pf * share) + " " + unit));
            case STEP -> s.add(new Stat("Per block moved", "+" + num(e.value() * l * pf) + "%"));
            case BLOSSOM -> {
                s.add(new Stat("Pays", "x" + num(e.power() * pf) + " what it grew"));
                s.add(new Stat("Stages", "up to " + e.linksAt(l)));
            }
            case RHYTHM -> s.add(new Stat("Perfect strike", "x" + num(e.power() * pf * share)));
            case REBIRTH -> {
                s.add(new Stat("Rebirth chance", num(e.chanceAt(l)) + "%"));
                s.add(new Stat("Reborn strength", "x" + num(e.power() * pf)));
            }
            case JADE -> s.add(new Stat("Rune energy", "+" + num(e.power() * pf)));
            case PULSE -> s.add(new Stat("Extra cycles", "+" + num(e.mech().actions())));
            case CATALYST -> s.add(new Stat("Mutation chance",
                    "+" + num(e.value() * pf) + "% for " + num(e.mech().duration()) + "s"));
            case ATTUNE -> s.add(new Stat("Per rune owned", "+" + num(e.value() * share * f.prestige()) + "%"));
            case PATIENCE -> s.add(new Stat("Per second waited", "+" + num(e.value() * share * f.prestige()) + "%"));
            default -> { }
        }
        return s;
    }

    /** The next milestone this enchant hasn't reached, e.g. "Lv 50 (+1 radius)", or null. */
    public static String nextMilestone(Enchant e, int level) {
        for (Milestone m : e.milestones()) {
            if (level < m.level()) return "Lv " + m.level() + " <dark_gray>(" + Enchant.milestoneText(m) + ")";
        }
        return null;
    }

    private static String bestKey(List<String> keys) {
        if (keys.isEmpty()) return "none";
        String k = keys.get(keys.size() - 1);
        return Character.toUpperCase(k.charAt(0)) + k.substring(1);
    }

    /** Enough decimals that one level's step shows (0.012 → 0.013), without float noise. */
    static String num(double v) {
        if (v <= 0 || !Double.isFinite(v)) return "0";
        if (v >= 1000) return Format.compact(v);
        int decimals = v >= 100 ? 1 : v >= 1 ? 2 : Math.min(8, 2 - (int) Math.floor(Math.log10(v)));
        return new java.math.BigDecimal(v).setScale(decimals, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
