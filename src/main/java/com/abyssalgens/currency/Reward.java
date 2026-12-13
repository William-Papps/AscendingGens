package com.abyssalgens.currency;

import java.util.Locale;

/** Anything an action can pay out: the four currencies plus player XP. */
public enum Reward {
    MONEY(Currency.MONEY),
    TOKENS(Currency.TOKENS),
    PEARLS(Currency.PEARLS),
    SHARDS(Currency.SHARDS),
    CREDITS(Currency.CREDITS),
    XP(null);

    private final Currency currency;

    Reward(Currency currency) {
        this.currency = currency;
    }

    /** The currency this pays, or null for XP. */
    public Currency currency() { return currency; }

    public String displayName() { return currency != null ? currency.displayName() : "Insight"; }
    public String symbol() { return currency != null ? currency.symbol() : "✚"; }
    public String tag() { return currency != null ? currency.tag() : "<#B388FF>"; }

    public static Reward parse(String key) {
        if (key == null) return null;
        String k = key.toUpperCase(Locale.ROOT);
        if (k.equals("RUBIES") || k.equals("RUBY")) return PEARLS;
        try {
            return valueOf(k);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
