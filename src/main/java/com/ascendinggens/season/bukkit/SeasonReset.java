package com.ascendinggens.season.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.island.Island;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.ascendinggens.season.SeasonBackup;
import com.ascendinggens.season.SeasonPolicy;
import com.ascendinggens.season.SeasonState;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

/**
 * The season reset (docs/SEASON_RESET.md). {@code /agadmin season plan} is the dry run: it shows what each system
 * will do (season-reset.yml) and gives a one-time confirmation code. {@code /agadmin season confirm <code>} then:
 * kicks everyone and blocks joins, saves everything, writes one backup zip (plugin data, Domain worlds, player
 * inventories), records the reset as in progress, resets player by player (each one journaled, so a crash can be
 * resumed), and finally advances the season. It can't run twice for the same season. {@code restore} puts a backup
 * back on the next start, before any world loads.
 */
public final class SeasonReset implements Listener {

    private static final long CODE_VALID_MS = 10 * 60_000L;
    private static final int PLAYERS_PER_TICK = 5;
    static final String RESTORE_MARKER = "season-restore.txt";

    private final AbyssalGens plugin;
    private final File root;
    private final File backups;
    private final File seasonsDir;
    private SeasonPolicy policy;
    private final SeasonState state;
    private SeasonState.Token token;
    private volatile boolean running;
    private volatile boolean restorePending;
    private CommandSender operator;

    public SeasonReset(AbyssalGens plugin) {
        this.plugin = plugin;
        this.root = plugin.getDataFolder();
        this.backups = new File(root, "backups");
        this.seasonsDir = new File(root, "seasons");
        this.state = new SeasonState(new File(root, "season-state.yml"));
    }

    public void start() {
        loadPolicy();
        state.load();
        restorePending = new File(root, RESTORE_MARKER).exists();
        Bukkit.getPluginManager().registerEvents(this, plugin);
        if (state.inProgress() != null) {
            plugin.getLogger().severe("A season reset to season " + state.inProgress().target + " did not finish ("
                    + state.inProgress().done.size() + " players done). Joins are blocked: run /agadmin season resume, "
                    + "or /agadmin season restore " + state.inProgress().backup + " and restart.");
        }
    }

    public void loadPolicy() {
        var yaml = new ConfigFile(plugin, "season-reset.yml").loadVersioned();
        policy = SeasonPolicy.load(yaml, msg -> plugin.getLogger().warning(msg));
    }

    public int current() { return state.current(); }
    public SeasonPolicy policy() { return policy; }
    public boolean busy() { return running || restorePending || state.inProgress() != null; }

