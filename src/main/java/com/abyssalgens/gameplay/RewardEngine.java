package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.economy.EnchantMath;
import com.abyssalgens.economy.Num;
import com.abyssalgens.enchant.Enchant;
import com.abyssalgens.enchant.EnchantKind;
import com.abyssalgens.enchant.EnchantPrestige;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Turns one action (a mined block, a harvested crop, a caught fish) into rewards:
 *   base (selected tier) x units x enchant boosts x momentum x every global multi x temporary effects, plus bonus procs.
 *
 * <p>Economy overhaul: enchants have distinct mechanics (see enchants.yml / docs/ENCHANTMENT_CATALOG.md):
 * <ul>
 *   <li>destruction (EXPLOSION radius sphere, LAYER, CHAIN cascades) adds units of the whole block / crop / catch;</li>
 *   <li>JACKPOT pays a rare multiple with bad-luck protection;</li>
 *   <li>OVERCHARGE starts a timed (or action-counted) multiplier that refreshes, never stacks;</li>
 *   <li>CHARGE fills a meter from ACTIVE actions only and then runs an event (reward x and proc chance x);</li>
 *   <li>ECHO repeats the biggest proc of the action once - never itself, never a jackpot, never in a chain;</li>
 *   <li>AMPLIFY makes a family stronger; DISCOVERY finds another activity's currency.</li>
 * </ul>
 * Everything is bounded: one action rolls each enchant at most once (plus at most 1 + repeats echoes), chains have
 * a hard link cap, blasts only touch a small visual area, and proc-chance boosts can't push a chance past
 * proc-boost-cap x its own max. Temporary state lives in memory per player and is dropped on quit.
 */
public final class RewardEngine implements Listener {

    /** Something that can break/harvest extra blocks for EXPLOSION and LAYER procs. Returns extra units. */
    public interface Area {
        int explode(int radius);
        int layer(int power);
        /** The struck block's centre (AscendingGens techniques play there); null if unknown. */
        default org.bukkit.Location center() { return null; }
        /**
         * AscendingGens: share (0..1) of a blast of this radius that is real, still-unbroken (for this player) mine
         * or farm blocks. Blasts pay by it: blasting at an edge or into mined-out blocks pays less.
         */
        default double fill(int radius) { return 1; }
        /** AscendingGens: share (0..1) of a line of this length, in the direction the player faces, that is unbroken. */
        default double line(int length) { return 1; }
    }

    /**
     * All always-on modifiers for one mode: enchant boosts + the equipped perk.
     * boost holds a MULTIPLIER per reward (1.0 = nothing): every boost enchant multiplies with the others.
     */
    public record Mods(Map<Reward, Double> boost, double procMultiplier, int radius, int extraCatch,
                       double lure, double discount) {
        /** Enchant Multi as a fraction (0.15 = +15% proc chance). */
        public double enchantMulti() { return procMultiplier - 1; }
        /** Multiplier from enchants + perk for this reward (1.0 = none). */
        public double factor(Reward reward) { return boost.getOrDefault(reward, 1.0); }
        /** The same as a percentage bonus (factor 1.5 -> 50). */
        public double boost(Reward reward) { return (factor(reward) - 1) * 100; }
    }

    /** Economy overhaul: a player's temporary enchant state (never saved: it lasts seconds to minutes). */
    private static final class Live {
        final Map<String, Long> overUntil = new HashMap<>();
        final Map<String, Integer> overActions = new HashMap<>();
        final Map<String, Double> meter = new HashMap<>();
        final Map<String, Long> eventUntil = new HashMap<>();
        final Map<String, Long> misses = new HashMap<>();
        /** AscendingGens mechanics (hunts, formations, devour, storms ...). */
        final com.ascendinggens.enchant.AscendMechanics.State ascend = new com.ascendinggens.enchant.AscendMechanics.State();
        /** Phoenix Rebirth: effect id -> strength factor of its reborn run. */
        final Map<String, Double> rebornBoost = new HashMap<>();
    }

    private static final class Roll {
        double units;
        /** Units before any proc added to them. */
        double baseUnits;
        double multiplier = 1;
        double momentum = 1;
        double temp = 1;
        String tag;
        final Map<Reward, Double> extraUnits = new EnumMap<>(Reward.class);
        final Map<Reward, Double> flat = new EnumMap<>(Reward.class);
        final Map<Reward, Double> discovery = new EnumMap<>(Reward.class);
        final List<String> procs = new ArrayList<>();
        final List<String> bigProcs = new ArrayList<>();
        final List<String> effects = new ArrayList<>();
        /** 19C: every proc and what it added, to show how much each enchant gave. */
        final List<Hit> hits = new ArrayList<>();
        /** The biggest repeatable proc of this action (for ECHO). */
        Hit echoable;
        double echoSize;
    }

    /**
     * 19C: one proc. units = ore/crop/fish units added (blasts, layers, extra catches), bonus = extra units of one
     * reward, flat = a fixed amount of one reward, multiplier = a proc multiplier (1 = none), note = text instead.
     */
    private record Hit(Enchant enchant, double units, Reward bonusReward, double bonus, Reward flatReward, double flat,
                       double multiplier, String note) {
        static Hit units(Enchant e, double units) { return new Hit(e, units, null, 0, null, 0, 1, null); }
        static Hit units(Enchant e, double units, String note) { return new Hit(e, units, null, 0, null, 0, 1, note); }
        static Hit note(Enchant e, String note) { return new Hit(e, 0, null, 0, null, 0, 1, note); }
    }

    /** 19C: what one unit / one flat point of a reward was worth in this roll. */
    private record Value(double base, double multi, double procMulti, double units) { }

    private final AbyssalGens plugin;
    private final Map<UUID, Integer> lastBar = new HashMap<>();
    private final Map<UUID, Live> live = new HashMap<>();
    private final ProcMessages procLines;

    public RewardEngine(AbyssalGens plugin) {
        this.plugin = plugin;
        this.procLines = new ProcMessages(plugin);
    }

    /** 19C: the per-enchant proc chat lines. */
    public ProcMessages procLines() { return procLines; }

    private Live live(UUID id) {
        return live.computeIfAbsent(id, k -> new Live());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        live.remove(event.getPlayer().getUniqueId());
        lastBar.remove(event.getPlayer().getUniqueId());
    }

    /** CHARGE meter of this enchant, 0..1 (for menus). */
    public double chargeProgress(UUID player, Enchant e) {
        Live l = live.get(player);
        if (l == null || e.mech().threshold() <= 0) return 0;
        return Math.min(1, l.meter.getOrDefault(e.id(), 0.0) / e.mech().threshold());
    }

    /** Seconds left of an OVERCHARGE / CHARGE effect (0 = not running). */
    public double secondsLeft(UUID player, Enchant e) {
        Live l = live.get(player);
        if (l == null) return 0;
        long now = System.currentTimeMillis();
        Long until = e.kind() == EnchantKind.CHARGE ? l.eventUntil.get(e.id()) : l.overUntil.get(e.id());
        return until == null || until <= now ? 0 : (until - now) / 1000.0;
    }

