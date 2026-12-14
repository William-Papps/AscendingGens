package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.enchant.Enchant;
import com.abyssalgens.enchant.EnchantPrestige;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 12B: clicking an enchant opens this. Pick how many levels to buy (+1 up to +250)
 * or Max Upgrade (as many as your Tokens buy). Back returns to the same tier tab.
 */
public final class EnchantUpgradeMenu extends Menu {

    private static final int[] AMOUNTS = {1, 5, 10, 25, 50, 100, 250};
    private static final int[] AMOUNT_SLOTS = {19, 20, 21, 22, 23, 24, 25};
    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    private final Enchant enchant;
    private final int tier;

    public EnchantUpgradeMenu(AbyssalGens plugin, Player viewer, Enchant enchant, int tier) {
        super(plugin, viewer, 5, Text.parse(enchant.mark() + " <aqua><bold>Upgrade <reset><dark_gray>» <white>" + enchant.name()));
        this.enchant = enchant;
        this.tier = tier;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Enchant e = enchant;
        int level = data.enchant(e.id());
        int room = Math.max(0, e.max() - level);
        double discount = plugin.rewards().mods(data, e.mode()).discount();
        double tokens = data.get(Currency.TOKENS);
        String tok = Currency.TOKENS.tag() + Currency.TOKENS.symbol() + " ";

        // the enchant itself, with its full description
        set(4, new EnchantMenu(plugin, viewer, e.mode(), tier).enchantIcon(data, e));

        // +1 ... +250
        for (int i = 0; i < AMOUNTS.length; i++) {
            int n = Math.min(AMOUNTS[i], room);
            int wanted = AMOUNTS[i];
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            ItemStack item;
            if (room <= 0) {
                lore.add("<gold>✔ Maxed out");
                item = Items.icon(Material.ORANGE_STAINED_GLASS_PANE, "<gold><bold>+" + wanted, lore, false);
            } else {
                double cost = e.priceFor(level, n, discount);
                boolean can = tokens >= cost;
                lore.add("<gray>Levels: <white>" + Format.full(level) + " <dark_gray>➜ <white>" + Format.full(level + n));
                lore.add("<gray>Cost: " + (can ? tok : "<red>⛃ ") + Format.compact(cost));
                if (n < wanted) lore.add("<dark_gray>(only " + n + " left to max)");
                lore.add(LINE);
                lore.add(can ? "<green>➜ Click to buy" : "<red>✘ Not enough Qi");
                item = Items.icon(can ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE,
                        (can ? "<green><bold>" : "<red><bold>") + "+" + wanted + " Level" + (wanted == 1 ? "" : "s"), lore, false);
            }
            item.setAmount(Math.max(1, Math.min(64, wanted)));
            set(AMOUNT_SLOTS[i], item, ev -> buy(wanted));
        }

        // Max Upgrade
        int affordable = room <= 0 ? 0 : e.maxAffordable(level, room, tokens, discount);
        List<String> max = new ArrayList<>();
        max.add(LINE);
        if (room <= 0) {
            max.add("<gold>✔ Already max level");
        } else {
            max.add("<gray>Buys as many levels as your Qi allow.");
            max.add("");
            max.add("<gray>You can buy: <white>" + Format.full(affordable) + " level" + (affordable == 1 ? "" : "s"));
            if (affordable > 0) {
                max.add("<gray>Levels: <white>" + Format.full(level) + " <dark_gray>➜ <white>" + Format.full(level + affordable));
                max.add("<gray>Cost: " + tok + Format.compact(e.priceFor(level, affordable, discount)));
            }
            max.add("");
            max.add("<gray>To fully max (" + Format.full(room) + " levels): " + tok + Format.compact(e.priceFor(level, room, discount)));
            max.add(LINE);
            max.add(affordable > 0 ? "<green>➜ Click to max upgrade" : "<red>✘ Not enough Qi");
        }
        set(31, Items.icon(Material.NETHER_STAR, "<gradient:#FFD54F:#5EE6B0><bold>Max Upgrade", max, affordable > 0),
                ev -> buy(Integer.MAX_VALUE));

        drawPrestige(data, level, tokens, tok);
        drawProcToggle(data);

        set(36, Items.icon(Material.ARROW, "<gray>« Back", List.of("<dark_gray>Back to the " + e.mode().display() + " enchants"), false), ev -> {
            click();
            new EnchantMenu(plugin, viewer, e.mode(), tier).open();
        });
        set(44, Items.icon(Material.PRISMARINE_CRYSTALS, Currency.TOKENS.tag() + "<bold>Your Qi", List.of(
                tok + "<white>" + Format.compact(tokens),
                "<dark_gray>Mine to get more Qi."), false));
        fill(Material.GRAY_STAINED_GLASS_PANE);
    }

    // ------------------------------------------------------------------ 19C: this enchant's proc message

