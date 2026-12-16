package com.ascendinggens.tribulation.sequence;

import java.util.Map;
import java.util.Set;

/** Which sequence belongs to which realm, and the character heaven writes for it. */
public final class Sequences {
    private Sequences() {}

    private static final Sequence FLOURISH = new Flourish(), INTERIM = new RisingRealm();

    private static final Map<String, Sequence> BY_ID = Map.of(
            "first_breath", new FirstBreath(),
            "heavens_seal", new HeavensSeal(),
            "golden_pill", new GoldenPill(),
            "rising_realm", INTERIM,
            "flourish", FLOURISH);

    /** Realm key to sequence ID. A realm that is missing here gets the interim sequence. */
    private static final Map<String, String> BY_REALM = Map.of(
            "qi_awakening", "first_breath",
            "foundation_establishment", "heavens_seal",
            "core_formation", "golden_pill");

    /** Realm key to the character (end of the asset ID {@code vfx.trib.glyph_}). */
    private static final Map<String, String> GLYPHS = Map.of(
            "qi_awakening", "qi", "foundation_establishment", "ji", "core_formation", "dan", "nascent_soul", "ying",
            "spirit_ascension", "ling", "immortal", "xian", "celestial_sovereign", "tian", "divinity", "shen");

    /** @param override a sequence ID from tribulations.yml, or null */
    public static Sequence of(String realm, String override) {
        Sequence s = override == null ? null : BY_ID.get(override);
        return s != null ? s : BY_ID.getOrDefault(BY_REALM.getOrDefault(realm, "rising_realm"), INTERIM);
    }

    public static Sequence flourish() { return FLOURISH; }

    /** True when the realm has a sequence written for it. */
    public static boolean authored(String realm) { return BY_REALM.containsKey(realm); }

    public static String glyph(String realm) { return GLYPHS.getOrDefault(realm, "qi"); }

    public static Set<String> ids() { return BY_ID.keySet(); }
}
