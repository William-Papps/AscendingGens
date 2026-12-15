package com.ascendinggens.fx;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Plays every active effect, one {@link #tick()} per server tick. Platform-free so it can be unit tested; the
 * Bukkit side ({@code FxDriver}) calls {@link #tick()} from a repeating task.
 *
 * <p>Budgets: at most {@code maxActive} effects server-wide and {@code maxPerOwner} per player. When an effect does
 * not fit, {@link #play} returns null and the caller still grants the gameplay reward; only the visuals are
 * skipped. The quality of new effects is lowered automatically when the effect tick takes longer than
 * {@code slowTickNanos} on average (see {@link #loadCap()}).
 */
public final class FxRuntime {

    private final Logger log;
    private final List<FxInstance> active = new ArrayList<>();
    private int maxActive;
    private int maxPerOwner;
    private long slowTickNanos;

    // telemetry
    private long started, finished, skipped, failed;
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
        if (active.size() >= maxActive || countOwner(instance.owner()) >= maxPerOwner) {
            skipped++;
            return null;
        }
        active.add(instance);
        started++;
        return instance;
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
        Iterator<FxInstance> it = active.iterator();
        while (it.hasNext()) {
            FxInstance fx = it.next();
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
                it.remove();
            }
        }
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

    public int activeCount() { return active.size(); }

    public int countOwner(UUID owner) {
        int n = 0;
        for (FxInstance fx : active) if (owner != null && owner.equals(fx.owner())) n++;
        return n;
    }

    public List<FxInstance> active() { return List.copyOf(active); }

    public String stats() {
        return String.format("active %d/%d | started %d, finished %d, skipped (budget) %d, failed %d | tick %.3f ms (avg %.3f) | load cap %s",
                active.size(), maxActive, started, finished, skipped, failed,
                lastTickNanos / 1e6, avgTickNanos / 1e6, loadCap());
    }
}
