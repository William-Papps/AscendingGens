package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.cosmetic.Cosmetic;
import com.abyssalgens.cosmetic.Cosmetics;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.store.Store;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 18A-18F: the Christmas Case (right-click the chest at the case warp, or right-click it in /warps to
 * preview). The 10 sets spread out in a 3-4-3 diamond, every one the same chance. While the menu is open the
 * set names, their previews, the title and the border lights are animated, so hovering a set shows it moving.
 */
public final class CaseMenu extends Menu {

    static final String TITLE = "<gradient:#FF1744:#FFFFFF:#00E676><bold>❄ Christmas Case ❄";
    static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";
    /** Where the 10 sets go in /cosmetics (menus with 4+ rows). */
    static final int[] SET_SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};

    /** 18F: the case's own layout, spread out: sets 3 on top, 4 in the middle, 3 below; 18H: the 3 tool skins under them. */
    private static final int[] CASE_SLOTS = {11, 13, 15, 19, 21, 23, 25, 29, 31, 33, 38, 40, 42};
    private static final List<String> XMAS = List.of("#FF1744", "#FFFFFF", "#00E676");

    private final List<Cosmetic> sets = new ArrayList<>();
    private BukkitTask animation;
    private int frame;

    public CaseMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 6, Text.parse(TITLE));
        sets.addAll(plugin.cosmetics().all());
        // sets first (Commons on top), then the skins on their own row
        sets.sort(java.util.Comparator.<Cosmetic>comparingInt(c -> c.isSkin() ? 1 : 0).thenComparingInt(c -> c.rarity().ordinal()));
    }

    static String pct(double pct) {
        if (pct >= 10) return Format.full(Math.round(pct)) + "%";
        if (pct >= 1) return Format.full(Math.round(pct * 10) / 10.0) + "%";
        return Format.full(Math.round(pct * 100) / 100.0) + "%";
    }

    /** The lore of one set (preview and the spin). */
    static List<String> lore(AbyssalGens plugin, Player viewer, PlayerData data, Cosmetic c, boolean chance) {
        return lore(plugin, viewer, data, c, chance, 0);
    }

    static List<String> lore(AbyssalGens plugin, Player viewer, PlayerData data, Cosmetic c, boolean chance, int frame) {
        Cosmetics cosmetics = plugin.cosmetics();
        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        lore.addAll(c.preview(viewer.getName(), data == null ? "0" : Format.compact(data.prestige()), frame));
        lore.add("");
        if (chance) lore.add("<gray>Chance: <white>" + pct(cosmetics.chance(c)));
        int copies = data == null ? 0 : data.cosmeticCount(c.id());
        String what = c.isSkin() ? "skin" : "set";
        lore.add(copies > 1 ? "<#3DDC84>✔ You have <white>x" + copies : cosmetics.owns(data, c) ? "<#3DDC84>✔ You have this " + what : "<dark_gray>✘ You don't have this yet");
        if (chance) {
            lore.add("");
            lore.addAll(cosmetics.winnerLore(c));
        }
        lore.add(LINE);
        return lore;
    }

    @Override
    public void open() {
        super.open();
        if (animation != null) animation.cancel();
        animation = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!viewer.isOnline() || viewer.getOpenInventory().getTopInventory().getHolder() != this) {
                animation.cancel();
                return;
            }
            frame++;
            animate();
        }, 2L, 2L);
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Cosmetics cosmetics = plugin.cosmetics();
        boolean released = cosmetics.released();
        boolean admin = plugin.store().isAdmin(viewer);

        animate();

        List<String> openLore = new ArrayList<>();
        openLore.add("<gray>Cost: <#FFD54F>⛃ " + Format.full(cosmetics.price()) + " Celestial Jade");
        openLore.add("");
        String why = cosmetics.cantOpen(viewer, data);
        if (!released && admin) openLore.add("<#FF5252>Locked for players. <gray>(you're admin)");
        openLore.add(why == null ? "<yellow>➜ Click to open one!" : "<red>" + why);
        set(49, Items.icon(released || admin ? Material.LIME_CANDLE : Material.BARRIER,
                "<gradient:#FF1744:#00E676><bold>Open a Case", openLore, why == null), e -> {
            String reason = cosmetics.cantOpen(viewer, data);
            if (reason != null) {
                deny();
                Text.send(plugin, viewer, "<red>" + reason);
                return;
            }
            Cosmetic prize = cosmetics.buyAndRoll(viewer, data);
            if (prize == null) {
                deny();
                return;
            }
            new CaseSpinMenu(plugin, viewer, prize).open();
        });
        set(45, Items.icon(Material.ENDER_PEARL, "<#5EE6B0><bold>Go to the Case", List.of(
                "<gray>Warp to the Christmas Case room.", "", "<yellow>➜ Click to warp")), e -> {
            click();
            viewer.closeInventory();
            plugin.warps().warp(viewer, "case");
        });
        set(53, Items.icon(Material.ARMOR_STAND, "<#5EE6B0><bold>Your Cosmetics", List.of(
                "<gray>Wear or sell your skins.", "", "<yellow>➜ Click to open /cosmetics")), e -> {
            click();
            new CosmeticsMenu(plugin, viewer).open();
        });
        fill(Material.WHITE_STAINED_GLASS_PANE);
    }

    /** Draws the moving parts: twinkling border, the title and the 10 sets at the current frame. */
    private void animate() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Cosmetics cosmetics = plugin.cosmetics();

        // border lights: red / green / gold chase round the edge
        Material[] lights = {Material.RED_STAINED_GLASS_PANE, Material.LIME_STAINED_GLASS_PANE, Material.YELLOW_STAINED_GLASS_PANE};
        int shift = frame / 3;
        for (int s = 0; s < 54; s++) {
            int row = s / 9, col = s % 9;
            if (s == 4 || s == 45 || s == 49 || s == 53) continue;
            if (row == 0 || row == 5 || col == 0 || col == 8) {
                set(s, Items.filler(lights[Math.floorMod(row + col + shift, lights.length)]));
            }
        }

        set(4, Items.icon(Material.CHEST, Store.gradient(XMAS, frame, "<bold>❄ Christmas Case ❄</bold>"), List.of(
                LINE,
                "<gray>Win one of <white>" + sets.size() + " Christmas",
                "<white>Omnitool skins<gray>.",
                "",
                "<gray>Every prize: <white>" + pct(100.0 / Math.max(1, sets.size())) + " <gray>chance",
                "<gray>Price: <#FFD54F>⛃ " + Format.full(cosmetics.price()) + " Celestial Jade",
                "<gray>Your Celestial Jade: <#FFD54F>⛃ " + Format.full(data.get(Currency.CREDITS)),
                "<gray>Already have it? You get <white>another copy",
                "<gray>to sell on the <#FFD54F>/ah<gray>.",
                "",
                "<#FFD54F>🏆 <gray>The first <white>" + Cosmetics.WINNER_SPOTS + " <gray>to win each skin",
                "<gray>are its <#FFD54F>Winners<gray> forever!",
                "",
                cosmetics.released() ? "<#3DDC84>Open now!" : "<red><bold>🔒 LOCKED</bold> <gray>- preview only, coming soon!",
                LINE), true));

        for (int i = 0; i < sets.size() && i < CASE_SLOTS.length; i++) {
            Cosmetic c = sets.get(i);
            set(CASE_SLOTS[i], cosmetics.icon(c, c.styled(frame), lore(plugin, viewer, data, c, true, frame),
                    c.rarity() == Cosmetic.Rarity.LEGENDARY));
        }
    }
}
