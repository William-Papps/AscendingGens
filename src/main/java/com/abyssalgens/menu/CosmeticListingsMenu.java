package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.cosmetic.Cosmetic;
import com.abyssalgens.cosmetic.CosmeticAuction;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/** Phase 18B: your cosmetics on the AH. Click one to take it down (you get it back). */
public final class CosmeticListingsMenu extends Menu {

    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};

    public CosmeticListingsMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 4, Text.parse("<#FFD54F><bold>✦ My Listings"));
    }

    @Override
    protected void draw() {
        CosmeticAuction ah = plugin.cosmeticAuction();
        List<CosmeticAuction.Listing> mine = ah.of(viewer.getUniqueId());
        for (int i = 0; i < mine.size() && i < SLOTS.length; i++) {
            CosmeticAuction.Listing l = mine.get(i);
            Cosmetic c = plugin.cosmetics().get(l.cosmetic());
            if (c == null) continue;
            set(SLOTS[i], plugin.cosmetics().icon(c, c.styled(0), List.of(
                    "<gray>Price: <#FFD54F>⛃ " + Format.full(l.price()) + " Celestial Jade",
                    "",
                    "<red>➜ Click to take it down"), false), e -> {
                String why = ah.cancel(viewer, l);
                if (why != null) {
                    deny();
                    Text.send(plugin, viewer, "<red>" + why);
                } else {
                    click();
                    Text.send(plugin, viewer, "<gray>Took " + c.styled(0) + " <gray>off the AH. It's back in your cosmetics.");
                }
                redraw();
            });
        }
        if (mine.isEmpty()) {
            set(13, Items.icon(Material.BARRIER, "<gray>You have nothing listed.", List.of(
                    "<gray>/cosmetics → click a set", "<gray>→ Sell on the AH.")));
        }
        set(27, Items.icon(Material.ARROW, "<white>Back to Cosmetics", List.of()), e -> {
            click();
            new CosmeticsMenu(plugin, viewer).open();
        });
        set(31, Items.icon(Material.GOLD_BLOCK, "<#FFD54F><bold>Browse the AH", List.of("<yellow>➜ Click")), e -> {
            click();
            new CosmeticAhMenu(plugin, viewer, 0).open();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }
}
