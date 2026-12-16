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
 * Phase 12B: the upgrade page of one enchant (right-click it in the shop). Its full description on top, then +1 to
 * +250 levels and Max, its prestige, its proc message and its animation. Back returns to the shop as it was (same tool and filter).
 */
public final class EnchantUpgradeMenu extends Menu {

    private static final int[] AMOUNTS = {1, 5, 10, 25, 50, 100, 250};
    private static final int FIRST_AMOUNT = 10, MAX_SLOT = 22, PRESTIGE_SLOT = 20, PROC_SLOT = 24, ANIMATION_SLOT = 31;

    private final Enchant enchant;
    private final EnchantMenu shop;

    public EnchantUpgradeMenu(AbyssalGens plugin, Player viewer, Enchant enchant, EnchantMenu shop) {
        super(plugin, viewer, 4, Text.parse("<dark_aqua>" + enchant.name()));
        this.enchant = enchant;
        this.shop = shop;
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
        int affordable = room <= 0 ? 0 : e.maxAffordable(level, room, tokens, discount);

        set(4, shop.detailIcon(data, e));
        for (int i = 0; i < AMOUNTS.length; i++) {
            int wanted = AMOUNTS[i];
            set(FIRST_AMOUNT + i, amount(wanted, level, room, affordable, discount), ev -> buy(wanted));
        }

        List<String> max = new ArrayList<>();
        if (room <= 0) {
            max.add("<gold>✔ Max level");
        } else {
            max.add("<gray>As many levels as your Qi buys.");
            max.add("");
            if (affordable > 0) {
                max.add("<gray>Level: <white>" + Format.full(level) + " <dark_gray>→ <green>" + Format.full(level + affordable));
                max.add("<gray>Cost: <#4FC3F7>⛃ " + Format.compact(e.priceFor(level, affordable, discount)));
            }
            max.add("<gray>To max level: <white>⛃ " + Format.compact(e.priceFor(level, room, discount))
                    + " <dark_gray>(" + Format.full(room) + " levels)");
            max.add("");
            max.add(affordable > 0 ? "<yellow>Click <gray>to buy +" + Format.full(affordable)
                    : "<red>✘ You need ⛃ " + Format.compact(e.priceFor(level, 1, discount) - tokens) + " more");
        }
        set(MAX_SLOT, look(Items.icon(Material.NETHER_STAR, "<#FFD54F><bold>Max Upgrade", max), "shop_buy_max"),
                ev -> buy(Integer.MAX_VALUE));

        drawPrestige(data, level, tokens);
        drawProcToggle(data);
        drawAnimationToggle();

        set(27, Items.icon(Material.ARROW, "<white>Back to Enchants", List.of()), ev -> {
            click();
            shop.open();
        });
        set(35, EnchantMenu.qi(data));
    }

    /** One "+n levels" button: green when you can pay for all of it, grey when not. It always buys what you can afford. */
    private ItemStack amount(int wanted, int level, int room, int affordable, double discount) {
        int n = Math.min(wanted, room);
        String name = "+" + wanted + " Level" + (wanted == 1 ? "" : "s");
        List<String> lore = new ArrayList<>();
        if (room <= 0) {
            lore.add("<gold>✔ Max level");
            return look(Items.icon(Material.GRAY_STAINED_GLASS_PANE, "<gray><bold>" + name, lore), "shop_buy_off_" + wanted);
        }
        boolean can = affordable >= n;
        lore.add("<gray>Level: <white>" + Format.full(level) + " <dark_gray>→ <green>" + Format.full(level + n)
                + (n < wanted ? " <dark_gray>(max)" : ""));
        lore.add("<gray>Cost: " + (can ? "<#4FC3F7>" : "<red>") + "⛃ " + Format.compact(enchant.priceFor(level, n, discount)));
        lore.add("");
        if (can) {
            lore.add("<yellow>Click <gray>to buy");
        } else {
            lore.add("<red>✘ Not enough Qi");
            if (affordable > 0) lore.add("<yellow>Click <gray>to buy the +" + Format.full(affordable) + " you can afford");
        }
        ItemStack item = look(Items.icon(can ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE,
                (can ? "<green><bold>" : "<red><bold>") + name, lore), (can ? "shop_buy_" : "shop_buy_off_") + wanted);
        // the pack draws the number on the button; without it the stack size shows it, as far as a stack goes
        if (wanted <= 64 && !plugin.models().packOn()) item.setAmount(wanted);
        return item;
    }

