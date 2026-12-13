package com.abyssalgens.store;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * /storeannounce <player> <what they bought...>: tells the whole server about a store purchase, with the buyer's
 * face (8x8 pixels from their skin) drawn in chat next to the lines from store.yml purchase-announce. Meant for
 * Tebex / the Minehut store to run from the console, after the command that gives the item.
 */
public final class PurchaseAnnounce implements TabExecutor {

    private static final String PIXEL = "█";
    private final AbyssalGens plugin;
    /** Faces by skin URL: 64 RGB colours, row by row. */
    private final Map<String, int[]> faces = new ConcurrentHashMap<>();

    public PurchaseAnnounce(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!plugin.store().isAdmin(sender)) {
            Text.send(plugin, sender, "<red>You don't have permission.");
            return true;
        }
        if (args.length < 2) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " <player> <what they bought>  <gray>e.g. /" + label + " Steve 5,000x Celestial Jade");
            return true;
        }
        String item = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
        Player online = Bukkit.getPlayerExact(args[0]);
        OfflinePlayer target = online != null ? online : Bukkit.getOfflinePlayerIfCached(args[0]);
        String name = target != null && target.getName() != null ? target.getName() : args[0];
        // the skin is downloaded off the main thread; the message goes out on it
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            int[] face = face(online, name);
            Bukkit.getScheduler().runTask(plugin, () -> broadcast(name, item, face));
        });
        if (!(sender instanceof org.bukkit.command.ConsoleCommandSender)) {
            Text.send(plugin, sender, "<#3DDC84>Announcing <white>" + name + "<#3DDC84>'s purchase: <white>" + Text.MM.escapeTags(item));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (!plugin.store().isAdmin(sender)) return List.of();
        if (args.length != 1) return List.of();
        List<String> out = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getName().toLowerCase(java.util.Locale.ROOT).startsWith(args[0].toLowerCase(java.util.Locale.ROOT))) out.add(p.getName());
        }
        return out;
    }

    /** The lines, built for these values (public for the test). face null = no head, the text alone. */
    public List<Component> lines(String name, String item, int[] face) {
        var yaml = plugin.store().yaml();
        List<String> text = yaml.getStringList("purchase-announce.lines");
        if (text.isEmpty()) text = List.of("", "<gray>Thank you <#5EE6B0><player></#5EE6B0> for", "<gray>supporting the server!", "",
                "<gray>They purchased <bold><gradient:#FFD54F:#FF9100><item></gradient></bold>", "<gray>on our store!", "",
                "<bold><rainbow>Congratulate them with GG!</rainbow></bold>");
        var ph = new net.kyori.adventure.text.minimessage.tag.resolver.TagResolver[]{
                Placeholder.unparsed("player", name), Placeholder.unparsed("item", item)};
        List<Component> out = new ArrayList<>();
        String top = yaml.getString("purchase-announce.top", "");
        if (top != null && !top.isEmpty()) out.add(Text.parse(top, ph));
        int rows = Math.max(face == null ? 0 : 8, text.size());
        for (int y = 0; y < rows; y++) {
            TextComponent.Builder line = Component.text();
            if (face != null) {
                if (y < 8) {
                    for (int x = 0; x < 8; x++) line.append(Component.text(PIXEL, TextColor.color(face[y * 8 + x])));
                } else {
                    line.append(Component.text("        ")); // keep the text lined up under the head
                }
                line.append(Component.text("  "));
            }
            if (y < text.size() && !text.get(y).isEmpty()) line.append(Text.parse(text.get(y), ph));
            out.add(line.build());
        }
        String bottom = yaml.getString("purchase-announce.bottom", "");
        if (bottom != null && !bottom.isEmpty()) out.add(Text.parse(bottom, ph));
        return out;
    }

    private void broadcast(String name, String item, int[] face) {
        List<Component> lines = lines(name, item, face);
        for (Component c : lines) Bukkit.getServer().sendMessage(c);
        if (plugin.store().yaml().getBoolean("purchase-announce.sound", true)) {
            for (Player p : Bukkit.getOnlinePlayers()) p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.2f);
        }
        if (plugin.ggWave() != null) plugin.ggWave().start(name);
    }

    // ------------------------------------------------------------------ the face

    /** The 8x8 face with the hat layer on top, or null if the skin can't be read (the message still goes out). */
    private int[] face(Player online, String name) {
        try {
            com.destroystokyo.paper.profile.PlayerProfile profile = online != null ? online.getPlayerProfile() : Bukkit.createProfile(name);
            if (profile.getTextures().getSkin() == null) profile.complete(true);
            URL skin = profile.getTextures().getSkin();
            if (skin == null) return null;
            String key = skin.toString();
            int[] cached = faces.get(key);
            if (cached != null) return cached;
            URLConnection con = skin.openConnection();
            con.setConnectTimeout(4000);
            con.setReadTimeout(4000);
            BufferedImage img;
            try (InputStream in = con.getInputStream()) {
                img = ImageIO.read(in);
            }
            if (img == null) return null;
            int[] face = face(img);
            if (faces.size() > 200) faces.clear();
            faces.put(key, face);
            return face;
        } catch (Exception e) {
            plugin.getLogger().fine("No skin for " + name + ": " + e.getMessage());
            return null;
        }
    }

    /** Reads the face (8,8)-(15,15) and lays the hat (40,8)-(47,15) over it. Public for the test. */
    public static int[] face(BufferedImage skin) {
        int scale = Math.max(1, skin.getWidth() / 64); // HD skins
        int[] out = new int[64];
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int base = skin.getRGB((8 + x) * scale, (8 + y) * scale) & 0xFFFFFF;
                int hat = skin.getRGB((40 + x) * scale, (8 + y) * scale);
                int a = (hat >>> 24) & 0xFF;
                out[y * 8 + x] = a == 0 ? base : blend(base, hat & 0xFFFFFF, a / 255.0);
            }
        }
        return out;
    }

    private static int blend(int a, int b, double t) {
        int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }
}
