package com.ascendinggens.store;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Celestial Jade ledger (compliance: players can see what they gained and spent). Every change to a player's Jade
 * balance after their data has loaded is appended to {@code jade-ledger/<uuid>.log}: time, change, new balance and
 * where it came from. {@code /jade history [player]} shows the last entries. Writes happen on one background thread,
 * in order.
 */
public final class JadeLedger {

    /** Calling class -> what the player sees as the source. */
    private static final Map<String, String> SOURCES = Map.ofEntries(
            Map.entry("SeasonCredits", "Milestone / Collection reward"),
            Map.entry("RewardEngine", "Jade Finder enchant"),
            Map.entry("GgWave", "GG wave"),
            Map.entry("PayCommand", "Player transfer"),
            Map.entry("CurrencyCommand", "Staff or transfer"),
            Map.entry("Store", "Store"),
            Map.entry("StoreMenu", "Store"),
            Map.entry("StoreCommand", "Store"),
            Map.entry("AfkUpgradeMenu", "AFK pad upgrade"),
            Map.entry("PerkMenu", "Perk Tickets"),
            Map.entry("Perks", "Perk Tickets"),
            Map.entry("PetMenu", "Pet slot"),
            Map.entry("PetManager", "Pet slot"),
            Map.entry("Crates", "Crate"),
            Map.entry("CrateMenu", "Crate key"),
            Map.entry("CosmeticAuction", "Cosmetic auction"),
            Map.entry("GlobalBoosters", "Global booster"),
            Map.entry("PlayerListener", "Refund"));
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final AbyssalGens plugin;
    private final File dir;
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "AscendingGens-JadeLedger");
        t.setDaemon(true);
        return t;
    });

    public JadeLedger(AbyssalGens plugin) {
        this.plugin = plugin;
        this.dir = new File(plugin.getDataFolder(), "jade-ledger");
    }

    public void start() {
        PlayerData.jadeListener = this::changed;
    }

    public void stop() {
        PlayerData.jadeListener = null;
        io.shutdown();
        try {
            io.awaitTermination(3, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** The class that changed the balance (first frame outside the data layer), for the source column. */
    static String source() {
        return StackWalker.getInstance().walk(frames -> frames
                .map(f -> f.getClassName())
                .filter(c -> !c.endsWith(".PlayerData") && !c.endsWith(".JadeLedger") && !c.endsWith(".DataManager")
                        && !c.contains("$$Lambda") && !c.startsWith("java."))
                .map(c -> c.substring(c.lastIndexOf('.') + 1).replaceAll("\\$.*", ""))
                .findFirst().orElse("unknown"));
    }

    static String label(String cls) { return SOURCES.getOrDefault(cls, cls); }

    /** One ledger line (tab separated): epoch millis, change, balance, source label. */
    static String line(long at, double change, double balance, String source) {
        return at + "\t" + Math.round(change) + "\t" + Math.round(balance) + "\t" + source.replace('\t', ' ') + "\n";
    }

    private void changed(UUID player, double before, double after) {
        if (!(Math.abs(after - before) >= 0.5)) return;
        String entry = line(System.currentTimeMillis(), after - before, after, label(source()));
        io.execute(() -> {
            try {
                dir.mkdirs();
                Files.writeString(new File(dir, player + ".log").toPath(), entry, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                plugin.getLogger().warning("Jade ledger: could not write for " + player + ": " + e.getMessage());
            }
        });
    }

    /** Sends the last {@code count} entries (newest first). Reads on the ledger thread, replies on the main thread. */
    public void show(CommandSender to, UUID player, String name, int count) {
        io.execute(() -> {
            List<String> lines = new ArrayList<>();
            File f = new File(dir, player + ".log");
            try {
                if (f.exists()) lines = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                plugin.getLogger().warning("Jade ledger: could not read " + f + ": " + e.getMessage());
            }
            List<String> out = new ArrayList<>();
            out.add("<#FFD54F><bold>Celestial Jade history</bold> <gray>(" + name + ", newest first)");
            int shown = 0;
            for (int i = lines.size() - 1; i >= 0 && shown < count; i--, shown++) {
                String[] p = lines.get(i).split("\t", 4);
                if (p.length < 4) continue;
                long at;
                double change, balance;
                try {
                    at = Long.parseLong(p[0]);
                    change = Double.parseDouble(p[1]);
                    balance = Double.parseDouble(p[2]);
                } catch (NumberFormatException e) {
                    continue;
                }
                out.add("<dark_gray>" + TIME.format(Instant.ofEpochMilli(at)) + " " + (change >= 0 ? "<green>+" : "<red>")
                        + Format.full(change) + " <gray>" + p[3] + " <dark_gray>→ <#FFD54F>✦" + Format.full(balance));
            }
            if (shown == 0) out.add("<gray>No Celestial Jade changes recorded yet.");
            out.add("<dark_gray>Webstore payments: see your Tebex purchase history.");
            Bukkit.getScheduler().runTask(plugin, () -> out.forEach(l -> Text.send(plugin, to, l)));
        });
    }
}
