package com.abyssalgens.enchant;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.tool.ToolMode;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Loads enchants.yml. (Perks live in com.abyssalgens.perk.) */
public final class EnchantRegistry {

    public static final int TIERS = 5;
    public static final int PER_TIER = 10;
    /** The "Keys" tab: Key Finder enchants live here (tier 6). */
    public static final int KEYS_TIER = 6;

    private final AbyssalGens plugin;
    private final ConfigFile enchantFile;
    private final Map<ToolMode, List<Enchant>> enchants = new EnumMap<>(ToolMode.class);
    private final Map<String, Enchant> enchantById = new HashMap<>();
    private final Map<ToolMode, Enchant> momentum = new EnumMap<>(ToolMode.class);
    private double maxProcChance = 2.5;
    private double momentumResetMinutes = 5;

    public EnchantRegistry(AbyssalGens plugin) {
        this.plugin = plugin;
        this.enchantFile = new ConfigFile(plugin, "enchants.yml");
    }

    public void load() {
        enchants.clear();
        enchantById.clear();
        momentum.clear();
        YamlConfiguration enchantYaml = enchantFile.loadVersioned();
        maxProcChance = Math.max(0, enchantYaml.getDouble("max-proc-chance", 2.5));
        momentumResetMinutes = Math.max(0.1, enchantYaml.getDouble("momentum-reset-minutes", 5));

        for (ToolMode mode : ToolMode.values()) {
            List<Enchant> list = new ArrayList<>();
            int[] perTier = new int[KEYS_TIER + 1];
            int index = 0;
            for (Map<?, ?> map : enchantYaml.getMapList(mode.key())) {
                String kindName = String.valueOf(map.get("kind"));
                boolean special = "MOMENTUM".equalsIgnoreCase(kindName) || "KEY_FINDER".equalsIgnoreCase(kindName);
                Enchant enchant = parseEnchant(mode, map, special ? 0 : Math.min(TIERS, index++ / PER_TIER + 1));
                if (enchant == null) continue;
                if (enchantById.containsKey(enchant.id())) {
                    plugin.getLogger().warning("Duplicate enchant id '" + enchant.id() + "' - skipped.");
                    continue;
                }
                // Momentum sits in Tier 2 (8A); keep a quick lookup for the reward engine
                if (enchant.kind() == EnchantKind.MOMENTUM) momentum.put(mode, enchant);
                if (enchant.tier() > 0 && perTier[enchant.tier()] >= PER_TIER) {
                    plugin.getLogger().warning("Tier " + enchant.tier() + " of " + mode.key() + " already has "
                            + PER_TIER + " enchants - '" + enchant.id() + "' skipped.");
                    continue;
                }
                perTier[enchant.tier()]++;
                list.add(enchant);
                enchantById.put(enchant.id(), enchant);
            }
            // 14A: inside a tier, enchants are sorted by kind so every tier of every tool looks the same
            list.sort(java.util.Comparator.comparingInt(Enchant::tier).thenComparingInt(EnchantRegistry::slotRank));
            enchants.put(mode, Collections.unmodifiableList(list));
        }
        plugin.getLogger().info("Loaded " + enchantById.size() + " enchants.");
    }

    /** 20A: the potion-effect enchants that were removed: id -> {level 1 price, inc}. */
    private static final Map<String, double[]> RETIRED = Map.of(
            "haste", new double[]{2500, 1.5},
            "swiftness", new double[]{2500, 1.0},
            "fleet_foot", new double[]{2500, 1.0},
            "spring_step", new double[]{530000, 1.0},
            "dolphins_grace", new double[]{53000, 0.02},
            "conduit_core", new double[]{2.0E16, 0.02},
            "conduit_blessing", new double[]{7.3E15, 0.02});

    /**
     * 20A: takes away levels of the removed potion-effect enchants and pays back the Tokens they cost.
     * Returns the Tokens paid back (0 if the player had none of them).
     */
    public double refundRetired(com.abyssalgens.data.PlayerData data) {
        double refund = 0;
        for (Map.Entry<String, double[]> e : RETIRED.entrySet()) {
            if (enchantById.containsKey(e.getKey())) continue; // still in someone's custom enchants.yml
            int level = data.enchant(e.getKey());
            if (level <= 0) continue;
            double cost = e.getValue()[0], inc = e.getValue()[1];
            refund += cost * level + cost * inc * (level * (level - 1) / 2.0);
            data.enchant(e.getKey(), 0);
        }
        // set(), not add(): a refund isn't "earned" (island top)
        if (refund > 0) data.set(com.abyssalgens.currency.Currency.TOKENS, data.get(com.abyssalgens.currency.Currency.TOKENS) + refund);
        return refund;
    }

    public List<Enchant> enchants(ToolMode mode) { return enchants.getOrDefault(mode, List.of()); }

