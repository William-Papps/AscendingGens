package com.abyssalgens.economy;

/**
 * Economy overhaul: expected Pearl multiplier of one catch for a given luck (the same weighting as
 * {@code FishRarity.roll}: Rare and up x (1 + luck), Uncommon x (1 + luck / 2), Common takes the rest, min 10).
 */
public final class FishMath {

    private FishMath() {}

    /** chances[0] is Common (ignored, it takes what is left), pearls[i] the Pearl multi of rarity i. */
    public static double expectedPearls(double[] chances, double[] pearls, double luck) {
        double rest = 0, paid = 0;
        for (int i = 1; i < chances.length; i++) {
            double w = chances[i] * (i == 1 ? 1 + luck / 2 : 1 + luck);
            rest += w;
            paid += w * pearls[i];
        }
        double common = Math.max(10, 100 - rest);
        return (common * pearls[0] + paid) / (common + rest);
    }
}
