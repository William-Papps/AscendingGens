package com.abyssalgens.tool;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Multipliers;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * tools.yml: 10 tools (skins) per Omnitool mode, 5 tiers each, bought with Money.
 * Each tier bought is one "level"; the level gives a global multiplier (pickaxe = Tokens,
 * hoe = Money + XP, rod = Pearls) registered as the "Tools" multiplier source.
 */
public final class ToolUpgrades {

    public static final int TIERS_PER_TOOL = 5;

    /** stage: which of the tool's 5 upgrade levels this look is (41: each has its own 3D model), 0 = not set. */
    public record Skin(int index, String name, String color, Material material, String model, int stage) {
        public Skin(int index, String name, String color, Material material, String model) { this(index, name, color, material, model, 0); }
        public String styled() { return "<" + color + "><bold>" + name + "</bold></" + color + ">"; }
        /** Same tool and same upgrade level. */
        public boolean sameLook(Skin o) { return o != null && index == o.index && stage == o.stage; }
    }

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private final Map<ToolMode, List<Skin>> skins = new EnumMap<>(ToolMode.class);
    private final Map<ToolMode, Map<Reward, Double>> perLevel = new EnumMap<>(ToolMode.class);
    private double baseCost;
    private double costGrowth;
    private double maxCost;                  // 27B: the last upgrade costs this (0 = use cost-growth as written)
    private final Map<ToolMode, Double> growth = new EnumMap<>(ToolMode.class);
    // 27B: Ascend
    private double ascendBonus = 0.25, ascendCostMulti = 2;
    // 41: tools.yml models with a 3D model per upgrade level (tool-looks.yml in the jar, made by resourcepack/pets/ToolGen.java)
    private final java.util.Set<String> staged = new java.util.HashSet<>();

