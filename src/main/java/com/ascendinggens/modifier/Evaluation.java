package com.ascendinggens.modifier;

import java.util.List;
import java.util.Map;

/**
 * The result of one evaluation, with everything needed to explain it to a player (/multi) or an admin.
 *
 * @param base         the value before modifiers
 * @param flat         sum of FLAT modifiers
 * @param groupFactors each additive group's factor, x(1 + sum), in first-seen order
 * @param multiplicative product of every MULTIPLICATIVE modifier
 * @param value        (base + flat) x every group factor x multiplicative, clamped to a finite, non-negative number
 * @param applied      every modifier that counted, in order
 */
public record Evaluation(double base, double flat, Map<String, Double> groupFactors, double multiplicative,
                         double value, List<Modifier> applied) {

    /** The total factor on top of (base + flat). */
    public double factor() {
        double f = multiplicative;
        for (double g : groupFactors.values()) f *= g;
        return f;
    }
}
