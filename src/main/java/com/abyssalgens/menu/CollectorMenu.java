package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.island.GenTier;
import com.abyssalgens.island.Island;
import com.abyssalgens.island.IslandManager;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Infinite Collector (an inventory item since 15E): everything the island's gens made, 28 drop types per page,
 * no limit on amounts. Sell one type or everything, or toggle auto-sell.
 */
public final class CollectorMenu extends Menu {

    private static final int[] SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43};

    private final Island island;
    private int page;

    public CollectorMenu(AbyssalGens plugin, Player viewer, Island island) {
        this(plugin, viewer, island, 0);
    }

    public CollectorMenu(AbyssalGens plugin, Player viewer, Island island, int page) {
        super(plugin, viewer, 6, Text.parse("<gradient:#7DF0C4:#F2C14E><bold>Infinite Collector"));
        this.island = island;
        this.page = page;
    }

    private IslandManager islands() { return plugin.islands(); }

    @Override
    protected void draw() {
        if (plugin.tutorial() != null) plugin.tutorial().trigger(viewer, "collector"); // 16C
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null || islands().islandOf(viewer.getUniqueId()) != island) return;
        double mult = islands().multiplier(data);

        List<Map.Entry<Integer, Long>> stored = new ArrayList<>();
        for (Map.Entry<Integer, Long> e : island.storage().entrySet()) if (e.getValue() > 0) stored.add(e);
        int pages = Math.max(1, (stored.size() + SLOTS.length - 1) / SLOTS.length);
        page = Math.max(0, Math.min(page, pages - 1));

        for (int i = 0; i < SLOTS.length; i++) {
            int index = page * SLOTS.length + i;
            if (index >= stored.size()) break;
            Map.Entry<Integer, Long> e = stored.get(index);
            GenTier tier = islands().settings().tier(e.getKey());
            double worth = e.getValue() * tier.value() * mult;
            int tierLevel = e.getKey();
            set(SLOTS[i], Items.icon(tier.drop(), "<white><bold><drop>", List.of(
                    "<gray>Stored: <white>" + Format.compact(e.getValue()) + " <dark_gray>(" + Format.full(e.getValue()) + ")",
                    "<gray>Worth: <#3DDC84>◆" + Format.compact(worth),
                    "<dark_gray>from <from> (tier " + tierLevel + ")",
                    "",
                    "<#2FBF8A>Click to sell"
            ), false, Text.ph("drop", tier.dropName()), Text.ph("from", tier.name())), ev -> {
                double earned = islands().sell(island, data, tierLevel);
                sold(earned);
            });
        }
        if (stored.isEmpty()) {
            set(22, Items.icon(Material.HOPPER, "<gray>Empty", List.of(
                    "<gray>While nobody is on your domain,",
                    "<gray>your generators' drops go in here.",
                    "",
                    island.autosell() ? "<gray>Auto-sell is on: drops are sold the" : "<gray>Auto-sell is off: drops pile up",
                    island.autosell() ? "<gray>moment they're made." : "<gray>here until you sell them.")));
        }

        // ---- bottom row ----
        set(45, Items.icon(Material.HEART_OF_THE_SEA, "<#5EE6B0><bold>Generator Shop", List.of("<#2FBF8A>Click to open <gray>(/gens)")),
                e -> new GeneratorShopMenu(plugin, viewer).open());

        set(46, Items.icon(Material.HOPPER, "<#5EE6B0><bold>Your Collector", List.of(
                "<gray>Right-click a block on your domain",
                "<gray>with the Collector item to place it",
                "<gray>(the item is used up). Right-click the",
                "<gray>block or use /collector to open it.",
                "<gray>Break it to get the item back.",
                "<gray>Drops land here while you're away.",
                "",
                "<gray>Sell Wands: right-click the air",
                "<gray>to sell everything in here.")));

        boolean on = island.autosell();
        set(47, Items.icon(on ? Material.LIME_DYE : Material.GRAY_DYE,
                on ? "<green><bold>Auto-Sell: ON" : "<red><bold>Auto-Sell: OFF", List.of(
                        "<gray>When on, every drop your gens make",
                        "<gray>is sold for Spirit Stones right away.",
                        "<gray>When off, drops pile up here (no limit)",
                        "<gray>until you sell them.",
                        "",
                        "<#2FBF8A>Click to turn " + (on ? "off" : "on")
                ), on), e -> {
            island.autosell(!island.autosell());
            click();
            redraw();
        });

        if (page > 0) {
            set(48, Items.icon(Material.ARROW, "<white>Previous Page", List.of("<gray>Page " + page + "/" + pages)), e -> {
                click();
                page--;
                redraw();
            });
        }

        double total = islands().storedValue(island, data);
        set(49, Items.icon(Material.EMERALD, "<#3DDC84><bold>Sell Everything", List.of(
                "<gray>Worth: <#3DDC84>◆" + Format.compact(total),
                mult > 1.0001 ? "<dark_gray>includes your x" + Format.compact(mult) + " money multi" : "",
                "<gray>Page <white>" + (page + 1) + "<dark_gray>/" + pages,
                "",
                "<#2FBF8A>Click to sell"
        ), total > 0), e -> {
            if (total <= 0) { deny(); return; }
            sold(islands().sell(island, data, 0));
        });

        if (page < pages - 1) {
            set(50, Items.icon(Material.ARROW, "<white>Next Page", List.of("<gray>Page " + (page + 2) + "/" + pages)), e -> {
                click();
                page++;
                redraw();
            });
        }

        set(51, Items.icon(Material.BOOK, "<#5EE6B0><bold>Stats", List.of(
                "<gray>Generators: <white>" + Format.full(island.totalGenerators()) + " <dark_gray>(" + island.stackCount() + " stacks)",
                "<gray>Making: <#3DDC84>◆" + Format.compact(islands().perMinute(island, data)) + "<gray>/min",
                "<gray>Sold in total: <#3DDC84>◆" + Format.compact(island.earned()),
                "",
                islands().settings().offlineGeneration ? "<gray>Generators keep working while you're offline."
                        : "<gray>Generators only work while you're online."
        )));

        set(53, Items.icon(Material.SUNFLOWER, "<gray>Refresh", List.of()), e -> { click(); redraw(); });
        fill(Material.CYAN_STAINED_GLASS_PANE);
    }

    private void sold(double earned) {
        if (earned <= 0) { deny(); return; }
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.4f);
        Text.send(plugin, viewer, "<gray>Sold for <#3DDC84>◆<money><gray>.", Text.ph("money", Format.compact(earned)));
        redraw();
    }
}