    /** The pack's flat shop buttons (art/ui/enchant_icons.py); the vanilla item without the pack. */
    private ItemStack look(ItemStack item, String model) {
        // some base items (Nether Star) always shimmer: not on a flat picture
        if (plugin.models().packOn()) item.editMeta(meta -> meta.setEnchantmentGlintOverride(false));
        return plugin.models().apply(item, plugin.models().crateItem(model));
    }

    // ------------------------------------------------------------------ 19C: this enchant's proc message

    private void drawProcToggle(PlayerData data) {
        Enchant e = enchant;
        if (!e.kind().proc()) return;
        boolean muted = data.procMuted(e.id());
        List<String> lore = new ArrayList<>();
        lore.add("<gray>A chat line when this enchant");
        lore.add("<gray>triggers, with what it gave you.");
        if (!data.on(com.abyssalgens.data.Toggle.PROC_MESSAGES)) lore.add("<red>All proc messages are off (the bell in the shop).");
        lore.add("");
        lore.add("<yellow>Click <gray>to turn " + (muted ? "on" : "off"));
        set(PROC_SLOT, Items.icon(muted ? Material.GRAY_DYE : Material.BELL,
                "<white><bold>Proc Message: " + (muted ? "<red>Off" : "<green>On"), lore), ev -> {
            click();
            data.procMuted(e.id(), !muted);
            redraw();
        });
    }

    private void drawAnimationToggle() {
        Enchant e = enchant;
        if (!EnchantMenu.hasAnimation(plugin, e)) return;
        var prefs = plugin.fx().prefs(viewer.getUniqueId());
        boolean off = prefs.enchantOff.contains(e.id());
        List<String> lore = new ArrayList<>();
        lore.add("<gray>The effect this enchant plays");
        lore.add("<gray>when it triggers.");
        if (prefs.enchantsOff) lore.add("<red>All enchant animations are off (in the shop).");
        lore.add("");
        lore.add("<yellow>Click <gray>to turn " + (off ? "on" : "off"));
        set(ANIMATION_SLOT, Items.icon(off ? Material.GRAY_DYE : Material.FIREWORK_ROCKET,
                "<white><bold>Animation: " + (off ? "<red>Off" : "<green>On"), lore), ev -> {
            click();
            if (off) prefs.enchantOff.remove(e.id());
            else prefs.enchantOff.add(e.id());
            plugin.fx().prefsChanged(viewer.getUniqueId());
            redraw();
        });
    }

    // ------------------------------------------------------------------ Phase 12C: enchant prestige

    private void drawPrestige(PlayerData data, int level, double tokens) {
        Enchant e = enchant;
        if (!EnchantPrestige.eligible(e)) return;
        int p = data.enchantPrestige(e.id());
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Makes this enchant <#FFD54F>+25% <gray>stronger for");
        lore.add("<gray>good, up to <white>" + EnchantPrestige.MAX + " <gray>times.");
        lore.add("<red>It goes back to level 0.");
        lore.add("");
        lore.add("<gray>Prestige: " + EnchantPrestige.stars(p));
        String now = "+" + Format.full(Math.round(p * EnchantPrestige.PER_PRESTIGE * 100)) + "%";
        if (p >= EnchantPrestige.MAX) {
            lore.add("<gray>Bonus: <#FFD54F>" + now);
            lore.add("");
            lore.add("<gold>✔ Fully prestiged");
        } else {
            double cost = EnchantPrestige.cost(e, p);
            double all = EnchantPrestige.costToFull(e, p) + EnchantPrestige.fullLevelCost(e) * (EnchantPrestige.MAX - p);
            lore.add("<gray>Bonus: <white>" + now + " <dark_gray>→ <green>+"
                    + Format.full(Math.round((p + 1) * EnchantPrestige.PER_PRESTIGE * 100)) + "%");
            lore.add("<gray>Cost: " + (tokens >= cost ? "<#4FC3F7>" : "<red>") + "⛃ " + Format.compact(cost));
            lore.add("<gray>All " + EnchantPrestige.MAX + " stars: <white>⛃ " + Format.compact(all) + " <dark_gray>(with levelling back up)");
            lore.add("");
            if (level < e.max()) lore.add("<red>✘ Max the enchant first <dark_gray>(" + Format.full(level) + "/" + Format.full(e.max()) + ")");
            else lore.add(tokens >= cost ? "<yellow>Click <gray>to prestige" : "<red>✘ You need ⛃ " + Format.compact(cost - tokens) + " more");
        }
        set(PRESTIGE_SLOT, look(Items.icon(Material.BEACON, "<#FFD54F><bold>Prestige Enchant", lore), "shop_prestige"), ev -> prestige());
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
