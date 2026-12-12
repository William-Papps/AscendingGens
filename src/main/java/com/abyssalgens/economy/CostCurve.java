package com.abyssalgens.economy;

import java.util.List;

/**
 * Economy overhaul: a prestige cost curve with a CLOSED-FORM cumulative cost.
 *
 * <p>The curve is a sum of terms. Each term's cumulative cost (everything paid for prestiges 0..p-1) is
 * <pre>  H(p) = base * scale / (power + 1) * (1 + p / scale)^(power + 1) * L(p)       C(p) = H(p) - H(0)
 *   L(p) = exp(ladder * (min(p, ladderCap) / ladderScale)^ladderPower)</pre>
 * so one prestige costs roughly {@code base * (1 + p/scale)^power * L(p)}. The polynomial part sets how much harder
 * each prestige is; the optional ladder part L(p) grows like the unlock ladders (ores, crops, generators unlock on a
 * power curve and each pays a fixed factor more than the last), so better unlocks feel like a jump without letting the
 * economy run away once they compound. Past ladderCap only the polynomial part keeps growing (no hard wall).
 *
 * <p>Every price is a difference of the cumulative function: n prestiges from p cost C(p+n) - C(p), and buying them
 * one at a time telescopes to exactly the same total. Bulk purchases are O(1) to price and O(log n) to size.
 */
public final class CostCurve {

    /** One term. ladder = 0 means a plain power term. */
    public record Term(double base, double scale, double power, double ladder, double ladderScale, double ladderPower,
                       double ladderCap) {
        public Term {
            if (!(base >= 0) || !(scale > 0) || !(power > -1) || !(ladder >= 0) || !(ladderScale > 0)
                    || !(ladderPower > 0) || !(ladderPower <= 1) || !(ladderCap > 0)) {
                throw new IllegalArgumentException("bad cost term: base=" + base + " scale=" + scale + " power=" + power
                        + " ladder=" + ladder + "/" + ladderScale + "^" + ladderPower + " cap " + ladderCap);
            }
        }

        public Term(double base, double scale, double power) {
            this(base, scale, power, 0, 1, 1, Double.MAX_VALUE);
        }

        /** ln H(p) without the constant factor. */
        private double lnShape(double p) {
            double v = (power + 1) * Math.log1p(p / scale);
            if (ladder > 0) v += ladder * Math.pow(Math.min(p, ladderCap) / ladderScale, ladderPower);
            return v;
        }

        /** lnShape(p + n) - lnShape(p), computed without cancellation for small n. */
        private double lnStep(double p, double n) {
            double v = (power + 1) * Math.log1p(n / (scale + p));
            if (ladder > 0) {
                double a = Math.min(p, ladderCap), b = Math.min(p + n, ladderCap);
                if (b > a) {
                    double x = Math.pow(a / ladderScale, ladderPower);
                    // (b/s)^g - (a/s)^g = (a/s)^g * expm1(g * log1p((b - a) / a)); a = 0 -> (b/s)^g
                    double diff = a > 0 ? x * Math.expm1(ladderPower * Math.log1p((b - a) / a)) : Math.pow(b / ladderScale, ladderPower);
                    v += ladder * diff;
                }
            }
            return v;
        }

        /** Cost of prestiges p .. p+n-1 for this term. */
        double range(double p, double n) {
            if (base == 0 || n <= 0) return 0;
            double head = base * scale / (power + 1) * Math.exp(lnShape(p));
            return head * Math.expm1(lnStep(p, n));
        }
    }

    /**
     * A piecewise power curve: one prestige at p costs base x (1 + p/scale)^k_j inside segment j (knots[j] <= p <
     * knots[j+1]); every segment continues where the previous one ended, so the price never jumps. The steepness of
     * each phase of the season (first hundred prestiges, first thousand ...) is one number. Cumulative cost is closed
     * form inside every segment, so bulk prices stay exact and O(segments).
     */
    public record Segments(double base, double scale, double[] knots, double[] powers) {
        public Segments {
            if (!(base >= 0) || !(scale > 0) || knots.length != powers.length || knots.length == 0 || knots[0] != 0) {
                throw new IllegalArgumentException("bad segments: knots must start at 0 and match powers");
            }
            for (int i = 0; i < powers.length; i++) {
                if (!(powers[i] > -1)) throw new IllegalArgumentException("segment power must be > -1");
                if (i > 0 && !(knots[i] > knots[i - 1])) throw new IllegalArgumentException("knots must increase");
            }
            knots = knots.clone();
            powers = powers.clone();
        }

        /** ln of the per-prestige price factor at the start of segment j (price = base x exp(this)). */
        private double lnStart(int j) {
            double v = 0;
            for (int i = 0; i < j; i++) {
                v += powers[i] * (Math.log1p(knots[i + 1] / scale) - Math.log1p(knots[i] / scale));
            }
            return v;
        }

