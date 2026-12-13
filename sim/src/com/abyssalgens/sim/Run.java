package com.abyssalgens.sim;

import com.abyssalgens.economy.GenEconomy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** One simulated player over the season. */
final class Run {

    static final double DT = 30;              // seconds per step
    static final double BUY_EVERY = 300;      // purchase decisions every 5 simulated minutes
    static final double EARLY_BUY_UNTIL = 7200;   // ... but every step during the first 2 hours of play
    static final long PRESTIGE_LIMIT = 50_000_000L;
    /** SIM_TRACE=fromHour,toHour prints every purchase in that window (diagnostics). */
    static final double[] TRACE = System.getenv("SIM_TRACE") == null ? null
            : java.util.Arrays.stream(System.getenv("SIM_TRACE").split(",")).mapToDouble(Double::parseDouble).toArray();

    final Model m;
    final Cfg c;
    final Player pl;
    final Archetype a;
    final Random rng;
    final double days;
    final double effScale;

    double t;
    double mineShare = 0.5;          // share of non-fishing time spent mining (the rest farming)
    double recentRate = 0;           // prestiges per second (EMA)
    final List<double[]> hourly = new ArrayList<>();   // per hour: see HOURLY_COLUMNS
    final Map<String, Double> exhausted = new LinkedHashMap<>();
    final List<double[]> purchasesLog = new ArrayList<>(); // {time, kind, deltaShare}
    double lastMeaningful = 0, onlineSinceMeaningful = 0;
    final List<Double> gaps = new ArrayList<>();
    final double[] earnedBy = new double[6]; // share of the three prestige currencies by source: mine, farm, fish, gens, afk
    final double[][] earnedSrc = new double[5][6]; // [reward][source]
    final double[] earnedCur = new double[5];

    static final String[] HOURLY_COLUMNS = {"hour", "prestige", "money", "tokens", "xp", "pearls", "shards",
            "multi_money", "multi_tokens", "multi_xp", "multi_pearls", "gens", "gen_slots", "best_gen", "overclock",
            "enchant_levels", "tool_levels", "pet_multi", "armor_levels", "ring_tokens", "prestige_per_min",
            "money_per_s", "tokens_per_s_mine", "xp_per_s_farm", "pearls_per_s_fish"};

    Run(Cfg c, Archetype a, long seed, double days, double effScale) { this(c, a, seed, days, effScale, null); }

    /** A run that starts with these permanent store perks (multi-season model); null = the archetype's own set. */
    Run(Cfg c, Archetype a, long seed, double days, double effScale, Owned owned) {
        this.c = c;
        this.m = new Model(c);
        this.a = a;
        this.pl = owned == null ? new Player(a, c) : new Player(a, c, owned.copy());
        this.rng = new Random(seed);
        this.days = days;
        this.effScale = effScale;
        if (c.asc != null) pl.asc = new Ascension(c.asc, seed, a.luck());
    }

    // ------------------------------------------------------------------ main loop

    long stopAt = 0;

    /** First-session checkpoints (seconds of play): 1, 5, 15, 30 minutes, 1 and 3 hours. */
    static final double[] EARLY = {60, 300, 900, 1800, 3600, 10800};
    int earlyIdx;
    /** {prestige, purchases, gens owned, enchant levels, longest wait between purchases so far (s), realm index} */
    final List<double[]> early = new ArrayList<>();
    private double lastPurchaseT = 0, longestWait = 0, onlineT = 0;

    private double[] earlySnapshot() {
        int lv = 0;
        for (int v : pl.ench.values()) lv += v;
        double wait = Math.max(longestWait, onlineT - lastPurchaseT);
        return new double[]{pl.prestige, pl.purchases, m.gensOwned(pl), lv, wait, pl.asc == null ? 0 : pl.asc.realmIndex};
    }
    double reachedAt = -1;

    void run() {
        double end = days * 86400;
        double nextBuy = 0, nextHour = 0;
        while (t < end) {
            double s = t % 86400;
            boolean away = a.away((int) (t / 86400));
            boolean active = !away && s < a.activeHours() * 3600;
            boolean afk = !away && !active && s < (a.activeHours() + a.afkHours()) * 3600;
            if (t >= nextHour) {
                record();
                nextHour += 3600;
            }
            if (active || afk) {
                while (earlyIdx < EARLY.length && onlineT >= EARLY[earlyIdx]) { early.add(earlySnapshot()); earlyIdx++; }
                step(active, s);
                // a new player prestiges as soon as the game offers it, before shopping (first 2 hours of play)
                if (onlineT < EARLY_BUY_UNTIL) prestige();
                if (t >= nextBuy) {
                    buy();
                    // new players shop constantly: every step for their first two hours of play, then every 5 minutes
                    nextBuy = t + (onlineT < EARLY_BUY_UNTIL ? DT : BUY_EVERY);
                }
                prestige();
                if (stopAt > 0 && pl.prestige >= stopAt) { reachedAt = t; return; }
                onlineSinceMeaningful += DT;
                onlineT += DT;
            }
            t += DT;
        }
        record();
    }

