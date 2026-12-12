package com.ascendinggens.constellation;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class ConstellationCoreTest {

    static ConstellationCore.Config config() {
        return ConstellationCore.Config.parse(YamlConfiguration.loadConfiguration(new File("src/main/resources/constellations.yml")));
    }

    @Test
    void sevenPathsOfFiveStars() {
        var c = config();
        assertEquals(7, c.paths().size());
        c.paths().forEach(p -> assertEquals(5, p.costs().size()));
    }

    @Test
    void pointsComeFromPrestige() {
        var c = config();
        assertEquals(0, ConstellationCore.earned(c, 499_999));
        assertEquals(1, ConstellationCore.earned(c, 500_000));
        assertEquals(3, ConstellationCore.earned(c, 600_000));
    }

    @Test
    void buyInOrderAndSpend() {
        var c = config();
        var s = new ConstellationCore.State();
        assertNull(ConstellationCore.buy(c, s, "fortune", 500_000));
        assertTrue(ConstellationCore.buy(c, s, "fortune", 500_000).startsWith("needs"));
        assertNull(ConstellationCore.buy(c, s, "fortune", 550_000));
        assertEquals(2, s.stars("fortune"));
        assertEquals(0, ConstellationCore.available(c, s, 550_000));
    }

    @Test
    void completionAddsItsBonus() {
        var c = config();
        var s = new ConstellationCore.State();
        long rich = 100_000_000;
        for (int i = 0; i < 5; i++) assertNull(ConstellationCore.buy(c, s, "fortune", rich));
        assertEquals("complete", ConstellationCore.buy(c, s, "fortune", rich));
        assertEquals(0.10 * 5 + 0.25, ConstellationCore.bonuses(c, s).get("money"), 1e-9);
    }

    @Test
    void resetRefundsWithACooldown() {
        var c = config();
        var s = new ConstellationCore.State();
        ConstellationCore.buy(c, s, "fate", 10_000_000);
        assertNull(ConstellationCore.reset(c, s, 10_000_000L));
        assertEquals(0, ConstellationCore.spent(c, s));
        assertNotNull(ConstellationCore.reset(c, s, 10_000_000L + 1000));
    }
}