    private void drawProcToggle(PlayerData data) {
        Enchant e = enchant;
        if (!e.kind().proc()) return;
        boolean muted = data.procMuted(e.id());
        boolean all = data.on(com.abyssalgens.data.Toggle.PROC_MESSAGES);
        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        lore.add("<gray>A chat line when <white>" + e.name());
        lore.add("<gray>procs, with how much it gave you.");
        lore.add("");
        lore.add("<gray>This enchant: " + (muted ? "<red>off" : "<green>on"));
        if (!all) lore.add("<gray>All proc messages: <red>off <dark_gray>(the bell in the enchant menu)");
        lore.add(LINE);
        lore.add("<yellow>➜ Click to turn " + (muted ? "on" : "off") + " for this enchant");
        set(42, Items.icon(muted ? Material.GRAY_DYE : Material.BELL,
                (muted ? "<red><bold>✉ Proc Message: OFF" : "<green><bold>✉ Proc Message: ON"), lore, !muted && all), ev -> {
            click();
            data.procMuted(e.id(), !muted);
            redraw();
        });
    }

    // ------------------------------------------------------------------ Phase 12C: enchant prestige

    private void drawPrestige(PlayerData data, int level, double tokens, String tok) {
        Enchant e = enchant;
        if (!EnchantPrestige.eligible(e)) return;
        int p = data.enchantPrestige(e.id());
        // a multi-catch enchant (Double Hook) has no reward of its own: its prestige strengthens the extra catches
        String currency = e.reward() == null ? "<white>its effect" : e.reward().tag() + e.reward().displayName();
        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        lore.add("<gray>Prestige this enchant up to <white>" + EnchantPrestige.MAX + "<gray> times.");
        lore.add("<gray>Each prestige makes it <#FFD54F>+25% <gray>stronger");
        lore.add("<gray>for " + currency + " <gray>for good <dark_gray>(P5 = +125%)<gray>.");
        lore.add("<red>It goes back to level 0<gray>: level it back up!");
        lore.add("");
        lore.add("<gray>Prestige: " + EnchantPrestige.stars(p) + " <dark_gray>(" + p + "/" + EnchantPrestige.MAX + ")");
        lore.add("<gray>Boost now: <#FFD54F>+" + Format.full(Math.round(p * EnchantPrestige.PER_PRESTIGE * 100)) + "%");
        boolean can = false;
        if (p >= EnchantPrestige.MAX) {
            lore.add("");
            lore.add("<gold>✔ Fully prestiged!");
        } else {
            double cost = EnchantPrestige.cost(e, p);
            double full = EnchantPrestige.costToFull(e, p);
            double relevel = EnchantPrestige.fullLevelCost(e) * (EnchantPrestige.MAX - p);
            boolean maxed = level >= e.max();
            can = maxed && tokens >= cost;
            lore.add("<gray>Next: <white>P" + (p + 1) + " <dark_gray>➜ <#FFD54F>+" + Format.full(Math.round((p + 1) * EnchantPrestige.PER_PRESTIGE * 100)) + "%");
            lore.add("");
            lore.add("<gray>Cost (P" + (p + 1) + "): " + (tokens >= cost ? tok : "<red>⛃ ") + Format.compact(cost)
                    + " <dark_gray>(" + Format.full(Math.pow(EnchantPrestige.COST_BASE, p + 1)) + "x max cost)");
            lore.add("<gray>To fully prestige (P" + EnchantPrestige.MAX + "): " + tok + Format.compact(full));
            lore.add("<gray>+ levelling back up " + (EnchantPrestige.MAX - p) + "x: " + tok + Format.compact(relevel));
            lore.add("<gray>Total: " + tok + Format.compact(full + relevel));
            lore.add(LINE);
            if (!maxed) lore.add("<red>✘ Max the enchant first <dark_gray>(" + Format.full(level) + "/" + Format.full(e.max()) + ")");
            else lore.add(can ? "<green>➜ Click to prestige" : "<red>✘ Not enough Qi");
        }
        set(40, Items.icon(p >= EnchantPrestige.MAX ? Material.NETHER_STAR : Material.BEACON,
                "<gradient:#FFD54F:#FF6E40><bold>★ Prestige Enchant", lore, can), ev -> prestige());
    }

    private void prestige() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Enchant e = enchant;
        int p = data.enchantPrestige(e.id());
        if (!EnchantPrestige.eligible(e) || p >= EnchantPrestige.MAX) {
            deny();
            return;
        }
        if (data.enchant(e.id()) < e.max()) {
            deny();
            Text.send(plugin, viewer, "<red>Max <white>" + e.name() + "<red> first (level " + e.max() + ").");
            return;
        }
        double cost = EnchantPrestige.cost(e, p);
        if (!data.take(Currency.TOKENS, cost)) {
            deny();
            Text.send(plugin, viewer, "<red>You need <#4FC3F7>⛃ " + Format.compact(cost) + "<red> Qi to prestige " + e.name() + ".");
            return;
        }
        data.enchant(e.id(), 0);
        data.enchantPrestige(e.id(), p + 1);
        viewer.playSound(viewer.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.4f);
        Text.send(plugin, viewer, "<#FFD54F>★ <white>" + e.name() + " <gray>is now <#FFD54F>Prestige " + (p + 1)
                + " <gray>(+" + Format.full(Math.round((p + 1) * EnchantPrestige.PER_PRESTIGE * 100)) + "% " + (e.reward() == null ? "power" : e.reward().displayName())
                + ")<gray>. Level it back up! <dark_gray>(-⛃" + Format.compact(cost) + ")");
        plugin.tools().refresh(viewer);
        redraw();
    }

    private void buy(int amount) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        if (data.enchant(enchant.id()) >= enchant.max()) {
            deny();
            return;
        }
        if (EnchantMenu.upgrade(plugin, viewer, enchant, amount) <= 0) deny();
        redraw();
    }
}
