package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.enchant.Enchant;
import com.abyssalgens.enchant.EnchantKind;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Turns one action (a mined block, a harvested crop, a caught fish) into rewards:
 *   base (selected tier) x units x enchant boosts x every global multi x proc multipliers, plus bonus procs.
 */
public final class RewardEngine {

    /** Something that can break/harvest extra blocks for EXPLOSION and LAYER procs. Returns extra units. */
    public interface Area {
        int explode(int radius);
        int layer(int power);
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

    private static final class Roll {
        double units;
        /** Units before any proc added to them. */
        double baseUnits;
        double multiplier = 1;
        double charity;
        boolean overload;
        double momentum = 1;
        String tag;
        final Map<Reward, Double> extraUnits = new EnumMap<>(Reward.class);
        final Map<Reward, Double> flat = new EnumMap<>(Reward.class);
        final List<String> procs = new ArrayList<>();
        final List<String> bigProcs = new ArrayList<>();
        /** 19C: every proc and what it added, to show how much each enchant gave. */
        final List<Hit> hits = new ArrayList<>();
    }

    /**
     * 19C: one proc. units = ore/crop/fish units added (blasts, layers, extra catches), bonus = extra units of one
     * reward, flat = a fixed amount of one reward, multiplier = a proc multiplier (1 = none), note = text instead.
     */
    private record Hit(Enchant enchant, double units, Reward bonusReward, double bonus, Reward flatReward, double flat,
                       double multiplier, String note) {
        static Hit units(Enchant e, double units) { return new Hit(e, units, null, 0, null, 0, 1, null); }
        static Hit note(Enchant e, String note) { return new Hit(e, 0, null, 0, null, 0, 1, note); }
    }

    /** 19C: what one unit / one flat point of a reward was worth in this roll. */
    private record Value(double base, double multi, double procMulti, double units) { }

    private final AbyssalGens plugin;
    private final Map<java.util.UUID, Integer> lastBar = new java.util.HashMap<>();
    private final ProcMessages procLines;

    public RewardEngine(AbyssalGens plugin) {
        this.plugin = plugin;
        this.procLines = new ProcMessages(plugin);
    }

    /** 19C: the per-enchant proc chat lines. */
    public ProcMessages procLines() { return procLines; }

