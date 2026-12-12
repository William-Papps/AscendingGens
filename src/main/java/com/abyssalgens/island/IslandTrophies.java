package com.abyssalgens.island;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 22C Island Top 2: three races, one each for Money, Tokens and Pearls earned by the island's team.
 * The #1 island of a race gets 100 trophies, #2 gets 99, ... #100 gets 1 (an island must have earned some).
 * So an island has at most 300 trophies, and only by being #1 in all three. /istop ranks islands by their
 * total trophies; the races are worked out every few minutes (config.yml trophies.update-minutes, default 5).
 */
public final class IslandTrophies {

    public static final Currency[] CURRENCIES = {Currency.MONEY, Currency.TOKENS, Currency.PEARLS};
    /** Trophies for #1 in one race (and how many places get trophies). */
    public static final int GOALS = 100;
    public static final int MAX = GOALS * 3;

    /** One island in the overall ranking: total trophies, trophies and place per race. */
    public record Entry(Island island, int total, Map<Currency, Integer> per, Map<Currency, Integer> place) {}

    /** One island in a single race. */
    public record RaceEntry(Island island, double earned, int trophies) {}

    private final AbyssalGens plugin;
    private List<Entry> ranking = List.of();
    private final Map<Currency, List<RaceEntry>> races = new EnumMap<>(Currency.class);
    private Map<Island, Integer> placeOf = Map.of();
    private Map<Island, Entry> entryOf = Map.of();
    private long updated;
    private long next;
    private BukkitTask task;

    public IslandTrophies(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    /** Trophies for a place in one race (1-based): 100, 99, ... 1, then 0. */
    public static int trophiesFor(int place) {
        return place < 1 ? 0 : Math.max(0, GOALS + 1 - place);
    }

    // ------------------------------------------------------------------ snapshot

    private long periodMillis() {
        return Math.max(1, plugin.getConfig().getInt("trophies.update-minutes", 5)) * 60_000L;
    }

    public void start() {
        if (task != null) task.cancel();
        refresh();
        // islands may still be loading at startup: work it out again shortly after
        Bukkit.getScheduler().runTaskLater(plugin, this::refresh, 200L);
        long ticks = periodMillis() / 50;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::refresh, ticks, ticks);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
    }

    /** Works the races and the ranking out again (every few minutes, or /istop refresh). */
    public void refresh() {
        List<Island> all = new ArrayList<>(plugin.islands().islands());
        Map<Island, Map<Currency, Integer>> per = new HashMap<>();
        Map<Island, Map<Currency, Integer>> places = new HashMap<>();
        for (Island island : all) {
            per.put(island, new EnumMap<>(Currency.class));
            places.put(island, new EnumMap<>(Currency.class));
        }
        races.clear();
        for (Currency c : CURRENCIES) {
            List<Island> sorted = new ArrayList<>();
            for (Island island : all) if (island.total(c) > 0) sorted.add(island);
            sorted.sort(Comparator.comparingDouble((Island i) -> i.total(c)).reversed());
            List<RaceEntry> race = new ArrayList<>(sorted.size());
            for (int i = 0; i < sorted.size(); i++) {
                Island island = sorted.get(i);
                int t = trophiesFor(i + 1);
                race.add(new RaceEntry(island, island.total(c), t));
                per.get(island).put(c, t);
                places.get(island).put(c, i + 1);
            }
            races.put(c, List.copyOf(race));
        }
        List<Entry> list = new ArrayList<>();
        for (Island island : all) {
            int total = 0;
            for (int t : per.get(island).values()) total += t;
            list.add(new Entry(island, total, Map.copyOf(per.get(island)), Map.copyOf(places.get(island))));
        }
        // ties: the team that has earned more Money goes first
        list.sort(Comparator.comparingInt(Entry::total).reversed()
                .thenComparing(Comparator.comparingDouble((Entry e) -> e.island().total(Currency.MONEY)).reversed()));
        Entry oldTop = ranking.isEmpty() ? null : ranking.get(0);
        ranking = List.copyOf(list);
        Map<Island, Integer> pl = new HashMap<>();
        Map<Island, Entry> en = new HashMap<>();
        for (int i = 0; i < ranking.size(); i++) {
            pl.put(ranking.get(i).island(), i + 1);
            en.put(ranking.get(i).island(), ranking.get(i));
        }
        placeOf = pl;
        entryOf = en;
        updated = System.currentTimeMillis();
        next = updated + periodMillis();
        if (!ranking.isEmpty() && oldTop != null && ranking.get(0).island() != oldTop.island() && ranking.get(0).total() > 0
                && plugin.getConfig().getBoolean("trophies.announce-new-top", true)) {
            Entry top = ranking.get(0);
            Bukkit.broadcast(Text.parse(plugin.getConfig().getString("prefix", "")
                    + "<gold>🏆 <#00E5FF><island> <gray>is the new <gold><bold>#1 Island</bold> <gray>with <white><t> Points<gray>! <dark_gray>(/istop)",
                    Text.ph("island", top.island().name()), Text.ph("t", top.total())));
        }
    }

    public List<Entry> ranking() { return ranking; }

    /** One race, best first (only islands that earned some). */
    public List<RaceEntry> race(Currency c) { return races.getOrDefault(c, List.of()); }

    /** The island's overall place (1-based), or 0 if it isn't on the board yet. */
    public int place(Island island) { return island == null ? 0 : placeOf.getOrDefault(island, 0); }

    /** The island's board entry, or null. */
    public Entry entry(Island island) { return island == null ? null : entryOf.get(island); }

    /** Trophies on the board for this island (0 if not on it). */
    public int total(Island island) {
        Entry e = entry(island);
        return e == null ? 0 : e.total();
    }

    /** Minutes:seconds until the next update. */
    public String nextIn() {
        long s = Math.max(0, (next - System.currentTimeMillis()) / 1000);
        return (s / 60) + "m " + (s % 60) + "s";
    }

    public long updated() { return updated; }

    /** "$1.2K" style for an amount. */
    public static String amount(Currency c, double v) {
        return switch (c) {
            case MONEY -> "<#3DDC84>$" + Format.compact(v);
            case TOKENS -> "<#4FC3F7>⛃" + Format.compact(v);
            case PEARLS -> "<#C77DFF>◉" + Format.compact(v);
            default -> Format.compact(v);
        };
    }
}
