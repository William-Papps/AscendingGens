package com.ascendinggens.technique;

import com.ascendinggens.technique.bukkit.fx.TechniqueFx;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/** Every technique in techniques.yml has its own choreography in code, and no choreography is left without one. */
class TechniqueFxCoverageTest {

    private static Set<String> techniqueIds() throws Exception {
        try (var in = TechniqueFxCoverageTest.class.getResourceAsStream("/techniques.yml")) {
            assertNotNull(in, "techniques.yml is on the classpath");
            YamlConfiguration y = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            ConfigurationSection s = y.getConfigurationSection("techniques");
            assertNotNull(s, "techniques: section");
            return new TreeSet<>(s.getKeys(false));
        }
    }

    @Test
    void everyTechniqueHasAChoreography() throws Exception {
        Set<String> missing = techniqueIds();
        missing.removeAll(TechniqueFx.ids());
        assertTrue(missing.isEmpty(), "techniques without a code choreography (TechniqueFx.MAKERS): " + missing);
    }

    @Test
    void noChoreographyWithoutATechnique() throws Exception {
        Set<String> extra = new TreeSet<>(TechniqueFx.ids());
        extra.removeAll(techniqueIds());
        assertTrue(extra.isEmpty(), "choreographies registered for unknown techniques: " + extra);
    }
}
