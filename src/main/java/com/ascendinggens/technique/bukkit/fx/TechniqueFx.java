package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.technique.bukkit.TechniqueCast;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Every technique with a choreography in code, by technique id. A technique that is not here falls back to its
 * data-driven sequence (fx-sequences.yml). Adding an animation is one class and one line in this table.
 */
public final class TechniqueFx {
    private TechniqueFx() {}

    /** Builds one cast's choreography. {@code radius}: the proc's blast radius in blocks (0 if it has none). */
    @FunctionalInterface
    public interface Maker {
        Choreography create(TechniqueCast cast, double radius);
    }

    private static final Map<String, Maker> MAKERS = new LinkedHashMap<>();

    static {
        MAKERS.put("qi_gathering", (c, r) -> QiGatheringFx.create(c));
        MAKERS.put("thunder_palm", (c, r) -> ThunderPalmFx.create(c, r > 0 ? r : 2));
        MAKERS.put("wind_slash", (c, r) -> WindSlashFx.create(c));
        MAKERS.put("golden_lotus", (c, r) -> GoldenLotusFx.create(c));
        MAKERS.put("dragons_descent", (c, r) -> DragonsDescentFx.create(c));
        MAKERS.put("sword_formation", (c, r) -> SwordFormationFx.create(c));
        MAKERS.put("phoenix_rebirth", (c, r) -> PhoenixRebirthFx.create(c));
        MAKERS.put("heavens_judgment", (c, r) -> HeavensJudgmentFx.create(c));
    }

    public static boolean has(String techniqueId) { return MAKERS.containsKey(techniqueId); }

    public static Set<String> ids() { return MAKERS.keySet(); }

    /** The choreography of a cast, or null when the technique has none in code. */
    public static Choreography create(TechniqueCast cast, double radius) {
        Maker m = MAKERS.get(cast.technique().id());
        return m == null ? null : m.create(cast, radius);
    }
}
