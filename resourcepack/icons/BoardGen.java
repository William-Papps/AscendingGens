import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * 45: the textured sidebar. A carved Atlantis tablet behind the scoreboard: a big animated "ABYSSAL GENS" logo in
 * bubble letters (glowing teal letters with a gold rim, gold GENS between two tridents, rising bubbles, a shine that
 * sweeps across, twinkling sparkles), a gold rope frame with pearl studs down both sides, deep water behind the lines
 * and a gold bottom edge with a shell pendant and pearl drops.
 *
 * In game everything is a glyph of the font abyssal:board, drawn by the plugin (scoreboard/BoardSkin):
 *  - the sidebar title is the logo (one glyph per animation frame). Its advance fixes the sidebar's width, so the
 *    vanilla box is always LW wide and every piece below lines up with it;
 *  - each line starts with its slice of the panel (row_N, ascent picked so it covers that line's 9 px), drawn under
 *    the line's own text, then the text; dividers get a gold rule instead of their text, section headers a plaque;
 *  - the last line also draws the cap, which hangs below the box.
 *
 * Usage: java BoardGen.java <pack work dir> <Gens project dir> [--preview <dir>]
 * Writes assets/abyssal/font/board.json, assets/abyssal/textures/font/board/*.png and the plugin's
 * src/main/resources/board-skin.yml, so build the plugin jar AFTER the pack.
 */
public class BoardGen {

    // ================================================================== sizes (GUI pixels)
    /** every glyph is this wide: the box spans the title's width (LW - 4) plus 2 px each side */
    static final int LW = 154;
    static final int LOGO_H = 42, ROW0_H = 10, ROW_H = 9, ROWS = 15, CAP_H = 17, CAP_UP = 2, FRAMES = 32;
    static final int PANEL_H = ROW0_H + ROW_H * (ROWS - 1);
    /** where the tablet's rounded top edge is in the logo */
    static final int CREST_TOP = 5;

    // ================================================================== palette
    static final int GOLD_HI = 0xFFE7A0, GOLD = 0xE2B048, GOLD_MID = 0xB98327, GOLD_LO = 0x7A5418, INK = 0x02070B;
    static final int NAVY = 0x03101C, INNER = 0x061520, PEARL = 0xEAF6FA;
    static final int[] TEAL_LETTER = {0xE6FFFA, 0x7CF6EC, 0x2FD9E0, 0x1593CF, 0x0B4A93};
    static final int[] GOLD_LETTER = {0xFFF8D6, 0xFFE17A, 0xF2B93E, 0xC98522, 0x8A5512};

    // ================================================================== colour
    static int r(int c) { return (c >> 16) & 255; }
    static int g(int c) { return (c >> 8) & 255; }
    static int b(int c) { return c & 255; }
    static int cl(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
    static int rgb(double r, double g, double b) { return (cl(r) << 16) | (cl(g) << 8) | cl(b); }
    static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        return rgb(r(a) + (r(b) - r(a)) * t, g(a) + (g(b) - g(a)) * t, b(a) + (b(b) - b(a)) * t);
    }
    static int sh(int c, double k) { return k >= 0 ? mix(c, 0xFFFFF8, Math.min(1, k)) : mix(c, 0x050A12, Math.min(1, -k)); }
    static double hash(int x, int y, int s) {
        long h = x * 374761393L + y * 668265263L + s * 1442695040888963407L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }
    /** a colour along evenly spaced stops, t 0..1 */
    static int ramp(int[] stops, double t) {
        t = Math.max(0, Math.min(1, t)) * (stops.length - 1);
        int i = Math.min(stops.length - 2, (int) t);
        return mix(stops[i], stops[i + 1], t - i);
    }

    // ================================================================== canvas (ARGB)
    static int W, H;
    static int[] px;

    static void canvas(int w, int h) { W = w; H = h; px = new int[w * h]; }
    static boolean inside(int x, int y) { return x >= 0 && y >= 0 && x < W && y < H; }
    static void set(int x, int y, int c) { if (inside(x, y)) px[y * W + x] = 0xFF000000 | (c & 0xFFFFFF); }
    static int get(int x, int y) { return inside(x, y) ? px[y * W + x] & 0xFFFFFF : 0; }
    static boolean opaque(int x, int y) { return inside(x, y) && (px[y * W + x] >>> 24) != 0; }
    static void blend(int x, int y, int c, double a) {
        if (!inside(x, y) || a <= 0) return;
        int p = px[y * W + x], al = p >>> 24;
        if (al == 0) { px[y * W + x] = (cl(Math.min(1, a) * 255) << 24) | (c & 0xFFFFFF); return; }
        px[y * W + x] = (Math.max(al, cl(Math.min(1, a) * 255)) << 24) | mix(p & 0xFFFFFF, c, a);
    }
    /** darken/lighten an opaque pixel */
    static void shade(int x, int y, double k) { if (opaque(x, y)) px[y * W + x] = (px[y * W + x] & 0xFF000000) | sh(px[y * W + x] & 0xFFFFFF, k); }

    static Shape circ(double cx, double cy, double rad) { return new Ellipse2D.Double(cx - rad, cy - rad, rad * 2, rad * 2); }
    static Shape rect(double x, double y, double w, double h) { return new Rectangle2D.Double(x, y, w, h); }
    static Shape poly(double... xy) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
        p.closePath();
        return p;
    }
    static Shape line(double x0, double y0, double x1, double y1, double w) {
        return stroke(new Line2D.Double(x0, y0, x1, y1), w);
    }
    static Shape stroke(Shape s, double w) {
        return new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(s);
    }
    static Shape ring(double cx, double cy, double ro, double ri) { return sub(circ(cx, cy, ro), circ(cx, cy, ri)); }
    static Shape star(double cx, double cy, int n, double ro, double ri, double deg) {
        double[] xy = new double[n * 4];
        for (int i = 0; i < n * 2; i++) {
            double a = Math.toRadians(deg) + Math.PI * i / n;
            double rr = i % 2 == 0 ? ro : ri;
            xy[i * 2] = cx + Math.cos(a) * rr;
            xy[i * 2 + 1] = cy + Math.sin(a) * rr;
        }
        return poly(xy);
    }
    static Shape add(Shape... s) { Area a = new Area(); for (Shape x : s) a.add(new Area(x)); return a; }
    static Shape sub(Shape a, Shape... b) { Area r = new Area(a); for (Shape x : b) r.subtract(new Area(x)); return r; }
    static Shape mirror(Shape s) {
        AffineTransform t = new AffineTransform(-1, 0, 0, 1, LW, 0);
        return t.createTransformedShape(s);
    }

    static boolean[] M(Shape s) {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gr = img.createGraphics();
        gr.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        gr.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        gr.setColor(Color.WHITE);
        gr.fill(s);
        gr.dispose();
        boolean[] m = new boolean[W * H];
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) m[y * W + x] = (img.getRGB(x, y) >>> 24) != 0;
        return m;
    }
    static boolean in(boolean[] m, int x, int y) { return inside(x, y) && m[y * W + x]; }

    /** a shaded part (lit top-left, a top-to-bottom gradient) with a dark pixel outline */
    static void P(Shape s, int c) { P(s, c, true); }
    static void P(Shape s, int c, boolean outline) {
        boolean[] m = M(s);
        int top = H, bot = -1;
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if (m[y * W + x]) { top = Math.min(top, y); bot = Math.max(bot, y); }
        if (bot < 0) return;
        if (outline) {
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                if (m[y * W + x]) continue;
                if (in(m, x - 1, y) || in(m, x + 1, y) || in(m, x, y - 1) || in(m, x, y + 1)) blend(x, y, INK, 0.85);
            }
        }
        for (int y = top; y <= bot; y++) for (int x = 0; x < W; x++) {
            if (!m[y * W + x]) continue;
            double t = bot == top ? 0.5 : (y - top) / (double) (bot - top);
            int col = sh(c, 0.16 - 0.34 * t);
            boolean tl = !in(m, x - 1, y) || !in(m, x, y - 1);
            boolean br = !in(m, x + 1, y) || !in(m, x, y + 1);
            if (tl && !br) col = sh(col, 0.3);
            else if (br && !tl) col = sh(col, -0.3);
            set(x, y, col);
        }
    }
    static void A(Shape s, int c, double a) {
        boolean[] m = M(s);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if (m[y * W + x]) blend(x, y, c, a);
    }
    static void pearl(double cx, double cy, double rad) {
        P(circ(cx, cy, rad), PEARL);
        set((int) Math.floor(cx - rad * 0.35), (int) Math.floor(cy - rad * 0.4), 0xFFFFFF);
    }
    static void bubble(double cx, double cy, double rad, double a) {
        A(ring(cx, cy, rad, Math.max(0.1, rad - 1)), 0xC8F8FF, 0.6 * a);
        A(circ(cx, cy, Math.max(0.1, rad - 1)), 0x7FE3F0, 0.15 * a);
        blend((int) Math.round(cx - rad * 0.45), (int) Math.round(cy - rad * 0.5), 0xFFFFFF, 0.9 * a);
    }
    /** a 4-point twinkle, size 0..3 */
    static void sparkle(int x, int y, int size) {
        if (size <= 0) return;
        blend(x, y, 0xFFFFFF, 1);
        for (int k = 1; k <= size; k++) {
            double a = k == size ? 0.45 : 0.85;
            int c = k == 1 ? 0xFFFBE0 : 0xFFE7A0;
            blend(x - k, y, c, a); blend(x + k, y, c, a); blend(x, y - k, c, a); blend(x, y + k, c, a);
        }
        if (size >= 2) { blend(x - 1, y - 1, 0xFFF6C8, 0.35); blend(x + 1, y - 1, 0xFFF6C8, 0.35); blend(x - 1, y + 1, 0xFFF6C8, 0.35); blend(x + 1, y + 1, 0xFFF6C8, 0.35); }
    }

    // ================================================================== bubble letters
    /**
     * One bubble letter: its skeleton stroked fat with round ends and corners. (x, y) is the letter's top-left,
     * w x h its size and s the stroke. Only the letters of "ABYSSAL GENS" are drawn.
     */
    static Shape letter(char c, double x, double y, double w, double h, double s) {
        double i = s / 2, L = x + i, R = x + w - i, T = y + i, B = y + h - i, M = y + h / 2, cx = x + w / 2;
        Path2D.Double p = new Path2D.Double();
        switch (c) {
            case 'A' -> {
                double top = w * 0.13;
                p.moveTo(L, B); p.lineTo(cx - top, T); p.lineTo(cx + top, T); p.lineTo(R, B);
                double bar = T + (B - T) * 0.62, k = (B - bar) / (B - T);
                p.moveTo(L + (cx - top - L) * k, bar); p.lineTo(R - (R - cx - top) * k, bar);
            }
            case 'B' -> {
                double ru = (M - T) / 2, rl = (B - M) / 2;
                p.moveTo(L, B); p.lineTo(L, T); p.lineTo(R - 1 - ru, T);
                p.append(new Arc2D.Double(R - 1 - 2 * ru, T, 2 * ru, 2 * ru, 90, -180, Arc2D.OPEN), true);
                p.lineTo(L, M);
                p.moveTo(L, M); p.lineTo(R - rl, M);
                p.append(new Arc2D.Double(R - 2 * rl, M, 2 * rl, 2 * rl, 90, -180, Arc2D.OPEN), true);
                p.lineTo(L, B);
            }
            case 'Y' -> {
                double j = M + 0.5;
                p.moveTo(L, T); p.lineTo(cx, j); p.lineTo(R, T);
                p.moveTo(cx, j); p.lineTo(cx, B);
            }
            case 'S' -> {
                p.append(new Arc2D.Double(L, T, R - L, M - T, 25, 245, Arc2D.OPEN), false);
                p.append(new Arc2D.Double(L, M, R - L, B - M, 90, -245, Arc2D.OPEN), true);
            }
            case 'L' -> { p.moveTo(L, T); p.lineTo(L, B); p.lineTo(R, B); }
            case 'G' -> {
                p.append(new Arc2D.Double(L, T, R - L, B - T, 50, 310, Arc2D.OPEN), false);
                p.lineTo(cx + 0.5, (T + B) / 2);
            }
            case 'E' -> {
                p.moveTo(R, T); p.lineTo(L, T); p.lineTo(L, B); p.lineTo(R, B);
                p.moveTo(L, M); p.lineTo(R - 1, M);
            }
            case 'N' -> { p.moveTo(L, B); p.lineTo(L, T); p.lineTo(R, B); p.lineTo(R, T); }
            default -> throw new IllegalArgumentException("no bubble letter for " + c);
        }
        return stroke(p, s);
    }

    record Word(boolean[] body, int top, int height) {}

    /** lays out a word centred on the glyph, letters `gap` apart; widths per letter */
    static Word word(String text, double[] widths, double y, double h, double s, double gap) {
        double total = gap * (text.length() - 1);
        for (double w : widths) total += w;
        double x = Math.floor((LW - total) / 2);
        Area all = new Area();
        for (int i = 0; i < text.length(); i++) {
            all.add(new Area(letter(text.charAt(i), x, y, widths[i], h, s)));
            x += widths[i] + gap;
        }
        return new Word(M(all), (int) Math.round(y), (int) Math.round(h));
    }

    /** distance (px, round) from every pixel to the nearest pixel of the mask, up to max */
    static double[] distance(boolean[] m, int max) {
        double[] d = new double[W * H];
        Arrays.fill(d, 99);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            if (!m[y * W + x]) continue;
            for (int dy = -max; dy <= max; dy++) for (int dx = -max; dx <= max; dx++) {
                int xx = x + dx, yy = y + dy;
                if (!inside(xx, yy)) continue;
                double v = Math.sqrt(dx * dx + dy * dy);
                if (v < d[yy * W + xx]) d[yy * W + xx] = v;
            }
        }
        return d;
    }

    /**
     * Paints a word in bubble-letter style: a soft glow, a drop shadow, a dark rim, a coloured outer rim and another
     * dark line, then the body with a top-to-bottom ramp, a glossy top edge and a sheen band (shine = band position
     * along x + y/2, or NaN for none).
     */
    static void paintWord(Word w, int[] fill, int rim, int glow, double glowA, double shine) {
        boolean[] m = w.body();
        double[] d = distance(m, 9);
        // glow and drop shadow on what's behind
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            double v = d[y * W + x];
            if (v <= 3.2) continue;
            if (glowA > 0 && v <= 9 && opaque(x, y)) blend(x, y, glow, glowA * Math.pow(1 - (v - 3.2) / 5.8, 2));
            if (in(m, x - 1, y - 2) || in(m, x - 2, y - 3)) shade(x, y, -0.45);
        }
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            double v = d[y * W + x];
            if (v == 0 || v > 3.2) continue;
            if (v <= 1.0) set(x, y, NAVY);
            else if (v <= 2.25) {
                double t = (y - w.top()) / (double) w.height();
                int c = t < 0.2 ? sh(rim, 0.35) : t < 0.55 ? rim : t < 0.85 ? sh(rim, -0.22) : sh(rim, -0.42);
                set(x, y, c);
            } else set(x, y, INK);
        }
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            if (!m[y * W + x]) continue;
            double t = (y - w.top()) / (double) Math.max(1, w.height() - 1);
            int c = ramp(fill, t);
            boolean up = !in(m, x, y - 1), up2 = !in(m, x, y - 2), left = !in(m, x - 1, y);
            boolean down = !in(m, x, y + 1), right = !in(m, x + 1, y);
            if (up) c = mix(c, 0xFFFFFF, 0.7);
            else if (up2) c = mix(c, 0xFFFFFF, 0.28);
            else if (left) c = mix(c, 0xFFFFFF, 0.22);
            if (down) c = sh(c, -0.32);
            else if (right) c = sh(c, -0.14);
            // tiny specular dots, as on a wet sticker
            if (!up && !up2 && t < 0.45 && hash(x, y, 91) < 0.05) c = mix(c, 0xFFFFFF, 0.6);
            if (!Double.isNaN(shine)) {
                double k = x + y * 0.5 - shine;
                if (k >= 0 && k < 4) c = mix(c, 0xFFFFFF, k < 1 || k >= 3 ? 0.35 : 0.7);
            }
            set(x, y, c);
        }
    }

    // ================================================================== the tablet (logo + panel, one tall canvas)
    /** canvas row of panel y 0 */
    static final int TOP = LOGO_H;
    static boolean[] tablet;
    static int[] depth;

    /** the deep water behind everything: Y is the panel's y (negative in the logo) */
    static int water(int x, int Y, int phase) {
        double t;
        int base;
        if (Y < 0) {
            t = (Y + LOGO_H) / (double) LOGO_H;
            base = mix(0x1F6F8E, 0x10354C, Math.pow(t, 0.9));
        } else {
            t = Y / (double) (PANEL_H - 1);
            base = mix(0x10354C, 0x050F18, t);
        }
        int c = sh(base, (hash(x, Y, 3) - 0.5) * 0.05);
        // light ripples, stronger near the surface
        double ph = phase * Math.PI * 2 / FRAMES;
        double w1 = Math.sin(x * 0.23 + Math.sin(Y * 0.13 + ph) * 2.4) * Math.sin(Y * 0.21 + Math.sin(x * 0.09 - ph) * 2.0);
        double near = Y < 0 ? 1 : Math.max(0.2, 0.5 - Y / 200.0);
        c = mix(c, 0x8FF4FF, Math.pow(Math.max(0, w1), 5) * 0.2 * near);
        // slanted sun beams
        double ray = Math.pow(Math.max(0, Math.sin((x + Y * 0.42) * 0.05 + 1.3)), 14);
        c = mix(c, 0xD8FCFF, ray * 0.09 * (Y < 0 ? 1 : Math.max(0, 1 - Y / 110.0)));
        return c;
    }

    static int rope(int x, int Y, int layer) {
        int k = Math.floorMod(x + Y, 4);
        int c = switch (k) { case 0 -> GOLD_HI; case 1, 2 -> GOLD; default -> GOLD_MID; };
        if (layer == 3) c = sh(c, -0.25);
        if (layer == 1) c = sh(c, 0.08);
        return c;
    }

    /** the tablet's outline: a rounded top, straight sides down to the bottom of the canvas */
    static void silhouette() {
        int h = H;
        tablet = M(new RoundRectangle2D.Double(0, CREST_TOP, LW, h + 20, 22, 22));
        // depth: steps from the outside (8-neighbour), the canvas bottom counts as inside
        depth = new int[W * H];
        Arrays.fill(depth, 99);
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            if (!tablet[y * W + x]) { depth[y * W + x] = -1; continue; }
            boolean edge = false;
            for (int dy = -1; dy <= 1 && !edge; dy++) for (int dx = -1; dx <= 1; dx++) {
                int xx = x + dx, yy = y + dy;
                if (yy >= H) continue;
                if (xx < 0 || xx >= W || yy < 0 || !tablet[yy * W + xx]) { edge = true; break; }
            }
            if (edge) { depth[y * W + x] = 0; q.add(new int[]{x, y}); }
        }
        while (!q.isEmpty()) {
            int[] p = q.poll();
            int dv = depth[p[1] * W + p[0]];
            for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                int xx = p[0] + dx, yy = p[1] + dy;
                if (!inside(xx, yy) || !tablet[yy * W + xx] || depth[yy * W + xx] <= dv + 1) continue;
                depth[yy * W + xx] = dv + 1;
                q.add(new int[]{xx, yy});
            }
        }
    }

    /** the frame and water of the whole tablet (no letters) */
    static void tabletBase(int phase) {
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int i = y * W + x, d = depth[i], Y = y - TOP;
            if (d < 0) { px[i] = 0; continue; }
            int c;
            if (d == 0) c = INK;
            else if (d <= 3) c = rope(x, Y, d);
            else if (d == 4) c = INNER;
            else {
                c = water(x, Y, phase);
                if (d == 5) c = sh(c, -0.3);           // shadow under the frame
                else if (d == 6) c = sh(c, -0.12);
            }
            px[i] = 0xFF000000 | c;
        }
    }

    /** the static carvings on the panel part: a big faint trident, pearl studs, little bubbles near the right side */
    static void panelDecor() {
        // engraved trident watermark down the right side
        int tx = 129;
        Shape trident = add(
                line(tx, TOP + 22, tx, TOP + PANEL_H - 8, 2.2),
                line(tx - 7, TOP + 14, tx - 7, TOP + 22, 2), line(tx + 7, TOP + 14, tx + 7, TOP + 22, 2),
                stroke(new QuadCurve2D.Double(tx - 7, TOP + 22, tx, TOP + 27, tx + 7, TOP + 22), 2),
                line(tx, TOP + 6, tx, TOP + 22, 2),
                poly(tx - 3.5, TOP + 9, tx, TOP + 2, tx + 3.5, TOP + 9),
                poly(tx - 10, TOP + 16, tx - 7, TOP + 10, tx - 4, TOP + 16),
                poly(tx + 4, TOP + 16, tx + 7, TOP + 10, tx + 10, TOP + 16),
                circ(tx, TOP + PANEL_H - 8, 2.6),
                line(tx - 3, TOP + 40, tx + 3, TOP + 40, 1.6), line(tx - 3, TOP + 44, tx + 3, TOP + 44, 1.6));
        boolean[] face = M(trident);
        boolean[] groove = M(AffineTransform.getTranslateInstance(1, 1).createTransformedShape(trident));
        for (int y = TOP; y < H; y++) for (int x = 0; x < W; x++) {
            if (depth[y * W + x] < 7) continue;
            if (in(face, x, y)) set(x, y, mix(sh(get(x, y), 0.16), 0x3FE0D0, 0.1));
            else if (in(groove, x, y)) set(x, y, sh(get(x, y), -0.28));
        }
        // pearl studs on both ropes, between the lines
        for (int Y = 13; Y < PANEL_H - 4; Y += 27) {
            for (double sx : new double[]{2.5, LW - 2.5}) {
                P(circ(sx, TOP + Y + 0.5, 2.6), GOLD_MID);
                pearl(sx, TOP + Y + 0.5, 1.6);
            }
        }
        // small fish gliding past on the right, where lines rarely reach
        int[][] fish = {{112, 31, 1}, {96, 74, -1}, {118, 112, 1}, {104, 118, 1}};
        for (int[] f : fish) {
            double fx = f[0], fy = TOP + f[1] + 0.5;
            int dir = f[2];
            Shape body = add(new Ellipse2D.Double(fx - 3, fy - 1.5, 6, 3),
                    poly(fx + dir * 2.5, fy, fx + dir * 5.5, fy - 2, fx + dir * 5.5, fy + 2));
            A(body, 0x2C8FA8, 0.28);
            blend((int) Math.round(fx - dir * 1.5), (int) fy, 0xBFF6FF, 0.35);
        }
        // little bubbles rising by the right rope
        for (int Y = 4; Y < PANEL_H - 3; Y += 5) {
            double hx = hash(Y, 1, 17);
            if (hx < 0.45) continue;
            double x = 141 + hash(Y, 2, 17) * 6;
            double rad = 1 + hash(Y, 3, 17) * 0.8;
            bubble(x, TOP + Y + 0.5, rad, 0.75 - Y / (double) PANEL_H * 0.4);
        }
    }

    // ------------------------------------------------------------------ the logo's static parts
    static void logoDecor() {
        // pearls strung along the top rope
        for (int x = 14; x <= LW - 14; x += 9) pearl(x + 0.5, CREST_TOP + 2.5, 1.3);
        // gold medallions with a sea-glass gem in the top corners
        for (double cx : new double[]{7.5, LW - 7.5}) {
            P(circ(cx, CREST_TOP + 7.5, 5.2), GOLD);
            P(circ(cx, CREST_TOP + 7.5, 2.6), 0x2FD9E0);
            set((int) cx - 1, CREST_TOP + 6, 0xE6FFFA);
        }
        // seaweed swaying up both sides behind the letters
        for (int side = 0; side < 2; side++) {
            for (int k = 0; k < 2; k++) {
                double bx = side == 0 ? 8 + k * 4 : LW - 9 - k * 4;
                int col = k == 0 ? 0x2E9E6A : 0x3FC08A;
                for (int y = 41; y >= 15 + k * 3; y--) {
                    double x = bx + Math.sin(y * 0.55 + side * 2 + k) * 1.2;
                    int xi = (int) Math.round(x);
                    set(xi, y, (y % 3 == 0) ? sh(col, 0.2) : col);
                    blend(xi + 1, y, sh(col, -0.35), 0.8);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the tridents beside GENS
    static void tridents(int gensLeft, int gensRight, int y) {
        for (int side = 0; side < 2; side++) {
            Shape t = trident(gensLeft - 4, y);
            if (side == 1) t = AffineTransform.getTranslateInstance(gensRight + gensLeft, 0)
                    .createTransformedShape(new AffineTransform(-1, 0, 0, 1, 0, 0).createTransformedShape(t));
            P(t, GOLD);
        }
        // pearls where the shafts end
        pearl(gensLeft - 3.5, y + 0.5, 1.6);
        pearl(gensRight + 3.5, y + 0.5, 1.6);
    }

    /** a horizontal trident pointing left, its shaft ending at x end */
    static Shape trident(double end, double y) {
        double head = 22;
        return add(
                line(head, y + 0.5, end, y + 0.5, 1.6),
                line(head, y - 3.5, head, y + 4.5, 1.6),
                line(head, y - 3.5, head - 6, y - 3.5, 1.4),
                line(head, y + 4.5, head - 6, y + 4.5, 1.4),
                line(head, y + 0.5, head - 7, y + 0.5, 1.6),
                poly(head - 6, y - 5.5, head - 10, y - 3.5, head - 6, y - 1.5),
                poly(head - 6, y + 2.5, head - 10, y + 4.5, head - 6, y + 6.5),
                poly(head - 7, y - 1.5, head - 12, y + 0.5, head - 7, y + 2.5),
                line(head + 3, y - 1.5, head + 3, y + 2.5, 1.4));
    }

    // ================================================================== the pieces
    static int[] base;                  // tablet with frame, water and static decor (phase 0)
    static Word abyssal, gens;
    static int gensLeft, gensRight;

    static void build() {
        canvas(LW, TOP + PANEL_H);
        silhouette();
        tabletBase(0);
        panelDecor();
        base = px.clone();
        // the words (fixed for every frame)
        abyssal = word("ABYSSAL", new double[]{17, 15, 17, 15, 15, 17, 13}, 5, 19, 5, 1);
        gens = word("GENS", new double[]{13, 11, 13, 12}, 27, 12, 3, 2);
        gensLeft = W; gensRight = 0;
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if (gens.body()[y * W + x]) { gensLeft = Math.min(gensLeft, x); gensRight = Math.max(gensRight, x); }
    }

    /** one animation frame of the logo (the top LOGO_H rows of the tablet) */
    static int[] logoFrame(int f) {
        canvas(LW, TOP + PANEL_H);
        silhouette();
        tabletBase(f);
        // keep the panel part identical to the slices (phase 0)
        for (int i = TOP * W; i < px.length; i++) px[i] = base[i];
        logoDecor();
        // bubbles rising at the sides (behind the letters)
        double[][] bubbles = {{11, 0.0, 1.6}, {14.5, 0.37, 1.1}, {LW - 11, 0.55, 1.6}, {LW - 15, 0.12, 1.1},
                {35, 0.7, 1.0}, {118, 0.25, 1.0}, {58, 0.85, 0.9}, {96, 0.45, 0.9}};
        for (double[] bb : bubbles) {
            double prog = (f / (double) FRAMES + bb[1]) % 1.0;
            double y = 34 - prog * 30;
            double x = bb[0] + Math.sin(prog * Math.PI * 4 + bb[0]) * 1.0;
            if (y > CREST_TOP + 4) bubble(x, y, bb[2], prog < 0.1 ? prog * 10 : 1);
        }
        // ABYSSAL: the shine crosses in the first 14 frames
        double shine = f < 14 ? -14 + f * (LW + 28) / 13.0 : Double.NaN;
        paintWord(abyssal, TEAL_LETTER, GOLD, 0x2FE6E0, 0.42, shine);
        // GENS and its tridents
        tridents(gensLeft, gensRight, 32);
        double gShine = f >= 15 && f < 23 ? gensLeft - 12 + (f - 15) * (gensRight - gensLeft + 30) / 7.0 : Double.NaN;
        paintWord(gens, GOLD_LETTER, 0x1C8FB8, 0xFFD54F, 0.18, gShine);
        // twinkles
        int[][] spots = {{17, 4, 0}, {136, 7, 5}, {52, 2, 10}, {101, 3, 15}, {30, 27, 20}, {124, 27, 25}, {77, 1, 8}};
        for (int[] s : spots) {
            int k = Math.floorMod(f - s[2], FRAMES);
            int size = k < 6 ? new int[]{1, 2, 3, 3, 2, 1}[k] : 0;
            sparkle(s[0], s[1], size);
        }
        int[] out = new int[LW * LOGO_H];
        System.arraycopy(px, 0, out, 0, out.length);
        return out;
    }

    /** panel row i: row 0 is 10 tall (it also covers the line above the first text line) */
    static int[] row(int i) {
        int y0 = TOP + (i == 0 ? 0 : ROW0_H + ROW_H * (i - 1)), h = i == 0 ? ROW0_H : ROW_H;
        int[] out = new int[LW * h];
        System.arraycopy(base, y0 * LW, out, 0, out.length);
        return out;
    }

    /** the gold rule that replaces a divider line's text */
    static int[] divider() {
        canvas(LW, ROW_H);
        int y = 4, x0 = 9, x1 = LW - 10, c0 = 77;
        for (int x = x0; x <= x1; x++) {
            double edge = Math.min(1, Math.min(x - x0, x1 - x) / 14.0);
            if (Math.abs(x - c0) <= 6) continue;
            int k = Math.floorMod(x, 4);
            blend(x, y - 1, INK, 0.55 * edge);
            blend(x, y, k == 0 ? GOLD_HI : GOLD, edge);
            blend(x, y + 1, GOLD_LO, edge);
            blend(x, y + 2, INK, 0.45 * edge);
        }
        // little diamonds a third of the way along
        for (int dx : new int[]{-38, 38}) {
            Shape dia = poly(c0 + dx + 0.5, y - 2.5, c0 + dx + 3.5, y + 0.5, c0 + dx + 0.5, y + 3.5, c0 + dx - 2.5, y + 0.5);
            P(dia, GOLD);
            set(c0 + dx, y, 0x2FD9E0);
        }
        // a pearl in a gold ring in the middle, with two curls
        P(ring(c0 + 0.5, y + 0.5, 4.4, 2.6), GOLD);
        pearl(c0 + 0.5, y + 0.5, 2.4);
        P(add(line(c0 - 5, y + 0.5, c0 - 8, y - 1.5, 1.1), line(c0 + 6, y + 0.5, c0 + 9, y - 1.5, 1.1)), GOLD);
        px[LW - 1] = 0x01000000;            // keeps the glyph's advance at LW + 1 (invisible)
        return px.clone();
    }

    /** a dark plaque with gold points behind a section header (its text is centred on it) */
    static int[] header() {
        canvas(LW, ROW_H);
        int x0 = 16, x1 = LW - 17;
        Shape plaque = poly(x0, 4.5, x0 + 5, -0.5, x1 - 4, -0.5, x1 + 1, 4.5, x1 - 4, 9.5, x0 + 5, 9.5);
        boolean[] m = M(plaque);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            if (!m[y * W + x]) continue;
            boolean edge = !in(m, x - 1, y) || !in(m, x + 1, y);
            int c = mix(0x0A2E44, 0x04121D, y / 8.0);
            if (edge) c = y <= 4 ? GOLD_HI : GOLD_MID;
            else if (!in(m, x - 2, y) || !in(m, x + 2, y)) c = GOLD_LO;
            set(x, y, c);
        }
        // gold whiskers out to the frame, with a pearl
        for (int x = 6; x < x0; x++) { set(x, 4, x % 2 == 0 ? GOLD : GOLD_MID); set(LW - 1 - x, 4, x % 2 == 0 ? GOLD : GOLD_MID); }
        pearl(x0 - 4.5, 4.5, 1.5);
        pearl(x1 + 5.5, 4.5, 1.5);
        px[LW - 1] = 0x01000000;
        return px.clone();
    }

    /** the gold bottom edge, hung below the last line: corner medallions, a shell pendant and pearl drops */
    static int[] cap() {
        canvas(LW, CAP_H);
        int top = CAP_UP;                  // rows above it overlap the last line's bottom 2 rows
        for (int y = top; y < top + 5; y++) for (int x = 0; x < W; x++) {
            int d = Math.min(Math.min(x, LW - 1 - x), top + 4 - y);   // distance to the outside
            int Y = PANEL_H + (y - top);
            int c;
            if (d == 0) c = INK;
            else if (d <= 3) c = rope(x, Y, d);
            else c = INNER;
            set(x, y, c);
        }
        // pearl drops on short gold chains
        for (int cx : new int[]{30, 52, 101, 123}) {
            int len = (cx == 52 || cx == 101) ? 4 : 2;
            for (int k = 0; k < len; k++) set(cx, top + 5 + k, k % 2 == 0 ? GOLD : GOLD_LO);
            pearl(cx + 0.5, top + 6 + len + 0.5, 1.6);
        }
        // the shell pendant in the middle
        double cx = LW / 2.0, sy = top + 4;
        Path2D.Double fan = new Path2D.Double();
        fan.moveTo(cx, sy + 9);
        fan.append(new Arc2D.Double(cx - 7, sy - 2, 14, 14, 180, -180, Arc2D.OPEN), true);
        fan.closePath();
        Shape shell = sub(new Area(fan), rect(cx - 8, sy + 9, 16, 6));
        P(shell, GOLD);
        // the shell's ribs
        for (int k = -3; k <= 3; k++) {
            double ax = cx + k * 1.9, ay = sy + 0.5;
            Shape rib = line(cx, sy + 8.5, ax, ay + Math.abs(k) * 0.6, 0.8);
            boolean[] m = M(rib);
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if (m[y * W + x] && opaque(x, y)) shade(x, y, -0.22);
        }
        P(rect(cx - 2.5, sy + 8, 5, 2), GOLD_MID);
        pearl(cx, sy + 12.5, 2.2);
        // gold medallions with a gem on both bottom corners
        for (double mx : new double[]{6.5, LW - 6.5}) {
            P(circ(mx, top + 2.5, 4.6), GOLD);
            P(circ(mx, top + 2.5, 2.2), 0x2FD9E0);
            set((int) mx - 1, top + 1, 0xE6FFFA);
        }
        return px.clone();
    }

    // ================================================================== output
    static BufferedImage image(int[] argb, int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, w, h, argb, 0, w);
        return img;
    }

    /** the game measures a glyph from its left edge to its last column with any alpha: make sure that's the last one */
    static void checkWidth(String name, int[] argb, int w, int h) {
        for (int y = 0; y < h; y++) if ((argb[y * w + w - 1] >>> 24) != 0) return;
        throw new IllegalStateException(name + ": the last column is empty, so the glyph would advance less than " + (w + 1));
    }

    public static void main(String[] a) throws Exception {
        Path work = Path.of(a[0]);
        Path gens = Path.of(a[1]);
        Path preview = null;
        for (int i = 2; i < a.length; i++) if (a[i].equals("--preview")) preview = Path.of(a[++i]);

        build();
        Path tex = work.resolve("assets/abyssal/textures/font/board");
        Path font = work.resolve("assets/abyssal/font");
        Files.createDirectories(tex);
        Files.createDirectories(font);

        StringBuilder providers = new StringBuilder();
        // the same spaces as abyssal:gui: \uF801.. move left 1, 2, 4 ... 128 px; \uF811.. move right
        providers.append("{\"type\":\"space\",\"advances\":{");
        for (int k = 0; k < 8; k++) {
            if (k > 0) providers.append(',');
            providers.append(String.format("\"\\uf8%02x\":%d,\"\\uf8%02x\":%d", 1 + k, -(1 << k), 0x11 + k, 1 << k));
        }
        providers.append("}}");
        StringBuilder yml = new StringBuilder("# 45: the textured sidebar in the pack (font abyssal:board), written by resourcepack/icons/BoardGen.java.\n"
                + "# Don't edit: rebuild the pack instead.\nwidth: " + LW + "\n");
        Map<String, int[]> made = new LinkedHashMap<>();
        int code = 0xE200;

        List<String> logo = new ArrayList<>();
        for (int f = 0; f < FRAMES; f++) {
            String name = String.format("logo_%02d", f);
            int[] img = logoFrame(f);
            add(tex, providers, name, img, LOGO_H, LOGO_H - 1, code);
            logo.add(String.format("%04X", code++));
            made.put(name, img);
        }
        code = 0xE240;
        List<String> rows = new ArrayList<>();
        for (int i = 0; i < ROWS; i++) {
            String name = String.format("row_%02d", i);
            int[] img = row(i);
            int h = i == 0 ? ROW0_H : ROW_H;
            add(tex, providers, name, img, h, i == 0 ? 8 : 7, code);
            rows.add(String.format("%04X", code++));
            made.put(name, img);
        }
        int[] cap = cap(), div = divider(), head = header();
        add(tex, providers, "cap", cap, CAP_H, 7 - (ROW_H - CAP_UP), 0xE250);
        add(tex, providers, "divider", div, ROW_H, 7, 0xE251);
        add(tex, providers, "header", head, ROW_H, 7, 0xE252);
        made.put("cap", cap);

        yml.append("logo: [").append(String.join(", ", logo.stream().map(s -> "\"" + s + "\"").toList())).append("]\n");
        yml.append("rows: [").append(String.join(", ", rows.stream().map(s -> "\"" + s + "\"").toList())).append("]\n");
        yml.append("cap: \"E250\"\ndivider: \"E251\"\nheader: \"E252\"\n");
        Files.writeString(font.resolve("board.json"), "{\"providers\":[" + providers + "]}", StandardCharsets.UTF_8);
        Files.writeString(gens.resolve("src/main/resources/board-skin.yml"), yml.toString(), StandardCharsets.UTF_8);
        System.out.println("Sidebar: logo " + FRAMES + " frames, " + ROWS + " panel rows, cap, divider, header (font abyssal:board)");

        if (preview != null) {
            Files.createDirectories(preview);
            // the whole board with no text: logo frame 0, every row, the cap
            int full = LOGO_H + PANEL_H + CAP_H - CAP_UP;
            BufferedImage all = new BufferedImage(LW, full, BufferedImage.TYPE_INT_ARGB);
            all.setRGB(0, 0, LW, LOGO_H, made.get("logo_00"), 0, LW);
            int y = LOGO_H;
            for (int i = 0; i < ROWS; i++) {
                int h = i == 0 ? ROW0_H : ROW_H;
                all.setRGB(0, y, LW, h, made.get(String.format("row_%02d", i)), 0, LW);
                y += h;
            }
            BufferedImage capImg = image(cap, LW, CAP_H);
            Graphics2D gr = all.createGraphics();
            gr.drawImage(capImg, 0, y - CAP_UP, null);
            gr.dispose();
            ImageIO.write(zoom(all, 4), "png", preview.resolve("board_bare.png").toFile());
            // a strip of logo frames
            BufferedImage strip = new BufferedImage(LW * 2 + 4, (LOGO_H + 2) * 4, BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = strip.createGraphics();
            int[] pick = {0, 5, 9, 18};
            for (int k = 0; k < pick.length; k++) {
                sg.drawImage(image(made.get(String.format("logo_%02d", pick[k])), LW, LOGO_H), (k % 2) * (LW + 4), (k / 2) * (LOGO_H + 2), null);
            }
            sg.dispose();
            ImageIO.write(zoom(strip, 3), "png", preview.resolve("logo_frames.png").toFile());
        }
    }

    static void add(Path tex, StringBuilder providers, String name, int[] img, int h, int ascent, int code) throws Exception {
        checkWidth(name, img, LW, h);
        ImageIO.write(image(img, LW, h), "png", tex.resolve(name + ".png").toFile());
        providers.append(String.format(",{\"type\":\"bitmap\",\"file\":\"abyssal:font/board/%s.png\",\"ascent\":%d,\"height\":%d,\"chars\":[\"\\u%04x\"]}",
                name, ascent, h, code));
    }

    static BufferedImage zoom(BufferedImage src, int z) {
        BufferedImage big = new BufferedImage(src.getWidth() * z, src.getHeight() * z, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gr = big.createGraphics();
        gr.setColor(new Color(0x6E8A7A));     // a grassy grey, like a world behind it
        gr.fillRect(0, 0, big.getWidth(), big.getHeight());
        gr.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        gr.drawImage(src, 0, 0, big.getWidth(), big.getHeight(), null);
        gr.dispose();
        return big;
    }
}
