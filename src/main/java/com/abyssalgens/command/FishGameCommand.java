package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.gameplay.FishingMinigames;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * 23C: /fishgame plays the minigame you were offered while fishing. /fishgame info shows what one is worth.
 * Admins: /fishgame start <reel|jump|frenzy> [player] starts one straight away (for testing).
 */
public final class FishGameCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public FishGameCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        FishingMinigames games = plugin.fishingGames();
        String sub = args.length == 0 ? "play" : args[0].toLowerCase();
        if (sub.equals("start")) {
            if (!plugin.store().isAdmin(sender)) {
                Text.send(plugin, sender, "<red>Only admins can start minigames.");
                return true;
            }
            FishingMinigames.Type type = args.length > 1 ? FishingMinigames.Type.of(args[1]) : null;
            if (type == null) {
                Text.send(plugin, sender, "<red>Usage: /" + label + " start <reel|jump|frenzy> [player]");
                return true;
            }
            Player target = args.length > 2 ? Bukkit.getPlayerExact(args[2]) : sender instanceof Player p ? p : null;
            if (target == null) {
                Text.send(plugin, sender, "<red>That player isn't online.");
                return true;
            }
            Location water = plugin.autoFishing().hook(target);
            if (water == null) {
                // not fishing: use a spot a few blocks in front of them
                water = target.getLocation().add(target.getLocation().getDirection().setY(0).normalize().multiply(4));
            }
            games.begin(target, type, water);
            if (target != sender) Text.send(plugin, sender, "<gray>Started " + type.styled() + " <gray>for <white><p>.", Text.ph("p", target.getName()));
            return true;
        }
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Players only.");
            return true;
        }
        if (sub.equals("info")) {
            var data = plugin.data().get(player.getUniqueId());
            if (data == null) return true;
            var c = com.abyssalgens.currency.Reward.PEARLS.currency();
            Text.send(plugin, player, "<#5EE6B0>🎣 Fishing minigames <gray>show up now and then while you fish in the pond. "
                    + "Sneak when one appears to play. A full game pays about <white>"
                    + Format.compact(plugin.getConfig().getDouble("fishing-minigames.reward-minutes", 2.0))
                    + " minutes<gray> of your fishing: right now " + c.tag() + Format.compact(games.worth(player, data)) + " " + c.symbol()
                    + " <gray>Spirit Pearls (up to 125% for a great game).");
            return true;
        }
        games.play(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        boolean admin = plugin.store().isAdmin(sender);
        if (args.length == 1) {
            List<String> out = new ArrayList<>(List.of("play", "info"));
            if (admin) out.add("start");
            return Targets.filter(out, args[0]);
        }
        if (admin && args.length == 2 && args[0].equalsIgnoreCase("start")) {
            List<String> out = new ArrayList<>();
            for (FishingMinigames.Type t : FishingMinigames.Type.values()) out.add(t.id());
            return Targets.filter(out, args[1]);
        }
        if (admin && args.length == 3 && args[0].equalsIgnoreCase("start")) return null;
        return List.of();
    }
}
