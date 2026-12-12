package com.ascendinggens.fx;

/**
 * The four beats every major spiritual technique is choreographed around (docs/TECHNIQUES.md).
 * They always play in this order; a stage can be 0 ticks long.
 */
public enum Stage {
    /** Build-up: energy gathers, a symbol appears, a low sound swells. Tells the player something is coming. */
    ANTICIPATION,
    /** The technique takes form: the dragon appears, the swords assemble, the formation draws itself. */
    MANIFESTATION,
    /** The hit: the moment rewards are granted. Short, loud, bright. */
    IMPACT,
    /** Fade-out: petals settle, embers drift, everything spawned is cleaned up. */
    AFTERMATH
}
