package com.abyssalgens.sim;

import com.abyssalgens.util.Format;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Multi-season model (gradlew simulate --args="seasons [n] [archetypes] [gg-per-day]").
 * <p>
 * A free player plays season after season. Each season starts from zero (prestige, enchants, pets ...) but keeps
 * Celestial Jade and the permanent store perks it bought. Jade comes from the fixed rewards (milestones and the
 * Collection Log, at most {@code season-credits.cap} a season), Credit Finder enchants (expected value) and GG waves.
 * At the end of each season the player buys permanent perks in a fixed priority order; they apply from the next
 * season. Two carry-over rules are compared:
 * <ul>
 *   <li><b>intended</b>: everything bought stays; milestone and Collection Log rewards can be earned again every
 *       season (the owner's stated model);</li>
 *   <li><b>wipe</b>: what {@code /wipe} keeps today: Jade, the rank and AFK pad levels stay; Jade pet slots and
 *       gamepasses are wiped; milestone claims are kept, so each milestone pays its Jade once ever.</li>
 * </ul>
 * Every season uses the same seed, so the only difference between two seasons is what the player owns.
 */
final class Seasons {

    /** One purchasable permanent perk, in the order a free player buys them. */
    record Item(String id, long price, boolean keptOnWipe) {}

    record SeasonRow(int season, double prestige, double fixedJade, double finderJade, double ggJade, double spent,
                     double banked, String owned, List<String> bought) {}

    private static final Map<String, Run> CACHE = new ConcurrentHashMap<>();

    public static void main(String[] args) throws Exception {
        int n = args.length > 0 ? Integer.parseInt(args[0]) : 20;
        List<String> ids = List.of((args.length > 1 ? args[1] : "casual,regular,competitive").split(","));
        double ggPerDay = args.length > 2 ? Double.parseDouble(args[2]) : 2;
        File cfgDir = new File("src/main/resources");
        Cfg c = new Cfg(cfgDir);
        YamlConfiguration milestones = YamlConfiguration.loadConfiguration(new File(cfgDir, "milestones.yml"));
        YamlConfiguration collection = YamlConfiguration.loadConfiguration(new File(cfgDir, "collection.yml"));
        long cap = YamlConfiguration.loadConfiguration(new File(cfgDir, "config.yml")).getLong("season-credits.cap", 3000);
        List<Item> items = items(c, cfgDir);

        Map<String, Archetype> byId = new LinkedHashMap<>();
        for (Archetype a : Archetype.all()) byId.put(a.id(), a);
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(2, Runtime.getRuntime().availableProcessors() - 1));
        Map<String, Future<List<SeasonRow>>> jobs = new LinkedHashMap<>();
        for (String id : ids) {
            Archetype a = byId.get(id);
            if (a == null) throw new IllegalArgumentException("unknown archetype " + id);
            for (String carry : List.of("intended", "wipe")) {
                jobs.put(id + "|" + carry, pool.submit(() -> chain(c, a, n, carry, items, milestones, collection, cap, ggPerDay)));
            }
        }
        // paid references (one season each, unchanged between seasons)
        Map<String, Future<Run>> paid = new LinkedHashMap<>();
        for (String id : List.of("ranked", "premium")) {
            Archetype a = byId.get(id);
            paid.put(id, pool.submit(() -> { Run r = new Run(c, a, 1000, 14, 1); r.run(); return r; }));
        }
        Map<String, List<SeasonRow>> results = new LinkedHashMap<>();
        for (var e : jobs.entrySet()) {
            results.put(e.getKey(), e.getValue().get());
            System.out.println("seasons " + e.getKey() + " done");
        }
        Map<String, Double> paidPrestige = new LinkedHashMap<>();
        for (var e : paid.entrySet()) paidPrestige.put(e.getKey(), (double) e.getValue().get().pl.prestige);
        pool.shutdown();
        write(new File("sim/results/seasons"), c, n, ggPerDay, cap, items, results, paidPrestige);
    }

    /** Permanent perks and prices from the live configs, in a free player's buying order. */
    static List<Item> items(Cfg c, File cfgDir) {
        YamlConfiguration store = YamlConfiguration.loadConfiguration(new File(cfgDir, "store.yml"));
        YamlConfiguration pets = YamlConfiguration.loadConfiguration(new File(cfgDir, "pets.yml"));
        List<Item> out = new ArrayList<>();
        List<Integer> slotPrices = pets.getIntegerList("settings.slot-prices");
        for (int i = 0; i < slotPrices.size(); i++) out.add(new Item("pet_slot_" + (i + 1), slotPrices.get(i), false));
        out.add(new Item("ring_slot", store.getLong("gamepasses.ring_slot.price", 500), false));
        // AFK pads: 50 Jade a level, mining and farming bought separately (the sim uses one level for both)
        for (int l = 1; l <= c.afkMax; l++) out.add(new Item("afk_" + l, 2 * 50, true));
        long prev = 0;
        for (int r = 0; r < c.ranks.size(); r++) {
            long price = Math.round(c.ranks.get(r).price());
            out.add(new Item("rank:" + c.ranks.get(r).id(), price - prev, true));   // upgrades cost the difference
            prev = price;
            if (r == 2) out.add(new Item("pet_slot_pass", store.getLong("gamepasses.pet_slot.price", 1500), false));
        }
        out.add(new Item("hatch_9x", store.getLong("gamepasses.hatch_9x.price", 3000), false));
        return out;
    }

    static long total(List<Item> items) { return items.stream().mapToLong(Item::price).sum(); }

    private static List<SeasonRow> chain(Cfg c, Archetype a, int n, String carry, List<Item> items,
                                         YamlConfiguration ms, YamlConfiguration col, long cap, double ggPerDay) {
        boolean wipe = carry.equals("wipe");
        Owned owned = new Owned();             // a brand-new player owns nothing
        Set<String> boughtEver = new HashSet<>();
        Set<String> claimedMilestones = new HashSet<>();
        double jade = 0;
        List<SeasonRow> rows = new ArrayList<>();
        for (int s = 1; s <= n; s++) {
            Run r = run(c, a, owned);
            Player pl = r.pl;
            // fixed rewards: milestones (claims reset each season unless "wipe") + Collection Log, capped together
            double fixed = 0;
            Map<String, Double> stat = Map.of("mining", pl.blocksMined, "farming", pl.cropsHarvested,
                    "fishing", pl.fishCaught, "prestige", (double) pl.prestige);
            for (String track : List.of("mining", "farming", "fishing", "prestige")) {
                int i = 0;
                for (Map<?, ?> m : ms.getMapList("tracks." + track)) {
                    double goal = m.get("goal") instanceof Number g ? g.doubleValue() : Double.MAX_VALUE;
                    String key = track + "#" + i++;
                    if (stat.get(track) < goal) break;
                    if (wipe && !claimedMilestones.add(key)) continue;
                    fixed += credits(m.get("rewards"));
                }
            }
            int score = pl.asc == null ? 0 : pl.asc.collectionScore();
            for (Map<?, ?> m : col.getMapList("milestones")) {
                if (m.get("score") instanceof Number sc && score >= sc.intValue() && m.get("credits") instanceof Number cr) fixed += cr.doubleValue();
            }
            fixed = Math.min(fixed, cap);
            double finder = pl.jadeFound;
            double online = (a.activeHours() + a.afkHours()) / 24.0;
            double gg = ggPerDay * 14 * Math.min(1, online);
            jade += fixed + finder + gg;
            // wipe: Jade pet slots and gamepasses are gone at the season reset (rank and AFK stay)
            if (wipe) {
                owned.petSlotsBought = 0;
                owned.petSlotPass = owned.ringSlotPass = owned.hatch9x = false;
                boughtEver.removeIf(id -> items.stream().anyMatch(it -> it.id().equals(id) && !it.keptOnWipe()));
            }
            double spent = 0;
            List<String> bought = new ArrayList<>();
            for (Item it : items) {
                if (boughtEver.contains(it.id())) continue;
                if (wipe && !it.keptOnWipe()) continue;          // a rational player doesn't buy what the wipe deletes
                if (jade < it.price()) break;                      // buy strictly in order
                jade -= it.price();
                spent += it.price();
                boughtEver.add(it.id());
                bought.add(it.id());
                apply(owned, it, c);
            }
            rows.add(new SeasonRow(s, pl.prestige, fixed, finder, gg, spent, jade, owned.describe(c), bought));
        }
        return rows;
    }

    private static void apply(Owned o, Item it, Cfg c) {
        String id = it.id();
        if (id.startsWith("pet_slot_") && !id.equals("pet_slot_pass")) o.petSlotsBought++;
        else if (id.equals("pet_slot_pass")) o.petSlotPass = true;
        else if (id.equals("ring_slot")) o.ringSlotPass = true;
        else if (id.equals("hatch_9x")) o.hatch9x = true;
        else if (id.startsWith("afk_")) o.afkLevel = Math.min(c.afkMax, o.afkLevel + 1);
        else if (id.startsWith("rank:")) o.rank++;
    }

    /** Same seed every season: the only difference between seasons is what the player owns. */
    private static Run run(Cfg c, Archetype a, Owned owned) {
        String key = a.id() + "|" + owned.describe(c);
        return CACHE.computeIfAbsent(key, k -> {
            Run r = new Run(c, a, 1000, 14, 1, owned);
            r.run();
            return r;
        });
    }

    private static double credits(Object rewards) {
        double t = 0;
        if (rewards instanceof List<?> l) {
            for (Object o : l) {
                if (o instanceof Map<?, ?> m && "CREDITS".equalsIgnoreCase(String.valueOf(m.get("type"))) && m.get("amount") instanceof Number x) {
                    t += x.doubleValue();
                }
            }
        }
        return t;
    }

    // ------------------------------------------------------------------ report

    private static void write(File dir, Cfg c, int n, double gg, long cap, List<Item> items,
                              Map<String, List<SeasonRow>> results, Map<String, Double> paid) throws Exception {
        dir.mkdirs();
        try (PrintWriter w = new PrintWriter(new File(dir, "summary.md"), StandardCharsets.UTF_8)) {
            w.println("# Multi-season model (" + n + " seasons of 14 days)");
            w.println();
            w.println("Generated by `gradlew simulate --args=\"seasons " + n + "\"`. Season Jade cap for fixed rewards: " + cap
                    + "; GG waves: " + gg + " a day while online. Same seed every season. Every permanent perk together: "
                    + Format.full(total(items)) + " Jade.");
            w.println();
            w.println("Buying order: " + String.join(", ", items.stream().map(i -> i.id() + " (" + i.price() + ")").toList()));
            w.println();
            w.println("Paid references (one season, regular hours): top rank only P" + Format.compact(paid.get("ranked"))
                    + ", every paid purchase P" + Format.compact(paid.get("premium")) + ".");
            for (var e : results.entrySet()) {
                String[] k = e.getKey().split("\\|");
                List<SeasonRow> rows = e.getValue();
                double first = rows.get(0).prestige();
                w.println();
                w.println("## " + k[0] + " — carry-over: " + k[1]);
                w.println();
                w.println("| Season | Day-14 prestige | vs season 1 | Jade: fixed / finder / GG | Spent | Banked | Owns after the season | Bought |");
                w.println("|---:|---:|---:|---|---:|---:|---|---|");
                for (SeasonRow r : rows) {
                    if (r.season() > 5 && r.season() != 10 && r.season() != 15 && r.season() != 20 && r.season() != n) continue;
                    w.println("| " + r.season() + " | " + Format.compact(r.prestige()) + " | x" + String.format("%.2f", r.prestige() / Math.max(1, first))
                            + " | " + Math.round(r.fixedJade()) + " / " + Math.round(r.finderJade()) + " / " + Math.round(r.ggJade())
                            + " | " + Math.round(r.spent()) + " | " + Math.round(r.banked()) + " | " + r.owned() + " | "
                            + (r.bought().isEmpty() ? "-" : String.join(", ", r.bought())) + " |");
                }
                int all = -1;
                Map<String, Integer> firstOwned = new HashMap<>();
                for (SeasonRow r : rows) for (String b : r.bought()) firstOwned.putIfAbsent(b, r.season());
                long needed = items.stream().filter(it -> !k[1].equals("wipe") || it.keptOnWipe()).count();
                if (firstOwned.size() >= needed) all = firstOwned.values().stream().mapToInt(Integer::intValue).max().orElse(-1);
                w.println();
                w.println("Every " + (k[1].equals("wipe") ? "wipe-proof " : "") + "permanent perk owned after season: "
                        + (all < 0 ? "not within " + n : String.valueOf(all)) + ". Top rank after season: "
                        + firstOwned.getOrDefault("rank:" + c.ranks.get(c.ranks.size() - 1).id(), -1) + ".");
            }
        }
        System.out.println("wrote " + new File(dir, "summary.md"));
    }
}
