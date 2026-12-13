package com.abyssalgens.sim;

import com.abyssalgens.economy.EnchantMath;
import com.abyssalgens.economy.FishMath;
import com.abyssalgens.economy.GenEconomy;
import com.abyssalgens.economy.Milestone;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Expected-value model of one player's earning power, built from the configs and the shared economy formulas
 * (com.abyssalgens.economy). Mirrors RewardEngine: base x units x enchant boosts x momentum x every global
 * multiplier x temporary effects, plus bonus procs.
 */
final class Model {

    static final int MONEY = 0, TOKENS = 1, PEARLS = 2, XP = 3, SHARDS = 4;
    static final String[] R = Cfg.REWARDS;

    final Cfg c;
    final LegacyPrestige legacy;

    Model(Cfg c) {
        this.c = c;
        this.legacy = c.legacy ? new LegacyPrestige(c) : null;
    }

    static int idx(String reward) {
        for (int i = 0; i < R.length; i++) if (R[i].equals(reward)) return i;
        return -1;
    }

    // ------------------------------------------------------------------ unlocks

    Cfg.Tier best(String mode, long p) {
        Cfg.Tier best = null;
        for (Cfg.Tier t : c.tiers.get(mode)) if (t.prestige() <= p) best = t;
        return best == null ? c.tiers.get(mode).get(0) : best;
    }

    int tierNumber(String mode, long p) {
        int n = 0;
        for (Cfg.Tier t : c.tiers.get(mode)) if (t.prestige() <= p) n++;
        return Math.max(1, n);
    }

    int bestGen(long p) {
        int best = 0;
        for (int i = 0; i < c.gens.size(); i++) if (c.gens.get(i).prestige() <= p) best = i;
        return best;
    }

    int ringZone(long p) {
        int z = 0;
        for (int i = 0; i < c.ringZones.size(); i++) if (c.ringZones.get(i) <= p) z = i;
        return z;
    }

    int slots(Player pl) {
        int rankSlots = pl.a.ranked() && !c.ranks.isEmpty() ? c.ranks.get(c.ranks.size() - 1).genSlots() : 0;
        return c.defaultSlots + rankSlots + GenEconomy.prestigeSlots(c.slotMode, pl.prestige, c.slotA, c.slotB);
    }

    int petSlots(Player pl) {
        if (pl.a.premium()) return c.petFreeSlots + 4 + 1 + (c.ranks.isEmpty() ? 0 : c.ranks.get(c.ranks.size() - 1).petSlots());
        if (pl.a.rankOnly()) return c.petFreeSlots + 1 + (c.ranks.isEmpty() ? 0 : c.ranks.get(c.ranks.size() - 1).petSlots());
        return c.petFreeSlots + 1; // one slot bought with milestone Credits
    }

    int ringSlotCount(Player pl) {
        return c.ringFreeSlots + (pl.a.premium() ? 1 : 0);
    }

    // ------------------------------------------------------------------ global multipliers

    double prestigeMulti(long p) {
        return 1 + p * c.multPercent / 100.0;
    }

    double toolMulti(Player pl, int r) {
        double m = 1;
        boolean boosted = false;
        for (int i = 0; i < 3; i++) {
            Double per = c.toolPer.get(Cfg.MODES[i]).get(R[r]);
            if (per != null) {
                m *= Math.pow(per, pl.tool[i]);
                boosted = true;
            }
        }
        return boosted ? m * (1 + c.ascendBonus * pl.ascends) : m;
    }

    double armorMulti(Player pl, int r) {
        double max = c.armorMax.getOrDefault(R[r], 1.0);
        if (max <= 1 || pl.armor <= 0) return 1;
        double full = Math.pow(max, Math.min(1.0, pl.armor / (double) c.armorLevels));
        return 1 + (full - 1) * c.armorBonusScale;
    }

