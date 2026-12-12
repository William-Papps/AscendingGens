package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.armor.Armor;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Every armor set, 28 per page: done / current / locked, and what maxing it gives. */
public final class ArmorSetsMenu extends Menu {

    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};

    private int page = -1;

    public ArmorSetsMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 6, Text.parse("<gradient:#FF5C8A:#B388FF><bold>Armor Sets"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Armor armor = plugin.armor();
        List<Armor.ArmorSet> sets = armor.sets();
        Armor.ArmorSet current = armor.current(data);
        boolean allMaxed = armor.maxed(data);
        int pages = (sets.size() + SLOTS.length - 1) / SLOTS.length;
        if (page < 0) page = current.index() / SLOTS.length; // open on the page with your set
        page = Math.max(0, Math.min(pages - 1, page));

        int perSet = 4 * armor.levelsPerPiece();
        for (int i = 0; i < SLOTS.length; i++) {
            int index = page * SLOTS.length + i;
            if (index >= sets.size()) break;
            Armor.ArmorSet s = sets.get(index);
            boolean done = index < current.index() || (index == current.index() && allMaxed);
            boolean now = index == current.index() && !allMaxed;
            List<String> lore = new ArrayList<>();
            lore.add("<dark_gray>Set " + (index + 1) + "/" + sets.size() + " Â· " + pretty(s.material()));
            lore.add("");
            if (done) lore.add("<green>âœ” Completed");
            else if (now) {
                int got = armor.levels(data) - index * perSet;
                lore.add("<yellow>â–¶ Your current set <dark_gray>(" + got + "/" + perSet + " levels)");
            } else lore.add("<red>ðŸ”’ Locked <dark_gray>(max the set before it)");
            lore.add("");
            lore.add("<gray>Maxing this set gives:");
            for (Reward r : Armor.REWARDS) {
                lore.add(" " + r.tag() + r.symbol() + " <gray>" + r.displayName() + " <white>x" + Format.compact(armor.multiAfterSet(r, index)));
            }
            double setCost = 0;
            for (int l = index * perSet; l < (index + 1) * perSet; l++) setCost += armor.cost(l);
            lore.add("");
            lore.add("<gray>Whole set costs: <#FF5C8A>â– " + Format.compact(setCost));
            ItemStack item = armor.piece(s, Armor.Piece.HELMET);
            item.editMeta(meta -> {
                meta.displayName(Text.item((done ? "<green>âœ” " : now ? "<yellow>â–¶ " : "<dark_gray>") + s.styled()));
                List<net.kyori.adventure.text.Component> lines = new ArrayList<>();
                for (String l : lore) lines.add(Text.item(l));
                meta.lore(lines);
                if (now) meta.setEnchantmentGlintOverride(true);
            });
            set(SLOTS[i], item);
        }

        if (page > 0) set(45, Items.icon(Material.ARROW, "<yellow>â—€ Previous page", List.of("<gray>Page " + page + "/" + pages)), e -> {
            click();
            page--;
            redraw();
        });
        if (page < pages - 1) set(53, Items.icon(Material.ARROW, "<yellow>Next page â–¶", List.of("<gray>Page " + (page + 2) + "/" + pages)), e -> {
            click();
            page++;
            redraw();
        });
        set(49, Items.icon(Material.BARRIER, "<red><bold>Back", List.of("<gray>Back to your armor.", "<dark_gray>Page " + (page + 1) + "/" + pages)), e -> {
            click();
            new ArmorMenu(plugin, viewer).open();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private static String pretty(String material) {
        String m = material.toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(m.charAt(0)) + m.substring(1);
    }
}
