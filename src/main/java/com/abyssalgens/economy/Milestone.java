package com.abyssalgens.economy;

import java.util.List;
import java.util.Locale;

/**
 * Economy overhaul: an enchant milestone. Reaching {@code level} permanently changes how the enchant works
 * (bigger blasts, longer chains, extra charges, a second detonation ...), not just its numbers.
 */
public record Milestone(int level, Effect effect, double value, String name) {

    public enum Effect {
        /** x value to the enchant's power (payout / units / multiplier). */
        POWER,
        /** + value to an EXPLOSION radius. */
        RADIUS,
        /** + value to a CHAIN's maximum links. */
        LINKS,
        /** + value to a CHAIN's chance to continue (fraction, 0.05 = +5 points). */
        SPREAD,
        /** + value seconds (or actions) to an OVERCHARGE / CHARGE effect. */
        DURATION,
        /** + value % to the enchant's own max chance. */
        CAP,
        /** + value extra repeats: an EXPLOSION detonates again, a JACKPOT pays again, an ECHO repeats again. */
        REPEAT,
        /** x value to how fast a CHARGE meter fills (1.25 = 25% faster). */
        CHARGE_RATE,
        /** JACKPOT: the bad-luck protection ramps value x faster. */
        PITY;

        public static Effect parse(String s) {
            if (s == null) return null;
            try {
                return valueOf(s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
    }

    /** The product of every POWER-style multiplier reached by this level (1 if none). */
    public static double product(List<Milestone> list, int level, Effect effect) {
        double m = 1;
        if (list == null) return m;
        for (Milestone s : list) if (s.effect == effect && level >= s.level) m *= s.value;
        return m;
    }

    /** The sum of every additive milestone of this effect reached by this level (0 if none). */
    public static double sum(List<Milestone> list, int level, Effect effect) {
        double m = 0;
        if (list == null) return m;
        for (Milestone s : list) if (s.effect == effect && level >= s.level) m += s.value;
        return m;
    }

    /** The next milestone above this level, or null. */
    public static Milestone next(List<Milestone> list, int level) {
        Milestone best = null;
        if (list == null) return null;
        for (Milestone s : list) if (s.level > level && (best == null || s.level < best.level)) best = s;
        return best;
    }
}
