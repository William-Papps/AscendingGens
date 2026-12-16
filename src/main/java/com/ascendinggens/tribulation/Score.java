package com.ascendinggens.tribulation;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Cue;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;

import java.util.ArrayList;
import java.util.List;

/**
 * The timeline of a ceremony, written in ticks from its start, in three acts: anticipation (energy gathers), breakthrough
 * (the trial and its strike) and resolution (the new realm is revealed and celebrated). {@link #reveal} is the moment
 * the realm's name may appear: titles, chat and the announcement wait for it.
 *
 * <p>Compiles to the effect framework's {@link Choreography}; a cue may run across acts.
 */
public final class Score {

    private record Entry(int from, int to, int every, Quality min, Cue.Action action) {}

    private final String id;
    private final int strike, resolution, length, anticipation;
    private final List<Entry> entries = new ArrayList<>();
    private int reveal;

    /**
     * @param anticipation the tick the breakthrough act starts
     * @param strike       the tick of its climax (the impact)
     * @param resolution   the tick the resolution starts
     * @param length       the tick everything is over
     */
    public Score(String id, int anticipation, int strike, int resolution, int length) {
        if (!(0 < anticipation && anticipation < strike && strike < resolution && resolution < length)) {
            throw new IllegalArgumentException(id + ": the acts are out of order");
        }
        this.id = id;
        this.anticipation = anticipation;
        this.strike = strike;
        this.resolution = resolution;
        this.length = length;
        this.reveal = resolution;
    }

    public Score at(int tick, Cue.Action action) { return every(tick, tick, 1, Quality.MINIMAL, action); }

    /** Only when somebody watches at {@code min} quality or better. */
    public Score at(int tick, Quality min, Cue.Action action) { return every(tick, tick, 1, min, action); }

    /** Every {@code every} ticks from {@code from} to {@code to}; the action gets the ticks since {@code from}. */
    public Score every(int from, int to, int every, Quality min, Cue.Action action) {
        if (from < 0 || to < from || from >= length) throw new IllegalArgumentException(id + ": cue " + from + ".." + to + " is outside 0.." + length);
        entries.add(new Entry(from, Math.min(to, length - 1), Math.max(1, every), min, action));
        return this;
    }

    public Score reveal(int tick) {
        if (tick < 0 || tick >= length) throw new IllegalArgumentException(id + ": reveal outside the score");
        this.reveal = tick;
        return this;
    }

    public String id() { return id; }

    public int revealTick() { return reveal; }

    public int strikeTick() { return strike; }

    public int length() { return length; }

    public Choreography build() {
        int[] starts = {0, anticipation, strike, resolution, length};
        Stage[] acts = {Stage.ANTICIPATION, Stage.MANIFESTATION, Stage.IMPACT, Stage.AFTERMATH};
        Choreography.Builder b = Choreography.builder(id);
        for (int i = 0; i < acts.length; i++) b.stage(acts[i], starts[i + 1] - starts[i]);
        for (Entry e : entries) {
            for (int i = 0; i < acts.length; i++) {
                // the first beat of the cue inside this act
                int first = e.from >= starts[i] ? e.from : e.from + Math.ceilDiv(starts[i] - e.from, e.every) * e.every;
                int last = Math.min(e.to, starts[i + 1] - 1);
                if (first > last || first < starts[i]) continue;
                int shift = first - e.from;
                Cue.Action action = shift == 0 ? e.action : (ctx, t) -> e.action.run(ctx, t + shift);
                b.during(acts[i], first - starts[i], last - starts[i], e.every, e.min, action);
            }
        }
        return b.build();
    }
}
