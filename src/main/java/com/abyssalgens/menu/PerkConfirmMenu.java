package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.perk.Perks;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Tool Perks » Confirmations: per rarity (top), ask before a roll replaces such a perk (switch below it). */
public final class PerkConfirmMenu extends Menu {

    private static final int[] SLOTS = {1, 2, 3, 5, 6, 7};

    private final ToolMode mode;

    public PerkConfirmMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 3, Text.parse("Perk Confirmations"));
        this.mode = mode;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Perks perks = plugin.perks();
        List<Perks.Rarity> rarities = perks.rarities();
        for (int i = 0; i < rarities.size() && i < SLOTS.length; i++) {
            Perks.Rarity r = rarities.get(i);
            boolean on = perks.confirms(data, r);
            String word = r.name().toLowerCase(Locale.ROOT);
            String name = r.styled("<bold>" + r.name() + "</bold>") + " <white>perks: " + (on ? "<green>ON" : "<red>OFF");
            List<String> lore = List.of(
                    on ? "<gray>You are asked before a roll" : "<gray>A roll replaces " + (word.matches("^[aeiou].*") ? "an " : "a ") + r.styled(word),
                    on ? "<gray>replaces " + (word.matches("^[aeiou].*") ? "an " : "a ") + r.styled(word) + " <gray>perk." : "<gray>perk without asking.",
                    "",
                    "<yellow>Click <gray>to turn it " + (on ? "off" : "on"));
            Consumer<InventoryClickEvent> toggle = e -> {
                perks.toggleConfirm(data, r);
                click();
                redraw();
            };
            Material wool = Material.matchMaterial(r.pane().name().replace("_STAINED_GLASS_PANE", "_WOOL"));
            set(SLOTS[i], Items.icon(wool == null ? Material.WHITE_WOOL : wool, name, lore), toggle);
            set(SLOTS[i] + 9, Items.icon(on ? Material.LIME_DYE : Material.GRAY_DYE, name, lore), toggle);
        }
        set(18, Items.icon(Material.ARROW, "<white>Back to Perks", List.of()), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });
    }
}
