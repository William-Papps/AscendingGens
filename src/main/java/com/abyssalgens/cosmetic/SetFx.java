package com.abyssalgens.cosmetic;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Particle;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Phase 18J: the moving looks of the sets (and the shine on rank tags). Every letter gets its own colour each frame,
 * so text can shimmer, ripple, pulse, stripe, sparkle or flow like an aurora. One frame = one RankDisplay update
 * (2 ticks, so 10 frames a second).
 */
public final class SetFx {

    private SetFx() {}

    public enum Style { SHINE, SUNBURST, BREEZE, RIPPLE, HEARTBEAT, SHADOW, ICING, STRIPES, FROST, FAIRY_LIGHTS, AURORA }

    /**
     * style = how the letters move; shine = the bright colour that sweeps / sparkles through them; halo = the row of
     * symbols that floats above a set wearer's head tag; spark = the symbol either side of the tag, on chat messages
     * and chat bubbles; particle = an extra particle in the ring round the tag (null = just the coloured dust).
     */
    public record Theme(Style style, String shine, String halo, String spark, Particle particle, int particleEvery) {}

    /** Rank and staff tags without a set: their own colours with a white shine sweeping through. */
    public static final Theme RANK = new Theme(Style.SHINE, "#FFFFFF", null, "✦", null, 0);

    private static final Map<String, Theme> THEMES = Map.ofEntries(
            Map.entry("yellow", new Theme(Style.SUNBURST, "#FFFFFF", "✧ ☀ ✧", "☀", Particle.WAX_ON, 6)),
            Map.entry("green", new Theme(Style.BREEZE, "#F1FFF4", "☘ ✿ ☘", "☘", Particle.HAPPY_VILLAGER, 8)),
            Map.entry("blue", new Theme(Style.RIPPLE, "#E3F6FF", "≈ ✦ ≈", "✦", Particle.GLOW, 8)),
            Map.entry("pink", new Theme(Style.HEARTBEAT, "#FFFFFF", "♥ ❤ ♥", "♥", Particle.HEART, 20)),
            Map.entry("black", new Theme(Style.SHADOW, "#ECECEC", "◆ ✦ ◆", "◆", Particle.SMOKE, 5)),
            Map.entry("gingerbread", new Theme(Style.ICING, "#FFF8E1", "✪ ❀ ✪", "✪", null, 0)),
            Map.entry("candy_cane", new Theme(Style.STRIPES, "#FFFFFF", "❆ ✦ ❆", "❆", null, 0)),
            Map.entry("frostbite", new Theme(Style.FROST, "#FFFFFF", "❅ ❆ ❄ ❆ ❅", "❄", Particle.SNOWFLAKE, 5)),
            Map.entry("holly", new Theme(Style.FAIRY_LIGHTS, "#FFF59D", "☘ ● ☘ ● ☘", "❦", null, 0)),
            Map.entry("northern_lights", new Theme(Style.AURORA, "#FFFFFF", "✦ ✧ ★ ✧ ✦", "✧", Particle.END_ROD, 10)));

    /** The look of a set (rank tags use RANK). */
    public static Theme theme(Cosmetic set) {
        return set == null ? RANK : THEMES.getOrDefault(set.key(), RANK);
    }

    // ------------------------------------------------------------------ 18K: live chat (animated by the pack's shader)

    /**
     * Chat lines can't be changed once sent, so the resource pack's text shader animates them on the player's screen.
     * A letter is marked by its colour: red's low 4 bits = 1010, blue's = 0101, and green's low 4 bits say which
     * style (0 = shine on the letter's own colour, 1-10 = a set, see chatfx.ps1). The rest of the colour is kept, so
     * players without the pack just see the normal still colours.
     */
    private static final Map<String, Integer> CHAT_IDS = Map.of("yellow", 1, "green", 2, "blue", 3, "pink", 4, "black", 5,
            "gingerbread", 6, "candy_cane", 7, "frostbite", 8, "holly", 9, "northern_lights", 10);

    /** The shader style of a set (0 = plain shine, for ranks). */
    public static int chatId(Cosmetic set) {
        return set == null ? 0 : CHAT_IDS.getOrDefault(set.key(), 0);
    }

    /** A colour marked for the shader. */
    public static int live(int c, int id) {
        return ((((c >> 16) & 0xF0) | 0xA) << 16) | ((((c >> 8) & 0xF0) | (id & 15)) << 8) | ((c & 0xF0) | 0x5);
    }

