package com.abyssalgens.ability;

import com.abyssalgens.tool.ToolMode;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Phase 17A: the 6 tool abilities, 2 per tool (left one first). They're won from the Monthly Crate, one can be
 * equipped per tool, and it fires by itself when ready (or by hand with Auto Abilities off).
 * Default numbers below; config.yml abilities.<id>.duration / cooldown / power override them.
 */
public enum Ability {
    XP_BOOSTER(ToolMode.HOE, "Insight Booster", "#B2FF59", Material.EXPERIENCE_BOTTLE, 30, 180, 2.0,
            "Doubles every bit of Insight you earn."),
    PSYCHO_CLONE(ToolMode.HOE, "Psycho Clone", "#FF5252", Material.ARMOR_STAND, 15, 180, 5,
            "Spawns 5 clones of you that farm",
            "with you, proccing all your hoe",
            "enchants and earning you Insight."),
    TOKEN_BOOSTER(ToolMode.PICKAXE, "Qi Booster", "#4FC3F7", Material.SUNFLOWER, 30, 180, 2.0,
            "Doubles every Qi you earn."),
    DRAGON_FURY(ToolMode.PICKAXE, "Dragon Fury", "#FF6D00", Material.DRAGON_BREATH, 15, 180, 3.0,
            "Your pickaxe enchants proc",
            "3x more often."),
    TIDAL_WAVE(ToolMode.ROD, "Rushing River", "#00B0FF", Material.HEART_OF_THE_SEA, 30, 300, 3.0,
            "You catch fish 3x faster."),
    LUCK_OF_THE_SEA(ToolMode.ROD, "Golden Carp Fortune", "#C77DFF", Material.NAUTILUS_SHELL, 15, 180, 7.5,
            "Every catch is worth 7.5x Spirit Pearls.");

    public final ToolMode mode;
    public final String display;
    public final String color;
    public final Material icon;
    public final int defaultDuration;
    public final int defaultCooldown;
    public final double defaultPower;
    private final String[] description;

    Ability(ToolMode mode, String display, String color, Material icon, int duration, int cooldown, double power,
            String... description) {
        this.mode = mode;
        this.display = display;
        this.color = color;
        this.icon = icon;
        this.defaultDuration = duration;
        this.defaultCooldown = cooldown;
        this.defaultPower = power;
        this.description = description;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public String styled() { return "<" + color + "><bold>" + display + "</bold></" + color + ">"; }

    public List<String> description() { return List.of(description); }

    /** The two abilities of a tool: [left, right]. */
    public static List<Ability> of(ToolMode mode) {
        List<Ability> out = new ArrayList<>(2);
        for (Ability a : values()) if (a.mode == mode) out.add(a);
        return out;
    }

    public static Ability parse(String id) {
        if (id == null) return null;
        String key = id.toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (Ability a : values()) if (a.id().equals(key)) return a;
        return null;
    }
}
