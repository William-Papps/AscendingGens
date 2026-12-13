package com.abyssalgens.afk;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.menu.Menu;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * The AFK Upgrade Bench: Mining and Farming are upgraded separately. Each upgrade costs Credits and gives
 * +0.5 blocks/crops a second and +10% enchant proc chance in the AFK zone.
 */
public final class AfkUpgradeMenu extends Menu {

    /** The pad whose anvil was clicked (only that pad is shown), or null for both. */
    private final AfkZone.Pad only;

    public AfkUpgradeMenu(AbyssalGens plugin, Player viewer) {
        this(plugin, viewer, null);
    }

    public AfkUpgradeMenu(AbyssalGens plugin, Player viewer, AfkZone.Pad only) {
        super(plugin, viewer, 4, Text.parse("<gradient:#FFD54F:#FF8A65><bold>⚒ AFK Upgrade Anvil"));
        this.only = only;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        AfkZone afk = plugin.afkZone();
        if (only == null) {
            pad(data, afk, AfkZone.Pad.MINING, Material.DIAMOND_PICKAXE, 11);
            pad(data, afk, AfkZone.Pad.FARMING, Material.DIAMOND_HOE, 15);
        } else {
            pad(data, afk, only, only == AfkZone.Pad.MINING ? Material.DIAMOND_PICKAXE : Material.DIAMOND_HOE, 13);
        }

        set(4, Items.icon(Material.ANVIL, "<gradient:#FFD54F:#FF8A65><bold>AFK Upgrade Anvil", List.of(
                "<gray>Each upgrade: <white>+" + Format.compact(afk.ratePerLevel()) + "/s <gray>and <#FFD54F>+"
                        + Format.compact(afk.procPerLevel()) + "% proc chance",
                "<gray>Max <white>" + afk.maxLevel() + " <gray>upgrades: <white>" + Format.compact(afk.rate(afk.maxLevel()))
                        + "/s <gray>and <#FFD54F>+" + Format.compact(afk.procBonus(afk.maxLevel())) + "% procs",
                "<gray>Cost: <#FFD54F>✦" + Format.compact(afk.cost()) + " Celestial Jade <gray>each",
                "",
                "<gray>AFK Mining (in the Mine) and AFK Farming",
                "<gray>(in the Farm) are upgraded separately.",
                "<gray>Only counts on the red carpet.",
                "",
                "<gray>Your Celestial Jade: <#FFD54F>✦" + Format.full(data.get(Currency.CREDITS))), true));
        set(31, Items.icon(Material.BARRIER, "<red><bold>Close", List.of()), e -> viewer.closeInventory());
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    /** The upgrade button plus a row of level pips under it. */
    private void pad(PlayerData data, AfkZone afk, AfkZone.Pad pad, Material icon, int slot) {
        int level = data.afkLevel(pad.mode);
        int max = afk.maxLevel();
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Level: <white>" + level + "<dark_gray>/" + max);
        lore.add("<gray>Speed: <white>" + Format.compact(afk.rate(level)) + " " + pad.unit + "/s");
        lore.add("<gray>Proc chance: <#FFD54F>+" + Format.compact(afk.procBonus(level)) + "%");
        lore.add("");
        boolean maxed = level >= max;
        if (maxed) {
            lore.add("<green>✔ Fully upgraded!");
        } else {
            lore.add("<gray>Next: <white>" + Format.compact(afk.rate(level + 1)) + " " + pad.unit + "/s <gray>· <#FFD54F>+"
                    + Format.compact(afk.procBonus(level + 1)) + "% procs");
            lore.add("<gray>Cost: <#FFD54F>✦" + Format.compact(afk.cost()) + " Celestial Jade");
            lore.add("");
            lore.add(data.has(Currency.CREDITS, afk.cost()) ? "<yellow>➜ Click to upgrade" : "<red>Not enough Celestial Jade");
        }
        var item = Items.icon(icon, pad.title, lore, maxed);
        item.setAmount(Math.max(1, Math.min(64, level))); // the stack size shows the level
        set(slot, item, e -> buy(pad));
        // progress bar under the button
        set(slot + 9, Items.icon(maxed ? Material.LIME_STAINED_GLASS_PANE : Material.ORANGE_STAINED_GLASS_PANE,
                "<gray>Progress", List.of(bar(level, max))));
    }

    private static String bar(int level, int max) {
        return "<#3DDC84>" + "■".repeat(Math.min(level, max)) + "<dark_gray>" + "■".repeat(Math.max(0, max - level));
    }

    private void buy(AfkZone.Pad pad) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        AfkZone afk = plugin.afkZone();
        if (data == null) return;
        int level = data.afkLevel(pad.mode);
        if (level >= afk.maxLevel()) {
            deny();
            Text.send(plugin, viewer, "<gray>AFK " + pad.name().charAt(0) + pad.name().substring(1).toLowerCase() + " is already maxed.");
            return;
        }
        if (!data.take(Currency.CREDITS, afk.cost())) {
            deny();
            Text.send(plugin, viewer, "<red>You need <#FFD54F>✦<cost></#FFD54F> Celestial Jade for this upgrade. <gray>(/store)",
                    Text.ph("cost", Format.compact(afk.cost())));
            return;
        }
        data.afkLevel(pad.mode, level + 1);
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 0.8f, 1.2f);
        Text.send(plugin, viewer, pad.title + " <gray>upgraded to level <white><lvl></white>: <white><rate> " + pad.unit
                        + "/s <gray>and <#FFD54F>+<proc>% procs<gray>.",
                Text.ph("lvl", level + 1), Text.ph("rate", Format.compact(afk.rate(level + 1))),
                Text.ph("proc", Format.compact(afk.procBonus(level + 1))));
        redraw();
    }
}
