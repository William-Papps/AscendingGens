package com.abyssalgens.sim;

import com.abyssalgens.economy.EnchantMath;
import com.abyssalgens.economy.Milestone;
import com.abyssalgens.util.Format;

import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Writes sim/results/catalog.md: every enchant's numbers at max level computed from enchants.yml with the shared
 * EnchantMath formulas (gradlew simulate --args="catalog"). Pasted into docs/legacy/economy/ENCHANTMENT_CATALOG.md.
 */
public final class Catalog {

    public static void main(String[] args) throws Exception {
        Cfg c = new Cfg(new File(args.length > 0 ? args[0] : "src/main/resources"));
        File out = new File("sim/results/catalog.md");
        out.getParentFile().mkdirs();
        try (PrintWriter w = new PrintWriter(out, StandardCharsets.UTF_8)) {
            for (String mode : Cfg.MODES) {
                w.println("### " + mode.substring(0, 1).toUpperCase(Locale.ROOT) + mode.substring(1));
                w.println();
                w.println("| Tier | Enchant | Kind | Unlock | Max | Cost to max | Chance at max | At max (no milestones / with) | Expected per action at max* |");
                w.println("|---:|---|---|---:|---:|---:|---:|---|---|");
                for (Cfg.Ench e : c.enchants.get(mode)) {
                    int max = e.max();
                    double cap = e.cap() + Milestone.sum(e.milestones(), max, Milestone.Effect.CAP);
                    double ch = EnchantMath.chanceAt(e.chance(), max, cap);
                    double pm = Milestone.product(e.milestones(), max, Milestone.Effect.POWER);
                    double reps = 1 + Milestone.sum(e.milestones(), max, Milestone.Effect.REPEAT);
                    String strength, ev;
                    switch (e.kind()) {
                        case "PROC_BONUS" -> {
                            strength = "+" + f(e.power()) + " / +" + f(e.power() * pm) + " " + (e.reward() == null ? "" : e.reward().toLowerCase(Locale.ROOT)) + " units";
                            ev = "CREDITS".equals(e.reward()) ? f(ch / 100 * 5.5) + " Credits" : "+" + f(ch / 100 * e.power() * pm) + " units";
                        }
                        case "EXPLOSION" -> {
                            int r0 = (int) e.radius(), r1 = (int) Math.round(e.radius() + Milestone.sum(e.milestones(), max, Milestone.Effect.RADIUS));
                            strength = "radius " + r0 + " (" + EnchantMath.sphereBlocks(r0) + " blocks) / radius " + r1 + " (" + EnchantMath.sphereBlocks(r1) + ") x" + f(reps);
                            ev = "+" + f(ch / 100 * EnchantMath.sphereBlocks(r1) * e.power() * reps) + " units";
                        }
                        case "LAYER" -> {
                            strength = f(e.power()) + " / " + f(e.power() * pm) + " blocks";
                            ev = "+" + f(ch / 100 * e.power() * pm) + " units";
                        }
                        case "CHAIN" -> {
                            double q = e.spread() + Milestone.sum(e.milestones(), max, Milestone.Effect.SPREAD);
                            int links = e.links() + (int) Milestone.sum(e.milestones(), max, Milestone.Effect.LINKS);
                            double exp = EnchantMath.chainExpected(q, links);
                            strength = f(e.power() * pm) + " blocks x " + f(exp) + " links avg (max " + links + ", " + Math.round(q * 100) + "% continue)";
                            ev = "+" + f(ch / 100 * e.power() * pm * exp) + " units";
                        }
                        case "MULTI_CATCH" -> {
                            strength = "+" + f(e.power()) + " / +" + f(e.power() * pm) + " fish";
                            ev = "+" + f(ch / 100 * e.power() * pm) + " fish";
                        }
                        case "JACKPOT" -> {
                            double pity = e.pity() * Milestone.product(e.milestones(), max, Milestone.Effect.PITY);
                            double rate = EnchantMath.jackpotRate(ch / 100, pity, e.pityMax());
                            strength = "x" + f(e.power() * pm) + " the action" + (reps > 1 ? " (pays twice)" : "") + ", ~1 in " + Format.compact(Math.round(1 / rate));
                            ev = "+" + f(rate * e.power() * pm * reps) + " units";
                        }
                        case "OVERCHARGE" -> {
                            double dur = (e.actions() > 0 ? e.actions() : e.duration()) + Milestone.sum(e.milestones(), max, Milestone.Effect.DURATION);
                            double aps = mode.equals("rod") ? 1.67 : 10;
                            double u = e.actions() > 0 ? EnchantMath.uptimeActions(ch / 100, dur) : EnchantMath.uptimeSeconds(ch / 100, aps, dur);
                            strength = "x" + f(e.power() * pm) + " for " + f(dur) + (e.actions() > 0 ? " actions" : "s");
                            ev = "up " + Math.round(u * 100) + "% → x" + f(1 + u * (e.power() * pm - 1)) + " average";
                        }
                        case "CHARGE" -> {
                            double dur = e.duration() + Milestone.sum(e.milestones(), max, Milestone.Effect.DURATION);
                            double per = e.charge() * max * Milestone.product(e.milestones(), max, Milestone.Effect.CHARGE_RATE);
                            double aps = mode.equals("rod") ? 1.67 : 10;
                            double u = EnchantMath.chargeUptime(e.threshold(), per, aps, dur);
                            strength = "x" + f(e.power() * pm) + " rewards, procs x" + f(e.procBoost()) + " for " + f(dur) + "s every " + Format.compact(Math.ceil(e.threshold() / per)) + " active actions";
                            ev = "up " + Math.round(u * 100) + "% (active) → x" + f(1 + u * (e.power() * pm - 1)) + " average";
                        }
                        case "ECHO" -> {
                            strength = Math.round(ch) + "% to repeat the biggest proc" + (reps > 1 ? " x" + f(reps) : "");
                            ev = "x" + f(1 + ch / 100 * reps) + " on proc payouts";
                        }
                        case "AMPLIFY" -> {
                            strength = "+" + f(e.value() * max * pm) + "% " + (e.target() == null ? "destruction" : e.target().toLowerCase(Locale.ROOT));
                            ev = "x" + f(1 + e.value() * max * pm / 100) + " on that family";
                        }
                        case "DISCOVERY" -> {
                            strength = f(e.power() * pm) + " x your " + e.reward().toLowerCase(Locale.ROOT) + " per action";
                            ev = "+" + f(ch / 100 * e.power() * pm) + " " + e.reward().toLowerCase(Locale.ROOT) + " units";
                        }
                        case "LUCK" -> {
                            strength = "+" + f(e.value() * max * pm) + "% luck";
                            ev = "x" + f(com.abyssalgens.economy.FishMath.expectedPearls(c.rarityChance, c.rarityPearls, e.value() * max * pm / 100)
                                    / com.abyssalgens.economy.FishMath.expectedPearls(c.rarityChance, c.rarityPearls, 0)) + " Pearls";
                        }
                        case "BOOST" -> {
                            strength = "+" + f(e.value() * max * pm) + "% " + e.reward().toLowerCase(Locale.ROOT);
                            ev = "x" + f(1 + e.value() * max * pm / 100);
                        }
                        case "LURE" -> {
                            strength = "-" + f(e.value() * max) + "% wait";
                            ev = "x" + f(1 / (1 - e.value() * max / 100)) + " catches";
                        }
                        case "MOMENTUM" -> {
                            strength = "x" + f(1 + e.value() * max) + " after " + f(e.power()) + " min of active use";
                            ev = "active only";
                        }
                        case "KEY_FINDER" -> {
                            strength = "1 key, better keys unlock at levels";
                            ev = f(ch / 100 * 3600 * 10) + " keys / active hour";
                        }
                        default -> { strength = ""; ev = ""; }
                    }
                    w.println("| " + e.tier() + " | **" + e.name() + "** `" + e.id() + "` | " + e.kind() + " | P" + Format.compact(e.prestige())
                            + " | " + max + " | " + Format.compact(e.price(0, max)) + " | " + (ch > 0 ? f(ch) + "%" : "-")
                            + " | " + strength + " | " + ev + " |");
                }
                w.println();
            }
            // prestige cost table, new vs original
            Cfg old = new Cfg(new File("sim/baseline-config"));
            LegacyPrestige lp = new LegacyPrestige(old);
            w.println();
            w.println("### Prestige costs (one prestige at P)");
            w.println();
            w.println("| P | Money before | Money after | Tokens before | Tokens after | XP before | XP after | Slots before | Slots after |");
            w.println("|---:|---:|---:|---:|---:|---:|---:|---:|---:|");
            for (long p : new long[]{0, 10, 100, 1000, 10000, 100000, 1000000}) {
                w.println("| " + Format.compact(p) + " | " + Format.compact(lp.moneyCost(p)) + " | " + Format.compact(c.curve.moneyCost(p))
                        + " | " + Format.compact(lp.tokenCost(p)) + " | " + Format.compact(c.curve.tokenCost(p))
                        + " | " + Format.compact(lp.bandXp(p)) + " | " + Format.compact(c.curve.bandXp(p))
                        + " | " + Format.compact(p / 3) + " | " + Format.compact(com.abyssalgens.economy.GenEconomy.prestigeSlots(c.slotMode, p, c.slotA, c.slotB)) + " |");
            }
            w.println();
            w.println("*Expected value per action at max level, before proc-chance boosts and enchant prestige; \"units\" are blocks /");
            w.println("crops / fish of your selected tier, so they scale with every other multiplier. Generated by Catalog.java.");
        }
        System.out.println("Wrote " + out);
    }

    static String f(double v) {
        if (v >= 1000) return Format.compact(v);
        if (v >= 10) return String.format(Locale.ROOT, "%.1f", v).replaceAll("\\.0$", "");
        return String.format(Locale.ROOT, "%.3g", v).replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