        private int segment(double p) {
            int j = 0;
            while (j + 1 < knots.length && p >= knots[j + 1]) j++;
            return j;
        }

        /** Cost of p .. p+n-1 when both ends are in segment j: closed form. */
        private double inSegment(int j, double p, double n) {
            double k1 = powers[j] + 1;
            // price(x) = base * exp(lnStart(j)) * ((1 + x/s) / (1 + knot/s))^k; integral from p to p+n
            double lnHead = Math.log(base * scale / k1) + lnStart(j) - powers[j] * Math.log1p(knots[j] / scale)
                    + k1 * Math.log1p(p / scale);
            return Math.exp(lnHead) * Math.expm1(k1 * Math.log1p(n / (scale + p)));
        }

        double range(double p, double n) {
            if (base == 0 || n <= 0) return 0;
            double sum = 0, at = p, left = n;
            int j = segment(at);
            while (left > 0) {
                double end = j + 1 < knots.length ? knots[j + 1] : Double.POSITIVE_INFINITY;
                double take = Math.min(left, end - at);
                sum += inSegment(j, at, take);
                at += take;
                left -= take;
                j++;
            }
            return sum;
        }
    }

    public static final CostCurve FREE = new CostCurve(List.of());

    private final List<Term> terms;
    private final List<Segments> segments;
    /** AscendingGens onboarding: prestiges below earlyUntil cost earlyFactor .. 1 (linear ramp) of the curve. */
    private final int earlyUntil;
    private final double earlyFactor;

    public CostCurve(List<Term> terms) {
        this(terms, List.of());
    }

    public CostCurve(List<Term> terms, List<Segments> segments) {
        this(terms, segments, 0, 1);
    }

    private CostCurve(List<Term> terms, List<Segments> segments, int earlyUntil, double earlyFactor) {
        this.terms = List.copyOf(terms);
        this.segments = List.copyOf(segments);
        this.earlyUntil = Math.max(0, earlyUntil);
        this.earlyFactor = Math.max(0.01, Math.min(1, earlyFactor));
    }

    /**
     * The same curve with cheaper first prestiges: prestige p &lt; until costs factor + (1 - factor) x p / until of
     * its price (so the very first ones come quickly and the ramp joins the curve smoothly at {@code until}).
     */
    public CostCurve withEarly(int until, double factor) {
        return new CostCurve(terms, segments, until, factor);
    }

    private double undiscounted(long from, long count) {
        double sum = 0;
        for (Term t : terms) sum += t.range(Math.max(0, from), count);
        for (Segments s : segments) sum += s.range(Math.max(0, from), count);
        return sum;
    }

    public List<Term> terms() { return terms; }
    public List<Segments> segments() { return segments; }

    public boolean free() {
        for (Term t : terms) if (t.base() > 0) return false;
        for (Segments s : segments) if (s.base() > 0) return false;
        return true;
    }

    /** Price of prestiges {@code from} .. {@code from + count - 1}. Infinity if it can't be represented. */
    public double range(long from, long count) {
        if (count <= 0) return 0;
        double sum = undiscounted(from, count);
        if (earlyUntil > 0 && earlyFactor < 1 && from < earlyUntil) {
            long end = Math.min(earlyUntil, from + count);
            for (long p = Math.max(0, from); p < end; p++) {
                double f = earlyFactor + (1 - earlyFactor) * p / (double) earlyUntil;
                sum -= (1 - f) * undiscounted(p, 1);
            }
        }
        return Double.isNaN(sum) ? Double.POSITIVE_INFINITY : sum;
    }

    /** Price of the single prestige {@code p -> p + 1}. */
    public double cost(long p) {
        return range(p, 1);
    }

    /**
     * The largest n (0..limit) such that range(from, n) <= budget. O(log n) evaluations.
     */
    public long affordable(long from, double budget, long limit) {
        if (limit <= 0) return 0;
        if (free()) return limit;
        if (!(budget > 0)) return 0;
        // exponential bracket, then binary search
        long lo = 0, hi = 1;
        while (hi <= limit && range(from, hi) <= budget) {
            lo = hi;
            if (hi > Long.MAX_VALUE / 4) break;
            hi *= 2;
        }
        hi = Math.min(hi, limit + 1);
        // invariant: range(lo) <= budget (or lo == 0), range(hi) > budget or hi == limit + 1
        while (hi - lo > 1) {
            long mid = lo + (hi - lo) / 2;
            if (range(from, mid) <= budget) lo = mid; else hi = mid;
        }
        return Math.min(lo, limit);
    }
}
