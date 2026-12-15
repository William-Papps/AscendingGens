package com.ascendinggens.fx;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * One playing copy of a {@link Choreography}. Advanced one tick at a time by {@link FxRuntime}. Cleanup callbacks run
 * exactly once, in reverse order of registration, however the effect ends.
 */
public class FxInstance implements FxContext {

    private final Choreography choreography;
    private final UUID owner;
    private final Quality quality;
    private final Deque<Runnable> cleanups = new ArrayDeque<>();
    private final Map<String, Object> state = new HashMap<>();
    private int tick = -1;
    private boolean finished;

    public FxInstance(Choreography choreography, UUID owner, Quality quality) {
        this.choreography = choreography;
        this.owner = owner;
        this.quality = quality;
    }

    public Choreography choreography() { return choreography; }

    public UUID owner() { return owner; }

    /** 0-100: how much the effect matters when a budget is full (the Bukkit side passes the technique's priority). */
    public int priority() { return 0; }

    public boolean finished() { return finished; }

    @Override public int tick() { return Math.max(0, tick); }

    @Override public Stage stage() { return choreography.stageAt(tick()); }

    @Override public int stageTick() { return tick() - choreography.stageStart(stage()); }

    @Override public Quality quality() { return quality; }

    @Override public void onCleanup(Runnable cleanup) {
        if (finished) {
            cleanup.run(); // registered too late: clean up straight away
            return;
        }
        cleanups.push(cleanup);
    }

    @SuppressWarnings("unchecked")
    @Override public <T> T get(String key) { return (T) state.get(key); }

    @Override public void put(String key, Object value) { state.put(key, value); }

    /** Plays the next tick. Returns true when the effect has ended (and has been cleaned up). */
    boolean advance() {
        if (finished) return true;
        tick++;
        if (tick >= choreography.totalTicks()) {
            finish(null);
            return true;
        }
        Stage stage = stage();
        int st = stageTick();
        for (Cue cue : choreography.cues()) {
            if (cue.stage() != stage || !quality.allows(cue.minQuality()) || !cue.firesAt(st)) continue;
            cue.action().run(this, st - cue.from());
        }
        afterCues();
        return false;
    }

    /** Runs once per tick after the cues of that tick (the Bukkit side advances its tweened displays here). */
    protected void afterCues() {}

    /** Ends the effect now and runs every cleanup. Safe to call more than once. */
    void finish(Logger log) {
        if (finished) return;
        finished = true;
        while (!cleanups.isEmpty()) {
            try {
                cleanups.pop().run();
            } catch (RuntimeException e) {
                if (log != null) log.log(Level.WARNING, "fx cleanup failed in " + choreography.id(), e);
            }
        }
        state.clear();
    }
}
