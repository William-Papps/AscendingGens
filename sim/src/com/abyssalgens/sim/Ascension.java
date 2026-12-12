package com.abyssalgens.sim;

import com.ascendinggens.collect.CollectionCore;
import com.ascendinggens.constellation.ConstellationCore;
import com.ascendinggens.dao.DaoConfig;
import com.ascendinggens.dao.DaoMath;
import com.ascendinggens.dao.DaoState;
import com.ascendinggens.mutation.MutationCore;
import com.ascendinggens.realm.Realm;
import com.ascendinggens.rune.RuneConfig;
import com.ascendinggens.rune.RuneMath;
import com.ascendinggens.rune.RuneState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * One simulated player's AscendingGens Phase 2-4 progression: Spiritual Runes, Dao Mastery, Generator Mutations,
 * Spirit Essence, Bloodlines, Spirit Companions (incl. abilities), Divine Artefacts (incl. the Lotus), Heavenly
 * Constellations, the Collection Log and the tribulation blessing.
 *
 * <p>All maths are the plugin's own pure classes ({@code RuneMath}, {@code DaoMath}, {@code MutationCore},
 * {@code CollectionCore}, {@code ConstellationCore}, {@code RealmLadder}); bonuses combine like the plugin's
 * ModifierEngine: additive within a group (capped), groups multiply. What is approximated is said where it is done.
 * It has its own random stream, so turning it off leaves the rest of a seeded run unchanged.
 */
final class Ascension {

    static final String[] STATS = {"money", "tokens", "pearls", "xp", "shards", "generator_value", "proc_chance", "mining",
            "farming", "fishing", "afk_rewards", "rune_luck", "rune_energy", "mutation_chance", "mirror_chance", "essence_find"};
    static final String[] GROUPS = {"runes", "dao", "mutations", "bloodlines", "companions", "artefacts", "constellation",
            "collection", "blessing"};
    private static final Set<String> REWARD_STATS = Set.of("money", "tokens", "pearls", "shards", "xp");

    final AscCfg c;
    final Random rnd;
    final double luckFactor;

    final RuneState runes = new RuneState();
    final Map<String, Double> runeFrac = new HashMap<>();
    final DaoState dao = new DaoState();
    final MutationCore.State mutations = new MutationCore.State();
    final CollectionCore.State bloodlines = new CollectionCore.State(), companions = new CollectionCore.State(),
            artefacts = new CollectionCore.State();
    final ConstellationCore.State stars = new ConstellationCore.State();
    final Set<Integer> claimed = new LinkedHashSet<>();
    double essence;
    long prestige;
    int realmIndex;
    double now;
    double blessing, blessingUntil = -1;
    /** set by Run before each step: lotus and strike only work while playing actively */
    boolean activeNow = true;
    double essenceEarned, runeRollsUsed;

    /** [stat] -> combined factor (cached by refresh) and [group][stat] -> capped bonus (for the report) */
    private final double[] factor = new double[STATS.length];
    final double[][] groupBonus = new double[GROUPS.length][STATS.length];
    private final Map<String, Integer> statIndex = new HashMap<>();

    Ascension(AscCfg c, long seed, double luckFactor) {
        this.c = c;
        this.rnd = new Random(seed * 31 + 7);
        this.luckFactor = luckFactor;
        for (int i = 0; i < STATS.length; i++) statIndex.put(STATS[i], i);
        refresh();
    }

    // ------------------------------------------------------------------ realm gates

    boolean unlocked(String feature) {
        int need = c.realms.unlockIndex(feature);
        return need < 0 || realmIndex >= need;
    }

    int slots(CollectionCore.Config cc) {
        return CollectionCore.slots(cc, realmIndex, c.realms::indexOf);
    }

    /** After a prestige: realms entered give tribulation essence and the blessing (Tribulations.bless). */
    void onPrestige(long before, long after) {
        prestige = after;
        List<Realm> entered = c.realms.realmsEntered(before, after);
        realmIndex = c.realms.at(after).realmIndex();
        if (entered.isEmpty()) return;
        for (Realm r : entered) {
            int idx = c.realms.indexOf(r.key());
            if (idx < c.tribulationFrom) continue;
            if (unlocked(c.essenceFeature)) addEssence(c.essencePerTribulationRealm * Math.max(1, idx));
            double b = c.blessingPerRealm * (1 + idx - c.tribulationFrom);
            if (now > blessingUntil || b > blessing) blessing = b;
            blessingUntil = now + c.blessingSeconds;
        }
        refresh();
    }

