package com.ascendinggens.tribulation.sequence;

import com.ascendinggens.fx.Cue;
import com.ascendinggens.fx.FxContext;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.tribulation.Scene;
import com.ascendinggens.tribulation.Score;

/**
 * The choreography of one realm's breakthrough. A new realm gets a class of its own with its own motif, not new colours
 * for an old one; register it in {@link Sequences}. docs/HEAVENLY_TRIBULATION.md describes how to write one.
 */
public interface Sequence {

    /** How far ahead of the cultivator the set piece stands. */
    double distance();

    /** How high it reaches (the stage planner looks for a direction where that can be seen). */
    double height();

    Score compose(Scene scene);

    /** From which tick to which the sky darkens for the cultivator (only on their own screen), or null. */
    default int[] night() { return null; }

    /** A cue that needs no tick count. */
    static Cue.Action fx(java.util.function.Consumer<WorldFx> body) { return (ctx, t) -> body.accept(w(ctx)); }

    static WorldFx w(FxContext ctx) { return (WorldFx) ctx; }
}
