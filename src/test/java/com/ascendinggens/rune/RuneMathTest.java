package com.ascendinggens.rune;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class RuneMathTest {

    static RuneConfig config() {
        return RuneConfig.parse(YamlConfiguration.loadConfiguration(new File("src/main/resources/runes.yml")));
    }

    @Test
    void shippedConfigParses() {
        RuneConfig c = config();
        assertEquals(8, c.rarities().size());
        assertEquals(6, c.families().size());
        assertEquals("legendary", c.pityRarity());
    }

    @Test
    void energyBanksRollsUpToTheCap() {
        RuneConfig c = config();
        RuneState s = new RuneState();
        double per = RuneMath.energyPerRoll(c, s);
        assertEquals(2, RuneMath.addEnergy(c, s, 2 * per + 5));
        assertEquals(5, s.energy, 1e-9);
        RuneMath.addEnergy(c, s, 1e9);
        assertEquals(c.maxStoredRolls(), s.rolls);
        assertTrue(s.energy <= RuneMath.energyPerRoll(c, s));
    }

    @Test
    void speedLowersEnergyPerRollWithAFloor() {
        RuneConfig c = config();
        RuneState s = new RuneState();
        double base = RuneMath.energyPerRoll(c, s);
        s.upgrades.put("speed", 10);
        assertTrue(RuneMath.energyPerRoll(c, s) < base);
        s.upgrades.put("speed", 10_000);
        assertEquals(base * 0.1, RuneMath.energyPerRoll(c, s), 1e-9);
    }

    @Test
    void rollUsesStoredRollsAndBulk() {
        RuneConfig c = config();
        RuneState s = new RuneState();
        s.rolls = 10;
        s.upgrades.put("bulk", 2);
        int bulk = RuneMath.bulk(c, s);
        assertTrue(bulk > 1);
        List<RuneMath.Found> found = RuneMath.roll(c, s, 4, 1, realm -> true, new SplittableRandom(1));
        assertEquals(4 * bulk, found.size());     // 4 rolls x bulk runes
        assertEquals(6, s.rolls);
        assertEquals(4, s.totalRolls);
        assertEquals(4L * bulk, s.copies.values().stream().mapToLong(Long::longValue).sum());
    }

    @Test
    void lockedFamiliesAreNeverRolled() {
        RuneConfig c = config();
        RuneState s = new RuneState();
        s.rolls = 200;
        List<RuneMath.Found> found = RuneMath.roll(c, s, 200, 1, realm -> realm.equals("qi_awakening"), new SplittableRandom(2));
        assertTrue(found.stream().allMatch(f -> f.family().key().equals("qi")), "only Qi before 300 rolls");
        s.rolls = 0;
        assertTrue(RuneMath.roll(c, s, 5, 1, realm -> false, new SplittableRandom(3)).isEmpty(), "nothing before Qi Awakening");
    }

    @Test
    void luckShiftsTheDistributionAndOddsRoughlyHold() {
        RuneConfig c = config();
        SplittableRandom r = new SplittableRandom(4);
        int n = 200_000, rarePlus = 0, rarePlusLucky = 0;
        RuneConfig.Rarity rare = c.rarity("rare");
        for (int i = 0; i < n; i++) {
            if (RuneMath.rarity(c, 1, r).index() >= rare.index()) rarePlus++;
            if (RuneMath.rarity(c, 3, r).index() >= rare.index()) rarePlusLucky++;
        }
        double p = rarePlus / (double) n;
        assertTrue(p > 0.055 && p < 0.07, "rare+ at luck 1: " + p);   // 1/20 + 1/120 + 1/1000 ... ≈ 0.0597
        assertTrue(rarePlusLucky > rarePlus * 2.5, "luck x3 nearly triples rare+");
    }

    @Test
    void pityGuaranteesTheRarity() {
        RuneConfig c = config();
        RuneState s = new RuneState();
        s.sincePity = c.pityRolls() - 1;
        s.rolls = 1;
        List<RuneMath.Found> f = RuneMath.roll(c, s, 1, 1, realm -> true, new SplittableRandom(5));
        assertTrue(f.get(0).rarity().index() >= c.rarity("legendary").index());
        assertEquals(0, s.sincePity);
    }

    @Test
    void starsComeFromDuplicatesAndBonusesAreCapped() {
        RuneConfig c = config();
        assertEquals(0, RuneMath.stars(c, 1));
        assertEquals(1, RuneMath.stars(c, 2));
        assertEquals(3, RuneMath.stars(c, 15));
        assertEquals(c.maxStars(), RuneMath.stars(c, Long.MAX_VALUE));
        RuneState s = new RuneState();
        s.copies.put("qi.primordial", Long.MAX_VALUE);
        s.upgrades.put("mastery", 40);
        RuneConfig.Family qi = c.family("qi");
        assertEquals(c.familyCap(), RuneMath.familyBonus(c, s, qi), 1e-9);
        assertEquals(c.familyCap(), RuneMath.statBonuses(c, s).get("money"), 1e-9);
    }
}
