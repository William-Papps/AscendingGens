package com.ascendinggens.cultivation;

import java.util.Map;

/** Player-facing names of feature unlock ids used in realms.yml. */
public final class FeatureNames {

    private FeatureNames() {}

    private static final Map<String, String> NAMES = Map.ofEntries(
            Map.entry("generators", "Generators"),
            Map.entry("techniques", "Spiritual Techniques"),
            Map.entry("runes", "Spiritual Runes"),
            Map.entry("dao", "Dao Mastery"),
            Map.entry("companions", "Spirit Companions"),
            Map.entry("mutations", "Generator Mutations"),
            Map.entry("bloodlines", "Spiritual Bloodlines"),
            Map.entry("artefacts", "Divine Artefacts"),
            Map.entry("constellations", "Heavenly Constellations"),
            Map.entry("divine_ascension", "Divine Ascension"));

    public static String name(String id) {
        return NAMES.getOrDefault(id, id);
    }

    /** True once the feature actually exists in the game (unlock messages for future features say "coming soon"). */
    public static boolean implemented(String id) {
        return id.equals("generators") || id.equals("techniques");
    }
}
