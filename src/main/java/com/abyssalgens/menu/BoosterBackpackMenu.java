package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.crate.CrateItems;
import com.abyssalgens.crate.Crates;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 22B: /boosterbackpack. Stores your crate potions. Click one to start it, take it back out as an item, pause every
 * running potion (the clock stops) and merge potions of the same reward and multi into one (their time adds up).
 * Tabs filter by reward. Click a potion in your own inventory to put it in.
 */
public final class BoosterBackpackMenu extends Menu {

    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";
    /** Tab filters: null = everything, else the reward key. */
    private static final String[] TABS = {null, "MONEY", "TOKENS", "PEARLS", "XP", "SHARDS", "ALL"};
    private static final int[] TAB_SLOTS = {2, 3, 4, 5, 6, 7, 8};
    private static final int PER_PAGE = 36;

    private final String tab;
    private final int page;

    public BoosterBackpackMenu(AbyssalGens plugin, Player viewer) {
        this(plugin, viewer, null, 0);
    }

    public BoosterBackpackMenu(AbyssalGens plugin, Player viewer, String tab, int page) {
        super(plugin, viewer, 6, Text.parse("<gradient:#FFD54F:#E040FB><bold>🎒 Booster Backpack"));
        this.tab = tab;
        this.page = page;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        CrateItems items = plugin.crateItems();

        // ---- what's running now
        List<String> active = new ArrayList<>();
        active.add(LINE);
        var running = data.potions();
        if (running.isEmpty()) active.add("<dark_gray>No potions running.");
        for (PlayerData.Potion p : running) {
            active.add(" " + Crates.potionName(p.reward(), p.multi()) + " <dark_gray>" + Crates.timeLeft(p.ends() - System.currentTimeMillis()) + " left");
        }
        if (data.potionsPaused()) {
            active.add("");
            active.add("<#FFAB40>⏸ Paused:");
            for (PlayerData.Potion p : data.pausedPotions()) {
                active.add(" " + Crates.potionName(p.reward(), p.multi()) + " <dark_gray>" + Crates.timeLeft(p.ends()) + " left");
            }
        }
        active.add("");
        active.add("<gray>Only the strongest potion of each");
        active.add("<gray>reward counts at a time.");
        active.add(LINE);
        set(0, Items.icon(Material.BREWING_STAND, "<#FF80AB><bold>Running Potions", active, !running.isEmpty()));

        // ---- tabs
        for (int i = 0; i < TABS.length; i++) {
            String t = TABS[i];
            boolean on = java.util.Objects.equals(t, tab);
            long count = 0;
            for (Map.Entry<PlayerData.StoredBooster, Long> e : data.backpack().entrySet()) {
                if (t == null || e.getKey().reward().equals(t)) count += e.getValue();
            }
            String name = t == null ? "<white><bold>Everything" : t.equals("ALL") ? "<gradient:#FF80AB:#B388FF><bold>All Rewards</gradient>" : tabName(t);
            ItemStack icon = t == null ? Items.icon(Material.BUNDLE, name, List.of(), on)
                    : items.item("potion|" + t + "|2|10");
            if (icon == null) icon = Items.icon(Material.POTION, name, List.of(), on);
            final long shown = count;
            icon.editMeta(m -> {
                m.displayName(Text.item(name + (on ? " <green>✔" : "")));
                m.lore(List.of(Text.item("<gray>Stored: <white>" + Format.full(shown)),
                        Text.item(on ? "<green>Showing these" : "<yellow>➜ Click to show")));
                m.setEnchantmentGlintOverride(on);
            });
            final String pick = t;
            set(TAB_SLOTS[i], icon, ev -> {
                click();
                new BoosterBackpackMenu(plugin, viewer, pick, 0).open();
            });
        }

        // ---- stored potions
        List<Map.Entry<PlayerData.StoredBooster, Long>> list = new ArrayList<>();
        for (Map.Entry<PlayerData.StoredBooster, Long> e : data.backpack().entrySet()) {
            if (tab == null || e.getKey().reward().equals(tab)) list.add(e);
        }
        list.sort(Comparator.<Map.Entry<PlayerData.StoredBooster, Long>>comparingInt(e -> order(e.getKey().reward()))
                .thenComparing(e -> -e.getKey().multi())
                .thenComparing(e -> -e.getKey().minutes()));
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        int pg = Math.min(page, pages - 1);
        if (list.isEmpty()) {
            set(22, Items.icon(Material.GLASS_BOTTLE, "<gray>Nothing here yet", List.of(
                    "<gray>Potions you win from crates go here",
                    "<gray>(see the switch at the bottom).",
                    "<gray>Click a potion in your inventory",
                    "<gray>to put it in."), false));
        }
        for (int i = 0; i < PER_PAGE && pg * PER_PAGE + i < list.size(); i++) {
            var e = list.get(pg * PER_PAGE + i);
            PlayerData.StoredBooster b = e.getKey();
            long n = e.getValue();
            ItemStack icon = items.item(CrateItems.potionSpec(b));
            if (icon == null) continue;
            icon.setAmount((int) Math.max(1, Math.min(64, n)));
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            lore.add("<gray>Stored: <white>" + Format.full(n));
            lore.add("<gray>Each one: <white>x" + Format.compact(b.multi()) + " <gray>for <white>" + minutes(b.minutes()));
            if (n > 1) lore.add("<gray>All together: <white>" + minutes(b.minutes() * n));
            lore.add(LINE);
            lore.add("<green>Left-click: <gray>start one");
            if (n > 1) lore.add("<green>Shift-left: <gray>start all " + Format.full(n) + " <dark_gray>(the time adds up)");
            lore.add("<yellow>Right-click: <gray>take one out");
            if (n > 1) lore.add("<yellow>Shift-right: <gray>take them all out");
            icon.editMeta(m -> m.lore(lore.stream().map(Text::item).toList()));
            set(9 + i, icon, ev -> clickBooster(ev, b));
        }

        // ---- bottom row
        set(45, Items.icon(Material.ARROW, "<gray>« Crates", List.of("<dark_gray>Back to /crates"), false), ev -> {
            click();
            new CrateMenu(plugin, viewer).open();
        });
        set(46, Items.icon(Material.CHEST, "<#5EE6B0><bold>Put All In", List.of(LINE,
                "<gray>Moves every crate potion in your",
                "<gray>inventory into the backpack.",
                "<dark_gray>Or click one potion in your inventory.",
                LINE, "<yellow>➜ Click to put them all in"), false), ev -> {
            long moved = items.depositAll(viewer, data);
            if (moved <= 0) {
                deny();
                Text.send(plugin, viewer, "<red>You have no crate potions in your inventory.");
                return;
            }
            click();
            Text.send(plugin, viewer, "<gray>Put <white>" + Format.full(moved) + " <gray>potion" + (moved == 1 ? "" : "s") + " in your backpack.");
            redraw();
        });

        boolean paused = data.potionsPaused();
        List<String> pauseLore = new ArrayList<>();
        pauseLore.add(LINE);
        if (paused) {
            pauseLore.add("<gray>Your potions are <#FFAB40>paused<gray>: their");
            pauseLore.add("<gray>clocks are stopped and they don't boost.");
            pauseLore.add("");
            pauseLore.add("<gray>Resume them to pick up where they");
            pauseLore.add("<gray>left off.");
            pauseLore.add(LINE);
            pauseLore.add("<green>➜ Click to resume all");
        } else {
            pauseLore.add("<gray>Stops the clock on every running");
            pauseLore.add("<gray>potion, so you keep the time for later");
            pauseLore.add("<gray>(e.g. before you log off).");
            pauseLore.add("<dark_gray>While paused they don't boost.");
            pauseLore.add(LINE);
            pauseLore.add(running.isEmpty() ? "<red>✘ No potions running" : "<yellow>➜ Click to pause all");
        }
        set(48, Items.icon(paused ? Material.LIME_DYE : Material.CLOCK,
                paused ? "<green><bold>▶ Resume All Potions" : "<#FFAB40><bold>⏸ Pause All Potions", pauseLore, paused), ev -> {
            if (data.potionsPaused()) {
                int n = data.resumePotions();
                click();
                Text.send(plugin, viewer, "<green>▶ Resumed " + n + " potion" + (n == 1 ? "" : "s") + ".");
            } else {
                if (data.potions().isEmpty()) {
                    deny();
                    return;
                }
                int n = data.pausePotions();
                click();
                Text.send(plugin, viewer, "<#FFAB40>⏸ Paused " + n + " potion" + (n == 1 ? "" : "s") + ". <gray>Resume them in /boosterbackpack.");
            }
            plugin.multipliers().invalidate(data);
            redraw();
        });

        set(50, Items.icon(Material.ANVIL, "<#E040FB><bold>Merge Potions", List.of(LINE,
                "<gray>Joins stored potions with the same",
                "<gray>reward and multi into one, adding",
                "<gray>up their time. For example:",
                "<white> x3 Soul Shards 20m <gray>+ <white>x3 Soul Shards 20m",
                "<dark_gray>  ➜ <white>x3 Soul Shards 40m",
                "<dark_gray>Different multis are never mixed.",
                LINE, "<yellow>➜ Click to merge everything"), false), ev -> {
            int merged = data.mergeBoosters();
            if (merged <= 0) {
                deny();
                Text.send(plugin, viewer, "<gray>Nothing to merge: every potion is already one of a kind.");
                return;
            }
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_ANVIL_USE, 0.5f, 1.4f);
            Text.send(plugin, viewer, "<#E040FB>Merged " + merged + " kind" + (merged == 1 ? "" : "s") + " of potion.");
            redraw();
        });