    double ringMulti(Player pl, int r) {
        double[] rolls = pl.rings.get(R[r]);
        if (rolls == null || !pl.ringSlots.containsKey(R[r])) return 1;
        double sum = 0;
        int slots = pl.ringSlots.get(R[r]);
        int per = c.ringMaxStars + 1;
        for (int i = 0; i < Math.min(rolls.length, slots * per); i++) sum += rolls[i];
        return 1 + sum / 100.0;
    }

    double pshopMulti(Player pl, int r) {
        double m = 1;
        for (int i = 0; i < c.pshop.size(); i++) {
            Cfg.PUp u = c.pshop.get(i);
            if (!u.enchant() && R[r].equals(u.reward())) m *= 1 + u.perLevel() * pl.pshop[i];
        }
        return m;
    }

    double pshopEnchant(Player pl) {
        double b = 0;
        for (int i = 0; i < c.pshop.size(); i++) if (c.pshop.get(i).enchant()) b += c.pshop.get(i).perLevel() * pl.pshop[i];
        return b;
    }

    double islandMulti(Player pl, int r) {
        return switch (r) {
            case MONEY -> 1 + 0.15 * pl.island[0];
            case TOKENS -> 1 + 0.15 * pl.island[1];
            case PEARLS -> 1 + 0.15 * pl.island[2];
            default -> 1;
        };
    }

    double rankMulti(Player pl, int r) {
        if (!pl.a.ranked() || c.ranks.isEmpty()) return 1;
        return c.ranks.get(c.ranks.size() - 1).multi().getOrDefault(R[r], 1.0);
    }

    double passMulti(Player pl, int r) {
        if (!pl.a.premium()) return 1;
        if (c.storeAdditive) {
            // store family adds: rank x3 + 2x pass = x4 (Store.java multi-stacking ADD)
            double rank = rankMulti(pl, r), bonus = 0;
            for (Map<String, Double> p : c.passes.values()) bonus += p.getOrDefault(R[r], 1.0) - 1;
            return (rank + bonus) / rank;
        }
        double m = 1;
        for (Map<String, Double> p : c.passes.values()) m *= p.getOrDefault(R[r], 1.0);
        return m;
    }

    double perkMulti(Player pl, int r) {
        return 1 + pl.a.perk().getOrDefault(R[r], 0.0) / 100.0;
    }

    double petMulti(Player pl) {
        return pl.petMultiCache;
    }

    double petSource(Player pl, int r) {
        double t = petMulti(pl);
        if (r == TOKENS) return t;
        if (r == MONEY) return 1 + (t - 1) * c.moneyShare;
        return 1;
    }

    /** Temporary effects averaged over time: crate potions (from Key Finders), server boosters, premium abilities. */
    double tempAverage(Player pl, int r) {
        double potions = 1 + 1.0 * Math.min(1, pl.keysPerHourCommon * (15 / 60.0) * 0.2);
        double boosters = 1 + pl.a.boosterUptime() * 1.5;
        double abilities = pl.a.premium() && (r == TOKENS || r == XP) ? 1 + (30.0 / 180.0) : 1;
        return potions * boosters * abilities;
    }

    double overclock(Player pl, int r) {
        return r == MONEY && c.overclock ? GenEconomy.overclockMulti(c.ocPer, pl.ocLevel) : 1;
    }

    /** AscendingGens: the modifier-engine factor of this reward (runes, Dao, collections, stars ...) and the Lotus. */
    double ascension(Player pl, int r) {
        if (pl.asc == null) return 1;
        return pl.asc.factor(R[r].toLowerCase(java.util.Locale.ROOT)) * pl.asc.lotus(!pl.asc.activeNow);
    }

