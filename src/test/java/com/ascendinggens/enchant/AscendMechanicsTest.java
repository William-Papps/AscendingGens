package com.ascendinggens.enchant;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AscendMechanicsTest {

    @Test
    void huntPacksGrowAndEnd() {
        var s = new AscendMechanics.State();
        AscendMechanics.huntProc(s, "w", 3, 2);
        AscendMechanics.huntProc(s, "w", 3, 2);
        assertEquals(2, s.wolves("w"));
        assertEquals(20, AscendMechanics.hunt(s, "w", 10));
        assertEquals(20, AscendMechanics.hunt(s, "w", 10));
        assertEquals(0, AscendMechanics.hunt(s, "w", 10));
        for (int i = 0; i < 10; i++) AscendMechanics.huntProc(s, "w", 3, 5);
        assertEquals(3, s.wolves("w"), "capped pack");
    }

    @Test
    void formationFiresAtThresholdAndScattersWhenIdle() {
        var s = new AscendMechanics.State();
        for (int i = 0; i < 4; i++) assertEquals(0, AscendMechanics.formation(s, "f", i * 100, 5, 1000, 2));
        assertEquals(10, AscendMechanics.formation(s, "f", 500, 5, 1000, 2));
        assertEquals(0, s.swords("f"));
        AscendMechanics.formation(s, "f", 600, 5, 1000, 2);
        AscendMechanics.formation(s, "f", 700, 5, 1000, 2);
        AscendMechanics.formation(s, "f", 5000, 5, 1000, 2);  // idle too long: starts again at 1
        assertEquals(1, s.swords("f"));
    }

    @Test
    void devourBanksAndReleasesMultiplied() {
        var s = new AscendMechanics.State();
        assertTrue(AscendMechanics.devourProc(s, "v", 3, 0, 60_000));
        assertFalse(AscendMechanics.devourProc(s, "v", 3, 0, 60_000), "no stacking");
        assertArrayEquals(new double[]{-5, 0}, AscendMechanics.devour(s, "v", 10, 0.5, 3, 1), 1e-9);
        assertArrayEquals(new double[]{-5, 0}, AscendMechanics.devour(s, "v", 10, 0.5, 3, 2), 1e-9);
        double[] last = AscendMechanics.devour(s, "v", 10, 0.5, 3, 3);   // bank 15 x3 = 45, this action gave 5
        assertEquals(45, last[1], 1e-9);
        assertEquals(40, last[0], 1e-9);
        assertFalse(s.devouring("v"));
    }

    @Test
    void devourTimeoutNeverLoses() {
        var s = new AscendMechanics.State();
        AscendMechanics.devourProc(s, "v", 10, 0, 1000);
        AscendMechanics.devour(s, "v", 10, 0.5, 3, 10);
        double[] r = AscendMechanics.devour(s, "v", 10, 0.5, 3, 5000);
        assertEquals(5, r[1], 1e-9, "released at x1");
    }

    @Test
    void stormNeedsContinuousActivity() {
        var s = new AscendMechanics.State();
        assertEquals(0, AscendMechanics.storm(s, "t", 1000, 1000, 3000, 5));
        AscendMechanics.endAction(s, 1000);
        assertEquals(0, AscendMechanics.storm(s, "t", 1900, 1000, 3000, 5));
        AscendMechanics.endAction(s, 1900);
        assertEquals(1, AscendMechanics.storm(s, "t", 2100, 1000, 3000, 5));
        AscendMechanics.endAction(s, 2100);
        assertEquals(0, AscendMechanics.storm(s, "t", 60_000, 1000, 3000, 5), "an idle gap restarts it");
    }

    @Test
    void dualityRewardsAlternation() {
        var s = new AscendMechanics.State();
        assertEquals(1, AscendMechanics.duality(s, true, false, 0.5));
        assertEquals(1.5, AscendMechanics.duality(s, false, true, 0.5));
        assertEquals(1, AscendMechanics.duality(s, false, true, 0.5), "same family twice: no bonus");
        assertEquals(1.5, AscendMechanics.duality(s, true, false, 0.5));
    }

    @Test
    void stepCountsMovementButNotTeleports() {
        var s = new AscendMechanics.State();
        assertEquals(0, AscendMechanics.step(s, "w", 0, 0, 8, 30));
        assertEquals(5, AscendMechanics.step(s, "w", 3, 4, 8, 30), 1e-9);
        assertEquals(8, AscendMechanics.step(s, "w", 3, 24, 8, 30), 1e-9, "capped");
        assertEquals(0, AscendMechanics.step(s, "w", 500, 24, 8, 30), "teleport");
        assertEquals(0, AscendMechanics.step(s, "other", 501, 24, 8, 30), "world change");
    }

    @Test
    void blossomMaturesWithActivityAndStages() {
        var s = new AscendMechanics.State();
        AscendMechanics.blossomProc(s, "b", 3, 3);
        AscendMechanics.blossomProc(s, "b", 3, 3);       // stage 2
        assertEquals(0, AscendMechanics.blossom(s, "b", 4, 1.5));
        assertEquals(0, AscendMechanics.blossom(s, "b", 4, 1.5));
        assertEquals(12 * 1.5 * 2, AscendMechanics.blossom(s, "b", 4, 1.5), 1e-9);
        assertEquals(0, s.blossomLeft("b"));
    }

    @Test
    void rhythmIsDeterministic() {
        var s = new AscendMechanics.State();
        int strikes = 0;
        for (int i = 0; i < 30; i++) if (AscendMechanics.rhythm(s, "r", 10)) strikes++;
        assertEquals(3, strikes);
    }

    @Test
    void rebirthOnlyOncePerCycle() {
        var s = new AscendMechanics.State();
        assertTrue(AscendMechanics.mayRebirth(s, "overcharge"));
        assertFalse(AscendMechanics.mayRebirth(s, "overcharge"), "the reborn effect isn't reborn again");
        assertTrue(AscendMechanics.mayRebirth(s, "overcharge"), "the next natural effect may be");
    }
}