    public Mods mods(PlayerData data, ToolMode mode) {
        Map<Reward, Double> boost = new EnumMap<>(Reward.class);
        double lure = 0;
        double discount = 0;
        for (Enchant e : plugin.enchants().enchants(mode)) {
            int level = data.enchant(e.id());
            if (level <= 0) continue;
            switch (e.kind()) {
                case BOOST -> boost.merge(e.reward(), 1 + e.value() * level / 100.0
                        * com.abyssalgens.enchant.EnchantPrestige.factor(data, e), (a, b) -> a * b); // 12C: +25%/prestige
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

    public void reward(Player player, PlayerData data, ToolMode mode, int baseUnits, Area area) {
        reward(player, data, mode, baseUnits, area, 1, 1, null);
    }

    /**
     * allMulti multiplies every reward (fishing events), pearlMulti only Pearls (the hotspot);
     * tag is extra text for the action bar. Returns what was paid out.
     */
    public Map<Reward, Double> reward(Player player, PlayerData data, ToolMode mode, int baseUnits, Area area,
                       double allMulti, double pearlMulti, String tag) {
        return reward(player, data, mode, baseUnits, area, allMulti, pearlMulti, tag, 1);
    }

    /** procFactor multiplies every enchant's proc chance (AFK zone upgrade: up to x2). */
    public Map<Reward, Double> reward(Player player, PlayerData data, ToolMode mode, int baseUnits, Area area,
                       double allMulti, double pearlMulti, String tag, double procFactor) {
        Tier tier = plugin.selectors().selected(data, mode);
        Mods mods = mods(data, mode);
        var abilities = plugin.abilities();
        if (abilities != null) {
            abilities.onUse(player, data, mode);               // 17A: auto-fires the equipped ability when ready
            procFactor *= abilities.procFactor(player, mode);  // Dragon Fury
        }
        if (procFactor != 1) {
            mods = new Mods(mods.boost(), mods.procMultiplier() * procFactor, mods.radius(), mods.extraCatch(),
                    mods.lure(), mods.discount());
        }
        Roll roll = new Roll();
        roll.units = baseUnits + (mode == ToolMode.ROD ? mods.extraCatch() : 0);
        roll.baseUnits = roll.units;

        List<Enchant> procs = new ArrayList<>();
        for (Enchant e : plugin.enchants().enchants(mode)) {
            if (e.kind().proc() && data.enchant(e.id()) > 0) procs.add(e);
        }
        rollProcs(procs, data, mods, tier, roll, area, true);
        if (roll.overload) rollProcs(procs, data, mods, tier, roll, area, false);

        // ---- momentum (this tool's main reward only) ----
        plugin.momentum().tick(player.getUniqueId(), mode);
        Enchant momentumEnchant = plugin.enchants().momentum(mode);
        double momentum = plugin.momentum().multiplier(data, player.getUniqueId(), mode);
        Reward momentumReward = momentumEnchant == null ? null : momentumEnchant.reward();
        roll.momentum = momentum;
        roll.tag = tag;

        // ---- totals ----
        Map<Reward, Double> gained = new EnumMap<>(Reward.class);
        Map<Reward, Value> values = new EnumMap<>(Reward.class);
        double xpScale = plugin.gameplay().enchantXpScale;
        for (Reward r : Reward.values()) {
            // Phase 11: Shards only come from the Shard enchants (no base Shards per crop/ore);
            // 25A: the same for Tokens on the hoe (only its Token enchants pay them)
            double units = (procOnly(mode, r) ? 0 : roll.units) + roll.extraUnits.getOrDefault(r, 0.0);
            double procMulti = roll.multiplier;
            if (r == Reward.XP && xpScale != 1) {
                // 15A: XP from enchant procs (blasts, layers, bonus procs) is scaled down a lot
                double procUnits = Math.max(0, roll.units - roll.baseUnits) + roll.extraUnits.getOrDefault(r, 0.0);
                units = roll.baseUnits + procUnits * xpScale;
                procMulti = 1 + (roll.multiplier - 1) * xpScale;
            }
            // everything multiplies: enchants x perk x prestige x rank x pets x passes x proc multipliers
            double multi = r == Reward.CREDITS ? 1 : mods.factor(r) * plugin.multipliers().total(data, r);
            if (r == momentumReward) multi *= momentum;
            if (r != Reward.CREDITS) multi *= allMulti;
            if (r != Reward.CREDITS && abilities != null) multi *= abilities.rewardMulti(player, mode, r); // 17A boosters
            if (r == Reward.PEARLS) multi *= pearlMulti;
            double unit = unitBase(data, mode, tier, r);
            double amount = unit * units * multi * procMulti
                    + roll.flat.getOrDefault(r, 0.0) * multi;
            if (amount > 0) gained.put(r, amount);
            values.put(r, new Value(unit, multi, procMulti, units));
        }
        for (Map.Entry<Reward, Double> e : gained.entrySet()) {
            Currency c = e.getKey().currency();
            if (c != null) data.add(c, e.getValue());
        }
        data.addStat(mode, (long) roll.units);
        if (mode == ToolMode.PICKAXE && plugin.rings() != null) plugin.rings().onMine(player, data); // 25B: 1 in 2,500 finds a ring
        plugin.leveling().addXp(player, data, gained.getOrDefault(Reward.XP, 0.0));

        plugin.summary().record(player, gained, roll.procs);
        feedback(player, data, gained, roll);
        procMessages(player, data, mode, roll, values, xpScale);
        return gained;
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

    /** One unit of this reward for this tool right now (the enchant menu's "per proc" line). */
    public double unitWorth(PlayerData data, ToolMode mode, Reward r) {
        return unitBase(data, mode, plugin.selectors().selected(data, mode), r);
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

    private void rollProcs(List<Enchant> procs, PlayerData data, Mods mods, Tier tier, Roll roll,
                           Area area, boolean first) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (Enchant e : procs) {
            if (!first && e.kind() == EnchantKind.OVERLOAD) continue;
            boolean credits = e.reward() == Reward.CREDITS;
            // 16A: Credit enchants stay at their own tiny chance (1 in 10,000 at max): perks don't boost them
            double chance = e.chanceAt(data.enchant(e.id())) * (credits ? 1 : mods.procMultiplier());
            if (random.nextDouble() * 100 >= chance) continue;

            switch (e.kind()) {
                // Phase 7B: blasts and layers are virtual and pay a fixed power x your ore/crop reward
                // (the area is only used for the particles and sound)
                case EXPLOSION -> {
                    if (area != null) area.explode(Math.min(5, e.tier()));
                    roll.units += e.power();
                    roll.hits.add(Hit.units(e, e.power()));
                }
                case LAYER -> {
                    if (area != null) area.layer(e.mode() == ToolMode.HOE ? 4 * e.tier() : 1);
                    roll.units += e.power();
                    roll.bigProcs.add(e.name());
                    roll.hits.add(Hit.units(e, e.power()));
                }
                case MULTIPLIER -> {
                    roll.multiplier *= e.power();
                    roll.bigProcs.add(e.name() + " x" + Format.compact(e.power()));
                    roll.hits.add(new Hit(e, 0, null, 0, null, 0, e.power(), "<#FFD740>(x" + Format.compact(e.power()) + " multi)"));
                }
                case MULTI_CATCH -> {
                    roll.units += e.power();
                    roll.hits.add(Hit.units(e, e.power()));
                }
                case PROC_BONUS -> {
                    if (credits) {
                        // 16A: Credits are the store currency: 1-10 at random, never scaled by anything
                        var g = plugin.gameplay();
                        int amount = random.nextInt(g.creditProcMin, g.creditProcMax + 1);
                        roll.flat.merge(Reward.CREDITS, (double) amount, Double::sum);
                        roll.bigProcs.add("+" + amount + " Credit" + (amount == 1 ? "" : "s"));
                        roll.hits.add(new Hit(e, 0, null, 0, Reward.CREDITS, amount, 1, null));
                    } else if (e.flat()) {
                        roll.flat.merge(e.reward(), e.power() * tier.number(), Double::sum);
                        roll.hits.add(new Hit(e, 0, null, 0, e.reward(), e.power() * tier.number(), 1, null));
                    } else {
                        double extra = e.power() * com.abyssalgens.enchant.EnchantPrestige.factor(data, e); // 12C
                        roll.extraUnits.merge(e.reward(), extra, Double::sum);
                        roll.hits.add(new Hit(e, 0, e.reward(), extra, null, 0, 1, null));
                    }
                }
                // 16A: Charity (giving other players your rewards) is gone; old yml entries do nothing
                case CHARITY -> { continue; }
                case KEY_FINDER -> {
                    var key = plugin.crates().key(e.key());
                    if (key == null) continue;
                    long amount = Math.max(1, Math.round(e.power()));
                    plugin.crates().give(data, key, amount);
                    roll.bigProcs.add("+" + amount + " " + key.name());
                    roll.hits.add(Hit.note(e, "<white>+" + amount + " " + key.styled() + (amount == 1 ? " Key" : " Keys")));
                }
                case OVERLOAD -> {
                    roll.overload = true;
                    roll.bigProcs.add(e.name());
                    roll.hits.add(Hit.note(e, "<gray>rolled every enchant again!"));
                }
                default -> { }
            }
            roll.procs.add(e.name());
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
        if (roll.tag != null && !roll.tag.isEmpty()) {
            StringBuilder rest = new StringBuilder(roll.tag);
            if (momentum != null) rest.append("  <#FF9E40>").append(momentum);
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