    private void step(boolean active, double s) {
        double session = (active ? a.activeHours() : a.afkHours()) * 60;
        double fishWindow = a.fishShare() * 3600;
        String mode;
        if ((s % 3600) < fishWindow) mode = "rod";
        else mode = rng.nextDouble() < mineShare ? "pickaxe" : "hoe";
        boolean passive = !active;
        if (pl.asc != null) { pl.asc.activeNow = active; pl.asc.now = t; }
        Model.Action act = m.action(pl, mode, passive, session);
        double aps = m.actionRate(pl, mode, passive) * (active ? effScale : 1);
        double n = aps * DT;
        double[] w = {vw[0], vw[1], 0, vw[2]};
        int src = passive && !mode.equals("rod") ? 4 : mode.equals("pickaxe") ? 0 : mode.equals("hoe") ? 1 : 2;
        for (int r = 0; r < 5; r++) {
            double g = act.amount()[r] * n;
            add(r, g);
            earnedCur[r] += g;
            earnedSrc[r][src] += g;
        }
        pl.keysPerHourCommon = 0.9 * pl.keysPerHourCommon + 0.1 * act.keys() * aps * 3600;
        // multi-season counters: milestone stats and Credit Finder Jade (expected value)
        if (mode.equals("pickaxe")) pl.blocksMined += n * Math.max(1, act.blocks());
        else if (mode.equals("hoe")) pl.cropsHarvested += n * Math.max(1, act.blocks());
        else pl.fishCaught += n;
        pl.jadeFound += act.credits() * n;
        if (mode.equals("pickaxe")) findRings(n);
        double gm = m.genPerSecond(pl) * DT;
        pl.money += gm;
        if (pl.asc != null) {
            // auto-roll uses one stored roll per interval while online
            double autoRolls = DT * 20.0 / Math.max(1, c.asc.runes.autoRollIntervalTicks());
            pl.asc.onActions(mode, passive, n, act.blocks(), act.procs(), autoRolls);
            pl.asc.onGenerators(pl.gens, (int) Math.max(1, Math.round(DT / c.genInterval)), gm);
        }
        earnedCur[Model.MONEY] += gm;
        earnedSrc[Model.MONEY][3] += gm;
    }

    private void add(int r, double v) {
        if (!(v > 0) || Double.isInfinite(v)) return;
        switch (r) {
            case Model.MONEY -> pl.money += v;
            case Model.TOKENS -> pl.tokens += v;
            case Model.PEARLS -> pl.pearls += v;
            case Model.XP -> pl.xp += v;
            case Model.SHARDS -> pl.shards += v;
            default -> { }
        }
    }

    // ------------------------------------------------------------------ rings / pets

    private void findRings(double actions) {
        double expected = actions / c.ringFind * a.luck();
        int found = (int) Math.floor(expected);
        if (rng.nextDouble() < expected - found) found++;
        int zone = m.ringZone(pl.prestige);
        int zones = Math.max(1, c.ringZones.size());
        double f = zones <= 1 ? 0 : zone / (double) (zones - 1);
        double lo = c.ringMinFirst * Math.pow(c.ringMinLast / c.ringMinFirst, f);
        double hi = Math.max(lo, c.ringMaxFirst * Math.pow(c.ringMaxLast / c.ringMaxFirst, f));
        for (int i = 0; i < Math.min(found, 200); i++) {
            String type = Model.R[rng.nextInt(5)];
            double u = Math.pow(rng.nextDouble(), c.ringCurve);
            if (a.luck() > 1) u = Math.max(u, Math.pow(rng.nextDouble(), c.ringCurve));
            double roll = lo + (hi - lo) * u;
            double[] list = pl.rings.computeIfAbsent(type, k -> new double[0]);
            int keep = (c.ringMaxStars + 1) * 2;
            double[] next = Arrays.copyOf(list, list.length + 1);
            next[list.length] = roll;
            Arrays.sort(next);
            // best first
            for (int x = 0; x < next.length / 2; x++) { double tmp = next[x]; next[x] = next[next.length - 1 - x]; next[next.length - 1 - x] = tmp; }
            pl.rings.put(type, Arrays.copyOf(next, Math.min(next.length, keep)));
        }
        // slots: the reward types that matter most (Tokens, Money, XP, Pearls, then Shards)
        pl.ringSlots.clear();
        String[] order = {"TOKENS", "MONEY", "XP", "PEARLS", "SHARDS"};
        for (int i = 0; i < Math.min(order.length, m.ringSlotCount(pl)); i++) pl.ringSlots.put(order[i], 1);
    }

    private void hatch(double budget) {
        Cfg.Egg egg = null;
        int ei = -1;
        for (int i = 0; i < c.eggs.size(); i++) if (c.eggs.get(i).prestige() <= pl.prestige) { egg = c.eggs.get(i); ei = i; }
        if (egg == null || egg.price() <= 0) return;
        double n = Math.floor(budget / egg.price());
        if (n < 1) return;
        pl.pearls -= n * egg.price();
        double total = 0;
        for (double[] p : egg.pets()) total += p[0];
        if (n <= 300) {
            for (int k = 0; k < n; k++) {
                double r = rng.nextDouble() * total;
                for (int j = 0; j < egg.pets().size(); j++) {
                    double[] p = egg.pets().get(j);
                    double ch = p[0] * (j == egg.pets().size() - 1 ? a.luck() : 1);
                    r -= ch;
                    if (r < 0 || j == egg.pets().size() - 1) { pl.pets.merge(ei + ":" + j + ":0", 1.0, Double::sum); break; }
                }
            }
        } else {
            for (int j = 0; j < egg.pets().size(); j++) {
                double[] p = egg.pets().get(j);
                double ch = p[0] * (j == egg.pets().size() - 1 ? a.luck() : 1);
                pl.pets.merge(ei + ":" + j + ":0", n * ch / total, Double::sum);
            }
        }
        forgeAndEquip();
    }

