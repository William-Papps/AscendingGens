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
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** /shop -> Blocks or Decoration. Left = 1, right = 16, shift = 64. Paid with Money. */
public final class ShopCategoryMenu extends Menu {

    public enum Category {
        BLOCKS("<#3DDC84><bold>Blocks", Material.GREEN_STAINED_GLASS_PANE, 10, List.of(
                Material.GRASS_BLOCK, Material.DIRT, Material.STONE, Material.COBBLESTONE, Material.STONE_BRICKS,
                Material.SMOOTH_STONE, Material.DEEPSLATE_BRICKS, Material.POLISHED_DEEPSLATE, Material.BRICKS,
                Material.SANDSTONE, Material.SAND, Material.GLASS, Material.OAK_PLANKS, Material.SPRUCE_PLANKS,
                Material.BIRCH_PLANKS, Material.DARK_OAK_PLANKS, Material.CHERRY_PLANKS, Material.OAK_LOG,
                Material.QUARTZ_BLOCK, Material.PRISMARINE_BRICKS, Material.DARK_PRISMARINE, Material.CALCITE,
                Material.TUFF_BRICKS, Material.MUD_BRICKS, Material.WHITE_CONCRETE, Material.BLACK_CONCRETE,
                Material.CYAN_CONCRETE, Material.LIGHT_BLUE_CONCRETE)),
        DECORATION("<#FFD54F><bold>Decoration", Material.YELLOW_STAINED_GLASS_PANE, 25, List.of(
                Material.TORCH, Material.LANTERN, Material.SOUL_LANTERN, Material.SEA_LANTERN, Material.GLOWSTONE,
                Material.END_ROD, Material.CAMPFIRE, Material.CHEST, Material.BARREL, Material.BOOKSHELF,
                Material.FLOWER_POT, Material.POPPY, Material.DANDELION, Material.OAK_LEAVES, Material.AZALEA_LEAVES,
                Material.VINE, Material.OAK_FENCE, Material.OAK_FENCE_GATE, Material.OAK_DOOR, Material.OAK_TRAPDOOR,
                Material.LADDER, Material.OAK_SIGN, Material.GLASS_PANE, Material.IRON_BARS, Material.STONE_BRICK_STAIRS,
                Material.STONE_BRICK_SLAB, Material.WHITE_CARPET, Material.ITEM_FRAME));

        final String title;
        final Material pane;
        final double price;
        final List<Material> items;

        Category(String title, Material pane, double price, List<Material> items) {
            this.title = title;
            this.pane = pane;
            this.price = price;
            this.items = items;
        }
    }

    private static final int[] SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43};

    private final Category category;

    public ShopCategoryMenu(AbyssalGens plugin, Player viewer, Category category) {
        super(plugin, viewer, 6, Text.parse(category.title));
        this.category = category;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        set(4, Items.icon(Material.EMERALD, category.title, List.of(
                "<gray>Spirit Stones: <#3DDC84>◆" + Format.compact(data.get(Currency.MONEY)),
                "<gray>Every item: <#3DDC84>◆" + Format.compact(category.price) + " <gray>each"), true));
        for (int i = 0; i < category.items.size() && i < SLOTS.length; i++) {
            Material mat = category.items.get(i);
            set(SLOTS[i], Items.icon(mat, "<white><lang:" + mat.translationKey() + ">", List.of(
                    "<gray>Price: <#3DDC84>◆" + Format.compact(category.price) + " <gray>each",
                    "",
                    "<#2FBF8A>Left-click <gray>buy 1",
                    "<#2FBF8A>Right-click <gray>buy 16",
                    "<#2FBF8A>Shift-click <gray>buy 64"), false), e -> buy(data, mat, e));
        }
        set(49, Items.icon(Material.ARROW, "<gray>Back", List.of()), e -> {
            click();
            new ShopMenu(plugin, viewer).open();
        });
        fill(category.pane);
    }

    private void buy(PlayerData data, Material mat, InventoryClickEvent e) {
        int amount = e.isShiftClick() ? 64 : e.isRightClick() ? 16 : 1;
        double cost = category.price * amount;
        if (!data.take(Currency.MONEY, cost)) {
            deny();
            Text.send(plugin, viewer, "<red>You need <#3DDC84>◆<cost></#3DDC84> for that.", Text.ph("cost", Format.compact(cost)));
            return;
        }
        int left = amount;
        while (left > 0) {
            int n = Math.min(left, mat.getMaxStackSize());
            ShopMenu.give(viewer, new ItemStack(mat, n));
            left -= n;
        }
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.3f);
        redraw();
    }
}