    // ------------------------------------------------------------------ factors (ModifierEngine semantics)

    double factor(String stat) {
        Integer i = statIndex.get(stat);
        return i == null ? 1 : factor[i];
    }

    /** Lotus of Eternity, averaged: +bonus to every reward for (seconds) out of every (cooldown), active play only. */
    double lotus(boolean passive) {
        if (passive || !artefacts.active.contains("lotus_of_eternity")) return 1;
        int lv = artefacts.level.getOrDefault("lotus_of_eternity", 1);
        double up = Math.min(1, (c.lotusSeconds + c.lotusPerLevel * (lv - 1)) / Math.max(c.lotusCooldown, c.lotusSeconds));
        return 1 + c.lotusBonus * up;
    }

    /** Rebuilds the cached factors from every system's current state. */
    void refresh() {
        Map<String, Map<String, Double>> g = new LinkedHashMap<>();
        if (unlocked("runes")) g.put("runes", RuneMath.statBonuses(c.runes, runes));
        if (unlocked("dao")) {
            Map<String, Double> d = new LinkedHashMap<>();
            for (DaoConfig.Dao x : c.dao.daos()) {
                double b = DaoMath.bonus(x, dao.level(x.key()));
                if (b > 0) d.merge(x.stat(), b, Double::sum);
            }
            g.put("dao", d);
        }
        if (unlocked("mutations")) g.put("mutations", Map.of("generator_value", MutationCore.collectionBonus(c.mutations, mutations)));
        if (unlocked("bloodlines")) g.put("bloodlines", CollectionCore.activeBonuses(c.bloodlines, bloodlines));
        if (unlocked("companions")) g.put("companions", CollectionCore.activeBonuses(c.companions, companions));
        if (unlocked("artefacts")) g.put("artefacts", CollectionCore.activeBonuses(c.artefacts, artefacts));
        g.put("constellation", ConstellationCore.bonuses(c.stars, stars));
        Map<String, Double> col = new LinkedHashMap<>();
        int score = collectionScore();
        for (AscCfg.Milestone m : c.milestones) if (m.stat() != null && score >= m.score()) col.merge(m.stat(), m.bonus(), Double::sum);
        g.put("collection", col);
        if (now <= blessingUntil && blessing > 0) {
            Map<String, Double> b = new LinkedHashMap<>();
            for (String s : STATS) if (!s.equals("generator_value") && !s.equals("proc_chance")) b.put(s, blessing);
            g.put("blessing", b);
        }
        for (int s = 0; s < STATS.length; s++) {
            double f = 1;
            for (int gi = 0; gi < GROUPS.length; gi++) {
                Map<String, Double> m = g.get(GROUPS[gi]);
                double v = m == null ? 0 : m.getOrDefault(STATS[s], 0.0);
                v = Math.min(v, cap(GROUPS[gi]));
                groupBonus[gi][s] = v;
                f *= Math.max(0, 1 + v);
            }
            factor[s] = f;
        }
    }

    private double cap(String group) {
        return switch (group) {
            case "runes" -> c.runes.groupCap();
            case "mutations" -> c.mutations.collectionCap();
            case "bloodlines" -> c.bloodlines.groupCap();
            case "companions" -> c.companions.groupCap();
            case "artefacts" -> c.artefacts.groupCap();
            case "constellation" -> c.stars.groupCap();
            case "collection" -> c.collectionCap;
            default -> Double.MAX_VALUE;
        };
    }

    // ------------------------------------------------------------------ companion abilities

    private double ability(String type, String key, double def) {
        if (!unlocked("companions")) return 0;
        double v = 0;
        for (String k : companions.active) {
            CollectionCore.Entry e = c.companions.get(k);
            if (e == null || !type.equals(String.valueOf(e.ability().getOrDefault("type", "")))) continue;
            int lv = companions.level.getOrDefault(k, 1);
            v += num(e, key, def) + num(e, key + "-per-level", 0) * Math.max(0, lv - 1);
        }
        return v;
    }

