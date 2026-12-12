package com.ascendinggens.technique;

import com.ascendinggens.fx.Choreography;

/** Builds the choreography for one activation (choreographies may depend on where and how big the proc is). */
@FunctionalInterface
public interface TechniqueVisual {
    Choreography create(ProcInfo proc);
}
