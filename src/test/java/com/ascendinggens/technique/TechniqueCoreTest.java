package com.ascendinggens.technique;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TechniqueCoreTest {

    static final Technique QI = new Technique("qi_gathering", "Qi Gathering", "token_greed", 10, 40);
    static final Technique PALM = new Technique("thunder_palm", "Thunder Palm", "explosive", 30, 30);
    static final Technique LOTUS = new Technique("golden_lotus", "Golden Lotus", "jackpot", 60, 0);
    static final Technique DRAGON = new Technique("dragons_descent", "Dragon's Descent", "abyssal_surge", 100, 0);

    @Test
    void highestPriorityWins() {
        TechniqueThrottle th = new TechniqueThrottle(6, 100);
        UUID p = UUID.randomUUID();
        var t = th.choose(p, List.of(new TechniqueThrottle.Trigger(QI, 50), new TechniqueThrottle.Trigger(PALM, 3)), 0);
        assertEquals("thunder_palm", t.technique().id());
    }

    @Test
    void cooldownSkipsToTheNextCandidate() {
        TechniqueThrottle th = new TechniqueThrottle(0, 100);
        UUID p = UUID.randomUUID();
        assertEquals(PALM, th.choose(p, List.of(new TechniqueThrottle.Trigger(PALM, 1)), 0).technique());
        var t = th.choose(p, List.of(new TechniqueThrottle.Trigger(PALM, 1), new TechniqueThrottle.Trigger(QI, 1)), 10);
        assertEquals(QI, t.technique());                       // palm still cooling down (30 ticks)
        assertNull(th.choose(p, List.of(new TechniqueThrottle.Trigger(PALM, 1)), 29));
        assertEquals(PALM, th.choose(p, List.of(new TechniqueThrottle.Trigger(PALM, 1)), 30).technique());
    }

    @Test
    void playerGapStopsSpamButNotUltimates() {
        TechniqueThrottle th = new TechniqueThrottle(6, 100);
        UUID p = UUID.randomUUID();
        assertNotNull(th.choose(p, List.of(new TechniqueThrottle.Trigger(LOTUS, 1)), 0));
        assertNull(th.choose(p, List.of(new TechniqueThrottle.Trigger(QI, 1)), 3));
        assertEquals(DRAGON, th.choose(p, List.of(new TechniqueThrottle.Trigger(DRAGON, 1)), 3).technique());
        assertNotNull(th.choose(p, List.of(new TechniqueThrottle.Trigger(QI, 1)), 10));
    }

    @Test
    void playersAreIndependent() {
        TechniqueThrottle th = new TechniqueThrottle(6, 100);
        assertNotNull(th.choose(UUID.randomUUID(), List.of(new TechniqueThrottle.Trigger(PALM, 1)), 0));
        assertNotNull(th.choose(UUID.randomUUID(), List.of(new TechniqueThrottle.Trigger(PALM, 1)), 0));
        assertNull(th.choose(UUID.randomUUID(), List.of(), 0));
    }

    @Test
    void dragonPathIsContinuousAndStrikesTheTarget() {
        DragonFlightPath path = DragonFlightPath.standard(0.7);
        double[] prev = path.at(0);
        assertEquals(16, prev[1], 1e-9);
        for (int i = 1; i <= 1000; i++) {
            double[] p = path.at(i / 1000.0);
            double step = Math.sqrt(Math.pow(p[0] - prev[0], 2) + Math.pow(p[1] - prev[1], 2) + Math.pow(p[2] - prev[2], 2));
            assertTrue(step < 0.5, "jump of " + step + " at t=" + i / 1000.0);
            prev = p;
        }
        double[] hit = path.at(DragonFlightPath.IMPACT);
        assertEquals(0, hit[0], 1e-9);
        assertEquals(0.5, hit[1], 1e-9);
        assertEquals(0, hit[2], 1e-9);
        assertTrue(path.at(1)[1] > 20, "it leaves upward");
    }

    @Test
    void dragonDivesDownwardBeforeImpact() {
        DragonFlightPath path = DragonFlightPath.standard(0);
        double[] tan = path.tangent((DragonFlightPath.DIVE_START + DragonFlightPath.IMPACT) / 2);
        assertTrue(tan[1] < -0.5, "diving: " + tan[1]);
        assertTrue(path.tangent(0.95)[1] > 0.5, "climbing away");
    }
}
