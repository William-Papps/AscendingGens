package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.prestige.PrestigeShop;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;

/** /pshop: spend Prestige Points on permanent Money / Token / Pearl / Shard multis and Enchant Multi. Left +1, right +10, shift max. */
public final class PrestigeShopMenu extends Menu {

    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    public PrestigeShopMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 3, Text.parse("<gradient:#FFB74D:#B388FF><bold>Ascension Shop"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        PrestigeShop shop = plugin.prestigeShop();

        set(4, Items.icon(Material.NETHER_STAR, "<gradient:#FFB74D:#B388FF><bold>Ascension Points", List.of(
                LINE,
                "<gray>You have: <#FFB74D>✪ " + Format.full(data.prestigePoints()),
                "<gray>Ascension: <#B388FF>" + Format.full(data.prestige()),
                "",
                "<gray>Every <white>" + Format.full(plugin.gameplay().prestigePointsEvery) + "<gray> prestiges give <#FFB74D>"
                        + Format.full(plugin.gameplay().prestigePoints) + " ✪<gray>.",
                "<gray>Spend them on permanent multis",
                "<gray>that stack with everything else.",
                LINE), true));

        for (PrestigeShop.Upgrade u : shop.upgrades()) {
            int level = shop.level(data, u);
            boolean maxed = level >= u.maxLevel();
            long cost = maxed ? 0 : u.cost(level);
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            if (u.enchant()) {
                lore.add("<gray>Permanent <aqua>Enchant Multi<gray>: every");
                lore.add("<gray>enchant on every tool procs more.");
                lore.add("");
                lore.add("<gray>Now: <aqua>+" + pct(u.bonus(level)) + "%");
                if (!maxed) lore.add("<gray>Next: <green>+" + pct(u.bonus(level + 1)) + "% <dark_gray>(+" + pct(u.perLevel()) + "% per level)");
                lore.add("<gray>Max: <aqua>+" + pct(u.bonus(u.maxLevel())) + "%");
            } else {
                lore.add("<gray>Permanent " + u.reward().tag() + u.reward().displayName() + " <gray>multiplier.");
                lore.add("");
                lore.add("<gray>Now: " + u.reward().tag() + "x" + Format.compact(u.multi(level)));
                if (!maxed) lore.add("<gray>Next: <green>x" + Format.compact(u.multi(level + 1)) + " <dark_gray>(+" + perLevelText(u) + "x per level, adds up)");
                lore.add("<gray>Max: " + u.reward().tag() + "x" + Format.compact(u.multi(u.maxLevel())));
            }
            lore.add("<gray>Level: <white>" + level + "<dark_gray>/" + u.maxLevel());
            lore.add(LINE);
            if (maxed) {
                lore.add("<gold>✔ Maxed out");
            } else {
                lore.add("<gray>Cost: <#FFB74D>✪ " + Format.full(cost) + (data.prestigePoints() >= cost ? "" : " <red>(need more)"));
                lore.add("");
                lore.add("<yellow>➜ <gray>Left <white>+1 <dark_gray>· <gray>Right <white>+10 <dark_gray>· <gray>Shift <white>max");
            }
            set(u.slot(), Items.icon(u.icon(), "<" + u.color() + "><bold>" + u.name() + "</bold> <white>" + level, lore, level > 0),
                    e -> buy(u, e));
        }
        // reset all points (free; click twice to confirm)
        long spent = shop.spent(data);
        boolean armed = resetArmed > System.currentTimeMillis();
        List<String> reset = new ArrayList<>();
        reset.add(LINE);
        reset.add("<gray>Sets every upgrade back to <white>level 0");
        reset.add("<gray>and gives you <white>all<gray> your points back.");
        reset.add("<gray>Free - use it to try a different build.");
        reset.add("");
        reset.add("<gray>Points spent: <#FFB74D>✪ " + Format.full(spent));
        reset.add(LINE);
        reset.add(spent <= 0 ? "<dark_gray>Nothing to reset." : armed ? "<red><bold>Click again to confirm!" : "<yellow>➜ Click to reset");
        set(22, Items.icon(armed ? Material.TNT : Material.BARRIER, "<red><bold>Reset All Points", reset, armed), e -> reset());
        fill(Material.ORANGE_STAINED_GLASS_PANE);
    }

    private long resetArmed;

    private void reset() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        if (plugin.prestigeShop().spent(data) <= 0) {
            deny();
            return;
        }
        if (resetArmed < System.currentTimeMillis()) {
            resetArmed = System.currentTimeMillis() + 5000;
            click();
            redraw();
            return;
        }
        resetArmed = 0;
        long refund = plugin.prestigeShop().reset(data);
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.8f, 1.2f);
        Text.send(plugin, viewer, "<gray>Ascension Shop reset. <#FFB74D>+✪ <n> <gray>points back (you have <#FFB74D>✪ <total><gray>).",
                Text.ph("n", Format.full(refund)), Text.ph("total", Format.full(data.prestigePoints())));
        plugin.tools().refresh(viewer);
        redraw();
    }

    private static String pct(double v) {
        return Format.full(Math.round(v * 100) / 100.0);
    }

    private static String perLevelText(PrestigeShop.Upgrade u) {
        return String.format(java.util.Locale.ROOT, u.perLevel() < 0.01 ? "%.4f" : "%.3f", u.perLevel());
    }

    private void buy(PrestigeShop.Upgrade u, InventoryClickEvent e) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        int want = e.isShiftClick() ? Integer.MAX_VALUE : e.isRightClick() ? 10 : 1;
        int bought = plugin.prestigeShop().buy(data, u, want);
        if (bought <= 0) {
            deny();
            int level = plugin.prestigeShop().level(data, u);
            if (level >= u.maxLevel()) Text.send(plugin, viewer, "<gold>" + u.name() + " is maxed out!");
            else Text.send(plugin, viewer, "<red>You need <#FFB74D>✪ <cost></#FFB74D> Ascension Points. <gray>Ascension to earn more!",
                    Text.ph("cost", Format.full(u.cost(level))));
            return;
        }
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.7f, 1.5f);
        Text.send(plugin, viewer, "<gray>Upgraded <" + u.color() + ">" + u.name() + "<gray> to level <white><lvl> <dark_gray>(x<m>)",
                Text.ph("lvl", plugin.prestigeShop().level(data, u)),
                Text.ph("m", u.enchant() ? "+" + pct(u.bonus(plugin.prestigeShop().level(data, u))) + "% Enchant Multi"
                        : Format.compact(u.multi(plugin.prestigeShop().level(data, u)))));
        plugin.tools().refresh(viewer);
        redraw();
    }
}
