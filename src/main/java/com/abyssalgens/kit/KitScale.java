package com.abyssalgens.kit;

/**
 * How many crate keys each rank kit gets when kits.yml is first written. The curve for 9 ranks is
 * 1, 2, 3, 5, 10, 20, 30, 40, 50. With another number of ranks the lowest still gets 1 and the top two still get
 * 40 and 50; the ranks in between are read off the same curve at evenly spaced points.
 * The top rank also gets 2 Monthly Crates, the rank below it 1.
 */
public final class KitScale {

    /** Keys for 9 ranks, lowest first. */
    public static final int[] CURVE = {1, 2, 3, 5, 10, 20, 30, 40, 50};

    private KitScale() { }

    /** Keys per rank for this many ranks, lowest rank first. */
    public static int[] keys(int ranks) {
        if (ranks <= 0) return new int[0];
        int last = CURVE.length - 1;
        int[] out = new int[ranks];
        for (int i = 0; i < ranks; i++) {
            double pos = ranks == 1 ? last : (double) i * last / (ranks - 1);
            int lo = (int) Math.floor(pos);
            int hi = Math.min(last, lo + 1);
            out[i] = (int) Math.round(CURVE[lo] + (CURVE[hi] - CURVE[lo]) * (pos - lo));
        }
        out[0] = 1;                                  // the 1-key minimum (the top two win with 2 ranks or fewer)
        if (ranks >= 2) out[ranks - 2] = CURVE[last - 1];
        out[ranks - 1] = CURVE[last];
        // in between: always more than the rank below and fewer than the second-highest
        for (int i = 1; i < ranks - 2; i++) out[i] = Math.min(CURVE[last - 1] - 1, Math.max(out[i], out[i - 1] + 1));
        return out;
    }

    /** Monthly Crates for the rank at this index (0 = lowest). */
    public static int monthly(int index, int ranks) {
        if (index == ranks - 1) return 2;
        if (index == ranks - 2) return 1;
        return 0;
    }
}
