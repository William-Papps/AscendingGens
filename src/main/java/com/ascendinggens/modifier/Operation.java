package com.ascendinggens.modifier;

/**
 * How a {@link Modifier} combines with the others that target the same stat. The full stacking rule is
 * documented on {@link ModifierEngine} and in docs/ARCHITECTURE.md.
 */
public enum Operation {
    /** Added to the base value before any multiplier: (base + sum of FLAT). */
    FLAT,
    /**
     * A percentage-style bonus that is summed with every other ADDITIVE modifier of the same {@link Modifier#group()}:
     * value 0.25 means +25%. Each group then multiplies the result once: x(1 + sum of the group).
     */
    ADDITIVE,
    /** Multiplies the result on its own: value 2 means x2. */
    MULTIPLICATIVE
}
