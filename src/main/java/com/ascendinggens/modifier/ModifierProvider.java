package com.ascendinggens.modifier;

import java.util.function.Consumer;

/**
 * A system that computes its modifiers from live state instead of storing them (prestige level, equipped pets,
 * the existing AbyssalGens multiplier sources ...). Called on every evaluation, so keep it cheap.
 *
 * @param <C> the context type, normally the player's data
 */
@FunctionalInterface
public interface ModifierProvider<C> {
    void collect(C context, String stat, Activity activity, Consumer<Modifier> out);
}
