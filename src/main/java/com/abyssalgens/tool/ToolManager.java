package com.abyssalgens.tool;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.enchant.Enchant;
import com.abyssalgens.gameplay.Tier;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * The Omnitool: one unbreakable, soulbound item per player that is a Pickaxe, Hoe or Fishing Rod.
 * Enchant levels are stored in PlayerData; the item is just a view that gets rebuilt when needed.
 */
public final class ToolManager {

    private static final int MAX_LORE_ENCHANTS = 14;

    private final AbyssalGens plugin;
    private final NamespacedKey ownerKey;

    public ToolManager(AbyssalGens plugin) {
        this.plugin = plugin;
        this.ownerKey = new NamespacedKey(plugin, "omnitool_owner");
    }

    public boolean isTool(ItemStack item) {
        return item != null && !item.isEmpty() && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(ownerKey, PersistentDataType.STRING);
    }

    public boolean isHolding(Player player) {
        return isTool(player.getInventory().getItemInMainHand());
    }

    /** Inventory slot of the player's own Omnitool, or -1. */
    public int findSlot(Player player) {
        PlayerInventory inv = player.getInventory();
        String uuid = player.getUniqueId().toString();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (isTool(item) && uuid.equals(owner(item))) return i;
        }
        return -1;
    }

    /** Gives the player an Omnitool if they don't have one and removes any that aren't theirs. */
    public void ensure(Player player) {
        PlayerInventory inv = player.getInventory();
        String uuid = player.getUniqueId().toString();
        PlayerData taken = plugin.data().get(player.getUniqueId());
        if (taken != null && taken.toolTaken()) { // 29D: staff took it - remove any copy, give none
            removeAll(player);
            return;
        }
        boolean found = false;
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (!isTool(item)) continue;
            if (!uuid.equals(owner(item)) || found) {
                inv.setItem(i, null); // someone else's, or a duplicate
            } else {
                found = true;
            }
        }
        if (found) {
            refresh(player);
            return;
        }
        ItemStack tool = build(player);
        if (inv.getItem(0) == null || inv.getItem(0).isEmpty()) {
            inv.setItem(0, tool);
            return;
        }
        HashMap<Integer, ItemStack> left = inv.addItem(tool);
        if (!left.isEmpty()) {
            Text.send(plugin, player, "<red>Your inventory is full! Free a slot and type <white>/omnitool<red>.");
        }
    }

    /** 29D: removes every Omnitool from the player's inventory (and cursor). Returns how many were removed. */
    public int removeAll(Player player) {
        PlayerInventory inv = player.getInventory();
        int removed = 0;
        for (int i = 0; i < inv.getSize(); i++) {
            if (isTool(inv.getItem(i))) {
                inv.setItem(i, null);
                removed++;
            }
        }
        if (isTool(player.getItemOnCursor())) {
            player.setItemOnCursor(null);
            removed++;
        }
        return removed;
    }

    /** Rebuilds the item in place (after a mode change, enchant purchase, level up ...). */
    public void refresh(Player player) {
        int slot = findSlot(player);
        if (slot >= 0) player.getInventory().setItem(slot, build(player));
    }

    public void setMode(Player player, ToolMode mode, boolean announce) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null || data.mode() == mode) return;
        data.mode(mode);
        refresh(player);
        if (announce) {
            player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_DIAMOND, 0.6f, 1.6f);
            player.sendActionBar(Text.parse("<gray>Omnitool: <#00E5FF><bold><mode>", Text.ph("mode", mode.display())));
        }
    }

    public ItemStack build(Player player) {
        PlayerData data = plugin.data().getOrLoad(player.getUniqueId(), player.getName());
        ToolMode mode = data.mode();
        ToolUpgrades upgrades = plugin.toolUpgrades();
        ToolUpgrades.Skin skin = upgrades.worn(data, mode);
        ItemStack item = upgrades.item(skin);
        // 18H: a Christmas skin from the case changes only the look (level, tier and boosts stay)
        String xmas = plugin.cosmetics() == null ? null : plugin.cosmetics().toolModel(data, mode);
        if (xmas != null) com.abyssalgens.util.CustomModels.setModel(item, xmas);
        int toolLevel = data.toolLevel(mode);

        List<Component> lore = new ArrayList<>();
        Tier tier = plugin.selectors().selected(data, mode);
        com.abyssalgens.perk.Perks.Rolled perk = plugin.perks().equipped(data, mode);
        lore.add(Text.item("<dark_gray>Soulbound · Unbreakable"));
        lore.add(Component.empty());
        lore.add(Text.item("<gray>Mode: <#00E5FF><mode>", Text.ph("mode", mode.display())));
        StringBuilder boost = new StringBuilder();
        for (com.abyssalgens.currency.Reward r : upgrades.boosts(mode)) {
            boost.append(' ').append(r.tag()).append(r.symbol()).append(" x")
                    .append(com.abyssalgens.util.Format.compact(upgrades.multi(mode, toolLevel, r)));
        }
        lore.add(Text.item("<gray>Tool: " + skin.styled() + " <gray>Tier <white>" + upgrades.tierOn(mode, toolLevel)
                + "<dark_gray>/" + ToolUpgrades.TIERS_PER_TOOL + boost));
        lore.add(Text.item("<gray>" + mode.selectorName() + ": <white><tier>", Text.ph("tier", tier.name())));
        lore.add(Text.item("<gray>Perk: " + (perk == null ? "<dark_gray>None" : plugin.perks().display(perk))));
        lore.add(Text.item("<gray>Ascension <white><prestige> <dark_gray>· <#B388FF>Level <xp>",
                Text.ph("xp", com.abyssalgens.util.Format.full(data.level())),
                Text.ph("prestige", com.abyssalgens.util.Format.full(data.prestige()))));

        List<Enchant> owned = new ArrayList<>();
        for (Enchant e : plugin.enchants().enchants(mode)) {
            if (data.enchant(e.id()) > 0) owned.add(e);
        }
        if (!owned.isEmpty()) {
            lore.add(Component.empty());
            lore.add(Text.item("<gradient:#00F5FF:#0066FF><bold>Enchants"));
            for (int i = 0; i < Math.min(owned.size(), MAX_LORE_ENCHANTS); i++) {
                Enchant e = owned.get(i);
                lore.add(Text.item(e.mark() + " <#4FC3F7><name> <white><level>",
                        Text.ph("name", e.name()), Text.ph("level", data.enchant(e.id()))));
            }
            if (owned.size() > MAX_LORE_ENCHANTS) {
                lore.add(Text.item("<dark_gray>... and <count> more", Text.ph("count", owned.size() - MAX_LORE_ENCHANTS)));
            }
        }
        lore.add(Component.empty());
        lore.add(Text.item("<#00B4FF>[F] <gray>Switch mode"));
        lore.add(Text.item("<#00B4FF>[Right-Click] <gray>Open menu <dark_gray>(at the pond: cast)"));

        item.editMeta(meta -> {
            meta.displayName(Text.item("<gradient:#00F5FF:#0066FF><bold>Omnitool</bold></gradient> <dark_gray>(<#00E5FF><mode><dark_gray>)",
                    Text.ph("mode", mode.display())));
            meta.lore(lore);
            meta.setUnbreakable(true);
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, player.getUniqueId().toString());
        });
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.ATTRIBUTE_MODIFIERS, DataComponentTypes.UNBREAKABLE)
                .build());
        return item;
    }

    private String owner(ItemStack item) {
        return item.getItemMeta().getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
    }

    /** Used by menus to show a matching icon. */
    public ItemStack icon(ToolMode mode) {
        return Items.icon(mode.material());
    }

    /** Menu icon that looks like the skin. */
    public ItemStack skinIcon(ToolUpgrades.Skin skin, String name, List<String> lore, boolean glow) {
        ItemStack base = Items.icon(skin.material(), name, lore, glow);
        ItemStack look = plugin.toolUpgrades().item(skin);
        if (look.hasData(DataComponentTypes.ITEM_MODEL)) {
            base.setData(DataComponentTypes.ITEM_MODEL, look.getData(DataComponentTypes.ITEM_MODEL));
        }
        if (look.hasData(DataComponentTypes.CUSTOM_MODEL_DATA)) { // older clients
            base.setData(DataComponentTypes.CUSTOM_MODEL_DATA, look.getData(DataComponentTypes.CUSTOM_MODEL_DATA));
        }
        return base;
    }
}
