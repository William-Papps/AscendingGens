package com.ascendinggens.tribulation;

import com.ascendinggens.realm.Realm;
import com.ascendinggens.realm.RealmConfig;
import com.ascendinggens.realm.RealmLadder;
import com.ascendinggens.tribulation.sequence.Sequence;
import com.ascendinggens.tribulation.sequence.Sequences;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Every realm's ceremony can be composed, keeps its promises, and has a character of its own. */
class SequencesTest {

    private static RealmLadder ladder() {
        return RealmConfig.parse(YamlConfiguration.loadConfiguration(new InputStreamReader(
                SequencesTest.class.getResourceAsStream("/realms.yml"), StandardCharsets.UTF_8)));
    }

    @Test
    void everyRealmHasAPlayableCeremony() {
        Set<String> glyphs = new HashSet<>();
        int waves = 1;
        for (Realm r : ladder().realms().stream().skip(1).toList()) {
            assertTrue(glyphs.add(Sequences.glyph(r.key())), r.key() + " shares its character with another realm");
            check(r, Sequences.of(r.key(), null), waves++);
            check(r, Sequences.flourish(), waves);
        }
    }

    private static void check(Realm r, Sequence seq, int waves) {
        Score s = seq.compose(Scene.bare(r, Sequences.glyph(r.key()), waves));
        assertEquals(s.length(), s.build().totalTicks());
        assertTrue(s.revealTick() >= s.strikeTick(), r.key() + ": the name comes before the strike");
        assertTrue(s.length() <= 360, r.key() + ": " + s.length() + " ticks is too long for somebody who wants to mine");
        int[] night = seq.night();
        if (night != null) assertTrue(night[0] >= 0 && night[0] + 56 < Math.min(night[1], s.length() - 46), r.key() + ": no time for dusk");
    }

    @Test
    void theFirstThreeAreWrittenForTheirRealmAndConfigCanReplaceThem() {
        assertTrue(Sequences.authored("qi_awakening") && Sequences.authored("foundation_establishment") && Sequences.authored("core_formation"));
        assertNotSame(Sequences.of("qi_awakening", null), Sequences.of("core_formation", null));
        assertSame(Sequences.of("core_formation", null), Sequences.of("nascent_soul", "golden_pill"));
        assertSame(Sequences.of("nascent_soul", null), Sequences.of("nascent_soul", "no_such_sequence"));
    }
}