    /** Every global source multiplied together (Multipliers.total). */
    double global(Player pl, int r) {
        double m = (r == SHARDS ? 1 : prestigeMulti(pl.prestige));
        m *= rankMulti(pl, r) * passMulti(pl, r) * toolMulti(pl, r) * perkMulti(pl, r) * petSource(pl, r)
                * armorMulti(pl, r) * ringMulti(pl, r) * pshopMulti(pl, r) * islandMulti(pl, r) * tempAverage(pl, r)
                * overclock(pl, r) * ascension(pl, r);
        return m;
    }

    /** Multiplier breakdown by source (log share) for the report. */
    Map<String, Double> breakdown(Player pl, int r) {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("Prestige", r == SHARDS ? 1 : prestigeMulti(pl.prestige));
        m.put("Rank+Passes", rankMulti(pl, r) * passMulti(pl, r));
        m.put("Tools", toolMulti(pl, r));
        m.put("Perk", perkMulti(pl, r));
        m.put("Pets", petSource(pl, r));
        m.put("Armor", armorMulti(pl, r));
        m.put("Rings", ringMulti(pl, r));
        m.put("Prestige Shop", pshopMulti(pl, r));
        m.put("Island", islandMulti(pl, r));
        m.put("Temporary", tempAverage(pl, r));
        m.put("Overclock", overclock(pl, r));
        m.put("Ascension", ascension(pl, r));
        return m;
    }

    // ------------------------------------------------------------------ per action

    /** Expected result of one action. amount[] by reward, plus Credits and crate keys. units = destruction/catch units. */
    record Action(double[] amount, double credits, double keys, double enchantFactor, double blocks, double procs) {}

    double enchPrestigeFactor(Player pl, Cfg.Ench e) {
        boolean eligible = c.legacy
                ? (e.kind().equals("BOOST") || e.kind().equals("PROC_BONUS")) && !e.flat()
                    && ("TOKENS".equals(e.reward()) || "PEARLS".equals(e.reward()) || "XP".equals(e.reward()))
                : !e.flat() && !"CREDITS".equals(e.reward()) && !e.kind().equals("KEY_FINDER") && !e.kind().equals("LURE")
                    && !e.kind().equals("MOMENTUM") && !e.kind().equals("ECHO") && !e.kind().equals("LUCK");
        return eligible ? 1 + 0.25 * Math.min(5, pl.enchPrestige.getOrDefault(e.id(), 0)) : 1;
    }

    double lure(Player pl) {
        double l = 0;
        for (Cfg.Ench e : c.enchants.get("rod")) if (e.kind().equals("LURE")) l += e.value() * pl.lvl(e.id());
        return Math.min(c.maxLure, l);
    }

    double fishRate(Player pl) {
        return 1 / Math.max(0.5, c.fishInterval * (1 - lure(pl) / 100.0));
    }

    double actionRate(Player pl, String mode, boolean passive) {
        if (mode.equals("rod")) return fishRate(pl);
        if (passive) return c.afkBase + c.afkPer * Math.min(pl.afkLevel, c.afkMax);
        return pl.a.activeRate();
    }