    private static double num(CollectionCore.Entry e, String k, double d) {
        return e.ability().get(k) instanceof Number n ? n.doubleValue() : d;
    }

    /** Phoenix: every 60 s, a share of everything earned from actions in that minute (active and AFK). */
    double burstShare() { return ability("burst", "share", 0); }

    /** Spirit Serpent: every N active actions, a share of that action's biggest reward (as a per-action share). */
    double strikeShare() {
        if (!unlocked("companions")) return 0;
        double v = 0;
        for (String k : companions.active) {
            CollectionCore.Entry e = c.companions.get(k);
            if (e == null || !"strike".equals(String.valueOf(e.ability().getOrDefault("type", "")))) continue;
            int lv = companions.level.getOrDefault(k, 1);
            v += (num(e, "share", 0) + num(e, "share-per-level", 0) * Math.max(0, lv - 1)) / Math.max(1, num(e, "every", 40));
        }
        return v;
    }

    /** Jade Qilin: a share of every collector sale. */
    double saleShare() { return ability("sale", "share", 0); }

    // ------------------------------------------------------------------ mutations

    /** Drops multiplier of a generator tier's stack (the simulator keeps one stack per tier). */
    double genMultiplier(int tier) {
        return MutationCore.multiplier(c.mutations, mutations, String.valueOf(tier));
    }

    // ------------------------------------------------------------------ actions

    /**
     * {@code n} actions of one kind: rune energy (and auto-rolling), Dao XP (mining / farming units and procs), Spirit
     * Essence finds, bloodline / companion mastery XP, artefact drops, the Void Spirit's finds.
     */
    void onActions(String mode, boolean passive, double n, double blocksPerAction, double procsPerAction, double autoRolls) {
        if (n <= 0) return;
        boolean changed = false;
        if (unlocked("runes")) {
            double e = n * c.runes.energyPerAction() * (passive ? c.runes.afkEnergyFactor() : 1) * factor("rune_energy");
            double find = ability("find", "chance", 0.01) > 0 ? findEnergy(n, passive) : 0;
            RuneMath.addEnergy(c.runes, runes, e + find);
            if (autoRolls > 0) changed |= roll((long) Math.min(runes.rolls, autoRolls));
        }
        if (unlocked("dao")) {
            String src = mode.equals("pickaxe") ? "mining" : mode.equals("hoe") ? "farming" : "fishing";
            changed |= grow(src, n, passive);   // Daos: one XP per action
            if (procsPerAction > 0) changed |= grow("procs", n * procsPerAction, passive);
        }
        if (unlocked(c.essenceFeature)) {
            addEssence(n * c.essenceChance * (passive ? c.essenceAfk : 1) * factor("essence_find") * c.essencePerFind);
            if (ability("find", "chance", 0.01) > 0) addEssence(findEssence(n, passive));
        }
        for (Object[] sys : collections()) {
            CollectionCore.Config cc = (CollectionCore.Config) sys[0];
            CollectionCore.State st = (CollectionCore.State) sys[1];
            if (!unlocked((String) sys[2])) continue;
            double xp = n * cc.xpPerAction() * (passive ? cc.afkFactor() : 1);
            if (xp > 0) for (String k : List.copyOf(st.active)) if (CollectionCore.addXp(cc, st, k, xp) > 0) changed = true;
            if ("drop".equals(cc.obtainMode()) && !passive) {
                double expected = n * cc.dropChance() * luckFactor;
                long drops = MutationCore.fairRound(expected, rnd);
                for (long i = 0; i < drops; i++) {
                    String key = cc.entries().get(rnd.nextInt(cc.entries().size())).key();
                    if (st.owns(key)) st.level.put(key, Math.min(cc.maxLevel(), st.level.get(key) + 1));
                    else st.level.put(key, 1);
                    changed = true;
                }
            }
        }
        if (changed) refresh();
    }

    private double findEnergy(double n, boolean passive) {
        return n * ability("find", "chance", 0.01) * findAmount("energy");
    }

    private double findEssence(double n, boolean passive) {
        return n * ability("find", "chance", 0.01) * findAmount("essence");
    }

