package com.ascendinggens.rune;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

/**
 * Rune maths: energy, rolling, luck, pity, mastery stars and family bonuses. Pure (unit tested). Rewards from runes
 * only ever reach players as additive modifiers (capped per family and as a group), so they can't loop or explode.
 */
public final class RuneMath {
    private RuneMath() {}

    /** One rune found by a roll. */
    public record Found(RuneConfig.Family family, RuneConfig.Rarity rarity) {}

    // ------------------------------------------------------------------ upgrades

    /** Luck multiplier: 1 + effect x level (+ extra from other systems, e.g. Dao of Fate, Jade Fortune). */
    public static double luck(RuneConfig c, RuneState s, double extra) {
        return 1 + c.upgrades().get("luck").effect() * s.level("luck") + Math.max(0, extra);
    }

    /** Runes per roll: 1 + effect x level. */
    public static int bulk(RuneConfig c, RuneState s) {
        return 1 + (int) Math.round(c.upgrades().get("bulk").effect() * s.level("bulk"));
    }

    /** Energy one stored roll costs: base x (1 - effect)^level, never below 10% of base. */
    public static double energyPerRoll(RuneConfig c, RuneState s) {
        double f = Math.pow(1 - c.upgrades().get("speed").effect(), s.level("speed"));
        return c.energyPerRoll() * Math.max(0.1, f);
    }

    /** Value multiplier from the Mastery upgrade. */
    public static double masteryFactor(RuneConfig c, RuneState s) {
        return 1 + c.upgrades().get("mastery").effect() * s.level("mastery");
    }

    // ------------------------------------------------------------------ energy

    /** Adds energy and banks whole rolls (up to the cap). Returns rolls gained. */
    public static long addEnergy(RuneConfig c, RuneState s, double energy) {
        if (energy <= 0 || !Double.isFinite(energy)) return 0;
        s.energy += energy;
        double per = energyPerRoll(c, s);
        long gained = 0;
        while (s.energy >= per && s.rolls < c.maxStoredRolls()) {
            s.energy -= per;
            s.rolls++;
            gained++;
        }
        if (s.rolls >= c.maxStoredRolls()) s.energy = Math.min(s.energy, per); // bank full: energy stops piling up
        return gained;
    }

    // ------------------------------------------------------------------ rolling

    /** The families this player can roll (realm unlock checked by the caller through {@code realmOpen}). */
    public static List<RuneConfig.Family> unlocked(RuneConfig c, RuneState s, Predicate<String> realmOpen) {
        List<RuneConfig.Family> out = new ArrayList<>();
        for (RuneConfig.Family f : c.families()) {
            boolean realm = f.unlockRealm() == null || realmOpen.test(f.unlockRealm());
            if (realm && s.totalRolls >= f.unlockRolls()) out.add(f);
        }
        return out;
    }

    /**
     * Picks a rarity: checked from the rarest down, each with chance min(1, luck / odds) (cumulative), Common if none.
     * Luck applies to every rarity above the first.
     */
    public static RuneConfig.Rarity rarity(RuneConfig c, double luck, RandomGenerator rnd) {
        List<RuneConfig.Rarity> rs = c.rarities();
        double u = rnd.nextDouble(), acc = 0;
        for (int i = rs.size() - 1; i >= 1; i--) {
            acc += Math.min(1, luck / rs.get(i).odds());
            if (u < acc) return rs.get(i);
        }
        return rs.get(0);
    }

    /**
     * The real chance of each rarity (index order) at this luck, exactly as {@link #rarity} rolls: from the rarest
     * down each takes min(1, luck / odds) of what is left, Common gets the rest. With enough luck the lowest
     * rarities stop dropping (their share is taken by better ones).
     */
    public static double[] probabilities(RuneConfig c, double luck) {
        List<RuneConfig.Rarity> rs = c.rarities();
        double[] p = new double[rs.size()];
        double acc = 0;
        for (int i = rs.size() - 1; i >= 1; i--) {
            double q = Math.min(1, luck / rs.get(i).odds());
            p[i] = Math.max(0, Math.min(q, 1 - acc));
            acc += p[i];
        }
        p[0] = Math.max(0, 1 - acc);
        return p;
    }

