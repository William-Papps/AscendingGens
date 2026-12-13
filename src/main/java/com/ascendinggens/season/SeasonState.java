package com.ascendinggens.season;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The season counter and reset journal (season-state.yml). A reset in progress is recorded before the first player
 * is touched, with every finished player, so a crash can be resumed (or restored) and a reset can never run twice.
 */
public final class SeasonState {

    /** A confirmation code from a dry run: valid once, for one target season, for a few minutes. */
    public record Token(String code, int target, long expiresAt) {}

    /** A reset that started and hasn't finished. */
    public static final class InProgress {
        public final int target;
        public final long startedAt;
        public final String backup;
        public final Set<String> done = new LinkedHashSet<>();
        public InProgress(int target, long startedAt, String backup) { this.target = target; this.startedAt = startedAt; this.backup = backup; }
    }

    private final File file;
    private int current = 1;
    private InProgress inProgress;
    private final List<Map<String, Object>> history = new ArrayList<>();

    public SeasonState(File file) { this.file = file; }

    public int current() { return current; }
    public InProgress inProgress() { return inProgress; }
    public List<Map<String, Object>> history() { return history; }

    public void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        current = Math.max(1, y.getInt("current", 1));
        history.clear();
        for (Map<?, ?> m : y.getMapList("history")) {
            Map<String, Object> copy = new LinkedHashMap<>();
            m.forEach((k, v) -> copy.put(String.valueOf(k), v));
            history.add(copy);
        }
        ConfigurationSection p = y.getConfigurationSection("in-progress");
        inProgress = null;
        if (p != null) {
            inProgress = new InProgress(p.getInt("target"), p.getLong("started"), p.getString("backup", ""));
            inProgress.done.addAll(p.getStringList("done"));
        }
    }

    public void save() throws IOException {
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(List.of("AscendingGens season state. Written by /agadmin season; don't edit while a reset runs."));
        y.set("current", current);
        y.set("history", history);
        if (inProgress != null) {
            y.set("in-progress.target", inProgress.target);
            y.set("in-progress.started", inProgress.startedAt);
            y.set("in-progress.backup", inProgress.backup);
            y.set("in-progress.done", new ArrayList<>(inProgress.done));
        }
        file.getParentFile().mkdirs();
        File tmp = new File(file.getPath() + ".tmp");
        y.save(tmp);
        java.nio.file.Files.move(tmp.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    }

    /** Records that a reset to {@code target} is starting. Refused if one is already in progress or the target is wrong. */
    public void begin(int target, long now, String backup) {
        if (inProgress != null) throw new IllegalStateException("a reset to season " + inProgress.target + " is already in progress");
        if (target != current + 1) throw new IllegalStateException("target season " + target + " isn't the next season (" + (current + 1) + ")");
        inProgress = new InProgress(target, now, backup);
    }

    /** The reset finished: the season advances and the journal gets an entry. */
    public void finish(long now, int players, String operator) {
        if (inProgress == null) throw new IllegalStateException("no reset in progress");
        Map<String, Object> h = new LinkedHashMap<>();
        h.put("season", inProgress.target);
        h.put("from", current);
        h.put("started", inProgress.startedAt);
        h.put("finished", now);
        h.put("players", players);
        h.put("backup", inProgress.backup);
        h.put("by", operator);
        history.add(h);
        current = inProgress.target;
        inProgress = null;
    }

    /** Drops an unfinished reset (after a restore from its backup). */
    public void abandon() { inProgress = null; }

    /** Sets the season directly (only used by a restore, which puts the old state file back). */
    void current(int season) { current = Math.max(1, season); }

    // ------------------------------------------------------------------ confirmation codes

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    public static Token token(int target, long now, long validMs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        return new Token(sb.toString(), target, now + validMs);
    }

    /** Null if {@code code} may start the reset now, otherwise why not. */
    public String check(Token token, String code, long now) {
        if (inProgress != null) return "a reset to season " + inProgress.target + " is in progress: use resume or restore";
        if (token == null) return "run /agadmin season plan first (it gives the confirmation code)";
        if (code == null || !token.code().equalsIgnoreCase(code.trim())) return "wrong confirmation code";
        if (now > token.expiresAt()) return "the confirmation code expired: run /agadmin season plan again";
        if (token.target() != current + 1) return "this code was for season " + token.target() + ", which already started";
        return null;
    }
}