    private void forgeAndEquip() {
        int maxLevel = c.forgeMult.length - 1;
        for (int lvl = 0; lvl < maxLevel; lvl++) {
            for (String key : new ArrayList<>(pl.pets.keySet())) {
                if (!key.endsWith(":" + lvl)) continue;
                double cnt = pl.pets.get(key);
                double up = Math.floor(cnt / c.forgeCost);
                if (up < 1) continue;
                pl.pets.put(key, cnt - up * c.forgeCost);
                String next = key.substring(0, key.lastIndexOf(':')) + ":" + (lvl + 1);
                pl.pets.merge(next, up, Double::sum);
            }
        }
        // equip the best pets
        List<double[]> owned = new ArrayList<>();
        for (Map.Entry<String, Double> e : pl.pets.entrySet()) {
            if (e.getValue() < 1) continue;
            String[] k = e.getKey().split(":");
            double v = c.eggs.get(Integer.parseInt(k[0])).pets().get(Integer.parseInt(k[1]))[1] * c.forgeMult[Integer.parseInt(k[2])];
            owned.add(new double[]{v, Math.floor(e.getValue())});
        }
        owned.sort((x, y) -> Double.compare(y[0], x[0]));
        int slots = m.petSlots(pl);
        double bonus = 0;
        int k = 0;
        for (double[] o : owned) {
            int take = (int) Math.min(slots, o[1]);
            for (int j = 0; j < take; j++, k++) {
                double w = c.petSlotWeights.isEmpty() ? 1 : c.petSlotWeights.get(Math.min(k, c.petSlotWeights.size() - 1));
                bonus += w * (o[0] - 1);
            }
            slots -= take;
            if (slots <= 0) break;
        }
        pl.petMultiCache = 1 + bonus * (1 + c.petPowerPer * pl.petPower / 100.0);
    }

    // ------------------------------------------------------------------ prestige

    private void prestige() {
        long n = m.affordable(pl, PRESTIGE_LIMIT);
        if (n <= 0) {
            recentRate *= 0.999;
            return;
        }
        double[] cost = m.prestigeCost(pl.prestige, n);
        long before = pl.prestige;
        pl.money -= cost[0];
        pl.tokens -= cost[1];
        pl.xp -= cost[2];
        pl.prestige += n;
        if (pl.asc != null) pl.asc.onPrestige(before, pl.prestige);
        long pts = (pl.prestige / c.pointsEvery - before / c.pointsEvery) * c.pointsReward;
        pl.points += pts;
        recentRate = 0.98 * recentRate + 0.02 * (n / DT);
        // a new ore / crop / egg / gen tier is a "meaningful" moment
        if (m.tierNumber("pickaxe", pl.prestige) != m.tierNumber("pickaxe", before)
                || m.bestGen(pl.prestige) != m.bestGen(before)) meaningful();
    }

    private void meaningful() {
        if (onlineSinceMeaningful > 0) gaps.add(onlineSinceMeaningful);
        onlineSinceMeaningful = 0;
    }

    // ------------------------------------------------------------------ purchase decisions

    /** Value of each currency in "prestiges": 1 / cost of one prestige right now (0 if free). */
    double[] weights() {
        long b = Math.max(1, (long) (recentRate * 600));
        double[] cost = m.prestigeCost(pl.prestige, b);
        double[] w = new double[5];
        for (int i = 0; i < 3; i++) {
            int r = i == 0 ? Model.MONEY : i == 1 ? Model.TOKENS : Model.XP;
            w[r] = cost[i] > 0 ? b / cost[i] : 0;
        }
        return w;
    }

    /**
     * Estimated prestiges per online second. Money comes from generators in parallel; Tokens (mostly mining) and
     * XP (mostly farming) share playing time, so the player splits that time optimally between the two.
     * Also updates mineShare (how the simulated player splits their time).
     */
    /** Cached incomes: {tokens while mining, xp while mining, tokens while farming, xp while farming, money}. */
    private final double[] inc = new double[5];
    private double[] costCache;

    private void incomes(double[] out, boolean mine, boolean farm, boolean money) {
        double online = Math.max(1e-9, a.activeHours() + a.afkHours());
        double actW = a.activeHours() / online, afkW = a.afkHours() / online;
        double ses = a.activeHours() * 60, sesA = a.afkHours() * 60;
        double share = 1 - a.fishShare();
        if (mine) {
            Model.Action mA = m.action(pl, "pickaxe", false, ses), mP = m.action(pl, "pickaxe", true, sesA);
            double rm = m.actionRate(pl, "pickaxe", false) * effScale, pm = m.actionRate(pl, "pickaxe", true);
            out[0] = share * (actW * mA.amount()[Model.TOKENS] * rm + afkW * mP.amount()[Model.TOKENS] * pm);
            out[1] = share * (actW * mA.amount()[Model.XP] * rm + afkW * mP.amount()[Model.XP] * pm);
        }
        if (farm) {
            Model.Action fA = m.action(pl, "hoe", false, ses), fP = m.action(pl, "hoe", true, sesA);
            double rf = m.actionRate(pl, "hoe", false) * effScale, pf = m.actionRate(pl, "hoe", true);
            out[2] = share * (actW * fA.amount()[Model.TOKENS] * rf + afkW * fP.amount()[Model.TOKENS] * pf);
            out[3] = share * (actW * fA.amount()[Model.XP] * rf + afkW * fP.amount()[Model.XP] * pf);
        }
        if (money) out[4] = m.genPerSecond(pl);
    }

