package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.perk.Perks;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.tool.ToolUpgrades;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 30A Roll Max: turn the tiers of one perk on or off as targets. */
public final class PerkMaxTierMenu extends Menu {

    private static final int[] TIER_SLOTS = {11, 12, 13, 14, 15};

    private final ToolMode mode;
    private final Perks.Perk perk;

    public PerkMaxTierMenu(AbyssalGens plugin, Player viewer, ToolMode mode, Perks.Perk perk) {
        super(plugin, viewer, 3, Text.parse("<gradient:#FFD740:#FF4081><bold>Roll Max</bold></gradient> <dark_gray>» <gray>" + perk.name()));
        this.mode = mode;
        this.perk = perk;
    }

    @Override
    protected void draw() {
        Perks perks = plugin.perks();
        Set<String> targets = perks.maxTargets(viewer.getUniqueId(), mode);

        ItemStack head = Items.icon(Perks.dye(perk.rarity()), perk.rarity().styled("<bold>" + perk.name() + "</bold>"), List.of(
                perk.rarity().styled(perk.rarity().name()),
                "<gray>Chance per roll: <white>" + pct(perks.perkChance(perk)),
                "",
                "<gray>Pick the tiers that stop the roll.",
                "<gray>Lit tiers are targets."), true);
        set(4, plugin.models().apply(head, plugin.models().perk(perk.id())));

        for (int t = 1; t <= Perks.TIERS; t++) {
            String key = perk.id() + ":" + t;
            boolean on = targets.contains(key);
            Perks.Rolled r = new Perks.Rolled(perk, t);
            List<String> lore = new ArrayList<>();
            lore.add(Perks.tierTag(t));
            lore.add("<gray>Tier chance: <white>" + pct(perks.tierChance(t)) + " <dark_gray>(this perk: "
                    + pct(perks.perkChance(perk) * perks.tierChance(t) / 100) + ")");
            lore.add("");
            lore.addAll(perks.describe(r));
            lore.add("");
            lore.add(on ? "<green>✔ Target <dark_gray>- click to remove" : "<gray>Not a target <dark_gray>- <yellow>click to add");
            set(TIER_SLOTS[t - 1], Items.icon(on ? Material.LIME_DYE : Material.GRAY_DYE,
                    (on ? "<green><bold>" : "<gray><bold>") + "TIER " + ToolUpgrades.roman(t), lore, on), e -> {
                if (!targets.remove(key)) targets.add(key);
                click();
                redraw();
            });
        }

        set(18, Items.icon(Material.ARROW, "<white>Back to targets", List.of()), e -> {
            click();
            new PerkMaxMenu(plugin, viewer, mode).open();
        });
        set(21, Items.icon(Material.LIME_STAINED_GLASS_PANE, "<green><bold>ALL TIERS", List.of("<gray>Any tier of this perk stops the roll.")), e -> {
            for (int t = 1; t <= Perks.TIERS; t++) targets.add(perk.id() + ":" + t);
            click();
            redraw();
        });
        set(23, Items.icon(Material.RED_STAINED_GLASS_PANE, "<red><bold>NO TIERS", List.of("<gray>Remove this perk from the targets.")), e -> {
            for (int t = 1; t <= Perks.TIERS; t++) targets.remove(perk.id() + ":" + t);
            click();
            redraw();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    static String pct(double percent) {
        if (percent >= 1) return Format.compact(Math.round(percent * 100) / 100.0) + "%";
        return String.format(java.util.Locale.ROOT, "%.3g", percent) + "%";
    }
}
