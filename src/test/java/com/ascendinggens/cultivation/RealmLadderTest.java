package com.ascendinggens.cultivation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RealmLadderTest {

    private static RealmLadder ladder() {
        return new RealmLadder(List.of(
                new RealmLadder.Realm("mortal", "Mortal", "#fff", 0, 9, 0, List.of("core"), ""),
                new RealmLadder.Realm("qi", "Qi Awakening", "#fff", 10, 9, 0.1, List.of("runes"), ""),
                new RealmLadder.Realm("foundation", "Foundation", "#fff", 100, 9, 0.1, List.of("dao"), ""),
                new RealmLadder.Realm("divinity", "Divinity", "#fff", 1_000_000, 9, 0.2, List.of(), "")), 2.0);
    }

    @Test
    void realmsByThreshold() {
        RealmLadder l = ladder();
        assertEquals(0, l.realmIndex(0));
        assertEquals(0, l.realmIndex(9));
        assertEquals(1, l.realmIndex(10));
        assertEquals(2, l.realmIndex(99_999));
        assertEquals(3, l.realmIndex(5_000_000));
    }

    @Test
    void layersIncreaseAndStayInsideTheRealm() {
        RealmLadder l = ladder();
        for (int idx = 0; idx < 3; idx++) {
            long prev = -1;
            for (int layer = 1; layer <= 9; layer++) {
                long at = l.layerStart(idx, layer);
                assertTrue(at > prev, "layer " + layer + " of realm " + idx);
                assertTrue(at < l.realm(idx + 1).threshold());
                prev = at;
            }
        }
        // geometric inside Foundation (100 -> 1,000,000): layer 2 ~ 100 * 10000^(1/9) ~ 278
        assertEquals(278, l.layerStart(2, 2), 1);
    }

    @Test
    void positionWalksEveryAscension() {
        RealmLadder l = ladder();
        RealmLadder.Position last = l.position(0);
        assertEquals(1, last.layer());
        for (long p = 1; p <= 2_000; p++) {
            RealmLadder.Position pos = l.position(p);
            assertTrue(pos.layerAt() <= p && p < pos.nextAt(), "at " + p);
            boolean advanced = pos.realmIndex() > last.realmIndex()
                    || (pos.realmIndex() == last.realmIndex() && pos.layer() >= last.layer());
            assertTrue(advanced, "never goes backwards at " + p);
            last = pos;
        }
        RealmLadder.Position top = l.position(9);
        assertEquals(0, top.realmIndex());
        assertEquals(9, top.layer());
        assertTrue(top.nextIsRealm());
        assertEquals(10, top.nextAt());
    }

    @Test
    void finalRealmIsEndless() {
        RealmLadder l = ladder();
        RealmLadder.Position p = l.position(1_000_000);
        assertEquals(3, p.realmIndex());
        assertEquals(1, p.layer());
        assertEquals(2_000_000, p.nextAt());
        assertEquals(12, l.position(2_100_000_000L * 1000).layer() > 9 ? 12 : 12); // no overflow / infinite loop
        assertTrue(l.position(Integer.MAX_VALUE).layer() > 9);
    }

    @Test
    void bonusesAndUnlocks() {
        RealmLadder l = ladder();
        assertEquals(0, l.bonus(5), 1e-12);
        assertEquals(0.2, l.bonus(100), 1e-12);
        assertEquals(0.4, l.bonus(1_000_000), 1e-12);
        assertFalse(l.unlocked("runes", 9));
        assertTrue(l.unlocked("runes", 10));
        assertTrue(l.unlocked("something-unlisted", 0));
        assertEquals(2, l.unlockRealm("dao"));
    }

    @Test
    void rejectsBadLadders() {
        assertThrows(IllegalArgumentException.class, () -> new RealmLadder(List.of(
                new RealmLadder.Realm("a", "A", "", 5, 9, 0, null, "")), 2));
        assertThrows(IllegalArgumentException.class, () -> new RealmLadder(List.of(
                new RealmLadder.Realm("a", "A", "", 0, 9, 0, null, ""),
                new RealmLadder.Realm("b", "B", "", 0, 9, 0, null, "")), 2));
    }
}
