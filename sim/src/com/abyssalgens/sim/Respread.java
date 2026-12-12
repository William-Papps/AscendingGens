package com.abyssalgens.sim;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Economy overhaul: rewrites the unlock prestiges (and selector rewards) in the plugin configs from a few formula
 * parameters, so the whole ladder can be re-tuned and reproduced:  gradlew simulate --args="respread"
 *
 * <p>Unlock k of K: round(first x k^q), q = ln(last / first) / ln(K) -> a power curve that puts many unlocks early and
 * spreads the rest evenly in log-space up to `last`. Every number is rounded to 2-3 significant figures.
 */
public final class Respread {

    // ---- the tuning knobs (documented in docs/ECONOMY_REDESIGN.md) ----
    static final double ORE_FIRST = 10, ORE_LAST = 800_000, ORE_GROWTH = 1.5;
    static final double FISH_FIRST = 8, FISH_LAST = 800_000, FISH_GROWTH = 1.42;
    static final double GEN_FIRST = 3, GEN_LAST = 900_000;
    static final int GEN_FREE = 3;
    static final double EGG_FIRST = 50, EGG_LAST = 700_000;
    static final double RING_FIRST = 120, RING_LAST = 800_000;

    // ---- enchant prices (reprice): maxing an enchant that unlocks at P >= REPRICE_FROM costs about this many
    // prestiges' worth of Tokens at its unlock prestige (level 1 stays cheap; the levels are a real Token decision)
    static final long REPRICE_FROM = 150;
    static final double REPRICE_PRESTIGES = 40;

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("reprice")) {
            reprice(Path.of(args.length > 1 ? args[1] : "src/main/resources"));
            return;
        }
        Path res = Path.of(args.length > 0 ? args[0] : "src/main/resources");
        selectors(res.resolve("selectors.yml"));
        generators(res.resolve("generators.yml"));
        pets(res.resolve("pets.yml"));
        rings(res.resolve("rings.yml"));
        System.out.println("Respread done: " + res);
    }

    /**
     * Rewrites `cost:` of every enchant unlocking at REPRICE_FROM or later (the enchant list only, not `migration:`),
     * keeping max and growth: cost = REPRICE_PRESTIGES x Tokens of one prestige at the unlock / price multiplier of
     * all levels. The prestige curve is read from gameplay.yml, so reprice after re-fitting the curve.
     */
    static void reprice(Path res) throws IOException {
        Cfg c = new Cfg(res.toFile());
        Path file = res.resolve("enchants.yml");
        List<String> lines = new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8));
        java.util.Map<String, Cfg.Ench> byId = new java.util.HashMap<>();
        for (String mode : Cfg.MODES) for (Cfg.Ench e : c.enchants.get(mode)) byId.put(e.id(), e);
        Pattern id = Pattern.compile("^  - \\{id: ([a-z_]+),");
        Pattern cost = Pattern.compile("cost: [0-9.Ee+\\-]+");
        int changed = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith("migration:")) break;
            Matcher m = id.matcher(lines.get(i));
            if (!m.find()) continue;
            Cfg.Ench e = byId.get(m.group(1));
            if (e == null || e.prestige() < REPRICE_FROM) continue;
            double unit = e.price(0, e.max()) / Math.max(1e-300, e.cost());           // price of every level per unit of cost
            double target = REPRICE_PRESTIGES * c.curve.tokenCurve().range(e.prestige(), 1);
            String v = String.format(Locale.ROOT, "%.2E", target / unit).replace("E+0", "E+");
            Matcher cm = cost.matcher(lines.get(i));
            if (!cm.find()) continue;
            lines.set(i, cm.replaceFirst("cost: " + v));
            changed++;
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
        System.out.println("Repriced " + changed + " enchants in " + file);
    }

    static long unlock(int k, int big, double first, double last) {
        if (k <= 0) return 0;
        // geometric spacing: the same number of unlocks in every x10 of prestige, so each ladder grows like a power of
        // prestige (a power-curve spacing packs more unlocks into every later decade and makes income run away)
        if (big <= 1) return nice(last);
        return nice(first * Math.pow(last / first, (k - 1) / (double) (big - 1)));
    }

    static long nice(double v) {
        if (v < 100) return Math.round(v);
        double mag = Math.pow(10, Math.floor(Math.log10(v)) - 1);
        return Math.round(Math.round(v / mag) * mag);
    }

    static String num(double v) {
        if (v >= 1e6) return String.format(Locale.ROOT, "%.3G", v).replace("E+0", "E+").replace("E+", "E+");
        double mag = Math.pow(10, Math.floor(Math.log10(Math.max(1e-9, v))) - 2);
        double r = Math.round(v / mag) * mag;
        String s = String.format(Locale.ROOT, "%.4f", r);
        s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }

    private static void selectors(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        String section = null;
        int idx = 0;
        Pattern entry = Pattern.compile("^  ([a-z_]+): \\{(.*)prestige: \\d+, rewards: \\{(.*)}}\\s*$");
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            if (line.matches("^(ore|crop|fish):\\s*$")) {
                section = line.replace(":", "").trim();
                idx = 0;
                out.add(line);
                continue;
            }
            Matcher m = entry.matcher(line);
            if (section != null && m.matches()) {
                int i = idx++;
                String rewards;
                long p;
                switch (section) {
                    case "ore" -> {
                        p = unlock(i, 37, ORE_FIRST, ORE_LAST);
                        rewards = "TOKENS: " + num(5 * Math.pow(ORE_GROWTH, i)) + ", XP: " + num(0.25 * Math.pow(ORE_GROWTH, i));
                    }
                    case "crop" -> {
                        p = unlock(i, 37, ORE_FIRST, ORE_LAST);
                        rewards = "XP: " + num(2 * Math.pow(ORE_GROWTH, i)) + ", TOKENS: " + num(0.4 * Math.pow(ORE_GROWTH, i));
                    }
                    default -> {
                        p = unlock(i, 44, FISH_FIRST, FISH_LAST);
                        rewards = "PEARLS: " + num(Math.pow(FISH_GROWTH, i));
                    }
                }
                out.add("  " + m.group(1) + ": {" + m.group(2) + "prestige: " + p + ", rewards: {" + rewards + "}}");
                continue;
            }
            out.add(line);
        }
        Files.write(file, out, StandardCharsets.UTF_8);
    }

    private static void generators(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        int idx = 0;
        Pattern p = Pattern.compile("^(  - \\{name: .*prestige: )\\d+(}\\s*)$");
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            Matcher m = p.matcher(line);
            if (m.matches()) {
                int i = idx++;
                long pre = i < GEN_FREE ? 0 : unlock(i - GEN_FREE + 1, 75 - GEN_FREE, GEN_FIRST, GEN_LAST);
                out.add(m.group(1) + pre + m.group(2).trim());
            } else out.add(line);
        }
        Files.write(file, out, StandardCharsets.UTF_8);
    }

    private static void pets(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        int idx = 0;
        boolean eggs = false;
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            if (line.startsWith("eggs:")) eggs = true;
            else if (!line.isEmpty() && !line.startsWith(" ") && !line.startsWith("#")) eggs = line.startsWith("eggs:");
            if (eggs && line.matches("^    prestige: \\d+\\s*$")) {
                out.add("    prestige: " + unlock(idx++, 12, EGG_FIRST, EGG_LAST));
            } else out.add(line);
        }
        Files.write(file, out, StandardCharsets.UTF_8);
    }

    private static void rings(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        int idx = 0;
        Pattern p = Pattern.compile("^  - \\{prestige: \\d+}(.*)$");
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            Matcher m = p.matcher(line);
            if (m.matches()) out.add("  - {prestige: " + unlock(idx++, 17, RING_FIRST, RING_LAST) + "}" + m.group(1).replaceAll("#.*", "# zone " + idx));
            else out.add(line);
        }
        Files.write(file, out, StandardCharsets.UTF_8);
    }
}
