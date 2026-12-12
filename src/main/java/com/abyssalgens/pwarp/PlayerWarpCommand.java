package com.abyssalgens.pwarp;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Text;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /pwarp [name] | set &lt;name&gt; | delete &lt;name&gt; | list, and /pwarps (the menu).
 */
public final class PlayerWarpCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public PlayerWarpCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        PlayerWarps pw = plugin.playerWarps();
        String sub = args.length == 0 || command.getName().equalsIgnoreCase("pwarps") ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "set", "create" -> {
                if (!(sender instanceof Player p)) {
                    Text.send(plugin, sender, "<red>Players only.");
                    return true;
                }
                if (args.length < 2) {
                    Text.send(plugin, p, "<gray>Use <white>/pwarp set <name> <gray>while standing on your island.");
                    return true;
                }
                String problem = pw.set(p, args[1]);
                if (problem != null) {
                    Text.send(plugin, p, "<red>" + problem);
                    p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
                    return true;
                }
                p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.6f, 1.4f);
                Text.send(plugin, p, "<green>Player warp <white><warp></white> set! <gray>Anyone can visit it with <white>/pwarp <warp><gray>."
                                + " <dark_gray>(" + pw.owned(p.getUniqueId()).size() + "/" + pw.limit(p) + ")",
                        Text.ph("warp", args[1].toLowerCase(Locale.ROOT)));
            }
            case "delete", "del", "remove" -> {
                if (args.length < 2) {
                    Text.send(plugin, sender, "<gray>Use <white>/pwarp delete <name><gray>.");
                    return true;
                }
                PlayerWarps.Warp w = pw.get(args[1]);
                if (w == null) {
                    Text.send(plugin, sender, "<red>There's no player warp called <white><warp><red>.", Text.ph("warp", args[1]));
                    return true;
                }
                if (!pw.canDelete(sender, w)) {
                    Text.send(plugin, sender, "<red>That isn't your warp.");
                    return true;
                }
                pw.delete(w);
                Text.send(plugin, sender, "<gray>Deleted the player warp <white><warp><gray>.", Text.ph("warp", w.name()));
            }
            case "list" -> {
                if (!(sender instanceof Player p)) {
                    Text.send(plugin, sender, "<gray>" + pw.count() + " player warps.");
                    return true;
                }
                List<PlayerWarps.Warp> mine = pw.owned(p.getUniqueId());
                int limit = pw.limit(p);
                if (mine.isEmpty()) {
                    Text.send(plugin, p, "<gray>You have no player warps <dark_gray>(0/" + limit + ")<gray>."
                            + (limit > 0 ? " Stand on your island and use <white>/pwarp set <name><gray>." : " They come with store ranks <dark_gray>(/store)<gray>."));
                    return true;
                }
                Text.send(plugin, p, "<gray>Your player warps <dark_gray>(" + mine.size() + "/" + limit + ")<gray>:");
                for (PlayerWarps.Warp w : mine) {
                    boolean on = pw.active(w);
                    Text.send(plugin, p, " <dark_gray>• " + (on ? "<#5EE6B0>" : "<dark_gray><st>") + "<warp>" + (on ? "" : "</st> (off: over your limit)")
                            + " <gray>" + w.visits() + " visits", Text.ph("warp", w.name()));
                }
            }
            case "", "menu" -> {
                if (!(sender instanceof Player p)) {
                    Text.send(plugin, sender, "<gray>" + pw.count() + " player warps.");
                    return true;
                }
                new PlayerWarpsMenu(plugin, p).open();
            }
            case "help" -> help(sender);
            default -> {
                if (!(sender instanceof Player p)) {
                    Text.send(plugin, sender, "<red>Players only.");
                    return true;
                }
                PlayerWarps.Warp w = pw.get(args[0]);
                if (w == null) {
                    Text.send(plugin, p, "<red>There's no player warp called <white><warp><red>. <gray>See <white>/pwarps<gray>.",
                            Text.ph("warp", args[0]));
                    return true;
                }
                String problem = pw.visit(p, w);
                if (problem != null) {
                    Text.send(plugin, p, "<red>" + problem);
                    p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
                }
            }
        }
        return true;
    }

    private void help(CommandSender sender) {
        Text.send(plugin, sender, "<gradient:#5EE6B0:#7C4DFF><bold>Player Warps</bold></gradient>");
        Text.send(plugin, sender, " <white>/pwarps <gray>browse every warp");
        Text.send(plugin, sender, " <white>/pwarp <name> <gray>visit a warp");
        Text.send(plugin, sender, " <white>/pwarp set <name> <gray>set one where you stand (your island only)");
        Text.send(plugin, sender, " <white>/pwarp delete <name> <gray>delete one of yours");
        Text.send(plugin, sender, " <white>/pwarp list <gray>your warps");
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        if (command.getName().equalsIgnoreCase("pwarps")) return List.of();
        PlayerWarps pw = plugin.playerWarps();
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            String a = args[0].toLowerCase(Locale.ROOT);
            for (String s : List.of("set", "delete", "list", "help")) if (s.startsWith(a)) out.add(s);
            for (PlayerWarps.Warp w : pw.listed()) {
                if (w.id().startsWith(a)) out.add(w.id());
                if (out.size() > 60) break;
            }
        } else if (args.length == 2 && List.of("delete", "del", "remove").contains(args[0].toLowerCase(Locale.ROOT))) {
            String a = args[1].toLowerCase(Locale.ROOT);
            if (sender instanceof Player p) {
                for (PlayerWarps.Warp w : pw.owned(p.getUniqueId())) if (w.id().startsWith(a)) out.add(w.id());
            }
        }
        return out;
    }
}
