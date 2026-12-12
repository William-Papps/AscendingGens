package com.abyssalgens.sim;

import com.abyssalgens.util.Format;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Diagnostics: plays one archetype (seed 1000) up to an hour, then shows what every owned enchant contributes to the
 * income of its tool (the action's main reward with the enchant removed vs. kept) and the estimated prestige rate.
 * Finds dominant or useless enchants at a stage.
 *
 *   gradlew simulate --args="probe competitive 98.5 [config]"
 */
public final class Probe {

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("prices")) { prices(args.length > 1 ? args[1] : "src/main/resources"); return; }
        String id = args.length > 0 ? args[0] : "competitive";
        double hour = args.length > 1 ? Double.parseDouble(args[1]) : 24;
        String config = args.length > 2 ? args[2] : "src/main/resources";
        Cfg c = new Cfg(new File(config));
        Archetype a = Archetype.all().stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
        Run r = new Run(c, a, 1000, hour / 24.0, 1);
        r.run();
        Player pl = r.pl;
        System.out.printf(Locale.ROOT, "%s at hour %.1f: P%s%n", id, hour, Format.full(pl.prestige));
        double rate0 = r.rate(true);
        for (String mode : List.of("pickaxe", "hoe", "rod")) {
            int main = mode.equals("pickaxe") ? Model.TOKENS : mode.equals("hoe") ? Model.XP : Model.PEARLS;
            double base = r.m.action(pl, mode, false, a.activeHours() * 60).amount()[main];
            System.out.printf(Locale.ROOT, "%n%s (main reward %s per action %s)%n", mode, Model.R[main], Format.compact(base));
            List<String[]> rows = new ArrayList<>();
            for (Cfg.Ench e : c.enchants.get(mode)) {
                int lv = pl.lvl(e.id());
                if (lv <= 0) continue;
                pl.ench.put(e.id(), 0);
                double without = r.m.action(pl, mode, false, a.activeHours() * 60).amount()[main];
                double rate = r.rateWith(true, true, true);
                pl.ench.put(e.id(), lv);
                double share = base > 0 ? 1 - without / base : 0;
                rows.add(new String[]{e.id(), e.kind(), String.valueOf(lv), String.format(Locale.ROOT, "%.1f%%", share * 100),
                        String.format(Locale.ROOT, "%+.1f%%", rate0 > 0 ? (rate / rate0 - 1) * 100 : 0), String.valueOf(share)});
            }
            rows.sort((x, y) -> Double.compare(Double.parseDouble(y[5]), Double.parseDouble(x[5])));
            System.out.println("  enchant              kind          level  income-without  prestige-rate-without");
            for (String[] row : rows) System.out.printf(Locale.ROOT, "  %-20s %-13s %5s  -%-13s  %s%n", row[0], row[1], row[2], row[3], row[4]);
        }
        if (pl.asc != null) {
            System.out.println();
            System.out.println("AscendingGens factors: money x" + Format.compact(pl.asc.factor("money")) + ", tokens x"
                    + Format.compact(pl.asc.factor("tokens")) + ", xp x" + Format.compact(pl.asc.factor("xp")) + ", generator_value x"
                    + Format.compact(pl.asc.factor("generator_value")) + ", proc_chance x" + Format.compact(pl.asc.factor("proc_chance")));
        }
    }

    /** Every enchant: unlock prestige, price of level 1 and of every level, in "prestiges' worth of Tokens" at unlock. */
    static void prices(String config) {
        Cfg c = new Cfg(new File(config));
        System.out.println("mode     enchant               unlockP   lvl1/prestige   all/prestige");
        for (String mode : List.of("pickaxe", "hoe", "rod")) {
            for (Cfg.Ench e : c.enchants.get(mode)) {
                long p = Math.max(1, e.prestige());
                double perPrestige = c.curve.tokenCurve().range(p, 1);
                System.out.printf(Locale.ROOT, "%-8s %-20s %8d   %12.3g   %12.3g%n", mode, e.id(), e.prestige(),
                        e.price(0, 1) / perPrestige, e.price(0, e.max()) / perPrestige);
            }
        }
    }
}
