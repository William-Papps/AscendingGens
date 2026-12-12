package com.abyssalgens.pet;

import org.bukkit.Material;

import java.util.Locale;

/** 20A: every pet has a rarity (pets.yml "rarity:"). Shown in the menus and used by Bulk Delete. */
public enum PetRarity {
    COMMON("Common", "#B0BEC5", Material.LIGHT_GRAY_STAINED_GLASS_PANE),
    UNCOMMON("Uncommon", "#69F0AE", Material.LIME_STAINED_GLASS_PANE),
    RARE("Rare", "#40C4FF", Material.LIGHT_BLUE_STAINED_GLASS_PANE),
    EPIC("Epic", "#E040FB", Material.MAGENTA_STAINED_GLASS_PANE),
    LEGENDARY("Legendary", "#FFD740", Material.YELLOW_STAINED_GLASS_PANE),
    MYTHIC("Mythic", "#FF5252", Material.RED_STAINED_GLASS_PANE),
    HUGE("Huge", "#FF9100", Material.ORANGE_STAINED_GLASS_PANE);

    public final String title;
    public final String hex;
    public final Material pane;

    PetRarity(String title, String hex, Material pane) {
        this.title = title;
        this.hex = hex;
        this.pane = pane;
    }

    /** The name in its colour, e.g. "<#40C4FF>Rare</#40C4FF>" (Huge gets a gradient). */
    public String styled() {
        return styled(title);
    }

    public String styled(String text) {
        if (this == HUGE) return "<gradient:#FFD54F:#FF6D00><bold>" + text + "</bold></gradient>";
        return "<" + hex + ">" + text + "</" + hex + ">";
    }

    /** The rarity as a tag before a name, e.g. "[RARE]". */
    public String tag() {
        return styled("<bold>" + title.toUpperCase(Locale.ROOT) + "</bold>");
    }

    public static PetRarity parse(String text, PetRarity fallback) {
        if (text == null) return fallback;
        try {
            return valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
