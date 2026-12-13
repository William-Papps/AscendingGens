package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.cosmetic.Cosmetic;
import com.abyssalgens.cosmetic.CosmeticAuction;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Phase 18B: the cosmetic Auction House. Click a listing twice to buy it. */
public final class CosmeticAhMenu extends Menu {

    private static final int PER_PAGE = 45;

    private int page;
    private String armed;

    public CosmeticAhMenu(AbyssalGens plugin, Player viewer, int page) {
        super(plugin, viewer, 6, Text.parse("<#FFD54F><bold>✦ Cosmetic AH"));
        this.page = page;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        CosmeticAuction ah = plugin.cosmeticAuction();
        List<CosmeticAuction.Listing> list = ah.browse();
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(pages - 1, page));
        boolean admin = plugin.store().isAdmin(viewer);

        for (int i = 0; i < PER_PAGE; i++) {
            int index = page * PER_PAGE + i;
            if (index >= list.size()) break;
            CosmeticAuction.Listing l = list.get(index);
            Cosmetic c = plugin.cosmetics().get(l.cosmetic());
            if (c == null) continue;
            boolean own = l.seller().equals(viewer.getUniqueId());
            int have = data.cosmeticCount(c.id());
            boolean isArmed = l.id().equals(armed);
            List<String> lore = new ArrayList<>();
            lore.add(c.isSkin() ? "<gray>Omnitool Skin" : "<gray>Cosmetic Set");
            lore.addAll(c.preview(viewer.getName(), com.abyssalgens.util.Format.compact(data.prestige())));
            lore.add("<gray>Seller: <white>" + l.sellerName());
            lore.add("<gray>Price: <#FFD54F><bold>⛃ " + Format.full(l.price()) + "</bold> Celestial Jade");
            lore.add("");
            if (own) {
                lore.add("<gray>Your listing <dark_gray>(take it down in My Listings)");
            } else {
                if (have > 0) lore.add("<dark_gray>You have x" + have + " already.");
                lore.add(isArmed ? "<#3DDC84><bold>Click again to buy!" : "<yellow>➜ Click to buy");
            }
            if (admin && !own) lore.add("<#FF5252>Admin: shift-click to take it down");
            set(i, plugin.cosmetics().icon(c, c.styled(0), lore, isArmed), e -> {
                if (admin && !own && e.isShiftClick()) {
                    String why = ah.cancel(viewer, l);
                    Text.send(plugin, viewer, why == null ? "<#FF5252>[Admin] <gray>Took down " + l.sellerName() + "'s " + c.styled(0)
                            + " <gray>(given back to them)." : "<red>" + why);
                    redraw();
                    return;
                }
                if (own) {
                    deny();
                    return;
                }
                if (!l.id().equals(armed)) {
                    armed = l.id();
                    click();
                    redraw();
                    return;
                }
                armed = null;
                String why = ah.buy(viewer, data, l);
                if (why != null) {
                    deny();
                    Text.send(plugin, viewer, "<red>" + why);
                } else {
                    viewer.playSound(viewer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
                    Text.send(plugin, viewer, "<gray>You bought " + c.styled(0) + " <gray>for <#FFD54F>⛃ "
                            + Format.full(l.price()) + " Celestial Jade<gray>! <dark_gray>(/cosmetics to wear it)");
                }
                redraw();
            });
        }
        if (list.isEmpty()) {
            set(22, Items.icon(Material.BARRIER, "<gray>Nothing listed yet.",
                    List.of("<gray>Sell yours: /cosmetics → click a", "<gray>set → Sell on the AH.")));
        }

        set(45, Items.icon(Material.ARROW, "<white>Back to Cosmetics", List.of()), e -> {
            click();
            new CosmeticsMenu(plugin, viewer).open();
        });
        if (page > 0) {
            set(47, Items.icon(Material.SPECTRAL_ARROW, "<white>Previous Page", List.of()), e -> {
                page--;
                armed = null;
                click();
                redraw();
            });
        }
        set(49, Items.icon(Material.SUNFLOWER, "<#FFD54F><bold>Your Celestial Jade", List.of(
                "<#FFD54F>⛃ " + Format.full(data.get(Currency.CREDITS)),
                "",
                "<gray>Listings: <white>" + list.size() + " <dark_gray>• <gray>page " + (page + 1) + "/" + pages), false));
        set(50, Items.icon(Material.WRITABLE_BOOK, "<#5EE6B0><bold>My Listings", List.of(
                "<gray>Listed: <white>" + ah.of(viewer.getUniqueId()).size() + "<dark_gray>/" + ah.maxListings(),
                "", "<yellow>➜ Click to see / take down")), e -> {
            click();
            new CosmeticListingsMenu(plugin, viewer).open();
        });
        if (page < pages - 1) {
            set(51, Items.icon(Material.SPECTRAL_ARROW, "<white>Next Page", List.of()), e -> {
                page++;
                armed = null;
                click();
                redraw();
            });
        }
        fill(Material.YELLOW_STAINED_GLASS_PANE);
    }
}
