package com.ascendinggens.brand;

import com.abyssalgens.util.Text;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** ui-palette.yml: the visual session can recolour all text by editing one file. */
class PaletteTest {

    @AfterEach
    void reset() { Text.palette(Map.of()); }

    @Test
    void identityPaletteChangesNothing() {
        Text.palette(Map.of("#5EE6B0", "#5ee6b0"));
        String s = "<#5EE6B0>Hi <gradient:#5EE6B0:#FFD54F>x</gradient>";
        assertSame(s, Text.recolour(s));
    }

    @Test
    void remapsTagsAndGradientsCaseInsensitively() {
        Text.palette(Map.of("#5EE6B0", "#112233", "#ffd54f", "#445566"));
        assertEquals("<#112233>Hi <gradient:#112233:#445566>x</gradient> <#ABCDEF>",
                Text.recolour("<#5ee6b0>Hi <gradient:#5EE6B0:#FFD54F>x</gradient> <#ABCDEF>"));
    }

    @Test
    void paletteFileListsEveryTextColourInTheCode() throws Exception {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(new File("src/main/resources/ui-palette.yml"));
        var listed = y.getConfigurationSection("colors").getKeys(false);
        Pattern hex = Pattern.compile("#[0-9A-Fa-f]{6}\\b");
        java.util.Set<String> missing = new java.util.TreeSet<>();
        try (var files = java.nio.file.Files.walk(new File("src/main/java").toPath())) {
            for (var f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher m = hex.matcher(java.nio.file.Files.readString(f));
                while (m.find()) if (!listed.contains(m.group().toUpperCase())) missing.add(m.group().toUpperCase() + " (" + f.getFileName() + ")");
            }
        }
        assertTrue(missing.isEmpty(), "colours missing from ui-palette.yml (regenerate it): " + missing);
    }
}
