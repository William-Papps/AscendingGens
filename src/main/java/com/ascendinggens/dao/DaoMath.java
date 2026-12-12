package com.ascendinggens.dao;

/** Dao levelling maths (pure, tested). */
public final class DaoMath {
    private DaoMath() {}

    /** XP needed to go from {@code level} to level + 1. */
    public static double xpFor(DaoConfig c, int level) {
        return c.baseXp() * Math.pow(c.growth(), level);
    }

    /** Adds XP, levelling up as many times as it pays for (up to max). Returns levels gained. */
    public static int addXp(DaoConfig c, DaoState s, String dao, double amount) {
        if (amount <= 0 || !Double.isFinite(amount)) return 0;
        int lv = s.level(dao);
        if (lv >= c.maxLevel()) return 0;
        double xp = s.xp(dao) + amount;
        int gained = 0;
        while (lv < c.maxLevel() && xp >= xpFor(c, lv)) {
            xp -= xpFor(c, lv);
            lv++;
            gained++;
        }
        if (lv >= c.maxLevel()) xp = 0;
        s.level.put(dao, lv);
        s.xp.put(dao, xp);
        return gained;
    }

    /** The bonus this Dao gives (per-level x level). */
    public static double bonus(DaoConfig.Dao d, int level) {
        return d.perLevel() * Math.max(0, level);
    }

    /** Comprehension name for a level. */
    public static String tier(DaoConfig c, int level) {
        String name = c.tiers().isEmpty() ? "" : c.tiers().get(0).name();
        for (DaoConfig.Tier t : c.tiers()) if (level >= t.level()) name = t.name();
        return name;
    }

    public static double progress(DaoConfig c, DaoState s, String dao) {
        int lv = s.level(dao);
        return lv >= c.maxLevel() ? 1 : Math.min(1, s.xp(dao) / xpFor(c, lv));
    }
}
