package com.ascendinggens.hud;

import com.abyssalgens.currency.Reward;

import java.util.Arrays;
import java.util.Map;

/** What one player earned of every reward in the last 60 seconds, kept in one bucket per second. */
public final class EarnRates {

    static final int WINDOW = 60;

    private final double[][] amounts = new double[WINDOW][Reward.values().length];
    private final long[] seconds = new long[WINDOW];

    public EarnRates() {
        Arrays.fill(seconds, Long.MIN_VALUE / 2);
    }

    /** Adds what one action paid. {@code second} is the clock in whole seconds. */
    public void add(long second, Map<Reward, Double> gained) {
        int slot = (int) Math.floorMod(second, (long) WINDOW);
        if (seconds[slot] != second) {
            Arrays.fill(amounts[slot], 0);
            seconds[slot] = second;
        }
        for (Map.Entry<Reward, Double> e : gained.entrySet()) amounts[slot][e.getKey().ordinal()] += e.getValue();
    }

    /** Everything of this reward earned in the 60 seconds up to and including {@code second}. */
    public double perMinute(Reward reward, long second) {
        double sum = 0;
        for (int i = 0; i < WINDOW; i++) {
            long age = second - seconds[i];
            if (age >= 0 && age < WINDOW) sum += amounts[i][reward.ordinal()];
        }
        return sum;
    }
}
