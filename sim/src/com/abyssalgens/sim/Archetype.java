package com.abyssalgens.sim;

import java.util.List;
import java.util.Map;

/**
 * A simulated player type. Hours are per day; the active session is one block starting at hour 0 of each day,
 * the AFK block follows it, the rest is offline (generators stop: offline-generation is false).
 *
 * @param activeRate  mining / farming actions per second while actively playing
 * @param payback     buy an upgrade only if it pays for itself (in prestige value) within this many seconds
 * @param fishShare   share of active time spent fishing (Pearls for pets / island upgrades)
 * @param efficiency  1 = optimal choices; below 1 = the player wastes this share of purchases on random picks
 * @param premium     owns the top rank (+10%), every gamepass (none boosts a currency), AFK pads maxed, extra pet + ring slots
 * @param perk        perk bonus % per reward (MONEY, TOKENS, PEARLS, SHARDS, ENCHANT_MULTI)
 * @param boosterUptime share of time a server-wide 2x-3x booster is running
 * @param luck        multiplies rare-event odds the simulation rolls (pets, rings, jackpots)
 * @param awayFrom    first day (0-based) of a break with no play at all (-1: none)
 * @param awayDays    length of that break in days
 * @param minimalSystems the player ignores the optional AscendingGens decisions: no "roll all" (auto-roll only), no
 *                    rune upgrades, no essence purchases, no star points, nothing set active
 * @param rankOnly    owns the top store rank (its multiplier and rank perks) and nothing else paid
 */
record Archetype(String id, String label, double activeHours, double afkHours, double activeRate, double payback,
                 double fishShare, double efficiency, boolean premium, Map<String, Double> perk,
                 double boosterUptime, double luck, int awayFrom, int awayDays, boolean minimalSystems,
                 boolean rankOnly) {

    Archetype(String id, String label, double activeHours, double afkHours, double activeRate, double payback,
              double fishShare, double efficiency, boolean premium, Map<String, Double> perk, double boosterUptime, double luck,
              int awayFrom, int awayDays, boolean minimalSystems) {
        this(id, label, activeHours, afkHours, activeRate, payback, fishShare, efficiency, premium, perk, boosterUptime, luck,
                awayFrom, awayDays, minimalSystems, false);
    }

    /** Owns the top store rank: every paying player, and the rank-only player. */
    boolean ranked() { return premium || rankOnly; }

    Archetype(String id, String label, double activeHours, double afkHours, double activeRate, double payback,
              double fishShare, double efficiency, boolean premium, Map<String, Double> perk, double boosterUptime, double luck) {
        this(id, label, activeHours, afkHours, activeRate, payback, fishShare, efficiency, premium, perk, boosterUptime, luck, -1, 0, false);
    }

    /** True on days the player doesn't play at all. */
    boolean away(int day) { return awayFrom >= 0 && day >= awayFrom && day < awayFrom + awayDays; }

    static final Map<String, Double> F2P_PERK = Map.of("MONEY", 54.0, "TOKENS", 54.0, "PEARLS", 36.0, "SHARDS", 43.0, "ENCHANT_MULTI", 21.0);
    static final Map<String, Double> PAID_PERK = Map.of("MONEY", 196.0, "TOKENS", 196.0, "PEARLS", 131.0, "SHARDS", 157.0, "ENCHANT_MULTI", 79.0);

    static List<Archetype> all() {
        return List.of(
                new Archetype("casual", "Casual (1.5h/day, F2P)", 1.5, 0, 6, 7200, 0.10, 0.75, false, F2P_PERK, 0.05, 1),
                new Archetype("regular", "Regular / active (4h + 4h AFK, F2P)", 4, 4, 8, 21600, 0.12, 0.9, false, F2P_PERK, 0.05, 1),
                new Archetype("competitive", "Competitive (8h + 10h AFK, F2P)", 8, 10, 10, 43200, 0.12, 1.0, false, F2P_PERK, 0.05, 1),
                new Archetype("optimized", "Highly optimized (12h + 11h AFK, F2P)", 12, 11, 12, 86400, 0.12, 1.0, false, F2P_PERK, 0.05, 1),
                new Archetype("passive", "Passive / AFK (0.5h + 16h AFK, F2P)", 0.5, 16, 6, 21600, 0.10, 0.9, false, F2P_PERK, 0.05, 1),
                new Archetype("ranked", "Regular with the top rank only", 4, 4, 8, 21600, 0.12, 0.9, false, F2P_PERK, 0.05, 1, -1, 0, false, true),
                new Archetype("premium", "Premium (regular hours, every paid boost)", 4, 4, 8, 21600, 0.12, 0.9, true, PAID_PERK, 0.15, 1),
                new Archetype("competitive_premium", "Competitive + every paid boost", 8, 10, 10, 43200, 0.12, 1.0, true, PAID_PERK, 0.15, 1),
                new Archetype("lucky", "Exceptionally lucky regular", 4, 4, 8, 21600, 0.12, 0.9, false, F2P_PERK, 0.05, 3),
                new Archetype("inefficient", "Inefficient regular (poor purchases)", 4, 4, 8, 1800, 0.25, 0.5, false, F2P_PERK, 0.05, 1),
                new Archetype("returning", "Regular who misses days 5-8", 4, 4, 8, 21600, 0.12, 0.9, false, F2P_PERK, 0.05, 1, 4, 4, false),
                new Archetype("unoptimized", "Regular who ignores the optional systems", 4, 4, 8, 21600, 0.12, 0.9, false, F2P_PERK, 0.05, 1, -1, 0, true));
    }
}
