package com.ascendinggens.fx;

import com.ascendinggens.fx.bukkit.FxPrefs;
import com.ascendinggens.profile.ProfileStore;
import com.ascendinggens.season.SeasonPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/** A player's animation settings are stored in their profile and survive a restart. */
class FxPrefsTest {

    private static ProfileStore store(Path dir) {
        ProfileStore s = new ProfileStore(dir.toFile(), Logger.getLogger("test"));
        s.register(FxPrefs.COMPONENT);
        return s;
    }

    @Test
    void defaultsAreTheServerDefault(@TempDir Path dir) {
        FxPrefs p = store(dir).state(UUID.randomUUID(), FxPrefs.COMPONENT);
        assertNull(p.own);
        assertNull(p.others);
        assertFalse(p.ownOff);
        assertFalse(p.othersOff);
        assertFalse(p.reduceFlash);
        assertEquals(1f, p.volume);
    }

    @Test
    void settingsSurviveARestart(@TempDir Path dir) {
        UUID id = UUID.randomUUID();
        ProfileStore a = store(dir);
        a.edit(id, FxPrefs.COMPONENT, p -> {
            p.own = Quality.FULL;
            p.others = Quality.MINIMAL;
            p.othersOff = true;
            p.reduceFlash = true;
            p.volume = 0.4f;
        });
        a.saveAll();

        FxPrefs p = store(dir).state(id, FxPrefs.COMPONENT);
        assertEquals(Quality.FULL, p.own);
        assertEquals(Quality.MINIMAL, p.others);
        assertFalse(p.ownOff);
        assertTrue(p.othersOff);
        assertTrue(p.reduceFlash);
        assertEquals(0.4f, p.volume, 1e-4);
    }

    @Test
    void ownAndOthersAreIndependent(@TempDir Path dir) {
        UUID id = UUID.randomUUID();
        ProfileStore a = store(dir);
        a.edit(id, FxPrefs.COMPONENT, p -> p.ownOff = true);
        a.saveAll();
        FxPrefs p = store(dir).state(id, FxPrefs.COMPONENT);
        assertTrue(p.ownOff);
        assertFalse(p.othersOff);
        assertNull(p.others);
    }

    @Test
    void enchantAnimationsSwitchOffOneByOneOrAllAtOnce(@TempDir Path dir) {
        UUID id = UUID.randomUUID();
        ProfileStore a = store(dir);
        assertTrue(a.state(id, FxPrefs.COMPONENT).animates("explosive"));
        a.edit(id, FxPrefs.COMPONENT, p -> p.enchantOff.add("explosive"));
        a.saveAll();

        ProfileStore b = store(dir);
        FxPrefs p = b.state(id, FxPrefs.COMPONENT);
        assertFalse(p.animates("explosive"));
        assertTrue(p.animates("shockwave"));
        b.edit(id, FxPrefs.COMPONENT, s -> s.enchantsOff = true);
        b.saveAll();

        p = store(dir).state(id, FxPrefs.COMPONENT);
        assertFalse(p.animates("shockwave"));
        assertFalse(p.ownOff, "other effects are not switched off");
    }

    @Test
    void playerFacingNamesParse() {
        assertEquals(Quality.FULL, Quality.parse("cinematic", null));
        assertEquals(Quality.REDUCED, Quality.parse("Standard", null));
        assertEquals(Quality.MINIMAL, Quality.parse("minimal", null));
        assertNull(Quality.parse("ultra", null));
        assertEquals("Cinematic", Quality.FULL.label());
    }

    @Test
    void aSeasonResetNeverTouchesTheSettings() {
        for (var keys : SeasonPolicy.PROFILE_KEYS.values()) {
            assertFalse(keys.contains(FxPrefs.COMPONENT.key()), "animation settings are preferences: they are kept across seasons");
        }
    }
}