    double rate(boolean setShare) {
        long b = Math.max(1, (long) (recentRate * 600));
        costCache = m.prestigeCost(pl.prestige, b);
        incomes(inc, true, true, true);
        return rateFrom(inc, setShare);
    }

    /** Rate with only some incomes recomputed (the rest from the cache). */
    double rateWith(boolean mine, boolean farm, boolean money) {
        double[] tmp = inc.clone();
        incomes(tmp, mine, farm, money);
        return rateFrom(tmp, false);
    }

    private double rateFrom(double[] in, boolean setShare) {
        long b = Math.max(1, (long) (recentRate * 600));
        double[] cost = costCache;
        double tm = in[0], xm = in[1], tf = in[2], xf = in[3], money = in[4];
        double bestT = Double.MAX_VALUE, bestF = 0.5;
        for (int i = 0; i <= 20; i++) {
            double f = i / 20.0;
            double tok = f * tm + (1 - f) * tf, xp = f * xm + (1 - f) * xf;
            double time = Math.max(cost[1] > 0 ? cost[1] / Math.max(1e-300, tok) : 0, cost[2] > 0 ? cost[2] / Math.max(1e-300, xp) : 0);
            if (time < bestT) { bestT = time; bestF = f; }
        }
        double moneyTime = cost[0] > 0 ? cost[0] / Math.max(1e-300, money) : 0;
        double total = Math.pow(Math.pow(Math.min(1e70, moneyTime), 4) + Math.pow(Math.min(1e70, bestT), 4), 0.25);
        if (setShare) {
            mineShare = Math.max(0.25, Math.min(0.75, bestF));
            // value weights: 1 / (cost of one prestige), scaled by how much each currency is holding prestige back
            double tok = bestF * tm + (1 - bestF) * tf, xp = bestF * xm + (1 - bestF) * xf;
            double tT = cost[1] > 0 ? cost[1] / Math.max(1e-300, tok) : 0, tX = cost[2] > 0 ? cost[2] / Math.max(1e-300, xp) : 0;
            double tMax = Math.max(1e-300, Math.max(moneyTime, Math.max(tT, tX)));
            vw[0] = cost[0] > 0 ? b / cost[0] * Math.max(0.05, Math.pow(Math.min(1, moneyTime / tMax), 2)) : 0;
            vw[1] = cost[1] > 0 ? b / cost[1] * Math.max(0.05, Math.pow(Math.min(1, tT / tMax), 2)) : 0;
            vw[2] = cost[2] > 0 ? b / cost[2] * Math.max(0.05, Math.pow(Math.min(1, tX / tMax), 2)) : 0;
        }
        return b / Math.max(1e-300, total);
    }

    /** Bottleneck-weighted value of a set of incomes (prestige-equivalents per second), at the current time split. */
    private final double[] vw = new double[3];

    private double value(double[] in) {
        double tok = mineShare * in[0] + (1 - mineShare) * in[2], xp = mineShare * in[1] + (1 - mineShare) * in[3];
        return vw[0] * in[4] + vw[1] * tok + vw[2] * xp;
    }

    private double valueWith(boolean mine, boolean farm, boolean money) {
        double[] tmp = inc.clone();
        incomes(tmp, mine, farm, money);
        return value(tmp);
    }

    record Cand(int currency, double cost, Runnable apply, Runnable revert, String kind, int mask) {}

    void buy() {
        // pearls, shards and prestige points have one obvious use each
        spendPearls();
        spendShards();
        spendPoints();
        buyRodEnchants();
        if (pl.asc != null) ascend();
        double genLevels0 = genLevels();
        double r0 = rate(true);
        for (int iter = 0; iter < 30; iter++) {
            List<Cand> cands = candidates();
            if (cands.isEmpty()) break;
            double v0 = value(inc);
            Cand best = null;
            double bestPay = Double.MAX_VALUE, bestGain = 0;
            for (Cand k : cands) {
                if (k.mask() == 0) continue;
                k.apply().run();
                double v1 = valueWith((k.mask() & 1) != 0, (k.mask() & 2) != 0, (k.mask() & 4) != 0);
                k.revert().run();
                double gain = v1 - v0;
                if (!(gain > 0)) continue;
                double lost = (k.currency() == Model.MONEY ? vw[0] : vw[1]) * k.cost();
                double pay = lost / gain;
                if (pay < bestPay) { bestPay = pay; best = k; bestGain = gain; }
            }
            if (best == null) break;
            // an inefficient player sometimes buys something random instead
            if (rng.nextDouble() > a.efficiency()) best = cands.get(rng.nextInt(cands.size()));
            else if (bestPay > a.payback()) break;
            if (!pay(best.currency(), best.cost())) break;
            best.apply().run();
            pl.purchases++;
            longestWait = Math.max(longestWait, onlineT - lastPurchaseT);
            lastPurchaseT = onlineT;
            double r1 = rate(true);
            if (TRACE != null && t / 3600 >= TRACE[0] && t / 3600 <= TRACE[1]) {
                System.out.printf(java.util.Locale.ROOT, "%s h%.2f P%d %s cost %.3g %s pay %.0fs rate %+.1f%%%n", a.id(), t / 3600, pl.prestige,
                        best.kind(), best.cost(), best.currency() == Model.MONEY ? "money" : "tokens", bestPay, r0 > 0 ? (r1 - r0) / r0 * 100 : 0);
            }
            if (r0 > 0 && (r1 - r0) / r0 >= 0.02) meaningful();
            purchasesLog.add(new double[]{t, best.kind().hashCode(), r0 > 0 ? (r1 - r0) / r0 : 0});
            r0 = r1;
        }
        if (pl.asc != null) pl.asc.onGeneratorUpgrades(genLevels() - genLevels0);
    }

