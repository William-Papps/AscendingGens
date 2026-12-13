package com.ascendinggens.store;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;

/**
 * The season Credit cap (owner decision 2026-12-13): fixed rewards (milestones, the Collection Log, and any Credits
 * prize an owner puts in a crate or kit) give at most {@code season-credits.cap} Credits per season (config.yml,
 * default 3,000). Credit Finder enchants, GG waves, webstore packs, /pay and refunds are not capped. The counter
 * belongs to {@code season-credits.season}: raising that number starts a new season's allowance.
 */
public final class SeasonCredits {

    private SeasonCredits() {}

    /** How many of {@code amount} Credits may still be given when {@code earned} were given this season (pure). */
    public static long allowed(long cap, long earned, long amount) {
        if (amount <= 0) return 0;
        if (cap <= 0) return amount;              // 0 or less = no cap
        return Math.max(0, Math.min(amount, cap - Math.max(0, earned)));
    }

    /** The current season: the season reset's counter (season-state.yml); config.yml season-credits.season before it exists. */
    public static int season(AbyssalGens plugin) {
        if (plugin.seasons() != null) return plugin.seasons().current();
        return plugin.getConfig().getInt("season-credits.season", 1);
    }

    public static long cap(AbyssalGens plugin) { return plugin.getConfig().getLong("season-credits.cap", 3000); }

    /** Credits this player got from fixed rewards this season. */
    public static long earned(AbyssalGens plugin, PlayerData data) { return data.seasonCredits(season(plugin)); }

    /** Gives up to {@code amount} Credits within this season's cap. Returns what was given. */
    public static long grant(AbyssalGens plugin, PlayerData data, long amount) {
        int season = season(plugin);
        long earned = data.seasonCredits(season);
        long give = allowed(cap(plugin), earned, amount);
        if (give > 0) {
            data.add(Currency.CREDITS, give);
            data.seasonCredits(season, earned + give);
        }
        return give;
    }

    /** "+150 Credits", or why fewer (or none) were given. */
    public static String line(long asked, long given) {
        if (given >= asked) return "<#FFD54F>+✦" + given + " Celestial Jade";
        if (given > 0) return "<#FFD54F>+✦" + given + " Celestial Jade <gray>(season Celestial Jade cap reached)";
        return "<gray>No Celestial Jade: you reached this season's Celestial Jade cap";
    }
}
