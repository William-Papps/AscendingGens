package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** /toggles: switch messages, sounds, pets and the sidebar on or off. */
public final class ToggleMenu extends Menu {

    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};

    public ToggleMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 5, Text.parse("<gradient:#5EE6B0:#C77DFF><bold>Toggles"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Toggle[] all = Toggle.values();
        for (int i = 0; i < all.length && i < SLOTS.length; i++) {
            Toggle t = all[i];
            boolean on = data.on(t);
            List<String> lore = new ArrayList<>();
            for (String line : t.description) lore.add("<gray>" + line);
            lore.add("");
            lore.add("<gray>Status: " + (on ? "<#3DDC84><bold>ON" : "<#FF5252><bold>OFF"));
            lore.add("<yellow>➜ Click to turn " + (on ? "off" : "on"));
            set(SLOTS[i], Items.icon(on ? t.icon : Material.GRAY_DYE,
                    (on ? "<#3DDC84>" : "<#FF5252>") + "<bold>" + t.title, lore, on), e -> {
                set(plugin, viewer, t, !data.on(t));
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, data.on(t) ? 1.4f : 0.8f);
                redraw();
            });
        }
        set(38, Items.icon(Material.LIME_DYE, "<#3DDC84><bold>Reset to defaults", List.of("<gray>Everything on, except Gen Slot", "<gray>Messages (off by default).")), e -> {
            for (Toggle t : Toggle.values()) if (data.on(t) != t.defaultOn) set(plugin, viewer, t, t.defaultOn);
            click();
            redraw();
        });
        set(40, Items.icon(Material.BARRIER, "<red>Close", List.of()), e -> viewer.closeInventory());
        set(42, Items.icon(Material.RED_DYE, "<#FF5252><bold>Quiet mode", List.of(
                "<gray>Turns off every message, sound and",
                "<gray>announcement. Pets and the sidebar stay.")), e -> {
            for (Toggle t : Toggle.values()) {
                if (t != Toggle.PETS && t != Toggle.OTHER_PETS && t != Toggle.SCOREBOARD && t != Toggle.ACTION_BAR && t != Toggle.AUTO_SELECT
                        && t != Toggle.AUTO_ABILITIES && t != Toggle.AUTO_FORGE && data.on(t)) {
                    set(plugin, viewer, t, false);
                }
            }
            click();
            redraw();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    /** Changes a toggle and applies anything that needs to happen straight away. */
    public static void set(AbyssalGens plugin, Player player, Toggle t, boolean on) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        data.set(t, on);
        switch (t) {
            case PETS -> plugin.followers().refresh(player);
            case OTHER_PETS -> plugin.followers().applyVisibility(player);
            case SCOREBOARD -> {
                if (on) plugin.boards().show(player);
                else plugin.boards().hide(player);
            }
            default -> { }
        }
    }
}
