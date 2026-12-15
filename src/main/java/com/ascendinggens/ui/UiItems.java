package com.ascendinggens.ui;

import com.abyssalgens.util.Text;
import com.ascendinggens.assets.Assets;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Menu items built from asset IDs (never from materials), with MiniMessage name and lore. */
public final class UiItems {
    private UiItems() {}

    public static ItemStack of(String assetId, String name, List<String> lore, TagResolver... resolvers) {
        return of(assetId, name, lore, false, resolvers);
    }

    public static ItemStack of(String assetId, String name, List<String> lore, boolean glow, TagResolver... resolvers) {
        ItemStack item = Assets.get().item(assetId);
        List<Component> lines = new ArrayList<>(lore.size());
        for (String line : com.abyssalgens.util.Items.tidy(lore)) lines.add(Text.item(line, resolvers));
        item.editMeta(meta -> {
            meta.displayName(Text.item(name, resolvers));
            meta.lore(lines);
            if (glow) meta.setEnchantmentGlintOverride(true);
            meta.addItemFlags(ItemFlag.values());
        });
        return item;
    }

    /** An empty-looking filler (no name, no tooltip). */
    public static ItemStack filler() {
        ItemStack item = Assets.get().item("ui.common.filler");
        item.editMeta(meta -> meta.setHideTooltip(true));
        return item;
    }

    /** A progress bar in text: filled and empty cells. */
    public static String bar(double fraction, int cells, String fullColor, String emptyColor) {
        int full = (int) Math.round(Math.max(0, Math.min(1, fraction)) * cells);
        return "<" + fullColor + ">" + "▮".repeat(full) + "<" + emptyColor + ">" + "▯".repeat(cells - full);
    }
}
