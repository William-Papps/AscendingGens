package com.ascendinggens.fx.anim;

/**
 * Easing curves: how a value travels from 0 to 1. Effects are never linear: a shockwave covers most of its radius in
 * its first ticks and then coasts (OUT_*), a dive starts slowly and ends fast (IN_*), a formation settles with a small
 * overshoot (OUT_BACK). Display entities only interpolate linearly on the client, so the fx layer samples these curves
 * every few ticks and lets the client connect the samples.
 */
public enum Ease {
    LINEAR, HOLD,
    IN_QUAD, OUT_QUAD, IN_OUT_QUAD,
    IN_CUBIC, OUT_CUBIC, IN_OUT_CUBIC,
    IN_QUART, OUT_QUART,
    IN_EXPO, OUT_EXPO,
    IN_OUT_SINE,
    IN_BACK, OUT_BACK,
    OUT_ELASTIC;

    /** The eased value for progress {@code t} (clamped to 0..1). OUT_BACK and OUT_ELASTIC overshoot 1 on the way. */
    public double at(double t) {
        if (t <= 0) return 0;
        if (t >= 1) return 1;
        double u = 1 - t;
        return switch (this) {
            case LINEAR -> t;
            case HOLD -> 0;
            case IN_QUAD -> t * t;
            case OUT_QUAD -> 1 - u * u;
            case IN_OUT_QUAD -> t < 0.5 ? 2 * t * t : 1 - 2 * u * u;
            case IN_CUBIC -> t * t * t;
            case OUT_CUBIC -> 1 - u * u * u;
            case IN_OUT_CUBIC -> t < 0.5 ? 4 * t * t * t : 1 - 4 * u * u * u;
            case IN_QUART -> t * t * t * t;
            case OUT_QUART -> 1 - u * u * u * u;
            case IN_EXPO -> Math.pow(2, 10 * t - 10);
            case OUT_EXPO -> 1 - Math.pow(2, -10 * t);
            case IN_OUT_SINE -> 0.5 - 0.5 * Math.cos(Math.PI * t);
            case IN_BACK -> 2.70158 * t * t * t - 1.70158 * t * t;
            case OUT_BACK -> 1 + 2.70158 * Math.pow(t - 1, 3) + 1.70158 * Math.pow(t - 1, 2);
            case OUT_ELASTIC -> Math.pow(2, -10 * t) * Math.sin((t * 10 - 0.75) * (2 * Math.PI / 3)) + 1;
        };
    }

    public double lerp(double a, double b, double t) {
        return a + (b - a) * at(t);
    }

    public static Ease parse(String s, Ease fallback) {
        if (s == null || s.isBlank()) return fallback;
        try {
            return valueOf(s.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
