package com.ascendinggens.brand;

/**
 * The AscendingGens identity in one place: name, tagline and palette (jade green, gold, ivory, celestial purple).
 * New AscendingGens code takes its colours from here (MiniMessage hex tags) so the look stays consistent.
 *
 * Mapping used when the inherited ocean theme was recoloured: #00E5FF -> {@link #JADE_BRIGHT}, #00F5FF ->
 * {@link #JADE_LIGHT}, #00B4FF -> {@link #JADE}, #0066FF -> {@link #GOLD}, #0047FF -> {@link #JADE_DEEP}.
 * Currency colours (Money green, Tokens blue, Pearls violet, Shards pink, Credits gold) are unchanged.
 */
public final class Brand {

    public static final String NAME = "AscendingGens";
    public static final String LOGO = "ASCENDING GENS";
    public static final String TAGLINE = "From Mortal to Divine";

    // ------------------------------------------------------------------ palette
    public static final String JADE_LIGHT = "#7DF0C4";
    public static final String JADE_BRIGHT = "#5EE6B0";
    public static final String JADE = "#2FBF8A";
    public static final String JADE_DEEP = "#1E9A68";
    public static final String GOLD = "#F2C14E";
    public static final String GOLD_LIGHT = "#FFE7A0";
    public static final String GOLD_DEEP = "#C8962A";
    public static final String IVORY = "#F4EBD9";
    public static final String CELESTIAL = "#A57BFF";
    public static final String CELESTIAL_DEEP = "#5B34B8";
    /** muted text on dark menus */
    public static final String MIST = "#A79FB8";

    // ------------------------------------------------------------------ MiniMessage helpers
    /** the standard brand gradient: light jade into gold */
    public static String title(String text) {
        return "<gradient:" + JADE_LIGHT + ":" + GOLD + "><bold>" + text + "</bold></gradient>";
    }

    /** a celestial gradient for rare / divine moments: gold into celestial purple */
    public static String divine(String text) {
        return "<gradient:" + GOLD + ":" + CELESTIAL + "><bold>" + text + "</bold></gradient>";
    }

    public static String tag(String hex) { return "<" + hex + ">"; }

    private Brand() {}
}
