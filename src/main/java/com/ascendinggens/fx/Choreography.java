package com.ascendinggens.fx;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * An immutable animation script: how long each {@link Stage} lasts and which {@link Cue}s run in it. Build one per
 * technique (and per mastery tier when the look evolves) and replay it as often as needed.
 *
 * <pre>
 * Choreography.builder("thunder_palm")
 *     .stage(Stage.ANTICIPATION, 10).stage(Stage.MANIFESTATION, 6).stage(Stage.IMPACT, 4).stage(Stage.AFTERMATH, 20)
 *     .at(Stage.ANTICIPATION, 0, (ctx, t) -> sound(...))
 *     .during(Stage.ANTICIPATION, 0, 9, 1, Quality.REDUCED, (ctx, t) -> sparks(...))
 *     .build();
 * </pre>
 */
public final class Choreography {

    private final String id;
    private final Map<Stage, Integer> lengths;
    private final List<Cue> cues;
    private final int totalTicks;

    private Choreography(String id, Map<Stage, Integer> lengths, List<Cue> cues) {
        this.id = id;
        this.lengths = Collections.unmodifiableMap(new EnumMap<>(lengths));
        this.cues = List.copyOf(cues);
        int t = 0;
        for (Stage s : Stage.values()) t += length(s);
        this.totalTicks = t;
    }

    public String id() { return id; }

    public int length(Stage s) { return lengths.getOrDefault(s, 0); }

    public List<Cue> cues() { return cues; }

    /** Total ticks over all stages. */
    public int totalTicks() { return totalTicks; }

    /** Tick (from the start) at which a stage begins. */
    public int stageStart(Stage stage) {
        int t = 0;
        for (Stage s : Stage.values()) {
            if (s == stage) return t;
            t += length(s);
        }
        return t;
    }

    /** The stage playing at an absolute tick (AFTERMATH once past the end). */
    public Stage stageAt(int tick) {
        int t = 0;
        for (Stage s : Stage.values()) {
            t += length(s);
            if (tick < t) return s;
        }
        return Stage.AFTERMATH;
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    public static final class Builder {
        private final String id;
        private final Map<Stage, Integer> lengths = new EnumMap<>(Stage.class);
        private final List<Cue> cues = new ArrayList<>();

        private Builder(String id) { this.id = id; }

        public Builder stage(Stage stage, int ticks) {
            if (ticks < 0) throw new IllegalArgumentException("negative stage length");
            lengths.put(stage, ticks);
            return this;
        }

        /** Runs once at {@code tick} of the stage, at every quality. */
        public Builder at(Stage stage, int tick, Cue.Action action) {
            return cue(new Cue(stage, tick, tick, 1, Quality.MINIMAL, action));
        }

        /** Runs once at {@code tick} of the stage, only at {@code min} quality or better. */
        public Builder at(Stage stage, int tick, Quality min, Cue.Action action) {
            return cue(new Cue(stage, tick, tick, 1, min, action));
        }

        /** Runs every {@code every} ticks from {@code from} to {@code to} (inclusive) of the stage. */
        public Builder during(Stage stage, int from, int to, int every, Quality min, Cue.Action action) {
            return cue(new Cue(stage, from, to, every, min, action));
        }

        public Builder cue(Cue cue) {
            cues.add(cue);
            return this;
        }

        public Choreography build() {
            for (Cue c : cues) {
                int len = lengths.getOrDefault(c.stage(), 0);
                if (c.from() >= len) {
                    throw new IllegalStateException(id + ": cue at " + c.stage() + "+" + c.from()
                            + " starts after the stage ends (" + len + " ticks)");
                }
            }
            return new Choreography(id, lengths, cues);
        }
    }
}
