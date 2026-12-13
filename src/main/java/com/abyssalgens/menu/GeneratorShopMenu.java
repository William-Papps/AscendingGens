package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.island.GenTier;
import com.abyssalgens.island.Island;
import com.abyssalgens.island.IslandSettings;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;

/** /gens: buy generator items with Money, 5 pages of 15. Left = 1, right = 16, shift = 64. */
public final class GeneratorShopMenu extends Menu {

    private static final int[] SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34};
    /** The middle 15 slots when there are 15 per page (3 rows of 5). */
    private static final int[] SLOTS_15 = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24, 29, 30, 31, 32, 33};
    private static final Material[] PAGE_PANES = {Material.LIME_STAINED_GLASS_PANE, Material.LIGHT_BLUE_STAINED_GLASS_PANE,
            Material.YELLOW_STAINED_GLASS_PANE, Material.ORANGE_STAINED_GLASS_PANE, Material.PURPLE_STAINED_GLASS_PANE,
            Material.RED_STAINED_GLASS_PANE, Material.PINK_STAINED_GLASS_PANE};
    private static final String[] PAGE_COLORS = {"<green>", "<aqua>", "<yellow>", "<gold>", "<light_purple>", "<red>", "<#FF80AB>"};

    private int page;

    public GeneratorShopMenu(AbyssalGens plugin, Player viewer) {
        this(plugin, viewer, -1);
    }

    /** page -1 = the page with the best generator the player can buy. */
    public GeneratorShopMenu(AbyssalGens plugin, Player viewer, int page) {
        super(plugin, viewer, 6, Text.parse("<gradient:#7DF0C4:#F2C14E><bold>Generator Shop"));
        this.page = page;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        IslandSettings s = plugin.islands().settings();
        double mult = plugin.islands().multiplier(data);
        List<GenTier> tiers = s.tiers();
        int pages = s.pages();
        if (page < 0) {
            int best = 0;
            // open on the page with the best generator the player can buy (unlocked and affordable)
            for (GenTier t : tiers) {
                if (data.prestige() >= t.prestige() && data.has(Currency.MONEY, t.price())) best = t.level() - 1;
            }
            page = best / s.perPage;
        }
        page = Math.max(0, Math.min(page, pages - 1));
        int[] slots = s.perPage == 15 ? SLOTS_15 : SLOTS;

        for (int i = 0; i < s.perPage && i < slots.length; i++) {
            int index = page * s.perPage + i;
            if (index >= tiers.size()) break;
            GenTier tier = tiers.get(index);
            boolean unlocked = data.prestige() >= tier.prestige();
            double perMin = tier.value() * (60.0 / s.intervalSeconds) * mult;

            List<String> lore = new ArrayList<>();
            lore.add("<gray>Tier <white>" + tier.level() + "<dark_gray>/" + tiers.size());
            lore.add("<gray>Drops: <white><drop>");
            lore.add("<gray>Sells for: <#3DDC84>◆" + Format.compact(tier.value()) + " <gray>each"
                    + (mult > 1.0001 ? " <dark_gray>(<#3DDC84>◆" + Format.compact(tier.value() * mult) + " <dark_gray>with your x" + Format.compact(mult) + ")" : ""));
            lore.add("<gray>Earns: <#3DDC84>◆" + Format.compact(perMin) + "<gray>/min per generator");
            lore.add("");
            lore.add("<gray>Price: <#3DDC84>◆" + Format.compact(tier.price()));
            lore.add("");
            if (unlocked) {
                lore.add("<#2FBF8A>Left-click <gray>buy 1");
                lore.add("<#2FBF8A>Right-click <gray>buy 16");
                lore.add("<#2FBF8A>Shift-click <gray>buy 64");
            } else {
                lore.add("<red>🔒 Requires Prestige " + Format.full(tier.prestige()));
            }
            Material icon = unlocked ? tier.block() : Material.GRAY_DYE;
            set(slots[i], Items.icon(icon, (unlocked ? "<#5EE6B0>" : "<red>") + "<bold><name>", lore, false,
                    Text.ph("name", tier.name()), Text.ph("drop", tier.dropName())), e -> buy(data, tier, e));
        }

        // ---- page tabs (bottom row, centred) ----
        int shown = Math.min(pages, 7);
        int start = 49 - shown / 2;
        for (int p = 0; p < shown; p++) {
            int target = p;
            boolean selected = p == page;
            int first = p * s.perPage + 1, last = Math.min(tiers.size(), (p + 1) * s.perPage);
            GenTier firstTier = tiers.get(first - 1);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Tiers <white>" + first + "-" + last);
            if (firstTier.prestige() > 0) {
                lore.add(data.prestige() >= firstTier.prestige()
                        ? "<gray>Unlocked from <green>Prestige " + Format.full(firstTier.prestige())
                        : "<gray>Unlocks from <red>Prestige " + Format.full(firstTier.prestige()));
            }
            lore.add("");
            lore.add(selected ? "<green>✓ Viewing" : "<yellow>➜ Click to view");
            String color = PAGE_COLORS[p % PAGE_COLORS.length];
            set(start + p, Items.icon(PAGE_PANES[p % PAGE_PANES.length],
                    color + "<bold>" + s.pageName(p), lore, selected), e -> {
                if (page == target) return;
                click();
                page = target;
                redraw();
            });
        }

        Island island = plugin.islands().islandOf(viewer.getUniqueId());
        List<String> info = new ArrayList<>();
        info.add("<gray>Spirit Stones: <#3DDC84>◆" + Format.compact(data.get(Currency.MONEY)));
        info.add("<gray>Spirit Stones Multi: <#3DDC84>x" + Format.compact(mult));
        info.add("<gray>Gen Slots: <#5EE6B0>" + data.genSlotsUsed() + "<dark_gray>/<#2FBF8A>" + data.genSlotsTotal());
        info.add("");
        info.add(island == null ? "<red>You need a domain first: <white>/is create <name>"
                : "<gray>Drops go straight into your Collector.");
        if (island != null) info.add("<gray>Right-click a generator to upgrade it.");
        set(4, Items.icon(Material.HOPPER, "<gradient:#7DF0C4:#F2C14E><bold>" + s.pageName(page), info, true));
        // economy overhaul: Generator Overclock
        var oc = plugin.islands().settings().overclock();
        if (oc.enabled()) {
            List<String> ocLore = new ArrayList<>();
            ocLore.add("<gray>Every generator earns more Spirit Stones.");
            ocLore.add("<gray>Level <white>" + data.genOverclock() + "<dark_gray>/" + oc.cap(data) + " <dark_gray>· <#3DDC84>x" + Format.compact(oc.multi(data)));
            ocLore.add(data.prestige() < oc.unlockPrestige() ? "<red>Unlocks at Prestige " + Format.full(oc.unlockPrestige()) : "<yellow>➜ Click to open");
            set(8, Items.icon(Material.BLAST_FURNACE, "<gradient:#FFD54F:#FF6D00><bold>Overclock", ocLore, data.genOverclock() > 0), e -> {
                click();
                new OverclockMenu(plugin, viewer).open();
            });
        }
        fill(Material.CYAN_STAINED_GLASS_PANE);
    }

    private void buy(PlayerData data, GenTier tier, InventoryClickEvent e) {
        if (data.prestige() < tier.prestige()) {
            deny();
            Text.send(plugin, viewer, "<red><tier> unlocks at Prestige <p>.",
                    Text.ph("tier", tier.name()), Text.ph("p", Format.full(tier.prestige())));
            return;
        }
        int amount = e.isShiftClick() ? 64 : e.isRightClick() ? 16 : 1;
        double cost = tier.price() * amount;
        if (!data.take(Currency.MONEY, cost)) {
            deny();
            Text.send(plugin, viewer, "<red>You need <#3DDC84>◆<cost></#3DDC84> for <amount>x <tier>.",
                    Text.ph("cost", Format.compact(cost)), Text.ph("amount", amount), Text.ph("tier", tier.name()));
            return;
        }
        plugin.islands().give(viewer, tier, amount);
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
        Text.send(plugin, viewer, "<gray>Bought <white><amount>x <tier></white> for <#3DDC84>◆<cost><gray>.",
                Text.ph("amount", amount), Text.ph("tier", tier.name()), Text.ph("cost", Format.compact(cost)));
        redraw();
    }
}
