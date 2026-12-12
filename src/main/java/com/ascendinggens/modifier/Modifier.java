package com.ascendinggens.modifier;

import java.util.Objects;

/**
 * One bonus from one source, e.g. "+25% Money from the Azure Dragon bloodline while working generators".
 *
 * @param id        unique within a {@link ModifierSet}; adding a modifier with an id that exists replaces it
 * @param source    who granted it (e.g. "rune:jade_fortune", "prestige", "booster:global"); shown in breakdowns
 *                  and used to remove everything one source gave
 * @param stat      the stat it changes, e.g. "money", "tokens", "xp", "rune.luck" (free-form, lower case)
 * @param activity  the activity it is limited to ({@link Activity#ANY} for everywhere)
 * @param op        how it stacks
 * @param group     the additive pool it belongs to (only used by {@link Operation#ADDITIVE}); null = its source id
 * @param value     FLAT: amount added; ADDITIVE: fraction (0.25 = +25%); MULTIPLICATIVE: factor (2 = x2)
 * @param expiresAt epoch millis after which it no longer applies; 0 = permanent
 */
public record Modifier(String id, String source, String stat, Activity activity, Operation op, String group,
                       double value, long expiresAt) {

    public Modifier {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(stat, "stat");
        Objects.requireNonNull(activity, "activity");
        Objects.requireNonNull(op, "op");
        if (group == null || group.isEmpty()) group = source;
    }

    public static Modifier multiply(String source, String stat, double factor) {
        return new Modifier(source + "/" + stat, source, stat, Activity.ANY, Operation.MULTIPLICATIVE, null, factor, 0);
    }

    public static Modifier additive(String source, String group, String stat, double fraction) {
        return new Modifier(source + "/" + stat, source, stat, Activity.ANY, Operation.ADDITIVE, group, fraction, 0);
    }

    public static Modifier flat(String source, String stat, double amount) {
        return new Modifier(source + "/" + stat, source, stat, Activity.ANY, Operation.FLAT, null, amount, 0);
    }

    public Modifier during(Activity a) {
        return new Modifier(id, source, stat, a, op, group, value, expiresAt);
    }

    public Modifier until(long epochMillis) {
        return new Modifier(id, source, stat, activity, op, group, value, epochMillis);
    }

    public Modifier withId(String newId) {
        return new Modifier(newId, source, stat, activity, op, group, value, expiresAt);
    }

    public boolean temporary() {
        return expiresAt > 0;
    }

    public boolean activeAt(long now) {
        return expiresAt <= 0 || now < expiresAt;
    }

    /** True if this modifier counts for a query of (stat, activity). */
    public boolean matches(String queryStat, Activity queryActivity) {
        return stat.equals(queryStat) && (activity == Activity.ANY || activity == queryActivity);
    }
}
