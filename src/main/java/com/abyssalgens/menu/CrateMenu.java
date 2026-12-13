package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.crate.Crates;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * /crates: one button per key type. Left = open 1, shift-left = open 10, shift-right = open all, right = preview.
 * Shows each crate's rewards with their chances, your active potions and your seasonal ranks.
 */
public final class CrateMenu extends Menu {

    private static final int[] KEY_SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};
    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    public CrateMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 4, Text.parse("<gradient:#FFD740:#7C4DFF><bold>Crates"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Crates crates = plugin.crates();

        List<Crates.Key> keys = crates.keys();
        for (int i = 0; i < keys.size() && i < KEY_SLOTS.length; i++) {
            Crates.Key key = keys.get(i);
            long owned = data.keys(key.id());
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            for (String line : key.about()) lore.add(line);
            lore.add("<gray>You have: <white>" + Format.full(owned));
            lore.add("");
            lore.add("<gray>Rewards:");
            int shown = 0;
            for (Crates.Prize p : key.prizes()) {
                if (shown++ >= 12) {
                    lore.add(" <dark_gray>... and " + (key.prizes().size() - 12) + " more (right-click)");
                    break;
                }
                double pct = p.weight() / key.totalWeight() * 100;
                lore.add(" <dark_gray>▪ " + crates.describe(p) + " <dark_gray>" + pct(pct));
            }
            lore.add(LINE);
            lore.add(owned > 0 ? "<yellow>➜ <gray>Left <white>open 1 <dark_gray>· <gray>Shift-left <white>10 <dark_gray>· <gray>Shift-right <white>all"
                    : key.storePrice() > 0 ? "<red>No keys. <gray>Buy them in <white>/store <gray>(Celestial Jade tab)."
                    : "<red>No keys. <gray>Get Key Finder enchants (Omnitool → Keys)!");
            lore.add("<aqua>➜ Right-click to preview the prizes");
            set(KEY_SLOTS[i], Items.icon(key.icon(), key.styled() + (owned > 0 ? " <white>x" + Format.full(owned) : ""), lore, owned > 0),
                    e -> open(key, e));
        }

        // ---- active potions ----
        List<String> potions = new ArrayList<>();
        potions.add(LINE);
        long now = System.currentTimeMillis();
        List<PlayerData.Potion> active = data.potions();
        if (active.isEmpty()) potions.add("<dark_gray>No active potions.");
        for (PlayerData.Potion p : active) {
            long secs = (p.ends() - now) / 1000;
            potions.add(" " + Crates.potionName(p.reward(), p.multi()) + " <dark_gray>" + (secs / 60) + "m " + (secs % 60) + "s");
        }
        potions.add("");
        potions.add("<gray>Only the strongest potion of each");
        potions.add("<gray>reward counts. Same potion = more time.");
        potions.add(LINE);
        potions.add("<yellow>➜ Click for your Booster Backpack");
        set(30, Items.icon(Material.POTION, "<#FF80AB><bold>Active Potions", potions, !active.isEmpty()), ev -> {
            click();
            new BoosterBackpackMenu(plugin, viewer).open();
        });

        // ---- seasonal ranks ----
        // seasonal ranks = real ranks for 1 week
        List<String> season = new ArrayList<>();
        season.add(LINE);
        season.add("<gray>Crates can give you a real rank");
        season.add("<gray>(Disciple ... Emperor) for <white>1 week<gray>.");
        season.add("<gray>Winning the same one again adds a week.");
        season.add("");
        var store = plugin.store();
        var perm = store.permanentRank(data);
        season.add("<gray>Your rank: " + (perm == null ? "<dark_gray>none" : perm.styled()));
        var temp = data.tempRanks();
        season.add("<gray>From crates:");
        if (temp.isEmpty()) season.add(" <dark_gray>none right now");
        for (var e : temp.entrySet()) {
            var r = store.rank(e.getKey());
            if (r != null) season.add(" <dark_gray>▪ " + r.styled() + " <gray>" + Crates.timeLeft(e.getValue() - now) + " left");
        }
        var showing = store.rank(data);
        season.add("");
        season.add("<gray>Counting now: " + (showing == null ? "<dark_gray>none" : showing.styled())
                + " <dark_gray>(the best one)");
        season.add(LINE);
        set(32, Items.icon(Material.NETHER_STAR, "<gradient:#B3E5FC:#7C4DFF><bold>Seasonal Ranks", season, !temp.isEmpty()));

        fill(Material.PURPLE_STAINED_GLASS_PANE);
    }

    private static String pct(double pct) {
        if (pct >= 10) return Format.full(Math.round(pct)) + "%";
        if (pct >= 1) return Format.full(Math.round(pct * 10) / 10.0) + "%";
        return Format.full(Math.round(pct * 100) / 100.0) + "%";
    }

    private void open(Crates.Key key, InventoryClickEvent e) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        // 17B: right-click previews the crate; shift-left opens 10, shift-right opens all
        if (e.isRightClick() && !e.isShiftClick()) {
            click();
            new CratePreviewMenu(plugin, viewer, key).open();
            return;
        }
        int want = e.isShiftClick() ? (e.isRightClick() ? Integer.MAX_VALUE : 10) : 1;
        // opening thousands at once would flood the server with items: cap one click at 1000
        int opened = plugin.crates().open(viewer, data, key, Math.min(want, 1000));
        if (opened <= 0) {
            deny();
            Text.send(plugin, viewer, "<red>You have no " + key.name() + "s. <gray>Key Finder enchants find them!");
            return;
        }
        plugin.tools().refresh(viewer);
        redraw();
    }
}
