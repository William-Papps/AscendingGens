package com.abyssalgens.island;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.economy.GenEconomy;
import com.abyssalgens.gameplay.Multipliers;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Economy overhaul: Generator Overclock (generators.yml overclock). A Money sink that multiplies every generator's
 * Money, so generator progression keeps going once your slots hold the best tier you have unlocked - without
 * placing more blocks or adding a currency. Level L = multiplier-per-level ^ L. The level cap grows by
 * levels-per-decade for every x10 prestige, so it lasts the whole season. Shows as "Overclock" in /multi.
 */
public final class GenOverclock {

    private final AbyssalGens plugin;
    private boolean enabled;
    private long unlock;
    private double perDecade, perLevel, baseCost, growth;
    private int maxLevel;

    public GenOverclock(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    public void load(ConfigurationSection s) {
        enabled = s != null && s.getBoolean("enabled", false);
        if (s == null) return;
        unlock = Math.max(0, s.getLong("unlock-prestige", 250));
        perDecade = Math.max(0, s.getDouble("levels-per-decade", 25));
        maxLevel = Math.max(0, s.getInt("max-level", 150));
        perLevel = Math.max(1, s.getDouble("multiplier-per-level", 1.08));
        baseCost = Math.max(0, s.getDouble("base-cost", 1e7));
        growth = Math.max(1.0001, s.getDouble("cost-growth", 1.12));
    }

    public boolean enabled() { return enabled; }
    public long unlockPrestige() { return unlock; }
    public double perLevel() { return perLevel; }
    public int maxLevel() { return maxLevel; }

    /** The highest level this player's prestige allows right now. */
    public int cap(PlayerData data) {
        return enabled ? GenEconomy.overclockCap(data.prestige(), unlock, perDecade, maxLevel) : 0;
    }

    /** Prestige needed for the next cap increase (or -1 when maxed). */
    public long nextCapPrestige(PlayerData data) {
        int cap = cap(data);
        if (cap >= maxLevel || perDecade <= 0) return -1;
        // smallest p with 1 + floor(perDecade * log10(p / unlock)) > cap
        double decades = cap / perDecade;
        return (long) Math.ceil(Math.max(1, unlock) * Math.pow(10, decades));
    }

    /** Generator Money multiplier of this player. */
    public double multi(PlayerData data) {
        return enabled ? GenEconomy.overclockMulti(perLevel, data.genOverclock()) : 1;
    }

    public double cost(int level, int count) {
        return GenEconomy.overclockCost(baseCost, growth, level, count);
    }

    /** How many levels the player could buy right now (Money and cap). */
    public int affordable(PlayerData data, int wanted) {
        int room = Math.min(wanted, cap(data) - data.genOverclock());
        if (room <= 0) return 0;
        return GenEconomy.overclockAffordable(baseCost, growth, data.genOverclock(), data.get(Currency.MONEY), room);
    }

    /** Buys up to `wanted` levels (Integer.MAX_VALUE = max). Returns how many were bought. Atomic. */
    public int buy(PlayerData data, int wanted) {
        int n = affordable(data, wanted);
        if (n <= 0) return 0;
        double price = cost(data.genOverclock(), n);
        if (!data.take(Currency.MONEY, price)) return 0;
        data.genOverclock(data.genOverclock() + n);
        plugin.multipliers().invalidate(data);
        return n;
    }

    /** The /multi source: generator Money only comes from generators, so it boosts Money. */
    public Multipliers.Source source() {
        return new Multipliers.Source() {
            @Override public String name() { return "Overclock"; }
            @Override public double get(PlayerData data, Reward reward) {
                return reward == Reward.MONEY ? multi(data) : 1;
            }
        };
    }
}
