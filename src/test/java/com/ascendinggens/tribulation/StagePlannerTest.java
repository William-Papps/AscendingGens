package com.ascendinggens.tribulation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StagePlannerTest {

    @Test
    void openGroundKeepsTheWayThePlayerLooks() {
        StagePlanner.Plan p = StagePlanner.plan((x, y, z) -> true, 0.5, 65.6, 0.5, 135, 12, 10);
        assertEquals(135, p.yaw(), 0.01);
        assertEquals(1, p.openness(), 0.001);
    }

    @Test
    void aWallAheadTurnsTheStageAside() {
        // yaw 0 looks to +z; a wall stands 3 blocks ahead, everything else is open
        StagePlanner.Plan p = StagePlanner.plan((x, y, z) -> z < 3, 0.5, 65.6, 0.5, 0, 12, 10);
        assertTrue(Math.abs(p.yaw()) >= 65, "turned to " + p.yaw());
        assertTrue(p.openness() > 0.8);
    }

    @Test
    void aShaftReportsThatNothingFits() {
        StagePlanner.Plan p = StagePlanner.plan((x, y, z) -> x == 0 && z == 0, 0.5, 65.6, 0.5, 90, 12, 10);
        assertTrue(p.openness() < 0.2);
        assertEquals(90, p.yaw(), 0.01);
    }
}
