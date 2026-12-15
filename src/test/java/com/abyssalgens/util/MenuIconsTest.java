package com.abyssalgens.util;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** The pack's item definitions all lead to a real model and picture, and tooltips carry no decoration. */
class MenuIconsTest {

    private static final Path ASSETS = Path.of("resourcepack/pack/assets");
    private static final Pattern MODEL = Pattern.compile("\"(?:model|base)\"\\s*:\\s*\"((?:abyssal|ascending):[^\"]+)\"");
    private static final Pattern TEXTURE = Pattern.compile("\"((?:abyssal|ascending):item/[^\"]+)\"");

    private static Path file(String ref, String kind, String ext) {
        String[] s = ref.split(":", 2);
        return ASSETS.resolve(s[0]).resolve(kind).resolve(s[1] + ext);
    }

    @Test
    void everyItemHasItsModelAndTexture() throws Exception {
        TreeSet<String> missing = new TreeSet<>();
        for (String ns : List.of("abyssal", "ascending")) {
            try (var items = Files.walk(ASSETS.resolve(ns).resolve("items"))) {
                for (Path p : items.filter(x -> x.toString().endsWith(".json")).toList()) {
                    var m = MODEL.matcher(Files.readString(p));
                    while (m.find()) {
                        Path model = file(m.group(1), "models", ".json");
                        if (!Files.exists(model)) { missing.add(p.getFileName() + " -> " + m.group(1)); continue; }
                        String json = Files.readString(model);
                        int at = json.indexOf("\"textures\"");
                        if (at < 0) continue;
                        var t = TEXTURE.matcher(json.substring(at, json.indexOf('}', at)));
                        while (t.find()) if (!Files.exists(file(t.group(1), "textures", ".png"))) missing.add(m.group(1) + " -> " + t.group(1));
                    }
                }
            }
        }
        assertTrue(missing.isEmpty(), "missing in the pack: " + missing);
    }

    @Test
    void tooltipsDropRulesAndDoubleBlankLines() {
        String rule = "<dark_gray><strikethrough>                    </strikethrough>";
        assertEquals(List.of("a", "", "b"), Items.tidy(List.of(rule, "a", "", rule, "", "b", rule, "")));
        assertEquals(List.of("<red><st>old</st>"), Items.tidy(List.of("<red><st>old</st>")));
        assertTrue(Items.tidy(List.of()).isEmpty());
    }
}
