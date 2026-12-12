package com.abyssalgens.sim;

import com.abyssalgens.util.Format;

import java.io.File;
import java.util.Locale;

/**
 * Economy overhaul: fits the prestige curve's per-segment powers so that a simulated COMPETITIVE player reaches each
 * knot (P100, P1K, P10K, P100K, P1M) at the time the pacing targets put it. Only the cost curve is fitted; every other
 * archetype, the sensitivity runs and all other numbers are then simulated with the fitted curve unchanged.
 *
 *   gradlew simulate --args="calibrate"     (prints the powers to paste into gameplay.yml prestige.curve.powers)
 */
public final class Calibrate {

    // competitive target: prestige at the end of each day (day 0 = 0)
    static final double[] DAY_P = {0, 500, 2000, 5000, 12000, 25000, 50000, 85000, 125000, 190000, 280000, 400000, 550000, 750000, 1000000};

    static double targetDays(double p) {
        for (int d = 1; d < DAY_P.length; d++) {
            if (p <= DAY_P[d]) return d - 1 + (p - DAY_P[d - 1]) / (DAY_P[d] - DAY_P[d - 1]);
        }
        return DAY_P.length - 1;
    }

    public static void main(String[] args) {
        String config = args.length > 0 ? args[0] : "src/main/resources";
        double[] knots = com.abyssalgens.economy.CurveConfig.DEFAULT_KNOTS;
        double[] powers = new double[knots.length];
        java.util.Arrays.fill(powers, 2.5);
        Archetype comp = Archetype.all().stream().filter(a -> a.id().equals("competitive")).findFirst().orElseThrow();
        for (int j = 0; j + 1 < knots.length; j++) {
            double target = targetDays(knots[j + 1]) * 86400;
            // smoothness: a segment may differ from the one before by at most 0.8 (no walls followed by run-aways)
            double lo = j == 0 ? 0.5 : Math.max(0.5, powers[j - 1] - 0.8), hi = j == 0 ? 7 : powers[j - 1] + 0.8;
            for (int it = 0; it < 12; it++) {
                double mid = (lo + hi) / 2;
                for (int k = j; k < powers.length; k++) powers[k] = mid;
                double t = reach(config, powers, comp, (long) knots[j + 1]);
                if (t >= 0 && t < target) lo = mid; else hi = mid;
            }
            double best = (lo + hi) / 2;
            for (int k = j; k < powers.length; k++) powers[k] = best;
            double t = reach(config, powers, comp, (long) knots[j + 1]);
            System.out.printf(Locale.ROOT, "segment %d (P%s-P%s): power %.3f -> reached in %.2f days (target %.2f)%n", j,
                    Format.compact(knots[j]), Format.compact(knots[j + 1]), best, t / 86400, target / 86400);
        }
        // past P1M (after the last unlock) the curve gets steeper so the post-content tail stays a soft slope
        powers[powers.length - 1] = powers[powers.length - 2] + 1.0;
        StringBuilder sb = new StringBuilder();
        for (double p : powers) sb.append(sb.length() > 0 ? ", " : "").append(String.format(Locale.ROOT, "%.2f", p));
        System.out.println("powers: [" + sb + "]");
    }

    static double reach(String config, double[] powers, Archetype a, long target) {
        StringBuilder sb = new StringBuilder();
        for (double p : powers) sb.append(sb.length() > 0 ? "," : "").append(p);
        System.setProperty("curve.powers", sb.toString());
        Cfg c = new Cfg(new File(config));
        // two seeds, averaged, so one lucky roll can't steer a whole segment
        double sum = 0;
        for (long seed : new long[]{1000, 1001}) {
            Run r = new Run(c, a, seed, 15, 1);
            r.stopAt = target;
            r.run();
            if (r.reachedAt < 0) return -1;
            sum += r.reachedAt;
        }
        return sum / 2;
    }
}