    /**
     * Uses up to {@code count} stored rolls; each gives {@link #bulk} runes. Applies pity (the configured rarity or
     * better is guaranteed once {@code sincePity} reaches the limit). Updates the state and returns what was found.
     */
    public static List<Found> roll(RuneConfig c, RuneState s, long count, double luck, Predicate<String> realmOpen,
                                   RandomGenerator rnd) {
        List<Found> out = new ArrayList<>();
        List<RuneConfig.Family> fams = unlocked(c, s, realmOpen);
        if (fams.isEmpty()) return out;
        long n = Math.min(count, Math.min(s.rolls, c.maxRollsPerClick()));
        RuneConfig.Rarity pity = c.rarity(c.pityRarity());
        int bulk = bulk(c, s);
        for (long r = 0; r < n; r++) {
            s.rolls--;
            s.totalRolls++;
            boolean pityHit = false;
            for (int b = 0; b < bulk; b++) {
                RuneConfig.Rarity rar = rarity(c, luck, rnd);
                if (pity != null && rar.index() < pity.index() && s.sincePity + 1 >= c.pityRolls() && b == 0) rar = pity;
                if (pity != null && rar.index() >= pity.index()) pityHit = true;
                RuneConfig.Family fam = pick(fams, rnd);
                s.copies.merge(fam.key() + "." + rar.key(), 1L, Long::sum);
                out.add(new Found(fam, rar));
            }
            s.sincePity = pityHit ? 0 : s.sincePity + 1;
            // families can unlock part-way through a bulk roll (lifetime rolls)
            if (r % 64 == 63) fams = unlocked(c, s, realmOpen);
        }
        return out;
    }

    static RuneConfig.Family pick(List<RuneConfig.Family> fams, RandomGenerator rnd) {
        double total = 0;
        for (RuneConfig.Family f : fams) total += Math.max(0, f.weight());
        double u = rnd.nextDouble() * total;
        for (RuneConfig.Family f : fams) {
            u -= Math.max(0, f.weight());
            if (u < 0) return f;
        }
        return fams.get(fams.size() - 1);
    }

    // ------------------------------------------------------------------ value

    /** Mastery stars of a rune from its duplicates: floor(log2(copies)), at most maxStars (1 copy = 0 stars). */
    public static int stars(RuneConfig c, long copies) {
        if (copies <= 1) return 0;
        return Math.min(c.maxStars(), 63 - Long.numberOfLeadingZeros(copies));
    }

    /** Bonus (fraction, 0.05 = +5%) one owned rune gives: power% x (1 + starStep x stars) x mastery factor. */
    public static double runeValue(RuneConfig c, RuneState s, RuneConfig.Rarity r, long copies) {
        if (copies <= 0) return 0;
        return r.power() / 100.0 * (1 + c.starStep() * stars(c, copies)) * masteryFactor(c, s);
    }

    /** A family's total bonus (fraction), capped at family-cap. */
    public static double familyBonus(RuneConfig c, RuneState s, RuneConfig.Family f) {
        double sum = 0;
        for (RuneConfig.Rarity r : c.rarities()) sum += runeValue(c, s, r, s.copies(f.key(), r.key()));
        return Math.min(c.familyCap(), sum);
    }

    /** stat -> bonus (fraction) from every family that boosts it (before the group cap). */
    public static Map<String, Double> statBonuses(RuneConfig c, RuneState s) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (RuneConfig.Family f : c.families()) {
            double b = familyBonus(c, s, f);
            if (b <= 0) continue;
            for (String stat : f.stats()) out.merge(stat, b, Double::sum);
        }
        return out;
    }
}
