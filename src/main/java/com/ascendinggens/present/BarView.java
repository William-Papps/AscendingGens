package com.ascendinggens.present;

import net.kyori.adventure.text.Component;

/** What a {@link BarChannel} shows. Systems describe the content, {@link Presentation} draws it (with or without the pack). */
public sealed interface BarView {

    /**
     * The current goal: icon, a few words, a bar.
     *
     * @param icon asset id of the chapter icon ("chapter.mine"), the same one the Chronicle shows
     * @param text at most about 22 characters: "Mine blocks"
     * @param goal 0 or 1 for goals without a count ("Upgrade a generator"): no numbers are drawn
     */
    record Objective(String icon, String text, double done, double goal) implements BarView {
        public boolean complete() { return done >= Math.max(1, goal); }
        public double fraction() { return Math.max(0, Math.min(1, done / Math.max(1, goal))); }
    }

    /**
     * An arc boss.
     *
     * @param crest  asset id of the boss portrait ("boss.stone_husk")
     * @param color  "#RRGGBB" of the boss, used for its name
     * @param health what is left, {@code max} the full amount (hits)
     * @param phase  1-based; {@code phases} 1 = no phase marks
     */
    record Trial(String crest, String name, String color, double health, double max, int phase, int phases) implements BarView {
        public double fraction() { return Math.max(0, Math.min(1, health / Math.max(1, max))); }
    }

    /** Your own text over a plain bar, for a cinematic that draws itself. */
    record Plain(Component text, float progress) implements BarView {}
}
