package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.leaderboard.Leaderboards;
import com.abyssalgens.leaderboard.Leaderboards.Board;
import com.abyssalgens.leaderboard.Leaderboards.Entry;
import com.abyssalgens.menu.LeaderboardMenu;
import com.abyssalgens.menu.LeaderboardsMenu;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * /moneytop, /tokentop, /pearltop ... show that board's top 10 (and your place) in chat.
 * /leaderboards [board] opens the GUI.
 */
public final class LeaderboardCommand implements TabExecutor {

    private static final String[] MEDALS = {"<gradient:#FFD700:#FFF59D><bold>#1", "<gradient:#E0E0E0:#9E9E9E><bold>#2",
            "<gradient:#FF8A65:#BF360C><bold>#3"};

    private final AbyssalGens plugin;

    public LeaderboardCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        String name = command.getName();
        if (name.equals("leaderboards")) {
            Board board = args.length > 0 ? Board.parse(args[0]) : null;
            if (sender instanceof Player player) {
                if (board != null) new LeaderboardMenu(plugin, player, board).open();
                else new LeaderboardsMenu(plugin, player).open();
            } else {
                chat(sender, board != null ? board : Board.MONEY);
            }
            return true;
        }
        Board board = Board.parse(name);
        if (board == null) board = Board.parse(label);
        if (board == null) board = Board.MONEY;
        chat(sender, board);
        return true;
    }

    private void chat(CommandSender sender, Board board) {
        Leaderboards lb = plugin.leaderboards();
        List<Entry> list = lb.ranking(board);
        sender.sendMessage(Text.parse(""));
        sender.sendMessage(Text.parse("<dark_gray><st>          </st> <" + board.color + "><bold>" + board.title.toUpperCase()
                + " TOP</bold> <dark_gray><st>          </st>"));
        if (list.isEmpty()) sender.sendMessage(Text.parse("<gray>  Nobody is on this board yet."));
        for (int i = 0; i < Math.min(10, list.size()); i++) {
            Entry e = list.get(i);
            String place = i < 3 ? MEDALS[i] : "<white>#" + (i + 1);
            boolean you = sender instanceof Player p && p.getUniqueId().equals(e.id());
            sender.sendMessage(Text.parse("  " + place + " <reset>" + (you ? "<#00E5FF><bold>" : "<white>") + "<name><reset> <dark_gray>- "
                    + board.format(e.value()), Text.ph("name", e.name())));
        }
        if (sender instanceof Player player) {
            int pos = lb.position(board, player.getUniqueId());
            String yours = pos > 0
                    ? "<gray>Your position: <white><bold>#" + Format.full(pos) + "</bold> <dark_gray>of " + Format.full(list.size())
                    + " <dark_gray>- " + board.format(lb.value(board, player.getUniqueId()))
                    : "<gray>You're not on this board yet.";
            sender.sendMessage(Text.parse("  " + yours));
            if (pos > 1) {
                double ahead = list.get(pos - 2).value() - lb.value(board, player.getUniqueId());
                sender.sendMessage(Text.parse("  <dark_gray>To pass #" + (pos - 1) + ": " + board.format(Math.max(0, ahead))));
            }
            sender.sendMessage(Text.parse("  <yellow><u>Click to see every leaderboard</u>")
                    .clickEvent(ClickEvent.runCommand("/leaderboards")));
        }
        sender.sendMessage(Text.parse("<dark_gray><st>                                        "));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (!command.getName().equals("leaderboards") || args.length != 1) return List.of();
        List<String> ids = new ArrayList<>();
        for (Board b : Board.values()) ids.add(b.id);
        return Targets.filter(ids, args[0]);
    }
}
