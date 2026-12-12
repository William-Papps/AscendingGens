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
import java.util.List;

/** Right-click a generator stack: upgrade its tier, add more generators, or pick some up. */
public final class GeneratorMenu extends Menu {

    private final Island island;
    private final GenStack stack;

    public GeneratorMenu(AbyssalGens plugin, Player viewer, Island island, GenStack stack) {
        super(plugin, viewer, 3, Text.parse("<gradient:#00F5FF:#0066FF><bold>Generator Stack"));
        this.island = island;
        this.stack = stack;
    }

    private IslandManager islands() { return plugin.islands(); }

    /** False if the stack was removed (picked up / island deleted) since the menu opened. */
    private boolean valid() {
        return islands().islandOf(viewer.getUniqueId()) == island && island.gens().contains(stack) && stack.amount() > 0;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null || !valid()) return;
        IslandSettings s = islands().settings();
        GenTier tier = s.tier(stack.tier());
        double mult = islands().multiplier(data);
        double perMin = stack.amount() * tier.value() * (60.0 / s.intervalSeconds) * islands().speedFactor(island) * mult;
        PlayerData slots = islands().ownerData(island); // Gen Slots are the owner's
        if (slots == null) slots = data;

        // ---- info ----
        set(4, Items.icon(tier.block(), "<#00E5FF><bold><name>", List.of(
                "<gray>Tier: <white>" + tier.level() + "<dark_gray>/" + s.maxTier(),
                "<gray>Generators: <white>" + Format.full(stack.amount()),
                "<gray>Makes: <white>" + Format.compact(stack.amount()) + " <drop> <gray>every " + s.intervalSeconds + "s",
                "<gray>Each drop: <#3DDC84>$" + Format.compact(tier.value())
                        + (mult > 1.0001 ? " <dark_gray>(<#3DDC84>$" + Format.compact(tier.value() * mult) + " <dark_gray>with your x" + Format.compact(mult) + ")" : ""),
                "<gray>Earns: <#3DDC84>$" + Format.compact(perMin) + "<gray>/min",
                "",
                "<gray>Gen Slots: <#00E5FF>" + slots.genSlotsUsed() + "<dark_gray>/<#00B4FF>" + slots.genSlotsTotal()
        ), true, Text.ph("name", tier.name()), Text.ph("drop", tier.dropName())));

        // ---- upgrade ----
        List<String> up = new ArrayList<>();
        Material upIcon = Material.EXPERIENCE_BOTTLE;
        String nextName = "";
        if (tier.isMax()) {
            up.add("<green>✔ This stack is the highest tier!");
            upIcon = Material.NETHER_STAR;
        } else {
            GenTier next = s.tier(stack.tier() + 1);
            nextName = next.name();
            double cost = islands().upgradeCost(stack, 1);
            up.add("<gray>Next: <white><next>");
            up.add("<gray>Each drop sells for <#3DDC84>$" + Format.compact(tier.value()) + " <gray>→ <#3DDC84>$" + Format.compact(next.value()));
            up.add("<gray>Cost: <#3DDC84>$" + Format.compact(cost) + " <dark_gray>(" + Format.compact(tier.upgrade()) + " × " + stack.amount() + ")");
            up.add("");
            if (data.prestige() < next.prestige()) {
                up.add("<red>🔒 Requires Ascension " + next.prestige());
                upIcon = Material.GRAY_DYE;
            } else {
                up.add("<#00B4FF>Click <gray>upgrade 1 tier");
                up.add("<#00B4FF>Shift-click <gray>upgrade as far as you can afford");
            }
        }
        set(11, Items.icon(upIcon, "<#B388FF><bold>Upgrade Tier", up, false, Text.ph("next", nextName)), this::upgrade);

        // ---- add ----
        int room = islands().room(slots, island, stack);
        List<String> add = new ArrayList<>();
        add.add("<gray>Price: <#3DDC84>$" + Format.compact(tier.price()) + " <gray>each");
        add.add("<gray>Room for: <white>" + (room == Integer.MAX_VALUE ? "∞" : Format.full(room)) + " <gray>more");
        add.add("");
        if (data.prestige() < tier.prestige()) {
            add.add("<red>🔒 Requires Ascension " + tier.prestige());
        } else {
            add.add("<#00B4FF>Left-click <gray>add 1");
            add.add("<#00B4FF>Right-click <gray>add 10");
            add.add("<#00B4FF>Shift-click <gray>add as many as you can");
            add.add("<dark_gray>Tip: right-click this block with a");
            add.add("<dark_gray>matching generator item to add it.");
        }
        set(13, Items.icon(Material.LIME_DYE, "<#3DDC84><bold>Add Generators", add), this::add);

        // ---- pick up ----
        set(15, Items.icon(Material.HOPPER, "<#FFD54F><bold>Pick Up", List.of(
                "<gray>Turns generators back into items",
                "<gray>and frees their Gen Slots.",
                "",
                "<#00B4FF>Left-click <gray>pick up 1",
                "<#00B4FF>Right-click <gray>pick up the whole stack",
                "<dark_gray>Over 64 comes back as bundles of up to",
                "<dark_gray>" + islands().maxBundle() + " (one item that places them all).",
                "<dark_gray>Tip: sneak + right-click the block with",
                "<dark_gray>an empty hand to pick it all up."
        )), this::pickup);

