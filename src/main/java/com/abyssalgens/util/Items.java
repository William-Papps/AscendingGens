package com.abyssalgens.util;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Builds menu icons. Names/lore are MiniMessage and never italic. */
public final class Items {

    private Items() {}

    public static ItemStack icon(Material material) {
        ItemStack item = new ItemStack(material);
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.ATTRIBUTE_MODIFIERS, DataComponentTypes.UNBREAKABLE,
                        DataComponentTypes.ENCHANTMENTS, DataComponentTypes.POTION_CONTENTS)
                .build());
        return item;
    }

    public static ItemStack icon(Material material, String name, List<String> lore) {
        return icon(material, name, lore, false);
    }

    public static ItemStack icon(Material material, String name, List<String> lore, boolean glow, TagResolver... resolvers) {
        ItemStack item = icon(material);
        List<Component> lines = new ArrayList<>(lore.size());
        for (String line : lore) lines.add(Text.item(line, resolvers));
        item.editMeta(meta -> {
            meta.displayName(Text.item(name, resolvers));
            meta.lore(lines);
            if (glow) meta.setEnchantmentGlintOverride(true);
        });
        return item;
    }

    public static ItemStack filler(Material material) {
        ItemStack item = icon(material);
        item.editMeta(meta -> meta.displayName(Component.empty()));
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().hideTooltip(true).build());
        return item;
    }
}
