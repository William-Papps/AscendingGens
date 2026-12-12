package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.tool.ToolMode;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Ore / Crop / Fish tiers from selectors.yml. */
public final class Selectors {

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private final Map<ToolMode, List<Tier>> tiers = new EnumMap<>(ToolMode.class);

    public Selectors(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "selectors.yml");
    }

    public void load() {
        tiers.clear();
        YamlConfiguration yaml = file.loadVersioned();
        for (ToolMode mode : ToolMode.values()) {
            List<Tier> list = new ArrayList<>();
            ConfigurationSection section = yaml.getConfigurationSection(mode.selectorKey());
            if (section != null) {
                for (String id : section.getKeys(false)) {
                    ConfigurationSection t = section.getConfigurationSection(id);
                    if (t == null) continue;
                    Material icon = Material.matchMaterial(t.getString("icon", "STONE"));
                    Map<Reward, Double> rewards = new EnumMap<>(Reward.class);
                    ConfigurationSection r = t.getConfigurationSection("rewards");
                    if (r != null) {
                        for (String key : r.getKeys(false)) {
                            Reward reward = Reward.parse(key);
                            if (reward != null) rewards.put(reward, r.getDouble(key));
                        }
                    }
                    // 12A: mining never gives XP (farming is for XP, mining for Tokens)
                    if (mode == ToolMode.PICKAXE) rewards.remove(Reward.XP);
                    // 14A: farming never gives Tokens, and crops never pay Shards by themselves (only Shard enchants)
                    if (mode == ToolMode.HOE) {
                        rewards.remove(Reward.TOKENS);
                        rewards.remove(Reward.SHARDS);
                    }
                    // 14A: ores and crops pay less (gameplay.yml selectors.reward-scale)
                    if (mode != ToolMode.ROD) rewards.replaceAll((k, v) -> v * plugin.gameplay().selectorScale);
                    if (icon == null) icon = Material.STONE;
                    Material block = Material.matchMaterial(t.getString("block", ""));
                    if (block == null && mode != ToolMode.ROD && icon.isBlock()) block = icon;
                    if (block != null && !block.isBlock()) block = null;
                    list.add(new Tier(id, t.getString("name", id), icon, block, t.getString("zone"),
                            t.getInt("prestige"), list.size() + 1, Collections.unmodifiableMap(rewards)));
                }
            }
            if (list.isEmpty()) {
                plugin.getLogger().warning("No " + mode.selectorKey() + " tiers in selectors.yml - using a placeholder.");
                list.add(new Tier("default", "Default", Material.STONE, null, null, 0, 1,
                        Map.of(mode == ToolMode.HOE ? Reward.XP : mode == ToolMode.ROD ? Reward.PEARLS : Reward.TOKENS, 1.0)));
            }
            tiers.put(mode, Collections.unmodifiableList(list));
        }
    }

    public List<Tier> tiers(ToolMode mode) {
        return tiers.get(mode);
    }

    public boolean unlocked(PlayerData data, Tier tier) {
        return data.prestige() >= tier.prestige();
    }

    /** The tier the player has selected, falling back to the best one they have unlocked. */
    public Tier selected(PlayerData data, ToolMode mode) {
        List<Tier> list = tiers(mode);
        String id = data.selected(mode);
        Tier best = list.get(0);
        for (Tier tier : list) {
            if (!unlocked(data, tier)) continue;
            if (tier.id().equals(id)) return tier;
            best = tier;
        }
        return id == null ? list.get(0) : best;
    }
}
