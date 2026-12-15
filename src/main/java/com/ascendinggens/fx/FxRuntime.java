package com.ascendinggens.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Plays every active effect, one {@link #tick()} per server tick. Platform-free so it can be unit tested; the
 * Bukkit side ({@code FxDriver}) calls {@link #tick()} from a repeating task.
 *
 * <p>Budgets: at most {@code maxActive} effects server-wide and {@code maxPerOwner} per player. When a budget is
 * full, a new effect takes the place of the least important one running (that player's for the player budget) if
 * that one's {@link FxInstance#priority() priority} is lower: an ultimate is never lost to a queue of everyday
 * procs. Otherwise {@link #play} returns null. Either way the caller still grants the gameplay reward; only visuals
 * are skipped or cut short. The quality of new effects is lowered automatically when the effect tick takes longer than
 * {@code slowTickNanos} on average (see {@link #loadCap()}).
 */
public final class FxRuntime {

    private final Logger log;
    private final List<FxInstance> active = new ArrayList<>();
    private int maxActive;
    private int maxPerOwner;
    private long slowTickNanos;

    // telemetry
    private long started, finished, skipped, failed, preempted;
    private boolean ticking;
    private double avgTickNanos;
    private long lastTickNanos;

    public FxRuntime(Logger log, int maxActive, int maxPerOwner, long slowTickNanos) {
        this.log = log;
        limits(maxActive, maxPerOwner, slowTickNanos);
    }

    public void limits(int maxActive, int maxPerOwner, long slowTickNanos) {
        this.maxActive = Math.max(0, maxActive);
        this.maxPerOwner = Math.max(0, maxPerOwner);
        this.slowTickNanos = Math.max(1, slowTickNanos);
    }

    /**
     * Starts an effect, or returns null if a budget is full. {@code requested} is lowered to {@link #loadCap()} when
     * the server is struggling.
     */
    public FxInstance play(Choreography choreography, UUID owner, Quality requested) {
        return play(new FxInstance(choreography, owner, cap(requested)));
    }

    /** Starts a pre-built instance (the Bukkit side passes a subclass that knows its location and viewers). */
    public <T extends FxInstance> T play(T instance) {
        if (maxActive == 0 || maxPerOwner == 0
                || (countOwner(instance.owner()) >= maxPerOwner && !makeRoom(instance, true))
                || (activeCount() >= maxActive && !makeRoom(instance, false))) {
            skipped++;
            return null;
        }
        active.add(instance);
        started++;
        return instance;
    }

    /**
     * Ends the least important running effect (of the same owner if {@code sameOwner}; the oldest among equals) if
     * the new one matters more. Its cleanup runs at once, so its entities are gone before the new effect spawns any.
     */
    private boolean makeRoom(FxInstance incoming, boolean sameOwner) {
        FxInstance victim = null;
        for (FxInstance fx : active) {
            if (fx.finished()) continue;
            if (sameOwner && (incoming.owner() == null || !incoming.owner().equals(fx.owner()))) continue;
            if (victim == null || fx.priority() < victim.priority()) victim = fx;
        }
        if (victim == null || victim.priority() >= incoming.priority()) return false;
        victim.finish(log);
        if (!ticking) active.remove(victim);        // during a tick the loop drops it on its next turn
        preempted++;
        finished++;
        return true;
    }

    /** The best quality new effects may use right now. */
    public Quality loadCap() {
        if (avgTickNanos > slowTickNanos * 2) return Quality.MINIMAL;
        if (avgTickNanos > slowTickNanos) return Quality.REDUCED;
        return Quality.FULL;
    }

    public Quality cap(Quality requested) {
        Quality cap = loadCap();
        return requested.ordinal() <= cap.ordinal() ? requested : cap;
    }

    public void tick() {
        long t0 = System.nanoTime();
        ticking = true;
        // by index: a cue may start another effect, which is appended (and may end one that is in this list)
        for (int i = 0; i < active.size(); i++) {
            FxInstance fx = active.get(i);
            if (fx.finished()) continue;            // ended by cancel or to make room: swept below
            boolean done;
            try {
                done = fx.advance();
            } catch (RuntimeException e) {
                failed++;
                log.log(Level.WARNING, "fx '" + fx.choreography().id() + "' failed and was stopped", e);
                fx.finish(log);
                done = true;
            }
            if (done) {
                fx.finish(log);
                finished++;
            }
        }
        ticking = false;
        active.removeIf(FxInstance::finished);
        lastTickNanos = System.nanoTime() - t0;
        // One slow tick (class loading, a GC pause) must not drop every effect to MINIMAL: clamp each sample.
        double sample = Math.min(lastTickNanos, slowTickNanos * 4.0);
        avgTickNanos = avgTickNanos * 0.95 + sample * 0.05;
    }

    /** Stops every effect a player owns (on quit). */
    public void cancelOwner(UUID owner) {
        active.removeIf(fx -> {
            if (!owner.equals(fx.owner())) return false;
            fx.finish(log);
            return true;
        });
    }

    /** Stops one effect now (its world unloads, an admin cancels it). */
    public void cancel(FxInstance fx) {
        if (active.remove(fx)) {
            fx.finish(log);
            finished++;
        }
    }

    /** Stops and cleans up everything (plugin disable). */
    public void shutdown() {
        for (FxInstance fx : active) fx.finish(log);
        active.clear();
    }

    public int activeCount() {
        int n = 0;
        for (FxInstance fx : active) if (!fx.finished()) n++;
        return n;
    }

    public int countOwner(UUID owner) {
        int n = 0;
        for (FxInstance fx : active) if (owner != null && owner.equals(fx.owner()) && !fx.finished()) n++;
        return n;
    }

    public List<FxInstance> active() { return List.copyOf(active); }

    public String stats() {
        return String.format("active %d/%d | started %d, finished %d, skipped (budget) %d, replaced by a more important one %d, failed %d | tick %.3f ms (avg %.3f) | load cap %s",
                activeCount(), maxActive, started, finished, skipped, preempted, failed,
                lastTickNanos / 1e6, avgTickNanos / 1e6, loadCap());
    }
}
