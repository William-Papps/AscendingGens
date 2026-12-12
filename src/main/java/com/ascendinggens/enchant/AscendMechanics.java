package com.ascendinggens.enchant;

import java.util.HashMap;
import java.util.Map;

/**
 * State machines of the AscendingGens enchant mechanics (pure, unit tested; RewardEngine glues them in and records
 * what they pay as proc hits, so every multiplier, message, technique animation and cap applies as for any proc).
 * All of them pay in "units" (blocks / crops / fish), never in currency directly, and every one is bounded.
 */
public final class AscendMechanics {
    private AscendMechanics() {}

    /** One player's mechanic state (memory only: these effects last seconds to minutes). */
    public static final class State {
        // HUNT
        final Map<String, Integer> wolves = new HashMap<>();
        final Map<String, Integer> huntLeft = new HashMap<>();
        // FORMATION
        final Map<String, Integer> swords = new HashMap<>();
        final Map<String, Long> swordAt = new HashMap<>();
        // DEVOUR
        final Map<String, Integer> devourLeft = new HashMap<>();
        final Map<String, Double> devourBank = new HashMap<>();
        final Map<String, Long> devourUntil = new HashMap<>();
        // STORM
        final Map<String, Long> stormAt = new HashMap<>();
        long lastAction;
        // PULSE: enchant id -> next allowed time; CHARM: catches left and the rarity floor; PATIENCE: last catch
        public final Map<String, Long> pulseAt = new HashMap<>();
        public int charmLeft;
        public String charmFloor;
        public long lastCatch;
        // DUALITY: last proc family: 1 destruction, 2 creation
        int lastFamily;
        // STEP
        double lastX = Double.NaN, lastZ = Double.NaN;
        String lastWorld;
        // BLOSSOM
        final Map<String, Integer> blossomLeft = new HashMap<>();
        final Map<String, Double> blossomGrown = new HashMap<>();
        final Map<String, Integer> blossomStage = new HashMap<>();
        // RHYTHM
        final Map<String, Integer> beat = new HashMap<>();
        // REBIRTH: effect id -> already reborn this cycle
        final Map<String, Boolean> reborn = new HashMap<>();

        public int wolves(String id) { return huntLeft.getOrDefault(id, 0) > 0 ? wolves.getOrDefault(id, 0) : 0; }
        public int swords(String id) { return swords.getOrDefault(id, 0); }
        public boolean devouring(String id) { return devourLeft.getOrDefault(id, 0) > 0; }
        public int blossomLeft(String id) { return blossomLeft.getOrDefault(id, 0); }
    }

    // ------------------------------------------------------------------ HUNT (Spirit Wolves)

    /** A proc adds one wolf (up to {@code maxWolves}) and resets the hunt to {@code actions} actions. */
    public static void huntProc(State s, String id, int maxWolves, int actions) {
        s.wolves.put(id, Math.min(Math.max(1, maxWolves), s.wolves(id) + 1));
        s.huntLeft.put(id, Math.max(1, actions));
    }

    /** Units the pack pays this action (wolves x power); the hunt ends after its actions. */
    public static double hunt(State s, String id, double power) {
        int left = s.huntLeft.getOrDefault(id, 0);
        if (left <= 0) return 0;
        double units = s.wolves.getOrDefault(id, 0) * power;
        s.huntLeft.put(id, left - 1);
        if (left - 1 <= 0) s.wolves.remove(id);
        return units;
    }

    // ------------------------------------------------------------------ FORMATION (Thousand Sword Formation)

    /**
     * Every active action adds a sword; idling longer than {@code idleMs} scatters them. At {@code threshold} swords the
     * formation fires: pays power x threshold units and resets. Returns the units (0 if it didn't fire).
     */
    public static double formation(State s, String id, long now, int threshold, long idleMs, double power) {
        Long at = s.swordAt.get(id);
        int n = (at != null && now - at <= idleMs) ? s.swords(id) : 0;
        n++;
        s.swordAt.put(id, now);
        if (n >= Math.max(2, threshold)) {
            s.swords.put(id, 0);
            return power * threshold;
        }
        s.swords.put(id, n);
        return 0;
    }

    // ------------------------------------------------------------------ DEVOUR (Void Devourer)

    /** A proc opens the void for {@code actions} actions (no effect if already open). */
    public static boolean devourProc(State s, String id, int actions, long now, long timeoutMs) {
        if (s.devouring(id)) return false;
        s.devourLeft.put(id, Math.max(1, actions));
        s.devourBank.put(id, 0.0);
        s.devourUntil.put(id, now + timeoutMs);
        return true;
    }

    /**
     * While open, swallows {@code fraction} of this action's units; on the last action (or after the timeout) releases
     * the bank x power (x1 after a timeout, so idling never loses anything). Returns {unit change, released}.
     */
    public static double[] devour(State s, String id, double units, double fraction, double power, long now) {
        int left = s.devourLeft.getOrDefault(id, 0);
        if (left <= 0) return new double[]{0, 0};
        double bank = s.devourBank.getOrDefault(id, 0.0);
        if (now > s.devourUntil.getOrDefault(id, Long.MAX_VALUE)) {
            s.devourLeft.remove(id);
            s.devourBank.remove(id);
            return new double[]{bank, bank};
        }
        double take = Math.max(0, Math.min(1, fraction)) * Math.max(0, units);
        bank += take;
        left--;
        if (left <= 0) {
            s.devourLeft.remove(id);
            s.devourBank.remove(id);
            double released = bank * power;
            return new double[]{released - take, released};
        }
        s.devourLeft.put(id, left);
        s.devourBank.put(id, bank);
        return new double[]{-take, 0};
    }

