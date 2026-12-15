package com.ascendinggens.fx;

import java.util.Locale;

/** A viewer's animation setting. Cues declare the lowest quality they still play at. */
public enum Quality {
    MINIMAL(0.2),
    REDUCED(0.5),
    FULL(1.0);

    /** Scale for particle counts and other "how much" values. */
    public final double density;

    Quality(double density) {
        this.density = density;
    }

    /** True if a cue that needs {@code required} plays at this quality. */
    public boolean allows(Quality required) {
        return ordinal() >= required.ordinal();
    }

    public int scale(int count) {
        return count <= 0 ? 0 : Math.max(1, (int) Math.round(count * density));
    }

    /** The player-facing name: Minimal, Standard, Cinematic. */
    public String label() {
        return switch (this) {
            case MINIMAL -> "Minimal";
            case REDUCED -> "Standard";
            case FULL -> "Cinematic";
        };
    }

    public static Quality parse(String s, Quality fallback) {
        if (s == null) return fallback;
        String k = s.trim().toUpperCase(Locale.ROOT);
        if (k.equals("STANDARD")) return REDUCED;
        if (k.equals("CINEMATIC")) return FULL;
        try {
            return valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
