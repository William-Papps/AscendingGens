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
        MAKERS.put("thunder_palm", (c, r) -> PickaxeFx.thunderPalm(c, r > 0 ? r : 2));
        MAKERS.put("wind_slash", (c, r) -> PickaxeFx.windSlash(c));
        MAKERS.put("golden_lotus", (c, r) -> PropFx.goldenLotus(c));
        MAKERS.put("dragons_descent", (c, r) -> DragonsDescentFx.create(c));
        MAKERS.put("sword_formation", (c, r) -> SwordFormationFx.create(c));
        MAKERS.put("phoenix_rebirth", (c, r) -> PhoenixRebirthFx.create(c));
        MAKERS.put("heavens_judgment", (c, r) -> HeavensJudgmentFx.create(c));
        MAKERS.put("void_devourer", (c, r) -> VoidDevourerFx.create(c));
        MAKERS.put("harvest_moon", (c, r) -> BloodMoonFx.create(c));
        MAKERS.put("wisdom_sprout", (c, r) -> PickaxeFx.prospector(c));
        MAKERS.put("pickaxe_common_keys", (c, r) -> PickaxeFx.keyFinder(c));
        MAKERS.put("echo", (c, r) -> PickaxeFx.echo(c));
        MAKERS.put("phantom_step", (c, r) -> PickaxeFx.phantomStep(c));
        MAKERS.put("overcharge", (c, r) -> PickaxeFx.overcharge(c));
        MAKERS.put("chain_reaction", (c, r) -> PickaxeFx.chainReaction(c));
        MAKERS.put("heavenly_storm", (c, r) -> PickaxeFx.tribulation(c));
        MAKERS.put("creation_destruction", (c, r) -> PickaxeFx.creationDestruction(c));
        MAKERS.put("token_seedling", (c, r) -> HoeFx.qiSeedling(c));
        MAKERS.put("sweep", (c, r) -> HoeFx.sweep(c));
        MAKERS.put("spirit_touch", (c, r) -> HoeFx.spiritTouch(c));
        MAKERS.put("hoe_common_keys", (c, r) -> HoeFx.spiritBond(c));
        MAKERS.put("fertilizer", (c, r) -> HoeFx.fertilizer(c));
        MAKERS.put("credit_seed", (c, r) -> HoeFx.verdantPulse(c));
        MAKERS.put("seed_pouch", (c, r) -> HoeFx.seedPouch(c));
        MAKERS.put("eternal_blossom", (c, r) -> HoeFx.eternalBlossom(c));
        MAKERS.put("combine_harvester", (c, r) -> HoeFx.combineHarvester(c));
        MAKERS.put("golden_harvest", (c, r) -> HoeFx.goldenHarvest(c));
        MAKERS.put("demeters_gift", (c, r) -> HoeFx.harvestFestival(c));
        MAKERS.put("ruby_greed", (c, r) -> RodFx.pearlGreed(c));
        MAKERS.put("double_hook", (c, r) -> RodFx.doubleHook(c));
        MAKERS.put("moon_tide", (c, r) -> RodFx.moonlitRipple(c));
        MAKERS.put("feeding_frenzy", (c, r) -> RodFx.feedingFrenzy(c));
        MAKERS.put("credit_pearl", (c, r) -> RodFx.spiritCatalyst(c));
        MAKERS.put("net_cast", (c, r) -> RodFx.netCast(c));
        MAKERS.put("jade_fortune", (c, r) -> RodFx.jadeFortune(c));
        MAKERS.put("siren_song", (c, r) -> RodFx.foxCharm(c));
        MAKERS.put("pirates_booty", (c, r) -> RodFx.dragonGateCarp(c));
        MAKERS.put("leviathans_call", (c, r) -> RodFx.riverDragon(c));
        MAKERS.put("credit_finder", (c, r) -> PropFx.jadeFinder(c));
        MAKERS.put("treasure_hunter", (c, r) -> PropFx.treasureHunter(c));
        MAKERS.put("sunken_chest", (c, r) -> PropFx.riverbedCache(c));
        MAKERS.put("spirit_wolves", (c, r) -> PropFx.spiritWolves(c));
    }

    public static boolean has(String techniqueId) { return MAKERS.containsKey(techniqueId); }

    public static Set<String> ids() { return MAKERS.keySet(); }

    /** The choreography of a cast, or null when the technique has none in code. */
    public static Choreography create(TechniqueCast cast, double radius) {
        Maker m = MAKERS.get(cast.technique().id());
        return m == null ? null : m.create(cast, radius);
    }
}
