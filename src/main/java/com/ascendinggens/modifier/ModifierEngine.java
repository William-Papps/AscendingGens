package com.ascendinggens.modifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The single place where AscendingGens works out "how much is this worth after every bonus".
 *
 * <h2>Stacking rule</h2>
 * <pre>
 *   value = (base + SUM flat) x PRODUCT over groups g of (1 + SUM additive in g) x PRODUCT multiplicative
 * </pre>
 * <ul>
 *   <li>FLAT bonuses add to the base before anything multiplies.</li>
 *   <li>ADDITIVE bonuses in the same group add up (two +25% runes in group "runes" = +50%, x1.5). Different groups
 *       multiply with each other. A group can be capped with {@link #capGroup} (cap on the summed bonus).</li>
 *   <li>MULTIPLICATIVE modifiers each multiply on their own.</li>
 *   <li>Every factor is clamped to be at least 0, and the result to a finite number no larger than {@link #MAX}
 *       (NaN becomes 0), so one broken config value can never poison a balance.</li>
 * </ul>
 * New systems should prefer ADDITIVE inside their own group (one group per system: "runes", "bloodline",
 * "artefacts" ...). That makes each system one multiplier in the final product, which is what the economy
 * simulator models, instead of every individual bonus compounding with every other.
 *
 * @param <C> the context, normally the player's data
 */
public final class ModifierEngine<C> {

    /** Same head-room as com.abyssalgens.economy.Num.MAX. */
    public static final double MAX = 1e300;

    private final List<ModifierProvider<C>> providers = new ArrayList<>();
    private final Function<C, ModifierSet> stored;
    private final Map<String, Double> groupCaps = new HashMap<>();

    /** @param stored where a context's stored modifiers live (may return null for "none") */
    public ModifierEngine(Function<C, ModifierSet> stored) {
        this.stored = stored;
    }

    public void register(ModifierProvider<C> provider) {
        providers.add(provider);
    }

    public List<ModifierProvider<C>> providers() {
        return Collections.unmodifiableList(providers);
    }

    /** Caps the summed ADDITIVE bonus of one group, e.g. capGroup("artefacts", 3.0) = at most +300%. */
    public void capGroup(String group, double maxBonus) {
        groupCaps.put(group, maxBonus);
    }

    /** The factor only (base 1, no FLAT): what a multiplier display shows. */
    public double factor(C context, String stat, Activity activity, long now) {
        return evaluate(context, stat, activity, 1, now, false, null).value();
    }

    /** As {@link #factor}, leaving out modifiers whose source or group is in {@code excluded}. */
    public double factorWithout(C context, String stat, Activity activity, long now, java.util.Set<String> excluded) {
        return evaluate(context, stat, activity, 1, now, false, excluded).value();
    }

    public Evaluation evaluate(C context, String stat, Activity activity, double base, long now) {
        return evaluate(context, stat, activity, base, now, true, null);
    }

    private Evaluation evaluate(C context, String stat, Activity activity, double base, long now, boolean withFlat,
                                java.util.Set<String> excluded) {
        List<Modifier> applied = new ArrayList<>();
        java.util.function.Predicate<Modifier> keep = m -> m.matches(stat, activity) && m.activeAt(now)
                && (excluded == null || (!excluded.contains(m.source()) && (m.group() == null || !excluded.contains(m.group()))));
        for (ModifierProvider<C> p : providers) {
            p.collect(context, stat, activity, m -> {
                if (keep.test(m)) applied.add(m);
            });
        }
        ModifierSet set = stored == null ? null : stored.apply(context);
        if (set != null) {
            for (Modifier m : set.all()) if (keep.test(m)) applied.add(m);
        }

        double flat = 0;
        double mult = 1;
        Map<String, Double> sums = new LinkedHashMap<>();
        for (Modifier m : applied) {
            double v = finite(m.value());
            switch (m.op()) {
                case FLAT -> flat += v;
                case ADDITIVE -> sums.merge(m.group(), v, Double::sum);
                case MULTIPLICATIVE -> mult *= Math.max(0, v);
            }
        }
        Map<String, Double> factors = new LinkedHashMap<>();
        double value = withFlat ? Math.max(0, finite(base) + flat) : finite(base);
        for (Map.Entry<String, Double> e : sums.entrySet()) {
            double bonus = e.getValue();
            Double cap = groupCaps.get(e.getKey());
            if (cap != null) bonus = Math.min(bonus, cap);
            double f = Math.max(0, 1 + bonus);
            factors.put(e.getKey(), f);
            value *= f;
        }
        value *= mult;
        return new Evaluation(base, withFlat ? flat : 0, factors, mult, clamp(value), applied);
    }

    private static double finite(double v) {
        if (Double.isNaN(v)) return 0;
        if (v == Double.POSITIVE_INFINITY) return MAX;
        if (v == Double.NEGATIVE_INFINITY) return -MAX;
        return v;
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || v <= 0) return 0;
        return Math.min(v, MAX);
    }
}