    public Mods mods(PlayerData data, ToolMode mode) {
        Map<Reward, Double> boost = new EnumMap<>(Reward.class);
        double lure = 0;
        double discount = 0;
        for (Enchant e : plugin.enchants().enchants(mode)) {
            int level = data.enchant(e.id());
            if (level <= 0) continue;
            switch (e.kind()) {
                case BOOST -> boost.merge(e.reward(), 1 + e.value() * level / 100.0
                        * EnchantPrestige.factor(data, e) * e.milestonePower(level), (a, b) -> a * b); // 12C: +25%/prestige
                case LURE -> lure += e.value() * level;
                case DISCOUNT -> discount += e.value() * level;
                default -> { }
            }
        }
        // Enchant Multi (8A): extra % chance for every proc on this tool, ADDED up from every source
        // (right now: the equipped perk). Perks don't change explosion size, extra catches or lure.
        double procBonus = 0;
        com.abyssalgens.perk.Perks.Rolled perk = plugin.perks().equipped(data, mode);
        if (perk != null) procBonus += plugin.perks().value(perk, "ENCHANT_MULTI");
        procBonus += plugin.prestigeShop().enchantBonus(data); // 9A: Prestige Shop Enchant Multi
        int radius = 0;
        int extraCatch = 0;
        return new Mods(boost, 1 + procBonus / 100.0, radius, extraCatch,
                Math.min(plugin.gameplay().maxLure, lure), Math.min(50, discount) / 100.0);
    }

    /** Economy overhaul: + fishing luck (fraction, 0.5 = +50%) from the rod's LUCK enchants. */
    public double enchantLuck(PlayerData data) {
        double luck = 0;
        for (Enchant e : plugin.enchants().enchants(ToolMode.ROD)) {
            int level = data.enchant(e.id());
            if (level > 0 && e.kind() == EnchantKind.LUCK) luck += e.value() * level * e.milestonePower(level) / 100.0;
        }
        return luck;
    }

    public void reward(Player player, PlayerData data, ToolMode mode, int baseUnits, Area area) {
        reward(player, data, mode, baseUnits, area, 1, 1, null);
    }

    /**
     * allMulti multiplies every reward (fishing events), pearlMulti only Pearls (the hotspot);
     * tag is extra text for the action bar. Returns what was paid out.
     */
    public Map<Reward, Double> reward(Player player, PlayerData data, ToolMode mode, int baseUnits, Area area,
                       double allMulti, double pearlMulti, String tag) {
        return reward(player, data, mode, baseUnits, area, allMulti, pearlMulti, tag, 1, false);
    }

    /** procFactor multiplies every enchant's proc chance (AFK zone upgrade: up to x2). */
    public Map<Reward, Double> reward(Player player, PlayerData data, ToolMode mode, int baseUnits, Area area,
                       double allMulti, double pearlMulti, String tag, double procFactor) {
        return reward(player, data, mode, baseUnits, area, allMulti, pearlMulti, tag, procFactor, false);
    }

