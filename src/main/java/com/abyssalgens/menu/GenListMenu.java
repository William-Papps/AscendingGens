package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.island.GenStack;
import com.abyssalgens.island.GenTier;
import com.abyssalgens.island.Island;
import com.abyssalgens.island.IslandManager;
import com.abyssalgens.island.IslandSettings;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 24D /genmenu: every generator stack on your island in one place. Upgrade them all at once, pick them all up,
 * or click one stack for its own menu. Picked-up generators come back as bundles of up to 512 (one item that
 * places them all), then one for the rest, so 700 generators = a 512 bundle + a 188 bundle.
 */
public final class GenListMenu extends Menu {

    private static final int[] LIST = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    private final Island island;
    private int page;
    private long confirmPickup;

    public GenListMenu(AbyssalGens plugin, Player viewer, Island island) {
        super(plugin, viewer, 6, Text.parse("<gradient:#00F5FF:#0066FF><bold>Your Generators"));
        this.island = island;
    }

    private IslandManager islands() { return plugin.islands(); }

    private boolean valid() {
        return islands().islandOf(viewer.getUniqueId()) == island;
    }

    private List<GenStack> stacks() {
        List<GenStack> list = new ArrayList<>(island.gens());
        list.sort((a, b) -> a.tier() != b.tier() ? Integer.compare(b.tier(), a.tier()) : Integer.compare(b.amount(), a.amount()));
        return list;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null || !valid()) return;
        IslandSettings s = islands().settings();
        List<GenStack> stacks = stacks();
        int pages = Math.max(1, (stacks.size() + LIST.length - 1) / LIST.length);
        page = Math.max(0, Math.min(page, pages - 1));

        // ---- summary ----
        Map<Integer, Integer> byTier = new TreeMap<>(Comparator.reverseOrder());
        for (GenStack g : stacks) byTier.merge(g.tier(), g.amount(), Integer::sum);
        PlayerData owner = islands().ownerData(island);
        List<String> info = new ArrayList<>();
        info.add(LINE);
        info.add("<gray>Generators: <white>" + Format.full(island.totalGenerators()) + " <dark_gray>in " + stacks.size() + " stacks");
        if (owner != null) info.add("<gray>Gen Slots: <#00E5FF>" + owner.genSlotsUsed() + "<dark_gray>/<#00B4FF>" + owner.genSlotsTotal());
        if (!byTier.isEmpty()) info.add("");
        int shown = 0;
        for (Map.Entry<Integer, Integer> e : byTier.entrySet()) {
            if (shown++ >= 8) { info.add("<dark_gray>..."); break; }
            info.add(" <dark_gray>• <white>" + Format.full(e.getValue()) + "x <#00E5FF>" + s.tier(e.getKey()).name());
        }
        info.add(LINE);
        set(4, Items.icon(Material.BEACON, "<#00E5FF><bold>" + island.name(), info, false));

        // ---- the stacks ----
        for (int i = 0; i < LIST.length; i++) {
            int index = page * LIST.length + i;
            if (index >= stacks.size()) break;
            GenStack g = stacks.get(index);
            GenTier tier = s.tier(g.tier());
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Tier: <white>" + tier.level() + "<dark_gray>/" + s.maxTier());
            lore.add("<gray>Generators: <white>" + Format.full(g.amount()));
            lore.add("<dark_gray>At " + g.x() + ", " + g.y() + ", " + g.z());
            if (!tier.isMax()) lore.add("<gray>Upgrade: <#3DDC84>$" + Format.compact(tier.upgrade() * g.amount()));
            else lore.add("<green>✔ Highest tier");
            lore.add("");
            lore.add("<#00B4FF>Click <gray>open this stack");
            lore.add("<#00B4FF>Right-click <gray>pick up the whole stack");
            set(LIST[i], Items.icon(tier.block(), "<#00E5FF><bold>" + tier.name() + " <white>×" + Format.full(g.amount()), lore, false), e -> {
                if (!valid() || !island.gens().contains(g)) { redraw(); return; }
                if (e.isRightClick()) {
                    if (islands().loadWorld(island) == null) { deny(); return; }
                    com.abyssalgens.island.IslandListener.pickUpAll(viewer, island, g);
                    redraw();
                } else {
                    click();
                    new GeneratorMenu(plugin, viewer, island, g).open();
                }
            });
        }
        if (stacks.isEmpty()) {
            set(22, Items.icon(Material.BARRIER, "<gray>No generators placed", List.of(
                    "<gray>Buy some in <white>/gens <gray>and place them", "<gray>on your island <dark_gray>(/is)")));
        }
        if (page > 0) set(45, Items.icon(Material.ARROW, "<white>Previous page", List.of("<gray>Page " + page + "/" + pages)), e -> { page--; click(); redraw(); });
        if (page < pages - 1) set(53, Items.icon(Material.ARROW, "<white>Next page", List.of("<gray>Page " + (page + 2) + "/" + pages)), e -> { page++; click(); redraw(); });

