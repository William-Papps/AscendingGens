package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.shop.SellWands;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** /shop -> Sell Wands: 1x-5x wands, 10 uses each, bought with Pearls. */
public final class SellWandMenu extends Menu {

    public SellWandMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 4, Text.parse("<#FF8A65><bold>Sell Wands"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        double money = plugin.islands().multiplier(data);
        set(4, Items.icon(Material.BLAZE_ROD, "<#FF8A65><bold>Sell Wands", List.of(
                "<gray>Spirit Pearls: <#C77DFF>◉" + Format.compact(data.get(Currency.PEARLS)),
                "<gray>Your Spirit Stones multi: <#3DDC84>x" + Format.compact(money),
                "",
                "<gray>A wand sells at its multi on top",
                "<gray>of your Spirit Stones multi. Each sale",
                "<gray>uses 1 of its <white>" + SellWands.USES + " <gray>uses."), true));

        for (int i = 0; i < SellWands.tiers(); i++) {
            int multi = i + 1;
            double cost = SellWands.COSTS[i];
            boolean afford = data.has(Currency.PEARLS, cost);
            List<String> lore = new ArrayList<>(SellWands.lore(multi, SellWands.USES));
            lore.add("<gray>Sells at: <#3DDC84>x" + Format.compact(money * multi));
            lore.add("");
            lore.add("<gray>Price: <#C77DFF>◉" + Format.compact(cost) + " Spirit Pearls");
            lore.add(afford ? "<yellow>➜ Click to buy" : "<red>Not enough Spirit Pearls");
            set(11 + i, Items.icon(Material.BLAZE_ROD, SellWands.color(multi) + "<bold>" + multi + "x Sell Wand", lore, true), e -> {
                if (!data.take(Currency.PEARLS, cost)) {
                    deny();
                    Text.send(plugin, viewer, "<red>You need <#C77DFF>◉<cost></#C77DFF> Spirit Pearls for a <multi>x Sell Wand.",
                            Text.ph("cost", Format.compact(cost)), Text.ph("multi", multi));
                    return;
                }
                ShopMenu.give(viewer, plugin.sellWands().create(multi));
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.5f);
                Text.send(plugin, viewer, "<gray>Bought a " + SellWands.color(multi) + "<multi>x Sell Wand <gray>for <#C77DFF>◉<cost><gray>.",
                        Text.ph("multi", multi), Text.ph("cost", Format.compact(cost)));
                redraw();
            });
        }
        set(31, Items.icon(Material.ARROW, "<gray>Back", List.of()), e -> {
            click();
            new ShopMenu(plugin, viewer).open();
        });
        fill(Material.ORANGE_STAINED_GLASS_PANE);
    }
}
