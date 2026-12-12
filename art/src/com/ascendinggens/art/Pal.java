package com.ascendinggens.art;

import java.awt.Color;

/** The AscendingGens palette (docs/ART_DIRECTION.md). Keep every colour used in art here. */
public final class Pal {
    private Pal() {}

    // charcoal lacquer
    public static final Color CHARCOAL_DEEP = rgb(0x0A090C);
    public static final Color CHARCOAL = rgb(0x121015);
    public static final Color CHARCOAL_RAISED = rgb(0x1B1820);
    public static final Color CHARCOAL_EDGE = rgb(0x2A2530);

    // jade
    public static final Color JADE_LIGHT = rgb(0x9FEBC6);
    public static final Color JADE = rgb(0x3FCB8E);
    public static final Color JADE_MID = rgb(0x229B68);
    public static final Color JADE_DEEP = rgb(0x14714D);
    public static final Color JADE_DARK = rgb(0x0B3F2B);

    // gold
    public static final Color GOLD_LIGHT = rgb(0xFFE3A1);
    public static final Color GOLD = rgb(0xE2B655);
    public static final Color GOLD_MID = rgb(0xC4943A);
    public static final Color GOLD_DEEP = rgb(0x9C6F25);
    public static final Color GOLD_DARK = rgb(0x4A3311);

    // ivory
    public static final Color IVORY = rgb(0xF3EAD7);
    public static final Color IVORY_MUTED = rgb(0xB9AE98);

    // celestial purple
    public static final Color CELESTIAL_LIGHT = rgb(0xC9B6FF);
    public static final Color CELESTIAL = rgb(0x9B7BFF);
    public static final Color CELESTIAL_DEEP = rgb(0x4B2F9E);
    public static final Color CELESTIAL_NIGHT = rgb(0x1C1433);

    // rarity supports
    public static final Color RARE_AZURE = rgb(0x5AA9E6);
    public static final Color MYTHIC_CRIMSON = rgb(0xE0566A);
    public static final Color DIVINE = rgb(0xFFF3C4);

    public static Color rgb(int hex) { return new Color(hex); }

    public static Color alpha(Color c, double a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.round(Math.max(0, Math.min(1, a)) * 255));
    }

    public static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t),
                (int) Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }

    public static Color lighter(Color c, double t) { return mix(c, Color.WHITE, t); }

    public static Color darker(Color c, double t) { return mix(c, CHARCOAL_DEEP, t); }
}
