package com.ascendinggens.tribulation;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxRuntime;
import com.ascendinggens.fx.Quality;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ScoreTest {

    private static void run(Choreography c, Quality q) {
        FxRuntime runtime = new FxRuntime(Logger.getAnonymousLogger(), 4, 4, Long.MAX_VALUE / 8);
        runtime.play(c, null, q);
        for (int i = 0; i < 1000 && runtime.activeCount() > 0; i++) runtime.tick();
    }

    @Test
    void cuesRunAtTheirAbsoluteTickEvenAcrossActs() {
        List<Integer> ticks = new ArrayList<>(), once = new ArrayList<>();
        Score s = new Score("t", 10, 17, 25, 40);
        s.every(3, 30, 4, Quality.MINIMAL, (ctx, t) -> ticks.add(3 + t));
        for (int t : new int[]{0, 9, 10, 16, 17, 24, 25, 39}) s.at(t, (ctx, u) -> once.add(t));
        run(s.build(), Quality.FULL);
        assertEquals(List.of(3, 7, 11, 15, 19, 23, 27), ticks);
        assertEquals(List.of(0, 9, 10, 16, 17, 24, 25, 39), once);
        assertEquals(40, s.build().totalTicks());
    }

    @Test
    void qualityLeavesOutTheDetailCues() {
        List<String> ran = new ArrayList<>();
        Score s = new Score("t", 2, 3, 4, 6).at(1, Quality.FULL, (c, t) -> ran.add("detail")).at(1, (c, t) -> ran.add("base"));
        run(s.build(), Quality.MINIMAL);
        assertEquals(List.of("base"), ran);
    }

    @Test
    void nonsenseIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Score("t", 10, 10, 20, 30));
        Score s = new Score("t", 10, 12, 20, 30);
        assertThrows(IllegalArgumentException.class, () -> s.at(30, (c, t) -> { }));
        assertThrows(IllegalArgumentException.class, () -> s.reveal(30));
    }
}
