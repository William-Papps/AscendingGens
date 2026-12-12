package com.ascendinggens.modifier;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The stored modifiers of one player (runes, bloodline, artefacts, temporary boosts ...). Not thread-safe: owned by
 * the main thread like the rest of the player's data. Insertion order is kept so breakdowns are stable.
 */
public final class ModifierSet {

    private final Map<String, Modifier> byId = new LinkedHashMap<>();
    private int version;

    /** Adds or replaces (same id) a modifier. */
    public void put(Modifier m) {
        byId.put(m.id(), m);
        version++;
    }

    public boolean remove(String id) {
        boolean changed = byId.remove(id) != null;
        if (changed) version++;
        return changed;
    }

    /** Removes everything one source granted. Returns how many were removed. */
    public int removeSource(String source) {
        int before = byId.size();
        byId.values().removeIf(m -> m.source().equals(source));
        int removed = before - byId.size();
        if (removed > 0) version++;
        return removed;
    }

    /** Drops expired temporary modifiers. Returns the ones removed (for "your boost ended" messages). */
    public List<Modifier> expire(long now) {
        List<Modifier> gone = new ArrayList<>();
        byId.values().removeIf(m -> {
            if (m.activeAt(now)) return false;
            gone.add(m);
            return true;
        });
        if (!gone.isEmpty()) version++;
        return gone;
    }

    public Collection<Modifier> all() {
        return Collections.unmodifiableCollection(byId.values());
    }

    /** Changes every time the set changes (cheap cache key). */
    public int version() {
        return version;
    }

    public int size() {
        return byId.size();
    }
}
