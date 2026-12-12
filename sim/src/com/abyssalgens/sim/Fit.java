package com.abyssalgens.sim;

import com.abyssalgens.economy.CurveConfig;

import java.io.File;
import java.util.Locale;

/**
 * Economy overhaul: fits the prestige curve's segment powers to the WHOLE-season pacing targets of two archetypes at
 * once (regular = "active player" table, competitive = "competitive player" table), with a smoothness penalty so the
 * curve has no walls followed by run-aways. Coordinate descent, seeded runs, fully reproducible:
 *
 *   gradlew simulate --args="fit"        prints the powers for gameplay.yml prestige.curve.powers
 *   gradlew simulate --args="fit src/main/resources 4.35,3.89,..."   starts from given powers
 *
 * Only the cost curve is fitted. Every other archetype, the sensitivity runs and every number in the docs come from
 * normal simulations of the resulting config.
 */
public final class Fit {

    static final long[] ACTIVE = {100, 500, 1500, 3000, 5000, 8000, 12000, 20000, 30000, 45000, 60000, 80000, 110000, 150000};
    static final long[] COMP = {500, 2000, 5000, 12000, 25000, 50000, 85000, 125000, 190000, 280000, 400000, 550000, 750000, 1000000};
    static final double SMOOTH = 0.6;
    /**
     * Casual (1.5 h/day, no AFK): the active table at the same play time (day d of a casual = day d x 1.5 / 4 of a
     * regular's active hours), half weight. Keeps short-session players from falling far behind per hour played.
     */
    static final long[] CASUAL = casualTargets();
    static final double CASUAL_WEIGHT = 0.5;

    static long[] casualTargets() {
        long[] out = new long[14];
        for (int d = 1; d <= 14; d++) {
            double x = d * 1.5 / 4.0;                         // equivalent regular day
            int lo = (int) Math.floor(x);
            double f = x - lo;
            double a = lo <= 0 ? 10 : ACTIVE[lo - 1], b = ACTIVE[Math.min(13, lo)];
            out[d - 1] = Math.round(Math.exp(Math.log(a) + f * (Math.log(b) - Math.log(a))));
        }
        return out;
    }

    public static void main(String[] args) {
        String config = args.length > 0 ? args[0] : "src/main/resources";
        double[] p = CurveConfig.DEFAULT_POWERS.clone();
        String start = args.length > 1 ? args[1] : System.getProperty("fit.start");
        if (start != null) {
            String[] s = start.split(",");
            for (int i = 0; i < p.length && i < s.length; i++) p[i] = Double.parseDouble(s[i]);
        }
        double best = score(config, p);
        System.out.printf(Locale.ROOT, "start %s score %.3f%n", fmt(p), best);
        double[] steps = {0.5, 0.25, 0.12};
        if (args.length > 2) {
            String[] st = args[2].split(",");
            steps = new double[st.length];
            for (int i = 0; i < st.length; i++) steps[i] = Double.parseDouble(st[i]);
        }
        for (double step : steps) {
            boolean improved = true;
            for (int pass = 0; pass < 6 && improved; pass++) {
                improved = false;
                for (int j = 0; j < p.length; j++) {
                    for (double d : new double[]{step, -step}) {
                        double old = p[j];
                        p[j] = Math.max(0.3, old + d);
                        double s = score(config, p);
                        if (s < best - 1e-9) {
                            best = s;
                            improved = true;
                            System.out.printf(Locale.ROOT, "  %s score %.3f%n", fmt(p), best);
                            break;
                        }
                        p[j] = old;
                    }
                }
            }
        }
        System.out.println("powers: [" + fmt(p) + "]  score " + String.format(Locale.ROOT, "%.3f", best));
    }

    static double score(String config, double[] powers) {
        System.setProperty("curve.powers", fmt(powers).replace(" ", ""));
        Cfg c = new Cfg(new File(config));
        double err = 0;
        err += archetype(c, "competitive", COMP);
        err += archetype(c, "regular", ACTIVE);
        err += CASUAL_WEIGHT * archetype(c, "casual", CASUAL);
        for (int i = 1; i < powers.length; i++) err += SMOOTH * Math.pow(powers[i] - powers[i - 1], 2);
        return err;
    }

    static double archetype(Cfg c, String id, long[] target) {
        Archetype a = Archetype.all().stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
        Run r = new Run(c, a, 1000, 14, 1);
        r.run();
        double e = 0;
        for (int d = 1; d <= 14; d++) {
            double got = Math.max(1, r.prestigeAtDay(d));
            e += Math.pow(Math.log10(got / target[d - 1]), 2);
        }
        return e;
    }

    static String fmt(double[] p) {
        StringBuilder sb = new StringBuilder();
        for (double v : p) sb.append(sb.length() > 0 ? ", " : "").append(String.format(Locale.ROOT, "%.2f", v));
        return sb.toString();
    }
}
