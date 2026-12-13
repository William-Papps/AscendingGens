package com.abyssalgens.sim;

import com.abyssalgens.economy.Milestone;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates the shipped economy configs (the ones the plugin loads) and runs a short simulation on them, so a broken
 * number or a typo in enchants.yml fails the build instead of the live server.
 */
class ConfigAndSimulationTest {

    static final File RES = new File("src/main/resources");
    static final Set<String> KINDS = Set.of("BOOST", "PROC_BONUS", "EXPLOSION", "LAYER", "CHAIN", "JACKPOT", "OVERCHARGE",
            "CHARGE", "ECHO", "AMPLIFY", "DISCOVERY", "LUCK", "MULTI_CATCH", "LURE", "MOMENTUM", "KEY_FINDER",
            // AscendingGens mechanics
            "HUNT", "FORMATION", "DEVOUR", "JUDGMENT", "STORM", "DUALITY", "STEP", "BLOSSOM", "RHYTHM", "REBIRTH", "JADE",
            "PULSE", "CATALYST", "BOND", "ATTUNE", "PATIENCE", "CHARM");

    @Test
    void enchantsAreDistinctAndValid() {
        Cfg c = new Cfg(RES);
        Set<String> ids = new HashSet<>();
        for (String mode : Cfg.MODES) {
            List<Cfg.Ench> list = c.enchants.get(mode);
            // AscendingGens: the roadmap targets 30-40 distinct techniques in total, so up to 24 per tool
            assertTrue(list.size() >= 10 && list.size() <= 24, mode + " should have 10-24 enchants, has " + list.size());
            Set<String> kinds = new HashSet<>();
            for (Cfg.Ench e : list) {
                assertTrue(ids.add(e.id()), "duplicate id " + e.id());
                assertTrue(KINDS.contains(e.kind()), e.id() + ": unknown kind " + e.kind());
                assertTrue(e.max() > 0 && e.cost() > 0, e.id() + ": max / cost");
                assertTrue(Double.isFinite(e.price(0, e.max())), e.id() + ": full price must be finite");
                if (!e.kind().equals("MOMENTUM") && !e.kind().equals("LURE") && e.growth() <= 1) {
                    fail(e.id() + " should use geometric growth");
                }
                for (Milestone m : e.milestones()) assertTrue(m.level() > 0 && m.level() <= e.max(), e.id() + ": milestone level " + m.level());
                kinds.add(e.kind());
            }
            assertTrue(kinds.size() >= 9, mode + " should have at least 9 different mechanics, has " + kinds);
        }
        // the three tools must not be the same list with renamed currencies
        assertTrue(c.enchants.get("pickaxe").stream().anyMatch(e -> e.kind().equals("CHAIN")));
        assertTrue(c.enchants.get("hoe").stream().anyMatch(e -> e.kind().equals("BOOST")));
        assertTrue(c.enchants.get("rod").stream().anyMatch(e -> e.kind().equals("LUCK")));
    }

    /** Monetisation (2026-12-13): the top rank is x2 at most, gamepasses never boost a currency. */
    @Test
    void paidRanksAndGamepassesStayMinimal() {
        YamlConfiguration store = YamlConfiguration.loadConfiguration(new File(RES, "store.yml"));
        var ranks = store.getConfigurationSection("ranks");
        assertTrue(ranks != null && !ranks.getKeys(false).isEmpty());
        for (String id : ranks.getKeys(false)) {
            for (String r : List.of("money", "tokens", "pearls", "xp", "shards")) {
                double m = ranks.getDouble(id + "." + r, 1);
                assertTrue(m >= 1 && m <= 2.0, "rank " + id + " " + r + " multiplier " + m + " is above x2");
            }
        }
        var passes = store.getConfigurationSection("gamepasses");
        for (String id : passes.getKeys(false)) {
            for (String r : List.of("money", "tokens", "pearls", "xp", "shards")) {
                assertFalse(passes.contains(id + "." + r), "gamepass " + id + " boosts " + r);
            }
        }
        var retired = store.getConfigurationSection("retired-gamepasses");
        for (String id : List.of("double_money", "double_tokens", "pearl_boost")) {
            assertFalse(passes.contains(id), id + " is still sold");
            assertTrue(retired != null && retired.getLong(id) > 0, id + " needs a refund price");
        }
    }

    @Test
    void everyOldEnchantHasARefundPrice() {
        YamlConfiguration now = YamlConfiguration.loadConfiguration(new File(RES, "enchants.yml"));
        YamlConfiguration old = YamlConfiguration.loadConfiguration(new File("sim/baseline-config/enchants.yml"));
        Set<String> priced = new HashSet<>();
        for (Map<?, ?> m : now.getMapList("migration.old-prices")) priced.add(String.valueOf(m.get("id")));
        for (String mode : Cfg.MODES) for (Map<?, ?> m : old.getMapList(mode)) {
            assertTrue(priced.contains(String.valueOf(m.get("id"))), "no refund price for old enchant " + m.get("id"));
        }
        assertEquals(24, now.getInt("migration.version"));
    }

    @Test
    void unlockLaddersIncreaseAndReachTheEndgame() {
        Cfg c = new Cfg(RES);
        for (String mode : Cfg.MODES) {
            List<Cfg.Tier> t = c.tiers.get(mode);
            for (int i = 1; i < t.size(); i++) {
                assertTrue(t.get(i).prestige() >= t.get(i - 1).prestige(), mode + " unlocks out of order at " + t.get(i).id());
                assertTrue(t.get(i).rewards().values().stream().allMatch(v -> v > 0 && Double.isFinite(v)));
            }
            assertTrue(t.get(t.size() - 1).prestige() >= 500_000, mode + " ladder must last the season");
        }
        assertTrue(c.genLocks, "generators unlock with prestige");
        int last = -1;
        for (Cfg.GenT g : c.gens) {
            assertTrue(g.prestige() >= last);
            last = g.prestige();
        }
        assertTrue(last >= 500_000);
        assertFalse(c.legacy, "the shipped gameplay.yml uses the new prestige curve");
        assertTrue(c.overclock);
    }

    @Test
    void prestigeCurveIsFiniteToTenMillion() {
        Cfg c = new Cfg(RES);
        for (long p : new long[]{0, 1, 100, 10_000, 1_000_000, 10_000_000}) {
            assertTrue(Double.isFinite(c.curve.moneyCost(p)) && c.curve.moneyCost(p) > 0);
            assertTrue(Double.isFinite(c.curve.tokenCost(p)) && c.curve.tokenCost(p) > 0);
            assertTrue(Double.isFinite(c.curve.bandXp(p)) && c.curve.bandXp(p) > 0);
        }
    }

    @Test
    void shortSimulationIsSane() {
        Cfg c = new Cfg(RES);
        Archetype a = Archetype.all().stream().filter(x -> x.id().equals("regular")).findFirst().orElseThrow();
        Run r = new Run(c, a, 42, 2, 1);
        r.run();
        assertTrue(r.pl.prestige > 0, "a regular player prestiges in two days");
        for (double[] row : r.hourly) for (double v : row) assertTrue(Double.isFinite(v), "no NaN / Infinity in the simulation");
        assertTrue(r.pl.money >= 0 && r.pl.tokens >= 0 && r.pl.xp >= 0);
    }

    @Test
    void sameSeedSameResult() {
        Cfg c = new Cfg(RES);
        Archetype a = Archetype.all().get(0);
        Run x = new Run(c, a, 7, 1, 1), y = new Run(c, a, 7, 1, 1);
        x.run();
        y.run();
        assertEquals(x.pl.prestige, y.pl.prestige, "the simulation is reproducible");
    }
}
