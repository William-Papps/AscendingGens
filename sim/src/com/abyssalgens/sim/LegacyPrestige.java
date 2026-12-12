package com.abyssalgens.sim;

/**
 * The ORIGINAL prestige formulas (Leveling.java before the overhaul), reproduced for the baseline simulation:
 * money = start x (1 + p/scale)^power x hardness, tokens = blocks x best ore Tokens x prestige multi x hardness,
 * XP band = crops x best crop XP x prestige multi x (1 + p/xpScale)^xpPower x hardness^xpCurve,
 * hardness = (1 + p/ease)^(ease x ln growth). Prefix sums make bulk prestige O(log n) in the simulator.
 */
final class LegacyPrestige {

    private final Cfg c;
    private double[] money = new double[1], tokens = new double[1], xp = new double[1]; // prefix sums, [p] = cost of 0..p-1
    private int filled = 0;

    LegacyPrestige(Cfg c) {
        this.c = c;
    }

    double hardness(long p) {
        return Math.pow(1 + p / c.hardEase, c.hardEase * Math.log(c.hardGrowth));
    }

    double mult(long p) {
        return 1 + p * c.multPercent / 100.0;
    }

    double moneyCost(long p) {
        return Math.ceil(c.moneyStart * Math.pow(1 + p / c.moneyScale, c.moneyPower) * hardness(p));
    }

    double tokenCost(long p) {
        double best = 1;
        for (Cfg.Tier t : c.tiers.get("pickaxe")) if (t.prestige() <= p) best = Math.max(best, t.r("TOKENS"));
        return Math.ceil(c.tokenBlocks * best * mult(p) * hardness(p));
    }

    double bandXp(long p) {
        double best = 1;
        for (Cfg.Tier t : c.tiers.get("hoe")) if (t.prestige() <= p) best = Math.max(best, t.r("XP"));
        double hard = Math.pow(1 + p / c.xpHardScale, c.xpHardPower);
        return c.costInCrops * best * mult(p) * hard * Math.pow(hardness(p), c.xpCurve);
    }

    private void ensure(long upTo) {
        if (upTo < filled) return;
        int n = (int) Math.min(Integer.MAX_VALUE - 8, Math.max(upTo + 2, filled * 2L + 1024));
        double[] m = new double[n + 1], t = new double[n + 1], x = new double[n + 1];
        System.arraycopy(money, 0, m, 0, filled + 1);
        System.arraycopy(tokens, 0, t, 0, filled + 1);
        System.arraycopy(xp, 0, x, 0, filled + 1);
        for (int p = filled; p < n; p++) {
            m[p + 1] = m[p] + moneyCost(p);
            t[p + 1] = t[p] + tokenCost(p);
            x[p + 1] = x[p] + bandXp(p);
        }
        money = m; tokens = t; xp = x; filled = n;
    }

    /** {money, tokens, xp(all bands)} for prestiges from .. from+n-1. */
    double[] range(long from, long n) {
        ensure(from + n);
        int a = (int) from, b = (int) (from + n);
        return new double[]{money[b] - money[a], tokens[b] - tokens[a], xp[b] - xp[a]};
    }

    /** Most prestiges affordable from p given the XP bank still needed for the current band was already paid. */
    long affordable(long p, double moneyHave, double tokensHave, double xpBank, long limit) {
        long lo = 0, hi = 1;
        while (hi <= limit && fits(p, hi, moneyHave, tokensHave, xpBank)) {
            lo = hi;
            hi *= 2;
        }
        hi = Math.min(hi, limit + 1);
        while (hi - lo > 1) {
            long mid = (lo + hi) / 2;
            if (fits(p, mid, moneyHave, tokensHave, xpBank)) lo = mid; else hi = mid;
        }
        return Math.min(lo, limit);
    }

    private boolean fits(long p, long n, double m, double t, double x) {
        if (p + n > 50_000_000L) return false;
        double[] r = range(p, n);
        return r[0] <= m && r[1] <= t && r[2] <= x;
    }
}