        // ---- 24H: level up the lowest ----
        int top = 0;
        for (GenStack g : stacks) top = Math.max(top, g.tier());
        double toEven = 0;
        int behind = 0;
        for (GenStack g : stacks) {
            if (g.tier() >= top) continue;
            behind += g.amount();
            for (int t = g.tier(); t < top; t++) toEven += s.tier(t).upgrade() * g.amount();
        }
        List<String> up = new ArrayList<>();
        up.add(LINE);
        up.add("<gray>Upgrades your <white>lowest <gray>generators first,");
        up.add("<gray>one tier at a time, until they catch up");
        up.add("<gray>to your best tier" + (top > 0 ? " <dark_gray>(<#00E5FF>" + s.tier(top).name() + "<dark_gray>)" : "") + "<gray>.");
        up.add("<gray>Your best generators are never upgraded.");
        up.add("");
        up.add(behind > 0 ? "<gray>Behind: <white>" + Format.full(behind) + " <gray>gens · all caught up: <#3DDC84>$" + Format.compact(toEven)
                : "<green>All your generators are the same tier");
        up.add("<gray>Your money: <#3DDC84>$" + Format.compact(data.get(Currency.MONEY)));
        up.add(LINE);
        up.add("<#00B4FF>Click <gray>upgrade the lowest as far as your money goes");
        set(48, Items.icon(Material.EXPERIENCE_BOTTLE, "<#B388FF><bold>Catch Up Lowest", up, behind > 0), this::upgradeAll);

        // ---- 25D: once every generator is the same tier, upgrade them all together ----
        set(47, upgradeEveryButton(data, s, stacks, top, behind), this::upgradeEvery);

        // ---- pick up all ----
        boolean confirming = System.currentTimeMillis() < confirmPickup;
        List<String> pick = new ArrayList<>();
        pick.add(LINE);
        pick.add("<gray>Every generator on your island back");
        pick.add("<gray>into your inventory, and frees the Gen Slots.");
        pick.add("<gray>64 or fewer of a tier: a normal stack.");
        pick.add("<gray>More: bundles of up to <white>" + islands().maxBundle() + "<gray>, then the rest");
        pick.add("<dark_gray>(e.g. 700 = a ×512 and a ×188 bundle).");
        pick.add(LINE);
        pick.add(confirming ? "<red><bold>Click again to pick up everything!" : "<#00B4FF>Click <gray>pick up all");
        set(50, Items.icon(confirming ? Material.RED_STAINED_GLASS : Material.HOPPER,
                "<#FFD54F><bold>Pick Up All", pick, confirming), this::pickUpAll);