    /** Generator levels owned (amount x tier): its growth feeds the Dao of Creation like GeneratorEvent upgrades. */
    private double genLevels() {
        double v = 0;
        for (int i = 0; i < pl.gens.length; i++) v += pl.gens[i] * (double) (i + 1);
        return v;
    }

    // ------------------------------------------------------------------ AscendingGens decisions

    private int ascCycle;
    private int ownedSeen = -1;

    /**
     * Every purchase cycle: roll all stored runes, claim Collection Log milestones, obtain bloodlines / companions
     * with essence, buy rune upgrades with a fixed Token share, spend star points, and (hourly or after a new entry)
     * choose the active bloodline / companions / artefacts that raise the estimated prestige rate most.
     */
    private void ascend() {
        Ascension x = pl.asc;
        x.now = t;
        int evolved = 0;
        for (String en : c.asc.techniqueEnchants) if (pl.lvl(en) > 0) evolved++;
        x.evolvedTechniques = evolved;
        x.claimMilestones();
        if (a.minimalSystems()) return;     // auto-roll and milestone claims only
        x.roll(x.runes.rolls);
        x.spendEssence();
        double spent = x.buyRuneUpgrades(pl.tokens * RUNE_TOKEN_SHARE);
        pl.tokens -= spent;
        rate(true);
        spendStars(x);
        int owned = x.bloodlines.level.size() + x.companions.level.size() + x.artefacts.level.size() + x.realmIndex * 100;
        if (owned != ownedSeen || ascCycle++ % 12 == 0) {
            ownedSeen = owned;
            for (Object[] sys : x.collections()) choose(x, (com.ascendinggens.collect.CollectionCore.Config) sys[0],
                    (com.ascendinggens.collect.CollectionCore.State) sys[1], (String) sys[2]);
        }
    }

    /** Share of the Token balance offered to rune upgrades each cycle (they pay back only through runes). */
    static final double RUNE_TOKEN_SHARE = 0.03;

    /** Stats with no direct income value, in the order a player would favour them when nothing else helps. */
    private static final List<String> INDIRECT = List.of("rune_luck", "rune_energy", "essence_find", "mutation_chance", "mirror_chance");

    private void spendStars(Ascension x) {
        var sc = c.asc.stars;
        for (int guard = 0; guard < 50; guard++) {
            if (com.ascendinggens.constellation.ConstellationCore.available(sc, x.stars, pl.prestige) <= 0) return;
            double v0 = value(inc);
            String best = null;
            double bestGain = 0;
            for (var p : sc.paths()) {
                int n = x.stars.stars(p.key());
                if (com.ascendinggens.constellation.ConstellationCore.buy(sc, x.stars, p.key(), pl.prestige) != null) continue;
                x.refresh();
                double gain = (valueWith(true, true, true) - v0) / p.costs().get(n);
                x.stars.stars.put(p.key(), n);
                x.refresh();
                if (gain > bestGain) { bestGain = gain; best = p.key(); }
            }
            if (best == null) {
                for (String stat : INDIRECT) for (var p : sc.paths()) {
                    if (best == null && p.stat().equals(stat) && x.stars.stars(p.key()) < p.costs().size()
                            && com.ascendinggens.constellation.ConstellationCore.available(sc, x.stars, pl.prestige) >= p.costs().get(x.stars.stars(p.key()))) best = p.key();
                }
            }
            if (best == null || com.ascendinggens.constellation.ConstellationCore.buy(sc, x.stars, best, pl.prestige) != null) return;
            x.refresh();
            rate(true);
        }
    }

    /** Fills the collection's active slots greedily by estimated value (indirect stats as a tie-breaker). */
    private void choose(Ascension x, com.ascendinggens.collect.CollectionCore.Config cc,
                        com.ascendinggens.collect.CollectionCore.State st, String feature) {
        if (!x.unlocked(feature)) return;
        int slots = x.slots(cc);
        st.active.clear();
        x.refresh();
        rate(true);
        while (st.active.size() < slots) {
            double v0 = value(inc);
            String best = null;
            double bestGain = 0;
            for (String k : st.level.keySet()) {
                if (st.active.contains(k)) continue;
                st.active.add(k);
                x.refresh();
                double gain = valueWith(true, true, true) - v0;
                st.active.remove(k);
                x.refresh();
                if (gain > bestGain) { bestGain = gain; best = k; }
            }
            if (best == null) {
                for (String stat : INDIRECT) for (String k : st.level.keySet()) {
                    var e = cc.get(k);
                    if (best == null && !st.active.contains(k) && e != null && (e.stats().containsKey(stat) || !e.ability().isEmpty())) best = k;
                }
                if (best == null) for (String k : st.level.keySet()) if (best == null && !st.active.contains(k)) best = k;
            }
            if (best == null) break;
            st.active.add(best);
            x.refresh();
            rate(true);
        }
    }

