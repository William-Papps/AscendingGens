package com.abyssalgens.scoreboard;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class BoardColumnsTest {

    /** Pixels before the label (marked with '#'). */
    private static int labelX(String line) {
        return BoardSkin.width(MiniMessage.miniMessage().deserialize(line.substring(0, line.indexOf('#'))), false);
    }

    @Test
    void defaultCurrencyNamesStartAtTheSameX() {
        List<String> in = new ArrayList<>();
        for (String icon : List.of("◆", "⛃", "◉", "❖", "✦")) in.add("<#3DDC84>" + icon + "<col><gray>#Name: 9");
        List<String> out = BoardManager.alignColumns(in);
        for (int i = 1; i < out.size(); i++) assertEquals(labelX(out.get(0)), labelX(out.get(i)), out.get(i));
    }

    @Test
    void noMarkerLeavesTheLinesAlone() {
        List<String> in = List.of("a", "b");
        assertSame(in, BoardManager.alignColumns(in));
    }

    @Test
    void unmarkedLinesAreUntouched() {
        List<String> out = BoardManager.alignColumns(List.of("<gray>Qi<col>#", "<gray>Celestial Jade<col>#", "no marker"));
        assertEquals("no marker", out.get(2));
    }
}
