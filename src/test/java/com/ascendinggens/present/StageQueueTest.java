package com.ascendinggens.present;

import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StageQueueTest {

    private static Moment m(String key, Priority p) {
        return new Moment(key, p, Component.text(key), Component.empty(), 100, 800, 100, null, 5000);
    }

    private final StageQueue q = new StageQueue();

    @Test
    void oneAtATimeInOrder() {
        q.offer(m("a", Priority.CHAPTER), 0);
        q.offer(m("b", Priority.CHAPTER), 0);
        assertEquals("a", q.poll(0).key());
        assertNull(q.poll(500), "b waits for a to finish");
        assertEquals("b", q.poll(1000).key());
        assertNull(q.poll(2500));
        assertTrue(q.idle(2500));
    }

    @Test
    void higherCutsInLowerWaits() {
        q.offer(m("line", Priority.STORY), 0);
        assertEquals("line", q.poll(0).key());
        q.offer(m("boss", Priority.TRIAL), 100);
        q.offer(m("chapter", Priority.CHAPTER), 100);
        assertEquals("boss", q.poll(100).key());
        assertNull(q.poll(600));
        assertEquals("chapter", q.poll(1100).key());
    }

    @Test
    void holdKeepsLowerMomentsAndTheirTimeDoesNotExpire() {
        assertTrue(q.hold("tribulation", Priority.TRIBULATION, 0, 60_000));
        q.offer(m("chapter", Priority.CHAPTER), 0);
        q.offer(m("bolt", Priority.TRIBULATION), 0);
        assertEquals("bolt", q.poll(0).key(), "the cinematic's own titles pass");
        for (long t = 100; t <= 20_000; t += 100) assertNull(q.poll(t));
        assertFalse(q.hold("boss", Priority.TRIAL, 20_000, 1000), "a lower cinematic can't take the stage");
        q.release("tribulation");
        assertEquals("chapter", q.poll(20_100).key());
    }

    @Test
    void forgottenHoldEnds() {
        q.hold("x", Priority.TRIAL, 0, 1000);
        q.offer(m("chapter", Priority.CHAPTER), 0);
        assertNull(q.poll(500));
        assertEquals("chapter", q.poll(1000).key());
    }

    @Test
    void staleAndDuplicateMomentsAreDropped() {
        q.offer(m("long", Priority.TRIAL).times(0, 6000, 0), 0);
        q.poll(0);
        q.offer(m("tip", Priority.NOTE), 0);
        q.offer(m("tip", Priority.NOTE), 2000);
        assertEquals("tip", q.poll(6000).key(), "the newer tip is only 4 s old");
        assertNull(q.poll(7000), "and there was only one");
        q.offer(m("long2", Priority.TRIAL).times(0, 6000, 0), 8000);
        q.poll(8000);
        q.offer(m("old", Priority.NOTE), 8000);
        assertNull(q.poll(14_000), "waited longer than it is worth");
    }

    @Test
    void aFloodKeepsTheImportantOnes() {
        q.offer(m("realm", Priority.BREAKTHROUGH), 0);
        for (int i = 0; i < 20; i++) q.offer(m("n" + i, Priority.NOTE), 0);
        assertEquals("realm", q.poll(0).key());
    }
}
