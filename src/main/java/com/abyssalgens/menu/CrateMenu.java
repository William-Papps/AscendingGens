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
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * /crates: one button per key type. Left = open 1, shift-left = open 10, shift-right = open all, right = preview.
 * The tooltip names the best prize; every prize with its chance is on the preview page (right-click).
 */
public final class CrateMenu extends Menu {

    /** The first row that fits every key, centred; more than seven keys use the row below. */
    private static final int PER_ROW = 7;

    public CrateMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 4, Text.parse("Crates"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Crates crates = plugin.crates();

        List<Crates.Key> keys = crates.keys();
        for (int i = 0; i < keys.size() && i < PER_ROW * 2; i++) {
            Crates.Key key = keys.get(i);
            int row = i / PER_ROW, inRow = Math.min(PER_ROW, keys.size() - row * PER_ROW);
            long owned = data.keys(key.id());
            List<String> lore = new ArrayList<>();
            for (String line : key.about()) lore.add(line);
            if (!key.about().isEmpty()) lore.add("");
            lore.add("<gray>Your keys: " + (owned > 0 ? "<green>" : "<red>") + Format.full(owned));
            lore.add("<gray>Best prize: " + crates.describe(rarest(key)));
            lore.add("");
            if (owned > 0) {
                lore.add("<yellow>Left-click <gray>open 1");
                if (owned > 1) lore.add("<yellow>Shift-click <gray>open " + Format.full(Math.min(10, owned)));
                if (owned > 10) lore.add("<yellow>Shift-right-click <gray>open " + Format.full(Math.min(1000, owned)));
            } else {
                lore.add(key.storePrice() > 0 ? "<red>✘ No keys <gray>(sold in /store)" : "<red>✘ No keys <gray>(the Key Finder enchant finds them)");
            }
            lore.add("<yellow>Right-click <gray>see every prize");
            ItemStack icon = look(Items.icon(key.icon(), key.styled(), lore, owned > 0 && !plugin.models().packOn()), key);
            icon.setAmount((int) Math.max(1, Math.min(64, owned)));
            set(10 + row * 9 + (PER_ROW - inRow) / 2 + i % PER_ROW, icon, e -> open(key, e));
        }

        // ---- active potions ----
        List<String> potions = new ArrayList<>();
        long now = System.currentTimeMillis();
        List<PlayerData.Potion> active = data.potions();
        if (active.isEmpty()) potions.add("<gray>None right now.");
        for (PlayerData.Potion p : active) {
            long secs = (p.ends() - now) / 1000;
            potions.add(Crates.potionName(p.reward(), p.multi()) + " <gray>" + (secs / 60) + "m " + (secs % 60) + "s");
        }
        potions.add("");
        potions.add("<gray>The strongest of each reward counts.");
        potions.add("");
        potions.add("<yellow>Click <gray>to open your Booster Backpack");
        set(30, plugin.models().apply(Items.icon(Material.POTION, "<#FF80AB><bold>Active Potions", potions),
                plugin.models().crateItem("menu_boosters")), ev -> {
            click();
            new BoosterBackpackMenu(plugin, viewer).open();
        });

        // ---- seasonal ranks = real ranks for 1 week ----
        List<String> season = new ArrayList<>();
        season.add("<gray>Crates can give you a real rank for");
        season.add("<gray>1 week. The same one again adds a week.");
        season.add("");
        var store = plugin.store();
        var perm = store.permanentRank(data);
        season.add("<gray>Your own rank: " + (perm == null ? "<white>none" : perm.styled()));
        for (var e : data.tempRanks().entrySet()) {
            var r = store.rank(e.getKey());
            if (r != null) season.add("<gray>From crates: " + r.styled() + " <gray>(" + Crates.timeLeft(e.getValue() - now) + " left)");
        }
        var showing = store.rank(data);
        if (showing != null) season.add("<gray>Counting now: " + showing.styled());
        set(32, plugin.models().apply(Items.icon(Material.NAME_TAG, "<#FFD54F><bold>Seasonal Ranks", season),
                plugin.models().crateItem("menu_ranks")));

        fill(Material.PURPLE_STAINED_GLASS_PANE);
    }

    /** The prize with the smallest chance: what players open the crate for. */
    private static Crates.Prize rarest(Crates.Key key) {
        Crates.Prize best = null;
        for (Crates.Prize p : key.prizes()) if (best == null || p.weight() <= best.weight()) best = p;
        return best;
    }

    /** The key's picture in its colour (abyssal:crate_key_<id>); its own item for keys the pack has no picture for. */
    private ItemStack look(ItemStack item, Crates.Key key) {
        return plugin.models().apply(item, plugin.models().crateKey(key.id()));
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
