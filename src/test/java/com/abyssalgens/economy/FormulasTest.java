package com.abyssalgens.economy;

import com.abyssalgens.util.Format;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** EnchantMath, GenEconomy, Milestone, FishMath, Num and Format. */
class FormulasTest {

    @Test
    void sphereBlocks() {
        assertEquals(1, EnchantMath.sphereBlocks(0));
        assertEquals(7, EnchantMath.sphereBlocks(1));
        assertEquals(33, EnchantMath.sphereBlocks(2));
        assertEquals(123, EnchantMath.sphereBlocks(3));
        assertEquals(EnchantMath.sphereBlocks(EnchantMath.MAX_RADIUS), EnchantMath.sphereBlocks(1000), "radius is capped");
    }

    @Test
    void chainIsBounded() {
        assertEquals(1, EnchantMath.chainExpected(0, 10), 1e-12);
        assertEquals(2 - Math.pow(0.5, 5), EnchantMath.chainExpected(0.5, 6), 1e-9);
        assertTrue(EnchantMath.chainExpected(5, 1_000_000) <= EnchantMath.MAX_LINKS, "never past the link cap");
    }

    @Test
    void procBoostsAreCapped() {
        // 10% chance, 15% cap, boosts x5 -> limited to cap x 2 = 30%
        assertEquals(30, EnchantMath.boosted(10, 5, 15, 2), 1e-12);
        assertEquals(12, EnchantMath.boosted(10, 1.2, 15, 2), 1e-12);
        assertEquals(100, EnchantMath.boosted(80, 10, 90, 2), 1e-12, "never past 100%");
        assertEquals(0, EnchantMath.boosted(10, Double.NaN, 15, 2), 1e-12);
    }

    @Test
    void uptimes() {
        assertEquals(0, EnchantMath.uptimeSeconds(0, 10, 15));
        double u = EnchantMath.uptimeSeconds(0.004, 10, 15);
        assertTrue(u > 0.4 && u < 0.5, "x2.5 for 15s at 0.4% and 10/s is up ~45% of the time: " + u);
        assertEquals(1, EnchantMath.uptimeSeconds(1, 10, 1), 1e-12);
        assertEquals(20 / 120.0, EnchantMath.chargeUptime(100_000, 100, 10, 20), 1e-12);
        assertEquals(0, EnchantMath.chargeUptime(100, 0, 10, 20));
    }

    @Test
    void jackpotPityRampsAndCaps() {
        double c = 0.0005;
        assertEquals(c, EnchantMath.jackpotChance(c, 0, 2, 3), 1e-15);
        assertEquals(c * 3, EnchantMath.jackpotChance(c, 2000, 2, 3), 1e-15, "1/c misses with pity 2 -> x3");
        assertEquals(c * 3, EnchantMath.jackpotChance(c, 1_000_000, 2, 3), 1e-15, "never past pity-max");
    }

    @Test
    void slotCurves() {
        assertEquals(333_333, GenEconomy.prestigeSlots(GenEconomy.SlotMode.LINEAR, 1_000_000, 1, 3), "the old rule");
        int power = GenEconomy.prestigeSlots(GenEconomy.SlotMode.POWER, 1_000_000, 2, 0.55);
        assertTrue(power > 3000 && power < 5000, "new rule at P1M: " + power);
        assertEquals(0, GenEconomy.prestigeSlots(GenEconomy.SlotMode.POWER, 0, 2, 0.55));
        assertEquals(0, GenEconomy.prestigeSlots(GenEconomy.SlotMode.POWER, -5, 2, 0.55));
    }

    @Test
    void overclock() {
        double sum = 0;
        for (int l = 10; l < 30; l++) sum += GenEconomy.overclockCost(1e7, 1.12, l);
        assertEquals(sum, GenEconomy.overclockCost(1e7, 1.12, 10, 20), sum * 1e-9);
        int n = GenEconomy.overclockAffordable(1e7, 1.12, 10, sum, 1000);
        assertEquals(20, n);
        assertEquals(5, GenEconomy.overclockAffordable(1e7, 1.12, 10, 1e300, 5), "room limit");
        assertEquals(0, GenEconomy.overclockCap(100, 250, 25, 150));
        assertEquals(1, GenEconomy.overclockCap(250, 250, 25, 150));
        assertEquals(26, GenEconomy.overclockCap(2500, 250, 25, 150));
        assertEquals(150, GenEconomy.overclockCap(Long.MAX_VALUE / 2, 250, 25, 150));
        assertEquals(Math.pow(1.08, 40), GenEconomy.overclockMulti(1.08, 40), 1e-6);
    }

    @Test
    void milestones() {
        List<Milestone> m = List.of(new Milestone(100, Milestone.Effect.POWER, 1.5, "a"),
                new Milestone(200, Milestone.Effect.POWER, 2, "b"), new Milestone(150, Milestone.Effect.RADIUS, 1, "c"));
        assertEquals(1, Milestone.product(m, 99, Milestone.Effect.POWER), 1e-12);
        assertEquals(3, Milestone.product(m, 200, Milestone.Effect.POWER), 1e-12);
        assertEquals(1, Milestone.sum(m, 150, Milestone.Effect.RADIUS), 1e-12);
        assertEquals(150, Milestone.next(m, 120).level());
        assertNull(Milestone.next(m, 200));
        assertEquals(Milestone.Effect.CHARGE_RATE, Milestone.Effect.parse("charge_rate"));
        assertNull(Milestone.Effect.parse("nope"));
    }

    @Test
    void fishLuck() {
        double[] c = {70, 18, 8, 2.8, 0.9, 0.25, 0.04, 0.01}, p = {1, 1.25, 1.75, 3, 5, 10, 25, 100};
        double none = FishMath.expectedPearls(c, p, 0), lucky = FishMath.expectedPearls(c, p, 1);
        assertEquals(1.239, none, 0.01);
        assertTrue(lucky > none * 1.15, "luck raises expected Pearls");
    }

    @Test
    void numericSafety() {
        assertEquals(0, Num.balance(Double.NaN));
        assertEquals(0, Num.balance(-5));
        assertEquals(Num.MAX, Num.balance(Double.POSITIVE_INFINITY));
        assertEquals(Double.POSITIVE_INFINITY, Num.cost(Double.NaN), "an unknown cost is unaffordable");
        assertFalse(Num.ok(Double.POSITIVE_INFINITY));
        assertEquals(Num.MAX, Num.mul(1e200, 1e200));
    }

    @Test
    void formatting() {
        assertEquals("1.5K", Format.compact(1500));
        assertEquals("1Tg", Format.compact(1e93));
        assertEquals("1.23e120", Format.compact(1.234e120));
        assertEquals("∞", Format.compact(Double.POSITIVE_INFINITY));
    }
}