        set(49, Items.icon(Material.BARRIER, "<red>Close", List.of()), e -> viewer.closeInventory());
        fill(Material.CYAN_STAINED_GLASS_PANE);
    }

    private void upgradeAll(InventoryClickEvent e) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null || !valid()) { viewer.closeInventory(); return; }
        if (islands().loadWorld(island) == null) { deny(); return; }
        IslandSettings s = islands().settings();
        // 24H: only the lowest stacks go up, one tier at a time, until everything is at the best tier you already
        // have. The best stacks themselves are never touched. Stops when the lowest one can't be paid for.
        int top = 0;
        for (GenStack g : island.gens()) top = Math.max(top, g.tier());
        int upgrades = 0;
        double spent = 0;
        boolean broke = false;
        for (int guard = 0; guard < 100_000; guard++) {
            GenStack lowest = null;
            for (GenStack g : island.gens()) {
                if (g.tier() >= top || g.tier() >= s.maxTier()) continue;
                if (data.prestige() < s.tier(g.tier() + 1).prestige()) continue;
                if (lowest == null || g.tier() < lowest.tier()
                        || (g.tier() == lowest.tier() && g.amount() < lowest.amount())) lowest = g;
            }
            if (lowest == null) break;
            double cost = s.tier(lowest.tier()).upgrade() * lowest.amount();
            if (!data.take(Currency.MONEY, cost)) { broke = true; break; }
            islands().upgrade(island, lowest, 1);
            spent += cost;
            upgrades++;
        }
        if (upgrades == 0) {
            deny();
            Text.send(plugin, viewer, broke
                    ? "<red>You can't afford to upgrade your lowest generators yet."
                    : "<green>All your generators are already at your best tier.");
            return;
        }
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.6f, 1.6f);
        Text.send(plugin, viewer, "<gray>Upgraded your generators <white><n></white> tier" + (upgrades == 1 ? "" : "s")
                + " in all for <#3DDC84>$<cost><gray>.", Text.ph("n", Format.full(upgrades)), Text.ph("cost", Format.compact(spent)));
        redraw();
    }

    /** How many tiers every generator could go up right now (money and prestige), at most `limit`. */
    private int affordableTiers(PlayerData data, IslandSettings s, int tier, int gens, int limit) {
        double money = data.get(Currency.MONEY), sum = 0;
        int n = 0;
        for (int t = tier; t < s.maxTier() && n < limit; t++) {
            if (data.prestige() < s.tier(t + 1).prestige()) break;
            sum += s.tier(t).upgrade() * gens;
            if (sum > money) break;
            n++;
        }
        return n;
    }

    private org.bukkit.inventory.ItemStack upgradeEveryButton(PlayerData data, IslandSettings s, List<GenStack> stacks, int top, int behind) {
        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        if (stacks.isEmpty()) {
            lore.add("<gray>Place some generators first.");
            lore.add(LINE);
            return Items.icon(Material.GRAY_DYE, "<gray><bold>Upgrade All", lore, false);
        }
        if (behind > 0) {
            lore.add("<gray>Upgrades <white>every <gray>generator one tier");
            lore.add("<gray>at once, when they're all the same tier.");
            lore.add("");
            lore.add("<yellow>" + Format.full(behind) + " <gray>generators are still behind:");
            lore.add("<gray>use <#B388FF>Catch Up Lowest <gray>first →");
            lore.add(LINE);
            return Items.icon(Material.GRAY_DYE, "<gray><bold>Upgrade All", lore, false);
        }
        GenTier cur = s.tier(top);
        if (cur.isMax() || top >= s.maxTier()) {
            lore.add("<green>✔ Every generator is at the highest tier!");
            lore.add(LINE);
            return Items.icon(Material.NETHER_STAR, "<green><bold>Upgrade All", lore, true);
        }
        int gens = island.totalGenerators();
        GenTier next = s.tier(top + 1);
        double cost = cur.upgrade() * gens;
        lore.add("<gray>Upgrades <white>every <gray>generator one tier:");
        lore.add(" <#00E5FF>" + cur.name() + " <dark_gray>→ <#00E5FF>" + next.name());
        lore.add("<gray>Generators: <white>" + Format.full(gens));
        lore.add("");
        lore.add("<gray>Cost: <#3DDC84>$" + Format.compact(cost));
        lore.add("<gray>Your money: <#3DDC84>$" + Format.compact(data.get(Currency.MONEY)));
        boolean locked = data.prestige() < next.prestige();
        int can = affordableTiers(data, s, top, gens, 1000);
        if (locked) lore.add("<red>🔒 " + next.name() + " needs Ascension " + Format.full(next.prestige()));
        else lore.add("<gray>You can afford: <white>" + can + " <gray>tier" + (can == 1 ? "" : "s"));
        lore.add(LINE);
        lore.add("<#00B4FF>Click <gray>everything up 1 tier");
        lore.add("<#00B4FF>Right-click <gray>up as many tiers as you can afford");
        return Items.icon(Material.BEACON, "<#3DDC84><bold>Upgrade All", lore, !locked && can > 0);
    }

    private void upgradeEvery(InventoryClickEvent e) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null || !valid()) { viewer.closeInventory(); return; }
        IslandSettings s = islands().settings();
        List<GenStack> stacks = new ArrayList<>(island.gens());
        if (stacks.isEmpty()) { deny(); return; }
        int tier = stacks.get(0).tier();
        for (GenStack g : stacks) {
            if (g.tier() != tier) {
                deny();
                Text.send(plugin, viewer, "<red>Your generators aren't all the same tier yet. <gray>Use <#B388FF>Catch Up Lowest<gray> first.");
                return;
            }
        }
        if (tier >= s.maxTier() || s.tier(tier).isMax()) {
            deny();
            Text.send(plugin, viewer, "<green>Every generator is already at the highest tier.");
            return;
        }
        if (islands().loadWorld(island) == null) { deny(); return; }
        int gens = island.totalGenerators();
        int want = e.isRightClick() ? Integer.MAX_VALUE : 1;
        int done = 0;
        double spent = 0;
        String why = null;
        while (done < want) {
            if (tier >= s.maxTier() || s.tier(tier).isMax()) break;
            if (data.prestige() < s.tier(tier + 1).prestige()) {
                why = "<red>" + s.tier(tier + 1).name() + " needs Ascension " + Format.full(s.tier(tier + 1).prestige()) + ".";
                break;
            }
            double cost = s.tier(tier).upgrade() * gens;
            if (!data.take(Currency.MONEY, cost)) {
                why = "<red>You need <#3DDC84>$" + Format.compact(cost) + "<red> to upgrade all " + Format.full(gens) + " generators.";
                break;
            }
            for (GenStack g : new ArrayList<>(island.gens())) islands().upgrade(island, g, 1);
            spent += cost;
            tier++;
            done++;
        }
        if (done == 0) {
            deny();
            if (why != null) Text.send(plugin, viewer, why);
            return;
        }
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.6f, 1.8f);
        Text.send(plugin, viewer, "<gray>Upgraded all <white><gens></white> generators <white><n></white> tier" + (done == 1 ? "" : "s")
                        + " to <#00E5FF><tier></#00E5FF> for <#3DDC84>$<cost><gray>.",
                Text.ph("gens", Format.full(gens)), Text.ph("n", Format.full(done)),
                Text.ph("tier", s.tier(tier).name()), Text.ph("cost", Format.compact(spent)));
        redraw();
    }

    private void pickUpAll(InventoryClickEvent e) {
        if (!valid()) { viewer.closeInventory(); return; }
        if (island.gens().isEmpty()) { deny(); return; }
        if (System.currentTimeMillis() >= confirmPickup) {
            confirmPickup = System.currentTimeMillis() + 5000;
            click();
            redraw();
            return;
        }
        confirmPickup = 0;
        if (islands().loadWorld(island) == null) { deny(); return; }
        IslandSettings s = islands().settings();
        Map<Integer, Integer> byTier = new TreeMap<>(Comparator.reverseOrder());
        for (GenStack g : new ArrayList<>(island.gens())) {
            byTier.merge(g.tier(), g.amount(), Integer::sum);
            islands().removeGenerators(island, g, g.amount());
        }
        int total = 0;
        for (Map.Entry<Integer, Integer> en : byTier.entrySet()) {
            islands().give(viewer, s.tier(en.getKey()), en.getValue());
            total += en.getValue();
        }
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 0.8f);
        Text.send(plugin, viewer, "<gray>Picked up <white><n></white> generators. <dark_gray>(anything that didn't fit dropped at your feet)",
                Text.ph("n", Format.full(total)));
        redraw();
    }
}
