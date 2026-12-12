package com.abyssalgens.ring;

/**
 * 25B: one kind of ring: its type, the zone it came from (1-18) and its stars (from the Ring Forge).
 * 26C: a ring stores its boost itself, in tenths of a % (2250 = +225%): a found ring rolls it inside its zone's
 * range, and a forged ring is the rings put in added together.
 * Rings saved before 26C have no stored boost (tenths < 0); Rings.migrate gives them one:
 *   25B keys "money_3_0"     -> tenths = OLD_25B
 *   26B keys "money_3_0_57"  -> tenths = -(roll + 1)
 */
public record Ring(RingType type, int zone, int stars, int tenths) {

    static final int OLD_25B = Integer.MIN_VALUE;

    public boolean legacy() { return tenths < 0; }

    /** The boost in % (+225.5). */
    public double percent() { return Math.max(0, tenths) / 10.0; }

    /** How it is stored: "money_3_1_v2250" (no ':' or '.', so it is a safe yml key). */
    public String key() {
        return type.id + "_" + zone + "_" + stars + "_v" + tenths;
    }

    /** Reads a key back, or null if it isn't one. */
    public static Ring parse(String key) {
        if (key == null) return null;
        String[] p = key.split("_");
        if (p.length != 3 && p.length != 4) return null;
        RingType type = RingType.parse(p[0]);
        if (type == null) return null;
        try {
            int zone = Integer.parseInt(p[1]);
            int stars = Integer.parseInt(p[2]);
            if (zone < 1 || stars < 0) return null;
            int tenths;
            if (p.length == 3) tenths = OLD_25B;
            else if (p[3].startsWith("v")) tenths = Math.max(0, Integer.parseInt(p[3].substring(1)));
            else tenths = -(Math.max(0, Math.min(100, Integer.parseInt(p[3]))) + 1);
            return new Ring(type, zone, stars, tenths);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** "★★☆☆☆" */
    public String starLine(int max) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < max; i++) sb.append(i < stars ? "★" : "☆");
        return sb.toString();
    }
}
