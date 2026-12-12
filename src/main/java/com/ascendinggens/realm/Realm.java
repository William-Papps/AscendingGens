package com.ascendinggens.realm;

import java.util.List;

/**
 * One major cultivation realm (Mortal, Qi Awakening ... Divinity). A realm starts at a prestige and is split into
 * named stages (Early / Middle / Late / Peak). A realm with no stages is endless: it keeps going in numbered ranks.
 * Its emblem is the asset {@code realm.emblem.<key>} (docs/ASSET_SPECIFICATION.md).
 *
 * @param key       stable id (mortal, qi_awakening ...); also used in asset IDs and saved data
 * @param name      full name ("Foundation Establishment")
 * @param shortName name where space is tight: sidebar, chat ("Foundation")
 * @param color     MiniMessage hex colour, e.g. "#7DF0C4"
 * @param prestige  the prestige the realm starts at
 * @param stages    stage names inside the realm, in order; empty = endless numbered ranks
 * @param unlocks   what reaching the realm opens up, shown in the cultivation menu
 * @param features  system ids this realm unlocks (runes, dao, companions ...); see Realms#unlocked
 */
public record Realm(String key, String name, String shortName, String color, long prestige, List<String> stages,
                    String unlocks, List<String> features) {

    public Realm(String key, String name, String shortName, String color, long prestige, List<String> stages, String unlocks) {
        this(key, name, shortName, color, prestige, stages, unlocks, List.of());
    }

    public Realm {
        if (key == null || key.isBlank()) throw new IllegalArgumentException("realm without a key");
        if (prestige < 0) throw new IllegalArgumentException(key + ": negative prestige");
        stages = stages == null ? List.of() : List.copyOf(stages);
        if (name == null || name.isBlank()) name = key;
        if (shortName == null || shortName.isBlank()) shortName = name;
        if (color == null || color.isBlank()) color = "#FFFFFF";
        if (unlocks == null) unlocks = "";
        features = features == null ? List.of() : List.copyOf(features);
    }

    public boolean endless() { return stages.isEmpty(); }

    /** The asset ID of this realm's emblem. */
    public String emblemAsset() { return "realm.emblem." + key; }
}