    private double findAmount(String key) {
        for (String k : companions.active) {
            CollectionCore.Entry e = c.companions.get(k);
            if (e != null && "find".equals(String.valueOf(e.ability().getOrDefault("type", "")))) return num(e, key, 0);
        }
        return 0;
    }

    /** {config, state, feature} of the three collections. */
    Object[][] collections() {
        return new Object[][]{{c.bloodlines, bloodlines, "bloodlines"}, {c.companions, companions, "companions"},
                {c.artefacts, artefacts, "artefacts"}};
    }

    /** Generator production of one step: mutations (per tier stack), Dao of Fortune from collector sales. */
    void onGenerators(long[] gens, int cycles, double money) {
        boolean changed = false;
        if (unlocked("mutations")) {
            double boost = Math.max(1, factor("mutation_chance"));
            long total = 0;
            for (long g : gens) total += g;
            for (int i = 0; i < gens.length; i++) {
                if (gens[i] <= 0) continue;
                int before = mutations.discovered.size();
                String was = mutations.stacks.get(String.valueOf(i));
                // the plugin rolls once per production cycle (each Domain every interval), so roll per cycle here too
                for (int k = 0; k < cycles; k++) MutationCore.step(c.mutations, mutations, String.valueOf(i), (long) Math.min(Long.MAX_VALUE / 4, gens[i] * boost),
                        (long) Math.min(Long.MAX_VALUE / 4, total * boost), 1, rnd);
                if (mutations.discovered.size() != before || !java.util.Objects.equals(was, mutations.stacks.get(String.valueOf(i)))) changed = true;
            }
        }
        // collector autosell sells once per production cycle (IslandManager); Dao of Fortune grows by log10(1 + sale)
        if (unlocked("dao") && money > 0 && cycles > 0) changed |= grow("selling", cycles * Math.log10(1 + money / cycles), false);
        if (changed) refresh();
    }

    /** Generator purchases and upgrades (Dao of Creation: levels x amount). */
    void onGeneratorUpgrades(double levelsTimesAmount) {
        if (unlocked("dao") && levelsTimesAmount > 0 && grow("generators", levelsTimesAmount, false)) refresh();
    }

    private boolean grow(String source, double amount, boolean passive) {
        boolean up = false;
        for (DaoConfig.Dao d : c.dao.daos()) {
            if (!d.source().equals(source)) continue;
            if (DaoMath.addXp(c.dao, dao, d.key(), amount * d.xpScale() * (passive ? c.dao.afkFactor() : 1)) > 0) up = true;
        }
        return up;
    }

    void addEssence(double v) {
        if (v > 0 && Double.isFinite(v)) { essence += v; essenceEarned += v; }
    }

    // ------------------------------------------------------------------ runes

    /**
     * Uses {@code count} stored rolls. Expected copies per family x rarity (RuneMath.rarity's probabilities, family
     * weights), rounded at random so rare finds stay rare. Pity is not modelled (luck makes it rarely matter).
     */
    boolean roll(long count) {
        count = Math.min(count, runes.rolls);
        if (count <= 0) return false;
        List<RuneConfig.Family> fams = RuneMath.unlocked(c.runes, runes, f -> c.realms.indexOf(f) < 0 || realmIndex >= c.realms.indexOf(f));
        if (fams.isEmpty()) return false;
        runes.rolls -= count;
        runes.totalRolls += count;
        runeRollsUsed += count;
        double picks = (double) count * RuneMath.bulk(c.runes, runes);
        double luck = RuneMath.luck(c.runes, runes, factor("rune_luck") - 1) * luckFactor;
        List<RuneConfig.Rarity> rs = c.runes.rarities();
        double[] p = new double[rs.size()];
        double acc = 0;
        for (int i = rs.size() - 1; i >= 1; i--) {
            double q = Math.min(1, luck / rs.get(i).odds());
            p[i] = Math.max(0, Math.min(q, 1 - acc));
            acc += p[i];
        }
        p[0] = Math.max(0, 1 - acc);
        double wsum = 0;
        for (RuneConfig.Family f : fams) wsum += Math.max(0, f.weight());
        double found = 0;
        for (RuneConfig.Family f : fams) {
            double fw = Math.max(0, f.weight()) / Math.max(1e-9, wsum);
            for (int i = 0; i < rs.size(); i++) {
                double e = picks * fw * p[i];
                if (e <= 0) continue;
                String key = f.key() + "." + rs.get(i).key();
                long got = MutationCore.fairRound(e, rnd);
                if (got <= 0) continue;
                runes.copies.merge(key, got, Long::sum);
                found += got;
                if (i >= 5 && unlocked(c.essenceFeature)) addEssence(c.essenceMythic * (i - 4) * got);
            }
        }
        if (unlocked("dao")) grow("runes", found, false);
        refresh();
        return true;
    }

