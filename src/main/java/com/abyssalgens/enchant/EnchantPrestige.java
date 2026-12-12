package com.abyssalgens.enchant;

import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;

/**
 * Phase 12C: Enchant Prestige. A Token, Pearl or XP enchant (a boost or a bonus proc) at max level can be
 * prestiged up to 5 times. Each prestige sets it back to level 0 and makes it +25% stronger for good
 * (P5 = +125%). Prestige N costs 4^N times what the enchant costs to max from 0 (4x, 16x, 64x, 256x, 1024x),
 * so bigger enchants cost more to prestige. Paid in Tokens.
 */
public final class EnchantPrestige {

    public static final int MAX = 5;
    public static final double PER_PRESTIGE = 0.25;
    public static final double COST_BASE = 4;

    private EnchantPrestige() {}

    /** Token / Pearl / XP boost or bonus-proc enchants can be prestiged. */
    public static boolean eligible(Enchant e) {
        // Economy overhaul: every enchant that pays or multiplies something can be prestiged (+25% power per star).
        // Not Credit finders, Key Finders, Lure, Luck, Momentum or Echo (their strength is a chance or a speed).
        if (e.flat() || e.reward() == Reward.CREDITS) return false;
        return switch (e.kind()) {
            case BOOST, PROC_BONUS, EXPLOSION, LAYER, CHAIN, JACKPOT, OVERCHARGE, CHARGE, DISCOVERY, AMPLIFY, MULTI_CATCH -> true;
            default -> false;
        };
    }

    /** How much stronger the enchant is at this prestige (1.0 = normal, 2.25 at P5). */
    public static double factor(int prestige) {
        return 1 + PER_PRESTIGE * Math.max(0, Math.min(MAX, prestige));
    }

    public static double factor(PlayerData data, Enchant e) {
        return eligible(e) ? factor(data.enchantPrestige(e.id())) : 1;
    }

    /** Tokens to max the enchant from level 0 (no discount). */
    public static double fullLevelCost(Enchant e) {
        return e.priceFor(0, e.max(), 0);
    }

    /** Tokens for the prestige that takes it from `current` to `current + 1`. */
    public static double cost(Enchant e, int current) {
        return fullLevelCost(e) * Math.pow(COST_BASE, current + 1);
    }

    /** Tokens for every prestige still left (from `current` to P5), prestige costs only. */
    public static double costToFull(Enchant e, int current) {
        double sum = 0;
        for (int p = current; p < MAX; p++) sum += cost(e, p);
        return sum;
    }

    public static String stars(int prestige) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= MAX; i++) sb.append(i <= prestige ? "<#FFD54F>★" : "<dark_gray>☆");
        return sb.toString();
    }
}
