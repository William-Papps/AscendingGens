package com.abyssalgens.economy;

/**
 * Economy overhaul: the shared enchant formulas. The live reward engine, the enchant menu ("expected per action")
 * and the economy simulator all call these, so what the menu promises, what the server pays and what the
 * simulation assumes are the same numbers.
 */
public final class EnchantMath {

    /** Hard limit on any blast radius (performance: the area effect never touches more than ~4.2k blocks). */
    public static final int MAX_RADIUS = 10;
    /** Hard limit on chain links (bounded cascade, no recursion). */
    public static final int MAX_LINKS = 64;

    private static final int[] SPHERE = new int[MAX_RADIUS + 1];

    static {
        for (int r = 0; r <= MAX_RADIUS; r++) {
            int n = 0;
            for (int x = -r; x <= r; x++) for (int y = -r; y <= r; y++) for (int z = -r; z <= r; z++) {
                if (x * x + y * y + z * z <= r * r) n++;
            }
            SPHERE[r] = n;
        }
    }

    private EnchantMath() {}

    /** Blocks inside a sphere of this radius (r = 1: 7, 2: 33, 3: 123, 4: 257, 5: 515 ...). */
    public static int sphereBlocks(int radius) {
        return SPHERE[Math.max(0, Math.min(MAX_RADIUS, radius))];
    }

    /** Proc chance in % at this level: chance-per-level x level, capped. */
    public static double chanceAt(double chancePerLevel, int level, double cap) {
        return Math.max(0, Math.min(cap, chancePerLevel * level));
    }

    /**
     * Final chance (%) after proc-chance boosts (perks, Prestige Shop, AFK pads, abilities, surges). Boosts can at
     * most multiply an enchant's own max chance by {@code boostCap} and never pass 100%.
     */
    public static double boosted(double chance, double factor, double cap, double boostCap) {
        double limit = Math.max(chance, Math.min(100, cap * Math.max(1, boostCap)));
        double boosted = chance * Math.max(0, factor);
        if (Double.isNaN(boosted)) return 0;
        return Math.max(0, Math.min(limit, boosted));
    }

    /** Expected links of a chain: the first always fires, each further one with probability q, at most max. */
    public static double chainExpected(double q, int max) {
        int m = Math.max(1, Math.min(MAX_LINKS, max));
        double p = Math.max(0, Math.min(0.99, q));
        if (p == 0) return 1;
        return (1 - Math.pow(p, m)) / (1 - p);
    }

    /**
     * Share of time a refresh-on-proc buff is up: it runs for {@code seconds} after the latest proc, and each action
     * procs with chance c (0..1) at {@code actionsPerSecond}.
     */
    public static double uptimeSeconds(double c, double actionsPerSecond, double seconds) {
        if (c <= 0 || seconds <= 0 || actionsPerSecond <= 0) return 0;
        return 1 - Math.pow(1 - Math.min(1, c), actionsPerSecond * seconds);
    }

    /** Share of actions that land inside an action-counted buff (it covers the next {@code actions} actions). */
    public static double uptimeActions(double c, double actions) {
        if (c <= 0 || actions <= 0) return 0;
        return 1 - Math.pow(1 - Math.min(1, c), actions);
    }

    /**
     * Share of time a charge-meter event is running: the meter needs {@code threshold} charge, gains
     * {@code perAction} a (active) action, and the event lasts {@code seconds} (the meter does not fill during it).
     */
    public static double chargeUptime(double threshold, double perAction, double actionsPerSecond, double seconds) {
        if (perAction <= 0 || actionsPerSecond <= 0 || seconds <= 0) return 0;
        double fill = threshold / perAction / actionsPerSecond;
        return seconds / (fill + seconds);
    }

    /**
     * Jackpot bad-luck protection: after {@code misses} rolls without a hit the chance is
     * c x min(maxFactor, 1 + pity x misses x c). At the expected interval (1/c misses) it is c x (1 + pity).
     */
    public static double jackpotChance(double c, long misses, double pity, double maxFactor) {
        if (c <= 0) return 0;
        double f = Math.min(Math.max(1, maxFactor), 1 + Math.max(0, pity) * misses * c);
        return Math.min(1, c * f);
    }

    /** Average hits per roll with that protection (closed-form approximation used by menus and the simulator). */
    public static double jackpotRate(double c, double pity, double maxFactor) {
        if (c <= 0) return 0;
        // mean of the ramp over a typical interval, never above the max factor
        return Math.min(1, c * Math.min(Math.max(1, maxFactor), 1 + Math.max(0, pity) * 0.5));
    }
}
