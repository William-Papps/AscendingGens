package com.abyssalgens.economy;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CostCurveTest {

    static final CostCurve SEGMENTS = new CostCurve(List.of(), List.of(new CostCurve.Segments(1500, 10,
            new double[]{0, 100, 1000, 10000, 100000, 1000000}, new double[]{3.0, 3.2, 2.5, 3.5, 2.0, 2.3})));
    static final CostCurve TERMS = new CostCurve(List.of(new CostCurve.Term(2000, 8, 1.4, 0.4, 10, 0.32, 800000),
            new CostCurve.Term(50, 3, 2.2)));

    @Test
    void bulkEqualsSumOfSingles() {
        for (CostCurve c : List.of(SEGMENTS, TERMS)) {
            for (long p : new long[]{0, 7, 95, 999, 9990, 99_995, 999_990, 5_000_000}) {
                double sum = 0;
                for (int i = 0; i < 40; i++) sum += c.cost(p + i);
                double bulk = c.range(p, 40);
                assertEquals(bulk, sum, bulk * 1e-9, "telescoping at " + p);
            }
        }
    }

    @Test
    void splittingABulkPurchaseNeverChangesThePrice() {
        long p = 12_345;
        double whole = SEGMENTS.range(p, 1_000_000);
        double parts = SEGMENTS.range(p, 400_000) + SEGMENTS.range(p + 400_000, 600_000);
        assertEquals(whole, parts, whole * 1e-12);
    }

    @Test
    void pricesIncreaseAndStayContinuousAcrossKnots() {
        double last = 0;
        for (long p = 0; p < 2_000_000; p += p < 2000 ? 1 : 997) {
            double c = SEGMENTS.cost(p);
            assertTrue(c > last, "cost must grow at " + p);
            assertTrue(Double.isFinite(c));
            last = c;
        }
        for (double knot : new double[]{100, 1000, 10000, 100000, 1000000}) {
            double before = SEGMENTS.cost((long) knot - 1), after = SEGMENTS.cost((long) knot);
            double normal = before / SEGMENTS.cost((long) knot - 2);
            assertTrue(after / before < normal * 1.1 + 0.02, "no jump at knot " + knot + ": " + before + " -> " + after);
        }
    }

    @Test
    void affordableMatchesBruteForce() {
        for (CostCurve c : List.of(SEGMENTS, TERMS)) {
            for (long p : new long[]{0, 50, 900, 50_000}) {
                for (double budget : new double[]{1, c.cost(p), c.range(p, 17) + 1, c.range(p, 500)}) {
                    long brute = 0;
                    double spent = 0;
                    while (brute < 10_000 && spent + c.cost(p + brute) <= budget * (1 + 1e-12)) spent += c.cost(p + brute++);
                    long fast = c.affordable(p, budget, 10_000);
                    assertTrue(Math.abs(fast - brute) <= 1, "p=" + p + " budget=" + budget + " fast=" + fast + " brute=" + brute);
                    assertTrue(c.range(p, fast) <= budget * (1 + 1e-12), "never more than the budget");
                }
            }
        }
    }

    @Test
    void affordableRespectsLimitAndHugeBudgets() {
        assertEquals(5, SEGMENTS.affordable(0, 1e300, 5));
        long n = SEGMENTS.affordable(1_000_000, 1e300, Long.MAX_VALUE / 8);
        assertTrue(n > 1_000_000, "a huge balance buys millions of prestiges");
        assertTrue(SEGMENTS.range(1_000_000, n) <= 1e300);
        assertEquals(0, SEGMENTS.affordable(0, 0, 10));
        assertEquals(0, SEGMENTS.affordable(0, Double.NaN, 10));
    }

    @Test
    void freeCurveIsFree() {
        assertTrue(CostCurve.FREE.free());
        assertEquals(0, CostCurve.FREE.range(10, 10));
        assertEquals(7, CostCurve.FREE.affordable(10, 0, 7));
    }

    @Test
    void rejectsBadTerms() {
        assertThrows(IllegalArgumentException.class, () -> new CostCurve.Term(1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new CostCurve.Term(1, 1, -2));
        assertThrows(IllegalArgumentException.class, () -> new CostCurve.Segments(1, 1, new double[]{5}, new double[]{1}));
    }

    /** prestige.curve.early: the first prestiges are cheaper, the ramp joins the curve, bulk prices stay consistent. */
    @Test
    void earlyDiscountRampsIntoTheCurve() {
        CostCurve early = SEGMENTS.withEarly(20, 0.15);
        assertEquals(0.15 * SEGMENTS.cost(0), early.cost(0), SEGMENTS.cost(0) * 1e-12, "P0 costs the factor");
        assertEquals(SEGMENTS.cost(20), early.cost(20), SEGMENTS.cost(20) * 1e-12, "from `until` on the curve is unchanged");
        for (long p = 1; p < 20; p++) assertTrue(early.cost(p) < SEGMENTS.cost(p), "discounted below until at " + p);
        for (long p = 0; p < 25; p++) {
            double sum = 0;
            for (int i = 0; i < 10; i++) sum += early.cost(p + i);
            assertEquals(sum, early.range(p, 10), sum * 1e-9, "bulk = sum of singles at " + p);
        }
        long n = early.affordable(0, early.range(0, 15), 1000);
        assertEquals(15, n, "affordable inverts range across the ramp");
    }
}
