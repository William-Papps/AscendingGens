package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.cosmetic.Cosmetic;
import com.abyssalgens.cosmetic.CosmeticAuction;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

/** Phase 18B: pick a price (in Credits) and list a cosmetic on the AH. */
public final class CosmeticSellMenu extends Menu {

    private static final long[] STEPS = {1000, 100, 10};
    private static final int[] MINUS = {10, 11, 12}, PLUS = {16, 15, 14};

    private final Cosmetic cosmetic;
    private long price;

    public CosmeticSellMenu(AbyssalGens plugin, Player viewer, Cosmetic cosmetic, long price) {
        super(plugin, viewer, 4, Text.parse("<#FFD54F><bold>Sell: <reset>" + cosmetic.styled(0)));
        this.cosmetic = cosmetic;
        this.price = price;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        CosmeticAuction ah = plugin.cosmeticAuction();
        price = Math.max(ah.minPrice(), Math.min(ah.maxPrice(), price));

        double tax = ah.taxPercent();
        long get = Math.round(price * (1 - tax / 100.0));
        set(13, plugin.cosmetics().icon(cosmetic, cosmetic.styled(0), List.of(
                "<gray>Price: <#FFD54F><bold>⛃ " + Format.full(price) + "</bold> Celestial Jade",
                tax > 0 ? "<gray>You get: <#FFD54F>⛃ " + Format.full(get) + " <dark_gray>(" + Format.full(tax) + "% tax)" : "<gray>You get all of it.",
                "",
                "<dark_gray>⛃ " + Format.full(ah.minPrice()) + " - " + Format.full(ah.maxPrice())), true));

        for (int i = 0; i < STEPS.length; i++) {
            long step = STEPS[i];
            set(MINUS[i], Items.icon(Material.RED_STAINED_GLASS_PANE, "<red><bold>-" + Format.full(step), List.of(
                    "<gray>Shift-click: -" + Format.full(step * 10))), e -> {
                price -= e.isShiftClick() ? step * 10 : step;
                click();
                redraw();
            });
            set(PLUS[i], Items.icon(Material.LIME_STAINED_GLASS_PANE, "<#3DDC84><bold>+" + Format.full(step), List.of(
                    "<gray>Shift-click: +" + Format.full(step * 10))), e -> {
                price += e.isShiftClick() ? step * 10 : step;
                click();
                redraw();
            });
        }

        int listed = ah.of(viewer.getUniqueId()).size();
        set(31, Items.icon(Material.EMERALD_BLOCK, "<#3DDC84><bold>List it for ⛃ " + Format.full(price), List.of(
                "<gray>Your listings: <white>" + listed + "<dark_gray>/" + ah.maxListings(),
                "",
                "<yellow>➜ Click to list")), e -> {
            String why = ah.list(viewer, data, cosmetic, price);
            if (why != null) {
                deny();
                Text.send(plugin, viewer, "<red>" + why);
                return;
            }
            viewer.playSound(viewer.getLocation(), Sound.ENTITY_VILLAGER_YES, 0.7f, 1.2f);
            Text.send(plugin, viewer, "<gray>Listed " + cosmetic.styled(0) + " <gray>on the AH for <#FFD54F>⛃ "
                    + Format.full(price) + " Celestial Jade<gray>.");
            new CosmeticListingsMenu(plugin, viewer).open();
        });
        set(27, Items.icon(Material.ARROW, "<white>Back", List.of()), e -> {
            click();
            new CosmeticItemMenu(plugin, viewer, cosmetic).open();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }
}
