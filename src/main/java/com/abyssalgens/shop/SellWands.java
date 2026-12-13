package com.abyssalgens.shop;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.island.GenDrops;
import com.abyssalgens.island.Island;
import com.abyssalgens.island.IslandManager;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sell Wands (1x-5x, 10 uses, bought with Pearls in /shop).
 * Right-click the air to sell everything in your Collector, or a chest/barrel on your island
 * to sell the generator drops inside. Paid at your normal Money multi x the wand's multi.
 */
public final class SellWands {

    public static final int USES = 10;
    /** Pearl price of the 1x .. 5x wand. */
    public static final double[] COSTS = {1e6, 1e11, 1e13, 1e15, 1e17};
    private static final String[] COLORS = {"<#B0BEC5>", "<#3DDC84>", "<#4FC3F7>", "<#C77DFF>", "<#FFD54F>"};

    private final AbyssalGens plugin;
    private final NamespacedKey multiKey, usesKey, idKey;

    public SellWands(AbyssalGens plugin) {
        this.plugin = plugin;
        this.multiKey = new NamespacedKey(plugin, "sell_wand_multi");
        this.usesKey = new NamespacedKey(plugin, "sell_wand_uses");
        this.idKey = new NamespacedKey(plugin, "sell_wand_id");
    }

    public static int tiers() { return COSTS.length; }

    public static String color(int multi) { return COLORS[Math.max(0, Math.min(COLORS.length, multi) - 1)]; }

    public boolean isWand(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(multiKey, PersistentDataType.INTEGER);
    }

    public ItemStack create(int multi) {
        ItemStack item = new ItemStack(Material.BLAZE_ROD);
        item.editMeta(meta -> {
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(multiKey, PersistentDataType.INTEGER, multi);
            pdc.set(usesKey, PersistentDataType.INTEGER, USES);
            pdc.set(idKey, PersistentDataType.STRING, UUID.randomUUID().toString());
            meta.setMaxStackSize(1);
            meta.setEnchantmentGlintOverride(true);
        });
        describe(item, multi, USES);
        return item;
    }

    private void describe(ItemStack item, int multi, int uses) {
        ItemStack look = Items.icon(Material.BLAZE_ROD, color(multi) + "<bold>" + multi + "x Sell Wand", lore(multi, uses), true);
        ItemMeta lookMeta = look.getItemMeta();
        item.editMeta(meta -> {
            meta.displayName(lookMeta.displayName());
            meta.lore(lookMeta.lore());
        });
    }

    public static List<String> lore(int multi, int uses) {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Sells at <white>" + multi + "x <gray>your Spirit Stones multi.");
        lore.add("");
        lore.add("<#2FBF8A>Right-click <gray>the air to sell");
        lore.add("<gray>  the drops in your <white>inventory <gray>and <white>Collector<gray>.");
        lore.add("<#2FBF8A>Right-click <gray>a <white>chest <gray>on your domain");
        lore.add("<gray>  to sell the generator drops inside.");
        lore.add("");
        lore.add("<gray>Uses left: <white>" + uses + "<dark_gray>/" + USES);
        return lore;
    }

    /** Right-click with a wand on a block on an island (already cancelled by the caller). */
    public void use(Player player, Block block) {
        ItemStack wand = player.getInventory().getItemInMainHand();
        if (!isWand(wand)) return;
        PersistentDataContainer pdc = wand.getItemMeta().getPersistentDataContainer();
        int multi = pdc.getOrDefault(multiKey, PersistentDataType.INTEGER, 1);
        int uses = pdc.getOrDefault(usesKey, PersistentDataType.INTEGER, USES);

        IslandManager islands = plugin.islands();
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;

        double money;
        if (block != null && block.getState() instanceof Container container) {
            Island island = islands.islandAt(block);
            if (island == null || !island.isMember(player.getUniqueId())) {
                player.sendActionBar(Text.parse("<red>Use Sell Wands on chests on your own domain."));
                return;
            }
            money = sellContainer(island, data, container, multi);
            if (money <= 0) {
                player.sendActionBar(Text.parse("<red>There are no generator drops in there."));
                return;
            }
        } else {
            // anywhere else sells the drops in your inventory (phase 21) and your Collector
            Island island = islands.islandOf(player.getUniqueId());
            money = islands.drops().sellInventory(player, data, multi);
            if (island != null) money += islands.sell(island, data, 0, multi);
            if (money <= 0) {
                player.sendActionBar(Text.parse("<red>No generator drops in your inventory or Collector."));
                return;
            }
        }

        uses--;
        Text.send(plugin, player, "<gray>Sold for <#3DDC84>◆<money></#3DDC84> <dark_gray>(" + color(multi) + "<multi>x Sell Wand<dark_gray>)",
                Text.ph("money", Format.compact(money)), Text.ph("multi", multi));
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.1f);
        org.bukkit.Location fx = block != null ? block.getLocation().add(0.5, 1.1, 0.5) : player.getEyeLocation();
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, fx, 10, 0.3, 0.2, 0.3, 0);
        if (uses <= 0) {
            player.getInventory().setItemInMainHand(null);
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.8f, 1f);
            player.sendActionBar(Text.parse("<red>Your " + multi + "x Sell Wand ran out of uses."));
            return;
        }
        int left = uses;
        wand.editMeta(meta -> meta.getPersistentDataContainer().set(usesKey, PersistentDataType.INTEGER, left));
        describe(wand, multi, left);
        player.getInventory().setItemInMainHand(wand);
        player.sendActionBar(Text.parse("<gray>Sell Wand uses left: <white>" + left + "<dark_gray>/" + USES));
    }

    private double sellContainer(Island island, PlayerData data, Container container, int multi) {
        GenDrops drops = plugin.islands().drops();
        Inventory inv = container.getInventory();
        Map<Integer, Long> counts = new HashMap<>();
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            int tier = drops.tierOf(contents[i]);
            if (tier <= 0) continue;
            counts.merge(tier, (long) contents[i].getAmount(), Long::sum);
            inv.setItem(i, null);
        }
        if (counts.isEmpty()) return 0;
        return plugin.islands().sellDrops(island, data, counts, multi);
    }
}
