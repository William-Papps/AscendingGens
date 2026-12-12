package com.abyssalgens.economy;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PrestigeCurveTest {

    static CostCurve seg(double base) {
        return new CostCurve(List.of(), List.of(new CostCurve.Segments(base, 10,
                new double[]{0, 100, 1000, 10000}, new double[]{2.5, 3, 2.8, 2.6})));
    }

    static final PrestigeCurve CURVE = new PrestigeCurve(seg(2000), seg(1500), seg(600), 25, 2, 0);

    /** The obvious one-at-a-time loop the plan must agree with. */
    static long brute(long p, int level, double xp, double money, double tokens, long limit) {
        long done = 0;
        while (done < limit) {
            double rest = CURVE.levelsXp(p, level, CURVE.levels() - level);
            if (xp < rest || money < CURVE.moneyCost(p) || tokens < CURVE.tokenCost(p)) break;
            xp -= rest;
            money -= CURVE.moneyCost(p);
            tokens -= CURVE.tokenCost(p);
            p++;
            level = 0;
            done++;
        }
        return done;
    }

    @Test
    void planMatchesOneAtATime() {
        for (long p : new long[]{0, 3, 99, 500, 2000}) {
            for (double scale : new double[]{0.5, 3, 40, 900}) {
                double money = CURVE.moneyCurve().range(p, 10) * scale, tokens = CURVE.tokenCurve().range(p, 10) * scale;
                double xp = CURVE.xpCurve().range(p, 10) * scale;
                var plan = CURVE.plan(p, 0, xp, money, tokens, 100_000);
                long expected = brute(p, 0, xp, money, tokens, 100_000);
                assertTrue(Math.abs(plan.count() - expected) <= 1, "p=" + p + " scale=" + scale + " plan=" + plan.count() + " brute=" + expected);
                assertTrue(plan.money() <= money && plan.tokens() <= tokens && plan.xp() <= xp, "never overspends");
            }
        }
    }

    @Test
    void partialBandCountsLevelsAlreadyBought() {
        long p = 40;
        double band = CURVE.bandXp(p);
        // level 25 of 25 done: no XP needed for this prestige
        var plan = CURVE.plan(p, 25, 0, 1e30, 1e30, 1);
        assertEquals(1, plan.count());
        assertEquals(0, plan.xp(), 1e-9);
        // level 10 done: exactly the rest of the band
        double rest = CURVE.levelsXp(p, 10, 15);
        assertTrue(rest < band);
        assertEquals(1, CURVE.plan(p, 10, rest, 1e30, 1e30, 1).count());
        assertEquals(0, CURVE.plan(p, 10, rest * 0.999, 1e30, 1e30, 1).count());
    }

    @Test
    void levelsAddUpToTheBand() {
        for (long p : new long[]{0, 10, 12345}) {
            double sum = 0;
            for (int l = 0; l < 25; l++) sum += CURVE.levelsXp(p, l, 1);
            assertEquals(CURVE.bandXp(p), sum, CURVE.bandXp(p) * 1e-9);
            assertTrue(CURVE.levelsXp(p, 24, 1) > CURVE.levelsXp(p, 0, 1), "later levels cost more");
        }
    }

    @Test
    void millionsOfPrestigesInOneFastPlan() {
        long start = System.nanoTime();
        var plan = CURVE.plan(1_000_000, 0, 1e300, 1e300, 1e300, Long.MAX_VALUE);
        long micros = (System.nanoTime() - start) / 1000;
        assertTrue(plan.count() > 1_000_000, "count " + plan.count());
        assertTrue(Double.isFinite(plan.money()) && plan.money() <= 1e300);
        assertTrue(micros < 50_000, "bulk prestige must be cheap, took " + micros + "us");
    }

    @Test
    void respectsMaxPrestige() {
        PrestigeCurve capped = new PrestigeCurve(seg(1), seg(1), seg(1), 25, 2, 100);
        assertEquals(10, capped.plan(90, 25, 1e300, 1e300, 1e300, 1000).count());
        assertEquals(0, capped.plan(100, 25, 1e300, 1e300, 1e300, 1000).count());
    }

    @Test
    void nothingWithoutTheLevel() {
        assertEquals(0, CURVE.plan(0, 0, 0, 1e300, 1e300, 10).count());
        assertEquals(0, CURVE.plan(0, 25, 0, 0, 1e300, 10).count(), "money is required");
        assertEquals(0, CURVE.plan(0, 25, 0, 1e300, 0, 10).count(), "tokens are required");
    }
}
