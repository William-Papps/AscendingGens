package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * 24E /shop -> Tools: Netherite tools with Efficiency XXV (instant breaking) and Unbreakable, for building on your
 * island. Paid with Money; price in config.yml shop.tool-price (default $25,000 each). They don't earn anything in
 * the Mine / Farm / Lake: only the Omnitool does.
 */
public final class ShopToolsMenu extends Menu {

    private static final Material[] TOOLS = {Material.NETHERITE_PICKAXE, Material.NETHERITE_AXE,
            Material.NETHERITE_SHOVEL, Material.NETHERITE_HOE};
    private static final int[] SLOTS = {19, 21, 23, 25};

    public ShopToolsMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 5, Text.parse("<gradient:#B388FF:#7C4DFF><bold>Tools"));
    }

    private double price() {
        return Math.max(0, plugin.getConfig().getDouble("shop.tool-price", 25_000));
    }

    /** The tool you get: Netherite, Efficiency XXV, Unbreakable. */
    public static ItemStack tool(Material material) {
        ItemStack item = new ItemStack(material);
        // the look comes from the asset registry (tool.builder.<kind>); the item stays the real Netherite tool
        var assets = com.ascendinggens.assets.Assets.get();
        if (assets != null) {
            String kind = material.name().substring(material.name().lastIndexOf('_') + 1).toLowerCase(java.util.Locale.ROOT);
            ItemStack look = assets.item("tool.builder." + kind);
            if (look.hasData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL)) {
                item.setData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL,
                        look.getData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL));
            }
        }
        item.addUnsafeEnchantment(Enchantment.EFFICIENCY, 25);
        item.editMeta(meta -> {
            meta.setUnbreakable(true);
            meta.lore(List.of(Text.item("<gray>Breaks blocks instantly."),
                    Text.item("<dark_gray>For building on your domain.")));
        });
        return item;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        double price = price();
        set(4, Items.icon(Material.NETHERITE_INGOT, "<gradient:#B388FF:#7C4DFF><bold>Tools", List.of(
                "<gray>Netherite tools with <white>Efficiency XXV",
                "<gray>and <white>Unbreakable<gray>: blocks break instantly.",
                "<dark_gray>For building. Only the Omnitool earns",
                "<dark_gray>in the Mine, Farm and Lake.",
                "",
                "<gray>Spirit Stones: <#3DDC84>◆" + Format.compact(data.get(Currency.MONEY))), true));
        for (int i = 0; i < TOOLS.length; i++) {
            Material m = TOOLS[i];
            ItemStack icon = tool(m);
            icon.editMeta(meta -> {
                meta.displayName(Text.item("<#B388FF><bold><lang:" + m.translationKey() + ">"));
                meta.lore(List.of(
                        Text.item("<gray>Efficiency <white>XXV <dark_gray>· <gray>Unbreakable"),
                        Text.item(""),
                        Text.item("<gray>Price: <#3DDC84>◆" + Format.compact(price)),
                        Text.item(""),
                        Text.item("<#2FBF8A>Click <gray>buy 1")));
            });
            set(SLOTS[i], icon, e -> buy(data, m, price));
        }
        set(40, Items.icon(Material.ARROW, "<gray>Back", List.of()), e -> {
            click();
            new ShopMenu(plugin, viewer).open();
        });
        fill(Material.PURPLE_STAINED_GLASS_PANE);
    }

    private void buy(PlayerData data, Material m, double price) {
        if (!data.take(Currency.MONEY, price)) {
            deny();
            Text.send(plugin, viewer, "<red>You need <#3DDC84>◆<cost></#3DDC84> for that.", Text.ph("cost", Format.compact(price)));
            return;
        }
        ShopMenu.give(viewer, tool(m));
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 0.7f, 1.2f);
        Text.send(plugin, viewer, "<gray>Bought a <#B388FF><lang:" + m.translationKey() + "></#B388FF> <gray>with Efficiency XXV for <#3DDC84>◆<cost><gray>.",
                Text.ph("cost", Format.compact(price)));
        redraw();
    }
}