    /** The enchants of one tier, in file order (at most 8). */
    public List<Enchant> enchants(ToolMode mode, int tier) {
        List<Enchant> out = new ArrayList<>();
        for (Enchant e : enchants(mode)) if (e.tier() == tier) out.add(e);
        return out;
    }
    public Enchant enchant(String id) { return enchantById.get(id); }
    /** The Momentum enchant of this tool, or null. */
    public Enchant momentum(ToolMode mode) { return momentum.get(mode); }
    public double maxProcChance() { return maxProcChance; }
    public double momentumResetMinutes() { return momentumResetMinutes; }

    /** Menu order inside a tier: boosts, bonus procs, area procs, multipliers, then the rest. Key Finder last. */
    private static int slotRank(Enchant e) {
        return switch (e.kind()) {
            case BOOST -> 0;
            case PROC_BONUS -> e.reward() == com.abyssalgens.currency.Reward.CREDITS ? 2 : 1;
            case EXPLOSION, MULTI_CATCH -> 3;
            case LAYER -> 4;
            case MULTIPLIER -> 5;
            case LURE -> 6;
            case OVERLOAD, CHARITY, DISCOUNT -> 8;
            case MOMENTUM -> 9;
            case KEY_FINDER -> 10;
        };
    }

    // ------------------------------------------------------------------

    private Enchant parseEnchant(ToolMode mode, Map<?, ?> map, int defaultTier) {
        String id = str(map, "id", null);
        EnchantKind kind;
        try {
            kind = EnchantKind.valueOf(str(map, "kind", "").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Enchant '" + id + "' has an unknown kind: " + map.get("kind"));
            return null;
        }
        if (id == null) return null;

        Reward reward = Reward.parse(str(map, "reward", null));
        if ((kind == EnchantKind.BOOST || kind == EnchantKind.PROC_BONUS || kind == EnchantKind.MOMENTUM) && reward == null) {
            plugin.getLogger().warning("Enchant '" + id + "' needs a reward.");
            return null;
        }
        Material icon = Material.matchMaterial(str(map, "icon", ""));
        if (icon == null) icon = EnchantIcons.get(id);
        if (icon == null) icon = defaultIcon(kind, reward);

        // 14A: Momentum has its own button (tier 0); Key Finders sit inside the tiers (old files: Keys tab)
        // Momentum now sits in Tier 1's free 9th spot (no longer its own button at the bottom)
        int tier = kind == EnchantKind.MOMENTUM ? 1
                : kind == EnchantKind.KEY_FINDER ? (map.get("tier") instanceof Number n ? Math.max(1, Math.min(TIERS, n.intValue())) : KEYS_TIER)
                : Math.max(1, Math.min(TIERS, (int) num(map, "tier", defaultTier)));
        // no proc can ever go over max-proc-chance (2.5%)
        double cap = Math.min(maxProcChance, num(map, "cap", maxProcChance));
        return new Enchant(id, str(map, "name", id), mode, tier, kind, reward,
                (int) num(map, "max", 1000), num(map, "cost", 100), num(map, "inc", 0.02),
                num(map, "value", 0), num(map, "chance", 0), cap, num(map, "power", 1),
                Boolean.TRUE.equals(map.get("flat")), (int) num(map, "prestige", 0), icon,
                str(map, "key", null), str(map, "type", null), str(map, "desc", null),
                str(map, "symbol", EnchantSymbols.get(id, kind)));
    }

    private static Material defaultIcon(EnchantKind kind, Reward reward) {
        if (reward != null && kind == EnchantKind.BOOST) {
            return switch (reward) {
                case TOKENS -> Material.PRISMARINE_CRYSTALS;
                case MONEY -> Material.GOLD_INGOT;
                case PEARLS -> Material.ENDER_PEARL;
                case SHARDS -> Material.QUARTZ;
                case CREDITS -> Material.NETHER_STAR;
                case XP -> Material.EXPERIENCE_BOTTLE;
            };
        }
        if (reward != null && kind == EnchantKind.PROC_BONUS) {
            return switch (reward) {
                case TOKENS -> Material.AMETHYST_SHARD;
                case MONEY -> Material.GOLD_NUGGET;
                case PEARLS -> Material.AMETHYST_CLUSTER;
                case SHARDS -> Material.ECHO_SHARD;
                case CREDITS -> Material.NETHER_STAR;
                case XP -> Material.LAPIS_LAZULI;
            };
        }
        return kind.defaultIcon();
    }

    private static String str(Map<?, ?> map, String key, String fallback) {
        Object value = map.get(key);
        return value != null ? String.valueOf(value) : fallback;
    }

    private static double num(Map<?, ?> map, String key, double fallback) {
        return map.get(key) instanceof Number n ? n.doubleValue() : fallback;
    }
}