    Action action(Player pl, String mode, boolean passive, double sessionMinutes) {
        long p = pl.prestige;
        Cfg.Tier tier = best(mode, p);
        double aps = actionRate(pl, mode, passive);
        double procF = 1 + (pl.a.perk().getOrDefault("ENCHANT_MULTI", 0.0) + pshopEnchant(pl)) / 100.0;
        if (passive && !mode.equals("rod")) procF *= 1 + c.afkProc * Math.min(pl.afkLevel, c.afkMax) / 100.0;
        List<Cfg.Ench> list = c.enchants.get(mode);

        double ampD = 1, ampT = 1, ampJ = 1;
        double temp = 1, procBoost = 1;
        double[] boost = {1, 1, 1, 1, 1};
        for (Cfg.Ench e : list) {
            int lv = pl.lvl(e.id());
            if (lv <= 0 || p < e.prestige()) continue;
            double pf = enchPrestigeFactor(pl, e) * Milestone.product(e.milestones(), lv, Milestone.Effect.POWER);
            switch (e.kind()) {
                case "AMPLIFY" -> {
                    double v = e.value() * lv / 100.0 * pf;
                    String t = e.target() == null ? "DESTRUCTION" : e.target().toUpperCase();
                    if (t.equals("TEMPORARY")) ampT += v; else if (t.equals("JACKPOT")) ampJ += v; else ampD += v;
                }
                case "BOOST" -> {
                    int ri = idx(e.reward());
                    if (ri >= 0) boost[ri] *= 1 + e.value() * lv / 100.0 * pf;
                }
                default -> { }
            }
        }
        // charge events (after amplifiers, like RewardEngine): meters only fill from active play
        for (Cfg.Ench e : list) {
            int lv = pl.lvl(e.id());
            if (lv <= 0 || p < e.prestige() || !e.kind().equals("CHARGE") || passive) continue;
            double pf = enchPrestigeFactor(pl, e) * Milestone.product(e.milestones(), lv, Milestone.Effect.POWER);
            double per = e.charge() * lv * Milestone.product(e.milestones(), lv, Milestone.Effect.CHARGE_RATE);
            double dur = e.duration() + Milestone.sum(e.milestones(), lv, Milestone.Effect.DURATION);
            double u = EnchantMath.chargeUptime(e.threshold(), per, aps, dur);
            temp *= 1 + u * (e.power() * pf - 1) * ampT;
            procBoost *= 1 + u * (e.procBoost() - 1);
        }
        procF *= procBoost;
        // AscendingGens: proc_chance (Dao of Destruction, Heavenly Tiger ...), still bounded by the proc-boost cap
        if (pl.asc != null) procF *= pl.asc.factor("proc_chance");

        double units = 0, jack = 0, procEv = 0, overload = 0, credits = 0, keys = 0, echo = 0, procCount = 0, pulseCycles = 0;
        double[] bonus = new double[5], disc = new double[5];
        double tempProcs = 1;
        double devour = 1;
        for (Cfg.Ench e : list) {
            int lv = pl.lvl(e.id());
            if (lv <= 0 || p < e.prestige()) continue;
            String k = e.kind();
            boolean isCredits = "CREDITS".equals(e.reward());
            double cap = e.cap() + Milestone.sum(e.milestones(), lv, Milestone.Effect.CAP);
            double ch = EnchantMath.chanceAt(e.chance(), lv, cap);
            double cc = EnchantMath.boosted(ch, isCredits ? 1 : procF, cap, c.boostCap) / 100.0;
            double pf = enchPrestigeFactor(pl, e) * Milestone.product(e.milestones(), lv, Milestone.Effect.POWER);
            double reps = 1 + Milestone.sum(e.milestones(), lv, Milestone.Effect.REPEAT);
            if (!k.equals("FORMATION") && !k.equals("STORM") && !k.equals("RHYTHM") && !k.equals("STEP")) procCount += Math.min(1, cc);
            switch (k) {
                case "PROC_BONUS" -> {
                    if (isCredits) credits += cc * 5.5;
                    else {
                        int ri = idx(e.reward());
                        double v = cc * (e.flat() ? e.power() * tierNumber(mode, p) : e.power() * pf);
                        if (ri >= 0) bonus[ri] += v;
                        procEv += v;
                    }
                }
                case "EXPLOSION" -> {
                    int r = (int) Math.round(e.radius() + Milestone.sum(e.milestones(), lv, Milestone.Effect.RADIUS));
                    double blocks = e.radius() > 0 ? EnchantMath.sphereBlocks(r) * e.power() : e.power();
                    double u = cc * blocks * pf * reps * ampD;
                    units += u;
                    procEv += u;
                }
                case "LAYER" -> {
                    double u = cc * e.power() * pf * ampD;
                    units += u;
                    procEv += u;
                }
                case "CHAIN" -> {
                    double q = e.spread() + Milestone.sum(e.milestones(), lv, Milestone.Effect.SPREAD);
                    int links = e.links() + (int) Milestone.sum(e.milestones(), lv, Milestone.Effect.LINKS);
                    double u = cc * e.power() * pf * ampD * EnchantMath.chainExpected(q, links);
                    units += u;
                    procEv += u;
                }
                case "MULTI_CATCH" -> {
                    double u = cc * e.power() * pf;
                    units += u;
                    procEv += u;
                }
                case "JACKPOT" -> {
                    double pity = e.pity() * Milestone.product(e.milestones(), lv, Milestone.Effect.PITY);
                    double rate = Math.min(1, EnchantMath.jackpotRate(cc, pity, e.pityMax()) * pl.a.luck());
                    jack += rate * e.power() * pf * ampJ * reps;
                }
                case "OVERCHARGE" -> {
                    double extra = Milestone.sum(e.milestones(), lv, Milestone.Effect.DURATION);
                    double u = e.actions() > 0 ? EnchantMath.uptimeActions(cc, e.actions() + extra)
                            : EnchantMath.uptimeSeconds(cc, aps, e.duration() + extra);
                    tempProcs *= 1 + u * (e.power() * pf - 1) * ampT;
                }
                case "ECHO" -> echo = Math.max(echo, Math.min(1, cc * reps));
                case "DISCOVERY" -> {
                    int ri = idx(e.reward());
                    if (ri >= 0) disc[ri] += cc * e.power() * pf;
                }
                case "KEY_FINDER" -> keys += cc * Math.max(1, e.power());
                case "OVERLOAD" -> overload = 1 - (1 - overload) * (1 - cc);
                // ---- AscendingGens mechanics: expected blocks per action (approximations, see AscendMechanics)
                case "HUNT" -> {
                    int links = e.links() + (int) Milestone.sum(e.milestones(), lv, Milestone.Effect.LINKS);
                    double u = Math.min(Math.max(1, links), cc * Math.max(1, e.actions())) * e.power() * pf * ampD;
                    units += u;
                    procEv += u;
                }
                case "FORMATION", "STORM", "RHYTHM", "STEP" -> {
                    if (passive) break;
                    double share = Math.min(1, lv / (double) Math.max(1, e.max()));
                    double u = switch (k) {
                        case "FORMATION" -> e.power() * pf * ampD * share;                                     // power x threshold per threshold actions
                        case "STORM" -> e.power() * pf * ampD * share / Math.max(1e-9, aps * Math.max(1, e.duration()));
                        case "RHYTHM" -> e.power() * pf * share / Math.max(2, e.threshold());
                        default -> 0.5 * e.value() / 100.0 * lv * pf;                                         // ~0.5 blocks moved per action
                    };
                    units += u;
                    procEv += u;
                }
                case "JUDGMENT" -> {
                    double u = cc * e.power() * pf * ampJ * (1 + 3) * reps;                                    // assumes realm index 3
                    units += u;
                    procEv += u;
                }
                case "BLOSSOM" -> {
                    double rate = Math.min(cc, 1.0 / Math.max(1, e.actions()));
                    double u = rate * Math.max(1, e.actions()) * e.power() * pf;
                    units += u;
                    procEv += u;
                }
                // ---- AscendingGens interactions (PULSE pays generator money; CATALYST / BOND / CHARM aren't income)
                case "PULSE" -> pulseCycles += Math.min(cc, 1.0 / Math.max(1e-9, aps * Math.max(1, e.duration()))) * Math.max(1, e.actions());
                case "ATTUNE" -> {
                    if (pl.asc == null || !pl.asc.unlocked("runes")) break;
                    long kinds = pl.asc.runes.copies.values().stream().filter(x -> x > 0).count();
                    double share = Math.min(1, lv / (double) Math.max(1, e.max()));
                    temp *= 1 + Math.min(Math.max(0, e.cap()), e.value() * kinds * share) * enchPrestigeFactor(pl, e) / 100.0;
                }
                case "PATIENCE" -> {
                    double share = Math.min(1, lv / (double) Math.max(1, e.max()));
                    double waited = Math.min(Math.max(1, e.duration()), 1.0 / Math.max(1e-9, aps));
                    temp *= 1 + e.value() * waited * share * enchPrestigeFactor(pl, e) / 100.0;
                }
                case "DEVOUR" -> {
                    double duty = Math.min(1, cc * Math.max(1, e.actions()));
                    devour *= 1 + duty * e.spread() * Math.max(0, e.power() * pf - 1);
                }
                default -> { }
            }
        }
        // ECHO repeats the biggest proc of the action once (never a jackpot, never itself)
        // AscendingGens: the Mirror of Souls repeats the biggest repeatable proc once more (modelled like Echo, <= 50%)
        double mirror = pl.asc == null ? 0 : Math.min(0.5, Math.max(0, pl.asc.factor("mirror_chance") - 1));
        double procScale = (1 + echo) * (1 + overload) * (1 + mirror);
        units *= procScale * devour;
        for (int i = 0; i < 5; i++) bonus[i] *= procScale;
        temp *= tempProcs;
        // AscendingGens: per-tool stats (mining / farming / fishing) and AFK-pad rewards (RewardEngine roll.temp)
        if (pl.asc != null) {
            temp *= pl.asc.factor(mode.equals("pickaxe") ? "mining" : mode.equals("hoe") ? "farming" : "fishing");
            if (passive) temp *= pl.asc.factor("afk_rewards");
        }

        // momentum (this tool's main reward)
        double mom = 1;
        for (Cfg.Ench e : list) {
            if (!e.kind().equals("MOMENTUM")) continue;
            int lv = pl.lvl(e.id());
            if (lv <= 0 || (passive && c.afkActiveOnly)) continue;
            double ramp = Math.max(1, e.power());
            double s = Math.max(1, sessionMinutes);
            double avg = s >= ramp ? 1 - ramp / (2 * s) : s / (2 * ramp);
            mom = 1 + e.value() * lv * avg;
        }
        int main = mode.equals("pickaxe") ? TOKENS : mode.equals("hoe") ? XP : PEARLS;

        double[] amount = new double[5];
        double fishExtra = 1, pearlExtra = 1;
        if (mode.equals("rod")) {
            double luckPct = (pl.a.ranked() ? 5.0 * c.ranks.size() : 0);
            for (Cfg.Ench e : list) if (e.kind().equals("LUCK")) luckPct += e.value() * pl.lvl(e.id())
                    * Milestone.product(e.milestones(), pl.lvl(e.id()), Milestone.Effect.POWER);
            double hotUp = c.hotDuration / (c.hotEvery + c.hotDuration) * 0.5;
            double eventUp = c.eventDuration / (c.eventEvery + c.eventDuration);
            double luckAvg = luckPct / 100.0 + hotUp * 0.5 + eventUp * 0.1 * c.eventAvg;
            pearlExtra = FishMath.expectedPearls(c.rarityChance, c.rarityPearls, luckAvg) * (1 + hotUp * (c.hotMulti - 1));
            fishExtra = 1 + eventUp * (c.eventAvg - 1);
        }
        for (int r = 0; r < 5; r++) {
            boolean procOnly = r == SHARDS || (mode.equals("hoe") && r == TOKENS);
            double unit = unitBase(mode, tier, r, p);
            if (unit <= 0) continue;
            double base = procOnly ? 0 : 1;
            double procU = (procOnly ? 0 : units + jack) + bonus[r];
            double total = r == XP ? base + procU * c.xpScale : base + procU;
            double multi = boost[r] * global(pl, r) * temp * (r == main ? mom : 1) * fishExtra * (r == PEARLS ? pearlExtra : 1);
            amount[r] = unit * total * multi;
        }
        for (int r = 0; r < 5; r++) {
            if (disc[r] <= 0) continue;
            amount[r] += disc[r] * discoveryUnit(r, p) * global(pl, r) * temp;
        }
        // AscendingGens companions: Phoenix burst (share of everything earned), Spirit Serpent strike (active play,
        // a share of the action's biggest reward every N actions)
        if (pl.asc != null) {
            double burst = pl.asc.burstShare(), strike = passive ? 0 : pl.asc.strikeShare();
            int big = 0;
            for (int r = 1; r < 5; r++) if (amount[r] > amount[big]) big = r;
            double bigAmt = amount[big];
            for (int r = 0; r < 5; r++) amount[r] *= 1 + burst;
            amount[big] += bigAmt * strike;
        }
        // Verdant Pulse: extra production cycles of the Domain (the generators' Money per cycle)
        if (pulseCycles > 0) amount[MONEY] += pulseCycles * genPerSecond(pl) * c.genInterval;
        double ef = (1 + units + jack) * temp * mom;
        return new Action(amount, credits, keys, ef, 1 + units, procCount);
    }

