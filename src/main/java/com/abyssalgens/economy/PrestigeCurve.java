package com.abyssalgens.economy;

/**
 * Economy overhaul: everything a prestige costs and gives, as pure functions of the prestige number.
 *
 * <p>Costs no longer depend on the player's unlocked ore / crop or on their prestige multiplier (the old curve
 * multiplied the Token and XP costs by both, which silently cancelled every ore unlock and the whole prestige
 * multiplier). Every multiplier and unlock is now a real increase in prestiges per minute.
 *
 * <p>Each prestige needs: the XP to fill one band of {@code levels} levels, plus Money and Tokens. Bulk purchases
 * use the closed-form cumulative curves in {@link CostCurve}, so buying a million prestiges costs a handful of
 * pow() calls instead of a million loop iterations on the main thread.
 */
public final class PrestigeCurve {

    /** What a bulk prestige would do. count = 0 means nothing is affordable. */
    public record Plan(long count, double money, double tokens, double xp) {
        public static final Plan NONE = new Plan(0, 0, 0, 0);
    }

    private final CostCurve money;
    private final CostCurve tokens;
    private final CostCurve xp;
    private final int levels;
    private final double levelGrowth;
    private final long max;

    /**
     * @param levels      levels per prestige band (the XP bar shows progress through them)
     * @param levelGrowth the last level of a band costs (1 + levelGrowth) x the first
     * @param max         highest prestige (0 = unlimited)
     */
    public PrestigeCurve(CostCurve money, CostCurve tokens, CostCurve xp, int levels, double levelGrowth, long max) {
        this.money = money;
        this.tokens = tokens;
        this.xp = xp;
        this.levels = Math.max(1, levels);
        this.levelGrowth = Math.max(0, levelGrowth);
        this.max = max <= 0 ? Integer.MAX_VALUE : Math.min(Integer.MAX_VALUE, max);
    }

    public CostCurve moneyCurve() { return money; }
    public CostCurve tokenCurve() { return tokens; }
    public CostCurve xpCurve() { return xp; }
    public int levels() { return levels; }
    public long max() { return max; }

    public double moneyCost(long p) { return money.cost(p); }
    public double tokenCost(long p) { return tokens.cost(p); }
    /** XP to fill the whole band of prestige p (every level of it). */
    public double bandXp(long p) { return xp.cost(p); }

    /** XP for levels {@code from .. from + count - 1} of prestige p's band. */
    public double levelsXp(long p, int from, long count) {
        if (count <= 0) return 0;
        double weightSum = levels + levelGrowth * (levels - 1) / 2.0;
        double steps = count * (double) from + count * (count - 1) / 2.0;
        return bandXp(p) * (count + levelGrowth / levels * steps) / weightSum;
    }

    /** How many levels {@code bank} XP buys in prestige p's band starting at level {@code from}. */
    public int levelsAffordable(long p, int from, double bank) {
        int room = Math.max(0, levels - from);
        int lo = 0, hi = room;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (levelsXp(p, from, mid) <= bank) lo = mid; else hi = mid - 1;
        }
        return lo;
    }

    /**
     * Sizes a bulk prestige. The player is at prestige p with {@code level} levels of the current band done and
     * {@code bank} XP not yet turned into levels. Prestiging n times needs the rest of this band, then n - 1 whole
     * bands, plus n prestiges of Money and Tokens.
     */
    public Plan plan(long p, int level, double bank, double moneyHave, double tokensHave, long limit) {
        long room = Math.min(limit, max - p);
        if (room <= 0) return Plan.NONE;
        int lvl = Math.max(0, Math.min(levels, level));
        double rest = levelsXp(p, lvl, levels - lvl);
        if (!(bank >= rest)) return Plan.NONE;
        long byXp = 1 + xp.affordable(p + 1, bank - rest, room - 1);
        long n = Math.min(room, byXp);
        n = Math.min(n, money.affordable(p, moneyHave, n));
        n = Math.min(n, tokens.affordable(p, tokensHave, n));
        if (n <= 0) return Plan.NONE;
        double xpCost = rest + xp.range(p + 1, n - 1);
        return new Plan(n, money.range(p, n), tokens.range(p, n), xpCost);
    }
}
