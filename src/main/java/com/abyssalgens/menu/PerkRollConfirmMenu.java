package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.perk.Perks.Rolled;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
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
        List<String> lore = new ArrayList<>();
        lore.add(current.perk().rarity().styled(current.perk().rarity().name()) + " <dark_gray>· <gray>Tier <white>"
                + com.abyssalgens.tool.ToolUpgrades.roman(current.tier()));
        lore.addAll(plugin.perks().describe(current));
        lore.add("");
        lore.add("<gray>A roll replaces this perk at once.");
        set(13, plugin.models().apply(Items.icon(com.abyssalgens.perk.Perks.dye(current.perk().rarity()),
                "<gray>Current: " + plugin.perks().display(current), lore, true), plugin.models().perk(current.perk().id())));
        set(11, Items.icon(Material.LIME_CONCRETE, "<green><bold>ROLL ANYWAY", List.of(
                "<gray>Uses 1 Perk Ticket and replaces", "<gray>your current perk.", "", "<green>▶ Click to <bold>ROLL")), e -> {
            click();
            PerkMenu menu = new PerkMenu(plugin, viewer, mode);
            menu.open();
            menu.roll();
        });
        set(15, Items.icon(Material.RED_CONCRETE, "<red><bold>CANCEL", List.of(
                "<gray>Keep your perk.", "", "<gray>Turn this off in <yellow>Confirmations<gray>.")), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });
        fill(Material.GRAY_STAINED_GLASS_PANE);
    }
}
