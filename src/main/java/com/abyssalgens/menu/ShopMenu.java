package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** /shop: Generators, Blocks, Decoration, Water Bucket, Tools (24E) and Sell Wands. */
public final class ShopMenu extends Menu {

    public static final double WATER_PRICE = 250;

    public ShopMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 5, Text.parse("<gradient:#FFD54F:#3DDC84><bold>Shop"));
    }

    @Override
    protected void draw() {
        if (plugin.tutorial() != null) plugin.tutorial().trigger(viewer, "shop"); // 16C
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        set(4, Items.icon(Material.EMERALD, "<gradient:#FFD54F:#3DDC84><bold>Shop", List.of(
                "<gray>Spirit Stones: <#3DDC84>◆" + Format.compact(data.get(Currency.MONEY)),
                "<gray>Spirit Pearls: <#C77DFF>◉" + Format.compact(data.get(Currency.PEARLS))), true));

        set(20, Items.icon(Material.HOPPER, "<gradient:#7DF0C4:#F2C14E><bold>Generators", List.of(
                "<gray>Buy generators for your domain.", "", "<yellow>➜ Click to open"), false), e -> {
            click();
            new GeneratorShopMenu(plugin, viewer).open();
        });
        set(22, Items.icon(Material.GRASS_BLOCK, "<#3DDC84><bold>Blocks", List.of(
                "<gray>Building blocks for your domain.", "<gray>Paid with <#3DDC84>Spirit Stones<gray>.", "", "<yellow>➜ Click to open"), false), e -> {
            click();
            new ShopCategoryMenu(plugin, viewer, ShopCategoryMenu.Category.BLOCKS).open();
        });
        set(24, Items.icon(Material.LANTERN, "<#FFD54F><bold>Decoration", List.of(
                "<gray>Lights, plants, furniture and more.", "<gray>Paid with <#3DDC84>Spirit Stones<gray>.", "", "<yellow>➜ Click to open"), false), e -> {
            click();
            new ShopCategoryMenu(plugin, viewer, ShopCategoryMenu.Category.DECORATION).open();
        });
        set(29, Items.icon(Material.WATER_BUCKET, "<#4FC3F7><bold>Water Bucket", List.of(
                "<gray>Price: <#3DDC84>◆" + Format.compact(WATER_PRICE), "", "<#2FBF8A>Click <gray>buy 1"), false), e -> {
            if (!data.take(Currency.MONEY, WATER_PRICE)) {
                deny();
                Text.send(plugin, viewer, "<red>You need <#3DDC84>◆<cost></#3DDC84> for a Water Bucket.",
                        Text.ph("cost", Format.compact(WATER_PRICE)));
                return;
            }
            give(viewer, new ItemStack(Material.WATER_BUCKET));
            viewer.playSound(viewer.getLocation(), Sound.ITEM_BUCKET_FILL, 0.7f, 1.2f);
            redraw();
        });
        // 24E: Netherite tools with Efficiency XXV
        set(31, Items.icon(Material.NETHERITE_PICKAXE, "<gradient:#B388FF:#7C4DFF><bold>Tools", List.of(
                "<gray>Netherite tools with <white>Efficiency XXV",
                "<gray>and Unbreakable, for building.",
                "<gray>Paid with <#3DDC84>Spirit Stones<gray>.", "", "<yellow>➜ Click to open"), true), e -> {
            click();
            new ShopToolsMenu(plugin, viewer).open();
        });
        set(33, Items.icon(Material.BLAZE_ROD, "<#FF8A65><bold>Sell Wands", List.of(
                "<gray>1x - 5x wands with 10 uses.", "<gray>Sell your Collector or chests", "<gray>at a bonus multi.",
                "<gray>Paid with <#C77DFF>Spirit Pearls<gray>.", "", "<yellow>➜ Click to open"), true), e -> {
            click();
            new SellWandMenu(plugin, viewer).open();
        });
        fill(Material.LIME_STAINED_GLASS_PANE);
    }

    /** Gives items, dropping what doesn't fit at the player's feet. */
    static void give(Player player, ItemStack item) {
        for (ItemStack left : player.getInventory().addItem(item).values()) {
            player.getWorld().dropItem(player.getLocation(), left);
        }
    }
}
