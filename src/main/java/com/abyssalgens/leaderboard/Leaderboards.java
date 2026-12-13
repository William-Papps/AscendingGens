package com.abyssalgens.leaderboard;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;

/**
 * Phase 14G: server leaderboards. Every player file is read in the background every few minutes
 * (so offline players count too); online players always use their live numbers.
 */
public final class Leaderboards {

    public enum Board {
        MONEY("money", "Spirit Stones", "#3DDC84", Material.GOLD_INGOT, d -> d.get(Currency.MONEY), "◆", true,
                "moneytop", "baltop", "balancetop"),
        PRESTIGE("prestige", "Prestige", "#FFD54F", Material.NETHER_STAR, d -> d.prestige(), "P", false,
                "prestigetop", "ptop"),
        CROPS("crops", "Crops Harvested", "#9CCC65", Material.WHEAT, PlayerData::cropsHarvested, "", true,
                "croptop", "cropstop", "farmtop"),
        BLOCKS("blocks", "Blocks Mined", "#5EE6B0", Material.DIAMOND_PICKAXE, PlayerData::blocksMined, "", true,
                "blocktop", "blockstop", "minetop"),
        FISH("fish", "Fish Caught", "#4FC3F7", Material.COD, PlayerData::fishCaught, "", true,
                "fishtop", "fishingtop"),
        TOKENS("tokens", "Qi", "#4FC3F7", Material.SUNFLOWER, d -> d.get(Currency.TOKENS), "⛃", true,
                "tokentop", "tokenstop"),
        PEARLS("pearls", "Spirit Pearls", "#C77DFF", Material.ENDER_PEARL, d -> d.get(Currency.PEARLS), "◉", true,
                "pearltop", "pearlstop"),
        CREDITS("credits", "Celestial Jade", "#FFD54F", Material.EMERALD, d -> d.get(Currency.CREDITS), "✦", true,
                "credittop", "creditstop"),
        SPENT("spent", "Spirit Stones Spent", "#FF8A65", Material.GOLD_NUGGET, PlayerData::moneySpent, "◆", true,
                "spenttop", "moneyspenttop", "spendtop");

        public final String id, title, color, symbol;
        public final Material icon;
        final ToDoubleFunction<PlayerData> live;
        final boolean compact;
        public final List<String> commands;

        Board(String id, String title, String color, Material icon, ToDoubleFunction<PlayerData> live,
              String symbol, boolean compact, String... commands) {
            this.id = id;
            this.title = title;
            this.color = color;
            this.icon = icon;
            this.live = live;
            this.symbol = symbol;
            this.compact = compact;
            this.commands = List.of(commands);
        }

        /** e.g. "$1.5M", "P1,234", "12.3K" in this board's colour. */
        public String format(double v) {
            String n = compact && v >= 100_000 ? Format.compact(v) : Format.full(Math.floor(v));
            return "<" + color + ">" + symbol + n;
        }

        public static Board parse(String s) {
            if (s == null) return null;
            String k = s.toLowerCase(Locale.ROOT).replace("top", "").replace("_", "").replace("-", "");
            for (Board b : values()) {
                if (b.id.equals(k) || b.id.startsWith(k) && k.length() >= 3) return b;
                for (String c : b.commands) if (c.equalsIgnoreCase(s) || c.replace("top", "").equals(k)) return b;
            }
            if (k.equals("bal") || k.equals("balance")) return MONEY;
            if (k.startsWith("crop") || k.equals("farm") || k.equals("farming")) return CROPS;
            if (k.startsWith("block") || k.equals("mine") || k.equals("mining")) return BLOCKS;
            if (k.startsWith("fish")) return FISH;
            if (k.startsWith("token")) return TOKENS;
            if (k.startsWith("pearl")) return PEARLS;
            if (k.startsWith("credit")) return CREDITS;
            if (k.startsWith("spen") || k.equals("moneyspent")) return SPENT;
            return null;
        }
    }

