package com.ascendinggens.realm;

import java.util.ArrayList;
import java.util.List;

/**
 * The cultivation ladder on top of prestige: which realm and stage a prestige is, where the next stage starts and how
 * far along the player is. Pure maths, no Bukkit, unit tested (RealmLadderTest).
 *
 * <p>Stage thresholds inside a realm are spaced geometrically between the realm's start and the next realm's start
 * (prestige grows roughly exponentially over a season, so equal ratios feel like equal steps). The last realm can be
 * endless: rank N+1 starts at {@code endlessStep} times rank N's prestige.
 *
 * <p>All numbers come from realms.yml and are provisional (docs/FEATURE_ROADMAP.md: no locked economy).
 */
public final class RealmLadder {

    /** Where a prestige sits on the ladder. */
    public record Position(int realmIndex, Realm realm, int stageIndex, String stageName, long stageStart,
                           long nextStageAt, String nextName, double progress) {
        /** true when there is nothing higher to reach (never for an endless last realm) */
        public boolean atTop() { return nextStageAt < 0; }

        /** "Qi Awakening · Late" */
        public String label() { return realm.name() + " · " + stageName; }

        /** "Qi Awakening III": stage as a roman numeral, for tight spaces */
        public String shortLabel() { return realm.shortName() + " " + roman(stageIndex + 1); }
    }

    /** What changed between two prestiges. */
    public enum Change { NONE, STAGE, REALM }

    private final List<Realm> realms;
    private final double endlessStep;

    public RealmLadder(List<Realm> realms, double endlessStep) {
        if (realms == null || realms.isEmpty()) throw new IllegalArgumentException("no realms");
        if (realms.get(0).prestige() != 0) throw new IllegalArgumentException("the first realm must start at prestige 0");
        java.util.Set<String> keys = new java.util.HashSet<>();
        for (int i = 0; i < realms.size(); i++) {
            Realm r = realms.get(i);
            if (!keys.add(r.key())) throw new IllegalArgumentException("duplicate realm key " + r.key());
            if (i > 0 && r.prestige() <= realms.get(i - 1).prestige()) {
                throw new IllegalArgumentException(r.key() + " must start above " + realms.get(i - 1).key());
            }
            if (r.endless() && i < realms.size() - 1) throw new IllegalArgumentException(r.key() + ": only the last realm can be endless");
            if (i < realms.size() - 1) {
                long room = realms.get(i + 1).prestige() - r.prestige();
                if (room < r.stages().size()) throw new IllegalArgumentException(r.key() + ": too many stages for its prestige range");
            }
        }
        this.realms = List.copyOf(realms);
        this.endlessStep = Math.max(1.01, endlessStep);
    }

    public List<Realm> realms() { return realms; }

    public int size() { return realms.size(); }

    public Realm realm(int index) { return realms.get(index); }

    /** Index of the first realm that unlocks a feature, or -1 if none does (then it is always available). */
    public int unlockIndex(String feature) {
        for (int i = 0; i < realms.size(); i++) if (realms.get(i).features().contains(feature)) return i;
        return -1;
    }

    public int indexOf(String key) {
        for (int i = 0; i < realms.size(); i++) if (realms.get(i).key().equals(key)) return i;
        return -1;
    }

    /** The prestige each stage of a (non-endless) realm starts at: strictly increasing, all below the next realm. */
    public long[] stageStarts(int realmIndex) {
        Realm r = realms.get(realmIndex);
        if (r.endless()) throw new IllegalArgumentException(r.key() + " is endless");
        int n = r.stages().size();
        long[] out = new long[n];
        out[0] = r.prestige();
        boolean last = realmIndex + 1 >= realms.size();
        long end = last ? Long.MAX_VALUE : realms.get(realmIndex + 1).prestige();
        double base = Math.max(1, r.prestige());
        double ratio = last ? 10 : end / base;
        for (int k = 1; k < n; k++) {
            long t = Math.round(base * Math.pow(ratio, k / (double) n));
            t = Math.max(t, out[k - 1] + 1);                 // strictly increasing even for tiny realms
            if (!last) t = Math.min(t, end - (n - k));       // and leave room for the later stages
            out[k] = t;
        }
        return out;
    }

    /** The prestige endless rank {@code rank} (1-based) of the last realm starts at. */
    public long endlessStart(int realmIndex, int rank) {
        Realm r = realms.get(realmIndex);
        double v = Math.max(1, r.prestige()) * Math.pow(endlessStep, rank - 1);
        return v >= 9.0E18 ? Long.MAX_VALUE : Math.round(v);
    }

    public Position at(long prestige) {
        long p = Math.max(0, prestige);
        int ri = 0;
        for (int i = 0; i < realms.size(); i++) if (p >= realms.get(i).prestige()) ri = i;
        Realm r = realms.get(ri);
        if (r.endless()) {
            int rank = 1;
            while (rank < 100_000 && endlessStart(ri, rank + 1) <= p) rank++;
            long start = endlessStart(ri, rank), next = endlessStart(ri, rank + 1);
            return new Position(ri, r, rank - 1, "Rank " + roman(rank), start, next,
                    r.name() + " · Rank " + roman(rank + 1), fraction(p, start, next));
        }
        long[] starts = stageStarts(ri);
        int si = 0;
        for (int k = 0; k < starts.length; k++) if (p >= starts[k]) si = k;
        long start = starts[si], next;
        String nextName;
        if (si + 1 < starts.length) {
            next = starts[si + 1];
            nextName = r.name() + " · " + r.stages().get(si + 1);
        } else if (ri + 1 < realms.size()) {
            Realm nr = realms.get(ri + 1);
            next = nr.prestige();
            nextName = nr.name() + " · " + (nr.endless() ? "Rank I" : nr.stages().get(0));
        } else {
            next = -1;
            nextName = null;
        }
        return new Position(ri, r, si, r.stages().get(si), start, next, nextName, next < 0 ? 1 : fraction(p, start, next));
    }

    public Change change(long before, long after) {
        Position a = at(before), b = at(after);
        if (b.realmIndex() > a.realmIndex()) return Change.REALM;
        if (b.realmIndex() == a.realmIndex() && b.stageIndex() > a.stageIndex()) return Change.STAGE;
        return Change.NONE;
    }

    /** Every realm entered between two prestiges, lowest first (a bulk prestige can skip several). */
    public List<Realm> realmsEntered(long before, long after) {
        List<Realm> out = new ArrayList<>();
        int a = at(before).realmIndex(), b = at(after).realmIndex();
        for (int i = a + 1; i <= b; i++) out.add(realms.get(i));
        return out;
    }

    /** Progress between two thresholds on a log scale (costs grow fast, a linear bar would sit near 0). */
    static double fraction(long p, long start, long next) {
        if (next <= start) return 1;
        if (start == 0) return Math.max(0, Math.min(1, Math.log1p(p) / Math.log1p(next)));
        double lo = Math.log(start), hi = Math.log(next), v = Math.log(Math.max(1, p));
        return Math.max(0, Math.min(1, (v - lo) / Math.max(1e-9, hi - lo)));
    }

    public static String roman(int n) {
        if (n <= 0 || n >= 4000) return String.valueOf(n);
        int[] v = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] s = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < v.length; i++) while (n >= v[i]) { out.append(s[i]); n -= v[i]; }
        return out.toString();
    }
}
