package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Leveling;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 31: /prestige as a GUI. Everything the old chat lines showed (level, progress, XP, cost, auto prestige,
 * Prestige Points) plus buttons to prestige, toggle auto prestige and open the Prestige Shop.
 */
public final class PrestigeMenu extends Menu {

    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    public PrestigeMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 5, Text.parse("<gradient:#7DF0C4:#B388FF><bold>Prestige"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Leveling lv = plugin.leveling();
        int p = data.prestige();
        boolean maxed = p >= lv.maxPrestige();
        int need = lv.levelFor(p);
        double pct = Math.floor(lv.progress(data) * 1000) / 10;
        long can = maxed ? 0 : lv.available(data);
        Currency tok = Currency.TOKENS;
        double money = data.get(Currency.MONEY), tokens = data.get(tok);

        // ---- you
        ItemStack head = Items.icon(Material.PLAYER_HEAD, "<gradient:#7DF0C4:#B388FF><bold>" + viewer.getName(), List.of(
                LINE,
                "<gray>Prestige: <white>" + Format.full(p),
                "<gray>Level: <#B388FF>" + Format.full(data.level()),
                "<gray>Prestige multi: <#5EE6B0>x" + Format.compact(lv.prestigeMultiplier(p)),
                "<gray>Prestige Points: <#FFB74D>✪ " + Format.full(data.prestigePoints()),
                LINE), false);
        if (head.getItemMeta() instanceof SkullMeta sm) {
            sm.setOwningPlayer(viewer);
            head.setItemMeta(sm);
        }
        set(4, head);

        // ---- level progress
        List<String> level = new ArrayList<>();
        level.add(LINE);
        if (maxed) {
            level.add("<gold>You are at the max prestige!");
        } else {
            level.add("<gray>Next prestige needs <#B388FF>Level " + Format.full(need));
            level.add("<gray>You are <#B388FF>Level " + Format.full(data.level()) + " <dark_gray>(" + Format.full(pct) + "%)");
            level.add(bar(lv.progress(data)));
            level.add("");
            level.add("<gray>Next level: <white>" + Format.compact(data.xp()) + "<dark_gray>/<white>"
                    + Format.compact(lv.xpForNext(data)) + " Insight");
            level.add("<dark_gray>Farming gives the most Insight!");
        }
        level.add(LINE);
        set(20, Items.icon(Material.EXPERIENCE_BOTTLE, "<#B388FF><bold>Level Progress", level, false));

        // ---- prestige button
        List<String> pr = new ArrayList<>();
        pr.add(LINE);
        if (maxed) {
            pr.add("<gold>You are at the max prestige!");
        } else {
            double mc = lv.moneyCost(p), tc = lv.tokenCost(p);
            pr.add("<gray>Cost of the next prestige:");
            pr.add(" " + (money >= mc ? "<green>✔ " : "<red>✘ ") + "<#3DDC84>◆" + Format.compact(mc)
                    + " <dark_gray>(you have ◆" + Format.compact(money) + ")");
            pr.add(" " + (tokens >= tc ? "<green>✔ " : "<red>✘ ") + tok.tag() + tok.symbol() + Format.compact(tc)
                    + " Qi <dark_gray>(you have " + Format.compact(tokens) + ")");
            pr.add(" " + (lv.levelReady(data) ? "<green>✔ " : "<red>✘ ") + "<#B388FF>Level " + Format.full(need));
            pr.add("");
            pr.add("<dark_gray>Spirit Stones comes from your gens, Qi from mining.");
            pr.add(LINE);
            if (can > 0) {
                pr.add("<#5EE6B0>You can prestige <white>" + Format.full(can) + "<#5EE6B0> time" + (can == 1 ? "" : "s") + " now!");
                pr.add("<yellow>➜ <gray>Left <white>prestige once <dark_gray>· <gray>Right <white>max");
            } else {
                pr.add(lv.levelReady(data) ? "<red>You can't afford the next prestige yet." : "<red>You need a higher Level.");
            }
        }
        set(22, Items.icon(can > 0 ? Material.NETHER_STAR : Material.FIREWORK_STAR,
                "<gradient:#7DF0C4:#B388FF><bold>PRESTIGE", pr, can > 0), this::prestige);

        // ---- costs ahead
        List<String> costs = new ArrayList<>();
        costs.add(LINE);
        if (maxed) {
            costs.add("<gold>You are at the max prestige!");
        } else {
            for (long n : new long[]{1, 10, 100, 1000, 10000, 100000}) { // economy overhaul: bulk prices are O(1) now
                if (p + n > lv.maxPrestige()) break;
                double[] c = lv.costFor(p, n);
                boolean ok = money >= c[0] && tokens >= c[1];
                costs.add("<gray>Next <white>" + Format.full(n) + "<gray>: " + (ok ? "<green>" : "<red>") + "◆" + Format.compact(c[0])
                        + " <dark_gray>+ " + (ok ? "<green>" : "<red>") + tok.symbol() + Format.compact(c[1]));
            }
            costs.add("");
            costs.add("<dark_gray>Levels are needed too (see Level Progress).");
        }
        costs.add(LINE);
        set(24, Items.icon(Material.GOLD_INGOT, "<#FFD54F><bold>Prestige Costs", costs, false));

        // ---- rewards
        set(31, Items.icon(Material.CHEST, "<#3DDC84><bold>Prestige Rewards", List.of(
                LINE,
                "<gray>Every prestige:",
                " <dark_gray>• <#5EE6B0>+" + Format.full(plugin.gameplay().prestigeMultiplier) + "% <gray>prestige multi",
                " <dark_gray>• <gray>unlocks new ores, crops, fish and eggs",
                "<gray>Every <white>3<gray> prestiges: <white>+1 Gen Slot",
                "<gray>Every <white>" + Format.full(plugin.gameplay().prestigePointsEvery) + "<gray> prestiges: <#FFB74D>+"
                        + Format.full(plugin.gameplay().prestigePoints) + " ✪ Prestige Point",
                LINE), false));

        // ---- auto prestige
        boolean auto = lv.autoPrestige(data);
        set(29, Items.icon(auto ? Material.LIME_DYE : Material.GRAY_DYE,
                "<white><bold>Auto Prestige: " + (auto ? "<green>ON" : "<red>OFF"), List.of(
                        LINE,
                        "<gray>When on, you prestige by yourself",
                        "<gray>while you play, as many times as",
                        "<gray>your Level and wallet allow.",
                        LINE,
                        "<yellow>➜ Click to turn " + (auto ? "<red>off" : "<green>on")), auto), e -> toggleAuto());

        // ---- prestige shop
        set(33, Items.icon(Material.ENCHANTED_BOOK, "<gradient:#FFB74D:#B388FF><bold>Prestige Shop", List.of(
                LINE,
                "<gray>Spend Prestige Points on permanent",
                "<gray>Spirit Stones, Qi, Spirit Pearl and Soul Shard multis.",
                "",
                "<gray>You have: <#FFB74D>✪ " + Format.full(data.prestigePoints()),
                LINE,
                "<yellow>➜ Click to open"), data.prestigePoints() > 0), e -> {
            click();
            new PrestigeShopMenu(plugin, viewer).open();
        });

        set(40, Items.icon(Material.BARRIER, "<red><bold>Close", List.of()), e -> viewer.closeInventory());
        fill(Material.PURPLE_STAINED_GLASS_PANE);
    }

    private static String bar(double progress) {
        int filled = (int) Math.round(Math.max(0, Math.min(1, progress)) * 20);
        return "<#B388FF>" + "|".repeat(filled) + "<dark_gray>" + "|".repeat(20 - filled);
    }

    private void prestige(InventoryClickEvent e) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Leveling lv = plugin.leveling();
        if (data.prestige() >= lv.maxPrestige() || lv.available(data) <= 0) {
            deny();
            return;
        }
        long done = lv.prestige(viewer, data, e.isRightClick() ? Long.MAX_VALUE : 1, false);
        if (done > 0) viewer.playSound(viewer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.4f);
        redraw();
    }

    private void toggleAuto() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        boolean on = !plugin.leveling().autoPrestige(data);
        data.autoPrestige(on);
        click();
        Text.send(plugin, viewer, on ? "<green>Auto prestige is ON." : "<red>Auto prestige is OFF.");
        if (on) plugin.leveling().settle(viewer, data, false);
        redraw();
    }
}