    public ToolUpgrades(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "tools.yml");
        plugin.multipliers().register(new Multipliers.Source() {
            @Override public String name() { return "Tools"; }
            @Override public double get(PlayerData data, Reward reward) {
                double m = 1;
                boolean boosted = false;
                for (ToolMode mode : ToolMode.values()) {
                    m *= multi(mode, data.toolLevel(mode), reward);
                    boosted |= perLevel.get(mode).containsKey(reward);
                }
                // 27B: every Ascend makes the whole tool buff 25% stronger
                return boosted ? m * ascendMulti(data) : m;
            }
        });
    }

    public void load() {
        skins.clear();
        perLevel.clear();
        growth.clear();
        YamlConfiguration y = file.loadVersioned();
        baseCost = Math.max(1, y.getDouble("settings.base-cost", 1000));
        costGrowth = Math.max(1, y.getDouble("settings.cost-growth", 2.9));
        maxCost = Math.max(0, y.getDouble("settings.max-cost", 0));
        ascendBonus = Math.max(0, y.getDouble("ascend.bonus-per-ascend", 0.25));
        ascendCostMulti = Math.max(1, y.getDouble("ascend.cost-multiplier", 2));
        loadStaged();
        for (ToolMode mode : ToolMode.values()) {
            Map<Reward, Double> m = new EnumMap<>(Reward.class);
            var s = y.getConfigurationSection("settings." + mode.key());
            if (s != null) {
                for (String key : s.getKeys(false)) {
                    Reward r = Reward.parse(key);
                    if (r != null) m.put(r, Math.max(1, s.getDouble(key)));
                }
            }
            perLevel.put(mode, m);

            List<Skin> list = new ArrayList<>();
            for (Map<?, ?> e : y.getMapList(mode.key())) {
                Material mat = Material.matchMaterial(String.valueOf(e.get("material")));
                if (mat == null || !mat.isItem()) mat = mode.material();
                if (mode == ToolMode.ROD) mat = Material.FISHING_ROD; // must stay a rod to cast
                Object model = e.get("model");
                // custom-models.yml (resourcepack/custom/tools) wins over tools.yml
                String custom = plugin.models() == null ? null : plugin.models().tool(mode, list.size());
                list.add(new Skin(list.size(), String.valueOf(e.get("name")),
                        e.containsKey("color") ? String.valueOf(e.get("color")) : "#FFFFFF", mat,
                        custom != null ? custom : model == null ? null : String.valueOf(model)));
            }
            if (list.isEmpty()) list.add(new Skin(0, mode.display(), "#FFFFFF", mode.material(), null));
            skins.put(mode, Collections.unmodifiableList(list));
            // 27B: with max-cost set, the growth is whatever makes the last upgrade cost exactly max-cost
            int max = list.size() * TIERS_PER_TOOL;
            growth.put(mode, maxCost > baseCost && max > 1 ? Math.pow(maxCost / baseCost, 1.0 / (max - 1)) : costGrowth);
        }
    }

    // ------------------------------------------------------------------ levels

    public List<Skin> skins(ToolMode mode) { return skins.get(mode); }
    public int maxLevel(ToolMode mode) { return skins(mode).size() * TIERS_PER_TOOL; }

    /** The tool you're on at this level (level 0 = the first tool, nothing bought yet). */
    public int skinIndex(ToolMode mode, int level) {
        if (level <= 0) return 0;
        return Math.min(skins(mode).size() - 1, (level - 1) / TIERS_PER_TOOL);
    }

    /** Tiers bought on the current tool: 0-5. */
    public int tierOn(ToolMode mode, int level) {
        if (level <= 0) return 0;
        return (level - 1) % TIERS_PER_TOOL + 1;
    }

    /** Money for buying level `level` (1-based) of this tool, before Ascends. */
    public double basePrice(ToolMode mode, int level) {
        return baseCost * Math.pow(growth.getOrDefault(mode, costGrowth), level - 1);
    }

    /** Money for buying level `level` (1-based): x2 for every Ascend (27B). */
    public double price(PlayerData data, ToolMode mode, int level) {
        return basePrice(mode, level) * ascendCostFactor(data.toolAscends());
    }

    // ------------------------------------------------------------------ 27B: Ascend

    public double ascendCostFactor(int ascends) { return Math.pow(ascendCostMulti, ascends); }
    public double ascendCostMulti() { return ascendCostMulti; }
    public double ascendBonus() { return ascendBonus; }

    /** The whole tool buff x this: 1 + 25% per Ascend (3 Ascends = x1.75). */
    public double ascendMulti(PlayerData data) { return 1 + ascendBonus * data.toolAscends(); }
    public double ascendMulti(int ascends) { return 1 + ascendBonus * ascends; }

    /** True when every tool (pickaxe, hoe, rod) is fully upgraded. */
    public boolean canAscend(PlayerData data) {
        for (ToolMode m : ToolMode.values()) if (data.toolLevel(m) < maxLevel(m)) return false;
        return true;
    }

    /** Money to buy every upgrade of every tool from 0 at this many Ascends. */
    public double maxAllCost(int ascends) {
        double total = 0;
        for (ToolMode m : ToolMode.values()) for (int l = 1; l <= maxLevel(m); l++) total += basePrice(m, l);
        return total * ascendCostFactor(ascends);
    }

    /** Money still needed to max every tool from where this player is now. */
    public double remainingCost(PlayerData data) {
        double total = 0;
        for (ToolMode m : ToolMode.values()) for (int l = data.toolLevel(m) + 1; l <= maxLevel(m); l++) total += price(data, m, l);
        return total;
    }

    /** Resets every tool to level 0 (and its look) for +1 Ascend. False if not every tool is maxed. */
    public boolean ascend(PlayerData data) {
        if (!canAscend(data)) return false;
        for (ToolMode m : ToolMode.values()) {
            data.toolLevel(m, 0);
            data.toolSkin(m, -1);
        }
        for (ToolMode m : ToolMode.values()) data.toolStage(m, 0);
        data.toolAscends(data.toolAscends() + 1);
        plugin.multipliers().invalidate(data);
        return true;
    }

    public double multi(ToolMode mode, int level, Reward reward) {
        Double per = perLevel.get(mode).get(reward);
        return per == null ? 1 : Math.pow(per, level);
    }

    /** The rewards this mode boosts, e.g. [MONEY, XP] for the hoe. */
    public List<Reward> boosts(ToolMode mode) {
        return List.copyOf(perLevel.get(mode).keySet());
    }

    /** Buys up to `count` levels. Returns how many were bought. */
    public int buy(PlayerData data, ToolMode mode, int count) {
        int bought = 0;
        while (bought < count) {
            int next = data.toolLevel(mode) + 1;
            if (next > maxLevel(mode) || !data.take(Currency.MONEY, price(data, mode, next))) break;
            data.toolLevel(mode, next);
            bought++;
        }
        // 41: wearing the newest tool follows the newest level
        if (bought > 0 && data.toolSkin(mode) < 0) data.toolStage(mode, 0);
        return bought;
    }

    /** How many levels in a row the player's Money pays for right now. */
    public int affordable(PlayerData data, ToolMode mode) {
        double money = data.get(Currency.MONEY);
        int n = 0;
        for (int lvl = data.toolLevel(mode) + 1; lvl <= maxLevel(mode); lvl++) {
            double p = price(data, mode, lvl);
            if (money < p) break;
            money -= p;
            n++;
        }
        return n;
    }

    /** "I" .. "V" for a tier. */
    public static String roman(int tier) {
        return switch (tier) {
            case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V";
            default -> String.valueOf(tier);
        };
    }

    // ------------------------------------------------------------------ looks

    /**
     * Skin the player's Omnitool wears in this mode, at the upgrade level whose look it shows:
     * the newest level bought, or the one picked in the upgrade menu (an older tool shows its top level).
     */
    public Skin worn(PlayerData data, ToolMode mode) {
        int level = data.toolLevel(mode);
        int newest = skinIndex(mode, level);
        int chosen = data.toolSkin(mode);
        int index = chosen >= 0 && chosen <= newest ? chosen : newest;
        int top = index == newest ? Math.max(1, tierOn(mode, level)) : TIERS_PER_TOOL;
        int pick = data.toolStage(mode);
        return staged(skins(mode).get(index), pick >= 1 && pick <= top ? pick : top);
    }

    /** The look of upgrade level `lvl` (1-based): its tool with that level's own model. */
    public Skin look(ToolMode mode, int lvl) {
        return staged(skins(mode).get(skinIndex(mode, lvl)), Math.max(1, tierOn(mode, lvl)));
    }

    /** The highest level of this tool the player can wear: the newest level bought, or 5 for an older tool. */
    public int topStage(PlayerData data, ToolMode mode, int index) {
        int level = data.toolLevel(mode);
        return index == skinIndex(mode, level) ? Math.max(1, tierOn(mode, level)) : TIERS_PER_TOOL;
    }

    /** The skin at an upgrade level (1-5), on that level's 3D model when the pack has one. */
    public Skin staged(Skin skin, int stage) {
        String model = skin.model();
        if (model != null && staged.contains(model) && plugin.getConfig().getBoolean("resource-pack.tool-level-models", true)) {
            int s = Math.max(1, Math.min(TIERS_PER_TOOL, stage));
            String ns = model.substring(0, model.indexOf(':'));
            String path = model.substring(model.indexOf(':') + 1);
            // inherited looks live under abyssal:tool3d/; AscendingGens' own 3D tools (art/tools) stage in place:
            // ascending:tools/<theme>_<tool> -> ascending:tools/<theme>_<tool>_<tier>
            model = "abyssal".equals(ns) ? "abyssal:tool3d/" + path + "_" + s : ns + ":" + path + "_" + s;
        }
        return new Skin(skin.index(), skin.name(), skin.color(), skin.material(), model, stage);
    }

    private void loadStaged() {
        staged.clear();
        try (java.io.InputStream in = plugin.getResource("tool-looks.yml")) {
            if (in == null) return;
            YamlConfiguration y = YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            staged.addAll(y.getStringList("staged"));
        } catch (java.io.IOException e) {
            plugin.getLogger().warning("Couldn't read tool-looks.yml: " + e.getMessage());
        }
    }

    /** An item that looks like this skin. */
    public ItemStack item(Skin skin) {
        ItemStack item = new ItemStack(skin.material());
        // resource pack models only when the pack is on, or players without it see a missing-model cube
        boolean packModel = skin.model() != null && !skin.model().startsWith("minecraft:");
        boolean packOn = plugin.getConfig().getBoolean("resource-pack.enabled", false);
        if (skin.model() != null && !skin.model().isBlank() && (!packModel || packOn)) {
            // also sets custom model data for 1.20.6-1.21.3 clients; a bad key keeps the normal look
            com.abyssalgens.util.CustomModels.setModel(item, skin.model());
        }
        return item;
    }
}