    /** Rune upgrades bought with a Token budget, cheapest first. Returns Tokens spent. */
    double buyRuneUpgrades(double budget) {
        if (!unlocked("runes")) return 0;
        double spent = 0;
        for (int guard = 0; guard < 400; guard++) {
            RuneConfig.Upgrade best = null;
            double bestCost = Double.MAX_VALUE;
            for (RuneConfig.Upgrade u : c.runes.upgrades().values()) {
                int lv = runes.level(u.key());
                if (lv >= u.max()) continue;
                double cost = u.costAt(lv);
                if (cost < bestCost) { bestCost = cost; best = u; }
            }
            if (best == null || spent + bestCost > budget) break;
            spent += bestCost;
            runes.upgrades.merge(best.key(), 1, Integer::sum);
        }
        if (spent > 0) refresh();
        return spent;
    }

    // ------------------------------------------------------------------ essence, stars, collection log

    /** Obtains the cheapest affordable new bloodline / companion while essence lasts. */
    boolean spendEssence() {
        boolean any = false;
        for (int guard = 0; guard < 20; guard++) {
            CollectionCore.Config bestC = null;
            CollectionCore.State bestS = null;
            double bestCost = Double.MAX_VALUE;
            for (Object[] sys : collections()) {
                CollectionCore.Config cc = (CollectionCore.Config) sys[0];
                CollectionCore.State st = (CollectionCore.State) sys[1];
                if (!"essence".equals(cc.obtainMode()) || !unlocked((String) sys[2]) || st.level.size() >= cc.entries().size()) continue;
                double cost = CollectionCore.cost(cc, st.level.size());
                if (cost < bestCost) { bestCost = cost; bestC = cc; bestS = st; }
            }
            if (bestC == null || essence < bestCost) break;
            essence -= bestCost;
            for (CollectionCore.Entry e : bestC.entries()) if (!bestS.owns(e.key())) { bestS.level.put(e.key(), 1); break; }
            any = true;
        }
        if (any) refresh();
        return any;
    }

    int collectionScore() {
        int s = 0;
        for (Long v : runes.copies.values()) if (v > 0) s++;
        s += mutations.discovered.size();
        s += bloodlines.level.size() + companions.level.size() + artefacts.level.size();
        return s + evolvedTechniques;
    }

    int evolvedTechniques;

    /** Claims reached milestones: one-time essence and rune rolls. */
    void claimMilestones() {
        int score = collectionScore();
        for (AscCfg.Milestone m : c.milestones) {
            if (score < m.score() || claimed.contains(m.score())) continue;
            claimed.add(m.score());
            addEssence(m.essence());
            runes.rolls += m.runeRolls();
        }
    }

    // ------------------------------------------------------------------ report

    /** {realm, rune kinds, rune rolls used, dao levels sum, essence earned, owned (bl, comp, art), best mutation x, stars, score} */
    double[] snapshot() {
        int daoSum = 0;
        for (DaoConfig.Dao d : c.dao.daos()) daoSum += dao.level(d.key());
        double bestMut = 1;
        for (String k : mutations.stacks.values()) {
            MutationCore.Mutation m = c.mutations.get(k);
            if (m != null) bestMut = Math.max(bestMut, m.multiplier());
        }
        long kinds = runes.copies.values().stream().filter(v -> v > 0).count();
        return new double[]{realmIndex, kinds, runeRollsUsed, daoSum, essenceEarned, bloodlines.level.size(),
                companions.level.size(), artefacts.level.size(), bestMut, ConstellationCore.spent(c.stars, stars), collectionScore()};
    }

    List<String> activeAll() {
        List<String> out = new ArrayList<>();
        out.addAll(bloodlines.active);
        out.addAll(companions.active);
        out.addAll(artefacts.active);
        return out;
    }
}
