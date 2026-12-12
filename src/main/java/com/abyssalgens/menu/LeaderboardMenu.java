package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.leaderboard.Leaderboards;
import com.abyssalgens.leaderboard.Leaderboards.Board;
import com.abyssalgens.leaderboard.Leaderboards.Entry;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

/** One leaderboard: the top 10 as player heads on a podium, plus your own place. */
public final class LeaderboardMenu extends Menu {

    private static final int[] SLOTS = {13, 21, 23, 29, 30, 31, 32, 33, 39, 41};
    private static final String[] MEDALS = {"<gradient:#FFD700:#FFF59D><bold>#1", "<gradient:#E0E0E0:#9E9E9E><bold>#2",
            "<gradient:#FF8A65:#BF360C><bold>#3"};

    private final Board board;

    public LeaderboardMenu(AbyssalGens plugin, Player viewer, Board board) {
        super(plugin, viewer, 6, Text.parse("<" + board.color + "><bold>" + board.title + " Top"));
        this.board = board;
    }

    @Override
    protected void draw() {
        Leaderboards lb = plugin.leaderboards();
        List<Entry> list = lb.ranking(board);
        for (int i = 0; i < SLOTS.length && i < list.size(); i++) {
            Entry e = list.get(i);
            String place = i < 3 ? MEDALS[i] : "<white><bold>#" + (i + 1);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + board.title + ": " + board.format(e.value()));
            if (i > 0) lore.add("<dark_gray>Behind #" + i + " by " + board.format(list.get(i - 1).value() - e.value()));
            if (Bukkit.getPlayer(e.id()) != null) lore.add("<green>● Online");
            ItemStack head = Items.icon(Material.PLAYER_HEAD, place + " <reset><#5EE6B0>" + e.name(), lore, i < 3);
            head.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(Bukkit.getOfflinePlayer(e.id())));
            set(SLOTS[i], head);
        }

        int pos = lb.position(board, viewer.getUniqueId());
        double mine = lb.value(board, viewer.getUniqueId());
        List<String> you = new ArrayList<>();
        if (pos > 0) {
            you.add("<gray>Your position: <white><bold>#" + Format.full(pos) + "</bold> <dark_gray>of " + Format.full(list.size()));
            you.add("<gray>" + board.title + ": " + board.format(mine));
            if (pos > 1) you.add("<gray>To pass #" + (pos - 1) + ": " + board.format(Math.max(0, list.get(pos - 2).value() - mine)));
            if (pos > 10) you.add("<gray>To reach the top 10: " + board.format(Math.max(0, list.get(9).value() - mine)));
        } else {
            you.add("<gray>You're not on this board yet.");
        }
        ItemStack head = Items.icon(Material.PLAYER_HEAD, "<#5EE6B0><bold>You", you, pos > 0 && pos <= 10);
        head.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(viewer));
        set(49, head);

        set(4, Items.icon(board.icon, "<" + board.color + "><bold>" + board.title + " Top", List.of(
                "<gray>" + Format.full(list.size()) + " players on this board",
                "<dark_gray>/" + board.commands.get(0) + " shows it in chat"), true));
        set(45, Items.icon(Material.ARROW, "<white>Back", List.of("<gray>All leaderboards")), e -> {
            click();
            new LeaderboardsMenu(plugin, viewer).open();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }
}