    /** Ordinary colours never carry the mark by accident (or the shader would animate them). */
    private static int safe(int c) {
        return ((c >> 16) & 15) == 0xA && (c & 15) == 0x5 ? c ^ 1 : c;
    }

    /** Like paint, but every letter is marked so the pack's shader keeps it moving in the chat box. */
    public static Component paintLive(Theme theme, List<String> colors, String text, int t, boolean bold, int id) {
        return recolor(paint(theme, colors, text, t, bold), id);
    }

    /** Marks every coloured piece of a component for the shader. */
    public static Component recolor(Component c, int id) {
        Component out = c;
        if (c.color() != null) out = out.color(TextColor.color(live(c.color().value(), id)));
        if (!c.children().isEmpty()) {
            List<Component> kids = new java.util.ArrayList<>(c.children().size());
            for (Component k : c.children()) kids.add(recolor(k, id));
            out = out.children(kids);
        }
        return out;
    }

    // ------------------------------------------------------------------ painting

    private static final Map<List<String>, int[]> PALETTES = new ConcurrentHashMap<>();

    private static int[] palette(List<String> colors) {
        return PALETTES.computeIfAbsent(colors, k -> {
            int[] out = new int[k.size()];
            for (int i = 0; i < out.length; i++) out[i] = rgb(k.get(i));
            return out;
        });
    }

    public static int rgb(String hex) {
        return Integer.parseInt(hex.startsWith("#") ? hex.substring(1) : hex, 16);
    }

    /** `text` with every letter in its own colour for frame t. Spaces keep the colour run going. */
    public static Component paint(Theme theme, List<String> colors, String text, int t, boolean bold) {
        int[] pal = palette(colors);
        int shine = rgb(theme.shine());
        int n = text.codePointCount(0, text.length());
        TextComponent.Builder out = Component.text();
        StringBuilder run = new StringBuilder();
        int runColor = -1;
        int i = 0;
        for (int off = 0; off < text.length(); ) {
            int cp = text.codePointAt(off);
            off += Character.charCount(cp);
            if (cp == ' ' && runColor >= 0) { run.append(' '); i++; continue; }
            int c = color(theme.style(), pal, shine, i, n, t);
            if (c != runColor && !run.isEmpty()) {
                out.append(Component.text(run.toString(), TextColor.color(runColor)));
                run.setLength(0);
            }
            runColor = c;
            run.appendCodePoint(cp);
            i++;
        }
        if (!run.isEmpty()) out.append(Component.text(run.toString(), TextColor.color(Math.max(0, runColor))));
        Component c = out.build();
        return bold ? c.decorate(TextDecoration.BOLD) : c;
    }

    /**
     * 36: a ready-made component (a LuckPerms prefix) animated like the old rank tags: every letter keeps its own
     * colour and bold/italic, with the RANK white shine sweeping through at frame t.
     */
    public static Component shineOwn(Component src, int t) {
        int shine = rgb(RANK.shine());
        return restyle(src, (i, n, own) -> safe(lift(mix(own, shine, 0.75 * band(i, t, n + 16, 2.5)))));
    }

    private interface LetterColor { int at(int i, int n, int own); }

    /** Rebuilds a component letter by letter, giving each letter a new colour and keeping the rest of its style. */
    private static Component restyle(Component src, LetterColor colorFor) {
        List<Integer> cps = new java.util.ArrayList<>();
        List<net.kyori.adventure.text.format.Style> styles = new java.util.ArrayList<>();
        flatten(src, net.kyori.adventure.text.format.Style.empty(), cps, styles);
        int n = cps.size();
        if (n == 0) return src;
        TextComponent.Builder out = Component.text();
        StringBuilder run = new StringBuilder();
        net.kyori.adventure.text.format.Style runStyle = null;
        for (int i = 0; i < n; i++) {
            int cp = cps.get(i);
            net.kyori.adventure.text.format.Style s = styles.get(i);
            int own = s.color() == null ? 0xFFFFFF : s.color().value();
            int c = cp == ' ' ? own : colorFor.at(i, n, own);
            net.kyori.adventure.text.format.Style styled = s.color(TextColor.color(c));
            if (runStyle != null && !styled.equals(runStyle)) {
                out.append(Component.text(run.toString(), runStyle));
                run.setLength(0);
            }
            runStyle = styled;
            run.appendCodePoint(cp);
        }
        if (!run.isEmpty()) out.append(Component.text(run.toString(), runStyle));
        return out.build();
    }

