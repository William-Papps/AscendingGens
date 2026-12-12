package com.abyssalgens.staff;

import com.abyssalgens.AbyssalGens;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/** Phase 33C: player reports (/report), the staff queue (claim, notes, resolve), saved in reports.yml. */
public final class Reports {

    public enum Status { OPEN, CLAIMED, RESOLVED }

    public record Note(String by, String text, long at) {}

    public static final class Report {
        public final int id;
        public final UUID reporter, target;
        public final String reporterName, targetName, reason;
        public final long at;
        public Status status = Status.OPEN;
        public String claimedBy = "";
        public long claimedAt;
        public String resolvedBy = "", resolution = "";
        public long resolvedAt;
        public final List<Note> notes = Collections.synchronizedList(new ArrayList<>());

        Report(int id, UUID reporter, String reporterName, UUID target, String targetName, String reason, long at) {
            this.id = id; this.reporter = reporter; this.reporterName = reporterName;
            this.target = target; this.targetName = targetName; this.reason = reason; this.at = at;
        }

        public boolean open() { return status != Status.RESOLVED; }
    }

    private final AbyssalGens plugin;
    private final File file;
    private final Map<Integer, Report> reports = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastReport = new ConcurrentHashMap<>();
    private int nextId = 1;
    private volatile long saveSeq;

    public Reports(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "reports.yml");
        load();
    }

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        nextId = Math.max(1, y.getInt("next-id", 1));
        ConfigurationSection s = y.getConfigurationSection("reports");
        if (s == null) return;
        for (String k : s.getKeys(false)) {
            ConfigurationSection r = s.getConfigurationSection(k);
            if (r == null) continue;
            try {
                Report rep = new Report(Integer.parseInt(k), UUID.fromString(r.getString("reporter", "")), r.getString("reporter-name", "?"),
                        UUID.fromString(r.getString("target", "")), r.getString("target-name", "?"), r.getString("reason", ""), r.getLong("at"));
                rep.status = Status.valueOf(r.getString("status", "OPEN"));
                rep.claimedBy = r.getString("claimed-by", "");
                rep.claimedAt = r.getLong("claimed-at");
                rep.resolvedBy = r.getString("resolved-by", "");
                rep.resolvedAt = r.getLong("resolved-at");
                rep.resolution = r.getString("resolution", "");
                for (Map<?, ?> m : r.getMapList("notes")) {
                    Object at = m.get("at");
                    rep.notes.add(new Note(String.valueOf(m.get("by")), String.valueOf(m.get("text")), at instanceof Number n ? n.longValue() : 0));
                }
                reports.put(rep.id, rep);
                nextId = Math.max(nextId, rep.id + 1);
            } catch (IllegalArgumentException ignored) { }
        }
    }

    /** Saves off the main thread; a newer save always wins. */
    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(List.of("AscendingGens reports (33C). Managed in /staff -> Reports."));
        y.set("next-id", nextId);
        for (Report r : all()) {
            String b = "reports." + r.id + ".";
            y.set(b + "reporter", r.reporter.toString());
            y.set(b + "reporter-name", r.reporterName);
            y.set(b + "target", r.target.toString());
            y.set(b + "target-name", r.targetName);
            y.set(b + "reason", r.reason);
            y.set(b + "at", r.at);
            y.set(b + "status", r.status.name());
            if (!r.claimedBy.isEmpty()) { y.set(b + "claimed-by", r.claimedBy); y.set(b + "claimed-at", r.claimedAt); }
            if (r.status == Status.RESOLVED) {
                y.set(b + "resolved-by", r.resolvedBy);
                y.set(b + "resolved-at", r.resolvedAt);
                y.set(b + "resolution", r.resolution);
            }
            List<Map<String, Object>> notes = new ArrayList<>();
            synchronized (r.notes) {
                for (Note n : r.notes) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("by", n.by());
                    m.put("text", n.text());
                    m.put("at", n.at());
                    notes.add(m);
                }
            }
            if (!notes.isEmpty()) y.set(b + "notes", notes);
        }
        String text = y.saveToString();
        long seq = ++saveSeq;
        Runnable write = () -> {
            synchronized (file) {
                if (seq != saveSeq) return;
                try {
                    Files.writeString(file.toPath(), text, StandardCharsets.UTF_8);
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "Could not save reports.yml", e);
                }
            }
        };
        if (plugin.isEnabled()) Bukkit.getScheduler().runTaskAsynchronously(plugin, write);
        else write.run();
    }

    /** Newest first. */
    public List<Report> all() {
        List<Report> out = new ArrayList<>(reports.values());
        out.sort((a, b) -> Integer.compare(b.id, a.id));
        return out;
    }

    public Report get(int id) { return reports.get(id); }

    public int openCount() {
        int n = 0;
        for (Report r : reports.values()) if (r.open()) n++;
        return n;
    }

    /** Seconds left before this reporter may report again, or 0. */
    public long cooldownLeft(UUID reporter) {
        long cd = Math.max(0, plugin.getConfig().getLong("reports.cooldown-seconds", 60)) * 1000;
        Long last = lastReport.get(reporter);
        return last == null ? 0 : Math.max(0, (last + cd - System.currentTimeMillis() + 999) / 1000);
    }

    /** An open report this reporter already made about this target, or null. */
    public Report openBy(UUID reporter, UUID target) {
        for (Report r : reports.values()) if (r.open() && r.reporter.equals(reporter) && r.target.equals(target)) return r;
        return null;
    }

    public synchronized Report create(UUID reporter, String reporterName, UUID target, String targetName, String reason) {
        Report r = new Report(nextId++, reporter, reporterName, target, targetName, reason, System.currentTimeMillis());
        reports.put(r.id, r);
        lastReport.put(reporter, r.at);
        trim();
        save();
        return r;
    }

    /** Keeps at most reports.keep-resolved resolved reports (oldest go first). */
    private void trim() {
        int keep = Math.max(50, plugin.getConfig().getInt("reports.keep-resolved", 500));
        List<Report> resolved = new ArrayList<>();
        for (Report r : reports.values()) if (r.status == Status.RESOLVED) resolved.add(r);
        if (resolved.size() <= keep) return;
        resolved.sort((a, b) -> Long.compare(a.resolvedAt, b.resolvedAt));
        for (int i = 0; i < resolved.size() - keep; i++) reports.remove(resolved.get(i).id);
    }

    public void claim(Report r, String by) {
        r.status = Status.CLAIMED;
        r.claimedBy = by;
        r.claimedAt = System.currentTimeMillis();
        save();
    }

    public void unclaim(Report r) {
        r.status = Status.OPEN;
        r.claimedBy = "";
        r.claimedAt = 0;
        save();
    }

    public void note(Report r, String by, String text) {
        r.notes.add(new Note(by, text, System.currentTimeMillis()));
        save();
    }

    public void resolve(Report r, String by, String resolution) {
        r.status = Status.RESOLVED;
        r.resolvedBy = by;
        r.resolvedAt = System.currentTimeMillis();
        r.resolution = resolution;
        trim();
        save();
    }
}
