package com.ascendinggens.profile;

import org.bukkit.configuration.ConfigurationSection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ProfileStoreTest {

    static final class Counter { long n; }

    static final ProfileComponent<Counter> COUNTER = new ProfileComponent<>() {
        @Override public String key() { return "counter"; }
        @Override public Counter fresh() { return new Counter(); }
        @Override public Counter read(ConfigurationSection in) {
            Counter c = new Counter();
            if (in != null) c.n = in.getLong("n");
            return c;
        }
        @Override public void write(Counter s, ConfigurationSection out) { out.set("n", s.n); }
    };

    static ProfileStore store(Path dir) {
        ProfileStore s = new ProfileStore(dir.toFile(), Logger.getLogger("test"));
        s.register(COUNTER);
        return s;
    }

    @Test
    void roundTrip(@TempDir Path dir) {
        UUID id = UUID.randomUUID();
        ProfileStore a = store(dir);
        a.edit(id, COUNTER, c -> c.n = 42);
        assertEquals(1, a.saveDirty());
        assertEquals(0, a.saveDirty(), "nothing dirty after a save");
        assertEquals(42, store(dir).state(id, COUNTER).n);
    }

    @Test
    void freshPlayerGetsFreshState(@TempDir Path dir) {
        assertEquals(0, store(dir).state(UUID.randomUUID(), COUNTER).n);
    }

    @Test
    void corruptFileFallsBackToBackupAndIsKeptAside(@TempDir Path dir) throws Exception {
        UUID id = UUID.randomUUID();
        ProfileStore a = store(dir);
        a.edit(id, COUNTER, c -> c.n = 1);
        a.save(id);
        a.edit(id, COUNTER, c -> c.n = 2);
        a.save(id);                                   // .bak now holds n = 1
        Files.writeString(dir.resolve(id + ".yml"), "counter: [this is: : not yaml");
        assertEquals(1, store(dir).state(id, COUNTER).n);
        try (var files = Files.list(dir)) {
            assertTrue(files.anyMatch(p -> p.getFileName().toString().contains(".corrupt-")));
        }
    }

    @Test
    void unloadSavesAndForgets(@TempDir Path dir) {
        UUID id = UUID.randomUUID();
        ProfileStore a = store(dir);
        a.edit(id, COUNTER, c -> c.n = 7);
        a.unload(id);
        assertFalse(a.isLoaded(id));
        assertEquals(7, a.state(id, COUNTER).n);
    }
}