    /** Every letter of a component with the style it ends up with (children inherit what they don't set). */
    private static void flatten(Component c, net.kyori.adventure.text.format.Style parent, List<Integer> cps,
                                List<net.kyori.adventure.text.format.Style> styles) {
        net.kyori.adventure.text.format.Style s = c.style().merge(parent, net.kyori.adventure.text.format.Style.Merge.Strategy.IF_ABSENT_ON_TARGET);
        if (c instanceof TextComponent tc) {
            String text = tc.content();
            for (int off = 0; off < text.length(); ) {
                int cp = text.codePointAt(off);
                off += Character.charCount(cp);
                cps.add(cp);
                styles.add(s);
            }
        }
        for (Component k : c.children()) flatten(k, s, cps, styles);
    }

    /** The same as MiniMessage (for item lore). */
    public static String paintMM(Theme theme, List<String> colors, String text, int t, boolean bold) {
        return com.abyssalgens.util.Text.MM.serialize(paint(theme, colors, text, t, bold));
    }

    /**
     * The row of symbols above the head: the set's colours with a bright twinkle running along it and each symbol
     * gently breathing on its own beat.
     */
    public static Component halo(Theme theme, List<String> colors, int t) {
        if (theme.halo() == null) return Component.empty();
        int[] pal = palette(colors);
        int shine = rgb(theme.shine());
        String[] symbols = theme.halo().split(" ");
        TextComponent.Builder out = Component.text();
        int lead = Math.floorMod(t / 3, symbols.length + 3);              // the twinkle runs along, then rests
        for (int k = 0; k < symbols.length; k++) {
            if (k > 0) out.append(Component.text(" "));
            int base = color(theme.style(), pal, shine, k * 3, symbols.length * 3, t);
            double breathe = 0.5 + 0.5 * Math.sin(t * 0.35 + k * 1.3);
            int c = k == lead ? mix(base, shine, 0.85) : mix(base, 0x000000, 0.35 * (1 - breathe));
            out.append(Component.text(symbols[k], TextColor.color(c)));
        }
        return out.build();
    }

    /** One spark either side of the tag: they twinkle in turn (left bright while right dims, then swap). */
    public static Component spark(Theme theme, List<String> colors, int t, boolean right) {
        int[] pal = palette(colors);
        int shine = rgb(theme.shine());
        double phase = 0.5 + 0.5 * Math.sin(t * 0.45 + (right ? Math.PI : 0));
        int base = pal[Math.floorMod(t / 6 + (right ? 1 : 0), pal.length)];
        int c = phase > 0.85 ? mix(base, shine, 0.8) : mix(lift(base), 0x000000, 0.45 * (1 - phase));
        return Component.text(theme.spark(), TextColor.color(safe(c)));
    }

    /** A spark in the set's first colour, for chat. */
    public static Component chatSpark(Theme theme, List<String> colors, int t) {
        int[] pal = palette(colors);
        return Component.text(theme.spark(), TextColor.color(safe(lift(mix(pal[Math.floorMod(t, pal.length)], rgb(theme.shine()), 0.25)))));
    }

    // ------------------------------------------------------------------ the styles

    private static int color(Style style, int[] pal, int shine, int i, int n, int t) {
        return safe(lift(raw(style, pal, shine, i, n, t)));
    }

