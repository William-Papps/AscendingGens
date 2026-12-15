package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.perk.Perks;
import com.abyssalgens.perk.Perks.Perk;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.tool.ToolUpgrades;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Perk Index: every perk, with its rarity, chance and what it gives from Tier I to Tier V. Top: the tier chances. */
public final class PerkIndexMenu extends Menu {

    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};

    private final ToolMode mode;

    public PerkIndexMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 5, Text.parse("Perk Index"));
        this.mode = mode;
    }

    @Override
    protected void draw() {
        Perks perks = plugin.perks();
        List<Perk> list = perks.perks(mode);
        for (int i = 0; i < list.size() && i < SLOTS.length; i++) {
            Perk p = list.get(i);
            List<String> lore = new ArrayList<>();
            lore.add(p.rarity().styled(p.rarity().name()) + " <dark_gray>· <gray>Chance <white>" + PerkMaxTierMenu.pct(perks.perkChance(p)));
            lore.add("");
            lore.add("<gray>From Tier I to Tier " + ToolUpgrades.roman(Perks.TIERS) + ":");
            lore.addAll(perks.describe(p));
            set(SLOTS[i], plugin.models().apply(Items.icon(Perks.dye(p.rarity()), p.rarity().styled("<bold>" + p.name() + "</bold>"), lore),
                    plugin.models().perk(p.id())));
        }

        List<String> tiers = new ArrayList<>();
        tiers.add("<gray>Every roll also picks a tier.");
        tiers.add("<gray>A higher tier gives more.");
        tiers.add("");
        for (int t = 1; t <= Perks.TIERS; t++) {
            tiers.add(Perks.tierTag(t) + " <gray>Tier " + ToolUpgrades.roman(t) + ": <white>" + PerkMaxTierMenu.pct(perks.tierChance(t))
                    + " <gray>chance, <white>x" + Format.compact(perks.tierPower(t)));
        }
        set(4, Items.icon(Material.PAPER, "<gold><bold>Tier chances", tiers));

        set(36, Items.icon(Material.ARROW, "<white>Back to Perks", List.of()), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });
    }
}
