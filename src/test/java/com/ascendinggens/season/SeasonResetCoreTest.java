package com.ascendinggens.season;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SeasonResetCoreTest {

    @TempDir File tmp;

    @Test
    void shippedPolicyKeepsPurchasesAndListsEverySystem() {
        List<String> warnings = new ArrayList<>();
        SeasonPolicy p = SeasonPolicy.load(YamlConfiguration.loadConfiguration(new File("src/main/resources/season-reset.yml")), warnings::add);
        assertTrue(warnings.isEmpty(), "season-reset.yml warnings: " + warnings);
        for (String s : SeasonPolicy.PERMANENT) assertFalse(p.resets(s), s + " must be kept");
        assertTrue(p.resets("milestones") && p.resets("collection-log"), "the season Jade allowance must be earnable again");
        assertFalse(p.resets("technique-mastery"));
        assertTrue(p.profileKeys().contains("runes") && !p.profileKeys().contains("technique_mastery"));
    }

    @Test
    void purchasedEntitlementsCantBeReset() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("systems.celestial-jade.action", "reset");
        y.set("systems.prestige.action", "reset");
        List<String> warnings = new ArrayList<>();
        SeasonPolicy p = SeasonPolicy.load(y, warnings::add);
        assertFalse(p.resets("celestial-jade"));
        assertTrue(p.resets("prestige"));
        assertFalse(p.resets("runes"), "a system missing from the file is kept");
        assertTrue(warnings.stream().anyMatch(w -> w.contains("celestial-jade")));
    }

    @Test
    void codesAreSingleSeasonAndTheResetCantRunTwice() throws Exception {
        SeasonState st = new SeasonState(new File(tmp, "season-state.yml"));
        st.load();
        assertEquals(1, st.current());
        assertNotNull(st.check(null, "X", 0), "no plan, no reset");
        SeasonState.Token t = SeasonState.token(2, 1000, 60_000);
        assertNotNull(st.check(t, "WRONG1", 1000));
        assertNotNull(st.check(t, t.code(), 1000 + 60_001), "expired");
        assertNull(st.check(t, t.code().toLowerCase(), 2000));

        st.begin(2, 2000, "season-1-to-2.zip");
        assertThrows(IllegalStateException.class, () -> st.begin(2, 2001, "again"));
        assertNotNull(st.check(t, t.code(), 2000), "in progress");
        st.inProgress().done.add("abc");
        st.save();

        SeasonState reloaded = new SeasonState(new File(tmp, "season-state.yml"));
        reloaded.load();
        assertEquals(2, reloaded.inProgress().target, "a crash keeps the journal");
        assertTrue(reloaded.inProgress().done.contains("abc"));
        reloaded.finish(3000, 5, "console");
        reloaded.save();
        assertEquals(2, reloaded.current());
        assertNotNull(reloaded.check(t, t.code(), 2500), "the same code can't start a second reset");
        assertThrows(IllegalStateException.class, () -> reloaded.begin(2, 4000, "x"), "season 2 already started");
        assertEquals(1, reloaded.history().size());
    }

    @Test
    void backupRoundTripMovesReplacedFilesAside() throws Exception {
        File data = new File(tmp, "plugin"), worlds = new File(tmp, "server");
        Files.createDirectories(new File(data, "players").toPath());
        Files.createDirectories(new File(worlds, "island_x/region").toPath());
        Files.writeString(new File(data, "players/a.yml").toPath(), "prestige: 500");
        Files.writeString(new File(data, "store.yml").toPath(), "v: 1");
        Files.writeString(new File(worlds, "island_x/region/r.0.0.mca").toPath(), "region");
        Files.createDirectories(new File(data, "backups").toPath());
        File zip = new File(data, "backups/season-1-to-2.zip");
        int n = SeasonBackup.zip(List.of(new SeasonBackup.Source("plugin", data), new SeasonBackup.Source("worlds/island_x", new File(worlds, "island_x"))),
                zip, p -> p.toString().contains("backups"));
        assertEquals(3, n);
        assertEquals(Map.of("plugin", 2, "worlds", 1), SeasonBackup.contents(zip));

        // the "reset": data changes, the Domain is deleted
        Files.writeString(new File(data, "players/a.yml").toPath(), "prestige: 0");
        Files.delete(new File(worlds, "island_x/region/r.0.0.mca").toPath());

        File aside = new File(data, "backups/pre-restore");
        int written = SeasonBackup.restore(zip, Map.of("plugin", data, "worlds", worlds), aside);
        assertEquals(3, written);
        assertEquals("prestige: 500", Files.readString(new File(data, "players/a.yml").toPath()));
        assertEquals("region", Files.readString(new File(worlds, "island_x/region/r.0.0.mca").toPath()));
        assertEquals("prestige: 0", Files.readString(new File(aside, "plugin/players/a.yml").toPath()), "the replaced state is kept aside");
        assertTrue(new File(data, "backups/season-1-to-2.zip").exists(), "backups are never part of a restore");
    }

    /** The real server passes its world container as a relative path ("."): the restore must still accept it. */
    @Test
    void relativeTargetsWork() throws Exception {
        File src = new File(tmp, "src/island_y");
        Files.createDirectories(src.toPath());
        Files.writeString(new File(src, "level.dat").toPath(), "lvl");
        File zip = new File(tmp, "b.zip");
        SeasonBackup.zip(List.of(new SeasonBackup.Source("worlds/island_y", src)), zip, p -> false);
        File target = new File(tmp, "server");
        Files.createDirectories(target.toPath());
        File relative = new File(new File("").getAbsoluteFile().toPath().relativize(target.toPath()).toString());
        assertEquals(1, SeasonBackup.restore(zip, Map.of("worlds", relative), new File(tmp, "aside")));
        assertEquals("lvl", Files.readString(new File(target, "island_y/level.dat").toPath()));
    }

    /** A bad entry is found before anything is moved: the current data stays exactly where it was. */
    @Test
    void unsafeEntryChangesNothing() throws Exception {
        File zip = new File(tmp, "evil.zip");
        try (var out = new java.util.zip.ZipOutputStream(Files.newOutputStream(zip.toPath()))) {
            out.putNextEntry(new java.util.zip.ZipEntry("plugin/players/a.yml"));
            out.write("restored".getBytes());
            out.closeEntry();
            out.putNextEntry(new java.util.zip.ZipEntry("plugin/../../escape.txt"));
            out.write("x".getBytes());
            out.closeEntry();
        }
        File data = new File(tmp, "data");
        Files.createDirectories(new File(data, "players").toPath());
        Files.writeString(new File(data, "players/a.yml").toPath(), "current");
        assertThrows(java.io.IOException.class, () -> SeasonBackup.restore(zip, Map.of("plugin", data), new File(tmp, "aside2")));
        assertEquals("current", Files.readString(new File(data, "players/a.yml").toPath()));
        assertFalse(new File(tmp, "escape.txt").exists());
    }
}
