package com.ascendinggens.cultivation;

import java.util.List;

/**
 * Cultivation realms as a pure function of a player's Ascension count (the legacy "prestige" number). No extra
 * player data: the realm can never drift out of sync with progress, and re-tuning thresholds needs no migration.
 *
 * <p>Each realm has {@code layers} stages ("Qi Awakening, Layer 3"). Layer thresholds are spaced geometrically
 * between one realm's threshold and the next (each layer is the same relative step). The last realm continues
 * forever: layer after layer, each {@code finalLayerGrowth} times the one before.
 */
public final class RealmLadder {

    /** One major realm. {@code bonus} is its provisional reward bonus (+fraction, additive in the "realm" group). */
    public record Realm(String id, String name, String color, long threshold, int layers, double bonus,
                        List<String> unlocks, String blurb) {
        public Realm {
            if (layers < 1) layers = 1;
            unlocks = unlocks == null ? List.of() : List.copyOf(unlocks);
        }
    }

    /** Where a player stands. {@code layer} counts from 1. {@code nextAt} is the Ascension of the next layer. */
    public record Position(int realmIndex, Realm realm, int layer, long layerAt, long nextAt, boolean nextIsRealm) {
        public boolean finalRealm() { return nextAt < 0 || realm == null; }
    }

    private final List<Realm> realms;
    private final double finalLayerGrowth;

    public RealmLadder(List<Realm> realms, double finalLayerGrowth) {
        if (realms.isEmpty()) throw new IllegalArgumentException("no realms");
        for (int i = 1; i < realms.size(); i++) {
            if (realms.get(i).threshold() <= realms.get(i - 1).threshold()) {
                throw new IllegalArgumentException("realm thresholds must increase: " + realms.get(i).id());
            }
        }
        if (realms.get(0).threshold() != 0) throw new IllegalArgumentException("the first realm must start at 0");
        this.realms = List.copyOf(realms);
        this.finalLayerGrowth = Math.max(1.01, finalLayerGrowth);
    }

    public List<Realm> realms() { return realms; }

    public Realm realm(int index) { return realms.get(index); }

    public int realmIndex(long ascension) {
        int idx = 0;
        for (int i = 0; i < realms.size(); i++) if (ascension >= realms.get(i).threshold()) idx = i;
        return idx;
    }

    /** The Ascension at which {@code layer} (1-based) of realm {@code idx} starts. */
    public long layerStart(int idx, int layer) {
        Realm r = realms.get(idx);
        if (layer <= 1) return r.threshold();
        if (idx == realms.size() - 1) {
            // endless final realm: layer L starts at threshold x growth^(L-1)
            double v = r.threshold() * Math.pow(finalLayerGrowth, layer - 1);
            return v >= Long.MAX_VALUE / 2.0 ? Long.MAX_VALUE / 2 : Math.round(v);
        }
        long lo = r.threshold();
        long hi = realms.get(idx + 1).threshold();
        double f = (layer - 1) / (double) r.layers();
        double v = lo <= 0 ? hi * f : lo * Math.pow((double) hi / lo, f);
        long at = Math.round(v);
        // keep layers strictly increasing and inside the realm, even on tiny ranges
        long min = layerStart(idx, layer - 1) + 1;
        return Math.min(Math.max(at, min), hi - 1);
    }

    public Position position(long ascension) {
        int idx = realmIndex(ascension);
        Realm r = realms.get(idx);
        boolean last = idx == realms.size() - 1;
        int layer = 1;
        int maxLayer = last ? Integer.MAX_VALUE : r.layers();
        while (layer < maxLayer && layerStart(idx, layer + 1) <= ascension) layer++;
        long at = layerStart(idx, layer);
        long next;
        boolean nextIsRealm;
        if (!last && layer >= r.layers()) {
            next = realms.get(idx + 1).threshold();
            nextIsRealm = true;
        } else {
            next = layerStart(idx, layer + 1);
            nextIsRealm = false;
        }
        return new Position(idx, r, layer, at, next, nextIsRealm);
    }

    /** Sum of the bonuses of every realm reached (realm 0 included). */
    public double bonus(long ascension) {
        double b = 0;
        int idx = realmIndex(ascension);
        for (int i = 0; i <= idx; i++) b += realms.get(i).bonus();
        return b;
    }

    /** The first realm that unlocks a feature, or -1 if no realm lists it (then it is always available). */
    public int unlockRealm(String feature) {
        for (int i = 0; i < realms.size(); i++) if (realms.get(i).unlocks().contains(feature)) return i;
        return -1;
    }

    public boolean unlocked(String feature, long ascension) {
        int need = unlockRealm(feature);
        return need < 0 || realmIndex(ascension) >= need;
    }

    /** Roman numeral for layers (I..IX, then plain numbers). */
    public static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 1 && n <= 10 ? r[n] : String.valueOf(n);
    }
}
