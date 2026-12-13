package com.abyssalgens.gameplay;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 23B fishing luck: every catch is a fish of a rarity. Rarer fish pay more Pearls. Luck makes the rarer ones more
 * likely (Rare and up get chance x (1 + luck), Uncommon half of that; Common takes what is left).
 * Chances (%), Pearl multis and names can be changed in config.yml fishing-luck.rarities.<id>.chance / pearls / name.
 */
public enum FishRarity {
    COMMON("Common", "Driftfin Cod", "#B0BEC5", 70, 1),
    UNCOMMON("Uncommon", "Reedback Perch", "#69F0AE", 18, 1.25),
    RARE("Rare", "Azure Tang", "#40C4FF", 8, 1.75),
    EPIC("Epic", "Orchid Betta", "#E040FB", 2.8, 3),
    LEGENDARY("Legendary", "Golden Koi", "#FFD740", 0.9, 5),
    MYTHIC("Mythic", "Ember Dragonfish", "#FF5252", 0.25, 10),
    DIVINE("Divine", "Seraph Angelfish", "#B2FFFF", 0.04, 25),
    SECRET("Secret", "Heavenly Dragon Carp", "#FF40FF", 0.01, 100);

    public final String display;
    public final String fishName;
    public final String color;
    public final double defaultChance;
    public final double defaultPearls;

    FishRarity(String display, String fishName, String color, double chance, double pearls) {
        this.display = display;
        this.fishName = fishName;
        this.color = color;
        this.defaultChance = chance;
        this.defaultPearls = pearls;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    /** "<#FFD740><bold>LEGENDARY</bold>" (Secret and Divine get a gradient). */
    public String styled() {
        return switch (this) {
            case SECRET -> "<gradient:#FF40FF:#7C4DFF:#40C4FF><bold>SECRET</bold></gradient>";
            case DIVINE -> "<gradient:#FFFFFF:#B2FFFF:#FFD740><bold>DIVINE</bold></gradient>";
            default -> "<" + color + "><bold>" + display.toUpperCase(Locale.ROOT) + "</bold></" + color + ">";
        };
    }

    public double chance(FileConfiguration cfg) {
        return Math.max(0, cfg.getDouble("fishing-luck.rarities." + id() + ".chance", defaultChance));
    }

    public double pearls(FileConfiguration cfg) {
        return Math.max(0, cfg.getDouble("fishing-luck.rarities." + id() + ".pearls", defaultPearls));
    }

    /** The fish's name (42: config.yml fishing-luck.rarities.<id>.name). */
    public String name(FileConfiguration cfg) {
        String n = cfg.getString("fishing-luck.rarities." + id() + ".name", fishName);
        return n == null || n.isBlank() ? fishName : n;
    }

    /** Picks a rarity with this much luck (0.5 = +50%). */
    public static FishRarity roll(FileConfiguration cfg, double luck) {
        FishRarity[] all = values();
        double[] w = new double[all.length];
        double rest = 0;
        for (int i = 1; i < all.length; i++) {
            double boost = i == 1 ? 1 + luck / 2 : 1 + luck;
            w[i] = all[i].chance(cfg) * boost;
            rest += w[i];
        }
        // Common gets what's left of 100, but never less than 10
        w[0] = Math.max(10, 100 - rest);
        double total = w[0] + rest;
        double r = ThreadLocalRandom.current().nextDouble() * total;
        for (int i = 0; i < all.length; i++) {
            r -= w[i];
            if (r < 0) return all[i];
        }
        return COMMON;
    }
}
