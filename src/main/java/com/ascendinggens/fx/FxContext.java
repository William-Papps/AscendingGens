package com.ascendinggens.fx;

/**
 * What a cue can see while it runs. Implementations add the world-facing parts (location, viewers, spawning);
 * the core only needs timing, quality and cleanup.
 */
public interface FxContext {

    /** Ticks since the effect started. */
    int tick();

    /** The stage currently playing. */
    Stage stage();

    /** Ticks since the current stage started. */
    int stageTick();

    /** The effect's quality (the best quality any viewer asked for, capped by server load). */
    Quality quality();

    /** Runs when the effect ends for any reason (finished, cancelled, failed, server stop). Always runs once. */
    void onCleanup(Runnable cleanup);

    /** Shared state between cues of one effect (e.g. the spawned dragon segments). */
    <T> T get(String key);

    void put(String key, Object value);
}
