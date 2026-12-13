package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/** Phase 14B: /warps - Spawn, Mine, Farm, Lake and your island. */
public final class WarpMenu extends Menu {

    public WarpMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 3, Text.parse("<gradient:#7DF0C4:#F2C14E><bold>✦ Warps"));
    }

    @Override
    protected void draw() {
        warp(10, "spawn", Material.HEART_OF_THE_SEA, "<gradient:#7DF0C4:#1E9A68><bold>Spawn", List.of(
                "<gray>The spawn plaza: warp pads", "<gray>and the domain portal.", "", "<dark_gray>/warp spawn"));
        warp(12, "mine", Material.DIAMOND_PICKAXE, "<gradient:#7DF0C4:#F2C14E><bold>⛏ The Mine", List.of(
                "<gray>Mine ores for <#4FC3F7>Qi<gray>.", "<gray>Pick your ore at the <white>Ore Selector<gray>.", "", "<dark_gray>/mine"));
        warp(14, "farm", Material.GOLDEN_HOE, "<gradient:#3DDC84:#2FBF8A><bold>🌾 The Farm", List.of(
                "<gray>Harvest crops for <#B388FF>Insight<gray>.", "<gray>Pick your crop at the <white>Crop Selector<gray>.", "", "<dark_gray>/farm"));
        warp(16, "lake", Material.FISHING_ROD, "<gradient:#5EE6B0:#3D5AFE><bold>🎣 The Lake", List.of(
                "<gray>Fish for <#C77DFF>Spirit Pearls<gray> and hatch", "<gray>pets at the <#FFD54F>Pet Egg<gray>.", "<gray>Watch out for the hotspot!", "", "<dark_gray>/lake"));

        warp(20, "afkmine", Material.RED_CARPET, "<gradient:#FF5252:#2FBF8A><bold>💤 AFK Mining", List.of(
                "<gray>The red carpet in the Mine.", "<gray>Earn blocks while you're AFK.", "<gray>Upgrade at the anvil.", "", "<dark_gray>/afk mine"));
        warp(24, "afkfarm", Material.RED_CARPET, "<gradient:#FF5252:#3DDC84><bold>💤 AFK Farming", List.of(
                "<gray>The red carpet in the Farm.", "<gray>Earn crops while you're AFK.", "<gray>Upgrade at the anvil.", "", "<dark_gray>/afk farm"));
        // 18F: left-click warps, right-click previews the case (works while it's still locked)
        boolean caseSet = plugin.warps().get("case") != null;
        set(4, Items.icon(Material.CHEST,
                "<gradient:#FF1744:#FFFFFF:#00E676><bold>❄ Christmas Case", List.of(
                        "<gray>Win 1 of <white>10 Sets<gray>: an animated", "<white>Rank Style<gray>, <white>Chat Color <gray>and <white>Glow<gray>.",
                        plugin.cosmetics().released() ? "<#3DDC84>Open now!" : "<red>🔒 Locked - coming soon", "", "<dark_gray>/case",
                        "",
                        caseSet ? "<yellow>➜ Left-click to warp" : "<red>Not set up yet",
                        "<aqua>➜ Right-click to preview the sets"), true), e -> {
            click();
            if (e.isRightClick()) {
                new CaseMenu(plugin, viewer).open();
                return;
            }
            viewer.closeInventory();
            plugin.warps().warp(viewer, "case");
        });
        var island = plugin.islands().islandOf(viewer.getUniqueId());
        set(22, Items.icon(Material.GRASS_BLOCK, "<gradient:#B388FF:#7C4DFF><bold>Your Domain", List.of(
                island == null ? "<gray>You don't have a domain yet." : "<gray>Go home to your generators.",
                "",
                island == null ? "<dark_gray>/is create <name>" : "<yellow>➜ Click to go")), e -> {
            if (island == null) {
                deny();
                return;
            }
            click();
            viewer.closeInventory();
            viewer.performCommand("is home");
        });
        fill(Material.CYAN_STAINED_GLASS_PANE);
    }

    private void warp(int slot, String id, Material icon, String name, List<String> desc) {
        List<String> lore = new java.util.ArrayList<>(desc);
        lore.add("");
        lore.add(plugin.warps().get(id) == null ? "<red>Not set up yet" : "<yellow>➜ Click to warp");
        set(slot, Items.icon(icon, name, lore, false), e -> {
            click();
            viewer.closeInventory();
            plugin.warps().warp(viewer, id);
        });
    }
}
