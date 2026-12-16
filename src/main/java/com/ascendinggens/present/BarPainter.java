package com.ascendinggens.present;

import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;

/** Draws a {@link BarView} as a boss bar. Without the pack: plain text over a vanilla bar. */
final class BarPainter {

    BossBar paint(BossBar bar, BarView view, boolean art) {
        Component name;
        float progress;
        BossBar.Color color = BossBar.Color.WHITE;
        BossBar.Overlay overlay = BossBar.Overlay.PROGRESS;
        switch (view) {
            case BarView.Objective o -> {
                progress = (float) o.fraction();
                color = BossBar.Color.GREEN;
                name = Text.parseFresh("<#F4EBD9>" + Text.MM.escapeTags(o.text()) + (o.complete() ? " <#7DF0C4>✔"
                        : o.goal() > 1 ? "  <#7DF0C4>" + count(o.done()) + "<#8A8676>/" + count(o.goal()) : ""));
            }
            case BarView.Trial t -> {
                progress = (float) t.fraction();
                color = BossBar.Color.RED;
                name = Text.parseFresh("<" + t.color() + "><bold>" + Text.MM.escapeTags(t.name()) + "</bold>"
                        + (t.phases() > 1 ? " <#8A8676>" + "◆".repeat(Math.max(0, t.phase())) + "◇".repeat(Math.max(0, t.phases() - t.phase())) : ""));
            }
            case BarView.Plain p -> {
                progress = Math.max(0, Math.min(1, p.progress()));
                name = p.text();
            }
        }
        if (bar == null) return BossBar.bossBar(name, progress, color, overlay);
        bar.name(name);
        bar.progress(progress);
        bar.color(color);
        return bar;
    }

    static String count(double v) { return v < 100_000 ? Format.full((long) v) : Format.compact(v); }
}
