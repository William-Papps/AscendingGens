package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.perk.Perks;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/** Tool Perks » Confirmations: per rarity, ask before a roll replaces a perk of that rarity. */
public final class PerkConfirmMenu extends Menu {

    private static final int[] SLOTS = {10, 11, 12, 14, 15, 16};

    private final ToolMode mode;

    public PerkConfirmMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 3, Text.parse("<gradient:#B388FF:#5EE6B0><bold>Perks</bold></gradient> <dark_gray>» <gray>Confirmations"));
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
            set(SLOTS[i], Items.icon(Perks.dye(r), r.styled("<bold>" + r.name().toUpperCase(Locale.ROOT) + "</bold>") + " <white>perks", List.of(
                    "<dark_gray>CONFIRMATIONS",
                    "",
                    "<gray>Ask before a roll replaces",
                    "<gray>" + (word.matches("^[aeiou].*") ? "an " : "a ") + r.styled(word) + " <gray>perk.",
                    "",
                    "<dark_gray>• <gray>Status <dark_gray>» " + (on ? "<green><bold>ON" : "<red><bold>OFF"),
                    "",
                    (on ? "<red>" : "<green>") + "▶ Click to <bold>TOGGLE"), on), e -> {
                perks.toggleConfirm(data, r);
                click();
                redraw();
            });
        }
        set(22, Items.icon(Material.ARROW, "<white>Back to Perks", List.of()), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });
        fill(Material.GRAY_STAINED_GLASS_PANE);
    }
}
