package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.cosmetic.Cosmetic;
import com.abyssalgens.cosmetic.CosmeticAuction;
import com.abyssalgens.cosmetic.Cosmetics;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Phase 18B/18C: what to do with a set you own: wear it / take it off, or sell it on the AH. */
public final class CosmeticItemMenu extends Menu {

    private final Cosmetic cosmetic;

    public CosmeticItemMenu(AbyssalGens plugin, Player viewer, Cosmetic cosmetic) {
        super(plugin, viewer, 3, Text.parse("<gradient:#FF4FD8:#2979FF:#00E676><bold>✦ " + cosmetic.name() + (cosmetic.isSkin() ? " Skin" : " Set")));
        this.cosmetic = cosmetic;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Cosmetics cosmetics = plugin.cosmetics();
        CosmeticAuction ah = plugin.cosmeticAuction();
        boolean worn = cosmetics.wearing(data, cosmetic);
        boolean won = data.hasCosmetic(cosmetic.id());

        List<String> about = new ArrayList<>(cosmetic.preview(viewer.getName(), Format.compact(data.prestige())));
        int copies = data.cosmeticCount(cosmetic.id());
        if (copies > 0) about.add("<gray>Copies: <white>x" + copies);
        var top = plugin.cosmetics().icon(cosmetic, cosmetic.styled(0), about, worn);
        top.setAmount(Math.max(1, Math.min(99, copies)));
        set(4, top);

        set(11, Items.icon(worn ? Material.BARRIER : Material.LIME_DYE, worn ? "<red><bold>Take Off" : "<#3DDC84><bold>Wear It",
                cosmetic.isSkin()
                        ? List.of(worn ? "<gray>Your " + cosmetic.tool().display() + " wears it now." : "<gray>Puts it on your Omnitool's",
                                worn ? "" : "<white>" + cosmetic.tool().display() + "<gray>. Level and boosts stay.")
                        : List.of(worn ? "<gray>You're wearing it now." : "<gray>Rank Style, Chat Color and Glow", worn ? "" : "<gray>all go on at once."), false), e -> {
            boolean now = cosmetics.toggle(viewer, data, cosmetic);
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, now ? 1.4f : 0.8f);
            Text.send(plugin, viewer, now ? "<gray>You're now wearing the " + cosmetic.styled(0) + "<gray>."
                    : "<gray>You took off the " + cosmetic.styled(0) + "<gray>.");
            redraw();
        });

        CosmeticAuction.Listing cheapest = ah.cheapest(cosmetic.id());
        List<String> sell = new ArrayList<>();
        sell.add("<gray>List one copy for Celestial Jade.");
        sell.add("<gray>It leaves your cosmetics until it sells");
        sell.add("<gray>(or you take it down in My Listings).");
        if (copies > 1) sell.add("<gray>You keep the other <white>" + (copies - 1) + "<gray>.");
        else if (copies == 1) sell.add("<#FFAB40>It's your only copy!");
        sell.add("");
        sell.add("<gray>Cheapest on the AH now: " + (cheapest == null ? "<dark_gray>none listed"
                : "<#FFD54F>⛃ " + Format.full(cheapest.price())));
        sell.add("");
        sell.add(won ? "<yellow>➜ Click to pick a price" : "<red>Staff copies can't be sold.");
        set(15, Items.icon(Material.GOLD_INGOT, "<#FFD54F><bold>Sell on the AH", sell, false), e -> {
            if (!won) {
                deny();
                return;
            }
            click();
            long start = cheapest != null ? cheapest.price() : Math.max(ah.minPrice(), plugin.cosmetics().price());
            new CosmeticSellMenu(plugin, viewer, cosmetic, start).open();
        });

        set(18, Items.icon(Material.ARROW, "<white>Back", List.of()), e -> {
            click();
            new CosmeticsMenu(plugin, viewer).open();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }
}