    /**
     * passive = the action came from an AFK pad: it still pays and rolls every proc, but Momentum and CHARGE meters
     * (gameplay.yml active-only) only build from active play.
     */
    public Map<Reward, Double> reward(Player player, PlayerData data, ToolMode mode, int baseUnits, Area area,
                       double allMulti, double pearlMulti, String tag, double procFactor, boolean passive) {
        Tier tier = plugin.selectors().selected(data, mode);
        Mods mods = mods(data, mode);
        var abilities = plugin.abilities();
        if (abilities != null) {
            abilities.onUse(player, data, mode);               // 17A: auto-fires the equipped ability when ready
            procFactor *= abilities.procFactor(player, mode);  // Dragon Fury
        }
        GameplaySettings g = plugin.gameplay();
        Live state = live(player.getUniqueId());
        long now = System.currentTimeMillis();
        Roll roll = new Roll();
        roll.units = baseUnits + (mode == ToolMode.ROD ? mods.extraCatch() : 0);
        roll.baseUnits = roll.units;

        List<Enchant> owned = new ArrayList<>();
        for (Enchant e : plugin.enchants().enchants(mode)) if (data.enchant(e.id()) > 0) owned.add(e);

        // ---- pass 1: amplifiers, CHARGE meters / events and running OVERCHARGE effects
        double ampD = 1, ampT = 1, ampJ = 1;
        for (Enchant e : owned) {
            if (e.kind() != EnchantKind.AMPLIFY) continue;
            int level = data.enchant(e.id());
            double v = e.value() * level / 100.0 * EnchantPrestige.factor(data, e) * e.milestonePower(level);
            String target = e.mech().target() == null ? "DESTRUCTION" : e.mech().target().toUpperCase(java.util.Locale.ROOT);
            switch (target) {
                case "TEMPORARY" -> ampT += v;
                case "JACKPOT" -> ampJ += v;
                default -> ampD += v;
            }
        }
        double eventProc = 1;
        for (Enchant e : owned) {
            int level = data.enchant(e.id());
            double strength = 1 + (e.power() * EnchantPrestige.factor(data, e) * e.milestonePower(level) - 1) * ampT;
            if (e.kind() == EnchantKind.CHARGE) {
                Long until = state.eventUntil.get(e.id());
                if (until != null && until > now) {
                    // a reborn run (Phoenix Rebirth) keeps its boost for the whole run, not just its first action
                    roll.temp *= strength * state.rebornBoost.getOrDefault(e.id(), 1.0);
                    eventProc *= Math.max(1, e.mech().procBoost());
                    roll.effects.add(e.name() + " " + (int) Math.ceil((until - now) / 1000.0) + "s");
                    continue;
                }
                if (until != null) {
                    state.eventUntil.remove(e.id());
                    state.rebornBoost.remove(e.id());
                    double reborn = rebirth(player, data, owned, state, e, now);       // AscendingGens: Phoenix Rebirth
                    if (reborn > 0) {
                        roll.temp *= strength * reborn;
                        eventProc *= Math.max(1, e.mech().procBoost());
                        continue;
                    }
                }
                if (passive && g.activeOnlyCharge) continue;
                double meter = state.meter.getOrDefault(e.id(), 0.0) + e.chargePerAction(level);
                if (e.mech().threshold() > 0 && meter >= e.mech().threshold()) {
                    state.meter.put(e.id(), 0.0);
                    state.eventUntil.put(e.id(), now + (long) (e.durationAt(level) * 1000));
                    roll.temp *= strength;
                    eventProc *= Math.max(1, e.mech().procBoost());
                    roll.bigProcs.add(e.name());
                    roll.hits.add(Hit.note(e, "<#B388FF>event started: x" + Format.compact(strength) + " for "
                            + Format.compact(e.durationAt(level)) + "s!"));
                    eventStarted(player, data, e, strength, e.durationAt(level));
                } else {
                    state.meter.put(e.id(), meter);
                }
            } else if (e.kind() == EnchantKind.OVERCHARGE) {
                if (e.mech().actions() > 0) {
                    int left = state.overActions.getOrDefault(e.id(), 0);
                    if (left > 0) {
                        roll.temp *= strength * state.rebornBoost.getOrDefault(e.id(), 1.0);
                        state.overActions.put(e.id(), left - 1);
                        roll.effects.add(e.name() + " " + left);
                        if (left - 1 == 0) {
                            state.overActions.remove(e.id());
                            state.rebornBoost.remove(e.id());
                            rebirth(player, data, owned, state, e, now);                    // AscendingGens: Phoenix Rebirth
                        }
                    }
                } else {
                    Long until = state.overUntil.get(e.id());
                    if (until != null && until > now) {
                        roll.temp *= strength * state.rebornBoost.getOrDefault(e.id(), 1.0);
                        roll.effects.add(e.name() + " " + (int) Math.ceil((until - now) / 1000.0) + "s");
                    } else if (until != null) {
                        state.overUntil.remove(e.id());
                        state.rebornBoost.remove(e.id());
                        if (rebirth(player, data, owned, state, e, now) > 0) {             // AscendingGens: Phoenix Rebirth
                            roll.temp *= strength * state.rebornBoost.getOrDefault(e.id(), 1.0);
                        }
                    }
                }
            }
        }
        procFactor *= eventProc;
        // AscendingGens stats: per-tool rewards (mining / farming / fishing) and AFK-pad rewards
        roll.temp *= plugin.multipliers().stat(data, switch (mode) { case PICKAXE -> "mining"; case HOE -> "farming"; default -> "fishing"; });
        if (passive) roll.temp *= plugin.multipliers().stat(data, "afk_rewards");
        // AscendingGens: proc-chance bonuses (Dao of Destruction ...); still bounded by proc-boost-cap per enchant
        procFactor *= plugin.multipliers().stat(data, "proc_chance");
        if (procFactor != 1) {
            mods = new Mods(mods.boost(), mods.procMultiplier() * procFactor, mods.radius(), mods.extraCatch(),
                    mods.lure(), mods.discount());
        }

        // ---- pass 2: every proc enchant rolls once
        List<Enchant> procs = new ArrayList<>();
        Enchant echo = null;
        for (Enchant e : owned) {
            if (e.kind().proc()) procs.add(e);
            else if (e.kind() == EnchantKind.ECHO) echo = e;
        }
        rollProcs(player, data, mods, tier, roll, area, procs, state, now, ampD, ampT, ampJ);
        ascendMechanics(player, data, owned, roll, state, now, passive, ampD);

        // ---- ECHO: repeat the biggest proc once (+ milestone repeats). Never itself, never a jackpot, never chains.
        if (echo != null && roll.echoable != null) {
            int level = data.enchant(echo.id());
            if (ThreadLocalRandom.current().nextDouble() * 100 < echo.chanceAt(level)) {
                int times = 1 + echo.repeats(level);
                Hit h = roll.echoable;
                for (int i = 0; i < times; i++) {
                    roll.units += h.units();
                    if (h.bonusReward() != null) roll.extraUnits.merge(h.bonusReward(), h.bonus(), Double::sum);
                }
                roll.hits.add(new Hit(echo, h.units() * times, h.bonusReward(), h.bonus() * times, null, 0, 1,
                        "<#80DEEA>echoed " + h.enchant().name() + (times > 1 ? " x" + times : "")));
                roll.procs.add(echo.name());
            }
        }

        // ---- AscendingGens: Mirror of Souls (artefact): chance to repeat the biggest repeatable proc once more
        double mirror = plugin.multipliers().stat(data, "mirror_chance") - 1;
        if (mirror > 0 && roll.echoable != null && ThreadLocalRandom.current().nextDouble() < Math.min(0.5, mirror)) {
            Hit h = roll.echoable;
            roll.units += h.units();
            if (h.bonusReward() != null) roll.extraUnits.merge(h.bonusReward(), h.bonus(), Double::sum);
            roll.hits.add(new Hit(h.enchant(), h.units(), h.bonusReward(), h.bonus(), null, 0, 1, "<#E1F5FE>mirrored by the Mirror of Souls"));
        }

        // ---- momentum (this tool's main reward only; active play only when gameplay.yml says so)
        boolean momentumOn = !(passive && g.activeOnlyMomentum);
        if (momentumOn) plugin.momentum().tick(player.getUniqueId(), mode);
        Enchant momentumEnchant = plugin.enchants().momentum(mode);
        double momentum = momentumOn ? plugin.momentum().multiplier(data, player.getUniqueId(), mode) : 1;
        Reward momentumReward = momentumEnchant == null ? null : momentumEnchant.reward();
        roll.momentum = momentum;
        roll.tag = tag;

        // ---- totals
        Map<Reward, Double> gained = new EnumMap<>(Reward.class);
        Map<Reward, Value> values = new EnumMap<>(Reward.class);
        double xpScale = g.enchantXpScale;
        for (Reward r : Reward.values()) {
            // Phase 11: Shards only come from the Shard enchants (no base Shards per crop/ore);
            // 25A: the same for Tokens on the hoe (only its Token enchants pay them)
            double units = (procOnly(mode, r) ? 0 : roll.units) + roll.extraUnits.getOrDefault(r, 0.0);
            double procMulti = roll.multiplier;
            if (r == Reward.XP && xpScale != 1) {
                // 15A: XP from enchant procs (blasts, layers, bonus procs) can be scaled (gameplay.yml enchant-xp-scale)
                double procUnits = Math.max(0, roll.units - roll.baseUnits) + roll.extraUnits.getOrDefault(r, 0.0);
                units = (procOnly(mode, r) ? 0 : roll.baseUnits) + procUnits * xpScale;
                procMulti = 1 + (roll.multiplier - 1) * xpScale;
            }
            // everything multiplies: enchants x perk x prestige x rank x pets x passes x temporary effects
            double multi = r == Reward.CREDITS ? 1 : mods.factor(r) * plugin.multipliers().total(data, r);
            if (r == momentumReward) multi *= momentum;
            if (r != Reward.CREDITS) multi *= allMulti * roll.temp;
            if (r != Reward.CREDITS && abilities != null) multi *= abilities.rewardMulti(player, mode, r); // 17A boosters
            if (r == Reward.PEARLS) multi *= pearlMulti;
            double unit = unitBase(data, mode, tier, r);
            double amount = unit * units * multi * procMulti + roll.flat.getOrDefault(r, 0.0) * multi;
            // DISCOVERY: another activity's currency, worth what that activity pays you per action
            double found = roll.discovery.getOrDefault(r, 0.0);
            if (found > 0 && r != Reward.CREDITS) {
                amount += found * discoveryUnit(data, r) * plugin.multipliers().total(data, r) * roll.temp;
            }
            amount = Num.amount(amount);
            if (amount > 0) gained.put(r, amount);
            values.put(r, new Value(unit, multi, procMulti, units));
        }
        for (Map.Entry<Reward, Double> e : gained.entrySet()) {
            Currency c = e.getKey().currency();
            if (c != null) data.add(c, e.getValue());
        }
        data.addStat(mode, (long) Math.min(Long.MAX_VALUE / 4, roll.units));
        if (mode == ToolMode.PICKAXE && plugin.rings() != null) plugin.rings().onMine(player, data); // 25B: 1 in 2,500 finds a ring
        plugin.leveling().addXp(player, data, gained.getOrDefault(Reward.XP, 0.0));

        plugin.summary().record(player, gained, roll.procs);
        feedback(player, data, gained, roll);
        procMessages(player, data, mode, roll, values, xpScale);
        // AscendingGens: every proc of this action goes to the technique layer (it picks at most one animation)
        if (plugin.techniques() != null && !roll.hits.isEmpty()) {
            List<com.ascendinggens.technique.bukkit.Techniques.Fired> fired = new ArrayList<>(roll.hits.size());
            for (Hit h : roll.hits) {
                Enchant e = h.enchant();
                double radius = e.kind() == EnchantKind.EXPLOSION ? e.radiusAt(data.enchant(e.id())) : 0;
                fired.add(new com.ascendinggens.technique.bukkit.Techniques.Fired(e.id(),
                        h.units() + h.bonus() + Math.max(0, h.multiplier() - 1), radius));
            }
            plugin.techniques().onAction(player, fired, area == null ? null : area.center(), passive);
        }
        // AscendingGens: publish the action once to every system that reacts to play (runes, dao, companions ...)
        if (plugin.bus() != null) {
            plugin.bus().publish(new com.ascendinggens.core.GameAction(player, data, mode, gained, roll.units,
                    List.copyOf(roll.procs), passive, area == null ? null : area.center()));
        }
        return gained;
    }