    /**
     * Enchants whose payout only reaches prestige indirectly (Pearls -> pets / island, Shards -> armor, crate keys ->
     * potions) get a fixed share of the Token budget each cycle, spent on the best payout per Token in that group.
     */
    private void buyRodEnchants() {
        indirect(0.06, "rod", Model.PEARLS, e -> true);
        indirect(0.03, "pickaxe", Model.PEARLS, e -> e.kind().equals("DISCOVERY") && "PEARLS".equals(e.reward()));
        indirect(0.06, "pickaxe", Model.SHARDS, e -> "SHARDS".equals(e.reward()));
        indirect(0.03, "hoe", Model.SHARDS, e -> "SHARDS".equals(e.reward()));
        indirect(0.02, "pickaxe", -1, e -> e.kind().equals("KEY_FINDER"));
        indirect(0.02, "hoe", -1, e -> e.kind().equals("KEY_FINDER"));
    }

    private double indirectValue(String mode, int reward) {
        Model.Action act = m.action(pl, mode, false, 60);
        double rate = m.actionRate(pl, mode, false);
        return (reward < 0 ? act.keys() : act.amount()[reward]) * rate;
    }

    private void indirect(double share, String mode, int reward, java.util.function.Predicate<Cfg.Ench> filter) {
        double budget = pl.tokens * share;
        for (int iter = 0; iter < 10; iter++) {
            double base = indirectValue(mode, reward);
            Cfg.Ench best = null;
            int bestN = 0;
            double bestScore = 0;
            for (Cfg.Ench e : c.enchants.get(mode)) {
                if (pl.prestige < e.prestige() || !filter.test(e)) continue;
                int lvl = pl.lvl(e.id());
                int room = e.max() - lvl;
                if (room <= 0) continue;
                int n = affordable(e, lvl, room, budget);
                if (n <= 0) continue;
                pl.ench.put(e.id(), lvl + n);
                double after = indirectValue(mode, reward);
                pl.ench.put(e.id(), lvl);
                double score = (after - base) / Math.max(1e-300, e.price(lvl, n));
                if (score > bestScore) { bestScore = score; best = e; bestN = n; }
            }
            if (best == null) return;
            int lvl = pl.lvl(best.id());
            double cost = best.price(lvl, bestN);
            if (cost > pl.tokens) return;
            pl.tokens -= cost;
            budget -= cost;
            pl.ench.put(best.id(), lvl + bestN);
        }
    }

    private boolean pay(int currency, double cost) {
        if (currency == Model.MONEY) { if (pl.money < cost) return false; pl.money -= cost; return true; }
        if (pl.tokens < cost) return false;
        pl.tokens -= cost;
        return true;
    }

    List<Cand> candidates() {
        List<Cand> out = new ArrayList<>();
        // ---- generators
        int slots = m.slots(pl);
        long owned = m.gensOwned(pl);
        int bestGen = m.bestGen(pl.prestige);
        long free = slots - owned;
        int top = 0;
        for (int t = 0; t <= bestGen; t++) if (c.gens.get(t).price() <= pl.money * 0.5) top = t;
        for (int t = Math.max(0, top - 2); t <= top && free > 0; t++) {
            Cfg.GenT g = c.gens.get(t);
            long n = Math.min(free, (long) Math.floor(pl.money * 0.5 / Math.max(1e-9, g.price())));
            if (n <= 0) continue;
            final int tt = t;
            final long nn = n;
            out.add(new Cand(Model.MONEY, n * g.price(), () -> pl.gens[tt] += nn, () -> pl.gens[tt] -= nn, "gen_buy", 4));
        }
        for (int t = 0; t < bestGen; t++) {
            if (pl.gens[t] <= 0) continue;
            Cfg.GenT g = c.gens.get(t);
            if (g.upgrade() < 0) break;
            long n = Math.min(pl.gens[t], (long) Math.floor(pl.money * 0.5 / Math.max(1e-9, g.upgrade())));
            if (n > 0) {
                final int tt = t;
                final long nn = n;
                out.add(new Cand(Model.MONEY, n * g.upgrade(), () -> { pl.gens[tt] -= nn; pl.gens[tt + 1] += nn; },
                        () -> { pl.gens[tt] += nn; pl.gens[tt + 1] -= nn; }, "gen_upgrade", 4));
            }
            break; // lowest tier first
        }
        // ---- tools
        for (int i = 0; i < 3; i++) {
            int lvl = pl.tool[i];
            double budget = pl.money * 0.5, cost = 0;
            int n = 0;
            while (lvl + n < c.toolLevels) {
                double price = c.toolBase * Math.pow(c.toolGrowthMax, lvl + n) * Math.pow(c.ascendCost, pl.ascends);
                if (cost + price > budget) break;
                cost += price;
                n++;
            }
            if (n > 0) {
                final int ii = i, nn = n;
                out.add(new Cand(Model.MONEY, cost, () -> pl.tool[ii] += nn, () -> pl.tool[ii] -= nn, "tool", 7));
            }
        }
        // ---- overclock
        if (c.overclock) {
            int cap = GenEconomy.overclockCap(pl.prestige, c.ocUnlock, c.ocPerDecade, c.ocMax <= 0 ? Integer.MAX_VALUE : c.ocMax);
            int room = cap - pl.ocLevel;
            int n = GenEconomy.overclockAffordable(c.ocBase, c.ocGrowth, pl.ocLevel, pl.money * 0.5, room);
            if (n > 0) {
                double cost = GenEconomy.overclockCost(c.ocBase, c.ocGrowth, pl.ocLevel, n);
                final int nn = n;
                out.add(new Cand(Model.MONEY, cost, () -> pl.ocLevel += nn, () -> pl.ocLevel -= nn, "overclock", 4));
            }
        }
        // ---- enchants (Tokens)
        for (String mode : Cfg.MODES) {
            for (Cfg.Ench e : c.enchants.get(mode)) {
                if (pl.prestige < e.prestige()) continue;
                int lvl = pl.lvl(e.id());
                int room = e.max() - lvl;
                if (room > 0) {
                    int n = affordable(e, lvl, room, pl.tokens * 0.5);
                    if (n <= 0 && e.price(lvl, 1) <= pl.tokens) n = 1;
                    if (n > 0) {
                        final int nn = n;
                        out.add(new Cand(Model.TOKENS, e.price(lvl, n), () -> pl.ench.put(e.id(), lvl + nn),
                                () -> pl.ench.put(e.id(), lvl), "enchant", mode.equals("pickaxe") ? 1 : mode.equals("hoe") ? 2 : 0));
                    }
                } else if (m.enchPrestigeFactor(pl, e) > 1 || canPrestige(e)) {
                    int ep = pl.enchPrestige.getOrDefault(e.id(), 0);
                    if (ep < 5 && canPrestige(e)) {
                        double full = e.price(0, e.max());
                        double cost = full * Math.pow(4, ep + 1) + full;
                        if (cost <= pl.tokens) {
                            out.add(new Cand(Model.TOKENS, cost, () -> pl.enchPrestige.put(e.id(), ep + 1),
                                    () -> pl.enchPrestige.put(e.id(), ep), "enchant_prestige", mode.equals("pickaxe") ? 1 : mode.equals("hoe") ? 2 : 0));
                        }
                    }
                }
            }
        }
        return out;
    }

