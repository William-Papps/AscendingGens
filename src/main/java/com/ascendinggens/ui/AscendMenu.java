package com.ascendinggens.ui;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.Menu;
import com.abyssalgens.util.GuiSkins;
import com.abyssalgens.util.Text;
import com.ascendinggens.assets.Assets;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Base for AscendingGens menus: rows and element slots come from layouts.yml (menu id + element name), the background
 * is the glyph asset {@code gui.<menu>.background} once delivered (until then: a plain chest with fillers).
 * Gameplay code in subclasses refers to elements by name, never by raw slot numbers.
 */
public abstract class AscendMenu extends Menu {

    protected final String id;

    protected AscendMenu(AbyssalGens plugin, Player viewer, String id, int defaultRows, String plainTitle) {
        super(plugin, viewer, Layouts.rows(id, defaultRows), skinned(id, plainTitle), Text.parse("<dark_gray>" + plainTitle));
        this.id = id;
    }

    private static Component skinned(String id, String title) {
        Assets a = Assets.get();
        Component bg = a == null ? null : a.glyph("gui." + id + ".background");
        if (bg == null) return null;
        Key font = Key.key("ascending", "ui");
        return Component.textOfChildren(Component.text(GuiSkins.space(-8)).font(font), bg,
                Component.text(GuiSkins.space(-169)).font(font), Text.parse("<#F4EBD9>" + title));   // palette ivory, light on the dark art
    }

    protected int slot(String element, int def) { return Layouts.slot(id, element, def); }

    protected List<Integer> slots(String element, List<Integer> def) { return Layouts.slots(id, element, def); }

    /** Fills every slot with the filler unless a background glyph is delivered. Call first in draw(). */
    protected void fillBackground(int size) {
        if (decorative()) for (int s = 0; s < size; s++) set(s, UiItems.filler());
    }

    /** Standard Back (to the main menu) / Close buttons. */
    protected void navigation(Runnable back) {
        set(slot("back", 45), UiItems.of("ui.common.back", "<gray>Back", List.of()), e -> { click(); back.run(); });
        set(slot("close", 49), UiItems.of("ui.common.close", "<red>Close", List.of()), e -> viewer.closeInventory());
    }
}