    // ------------------------------------------------------------------ STORM (Heavenly Tribulation)

    /**
     * Time-driven: while the player keeps acting (gaps under {@code activeMs}), a strike lands every {@code intervalMs};
     * strikes since the last action are paid now (at most {@code maxStrikes}). Returns strikes.
     */
    public static int storm(State s, String id, long now, long intervalMs, long activeMs, int maxStrikes) {
        long last = s.lastAction;
        Long since = s.stormAt.get(id);
        if (since == null || last == 0 || now - last > activeMs) {
            s.stormAt.put(id, now);                // (re)starts counting from now
            return 0;
        }
        int strikes = (int) Math.min(maxStrikes, (now - since) / Math.max(1, intervalMs));
        if (strikes > 0) s.stormAt.put(id, since + strikes * intervalMs);
        return strikes;
    }

    /** Call once per action, after every mechanic ran. */
    public static void endAction(State s, long now) { s.lastAction = now; }

    // ------------------------------------------------------------------ DUALITY (Creation and Destruction)

    /**
     * Alternation: a destruction proc right after a creation proc (or the other way round) is empowered. Returns the
     * multiplier for this action's proc units (1 + bonus when it alternated, else 1). Mixed actions count as both.
     */
    public static double duality(State s, boolean destruction, boolean creation, double bonus) {
        int now = destruction && creation ? 3 : destruction ? 1 : creation ? 2 : 0;
        if (now == 0) return 1;
        boolean alternated = (s.lastFamily == 1 && (now & 2) != 0) || (s.lastFamily == 2 && (now & 1) != 0);
        s.lastFamily = now == 3 ? 3 - (s.lastFamily == 1 ? 1 : 2) : now;
        return alternated ? 1 + Math.max(0, bonus) : 1;
    }

    // ------------------------------------------------------------------ STEP (Phantom Step)

    /**
     * Horizontal distance moved since the last action, capped at {@code cap}; moves over {@code teleport} blocks (or a
     * world change) count as 0 so teleports can't be farmed. Returns the distance.
     */
    public static double step(State s, String world, double x, double z, double cap, double teleport) {
        double d = 0;
        if (world.equals(s.lastWorld) && !Double.isNaN(s.lastX)) {
            double dx = x - s.lastX, dz = z - s.lastZ;
            d = Math.sqrt(dx * dx + dz * dz);
            if (d > teleport) d = 0;
        }
        s.lastWorld = world;
        s.lastX = x;
        s.lastZ = z;
        return Math.min(cap, d);
    }

    // ------------------------------------------------------------------ BLOSSOM (Eternal Blossom)

    /** A proc plants a blossom ({@code actions} to mature) or, if one grows, adds a stage (up to maxStages). */
    public static void blossomProc(State s, String id, int actions, int maxStages) {
        if (s.blossomLeft(id) > 0) {
            s.blossomStage.put(id, Math.min(Math.max(1, maxStages), s.blossomStage.getOrDefault(id, 1) + 1));
            return;
        }
        s.blossomLeft.put(id, Math.max(1, actions));
        s.blossomGrown.put(id, 0.0);
        s.blossomStage.put(id, 1);
    }

    /** Grows with this action's base units; when mature pays grown x power x stage. Returns the units paid (or 0). */
    public static double blossom(State s, String id, double baseUnits, double power) {
        int left = s.blossomLeft(id);
        if (left <= 0) return 0;
        double grown = s.blossomGrown.getOrDefault(id, 0.0) + Math.max(0, baseUnits);
        if (left - 1 > 0) {
            s.blossomLeft.put(id, left - 1);
            s.blossomGrown.put(id, grown);
            return 0;
        }
        int stage = s.blossomStage.getOrDefault(id, 1);
        s.blossomLeft.remove(id);
        s.blossomGrown.remove(id);
        s.blossomStage.remove(id);
        return grown * power * stage;
    }

    // ------------------------------------------------------------------ RHYTHM (Spirit Touch)

    /** Every {@code interval}-th action is a guaranteed strike. Returns true on the strike. */
    public static boolean rhythm(State s, String id, int interval) {
        int n = s.beat.getOrDefault(id, 0) + 1;
        if (n >= Math.max(2, interval)) {
            s.beat.put(id, 0);
            return true;
        }
        s.beat.put(id, n);
        return false;
    }

    // ------------------------------------------------------------------ REBIRTH (Phoenix Rebirth)

    /** True if this ended effect may still be reborn (once per natural expiry); marks it. */
    public static boolean mayRebirth(State s, String effectId) {
        if (Boolean.TRUE.equals(s.reborn.get(effectId))) {
            s.reborn.remove(effectId);              // the reborn effect ended: the next natural one may be reborn again
            return false;
        }
        s.reborn.put(effectId, true);
        return true;
    }

    public static void clearRebirth(State s, String effectId) { s.reborn.remove(effectId); }
}
