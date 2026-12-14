package com.ascendinggens.brand;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Player-visible text must not be double-encoded: UTF-8 symbols read once as Windows-1252 turn "✔" into "âœ”" and
 * "❖" into "â–". The inherited armour menus shipped like that; this keeps it from coming back.
 */
class TextEncodingTest {

    /** The lead byte of a 3- or 4-byte UTF-8 symbol (E2 / F0) seen as cp1252, followed by a continuation byte. */
    private static final Pattern MOJIBAKE = Pattern.compile("(?:â[\u0080-¿ŒœŠšŸŽž"
            + "ƒˆ˜–—‘-„†-•…‰‹›€™]"
            + "|ðŸ|Â[ -¿])");

    @Test
    void sourcesAndConfigsHaveNoDoubleEncodedText() throws IOException {
        List<String> bad = new ArrayList<>();
        for (String root : List.of("src/main/java", "src/main/resources")) {
            try (Stream<Path> files = Files.walk(Path.of(root))) {
                for (Path f : files.filter(p -> p.toString().endsWith(".java") || p.toString().endsWith(".yml")).toList()) {
                    List<String> lines = Files.readAllLines(f, StandardCharsets.UTF_8);
                    for (int i = 0; i < lines.size(); i++) {
                        if (MOJIBAKE.matcher(lines.get(i)).find()) bad.add(f + ":" + (i + 1) + ": " + lines.get(i).strip());
                    }
                }
            }
        }
        assertTrue(bad.isEmpty(), "double-encoded text:\n" + String.join("\n", bad));
    }
}
