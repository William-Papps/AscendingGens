package com.abyssalgens.economy;

/**
 * Economy overhaul: numeric safety helpers. Every balance is a double (max ~1.8e308); these keep NaN and
 * Infinity out of player data and make purchases fail closed instead of paying out garbage.
 */
public final class Num {

    /** The largest balance we ever store. Leaves head-room so x10 multipliers on a capped value stay finite. */
    public static final double MAX = 1e300;

    private Num() {}

    /** NaN -> 0, negative -> 0, +Infinity / huge -> MAX. */
    public static double balance(double v) {
        if (Double.isNaN(v) || v <= 0) return 0;
        return v > MAX ? MAX : v;
    }

    /** NaN or negative -> 0, Infinity -> MAX (for amounts about to be paid or added). */
    public static double amount(double v) {
        return balance(v);
    }

    /** A cost that could not be computed (NaN / Infinity) is treated as unaffordable. */
    public static double cost(double v) {
        if (Double.isNaN(v) || v < 0) return Double.POSITIVE_INFINITY;
        return v;
    }

    /** True for a finite, non-negative number. */
    public static boolean ok(double v) {
        return !Double.isNaN(v) && !Double.isInfinite(v) && v >= 0;
    }

    /** a * b without leaving the finite range. */
    public static double mul(double a, double b) {
        double r = a * b;
        if (Double.isNaN(r)) return 0;
        return r > MAX ? MAX : r;
    }
}
