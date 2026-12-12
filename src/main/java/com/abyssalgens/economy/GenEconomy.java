package com.abyssalgens.economy;

/**
 * Economy overhaul: generator slot scaling and Generator Overclock, as pure functions.
 *
 * <p><b>Slots.</b> The old rule (1 slot every 3 prestiges) gave 333,333 slots at Prestige 1,000,000 and made Money
 * grow with prestige squared (prestige multi x slots). Slots now follow a concave power curve
 * ({@code coefficient x prestige ^ exponent}): plenty of new slots early, a few hundred more late, and the late-game
 * generator growth comes from Overclock instead of thousands of extra blocks.
 *
 * <p><b>Overclock.</b> A Money sink that multiplies all generator income: level L gives {@code perLevel ^ L}. Level
 * prices grow by {@code growth} per level (growth > perLevel, so each level pays back a little slower than the last),
 * and levels past the prestige-gated cap need more prestige, so it stays relevant for the whole season.
 */
public final class GenEconomy {

    public enum SlotMode { LINEAR, POWER }

    private GenEconomy() {}

    /** Slots earned from prestige alone. LINEAR: reward every `every` prestiges (the old rule). */
    public static int prestigeSlots(SlotMode mode, long prestige, double a, double b) {
        long p = Math.max(0, prestige);
        if (mode == SlotMode.LINEAR) {
            int every = (int) Math.max(1, b);
            return (int) Math.min(Integer.MAX_VALUE, p / every * (long) Math.max(0, a));
        }
        // POWER: floor(a * p^b)
        double v = Math.max(0, a) * Math.pow(p, Math.max(0, b));
        return (int) Math.min(Integer.MAX_VALUE, Math.floor(v));
    }

    /** Overclock: production multiplier at a level. */
    public static double overclockMulti(double perLevel, int level) {
        return Math.pow(Math.max(1, perLevel), Math.max(0, level));
    }

    /** Overclock: price of the level after {@code level} (level 0 -> 1 costs base). */
    public static double overclockCost(double base, double growth, int level) {
        return base * Math.pow(growth, Math.max(0, level));
    }

    /** Overclock: price of buying {@code count} levels on top of {@code level} (geometric sum, O(1)). */
    public static double overclockCost(double base, double growth, int level, int count) {
        if (count <= 0) return 0;
        if (growth == 1) return base * count;
        return overclockCost(base, growth, level) * (Math.pow(growth, count) - 1) / (growth - 1);
    }

    /** Overclock: most levels {@code money} buys (at most {@code room}). */
    public static int overclockAffordable(double base, double growth, int level, double money, int room) {
        int lo = 0, hi = Math.max(0, room);
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (overclockCost(base, growth, level, mid) <= money) lo = mid; else hi = mid - 1;
        }
        return lo;
    }

    /**
     * Overclock: the highest level this prestige allows: levelsPerDecade more for every x10 prestige past unlock (at
     * most max). Logarithmic on purpose: a linear cap would make generator income grow exponentially with prestige.
     */
    public static int overclockCap(long prestige, long unlock, double levelsPerDecade, int max) {
        if (prestige < Math.max(1, unlock)) return 0;
        double decades = Math.log10(prestige / (double) Math.max(1, unlock));
        return (int) Math.min(max, 1 + Math.floor(Math.max(0, levelsPerDecade) * decades));
    }
}
