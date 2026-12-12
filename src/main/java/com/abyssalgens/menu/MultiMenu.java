package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.RewardEngine;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * /multi: one button per currency (Money, Tokens, Pearls, XP, Shards) with its total, and below it every
 * source of the selected currency's multi with where it comes from. All sources multiply together.
 */
public final class MultiMenu extends Menu {

    public static final Reward[] SHOWN = {Reward.MONEY, Reward.TOKENS, Reward.PEARLS, Reward.XP, Reward.SHARDS};
    private static final int[] CURRENCY_SLOTS = {11, 12, 13, 14, 15};
    // 25B: three rows (Rings made it 12 sources + 3 tool enchant rows, more than two rows hold)
    private static final int[] SOURCE_SLOTS = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    private final UUID target;
    private final String targetName;
    private Reward selected = Reward.MONEY;

    public MultiMenu(AbyssalGens plugin, Player viewer, UUID target, String targetName, Reward selected) {
        this(plugin, viewer, target, targetName);
        if (selected != null && selected != Reward.CREDITS) this.selected = selected;
    }

    public MultiMenu(AbyssalGens plugin, Player viewer, UUID target, String targetName) {
        super(plugin, viewer, 6, Text.parse("<gradient:#00F5FF:#B388FF><bold>Multipliers"
                + (viewer.getUniqueId().equals(target) ? "" : " <dark_gray>» <white>" + targetName)));
        this.target = target;
        this.targetName = targetName;
    }

    /** Where each source comes from (and how to raise it). */
    private static String[] info(String source) {
        return switch (source) {
            case "Ascension" -> new String[]{"+1% for every prestige.", "/prestige"};
            case "Pets" -> new String[]{"Your equipped pets.", "/pets"};
            case "Tools" -> new String[]{"Your Tool Upgrades (skins).", "Omnitool → Tool Upgrades"};
            case "Rank" -> new String[]{"Your store rank.", "/ranks"};
            case "Gamepasses" -> new String[]{"Gamepasses you own.", "/gamepasses"};
            case "Perks" -> new String[]{"Your equipped Perk.", "Omnitool → Perks"};
            case "Ascension Shop" -> new String[]{"Multis bought with Ascension Points.", "/pshop"};
            case "Potions" -> new String[]{"Active potions from crates.", "/crates"};
            case "Seasonal Rank" -> new String[]{"Your best seasonal rank.", "/crates"};
            case "Global Booster" -> new String[]{"Server-wide boosters anyone can buy.", "/store boosters"};
            case "Armor" -> new String[]{"Your Star Shard armor levels.", "/armor"};
            case "Rings" -> new String[]{"Your equipped rings, added together.", "/rings"};
            case "Admin" -> new String[]{"Given by an admin (/multi set).", ""};
            case "Permissions" -> new String[]{"From a LuckPerms permission", "(abyssalgens.multi.<type>.<multi>)."};
            default -> new String[]{"", ""};
        };
    }

