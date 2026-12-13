package com.abyssalgens.currency;

import java.util.Locale;

/** Server currencies. Money comes from generators, Tokens from mining/farming, Pearls from fishing, Shards from mining (25A). */
public enum Currency {
    MONEY("Spirit Stones", "balance", "◆", "#3DDC84", true),
    TOKENS("Qi", "tokens", "⛃", "#4FC3F7", true),
    PEARLS("Spirit Pearls", "pearls", "◉", "#C77DFF", true),
    SHARDS("Soul Shards", "shards", "❖", "#FF5C8A", true),
    CREDITS("Celestial Jade", "credits", "✦", "#FFD54F", false);

    private final String displayName;
    private final String command;
    private final String symbol;
    private final String color;
    private final boolean payable;

    Currency(String displayName, String command, String symbol, String color, boolean payable) {
        this.displayName = displayName;
        this.command = command;
        this.symbol = symbol;
        this.color = color;
        this.payable = payable;
    }

    /** Key used in config.yml and player data files, e.g. "money". */
    public String key() { return name().toLowerCase(Locale.ROOT); }
    public String displayName() { return displayName; }
    /** Main command name registered in plugin.yml. */
    public String command() { return command; }
    public String symbol() { return symbol; }
    /** Hex colour as a MiniMessage tag, e.g. "<#3DDC84>". */
    public String tag() { return "<" + color + ">"; }
    public String hex() { return color; }
    /** Whether players may /pay this currency to each other. */
    public boolean payable() { return payable; }

    /** Old data and configs still say "rubies". */
    public String legacyKey() { return this == PEARLS ? "rubies" : null; }
}
