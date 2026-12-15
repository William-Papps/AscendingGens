package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.perk.Perks.Rolled;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/** "Are you sure?" before a roll replaces a perk whose rarity has confirmations on. */
public final class PerkRollConfirmMenu extends Menu {

    private final ToolMode mode;
    private final Rolled current;

    public PerkRollConfirmMenu(AbyssalGens plugin, Player viewer, ToolMode mode, Rolled current) {
        super(plugin, viewer, 3, Text.parse("<red><bold>Replace your perk?"));
        this.mode = mode;
        this.current = current;
    }

    @Override
    protected void draw() {
        set(13, PerkMenu.icon(plugin, current, List.of("", "<gray>Your perk. A roll replaces it at once.")));
        set(11, Items.icon(Material.LIME_CONCRETE, "<green><bold>Roll anyway", List.of(
                "<gray>Uses 1 Perk Ticket and replaces this perk.", "", "<yellow>Click <gray>to roll")), e -> {
            click();
            PerkMenu menu = new PerkMenu(plugin, viewer, mode);
            menu.open();
            menu.roll();
        });
        set(15, Items.icon(Material.RED_CONCRETE, "<red><bold>Keep my perk", List.of(
                "<gray>Nothing is spent.", "", "<dark_gray>Turn this question off in Confirmations.")), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });
    }
}
