package com.ascendinggens.brand;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class LegacyDataFolderTest {

    private static final Logger LOG = Logger.getLogger("test");

    @Test
    void movesTheOldFolderWhenTheNewOneIsMissing(@TempDir Path plugins) throws Exception {
        Path legacy = Files.createDirectories(plugins.resolve("AbyssalGens/players"));
        Files.writeString(legacy.resolve("a.yml"), "money: 5");
        File data = plugins.resolve("AscendingGens").toFile();

        assertTrue(LegacyDataFolder.migrate(data, LOG));
        assertEquals("money: 5", Files.readString(plugins.resolve("AscendingGens/players/a.yml")));
        assertFalse(Files.exists(plugins.resolve("AbyssalGens")));
    }

    @Test
    void neverTouchesAnExistingNewFolder(@TempDir Path plugins) throws Exception {
        Files.createDirectories(plugins.resolve("AbyssalGens"));
        Files.writeString(Files.createDirectories(plugins.resolve("AscendingGens")).resolve("config.yml"), "new");

        assertFalse(LegacyDataFolder.migrate(plugins.resolve("AscendingGens").toFile(), LOG));
        assertEquals("new", Files.readString(plugins.resolve("AscendingGens/config.yml")));
        assertTrue(Files.exists(plugins.resolve("AbyssalGens")));
    }

    @Test
    void doesNothingOnAFreshServer(@TempDir Path plugins) {
        assertFalse(LegacyDataFolder.migrate(plugins.resolve("AscendingGens").toFile(), LOG));
    }
}
