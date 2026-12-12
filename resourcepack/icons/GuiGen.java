import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * 44: textured menus. Draws a full background (176 wide, the chest's height) for the Perks, Enchants, compass,
 * Pets, Rings and Selector menus. AscendingGens look: carved celestial temple stone with drifting qi, a gold frame, a
 * title banner, a socket for every slot that holds a button and art in the slots that never do (jian swords, lotuses,
 * auspicious clouds, jade discs). It also covers the player's inventory part (with an ivory plaque behind the
 * "Inventory" label so the game's dark text stays readable). Palette: jade green, gold, ivory, celestial purple.
 *
 * In game the background is one glyph of the font abyssal:gui, put in the menu's title by the plugin (util/GuiSkins):
 * a -8 space moves it to the menu's left edge, ascent 13 puts its top on the menu's top (the title sits at x 8, y 6),
 * then a space moves back to centre the title text on the banner. Items draw over the title, so the slots stay usable.
 *
 * Usage: java GuiGen.java <pack work dir> <Gens project dir> [--preview <dir>]
 * Writes assets/abyssal/font/gui.json, assets/abyssal/textures/font/gui/<skin>.png and the plugin's
 * src/main/resources/gui-skins.yml (skin -> glyph), so build the plugin jar AFTER the pack.
 */
public class GuiGen {

    static final int W = 176;
    static int H, R;
    static int[] px;
    static int accent;
    static int[] style = new int[54];

    // socket looks
    static final int DECOR = -1, NORMAL = 0, BUTTON = 1, ACCENT = 2, EQUIP = 3, BULB = 4, REEL = 5, PAYLINE = 6, TAB = 7, PORTRAIT = 8, INV = 9;
    static int[] tint = new int[54];        // per-slot colour for ACCENT / EQUIP / TAB

    // engraved symbols for the decor slots
    // (the names are from the ocean theme: TRIDENT is a jian sword, SHELL a lotus, WAVE a cloud swirl, PEARL a jade disc)
    static final int TRIDENT = 0, SHELL = 1, STAR = 2, WAVE = 3, PEARL = 4, RING = 5, GEM = 6, PAW = 7, TICKET = 8, RUNE = 9;

    // palette
    static final int GOLD_HI = 0xFFE7A0, GOLD = 0xE2B048, GOLD_MID = 0xB98327, GOLD_LO = 0x7A5418, INK = 0x07040E;
    static final int DEEP_TOP = 0x33255E, DEEP_BOTTOM = 0x130D26;
    static final int JADE_HI = 0xB8F5D8, JADE = 0x3FCB8E, JADE_LO = 0x0D5E40, IVORY = 0xF4EBD9, CELESTIAL = 0xA57BFF;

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

    // ================================================================== canvas
    static boolean inside(int x, int y) { return x >= 0 && y >= 0 && x < W && y < H; }
    static void set(int x, int y, int c) { if (inside(x, y)) px[y * W + x] = c & 0xFFFFFF; }
    static int get(int x, int y) { return inside(x, y) ? px[y * W + x] : 0; }
    static void blend(int x, int y, int c, double a) { if (inside(x, y)) px[y * W + x] = mix(px[y * W + x], c, a); }
    static void hline(int x0, int x1, int y, int c) { for (int x = x0; x <= x1; x++) set(x, y, c); }
    static void vline(int x, int y0, int y1, int c) { for (int y = y0; y <= y1; y++) set(x, y, c); }

    static Shape circ(double cx, double cy, double rad) { return new Ellipse2D.Double(cx - rad, cy - rad, rad * 2, rad * 2); }
    static Shape rect(double x, double y, double w, double h) { return new Rectangle2D.Double(x, y, w, h); }
    static Shape rrect(double x, double y, double w, double h, double arc) { return new RoundRectangle2D.Double(x, y, w, h, arc, arc); }
    static Shape poly(double... xy) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
        p.closePath();
        return p;
    }
    static Shape line(double x0, double y0, double x1, double y1, double w) {
        return new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(new Line2D.Double(x0, y0, x1, y1));
    }
    static Shape quad(double w, double x0, double y0, double cx, double cy, double x1, double y1) {
        return new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(new QuadCurve2D.Double(x0, y0, cx, cy, x1, y1));
    }
    static Shape arc(double cx, double cy, double rad, double start, double extent, double w) {
        return new BasicStroke((float) w, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND)
                .createStrokedShape(new Arc2D.Double(cx - rad, cy - rad, rad * 2, rad * 2, start, extent, Arc2D.OPEN));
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
    static Shape mv(Shape s, double dx, double dy) { return AffineTransform.getTranslateInstance(dx, dy).createTransformedShape(s); }
    static Shape outline(Shape s, double w) { return new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(s); }

    static boolean[] M(Shape s) {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gr = img.createGraphics();
        gr.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        gr.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        gr.setColor(Color.WHITE);
        gr.fill(s);
        gr.dispose();
        boolean[] m = new boolean[W * H];
        Rectangle bb = s.getBounds();
        for (int y = Math.max(0, bb.y - 1); y < Math.min(H, bb.y + bb.height + 2); y++)
            for (int x = Math.max(0, bb.x - 1); x < Math.min(W, bb.x + bb.width + 2); x++)
                m[y * W + x] = (img.getRGB(x, y) >>> 24) != 0;
        return m;
    }
    static boolean in(boolean[] m, int x, int y) { return inside(x, y) && m[y * W + x]; }

    /** a shaded part (lit top-left, shaded bottom-right, a top-to-bottom gradient) with a dark pixel outline */
    static void P(Shape s, int c) { P(s, c, true); }
    static void P(Shape s, int c, boolean outline) {
        boolean[] m = M(s);
        Rectangle bb = s.getBounds();
        int y0 = Math.max(0, bb.y - 1), y1 = Math.min(H - 1, bb.y + bb.height + 1);
        int x0 = Math.max(0, bb.x - 1), x1 = Math.min(W - 1, bb.x + bb.width + 1);
        int top = H, bot = -1;
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) if (m[y * W + x]) { top = Math.min(top, y); bot = Math.max(bot, y); }
        if (bot < 0) return;
        if (outline) {
            for (int y = y0 - 1; y <= y1 + 1; y++) for (int x = x0 - 1; x <= x1 + 1; x++) {
                if (!inside(x, y) || m[y * W + x]) continue;
                if (in(m, x - 1, y) || in(m, x + 1, y) || in(m, x, y - 1) || in(m, x, y + 1)) blend(x, y, INK, 0.78);
            }
        }
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            if (!m[y * W + x]) continue;
            double t = bot == top ? 0.5 : (y - top) / (double) (bot - top);
            int col = sh(c, 0.16 - 0.34 * t);
            boolean tl = !in(m, x - 1, y) || !in(m, x, y - 1);
            boolean br = !in(m, x + 1, y) || !in(m, x, y + 1);
            if (tl && !br) col = sh(col, 0.28);
            else if (br && !tl) col = sh(col, -0.3);
            set(x, y, col);
        }
    }
    static void F(Shape s, int c) {
        boolean[] m = M(s);
        for (int i = 0; i < W * H; i++) if (m[i]) px[i] = c & 0xFFFFFF;
    }
    static void A(Shape s, int c, double a) {
        boolean[] m = M(s);
        for (int i = 0; i < W * H; i++) if (m[i]) px[i] = mix(px[i], c, a);
    }

    // ================================================================== layout
    static int sx(int slot) { return 7 + 18 * (slot % 9); }
    static int sy(int slot) { return 17 + 18 * (slot / 9); }
    static int chestBottom() { return 17 + 18 * R; }
    static int invTop() { return 18 * R + 30; }

    static void begin(int rows, int acc) {
        R = rows;
        H = 114 + 18 * rows;
        px = new int[W * H];
        accent = acc;
        Arrays.fill(style, DECOR);
        Arrays.fill(tint, acc);
    }
    static void sock(int st, int... slots) { for (int s : slots) style[s] = st; }
    static void sockRange(int st, int from, int to) { for (int s = from; s <= to; s++) style[s] = st; }

    // ================================================================== the stone
    /** carved temple-stone blocks with a top-to-bottom gradient, faint jade veins and drifting qi mist */
    static void backdrop(int top, int bottom) {
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            double t = y / (double) (H - 1);
            int base = mix(top, bottom, t);
            int course = Math.floorDiv(y + 2, 9);
            int off = (course & 1) * 11;
            int bx = Math.floorMod(x + off, 22), by = Math.floorMod(y + 2, 9);
            double brick = hash(Math.floorDiv(x + off, 22), course, 7) - 0.5;
            int c = sh(base, brick * 0.12 + (hash(x, y, 3) - 0.5) * 0.06);
            if (by == 0 || bx == 0) c = sh(base, -0.34);
            else if (by == 1 || bx == 1) c = sh(c, 0.07);
            else if (by == 8 || bx == 21) c = sh(c, -0.1);
            double w1 = Math.sin(x * 0.07 + y * 0.05 + Math.sin(y * 0.09) * 1.6) * Math.sin(y * 0.11 - x * 0.03);
            c = mix(c, 0x6FE3B4, Math.pow(Math.max(0, w1), 6) * (1 - t * 0.6) * 0.14);
            double vein = Math.abs(Math.sin(x * 0.13 + Math.sin(y * 0.21 + x * 0.05) * 2.2 + y * 0.04));
            if (vein < 0.035 && by > 1 && bx > 1) c = mix(c, 0x3FCB8E, 0.22);
            if (hash(x, y, 41) > 0.9965) c = mix(c, 0xEDE3FF, 0.45);
            px[y * W + x] = c;
        }
    }

    /** soft slanted sun beams from the top of the chest part */
    static void rays(double k) {
        int yb = chestBottom();
        for (int y = 4; y < yb; y++) for (int x = 0; x < W; x++) {
            double ray = Math.pow(Math.max(0, Math.sin((x + y * 0.45) * 0.06 + 0.9)), 12);
            double fade = 1 - (y - 4) / (double) (yb - 4);
            if (ray > 0.01) blend(x, y, 0xFFF1CC, ray * fade * k);
        }
    }

    /** a mote of qi (was a bubble): soft jade glow, ivory core */
    static void bubble(double cx, double cy, double rad) {
        A(circ(cx, cy, rad + 0.5), JADE, 0.25);
        A(circ(cx, cy, Math.max(0.6, rad - 0.4)), JADE_HI, 0.5);
        set((int) Math.round(cx), (int) Math.round(cy), 0xFFFFF4);
    }

    /** a rounded recessed area: darker, inner shadow on the top-left, lit lip at the bottom-right */
    static void recess(int x0, int y0, int x1, int y1, int c, double k) {
        boolean[] m = M(rrect(x0, y0, x1 - x0 + 1, y1 - y0 + 1, 5));
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            if (!in(m, x, y)) continue;
            int col = mix(sh(get(x, y), -k), c, 0.16);
            if (!in(m, x - 1, y) || !in(m, x, y - 1)) col = sh(col, -0.35);
            else if (!in(m, x + 1, y) || !in(m, x, y + 1)) col = sh(col, 0.18);
            set(x, y, col);
        }
    }

    /** a 1px gold line around a box (x0..x1, y0..y1 are the line's own pixels), lit top-left, with a dark line outside */
    static void goldBox(int x0, int y0, int x1, int y1, boolean darkOutside) {
        if (darkOutside) {
            hline(x0 - 1, x1 + 1, y0 - 1, INK); hline(x0 - 1, x1 + 1, y1 + 1, INK);
            vline(x0 - 1, y0 - 1, y1 + 1, INK); vline(x1 + 1, y0 - 1, y1 + 1, INK);
        }
        hline(x0, x1, y0, GOLD_HI); vline(x0, y0, y1, GOLD);
        hline(x0, x1, y1, GOLD_LO); vline(x1, y0, y1, GOLD_MID);
        set(x0, y0, 0xFFF6D8); set(x1, y1, GOLD_LO);
    }

    /** a gold frame drawn on the outer rims of a block of slots (from..to, a rectangle of whole slots) */
    static void rimFrame(int from, int to) {
        int x0 = sx(from), y0 = sy(from), x1 = sx(to) + 17, y1 = sy(to) + 17;
        goldBox(x0, y0, x1, y1, false);
        set(x0 + 1, y0 + 1, mix(get(x0 + 1, y0 + 1), GOLD_HI, 0.5));
    }

    // ================================================================== slots
    static void socket(int slot) {
        int st = style[slot];
        if (st == DECOR) return;
        socketAt(sx(slot), sy(slot), st, tint[slot]);
    }

    static void socketAt(int x0, int y0, int st, int c) {
        if (st == BULB) { bulbSocket(x0, y0); return; }
        if (st == PORTRAIT) { portrait(x0, y0); return; }
        int tl, br, hi, lo, glow;
        double glowK = 0.1;
        switch (st) {
            case BUTTON -> { tl = 0x6A4612; br = 0xFFE08A; hi = 0x2B2048; lo = 0x150F28; glow = 0x5A4690; }
            case ACCENT -> { tl = sh(c, -0.66); br = sh(c, 0.28); hi = mix(0x2A1F4A, c, 0.2); lo = mix(0x150F2A, c, 0.1); glow = c; glowK = 0.14; }
            case TAB -> { tl = sh(c, -0.5); br = sh(c, 0.5); hi = mix(0x2A1F4A, c, 0.28); lo = mix(0x150F2A, c, 0.14); glow = c; glowK = 0.22; }
            case EQUIP -> { tl = GOLD_LO; br = GOLD_HI; hi = mix(0x241B3E, c, 0.34); lo = mix(0x120C22, c, 0.2); glow = c; glowK = 0.2; }
            case REEL -> { tl = 0x14082A; br = 0x8B6BD0; hi = 0x2C1950; lo = 0x150A2A; glow = 0x7A5AC8; }
            case PAYLINE -> { tl = 0x8A5A12; br = 0xFFF0B0; hi = 0x3B2266; lo = 0x1C0E36; glow = 0xFFD54F; glowK = 0.2; }
            case INV -> { tl = 0x08050F; br = 0x5E4C94; hi = 0x251C42; lo = 0x130E26; glow = 0x3E3070; }
            default -> { tl = 0x09060F; br = 0x7462AE; hi = 0x2A2048; lo = 0x150F2A; glow = 0x4A3A80; }
        }
        for (int dy = 0; dy < 18; dy++) for (int dx = 0; dx < 18; dx++) {
            int col;
            boolean topLeft = dx == 0 || dy == 0, botRight = dx == 17 || dy == 17;
            if (topLeft || botRight) {
                col = topLeft && !botRight ? tl : botRight && !topLeft ? br : mix(tl, br, 0.5);
            } else {
                double t = (dy - 1) / 15.0;
                col = mix(hi, lo, t);
                if (st == REEL || st == PAYLINE) col = mix(lo, hi, 1 - Math.abs(t - 0.45) * 1.9);   // a drum
                double d = Math.hypot(dx - 8.5, dy - 8.5);
                col = mix(col, glow, glowK * Math.max(0, 1 - d / 9));
                if (((dx * 3 + dy * 5) % 11) == 0) col = sh(col, -0.05);
                if (dx == 1 || dy == 1) col = sh(col, -0.3);
                else if (dx == 16 || dy == 16) col = sh(col, 0.05);
            }
            set(x0 + dx, y0 + dy, col);
        }
        if (st == BUTTON || st == EQUIP || st == PAYLINE) {           // little gold corners
            set(x0, y0, GOLD_MID); set(x0 + 17, y0, GOLD_HI); set(x0, y0 + 17, GOLD_HI); set(x0 + 17, y0 + 17, 0xFFF6D8);
        }
        if (st == TAB) {                                               // a soft glow around the tab
            for (int k = -1; k <= 18; k++) {
                blend(x0 + k, y0 - 1, c, 0.35); blend(x0 + k, y0 + 18, c, 0.35);
                blend(x0 - 1, y0 + k, c, 0.35); blend(x0 + 18, y0 + k, c, 0.35);
            }
        }
    }

    /** an unlit lamp (the perk reel's chasing lights light up over it) */
    static void bulbSocket(int x0, int y0) {
        double cx = x0 + 8.5, cy = y0 + 8.5;
        A(circ(cx + 0.7, cy + 1.2, 6.6), INK, 0.45);
        boolean[] brass = M(ring(cx, cy, 6.6, 4.9));
        for (int y = y0; y < y0 + 18; y++) for (int x = x0; x < x0 + 18; x++) {
            if (!in(brass, x, y)) continue;
            double light = Math.cos(Math.atan2(y + 0.5 - cy, x + 0.5 - cx) - Math.toRadians(-135));
            set(x, y, sh(0xC7993A, 0.25 * light));
        }
        boolean[] glass = M(circ(cx, cy, 4.9));
        for (int y = y0; y < y0 + 18; y++) for (int x = x0; x < x0 + 18; x++) {
            if (!in(glass, x, y)) continue;
            double d = Math.hypot(x + 0.5 - (cx - 1.5), y + 0.5 - (cy - 1.5));
            set(x, y, mix(0x3A2E55, 0x1B1430, d / 6.5));
        }
        set((int) cx - 2, (int) cy - 2, 0x9E8CC4);
        set((int) cx - 1, (int) cy - 3, 0x7C6AA6);
    }

    /** a round gold medallion socket (the player's head, the ring info) */
    static void portrait(int x0, int y0) {
        double cx = x0 + 9, cy = y0 + 9;
        A(circ(cx + 0.6, cy + 1, 10.2), INK, 0.5);
        boolean[] rim = M(ring(cx, cy, 10, 8.2));
        boolean[] in = M(circ(cx, cy, 8.2));
        for (int y = y0 - 3; y < y0 + 21; y++) for (int x = x0 - 3; x < x0 + 21; x++) {
            double dx = x + 0.5 - cx, dy = y + 0.5 - cy;
            if (in(rim, x, y)) {
                double light = Math.cos(Math.atan2(dy, dx) - Math.toRadians(-135));
                set(x, y, sh(GOLD, 0.3 * light));
            } else if (in(in, x, y)) {
                double d = Math.hypot(dx, dy);
                int col = mix(0x2E2152, 0x100B20, d / 8.2);
                if (d > 7.2) col = sh(col, -0.3);
                set(x, y, col);
            }
        }
        // jade beads at the four points
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(45 + k * 90);
            int qx = (int) Math.round(cx + Math.cos(a) * 9.1 - 0.5), qy = (int) Math.round(cy + Math.sin(a) * 9.1 - 0.5);
            set(qx, qy, JADE_HI);
        }
    }

    // ================================================================== decor slots
    static void decorTile(int slot, int sym, int c) {
        int x0 = sx(slot), y0 = sy(slot);
        boolean[] m = M(rrect(x0 + 1, y0 + 1, 16, 16, 6));
        for (int y = y0; y < y0 + 18; y++) for (int x = x0; x < x0 + 18; x++) {
            if (!in(m, x, y)) continue;
            int col = mix(sh(get(x, y), -0.32), c, 0.07);
            if (!in(m, x - 1, y) || !in(m, x, y - 1)) col = sh(col, -0.3);
            else if (!in(m, x + 1, y) || !in(m, x, y + 1)) col = sh(col, 0.16);
            set(x, y, col);
        }
        engrave(sym, x0, y0, c);
    }

    static Shape symbol(int sym) {
        double w = 1.15;
        return switch (sym) {
            // a jian: point, blade with a ridge, guard, grip and pommel
            case TRIDENT -> add(poly(9, 2.2, 10.3, 4.6, 7.7, 4.6), line(9, 4, 9, 11, 2.0), line(5.6, 11.6, 12.4, 11.6, w),
                    line(9, 12, 9, 14.6, w), circ(9, 15.4, 1.0));
            // a lotus: three petals up, two out, on a short base
            case SHELL -> add(outline(poly(9, 3, 11, 8, 9, 12.5, 7, 8), w),
                    outline(poly(4.2, 6.2, 8.4, 9.2, 8.6, 12.6, 4.6, 10.6), w),
                    outline(poly(13.8, 6.2, 9.6, 9.2, 9.4, 12.6, 13.4, 10.6), w),
                    line(4.5, 13.6, 13.5, 13.6, w));
            case STAR -> outline(star(9, 9.2, 5, 5.8, 2.5, -90), w);
            // an auspicious cloud: two curls on a base line
            case WAVE -> add(arc(6.5, 9, 2.6, 200, -270, w), arc(11.5, 8, 3.2, 200, -260, w), line(3, 12.5, 15, 12.5, w),
                    arc(9, 12.5, 1.6, 180, 180, w));
            case PEARL -> add(ring(9, 9, 4.4, 1.8), circ(7.4, 7.2, 0.6));
            case RING -> add(ring(9, 10.5, 4.6, 3.4), poly(9, 3, 11, 5.2, 9, 7, 7, 5.2));
            // a cut gem: outline, the girdle and two facet lines (a clover was tried, but blurs into a blob at this size)
            case GEM -> add(outline(poly(3.5, 7.5, 6.5, 3.8, 11.5, 3.8, 14.5, 7.5, 9, 14.5), w), line(3.8, 7.5, 14.2, 7.5, w),
                    line(7.4, 4.2, 9, 14, w), line(10.6, 4.2, 9, 14, w));
            case PAW -> add(circ(9, 11.5, 2.8), circ(5.2, 7.8, 1.3), circ(7.6, 5.4, 1.3), circ(10.4, 5.4, 1.3), circ(12.8, 7.8, 1.3));
            case TICKET -> add(outline(sub(rrect(3, 5.5, 12, 7.5, 2), circ(3, 9.2, 1.6), circ(15, 9.2, 1.6)), w), line(11, 6.5, 11, 12, 0.9));
            default -> add(ring(9, 9, 5.6, 4.6), line(9, 2.5, 9, 15.5, w), line(2.5, 9, 15.5, 9, w));
        };
    }

    /** carves a symbol into the stone: a dark groove offset down-right, the light face on top */
    static void engrave(int sym, int x0, int y0, int c) {
        Shape s = mv(symbol(sym), x0, y0);
        boolean[] face = M(s), groove = M(mv(s, 1, 1));
        for (int y = y0; y < y0 + 18; y++) for (int x = x0; x < x0 + 18; x++) {
            if (in(face, x, y)) set(x, y, mix(sh(get(x, y), 0.35), c, 0.55));
            else if (in(groove, x, y)) set(x, y, sh(get(x, y), -0.45));
        }
    }

    // ================================================================== frame, banner, inventory part
    static void border() {
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int d = Math.min(Math.min(x, y), Math.min(W - 1 - x, H - 1 - y));
            if (d > 3) continue;
            boolean tl = (x == d || y == d) && W - 1 - x != d && H - 1 - y != d;
            int col = switch (d) {
                case 0 -> INK;
                case 1 -> tl ? GOLD_HI : GOLD_MID;
                case 2 -> tl ? GOLD : GOLD_LO;
                default -> 0x0E0A1C;
            };
            set(x, y, col);
        }
        // jade beads in the corners
        int[][] corners = {{5, 5}, {W - 6, 5}, {5, H - 6}, {W - 6, H - 6}};
        for (int[] c : corners) {
            P(circ(c[0] + 0.5, c[1] + 0.5, 2.2), JADE);
            set(c[0] - 1, c[1] - 1, JADE_HI);
        }
    }

    static int textWidth(String s, boolean bold) {
        int w = 0;
        for (char ch : s.toCharArray()) {
            int a = switch (ch) {
                case ' ' -> 4;
                case '!', '.', ',', ':', ';', '|', 'i', '\'' -> 2;
                case 'l', '`' -> 3;
                case 'I', 't', '[', ']', '(', ')', '{', '}', '"', '*' -> 4;
                case 'f', 'k', '<', '>' -> 5;
                case '@', '~' -> 7;
                default -> 6;
            };
            w += a + (bold ? 1 : 0);
        }
        return w;
    }

    /** the title plaque, wide enough for the longest title this menu shows (the text itself is the font's, drawn by the game) */
    static void banner(String... titles) {
        int w = 0;
        for (String t : titles) w = Math.max(w, textWidth(t, true));
        int half = Math.min(80, w / 2 + 10);
        int cx = 88, x0 = cx - half, x1 = cx + half;
        // ribbon tails out to the frame
        for (int x = 6; x <= 169; x++) {
            if (x > x0 - 6 && x < x1 + 6) continue;
            set(x, 9, sh(GOLD, -0.1)); set(x, 10, GOLD_LO);
            if (x % 6 == 0) { set(x, 8, GOLD_HI); set(x, 11, GOLD_LO); }
        }
        Shape body = poly(x0 - 4, 9.5, x0 + 3, 2.5, x1 - 2, 2.5, x1 + 5, 9.5, x1 - 2, 16.5, x0 + 3, 16.5);
        boolean[] m = M(body);
        for (int y = 0; y < 18; y++) for (int x = 0; x < W; x++) {
            if (!in(m, x, y)) {
                if (in(m, x - 1, y) || in(m, x + 1, y) || in(m, x, y - 1) || in(m, x, y + 1)) set(x, y, INK);
                continue;
            }
            boolean edge = !in(m, x - 1, y) || !in(m, x + 1, y) || !in(m, x, y - 1) || !in(m, x, y + 1);
            boolean edge2 = !in(m, x - 2, y) || !in(m, x + 2, y) || !in(m, x, y - 2) || !in(m, x, y + 2);
            int col;
            if (edge) col = y < 9 || x < x0 ? GOLD_HI : GOLD_LO;
            else if (edge2) col = y < 9 ? GOLD : GOLD_MID;
            else {
                double t = (y - 4) / 11.0;
                col = mix(mix(0x2A1856, accent, 0.1), mix(0x100A20, accent, 0.06), t);
                if (((x + y * 2) % 7) == 0) col = sh(col, -0.08);
                if (y == 4) col = sh(col, 0.12);
            }
            set(x, y, col);
        }
        // a jade bead at each point of the plaque
        P(circ(x0 - 7.5, 9.5, 2.3), JADE);
        P(circ(x1 + 8.5, 9.5, 2.3), JADE);
        set(x0 - 9, 8, JADE_HI);
        set(x1 + 7, 8, JADE_HI);
    }

    /** the ledge between the menu and your inventory, with an ivory plaque for the game's "Inventory" label */
    static void inventoryPart(int sockColour) {
        int yb = chestBottom(), it = invTop();
        hline(4, W - 5, yb, INK);
        hline(4, W - 5, yb + 1, GOLD);
        hline(4, W - 5, yb + 2, GOLD_LO);
        // the plaque (the label is at x 8, y rows*18 + 20, in dark grey)
        Shape plaque = poly(4, yb + 2.5, 70, yb + 2.5, 76, yb + 7, 70, yb + 11.5, 4, yb + 11.5);
        boolean[] m = M(plaque);
        for (int y = yb + 2; y <= yb + 12; y++) for (int x = 3; x <= 78; x++) {
            if (!in(m, x, y)) {
                if (in(m, x - 1, y) || in(m, x + 1, y) || in(m, x, y - 1) || in(m, x, y + 1)) set(x, y, INK);
                continue;
            }
            boolean edge = !in(m, x - 1, y) || !in(m, x + 1, y) || !in(m, x, y - 1) || !in(m, x, y + 1);
            double t = (y - yb - 3) / 8.0;
            int col = edge ? (y <= yb + 6 ? GOLD_HI : GOLD_MID) : mix(0xF6EEDD, 0xD8C8A6, t);
            if (!edge && ((x * 7 + y * 3) % 13) == 0) col = sh(col, -0.04);
            set(x, y, col);
        }
        // a flowing ribbon of qi along the rest of the ledge, with motes
        for (int x = 80; x <= W - 6; x++) {
            double w1 = Math.sin(x * 0.21) * 1.4;
            int y = (int) Math.round(yb + 7 + w1);
            set(x, y, mix(JADE, accent, 0.25));
            set(x, y + 1, sh(mix(JADE, accent, 0.25), -0.5));
            if (Math.floorMod(x, 17) == 5) bubble(x + 0.5, yb + 4.5 + (x % 3), 1.3);
        }
        // the inventory and hotbar sockets
        for (int row = 0; row < 3; row++) for (int c = 0; c < 9; c++) socketAt(7 + 18 * c, it + 18 * row, INV, sockColour);
        hline(6, W - 7, it + 55, GOLD_MID);
        hline(6, W - 7, it + 56, GOLD_LO);
        for (int c = 0; c < 9; c++) socketAt(7 + 18 * c, it + 58, INV, sockColour);
    }

    /** the game's chest silhouette: the corners it leaves out are left out here too */
    static int alpha(int x, int y) {
        if (y == 0 && (x <= 1 || x >= W - 3)) return 0;
        if (y == 1 && (x == 0 || x >= W - 2)) return 0;
        if (y == 2 && x == W - 1) return 0;
        if (y == H - 3 && x == 0) return 0;
        if (y == H - 2 && (x <= 1 || x == W - 1)) return 0;
        if (y == H - 1 && (x <= 2 || x >= W - 2)) return 0;
        return 255;
    }

    static void sockets() { for (int s = 0; s < 9 * R; s++) socket(s); }

    // ================================================================== the menus
    static void perks() {
        begin(5, 0xB388FF);
        backdrop(mix(DEEP_TOP, accent, 0.14), mix(DEEP_BOTTOM, accent, 0.08));
        // the slot machine cabinet over the top three rows
        boolean[] cab = M(rrect(4, 16, 168, 56, 8));
        for (int y = 16; y < 72; y++) for (int x = 4; x < 172; x++) {
            if (!in(cab, x, y)) continue;
            double t = (y - 16) / 55.0;
            int col = mix(0x2F1A55, 0x150A2C, t);
            if (((x / 4 + y / 4) % 2) == 0) col = sh(col, 0.04);
            if (!in(cab, x - 1, y) || !in(cab, x, y - 1)) col = GOLD;
            else if (!in(cab, x + 1, y) || !in(cab, x, y + 1)) col = GOLD_LO;
            set(x, y, col);
        }
        for (int[] rv : new int[][]{{8, 20}, {167, 20}, {8, 67}, {167, 67}}) { set(rv[0], rv[1], GOLD_HI); set(rv[0] + 1, rv[1] + 1, GOLD_LO); }
        sock(BULB, 0, 1, 2, 3, 5, 6, 7, 8, 9, 17, 18, 19, 21, 23, 25, 26);
        sockRange(REEL, 10, 16);
        sock(PAYLINE, 13);
        sock(BUTTON, 4, 20, 24, 31, 33, 36, 44);
        sock(ACCENT, 22);
        sock(EQUIP, 39, 40, 41);
        tint[39] = tint[40] = tint[41] = 0x7C4DFF;
        int[][] decor = {{27, TRIDENT}, {28, STAR}, {29, GEM}, {30, STAR}, {32, GEM}, {34, STAR}, {35, TRIDENT},
                {37, PEARL}, {38, TICKET}, {42, TICKET}, {43, PEARL}};
        for (int[] d : decor) decorTile(d[0], d[1], d[1] == TICKET ? 0xFFD54F : accent);
        sockets();
        goldBox(24, 34, 151, 53, true);                 // the reel window
        rimFrame(39, 41);                               // the ticket counter
        border();
        banner("Pickaxe Perks", "Hoe Perks", "Fishing Rod Perks");
        inventoryPart(accent);
    }

    static void enchants() {
        begin(6, CELESTIAL);
        backdrop(mix(DEEP_TOP, accent, 0.1), DEEP_BOTTOM);
        rays(0.22);
        // row 0: the tool tabs on a gold chain
        for (int x = 8; x <= 167; x++) {
            int k = Math.floorMod(x - 8, 6);
            int y = 26;
            if (k < 4) { set(x, y - 1, GOLD_HI); set(x, y + 1, GOLD_LO); if (k == 0 || k == 3) set(x, y, GOLD_MID); }
            else { set(x, y, GOLD); set(x, y + 1, GOLD_LO); }
        }
        for (int s : new int[]{2, 3, 5, 6}) P(circ(sx(s) + 9, 26, 2.4), JADE);
        decorTile(0, TRIDENT, accent);
        decorTile(8, TRIDENT, accent);
        // row 1: the tier rail
        recess(41, 33, 152, 54, accent, 0.25);
        decorTile(9, WAVE, accent);
        decorTile(10, SHELL, accent);
        decorTile(17, SHELL, accent);
        // rows 2-3: the rune panel between two columns
        recess(24, 52, 151, 89, accent, 0.3);
        A(ring(88, 71, 30, 28.8), mix(accent, 0xFFFFFF, 0.3), 0.5);
        A(ring(88, 71, 20, 19), mix(accent, 0xFFFFFF, 0.3), 0.35);
        for (int s : new int[]{19, 25, 28, 34}) decorTile(s, RUNE, 0xD9C6FF);
        column(7, 53, 88);
        column(W - 25, 53, 88);
        for (int s : new int[]{36, 37, 39, 41, 43, 44}) decorTile(s, s == 36 || s == 44 ? SHELL : PEARL, accent);
        // row 5: the sea floor
        seabed(chestBottom() - 18, chestBottom() - 1, 0);
        sock(TAB, 1, 4, 7);
        sockRange(NORMAL, 11, 15);
        sock(BUTTON, 16, 38, 40, 42, 49);
        tint[16] = 0xFFD54F;
        for (int s : new int[]{20, 21, 22, 23, 24, 29, 30, 31, 32, 33}) { style[s] = ACCENT; tint[s] = CELESTIAL; }
        sockets();
        goldBox(42, 34, 151, 53, true);                 // tier rail
        border();
        banner("Enchants");
        inventoryPart(accent);
    }

    /** an ivory temple pillar with a jade inlay, across two slot rows (x0..x0+17) */
    static void column(int x0, int y0, int y1) {
        int stone = 0xE3D6B8;
        P(rect(x0 + 2, y0 + 1, 14, 3), stone);
        P(rect(x0 + 4, y0 + 4, 10, y1 - y0 - 8), sh(stone, -0.08));
        for (int k = 0; k < 3; k++) vline(x0 + 6 + k * 3, y0 + 6, y1 - 6, sh(stone, -0.35));
        P(rect(x0 + 2, y1 - 4, 14, 3), stone);
        P(circ(x0 + 9, y0 + 2.5, 1.6), GOLD);
        A(rect(x0 + 8, y0 + 6, 2, y1 - y0 - 12), JADE, 0.55);
    }

    /** a strip of ground: 0 = moss and bamboo, 1 = rocks with ore, 2 = soil and young rice, 3 = a lotus pond */
    static void seabed(int y0, int y1, int kind) {
        for (int y = y0; y <= y1; y++) for (int x = 4; x < W - 4; x++) {
            double hgt = y1 - 6 + Math.sin(x * 0.11) * 2 + Math.sin(x * 0.31) * 1;
            if (y < hgt) continue;
            int sand = kind == 1 ? 0x5A5068 : kind == 3 ? 0x2F5F7A : kind == 2 ? 0x8A6A44 : 0x5E7A46;
            int col = sh(sand, -0.35 - (y - hgt) * 0.04 + (hash(x, y, 9) - 0.5) * 0.12);
            if (y < hgt + 1) col = sh(sand, -0.05);
            set(x, y, col);
        }
        Random rnd = new Random(kind * 31 + y0);
        for (int k = 0; k < 14; k++) {
            int x = 8 + rnd.nextInt(W - 16);
            switch (kind) {
                case 1 -> {
                    P(poly(x, y1 - 1, x + 2, y1 - 6, x + 6, y1 - 7, x + 9, y1 - 3, x + 9, y1 - 1), 0x6A607A);
                    int[] ore = {0x3FCB8E, 0xFFD54F, 0xA57BFF, 0xF4EBD9};
                    set(x + 4, y1 - 4, ore[k % 4]); set(x + 6, y1 - 3, sh(ore[k % 4], 0.4));
                }
                case 3 -> {                                       // lotus pads, some with a flower
                    P(new Ellipse2D.Double(x - 3, y1 - 3.5, 7, 2.5), 0x3E9A5E);
                    if (k % 3 == 0) P(add(poly(x + 0.5, y1 - 8, x + 2, y1 - 4.5, x - 1, y1 - 4.5),
                            poly(x - 2, y1 - 6.5, x + 0.5, y1 - 4.5, x - 2, y1 - 4.2), poly(x + 3, y1 - 6.5, x + 0.5, y1 - 4.5, x + 3, y1 - 4.2)), 0xF6B6CF);
                }
                default -> {
                    if (kind == 2) {                              // young rice
                        P(add(quad(1.1, x, y1, x - 2, y1 - 5, x - 1, y1 - 9), quad(1.1, x + 1, y1, x + 3, y1 - 4, x + 3, y1 - 8)), 0x8BD36A);
                    } else {                                      // a bamboo stalk with nodes and a leaf
                        int top = y1 - 9 - (k % 3) * 2;
                        P(line(x, y1, x, top, 1.6), 0x4FA866);
                        for (int ny = y1 - 3; ny > top; ny -= 3) set(x, ny, 0x2E6B3E);
                        P(quad(1.0, x, top + 2, x + 3, top, x + 5, top + 1), 0x6CCB7A);
                    }
                }
            }
        }
        for (int k = 0; k < 4; k++) {
            int x = 14 + rnd.nextInt(W - 28);
            P(circ(x + 2.5, y1 - 2, 1.3), 0xF6B6CF);   // fallen blossoms
        }
        for (int k = 0; k < 5; k++) bubble(10 + rnd.nextInt(W - 20) + 0.5, y0 + 3 + rnd.nextInt(5) + 0.5, 1.2 + rnd.nextInt(2) * 0.6);
    }

    static final int CAT_TRAVEL = 0x5EE6B0, CAT_ISLAND = 0x3DDC84, CAT_TOOL = 0xB388FF, CAT_PROGRESS = 0xFFC83D,
            CAT_SHOP = 0xFF8A3D, CAT_STYLE = 0xFF6FB0, CAT_HELP = 0x90A4AE, CAT_RINGS = 0xE879F9;

    /** the compass menu: one lane per category row, in the row's colour */
    static void mainMenu(int page) {
        begin(6, 0x5EE6B0);
        backdrop(mix(DEEP_TOP, accent, 0.08), DEEP_BOTTOM);
        rays(0.18);
        int[] cols = page == 0 ? new int[]{CAT_TRAVEL, CAT_ISLAND, CAT_TOOL, CAT_PROGRESS} : new int[]{CAT_SHOP, CAT_STYLE, CAT_HELP, CAT_RINGS};
        int[][] buttons = page == 0
                ? new int[][]{{10, 16}, {19, 25}, {28, 34}, {37, 43}}
                : new int[][]{{10, 16}, {20, 24}, {29, 33}, {39, 41}};
        for (int r = 0; r < 4; r++) {
            int y0 = sy(9 * (r + 1));
            int c = cols[r];
            for (int y = y0; y < y0 + 18; y++) for (int x = 4; x < W - 4; x++) blend(x, y, c, 0.16);
            hline(4, W - 5, y0, sh(c, -0.2));
            hline(4, W - 5, y0 + 17, sh(c, -0.55));
            int row = 9 * (r + 1);
            style[row] = ACCENT; tint[row] = c;
            style[row + 8] = ACCENT; tint[row + 8] = c;
            for (int s = row + 1; s <= row + 7; s++) {
                if (s >= buttons[r][0] && s <= buttons[r][1]) { style[s] = ACCENT; tint[s] = c; }
                else decorTile(s, r % 2 == 0 ? SHELL : WAVE, c);
            }
        }
        int[] top = {TRIDENT, SHELL, STAR, PEARL, PEARL, STAR, SHELL, TRIDENT};
        for (int k = 0, s = 0; s < 9; s++) if (s != 4) decorTile(s, top[k++], accent);
        style[4] = PORTRAIT;
        int[] bottom = page == 0 ? new int[]{48, 49, 50, 53} : new int[]{45, 48, 49, 50};
        for (int s = 45; s < 54; s++) {
            boolean b = false;
            for (int q : bottom) b |= q == s;
            if (b) style[s] = BUTTON;
            else decorTile(s, s == 47 || s == 51 ? PEARL : WAVE, accent);
        }
        sockets();
        border();
        banner("AscendingGens");
        inventoryPart(accent);
    }

    static void pets() {
        begin(6, 0x69F0AE);
        backdrop(mix(DEEP_TOP, 0x3FCB8E, 0.12), mix(DEEP_BOTTOM, 0x3FCB8E, 0.05));
        rays(0.2);
        for (int s = 0; s < 36; s++) { style[s] = ACCENT; tint[s] = 0x3FCB8E; }
        style[36] = BUTTON;
        sockRange(EQUIP, 37, 44);
        sockRange(BUTTON, 45, 53);
        sockets();
        rimFrame(37, 44);
        border();
        banner("Your Pets");
        inventoryPart(0x3FCB8E);
        // paw prints along the ledge
        int yb = chestBottom();
        for (int k = 0; k < 4; k++) {
            int x = 96 + k * 18, y = yb + 4 + (k % 2) * 3;
            A(add(circ(x, y + 2, 1.6), circ(x - 2, y - 0.5, 0.8), circ(x, y - 1.5, 0.8), circ(x + 2, y - 0.5, 0.8)), 0xB9FBD5, 0.5);
        }
    }

    static void rings(int shown) {
        begin(6, 0xE879F9);
        backdrop(mix(DEEP_TOP, accent, 0.12), mix(DEEP_BOTTOM, accent, 0.06));
        rays(0.18);
        int start = 9 + (9 - shown) / 2;
        int[] top = {RING, PEARL, STAR, RING, RING, STAR, PEARL, RING};
        for (int k = 0, s = 0; s < 9; s++) if (s != 4) decorTile(s, top[k++], 0xFFD54F);
        style[4] = PORTRAIT;
        for (int s = 9; s < 18; s++) {
            if (s >= start && s < start + shown) style[s] = EQUIP;
            else decorTile(s, PEARL, accent);
        }
        for (int s = 18; s < 45; s++) { style[s] = ACCENT; tint[s] = 0xB05CE0; }
        sockRange(BUTTON, 45, 53);
        sockets();
        if (shown > 0) {
            int x0 = sx(start), x1 = sx(start + shown - 1) + 17, y0 = sy(9);
            goldBox(x0 - 1, y0 - 1, x1 + 1, y0 + 18, true);
        }
        border();
        banner("Your Rings");
        inventoryPart(0xB05CE0);
    }

    static void selector(String mode) {
        int acc = switch (mode) { case "ore" -> 0xE2B048; case "crop" -> 0x9CCC65; default -> 0x5EE6B0; };
        begin(6, acc);
        backdrop(mix(0x4A3780, acc, 0.15), 0x120C24);
        rays(0.3);
        seabed(chestBottom() - 18, chestBottom() - 1, switch (mode) { case "ore" -> 1; case "crop" -> 2; default -> 3; });
        sockRange(NORMAL, 0, 44);
        sock(BUTTON, 45);
        style[49] = ACCENT;
        tint[49] = 0xFFD54F;
        sockets();
        border();
        banner("Ore Selector", "Crop Selector", "Fish Selector");
        inventoryPart(acc);
    }

    // ================================================================== output
    record Skin(String key, Runnable paint) {}

    public static void main(String[] a) throws Exception {
        Path work = Path.of(a[0]);
        Path gens = Path.of(a[1]);
        Path preview = null;
        for (int i = 2; i < a.length; i++) if (a[i].equals("--preview")) preview = Path.of(a[++i]);

        List<Skin> skins = new ArrayList<>();
        skins.add(new Skin("perks", GuiGen::perks));
        skins.add(new Skin("enchants", GuiGen::enchants));
        skins.add(new Skin("main_1", () -> mainMenu(0)));
        skins.add(new Skin("main_2", () -> mainMenu(1)));
        skins.add(new Skin("pets", GuiGen::pets));
        for (int n = 1; n <= 9; n++) {
            final int shown = n;
            skins.add(new Skin("rings_" + n, () -> rings(shown)));
        }
        for (String m : List.of("ore", "crop", "fish")) skins.add(new Skin("selector_" + m, () -> selector(m)));

        Path tex = work.resolve("assets/abyssal/textures/font/gui");
        Path font = work.resolve("assets/abyssal/font");
        Files.createDirectories(tex);
        Files.createDirectories(font);
        StringBuilder providers = new StringBuilder();
        // spaces: \uF801.. move left 1, 2, 4 ... 128 px; \uF811.. move right
        providers.append("{\"type\":\"space\",\"advances\":{");
        for (int k = 0; k < 8; k++) {
            if (k > 0) providers.append(',');
            providers.append(String.format("\"\\uf8%02x\":%d,\"\\uf8%02x\":%d", 1 + k, -(1 << k), 0x11 + k, 1 << k));
        }
        providers.append("}}");
        StringBuilder yml = new StringBuilder("# 44: the textured menu backgrounds in the pack (font abyssal:gui), written by resourcepack/icons/GuiGen.java.\n"
                + "# skin -> the glyph's code point. Don't edit: rebuild the pack instead.\nskins:\n");
        int code = 0xE100;
        Map<String, BufferedImage> made = new LinkedHashMap<>();
        for (Skin s : skins) {
            s.paint().run();
            BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) img.setRGB(x, y, (alpha(x, y) << 24) | px[y * W + x]);
            ImageIO.write(img, "png", tex.resolve(s.key() + ".png").toFile());
            providers.append(String.format(",{\"type\":\"bitmap\",\"file\":\"abyssal:font/gui/%s.png\",\"ascent\":13,\"height\":%d,\"chars\":[\"\\u%04x\"]}",
                    s.key(), H, code));
            yml.append("  ").append(s.key()).append(": \"").append(String.format("%04X", code)).append("\"\n");
            made.put(s.key(), img);
            code++;
        }
        Files.writeString(font.resolve("gui.json"), "{\"providers\":[" + providers + "]}", StandardCharsets.UTF_8);
        Files.writeString(gens.resolve("src/main/resources/gui-skins.yml"), yml.toString(), StandardCharsets.UTF_8);
        System.out.println("Menus: " + skins.size() + " textured backgrounds (font abyssal:gui, \\uE100-\\u" + Integer.toHexString(code - 1).toUpperCase() + ")");

        if (preview != null) {
            Files.createDirectories(preview);
            for (var e : made.entrySet()) {
                if (e.getKey().startsWith("rings_") && !e.getKey().equals("rings_5")) continue;
                BufferedImage src = e.getValue();
                int z = 3;
                BufferedImage big = new BufferedImage(src.getWidth() * z, src.getHeight() * z, BufferedImage.TYPE_INT_ARGB);
                Graphics2D gr = big.createGraphics();
                gr.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                gr.drawImage(src, 0, 0, big.getWidth(), big.getHeight(), null);
                gr.dispose();
                ImageIO.write(big, "png", preview.resolve("gui_" + e.getKey() + ".png").toFile());
            }
        }
    }
}
