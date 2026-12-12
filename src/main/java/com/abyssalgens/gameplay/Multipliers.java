package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every global multiplier (prestige, rank, pets, gamepasses, boosters ...). All sources MULTIPLY together:
 * x2 prestige and x3 rank = x6. Omnitool enchant/perk boosts multiply on top of this (see RewardEngine).
 * Later systems register themselves with {@link #register(Source)}.
 *
 * <p>AscendingGens: the totals are now worked out by the central {@link com.ascendinggens.modifier.ModifierEngine}.
 * Every legacy {@link Source} is registered as one MULTIPLICATIVE modifier, so the result is the same product as
 * before. New progression systems (runes, bloodlines, artefacts ...) register a
 * {@link com.ascendinggens.modifier.ModifierProvider} on {@link #engine()} instead, and normally use ADDITIVE modifiers
 * in their own group (see docs/ARCHITECTURE.md, "Modifier framework").
 */
public final class Multipliers {

    /** One named source. Return 1 when it gives nothing for that reward. */
    public interface Source {
        String name();
        double get(PlayerData data, Reward reward);
    }

    private final AbyssalGens plugin;
    private final List<Source> sources = new ArrayList<>();
    /** AscendingGens: the central modifier engine (stat ids are the lower-case Reward names, e.g. "money"). */
    private final com.ascendinggens.modifier.ModifierEngine<PlayerData> engine =
            new com.ascendinggens.modifier.ModifierEngine<>(d -> null);

    /** The modifier stat id of a legacy reward. */
    public static String stat(Reward reward) {
        return reward.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The central modifier engine. New systems register providers here. */
    public com.ascendinggens.modifier.ModifierEngine<PlayerData> engine() {
        return engine;
    }

    public Multipliers(AbyssalGens plugin) {
        this.plugin = plugin;
        register(new Source() {
            @Override public String name() { return "Prestige"; }
            @Override public double get(PlayerData data, Reward reward) {
                if (reward == Reward.CREDITS || reward == Reward.SHARDS) return 1;
                return plugin.leveling().prestigeMultiplier(data.prestige());
            }
        });
        register(new Source() {
            @Override public String name() { return "Admin"; }
            @Override public double get(PlayerData data, Reward reward) { return data.adminMulti(reward); }
        });
        register(new Source() {
            @Override public String name() { return "Permissions"; }
            @Override public double get(PlayerData data, Reward reward) { return nodeMulti(data, reward); }
        });
    }

    // ------------------------------------------------------------------ permission multis

    /** The node prefix: abyssalgens.multi.<money|tokens|pearls|xp|shards|all>.<multi>, e.g. abyssalgens.multi.money.2 or .1.5 */
    public static final String NODE = "abyssalgens.multi.";

    private record NodeCache(double[] multis, long at) {}
    private final Map<java.util.UUID, NodeCache> nodeCache = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * The multi from LuckPerms permissions (online players only): the highest abyssalgens.multi.<type>.<n> set true,
     * or abyssalgens.multi.all.<n> if that's higher. 1 when there's none. Read every 2 seconds at most.
     */
    public double nodeMulti(PlayerData data, Reward reward) {
        org.bukkit.entity.Player p = org.bukkit.Bukkit.getPlayer(data.uuid());
        if (p == null) return 1;
        long now = System.currentTimeMillis();
        NodeCache c = nodeCache.get(p.getUniqueId());
        if (c == null || now - c.at() > 2000) {
            c = new NodeCache(scan(p), now);
            nodeCache.put(p.getUniqueId(), c);
        }
        return c.multis()[reward.ordinal()];
    }

    /** Forget a player's permission multis (on quit). */
    public void forgetNodes(java.util.UUID id) { nodeCache.remove(id); }

    /** Every abyssalgens.multi node the player has set to true, the highest per reward (1 = none). */
    public static double[] scan(org.bukkit.permissions.Permissible p) {
        double[] out = new double[Reward.values().length];
        java.util.Arrays.fill(out, 1);
        double all = 1;
        for (org.bukkit.permissions.PermissionAttachmentInfo info : p.getEffectivePermissions()) {
            if (!info.getValue()) continue;
            String perm = info.getPermission().toLowerCase(java.util.Locale.ROOT);
            if (!perm.startsWith(NODE)) continue;
            String rest = perm.substring(NODE.length());
            int dot = rest.indexOf('.');
            if (dot <= 0) continue;
            double v;
            try {
                v = Double.parseDouble(rest.substring(dot + 1));
            } catch (NumberFormatException e) {
                continue;
            }
            if (!(v > 0) || Double.isInfinite(v)) continue;
            v = Math.min(v, 1_000_000);
            String type = rest.substring(0, dot);
            if (type.equals("all")) { all = Math.max(all, v); continue; }
            Reward r = switch (type) {
                case "money" -> Reward.MONEY;
                case "tokens", "token" -> Reward.TOKENS;
                case "pearls", "pearl" -> Reward.PEARLS;
                case "xp" -> Reward.XP;
                case "shards", "shard" -> Reward.SHARDS;
                default -> null;
            };
            if (r != null) out[r.ordinal()] = Math.max(out[r.ordinal()], v);
        }
        for (Reward r : new Reward[]{Reward.MONEY, Reward.TOKENS, Reward.PEARLS, Reward.XP, Reward.SHARDS}) {
            out[r.ordinal()] = Math.max(out[r.ordinal()], all);
        }
        return out;
    }

    public void register(Source source) {
        sources.add(source);
        // AscendingGens: each legacy source is one multiplicative modifier, so the product is unchanged.
        engine.register((data, stat, activity, out) -> {
            Reward r = REWARD_BY_STAT.get(stat);
            if (r == null) return;
            out.accept(new com.ascendinggens.modifier.Modifier("legacy:" + source.name(), "legacy:" + source.name(),
                    stat, com.ascendinggens.modifier.Activity.ANY, com.ascendinggens.modifier.Operation.MULTIPLICATIVE,
                    null, source.get(data, r), 0));
        });
    }

    private static final Map<String, Reward> REWARD_BY_STAT = new java.util.HashMap<>();
    static {
        for (Reward r : Reward.values()) REWARD_BY_STAT.put(stat(r), r);
    }

    public List<Source> sources() {
        return Collections.unmodifiableList(sources);
    }

    /** How long a player's totals are reused (ticks). Purchases show up within this time. */
    private static final int CACHE_TICKS = 10;

    /** Per player: every reward's total, worked out at tick `at`. */
    private static final class Cached {
        final double[] totals = new double[Reward.values().length];
        int at;
        boolean filled; // false until the first compute (Integer.MIN_VALUE as "never" overflowed in now - at)
    }

    private final Map<PlayerData, Cached> cache = new java.util.WeakHashMap<>();

    /**
     * Product of every source for this reward. Rewards, the sidebar and the tab list ask for this many
     * times a second, so the totals are worked out at most once every half a second per player.
     */
    public double total(PlayerData data, Reward reward) {
        if (!org.bukkit.Bukkit.isPrimaryThread()) return compute(data, reward);
        int now = org.bukkit.Bukkit.getCurrentTick();
        Cached c = cache.computeIfAbsent(data, d -> new Cached());
        if (!c.filled || now - c.at >= CACHE_TICKS || now < c.at) {
            for (Reward r : Reward.values()) c.totals[r.ordinal()] = compute(data, r);
            c.at = now;
            c.filled = true;
        }
        return c.totals[reward.ordinal()];
    }

    /**
     * AscendingGens: personal temporary bonuses that must not price stored generator drops (a 60 s bonus would
     * otherwise apply to a collector stockpiled for days): the Lotus of Eternity, the tribulation blessing, crate
     * potions. Server-wide global boosters still count (a shared event).
     */
    public static final java.util.Set<String> NOT_FOR_SALES = java.util.Set.of("lotus", "blessing", "legacy:Potions");

    /** The money multiplier for selling generator drops (collector, auto-sell, /sell): {@link #NOT_FOR_SALES} left out. */
    public double saleTotal(PlayerData data) {
        return engine.factorWithout(data, stat(Reward.MONEY), com.ascendinggens.modifier.Activity.ANY, System.currentTimeMillis(), NOT_FOR_SALES);
    }

    /** Forget a player's cached totals (after a purchase, so the new multi shows at once). */
    public void invalidate(PlayerData data) {
        cache.remove(data);
        statCache.remove(data);
    }

    private final Map<PlayerData, Map<String, double[]>> statCache = new java.util.WeakHashMap<>();

    /**
     * AscendingGens: the factor of any engine stat (docs/STATS.md), cached for CACHE_TICKS per player on the main
     * thread (hot paths ask for several stats on every action). Off the main thread it is computed directly.
     */
    public double stat(PlayerData data, String stat) {
        if (!org.bukkit.Bukkit.isPrimaryThread()) return engine.factor(data, stat, com.ascendinggens.modifier.Activity.ANY, System.currentTimeMillis());
        int now = org.bukkit.Bukkit.getCurrentTick();
        Map<String, double[]> m = statCache.computeIfAbsent(data, d -> new java.util.HashMap<>());
        double[] c = m.get(stat);
        if (c == null || now - (int) c[1] >= CACHE_TICKS || now < (int) c[1]) {
            c = new double[]{engine.factor(data, stat, com.ascendinggens.modifier.Activity.ANY, System.currentTimeMillis()), now};
            m.put(stat, c);
        }
        return c[0];
    }

    private double compute(PlayerData data, Reward reward) {
        return engine.factor(data, stat(reward), com.ascendinggens.modifier.Activity.ANY, System.currentTimeMillis());
    }

    /** Each source's value for this reward, in order (for /multi). */
    public Map<String, Double> breakdown(PlayerData data, Reward reward) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (Source s : sources) out.put(s.name(), s.get(data, reward));
        return out;
    }
}