    private static Material icon(String source) {
        return switch (source) {
            case "Ascension" -> Material.EXPERIENCE_BOTTLE;
            case "Pets" -> Material.TURTLE_EGG;
            case "Tools" -> Material.DIAMOND_PICKAXE;
            case "Rank" -> Material.GOLDEN_HELMET;
            case "Gamepasses" -> Material.MAP;
            case "Perks" -> Material.EMERALD;
            case "Ascension Shop" -> Material.NETHER_STAR;
            case "Potions" -> Material.POTION;
            case "Seasonal Rank" -> Material.SNOWBALL;
            case "Global Booster" -> Material.BEACON;
            case "Armor" -> Material.NETHERITE_CHESTPLATE;
            case "Rings" -> Material.GOLD_NUGGET;
            case "Admin" -> Material.COMMAND_BLOCK;
            case "Permissions" -> Material.WRITABLE_BOOK;
            default -> Material.PAPER;
        };
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(target);
        if (data == null) data = plugin.data().getOrLoad(target, targetName);
        if (data == null) return;

        // ---- header ----
        List<String> head = new ArrayList<>();
        head.add(LINE);
        for (Reward r : SHOWN) {
            head.add(r.tag() + r.symbol() + " <gray>" + r.displayName() + ": " + r.tag() + "x" + Format.compact(total(data, r)));
        }
        head.add("");
        head.add("<gray>Every source <white>multiplies<gray> together.");
        head.add("<gray>Click a currency to see its breakdown.");
        head.add(LINE);
        set(4, Items.icon(Material.BEACON, "<gradient:#00F5FF:#B388FF><bold>" + targetName + "'s Multis", head, true));

        // ---- one button per currency ----
        for (int i = 0; i < SHOWN.length; i++) {
            Reward r = SHOWN[i];
            boolean sel = r == selected;
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            lore.add("<gray>Total: " + r.tag() + "<bold>x" + Format.compact(total(data, r)) + "</bold>");
            lore.add("");
            for (Map.Entry<String, Double> e : plugin.multipliers().breakdown(data, r).entrySet()) {
                if (e.getValue() == 1) continue;
                lore.add(" <dark_gray>▪ <gray>" + e.getKey() + " <white>x" + Format.compact(e.getValue()));
            }
            double tool = toolFactor(data, r);
            if (tool > 1) lore.add(" <dark_gray>▪ <gray>Omnitool enchants <white>x" + Format.compact(tool));
            lore.add(LINE);
            lore.add(sel ? "<green>✓ Showing below" : "<yellow>➜ Click for the breakdown");
            set(CURRENCY_SLOTS[i], Items.icon(currencyIcon(r), r.tag() + "<bold>" + r.displayName() + " Multi", lore, sel), e -> {
                if (selected == r) return;
                click();
                selected = r;
                redraw();
            });
        }

        // ---- sources of the selected currency ----
        int slot = 0;
        for (Map.Entry<String, Double> e : plugin.multipliers().breakdown(data, selected).entrySet()) {
            if (slot >= SOURCE_SLOTS.length) break;
            String[] info = info(e.getKey());
            double v = e.getValue();
            // only shown when an admin set one / LuckPerms gives one
            if ((e.getKey().equals("Admin") || e.getKey().equals("Permissions")) && v == 1) continue;
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            lore.add("<gray>Multi: " + (v > 1 ? selected.tag() : "<dark_gray>") + "x" + Format.compact(v));
            if (!info[0].isEmpty()) lore.add("<gray>" + info[0]);
            if (!info[1].isEmpty()) lore.add("<dark_gray>Raise it: <white>" + info[1]);
            lore.add(LINE);
            set(SOURCE_SLOTS[slot++], Items.icon(v > 1 ? icon(e.getKey()) : Material.GRAY_DYE,
                    (v > 1 ? "<white>" : "<dark_gray>") + "<bold>" + e.getKey(), lore, false));
        }
        // the Omnitool's own enchant boosts, per tool (only count while using that tool)
        for (ToolMode mode : ToolMode.values()) {
            if (slot >= SOURCE_SLOTS.length) break;
            RewardEngine.Mods mods = plugin.rewards().mods(data, mode);
            double f = mods.factor(selected);
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            lore.add("<gray>Multi: " + (f > 1 ? selected.tag() : "<dark_gray>") + "x" + Format.compact(f));
            lore.add("<gray>Boost enchants on your " + mode.display() + ".");
            lore.add("<gray>Only while using the " + mode.display() + ".");
            if (mods.enchantMulti() > 0) {
                lore.add("<gray>Enchant Multi: <aqua>+" + Format.full(Math.round(mods.enchantMulti() * 1000) / 10.0) + "%");
            }
            lore.add("<dark_gray>Raise it: <white>Omnitool → Enchants");
            lore.add(LINE);
            set(SOURCE_SLOTS[slot++], Items.icon(f > 1 ? Material.ENCHANTED_BOOK : Material.BOOK,
                    (f > 1 ? "<white>" : "<dark_gray>") + "<bold>" + mode.display() + " Enchants", lore, false));
        }

        set(49, Items.icon(currencyIcon(selected), selected.tag() + "<bold>" + selected.displayName() + " total: x"
                + Format.compact(total(data, selected)), List.of("<gray>All of the above multiplied together",
                "<gray>(enchants only on their own tool).")));
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private double total(PlayerData data, Reward r) {
        return r == Reward.MONEY ? plugin.islands().multiplier(data) : plugin.multipliers().total(data, r);
    }

    /** The best Omnitool enchant factor for this reward (the tool you'd use for it). */
    private double toolFactor(PlayerData data, Reward r) {
        double best = 1;
        for (ToolMode mode : ToolMode.values()) best = Math.max(best, plugin.rewards().mods(data, mode).factor(r));
        return best;
    }

    private static Material currencyIcon(Reward r) {
        return switch (r) {
            case MONEY -> Material.GOLD_INGOT;
            case TOKENS -> Material.PRISMARINE_CRYSTALS;
            case PEARLS -> Material.ENDER_PEARL;
            case SHARDS -> Material.ECHO_SHARD;
            case XP -> Material.EXPERIENCE_BOTTLE;
            case CREDITS -> Material.NETHER_STAR;
        };
    }
}