    // ------------------------------------------------------------------ AscendingGens mechanics

    private static final java.util.Set<EnchantKind> DESTRUCTIVE = java.util.EnumSet.of(EnchantKind.EXPLOSION, EnchantKind.LAYER,
            EnchantKind.CHAIN, EnchantKind.HUNT, EnchantKind.STORM, EnchantKind.FORMATION);
    private static final java.util.Set<EnchantKind> CREATIVE = java.util.EnumSet.of(EnchantKind.PROC_BONUS, EnchantKind.JACKPOT,
            EnchantKind.DISCOVERY, EnchantKind.BLOSSOM, EnchantKind.JADE, EnchantKind.MULTI_CATCH, EnchantKind.JUDGMENT);

    /** Level share (0..1) for always-on AscendingGens kinds: they scale linearly to full power at max level. */
    private static double share(Enchant e, int level) { return Math.max(0, Math.min(1, level / (double) Math.max(1, e.max()))); }

    /**
     * The always-on and deferred AscendingGens mechanics (com.ascendinggens.enchant.AscendMechanics): pack hunts, sword
     * formations, storms, movement, rhythm strikes, maturing blossoms, the void's swallow/release and the creation /
     * destruction alternation. Everything is paid as blocks into this roll and recorded as a hit.
     */
    private void ascendMechanics(Player player, PlayerData data, List<Enchant> owned, Roll roll, Live state, long now,
                                 boolean passive, double ampD) {
        var st = state.ascend;
        for (Enchant e : owned) {
            int level = data.enchant(e.id());
            // ---- rune and patience interactions (always on, scale with level / max)
            if (e.kind() == EnchantKind.ATTUNE) {
                if (plugin.runes() == null || !plugin.runes().unlocked(data)) continue;
                long kinds = plugin.runes().state(player.getUniqueId()).copies.values().stream().filter(c -> c > 0).count();
                double pct = Math.min(Math.max(0, e.cap()), e.value() * kinds * share(e, level)) * EnchantPrestige.factor(data, e);
                if (pct > 0) { roll.temp *= 1 + pct / 100.0; roll.effects.add(e.name() + " +" + Format.compact(pct) + "%"); }
                continue;
            }
            if (e.kind() == EnchantKind.PATIENCE) {
                double waited = st.lastCatch <= 0 ? 0 : Math.min(Math.max(1, e.mech().duration()), (now - st.lastCatch) / 1000.0);
                st.lastCatch = now;
                double pct = e.value() * waited * share(e, level) * EnchantPrestige.factor(data, e);
                if (pct > 0) { roll.temp *= 1 + pct / 100.0; roll.effects.add(e.name() + " +" + Format.compact(pct) + "%"); }
                continue;
            }
            double pf = EnchantPrestige.factor(data, e) * e.milestonePower(level);
            switch (e.kind()) {
                case HUNT -> {
                    double u = com.ascendinggens.enchant.AscendMechanics.hunt(st, e.id(), e.power() * pf * ampD);
                    if (u > 0) { roll.units += u; roll.hits.add(Hit.units(e, u)); echoCandidate(roll, roll.hits.get(roll.hits.size() - 1), u); }
                }
                case FORMATION -> {
                    if (passive) continue;
                    double u = com.ascendinggens.enchant.AscendMechanics.formation(st, e.id(), now, (int) Math.max(2, e.mech().threshold()),
                            (long) (Math.max(1, e.mech().duration()) * 1000), e.power() * pf * ampD * share(e, level));
                    if (u > 0) { roll.units += u; roll.bigProcs.add(e.name()); roll.hits.add(Hit.units(e, u, "<#CFD8DC>the formation strikes")); roll.procs.add(e.name()); }
                }
                case STORM -> {
                    if (passive) continue;
                    int strikes = com.ascendinggens.enchant.AscendMechanics.storm(st, e.id(), now, (long) (Math.max(1, e.mech().duration()) * 1000), 3000, 5);
                    if (strikes > 0) {
                        double u = strikes * e.power() * pf * ampD * share(e, level);
                        roll.units += u;
                        roll.hits.add(Hit.units(e, u, "<#B3E5FC>" + strikes + " heavenly strike" + (strikes > 1 ? "s" : "")));
                        roll.procs.add(e.name());
                    }
                }
                case STEP -> {
                    if (passive) continue;
                    var loc = player.getLocation();
                    double d = com.ascendinggens.enchant.AscendMechanics.step(st, loc.getWorld().getName(), loc.getX(), loc.getZ(), Math.max(1, e.mech().radius()), 30);
                    double u = d * e.value() / 100.0 * level * pf * Math.max(1, roll.baseUnits);
                    if (u > 0) { roll.units += u; roll.hits.add(Hit.units(e, u)); }
                }
                case RHYTHM -> {
                    if (passive) continue;
                    if (com.ascendinggens.enchant.AscendMechanics.rhythm(st, e.id(), (int) Math.max(2, e.mech().threshold()))) {
                        double u = e.power() * pf * share(e, level) * Math.max(1, roll.baseUnits);
                        roll.units += u;
                        roll.hits.add(Hit.units(e, u, "<#80CBC4>a perfect beat"));
                        roll.procs.add(e.name());
                    }
                }
                case BLOSSOM -> {
                    double u = com.ascendinggens.enchant.AscendMechanics.blossom(st, e.id(), roll.baseUnits, e.power() * pf);
                    if (u > 0) { roll.units += u; roll.bigProcs.add(e.name()); roll.hits.add(Hit.units(e, u, "<#F6B6CF>the blossom opens")); roll.procs.add(e.name()); }
                }
                default -> { }
            }
        }
        // the void works on everything this action earned so far
        for (Enchant e : owned) {
            if (e.kind() != EnchantKind.DEVOUR) continue;
            double pf = EnchantPrestige.factor(data, e) * e.milestonePower(data.enchant(e.id()));
            double[] d = com.ascendinggens.enchant.AscendMechanics.devour(st, e.id(), roll.units, e.mech().spread(), e.power() * pf, now);
            roll.units = Math.max(0, roll.units + d[0]);
            if (d[1] > 0) { roll.bigProcs.add(e.name()); roll.hits.add(Hit.units(e, d[1], "<#7E57C2>the void releases")); roll.procs.add(e.name()); }
        }
        // creation and destruction: alternating families empower this action's procs
        for (Enchant e : owned) {
            if (e.kind() != EnchantKind.DUALITY) continue;
            boolean destruction = false, creation = false;
            double procUnits = 0;
            for (Hit h : roll.hits) {
                if (h.enchant() == e) continue;
                destruction |= DESTRUCTIVE.contains(h.enchant().kind());
                creation |= CREATIVE.contains(h.enchant().kind());
                // jackpots, judgments and void releases are not multiplied again (no proc compounding a proc)
                EnchantKind k = h.enchant().kind();
                if (k == EnchantKind.JACKPOT || k == EnchantKind.JUDGMENT || k == EnchantKind.DEVOUR) continue;
                procUnits += h.units() + h.bonus();
            }
            int level = data.enchant(e.id());
            double mult = com.ascendinggens.enchant.AscendMechanics.duality(st, destruction, creation,
                    e.value() / 100.0 * level * EnchantPrestige.factor(data, e) * e.milestonePower(level));
            if (mult > 1 && procUnits > 0) {
                double extra = procUnits * (mult - 1);
                roll.units += extra;
                roll.hits.add(Hit.units(e, extra, "<#E0E0E0>yin and yang x" + Format.compact(mult)));
                roll.procs.add(e.name());
            }
        }
        if (!passive) com.ascendinggens.enchant.AscendMechanics.endAction(st, now);
    }

