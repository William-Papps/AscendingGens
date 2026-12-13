package com.ascendinggens.modifier;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ModifierEngineTest {

    private static final double EPS = 1e-9;

    /** A context that is just its stored modifiers. */
    private static ModifierEngine<ModifierSet> engine() {
        return new ModifierEngine<>(s -> s);
    }

    @Test
    void emptyIsIdentity() {
        assertEquals(1, engine().factor(new ModifierSet(), "money", Activity.ANY, 0), EPS);
        assertEquals(42, engine().evaluate(new ModifierSet(), "money", Activity.ANY, 42, 0).value(), EPS);
    }

    @Test
    void stackingRule() {
        ModifierSet set = new ModifierSet();
        set.put(Modifier.flat("base", "money", 10));                      // (5 + 10)
        set.put(Modifier.additive("runeA", "runes", "money", 0.25));      // runes: +25%
        set.put(Modifier.additive("runeB", "runes", "money", 0.25));      //        +25% -> x1.5
        set.put(Modifier.additive("blood", "bloodline", "money", 1.0));   // bloodline x2
        set.put(Modifier.multiply("prestige", "money", 3));               // x3
        Evaluation e = engine().evaluate(set, "money", Activity.ANY, 5, 0);
        assertEquals(15 * 1.5 * 2 * 3, e.value(), EPS);
        assertEquals(1.5, e.groupFactors().get("runes"), EPS);
        assertEquals(5, e.applied().size());
        assertEquals(9, e.factor(), EPS);
    }

    @Test
    void factorIgnoresFlat() {
        ModifierSet set = new ModifierSet();
        set.put(Modifier.flat("f", "money", 100));
        set.put(Modifier.multiply("m", "money", 2));
        assertEquals(2, engine().factor(set, "money", Activity.ANY, 0), EPS);
    }

    @Test
    void activityScoping() {
        ModifierSet set = new ModifierSet();
        set.put(Modifier.multiply("everywhere", "money", 2));
        set.put(Modifier.multiply("gens", "money", 5).during(Activity.GENERATORS));
        assertEquals(2, engine().factor(set, "money", Activity.MINING, 0), EPS);
        assertEquals(10, engine().factor(set, "money", Activity.GENERATORS, 0), EPS);
        assertEquals(1, engine().factor(set, "tokens", Activity.GENERATORS, 0), EPS);
    }

    @Test
    void temporaryModifiersExpire() {
        ModifierSet set = new ModifierSet();
        set.put(Modifier.multiply("booster", "money", 2).until(1000));
        assertEquals(2, engine().factor(set, "money", Activity.ANY, 999), EPS);
        assertEquals(1, engine().factor(set, "money", Activity.ANY, 1000), EPS);
        assertEquals(1, set.expire(1000).size());
        assertEquals(0, set.size());
    }

    @Test
    void groupCap() {
        ModifierEngine<ModifierSet> eng = engine();
        eng.capGroup("artefacts", 1.0);
        ModifierSet set = new ModifierSet();
        for (int i = 0; i < 5; i++) set.put(Modifier.additive("a" + i, "artefacts", "money", 0.5));
        assertEquals(2, eng.factor(set, "money", Activity.ANY, 0), EPS);
    }

    @Test
    void sameIdReplacesAndSourceRemoval() {
        ModifierSet set = new ModifierSet();
        set.put(Modifier.multiply("pet", "money", 2));
        set.put(Modifier.multiply("pet", "money", 4));
        set.put(Modifier.multiply("pet", "tokens", 4));
        assertEquals(2, set.size());
        assertEquals(4, engine().factor(set, "money", Activity.ANY, 0), EPS);
        assertEquals(2, set.removeSource("pet"));
        assertEquals(0, set.size());
    }

    @Test
    void brokenValuesFailSafe() {
        ModifierSet set = new ModifierSet();
        set.put(Modifier.multiply("nan", "money", Double.NaN));
        assertEquals(0, engine().factor(set, "money", Activity.ANY, 0), EPS);

        ModifierSet neg = new ModifierSet();
        neg.put(Modifier.multiply("neg", "money", -5));
        assertEquals(0, engine().factor(neg, "money", Activity.ANY, 0), EPS);

        ModifierSet huge = new ModifierSet();
        for (int i = 0; i < 5; i++) huge.put(Modifier.multiply("h" + i, "money", 1e100));
        double v = engine().factor(huge, "money", Activity.ANY, 0);
        assertTrue(Double.isFinite(v));
        assertEquals(ModifierEngine.MAX, v, 0);
    }

    @Test
    void providersMatchLegacyProduct() {
        // The legacy Multipliers class registers every Source as one MULTIPLICATIVE modifier. The engine must give
        // exactly the old product: PRODUCT of max(0, source).
        double[] legacy = {1.01, 3.5, 0.0 + 2, 17.25, 1};
        ModifierEngine<Object> eng = new ModifierEngine<>(c -> null);
        for (int i = 0; i < legacy.length; i++) {
            int idx = i;
            eng.register((ctx, stat, act, out) -> out.accept(Modifier.multiply("legacy" + idx, stat, legacy[idx])));
        }
        double expected = 1;
        for (double v : legacy) expected *= Math.max(0, v);
        assertEquals(expected, eng.factor(new Object(), "money", Activity.ANY, 0), 1e-9 * expected);
    }

    @Test
    void providerModifiersOnlyApplyToTheirStat() {
        Map<String, Double> perStat = new HashMap<>(Map.of("money", 2.0, "xp", 7.0));
        ModifierEngine<Object> eng = new ModifierEngine<>(c -> null);
        eng.register((ctx, stat, act, out) -> perStat.forEach((s, v) -> out.accept(Modifier.multiply("p", s, v))));
        assertEquals(2, eng.factor(new Object(), "money", Activity.ANY, 0), EPS);
        assertEquals(7, eng.factor(new Object(), "xp", Activity.ANY, 0), EPS);
    }

    /** Generator sales are priced without personal temporary bonuses (exploit audit: Lotus on a stockpile). */
    @Test
    void factorWithoutLeavesOutTheExcludedGroupsAndSources() {
        ModifierSet set = new ModifierSet();
        set.put(Modifier.additive("lotus", "lotus", "money", 1.0));          // a temporary group: x2
        set.put(Modifier.multiply("legacy:Potions", "money", 3));            // a temporary multiplicative source: x3
        set.put(Modifier.additive("runeA", "runes", "money", 0.5));          // permanent: x1.5
        var eng = engine();
        assertEquals(2 * 3 * 1.5, eng.factor(set, "money", Activity.ANY, 0), EPS);
        assertEquals(1.5, eng.factorWithout(set, "money", Activity.ANY, 0, java.util.Set.of("lotus", "legacy:Potions")), EPS);
        assertEquals(2 * 3 * 1.5, eng.factorWithout(set, "money", Activity.ANY, 0, java.util.Set.of()), EPS);
    }
}