    /** Very dark colours are lightened a little so every letter still reads on the dark chat background. */
    private static int lift(int c) {
        double lum = (0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255)) / 255.0;
        return lum >= 0.3 ? c : mix(c, 0xC8C8C8, (0.3 - lum) / 0.3 * 0.6);
    }

    private static int raw(Style style, int[] pal, int shine, int i, int n, int t) {
        double span = Math.max(8, n);
        int base = sample(pal, i / span * 0.9 - t * 0.035);
        switch (style) {
            case SHINE -> {
                return mix(base, shine, 0.75 * band(i, t, n + 16, 2.5));
            }
            case SUNBURST -> {
                // a quick sunbeam sweep and little glints that pop on random letters
                int c = mix(base, shine, 0.8 * band(i, t, n + 10, 2.0));
                return hash(i, t / 3) < 0.07 ? mix(c, shine, 0.7) : c;
            }
            case BREEZE -> {
                // light rolls through the letters like wind through grass
                double w = 0.5 + 0.5 * Math.sin(i * 0.55 - t * 0.35);
                return mix(mix(sample(pal, i / span * 0.6 - t * 0.02), shine, 0.4 * w * w), 0x000000, 0.12 * (1 - w));
            }
            case RIPPLE -> {
                // bright crests and darker troughs move along like water
                double w = Math.sin(i * 0.8 - t * 0.6);
                int c = mix(base, 0x82B1FF, 0.25);                      // keeps the deep blue readable in chat
                return w > 0.55 ? mix(c, shine, 0.65 * (w - 0.55) / 0.45) : c;
            }
            case HEARTBEAT -> {
                // a double beat (ba-dum) that ripples out from the middle of the text
                double delay = Math.abs(i - (n - 1) / 2.0) * 0.45;
                double ph = Math.floorMod(t, 14) - delay;
                if (ph < 0) ph += 14;
                double beat = Math.exp(-ph * ph / 1.2) + 0.7 * Math.exp(-(ph - 3.2) * (ph - 3.2) / 1.2);
                return mix(base, shine, Math.min(0.75, 0.5 * beat));
            }
            case SHADOW -> {
                // dark and smoky, a thin silver glint, and a letter that flickers out now and then
                // (lifted towards grey so the darkest letters still read on the dark chat background)
                int c = mix(mix(base, 0x9A9A9A, 0.4), shine, 0.85 * band(i, t, n + 12, 1.5));
                return hash(i, t / 2) < 0.05 ? mix(c, 0x000000, 0.4) : c;
            }
            case ICING -> {
                // drizzles of white icing slide across the gingerbread, plus a warm glaze shine
                int c = Math.floorMod(i + t / 2, 5) == 0 ? mix(base, shine, 0.85) : base;
                return mix(c, 0xFFE0B2, 0.5 * band(i, t, n + 14, 2.0));
            }
            case STRIPES -> {
                // a barber-pole: red and white stripes march along, with soft edges and a glossy shine
                int q = Math.floorMod(i * 2 - t, 8);
                int a = pal[0], b = pal.length > 1 ? pal[1] : 0xFFFFFF;
                int c = q < 4 ? a : b;
                if (q == 3 || q == 7) c = mix(a, b, 0.5);
                return mix(c, shine, 0.45 * band(i, t, n + 18, 2.0));
            }
            case FROST -> {
                // icy colours drift, and frost crystals glint on and off across the letters
                double g = hash(i, t / 2);
                if (g < 0.12) return mix(base, shine, 0.9);
                if (g < 0.2) return mix(base, 0x81D4FA, 0.4);
                return mix(base, shine, 0.5 * band(i, t, n + 20, 3.0));
            }
            case FAIRY_LIGHTS -> {
                // Christmas lights chasing along the letters, each bulb twinkling now and then
                int c = mix(pal[Math.floorMod(i - t / 3, pal.length)], 0xFFFFFF, 0.18);
                double g = hash(i, t / 2);
                return g < 0.1 ? mix(c, shine, 0.8) : g < 0.18 ? mix(c, 0x000000, 0.2) : c;
            }
            case AURORA -> {
                // curtains of colour that sway and flow, with stars glinting through
                double sway = Math.sin(t * 0.07 + i * 0.3) * 0.15;
                int c = sample(pal, i / span * 0.6 + sway - t * 0.02);
                double w = 0.5 + 0.5 * Math.sin(i * 0.4 + t * 0.25);
                c = mix(c, shine, 0.35 * w * w * w);
                return hash(i, t / 3) < 0.05 ? mix(c, shine, 0.85) : c;
            }
        }
        return base;
    }

    /** How strongly letter i is inside a bright band that sweeps across every `period` frames (0..1). */
    private static double band(int i, int t, int period, double width) {
        double pos = Math.floorMod(t, Math.max(1, period)) - width;
        return Math.max(0, 1 - Math.abs(i - pos) / width);
    }

    /** The looping gradient through the palette at position p (wraps). */
    private static int sample(int[] pal, double p) {
        if (pal.length == 1) return pal[0];
        double x = (p - Math.floor(p)) * pal.length;
        int a = (int) Math.floor(x) % pal.length;
        int b = (a + 1) % pal.length;
        return mix(pal[a], pal[b], x - Math.floor(x));
    }

    public static int mix(int a, int b, double f) {
        f = Math.max(0, Math.min(1, f));
        int r = (int) Math.round(((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = (int) Math.round((a & 255) * (1 - f) + (b & 255) * f);
        return (r << 16) | (g << 8) | bl;
    }

    /** A steady random number (0..1) for letter i at time slot s, so sparkles don't jump every frame. */
    private static double hash(int i, int s) {
        int h = i * 73856093 ^ s * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0xFFFF) / 65536.0;
    }
}
