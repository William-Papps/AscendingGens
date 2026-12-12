package com.abyssalgens.tool;

import org.bukkit.Material;

import java.util.Locale;

/** The three forms of the Omnitool. Each has its own enchants, perks and selector. */
public enum ToolMode {
    PICKAXE("Pickaxe", Material.DIAMOND_PICKAXE, "ore", "Ore", "Mine"),
    HOE("Hoe", Material.DIAMOND_HOE, "crop", "Crop", "Farm"),
    ROD("Fishing Rod", Material.FISHING_ROD, "fish", "Fish", "Fishing Pond");

    private final String display;
    private final Material material;
    private final String selectorKey;
    private final String selectorName;
    private final String area;

    ToolMode(String display, Material material, String selectorKey, String selectorName, String area) {
        this.display = display;
        this.material = material;
        this.selectorKey = selectorKey;
        this.selectorName = selectorName;
        this.area = area;
    }

    /** Key used in yml files: pickaxe, hoe, rod */
    public String key() { return name().toLowerCase(Locale.ROOT); }
    public String display() { return display; }
    public Material material() { return material; }
    /** ore / crop / fish */
    public String selectorKey() { return selectorKey; }
    public String selectorName() { return selectorName; }
    public String area() { return area; }

    public ToolMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static ToolMode fromSelector(String key) {
        for (ToolMode mode : values()) {
            if (mode.selectorKey.equalsIgnoreCase(key) || mode.key().equalsIgnoreCase(key)) return mode;
        }
        return null;
    }

    public static ToolMode parse(String key, ToolMode fallback) {
        try {
            return valueOf(key.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            return fallback;
        }
    }
}