    private boolean canPrestige(Cfg.Ench e) {
        Player probe = pl;
        int ep = probe.enchPrestige.getOrDefault(e.id(), 0);
        probe.enchPrestige.put(e.id(), 1);
        boolean ok = m.enchPrestigeFactor(probe, e) > 1;
        probe.enchPrestige.put(e.id(), ep);
        return ok;
    }

    private static int affordable(Cfg.Ench e, int lvl, int room, double budget) {
        int lo = 0, hi = room;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (e.price(lvl, mid) <= budget) lo = mid; else hi = mid - 1;
        }
        return lo;
    }

    private void spendPearls() {
        // island upgrades (10 nodes per branch, 100K -> 1Qa Pearls), then Pet Power, then hatch with the rest
        for (int b = 0; b < 4; b++) {
            while (pl.island[b] < 10) {
                double tt = pl.island[b] / 9.0;
                double cost = 1e5 * Math.pow(1e10, tt);
                if (cost > pl.pearls * 0.3) break;
                pl.pearls -= cost;
                pl.island[b]++;
            }
        }
        while (pl.petPower < c.petPowerMax) {
            double cost = c.petPowerBase * Math.pow(c.petPowerGrowth, pl.petPower);
            if (cost > pl.pearls * 0.3) break;
            pl.pearls -= cost;
            pl.petPower++;
        }
        hatch(pl.pearls);
    }

    private void spendShards() {
        int max = c.armorLevels;
        if (pl.armor >= max || pl.shards <= 0) return;
        double first = c.armorBase * Math.pow(c.armorGrowth, pl.armor);
        int n = (int) Math.floor(Math.log(1 + pl.shards * (c.armorGrowth - 1) / first) / Math.log(c.armorGrowth));
        n = Math.max(0, Math.min(n, max - pl.armor));
        if (n <= 0) return;
        double cost = first * (Math.pow(c.armorGrowth, n) - 1) / (c.armorGrowth - 1);
        pl.shards -= cost;
        pl.armor += n;
        if (pl.armor >= max) exhausted.putIfAbsent("armor", t);
    }

    private void spendPoints() {
        boolean bought = true;
        while (bought) {
            bought = false;
            int bestI = -1;
            double bestCost = Double.MAX_VALUE;
            for (int i = 0; i < c.pshop.size(); i++) {
                Cfg.PUp u = c.pshop.get(i);
                if (pl.pshop[i] >= u.max()) continue;
                double cost = Math.ceil(u.baseCost() + u.costStep() * (pl.pshop[i] / Math.max(1, u.costEvery())));
                if (cost < bestCost) { bestCost = cost; bestI = i; }
            }
            if (bestI >= 0 && bestCost <= pl.points) {
                pl.points -= bestCost;
                pl.pshop[bestI]++;
                bought = true;
            }
        }
    }

    // ------------------------------------------------------------------ recording

    private double lastP = 0, lastT = -1;

    /** Per hour (parallel to hourly): Ascension.snapshot() + factors of money, tokens, xp, generator_value; null when off. */
    final List<double[]> ascHourly = new ArrayList<>();
    /** Per hour: [group][money, tokens, xp, generator_value] capped bonus. */
    final List<double[][]> ascGroups = new ArrayList<>();

    private void record() {
        if (pl.asc != null) {
            pl.asc.now = t;
            pl.asc.refresh();
            double[] snap = pl.asc.snapshot();
            double[] row = Arrays.copyOf(snap, snap.length + 4);
            String[] st = {"money", "tokens", "xp", "generator_value"};
            for (int i = 0; i < 4; i++) row[snap.length + i] = pl.asc.factor(st[i]);
            ascHourly.add(row);
            double[][] g = new double[Ascension.GROUPS.length][4];
            for (int gi = 0; gi < g.length; gi++) for (int i = 0; i < 4; i++) {
                int si = java.util.Arrays.asList(Ascension.STATS).indexOf(st[i]);
                g[gi][i] = pl.asc.groupBonus[gi][si];
            }
            ascGroups.add(g);
        }
        int enchLevels = 0;
        for (int v : pl.ench.values()) enchLevels += v;
        double ppm = lastT < 0 ? 0 : (pl.prestige - lastP) / Math.max(1, (t - lastT) / 60.0);
        lastP = pl.prestige;
        lastT = t;
        int bestGenOwned = -1;
        for (int i = pl.gens.length - 1; i >= 0; i--) if (pl.gens[i] > 0) { bestGenOwned = i; break; }
        double ses = a.activeHours() * 60;
        Model.Action mine = m.action(pl, "pickaxe", false, ses), farm = m.action(pl, "hoe", false, ses), fish = m.action(pl, "rod", false, ses);
        hourly.add(new double[]{t / 3600.0, pl.prestige, pl.money, pl.tokens, pl.xp, pl.pearls, pl.shards,
                m.global(pl, Model.MONEY), m.global(pl, Model.TOKENS), m.global(pl, Model.XP), m.global(pl, Model.PEARLS),
                m.gensOwned(pl), m.slots(pl), bestGenOwned + 1, pl.ocLevel, enchLevels, pl.tool[0] + pl.tool[1] + pl.tool[2],
                pl.petMultiCache, pl.armor, m.ringMulti(pl, Model.TOKENS), ppm, m.genPerSecond(pl),
                mine.amount()[Model.TOKENS] * m.actionRate(pl, "pickaxe", false), farm.amount()[Model.XP] * m.actionRate(pl, "hoe", false),
                fish.amount()[Model.PEARLS] * m.actionRate(pl, "rod", false)});
        // exhaustion markers
        if (m.bestGen(pl.prestige) == c.gens.size() - 1) exhausted.putIfAbsent("all generator tiers unlocked", t);
        if (pl.tool[0] >= c.toolLevels && pl.tool[1] >= c.toolLevels && pl.tool[2] >= c.toolLevels) exhausted.putIfAbsent("tools maxed", t);
        boolean allUnlocked = true, allMax = true;
        for (String mode : Cfg.MODES) for (Cfg.Ench e : c.enchants.get(mode)) {
            if (pl.prestige < e.prestige()) allUnlocked = false;
            if (pl.lvl(e.id()) < e.max()) allMax = false;
        }
        if (allUnlocked) exhausted.putIfAbsent("every enchant unlocked", t);
        if (allMax) exhausted.putIfAbsent("every enchant maxed", t);
        if (m.tierNumber("pickaxe", pl.prestige) == c.tiers.get("pickaxe").size()) exhausted.putIfAbsent("last ore unlocked", t);
        if (!c.eggs.isEmpty() && pl.prestige >= c.eggs.get(c.eggs.size() - 1).prestige()) exhausted.putIfAbsent("last egg unlocked", t);
        if (!c.ringZones.isEmpty() && pl.prestige >= c.ringZones.get(c.ringZones.size() - 1)) exhausted.putIfAbsent("last ring zone", t);
        boolean pshopMax = true;
        for (int i = 0; i < c.pshop.size(); i++) if (pl.pshop[i] < c.pshop.get(i).max()) pshopMax = false;
        if (pshopMax) exhausted.putIfAbsent("prestige shop maxed", t);
        if (c.overclock && c.ocMax > 0 && pl.ocLevel >= c.ocMax) exhausted.putIfAbsent("overclock maxed", t);
    }

    /** Share of each source in the three prestige currencies (Money, Tokens, XP), each currency weighted equally. */
    double[] sourceShares() {
        double[] out = new double[6];
        for (int r : new int[]{Model.MONEY, Model.TOKENS, Model.XP}) {
            double tot = 0;
            for (double v : earnedSrc[r]) tot += v;
            if (tot <= 0) continue;
            for (int s = 0; s < 6; s++) out[s] += earnedSrc[r][s] / tot / 3;
        }
        return out;
    }

    double[] ascAtDay(int day) {
        if (ascHourly.isEmpty()) return null;
        return ascHourly.get(Math.min(ascHourly.size() - 1, day * 24));
    }

    double[][] ascGroupsAtDay(int day) {
        if (ascGroups.isEmpty()) return null;
        return ascGroups.get(Math.min(ascGroups.size() - 1, day * 24));
    }

    double prestigeAtDay(int day) {
        int h = day * 24;
        if (h >= hourly.size()) return hourly.get(hourly.size() - 1)[1];
        return hourly.get(h)[1];
    }
}