        boolean auto = data.on(Toggle.BOOSTERS_TO_BACKPACK);
        set(51, Items.icon(auto ? Material.BUNDLE : Material.GRAY_DYE,
                auto ? "<green><bold>Crate Potions: Backpack" : "<gray><bold>Crate Potions: Inventory", List.of(LINE,
                        "<gray>Where potions you win from crates go.",
                        "<gray>Now: " + (auto ? "<green>straight into this backpack" : "<white>into your inventory"),
                        "<dark_gray>Also in /toggles.",
                        LINE, "<yellow>➜ Click to switch"), auto), ev -> {
            click();
            data.set(Toggle.BOOSTERS_TO_BACKPACK, !auto);
            redraw();
        });

        if (pg > 0) set(52, Items.icon(Material.ARROW, "<white>« Page " + pg, List.of(), false), ev -> {
            click();
            new BoosterBackpackMenu(plugin, viewer, tab, pg - 1).open();
        });
        if (pg < pages - 1) set(53, Items.icon(Material.ARROW, "<white>Page " + (pg + 2) + " »", List.of(), false), ev -> {
            click();
            new BoosterBackpackMenu(plugin, viewer, tab, pg + 1).open();
        });
        fill(Material.GRAY_STAINED_GLASS_PANE);
    }

    private void clickBooster(InventoryClickEvent ev, PlayerData.StoredBooster b) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        long have = data.stored(b);
        if (have <= 0) {
            redraw();
            return;
        }
        ClickType c = ev.getClick();
        if (c.isRightClick()) {
            long out = plugin.crateItems().withdraw(viewer, data, b, c.isShiftClick() ? have : 1);
            if (out <= 0) {
                deny();
                Text.send(plugin, viewer, "<red>Your inventory is full.");
            } else {
                click();
            }
            redraw();
            return;
        }
        if (data.potionsPaused()) {
            deny();
            Text.send(plugin, viewer, "<red>Your potions are paused. Resume them first (the clock button).");
            return;
        }
        long n = c.isShiftClick() ? have : 1;
        if (!data.takeBooster(b, n)) return;
        data.addPotion(b.reward(), b.multi(), Math.round(b.minutes() * n * 60_000));
        plugin.multipliers().invalidate(data);
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_GENERIC_DRINK, 0.7f, 1.3f);
        Text.send(plugin, viewer, "<gray>Started " + (n > 1 ? "<white>" + Format.full(n) + "x " : "")
                + Crates.potionName(b.reward(), b.multi()) + " <dark_gray>(+" + minutes(b.minutes() * n) + ")");
        redraw();
    }

    /** Click a crate potion in your own inventory to put the stack in. */
    @Override
    protected void bottomClick(InventoryClickEvent event) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        ItemStack it = event.getCurrentItem();
        PlayerData.StoredBooster b = CrateItems.booster(plugin.crateItems().specOf(it));
        if (data == null || b == null) return;
        data.storeBooster(b, it.getAmount());
        event.getClickedInventory().setItem(event.getSlot(), null);
        click();
        redraw();
    }

    private static String tabName(String reward) {
        Reward r = Reward.parse(reward);
        return r == null ? "<white><bold>" + reward : r.tag() + "<bold>" + r.displayName();
    }

    private static int order(String reward) {
        for (int i = 1; i < TABS.length; i++) if (TABS[i].equals(reward)) return i;
        return 99;
    }

    private static String minutes(double m) {
        return Crates.timeLeft(Math.round(m * 60_000));
    }
}
