package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.cosmetic.Cosmetic;
import com.abyssalgens.cosmetic.Cosmetics;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.store.Store;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Phase 18C: /cosmetics - your 10 sets on one page. Click a set you own to wear it or sell it. */
public final class CosmeticsMenu extends Menu {

    public CosmeticsMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 5, Text.parse("<gradient:#FF4FD8:#2979FF:#00E676><bold>✦ Cosmetics"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Cosmetics cosmetics = plugin.cosmetics();
        Store store = plugin.store();
        Cosmetic worn = cosmetics.equipped(data);

        List<String> look = new ArrayList<>();
        look.add("<gray>Tag & name: <tag> <name>");
        look.add("");
        look.add("<gray>Omnitool skins owned: <white>" + cosmetics.ownedCount(data) + "<dark_gray>/" + cosmetics.all().size());
        if (cosmetics.allAccess(data)) look.add("<#FF5252>Staff: you have every skin.");
        set(4, Items.icon(Material.ARMOR_STAND, "<white><bold>Your Look", look, worn != null,
                Placeholder.component("tag", store.tag(data, 0)),
                Placeholder.parsed("name", store.styled(data, 0, viewer.getName(), "#FFFFFF"))));

        String prestige = Format.compact(data.prestige());
        int i = 0, k = 0;
        int[] skinSlots = {29, 31, 33};
        for (Cosmetic c : cosmetics.all()) {
            int slot;
            if (c.isSkin()) {
                if (k >= skinSlots.length) continue;
                slot = skinSlots[k++];
            } else {
                if (i >= CaseMenu.SET_SLOTS.length) continue;
                slot = CaseMenu.SET_SLOTS[i++];
            }
            boolean owned = cosmetics.owns(data, c);
            boolean on = cosmetics.wearing(data, c);
            List<String> lore = new ArrayList<>(c.preview(viewer.getName(), prestige));
            lore.add("");
            if (!owned) {
                lore.add("<red>🔒 Win it from the Christmas Case");
            } else {
                int copies = data.cosmeticCount(c.id());
                lore.add(on ? "<#3DDC84><bold>✔ Wearing" : "<#3DDC84>✔ Owned");
                if (copies > 1) lore.add("<gray>Copies: <white>x" + copies + " <dark_gray>(sell extras on the /ah)");
                lore.add("<yellow>➜ Click to wear / take off or sell");
            }
            org.bukkit.inventory.ItemStack icon = owned ? plugin.cosmetics().icon(c, c.styled(0), lore, on) : Items.icon(Material.GRAY_DYE, c.styled(0), lore, false);
            icon.setAmount(Math.max(1, Math.min(99, data.cosmeticCount(c.id()))));
            set(slot, icon, e -> {
                if (!owned) {
                    deny();
                    return;
                }
                click();
                new CosmeticItemMenu(plugin, viewer, c).open();
            });
        }

        var ah = plugin.cosmeticAuction();
        set(38, Items.icon(Material.GOLD_BLOCK, "<#FFD54F><bold>Cosmetic AH", List.of(
                "<gray>Buy Omnitool skins other", "<gray>players listed for Celestial Jade.",
                "",
                "<gray>Listings: <white>" + ah.browse().size(),
                "",
                "<yellow>➜ Click to browse")), e -> {
            click();
            new CosmeticAhMenu(plugin, viewer, 0).open();
        });
        set(40, Items.icon(Material.CHEST, "<gradient:#FF1744:#FFFFFF:#00E676><bold>❄ Christmas Case", List.of(
                "<gray>Win Omnitool skins for <#FFD54F>⛃ " + Format.full(cosmetics.price()) + " Celestial Jade<gray>.",
                cosmetics.released() ? "<#3DDC84>Open now!" : "<red>🔒 Locked - coming soon",
                "",
                "<yellow>➜ Click to warp there")), e -> {
            click();
            viewer.closeInventory();
            plugin.warps().warp(viewer, "case");
        });
        set(42, Items.icon(Material.WRITABLE_BOOK, "<#5EE6B0><bold>My Listings", List.of(
                "<gray>Sell: click a skin you own", "<gray>→ Sell on the AH.",
                "",
                "<gray>Listed: <white>" + ah.of(viewer.getUniqueId()).size() + "<dark_gray>/" + ah.maxListings(),
                "",
                "<yellow>➜ Click to see / take down")), e -> {
            click();
            new CosmeticListingsMenu(plugin, viewer).open();
        });
        set(44, Items.icon(Material.ARROW, "<gray>Close", List.of()), e -> viewer.closeInventory());
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }
}
