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
        super(plugin, viewer, 3, Text.parse("Roll Max: " + perk.name()));
        this.mode = mode;
        this.perk = perk;
    }

    @Override
    protected void draw() {
        Perks perks = plugin.perks();
        Set<String> targets = perks.maxTargets(viewer.getUniqueId(), mode);

        set(4, plugin.models().apply(Items.icon(Perks.dye(perk.rarity()), perk.rarity().styled("<bold>" + perk.name() + "</bold>"), List.of(
                perk.rarity().styled(perk.rarity().name()) + " <dark_gray>· <gray>Chance <white>" + pct(perks.perkChance(perk)),
                "",
                "<gray>Pick the tiers you want. Green = target.")), plugin.models().perk(perk.id())));

        for (int t = 1; t <= Perks.TIERS; t++) {
            String key = perk.id() + ":" + t;
            boolean on = targets.contains(key);
            Perks.Rolled r = new Perks.Rolled(perk, t);
            List<String> lore = new ArrayList<>();
            lore.add(Perks.tierTag(t) + " <dark_gray>· <gray>Chance <white>" + pct(perks.perkChance(perk) * perks.tierChance(t) / 100));
            lore.add("");
            lore.addAll(perks.describe(r));
            lore.add("");
            lore.add(on ? "<green>✔ Target" : "<gray>Not a target");
            lore.add("<yellow>Click <gray>to " + (on ? "remove" : "add"));
            ItemStack icon = Items.icon(on ? Material.LIME_DYE : Material.GRAY_DYE,
                    (on ? "<green><bold>" : "<white><bold>") + "Tier " + ToolUpgrades.roman(t), lore);
            icon.setAmount(t);
            set(TIER_SLOTS[t - 1], icon, e -> {
                if (!targets.remove(key)) targets.add(key);
                click();
                redraw();
            });
        }

        set(18, Items.icon(Material.ARROW, "<white>Back to targets", List.of()), e -> {
            click();
            new PerkMaxMenu(plugin, viewer, mode).open();
        });
        boolean all = PerkMaxMenu.tiersOf(targets, perk).size() == Perks.TIERS;
        set(22, Items.icon(all ? Material.RED_CONCRETE : Material.LIME_CONCRETE, all ? "<red><bold>Remove all tiers" : "<green><bold>Pick all tiers",
                List.of(all ? "<gray>This perk is no longer a target." : "<gray>Any tier of this perk is a target.")), e -> {
            for (int t = 1; t <= Perks.TIERS; t++) {
                if (all) targets.remove(perk.id() + ":" + t);
                else targets.add(perk.id() + ":" + t);
            }
            click();
            redraw();
        });
    }

    static String pct(double percent) {
        if (percent >= 1) return Format.compact(Math.round(percent * 100) / 100.0) + "%";
        // three figures, without zeros at the end (0.07%, not 0.0700%)
        return percent <= 0 ? "0%" : new java.math.BigDecimal(percent).round(new java.math.MathContext(3)).stripTrailingZeros().toPlainString() + "%";
    }
}
