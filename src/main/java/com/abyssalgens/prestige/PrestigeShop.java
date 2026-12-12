package com.abyssalgens.prestige;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Multipliers;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * prestigeshop.yml: permanent multipliers bought with Prestige Points (1 per prestige).
 * Registered as the "Prestige Shop" multiplier source.
 */
public final class PrestigeShop {

    /**
     * Each level ADDS perLevel to the multi (0.025 = +x0.025 per level, so level 250 = x7.25).
     * Level n+1 costs baseCost + costStep for every costEvery levels already bought (1, 1 ... 2, 2 ... ).
     */
    public record Upgrade(String id, String name, Reward reward, Material icon, String color, int slot,
                          double perLevel, int maxLevel, double baseCost, double costStep, int costEvery,
                          boolean enchant) {
        /** ENCHANT upgrades: +% Enchant Multi (added to every tool's proc chance) at this level. */
        public double bonus(int level) {
            return perLevel * level;
        }

        /** Prestige Points for going from `level` to `level + 1`. */
        public long cost(int level) {
            return (long) Math.ceil(baseCost + costStep * (level / Math.max(1, costEvery)));
        }

        /** Phase 14A: additive, every level adds perLevel (0.025 -> level 250 = x7.25). */
        public double multi(int level) {
            return 1 + perLevel * level;
        }
    }

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private List<Upgrade> upgrades = List.of();

    public PrestigeShop(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "prestigeshop.yml");
        plugin.multipliers().register(new Multipliers.Source() {
            @Override public String name() { return "Ascension Shop"; }
            @Override public double get(PlayerData data, Reward reward) {
                double m = 1;
                for (Upgrade u : upgrades) if (u.reward() == reward) m *= u.multi(level(data, u));
                return m;
            }
        });
    }

    public void load() {
        YamlConfiguration y = file.loadVersioned();
        List<Upgrade> list = new ArrayList<>();
        ConfigurationSection section = y.getConfigurationSection("upgrades");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection s = section.getConfigurationSection(id);
                if (s == null) continue;
                boolean enchant = s.getString("type", "MULTI").equalsIgnoreCase("ENCHANT");
                Reward reward = enchant ? null : Reward.parse(s.getString("reward"));
                if (!enchant && (reward == null || reward == Reward.CREDITS)) {
                    plugin.getLogger().warning("prestigeshop.yml: '" + id + "' needs reward MONEY, TOKENS, PEARLS, XP or SHARDS (or type: ENCHANT).");
                    continue;
                }
                int maxLevel = Math.max(1, s.getInt("max-level", 250));
                // per level: max-multi spreads a total over every level (x3 at 250 = x1.0044 each),
                // max-bonus (ENCHANT) spreads a total % (75% at 250 = +0.3% each)
                double perLevel;
                if (enchant) perLevel = Math.max(0, s.getDouble("max-bonus", 75)) / maxLevel;
                else if (s.contains("max-multi")) perLevel = (Math.max(1, s.getDouble("max-multi")) - 1) / maxLevel;
                else if (s.contains("add-per-level")) perLevel = Math.max(0, s.getDouble("add-per-level"));
                else perLevel = Math.max(0, s.getDouble("multi-per-level", 1.025) - 1); // old key: 1.025 -> +0.025
                Material icon = Material.matchMaterial(s.getString("icon", ""));
                list.add(new Upgrade(id, s.getString("name", id), reward, icon == null ? Material.NETHER_STAR : icon,
                        s.getString("color", "#FFFFFF"), s.getInt("slot", 11 + list.size() * 2),
                        perLevel, maxLevel,
                        Math.max(1, s.getDouble("base-cost", 1)), Math.max(0, s.getDouble("cost-step", 1)),
                        Math.max(1, s.getInt("cost-every", 10)), enchant));
            }
        }
        upgrades = Collections.unmodifiableList(list);
    }

    public List<Upgrade> upgrades() { return upgrades; }

    /** Enchant Multi % from ENCHANT upgrades (added to every tool's proc chance, like perks). */
    public double enchantBonus(PlayerData data) {
        double bonus = 0;
        for (Upgrade u : upgrades) if (u.enchant()) bonus += u.bonus(level(data, u));
        return bonus;
    }

    public int level(PlayerData data, Upgrade u) {
        return Math.min(u.maxLevel(), data.prestigeShop(u.id()));
    }

    /** Prestige Points spent on this upgrade so far. */
    public long spent(PlayerData data, Upgrade u) {
        long sum = 0;
        int level = level(data, u);
        for (int l = 0; l < level; l++) sum += u.cost(l);
        return sum;
    }

    /** Points spent over every upgrade. */
    public long spent(PlayerData data) {
        long sum = 0;
        for (Upgrade u : upgrades) sum += spent(data, u);
        return sum;
    }

    /** Resets every upgrade to level 0 and gives all the points back. Returns the points refunded. */
    public long reset(PlayerData data) {
        long refund = spent(data);
        for (Upgrade u : upgrades) data.prestigeShop(u.id(), 0);
        if (refund > 0) data.prestigePoints(data.prestigePoints() + refund);
        return refund;
    }

    /** Buys up to `amount` levels; returns how many were bought. */
    public int buy(PlayerData data, Upgrade u, int amount) {
        int bought = 0;
        while (bought < amount) {
            int level = level(data, u);
            if (level >= u.maxLevel()) break;
            long cost = u.cost(level);
            if (data.prestigePoints() < cost) break;
            data.prestigePoints(data.prestigePoints() - cost);
            data.prestigeShop(u.id(), level + 1);
            bought++;
        }
        return bought;
    }
}
