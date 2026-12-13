package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.island.GenOverclock;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Economy overhaul: Generator Overclock (/gens overclock). Shows the level, what it does to generator Money, the next
 * price, the prestige cap and when it rises, and buys 1 / 10 / max levels.
 */
public final class OverclockMenu extends Menu {

    public OverclockMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 3, Text.parse("<gradient:#FFD54F:#FF6D00><bold>Generator Overclock"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        GenOverclock oc = plugin.islands().settings().overclock();
        int level = data.genOverclock(), cap = oc.cap(data);
        List<String> info = new ArrayList<>();
        info.add("<gray>Makes <white>every</white> generator earn more Spirit Stones,");
        info.add("<gray>without placing more blocks.");
        info.add("");
        info.add("<gray>Level: <white>" + Format.full(level) + "<dark_gray>/" + Format.full(cap)
                + " <dark_gray>(max " + Format.full(oc.maxLevel()) + ")");
        info.add("<gray>Generator Spirit Stones: <#3DDC84>x" + Format.compact(oc.multi(data)));
        info.add("<gray>Each level: <#3DDC84>x" + Format.compact(oc.perLevel()));
        long next = oc.nextCapPrestige(data);
        if (data.prestige() < oc.unlockPrestige()) {
            info.add("");
            info.add("<red>Unlocks at Prestige " + Format.full(oc.unlockPrestige()));
        } else if (next > 0) {
            info.add("<dark_gray>The cap rises at Prestige " + Format.compact(next));
        }
        set(4, Items.icon(Material.BLAST_FURNACE, "<gradient:#FFD54F:#FF6D00><bold>Overclock", info, level > 0));

        int[] amounts = {1, 10, Integer.MAX_VALUE};
        int[] slots = {11, 13, 15};
        for (int i = 0; i < amounts.length; i++) {
            int wanted = amounts[i];
            int n = wanted == Integer.MAX_VALUE ? oc.affordable(data, wanted) : Math.min(wanted, Math.max(0, cap - level));
            double price = n <= 0 ? oc.cost(level, 1) : oc.cost(level, n);
            boolean can = n > 0 && data.has(Currency.MONEY, price);
            List<String> lore = new ArrayList<>();
            if (level >= cap) {
                lore.add(data.prestige() < oc.unlockPrestige() ? "<red>Locked" : "<red>At the cap for your prestige");
            } else {
                lore.add("<gray>Levels: <white>+" + Format.full(Math.max(1, n)));
                lore.add("<gray>Cost: <#3DDC84>◆" + Format.compact(price));
                lore.add("<gray>After: <#3DDC84>x" + Format.compact(Math.pow(oc.perLevel(), level + Math.max(1, n))) + " <gray>generator Spirit Stones");
                lore.add("");
                lore.add(can ? "<yellow>➜ Click to buy" : "<red>Not enough Spirit Stones");
            }
            String name = wanted == Integer.MAX_VALUE ? "<bold>Buy Max" : "<bold>Buy " + wanted;
            set(slots[i], Items.icon(can ? Material.LIME_DYE : Material.GRAY_DYE, (can ? "<#3DDC84>" : "<red>") + name, lore, false), e -> {
                int bought = oc.buy(data, wanted);
                if (bought <= 0) {
                    deny();
                    return;
                }
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_BLASTFURNACE_FIRE_CRACKLE, 1f, 1.2f);
                Text.send(plugin, viewer, "<gray>Overclock <white>+" + bought + "<gray> -> level <white>" + data.genOverclock()
                        + "<gray>: generators now earn <#3DDC84>x" + Format.compact(oc.multi(data)) + "<gray>.");
                redraw();
            });
        }
        set(22, Items.icon(Material.ARROW, "<gray>Back to the Generator Shop", List.of()), e -> {
            click();
            new GeneratorShopMenu(plugin, viewer).open();
        });
        fill(Material.ORANGE_STAINED_GLASS_PANE);
    }
}