    /**
     * Phoenix Rebirth: a temporary effect of this tool that just ended may be reborn once at REBIRTH power x strength.
     * Returns the strength factor (0 = not reborn).
     */
    private double rebirth(Player player, PlayerData data, List<Enchant> owned, Live state, Enchant effect, long now) {
        for (Enchant r : owned) {
            if (r.kind() != EnchantKind.REBIRTH) continue;
            int level = data.enchant(r.id());
            if (level <= 0) continue;
            if (!com.ascendinggens.enchant.AscendMechanics.mayRebirth(state.ascend, effect.id())) return 0;
            if (ThreadLocalRandom.current().nextDouble() * 100 >= r.chanceAt(level)) {
                com.ascendinggens.enchant.AscendMechanics.clearRebirth(state.ascend, effect.id());
                return 0;
            }
            double factor = r.power() * EnchantPrestige.factor(data, r) * r.milestonePower(level);
            long ms = (long) (Math.max(1, r.durationAt(level)) * 1000);
            if (effect.kind() == EnchantKind.CHARGE) state.eventUntil.put(effect.id(), now + ms);
            else if (effect.mech().actions() > 0) state.overActions.put(effect.id(), (int) Math.round(effect.durationAt(data.enchant(effect.id()))));
            else state.overUntil.put(effect.id(), now + ms);
            state.rebornBoost.put(effect.id(), factor);
            eventStarted(player, data, r, factor, r.durationAt(level));
            if (plugin.techniques() != null) {
                plugin.techniques().onAction(player, List.of(new com.ascendinggens.technique.bukkit.Techniques.Fired(r.id(), factor, 0)), null, false);
            }
            return factor;
        }
        return 0;
    }

    /** Rewards this tool never pays per block, only through its enchants: Shards everywhere, Tokens on the hoe (25A). */
    private static boolean procOnly(ToolMode mode, Reward r) {
        return r == Reward.SHARDS || (mode == ToolMode.HOE && r == Reward.TOKENS);
    }

    /**
     * 25A: what one unit of a reward is worth for this tool. The hoe's Token enchants are worth your selected ORE's
     * Tokens (their power is 4/10 of the matching pickaxe enchant, so they pay 4/10 of what mining would).
     */
    private double unitBase(PlayerData data, ToolMode mode, Tier tier, Reward r) {
        if (mode == ToolMode.HOE && r == Reward.TOKENS) return base(plugin.selectors().selected(data, ToolMode.PICKAXE), r);
        return base(tier, r);
    }

    /** Economy overhaul: one DISCOVERY unit = what that currency's own activity pays you per action (your selection). */
    private double discoveryUnit(PlayerData data, Reward r) {
        return switch (r) {
            case TOKENS, SHARDS -> base(plugin.selectors().selected(data, ToolMode.PICKAXE), r);
            case XP -> base(plugin.selectors().selected(data, ToolMode.HOE), r);
            case PEARLS -> base(plugin.selectors().selected(data, ToolMode.ROD), r);
            default -> 0;
        };
    }

    /** One unit of this reward for this tool right now (the enchant menu's "per proc" line). */
    public double unitWorth(PlayerData data, ToolMode mode, Reward r) {
        return unitBase(data, mode, plugin.selectors().selected(data, mode), r);
    }

    /** Worth of one DISCOVERY unit for this reward (menus). */
    public double discoveryWorth(PlayerData data, Reward r) {
        return discoveryUnit(data, r);
    }

    /**
     * 19C: works out what each proc added and hands it to ProcMessages. Blasts / layers / extra catches add units of
     * every reward this ore/crop/fish gives (not Shards, which only come from Shard enchants); bonus procs add units
     * of their own reward; a proc multiplier is worth what it added on top (as if it came last). Every other multi
     * (enchants, perk, prestige, pets, boosters ...) is included, so the numbers are what really landed.
     */
    private void procMessages(Player player, PlayerData data, ToolMode mode, Roll roll, Map<Reward, Value> values, double xpScale) {
        if (roll.hits.isEmpty()) return;
        for (Hit h : roll.hits) {
            if (!procLines.wants(data, h.enchant())) continue;
            Map<Reward, Double> got = new EnumMap<>(Reward.class);
            for (Map.Entry<Reward, Value> entry : values.entrySet()) {
                Reward r = entry.getKey();
                Value v = entry.getValue();
                double unitWorth = v.base() * v.multi() * v.procMulti() * (r == Reward.XP ? xpScale : 1);
                double amount = 0;
                if (h.units() > 0 && !procOnly(mode, r) && r != Reward.CREDITS) amount += unitWorth * h.units();
                if (h.bonusReward() == r) amount += unitWorth * h.bonus();
                if (h.flatReward() == r) amount += h.flat() * v.multi();
                if (h.multiplier() > 1 && r != Reward.CREDITS) {
                    double m = roll.multiplier;
                    double without = r == Reward.XP && xpScale != 1 ? 1 + (m / h.multiplier() - 1) * xpScale : m / h.multiplier();
                    amount += v.base() * v.units() * v.multi() * (v.procMulti() - without);
                }
                if (amount > 0) got.put(r, amount);
            }
            // Credit procs: the Credits are a flat number that nothing multiplies
            if (h.flatReward() == Reward.CREDITS && !got.containsKey(Reward.CREDITS)) got.put(Reward.CREDITS, h.flat());
            procLines.add(player, h.enchant(), got, h.note());
        }
    }

