package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import com.abyssalgens.vault.PlayerVaults;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** 23A: /pv with no number: your 10 vault slots, the ones your rank unlocks and what the others need. */
public final class VaultMenu extends Menu {

    private static final String LINE = "<dark_gray><strikethrough>                         </strikethrough>";
    private static final int[] SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};

    public VaultMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 4, Text.parse("<gradient:#5EE6B0:#7C4DFF><bold>Player Vaults"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        PlayerVaults vaults = plugin.vaults();
        int allowed = vaults.allowed(viewer, data);
        int[] used = vaults.used(viewer.getUniqueId());

        List<String> info = new ArrayList<>(List.of(LINE,
                "<gray>Private storage, 54 slots each.",
                "<gray>Better ranks open more vaults:",
                " <gray>No rank: <white>" + plugin.getConfig().getInt("vaults.default", 1)));
        for (var r : plugin.store().ranks()) info.add(" " + r.styled() + "<gray>: <white>" + vaults.vaultsFor(r.id()));
        info.add("");
        info.add("<gray>You have: <white>" + allowed + " <gray>vault" + (allowed == 1 ? "" : "s"));
        info.add("<dark_gray>Quick open: /pv <number>");
        info.add(LINE);
        set(4, Items.icon(Material.ENDER_CHEST, "<#5EE6B0><bold>Your Vaults", info, false));

        for (int i = 0; i < SLOTS.length; i++) {
            int n = i + 1;
            boolean open = n <= allowed;
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            lore.add("<gray>Used: <white>" + used[i] + "<dark_gray>/" + PlayerVaults.SIZE);
            if (open) {
                lore.add(LINE);
                lore.add("<yellow>➜ Click to open");
            } else {
                String need = null;
                for (var r : plugin.store().ranks()) if (vaults.vaultsFor(r.id()) >= n) { need = r.styled(); break; }
                lore.add("<red>Locked: " + (need == null ? "<gray>not available" : "<gray>needs " + need + " <gray>rank"));
                if (used[i] > 0) lore.add("<gray>Your items are kept safe in here.");
                lore.add("<dark_gray>Ranks: /store");
            }
            set(SLOTS[i], Items.icon(open ? (used[i] > 0 ? Material.CHEST : Material.ENDER_CHEST) : Material.GRAY_STAINED_GLASS_PANE,
                    (open ? "<#5EE6B0><bold>" : "<dark_gray><bold>") + "Vault #" + n, lore, false), ev -> {
                if (!open) {
                    deny();
                    return;
                }
                click();
                vaults.open(viewer, viewer.getUniqueId(), viewer.getName(), n);
            });
        }
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }
}
