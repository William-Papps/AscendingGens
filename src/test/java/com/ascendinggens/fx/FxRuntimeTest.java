package com.ascendinggens.fx;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class FxRuntimeTest {

    private static final Logger LOG = Logger.getLogger("fx-test");

    private static FxRuntime runtime(int max, int perOwner) {
        return new FxRuntime(LOG, max, perOwner, Long.MAX_VALUE / 4);
    }

    @Test
    void stagesPlayInOrderAndCleanupRunsOnce() {
        List<String> log = new ArrayList<>();
        int[] cleanups = {0};
        Choreography c = Choreography.builder("t")
                .stage(Stage.ANTICIPATION, 2).stage(Stage.MANIFESTATION, 1).stage(Stage.IMPACT, 1).stage(Stage.AFTERMATH, 2)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> { log.add("A" + ctx.tick()); ctx.onCleanup(() -> cleanups[0]++); })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> log.add("M" + ctx.tick()))
                .at(Stage.IMPACT, 0, (ctx, t) -> log.add("I" + ctx.tick()))
                .during(Stage.AFTERMATH, 0, 1, 1, Quality.MINIMAL, (ctx, t) -> log.add("F" + ctx.stageTick()))
                .build();
        assertEquals(6, c.totalTicks());
        FxRuntime rt = runtime(10, 10);
        assertNotNull(rt.play(c, UUID.randomUUID(), Quality.FULL));
        for (int i = 0; i < 10; i++) rt.tick();
        assertEquals(List.of("A0", "M2", "I3", "F0", "F1"), log);
        assertEquals(1, cleanups[0]);
        assertEquals(0, rt.activeCount());
    }

    @Test
    void qualityFiltersCues() {
        List<String> log = new ArrayList<>();
        Choreography c = Choreography.builder("q").stage(Stage.IMPACT, 1)
                .at(Stage.IMPACT, 0, Quality.FULL, (ctx, t) -> log.add("full"))
                .at(Stage.IMPACT, 0, Quality.REDUCED, (ctx, t) -> log.add("reduced"))
                .at(Stage.IMPACT, 0, (ctx, t) -> log.add("always"))
                .build();
        FxRuntime rt = runtime(10, 10);
        rt.play(c, UUID.randomUUID(), Quality.MINIMAL);
        rt.tick();
        assertEquals(List.of("always"), log);
    }

    @Test
    void budgetsSkipVisualsOnly() {
        Choreography c = Choreography.builder("b").stage(Stage.IMPACT, 5).build();
        FxRuntime rt = runtime(3, 2);
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        assertNotNull(rt.play(c, a, Quality.FULL));
        assertNotNull(rt.play(c, a, Quality.FULL));
        assertNull(rt.play(c, a, Quality.FULL), "per-owner cap");
        assertNotNull(rt.play(c, b, Quality.FULL));
        assertNull(rt.play(c, b, Quality.FULL), "global cap");
        rt.cancelOwner(a);
        assertEquals(1, rt.activeCount());
        rt.shutdown();
        assertEquals(0, rt.activeCount());
    }

    /** An effect with a priority, counting its cleanups. */
    private static FxInstance ranked(Choreography c, UUID owner, int priority, int[] cleaned) {
        FxInstance fx = new FxInstance(c, owner, Quality.FULL) {
            @Override public int priority() { return priority; }
        };
        fx.onCleanup(() -> cleaned[0]++);
        return fx;
    }

    @Test
    void aMoreImportantEffectTakesTheLeastImportantPlace() {
        Choreography c = Choreography.builder("p").stage(Stage.IMPACT, 50).build();
        FxRuntime rt = runtime(10, 3);
        UUID a = UUID.randomUUID();
        int[] low = {0}, mid = {0}, high = {0}, ult = {0};
        FxInstance everyday = rt.play(ranked(c, a, 10, low));
        rt.play(ranked(c, a, 30, mid));
        rt.play(ranked(c, a, 60, high));
        assertNull(rt.play(ranked(c, a, 10, new int[1])), "an equal or lesser effect waits its turn");
        assertNotNull(rt.play(ranked(c, a, 100, ult)), "the ultimate plays");
        assertTrue(everyday.finished());
        assertEquals(1, low[0], "the replaced effect was cleaned up, once");
        assertEquals(0, mid[0] + high[0]);
        assertEquals(3, rt.countOwner(a));
        rt.tick();
        assertEquals(1, low[0]);
        assertEquals(3, rt.activeCount());
        rt.shutdown();
        assertEquals(1, ult[0]);
    }

    @Test
    void theServerBudgetAlsoYieldsToPriority() {
        Choreography c = Choreography.builder("g").stage(Stage.IMPACT, 50).build();
        FxRuntime rt = runtime(2, 5);
        int[] x = {0}, y = {0};
        rt.play(ranked(c, UUID.randomUUID(), 40, x));
        rt.play(ranked(c, UUID.randomUUID(), 20, y));
        assertNull(rt.play(ranked(c, UUID.randomUUID(), 20, new int[1])));
        assertNotNull(rt.play(ranked(c, UUID.randomUUID(), 90, new int[1])));
        assertEquals(0, x[0]);
        assertEquals(1, y[0]);
        assertEquals(2, rt.activeCount());
    }

    @Test
    void anEffectStartedFromACueDoesNotBreakTheTick() {
        FxRuntime rt = runtime(2, 2);
        UUID a = UUID.randomUUID();
        Choreography inner = Choreography.builder("inner").stage(Stage.IMPACT, 5).build();
        int[] cleaned = {0};
        Choreography outer = Choreography.builder("outer").stage(Stage.IMPACT, 5)
                .at(Stage.IMPACT, 1, (ctx, t) -> rt.play(ranked(inner, a, 80, new int[1]))).build();
        rt.play(ranked(inner, a, 5, cleaned));
        rt.play(ranked(outer, a, 50, new int[1]));
        for (int i = 0; i < 3; i++) rt.tick();
        assertEquals(1, cleaned[0], "the low effect gave way to the one a cue started");
        assertEquals(2, rt.activeCount());
        for (int i = 0; i < 10; i++) rt.tick();
        assertEquals(0, rt.activeCount());
    }

    @Test
    void failingCueIsStoppedAndCleanedUp() {
        int[] cleaned = {0};
        Choreography c = Choreography.builder("boom").stage(Stage.IMPACT, 5)
                .at(Stage.IMPACT, 0, (ctx, t) -> ctx.onCleanup(() -> cleaned[0]++))
                .at(Stage.IMPACT, 1, (ctx, t) -> { throw new IllegalStateException("test"); })
                .build();
        FxRuntime rt = runtime(10, 10);
        rt.play(c, UUID.randomUUID(), Quality.FULL);
        rt.tick();
        rt.tick();
        assertEquals(0, rt.activeCount());
        assertEquals(1, cleaned[0]);
    }

    @Test
    void cueStartingAfterStageIsRejected() {
        assertThrows(IllegalStateException.class, () ->
                Choreography.builder("bad").stage(Stage.IMPACT, 2).at(Stage.IMPACT, 2, (ctx, t) -> {}).build());
    }

    @Test
    void guardBlocksRecursionDepthAndSpam() {
        ActivationGuard g = new ActivationGuard(3, 2);
        UUID p = UUID.randomUUID();
        try (ActivationGuard.Token t1 = g.enter(p, "soul_echo", 0)) {
            assertNotNull(t1);
            assertNull(g.enter(p, "soul_echo", 0), "same trigger twice in one chain");
            try (ActivationGuard.Token t2 = g.enter(p, "mirror", 0)) {
                assertNotNull(t2);
                try (ActivationGuard.Token t3 = g.enter(p, "lotus", 0)) {
                    assertNotNull(t3);
                    assertNull(g.enter(p, "wolves", 0), "too deep");
                }
            }
        }
        assertEquals(0, g.depth(p));
        assertNull(g.enter(p, "soul_echo", 1), "min gap between top-level triggers");
        ActivationGuard.Token later = g.enter(p, "soul_echo", 2);
        assertNotNull(later);
        later.close();
        later.close(); // idempotent
        assertEquals(0, g.depth(p));
    }

    @Test
    void qualityScaling() {
        assertEquals(10, Quality.FULL.scale(10));
        assertEquals(5, Quality.REDUCED.scale(10));
        assertEquals(1, Quality.MINIMAL.scale(1));
        assertEquals(Quality.REDUCED, Quality.parse("reduced", Quality.FULL));
        assertEquals(Quality.FULL, Quality.parse("nope", Quality.FULL));
    }
}
