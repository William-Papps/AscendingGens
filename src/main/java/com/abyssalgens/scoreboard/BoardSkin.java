package com.abyssalgens.scoreboard;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.GuiSkins;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 45: the textured sidebar. Every piece is a glyph of the pack's font abyssal:board (drawn by
 * resourcepack/icons/BoardGen.java, listed in board-skin.yml):
 * <ul>
 *   <li>the title is the big "ASCENDING GENS" logo, one glyph per animation frame. Its advance is fixed (glyph width - 4),
 *   and the game makes the sidebar as wide as its title or widest line, so the box always has the same width and
 *   every piece below lines up with it;</li>
 *   <li>each line starts with its own slice of the panel (row N covers line N's 9 px, row 0 also the pixel above),
 *   which the game draws under the line's text. A divider gets a gold rule instead of its text, a header line a
 *   plaque with its text centred, and the last line also draws the gold bottom edge that hangs below the box.</li>
 * </ul>
 */
final class BoardSkin {

    enum Kind { NORMAL, CENTER, HEADER, DIVIDER }

    private static final Key FONT = Key.key("abyssal", "board");
    /** Text starts this far into the box (clear of the gold rope). */
    private static final int INDENT = 5;

    /** Every glyph's width; 0 when the jar has no board-skin.yml. */
    private int width;
    private List<String> logo = List.of();
    private List<String> rows = List.of();
    private String cap, divider, header;

    void load(AbyssalGens plugin) {
        width = 0;
        try (InputStream in = plugin.getResource("board-skin.yml")) {
            if (in == null) return;
            YamlConfiguration y = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            logo = glyphs(y.getStringList("logo"));
            rows = glyphs(y.getStringList("rows"));
            cap = glyph(y.getString("cap"));
            divider = glyph(y.getString("divider"));
            header = glyph(y.getString("header"));
            if (logo.isEmpty() || rows.isEmpty() || cap == null || divider == null || header == null) return;
            width = y.getInt("width", 0);
        } catch (Exception e) {
            plugin.getLogger().warning("Couldn't read board-skin.yml: " + e.getMessage());
            width = 0;
        }
    }

    private static List<String> glyphs(List<String> hex) {
        List<String> out = new ArrayList<>();
        for (String h : hex) {
            String g = glyph(h);
            if (g != null) out.add(g);
        }
        return out;
    }

    private static String glyph(String hex) {
        if (hex == null) return null;
        try {
            return Character.toString(Integer.parseInt(hex.trim(), 16));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    boolean ready() { return width > 0; }

    int frames() { return logo.size(); }

    /** The sidebar title: the logo glyph, moved 2 px left so it covers the whole box. */
    Component title(int frame) {
        return glyphs(GuiSkins.space(-2) + logo.get(Math.floorMod(frame, logo.size())) + GuiSkins.space(-3));
    }

    /** The widest a line's text can be before the sidebar would grow past the logo. */
    int maxTextWidth() { return width - 4 - INDENT; }

    /**
     * Line index of count. Since 1.21.6 the game sorts everything in the sidebar by texture before drawing it, and that
     * order changes every time the game starts (it comes from hash codes). So a picture under a line's text is
     * sometimes drawn OVER the text and hides it. Lines with text therefore get no picture under them: only the
     * dividers (no text) keep their gold rule, and the text is indented / centred to the logo's width.
     */
    Component line(int index, int count, Kind kind, Component text) {
        int back = -(width + 1);                    // a glyph advances its width + 1
        if (kind == Kind.DIVIDER) {
            return glyphs(GuiSkins.space(-2) + divider + GuiSkins.space(2 + INDENT + back));
        }
        int indent = INDENT;
        if (kind == Kind.CENTER || kind == Kind.HEADER) indent = Math.max(INDENT, (width / 2 - 2) - width(text, false) / 2);
        return Component.textOfChildren(glyphs(GuiSkins.space(indent)), text);
    }

    private static Component glyphs(String s) {
        return Component.text(s).font(FONT).color(NamedTextColor.WHITE).decoration(TextDecoration.BOLD, false);
    }

    /** The default font's width of a component's text (ASCII exact, anything else counted as 6). */
    static int width(Component c, boolean bold) {
        TextDecoration.State st = c.style().decoration(TextDecoration.BOLD);
        boolean b = st == TextDecoration.State.TRUE || (st == TextDecoration.State.NOT_SET && bold);
        int w = c instanceof TextComponent t ? GuiSkins.width(t.content(), b) : 0;
        for (Component child : c.children()) w += width(child, b);
        return w;
    }
}
