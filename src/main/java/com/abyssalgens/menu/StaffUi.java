package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.UUID;

/** Phase 33A: shared bits for the Staff Suite menus (red Abyssal staff style). */
final class StaffUi {

    /** The player a staff member is looking at. */
    record Target(UUID id, String name) {
        Player online() { return Bukkit.getPlayer(id); }
    }

    static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";
    static final String TITLE = "<gradient:#FF1744:#FF8A80><bold>";
    static final Material FRAME = Material.RED_STAINED_GLASS_PANE;
    static final Material FRAME_DARK = Material.BLACK_STAINED_GLASS_PANE;

    private StaffUi() { }

    static net.kyori.adventure.text.Component title(String text) {
        return Text.parse("<#FF5252><bold>STAFF</bold> <dark_gray>» " + TITLE + text);
    }

    static ItemStack head(UUID id, String name, List<String> lore) {
        ItemStack head = Items.icon(Material.PLAYER_HEAD, name, lore, false);
        if (head.getItemMeta() instanceof SkullMeta sm) {
            OfflinePlayer op = Bukkit.getOfflinePlayer(id);
            sm.setOwningPlayer(op);
            head.setItemMeta(sm);
        }
        return head;
    }

    static ItemStack back(String to) {
        return Items.icon(Material.ARROW, "<gray>« Back", List.of("<dark_gray>to " + to));
    }

    static ItemStack page(boolean next, int page, int pages) {
        return Items.icon(Material.SPECTRAL_ARROW, next ? "<white>Next page »" : "<white>« Previous page",
                List.of("<dark_gray>Page " + (page + 1) + "/" + Math.max(1, pages)));
    }

    /** A Bukkit name lookup that never hits the network. */
    static OfflinePlayer find(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        return cached != null && (cached.hasPlayedBefore() || cached.isOnline()) ? cached : null;
    }

    static boolean can(AbyssalGens plugin, Player p, String tool) {
        return plugin.staffTools() != null && plugin.staffTools().can(p, tool);
    }

    static void noPerm(AbyssalGens plugin, Player p, String tool) {
        Text.send(plugin, p, "<red>You can't use that. <gray>Needs the " + plugin.staffTools().needs(tool) + " permission.");
    }
}