        set(22, Items.icon(Material.CONDUIT, "<gradient:#00F5FF:#0066FF><bold>Infinite Collector", List.of(
                "<gray>Everything this stack makes goes",
                "<gray>straight into your collector.",
                "",
                "<#00B4FF>Click to open it"
        )), e -> new CollectorMenu(plugin, viewer, island).open());

        fill(Material.CYAN_STAINED_GLASS_PANE);
    }

    private void upgrade(InventoryClickEvent e) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null || !valid()) { viewer.closeInventory(); return; }
        IslandSettings s = islands().settings();
        int levels = 0;
        double total = 0;
        int max = e.isShiftClick() ? s.maxTier() : 1;
        while (levels < max) {
            if (stack.tier() + levels >= s.maxTier()) break;
            GenTier next = s.tier(stack.tier() + levels + 1);
            if (data.prestige() < next.prestige()) break;
            double cost = s.tier(stack.tier() + levels).upgrade() * stack.amount();
            if (!data.has(Currency.MONEY, total + cost)) break;
            total += cost;
            levels++;
        }
        if (levels == 0) {
            deny();
            if (s.tier(stack.tier()).isMax()) {
                Text.send(plugin, viewer, "<red>This stack is already the highest tier.");
            } else if (data.prestige() < s.tier(stack.tier() + 1).prestige()) {
                Text.send(plugin, viewer, "<red>The next tier unlocks at Ascension <p>.", Text.ph("p", s.tier(stack.tier() + 1).prestige()));
            } else {
                Text.send(plugin, viewer, "<red>You need <#3DDC84>$<cost></#3DDC84> to upgrade this stack.",
                        Text.ph("cost", Format.compact(islands().upgradeCost(stack, 1))));
            }
            return;
        }
        data.take(Currency.MONEY, total);
        islands().upgrade(island, stack, levels);
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.6f, 1.6f);
        Text.send(plugin, viewer, "<gray>Upgraded <white><amount></white> generators to <#00E5FF><tier></#00E5FF> for <#3DDC84>$<cost><gray>.",
                Text.ph("amount", Format.full(stack.amount())), Text.ph("tier", s.tier(stack.tier()).name()),
                Text.ph("cost", Format.compact(total)));
        redraw();
    }

    private void add(InventoryClickEvent e) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null || !valid()) { viewer.closeInventory(); return; }
        GenTier tier = islands().settings().tier(stack.tier());
        if (data.prestige() < tier.prestige()) {
            deny();
            Text.send(plugin, viewer, "<red><tier> unlocks at Ascension <p>.", Text.ph("tier", tier.name()), Text.ph("p", tier.prestige()));
            return;
        }
        PlayerData slots = islands().ownerData(island);
        if (slots == null) {
            deny();
            Text.send(plugin, viewer, "<red>The island owner has to be online to add generators (they use their Gen Slots).");
            return;
        }
        int room = islands().room(slots, island, stack);
        long affordable = tier.price() <= 0 ? Integer.MAX_VALUE : (long) Math.floor(data.get(Currency.MONEY) / tier.price());
        int want = e.isShiftClick() ? Integer.MAX_VALUE : e.isRightClick() ? 10 : 1;
        int amount = (int) Math.min(Math.min(want, room), Math.min(affordable, 1_000_000));
        if (room <= 0) {
            deny();
            Text.send(plugin, viewer, "<red>You're out of Gen Slots (<used>/<max>).",
                    Text.ph("used", slots.genSlotsUsed()), Text.ph("max", slots.genSlotsTotal()));
            return;
        }
        if (amount <= 0) {
            deny();
            Text.send(plugin, viewer, "<red>You need <#3DDC84>$<cost></#3DDC84> for another generator.",
                    Text.ph("cost", Format.compact(tier.price())));
            return;
        }
        double cost = tier.price() * amount;
        if (!data.take(Currency.MONEY, cost)) { deny(); return; }
        islands().addGenerators(island, stack, amount);
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
        Text.send(plugin, viewer, "<gray>Added <white><amount>x <tier></white> for <#3DDC84>$<cost><gray>.",
                Text.ph("amount", amount), Text.ph("tier", tier.name()), Text.ph("cost", Format.compact(cost)));
        redraw();
    }

    private void pickup(InventoryClickEvent e) {
        if (!valid()) { viewer.closeInventory(); return; }
        int amount = Math.min(stack.amount(), e.isShiftClick() || e.isRightClick() ? Integer.MAX_VALUE : 1);
        GenTier tier = islands().settings().tier(stack.tier());
        islands().removeGenerators(island, stack, amount);
        islands().give(viewer, tier, amount);
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.7f, 1f);
        Text.send(plugin, viewer, "<gray>Picked up <white><amount>x <tier></white>.",
                Text.ph("amount", amount), Text.ph("tier", tier.name()));
        if (stack.amount() <= 0) viewer.closeInventory();
        else redraw();
    }
}