    double unitBase(String mode, Cfg.Tier tier, int r, long p) {
        if (mode.equals("hoe") && r == TOKENS) return best("pickaxe", p).r("TOKENS");
        if (r == SHARDS) {
            double v = tier.r("SHARDS");
            if (v <= 0) v = c.shardsPerCrop * Math.pow(c.shardsTierGrowth, tierNumber(mode, p) - 1);
            return v;
        }
        return tier.r(R[r]);
    }

    double discoveryUnit(int r, long p) {
        return switch (r) {
            case TOKENS -> best("pickaxe", p).r("TOKENS");
            case XP -> best("hoe", p).r("XP");
            case PEARLS -> best("rod", p).r("PEARLS");
            case SHARDS -> c.shardsPerCrop * Math.pow(c.shardsTierGrowth, tierNumber("pickaxe", p) - 1);
            default -> 0;
        };
    }

    // ------------------------------------------------------------------ generators

    double genPerSecond(Player pl) {
        double v = 0;
        for (int i = 0; i < pl.gens.length; i++) if (pl.gens[i] > 0) {
            // AscendingGens: a mutated stack multiplies its drops
            v += pl.gens[i] * c.gens.get(i).value() * (pl.asc == null ? 1 : pl.asc.genMultiplier(i));
        }
        double asc = pl.asc == null ? 1 : pl.asc.factor("generator_value") * (1 + pl.asc.saleShare());
        return v / c.genInterval * (1 + 0.075 * pl.island[3]) * c.sellMulti * global(pl, MONEY) * asc;
    }

    long gensOwned(Player pl) {
        long n = 0;
        for (long g : pl.gens) n += g;
        return n;
    }

    // ------------------------------------------------------------------ prestige

    /** Costs of the next n prestiges {money, tokens, xp}. */
    double[] prestigeCost(long p, long n) {
        if (c.legacy) return legacy.range(p, n);
        return new double[]{c.curve.moneyCurve().range(p, n), c.curve.tokenCurve().range(p, n), c.curve.xpCurve().range(p, n)};
    }

    long affordable(Player pl, long limit) {
        if (c.legacy) return legacy.affordable(pl.prestige, pl.money, pl.tokens, pl.xp, limit);
        long n = Math.min(limit, 1 + c.curve.xpCurve().affordable(pl.prestige + 1, pl.xp - c.curve.bandXp(pl.prestige), limit - 1));
        if (pl.xp < c.curve.bandXp(pl.prestige)) return 0;
        n = Math.min(n, c.curve.moneyCurve().affordable(pl.prestige, pl.money, n));
        n = Math.min(n, c.curve.tokenCurve().affordable(pl.prestige, pl.tokens, n));
        return Math.max(0, n);
    }

    static List<String> rewardsNames() {
        return new ArrayList<>(List.of(R));
    }
}
