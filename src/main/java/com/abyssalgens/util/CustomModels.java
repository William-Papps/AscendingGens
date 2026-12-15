package com.abyssalgens.util;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.tool.ToolMode;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Custom resource-pack looks from plugins/AscendingGens/custom-models.yml. resourcepack/build-pack.ps1 writes this
 * file from the art in resourcepack/custom/ (tools, enchant icons, pets). Models are only used while
 * config.yml resource-pack.enabled is true, so players never see missing-model cubes when the pack is off.
 */
public final class CustomModels {

    private final AbyssalGens plugin;
    private final File file;
    private final Map<String, String> enchants = new HashMap<>();
    private final Map<String, String> pets = new HashMap<>();
    /** "pickaxe:19" (1-based tool number) -> model. */
    private final Map<String, String> tools = new HashMap<>();

    public CustomModels(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "custom-models.yml");
        this.gui = new GuiSkins(plugin);
    }

    /** 20B: how each pet's 3D model moves and how big it is (pet-looks.yml in the jar, made by resourcepack/pets/PetGen.java). */
    public record PetLook(String move, double top, double bottom, double length, boolean glow) {
        public static final PetLook DEFAULT = new PetLook("hover", 0.5, -0.5, 1, false);
        public boolean walks() { return "walk".equals(move); }
    }

    private final Map<String, PetLook> looks = new HashMap<>();
    /** Eggs with an icon in the pack. */
    private final java.util.Set<String> eggArt = new java.util.HashSet<>();

    private void loadLooks() {
        looks.clear();
        eggArt.clear();
        try (java.io.InputStream in = plugin.getResource("pet-looks.yml")) {
            if (in == null) return;
            YamlConfiguration y = YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            for (String egg : y.getStringList("eggs")) eggArt.add(egg.toLowerCase(Locale.ROOT));
            ConfigurationSection s = y.getConfigurationSection("pets");
            if (s == null) return;
            for (String id : s.getKeys(false)) {
                ConfigurationSection p = s.getConfigurationSection(id);
                if (p == null) continue;
                looks.put(id.toLowerCase(Locale.ROOT), new PetLook(p.getString("move", "hover"), p.getDouble("top", 0.5),
                        p.getDouble("bottom", -0.5), Math.max(0.1, p.getDouble("length", 1)), p.getBoolean("glow", false)));
            }
        } catch (java.io.IOException e) {
            plugin.getLogger().warning("Couldn't read pet-looks.yml: " + e.getMessage());
        }
    }

    /** The pack has 3D art for this pet (or the server gave it its own model). */
    public boolean hasPetArt(String id) {
        return id != null && (looks.containsKey(id.toLowerCase(Locale.ROOT)) || ownPet(id) != null);
    }

    /** How the pet's model moves; defaults (hover, about 1 block) for a pet with only a custom-models.yml model. */
    public PetLook look(String id) {
        PetLook l = id == null ? null : looks.get(id.toLowerCase(Locale.ROOT));
        return l == null ? PetLook.DEFAULT : l;
    }

    /** 43: selector tiers with an Atlantis zone icon in the pack: "<ore|crop|fish>:<tier id>" -> the icon material it was made for. */
    private final Map<String, String> zoneIcons = new HashMap<>();

    private void loadZoneIcons() {
        zoneIcons.clear();
        try (java.io.InputStream in = plugin.getResource("zone-icons.yml")) {
            if (in == null) return;
            YamlConfiguration y = YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            for (String mode : y.getKeys(false)) {
                ConfigurationSection s = y.getConfigurationSection(mode);
                if (s == null) continue;
                for (String id : s.getKeys(false)) zoneIcons.put(mode + ":" + id, String.valueOf(s.getString(id)).toUpperCase(Locale.ROOT));
            }
        } catch (java.io.IOException e) {
            plugin.getLogger().warning("Couldn't read zone-icons.yml: " + e.getMessage());
        }
    }

    /**
     * 43: the selector tier's Atlantis tile abyssal:zone/<mode>/<id>_<state> (state locked / open / selected), or null with
     * the pack or resource-pack.selector-models off, or when the tier's icon was changed in selectors.yml (the menu then
     * shows the vanilla item).
     */
    public String zone(com.abyssalgens.tool.ToolMode mode, com.abyssalgens.gameplay.Tier tier, String state) {
        if (!selectorModels() || tier == null) return null;
        String made = zoneIcons.get(mode.selectorKey() + ":" + tier.id());
        if (made == null || !made.equals(tier.icon().name())) return null;
        return "abyssal:zone/" + mode.selectorKey() + "/" + tier.id() + "_" + state;
    }

    /** Whether the Ore / Crop / Fish Selector menus use the pack's tiles instead of vanilla items (off by default). */
    public boolean selectorModels() {
        return packOn() && plugin.getConfig().getBoolean("resource-pack.selector-models", false);
    }

    private final GuiSkins gui;

    /** 44: the textured menu backgrounds. */
    public GuiSkins gui() { return gui; }

    public void load() {
        loadLooks();
        loadZoneIcons();
        gui.load();
        plugin.getLogger().info("pet-looks.yml: " + looks.size() + " 3D pets, " + eggArt.size() + " egg icons, "
                + gui.size() + " menu backgrounds in the pack.");
        enchants.clear();
        pets.clear();
        tools.clear();
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        read(y.getConfigurationSection("enchants"), enchants, "");
        read(y.getConfigurationSection("pets"), pets, "");
        ConfigurationSection t = y.getConfigurationSection("tools");
        if (t != null) {
            for (String mode : t.getKeys(false)) read(t.getConfigurationSection(mode), tools, mode.toLowerCase(Locale.ROOT) + ":");
        }
        plugin.getLogger().info("custom-models.yml: " + enchants.size() + " enchant icons, " + pets.size()
                + " pets, " + tools.size() + " tool skins.");
    }

    private static void read(ConfigurationSection section, Map<String, String> into, String prefix) {
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            String value = section.getString(key);
            if (value != null && !value.isBlank()) into.put(prefix + key.toLowerCase(Locale.ROOT), value);
        }
    }

    public boolean packOn() {
        return plugin.getConfig().getBoolean("resource-pack.enabled", false);
    }

    /** custom-models.yml wins; otherwise (19B) the pack's own icon abyssal:ench_<id>. */
    public String enchant(String id) {
        if (id == null) return null;
        // AscendingGens: a delivered technique icon (assets.yml technique.<id>.icon) wins over the inherited art
        var tech = plugin.techniques() == null ? null : plugin.techniques().forEnchant(id);
        var assets = com.ascendinggens.assets.Assets.get();
        if (tech != null && assets != null && packOn()) {
            var icon = assets.catalog().item(tech.iconAsset());
            if (icon != null && icon.hasModel()) return icon.model();
        }
        String own = enchants.get(id.toLowerCase(Locale.ROOT));
        if (own != null) return own;
        return packOn() ? "abyssal:ench_" + id.toLowerCase(Locale.ROOT) : null;
    }
    /**
     * The enchant's icon with a shop badge: "ready" (you can buy a level), "max" or "locked"; null = no badge. Only the
     * pack's own shop icons (art/ui/enchant_icons.py) have these looks: any other model stays as it is.
     */
    public String enchant(String id, String badge) {
        String model = enchant(id);
        return badge != null && model != null && model.equals("abyssal:ench_" + id)
                && com.abyssalgens.enchant.EnchantIcons.SHOP_ART.contains(id) ? model + "_" + badge : model;
    }
    /** 19B: the pack's perk card abyssal:perk_<id> (null with the pack off). */
    public String perk(String id) { return id == null || !packOn() ? null : "abyssal:perk_" + id.toLowerCase(Locale.ROOT); }
    /** 19B: the pack's ability badge abyssal:ability_<id>. */
    public String ability(String id) { return id == null || !packOn() ? null : "abyssal:ability_" + id.toLowerCase(Locale.ROOT); }
    /** 19B: perk-roll menu pieces abyssal:perkui_<name> (ticket, roll, pointer_down/up, light_off, light_<rarity>). */
    public String perkUi(String name) { return !packOn() ? null : "abyssal:perkui_" + name; }
    /** A custom-models.yml override for this pet, if the server set one. */
    public String ownPet(String id) { return id == null ? null : pets.get(id.toLowerCase(Locale.ROOT)); }
    /** 20B: the pet's 3D model (custom-models.yml wins, else the pack's abyssal:pet/<id>). Used by followers. */
    public String pet(String id) {
        String own = ownPet(id);
        if (own != null) return own;
        return !packOn() || !hasPetArt(id) ? null : "abyssal:pet/" + id.toLowerCase(Locale.ROOT);
    }
    /** 20B: the pet's flat menu icon abyssal:pet/<id>_icon (an override is used as is). */
    public String petIcon(String id) {
        String own = ownPet(id);
        if (own != null) return own;
        return !packOn() || !hasPetArt(id) ? null : "abyssal:pet/" + id.toLowerCase(Locale.ROOT) + "_icon";
    }
    /** The menu icon with a badge: "on" (equipped) or "x" (marked for deletion); the plain icon for an own model. */
    public String petIcon(String id, String badge) {
        String model = petIcon(id);
        return badge == null || model == null || ownPet(id) != null ? model : model + "_" + badge;
    }
    /** 20B: an egg's painted icon abyssal:egg/<id>. */
    public String egg(String id) { return !hasEggArt(id) ? null : "abyssal:egg/" + id.toLowerCase(Locale.ROOT); }
    /** 20B: the greyed, padlocked look of an egg the player has not reached. */
    public String eggLocked(String id) { return !hasEggArt(id) ? null : "abyssal:egg/" + id.toLowerCase(Locale.ROOT) + "_locked"; }

    private boolean hasEggArt(String id) {
        return id != null && packOn() && eggArt.contains(id.toLowerCase(Locale.ROOT));
    }
    /** 20B: the 3D dragon egg on the podium at the lake. */
    public String dragonEgg() { return packOn() ? "abyssal:dragon_egg" : null; }
    /** 20B: /pets and egg menu buttons abyssal:petui_<name>. */
    public String petUi(String name) { return !packOn() ? null : "abyssal:petui_" + name; }
    /** 22A: crate potions and vouchers abyssal:crate_potion_<reward> / voucher_<name>. */
    public String crateItem(String name) { return !packOn() ? null : "abyssal:" + name; }
    private static final java.util.Set<String> KEY_ART = java.util.Set.of("common", "rare", "epic", "legendary", "abyssal", "monthly");
    /** A crate key's picture abyssal:crate_key_<id>, or null for a key the pack has none for. */
    public String crateKey(String id) { return KEY_ART.contains(id) ? crateItem("crate_key_" + id) : null; }
    /** 44: the textured menus' buttons abyssal:gui_<name>. */
    public String guiIcon(String name) { return crateItem("gui_" + name); }
    /** index is 0-based (the skin list index). */
    public String tool(ToolMode mode, int index) { return tools.get(mode.key() + ":" + (index + 1)); }

    /** Puts the model on the item if there is one and the pack is on. Returns the same item. */
    public ItemStack apply(ItemStack item, String model) {
        if (item == null || model == null || model.isBlank()) return item;
        if (!model.startsWith("minecraft:") && !packOn()) return item;
        setModel(item, model);
        return item;
    }

    /** Flat menu pictures that carry their own badges; on the others (rings, eggs, boards ...) a glint means "selected". */
    private static final java.util.regex.Pattern FLAT = java.util.regex.Pattern.compile("abyssal:(menu|gui|petui|ringui|ms|perkui|crate"
            + "|voucher|ench|shop)_|abyssal:pet/.*_icon"
            + "|ascending:asset/(ui|dao|rune|realm|bloodline|artefact|mutation|constellation)/");
    private static final java.util.Set<org.bukkit.Material> GLINTING = java.util.EnumSet.of(org.bukkit.Material.NETHER_STAR,
            org.bukkit.Material.END_CRYSTAL, org.bukkit.Material.ENCHANTED_BOOK, org.bukkit.Material.EXPERIENCE_BOTTLE,
            org.bukkit.Material.WRITTEN_BOOK, org.bukkit.Material.ENCHANTED_GOLDEN_APPLE);

    /**
     * Puts a model on an item for every client version: item_model for 1.21.4+, and custom_model_data
     * (legacyId of the model key) for 1.20.6-1.21.3, which the pack's "legacy" overlay maps back to the
     * same model. ViaBackwards turns the number into the old whole-number custom model data.
     * False if the key is invalid (the item keeps its normal look).
     */
    public static boolean setModel(ItemStack item, String model) {
        try {
            item.setData(DataComponentTypes.ITEM_MODEL, Key.key(model));
        } catch (IllegalArgumentException ignored) {
            return false;
        }
        if (!model.startsWith("minecraft:")) {
            // some base items always shimmer (Nether Star, End Crystal ...): not under our own picture
            // and the flat menu pictures never do: the purple shimmer hides their colours
            if (FLAT.matcher(model).lookingAt()
                    || (!item.hasData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE) && GLINTING.contains(item.getType()))) {
                item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false);
            }
            item.setData(DataComponentTypes.CUSTOM_MODEL_DATA,
                    io.papermc.paper.datacomponent.item.CustomModelData.customModelData().addFloat(legacyId(model)).build());
        }
        return true;
    }

    /**
     * Stable number for a model key, the same one resourcepack/build-pack.ps1 works out (Java String.hashCode,
     * then 1,000,000-8,999,999 so it fits a float exactly). Keep both in step.
     */
    public static int legacyId(String model) {
        return (model.hashCode() & 0x7FFFFFFF) % 8_000_000 + 1_000_000;
    }

    /** Is there a custom model for this pet that will be shown? */
    public boolean hasPet(String id) {
        return pet(id) != null && packOn();
    }

    /** Puts a petui_<name> button look on the item (no change with the pack off). */
    public ItemStack ui(ItemStack item, String name) {
        return apply(item, petUi(name));
    }
}
