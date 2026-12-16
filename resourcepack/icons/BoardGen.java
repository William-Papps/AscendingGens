import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * The sidebar's pieces: the gold rule of the divider lines, and the older jade tablet (panel rows, cap, header plaque)
 * that the game no longer draws under text. The "ASCENDING GENS" logo frames are drawn by art/ui/sidebar_logo.py; this
 * program only lists them in the font.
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
    static final int LOGO_H = 30, TOP = 42, ROW0_H = 10, ROW_H = 9, ROWS = 15, CAP_H = 17, CAP_UP = 2, FRAMES = 32;
    static final int PANEL_H = ROW0_H + ROW_H * (ROWS - 1);
    /** where the tablet's rounded top edge is in the logo */
    static final int CREST_TOP = 5;

    // ================================================================== palette
    static final int GOLD_HI = 0xFFE7A0, GOLD = 0xE2B048, GOLD_MID = 0xB98327, GOLD_LO = 0x7A5418, INK = 0x07040E;
    static final int NAVY = 0x0B0618, INNER = 0x120B26, PEARL = 0xF4EBD9;          // PEARL is the ivory highlight
    static final int JADE_HI = 0xB8F5D8, JADE = 0x3FCB8E, JADE_MID = 0x1E9A68, JADE_LO = 0x0D5E40;
    static final int CELESTIAL = 0xA57BFF, CELESTIAL_DEEP = 0x5B34B8;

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
    static int sh(int c, double k) { return k >= 0 ? mix(c, 0xFFFFF8, Math.min(1, k)) : mix(c, 0x08050F, Math.min(1, -k)); }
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
    /** a polished jade bead (was a pearl in the ocean theme) */
    static void pearl(double cx, double cy, double rad) {
        P(circ(cx, cy, rad), JADE);
        set((int) Math.floor(cx - rad * 0.35), (int) Math.floor(cy - rad * 0.4), JADE_HI);
    }
    /** a rising mote of qi: a soft jade glow with a bright ivory core */
    static void bubble(double cx, double cy, double rad, double a) {
        A(circ(cx, cy, rad + 0.6), JADE, 0.22 * a);
        A(circ(cx, cy, Math.max(0.6, rad - 0.4)), JADE_HI, 0.55 * a);
        blend((int) Math.round(cx), (int) Math.round(cy), 0xFFFFF4, 0.95 * a);
    }
    // ================================================================== the tablet (its top edge + panel, one tall canvas)
    static boolean[] tablet;
    static int[] depth;

    /** the celestial night sky behind everything: Y is the panel's y (negative in the logo) */
    static int water(int x, int Y, int phase) {
        double t;
        int base;
        if (Y < 0) {
            t = (Y + TOP) / (double) TOP;
            base = mix(0x3B2472, 0x221445, Math.pow(t, 0.9));
        } else {
            t = Y / (double) (PANEL_H - 1);
            base = mix(0x221445, 0x0C0819, Math.pow(t, 0.8));
        }
        int c = sh(base, (hash(x, Y, 3) - 0.5) * 0.04);
        // a slow jade aurora drifting across the top
        double ph = phase * Math.PI * 2 / FRAMES;
        double band = Math.sin(x * 0.045 + Y * 0.11 + ph) * 0.5 + Math.sin(x * 0.11 - Y * 0.05 - ph * 0.5) * 0.5;
        double near = Y < 0 ? 1 : Math.max(0, 0.55 - Y / 160.0);
        c = mix(c, 0x3FCB8E, Math.pow(Math.max(0, band), 4) * 0.16 * near);
        // a faint celestial-purple nebula lower down
        double neb = Math.pow(Math.max(0, Math.sin(x * 0.06 + 0.8) * Math.sin(Y * 0.035 + 1.7)), 3);
        c = mix(c, 0x7A52D6, neb * 0.14);
        // stars: sparse, a few bright; in the logo some twinkle with the phase
        double s = hash(x, Y, 77);
        if (s > 0.985) {
            double tw = Y < 0 ? 0.55 + 0.45 * Math.sin(ph * 2 + hash(x, Y, 5) * 6.28) : 0.8;
            c = mix(c, s > 0.996 ? 0xFFF6D8 : 0xCDBDF5, (0.35 + (s - 0.985) * 40) * tw);
        }
        return c;
    }

    /** the frame: a gold outer band with a carved notch every 6 px, a jade inlay, a darker gold inner lip */
    static int rope(int x, int Y, int layer) {
        if (layer == 2) return Math.floorMod(x + Y, 5) == 0 ? JADE_HI : JADE;
        int k = Math.floorMod(x + Y, 6);
        int c = k == 0 ? GOLD_HI : k == 3 ? GOLD_MID : GOLD;
        if (layer == 3) c = sh(c, -0.28);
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

    /** the static carvings on the panel part: an engraved jian, jade beads on the frame, a constellation, qi motes */
    static void panelDecor() {
        // engraved jian (straight sword) watermark down the right side, point up
        int tx = 129;
        Shape sword = add(
                poly(tx - 2.2, TOP + 12, tx, TOP + 4, tx + 2.2, TOP + 12),        // the point
                rect(tx - 2.2, TOP + 12, 4.4, PANEL_H - 44),                     // the blade
                rect(tx - 8, TOP + PANEL_H - 32, 16, 3),                          // the guard
                rect(tx - 1.5, TOP + PANEL_H - 29, 3, 13),                        // the grip
                circ(tx, TOP + PANEL_H - 14, 2.8));                               // the pommel
        boolean[] face = M(sword);
        boolean[] groove = M(AffineTransform.getTranslateInstance(1, 1).createTransformedShape(sword));
        boolean[] ridge = M(line(tx, TOP + 10, tx, TOP + PANEL_H - 33, 0.6));
        for (int y = TOP; y < H; y++) for (int x = 0; x < W; x++) {
            if (depth[y * W + x] < 7) continue;
            if (in(ridge, x, y)) set(x, y, mix(sh(get(x, y), 0.1), 0xB8F5D8, 0.22));
            else if (in(face, x, y)) set(x, y, mix(sh(get(x, y), 0.05), 0x3FCB8E, 0.16));
            else if (in(groove, x, y)) set(x, y, sh(get(x, y), -0.28));
        }
        // jade beads in gold settings on both sides, between the lines
        for (int Y = 13; Y < PANEL_H - 4; Y += 27) {
            for (double sx : new double[]{2.5, LW - 2.5}) {
                P(circ(sx, TOP + Y + 0.5, 2.6), GOLD_MID);
                pearl(sx, TOP + Y + 0.5, 1.6);
            }
        }
        // a small constellation on the right, where lines rarely reach
        int[][] stars = {{104, 28}, {113, 36}, {108, 47}, {117, 58}, {100, 104}, {110, 112}, {104, 121}};
        int[][] links = {{0, 1}, {1, 2}, {2, 3}, {4, 5}, {5, 6}};
        for (int[] l : links) A(line(stars[l[0]][0] + 0.5, TOP + stars[l[0]][1] + 0.5, stars[l[1]][0] + 0.5, TOP + stars[l[1]][1] + 0.5, 0.7), 0xB79BFF, 0.22);
        for (int[] s : stars) {
            blend(s[0], TOP + s[1], 0xFFF6D8, 0.7);
            blend(s[0] - 1, TOP + s[1], 0xB79BFF, 0.25); blend(s[0] + 1, TOP + s[1], 0xB79BFF, 0.25);
            blend(s[0], TOP + s[1] - 1, 0xB79BFF, 0.25); blend(s[0], TOP + s[1] + 1, 0xB79BFF, 0.25);
        }
        // qi motes drifting up by the right side
        for (int Y = 4; Y < PANEL_H - 3; Y += 5) {
            double hx = hash(Y, 1, 17);
            if (hx < 0.5) continue;
            double x = 141 + hash(Y, 2, 17) * 6;
            double rad = 0.8 + hash(Y, 3, 17) * 0.6;
            bubble(x, TOP + Y + 0.5, rad, 0.6 - Y / (double) PANEL_H * 0.35);
        }
    }

    // ================================================================== the pieces
    static int[] base;                  // tablet with frame, water and static decor (phase 0)

    static void build() {
        canvas(LW, TOP + PANEL_H);
        silhouette();
        tabletBase(0);
        panelDecor();
        base = px.clone();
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
            set(c0 + dx, y, CELESTIAL);
        }
        // a jade bi disc (a ring with a hole) set in gold in the middle, with two curls
        P(ring(c0 + 0.5, y + 0.5, 4.4, 3.2), GOLD);
        P(ring(c0 + 0.5, y + 0.5, 3.2, 1.1), JADE);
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
            int c = mix(0x2A1856, 0x120B26, y / 8.0);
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
        // the golden lotus pendant in the middle: three petals up, two out, on a gold base, a jade drop below
        double cx = LW / 2.0, sy = top + 4;
        AffineTransform rot;
        Shape petal = poly(cx, sy - 2, cx + 3, sy + 3, cx, sy + 9, cx - 3, sy + 3);
        for (double deg : new double[]{-75, 75, -38, 38, 0}) {
            rot = AffineTransform.getRotateInstance(Math.toRadians(deg), cx, sy + 8);
            P(rot.createTransformedShape(petal), deg == 0 ? GOLD_HI : Math.abs(deg) == 30 ? GOLD : GOLD_MID);
        }
        P(rect(cx - 4.5, sy + 8, 9, 2), GOLD_MID);
        set((int) cx, (int) sy + 3, 0xFFF8D6);
        pearl(cx, sy + 12.5, 2.2);
        // gold medallions with a gem on both bottom corners
        for (double mx : new double[]{6.5, LW - 6.5}) {
            P(circ(mx, top + 2.5, 4.6), GOLD);
            P(circ(mx, top + 2.5, 2.2), CELESTIAL);
            set((int) mx - 1, top + 1, 0xE9DEFF);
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
            provider(providers, name, LOGO_H, LOGO_H - 1, code);
            logo.add(String.format("%04X", code++));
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
            // the whole tablet with no text: every row and the cap
            int full = PANEL_H + CAP_H - CAP_UP;
            BufferedImage all = new BufferedImage(LW, full, BufferedImage.TYPE_INT_ARGB);
            int y = 0;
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
        }
    }

    static void add(Path tex, StringBuilder providers, String name, int[] img, int h, int ascent, int code) throws Exception {
        checkWidth(name, img, LW, h);
        ImageIO.write(image(img, LW, h), "png", tex.resolve(name + ".png").toFile());
        provider(providers, name, h, ascent, code);
    }

    static void provider(StringBuilder providers, String name, int h, int ascent, int code) {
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
