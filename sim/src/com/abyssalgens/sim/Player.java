package com.abyssalgens.sim;

import java.util.HashMap;
import java.util.Map;

/** One simulated player's whole state. */
final class Player {
    final Archetype a;
    long prestige;
    double xp, money, tokens, pearls, shards, points;
    final int[] tool = new int[3];
    int ascends;
    final Map<String, Integer> ench = new HashMap<>();
    final Map<String, Integer> enchPrestige = new HashMap<>();
    long[] gens;
    int ocLevel;
    /** pets: "egg:pet:forge" -> count (fractional once hatching is done in bulk). */
    final Map<String, Double> pets = new HashMap<>();
    int petPower;
    double petMultiCache = 1;
    int armor;
    /** rings: per reward, the rolls that would be fused into its slot (best first). */
    final Map<String, double[]> rings = new HashMap<>();
    final Map<String, Integer> ringSlots = new HashMap<>();
    final int[] pshop;
    final int[] island = new int[4]; // money, tokens, pearls, speed
    int afkLevel;
    double keysPerHourCommon; // updated by the model
    // jackpot pity counters are folded into the expected rate

    // stats
    final double[] earned = new double[5];     // by reward
    final double[] earnedBy = new double[6];   // mining, farming, fishing, gens, afk, other
    long purchases;
    double lastUpgradeAt;
    double gapSum; long gapCount; double gapMax;
    final Map<String, Double> firstMax = new HashMap<>();

    /** Permanent store perks owned (rank, pet / ring slots, AFK pads): from the archetype or carried between seasons. */
    final Owned owned;
    /** Season counters for the multi-season model: milestone stats and Jade found by Credit Finder enchants. */
    double blocksMined, cropsHarvested, fishCaught, jadeFound;

    Player(Archetype a, Cfg c) { this(a, c, Owned.of(a, c)); }

    Player(Archetype a, Cfg c, Owned owned) {
        this.a = a;
        this.owned = owned;
        this.gens = new long[c.gens.size()];
        this.pshop = new int[c.pshop.size()];
        this.money = 25000;
        afkLevel = owned.afkLevel;
    }

    /** AscendingGens Phase 2-4 systems (null when off). */
    Ascension asc;

    int lvl(String id) { return ench.getOrDefault(id, 0); }
}
