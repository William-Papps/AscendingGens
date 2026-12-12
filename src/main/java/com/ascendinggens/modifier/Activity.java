package com.ascendinggens.modifier;

/**
 * The gameplay activity a modifier is limited to. {@link #ANY} applies everywhere; a query for {@link #MINING}
 * collects modifiers scoped to ANY and to MINING.
 */
public enum Activity {
    ANY,
    MINING,
    FARMING,
    FISHING,
    GENERATORS,
    SELLING,
    RUNES,
    TECHNIQUES,
    CULTIVATION
}