    // ------------------------------------------------------------------ joins

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent e) {
        if (!busy()) return;
        e.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, Text.parse(restorePending
                ? "<gold>AscendingGens is restoring a backup.\n<gray>Please come back in a few minutes."
                : "<gold>A new season is being prepared.\n<gray>Please come back in a few minutes."));
    }

    /** First join after a reset: clears the inventory and ender chest (season items) if the policy says so. */
    public void onJoin(Player p, PlayerData data) {
        int season = data.pendingInventoryReset();
        if (season <= 0) return;
        p.getInventory().clear();
        p.getEnderChest().clear();
        p.setItemOnCursor(null);
        data.pendingInventoryReset(0);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) Text.send(plugin, p, "<gold>Season " + season + " has begun! <gray>Your inventory and ender chest start "
                    + "fresh; your Celestial Jade, rank and store purchases were kept.");
        }, 40L);
    }

    // ------------------------------------------------------------------ plan (dry run)

    public void plan(CommandSender s) {
        if (state.inProgress() != null) {
            Text.send(plugin, s, "<red>A reset to season " + state.inProgress().target + " is unfinished: /agadmin season resume or restore.");
            return;
        }
        loadPolicy();
        int target = state.current() + 1;
        List<String> lines = new ArrayList<>();
        lines.add("Season reset plan: season " + state.current() + " -> " + target + " (dry run, nothing changed)");
        lines.add("Generated " + LocalDateTime.now());
        lines.add("");
        lines.add("KEEP:");
        for (var e : policy.entries()) if (!e.reset()) lines.add("  " + e.system() + (e.permanent() ? " [purchased, always kept]" : "")
                + (e.review() ? " [owner review]" : "") + " - " + e.note());
        lines.add("RESET:");
        for (var e : policy.entries()) if (e.reset()) lines.add("  " + e.system() + (e.review() ? " [owner review]" : "") + " - " + e.note());
        List<UUID> players = plugin.data().knownPlayers();
        File[] vaultFiles = new File(root, "vaults").listFiles((d, n) -> n.endsWith(".yml"));
        lines.add("");
        lines.add("Players: " + players.size() + ", Domains: " + plugin.islands().islands().size() + ", vault files: "
                + (vaultFiles == null ? 0 : vaultFiles.length) + ", online now (will be kicked): " + Bukkit.getOnlinePlayers().size());
        lines.add("Backup: plugin data + " + domainWorlds().size() + " Domain worlds + player inventories, about "
                + Format.compact(sizeOf(root, backups) + domainWorlds().stream().mapToLong(f -> sizeOf(f, null)).sum()) + " bytes, to backups/");
        token = SeasonState.token(target, System.currentTimeMillis(), CODE_VALID_MS);
        lines.add("");
        lines.add("To run it: /agadmin season confirm " + token.code() + " (valid 10 minutes, once)");
        File planFile = new File(seasonsDir, "plan-season-" + target + ".txt");
        try {
            seasonsDir.mkdirs();
            Files.writeString(planFile.toPath(), String.join("\n", lines) + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not write " + planFile + ": " + e.getMessage());
        }
        Text.send(plugin, s, "<gold><bold>Season reset plan</bold> <gray>(dry run): season <white>" + state.current() + " <gray>→ <white>" + target);
        Text.send(plugin, s, "<green>Keeps: <gray>" + String.join(", ", policy.entries().stream().filter(e -> !e.reset()).map(SeasonPolicy.Entry::system).toList()));
        Text.send(plugin, s, "<red>Resets: <gray>" + String.join(", ", policy.resetSystems()));
        Text.send(plugin, s, "<gray>" + players.size() + " players, " + plugin.islands().islands().size() + " Domains; "
                + Bukkit.getOnlinePlayers().size() + " online will be kicked. Full plan: <white>seasons/" + planFile.getName());
        Text.send(plugin, s, "<yellow>Confirm within 10 minutes: <white>/agadmin season confirm " + token.code());
    }

    // ------------------------------------------------------------------ run

    public void confirm(CommandSender s, String code) {
        if (running) { Text.send(plugin, s, "<red>A season reset is already running."); return; }
        if (restorePending) { Text.send(plugin, s, "<red>A restore is scheduled: restart the server first (or /agadmin season restore cancel)."); return; }
        String why = state.check(token, code, System.currentTimeMillis());
        if (why != null) { Text.send(plugin, s, "<red>Not started: " + why + "."); return; }
        int target = token.target();
        token = null;                                   // single use
        running = true;
        operator = s;
        for (Player p : List.copyOf(Bukkit.getOnlinePlayers())) {
            p.kick(Text.parse("<gold>A new season is being prepared.\n<gray>Please come back in a few minutes."));
        }
        Text.send(plugin, s, "<gold>Season reset to season " + target + ": saving and backing up...");
        // everything on disk, worlds included; no autosave while the backup reads the worlds
        plugin.data().flushAll();
        if (plugin.profiles() != null) plugin.profiles().saveAll();
        if (plugin.vaults() != null) plugin.vaults().saveAll();
        if (plugin.momentum() != null) plugin.momentum().save();
        for (World w : Bukkit.getWorlds()) {
            w.save();
            w.setAutoSave(false);
        }
        saveState();                                    // the backup must contain the season counter as it is now
        String name = "season-" + state.current() + "-to-" + target + "-" + LocalDateTime.now().toString().replace(':', '-').replace('.', '-') + ".zip";
        File zip = new File(backups, name);
        List<SeasonBackup.Source> sources = sources();
        List<String> domainTop = domainTop();
        int season = state.current();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String error = null;
            int files = 0;
            try {
                files = SeasonBackup.zip(sources, zip, p -> {
                    String rel = root.toPath().relativize(p).toString().replace('\\', '/');
                    return p.startsWith(backups.toPath()) || rel.startsWith("seasons/") || p.getFileName().toString().equals("session.lock");
                });
                Map<String, Integer> contents = SeasonBackup.contents(zip);
                if (contents.getOrDefault("plugin", 0) == 0) error = "the backup has no plugin data";
                else writeResults(season, domainTop);
            } catch (IOException e) {
                error = e.getMessage();
            }
            String err = error;
            int count = files;
            Bukkit.getScheduler().runTask(plugin, () -> {
                for (World w : Bukkit.getWorlds()) w.setAutoSave(true);
                if (err != null) {
                    running = false;
                    Text.send(plugin, s, "<red>Backup failed, nothing was reset: " + err);
                    plugin.getLogger().severe("Season reset aborted, backup failed: " + err);
                    return;
                }
                Text.send(plugin, s, "<gray>Backup: <white>backups/" + name + " <gray>(" + count + " files). Final standings: <white>seasons/season-" + season + "-results.txt");
                try {
                    state.begin(target, System.currentTimeMillis(), name);
                    state.save();
                } catch (Exception e) {
                    running = false;
                    Text.send(plugin, s, "<red>Could not record the reset, nothing was reset: " + e.getMessage());
                    return;
                }
                plugin.getLogger().info("Season reset to season " + target + " started by " + s.getName() + " (backup " + name + ").");
                process(s);
            });
        });
    }

    /** Resumes an unfinished reset (after a crash): the players already done are skipped. */
    public void resume(CommandSender s) {
        if (state.inProgress() == null) { Text.send(plugin, s, "<gray>No unfinished season reset."); return; }
        if (running) { Text.send(plugin, s, "<red>The reset is running."); return; }
        running = true;
        operator = s;
        for (Player p : List.copyOf(Bukkit.getOnlinePlayers())) p.kick(Text.parse("<gold>A new season is being prepared."));
        Text.send(plugin, s, "<gold>Resuming the reset to season " + state.inProgress().target + " ("
                + state.inProgress().done.size() + " players already done).");
        process(s);
    }

    private void process(CommandSender s) {
        SeasonState.InProgress run = state.inProgress();
        Deque<UUID> queue = new ArrayDeque<>();
        for (UUID id : plugin.data().knownPlayers()) if (!run.done.contains(id.toString())) queue.add(id);
        int total = queue.size() + run.done.size();
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            for (int i = 0; i < PLAYERS_PER_TICK && !queue.isEmpty(); i++) {
                UUID id = queue.poll();
                try {
                    resetPlayer(id, run.target);
                } catch (RuntimeException e) {
                    plugin.getLogger().severe("Season reset: player " + id + " failed (" + e + "); stopping. Fix it, then /agadmin season resume.");
                    task.cancel();
                    running = false;
                    saveState();
                    Text.send(plugin, s, "<red>Stopped at player " + id + ": " + e + ". Run /agadmin season resume after fixing it.");
                    return;
                }
                run.done.add(id.toString());
                if (run.done.size() % 25 == 0) saveState();
            }
            if (!queue.isEmpty()) return;
            task.cancel();
            finish(s, total);
        }, 1L, 1L);
    }

    private void resetPlayer(UUID id, int target) {
        Set<String> reset = policy.resetSystems();
        String name = plugin.data().savedName(id);
        if (policy.resets("domains")) {
            Island own = plugin.islands().island(id);
            if (own != null) plugin.islands().delete(own);
            Island team = plugin.islands().islandOf(id);
            if (team != null) plugin.islands().removeMember(team, id);
        }
        Set<String> keys = policy.profileKeys();
        if (!keys.isEmpty() && plugin.profiles() != null) {
            if (!plugin.profiles().resetComponents(id, keys)) throw new IllegalStateException("profile could not be written");
            if (Bukkit.getPlayer(id) == null) plugin.profiles().wipeMemory(id);
        }
        if (policy.resets("vault-contents") && plugin.vaults() != null) plugin.vaults().clear(id);
        if (policy.resets("momentum") && plugin.momentum() != null) plugin.momentum().forget(id);
        plugin.data().edit(id, name, d -> {
            d.seasonReset(reset, plugin.data().startingBalances(), plugin.data().startingSlots(), target);
            plugin.store().syncPetSlot(d);
        });
    }

    private void finish(CommandSender s, int players) {
        if (policy.resets("domains") && plugin.playerWarps() != null) plugin.playerWarps().cleanUp();
        if (plugin.momentum() != null) plugin.momentum().save();
        plugin.data().flushAll();
        int target = state.inProgress().target;
        state.finish(System.currentTimeMillis(), players, s.getName());
        saveState();
        running = false;
        if (plugin.trophies() != null) plugin.trophies().refresh();
        plugin.getLogger().info("Season " + target + " started: " + players + " players reset.");
        Text.send(plugin, s, "<green><bold>Season " + target + " has started.</bold> <gray>" + players
                + " players reset; joins are open again. Undo: <white>/agadmin season restore latest</white><gray> + restart.");
    }

    private void saveState() {
        try {
            state.save();
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save season-state.yml: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ status, results

    public void status(CommandSender s) {
        Text.send(plugin, s, "<gold>Season <white>" + state.current() + (running ? " <yellow>(reset running)" : "")
                + (restorePending ? " <yellow>(restore scheduled: restart the server)" : ""));
        SeasonState.InProgress p = state.inProgress();
        if (p != null) {
            Text.send(plugin, s, "<red>Unfinished reset to season " + p.target + ": " + p.done.size() + "/" + plugin.data().knownPlayers().size()
                    + " players done. Backup " + p.backup + ". /agadmin season resume | restore " + p.backup);
        }
        var h = state.history();
        for (int i = Math.max(0, h.size() - 3); i < h.size(); i++) {
            var e = h.get(i);
            Text.send(plugin, s, "<gray>  season " + e.get("season") + " started " + new java.util.Date(((Number) e.get("finished")).longValue())
                    + " by " + e.get("by") + ", " + e.get("players") + " players, backup " + e.get("backup"));
        }
        List<String> zips = seasonBackups();
        Text.send(plugin, s, "<gray>Season backups: " + (zips.isEmpty() ? "none" : String.join(", ", zips)));
    }

    /** Domain Top before the reset (main thread: island state is in memory). */
    private List<String> domainTop() {
        List<String> out = new ArrayList<>();
        if (plugin.trophies() == null) return out;
        plugin.trophies().refresh();
        int i = 0;
        for (var e : plugin.trophies().ranking()) {
            if (++i > 10) break;
            out.add("  " + i + ". " + plugin.data().savedName(e.island().owner()) + " - " + e.total() + " trophies");
        }
        return out;
    }

    /**
     * The season's final standings, for the owner's Domain Top rewards: seasons/season-<n>-results.txt. Prestige
     * and Spirit Stones come straight from the saved player files (just flushed), not from the leaderboard cache.
     */
    private void writeResults(int season, List<String> domainTop) {
        record Row(String name, double prestige, double money) {}
        List<Row> rows = new ArrayList<>();
        File[] files = new File(root, "players").listFiles((d, n) -> n.endsWith(".yml"));
        if (files != null) {
            for (File f : files) {
                var y = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(f);
                rows.add(new Row(y.getString("name", f.getName()), y.getInt("prestige", 0), y.getDouble("balances.money", 0)));
            }
        }
        List<String> out = new ArrayList<>();
        out.add("AscendingGens season " + season + " final standings (" + LocalDateTime.now() + ")");
        out.add("");
        out.add("Domain Top:");
        out.addAll(domainTop.isEmpty() ? List.of("  (no Domains)") : domainTop);
        out.add("");
        out.add("Prestige:");
        rows.sort((a, b) -> Double.compare(b.prestige(), a.prestige()));
        for (int i = 0; i < Math.min(10, rows.size()); i++) out.add("  " + (i + 1) + ". " + rows.get(i).name() + " - P" + Format.full(rows.get(i).prestige()));
        out.add("");
        out.add("Spirit Stones:");
        rows.sort((a, b) -> Double.compare(b.money(), a.money()));
        for (int i = 0; i < Math.min(10, rows.size()); i++) out.add("  " + (i + 1) + ". " + rows.get(i).name() + " - " + Format.compact(rows.get(i).money()));
        try {
            seasonsDir.mkdirs();
            Files.writeString(new File(seasonsDir, "season-" + season + "-results.txt").toPath(), String.join("\n", out) + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not write the season results: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ backup and restore

    private List<File> domainWorlds() {
        List<File> out = new ArrayList<>();
        for (Island i : plugin.islands().islands()) {
            File f = new File(Bukkit.getWorldContainer(), i.worldName());
            if (f.isDirectory() && !out.contains(f)) out.add(f);
        }
        return out;
    }

    private List<SeasonBackup.Source> sources() {
        List<SeasonBackup.Source> out = new ArrayList<>();
        out.add(new SeasonBackup.Source("plugin", root));
        for (File w : domainWorlds()) out.add(new SeasonBackup.Source("worlds/" + w.getName(), w));
        World main = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
        if (main != null) out.add(new SeasonBackup.Source("playerdata", new File(main.getWorldFolder(), "playerdata")));
        return out;
    }

    private List<String> seasonBackups() {
        File[] f = backups.listFiles((d, n) -> n.startsWith("season-") && n.endsWith(".zip"));
        List<String> out = new ArrayList<>();
        if (f != null) for (File x : f) out.add(x.getName());
        out.sort(null);
        return out;
    }

    /** Schedules a restore of a season backup on the next start (before worlds load). "latest" = the newest. */
    public void restore(CommandSender s, String which) {
        File marker = new File(root, RESTORE_MARKER);
        if ("cancel".equalsIgnoreCase(which)) {
            restorePending = false;
            Text.send(plugin, s, marker.delete() ? "<gray>Scheduled restore cancelled." : "<gray>No restore was scheduled.");
            return;
        }
        if (running) { Text.send(plugin, s, "<red>A reset is running; wait for it (or stop the server) first."); return; }
        List<String> zips = seasonBackups();
        String name = "latest".equalsIgnoreCase(which) && !zips.isEmpty() ? zips.get(zips.size() - 1) : which;
        File zip = name == null ? null : new File(backups, name);
        if (zip == null || !zip.isFile() || !name.startsWith("season-") || !name.endsWith(".zip")) {
            Text.send(plugin, s, "<red>No such season backup. Available: " + (zips.isEmpty() ? "none" : String.join(", ", zips)));
            return;
        }
        try {
            Map<String, Integer> c = SeasonBackup.contents(zip);
            if (c.getOrDefault("plugin", 0) == 0) { Text.send(plugin, s, "<red>That zip has no plugin data."); return; }
            Files.writeString(marker.toPath(), name + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            Text.send(plugin, s, "<red>Can't read or schedule that backup: " + e.getMessage());
            return;
        }
        restorePending = true;
        for (Player p : List.copyOf(Bukkit.getOnlinePlayers())) p.kick(Text.parse("<gold>AscendingGens is restoring a backup."));
        Text.send(plugin, s, "<yellow>Restore of <white>" + name + "</white> scheduled. Joins are blocked. <white>Stop and start the server now</white>: "
                + "the restore runs at startup before worlds load; what it replaces is moved to backups/pre-restore-<time>/.");
    }

    /**
     * Called from onLoad (before any world is loaded): performs a scheduled restore. Logs and returns quietly if
     * nothing is scheduled.
     */
    public static void performPendingRestore(AbyssalGens plugin) {
        File root = plugin.getDataFolder();
        File marker = new File(root, RESTORE_MARKER);
        if (!marker.isFile()) return;
        try {
            String name = Files.readString(marker.toPath(), StandardCharsets.UTF_8).trim();
            File zip = new File(new File(root, "backups"), name);
            if (!zip.isFile()) {
                plugin.getLogger().severe("Scheduled restore: " + zip + " is missing; nothing restored.");
                Files.delete(marker.toPath());
                return;
            }
            File container = Bukkit.getWorldContainer();
            Properties props = new Properties();
            File propsFile = new File(container, "server.properties");
            if (propsFile.isFile()) try (var in = new FileInputStream(propsFile)) { props.load(in); }
            File mainWorld = new File(container, props.getProperty("level-name", "world"));
            Map<String, File> targets = new LinkedHashMap<>();
            targets.put("plugin", root);
            targets.put("worlds", container);
            targets.put("playerdata", new File(mainWorld, "playerdata"));
            File aside = new File(root, "backups/pre-restore-" + LocalDateTime.now().toString().replace(':', '-').replace('.', '-'));
            // a backup without the season counter (taken before it existed) means "season 1": set the current one aside
            boolean hasState;
            try (var z = new java.util.zip.ZipFile(zip)) { hasState = z.getEntry("plugin/season-state.yml") != null; }
            File stateFile = new File(root, "season-state.yml");
            if (!hasState && stateFile.exists()) {
                aside.mkdirs();
                Files.move(stateFile.toPath(), new File(aside, "season-state.yml").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            int n = SeasonBackup.restore(zip, targets, aside);
            Files.deleteIfExists(marker.toPath());
            plugin.getLogger().warning("RESTORED season backup " + name + " (" + n + " files). What it replaced is in " + aside.getName() + ".");
        } catch (Exception e) {
            plugin.getLogger().severe("Scheduled restore FAILED: " + e + ". The marker " + marker.getName()
                    + " was left in place; check backups/pre-restore-* before starting again.");
            throw new IllegalStateException("season restore failed", e);
        }
    }

    private static long sizeOf(File dir, File skip) {
        try (var walk = Files.walk(dir.toPath())) {
            return walk.filter(p -> skip == null || !p.startsWith(skip.toPath())).filter(Files::isRegularFile)
                    .mapToLong(p -> p.toFile().length()).sum();
        } catch (IOException e) {
            return 0;
        }
    }

    /** For the season-credits counter (SeasonCredits) and other systems. */
    public static Component title(int season) { return Text.parse("<gold>Season " + season); }
}
