package com.ascendinggens.dao;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class DaoMathTest {

    static DaoConfig config() {
        return DaoConfig.parse(YamlConfiguration.loadConfiguration(new File("src/main/resources/dao.yml")));
    }

    @Test
    void shippedConfigHasSixDaos() {
        DaoConfig c = config();
        assertEquals(6, c.daos().size());
        assertEquals("proc_chance", c.dao("destruction").stat());
    }

    @Test
    void levelsUpAndCarriesXp() {
        DaoConfig c = config();
        DaoState s = new DaoState();
        double first = DaoMath.xpFor(c, 0);
        assertEquals(1, DaoMath.addXp(c, s, "earth", first * 1.5));
        assertEquals(1, s.level("earth"));
        assertEquals(first * 0.5, s.xp("earth"), 1e-9);
        int gained = DaoMath.addXp(c, s, "earth", DaoMath.xpFor(c, 1) + DaoMath.xpFor(c, 2));
        assertEquals(2, gained);
    }

    @Test
    void stopsAtMaxLevel() {
        DaoConfig c = config();
        DaoState s = new DaoState();
        DaoMath.addXp(c, s, "life", 1e300);
        assertEquals(c.maxLevel(), s.level("life"));
        assertEquals(0, DaoMath.addXp(c, s, "life", 1e9));
        assertEquals(1.0, DaoMath.progress(c, s, "life"));
    }

    @Test
    void tiersAndBonus() {
        DaoConfig c = config();
        assertEquals("Unawakened", DaoMath.tier(c, 0));
        assertEquals("Insight", DaoMath.tier(c, 24));
        assertEquals("Dao Lord", DaoMath.tier(c, 100));
        assertEquals(0.5, DaoMath.bonus(c.dao("earth"), 50), 1e-9);
    }
}
