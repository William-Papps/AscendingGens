package com.abyssalgens.util;

import com.abyssalgens.AbyssalGens;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 44: the textured menu backgrounds. Each is one glyph of the pack's font abyssal:gui (drawn by
 * resourcepack/icons/GuiGen.java, listed in gui-skins.yml), put at the start of the menu's title: the game draws the
 * title over the chest texture and the items over the title, so the glyph becomes the whole menu's background.
 */
public final class GuiSkins {

    private static final Key FONT = Key.key("abyssal", "gui");
    /** The game draws a menu's title from x 8; every background is 176 wide, so its glyph advances 177. */
    private static final int TITLE_X = 8, WIDTH = 176, CENTRE = 88;
    private static final String TITLE_STYLE = "<gradient:#FFF4C8:#FFC83D><bold>";

    private final AbyssalGens plugin;
    private final Map<String, String> glyphs = new HashMap<>();

    GuiSkins(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    void load() {
        glyphs.clear();
        try (InputStream in = plugin.getResource("gui-skins.yml")) {
            if (in == null) return;
            YamlConfiguration y = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            ConfigurationSection s = y.getConfigurationSection("skins");
            if (s == null) return;
            for (String key : s.getKeys(false)) {
                String hex = s.getString(key);
                if (hex == null) continue;
                try {
                    glyphs.put(key, Character.toString(Integer.parseInt(hex.trim(), 16)));
                } catch (NumberFormatException ignored) {
                    plugin.getLogger().warning("gui-skins.yml: bad glyph for " + key + ": " + hex);
                }
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Couldn't read gui-skins.yml: " + e.getMessage());
        }
    }

    public int size() { return glyphs.size(); }

    /**
     * The menu title drawn on the skin's background, with the plain words centred on its banner; null with the pack off
     * or when the pack has no such skin (the menu then keeps its normal title and glass).
     */
    public Component title(String skin, String words) {
        String glyph = glyphs.get(skin);
        if (glyph == null || !plugin.models().packOn()) return null;
        // the legacy decorated backgrounds apply only where the config opts in (ui.textured-menus, matched by prefix):
        // ordinary menus are clean vanilla chests (docs/UI_DESIGN_STANDARDS.md)
        if (plugin.getConfig().getStringList("ui.textured-menus").stream().noneMatch(skin::startsWith)) return null;
        int textStart = CENTRE - width(words, true) / 2;
        Component background = Component.text(space(-TITLE_X) + glyph + space(textStart - (WIDTH + 1)))
                .font(FONT).color(NamedTextColor.WHITE).decoration(TextDecoration.BOLD, false);
        return Component.textOfChildren(background, Text.parse(TITLE_STYLE + words));
    }

    /** Moves the text cursor by px using the font's space glyphs: U+F801.. go left 1, 2, 4 ... 128, U+F811.. go right. */
    public static String space(int px) {
        StringBuilder out = new StringBuilder();
        int base = px < 0 ? 0xF801 : 0xF811;
        int left = Math.abs(px);
        while (left > 255) {
            out.append((char) (base + 7));
            left -= 128;
        }
        for (int bit = 0; bit < 8; bit++) if ((left & (1 << bit)) != 0) out.append((char) (base + bit));
        return out.toString();
    }

    /** The default font's advance for plain ASCII text (bold adds 1 a letter). Matches GuiGen.textWidth. */
    public static int width(String s, boolean bold) {
        int w = 0;
        for (char ch : s.toCharArray()) {
            int a = switch (ch) {
                case ' ' -> 4;
                case '!', '.', ',', ':', ';', '|', 'i', '\'' -> 2;
                case 'l', '`' -> 3;
                case 'I', 't', '[', ']', '(', ')', '{', '}', '"', '*' -> 4;
                case 'f', 'k', '<', '>' -> 5;
                case '@', '~' -> 7;
                // the sidebar's currency icons: not in the default font, drawn from unifont at their own widths
                // (measured in-game; everything else non-ASCII is still counted as 6)
                case '◆' -> 6;
                case '⛃', '✦' -> 8;
                case '◉' -> 4;
                case '❖' -> 7;
                default -> 6;
            };
            w += a + (bold ? 1 : 0);
        }
        return w;
    }
}
