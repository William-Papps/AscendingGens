package com.ascendinggens.realm;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RealmLadderTest {

    static RealmLadder shipped() {
        return RealmConfig.parse(YamlConfiguration.loadConfiguration(new File("src/main/resources/realms.yml")));
    }

    static RealmLadder small() {
        return new RealmLadder(List.of(
                new Realm("a", "A", null, null, 0, List.of("Early", "Late"), ""),
                new Realm("b", "B", null, null, 100, List.of("Early", "Middle", "Late", "Peak"), ""),
                new Realm("c", "C", null, null, 10_000, List.of(), "")), 2.0);
    }

    @Test
    void shippedConfigLoadsNineRealms() {
        RealmLadder l = shipped();
        assertEquals(9, l.size());
        assertEquals("mortal", l.realm(0).key());
        assertEquals("divinity", l.realm(8).key());
        assertTrue(l.realm(8).endless());
    }

    @Test
    void prestigeZeroIsMortalEarly() {
        RealmLadder.Position p = shipped().at(0);
        assertEquals("mortal", p.realm().key());
        assertEquals("Early", p.stageName());
        assertEquals(0, p.stageIndex());
        assertFalse(p.atTop());
    }

    @Test
    void realmStartsExactlyAtItsPrestige() {
        RealmLadder l = shipped();
        for (int i = 0; i < l.size(); i++) {
            Realm r = l.realm(i);
            assertEquals(i, l.at(r.prestige()).realmIndex(), r.key());
            if (r.prestige() > 0) assertEquals(i - 1, l.at(r.prestige() - 1).realmIndex(), r.key() + " - 1");
        }
    }

    @Test
    void stagesAreStrictlyIncreasingAndInsideTheRealm() {
        RealmLadder l = shipped();
        for (int i = 0; i < l.size() - 1; i++) {
            long[] s = l.stageStarts(i);
            assertEquals(l.realm(i).prestige(), s[0]);
            for (int k = 1; k < s.length; k++) assertTrue(s[k] > s[k - 1], l.realm(i).key() + " stage " + k);
            assertTrue(s[s.length - 1] < l.realm(i + 1).prestige(), l.realm(i).key() + " last stage below next realm");
        }
    }

    @Test
    void geometricStagesInATinyRealmStillFit() {
        RealmLadder l = small();
        long[] s = l.stageStarts(0);                  // realm a: 0 .. 100, 2 stages
        assertArrayEquals(new long[]{0, 10}, s);
        long[] b = l.stageStarts(1);                  // realm b: 100 .. 10,000, 4 stages: x10^0.5 each
        assertArrayEquals(new long[]{100, 316, 1000, 3162}, b);
    }

    @Test
    void progressRunsFromZeroToOneWithinAStage() {
        RealmLadder l = small();
        assertEquals(0.0, l.at(100).progress(), 1e-9);
        double mid = l.at(178).progress();            // geometric middle of 100 .. 316
        assertTrue(mid > 0.45 && mid < 0.55, "mid " + mid);
        assertTrue(l.at(315).progress() < 1);
    }

    @Test
    void endlessRealmCountsRanks() {
        RealmLadder l = small();
        assertEquals("Rank I", l.at(10_000).stageName());
        assertEquals("Rank II", l.at(20_000).stageName());
        assertEquals("Rank III", l.at(40_000).stageName());
        assertEquals(80_000, l.at(40_000).nextStageAt());
        assertFalse(l.at(Long.MAX_VALUE / 4).atTop());
    }

    @Test
    void changesAreDetected() {
        RealmLadder l = small();
        assertEquals(RealmLadder.Change.NONE, l.change(0, 5));
        assertEquals(RealmLadder.Change.STAGE, l.change(5, 10));
        assertEquals(RealmLadder.Change.REALM, l.change(99, 100));
        assertEquals(RealmLadder.Change.NONE, l.change(500, 200));  // admin took prestige: no ceremony
        assertEquals(List.of("b", "c"), l.realmsEntered(0, 50_000).stream().map(Realm::key).toList());
    }

    @Test
    void badConfigsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RealmLadder(List.of(
                new Realm("a", "A", null, null, 5, List.of("x"), "")), 2));
        assertThrows(IllegalArgumentException.class, () -> new RealmLadder(List.of(
                new Realm("a", "A", null, null, 0, List.of(), ""),
                new Realm("b", "B", null, null, 10, List.of("x"), "")), 2));
        assertThrows(IllegalArgumentException.class, () -> new RealmLadder(List.of(
                new Realm("a", "A", null, null, 0, List.of("1", "2", "3"), ""),
                new Realm("b", "B", null, null, 2, List.of("x"), "")), 2));
    }

    @Test
    void romanNumerals() {
        assertEquals("IV", RealmLadder.roman(4));
        assertEquals("XIV", RealmLadder.roman(14));
        assertEquals("MMXXVI", RealmLadder.roman(2026));
    }
}
