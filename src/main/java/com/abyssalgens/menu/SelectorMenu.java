package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Tier;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Opened by the Ore / Crop / Fish Selector NPCs. Higher tiers unlock with prestige.
 * Tiers are vanilla items: the ore, crop or catch itself when unlocked, with a glint when selected, and gray dye when
 * locked. The pack's own tiles (CustomModels.zone) replace them only with resource-pack.selector-models on.
 */
public final class SelectorMenu extends Menu {

    /** 45 tiers fill the top 5 rows; the bottom row is info. */
    private static final int SLOTS = 45;

    private final ToolMode mode;

    public SelectorMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 6, plugin.models().gui().title("selector_" + mode.selectorKey(), mode.selectorName() + " Selector"),
                Text.parse("<gradient:#7DF0C4:#F2C14E><bold>" + mode.selectorName() + " Selector"));
        this.mode = mode;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Tier current = plugin.selectors().selected(data, mode);
        String unit = switch (mode) {
            case PICKAXE -> "block";
            case HOE -> "crop";
            case ROD -> "catch";
        };

        List<Tier> tiers = plugin.selectors().tiers(mode);
        for (int i = 0; i < tiers.size() && i < SLOTS; i++) {
            Tier tier = tiers.get(i);
            boolean selected = tier.equals(current);
            boolean unlocked = plugin.selectors().unlocked(data, tier);

            List<String> lore = new ArrayList<>();
            // 43: the state first, so it can't be missed
            if (selected) lore.add("<green><bold>✔ SELECTED</bold> <gray>(you're " + verbing() + " this)");
            else if (unlocked) lore.add("<#3FE0D0><bold>UNLOCKED</bold>");
            else lore.add("<red><bold>🔒 LOCKED</bold> <gray>(Prestige " + Format.full(tier.prestige()) + ", you're "
                    + Format.full(data.prestige()) + ")");
            lore.add("");
            if (tier.zone() != null) lore.add("<dark_aqua>❀ Zone: <aqua>" + tier.zone());
            lore.add("<dark_gray>Tier " + tier.number() + "/" + tiers.size());
            lore.add("");
            // 14A: base stats only, so they read the same for everyone (your multis still apply when you use it)
            lore.add("<gray>Per " + unit + " <dark_gray>(base, before multis):");
            for (Reward r : Reward.values()) {
                if (r == Reward.SHARDS) continue;
                double v = tier.reward(r);
                if (v > 0) lore.add(" " + r.tag() + r.symbol() + " <white>" + Format.compact(v) + " " + r.tag() + r.displayName());
            }
            lore.add("");
            if (selected) lore.add("<green>✔ Selected");
            else if (unlocked) lore.add("<#2FBF8A>➜ Click to select");
            else lore.add("<red>🔒 Requires Prestige " + Format.full(tier.prestige()));

            String look = plugin.models().zone(mode, tier, selected ? "selected" : unlocked ? "open" : "locked");
            Material icon = unlocked ? tier.icon() : Material.GRAY_DYE; // what clients without the pack see
            String name = selected ? "<green><bold>✔ " + tier.name() : unlocked ? "<white><bold>" + tier.name() : "<red><bold>🔒 " + tier.name();
            ItemStack item = Items.icon(icon, name, lore, selected && look == null); // the gold rim replaces the glint
            if (look != null) plugin.models().apply(item, look);
            set(i, item, e -> {
                if (!plugin.selectors().unlocked(data, tier)) {
                    deny();
                    Text.send(plugin, viewer, "<red><tier> unlocks at Prestige <p>.",
                            Text.ph("tier", tier.name()), Text.ph("p", tier.prestige()));
                    return;
                }
                data.select(mode, tier.id());
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.6f);
                Text.send(plugin, viewer, "<gray>You're now " + verbing() + " <#5EE6B0><tier><gray>.",
                        Text.ph("tier", tier.name()));
                plugin.tools().refresh(viewer);
                plugin.views().refresh(viewer);
                redraw();
            });
        }
        int unlockedCount = (int) tiers.stream().filter(t -> plugin.selectors().unlocked(data, t)).count();
        Tier next = tiers.stream().filter(t -> !plugin.selectors().unlocked(data, t)).findFirst().orElse(null);
        String currentLook = plugin.models().zone(mode, current, "selected");
        ItemStack info = Items.icon(current.icon(), "<aqua><bold>Selected: " + current.name(), List.of(
                "<gray>Unlocked: <white>" + unlockedCount + "<dark_gray>/" + tiers.size(),
                next == null ? "<gold>Everything unlocked!" : "<gray>Next: <white>" + next.name() + " <dark_gray>(Prestige " + Format.full(next.prestige()) + ")",
                "",
                "<gray>Prestige to unlock more with <white>/prestige"), currentLook == null);
        if (currentLook != null) plugin.models().apply(info, currentLook);
        set(49, info);
        // 43: a key to the three looks
        boolean tiles = plugin.models().selectorModels();
        ItemStack key = Items.icon(Material.BOOK, "<aqua><bold>How to read this", List.of(
                "<green><bold>✔ Selected</bold> <gray>" + (tiles ? "gold rim and a check:" : "glowing:"),
                "<gray>  what you're " + verbing() + " right now.",
                "<#3FE0D0><bold>Unlocked</bold> <gray>" + (tiles ? "teal rim" : "shown as itself") + ": click to switch to it.",
                "<red><bold>🔒 Locked</bold> <gray>" + (tiles ? "dark with a padlock:" : "gray dye:"),
                "<gray>  reach its Prestige to unlock it.",
                "",
                "<gray>Deeper zones pay more."));
        if (tiles) plugin.models().apply(key, plugin.models().guiIcon("selector_key"));
        set(45, key);
        fill(Material.CYAN_STAINED_GLASS_PANE);
    }

    private String verbing() {
        return switch (mode) {
            case PICKAXE -> "mining";
            case HOE -> "farming";
            case ROD -> "fishing for";
        };
    }
}
