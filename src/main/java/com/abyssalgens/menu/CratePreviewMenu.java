package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.crate.Crates;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 17B: every prize in a crate with its chance (right-click a crate in /crates).
 * Admins and up (Store.isAdmin) can click a prize to take it for free.
 */
public final class CratePreviewMenu extends Menu {

    private static final int[] SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43};

    private final Crates.Key key;

    public CratePreviewMenu(AbyssalGens plugin, Player viewer, Crates.Key key) {
        super(plugin, viewer, 6, Text.parse(key.styled()));
        this.key = key;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Crates crates = plugin.crates();
        boolean admin = plugin.store().isAdmin(viewer);

        List<String> head = new ArrayList<>(key.about());
        head.add("");
        head.add("<gray>Your keys: <white>" + Format.full(data.keys(key.id())));
        head.add("<gray>Prizes: <white>" + key.prizes().size() + " <dark_gray>(best chance first)");
        if (admin) {
            head.add("");
            head.add("<#FF5252>Admin: <gray>click any prize to take it.");
        }
        set(4, plugin.models().apply(Items.icon(key.icon(), key.styled(), head), plugin.models().crateKey(key.id())));

        // most likely first, so the rare ones end the list
        List<Crates.Prize> prizes = new ArrayList<>(key.prizes());
        prizes.sort(java.util.Comparator.comparingDouble(Crates.Prize::weight).reversed());
        for (int i = 0; i < prizes.size() && i < SLOTS.length; i++) {
            Crates.Prize p = prizes.get(i);
            double pct = p.weight() / key.totalWeight() * 100;
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Chance: <white>" + pct(pct));
            if (p.type() == Crates.Type.ABILITY || p.type() == Crates.Type.STORE_RANK) {
                lore.add("<gray>Already have it? You get <white>" + crates.duplicateRankTickets() + " Perk Tickets<gray>.");
            }
            if (admin) {
                lore.add("");
                lore.add("<#FF5252>Admin: <gray>click to take it");
            }
            set(SLOTS[i], plugin.models().apply(Items.icon(crates.icon(p), crates.describe(p), lore), crates.model(plugin, p)), e -> {
                if (!plugin.store().isAdmin(viewer)) return;
                String got = crates.givePrize(viewer, data, p);
                click();
                Text.send(plugin, viewer, "<#FF5252>[Admin] <gray>Took from " + key.styled() + "<gray>: " + got);
                plugin.tools().refresh(viewer);
                redraw();
            });
        }

        set(45, plugin.models().apply(Items.icon(Material.ARROW, "<white>Back to Crates", List.of()), plugin.models().crateItem("menu_prev")), e -> {
            click();
            new CrateMenu(plugin, viewer).open();
        });
        fill(Material.PURPLE_STAINED_GLASS_PANE);
    }

    private static String pct(double pct) {
        if (pct >= 10) return Format.full(Math.round(pct)) + "%";
        if (pct >= 1) return Format.full(Math.round(pct * 10) / 10.0) + "%";
        return Format.full(Math.round(pct * 100) / 100.0) + "%";
    }
}
