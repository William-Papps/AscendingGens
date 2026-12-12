package com.ascendinggens.fx;

/**
 * One timed piece of an animation: "from tick 4 to tick 12 of MANIFESTATION, at REDUCED quality or better, run this
 * every {@code every} ticks".
 */
public record Cue(Stage stage, int from, int to, int every, Quality minQuality, Action action) {

    @FunctionalInterface
    public interface Action {
        /** @param localTick ticks since this cue's {@code from} */
        void run(FxContext ctx, int localTick);
    }

    public Cue {
        if (from < 0 || to < from) throw new IllegalArgumentException("bad cue window " + from + ".." + to);
        if (every < 1) every = 1;
        if (minQuality == null) minQuality = Quality.MINIMAL;
    }

    public boolean firesAt(int stageTick) {
        return stageTick >= from && stageTick <= to && (stageTick - from) % every == 0;
    }
}
