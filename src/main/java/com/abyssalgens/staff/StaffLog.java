package com.abyssalgens.staff;

import com.abyssalgens.AbyssalGens;
import org.bukkit.Bukkit;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.logging.Level;

/**
 * Phase 33A: one line per staff action (punishments, inventory restores, notes, later report resolutions),
 * appended to plugins/AscendingGens/staff-log.txt as "time | ACTION | staff | target | details".
 * The newest lines are kept in memory for the Staff Log menu.
 */
public final class StaffLog {

    /** One logged action. */
    public record Line(long at, String action, String staff, String target, String details) {}

    private static final int KEEP = 500;

    private final AbyssalGens plugin;
    private final File file;
    private final Deque<Line> recent = new ArrayDeque<>();

    public StaffLog(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "staff-log.txt");
        load();
    }

    private void load() {
        if (!file.exists()) return;
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            for (int i = Math.max(0, lines.size() - KEEP); i < lines.size(); i++) {
                String[] p = lines.get(i).split(" \\| ", 6);
                if (p.length < 6) continue;
                try {
                    recent.addLast(new Line(Long.parseLong(p[0]), p[2], p[3], p[4], p[5]));
                } catch (NumberFormatException ignored) { }
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not read staff-log.txt", e);
        }
    }

    /** Logs an action (any thread). */
    public void log(String action, String staff, String target, String details) {
        long now = System.currentTimeMillis();
        Line line = new Line(now, action, clean(staff), clean(target), clean(details));
        synchronized (recent) {
            recent.addLast(line);
            while (recent.size() > KEEP) recent.removeFirst();
        }
        String text = now + " | " + StaffTools.date(now) + " | " + line.action() + " | " + line.staff() + " | "
                + line.target() + " | " + line.details() + System.lineSeparator();
        Runnable write = () -> {
            synchronized (file) {
                try {
                    Files.writeString(file.toPath(), text, StandardCharsets.UTF_8,
                            StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "Could not write staff-log.txt", e);
                }
            }
        };
        if (plugin.isEnabled()) Bukkit.getScheduler().runTaskAsynchronously(plugin, write);
        else write.run();
    }

    /** Newest first. */
    public List<Line> recent() {
        synchronized (recent) {
            List<Line> out = new ArrayList<>(recent);
            java.util.Collections.reverse(out);
            return out;
        }
    }

    /** Newest first, only lines about this target name. */
    public List<Line> about(String target) {
        List<Line> out = new ArrayList<>();
        for (Line l : recent()) if (l.target().equalsIgnoreCase(target)) out.add(l);
        return out;
    }

    private static String clean(String s) {
        return s == null || s.isEmpty() ? "-" : s.replace('\n', ' ').replace(" | ", " / ");
    }
}
