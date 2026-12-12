package com.ascendinggens.showroom;

import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * The developer showroom: instant previews of every visual system (techniques, realms, runes, mutations, companions,
 * bloodlines, artefacts, interfaces, tribulations) without progressing through the game. Each system registers its own
 * entries when it starts. Used by the visual session to check new art in-game: {@code /showroom <category> <entry>}.
 * Permission ascendinggens.showroom (ops by default).
 */
public final class Showroom implements TabExecutor {

    @FunctionalInterface
    public interface Preview {
        /** @param args the words after the entry name */
        void show(Player player, String[] args);
    }

    public record Entry(String category, String name, String description, Preview preview, List<String> argHints) {}

    private final Map<String, Map<String, Entry>> entries = new TreeMap<>();

    public void register(String category, String name, String description, Preview preview, String... argHints) {
        entries.computeIfAbsent(category.toLowerCase(Locale.ROOT), k -> new TreeMap<>())
                .put(name.toLowerCase(Locale.ROOT), new Entry(category, name, description, preview, List.of(argHints)));
    }

    public Map<String, Map<String, Entry>> entries() { return entries; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("ascendinggens.showroom")) {
            sender.sendMessage(Text.parse("<red>You can't use the showroom."));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(Text.parse("<gold><bold>Showroom</bold> <gray>/showroom <category> <entry> [args]"));
            entries.forEach((cat, list) -> sender.sendMessage(Text.parse("<white>" + cat + " <dark_gray>» <gray>" + String.join(", ", list.keySet()))));
            return true;
        }
        Map<String, Entry> cat = entries.get(args[0].toLowerCase(Locale.ROOT));
        if (cat == null) {
            sender.sendMessage(Text.parse("<red>No showroom category '" + args[0] + "'. <gray>Try /showroom"));
            return true;
        }
        if (args.length == 1) {
            cat.values().forEach(e -> sender.sendMessage(Text.parse("<white>" + e.name() + (e.argHints().isEmpty() ? "" : " <dark_gray>" + String.join(" ", e.argHints()))
                    + " <gray>- " + e.description())));
            return true;
        }
        Entry e = cat.get(args[1].toLowerCase(Locale.ROOT));
        if (e == null) {
            sender.sendMessage(Text.parse("<red>No entry '" + args[1] + "' in " + args[0] + "."));
            return true;
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage(Text.parse("<red>Showroom previews play for a player (use /agdev sudo from the console)."));
            return true;
        }
        String[] rest = new String[args.length - 2];
        System.arraycopy(args, 2, rest, 0, rest.length);
        try {
            e.preview().show(p, rest);
        } catch (RuntimeException ex) {
            sender.sendMessage(Text.parse("<red>Preview failed: " + ex.getMessage()));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) out.addAll(entries.keySet());
        else if (args.length == 2 && entries.containsKey(args[0].toLowerCase(Locale.ROOT))) out.addAll(entries.get(args[0].toLowerCase(Locale.ROOT)).keySet());
        else if (args.length >= 3) {
            Map<String, Entry> cat = entries.get(args[0].toLowerCase(Locale.ROOT));
            Entry e = cat == null ? null : cat.get(args[1].toLowerCase(Locale.ROOT));
            if (e != null && args.length - 3 < e.argHints().size()) {
                String hint = e.argHints().get(args.length - 3);
                if (hint.startsWith("<") && hint.contains("|")) out.addAll(List.of(hint.substring(1, hint.length() - 1).split("\\|")));
            }
        }
        String last = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        return out.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(last)).toList();
    }
}