    /**
     * What one unit of this reward is worth at this ore/crop/fish. Crops have no Shard value of their own
     * (Shards only come from Shard enchants), so Shard procs use gameplay.yml shards.per-crop, growing by
     * shards.tier-growth for every crop tier. (Before 15A this was 0, so Shard procs paid nothing.)
     */
    private double base(Tier tier, Reward r) {
        double v = tier.reward(r);
        if (r == Reward.SHARDS && v <= 0) {
            var g = plugin.gameplay();
            v = g.shardsPerCrop * Math.pow(g.shardsTierGrowth, Math.max(0, tier.number() - 1));
        }
        return v;
    }

    private void rollProcs(Player player, PlayerData data, Mods mods, Tier tier, Roll roll, Area area, List<Enchant> procs,
                           Live state, long now, double ampD, double ampT, double ampJ) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double boostCap = plugin.enchants().boostCap();
        boolean visualBlast = false;
        for (Enchant e : procs) {
            int level = data.enchant(e.id());
            boolean credits = e.reward() == Reward.CREDITS;
            // 16A: Credit enchants stay at their own tiny chance (1 in 10,000 at max): perks don't boost them
            double chance = EnchantMath.boosted(e.chanceAt(level), credits ? 1 : mods.procMultiplier(), e.capAt(level), boostCap);
            double pf = EnchantPrestige.factor(data, e) * e.milestonePower(level);
            if (e.kind() == EnchantKind.JACKPOT) {
                long misses = state.misses.getOrDefault(e.id(), 0L);
                double c = EnchantMath.jackpotChance(chance / 100.0, misses, e.pityAt(level), e.mech().pityMax());
                if (random.nextDouble() >= c) {
                    state.misses.put(e.id(), misses + 1);
                    continue;
                }
                state.misses.put(e.id(), 0L);
                int times = 1 + e.repeats(level);
                double units = e.power() * pf * ampJ * times * Math.max(1, roll.baseUnits);
                roll.units += units;
                roll.bigProcs.add(e.name());
                roll.hits.add(Hit.units(e, units, "<gold><bold>JACKPOT</bold> <gold>x" + Format.compact(e.power() * pf * ampJ)
                        + (times > 1 ? " <yellow>twice" : "")));
                roll.procs.add(e.name());
                jackpot(player, data, e, e.power() * pf * ampJ * times);
                continue;
            }
            if (random.nextDouble() * 100 >= chance) continue;

            switch (e.kind()) {
                // destruction is virtual: it pays a number of blocks; the area only shows (bounded) particles / blocks
                case EXPLOSION -> {
                    int times = 1 + e.repeats(level);
                    // area harvesting: the blast pays for the blocks that are really there for you
                    double fill = area == null ? 1 : area.fill(Math.max(1, Math.min(6, e.radiusAt(level))));
                    double units = e.blastBlocks(level) * pf * ampD * times * fill;
                    if (area != null && !visualBlast && animates(player, e)) {
                        area.explode(Math.min(4, Math.max(1, e.radiusAt(level))));
                        visualBlast = true;
                    }
                    roll.units += units;
                    roll.hits.add(Hit.units(e, units, times > 1 ? "<#FF8A3D>x" + times + " detonation" : null));
                    echoCandidate(roll, roll.hits.get(roll.hits.size() - 1), units);
                }
                case LAYER -> {
                    // directional harvesting: the slash / sweep pays for the unbroken blocks in the line you face
                    int length = e.mode() == ToolMode.HOE ? 4 * Math.max(1, e.tier()) : (int) Math.max(4, e.mech().radius() > 0 ? e.mech().radius() : 24);
                    double units = e.power() * pf * ampD * (area == null ? 1 : area.line(length));
                    if (area != null && animates(player, e)) area.layer(e.mode() == ToolMode.HOE ? 4 * Math.max(1, e.tier()) : 1);
                    roll.units += units;
                    roll.bigProcs.add(e.name());
                    roll.hits.add(Hit.units(e, units));
                    echoCandidate(roll, roll.hits.get(roll.hits.size() - 1), units);
                }
                case CHAIN -> {
                    // bounded cascade: each link sets off the next with `spread` chance, never more than linksAt
                    int max = e.linksAt(level), links = 1;
                    double q = e.spreadAt(level);
                    while (links < max && random.nextDouble() < q) links++;
                    double units = e.power() * pf * ampD * links;
                    if (area != null && !visualBlast && animates(player, e)) {
                        area.explode(Math.min(3, 1 + links / 4));
                        visualBlast = true;
                    }
                    roll.units += units;
                    if (links >= 4) roll.bigProcs.add(e.name() + " x" + links);
                    roll.hits.add(Hit.units(e, units, "<#FF6E40>x" + links + " chain"));
                    echoCandidate(roll, roll.hits.get(roll.hits.size() - 1), units);
                }
                case MULTIPLIER -> {
                    roll.multiplier *= e.power();
                    roll.bigProcs.add(e.name() + " x" + Format.compact(e.power()));
                    roll.hits.add(new Hit(e, 0, null, 0, null, 0, e.power(), "<#FFD740>(x" + Format.compact(e.power()) + " multi)"));
                }
                case MULTI_CATCH -> {
                    double units = e.power() * pf;
                    roll.units += units;
                    roll.hits.add(Hit.units(e, units));
                    echoCandidate(roll, roll.hits.get(roll.hits.size() - 1), units);
                }
                case PROC_BONUS -> {
                    if (credits) {
                        // 16A: Credits are the store currency: 1-10 at random, never scaled by anything
                        var g = plugin.gameplay();
                        int amount = random.nextInt(g.creditProcMin, g.creditProcMax + 1);
                        roll.flat.merge(Reward.CREDITS, (double) amount, Double::sum);
                        roll.bigProcs.add("+" + amount + " Celestial Jade");
                        roll.hits.add(new Hit(e, 0, null, 0, Reward.CREDITS, amount, 1, null));
                    } else if (e.flat()) {
                        roll.flat.merge(e.reward(), e.power() * tier.number(), Double::sum);
                        roll.hits.add(new Hit(e, 0, null, 0, e.reward(), e.power() * tier.number(), 1, null));
                    } else {
                        double extra = e.power() * pf; // 12C prestige + milestones
                        roll.extraUnits.merge(e.reward(), extra, Double::sum);
                        Hit h = new Hit(e, 0, e.reward(), extra, null, 0, 1, null);
                        roll.hits.add(h);
                        echoCandidate(roll, h, extra);
                    }
                }
                case DISCOVERY -> {
                    double found = e.power() * pf;
                    if (e.reward() != null) roll.discovery.merge(e.reward(), found, Double::sum);
                    roll.hits.add(Hit.note(e, "<#FFD54F>found " + (e.reward() == null ? "treasure" : e.reward().displayName()) + "!"));
                }
                case OVERCHARGE -> {
                    // refresh, never stack: the timer (or action count) goes back to full
                    double strength = 1 + (e.power() * pf - 1) * ampT;
                    boolean wasRunning;
                    if (e.mech().actions() > 0) {
                        wasRunning = state.overActions.getOrDefault(e.id(), 0) > 0;
                        state.overActions.put(e.id(), (int) Math.round(e.durationAt(level)));
                    } else {
                        Long until = state.overUntil.get(e.id());
                        wasRunning = until != null && until > now;
                        state.overUntil.put(e.id(), now + (long) (e.durationAt(level) * 1000));
                    }
                    if (!wasRunning) {
                        roll.temp *= strength; // it boosts this action too
                        roll.bigProcs.add(e.name());
                        eventStarted(player, data, e, strength, e.durationAt(level));
                    }
                    roll.hits.add(Hit.note(e, wasRunning ? "<#FFEA00>refreshed" : "<#FFEA00>x" + Format.compact(strength) + " for "
                            + Format.compact(e.durationAt(level)) + (e.mech().actions() > 0 ? " actions" : "s")));
                }
                // ---- AscendingGens proc mechanics
                case HUNT -> {
                    com.ascendinggens.enchant.AscendMechanics.huntProc(state.ascend, e.id(), Math.max(1, e.linksAt(level)), (int) Math.max(1, e.mech().actions()));
                    roll.hits.add(Hit.note(e, "<#B0BEC5>a spirit wolf joins the hunt (" + state.ascend.wolves(e.id()) + ")"));
                }
                case DEVOUR -> {
                    if (!com.ascendinggens.enchant.AscendMechanics.devourProc(state.ascend, e.id(), (int) Math.max(1, e.mech().actions()), now, 120_000L)) continue;
                    roll.bigProcs.add(e.name());
                    roll.hits.add(Hit.note(e, "<#7E57C2>the void opens for " + (int) e.mech().actions() + " actions"));
                }
                case JUDGMENT -> {
                    int realm = plugin.realms() == null ? 0 : plugin.realms().of(data).realmIndex();
                    double units = e.power() * pf * ampJ * (1 + realm) * Math.max(1, roll.baseUnits);
                    roll.units += units;
                    roll.bigProcs.add(e.name());
                    roll.hits.add(Hit.units(e, units, "<#FFF3C4>judgment x" + Format.compact(e.power() * pf * ampJ * (1 + realm))));
                }
                case BLOSSOM -> {
                    com.ascendinggens.enchant.AscendMechanics.blossomProc(state.ascend, e.id(), (int) Math.max(1, e.mech().actions()), Math.max(1, e.linksAt(level)));
                    roll.hits.add(Hit.note(e, "<#F6B6CF>a blossom takes root"));
                }
                case JADE -> {
                    double energy = e.power() * pf;
                    if (plugin.runes() != null) plugin.runes().grantEnergy(player, energy);
                    roll.hits.add(Hit.note(e, "<#3FCB8E>+" + Format.compact(energy) + " rune energy"));
                }
                // ---- AscendingGens: interactions with other systems (none of them pays through this roll)
                case PULSE -> {
                    // generator interaction: extra production cycles for your Domain, paid by the Domain's own path
                    long ready = state.ascend.pulseAt.getOrDefault(e.id(), 0L);
                    if (now < ready) continue;
                    int cycles = (int) Math.max(1, Math.min(20, e.mech().actions()));
                    if (plugin.islands() == null || !plugin.islands().pulse(player.getUniqueId(), cycles)) continue;
                    state.ascend.pulseAt.put(e.id(), now + (long) (Math.max(1, e.mech().duration()) * 1000));
                    roll.hits.add(Hit.note(e, "<#9CCC65>your Domain surges: +" + cycles + " production cycles"));
                }
                case CATALYST -> {
                    // mutation interaction: a temporary, capped mutation_chance bonus
                    if (plugin.mutations() == null) continue;
                    double bonus = e.value() / 100.0 * pf;
                    plugin.mutations().catalyze(player.getUniqueId(), bonus, now + (long) (Math.max(1, e.mech().duration()) * 1000));
                    roll.hits.add(Hit.note(e, "<#9B7BFF>your generators stir: +" + Format.compact(bonus * 100) + "% mutation chance for "
                            + Format.compact(e.mech().duration()) + "s"));
                }
                case BOND -> {
                    // companion interaction: the next abilities come sooner, and a little Spirit Essence
                    if (plugin.companions() == null) continue;
                    if (!plugin.companions().bond(player, (int) Math.max(1, e.mech().actions()), Math.max(0, e.mech().duration()))) continue;
                    if (plugin.essence() != null && e.power() > 0) plugin.essence().add(player.getUniqueId(), e.power());
                    roll.hits.add(Hit.note(e, "<#4DB6AC>your companions answer the bond"));
                }
                case CHARM -> {
                    // rarity control: the next catches are at least the target rarity (AutoFishing applies it)
                    state.ascend.charmLeft = (int) Math.max(1, e.mech().actions());
                    state.ascend.charmFloor = e.mech().target() == null ? "RARE" : e.mech().target().toUpperCase(java.util.Locale.ROOT);
                    roll.hits.add(Hit.note(e, "<#80DEEA>the water is charmed: " + state.ascend.charmLeft + " catches at least "
                            + state.ascend.charmFloor.charAt(0) + state.ascend.charmFloor.substring(1).toLowerCase(java.util.Locale.ROOT)));
                }
                // 16A: Charity (giving other players your rewards) is gone; old yml entries do nothing
                case CHARITY -> { continue; }
                case KEY_FINDER -> {
                    List<String> keys = e.keysAt(level);
                    String keyId = pickKey(keys, random);
                    var key = keyId == null ? null : plugin.crates().key(keyId);
                    if (key == null) continue;
                    long amount = Math.max(1, Math.round(e.power()));
                    plugin.crates().give(data, key, amount);
                    roll.bigProcs.add("+" + amount + " " + key.name());
                    roll.hits.add(Hit.note(e, "<white>+" + amount + " " + key.styled() + (amount == 1 ? " Key" : " Keys")));
                }
                // OVERLOAD (pre-overhaul) is retired: an old enchants.yml entry does nothing
                default -> { continue; }
            }
            roll.procs.add(e.name());
        }
    }

    /**
     * Siren's Charm (CHARM): raises a catch's rarity to the charm's floor while charges are left, using one charge.
     * Called by AutoFishing right after it rolls the rarity.
     */
    public FishRarity charmed(Player player, FishRarity rolled) {
        Live st = live.get(player.getUniqueId());
        if (st == null || st.ascend.charmLeft <= 0 || st.ascend.charmFloor == null) return rolled;
        st.ascend.charmLeft--;
        try {
            FishRarity floor = FishRarity.valueOf(st.ascend.charmFloor);
            return rolled.ordinal() < floor.ordinal() ? floor : rolled;
        } catch (IllegalArgumentException e) {
            return rolled;
        }
    }

    /** The area particles and sounds are part of an enchant's animation (the enchant menu can switch it off). */
    private boolean animates(Player player, Enchant e) {
        return plugin.fx() == null || plugin.fx().prefs(player.getUniqueId()).animates(e.id());
    }

    private static void echoCandidate(Roll roll, Hit hit, double size) {
        if (size > roll.echoSize) {
            roll.echoSize = size;
            roll.echoable = hit;
        }
    }

    /** KEY_FINDER: better keys are rolled rarer (weights 8 / 4 / 2 / 1 ... from worst to best unlocked). */
    private static String pickKey(List<String> keys, ThreadLocalRandom random) {
        if (keys.isEmpty()) return null;
        double total = 0;
        double[] w = new double[keys.size()];
        for (int i = 0; i < w.length; i++) {
            w[i] = Math.pow(0.5, i);
            total += w[i];
        }
        double r = random.nextDouble() * total;
        for (int i = 0; i < w.length; i++) {
            r -= w[i];
            if (r < 0) return keys.get(i);
        }
        return keys.get(keys.size() - 1);
    }

    // ------------------------------------------------------------------ feedback

    /** A title + sound when an OVERCHARGE / CHARGE effect starts (toggle ENCHANT_EVENTS, enchants.yml feedback.event-titles). */
    private void eventStarted(Player player, PlayerData data, Enchant e, double strength, double duration) {
        if (!plugin.enchants().feedback("event-titles") || !data.on(Toggle.ENCHANT_EVENTS)) return;
        boolean ultimate = e.kind() == EnchantKind.CHARGE && e.tier() >= 5;
        player.playSound(player.getLocation(), ultimate ? Sound.ENTITY_WITHER_SPAWN : Sound.BLOCK_BEACON_ACTIVATE,
                ultimate ? 0.4f : 0.7f, ultimate ? 1.6f : 1.4f);
        player.showTitle(net.kyori.adventure.title.Title.title(
                Text.parse(e.mark() + " <bold>" + e.name().toUpperCase(java.util.Locale.ROOT)),
                Text.parse("<gray>Rewards <white>x" + Format.compact(strength) + " <gray>for <white>" + Format.compact(duration)
                        + (e.mech().actions() > 0 ? " actions" : "s")),
                net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(100), java.time.Duration.ofMillis(1200),
                        java.time.Duration.ofMillis(300))));
    }

    /** A personal jackpot title, plus a server announcement for big ones (toggle JACKPOT_BROADCASTS). */
    private void jackpot(Player player, PlayerData data, Enchant e, double times) {
        if (data.on(Toggle.PROC_SOUNDS)) player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
        if (data.on(Toggle.ENCHANT_EVENTS)) {
            player.showTitle(net.kyori.adventure.title.Title.title(Text.parse("<gradient:#FFD740:#FF6D00><bold>JACKPOT!"),
                    Text.parse(e.mark() + " <white>" + e.name() + " <gray>paid <gold>x" + Format.compact(times))));
        }
        if (plugin.enchants().feedback("jackpot-broadcast") && times >= plugin.enchants().feedbackNumber("jackpot-broadcast-min-power", 1000)) {
            com.abyssalgens.util.Notify.broadcast(plugin, Toggle.JACKPOT_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                            + "<#5EE6B0><player> <gray>hit a <gradient:#FFD740:#FF6D00><bold>JACKPOT</bold></gradient> <gray>with "
                            + e.mark() + " <white><name> <gray>(<gold>x<x></gold>)!",
                    Text.ph("player", player.getName()), Text.ph("name", e.name()), Text.ph("x", Format.compact(times))));
        }
    }

    private void feedback(Player player, PlayerData data, Map<Reward, Double> gained, Roll roll) {
        boolean sounds = data.on(Toggle.PROC_SOUNDS);
        if (!roll.bigProcs.isEmpty()) {
            if (sounds) player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 1.8f);
            // (19C: the chat line for procs is ProcMessages now, with what every enchant gave)
        } else if (!roll.procs.isEmpty() && sounds) {
            player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1.4f);
        }
        if (!plugin.gameplay().actionbar || !data.on(Toggle.ACTION_BAR)) return;
        // at most one action bar every 3 ticks per player (AFK pads and fast mining pay many times a second);
        // one with procs always shows
        int now = Bukkit.getCurrentTick();
        Integer last = lastBar.get(player.getUniqueId());
        if (roll.procs.isEmpty() && last != null && now - last < 3 && now >= last) return;
        lastBar.put(player.getUniqueId(), now);
        // 28A: built straight from components (this runs many times a second per player): only a fishing / AFK tag
        // (and what follows it, in case the tag leaves a style open) still goes through MiniMessage
        net.kyori.adventure.text.TextComponent.Builder bar = net.kyori.adventure.text.Component.text();
        boolean empty = true;
        for (Map.Entry<Reward, Double> e : gained.entrySet()) {
            Reward r = e.getKey();
            if (!empty) bar.append(SPACES);
            bar.append(net.kyori.adventure.text.Component.text("+" + Format.compact(e.getValue()) + " " + r.symbol(), color(r)));
            empty = false;
        }
        String momentum = roll.momentum > 1.0001 ? "⚡x" + Format.compact(Math.floor(roll.momentum * 100) / 100) : null;
        // economy overhaul: running OVERCHARGE / CHARGE effects
        String effects = roll.effects.isEmpty() ? null : "▲" + String.join(" ▲", roll.effects);
        if (roll.tag != null && !roll.tag.isEmpty()) {
            StringBuilder rest = new StringBuilder(roll.tag);
            if (momentum != null) rest.append("  <#FF9E40>").append(momentum);
            if (effects != null) rest.append("  <#FFEA00>").append(effects);
            if (!roll.procs.isEmpty()) {
                rest.append("  <dark_gray>[<#B388FF>").append(String.join("<dark_gray>, <#B388FF>", roll.procs)).append("<dark_gray>]");
            }
            if (!empty) bar.append(SPACES);
            bar.append(Text.parseFresh(rest.toString()));
        } else {
            if (momentum != null) {
                if (!empty) bar.append(SPACES);
                bar.append(net.kyori.adventure.text.Component.text(momentum, MOMENTUM));
                empty = false;
            }
            if (effects != null) {
                if (!empty) bar.append(SPACES);
                bar.append(net.kyori.adventure.text.Component.text(effects, EFFECT));
                empty = false;
            }
            if (!roll.procs.isEmpty()) {
                if (!empty) bar.append(SPACES);
                bar.append(net.kyori.adventure.text.Component.text("[", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY));
                for (int i = 0; i < roll.procs.size(); i++) {
                    if (i > 0) bar.append(net.kyori.adventure.text.Component.text(", ", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY));
                    bar.append(Text.parse("<#B388FF>" + roll.procs.get(i))); // enchant names are fixed text: parsed once
                }
                bar.append(net.kyori.adventure.text.Component.text("]", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY));
            }
        }
        player.sendActionBar(bar.build());
    }

    private static final net.kyori.adventure.text.Component SPACES = net.kyori.adventure.text.Component.text("  ");
    private static final net.kyori.adventure.text.format.TextColor MOMENTUM = net.kyori.adventure.text.format.TextColor.color(0xFF9E40);
    private static final net.kyori.adventure.text.format.TextColor EFFECT = net.kyori.adventure.text.format.TextColor.color(0xFFEA00);
    private final Map<Reward, net.kyori.adventure.text.format.TextColor> colors = new EnumMap<>(Reward.class);

    /** The colour in a reward's tag ("<#3DDC84>" or a named colour). */
    private net.kyori.adventure.text.format.TextColor color(Reward r) {
        return colors.computeIfAbsent(r, k -> {
            String tag = k.tag();
            String inner = tag.length() > 2 ? tag.substring(1, tag.length() - 1) : "";
            net.kyori.adventure.text.format.TextColor c = net.kyori.adventure.text.format.TextColor.fromHexString(inner);
            if (c == null) c = net.kyori.adventure.text.format.NamedTextColor.NAMES.value(inner);
            return c != null ? c : net.kyori.adventure.text.format.NamedTextColor.WHITE;
        });
    }
}
