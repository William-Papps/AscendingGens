package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.tool.ToolUpgrades;
import com.abyssalgens.tool.ToolUpgrades.Skin;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Pickaxe / Hoe / Rod Upgrades: every upgrade is its own tool in a grid ("Copper Pickaxe III"), bought
 * in order with Money. Each one raises the tool's multi. Buy Best buys as many as you can afford.
 * Click an owned tool to wear its look.
 */
public final class ToolUpgradeMenu extends Menu {

    private static final int[] MODE_SLOTS = {2, 4, 6};
    private static final int[] GRID = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43};
    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    private ToolMode mode;
    private int page = -1; // -1 = jump to the page with the next upgrade

    public ToolUpgradeMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 6, Text.parse("<gradient:#FFD54F:#5EE6B0><bold>" + mode.display() + " Upgrades"));
        this.mode = mode;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        ToolUpgrades up = plugin.toolUpgrades();
        int level = data.toolLevel(mode);
        int max = up.maxLevel(mode);
        int pages = Math.max(1, (max + GRID.length - 1) / GRID.length);
        if (page < 0) page = Math.min(pages - 1, Math.min(level, max - 1) / GRID.length);
        page = Math.max(0, Math.min(page, pages - 1));
        Skin worn = up.worn(data, mode);

        // ---- mode tabs (the open one is your current tool) ----
        ToolMode[] modes = ToolMode.values();
        for (int i = 0; i < modes.length; i++) {
            ToolMode m = modes[i];
            boolean open = m == mode;
            int l = data.toolLevel(m);
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            lore.add("<gray>Boosts: " + boostNames(m));
            lore.add("<gray>Multi: " + multiText(m, l));
            lore.add("<gray>Upgrades: <white>" + l + "<dark_gray>/" + up.maxLevel(m));
            lore.add(LINE);
            lore.add(open ? "<green>▶ Viewing" : "<yellow>➜ Click to view");
            set(MODE_SLOTS[i], plugin.tools().skinIcon(up.worn(data, m), (open ? "<aqua><bold>" : "<white>") + m.display() + " Upgrades",
                    lore, open), e -> {
                if (mode == m) return;
                click();
                new ToolUpgradeMenu(plugin, viewer, m).open(); // reopen so the title matches
            });
        }

        // ---- the grid: one item per upgrade ----
        for (int i = 0; i < GRID.length; i++) {
            int lvl = page * GRID.length + i + 1;
            if (lvl > max) break;
            set(GRID[i], upgradeIcon(data, lvl, level, worn), e -> gridClick(lvl));
        }

        // ---- bottom row ----
        set(45, Items.icon(Material.ARROW, "<white>Back to the Omnitool", List.of()), e -> {
            click();
            new EnchantMenu(plugin, viewer, mode).open();
        });
        if (page > 0) set(47, Items.icon(Material.SPECTRAL_ARROW, "<white>Previous Page <dark_gray>(" + page + "/" + pages + ")", List.of()),
                e -> { page--; click(); redraw(); });
        if (page < pages - 1) set(51, Items.icon(Material.SPECTRAL_ARROW, "<white>Next Page <dark_gray>(" + (page + 2) + "/" + pages + ")", List.of()),
                e -> { page++; click(); redraw(); });
        buyBest(data, level, max);
        ascendButton(data);
        set(53, Items.icon(Material.BOOK, "<aqua><bold>How it works", List.of(
                LINE,
                "<gray>Every tool here is an upgrade.",
                "<gray>Buy them in order with <#3DDC84>Spirit Stones<gray>.",
                "<gray>Each one raises your multi:",
                "",
                "<white>Pickaxe <gray>➜ <#4FC3F7>Qi multi",
                "<white>Hoe <gray>➜ <#3DDC84>Spirit Stones <gray>+ <#B388FF>Insight multi",
                "<white>Rod <gray>➜ <#C77DFF>Spirit Pearl multi",
                "",
                "<gray>Every upgrade has its own look.",
                "<gray>Click one you own to wear it",
                "<gray>on your Omnitool.",
                "<gray>The multis count everywhere (<white>/multi<gray>).",
                "",
                "<light_purple>Ascend<gray>: max every tool, then reset",
                "<gray>them all for <green>+25% <gray>tool buff each time.",
                "<gray>Every Ascend doubles upgrade prices.",
                LINE)));
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private ItemStack upgradeIcon(PlayerData data, int lvl, int level, Skin worn) {
        ToolUpgrades up = plugin.toolUpgrades();
        Skin skin = up.look(mode, lvl); // 41: every level shows its own model
        int tier = up.tierOn(mode, lvl);
        boolean owned = level >= lvl;
        boolean next = lvl == level + 1;
        String fullName = skin.name() + " " + ToolUpgrades.roman(tier);

        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>BUFF SKIN");
        lore.add("");
        lore.add("<gray>A <white>" + fullName + " <gray>that makes you");
        lore.add("<gray>gain more " + gainText() + "<gray>.");
        lore.add("");
        lore.add("<aqua><bold>Information");
        lore.add("<dark_gray>| <gray>Buff <dark_gray>» " + multiText(mode, lvl) + " <gray>Multiplier");
        lore.add("<dark_gray>| <gray>Price <dark_gray>» <#3DDC84>◆" + Format.compact(up.price(data, mode, lvl)) + " Spirit Stones");
        lore.add("");
        String name;
        if (owned) {
            name = skin.styled().replace(skin.name(), fullName) + " <green>✔";
            lore.add("<green><bold>OWNED");
            lore.add(skin.sameLook(worn) ? "<green>✔ Wearing this look" : "<yellow>➜ Click to wear this look");
        } else if (next) {
            boolean afford = data.has(Currency.MONEY, up.price(data, mode, lvl));
            name = skin.styled().replace(skin.name(), fullName);
            lore.add("<yellow><bold>NEXT UPGRADE");
            lore.add(afford ? "<yellow>➜ Click to BUY" : "<red>Need more Spirit Stones");
        } else {
            name = "<gray><bold>" + fullName;
            lore.add("<red><bold>LOCKED");
            lore.add("<red>Buy the " + mode.display().toLowerCase() + " before this one first");
        }
        ItemStack icon = plugin.tools().skinIcon(skin, name, lore, next);
        icon.setAmount(tier);
        return icon;
    }

    private void gridClick(int lvl) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        ToolUpgrades up = plugin.toolUpgrades();
        int level = data.toolLevel(mode);
        if (lvl <= level) {
            Skin look = up.look(mode, lvl);
            if (look.sameLook(up.worn(data, mode))) return;
            int index = look.index();
            data.toolSkin(mode, index == up.skinIndex(mode, level) ? -1 : index);
            // 41: wear this exact level (0 = the tool's newest level, which also follows new upgrades)
            data.toolStage(mode, look.stage() == up.topStage(data, mode, index) ? 0 : look.stage());
            click();
            plugin.tools().refresh(viewer);
            redraw();
        } else if (lvl == level + 1) {
            buy(1);
        } else {
            deny();
            Text.send(plugin, viewer, "<red>Buy the " + mode.display().toLowerCase() + " before this one first.");
        }
    }

    private void buyBest(PlayerData data, int level, int max) {
        ToolUpgrades up = plugin.toolUpgrades();
        if (level >= max) {
            set(49, Items.icon(Material.NETHER_STAR, "<gold><bold>Fully upgraded!", List.of(
                    "<gray>Multi: " + multiText(mode, level)), true));
            return;
        }
        int can = up.affordable(data, mode);
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>" + mode.display().toUpperCase() + " UPGRADES");
        lore.add("");
        lore.add("<gray>Buys the next " + mode.display().toLowerCase() + "s one by one");
        lore.add("<gray>with your Spirit Stones, and stops when you");
        lore.add("<gray>can't afford the next one.");
        lore.add("");
        lore.add("<dark_gray>• <gray>Balance <dark_gray>» <#3DDC84>◆" + Format.compact(data.get(Currency.MONEY)) + " Spirit Stones");
        lore.add("<dark_gray>• <gray>Can buy <dark_gray>» <white>" + can + " " + mode.display().toLowerCase() + (can == 1 ? "" : "s"));
        lore.add("<dark_gray>• <gray>Next costs <dark_gray>» <#3DDC84>◆" + Format.compact(up.price(data, mode, level + 1)));
        lore.add("");
        lore.add(can > 0 ? "<yellow>▶ Click to <bold>BUY BEST" : "<red>▶ <bold>NEED MORE MONEY");
        set(49, Items.icon(can > 0 ? Material.NETHER_STAR : Material.FIREWORK_STAR, "<yellow><bold>BUY BEST", lore, can > 0),
                e -> buy(Integer.MAX_VALUE));
    }

    private void buy(int count) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        ToolUpgrades up = plugin.toolUpgrades();
        int before = data.toolLevel(mode);
        int bought = up.buy(data, mode, count);
        if (bought == 0) {
            deny();
            Text.send(plugin, viewer, "<red>You need <#3DDC84>◆<cost></#3DDC84> for the next " + mode.display().toLowerCase() + ".",
                    Text.ph("cost", Format.compact(up.price(data, mode, before + 1))));
            return;
        }
        int now = data.toolLevel(mode);
        boolean newTool = before == 0 || up.skinIndex(mode, now) != up.skinIndex(mode, before);
        viewer.playSound(viewer.getLocation(), newTool ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.BLOCK_ANVIL_USE,
                0.7f, newTool ? 1.1f : 1.5f);
        Skin got = up.skins(mode).get(up.skinIndex(mode, now));
        Text.send(plugin, viewer, "<gray>Bought <white><n></white> upgrade<s>: now " + got.styled() + " <white>"
                        + ToolUpgrades.roman(up.tierOn(mode, now)) + " <dark_gray>(" + multiText(mode, now) + "<dark_gray>)",
                Text.ph("n", bought), Text.ph("s", bought == 1 ? "" : "s"));
        plugin.tools().refresh(viewer);
        page = -1;
        redraw();
    }

    private String gainText() {
        return switch (mode) {
            case PICKAXE -> "<#4FC3F7>Qi <gray>from mining";
            case HOE -> "<#3DDC84>Spirit Stones <gray>and <#B388FF>Insight <gray>from farming";
            case ROD -> "<#C77DFF>Spirit Pearls <gray>from fishing";
        };
    }

    private String boostNames(ToolMode m) {
        StringBuilder sb = new StringBuilder();
        for (Reward r : plugin.toolUpgrades().boosts(m)) {
            if (!sb.isEmpty()) sb.append("<gray> + ");
            sb.append(r.tag()).append(r.displayName());
        }
        return sb.toString();
    }

    /** The multi at this level, with your Ascend bonus on top (27B). */
    private String multiText(ToolMode m, int level) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        double asc = data == null ? 1 : plugin.toolUpgrades().ascendMulti(data);
        StringBuilder sb = new StringBuilder();
        for (Reward r : plugin.toolUpgrades().boosts(m)) {
            if (!sb.isEmpty()) sb.append(" ");
            sb.append(r.tag()).append(r.symbol()).append(" x").append(Format.compact(plugin.toolUpgrades().multi(m, level, r) * asc));
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ 27B: Ascend

    private boolean confirmAscend;

    private void ascendButton(PlayerData data) {
        ToolUpgrades up = plugin.toolUpgrades();
        int asc = data.toolAscends();
        boolean ready = up.canAscend(data);
        long bonusNow = Math.round(up.ascendBonus() * 100 * asc);
        long bonusNext = Math.round(up.ascendBonus() * 100 * (asc + 1));
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>TOOL ASCEND");
        lore.add("");
        lore.add("<gray>Resets <white>every<gray> tool (pickaxe, hoe, rod)");
        lore.add("<gray>back to the start. In return every");
        lore.add("<gray>tool buff is <green>+" + Math.round(up.ascendBonus() * 100) + "% <gray>stronger, for good.");
        lore.add("<gray>Each Ascend makes upgrades cost <red>x" + Format.compact(up.ascendCostMulti()) + "<gray> more.");
        lore.add("");
        lore.add("<aqua><bold>Information");
        lore.add("<dark_gray>| <gray>Ascends <dark_gray>» <white>" + asc);
        lore.add("<dark_gray>| <gray>Tool buff <dark_gray>» <green>+" + bonusNow + "% <dark_gray>➜ <green>+" + bonusNext + "%");
        lore.add("<dark_gray>| <gray>Max all tools now <dark_gray>» <#3DDC84>◆" + Format.compact(up.maxAllCost(asc)));
        lore.add("<dark_gray>| <gray>After Ascend <dark_gray>» <#3DDC84>◆" + Format.compact(up.maxAllCost(asc + 1)));
        if (!ready) lore.add("<dark_gray>| <gray>Left to max <dark_gray>» <#3DDC84>◆" + Format.compact(up.remainingCost(data)));
        lore.add("");
        lore.add("<gray>Your tools:");
        for (ToolMode m : ToolMode.values()) {
            int l = data.toolLevel(m), max = up.maxLevel(m);
            lore.add((l >= max ? "<green>✔ " : "<red>✘ ") + "<white>" + m.display() + " <dark_gray>(" + l + "/" + max + ")");
        }
        lore.add("");
        if (!ready) lore.add("<red>▶ Max every tool to Ascend");
        else if (confirmAscend) lore.add("<red><bold>▶ CLICK AGAIN TO CONFIRM");
        else lore.add("<yellow>▶ Click to <bold>ASCEND");
        set(52, Items.icon(ready ? Material.END_CRYSTAL : Material.ENDER_EYE,
                "<gradient:#FF4FD8:#7C4DFF><bold>ASCEND</bold></gradient> <dark_gray>(" + asc + ")", lore, ready), e -> ascendClick());
    }

    private void ascendClick() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        ToolUpgrades up = plugin.toolUpgrades();
        if (!up.canAscend(data)) {
            deny();
            Text.send(plugin, viewer, "<red>Max out every tool (pickaxe, hoe and rod) to Ascend.");
            return;
        }
        if (!confirmAscend) {
            confirmAscend = true;
            click();
            redraw();
            return;
        }
        confirmAscend = false;
        if (!up.ascend(data)) { deny(); redraw(); return; }
        int asc = data.toolAscends();
        viewer.playSound(viewer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 0.8f);
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 0.4f, 1.4f);
        Text.send(plugin, viewer, "<gradient:#FF4FD8:#7C4DFF><bold>ASCENDED!</bold></gradient> <gray>Ascend <white><n></white>: tool buffs are now <green>+<b>%</green><gray>. Maxing again costs <#3DDC84>◆<cost></#3DDC84>.",
                Text.ph("n", asc), Text.ph("b", Math.round(up.ascendBonus() * 100 * asc)),
                Text.ph("cost", Format.compact(up.maxAllCost(asc))));
        plugin.tools().refresh(viewer);
        page = -1;
        redraw();
    }
}
