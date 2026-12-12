package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.perk.Perks;
import com.abyssalgens.perk.Perks.Perk;
import com.abyssalgens.perk.Perks.Rolled;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.tool.ToolUpgrades;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Perk Index: every perk for one tool, coloured by rarity, with what tiers I-V give and its chance. */
public final class PerkIndexMenu extends Menu {

    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};

    private final ToolMode mode;

    public PerkIndexMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 5, Text.parse("<gradient:#B388FF:#00E5FF><bold>Perk Index</bold></gradient>"));
        this.mode = mode;
    }

    @Override
    protected void draw() {
        Perks perks = plugin.perks();
        List<Perk> list = perks.perks(mode);
        for (int i = 0; i < list.size() && i < SLOTS.length; i++) {
            Perk p = list.get(i);
            List<String> lore = new ArrayList<>();
            lore.add("<dark_gray>TOOL PERK");
            lore.add("");
            lore.add("<gray>This perk boosts your " + mode.display().toLowerCase() + ":");
            lore.add("");
            for (int t = 1; t <= Perks.TIERS; t++) {
                String roman = ToolUpgrades.roman(t);
                lore.add(p.rarity().styled("<bold>" + roman + "</bold>") + " <dark_gray>— " + String.join(" <dark_gray>· ", perks.describe(new Rolled(p, t))));
            }
            lore.add("");
            lore.add("<gray>Tier: " + p.rarity().styled("<bold>" + p.rarity().name().toUpperCase(Locale.ROOT) + "</bold>"));
            lore.add("<gray>Chance: <white>" + chance(perks.perkChance(p)));
            set(SLOTS[i], plugin.models().apply(Items.icon(Perks.dye(p.rarity()), p.rarity().styled("<bold>" + p.name() + " Perk</bold>"), lore,
                    p.rarity().index() >= 4), plugin.models().perk(p.id())));
        }

        List<String> tiers = new ArrayList<>();
        tiers.add("<gray>Every roll also picks a tier:");
        tiers.add("");
        for (int t = 1; t <= Perks.TIERS; t++) {
            tiers.add(Perks.tierTag(t) + " <gray>Tier " + ToolUpgrades.roman(t) + " <dark_gray>» <white>" + chance(perks.tierChance(t))
                    + " <dark_gray>(x" + Format.compact(perks.tierPower(t)) + " power)");
        }
        set(4, Items.icon(Material.NETHER_STAR, "<gold><bold>TIER CHANCES", tiers, false));

        set(40, Items.icon(Material.ARROW, "<white>Back to Perks", List.of()), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });
        fill(Material.GRAY_STAINED_GLASS_PANE);
    }

    private static String chance(double pct) {
        return (pct >= 10 ? Format.compact(pct) : String.format(Locale.ROOT, "%.2f", pct)) + "%";
    }
}