    public record Entry(UUID id, String name, double value) {}

    private record Row(UUID id, String name, double[] values) {}

    private final AbyssalGens plugin;
    private volatile Map<UUID, Row> disk = Map.of();
    private final Map<Board, List<Entry>> sorted = new EnumMap<>(Board.class);
    private long sortedAt;
    private BukkitTask task;
    private volatile boolean scanning;

    public Leaderboards(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        long every = Math.max(1, plugin.getConfig().getLong("leaderboards.refresh-minutes", 5)) * 60L * 20L;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::scan, 40L, every);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
    }

    /** Reads every player file off the main thread. */
    private void scan() {
        if (scanning) return;
        scanning = true;
        File folder = new File(plugin.getDataFolder(), "players");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Map<UUID, Row> rows = new HashMap<>();
            try {
                File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
                if (files != null) {
                    for (File f : files) {
                        try {
                            UUID id = UUID.fromString(f.getName().substring(0, f.getName().length() - 4));
                            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
                            double[] v = new double[Board.values().length];
                            v[Board.MONEY.ordinal()] = balance(y, Currency.MONEY);
                            v[Board.PRESTIGE.ordinal()] = y.getInt("prestige", 0);
                            v[Board.CROPS.ordinal()] = y.getLong("stats.crops-harvested");
                            v[Board.BLOCKS.ordinal()] = y.getLong("stats.blocks-mined");
                            v[Board.FISH.ordinal()] = y.getLong("stats.fish-caught");
                            v[Board.TOKENS.ordinal()] = balance(y, Currency.TOKENS);
                            v[Board.PEARLS.ordinal()] = balance(y, Currency.PEARLS);
                            v[Board.CREDITS.ordinal()] = balance(y, Currency.CREDITS);
                            v[Board.SPENT.ordinal()] = y.getDouble("stats.money-spent", 0);
                            rows.put(id, new Row(id, y.getString("name", "?"), v));
                        } catch (RuntimeException ignored) {
                            // not a player file
                        }
                    }
                }
            } finally {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    disk = rows;
                    sortedAt = 0;
                    scanning = false;
                });
            }
        });
    }

    private static double balance(YamlConfiguration y, Currency c) {
        String path = "balances." + c.key();
        if (!y.contains(path) && c.legacyKey() != null) path = "balances." + c.legacyKey();
        return y.getDouble(path, 0);
    }

    /** Everyone on this board, best first (re-sorted at most every 5 seconds). Main thread. */
    public List<Entry> ranking(Board board) {
        long now = System.currentTimeMillis();
        if (now - sortedAt > 5000) {
            sorted.clear();
            sortedAt = now;
        }
        return sorted.computeIfAbsent(board, this::build);
    }

    private List<Entry> build(Board board) {
        Map<UUID, Entry> all = new HashMap<>();
        for (Row r : disk.values()) all.put(r.id(), new Entry(r.id(), r.name(), r.values()[board.ordinal()]));
        for (PlayerData d : plugin.data().loaded()) {
            all.put(d.uuid(), new Entry(d.uuid(), d.name(), board.live.applyAsDouble(d)));
        }
        List<Entry> list = new ArrayList<>();
        for (Entry e : all.values()) if (e.value() > 0 && Double.isFinite(e.value())) list.add(e);
        list.sort(Comparator.comparingDouble(Entry::value).reversed().thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    /** 1-based place, or 0 when not ranked (nothing on that board yet). */
    public int position(Board board, UUID id) {
        List<Entry> list = ranking(board);
        for (int i = 0; i < list.size(); i++) if (list.get(i).id().equals(id)) return i + 1;
        return 0;
    }

    /** This player's value on a board (live if loaded). */
    public double value(Board board, UUID id) {
        PlayerData d = plugin.data().get(id);
        if (d != null) return board.live.applyAsDouble(d);
        Row r = disk.get(id);
        return r == null ? 0 : r.values()[board.ordinal()];
    }
}
