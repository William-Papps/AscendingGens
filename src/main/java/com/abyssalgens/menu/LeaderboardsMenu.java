package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.leaderboard.Leaderboards;
import com.abyssalgens.leaderboard.Leaderboards.Board;
import com.abyssalgens.leaderboard.Leaderboards.Entry;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** /leaderboards: every board's top 10 and your place, at a glance. Click one for its own page. */
public final class LeaderboardsMenu extends Menu {

    private static final int[] SLOTS = {11, 13, 15, 20, 22, 24, 29, 31, 33};

    public LeaderboardsMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 5, Text.parse("<gradient:#FFD54F:#00E5FF><bold>Leaderboards"));
    }

    @Override
    protected void draw() {
        Leaderboards lb = plugin.leaderboards();
        Board[] boards = Board.values();
        for (int i = 0; i < boards.length && i < SLOTS.length; i++) {
            Board board = boards[i];
            List<Entry> list = lb.ranking(board);
            List<String> lore = new ArrayList<>();
            for (int n = 0; n < 10; n++) {
                if (n < list.size()) {
                    Entry e = list.get(n);
                    String color = n == 0 ? "<#FFD700>" : n == 1 ? "<#E0E0E0>" : n == 2 ? "<#FF8A65>" : "<gray>";
                    boolean you = e.id().equals(viewer.getUniqueId());
                    lore.add(color + "#" + (n + 1) + " " + (you ? "<#00E5FF><bold>" : "<white>") + e.name() + "<reset> <dark_gray>- " + board.format(e.value()));
                } else {
                    lore.add("<dark_gray>#" + (n + 1) + " ---");
                }
            }
            lore.add("");
            int pos = lb.position(board, viewer.getUniqueId());
            lore.add(pos > 0 ? "<gray>You: <white><bold>#" + Format.full(pos) + "</bold> <dark_gray>- " + board.format(lb.value(board, viewer.getUniqueId()))
                    : "<gray>You: <dark_gray>not ranked yet");
            lore.add("<dark_gray>/" + board.commands.get(0) + " <dark_gray>for chat");
            lore.add("<yellow>➜ Click for the full page");
            set(SLOTS[i], Items.icon(board.icon, "<" + board.color + "><bold>" + board.title + " Top", lore, pos > 0 && pos <= 10), e -> {
                click();
                new LeaderboardMenu(plugin, viewer, board).open();
            });
        }
        set(4, Items.icon(Material.GOLDEN_HELMET, "<gradient:#FFD54F:#00E5FF><bold>Leaderboards", List.of(
                "<gray>The top 10 of every board,",
                "<gray>and where you are on each.",
                "",
                "<dark_gray>Offline players count too",
                "<dark_gray>(updated every few minutes)."), true));
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }
}
