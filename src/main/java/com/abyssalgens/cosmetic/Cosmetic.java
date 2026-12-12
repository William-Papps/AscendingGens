package com.abyssalgens.cosmetic;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;

import java.util.List;
import java.util.Locale;

/**
 * Phase 18C: one cosmetic set from the Christmas Case. id = "set:" + name, e.g. "set:pink". A set is worn,
 * won and sold as one: it gives an animated Rank Style (your rank tag, name and prestige), a matching animated
 * Chat Color and a matching Glow (a coloured outline; sets with more than one glow colour cycle through them).
 */
public record Cosmetic(String id, String name, Material icon, Rarity rarity, List<String> colors, List<NamedTextColor> glow,
                       com.abyssalgens.tool.ToolMode tool) {

    /** 18H: an Omnitool skin (id "skin:<key>") instead of a set. */
    public boolean isSkin() { return tool != null; }

    /** The resource-pack model the Omnitool wears for a skin. */
    public String toolModel() { return "abyssal:xmas_" + key(); }

    public enum Rarity {
        COMMON("Common", "#B0BEC5", 1),
        RARE("Rare", "#40C4FF", 1),
        EPIC("Epic", "#E040FB", 1),
        LEGENDARY("Legendary", "#FFD740", 1);

        public final String title, color;
        /** How likely the case is to give a set of this rarity (relative). 18F: all the same, so every set is 10%. */
        public final double weight;

        Rarity(String title, String color, double weight) {
            this.title = title;
            this.color = color;
            this.weight = weight;
        }

        public String styled() {
            return "<" + color + "><bold>" + title.toUpperCase(Locale.ROOT) + "</bold></" + color + ">";
        }
    }

    public String key() {
        return id.substring(id.indexOf(':') + 1);
    }

    /** "Pink Set" in its own sliding colours (frame 0 for menus). */
    public String styled(int frame) {
        return com.abyssalgens.store.Store.gradient(colors, frame, "<bold>" + name + (isSkin() ? " Skin" : " Set") + "</bold>");
    }

    /** Short description of the glow ("Pink" or "Red ↔ White"). */
    public String glowName() {
        StringBuilder sb = new StringBuilder();
        for (NamedTextColor c : glow) {
            if (!sb.isEmpty()) sb.append(" ↔ ");
            String n = c.toString().replace('_', ' ');
            sb.append(Character.toUpperCase(n.charAt(0))).append(n.substring(1));
        }
        return sb.toString();
    }

    /** The lines every menu shows for a set: a preview of the three parts. */
    public List<String> preview(String playerName, String prestige) {
        return preview(playerName, prestige, 0);
    }

    /** The preview at an animation frame (the case menu moves the colours while you hover). */
    public List<String> preview(String playerName, String prestige, int frame) {
        if (isSkin()) {
            return List.of(
                    "<gray>Omnitool skin for the <white>" + tool.display(),
                    "<gray>Your " + tool.display().toLowerCase(java.util.Locale.ROOT) + " looks like " + com.abyssalgens.store.Store.gradient(colors, frame, name) + "<gray>.",
                    "<dark_gray>(keeps your tool's level and boosts)");
        }
        String g = glow.size() > 1 ? "<white>" + glowName() + " <gray>(changes colour)" : "<white>" + glowName();
        String glowNow = "<" + glow.get(Math.floorMod(frame / 6, glow.size())).asHexString() + ">●";
        // 18J: the lines move exactly like the real thing (the case menu animates them while you hover)
        SetFx.Theme fx = SetFx.theme(this);
        var mm = com.abyssalgens.util.Text.MM;
        int t = frame / 3; // 18K: same pace as the real tag (the menu ticks every 2 ticks)
        return List.of(
                "<gray>Rank Style: " + SetFx.paintMM(fx, colors, "[RANK]", t, true) + " "
                        + SetFx.paintMM(fx, colors, playerName + " ✦P" + prestige, t - 2, false),
                "<gray>Head Tag: " + mm.serialize(SetFx.halo(fx, colors, t)) + " <dark_gray>halo, sparkles & particles",
                "<gray>Chat Color: " + mm.serialize(SetFx.chatSpark(fx, colors, t)) + " "
                        + SetFx.paintMM(fx, colors, "Merry Christmas!", t - 4, false),
                "<gray>Chat Bubble: <white>your messages pop up above your head",
                "<gray>Glow: " + glowNow + " " + g);
    }
}
