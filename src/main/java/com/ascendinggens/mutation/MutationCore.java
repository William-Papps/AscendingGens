package com.ascendinggens.mutation;

import com.ascendinggens.profile.ProfileComponent;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;

/** Generator mutations: config, per-owner state and maths (pure, unit tested). */
public final class MutationCore {
    private MutationCore() {}

    /**
     * A mutation, from common to rarest. {@code multiplier}: drops of a mutated stack. {@code collectionBonus}: +value to
     * generator_value once discovered. {@code instability}: chance per production cycle to revert (Corrupted).
     */
    public record Mutation(String key, String name, String color, double weight, double multiplier, double collectionBonus,
                           double instability, int index) {}

    public record Config(double baseChance, double maxChance, double collectionCap, List<Mutation> mutations) {
        public Mutation get(String key) {
            for (Mutation m : mutations) if (m.key().equals(key)) return m;
            return null;
        }

        public static Config parse(ConfigurationSection y) {
            List<Mutation> list = new ArrayList<>();
            int i = 0;
            for (Map<?, ?> m : y.getMapList("mutations")) {
                list.add(new Mutation(String.valueOf(m.get("key")), String.valueOf(m.get("name")), String.valueOf(m.get("color")),
                        n(m, "weight", 1), n(m, "multiplier", 1.5), n(m, "collection-bonus", 0.01), n(m, "instability", 0), i++));
            }
            if (list.isEmpty()) throw new IllegalArgumentException("mutations.yml: no mutations");
            return new Config(y.getDouble("base-chance", 2e-6), y.getDouble("max-chance", 0.01), y.getDouble("collection-cap", 1.0), list);
        }

        private static double n(Map<?, ?> m, String k, double d) { return m.get(k) instanceof Number x ? x.doubleValue() : d; }
    }

    /** One island owner's mutations: stack key -> mutation key, mutations ever discovered, totals. */
    public static final class State {
        public final Map<String, String> stacks = new HashMap<>();
        public final Set<String> discovered = new LinkedHashSet<>();
        public final Map<String, Long> found = new HashMap<>();
        /** stack key -> generators in the stack when it mutated (later additions dilute the mutation) */
        public final Map<String, Long> amounts = new HashMap<>();
    }

    public static final ProfileComponent<State> COMPONENT = new ProfileComponent<>() {
        @Override public String key() { return "mutations"; }
        @Override public State fresh() { return new State(); }
        @Override public State read(ConfigurationSection in) {
            State s = new State();
            if (in == null) return s;
            ConfigurationSection st = in.getConfigurationSection("stacks");
            if (st != null) for (String k : st.getKeys(false)) s.stacks.put(k, st.getString(k));
            s.discovered.addAll(in.getStringList("discovered"));
            ConfigurationSection f = in.getConfigurationSection("found");
            if (f != null) for (String k : f.getKeys(false)) s.found.put(k, f.getLong(k));
            ConfigurationSection am = in.getConfigurationSection("amounts");
            if (am != null) for (String k : am.getKeys(false)) s.amounts.put(k, Math.max(1, am.getLong(k)));
            return s;
        }
        @Override public void write(State s, ConfigurationSection out) {
            s.stacks.forEach((k, v) -> out.set("stacks." + k, v));   // keys are GenStack.key() numbers
            out.set("discovered", new ArrayList<>(s.discovered));
            s.found.forEach((k, v) -> out.set("found." + k, v));
            s.amounts.forEach((k, v) -> out.set("amounts." + k, v));
        }
    };

    /** Chance that a stack of {@code amount} generators mutates during {@code cycles} production cycles. */
    public static double chance(Config c, long amount, int cycles) {
        return Math.min(c.maxChance(), c.baseChance() * Math.max(0, amount) * Math.max(0, cycles));
    }

    /**
     * Chance that THIS stack mutates in one step when the Domain holds {@code domainTotal} generators: the Domain
     * mutates with min(max-chance, base x total x cycles) and the mutation lands on a stack in proportion to its size.
     * Splitting generators into many small stacks therefore never raises the overall chance.
     */
    public static double stackChance(Config c, long amount, long domainTotal, int cycles) {
        long total = Math.max(Math.max(1, amount), domainTotal);
        return chance(c, total, cycles) * Math.max(0, amount) / (double) total;
    }

    public static Mutation pick(Config c, RandomGenerator rnd) {
        double total = 0;
        for (Mutation m : c.mutations()) total += Math.max(0, m.weight());
        double u = rnd.nextDouble() * total;
        for (Mutation m : c.mutations()) {
            u -= Math.max(0, m.weight());
            if (u < 0) return m;
        }
        return c.mutations().get(0);
    }

    /**
     * One production step for a stack: unstable mutations may revert, then the stack may mutate (a better mutation
     * replaces a worse one; a worse one only counts as a discovery). Returns the new mutation if one was rolled.
     */
    public static Mutation step(Config c, State s, String stackKey, long amount, int cycles, RandomGenerator rnd) {
        return step(c, s, stackKey, amount, amount, cycles, rnd);
    }

    /** One production step of a stack on a Domain of {@code domainTotal} generators (see {@link #stackChance}). */
    public static Mutation step(Config c, State s, String stackKey, long amount, long domainTotal, int cycles, RandomGenerator rnd) {
        Mutation current = c.get(s.stacks.get(stackKey));
        if (current != null && current.instability() > 0 && rnd.nextDouble() < Math.min(1, current.instability() * cycles)) {
            s.stacks.remove(stackKey);
            s.amounts.remove(stackKey);
            current = null;
        }
        if (rnd.nextDouble() >= stackChance(c, amount, domainTotal, cycles)) return null;
        Mutation m = pick(c, rnd);
        s.discovered.add(m.key());
        s.found.merge(m.key(), 1L, Long::sum);
        if (current == null || m.index() > current.index()) {
            s.stacks.put(stackKey, m.key());
            s.amounts.put(stackKey, Math.max(1, amount));
        }
        return m;
    }

    /**
     * Drops multiplier of a stack of {@code amount} generators: the full multiplier for the generators that were in
     * the stack when it mutated, x1 for any added since (1 + (m - 1) x mutated / amount).
     */
    public static double multiplier(Config c, State s, String stackKey, long amount) {
        Mutation m = c.get(s.stacks.get(stackKey));
        if (m == null) return 1;
        long mutated = s.amounts.getOrDefault(stackKey, Math.max(1, amount));
        double share = Math.min(1, mutated / (double) Math.max(1, amount));
        return 1 + (m.multiplier() - 1) * share;
    }

    /** Drops multiplier of a stack (1 if not mutated). */
    public static double multiplier(Config c, State s, String stackKey) {
        Mutation m = c.get(s.stacks.get(stackKey));
        return m == null ? 1 : m.multiplier();
    }

    /** Collection bonus to generator_value from every mutation discovered, capped. */
    public static double collectionBonus(Config c, State s) {
        double b = 0;
        for (String k : s.discovered) {
            Mutation m = c.get(k);
            if (m != null) b += m.collectionBonus();
        }
        return Math.min(c.collectionCap(), b);
    }

    /** Whole drops from a fractional amount, rounding the remainder at random (fair on average). */
    public static long fairRound(double v, RandomGenerator rnd) {
        long whole = (long) Math.floor(v);
        return whole + (rnd.nextDouble() < v - whole ? 1 : 0);
    }
}
