package com.abyssalgens.pwarp;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.island.Island;
import com.abyssalgens.menu.Menu;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** /pwarps: every public player warp, most visited first. Click to go; shift + right-click your own to delete it. */
public final class PlayerWarpsMenu extends Menu {

    private static final int PER_PAGE = 45;
    private static final Material[] ICONS = {Material.HEART_OF_THE_SEA, Material.NAUTILUS_SHELL, Material.PRISMARINE_SHARD,
            Material.PRISMARINE_CRYSTALS, Material.TURTLE_SCUTE, Material.TROPICAL_FISH, Material.SEA_LANTERN, Material.CONDUIT,
            Material.TUBE_CORAL, Material.BRAIN_CORAL, Material.BUBBLE_CORAL, Material.FIRE_CORAL, Material.HORN_CORAL};

    private int page;
    private boolean onlyMine;

    public PlayerWarpsMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 6, Text.parse("<gradient:#00E5FF:#7C4DFF><bold>Player Warps"));
    }

    @Override
    protected void draw() {
        PlayerWarps pw = plugin.playerWarps();
        List<PlayerWarps.Warp> all = pw.listed();
        List<PlayerWarps.Warp> shown = new ArrayList<>();
        for (PlayerWarps.Warp w : all) if (!onlyMine || w.owner().equals(viewer.getUniqueId())) shown.add(w);
        int pages = Math.max(1, (shown.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        SimpleDateFormat date = new SimpleDateFormat("d MMM yyyy", Locale.ENGLISH);
        boolean admin = plugin.store().isAdmin(viewer);
        for (int i = 0; i < PER_PAGE; i++) {
            int index = page * PER_PAGE + i;
            if (index >= shown.size()) break;
            PlayerWarps.Warp w = shown.get(index);
            Island island = pw.islandOf(w);
            boolean mine = w.owner().equals(viewer.getUniqueId());
            boolean deletable = pw.canDelete(viewer, w);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>By <white><owner>");
            lore.add("<gray>Island: <white><island>");
            lore.add("<gray>Visits: <white>" + Format.full(w.visits()));
            lore.add("<dark_gray>Set " + date.format(new Date(w.created())));
            lore.add("");
            lore.add("<yellow>➜ Click to warp");
            if (deletable) lore.add("<red>Shift + right-click to delete" + (mine ? "" : admin ? " <dark_gray>(admin)" : " <dark_gray>(your island)"));
            ItemStack icon = Items.icon(ICONS[Math.floorMod(w.id().hashCode(), ICONS.length)], (mine ? "<green>" : "<#00E5FF>") + "<bold><warp>",
                    lore, mine, Text.ph("warp", w.name()), Text.ph("owner", w.ownerName()),
                    Text.ph("island", island == null ? "?" : island.name() == null ? island.ownerName() : island.name()));
            set(i, icon, e -> {
                if (e.isShiftClick() && e.isRightClick()) {
                    if (!pw.canDelete(viewer, w)) {
                        deny();
                        return;
                    }
                    pw.delete(w);
                    click();
                    Text.send(plugin, viewer, "<gray>Deleted the player warp <white><warp><gray>.", Text.ph("warp", w.name()));
                    redraw();
                    return;
                }
                viewer.closeInventory();
                String problem = pw.visit(viewer, w);
                if (problem != null) {
                    deny();
                    Text.send(plugin, viewer, "<red>" + problem);
                }
            });
        }
        if (shown.isEmpty()) {
            set(22, Items.icon(Material.BARRIER, onlyMine ? "<gray><bold>You have no warps" : "<gray><bold>No player warps yet", List.of(
                    "<gray>Stand on your island and use",
                    "<white>/pwarp set <name> <gray>to make one.",
                    "<dark_gray>Player warps come with store ranks.")));
        }

        // ---- bottom bar ----
        if (page > 0) set(45, Items.icon(Material.ARROW, "<white>Previous Page", List.of("<gray>Page " + page + "/" + pages)),
                e -> { page--; click(); redraw(); });
        if (page < pages - 1) set(53, Items.icon(Material.ARROW, "<white>Next Page", List.of("<gray>Page " + (page + 2) + "/" + pages)),
                e -> { page++; click(); redraw(); });
        int limit = pw.limit(viewer);
        int have = pw.owned(viewer.getUniqueId()).size();
        set(49, Items.icon(Material.LODESTONE, "<gradient:#00E5FF:#7C4DFF><bold>Your Warps", List.of(
                "<gray>You have <white>" + have + "<dark_gray>/" + limit + " <gray>player warps.",
                "",
                "<white>/pwarp set <name> <gray>on your island",
                "<white>/pwarp delete <name>",
                "<white>/pwarp <name> <gray>to visit one",
                "",
                limit <= 0 ? "<gold>Player warps come with store ranks <gray>(/store)." : "<dark_gray>Ranks give more warps (/store).")));
        set(48, Items.icon(onlyMine ? Material.ENDER_EYE : Material.ENDER_PEARL, onlyMine ? "<green><bold>Showing: Your warps"
                : "<#00E5FF><bold>Showing: All warps", List.of("<yellow>➜ Click to show " + (onlyMine ? "all warps" : "only yours"))), e -> {
            onlyMine = !onlyMine;
            page = 0;
            click();
            redraw();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }
}
