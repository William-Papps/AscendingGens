import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.*;

/**
 * 19B: detailed 32x32 pixel-art icons for every enchant (a medallion: tier rim + type field + its own symbol), every
 * perk (a rarity card), every ability (a glowing hex badge) and the perk-roll menu (tickets, lever, reel lights,
 * pointers). Shapes are rasterised without anti-aliasing, then each part is shaded (top-left light, bottom-right
 * shadow, top-to-bottom gradient), outlined and given a drop shadow, so they read as hand-made pixel art.
 * Tier V enchants, Universal/Legendary perks and abilities are animated (.png.mcmeta).
 *
 * Usage: java IconGen.java <pack work dir> <Gens project dir> [--preview <dir>]
 * Writes assets/abyssal/{textures/item,models/item,items}/ench_<id>, perk_<id>, ability_<id>, perkui_<name>.
 */
public class IconGen {

    static final int S = 32;

    // ================================================================== canvas
    static int[] bg = new int[S * S];        // background (ARGB)
    static int[] gl = new int[S * S];        // glyph colours
    static boolean[] G = new boolean[S * S]; // glyph coverage
    static List<int[]> sparks = new ArrayList<>();
    static int auraColor = -1;
    static double auraStrength = 0;
    static int frame = 0, frames = 1;

    static void clearGlyph() {
        Arrays.fill(gl, 0);
        Arrays.fill(G, false);
        sparks.clear();
        auraColor = -1;
        auraStrength = 0;
    }

    // ================================================================== colour helpers
    static int r(int c) { return (c >> 16) & 255; }
    static int g(int c) { return (c >> 8) & 255; }
    static int b(int c) { return c & 255; }
    static int rgb(double r, double g, double b) {
        return 0xFF000000 | (cl(r) << 16) | (cl(g) << 8) | cl(b);
    }
    static int cl(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
    static int mix(int a, int b, double t) {
        return rgb(r(a) + (r(b) - r(a)) * t, g(a) + (g(b) - g(a)) * t, b(a) + (b(b) - b(a)) * t);
    }
    /** k > 0 lightens toward a warm white, k < 0 darkens toward a cool near-black. */
    static int sh(int c, double k) {
        return k >= 0 ? mix(c, 0xFFFFF8, Math.min(1, k)) : mix(c, 0x0B0D16, Math.min(1, -k));
    }
    static int hsv(double h, double s, double v) {
        return Color.HSBtoRGB((float) (((h % 1) + 1) % 1), (float) s, (float) v) | 0xFF000000;
    }

    // ================================================================== shapes
    static Shape circ(double cx, double cy, double rad) { return new Ellipse2D.Double(cx - rad, cy - rad, rad * 2, rad * 2); }
    static Shape ell(double cx, double cy, double rx, double ry) { return new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2); }
    static Shape ell(double cx, double cy, double rx, double ry, double deg) { return rot(ell(cx, cy, rx, ry), deg, cx, cy); }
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
    static Shape lineB(double x0, double y0, double x1, double y1, double w) {
        return new BasicStroke((float) w, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER).createStrokedShape(new Line2D.Double(x0, y0, x1, y1));
    }
    static Shape quad(double w, double x0, double y0, double cx, double cy, double x1, double y1) {
        return new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(new QuadCurve2D.Double(x0, y0, cx, cy, x1, y1));
    }
    static Shape cubic(double w, double x0, double y0, double c1x, double c1y, double c2x, double c2y, double x1, double y1) {
        return new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                .createStrokedShape(new CubicCurve2D.Double(x0, y0, c1x, c1y, c2x, c2y, x1, y1));
    }
    /** a stroked arc (degrees, 0 = east, counter-clockwise like Java2D) */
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
    static Shape add(Shape... s) {
        Area a = new Area();
        for (Shape x : s) a.add(new Area(x));
        return a;
    }
    static Shape sub(Shape a, Shape... b) {
        Area r = new Area(a);
        for (Shape x : b) r.subtract(new Area(x));
        return r;
    }
    static Shape and(Shape a, Shape b) {
        Area r = new Area(a);
        r.intersect(new Area(b));
        return r;
    }
    static Shape rot(Shape s, double deg, double cx, double cy) {
        return AffineTransform.getRotateInstance(Math.toRadians(deg), cx, cy).createTransformedShape(s);
    }
    static Shape mv(Shape s, double dx, double dy) {
        return AffineTransform.getTranslateInstance(dx, dy).createTransformedShape(s);
    }
    static Shape scl(Shape s, double k) {
        AffineTransform t = new AffineTransform();
        t.translate(16, 16);
        t.scale(k, k);
        t.translate(-16, -16);
        return t.createTransformedShape(s);
    }
    /** a tapered tube along a cubic curve, radius r0 -> r1 */
    static Shape tube(double r0, double r1, double... p) {
        Area a = new Area();
        int n = 40;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, u = 1 - t;
            double x = u * u * u * p[0] + 3 * u * u * t * p[2] + 3 * u * t * t * p[4] + t * t * t * p[6];
            double y = u * u * u * p[1] + 3 * u * u * t * p[3] + 3 * u * t * t * p[5] + t * t * t * p[7];
            a.add(new Area(circ(x, y, r0 + (r1 - r0) * t)));
        }
        return a;
    }
    static double[] bez(double t, double... p) {
        double u = 1 - t;
        return new double[]{u * u * u * p[0] + 3 * u * u * t * p[2] + 3 * u * t * t * p[4] + t * t * t * p[6],
                u * u * u * p[1] + 3 * u * u * t * p[3] + 3 * u * t * t * p[5] + t * t * t * p[7]};
    }

    // ================================================================== rasterising
    /** optional transform for everything drawn (perk glyphs are drawn a little smaller) */
    static AffineTransform T = null;
    static int[] tp(double x, double y) {
        if (T == null) return new int[]{(int) Math.floor(x), (int) Math.floor(y)};
        Point2D q = T.transform(new Point2D.Double(x + 0.5, y + 0.5), null);
        return new int[]{(int) Math.floor(q.getX()), (int) Math.floor(q.getY())};
    }

    static boolean[] M(Shape s) {
        if (T != null) s = T.createTransformedShape(s);
        BufferedImage b = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(Color.WHITE);
        g.fill(s);
        g.dispose();
        boolean[] m = new boolean[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) m[y * S + x] = (b.getRGB(x, y) >>> 24) != 0;
        return m;
    }
    static boolean in(boolean[] m, int x, int y) { return x >= 0 && y >= 0 && x < S && y < S && m[y * S + x]; }

    /** a shaded part: gradient, light top-left rim, dark bottom-right rim */
    static void P(Shape s, int c) { P(M(s), c, 1.0); }
    static void P(Shape s, int c, double k) { P(M(s), c, k); }
    static void P(boolean[] m, int c, double k) {
        int y0 = S, y1 = -1;
        for (int i = 0; i < S * S; i++) if (m[i]) { y0 = Math.min(y0, i / S); y1 = Math.max(y1, i / S); }
        if (y1 < 0) return;
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            if (!m[y * S + x]) continue;
            double t = y1 == y0 ? 0.5 : (y - y0) / (double) (y1 - y0);
            int col = sh(c, (0.16 - 0.34 * t) * k);
            boolean tl = !in(m, x - 1, y) || !in(m, x, y - 1);
            boolean br = !in(m, x + 1, y) || !in(m, x, y + 1);
            if (tl && !br) col = sh(col, 0.30 * k);
            else if (br && !tl) col = sh(col, -0.28 * k);
            gl[y * S + x] = col;
            G[y * S + x] = true;
        }
    }
    /** flat colour, no shading */
    static void F(Shape s, int c) {
        boolean[] m = M(s);
        for (int i = 0; i < S * S; i++) if (m[i]) { gl[i] = 0xFF000000 | c; G[i] = true; }
    }
    /** flat colour only where the glyph already is (details, never grows the outline) */
    static void D(Shape s, int c) {
        boolean[] m = M(s);
        for (int i = 0; i < S * S; i++) if (m[i] && G[i]) gl[i] = 0xFF000000 | c;
    }
    static void px(int x0, int y0, int c) {
        int[] q = tp(x0, y0);
        int x = q[0], y = q[1];
        if (x < 0 || y < 0 || x >= S || y >= S) return;
        gl[y * S + x] = 0xFF000000 | c;
        G[y * S + x] = true;
    }
    /** a bright highlight pixel, only on the glyph */
    static void hl(int x0, int y0) {
        int[] q = tp(x0, y0);
        int x = q[0], y = q[1];
        if (x < 0 || y < 0 || x >= S || y >= S || !G[y * S + x]) return;
        gl[y * S + x] = mix(gl[y * S + x], 0xFFFFFF, 0.75);
    }
    static void spark(int x, int y, int c) { int[] q = tp(x, y); sparks.add(new int[]{q[0], q[1], c, 1}); }
    static void sparkBig(int x, int y, int c) { int[] q = tp(x, y); sparks.add(new int[]{q[0], q[1], c, 2}); }
    static void aura(int c, double k) { auraColor = c; auraStrength = k; }

    // ================================================================== backgrounds
    static final int[] TIER_RIM = {0xC9803F, 0xD6DEE4, 0xFFC93C, 0xB98CFF, 0xFFFFFF};

    /** the enchant medallion: tier rim (bronze, silver, gold, amethyst, prismatic) around a deep type field */
    static void medallion(int tier, int fieldHi, int fieldLo) {
        Arrays.fill(bg, 0);
        double ph = frames > 1 ? frame / (double) frames : 0;
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            double dx = x + 0.5 - 16, dy = y + 0.5 - 16, d = Math.hypot(dx, dy);
            if (d > 15.6) continue;
            double ang = Math.atan2(dy, dx);
            int c;
            if (d <= 12.9) {
                double t = d / 12.9;
                c = mix(fieldHi, fieldLo, Math.pow(t, 1.3));
                // light from the top-left, a faint dotted texture, and a sheen arc
                double lit = -(dx + dy) / 18.0;
                c = sh(c, 0.08 * lit);
                if (((x + y) & 1) == 0 && ((x * 7 + y * 3) % 5 == 0)) c = sh(c, -0.12);
                if (d > 11.6 && d < 12.6 && ang < -1.2 && ang > -2.8) c = sh(c, 0.18);
            } else {
                int metal = tier >= 5 ? hsv((ang / (2 * Math.PI)) + ph, 0.55, 1.0) : TIER_RIM[Math.max(0, tier - 1)];
                double light = Math.cos(ang - Math.toRadians(-135));           // lit from the top-left
                c = sh(metal, 0.25 * light);
                if (d < 13.7) c = sh(metal, -0.55);                             // inner groove
                else if (d > 15.0) c = sh(metal, -0.6);                         // outer edge
                else if (d > 14.3 && light > 0.3) c = sh(c, 0.25);
            }
            bg[y * S + x] = c;
        }
        // rivets / studs
        if (tier == 2 || tier == 3) {
            int n = tier == 2 ? 4 : 8;
            for (int k = 0; k < n; k++) {
                double a = Math.toRadians(45 + k * 360.0 / n);
                stud(16 + Math.cos(a) * 14.3, 16 + Math.sin(a) * 14.3, sh(TIER_RIM[tier - 1], 0.4), sh(TIER_RIM[tier - 1], -0.45));
            }
        } else if (tier == 4) {
            for (int k = 0; k < 4; k++) {
                double a = Math.toRadians(-90 + k * 90);
                gemStud(16 + Math.cos(a) * 14.3, 16 + Math.sin(a) * 14.3, 0x63F2FF);
            }
        } else if (tier >= 5) {
            for (int k = 0; k < 4; k++) {
                double a = Math.toRadians(-45 + k * 90 + ph * 90);
                int x = (int) Math.floor(16 + Math.cos(a) * 14.3), y = (int) Math.floor(16 + Math.sin(a) * 14.3);
                setBg(x, y, 0xFFFFFF);
                setBg(x - 1, y, sh(hsv(ph + k * 0.25, 0.5, 1), 0.3));
                setBg(x + 1, y, sh(hsv(ph + k * 0.25, 0.5, 1), 0.3));
                setBg(x, y - 1, sh(hsv(ph + k * 0.25, 0.5, 1), 0.3));
                setBg(x, y + 1, sh(hsv(ph + k * 0.25, 0.5, 1), 0.3));
            }
        }
    }
    static void stud(double cx, double cy, int lite, int dark) {
        int x = (int) Math.floor(cx), y = (int) Math.floor(cy);
        setBg(x, y, lite);
        setBg(x + 1, y + 1, dark);
    }
    static void gemStud(double cx, double cy, int c) {
        int x = (int) Math.floor(cx), y = (int) Math.floor(cy);
        setBg(x, y, sh(c, 0.5));
        setBg(x + 1, y, c);
        setBg(x, y + 1, c);
        setBg(x + 1, y + 1, sh(c, -0.4));
        setBg(x - 1, y, sh(c, -0.6));
        setBg(x + 2, y + 1, sh(c, -0.6));
    }
    static void setBg(int x, int y, int c) {
        if (x >= 0 && y >= 0 && x < S && y < S) bg[y * S + x] = 0xFF000000 | c;
    }

    static final int[] RARITY = {0xB0BEC5, 0x69F0AE, 0x40C4FF, 0xE040FB, 0xFFD740, 0xFFFFFF};

    /** the perk card: rarity border with corner gems, a deep field, rarity pips along the bottom */
    static void card(int rarity, int fieldHi, int fieldLo) {
        Arrays.fill(bg, 0);
        double ph = frames > 1 ? frame / (double) frames : 0;
        boolean[] outer = M(rrect(3, 1, 26, 30, 8)), inner = M(rrect(5.5, 3.5, 21, 25, 5));
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int i = y * S + x;
            if (!outer[i]) continue;
            int c;
            if (inner[i]) {
                double t = (y - 3) / 25.0;
                c = mix(fieldHi, fieldLo, t);
                double d = Math.hypot(x + 0.5 - 16, y + 0.5 - 13);
                c = sh(c, 0.14 * Math.max(0, 1 - d / 11));
                if (((x * 3 + y * 5) % 7) == 0) c = sh(c, -0.1);
            } else {
                int base = rarity == 5 ? hsv((x + y) / 40.0 + ph, 0.55, 1) : RARITY[rarity];
                if (rarity == 4) {
                    double sweep = ((x + y) / 60.0 - ph * 1.6 + 1.6) % 1.6;
                    if (sweep < 0.12) base = sh(base, 0.6);
                }
                boolean tl = !in(outer, x - 1, y) || !in(outer, x, y - 1);
                boolean br = !in(outer, x + 1, y) || !in(outer, x, y + 1);
                boolean innerEdge = in(inner, x + 1, y) || in(inner, x - 1, y) || in(inner, x, y + 1) || in(inner, x, y - 1);
                c = sh(base, 0.06 - 0.3 * (y / 31.0));
                if (tl) c = sh(base, 0.35);
                if (br) c = sh(base, -0.55);
                if (innerEdge) c = sh(base, -0.5);
            }
            bg[i] = c;
        }
        // corner gems (more for higher rarities) and pips
        int gem = rarity == 5 ? hsv(ph + 0.5, 0.6, 1) : sh(RARITY[rarity], 0.15);
        gemStud(4.2, 2.2, gem);
        gemStud(26.5, 2.2, gem);
        if (rarity >= 2) { gemStud(4.2, 28.0, gem); gemStud(26.5, 28.0, gem); }
        int pips = rarity + 1;
        int start = 16 - pips;
        for (int k = 0; k < pips; k++) {
            setBg(start + k * 2, 29, rarity == 5 ? hsv(ph + k / 6.0, 0.6, 1) : sh(RARITY[rarity], 0.4));
        }
    }

    /** the ability badge: a hexagon with a glowing rim in the ability's colour */
    static void hexBadge(int col) {
        Arrays.fill(bg, 0);
        double ph = frames > 1 ? frame / (double) frames : 0;
        double[] o = new double[12], n = new double[12];
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(-90 + k * 60);
            o[k * 2] = 16 + Math.cos(a) * 15.8; o[k * 2 + 1] = 16 + Math.sin(a) * 15.8;
            n[k * 2] = 16 + Math.cos(a) * 12.8; n[k * 2 + 1] = 16 + Math.sin(a) * 12.8;
        }
        boolean[] outer = M(poly(o)), inner = M(poly(n));
        double pulse = 0.5 + 0.5 * Math.sin(ph * Math.PI * 2);
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int i = y * S + x;
            if (!outer[i]) continue;
            double dx = x + 0.5 - 16, dy = y + 0.5 - 16, d = Math.hypot(dx, dy);
            int c;
            if (inner[i]) {
                c = mix(sh(col, -0.55), sh(col, -0.86), Math.min(1, d / 13));
                c = mix(c, col, 0.22 * pulse * Math.max(0, 1 - d / 9));
                if (((x + y * 3) % 6) == 0) c = sh(c, -0.12);
            } else {
                double light = Math.cos(Math.atan2(dy, dx) - Math.toRadians(-135));
                c = sh(mix(0x2B3040, col, 0.55), 0.3 * light);
                boolean innerEdge = in(inner, x + 1, y) || in(inner, x - 1, y) || in(inner, x, y + 1) || in(inner, x, y - 1);
                boolean edge = !in(outer, x + 1, y) || !in(outer, x - 1, y) || !in(outer, x, y + 1) || !in(outer, x, y - 1);
                if (innerEdge) c = mix(col, 0xFFFFFF, 0.25 + 0.35 * pulse);
                if (edge) c = sh(col, -0.7);
            }
            bg[i] = c;
        }
    }

    // ================================================================== compositing
    static int[] compose() {
        int[] out = bg.clone();
        boolean[] ol = new boolean[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int i = y * S + x;
            if (G[i]) continue;
            boolean near = false;
            for (int dy = -1; dy <= 1 && !near; dy++) for (int dx = -1; dx <= 1; dx++) if (in(G, x + dx, y + dy)) { near = true; break; }
            ol[i] = near;
        }
        // aura (soft glow 2-3 px around the glyph)
        if (auraColor >= 0) {
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                int i = y * S + x;
                if (G[i] || ol[i] || (out[i] >>> 24) == 0) continue;
                double best = 9;
                for (int dy = -3; dy <= 3; dy++) for (int dx = -3; dx <= 3; dx++) if (in(G, x + dx, y + dy)) best = Math.min(best, Math.hypot(dx, dy));
                if (best < 3.6) out[i] = mix(out[i], auraColor, auraStrength * (1 - (best - 1) / 2.8));
            }
        }
        // drop shadow, then outline, then the glyph
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int i = y * S + x;
            if (G[i] || ol[i] || (out[i] >>> 24) == 0) continue;
            if (in(G, x - 1, y - 1) || in(ol, x - 1, y - 1) || in(G, x - 2, y - 2)) out[i] = sh(out[i], -0.42);
        }
        for (int i = 0; i < S * S; i++) {
            if (ol[i]) {
                int under = (out[i] >>> 24) == 0 ? 0x101320 : out[i];
                out[i] = mix(under, 0x07080E, 0.82);
            }
            if (G[i]) out[i] = gl[i] | 0xFF000000;
        }
        for (int[] s : sparks) {
            int x = s[0], y = s[1], c = s[2];
            putOut(out, x, y, 0xFFFFFF);
            putOut(out, x - 1, y, c); putOut(out, x + 1, y, c); putOut(out, x, y - 1, c); putOut(out, x, y + 1, c);
            if (s[3] == 2) { putOut(out, x - 2, y, sh(c, -0.2)); putOut(out, x + 2, y, sh(c, -0.2)); putOut(out, x, y - 2, sh(c, -0.2)); putOut(out, x, y + 2, sh(c, -0.2)); }
        }
        return out;
    }
    static void putOut(int[] o, int x, int y, int c) {
        if (x >= 0 && y >= 0 && x < S && y < S) o[y * S + x] = 0xFF000000 | c;
    }

    // ================================================================== palette
    static final int GOLD = 0xFFC83D, GOLD_D = 0xC98A12, SILVER = 0xD5DEE3, IRON = 0x8E979F, IRON_D = 0x5B636B,
            WOOD = 0xA0703F, WOOD_D = 0x6B4426, TOKEN = 0x4FC3F7, TOKEN_D = 0x1D7FC4, PEARL = 0xC77DFF, XP = 0x9CF250,
            SHARD = 0xFF5C8A, CREDIT = 0xFFD54F, MONEY = 0x3DDC84, RED = 0xEE4035, ORANGE = 0xFF8A1F, YELLOW = 0xFFE45C,
            LEAF = 0x46B83A, LEAF_D = 0x2B7D27, WATER = 0x37A6F2, FOAM = 0xE8FCFF, WHITE = 0xF2F5F8, BONE = 0xEDE3C8,
            DARK = 0x2C313C, PURPLE = 0x9C5CF0, CYAN = 0x3FE0D0, PINK = 0xFF6FB0, STONE = 0x8A8D93, STONE_D = 0x5E6167,
            EARTH = 0x7A5234, CREAM = 0xF1E2B8, TEAL = 0x1FB5A8;

    // ================================================================== glyphs
    // every glyph draws inside the 32x32 grid, roughly x,y in [5,27]

    static void pickaxe(int head, int handle) {
        P(rot(lineB(16, 10, 16, 28, 2.6), 45, 16, 16), handle);
        D(rot(rect(14.6, 21, 2.8, 1), 45, 16, 16), sh(handle, -0.35));
        D(rot(rect(14.6, 24, 2.8, 1), 45, 16, 16), sh(handle, -0.35));
        Shape h = add(quad(3.2, 5.5, 13, 16, 3, 26.5, 13), poly(4, 14.5, 5.5, 11.5, 7.5, 13.5), poly(28, 14.5, 26.5, 11.5, 24.5, 13.5));
        P(rot(h, 45, 16, 16), head);
        P(rot(rect(14, 7.5, 4, 4.5), 45, 16, 16), sh(head, -0.3));
        hl(20, 6); hl(21, 7); hl(9, 13);
    }
    static void hoe(int blade, int handle) {
        P(rot(lineB(16, 8, 16, 28, 2.5), 45, 16, 16), handle);
        Shape b = poly(16.5, 6, 6.5, 6, 5, 9.5, 6.5, 11, 16.5, 10.5);
        P(rot(b, 45, 16, 16), blade);
        D(rot(rect(6.5, 9.4, 9, 0.9), 45, 16, 16), sh(blade, 0.45));
        P(rot(rect(15, 5, 3.4, 6.5), 45, 16, 16), sh(blade, -0.35));
    }
    static void scythe(int blade, int handle) {
        P(quad(2.4, 11, 28, 13, 17, 20, 6), handle);
        D(line(12, 24, 13.5, 24.5, 1), sh(handle, -0.35));
        Shape bl = sub(add(circ(14, 13, 10.5)), circ(16.5, 16.5, 10.5), rect(19.5, 0, 10, 32));
        P(and(bl, rect(0, 0, 21, 15)), blade);
        P(rect(18, 4.5, 3.5, 3.5), IRON_D);
        hl(8, 6); hl(9, 5); hl(10, 5);
    }
    static void feather(int c) {
        double bx = 8, by = 26, tx = 25, ty = 5, len = Math.hypot(tx - bx, ty - by);
        double dx = (tx - bx) / len, dy = (ty - by) / len, nx = -dy, ny = dx;
        int n = 24;
        double[] left = new double[(n + 1) * 2], right = new double[(n + 1) * 2];
        for (int i = 0; i <= n; i++) {
            double t = 0.18 + 0.82 * i / (double) n;
            double w = 5.4 * Math.pow(Math.sin(Math.PI * Math.min(1, (t - 0.18) / 0.84)), 0.7) * (t > 0.5 ? 1 : 0.9);
            double cx = bx + dx * t * len, cy = by + dy * t * len;
            left[i * 2] = cx + nx * w; left[i * 2 + 1] = cy + ny * w;
            right[(n - i) * 2] = cx - nx * w * 0.8; right[(n - i) * 2 + 1] = cy - ny * w * 0.8;
        }
        double[] all = new double[left.length + right.length];
        System.arraycopy(left, 0, all, 0, left.length);
        System.arraycopy(right, 0, all, left.length, right.length);
        P(poly(all), c);
        // barbs and a couple of gaps in the vane
        for (int k = 1; k < 6; k++) {
            double t = 0.25 + k * 0.12, cx = bx + dx * t * len, cy = by + dy * t * len;
            D(line(cx, cy, cx + nx * 4.6 + dx * 2, cy + ny * 4.6 + dy * 2, 0.7), sh(c, -0.22));
            D(line(cx, cy, cx - nx * 3.6 + dx * 1.6, cy - ny * 3.6 + dy * 1.6, 0.7), sh(c, -0.18));
        }
        P(line(bx, by, tx - dx * 2, ty - dy * 2, 1.1), sh(c, -0.5));
        hl(20, 9); hl(19, 10); hl(17, 12);
    }
    static void wingedBoot(int boot, int wing) {
        for (int k = 0; k < 3; k++) P(ell(9.5, 10 + k * 3.4, 6 - k * 0.6, 1.7, -28 + k * 14), wing);
        P(poly(11, 8, 18, 8, 18, 18, 25, 20.5, 25.5, 25, 10, 25, 10, 19), boot);
        P(rect(9.5, 24.5, 16.5, 2.4), sh(boot, -0.55));
        D(rect(11, 10.5, 7, 1.2), sh(boot, 0.4));
        D(line(12, 15, 17, 14, 0.8), sh(boot, -0.3));
        hl(12, 9); hl(13, 9);
    }
    static void coin(int c, int cd, double cx, double cy, double rad) {
        P(ell(cx, cy + rad * 0.22, rad, rad * 0.95), cd);
        P(ell(cx, cy, rad, rad * 0.95), c);
        D(ring(cx, cy, rad * 0.72, rad * 0.58), sh(c, -0.25));
        Shape mark = star(cx, cy, 4, rad * 0.45, rad * 0.18, -90);
        D(mark, sh(c, 0.45));
        hl((int) (cx - rad * 0.5), (int) (cy - rad * 0.55));
        hl((int) (cx - rad * 0.4), (int) (cy - rad * 0.7));
    }
    static void coin(int c, int cd) { coin(c, cd, 16, 15.5, 8.6); spark(23, 8, sh(c, 0.3)); }
    static void coinStack(int c, int cd) {
        for (int i = 0; i < 4; i++) {
            double y = 24 - i * 3.0, x = 13 + (i % 2) * 0.8;
            P(ell(x, y + 1.3, 7, 2.8), cd);
            P(ell(x, y, 7, 2.8), c);
        }
        D(ring(13.8, 15, 4.3, 3.4), sh(c, -0.22));
        coin(c, cd, 22, 19, 5.2);
        spark(8, 8, sh(c, 0.3));
        sparkBig(24, 9, 0xFFFFFF);
    }
    static void magnet(int c) {
        P(add(arc(16, 14, 6, 0, 180, 5), rect(8.5, 14, 5, 7), rect(18.5, 14, 5, 7)), RED);
        P(rect(8.5, 20.5, 5, 4), SILVER);
        P(rect(18.5, 20.5, 5, 4), SILVER);
        coin(c, sh(c, -0.4), 16, 26.5, 2.6);
        for (int k = 0; k < 3; k++) spark(7 + k * 9, 6 + (k % 2) * 2, sh(c, 0.4));
    }
    static void crystalBall(int c) {
        P(poly(10.5, 21, 21.5, 21, 23.5, 26.5, 8.5, 26.5), GOLD);
        D(rect(9, 23, 14, 1), GOLD_D);
        P(circ(16, 13.5, 8), c, 0.7);
        D(arc(16, 13.5, 5, 200, 120, 1.4), sh(c, 0.5));
        D(circ(16, 14, 3), sh(c, 0.3));
        D(star(16, 14, 4, 2.6, 0.8, -90), 0xFFFFFF);
        hl(12, 8); hl(11, 9); hl(13, 8);
        aura(c, 0.45);
    }
    static void eye(int iris) {
        Shape lens = and(circ(16, 25, 13), circ(16, 7, 13));
        P(lens, WHITE, 0.6);
        P(circ(16, 16, 4.4), iris);
        D(circ(16, 16, 1.8), 0x101018);
        D(ring(16, 16, 4.4, 3.6), sh(iris, -0.4));
        hl(14, 14); hl(15, 14);
        P(arc(16, 25, 13, 50, 80, 1.3), DARK);
        for (int k = -2; k <= 2; k++) F(line(16 + k * 3.4, 11.2 - Math.abs(k) * -0.6, 16 + k * 4.3, 8.6 + Math.abs(k) * 0.9, 1), DARK);
        aura(iris, 0.3);
    }
    static void magnifier(int inside) {
        P(line(18, 18, 25, 25, 3.4), WOOD);
        D(line(22, 22, 23.5, 23.5, 3.4), WOOD_D);
        P(circ(13, 13, 5.2), 0x9FD8F0, 0.4);
        coin(inside, sh(inside, -0.4), 13, 13, 3);
        P(ring(13, 13, 7, 5.2), SILVER);
        hl(9, 8); hl(10, 8); hl(8, 9);
    }
    static void bomb(int c) {
        P(circ(15, 18.5, 7.6), 0x3A404D);
        D(arc(15, 18.5, 5.4, 110, 70, 1.3), 0x7D8899);
        P(rot(rect(13, 9.6, 5, 3.2), 25, 15.5, 11.2), IRON);
        P(quad(1.1, 17.5, 9.5, 21, 7, 21.5, 4.8), BONE);
        sparkBig(22, 4, c);
        spark(25, 7, YELLOW);
        hl(11, 15); hl(12, 14);
    }
    static void book(int cover, int glow) {
        P(poly(4, 10, 16, 12, 28, 10, 28, 25, 16, 27, 4, 25), cover);
        P(poly(5.5, 9, 15.2, 11, 15.2, 25, 5.5, 23), CREAM, 0.5);
        P(poly(16.8, 11, 26.5, 9, 26.5, 23, 16.8, 25), sh(CREAM, -0.1), 0.5);
        for (int k = 0; k < 4; k++) {
            D(line(7.5, 13 + k * 2.6, 13.5, 14 + k * 2.6, 0.8), 0x8A7A5A);
            D(line(18.5, 14 + k * 2.6, 24.5, 13 + k * 2.6, 0.8), 0x8A7A5A);
        }
        D(rect(15.4, 11, 1.2, 15), sh(cover, -0.4));
        P(star(16, 5.5, 4, 3.8, 1.2, -90), glow);
        aura(glow, 0.35);
    }
    static void scroll(int seal) {
        P(rect(8.5, 8, 15, 15.5), CREAM, 0.5);
        P(rrect(6.5, 5.5, 19, 4, 3.5), sh(CREAM, -0.15));
        P(rrect(6.5, 21.5, 19, 4, 3.5), sh(CREAM, -0.15));
        D(rect(6.5, 7, 2, 1.5), WOOD);
        D(rect(23.5, 23, 2, 1.5), WOOD);
        for (int k = 0; k < 4; k++) D(line(11, 11 + k * 2.4, k == 3 ? 17 : 21, 11 + k * 2.4, 0.8), 0x8A7A5A);
        P(circ(21, 21, 2.6), seal);
        D(star(21, 21, 5, 1.4, 0.6, -90), sh(seal, 0.4));
    }
    static void rock(int c, int vein, boolean gem) {
        P(poly(6, 21, 8.5, 12, 14.5, 8, 22, 9.5, 26.5, 16.5, 24.5, 24, 15, 26.5, 8, 25.5), c);
        D(poly(14.5, 8, 22, 9.5, 18, 13, 13, 12), sh(c, 0.25));
        D(line(9, 20, 13, 18, 0.9), sh(c, -0.35));
        if (gem) {
            P(poly(13, 15, 16.5, 12, 20, 15, 16.5, 21), vein);
            D(poly(13, 15, 16.5, 12, 16.5, 21), sh(vein, 0.3));
            P(poly(19.5, 19.5, 22, 18, 23, 21, 20.5, 22.5), sh(vein, -0.1));
            sparkBig(21, 10, 0xFFFFFF);
        } else {
            int[][] v = {{11, 15}, {12, 16}, {13, 16}, {17, 12}, {18, 13}, {19, 13}, {16, 20}, {17, 21}, {21, 18}, {22, 17}, {10, 21}, {20, 22}};
            for (int[] q : v) { px(q[0], q[1], vein); }
            hl(17, 12); hl(11, 15); hl(21, 18);
            spark(23, 10, sh(vein, 0.4));
        }
    }
    static void gem(int c) {
        P(poly(9, 12, 12.5, 7.5, 19.5, 7.5, 23, 12, 16, 25), c);
        D(poly(9, 12, 23, 12, 16, 25), sh(c, -0.15));
        D(poly(9, 12, 16, 12, 16, 25), sh(c, 0.12));
        D(poly(12.5, 7.5, 19.5, 7.5, 18, 12, 14, 12), sh(c, 0.35));
        D(line(16, 12, 16, 24, 0.7), sh(c, -0.35));
        D(line(12.5, 12, 16, 24, 0.6), sh(c, 0.3));
        D(line(19.5, 12, 16, 24, 0.6), sh(c, -0.3));
        hl(13, 8); hl(14, 8); hl(12, 9);
        sparkBig(24, 7, 0xFFFFFF);
        aura(c, 0.25);
    }
    static Shape shardShape(double cx, double by, double w, double h, double deg) {
        return rot(poly(cx - w / 2, by, cx - w / 2, by - h + w * 0.6, cx, by - h, cx + w / 2, by - h + w * 0.6, cx + w / 2, by), deg, cx, by);
    }
    static void shard(int c, double cx, double by, double w, double h, double deg) {
        P(shardShape(cx, by, w, h, deg), c);
        D(rot(rect(cx, by - h, w / 2, h), deg, cx, by), sh(c, -0.22));
        D(rot(line(cx - w / 4, by - 1, cx - w / 4, by - h + w * 0.8, 0.6), deg, cx, by), sh(c, 0.5));
    }
    static void crystals(int c) {
        P(ell(16, 25, 9, 2.6), STONE_D);
        shard(sh(c, -0.1), 10.5, 25, 5, 11, -25);
        shard(sh(c, -0.05), 21.5, 25, 5, 12, 22);
        shard(c, 16, 25.5, 6.5, 19, 0);
        sparkBig(9, 8, 0xFFFFFF);
        spark(24, 9, sh(c, 0.5));
        aura(c, 0.35);
    }
    static void bigShard(int c) {
        shard(c, 16, 27, 9, 22, 12);
        sparkBig(8, 9, 0xFFFFFF);
        spark(24, 22, sh(c, 0.5));
        aura(c, 0.4);
    }
    static void creditStar(int c, boolean burst) {
        if (burst) for (int k = 0; k < 8; k++) P(rot(poly(15.4, 3, 16.6, 3, 16.3, 8, 15.7, 8), k * 45 + 22.5, 16, 16), sh(c, 0.2), 0.4);
        P(star(16, 16, 4, burst ? 10.5 : 11.5, 3.4, -90), c);
        D(star(16, 16, 4, 6, 1.6, -90), sh(c, 0.45));
        D(circ(16, 16, 1.4), 0xFFFFFF);
        spark(24, 8, 0xFFFFFF);
        spark(8, 23, sh(c, 0.4));
        aura(c, 0.4);
    }
    static void burst(int outer, int inner) {
        P(star(16, 16, 10, 12, 5.5, 9), outer);
        P(star(16, 16, 8, 7.8, 3.6, -9), inner);
        P(circ(16, 16, 2.6), 0xFFFBE0, 0.3);
        px(5, 7, outer); px(27, 24, outer); px(26, 6, inner); px(6, 25, inner);
        aura(outer, 0.35);
    }
    static void rings(int c) {
        P(ring(16, 16, 12, 10.4), sh(c, -0.25));
        P(ring(16, 16, 8.2, 6.6), c);
        P(ring(16, 16, 4.6, 3.2), sh(c, 0.25));
        P(circ(16, 16, 1.6), 0xFFFFFF);
        aura(c, 0.25);
    }
    static void sack(int c, int mark) {
        P(ell(16, 19.5, 8.6, 7.4), c);
        P(poly(12.5, 9.5, 19.5, 9.5, 18.5, 13, 13.5, 13), c);
        P(poly(11, 6.5, 14, 9.6, 12, 10.5), sh(c, -0.1));
        P(poly(21, 6.5, 18, 9.6, 20, 10.5), sh(c, -0.1));
        P(rect(12.5, 12, 7, 1.8), GOLD);
        coin(mark, sh(mark, -0.4), 16, 20, 3.6);
        D(arc(16, 19.5, 7, 200, 50, 1), sh(c, 0.3));
    }
    static void chest(int glow) {
        P(rect(5.5, 15, 21, 11), WOOD);
        P(add(rrect(5.5, 8, 21, 8.5, 6)), sh(WOOD, 0.08));
        D(rect(5.5, 19.5, 21, 0.9), WOOD_D);
        D(rect(5.5, 11.5, 21, 0.9), WOOD_D);
        P(rect(8.5, 8, 2.2, 18), GOLD);
        P(rect(21.3, 8, 2.2, 18), GOLD);
        F(rect(5.5, 15, 21, 1.1), glow);
        P(rect(14.3, 14, 3.4, 4.4), GOLD);
        D(rect(15.5, 15.8, 1, 1.5), DARK);
        sparkBig(16, 5, glow);
        aura(glow, 0.3);
    }
    static void chevrons() {
        int[] cs = {0xFF3D1F, ORANGE, YELLOW};
        for (int k = 0; k < 3; k++) {
            double y = 24 - k * 6.2;
            P(poly(6, y, 16, y - 7, 26, y, 26, y + 3.6, 16, y - 3.4, 6, y + 3.6), cs[k]);
        }
        spark(16, 4, YELLOW);
        aura(ORANGE, 0.3);
    }
    static void clover(int c) {
        P(quad(1.8, 16, 17, 18, 23, 22, 27), LEAF_D);
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(-135 + k * 90);
            double x = 16 + Math.cos(a) * 4.6, y = 15 + Math.sin(a) * 4.6;
            P(add(circ(x + Math.cos(a + 0.8) * 1.5, y + Math.sin(a + 0.8) * 1.5, 3.4), circ(x + Math.cos(a - 0.8) * 1.5, y + Math.sin(a - 0.8) * 1.5, 3.4)), c);
        }
        D(circ(16, 15, 1.4), sh(c, -0.3));
        hl(10, 9); hl(11, 9);
        spark(25, 6, 0xFFFFFF);
    }
    static void dynamite(int c) {
        for (int k = -1; k <= 1; k++) P(rot(rrect(13.5 + k * 4.4, 10, 4.2, 15, 2), k * 6, 16, 18), k == 0 ? c : sh(c, -0.1));
        P(rect(9.5, 16, 13, 2.2), BONE);
        P(quad(1, 16, 10, 17, 6, 21, 5), BONE);
        sparkBig(22, 4, YELLOW);
    }
    static void geyser(int water, int bit) {
        P(poly(5, 27, 9, 22, 13, 23, 16, 21, 20, 23, 24, 22, 27, 27), STONE);
        P(poly(13, 23, 14.5, 10, 17.5, 10, 19, 23), water, 0.6);
        P(add(circ(12, 9, 3), circ(16, 7, 3.6), circ(20.5, 9, 3)), FOAM, 0.4);
        coin(bit, sh(bit, -0.4), 9, 14, 2.4);
        coin(bit, sh(bit, -0.4), 23, 13, 2.4);
        coin(bit, sh(bit, -0.4), 16, 15, 2.2);
        px(8, 6, FOAM); px(24, 5, FOAM); px(26, 9, water); px(6, 10, water);
    }
    static void crack(int c) {
        P(poly(3, 18, 29, 18, 28, 26, 4, 26), EARTH);
        D(rect(3, 18, 26, 1.5), sh(EARTH, 0.3));
        F(poly(9, 18, 12, 21, 11, 23, 14, 26, 15.5, 26, 13, 22.5, 14.5, 20.5, 12, 18), 0x140C08);
        F(poly(18, 18, 20, 20.5, 19, 23, 21, 26, 22, 26, 20.5, 23, 21.5, 20.5, 19.5, 18), 0x140C08);
        P(rot(rect(7, 10, 3, 3), 20, 8.5, 11.5), c);
        P(rot(rect(21, 8, 3.6, 3.6), -15, 23, 10), c);
        P(rot(rect(15, 5, 2.4, 2.4), 30, 16, 6), sh(c, -0.1));
        px(12, 14, c); px(19, 13, c);
    }
    static void quake(int c) {
        P(poly(3, 27, 9, 12, 14, 7, 15.5, 27), STONE);
        P(poly(17, 27, 18, 8, 23, 11, 29, 27), sh(STONE, -0.1));
        F(poly(15.5, 27, 14, 7, 16, 7, 18, 8, 17, 27), 0x140C08);
        D(line(6, 21, 11, 18, 0.9), STONE_D);
        D(line(20, 19, 26, 22, 0.9), STONE_D);
        P(rot(rect(22, 3, 3, 3), 15, 23.5, 4.5), c);
        P(rot(rect(6, 5, 2.6, 2.6), -20, 7.3, 6.3), c);
        px(11, 4, c); px(27, 8, c);
        aura(c, 0.25);
    }
    static void sun(int c) {
        Shape rays = circ(16, 16, 6);
        for (int k = 0; k < 12; k++) {
            double len = k % 2 == 0 ? 11.8 : 9.2, w = k % 2 == 0 ? 2.2 : 1.6;
            rays = add(rays, rot(poly(16 - w, 16, 16 + w, 16, 16, 16 - len), k * 30, 16, 16));
        }
        P(rays, ORANGE);
        P(circ(16, 16, 7), c);
        D(circ(16, 16, 4.6), sh(c, 0.35));
        hl(13, 12); hl(12, 13);
        aura(YELLOW, 0.45);
    }
    static void voidOrb(int c) {
        P(circ(16, 16, 8.5), 0x241338);
        D(arc(16, 16, 6, 30, 150, 1.6), c);
        D(arc(16, 16, 3.5, 210, 150, 1.4), sh(c, 0.3));
        D(circ(16, 16, 1.5), 0xFFFFFF);
        px(12, 19, 0xFFFFFF); px(20, 12, 0xE0C8FF); px(13, 11, sh(c, 0.5));
        hl(11, 10); hl(12, 9);
        aura(c, 0.55);
    }
    static void crown(int c, int jewel) {
        P(poly(6.5, 21, 6.5, 10, 11, 15, 16, 7, 21, 15, 25.5, 10, 25.5, 21), c);
        P(rect(6.5, 20, 19, 4.5), sh(c, -0.12));
        P(circ(6.5, 9.5, 1.6), WHITE);
        P(circ(16, 6.5, 1.8), WHITE);
        P(circ(25.5, 9.5, 1.6), WHITE);
        P(poly(14.5, 22.2, 16, 20.6, 17.5, 22.2, 16, 23.8), jewel);
        P(circ(10.5, 22.2, 1.2), 0x46D0FF);
        P(circ(21.5, 22.2, 1.2), 0x46D0FF);
        hl(9, 14); hl(15, 10);
        sparkBig(25, 4, 0xFFFFFF);
    }
    static void anchor(int c) {
        P(ring(16, 6.5, 2.8, 1.4), c);
        P(lineB(16, 9, 16, 25, 2.8), c);
        P(rect(10.5, 10.5, 11, 2.2), c);
        P(arc(16, 17, 8.5, 200, 140, 2.6), c);
        P(poly(5, 18, 9.5, 16.5, 8.5, 21), c);
        P(poly(27, 18, 22.5, 16.5, 23.5, 21), c);
        hl(15, 11); hl(15, 14);
    }
    static void bolt(int c) {
        P(poly(19, 3, 9, 17, 15, 17, 11.5, 29, 24, 13, 17.5, 13, 22, 3), c);
        D(poly(19, 3, 22, 3, 17.5, 13, 16, 13), sh(c, 0.45));
        aura(c, 0.45);
        spark(7, 7, 0xFFFFFF);
    }
    static void seaMine(int c) {
        for (int k = 0; k < 8; k++) P(rot(rect(15, 5.3, 2, 4), k * 45, 16, 16.5), IRON);
        P(circ(16, 16.5, 7.4), 0x3B4350);
        D(arc(16, 16.5, 5, 110, 70, 1.4), 0x8794A6);
        P(circ(16, 16.5, 1.8), c);
        aura(c, 0.3);
    }
    static void scales(int c, int coinC) {
        P(rect(15, 7, 2, 17), GOLD);
        P(rect(10.5, 23.5, 11, 3), GOLD_D);
        P(rect(5.5, 8.5, 21, 1.8), GOLD);
        F(line(7, 10.5, 5, 18, 0.8), BONE); F(line(7, 10.5, 9.5, 18, 0.8), BONE);
        F(line(25, 10.5, 22.5, 16, 0.8), BONE); F(line(25, 10.5, 27.5, 16, 0.8), BONE);
        P(and(ell(7.3, 18, 4.6, 3), rect(0, 18, 32, 5)), c);
        P(and(ell(25, 16, 4.6, 3), rect(0, 16, 32, 5)), c);
        coin(coinC, sh(coinC, -0.4), 25, 14, 2.4);
        P(circ(16, 6.2, 1.6), GOLD);
    }
    /** a breaking wave: a tall swell whose crest curls over to the right into a hollow barrel, foam on the lip */
    static void wave(int c, int foam) {
        // a smaller swell behind on the right
        P(and(sub(circ(25, 27, 7.5), circ(29.5, 22.5, 3.2)), rect(0, 0, 32, 27)), sh(c, -0.2), 0.7);
        // the main swell: a big disc with the barrel carved out of its upper right
        Shape swell = and(sub(circ(13, 22, 13), circ(21.5, 15.5, 5.2)), rect(3, 0, 26, 27));
        P(swell, c, 0.8);
        // the lip curling over the barrel
        Shape lip = arc(21.5, 15.5, 5.2 + 1.1, 25, 95, 2.3);
        P(lip, c, 0.8);
        P(circ(27.2, 13.4, 1.4), foam, 0.4);
        // foam along the crest and lip, stripes in the water
        P(add(arc(13, 22, 13, 62, 52, 1.6), arc(21.5, 15.5, 6.3, 30, 82, 1.4)), foam, 0.4);
        D(arc(13, 22, 9.5, 95, 60, 1), sh(c, 0.28));
        D(arc(13, 22, 6, 110, 55, 1), sh(c, 0.18));
        D(rect(3, 24.5, 26, 2.5), sh(c, -0.3));
        px(5, 10, foam); px(28, 9, foam); px(24, 7, foam);
    }
    static void lantern(int glow) {
        P(ring(16, 5.5, 2.4, 1.2), IRON_D);
        P(poly(10, 10, 22, 10, 19.5, 7.5, 12.5, 7.5), IRON);
        P(rrect(11, 10, 10, 13, 3), glow, 0.6);
        D(circ(16, 16.5, 2.4), 0xFFFFF0);
        F(rect(11, 10, 1.2, 13), IRON_D); F(rect(19.8, 10, 1.2, 13), IRON_D); F(rect(15.4, 10, 1.2, 13), IRON);
        P(rect(10, 22.5, 12, 2.6), IRON);
        aura(glow, 0.55);
    }
    static void serpent(int c, int belly) {
        double[] p = {5, 25, 9, 6, 22, 30, 25, 9};
        P(tube(3.2, 1.6, p), c);
        for (int k = 1; k < 9; k++) {
            double[] q = bez(k / 10.0, p);
            D(circ(q[0], q[1], 0.9), sh(c, 0.35));
        }
        P(ell(25.5, 8, 3.8, 2.8, -20), c);
        P(poly(23, 6, 21, 2.5, 25, 5.5), sh(c, -0.25));
        px(26, 7, 0xFFEB3B);
        F(line(27, 10, 29, 11, 0.8), RED);
        D(tube(1.2, 0.6, 6, 27, 10, 9, 22, 31, 24, 11), belly);
    }
    static Shape cloud(double cx, double cy, double k) {
        return add(circ(cx - 5 * k, cy + 1, 4.2 * k), circ(cx, cy - 1.5 * k, 5.4 * k), circ(cx + 5 * k, cy + 1, 4.2 * k), rect(cx - 9 * k, cy + 1, 18 * k, 4.2 * k));
    }
    static void stormCloud(int cloudC, int boltC) {
        P(poly(17, 15, 12, 23, 15.5, 23, 13, 29, 21, 20, 17.5, 20, 20, 15), boltC);
        P(cloud(16, 11, 1), cloudC);
        D(rect(7, 14, 18, 1), sh(cloudC, -0.3));
        aura(boltC, 0.3);
    }
    static void rainCloud(int cloudC, int drop) {
        P(cloud(16, 10, 1), cloudC);
        for (int k = 0; k < 5; k++) {
            double x = 8.5 + k * 3.8, y = 19 + (k % 2) * 3;
            P(add(circ(x, y + 1.6, 1.2), poly(x - 1.1, y + 1.3, x, y - 1, x + 1.1, y + 1.3)), drop);
        }
        hl(13, 6);
    }
    static void trident(int c, int gemC) {
        P(lineB(16, 11, 16, 29, 2.2), c);
        P(poly(16, 2, 18, 7.5, 17, 12, 15, 12, 14, 7.5), c);
        P(add(quad(2, 16, 13, 9.5, 13, 9, 6), poly(7.4, 7, 9, 2.5, 10.6, 7)), c);
        P(add(quad(2, 16, 13, 22.5, 13, 23, 6), poly(21.4, 7, 23, 2.5, 24.6, 7)), c);
        P(rect(12.5, 12.5, 7, 2), sh(c, -0.15));
        P(poly(14.5, 16, 16, 14.2, 17.5, 16, 16, 17.8), gemC);
        aura(gemC, 0.3);
        hl(15, 4);
    }
    static void conduit(int eyeC) {
        P(sub(rrect(6, 6, 20, 20, 4), rrect(9.5, 9.5, 13, 13, 3)), 0x2F6F68);
        for (int k = 0; k < 4; k++) D(rot(rect(15.2, 6, 1.4, 3.5), k * 90, 16, 16), 0x1D4A45);
        P(circ(16, 16, 4.6), 0xF3EDD9);
        D(circ(16, 16, 2.6), eyeC);
        D(circ(16, 16, 1.1), 0x101018);
        hl(14, 14);
        aura(eyeC, 0.5);
    }
    static void tentacle(int c, int sucker) {
        double[] p = {9, 28, 4, 14, 24, 18, 21, 6};
        P(tube(3.8, 1.2, p), c);
        P(circ(18.2, 7.5, 2.2), c);
        for (int k = 1; k < 8; k++) {
            double[] q = bez(k / 9.0, p);
            double r = 1.4 - k * 0.1;
            P(circ(q[0] + 1.6, q[1] + 0.6, r), sucker, 0.5);
        }
        hl(6, 20); hl(7, 17);
    }
    static void sprout(int leaf) {
        P(ell(16, 26.5, 9, 2.6), EARTH);
        P(lineB(16, 26, 16, 14, 1.8), LEAF_D);
        P(ell(11, 12.5, 5.2, 2.8, -32), leaf);
        P(ell(21, 10.5, 5.8, 3, 28), leaf);
        D(line(8, 14, 14, 12, 0.7), sh(leaf, -0.3));
        D(line(17.5, 12, 24.5, 9, 0.7), sh(leaf, -0.3));
        spark(25, 18, sh(leaf, 0.4));
    }
    static void wheat(int c) {
        for (int s = -1; s <= 1; s++) {
            double bx = 16 + s * 4.5, by = 27, tx = 16 + s * 6.5, ty = 9 + Math.abs(s) * 2;
            P(line(bx * 0.6 + 16 * 0.4, by, tx, ty + 5, 1.2), sh(c, -0.3));
            for (int k = 0; k < 4; k++) {
                double y = ty + k * 2.2;
                P(ell(tx - 1.4, y, 1.5, 1.1, -30), c);
                P(ell(tx + 1.4, y, 1.5, 1.1, 30), c);
            }
            P(ell(tx, ty - 1.6, 1.1, 1.8), c);
        }
        P(rect(11.5, 21, 9, 2), sh(c, -0.35));
    }
    static void tree(int leaf, int fruit) {
        P(poly(14.5, 27, 15, 17, 17, 17, 17.5, 27), WOOD);
        P(add(circ(16, 11, 6.6), circ(10.5, 14.5, 4.8), circ(21.5, 14.5, 4.8)), leaf);
        D(circ(13, 9, 2), sh(leaf, 0.3));
        int[][] f = {{11, 15}, {19, 9}, {21, 16}, {15, 14}};
        for (int[] q : f) { px(q[0], q[1], fruit); px(q[0] + 1, q[1], sh(fruit, -0.3)); }
    }
    static void seed(int c) {
        P(ell(16, 18, 6, 8.5, 25), c);
        D(quad(0.8, 13, 12, 17, 18, 18, 25), sh(c, -0.35));
        P(ell(20, 6.5, 3.2, 1.6, -30), LEAF);
        P(line(18, 10, 19, 7, 1), LEAF_D);
        aura(XP, 0.35);
        hl(13, 12); hl(13, 13);
    }
    static void tornado(int c) {
        for (int k = 0; k < 6; k++) {
            double w = 11 - k * 1.6, y = 7 + k * 3.4, x = 16 + Math.sin(k * 0.9) * 1.8;
            P(ell(x, y, w, 2), k % 2 == 0 ? c : sh(c, -0.12));
        }
        px(5, 12, sh(c, -0.3)); px(27, 17, sh(c, -0.3)); px(24, 24, LEAF);
    }
    static void xpOrb(int c) {
        P(circ(16, 16, 8), c);
        D(ring(16, 16, 8, 6.6), sh(c, -0.35));
        D(arc(16, 16, 4.4, 100, 120, 1.6), sh(c, 0.5));
        D(star(16, 16, 4, 2.4, 0.8, -90), 0xFFFFFF);
        aura(c, 0.5);
        sparkBig(24, 7, 0xFFFFFF);
    }
    static void flask(int liquid) {
        P(rect(13.6, 6.5, 4.8, 7), 0xBFE6F2, 0.4);
        P(circ(16, 19.5, 7.4), 0xBFE6F2, 0.4);
        P(and(circ(16, 19.5, 6.2), rect(0, 17.5, 32, 10)), liquid);
        P(rect(13, 4, 6, 3), WOOD);
        px(14, 21, sh(liquid, 0.5)); px(17, 23, sh(liquid, 0.5)); px(19, 20, sh(liquid, 0.5));
        hl(11, 16); hl(11, 17); hl(14, 8);
        aura(liquid, 0.3);
    }
    static void carrot(int c) {
        P(poly(8, 9.5, 15.5, 10.5, 25, 26, 23, 26.5, 8.5, 15.5), c);
        D(line(11, 14, 14, 13, 0.9), sh(c, -0.35));
        D(line(15, 18.5, 17.5, 17.5, 0.9), sh(c, -0.35));
        D(line(18.5, 22, 20.5, 21.5, 0.9), sh(c, -0.35));
        P(ell(7, 6, 3.4, 1.4, -50), LEAF);
        P(ell(10.5, 5, 3.4, 1.4, -100), LEAF);
        P(ell(5, 9, 3, 1.3, -10), LEAF_D);
        hl(10, 11);
    }
    static void skull(int eyes) {
        P(circ(16, 13, 8), BONE);
        P(rect(11, 17, 10, 6.5), BONE);
        F(circ(12.8, 14, 2.2), 0x1A1416);
        F(circ(19.2, 14, 2.2), 0x1A1416);
        px(12, 13, eyes); px(19, 13, eyes);
        F(poly(15, 19.5, 17, 19.5, 16, 17.2), 0x1A1416);
        for (int k = 0; k < 4; k++) D(rect(12.6 + k * 2, 21.5, 0.8, 2), 0x8A7F6C);
        aura(eyes, 0.3);
    }
    static void flower(int petal, int centre) {
        P(quad(1.6, 16, 27, 14, 22, 16, 17), LEAF_D);
        P(ell(12, 23, 3.4, 1.5, -30), LEAF);
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(k * 60 - 90);
            P(ell(16 + Math.cos(a) * 5, 12 + Math.sin(a) * 5, 3.6, 2.3, k * 60 - 90), petal);
        }
        P(circ(16, 12, 2.8), centre);
        hl(15, 11);
    }
    static void gear(int c) {
        Shape g = circ(16, 16, 8);
        for (int k = 0; k < 8; k++) g = add(g, rot(rect(14, 4.5, 4, 5), k * 45, 16, 16));
        P(sub(g, circ(16, 16, 3.2)), c);
        D(ring(16, 16, 6, 5), sh(c, -0.25));
        hl(11, 10); hl(10, 11);
    }
    static void saw(int c) {
        Shape g = circ(16, 16, 9.5);
        for (int k = 0; k < 14; k++) g = add(g, rot(poly(15, 6.8, 18, 6.8, 15, 3.5), k * 360.0 / 14, 16, 16));
        P(sub(g, circ(16, 16, 2.2)), c);
        D(ring(16, 16, 5, 4), sh(c, -0.3));
        D(arc(16, 16, 7.5, 100, 60, 1), sh(c, 0.4));
    }
    static void pumpkin(int c) {
        P(ell(16, 18.5, 11, 8), c);
        D(ell(16, 18.5, 4, 7.6), sh(c, -0.2));
        D(ell(16, 18.5, 2, 7.6), sh(c, 0.12));
        P(rect(14.6, 8, 3, 4.5), LEAF_D);
        P(ell(20.5, 9.5, 3.2, 1.4, 20), LEAF);
        hl(9, 14); hl(8, 15);
    }
    static void moon(int c) {
        P(sub(circ(15, 16, 9.5), circ(20.5, 12.5, 8)), c);
        D(circ(10, 19, 1.3), sh(c, -0.2));
        D(circ(12, 24, 0.9), sh(c, -0.2));
        spark(22, 22, 0xFFFFFF);
        spark(25, 8, sh(c, 0.4));
        aura(c, 0.4);
    }
    static void apple(int c) {
        P(add(circ(13, 18.5, 6.8), circ(19, 18.5, 6.8)), c);
        P(line(16, 12, 17.5, 7.5, 1.3), WOOD_D);
        P(ell(20.5, 8.5, 3, 1.5, -25), LEAF);
        hl(10, 15); hl(11, 14); hl(10, 16);
    }
    static void vine(int c, int flower) {
        P(cubic(1.8, 8, 28, 22, 22, 6, 12, 22, 4), LEAF_D);
        double[][] lv = {{11, 23, -30}, {18, 19.5, 40}, {12, 14, -40}, {18.5, 9, 30}};
        for (double[] l : lv) P(ell(l[0], l[1], 3.6, 1.8, l[2]), c);
        P(circ(22, 15, 2.2), flower);
        P(circ(9, 9, 1.8), flower);
        px(22, 15, YELLOW); px(9, 9, YELLOW);
    }
    static void mushroom(int c) {
        P(rrect(13, 14, 6, 12, 3), CREAM);
        P(and(ell(16, 15, 11, 8), rect(0, 0, 32, 15.5)), c);
        D(circ(11, 11, 1.6), WHITE); D(circ(18, 9, 1.8), WHITE); D(circ(22, 13, 1.2), WHITE); D(circ(15, 13.5, 1), WHITE);
        D(rect(6, 14.5, 20, 1), sh(c, -0.4));
    }
    static void spiral(int c) {
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i <= 120; i++) {
            double t = i / 120.0, a = t * Math.PI * 5, rr = 1 + t * 10.5;
            double x = 16 + Math.cos(a) * rr, y = 16 + Math.sin(a) * rr;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        P(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(p), c);
        P(circ(16, 16, 1.6), 0xFFFFFF);
        aura(c, 0.25);
    }
    static void prism() {
        F(line(2, 18, 12, 16.5, 1.4), 0xFFFFFF);
        int[] rb = {0xFF4A4A, 0xFFA43A, 0xFFF04A, 0x5CFF7A, 0x4AB8FF, 0xA35CFF};
        for (int k = 0; k < 6; k++) F(lineB(19, 16, 30, 11 + k * 2.2, 1.2), rb[k]);
        P(poly(16, 5, 25.5, 25, 6.5, 25), 0xCFEFFF, 0.6);
        D(poly(16, 5, 16, 25, 6.5, 25), 0xE8F8FF);
        hl(15, 8); hl(14, 10);
        aura(0xFFFFFF, 0.25);
    }
    static Shape heartShape(double cx, double cy, double k) {
        return add(circ(cx - 4 * k, cy - 2.5 * k, 5.2 * k), circ(cx + 4 * k, cy - 2.5 * k, 5.2 * k),
                poly(cx - 8.8 * k, cy - 0.5 * k, cx + 8.8 * k, cy - 0.5 * k, cx, cy + 10 * k));
    }
    static void heart(int c, boolean core) {
        P(heartShape(16, 15, 1), c);
        if (core) {
            D(circ(16, 15, 3.5), sh(c, 0.35));
            D(circ(16, 15, 1.6), 0xFFFFFF);
            aura(c, 0.5);
        }
        hl(10, 10); hl(11, 9); hl(10, 11);
    }
    static void chalice(int c, int fill) {
        P(poly(8.5, 7, 23.5, 7, 21.5, 15, 16, 18, 10.5, 15), c);
        P(rect(15, 17, 2, 6), c);
        P(ell(16, 24.5, 6, 2), sh(c, -0.1));
        P(ell(16, 7.2, 7.2, 1.8), fill);
        P(circ(12, 5, 1.6), RED); P(circ(16, 4, 1.8), ORANGE); P(circ(20, 5, 1.6), 0x8E44AD);
        P(poly(14.8, 11, 16, 9.6, 17.2, 11, 16, 12.4), 0x46D0FF);
        hl(10, 9);
        sparkBig(25, 13, 0xFFFFFF);
    }
    static void drop(int c) {
        P(add(circ(16, 19.5, 6.5), poly(10.2, 17.5, 16, 5, 21.8, 17.5)), c);
        D(arc(16, 19.5, 4.4, 150, 70, 1.2), sh(c, 0.5));
        hl(13, 17);
    }
    static void hook(int c, double ox) {
        P(ring(19 + ox, 6, 2, 1), c);
        P(add(lineB(19 + ox, 8, 19 + ox, 19.5, 1.8), arc(15 + ox, 19.5, 4, 180, 180, 1.8), lineB(11 + ox, 19.5, 11 + ox, 15.5, 1.8)), c);
        P(poly(9.5 + ox, 16.5, 11.2 + ox, 13, 12.6 + ox, 16.5), c);
        hl((int) (18 + ox), 10);
    }
    static void pearl(int c) {
        P(circ(16, 16.5, 8), c, 0.6);
        D(circ(16, 16.5, 5.5), sh(c, 0.22));
        D(circ(13.5, 13.5, 2.6), sh(c, 0.5));
        hl(12, 12); hl(13, 12); hl(12, 13);
        sparkBig(24, 8, 0xFFFFFF);
        aura(c, 0.35);
    }
    static void lureFly(int body) {
        // a spoon lure on a line: a shiny teardrop with a red tail tag and a hook
        F(line(16, 3, 16, 8, 0.8), 0xE0E0E0);
        P(ring(16, 9, 1.6, 0.7), SILVER);
        P(add(circ(16, 17.5, 5.6), poly(11.6, 15, 16, 9.5, 20.4, 15)), body);
        D(add(circ(14.2, 16, 2.2)), sh(body, 0.45));
        D(arc(16, 17.5, 4.2, 220, 100, 0.9), sh(body, -0.3));
        P(poly(14, 22.5, 18, 22.5, 16, 26.5), RED);
        P(add(lineB(16, 23, 16, 27, 1.2), arc(13.6, 27, 2.4, 180, 180, 1.2)), SILVER);
        P(poly(10.4, 27.4, 11.2, 25, 12.2, 27.4), SILVER);
        hl(13, 14); hl(14, 13);
        spark(23, 13, 0xFFFFFF);
    }
    static void fish(int c, int fin) {
        P(poly(20, 16, 27, 9.5, 26, 16, 27, 22.5), fin);
        P(poly(11, 11, 17, 7, 18, 11.5), fin);
        P(ell(14, 16, 9, 5.6), c);
        D(and(ell(14, 16, 9, 5.6), rect(0, 17.5, 32, 6)), sh(c, 0.25));
        D(line(15, 11, 15, 21, 1), sh(c, -0.25));
        D(line(18.5, 12, 18.5, 20, 1), sh(c, -0.25));
        F(circ(9, 14.5, 1.5), 0xFFFFFF); px(8, 14, 0x101010);
        P(poly(13, 19, 16, 23.5, 17.5, 19.5), fin);
    }
    static void twinHooks(int c) {
        hook(c, -4.5);
        hook(sh(c, -0.12), 3.5);
    }
    static void dolphin(int c) {
        P(add(ell(16, 14.5, 10, 4.4, -28), ell(25.5, 8.8, 3, 1.4, -28)), c);
        D(and(ell(16, 14.5, 10, 4.4, -28), rot(rect(4, 15, 26, 6), -28, 16, 14.5)), 0xDDEBF5);
        P(poly(14, 11, 16, 5, 18.5, 10.5), sh(c, -0.1));
        P(poly(9, 19, 4.5, 23.5, 7, 18, 4, 16, 9, 17.5), c);
        P(poly(16.5, 17, 15, 21.5, 19, 17.5), sh(c, -0.15));
        px(21, 10, 0x101018);
        F(add(ell(9, 27, 5, 1.4), ell(23, 26, 4, 1.2)), FOAM);
    }
    static void pearlShell(int shell, int pearlC) {
        P(and(ell(16, 13, 10.5, 7), rect(0, 0, 32, 13.5)), sh(shell, -0.1));
        P(and(ell(16, 19, 11, 6.5), rect(0, 19, 32, 8)), shell);
        P(rect(5, 18.5, 22, 1.6), sh(shell, -0.35));
        for (int k = -2; k <= 2; k++) {
            D(line(16, 12.5, 16 + k * 4.2, 7.5, 0.7), sh(shell, -0.28));
            D(line(16, 19.5, 16 + k * 4.4, 24.8, 0.7), sh(shell, -0.28));
        }
        P(circ(16, 16, 3.8), pearlC, 0.6);
        hl(14, 14); hl(15, 14);
        sparkBig(23, 8, 0xFFFFFF);
    }
    static void hourglass(int sand) {
        P(rect(8, 4.5, 16, 2.6), WOOD);
        P(rect(8, 25, 16, 2.6), WOOD);
        P(rect(8.5, 6, 1.6, 20), WOOD_D);
        P(rect(21.9, 6, 1.6, 20), WOOD_D);
        P(add(poly(11, 7, 21, 7, 16.8, 16, 15.2, 16), poly(15.2, 16, 16.8, 16, 21, 25, 11, 25)), 0xCDEBF5, 0.4);
        P(poly(13, 10, 19, 10, 16.5, 15, 15.5, 15), sand);
        P(poly(12.3, 25, 19.7, 25, 16, 20.5), sand);
        F(line(16, 15.5, 16, 21, 0.7), sand);
        hl(12, 8);
    }
    static void net(int c) {
        Shape clip = circ(16, 16, 10.5);
        Area a = new Area();
        for (int k = -3; k <= 3; k++) {
            a.add(new Area(lineB(16 + k * 6.4 - 14, 2, 16 + k * 6.4 + 14, 30, 1.3)));
            a.add(new Area(lineB(16 + k * 6.4 + 14, 2, 16 + k * 6.4 - 14, 30, 1.3)));
        }
        P(and(a, clip), c, 0.6);
        P(ring(16, 16, 11.2, 10), sh(c, -0.25));
        P(circ(8, 8.5, 2), RED); P(circ(24, 8.5, 2), RED); P(circ(16, 27, 2), RED);
        fishTiny(14, 17, 0xFFB74D);
    }
    static void fishTiny(double x, double y, int c) {
        P(add(ell(x, y, 3, 1.8), poly(x + 2.4, y, x + 4.4, y - 1.8, x + 4.4, y + 1.8)), c);
        px((int) x - 2, (int) y - 1, 0x101010);
    }
    static void bubbles(int c) {
        double[][] b = {{11, 20, 5}, {19, 13, 3.6}, {21.5, 23, 2.8}, {12, 9, 2.4}, {23, 6, 1.8}, {6.5, 13, 1.5}};
        for (double[] q : b) {
            P(circ(q[0], q[1], q[2]), sh(c, -0.35), 0.4);
            D(ring(q[0], q[1], q[2], q[2] - 1), c);
            px((int) (q[0] - q[2] * 0.45), (int) (q[1] - q[2] * 0.5), 0xFFFFFF);
        }
    }
    static void note(int c) {
        P(poly(13, 7.5, 25, 5, 25, 8, 13, 10.5), c);
        P(lineB(13.6, 9, 13.6, 22, 1.6), c);
        P(lineB(24.4, 6.5, 24.4, 20, 1.6), c);
        P(ell(11, 22.5, 3.4, 2.5, -20), c);
        P(ell(21.8, 20.5, 3.4, 2.5, -20), c);
        hl(10, 21); hl(21, 19);
        spark(6, 9, 0xFFFFFF);
        aura(c, 0.35);
    }
    static void coral(int c) {
        P(ell(16, 26.5, 8, 2), STONE_D);
        P(add(quad(2.6, 16, 27, 15, 18, 16, 10), quad(2.2, 15.5, 19, 9, 17, 8, 9), quad(2.2, 16.5, 17, 23, 15, 24, 8),
                quad(1.8, 9, 14, 6, 12, 6, 7), quad(1.6, 22, 13, 26, 11, 26, 6), quad(1.6, 16, 12, 18, 7, 17.5, 4)), c);
        for (double[] q : new double[][]{{8, 9}, {6, 7}, {24, 8}, {26, 6}, {17.5, 4}, {16, 10}}) P(circ(q[0], q[1], 1.3), sh(c, 0.3));
        px(12, 20, sh(c, 0.4)); px(19, 16, sh(c, 0.4));
    }
    static void starfish(int c) {
        P(star(16, 16.5, 5, 11.5, 4.6, -90), c);
        for (int k = 0; k < 5; k++) {
            double a = Math.toRadians(-90 + k * 72);
            D(circ(16 + Math.cos(a) * 5.5, 16.5 + Math.sin(a) * 5.5, 0.8), sh(c, 0.4));
            D(circ(16 + Math.cos(a) * 8, 16.5 + Math.sin(a) * 8, 0.6), sh(c, 0.4));
        }
        D(circ(16, 16.5, 1.5), sh(c, -0.25));
        sparkBig(25, 25, 0xFFFFFF);
    }
    static void boat(int hull, int sail) {
        P(lineB(16, 4.5, 16, 19, 1.4), WOOD_D);
        P(poly(17, 5.5, 26, 16.5, 17, 16.5), sail, 0.6);
        P(poly(15, 7, 15, 16.5, 8, 16.5), sh(sail, -0.08), 0.6);
        P(poly(16.5, 4, 21, 5, 16.5, 6), RED);
        P(poly(4, 18, 28, 18, 24.5, 24.5, 7.5, 24.5), hull);
        D(rect(4, 18, 24, 1.4), sh(hull, 0.3));
        D(rect(6, 21, 20, 0.9), sh(hull, -0.3));
        F(add(arc(9, 28, 3, 20, 140, 1.2), arc(16, 28, 3, 20, 140, 1.2), arc(23, 28, 3, 20, 140, 1.2)), FOAM);
    }
    static void sharkFin(int c) {
        P(poly(9, 22, 17, 5, 20, 7.5, 24.5, 22), c);
        D(poly(17, 5, 20, 7.5, 24.5, 22, 19, 22), sh(c, -0.18));
        D(line(14, 15, 16, 13, 0.8), 0xF5F5F5);
        F(add(ell(16, 23.5, 12, 1.4)), WATER);
        F(add(arc(7, 26, 3, 20, 140, 1.2), arc(25, 26, 3, 20, 140, 1.2), arc(16, 27.5, 3, 20, 140, 1.2)), FOAM);
        px(5, 23, FOAM); px(27, 23, FOAM);
    }
    static void nautilus(int c, int stripe) {
        P(circ(16, 16, 9.5), c);
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i <= 80; i++) {
            double t = i / 80.0, a = -t * Math.PI * 3.5, rr = 1.2 + t * 8;
            double x = 17 + Math.cos(a) * rr, y = 16 + Math.sin(a) * rr;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        D(new BasicStroke(1f).createStrokedShape(p), sh(c, -0.35));
        for (int k = 0; k < 6; k++) D(rot(lineB(16, 6.5, 16, 11, 1.2), k * 50 + 10, 16, 16), stripe);
        P(ell(23, 22.5, 3.6, 3), 0x3A2A2A);
        hl(10, 10); hl(11, 9);
    }
    static void key(int c, int gemC) {
        P(ring(11, 11, 5.2, 2.4), c);
        P(rot(lineB(13.5, 13.5, 26, 26, 2.8), 0, 16, 16), c);
        P(rot(rect(21, 22.5, 2.5, 4), -45, 22, 24.5), c);
        P(rot(rect(24, 19.5, 2.5, 3.5), -45, 25, 21), c);
        P(circ(11, 11, 1.6), gemC);
        hl(8, 8); hl(9, 7);
        spark(25, 7, sh(gemC, 0.4));
    }
    // ---------- ability-only glyphs
    static void clones(int c) {
        for (int k = 2; k >= 0; k--) {
            double x = 8 + k * 7.5, y = 9 + (k == 1 ? -1.5 : 1);
            int col = k == 1 ? c : sh(c, -0.35);
            P(rect(x - 3, y, 6, 6), col);
            P(rect(x - 3.2, y + 6.5, 6.4, 8), sh(col, -0.15));
            P(rect(x - 3.2, y + 14.5, 3, 5), sh(col, -0.3));
            P(rect(x + 0.2, y + 14.5, 3, 5), sh(col, -0.3));
            px((int) (x - 2), (int) (y + 3), 0xFFFFFF); px((int) (x + 1), (int) (y + 3), 0xFFFFFF);
        }
        aura(c, 0.35);
    }
    /** a dragon's head in profile, jaws open, breathing a cone of fire to the right */
    static void dragon(int c) {
        // fire first, so the head sits on top of it
        double ph = frames > 1 ? frame / (double) frames : 0;
        P(poly(17, 15.5, 29, 9 + Math.sin(ph * 6.28) * 0.8, 30, 16, 29, 23 - Math.sin(ph * 6.28) * 0.8), ORANGE);
        P(poly(17, 15.5, 27, 12, 28, 16, 27, 20), YELLOW, 0.5);
        P(poly(17, 15.5, 24, 14.5, 24.5, 16, 24, 17.5), 0xFFFDE7, 0.3);
        // neck and skull
        P(poly(4, 28, 3, 20, 6, 13, 11, 10, 17, 11, 21, 13.5, 16, 14.5, 12, 15.5), c);
        // horns sweeping back
        P(poly(9, 11, 2.5, 5, 4, 4, 11.5, 9.5), sh(c, 0.25));
        P(poly(12.5, 10.3, 9, 3, 10.5, 2.5, 14.5, 10), sh(c, 0.1));
        // upper jaw (open), lower jaw
        P(poly(12, 15, 21, 13.5, 21.5, 15, 13, 17), sh(c, -0.1));
        P(poly(9, 18, 13, 17.5, 20, 19.5, 19.5, 21, 11, 22.5, 7, 24), sh(c, -0.2));
        F(poly(13, 17, 21.5, 15, 20, 19.5, 13, 17.5), 0x3A0A05);
        px(19, 16, 0xFFFFFF); px(16, 16, 0xFFFFFF); px(18, 18, 0xFFFFFF);
        // eye, nostril, neck spikes, scales
        F(poly(11, 12, 14, 11.5, 13, 13), 0xFFEB3B);
        px(13, 12, 0x101010);
        px(20, 14, 0x1A0500);
        for (int k = 0; k < 4; k++) P(poly(3 + k * 0.4, 25 - k * 4, 0.5 + k * 0.6, 23 - k * 4, 3.5 + k * 0.6, 22.5 - k * 4), sh(c, 0.2));
        for (int k = 0; k < 3; k++) D(arc(8, 22 - k * 3.5, 1.6, 200, 140, 0.8), sh(c, 0.3));
        aura(ORANGE, 0.45);
    }
    static void boostCoin(int c) {
        coin(c, sh(c, -0.4), 13.5, 17, 8);
        P(poly(20, 12, 25.5, 6, 31, 12, 28, 12, 28, 17, 23, 17, 23, 12), YELLOW);
        aura(c, 0.4);
    }
    static void boostOrb(int c) {
        xpOrb(c);
        P(poly(20, 12, 25.5, 6, 31, 12, 28, 12, 28, 17, 23, 17, 23, 12), YELLOW);
    }

    // ================================================================== what each icon is
    record Ench(String tool, String id, String name, int tier, String kind, String reward) {}

    static int fieldHi, fieldLo;
    static void field(int hi, int lo) { fieldHi = hi; fieldLo = lo; }

    static void fieldFor(Ench e) {
        String k = e.kind(), r = e.reward();
        switch (k) {
            case "EXPLOSION" -> field(0xA33A0B, 0x2E0E03);
            case "LAYER" -> field(0x6D4C33, 0x1F150D);
            case "EFFECT" -> field(0x00838F, 0x031F22);
            case "OVERLOAD" -> field(0x9B1B30, 0x26050B);
            case "LURE", "MULTI_CATCH" -> field(0x0277BD, 0x03182B);
            case "MOMENTUM" -> field(0xC24A00, 0x2A1000);
            case "KEY_FINDER" -> field(0x4E5B6E, 0x12161E);
            default -> {
                switch (r) {
                    case "TOKENS" -> field(0x1E6AA8, 0x071A2E);
                    case "XP" -> field(0x2E7D32, 0x0A220B);
                    case "SHARDS" -> field(0x8E2450, 0x26061A);
                    case "PEARLS" -> field(0x5E35B1, 0x170B30);
                    case "CREDITS" -> field(0x8D6E00, 0x261C00);
                    default -> field(0x37474F, 0x101418);
                }
            }
        }
    }

    static final Map<String, Runnable> ENCH = new HashMap<>();
    static void e(String id, Runnable r) { ENCH.put(id, r); }

    static {
        // ---------------- pickaxe (Tokens are light blue)
        e("haste", () -> { pickaxe(0x67E8F9, WOOD); for (int k = 0; k < 3; k++) F(line(4, 20 + k * 2.5, 9 - k, 20 + k * 2.5, 1), FOAM); });
        e("swiftness", () -> wingedBoot(0x5C6BC0, WHITE));
        e("token_greed", () -> coin(TOKEN, TOKEN_D));
        e("coin_greed", () -> magnet(TOKEN));
        e("experienced", () -> crystalBall(TOKEN));
        e("token_finder", () -> magnifier(TOKEN));
        e("explosive", () -> bomb(ORANGE));
        e("jackpot", () -> coinStack(TOKEN, TOKEN_D));
        e("wisdom", () -> book(0x1D5C9B, TOKEN));
        e("ruby_vein", () -> rock(STONE, 0xFF4D6D, true));
        e("credit_finder", () -> creditStar(CREDIT, false));
        e("token_vein", () -> rock(STONE, TOKEN, false));
        e("blast", () -> burst(ORANGE, YELLOW));
        e("shockwave", () -> rings(0x80DEEA));
        e("token_hoarder", () -> sack(0x8D6E4A, TOKEN));
        e("treasure_hunter", () -> chest(YELLOW));
        e("momentum_pickaxe", IconGen::chevrons);
        e("lucky_strike", () -> clover(0x4CD964));
        e("merchants_eye", () -> eye(TOKEN));
        e("detonate", () -> dynamite(RED));
        e("scholar", () -> scroll(TOKEN_D));
        e("token_geyser", () -> geyser(WATER, TOKEN));
        e("tremor", () -> crack(STONE));
        e("enlightenment", () -> sun(YELLOW));
        e("abyssal_greed", () -> voidOrb(0xB388FF));
        e("gem_sense", () -> gem(0x5CE1FF));
        e("mega_jackpot", () -> crown(GOLD, TOKEN));
        e("sunken_treasure", () -> anchor(0x9FB3C0));
        e("overload", () -> bolt(0xFF5252));
        e("depth_charge", () -> seaMine(RED));
        e("sunken_merchant", () -> scales(0x7FA7B5, TOKEN));
        e("token_tsunami", () -> wave(0x2E8FE0, FOAM));
        e("deep_scholar", () -> lantern(0x9BE7FF));
        e("credit_surge", () -> creditStar(CREDIT, true));
        e("seismic_collapse", () -> quake(ORANGE));
        e("leviathans_greed", () -> serpent(0x1F8A7A, TOKEN));
        e("riptide_overload", () -> stormCloud(0x546E7A, 0x7FDBFF));
        e("poseidons_fortune", () -> trident(GOLD, TOKEN));
        e("conduit_core", () -> conduit(0x4FC3F7));
        e("krakens_wrath", () -> tentacle(0xB0306A, 0xFFB3D1));
        // ---------------- hoe (XP green, Shards pink)
        e("fleet_foot", () -> feather(0xB9F6CA));
        e("green_thumb", () -> sprout(LEAF));
        e("token_harvest", () -> wheat(0xE8C35A));
        e("market_value", () -> tree(LEAF, XP));
        e("wisdom_sprout", () -> bigShard(SHARD));
        e("token_seed", () -> seed(0xC9A15A));
        e("sweep", () -> tornado(0xCFE8D0));
        e("lucky_harvest", () -> clover(0x7CFF5C));
        e("coin_crop", () -> xpOrb(XP));
        e("spring_step", () -> wingedBoot(0x6D8F3A, 0xE8FFD0));
        e("credit_seed", () -> creditStar(CREDIT, false));
        e("scythe", () -> scythe(0xCFD8DC, WOOD));
        e("plow", () -> hoe(SILVER, WOOD));
        e("fertilizer", () -> flask(XP));
        e("ruby_root", () -> crystals(SHARD));
        e("enlightened_harvest", () -> sun(0xE6FF8A));
        e("momentum_hoe", IconGen::chevrons);
        e("golden_harvest", () -> carrot(GOLD));
        e("farmers_market", () -> eye(XP));
        e("token_crop", () -> scroll(LEAF_D));
        e("reaper", () -> skull(XP));
        e("token_sprout", () -> flower(0xB2FF59, YELLOW));
        e("tractor", () -> gear(0xB0BEC5));
        e("gold_rush", () -> gem(SHARD));
        e("bountiful", () -> pumpkin(ORANGE));
        e("sage", IconGen::prism);
        e("harvest_moon", () -> moon(0xFFF2B0));
        e("cash_crop", () -> apple(0xE53935));
        e("overgrowth", () -> vine(LEAF, PINK));
        e("crimson_bloom", () -> mushroom(0xD32F2F));
        e("whirlwind", () -> spiral(0xA5F28A));
        e("token_bloom", () -> flower(0xF48FB1, 0xFFF59D));
        e("golden_field", () -> wheat(GOLD));
        e("credit_grove", () -> tree(0x388E3C, CREDIT));
        e("ancient_knowledge", () -> stormCloud(0x6A4A63, SHARD));
        e("combine_harvester", () -> saw(0xCFD8DC));
        e("gaias_blessing", () -> heart(0x66E07A, true));
        e("wild_growth", () -> vine(0x2EA043, YELLOW));
        e("demeters_gift", () -> chalice(GOLD, XP));
        e("monsoon", () -> rainCloud(0x8FA4B3, WATER));
        // 25A: the farm's Token enchants
        e("token_seedling", () -> sprout(TOKEN));
        e("token_roots", () -> crystals(TOKEN));
        e("token_orchard", () -> tree(LEAF, TOKEN));
        e("token_blossom", () -> flower(TOKEN, 0xE1F5FE));
        e("token_rain", () -> rainCloud(0x5C7A93, TOKEN));
        // ---------------- rod (Pearls purple)
        e("chum", () -> drop(0xC62828));
        e("lure", () -> hook(SILVER, 0));
        e("ruby_greed", () -> pearl(PEARL));
        e("token_lure", () -> lureFly(0xFF7043));
        e("fishmonger", () -> fish(0x90A4AE, 0x607D8B));
        e("ruby_finder", () -> magnifier(PEARL));
        e("double_hook", () -> twinHooks(SILVER));
        e("lucky_catch", () -> clover(0x5CE0A0));
        e("dolphins_grace", () -> dolphin(0x7FA8C9));
        e("anglers_wisdom", () -> book(0x4A2C82, PEARL));
        e("token_catch", () -> pearlShell(0xD7CCC8, PEARL));
        e("sunken_chest", () -> chest(PEARL));
        e("wisdom_pearl", () -> crystalBall(PEARL));
        e("credit_pearl", () -> creditStar(CREDIT, false));
        e("quick_bite", () -> hourglass(0xF4D58D));
        e("crimson_tide", () -> wave(0x8E5CF0, 0xF3E5FF));
        e("momentum_rod", IconGen::chevrons);
        e("golden_catch", () -> fish(GOLD, GOLD_D));
        e("net_cast", () -> net(0xD7C49E));
        e("ruby_geyser", () -> geyser(0x7E57C2, PEARL));
        e("market_fresh", () -> scales(0xB0BEC5, PEARL));
        e("token_current", () -> bubbles(0xB39DDB));
        e("deep_knowledge", () -> lantern(0xD1B3FF));
        e("siren_song", () -> note(0xF48FB1));
        e("token_whirlpool", () -> spiral(0xB388FF));
        e("ruby_reef", () -> coral(0xFF7FA8));
        e("pirates_booty", () -> skull(0xFFD54F));
        e("legendary_catch", () -> starfish(0xFF8A50));
        e("trawler", () -> boat(WOOD, WHITE));
        e("feeding_frenzy", () -> sharkFin(0x78909C));
        e("ruby_tsunami", () -> wave(0x5E35B1, 0xE1D0FF));
        e("sage_of_the_sea", () -> eye(PEARL));
        e("credit_trench", () -> creditStar(CREDIT, true));
        e("abyssal_call", () -> nautilus(0xF3E0C0, 0xB5603A));
        e("leviathans_hoard", () -> serpent(0x4527A0, PEARL));
        e("riptide", () -> stormCloud(0x455A64, 0xB388FF));
        e("poseidons_blessing", () -> trident(GOLD, PEARL));
        e("conduit_blessing", () -> conduit(PEARL));
        e("krakens_grasp", () -> tentacle(0x7B1FA2, 0xE1BEE7));
        e("heart_of_the_sea", () -> heart(0x29B6F6, true));
    }

    static final int[] KEY_COL = {0xCFD8DC, 0x4FC3F7, 0xB388FF, 0xFFD54F, 0x26E0C8};

    static void drawEnchant(Ench e) {
        Runnable r = ENCH.get(e.id());
        if (r != null) { r.run(); return; }
        if (e.kind().equals("KEY_FINDER")) {
            String[] tiers = {"common", "rare", "epic", "legendary", "abyssal"};
            int t = 0;
            for (int i = 0; i < tiers.length; i++) if (e.id().contains("_" + tiers[i] + "_")) t = i;
            key(KEY_COL[t], t == 4 ? 0x000000 | 0x7C4DFF : 0xFF4D6D);
            return;
        }
        // anything new in enchants.yml gets a fitting default
        switch (e.kind()) {
            case "EXPLOSION" -> burst(ORANGE, YELLOW);
            case "LAYER" -> crack(STONE);
            case "EFFECT" -> sun(0x80DEEA);
            case "OVERLOAD" -> bolt(0xFF5252);
            case "LURE" -> hook(SILVER, 0);
            case "MULTI_CATCH" -> net(0xD7C49E);
            case "MOMENTUM" -> chevrons();
            default -> {
                switch (e.reward()) {
                    case "XP" -> xpOrb(XP);
                    case "SHARDS" -> bigShard(SHARD);
                    case "PEARLS" -> pearl(PEARL);
                    case "CREDITS" -> creditStar(CREDIT, false);
                    default -> coin(TOKEN, TOKEN_D);
                }
            }
        }
    }

    // ---------------- perks
    record Perk(String tool, String id, String name, int rarity, String main) {}
    static final Map<String, Runnable> PERK = new HashMap<>();
    static void p(String id, Runnable r) { PERK.put(id, r); }
    static {
        p("pebble_luck", () -> rock(STONE, 0xFFE082, false));
        p("miners_grit", () -> pickaxe(0x90A4AE, WOOD));
        p("quick_strike", () -> bolt(0xFFE45C));
        p("token_tide", () -> wave(0x2E8FE0, FOAM));
        p("deep_focus", () -> eye(TOKEN));
        p("blast_core", () -> bomb(ORANGE));
        p("coral_fortune", () -> coral(0xFF7FA8));
        p("twin_veins", () -> crystals(0x7FDBFF));
        p("lucky_charge", () -> clover(0x4CD964));
        p("abyssal_vein", () -> gem(0x9C6BFF));
        p("shockwave", () -> rings(0xFFB74D));
        p("riches_below", () -> chest(YELLOW));
        p("leviathans_hoard", () -> serpent(0x1F8A7A, TOKEN));
        p("tsunami_strike", () -> trident(0x80DEEA, TOKEN));
        p("heart_of_ocean_p", () -> heart(0x29B6F6, true));
        p("green_thumb", () -> sprout(LEAF));
        p("pocket_change", () -> coin(MONEY, 0x1E8E4E));
        p("quick_harvest", () -> scythe(0xCFD8DC, WOOD));
        p("harvest_moon", () -> moon(0xFFF2B0));
        p("market_day", () -> sack(0x8D6E4A, MONEY));
        p("wide_swing", () -> hoe(SILVER, WOOD));
        p("golden_fields", () -> wheat(GOLD));
        p("fertile_soil", () -> flask(XP));
        p("bountiful", () -> carrot(ORANGE));
        p("tide_farmer", () -> pumpkin(ORANGE));
        p("sages_bloom", () -> flower(0xFF8A65, YELLOW));
        p("reapers_arc", () -> skull(XP));
        p("krakens_orchard", () -> apple(GOLD));
        p("endless_harvest", () -> tree(LEAF, 0xFF5252));
        p("heart_of_ocean_h", () -> heart(0x29B6F6, true));
        p("shiny_bait", () -> lureFly(0xFFD54F));
        p("patient_angler", () -> hourglass(0xF4D58D));
        p("lucky_hook", () -> hook(GOLD, 0));
        p("pearl_hunter", () -> pearl(PEARL));
        p("swift_line", () -> feather(0xE1F5FE));
        p("double_hook", () -> twinHooks(SILVER));
        p("oyster_king", () -> pearlShell(0xD7CCC8, PEARL));
        p("net_caster", () -> net(0xD7C49E));
        p("sea_charm", () -> nautilus(0xF3E0C0, 0xB5603A));
        p("sirens_song", () -> note(0xF48FB1));
        p("tidal_net", () -> wave(0x8E5CF0, 0xF3E5FF));
        p("deep_current", () -> bubbles(0x80DEEA));
        p("poseidons_blessing", () -> trident(GOLD, PEARL));
        p("leviathans_net", () -> conduit(PEARL));
        p("heart_of_ocean_r", () -> heart(0x29B6F6, true));
    }
    static int perkField(String main) {
        return switch (main) {
            case "TOKENS" -> 0x1E6AA8;
            case "XP" -> 0x2E7D32;
            case "PEARLS" -> 0x5E35B1;
            case "MONEY" -> 0x1B7F4B;
            case "SHARDS" -> 0x8E2450;
            default -> 0x37474F;
        };
    }

    // ================================================================== output
    static Path work, items, models, textures;
    static List<String[]> sheet = new ArrayList<>();      // name, group
    static Map<String, BufferedImage> firstFrames = new LinkedHashMap<>();
    static int count = 0;

    interface Painter { void paint(); }

    static void emit(String name, int nFrames, int frameTime, Painter p) throws IOException {
        frames = nFrames;
        BufferedImage img = new BufferedImage(S, S * nFrames, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < nFrames; f++) {
            frame = f;
            clearGlyph();
            p.paint();
            int[] out = compose();
            img.setRGB(0, f * S, S, S, out, 0, S);
            if (f == 0) {
                BufferedImage first = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
                first.setRGB(0, 0, S, S, out, 0, S);
                firstFrames.put(name, first);
            }
        }
        if (work != null) {
            ImageIO.write(img, "png", textures.resolve(name + ".png").toFile());
            if (nFrames > 1) write(textures.resolve(name + ".png.mcmeta"), "{\"animation\":{\"frametime\":" + frameTime + "}}");
            write(models.resolve(name + ".json"), "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"abyssal:item/" + name + "\"}}");
            write(items.resolve(name + ".json"), "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"abyssal:item/" + name + "\"}}");
        }
        count++;
        frames = 1;
        frame = 0;
    }
    static void write(Path p, String s) throws IOException { Files.writeString(p, s, StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        work = Path.of(a[0]);
        Path gens = Path.of(a[1]);
        Path preview = null;
        for (int i = 2; i < a.length; i++) if (a[i].equals("--preview")) preview = Path.of(a[++i]);
        Path assets = work.resolve("assets/abyssal");
        items = assets.resolve("items");
        models = assets.resolve("models/item");
        textures = assets.resolve("textures/item");
        for (Path p : List.of(items, models, textures)) Files.createDirectories(p);

        // ---- enchants (from the plugin's enchants.yml)
        List<Ench> enchants = new ArrayList<>();
        String tool = null;
        Pattern head = Pattern.compile("^(\\w+):\\s*$");
        Pattern line = Pattern.compile("\\{id: (\\w+), name: \"([^\"]+)\", tier: (\\d+), kind: (\\w+)");
        Pattern rew = Pattern.compile("reward: (\\w+)");
        for (String l : Files.readAllLines(gens.resolve("src/main/resources/enchants.yml"), StandardCharsets.UTF_8)) {
            Matcher h = head.matcher(l);
            if (h.find()) { tool = h.group(1); continue; }
            Matcher m = line.matcher(l);
            if (m.find() && tool != null) {
                Matcher rw = rew.matcher(l);
                enchants.add(new Ench(tool, m.group(1), m.group(2), Integer.parseInt(m.group(3)), m.group(4), rw.find() ? rw.group(1) : ""));
            }
        }
        for (Ench e : enchants) {
            boolean anim = e.tier() >= 5;
            emit("ench_" + e.id(), anim ? 8 : 1, 3, () -> {
                fieldFor(e);
                if (e.kind().equals("KEY_FINDER")) {
                    int t = Math.max(0, Math.min(4, e.tier() - 1));
                    field(sh(KEY_COL[t], -0.45), sh(KEY_COL[t], -0.88));
                }
                medallion(e.kind().equals("MOMENTUM") ? 1 : e.tier(), fieldHi, fieldLo);   // Momentum sits in Tier 1 in game
                drawEnchant(e);
            });
            sheet.add(new String[]{"ench_" + e.id(), "Enchants - " + e.tool(), e.name() + " (T" + e.tier() + ")"});
        }

        // ---- perks (perks.yml)
        List<Perk> perks = new ArrayList<>();
        // 44: since perks.yml v10 most perks have no effects of their own (their rarity gives them), so effects is optional
        // here; without it the card's colour comes from the tool. Before this fix no perk card was drawn at all.
        Pattern pl = Pattern.compile("^  (\\w+):\\s*\\{name: \"([^\"]+)\",\\s*rarity: (\\w+)(?:.*effects: \\{(\\w+):)?");
        List<String> rar = List.of("common", "uncommon", "rare", "epic", "legendary", "universal");
        tool = null;
        for (String l : Files.readAllLines(gens.resolve("src/main/resources/perks.yml"), StandardCharsets.UTF_8)) {
            Matcher h = head.matcher(l);
            if (h.find()) { tool = h.group(1); continue; }
            Matcher m = pl.matcher(l);
            if (m.find() && tool != null && List.of("pickaxe", "hoe", "rod").contains(tool)) {
                String main = m.group(4) != null ? m.group(4) : switch (tool) {
                    case "pickaxe" -> "TOKENS";
                    case "hoe" -> "MONEY";
                    default -> "PEARLS";
                };
                perks.add(new Perk(tool, m.group(1), m.group(2), Math.max(0, rar.indexOf(m.group(3))), main));
            }
        }
        for (Perk p : perks) {
            boolean anim = p.rarity() >= 4;
            emit("perk_" + p.id(), anim ? 10 : 1, 2, () -> {
                int f = perkField(p.main());
                card(p.rarity(), sh(f, -0.15), sh(f, -0.8));
                Runnable r = PERK.get(p.id());
                clearGlyph();
                // perk glyphs are drawn a touch smaller, so the card border shows around them
                T = new AffineTransform();
                T.translate(16, 15.6);
                T.scale(0.84, 0.84);
                T.translate(-16, -16);
                try { if (r != null) r.run(); else xpOrb(XP); } finally { T = null; }
            });
            sheet.add(new String[]{"perk_" + p.id(), "Perks", p.name() + " (" + rar.get(p.rarity()) + ")"});
        }

        // ---- abilities
        Object[][] abilities = {
                {"xp_booster", 0xB2FF59, (Runnable) () -> boostOrb(XP)},
                {"psycho_clone", 0xFF5252, (Runnable) () -> clones(0xFF8A80)},
                {"token_booster", 0x4FC3F7, (Runnable) () -> boostCoin(TOKEN)},
                {"dragon_fury", 0xFF6D00, (Runnable) () -> dragon(0x8D2B0B)},
                {"tidal_wave", 0x00B0FF, (Runnable) () -> wave(0x1E88E5, FOAM)},
                {"luck_of_the_sea", 0xC77DFF, (Runnable) () -> { nautilus(0xF3E0C0, 0xB5603A); clover2(); }},
        };
        for (Object[] ab : abilities) {
            String id = (String) ab[0];
            int col = (Integer) ab[1];
            Runnable r = (Runnable) ab[2];
            emit("ability_" + id, 8, 3, () -> { hexBadge(col); r.run(); });
            sheet.add(new String[]{"ability_" + id, "Abilities + perk roll", id});
        }

        // ---- perk roll menu pieces
        emit("perkui_ticket", 1, 1, () -> { Arrays.fill(bg, 0); ticket(0xB388FF); });
        emit("perkui_ticket_gold", 1, 1, () -> { Arrays.fill(bg, 0); ticket(GOLD); });
        emit("perkui_roll", 6, 2, () -> { Arrays.fill(bg, 0); lever(); });
        emit("perkui_pointer_down", 6, 2, () -> { Arrays.fill(bg, 0); pointer(true); });
        emit("perkui_pointer_up", 6, 2, () -> { Arrays.fill(bg, 0); pointer(false); });
        emit("perkui_light_off", 1, 1, () -> { Arrays.fill(bg, 0); bulb(0x3A3F4B, false); });
        for (int i = 0; i < 6; i++) {
            int c = RARITY[i];
            final int ri = i;
            emit("perkui_light_" + rar.get(i), ri == 5 ? 8 : 1, 2, () -> { Arrays.fill(bg, 0); bulb(ri == 5 ? hsv(frame / 8.0, 0.6, 1) & 0xFFFFFF : c, true); });
        }
        for (String n : List.of("perkui_ticket", "perkui_ticket_gold", "perkui_roll", "perkui_pointer_down", "perkui_pointer_up", "perkui_light_off",
                "perkui_light_common", "perkui_light_uncommon", "perkui_light_rare", "perkui_light_epic", "perkui_light_legendary", "perkui_light_universal"))
            sheet.add(new String[]{n, "Abilities + perk roll", n.substring(7)});

        // ---- 20B: the pet menus (/pets, the egg menu, the egg selector, Delete Pets)
        Map<String, Runnable> petUi = new LinkedHashMap<>();
        petUi.put("pets", () -> paw(0x00E5FF));
        petUi.put("slots", IconGen::petSlots);
        petUi.put("slot_empty", IconGen::slotEmpty);
        petUi.put("slot_buy", () -> lockedSlot(0x8A4B12, GOLD));
        petUi.put("slot_locked", () -> lockedSlot(0x3A3F4B, IRON));
        petUi.put("prev", () -> bigArrow(false, 0x80DEEA));
        petUi.put("next", () -> bigArrow(true, 0x80DEEA));
        petUi.put("back", IconGen::backArrow);
        petUi.put("show_on", () -> eye(0x00E5FF));
        petUi.put("show_off", () -> { eye(0x78909C); auraColor = -1; P(line(6, 26, 26, 6, 2.6), RED); });
        petUi.put("equip_best", () -> { gem(0x40C4FF); upArrow(23, 21, 0x69F0AE); });
        petUi.put("upgrades", IconGen::goldArrow);
        petUi.put("multi", IconGen::multiStar);
        petUi.put("forge", IconGen::anvil);
        petUi.put("unequip_all", () -> redX(RED));
        petUi.put("close", () -> redX(RED));
        petUi.put("cancel", () -> redX(RED));
        petUi.put("confirm", IconGen::check);
        petUi.put("delete", () -> trash(0xE53935));
        petUi.put("delete_off", () -> trash(0x78808A));
        petUi.put("clear", IconGen::eraser);
        petUi.put("below_multi", IconGen::belowMulti);
        petUi.put("forged_on", () -> { paw(GOLD); sparkBig(25, 5, 0xFFFFFF); aura(GOLD, 0.35); });
        petUi.put("forged_off", () -> { paw(0x8E939B); P(line(6, 26, 26, 6, 2.6), RED); });
        petUi.put("howto", () -> book(0x6D4C41, 0xFFD54F));
        petUi.put("luck", () -> { clover(0x5CE0A0); coin(GOLD, GOLD_D, 23.5, 23.5, 4.6); });
        petUi.put("selector", IconGen::eggSelector);
        petUi.put("anim_on", () -> hatchEgg(true));
        petUi.put("anim_off", () -> hatchEgg(false));
        petUi.put("unknown", IconGen::unknownPet);
        petUi.put("all_unlocked", () -> crown(GOLD, 0xFF5252));
        String[] petRar = {"common", "uncommon", "rare", "epic", "legendary", "mythic", "huge"};
        int[] petRarCol = {0xB0BEC5, 0x69F0AE, 0x40C4FF, 0xE040FB, 0xFFD740, 0xFF5252, 0xFF9100};
        for (int i = 0; i < petRar.length; i++) {
            int c = petRarCol[i];
            boolean huge = i == 6;
            petUi.put("rarity_" + petRar[i], () -> { gem(c); if (huge) { P(poly(11, 6, 11, 2.5, 13.5, 4.5, 16, 1.5, 18.5, 4.5, 21, 2.5, 21, 6), GOLD); } });
        }
        for (Map.Entry<String, Runnable> u : petUi.entrySet()) {
            emit("petui_" + u.getKey(), 1, 1, () -> { Arrays.fill(bg, 0); u.getValue().run(); });
            sheet.add(new String[]{"petui_" + u.getKey(), "Pet menus", u.getKey()});
        }

        // ---- 22A: crate potions (right-click to drink) and vouchers (right-click to claim)
        Object[][] potionKinds = {
                {"money", MONEY, (Runnable) () -> { P(circ(16, 21.5, 3.4), GOLD); D(rect(15.4, 19.2, 1.3, 4.8), GOLD_D); hl(14, 20); }},
                {"tokens", TOKEN, (Runnable) () -> { P(poly(16, 17.4, 19.8, 21.5, 16, 25.6, 12.2, 21.5), 0xB3E5FC); D(poly(16, 17.4, 19.8, 21.5, 16, 21.5), 0xE1F5FE); }},
                {"pearls", PEARL, (Runnable) () -> { P(circ(16, 21.5, 3.3), 0xF3E5FF); hl(15, 20); hl(14, 21); }},
                {"xp", XP, (Runnable) () -> { P(star(16, 21.6, 5, 4, 1.7, -90), 0xF4FF81); hl(16, 19); }},
                {"shards", SHARD, (Runnable) () -> { P(poly(13.6, 25.6, 14.6, 18.4, 18.8, 17.4, 18.2, 24.2), 0xFFCDD8); D(poly(14.6, 18.4, 18.8, 17.4, 16.4, 21.4), 0xFFFFFF); }},
                {"all", -1, (Runnable) () -> { P(star(16, 21.6, 4, 4.4, 1.6, -90), 0xFFFFFF); }},
        };
        for (Object[] pk : potionKinds) {
            String id = (String) pk[0];
            int liquid = (Integer) pk[1];
            Runnable sym = (Runnable) pk[2];
            boolean rainbow = liquid < 0;
            emit("crate_potion_" + id, rainbow ? 8 : 1, 3, () -> {
                Arrays.fill(bg, 0);
                potionBottle(rainbow ? hsv(frame / 8.0, 0.6, 1) & 0xFFFFFF : liquid, sym);
            });
            sheet.add(new String[]{"crate_potion_" + id, "Crate potions + vouchers", id + " potion"});
        }
        String[] rankIds = {"tide", "coral", "riptide", "tsunami", "kraken", "leviathan"};
        int[] rankCol = {0x81D4FA, 0xFF6FB5, 0x00E5FF, 0x2979FF, 0x7C4DFF, 0xFFD54F};
        for (int i = 0; i < rankIds.length; i++) {
            int c = rankCol[i];
            boolean top = i == rankIds.length - 1;
            for (boolean temp : new boolean[]{false, true}) {
                String name = (temp ? "voucher_temprank_" : "voucher_rank_") + rankIds[i];
                emit(name, top ? 8 : 1, 3, () -> {
                    voucherBg(temp ? mix(c, 0xFFFFFF, 0.25) : c, top);
                    small(0.62, 17, 16, () -> crown(GOLD, c));
                    if (temp) small(0.34, 25.5, 21.5, () -> hourglass(0xFFE082));
                });
                sheet.add(new String[]{name, "Crate potions + vouchers", (temp ? "1-week " : "") + rankIds[i]});
            }
        }
        emit("voucher_perk_tickets", 1, 1, () -> {
            voucherBg(0xB388FF, false);
            small(0.62, 17, 16, () -> { P(star(16, 16, 5, 10, 4.4, -90), 0xE1BEE7); D(star(16, 16, 5, 5, 2.2, -90), 0xFFFFFF); aura(0xE040FB, 0.4); });
        });
        emit("voucher_ability_box", 8, 3, () -> {
            voucherBg(0xFF6D00, true);
            small(0.62, 17, 16, () -> chest(0xC77DFF));
        });
        emit("voucher_gen_slots", 1, 1, () -> {
            voucherBg(0x00B8D4, false);
            small(0.62, 17, 16.5, () -> {
                P(poly(16, 6, 26, 11, 16, 16, 6, 11), 0x80DEEA);
                P(poly(6, 11, 16, 16, 16, 27, 6, 22), 0x00ACC1);
                P(poly(16, 16, 26, 11, 26, 22, 16, 27), 0x00838F);
                D(poly(16, 9, 21, 11.5, 16, 14, 11, 11.5), 0xE0F7FA);
                P(add(rect(21, 2.2, 9, 3), rect(24, -0.8, 3, 9)), 0x69F0AE);
                aura(0x18FFFF, 0.35);
            });
        });
        for (String n : List.of("voucher_perk_tickets", "voucher_ability_box", "voucher_gen_slots"))
            sheet.add(new String[]{n, "Crate potions + vouchers", n.substring(8)});

        // ---- 22C: Island Top (cups for the races, numbered cups and medals for the top 12)
        Object[][] races = {
                {"istop_overall", GOLD, 0xFF5252},
                {"istop_money", MONEY, GOLD},
                {"istop_tokens", TOKEN, 0xE1F5FE},
                {"istop_pearls", PEARL, 0xF3E5FF},
        };
        for (Object[] r : races) {
            String name = (String) r[0];
            int c = (Integer) r[1], gemC = (Integer) r[2];
            boolean overall = name.equals("istop_overall");
            emit(name, overall ? 8 : 1, 3, () -> {
                Arrays.fill(bg, 0);
                cup(c, () -> {
                    if (overall) P(star(16, 10.5, 5, 4.4, 1.9, -90), WHITE);
                    else P(circ(16, 10.5, 3.2), gemC);
                }, overall);
            });
            sheet.add(new String[]{name, "Island Top", name.substring(6)});
        }
        int[][] cupCols = {{GOLD}, {0xD5DEE3}, {0xD08A4E}};
        for (int place = 1; place <= 12; place++) {
            final int plc = place;
            String name = "istop_place_" + place;
            emit(name, place == 1 ? 8 : 1, 3, () -> {
                Arrays.fill(bg, 0);
                if (plc <= 3) {
                    int c = cupCols[plc - 1][0];
                    cup(c, () -> number(String.valueOf(plc), 16, 10.5, plc == 2 ? 0x37474F : WHITE, plc == 2 ? 0xFFFFFF : sh(c, -0.6)), plc == 1);
                } else {
                    medal(plc <= 6 ? 0x2979FF : plc <= 9 ? 0x00B8D4 : 0x7C4DFF, String.valueOf(plc));
                }
            });
            sheet.add(new String[]{name, "Island Top", "#" + place});
        }
        emit("istop_refresh", 1, 1, () -> { Arrays.fill(bg, 0); hourglass(0x80DEEA); });
        emit("istop_info", 1, 1, () -> { Arrays.fill(bg, 0); book(0x6D4C41, GOLD); });
        sheet.add(new String[]{"istop_refresh", "Island Top", "refresh"});
        sheet.add(new String[]{"istop_info", "Island Top", "info"});

        // ---- 24A: Milestones (hex badges: claimed = check, ready = glowing "!", not reached = padlock + progress ring)
        Object[][] msCats = {
                {"mining", 0x00E5FF, (Runnable) () -> pickaxe(0x4DD0E1, WOOD)},
                {"farming", 0x3DDC84, (Runnable) () -> hoe(0x9CCC65, WOOD)},
                {"fishing", 0x4FC3F7, (Runnable) () -> fish(0x4FC3F7, 0x0288D1)},
                {"prestige", 0xFFD54F, (Runnable) () -> { P(star(16, 16.5, 5, 12, 5.2, -90), GOLD); D(star(16, 16.5, 5, 6, 2.6, -90), 0xFFF8E1); }},
        };
        for (Object[] mc : msCats) {
            String id = (String) mc[0];
            int c = (Integer) mc[1];
            Runnable sym = (Runnable) mc[2];
            emit("ms_cat_" + id, 8, 3, () -> {
                msBg(c, sh(c, -0.45), sh(c, -0.85), true);
                small(0.72, 16, 16.5, sym);
                aura(c, 0.3);
            });
            sheet.add(new String[]{"ms_cat_" + id, "Milestones", id});
            emit("ms_done_" + id, 1, 1, () -> {
                msBg(c, sh(c, -0.62), sh(c, -0.9), false);
                small(0.8, 16, 16.5, IconGen::check);
                sparkBig(24, 6, 0xFFFFFF);
            });
            sheet.add(new String[]{"ms_done_" + id, "Milestones", id + " done"});
            emit("ms_ready_" + id, 8, 2, () -> {
                msBg(GOLD, 0xFFB300, 0xE65100, true);
                double bob = Math.sin(frame / 8.0 * Math.PI * 2) * 0.8;
                P(rrect(14, 6.5 + bob, 4, 11.5, 2.4), WHITE);
                P(circ(16, 22.3 + bob, 2.3), WHITE);
                D(rect(14, 6.5 + bob, 1, 11), 0xFFF8E1);
                aura(GOLD, 0.5);
                sparkBig(frame < 4 ? 24 : 8, frame < 4 ? 7 : 24, 0xFFFFFF);
                spark(frame < 4 ? 8 : 24, frame < 4 ? 9 : 22, 0xFFF59D);
            });
            sheet.add(new String[]{"ms_ready_" + id, "Milestones", id + " ready"});
            for (int p = 0; p <= 8; p++) {
                final int prog = p;
                emit("ms_locked_" + id + "_" + p, 1, 1, () -> {
                    msBg(mix(0x455A64, c, 0.25), 0x263238, 0x11161C, false);
                    for (int k = 0; k < 8; k++) {
                        P(arc(16, 16, 9.4, 90 - k * 45 - 4, -37, 2.2), k < prog ? c : 0x4A5A64, k < prog ? 1.0 : 0.6);
                    }
                    padlock(0x90A4AE, 16, 15.6, 0.68);
                });
                sheet.add(new String[]{"ms_locked_" + id + "_" + p, "Milestones", id + " " + p + "/8"});
            }
        }
        emit("ms_overview", 8, 3, () -> {
            Arrays.fill(bg, 0);
            msChecklist();
        });
        emit("ms_claim_all", 8, 3, () -> {
            Arrays.fill(bg, 0);
            coin(GOLD, GOLD_D, 12, 18, 8.4);
            coin(sh(GOLD, 0.1), GOLD_D, 15, 13, 8.4);
            small(0.5, 23.5, 23.5, IconGen::check);
            double ph = frame / 8.0;
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                int i = y * S + x;
                double sweep = ((x + y) / 48.0 - ph * 1.6 + 1.6) % 1.6;
                if (G[i] && sweep < 0.08) gl[i] = 0xFF000000 | mix(gl[i], 0xFFFFFF, 0.5);
            }
            aura(GOLD, 0.4);
        });
        emit("ms_credits", 1, 1, () -> {
            Arrays.fill(bg, 0);
            coin(GOLD, GOLD_D, 16, 16, 11);
            D(star(16, 16, 4, 6.5, 2.2, -90), 0xFFF8E1);
            sparkBig(26, 5, 0xFFFFFF);
            aura(GOLD, 0.3);
        });
        for (String n : List.of("ms_overview", "ms_claim_all", "ms_credits"))
            sheet.add(new String[]{n, "Milestones", n.substring(3)});

        menuIcons();
        ringIcons();
        guiIcons();

        System.out.println("Icons: " + enchants.size() + " enchants, " + perks.size() + " perks, " + abilities.length + " abilities, "
                + petUi.size() + " pet menu pieces, " + count + " textures in all (abyssal:ench_/perk_/ability_/perkui_/petui_/crate_potion_/voucher_*)");
        if (preview != null) preview(preview);
    }

    /** 22C: a trophy cup (bowl, handles, stem, two-step base); `face` draws on the bowl; shine = animated sweep. */
    static void cup(int c, Runnable face, boolean shine) {
        int d = sh(c, -0.45);
        P(arc(7.6, 8.6, 3.6, 90, 180, 2), c);
        P(arc(24.4, 8.6, 3.6, -90, 180, 2), c);
        Shape bowl = add(rect(7.5, 3, 17, 3), and(circ(16, 6.5, 8.6), rect(0, 5.5, 32, 10)));
        P(bowl, c);
        D(rect(7.5, 3, 17, 1), sh(c, 0.45));
        P(rect(14.4, 15, 3.2, 4.5), d);
        P(rrect(10.5, 19, 11, 3, 1.2), c);
        P(rrect(8, 22, 16, 5, 1.6), d);
        D(rect(8, 22, 16, 1), sh(c, 0.1));
        face.run();
        hl(10, 6); hl(10, 7); hl(11, 9); hl(11, 5);
        if (shine) {
            double ph = frames > 1 ? frame / (double) frames : 0;
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                int i = y * S + x;
                double sweep = ((x + y) / 48.0 - ph * 1.6 + 1.6) % 1.6;
                if (G[i] && sweep < 0.1) gl[i] = 0xFF000000 | mix(gl[i], 0xFFFFFF, 0.55);
            }
        }
        aura(c, 0.4);
        sparkBig(26, 3, 0xFFFFFF);
    }

    /** 24A: a pointy-top hexagon. */
    static Shape hex(double cx, double cy, double rad) {
        double[] xy = new double[12];
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(-90 + 60 * k);
            xy[k * 2] = cx + Math.cos(a) * rad;
            xy[k * 2 + 1] = cy + Math.sin(a) * rad;
        }
        return poly(xy);
    }

    /** 24A: the milestone badge: a hexagon with a bevelled rim in `rim` around a deep field; shine = animated sweep. */
    static void msBg(int rim, int hi, int lo, boolean shine) {
        Arrays.fill(bg, 0);
        double ph = frames > 1 ? frame / (double) frames : 0;
        boolean[] outer = M(hex(16, 16, 15.6));
        boolean[] inner = M(hex(16, 16, 12.4));
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int i = y * S + x;
            if (!outer[i]) continue;
            int col;
            if (inner[i]) {
                col = mix(hi, lo, Math.max(0, Math.min(1, (y - 4) / 24.0)));
                double d = Math.hypot(x + 0.5 - 13, y + 0.5 - 11);
                col = sh(col, 0.2 * Math.max(0, 1 - d / 12));
                if (((x * 5 + y * 3) % 9) == 0) col = sh(col, -0.08);
                boolean edge = !in(inner, x - 1, y) || !in(inner, x, y - 1);
                if (edge) col = sh(col, -0.35);
            } else {
                boolean tl = !in(outer, x - 1, y) || !in(outer, x, y - 1);
                boolean br = !in(outer, x + 1, y) || !in(outer, x, y + 1);
                boolean innerEdge = in(inner, x + 1, y) || in(inner, x, y + 1);
                col = sh(rim, 0.15 - 0.4 * (y / 31.0));
                if (shine) {
                    double sweep = ((x + y) / 60.0 - ph * 1.6 + 1.6) % 1.6;
                    if (sweep < 0.14) col = sh(col, 0.6);
                }
                if (tl) col = sh(rim, 0.45);
                if (br) col = sh(rim, -0.6);
                if (innerEdge) col = sh(rim, 0.3);
            }
            bg[i] = col;
        }
        gemStud(16, 2.6, sh(rim, 0.35));
    }

    /** 24A: a parchment list with three ticked rows and a gold seal (the /milestones overview). */
    static void msChecklist() {
        P(rrect(6, 3, 19, 25, 3), 0xF3E5C0);
        D(rect(6, 3, 19, 2), 0xFFF8E1);
        for (int k = 0; k < 3; k++) {
            double y = 7.5 + k * 6.5;
            P(rrect(8.5, y, 4.5, 4.5, 1.4), k < 2 ? 0x4CD964 : 0x90A4AE);
            if (k < 2) D(poly(9.3, y + 2.4, 10.3, y + 1.6, 10.9, y + 2.4, 12.2, y + 0.7, 12.7, y + 1.4, 10.9, y + 3.8), WHITE);
            D(rect(14.5, y + 1, 8.5, 1), 0x8D6E63);
            D(rect(14.5, y + 3, 6, 1), 0xBCAAA4);
        }
        double ph = frame / 8.0;
        P(star(23, 24, 8, 5.6, 4.4, ph * 45), GOLD);
        D(circ(23, 24, 3), GOLD_D);
        D(star(23, 24, 5, 2.4, 1, -90), 0xFFF8E1);
        aura(GOLD, 0.25);
        sparkBig(27, 4, 0xFFFFFF);
    }

    // ================================================================== 24J: the compass menu
    // Category colours: every button is a rounded "app tile" in its category's colour with its own symbol.
    static final int CAT_TRAVEL = 0x00E5FF, CAT_ISLAND = 0x3DDC84, CAT_TOOL = 0xB388FF, CAT_PROGRESS = 0xFFC83D,
            CAT_SHOP = 0xFF8A3D, CAT_STYLE = 0xFF6FB0, CAT_HELP = 0x90A4AE;

    static void menuIcons() throws IOException {
        Object[][] tiles = {
                // id, category colour, animated rim, symbol
                {"warps", CAT_TRAVEL, false, (Runnable) () -> compassRose(0, false)},
                {"spawn", CAT_TRAVEL, false, (Runnable) () -> house(0x5C6BC0, CREAM)},
                {"mine", CAT_TRAVEL, false, (Runnable) () -> pickaxe(0x4DD0E1, WOOD)},
                {"farm", CAT_TRAVEL, false, (Runnable) () -> wheat(0xFFD54F)},
                {"lake", CAT_TRAVEL, false, (Runnable) () -> fish(0x4FC3F7, 0x0288D1)},
                {"afk", CAT_TRAVEL, false, (Runnable) IconGen::afkMoon},
                {"island", CAT_ISLAND, false, (Runnable) IconGen::islandGlyph},
                {"island_upgrades", CAT_ISLAND, false, (Runnable) () -> { pearlShell(0xF8BBD0, 0xF3E5FF); upArrow(25, 8, 0x69F0AE); }},
                {"gen_shop", CAT_ISLAND, false, (Runnable) () -> genBlock(0x00E5FF)},
                {"my_gens", CAT_ISLAND, false, (Runnable) IconGen::cubeStack},
                {"collector", CAT_ISLAND, false, (Runnable) () -> chest(0x69F0AE)},
                {"sell", CAT_ISLAND, false, (Runnable) () -> sack(0xC8A06A, MONEY)},
                {"gen_slots", CAT_ISLAND, false, (Runnable) IconGen::slotGrid},
                {"team", CAT_ISLAND, false, (Runnable) IconGen::people},
                {"omnitool", CAT_TOOL, false, (Runnable) () -> { mirror(() -> hoe(0x9CF250, WOOD)); pickaxe(0x00E5FF, 0x5D4037); sparkBig(25, 5, 0xFFFFFF); }},
                {"enchants", CAT_TOOL, false, (Runnable) () -> book(0x5E35B1, 0xE1B5FF)},
                {"selector", CAT_TOOL, false, (Runnable) () -> magnifier(0x4DD0E1)},
                {"abilities", CAT_TOOL, false, (Runnable) () -> bolt(YELLOW)},
                {"pets", CAT_TOOL, false, (Runnable) () -> paw(0xFF80AB)},
                {"armor", CAT_TOOL, false, (Runnable) () -> chestplate(SHARD)},
                {"sell_wands", CAT_TOOL, false, (Runnable) IconGen::wand},
                {"level", CAT_PROGRESS, false, (Runnable) () -> flask(XP)},
                {"prestige", CAT_PROGRESS, false, (Runnable) () -> { P(star(16, 16.5, 5, 12, 5.2, -90), GOLD); D(star(16, 16.5, 5, 6, 2.6, -90), 0xFFF8E1); sparkBig(26, 5, 0xFFFFFF); }},
                {"prestige_shop", CAT_PROGRESS, false, (Runnable) () -> crown(GOLD, 0xFF5252)},
                {"multi", CAT_PROGRESS, false, (Runnable) IconGen::multiStar},
                {"milestones", CAT_PROGRESS, false, (Runnable) IconGen::msChecklist},
                {"crates", CAT_PROGRESS, true, (Runnable) () -> key(GOLD, 0x00E5FF)},
                {"boosters", CAT_PROGRESS, false, (Runnable) () -> potionBottle(0xFF7043, () -> P(star(16, 21, 5, 3.6, 1.5, -90), 0xFFF8E1))},
                {"shop", CAT_SHOP, false, (Runnable) IconGen::shopStall},
                {"store", CAT_SHOP, true, (Runnable) IconGen::storeBag},
                {"ranks", CAT_SHOP, true, (Runnable) () -> rankBadge(0x7C4DFF)},
                {"gamepasses", CAT_SHOP, false, (Runnable) () -> ticket(GOLD)},
                {"pay", CAT_SHOP, false, (Runnable) IconGen::payGlyph},
                {"balances", CAT_SHOP, false, (Runnable) IconGen::wallet},
                {"vaults", CAT_SHOP, false, (Runnable) IconGen::safe},
                {"cosmetics", CAT_STYLE, false, (Runnable) IconGen::shirt},
                {"cosmetic_ah", CAT_STYLE, false, (Runnable) IconGen::gavel},
                {"case", CAT_STYLE, true, (Runnable) () -> present(0xD32F2F, GOLD)},
                {"leaderboards", CAT_STYLE, false, (Runnable) IconGen::podium},
                {"island_top", CAT_STYLE, false, (Runnable) () -> cup(GOLD, () -> P(star(16, 10.5, 5, 4.4, 1.9, -90), WHITE), false)},
                {"tutorial", CAT_HELP, false, (Runnable) IconGen::helpBubble},
                {"toggles", CAT_HELP, false, (Runnable) IconGen::toggles},
                {"fish_game", CAT_HELP, false, (Runnable) IconGen::bobber},
                {"commands", CAT_HELP, false, (Runnable) () -> scroll(0xE53935)},
                {"is_help", CAT_HELP, false, (Runnable) () -> book(0x2E7D32, 0x69F0AE)},
                // 25B
                {"rings", CAT_RINGS, true, (Runnable) () -> ringGlyph(GOLD, () -> gemFacet(CAT_RINGS), CAT_RINGS)},
                {"ring_zones", CAT_RINGS, false, (Runnable) () -> zonePortal(0xB388FF, false)},
                {"ring_forge", CAT_RINGS, true, (Runnable) () -> ringAnvil(true)},             // 25C
        };
        for (Object[] t : tiles) {
            String name = "menu_" + t[0];
            int c = (Integer) t[1];
            boolean anim = (Boolean) t[2];
            Runnable sym = (Runnable) t[3];
            emit(name, anim ? 8 : 1, 3, () -> {
                tileBg(c, anim);
                small(0.72, 16, 16.2, sym);
            });
            sheet.add(new String[]{name, "Compass menu", (String) t[0]});
        }
        // page arrows (no tile: they sit on the bottom row like the other menus' arrows)
        emit("menu_next", 1, 1, () -> { Arrays.fill(bg, 0); bigArrow(true, 0x00E5FF); aura(0x00E5FF, 0.25); });
        emit("menu_prev", 1, 1, () -> { Arrays.fill(bg, 0); bigArrow(false, 0x00E5FF); aura(0x00E5FF, 0.25); });
        emit("menu_close", 1, 1, () -> { Arrays.fill(bg, 0); redX(0xFF5252); });
        // the compass itself (hotbar item): a gold compass, needle swinging gently, glinting
        emit("menu_compass", 16, 2, () -> {
            Arrays.fill(bg, 0);
            compassRose(Math.sin(frame / 16.0 * Math.PI * 2) * 14, true);
        });
        for (String n : List.of("menu_next", "menu_prev", "menu_close", "menu_compass"))
            sheet.add(new String[]{n, "Compass menu", n.substring(5)});
    }

    // ================================================================== 25B: rings
    static final int CAT_RINGS = 0xE879F9;
    static final String[] RING_TYPES = {"xp", "money", "tokens", "pearls", "shards"};
    static final int[] RING_COLORS = {XP, MONEY, TOKEN, PEARL, SHARD};

    static void ringIcons() throws IOException {
        // the rings: a gold band with each type's gem; _star = forged (animated: a shine runs round the band, stars orbit)
        for (int i = 0; i < RING_TYPES.length; i++) {
            final int t = i;
            emit("ring_" + RING_TYPES[t], 1, 1, () -> { Arrays.fill(bg, 0); ringGlyph(GOLD, () -> ringGem(t), RING_COLORS[t]); });
            emit("ring_" + RING_TYPES[t] + "_star", 8, 2, () -> { Arrays.fill(bg, 0); starRing(t); });
            sheet.add(new String[]{"ring_" + RING_TYPES[t], "Rings", RING_TYPES[t]});
            sheet.add(new String[]{"ring_" + RING_TYPES[t] + "_star", "Rings", RING_TYPES[t] + " ★"});
        }
        // the 18 zones: a portal in the zone's colour (cyan -> blue -> purple -> pink -> gold, like the plugin's names)
        for (int z = 1; z <= 18; z++) {
            int c = zoneColor(z) & 0xFFFFFF;
            emit("ringzone_" + z, 1, 1, () -> { Arrays.fill(bg, 0); zonePortal(c, false); });
            sheet.add(new String[]{"ringzone_" + z, "Ring zones", "zone " + z});
        }
        emit("ringzone_locked", 1, 1, () -> { Arrays.fill(bg, 0); zonePortal(0x78909C, true); });
        sheet.add(new String[]{"ringzone_locked", "Ring zones", "locked"});
        // the ring menus' buttons
        Object[][] ui = {
                {"info", (Runnable) IconGen::ringBox},
                {"slot_empty", (Runnable) IconGen::emptySlot},
                {"slot_locked", (Runnable) IconGen::passLock},
                {"filter", (Runnable) () -> funnel(CAT_RINGS)},
                {"best", (Runnable) () -> { ringGlyph(GOLD, () -> ringGem(1), MONEY); upArrow(25.5, 21, 0x69F0AE); }},
                {"zones", (Runnable) () -> zonePortal(0xB388FF, false)},
                {"unequip", (Runnable) () -> { ringGlyph(SILVER, () -> ringGem(2), TOKEN); minusBadge(); }},
                {"auto", (Runnable) IconGen::autoNewest},
                {"none", (Runnable) () -> { ringGlyph(STONE, () -> P(circ(16, 8.2, 4.6), STONE_D), -1); }},
                // 25C: the forge
                {"forge", (Runnable) () -> ringAnvil(true)},
                {"forge_off", (Runnable) () -> ringAnvil(false)},
                {"forge_slot", (Runnable) IconGen::forgeSlot},
                {"finder", (Runnable) IconGen::ringFinder},
        };
        for (Object[] u : ui) {
            String name = "ringui_" + u[0];
            Runnable r = (Runnable) u[1];
            emit(name, 1, 1, () -> { Arrays.fill(bg, 0); r.run(); });
            sheet.add(new String[]{name, "Ring menus", (String) u[0]});
        }
    }

    /** Zone z's colour: hue 185° (cyan) to 410° (gold) over 18 zones, like Rings.zoneColor in the plugin. */
    static int zoneColor(int z) {
        double t = (z - 1) / 17.0;
        return hsv(((185 + t * 225) % 360) / 360.0, 0.72, 1);
    }

    /** The band: an oval of metal seen from slightly above, with the setting on top. gem draws the stone. */
    static void ringGlyph(int metal, Runnable gem, int glow) {
        Shape band = sub(ell(16, 20.5, 10.5, 8), ell(16, 21.3, 7, 4.9));
        P(band, metal);
        D(and(sub(ell(16, 21.3, 7.9, 5.8), ell(16, 21.3, 7, 4.9)), rect(0, 0, 32, 21)), sh(metal, -0.4)); // inside of the band
        D(and(sub(ell(16, 20.5, 10.5, 8), ell(16.6, 20.9, 9.6, 7.3)), rect(0, 17, 11, 12)), sh(metal, 0.55)); // shine, front-left
        hl(7, 19); hl(8, 25);
        P(poly(12.6, 14.2, 19.4, 14.2, 18.2, 11.2, 13.8, 11.2), sh(metal, -0.12));                    // the setting
        D(rect(12.6, 13.4, 6.8, 0.8), sh(metal, -0.38));
        gem.run();
        sparkBig(26, 4, 0xFFFFFF);
        if (glow >= 0) aura(glow, 0.32);
    }

    /** Each type's stone, sitting on the setting (centre about 16, 8). */
    static void ringGem(int t) {
        switch (t) {
            case 0 -> {                                           // EXP: a round green orb with a cross
                P(circ(16, 8, 5.4), XP);
                D(add(rect(15.2, 5, 1.6, 6), rect(13, 7.2, 6, 1.6)), 0xF4FFE0);
                hl(13, 5); hl(14, 4);
            }
            case 1 -> {                                           // Money: an emerald-cut green stone
                P(poly(13, 2.6, 19, 2.6, 21.6, 5.2, 21.6, 10.6, 19, 13.2, 13, 13.2, 10.4, 10.6, 10.4, 5.2), MONEY);
                D(poly(14, 5.2, 18, 5.2, 19.2, 6.4, 19.2, 9.4, 18, 10.6, 14, 10.6, 12.8, 9.4, 12.8, 6.4), sh(MONEY, 0.3));
                D(rect(15.4, 6, 1.2, 4), sh(MONEY, -0.35));
                hl(13, 4); hl(12, 6);
            }
            case 2 -> {                                           // Tokens: a blue hexagon with a bright core
                P(hexagon(16, 8, 6), TOKEN);
                D(hexagon(16, 8, 3.4), TOKEN_D);
                D(circ(16, 8, 1.3), 0xE8FCFF);
                hl(13, 4); hl(12, 6);
            }
            case 3 -> {                                           // Pearls: a big lustrous pearl
                P(circ(16, 8, 5.5), 0xF1E4FF);
                D(sub(circ(16, 8, 5.5), circ(15, 7, 5.1)), sh(PEARL, 0.15));
                D(circ(14.2, 6.2, 1.6), 0xFFFFFF);
                D(circ(18, 10.4, 0.9), sh(PEARL, 0.4));
            }
            default -> {                                          // Shards: a tall pink crystal
                shard(sh(SHARD, -0.08), 12.4, 13.2, 4.2, 7.5, -24);   // a small crystal either side
                shard(sh(SHARD, -0.08), 19.6, 13.2, 4.2, 7.5, 24);
                shard(SHARD, 16, 13.6, 6.4, 11.6, 0);
                hl(14, 5);
            }
        }
    }

    /** A cut gem for the compass tile (any colour). */
    static void gemFacet(int c) {
        P(poly(10.6, 6.4, 13, 3, 19, 3, 21.4, 6.4, 16, 13.6), c);
        D(poly(10.6, 6.4, 21.4, 6.4, 16, 13.6), sh(c, -0.18));
        D(poly(10.6, 6.4, 16, 6.4, 16, 13.6), sh(c, 0.12));
        D(poly(13, 3, 19, 3, 18, 6.4, 14, 6.4), sh(c, 0.4));
        hl(13, 4);
    }

    static Shape hexagon(double cx, double cy, double r) {
        double[] p = new double[12];
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(30 + 60 * k);
            p[k * 2] = cx + r * Math.cos(a);
            p[k * 2 + 1] = cy + r * Math.sin(a);
        }
        return poly(p);
    }

    /** A forged ring: the ring, a shine sweeping round the band and four gold stars orbiting it. */
    static void starRing(int t) {
        int c = RING_COLORS[t];
        Shape band = sub(ell(16, 20.5, 10.5, 8), ell(16, 21.3, 7, 4.9));
        ringGlyph(0xFFD54F, () -> ringGem(t), c);
        double sx = -6 + frame * 5.2;
        D(and(band, poly(sx, 32, sx + 3, 32, sx + 10, 0, sx + 7, 0)), 0xFFFBE6);
        double ph = frame / 8.0 * Math.PI * 2;
        for (int k = 0; k < 4; k++) {
            double a = ph + k * Math.PI / 2;
            int x = (int) Math.round(16 + 13.5 * Math.cos(a)), y = (int) Math.round(17 + 11 * Math.sin(a));
            if (k % 2 == 0) sparkBig(x, y, 0xFFD54F); else spark(x, y, 0xFFF3B0);
        }
        aura(c, 0.5);
    }

    /** A round portal: gold rim with four studs, a swirl in the zone's colour, a ring in the middle (locked: grey with a padlock). */
    static void zonePortal(int c, boolean locked) {
        int rim = locked ? STONE : GOLD;
        P(circ(16, 16, 13), rim);
        D(circ(16, 16, 10.8), locked ? 0x30353F : sh(c, -0.6));
        if (!locked) {
            // three spiral arms: each one a run of short arcs, smaller and brighter as they turn inwards
            double[] radii = {9, 7.6, 6.2, 4.8, 3.5};
            for (int k = 0; k < 3; k++) {
                for (int s = 0; s < radii.length; s++) {
                    double start = k * 120 + s * 38;
                    D(arc(16, 16, radii[s], start, 44, s < 2 ? 1.5 : 1.3), sh(c, -0.1 + s * 0.14));
                }
            }
            D(sub(circ(16, 16, 2.6), circ(16, 16, 1.3)), 0xFFF3B0);   // a little ring in the middle
        } else {
            D(sub(and(rrect(12.2, 9.5, 7.6, 10, 7.6), rect(0, 0, 32, 15)), rrect(13.8, 11.1, 4.4, 8, 4.4)), IRON);
            D(rrect(10.8, 14.5, 10.4, 8.4, 2.4), IRON);
            D(rrect(10.8, 14.5, 10.4, 1.4, 1), sh(IRON, 0.35));
            D(add(circ(16, 17.6, 1.2), rect(15.4, 18, 1.2, 2.8)), 0x23272F);
        }
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(45 + 90 * k);
            double x = 16 + 11.9 * Math.cos(a), y = 16 + 11.9 * Math.sin(a);
            D(circ(x, y, 1.3), locked ? IRON_D : sh(c, 0.2));
        }
        hl(8, 7); hl(7, 8); hl(9, 6);
        if (!locked) { sparkBig(27, 4, 0xFFFFFF); aura(c, 0.35); }
    }

    /** Your Rings: an open velvet ring box with a ring on its cushion. */
    static void ringBox() {
        int velvet = 0x7B1FA2;
        P(poly(6.5, 15.5, 25.5, 15.5, 23.5, 5, 8.5, 5), sh(velvet, -0.25));        // the open lid
        D(poly(8.6, 14, 23.4, 14, 22, 6.6, 10, 6.6), sh(velvet, 0.15));
        P(rrect(5, 15.5, 22, 12.5, 3), velvet);                                     // the box
        D(rect(5, 15.5, 22, 1.4), GOLD);
        D(rrect(7.5, 17.6, 17, 4.6, 2.5), sh(velvet, 0.32));                        // cushion
        P(sub(ell(16, 16.6, 5.4, 3.6), ell(16, 17, 3.6, 2.2)), GOLD);              // the ring in the slot
        P(hexagon(16, 12.4, 2.6), CAT_RINGS);
        hl(15, 11);
        D(rect(14.6, 24, 2.8, 1.4), GOLD);
        sparkBig(26, 5, 0xFFFFFF);
        spark(6, 8, 0xFFF3B0);
        aura(CAT_RINGS, 0.3);
    }

    /** An empty ring slot: a dashed circle with a green plus. */
    static void emptySlot() {
        for (int k = 0; k < 12; k++) P(rot(rrect(15, 3.2, 2, 4, 1), k * 30 + 15, 16, 16), 0x90A4AE, 0.7);
        P(add(rect(14.8, 11, 2.4, 10), rect(11, 14.8, 10, 2.4)), 0x69F0AE);
    }

    /** The gamepass ring slot: a gold padlock with a ticket star. */
    static void passLock() {
        P(sub(and(rrect(9.5, 3.5, 13, 18, 13), rect(0, 0, 32, 15.5)), rrect(12.3, 6.3, 7.4, 14, 7.4)), SILVER);
        P(rrect(7, 14, 18, 14, 4), GOLD);
        D(rrect(7, 14, 18, 2, 1.5), sh(GOLD, 0.4));
        D(star(16, 21.2, 5, 4.4, 1.9, -90), sh(GOLD, -0.45));
        D(star(16, 21.2, 5, 2.4, 1, -90), 0xFFF8E1);
        sparkBig(26, 5, 0xFFFFFF);
        aura(GOLD, 0.25);
    }

    static void funnel(int c) {
        P(poly(4.5, 6, 27.5, 6, 18.5, 16.5, 18.5, 26.5, 13.5, 23.5, 13.5, 16.5), c);
        D(rect(4.5, 6, 23, 2), sh(c, 0.45));
        D(poly(13.5, 16.5, 18.5, 16.5, 18.5, 17.6, 13.5, 17.6), sh(c, -0.3));
        hl(7, 7);
    }

    /** A red minus badge in the corner (take off). */
    static void minusBadge() {
        P(circ(24.5, 24.5, 5.4), 0xFF5252);
        D(rect(21.4, 23.6, 6.2, 1.9), 0xFFFFFF);
    }

    /** 25C: the Ring Forge: an anvil with a red-hot ring on it and a hammer coming down (off: cold and grey). */
    static void ringAnvil(boolean lit) {
        int body = lit ? IRON : STONE, dark = lit ? IRON_D : STONE_D;
        P(add(rrect(5, 17.5, 22, 4.4, 2), poly(1.5, 17.5, 5.5, 17.5, 5.5, 20.5)), body);   // face + horn
        P(rect(12, 21.9, 8, 3.4), dark);                                                      // waist
        P(poly(8, 29.5, 24, 29.5, 22, 25.3, 10, 25.3), body);                                 // foot
        D(rect(5, 17.5, 22, 1.2), sh(body, 0.4));
        int hot = lit ? 0xFFB74D : 0xB0BEC5;
        P(sub(ell(14, 15, 5.6, 3.1), ell(14, 15.4, 3.5, 1.7)), hot);                        // the ring on the anvil
        D(and(sub(ell(14, 15, 5.6, 3.1), ell(14, 15.4, 3.5, 1.7)), rect(0, 15.6, 32, 4)), lit ? 0xFF7043 : 0x90A4AE);
        P(hexagon(14, 11.4, 2.3), lit ? CAT_RINGS : 0x9E9E9E);
        P(rot(rrect(22.4, 2.5, 2.4, 11.5, 1), 32, 23.5, 8.5), lit ? WOOD : 0x8D8D8D);         // the hammer
        P(rot(rrect(18, 1, 11, 4.4, 1.2), 32, 23.5, 8.5), lit ? SILVER : STONE);
        if (lit) {
            sparkBig(6, 10, YELLOW);
            spark(25, 16, ORANGE);
            spark(10, 4, 0xFFD54F);
            aura(ORANGE, 0.32);
        }
    }

    /** An empty forge slot: a rounded frame with a faint ring outline. */
    static void forgeSlot() {
        P(sub(rrect(3.5, 3.5, 25, 25, 7), rrect(6, 6, 20, 20, 5)), 0xFF8A3D, 0.6);
        P(sub(ell(16, 17.5, 6.4, 4.6), ell(16, 18, 4.2, 2.6)), 0x78909C, 0.5);
        P(hexagon(16, 11.6, 2), 0x78909C, 0.5);
    }

    /** The Ring Finder: a magnifying glass with a ring in the lens. */
    static void ringFinder() {
        P(lineB(19.5, 19.5, 27.5, 27.5, 3.4), WOOD);
        P(circ(13, 13, 10), SILVER);
        D(circ(13, 13, 7.8), 0x1F2F45);
        D(sub(ell(13, 15.2, 5, 3.3), ell(13, 15.6, 3.2, 1.8)), GOLD);
        D(hexagon(13, 11.2, 2.2), SHARD);
        D(arc(13, 13, 6.4, 110, 60, 1.3), 0x9FD8FF);                                       // glint on the glass
        hl(7, 8); hl(8, 6);
        sparkBig(26, 5, 0xFFFFFF);
        aura(SHARD, 0.3);
    }

    /** Always Newest Zone: a gold star with arrows circling it. */
    static void autoNewest() {
        int c = 0x69F0AE;
        P(arc(16, 16, 10.5, 110, 150, 2.6), c);
        P(arc(16, 16, 10.5, 290, 150, 2.6), c);
        P(poly(4.3, 10.6, 11.2, 9.4, 7.4, 15.4), c);           // arrow heads
        P(poly(27.7, 21.4, 20.8, 22.6, 24.6, 16.6), c);
        P(star(16, 16.4, 5, 6.4, 2.7, -90), GOLD);
        hl(15, 12);
        sparkBig(26, 5, 0xFFFFFF);
    }

    /** 24J: a rounded square tile: bevelled rim in the category colour around a deep inset field, lit from the top-left. */
    static void tileBg(int c, boolean shine) {
        Arrays.fill(bg, 0);
        double ph = frames > 1 ? frame / (double) frames : 0;
        boolean[] outer = M(rrect(1, 1, 30, 30, 12));
        boolean[] inner = M(rrect(3.5, 3.5, 25, 25, 8));
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int i = y * S + x;
            if (!outer[i]) continue;
            int col;
            if (inner[i]) {
                col = mix(sh(c, -0.52), sh(c, -0.87), Math.max(0, Math.min(1, (y - 3) / 25.0)));
                double d = Math.hypot(x + 0.5 - 12, y + 0.5 - 10);
                col = sh(col, 0.22 * Math.max(0, 1 - d / 14));
                if (((x * 5 + y * 3) % 9) == 0) col = sh(col, -0.07);
                if (!in(inner, x - 1, y) || !in(inner, x, y - 1)) col = sh(col, -0.42);      // inset shadow
                else if (!in(inner, x + 1, y) || !in(inner, x, y + 1)) col = sh(col, 0.1);
            } else {
                boolean tl = !in(outer, x - 1, y) || !in(outer, x, y - 1);
                boolean br = !in(outer, x + 1, y) || !in(outer, x, y + 1);
                col = sh(c, 0.12 - 0.42 * (y / 31.0));
                if (shine) {
                    double sweep = ((x + y) / 60.0 - ph * 1.6 + 1.6) % 1.6;
                    if (sweep < 0.14) col = sh(col, 0.65);
                }
                if (tl) col = sh(c, 0.5);
                if (br) col = sh(c, -0.62);
                if (in(inner, x + 1, y) || in(inner, x, y + 1)) col = sh(c, 0.3);
                else if (in(inner, x - 1, y) || in(inner, x, y - 1)) col = sh(c, -0.5);
            }
            bg[i] = col;
        }
        setBg(5, 2, sh(c, 0.85));
        setBg(6, 2, sh(c, 0.7));
        setBg(2, 5, sh(c, 0.7));
    }

    /** draws r mirrored left-right (inside whatever transform is set). */
    static void mirror(Runnable r) {
        AffineTransform before = T;
        AffineTransform t = before == null ? new AffineTransform() : new AffineTransform(before);
        t.translate(32, 0);
        t.scale(-1, 1);
        T = t;
        try { r.run(); } finally { T = before; }
    }

    static Shape shrinkPoly(double k, double... xy) {
        double cx = 0, cy = 0;
        int n = xy.length / 2;
        for (int i = 0; i < n; i++) { cx += xy[i * 2]; cy += xy[i * 2 + 1]; }
        cx /= n; cy /= n;
        double[] o = new double[xy.length];
        for (int i = 0; i < n; i++) { o[i * 2] = cx + (xy[i * 2] - cx) * k; o[i * 2 + 1] = cy + (xy[i * 2 + 1] - cy) * k; }
        return poly(o);
    }

    /** an isometric cube: top corner at (cx, ty), half-width w, side height v; core = glowing panel colour (-1 = none). */
    static void isoCube(double cx, double ty, double w, double v, int c, int core) {
        double h = w / 2;
        double[] top = {cx, ty, cx + w, ty + h, cx, ty + 2 * h, cx - w, ty + h};
        double[] left = {cx - w, ty + h, cx, ty + 2 * h, cx, ty + 2 * h + v, cx - w, ty + h + v};
        double[] right = {cx, ty + 2 * h, cx + w, ty + h, cx + w, ty + h + v, cx, ty + 2 * h + v};
        P(poly(left), c);
        P(poly(right), sh(c, -0.3));
        P(poly(top), sh(c, 0.3));
        if (core >= 0) {
            D(shrinkPoly(0.56, left), core);
            D(shrinkPoly(0.56, right), sh(core, -0.28));
            D(shrinkPoly(0.5, top), sh(core, 0.4));
        }
    }

    static void genBlock(int core) {
        isoCube(16, 3.5, 11.5, 12, IRON, core);
        sparkBig(26, 5, 0xFFFFFF);
        spark(5, 7, sh(core, 0.4));
        aura(core, 0.3);
    }

    static void cubeStack() {
        isoCube(9.6, 13.5, 6.6, 7, IRON, 0x00E5FF);
        isoCube(22.4, 13.5, 6.6, 7, IRON, 0xB388FF);
        isoCube(16, 6.2, 6.6, 7, IRON, GOLD);
        sparkBig(26, 5, 0xFFFFFF);
    }

    static void slotGrid() {
        for (int r = 0; r < 3; r++) for (int k = 0; k < 3; k++) {
            double x = 5.5 + k * 7.5, y = 5.5 + r * 7.5;
            boolean empty = r == 2 && k == 2;
            P(rrect(x, y, 6, 6, 2.2), empty ? 0x37474F : 0x00B8D4, empty ? 0.6 : 1);
            if (empty) {
                D(add(rect(x + 2.4, y + 1.2, 1.2, 3.6), rect(x + 1.2, y + 2.4, 3.6, 1.2)), 0x69F0AE);
            } else {
                D(rect(x + 1, y + 1, 4, 1), sh(0x00E5FF, 0.5));
            }
        }
    }

    static void people() {
        int skin = 0xF2C38F;
        P(and(ell(21.5, 25, 7.2, 7.4), rect(0, 0, 32, 27.5)), 0x4FC3F7);
        P(circ(21.5, 10, 4.3), sh(skin, -0.08));
        P(and(ell(11.5, 27.5, 8.4, 8), rect(0, 0, 32, 28)), 0x69F0AE);
        P(circ(11.5, 12.5, 4.9), skin);
        D(rect(8, 9, 7, 1.6), 0x6D4C41);                    // hair
        D(rect(18.5, 6.5, 6, 1.4), 0x3E2723);
        hl(9, 11); hl(19, 9);
    }

    static void chestplate(int c) {
        P(poly(7, 5, 12, 5, 13.5, 8.5, 18.5, 8.5, 20, 5, 25, 5, 28.5, 9.5, 25.5, 14.5, 23.5, 13.5, 23.5, 27, 8.5, 27, 8.5, 13.5, 6.5, 14.5, 3.5, 9.5), c);
        D(rect(15.5, 9.5, 1, 15.5), sh(c, -0.32));
        D(rect(8.5, 21, 15, 1.8), GOLD);
        D(poly(7, 5, 12, 5, 11, 6.4, 6.5, 6.4), GOLD);
        D(poly(20, 5, 25, 5, 25.5, 6.4, 21, 6.4), GOLD);
        D(circ(16, 14, 1.8), 0x63F2FF);
        hl(10, 10); hl(10, 11); hl(9, 8);
        aura(c, 0.25);
    }

    static void wand() {
        P(lineB(6.5, 26.5, 18, 15, 2.6), 0x37474F);
        D(rot(rect(8.6, 22.6, 2.8, 1.6), 45, 10, 23.4), GOLD);
        D(rot(rect(13.6, 17.6, 2.8, 1.6), 45, 15, 18.4), GOLD);
        P(star(21.5, 10.5, 5, 7.4, 3.1, -90), GOLD);
        D(star(21.5, 10.5, 5, 3.6, 1.5, -90), 0xFFF8E1);
        sparkBig(27, 3, 0xFFFFFF);
        spark(12, 6, YELLOW);
        spark(28, 18, MONEY);
        aura(GOLD, 0.35);
    }

    static void podium() {
        P(rect(2.5, 17, 9, 10), SILVER);
        P(rect(20.5, 20, 9, 7), 0xD08A4E);
        P(rect(11.5, 12, 9, 15), GOLD);
        D(rect(11.5, 12, 9, 1), sh(GOLD, 0.45));
        D(rect(2.5, 17, 9, 1), sh(SILVER, 0.45));
        D(rect(20.5, 20, 9, 1), sh(0xD08A4E, 0.45));
        number("1", 16, 19.5, WHITE, GOLD_D);
        P(star(16, 6, 5, 5.2, 2.2, -90), YELLOW);
        sparkBig(26, 6, 0xFFFFFF);
        aura(GOLD, 0.25);
    }

    static void present(int box, int ribbon) {
        P(rect(6, 14, 20, 13), box);
        P(rrect(4.5, 10, 23, 5, 1.5), sh(box, 0.12));
        D(rect(14.5, 10, 3, 17), ribbon);
        D(rect(4.5, 10, 23, 1), sh(box, 0.4));
        P(ell(11.5, 7.2, 4.4, 2.6, -22), ribbon);
        P(ell(20.5, 7.2, 4.4, 2.6, 22), ribbon);
        D(ell(11.5, 7.2, 2, 1, -22), sh(ribbon, -0.4));
        D(ell(20.5, 7.2, 2, 1, 22), sh(ribbon, -0.4));
        P(circ(16, 8.6, 2), sh(ribbon, 0.15));
        D(circ(10, 20, 1), WHITE); D(circ(22, 23, 1), WHITE); D(circ(21, 17.5, 0.8), WHITE);
        sparkBig(27, 4, 0xFFFFFF);
        aura(ribbon, 0.3);
    }

    static void gavel() {
        P(rrect(15, 24, 13, 4, 1.5), WOOD_D);
        P(lineB(13, 13, 24.5, 24.5, 2.6), WOOD);
        Shape head = rrect(4, 7.5, 16, 8, 2.4);
        P(rot(head, -45, 12, 11.5), 0x8D6E63);
        D(rot(rect(6.5, 7.5, 1.8, 8), -45, 12, 11.5), GOLD);
        D(rot(rect(15.7, 7.5, 1.8, 8), -45, 12, 11.5), GOLD);
        spark(25, 8, CREDIT);
        sparkBig(7, 25, 0xFFFFFF);
    }

    static void shirt() {
        int c = 0x4FC3F7;
        P(poly(10, 5, 13, 6.6, 19, 6.6, 22, 5, 28.5, 9.5, 25.5, 14.5, 23, 13, 23, 27, 9, 27, 9, 13, 6.5, 14.5, 3.5, 9.5), c);
        D(arc(16, 5.5, 3.6, 200, 140, 1.4), 0xFF6FB0);
        P(star(16, 18.5, 5, 4.6, 1.9, -90), WHITE);
        D(rect(9, 24.5, 14, 1.2), sh(c, -0.3));
        hl(11, 9); hl(10, 10);
        sparkBig(27, 22, 0xFFFFFF);
        spark(4, 20, 0xFF6FB0);
    }

    static void safe() {
        P(rrect(5, 4.5, 22, 21.5, 3), IRON);
        P(rrect(7.5, 7, 17, 16.5, 2), sh(IRON, 0.12), 0.6);
        P(circ(16, 15.3, 4.6), SILVER);
        D(ring(16, 15.3, 4.6, 3.4), IRON_D);
        D(rot(rect(15.4, 11.4, 1.2, 7.8), 30, 16, 15.3), IRON_D);
        D(circ(16, 15.3, 1.1), GOLD);
        D(rect(7.5, 10, 1.4, 3), GOLD);
        D(rect(7.5, 17.5, 1.4, 3), GOLD);
        P(rect(7, 26, 4, 2), IRON_D);
        P(rect(21, 26, 4, 2), IRON_D);
        hl(7, 6); hl(8, 6); hl(6, 7);
    }

    static void helpBubble() {
        P(add(rrect(4, 4, 24, 18, 8), poly(8.5, 19, 15, 20.5, 7.5, 27.5)), WHITE, 0.6);
        int q = 0x7C4DFF;
        D(arc(16, 10.4, 3.6, 180, -240, 2.3), q);
        D(line(17.8, 13.2, 16, 16.1, 2.3), q);
        D(circ(16, 19, 1.5), q);
        sparkBig(27, 4, 0xFFFFFF);
    }

    static void toggles() {
        P(rrect(4, 5, 24, 10, 10), 0x4CD964);
        D(rect(9.5, 8.5, 1.4, 3.2), WHITE);
        P(circ(22.5, 10, 4.2), WHITE, 0.5);
        P(rrect(4, 17.5, 24, 10, 10), 0x607D8B);
        D(ring(22, 22.5, 1.9, 0.9), 0xCFD8DC);
        P(circ(9.5, 22.5, 4.2), 0xCFD8DC, 0.5);
    }

    static void payGlyph() {
        coin(sh(GOLD, 0.1), GOLD_D, 23.5, 22.5, 5);
        coin(GOLD, GOLD_D, 11, 19, 7.6);
        P(poly(13, 8.5, 20, 8.5, 20, 4.5, 27.5, 10.5, 20, 16.5, 20, 12.5, 13, 12.5), 0x69F0AE);
        D(rect(13, 8.5, 7, 1.2), sh(0x69F0AE, 0.45));
        spark(4, 8, YELLOW);
    }

    static void shopStall() {
        P(rect(5, 12.5, 22, 15), WOOD);
        D(rect(8, 15, 16, 7), sh(WOOD, -0.55));
        D(circ(11, 19, 1.9), RED);
        D(circ(16, 19, 1.9), 0x69F0AE);
        D(poly(21, 17, 23, 19, 21, 21, 19, 19), 0x40C4FF);
        D(rect(5, 22.5, 22, 1.3), sh(WOOD, 0.35));
        P(poly(3, 5.5, 29, 5.5, 29, 11.5, 3, 11.5), RED);
        for (int k = 0; k < 5; k++) D(rect(5.6 + k * 5.2, 5.5, 2.6, 6), WHITE);
        for (int k = 0; k < 7; k++) P(circ(4.7 + k * 4.4, 11.6, 2.1), k % 2 == 0 ? RED : WHITE);
        hl(6, 14); hl(6, 15);
    }

    static void rankBadge(int c) {
        P(poly(6, 4, 26, 4, 26, 18, 16, 28, 6, 18), c);
        D(poly(8, 6, 24, 6, 24, 17.2, 16, 25.4, 8, 17.2), sh(c, -0.3));
        for (int k = 0; k < 3; k++) {
            double y = 8 + k * 5;
            D(poly(9.5, y + 2.5, 16, y - 1.5 + 2.5, 22.5, y + 2.5, 22.5, y + 5, 16, y + 1 + 2.5, 9.5, y + 5), k == 0 ? GOLD : sh(GOLD, 0.25));
        }
        sparkBig(27, 4, 0xFFFFFF);
        aura(c, 0.3);
    }

    static void house(int roof, int wall) {
        P(rect(20.5, 5, 3.4, 7), sh(roof, -0.25));                       // chimney
        P(rect(7, 14, 18, 13), wall);
        D(rect(7, 26, 18, 1), sh(wall, -0.35));
        P(rrect(13.5, 18.5, 5, 8.5, 2), WOOD);
        D(circ(17.2, 23, 0.6), GOLD);
        P(rect(8.8, 16.5, 3.4, 3.4), 0xFFE082);
        P(rect(19.8, 16.5, 3.4, 3.4), 0xFFE082);
        D(rect(10.2, 16.5, 0.6, 3.4), sh(wall, -0.4));
        D(rect(21.2, 16.5, 0.6, 3.4), sh(wall, -0.4));
        P(poly(16, 3.5, 29, 15, 26, 15, 16, 6.8, 6, 15, 3, 15), roof);
        P(poly(16, 6.8, 26, 15, 6, 15), sh(roof, 0.12));
        sparkBig(27, 4, 0xFFFFFF);
    }

    /** a gold shopping bag with a Credit star (the Store). */
    static void storeBag() {
        P(arc(16, 10, 5, 0, 180, 2), sh(GOLD, -0.3));
        P(poly(6, 9.5, 26, 9.5, 27.5, 27, 4.5, 27), GOLD);
        D(rect(6, 9.5, 20, 1.4), sh(GOLD, 0.45));
        D(rect(5, 23.5, 22, 1.2), GOLD_D);
        P(star(16, 17, 4, 5.8, 2, -90), WHITE, 0.4);
        D(circ(16, 17, 1.2), CREDIT);
        D(circ(11.3, 11.6, 0.9), GOLD_D); D(circ(20.7, 11.6, 0.9), GOLD_D);
        sparkBig(27, 4, 0xFFFFFF);
        spark(5, 6, YELLOW);
        aura(GOLD, 0.35);
    }

    /** a leather wallet with a green bill and a coin (Balances). */
    static void wallet() {
        P(rot(rrect(7, 5.5, 17, 9, 1), -8, 16, 10), 0x43A047);
        D(rot(circ(15.5, 10, 2.2), -8, 16, 10), 0xA5D6A7);
        P(rrect(4, 11, 24, 16, 3), 0x8D6E63);
        D(rect(4, 11, 24, 1.2), sh(0x8D6E63, 0.35));
        P(rrect(17, 15.5, 11, 7, 2.5), 0x6D4C41);
        P(circ(21.5, 19, 1.6), GOLD);
        D(rect(6, 24.5, 9, 0.8), sh(0x8D6E63, -0.3));
        coin(GOLD, GOLD_D, 9.5, 20, 3.6);
        sparkBig(27, 5, 0xFFFFFF);
    }

    /** a bobber on the water with a "!" (a fishing minigame was offered). */
    static void bobber() {
        P(lineB(14, 2.5, 14, 9, 0.9), 0xE0E0E0);
        P(rrect(12.8, 8, 2.4, 3, 1), 0x424242);
        P(circ(14, 16.5, 6.4), WHITE);
        D(and(circ(14, 16.5, 6.4), rect(0, 0, 32, 16.5)), 0xE53935);
        D(rect(7.6, 16, 12.8, 1.1), sh(0xE53935, -0.45));
        P(rrect(2.5, 22, 27, 6, 3), WATER);
        D(rect(2.5, 22, 27, 1.2), FOAM);
        D(rect(6, 25, 5, 0.9), sh(WATER, 0.35));
        D(rect(18, 26, 6, 0.9), sh(WATER, 0.35));
        P(rrect(24, 3.5, 3.2, 9, 1.4), YELLOW);
        P(circ(25.6, 15, 1.7), YELLOW);
        hl(13, 14); hl(14, 13);
        aura(YELLOW, 0.25);
    }

    static void afkMoon() {
        moon(0xFFE082);
        Shape z = add(rect(19, 3.5, 6, 1.6), rect(19, 9.2, 6, 1.6), lineB(24.2, 4.8, 19.8, 9.6, 1.6));
        P(z, WHITE);
        P(mv(scl(z, 0.6), 7.5, 7), sh(WHITE, -0.1));
    }

    static void islandGlyph() {
        P(and(ell(16, 22.5, 12.5, 6.5), rect(0, 22, 32, 10)), EARTH);
        P(ell(16, 22.3, 12.5, 2.8), LEAF);
        D(ell(16, 21.6, 12, 1.2), sh(LEAF, 0.35));
        P(lineB(16, 21, 17.5, 11, 2.4), WOOD);
        P(add(circ(17.5, 9, 5.6), circ(12.5, 11.5, 3.8), circ(22.5, 11.5, 3.8)), LEAF);
        D(circ(15.5, 7.5, 2.2), sh(LEAF, 0.3));
        D(circ(13, 12, 1), RED); D(circ(21, 12.8, 1), RED); D(circ(19, 7.5, 0.9), RED);
        P(rect(5.5, 24.5, 4, 4), 0x00B8D4);   // a little generator on the island's edge
        D(rect(6.5, 25.5, 2, 2), 0x84FFFF);
        sparkBig(27, 4, 0xFFFFFF);
    }

    /** the compass (warps tile, and the hotbar compass with a swinging needle when `item`). */
    static void compassRose(double needleDeg, boolean item) {
        P(ring(16, 3.2, 2.4, 1.1), GOLD);
        P(circ(16, 16.5, 12.4), GOLD);
        D(ring(16, 16.5, 12.4, 11), GOLD_D);
        D(circ(16, 16.5, 10.6), 0xF4EEDC);
        D(ring(16, 16.5, 10.6, 9.8), 0xD7CCB0);
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(k * 45);
            double r0 = k % 2 == 0 ? 7.2 : 8.4;
            D(line(16 + Math.cos(a) * r0, 16.5 + Math.sin(a) * r0, 16 + Math.cos(a) * 9.6, 16.5 + Math.sin(a) * 9.6, k % 2 == 0 ? 1.3 : 0.9), 0x8D6E63);
        }
        P(rot(poly(16, 7, 18.5, 16.5, 13.5, 16.5), needleDeg, 16, 16.5), 0xE53935);
        P(rot(poly(16, 26, 18.5, 16.5, 13.5, 16.5), needleDeg, 16, 16.5), 0xB0BEC5);
        P(circ(16, 16.5, 1.8), GOLD);
        hl(9, 9); hl(8, 10); hl(10, 8);
        if (item) {
            double ph = frames > 1 ? frame / (double) frames : 0;
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                int i = y * S + x;
                double sweep = ((x + y) / 48.0 - ph * 1.6 + 1.6) % 1.6;
                if (G[i] && sweep < 0.08) gl[i] = 0xFF000000 | mix(gl[i], 0xFFFFFF, 0.5);
            }
            aura(0x00E5FF, 0.3);
            sparkBig(27, 6, 0xFFFFFF);
        } else {
            sparkBig(26, 5, 0xFFFFFF);
        }
    }

    /** 22C: a round medal on a V ribbon with a white number on it. */
    static void medal(int ribbon, String n) {
        P(poly(9, 1, 14, 1, 18.5, 12, 14.5, 13), ribbon);
        P(poly(23, 1, 18, 1, 13.5, 12, 17.5, 13), sh(ribbon, -0.25));
        P(circ(16, 19.5, 9.4), GOLD);
        D(ring(16, 19.5, 9.4, 7.6), GOLD_D);
        D(circ(16, 19.5, 7.6), sh(ribbon, -0.35));
        D(arc(16, 19.5, 6.6, 100, 90, 1), sh(ribbon, 0.2));
        number(n, 16, 19.5, WHITE, sh(ribbon, -0.75));
        aura(ribbon, 0.3);
    }

    static final String[] DIGITS = {
            "111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001",
            "111100111001111", "111100111101111", "111001010010010", "111101111101111", "111101111001111"};

    /** 22C: draws a number in a 3x5 pixel font at 2x, centred on (cx, cy), with a 1px shadow (only on the glyph). */
    static void number(String n, double cx, double cy, int c, int shadow) {
        int sc = 2;
        int w = n.length() * 3 * sc + (n.length() - 1) * sc;
        int x0 = (int) Math.round(cx - w / 2.0), y0 = (int) Math.round(cy - 5 * sc / 2.0);
        for (int pass = 0; pass < 2; pass++) {
            for (int k = 0; k < n.length(); k++) {
                String bits = DIGITS[n.charAt(k) - '0'];
                for (int b = 0; b < 15; b++) {
                    if (bits.charAt(b) != '1') continue;
                    double x = x0 + k * 4 * sc + (b % 3) * sc, y = y0 + (b / 3) * sc;
                    if (pass == 0) D(rect(x + 1, y + 1, sc, sc), shadow);
                    else F(rect(x, y, sc, sc), c);
                }
            }
        }
    }

    /** 22A: draws a glyph scaled by k and centred on (cx, cy). */
    static void small(double k, double cx, double cy, Runnable r) {
        AffineTransform before = T;
        T = new AffineTransform();
        T.translate(cx, cy);
        T.scale(k, k);
        T.translate(-16, -16);
        try { r.run(); } finally { T = before; }
    }

    /** 22A: a round glass potion with a cork, a gold neck band and the reward's symbol in the liquid. */
    static void potionBottle(int liquid, Runnable symbol) {
        P(add(circ(16, 20, 9), rect(12.5, 6, 7, 7)), 0xCDEFF7, 0.45);
        P(and(circ(16, 20, 7.6), rect(0, 15.5, 32, 16)), liquid);
        D(rect(8, 15.5, 16, 1), sh(liquid, 0.45));
        P(rrect(11, 4.5, 10, 2.6, 1.2), SILVER);
        P(rect(12.5, 1.4, 7, 3.4), WOOD);
        D(rect(12.5, 1.4, 7, 1), sh(WOOD, 0.3));
        P(rect(12, 8, 8, 1.6), GOLD);
        hl(9, 17); hl(9, 18); hl(10, 15); hl(14, 9); hl(14, 10);
        symbol.run();
        px(20, 25, sh(liquid, 0.55)); px(12, 24, sh(liquid, 0.55)); px(21, 19, sh(liquid, 0.55));
        aura(liquid, 0.35);
        spark(25, 9, 0xFFFFFF);
    }

    /** 22A: a voucher ticket (notched sides) with a band in its colour around a deep field; shine = animated sweep. */
    static void voucherBg(int c, boolean shine) {
        Arrays.fill(bg, 0);
        double ph = frames > 1 ? frame / (double) frames : 0;
        boolean[] outer = M(sub(rrect(1, 5, 30, 22, 4), circ(1, 16, 2.8), circ(31, 16, 2.8)));
        boolean[] inner = M(rrect(4, 8, 24, 16, 3));
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int i = y * S + x;
            if (!outer[i]) continue;
            int col;
            if (inner[i]) {
                col = mix(sh(c, -0.5), sh(c, -0.85), (y - 8) / 16.0);
                double d = Math.hypot(x + 0.5 - 16, y + 0.5 - 15);
                col = sh(col, 0.16 * Math.max(0, 1 - d / 10));
                if (((x * 3 + y * 5) % 7) == 0) col = sh(col, -0.1);
            } else {
                boolean tl = !in(outer, x - 1, y) || !in(outer, x, y - 1);
                boolean br = !in(outer, x + 1, y) || !in(outer, x, y + 1);
                boolean innerEdge = in(inner, x + 1, y) || in(inner, x - 1, y) || in(inner, x, y + 1) || in(inner, x, y - 1);
                col = sh(c, 0.08 - 0.3 * (y / 31.0));
                if (shine) {
                    double sweep = ((x + y) / 60.0 - ph * 1.6 + 1.6) % 1.6;
                    if (sweep < 0.14) col = sh(col, 0.6);
                }
                if (tl) col = sh(c, 0.35);
                if (br) col = sh(c, -0.55);
                if (innerEdge) col = sh(c, -0.5);
                // perforation dots along the band
                if ((y == 6 || y == 25) && x % 3 == 0 && x > 4 && x < 28) col = sh(c, -0.3);
            }
            bg[i] = col;
        }
        gemStud(3.4, 6.4, sh(c, 0.3));
        gemStud(27.4, 6.4, sh(c, 0.3));
        gemStud(3.4, 24.4, sh(c, 0.3));
        gemStud(27.4, 24.4, sh(c, 0.3));
    }

    static void clover2() {
        P(quad(1.2, 24, 26, 25, 29, 27, 30), LEAF_D);
        for (int k = 0; k < 4; k++) {
            double ang = Math.toRadians(-135 + k * 90);
            P(circ(24 + Math.cos(ang) * 2.2, 23 + Math.sin(ang) * 2.2, 2), 0x5CE0A0);
        }
    }

    /** scale the drawn glyph about (cx, cy) by k, nearest-neighbour */
    static void shrinkGlyph(double k, double cx, double cy) {
        int[] g2 = new int[S * S];
        boolean[] G2 = new boolean[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int sx = (int) Math.floor((x + 0.5 - cx) / k + cx), sy = (int) Math.floor((y + 0.5 - cy) / k + cy);
            if (sx < 0 || sy < 0 || sx >= S || sy >= S || !G[sy * S + sx]) continue;
            g2[y * S + x] = gl[sy * S + sx];
            G2[y * S + x] = true;
        }
        System.arraycopy(g2, 0, gl, 0, S * S);
        System.arraycopy(G2, 0, G, 0, S * S);
        List<int[]> moved = new ArrayList<>();
        for (int[] s : sparks) moved.add(new int[]{(int) Math.round((s[0] - cx) * k + cx), (int) Math.round((s[1] - cy) * k + cy), s[2], s[3]});
        sparks.clear();
        sparks.addAll(moved);
    }

    static void ticket(int c) {
        Shape t = sub(rrect(2, 8, 28, 16, 3), circ(2, 16, 2.6), circ(30, 16, 2.6));
        P(t, c);
        D(rrect(5, 10.5, 22, 11, 2), sh(c, -0.25));
        D(rrect(6, 11.5, 20, 9, 2), sh(c, 0.15));
        for (int k = 0; k < 4; k++) D(rect(21.5, 11.5 + k * 2.4, 0.9, 1.3), sh(c, -0.4));
        P(star(13.5, 16, 5, 4.2, 1.8, -90), 0xFFFFFF, 0.5);
        spark(27, 6, 0xFFFFFF);
    }
    static void lever() {
        double ang = Math.sin(frame / 6.0 * Math.PI * 2) * 14;
        P(rrect(6, 17, 16, 12, 4), 0xB71C1C);
        D(rect(8, 19.5, 12, 1.4), 0xFFD54F);
        D(rect(8, 24.5, 12, 1.4), 0xFFD54F);
        for (int k = 0; k < 3; k++) P(rect(8.5 + k * 4, 21.3, 3, 3), WHITE, 0.4);
        px(10, 22, RED); px(14, 22, 0x4CAF50); px(18, 22, 0x2196F3);
        P(rot(lineB(24, 24, 24, 8, 1.8), ang, 24, 24), SILVER);
        P(rot(circ(24, 7, 2.8), ang, 24, 24), RED);
        P(rect(21.5, 22, 5, 4), IRON);
        hl(9, 18); hl(10, 18);
    }
    static void pointer(boolean down) {
        double bob = Math.sin(frame / 6.0 * Math.PI * 2) * 1.5;
        Shape s = down ? poly(8, 8 + bob, 24, 8 + bob, 16, 22 + bob) : poly(8, 24 - bob, 24, 24 - bob, 16, 10 - bob);
        P(s, 0xFFD54F);
        D(down ? poly(16, 8 + bob, 24, 8 + bob, 16, 22 + bob) : poly(16, 24 - bob, 24, 24 - bob, 16, 10 - bob), 0xF5A623);
        aura(0xFFD54F, 0.0);
    }
    static void bulb(int c, boolean on) {
        P(rect(13, 23, 6, 4), IRON);
        D(rect(13, 24.5, 6, 0.8), IRON_D);
        P(circ(16, 15, 8), on ? c : 0x3A3F4B, on ? 0.5 : 1);
        if (on) {
            D(circ(16, 15, 5), sh(c, 0.45));
            D(circ(16, 15, 2.4), 0xFFFFFF);
            aura(c, 0.0);
        } else {
            D(line(13, 16, 19, 16, 0.8), 0x6B7280);
        }
        hl(12, 10); hl(11, 11);
    }

    // ================================================================== 20B: pet menu pieces
    static void paw(int c) {
        P(add(ell(16, 20.5, 6.6, 5.6), ell(16, 23.5, 4.6, 3.4)), c);
        double[][] toes = {{8.6, 13.2}, {12.8, 8.6}, {19.2, 8.6}, {23.4, 13.2}};
        for (double[] t : toes) P(ell(t[0], t[1], 2.7, 3.1), sh(c, 0.06));
        D(ell(16, 21, 3.6, 2.6), sh(c, 0.28));
        hl(12, 18); hl(13, 17); hl(12, 7); hl(18, 7);
        aura(c, 0.25);
    }
    static void petSlots() {
        double[][] at = {{4.5, 4.5}, {17, 4.5}, {4.5, 17}, {17, 17}};
        int[] fill = {0x00E5FF, 0xB388FF, 0x69F0AE, -1};
        for (int i = 0; i < 4; i++) {
            double x = at[i][0], y = at[i][1];
            P(rrect(x, y, 10.5, 10.5, 4), 0x37474F);
            if (fill[i] < 0) D(add(rect(x + 4.6, y + 2.8, 1.4, 5), rect(x + 2.8, y + 4.6, 5, 1.4)), 0x69F0AE);
            else {
                D(rrect(x + 1.6, y + 1.6, 7.3, 7.3, 3), sh(fill[i], -0.35));
                D(circ(x + 5.25, y + 5.8, 2.2), fill[i]);
                D(circ(x + 3.5, y + 3.4, 0.9), fill[i]);
                D(circ(x + 7, y + 3.4, 0.9), fill[i]);
            }
        }
    }
    static void slotEmpty() {
        int g = 0x69F0AE;
        Shape frame = sub(rrect(4, 4, 24, 24, 8), rrect(6.6, 6.6, 18.8, 18.8, 5.5));
        frame = sub(frame, rect(13, 0, 6, 32), rect(0, 13, 32, 6));
        P(frame, g);
        P(add(rect(14.4, 9.5, 3.2, 13), rect(9.5, 14.4, 13, 3.2)), g);
        hl(6, 7); hl(7, 6);
    }
    static void padlock(int body, double cx, double cy, double s) {
        P(sub(arc(cx, cy - 3.2 * s, 4.2 * s, 0, 180, 2.2 * s), rect(0, cy - 3.2 * s + 0.5, 32, 32)), sh(body, 0.25));
        P(rect(cx - 5.3 * s, cy - 3.6 * s, 2.2 * s, 3 * s), sh(body, 0.25));
        P(rect(cx + 3.1 * s, cy - 3.6 * s, 2.2 * s, 3 * s), sh(body, 0.25));
        P(rrect(cx - 6.5 * s, cy - 1.2 * s, 13 * s, 10.5 * s, 3 * s), body);
        D(circ(cx, cy + 2.8 * s, 1.5 * s), sh(body, -0.7));
        D(rect(cx - 0.6 * s, cy + 3.2 * s, 1.2 * s, 3 * s), sh(body, -0.7));
    }
    static void lockedSlot(int socket, int lock) {
        P(rrect(3.5, 3.5, 25, 25, 8), socket, 0.6);
        D(rrect(5.5, 5.5, 21, 21, 6), sh(socket, -0.3));
        padlock(lock, 16, 15.5, 1.0);
        hl(10, 15);
    }
    static void bigArrow(boolean right, int c) {
        Shape a = poly(5, 12.5, 16, 12.5, 16, 6, 27, 16, 16, 26, 16, 19.5, 5, 19.5);
        if (!right) a = AffineTransform.getScaleInstance(-1, 1).createTransformedShape(mv(a, -32, 0));
        P(a, c);
        D(right ? rect(5, 12.5, 11, 2) : rect(16, 12.5, 11, 2), sh(c, 0.35));
    }
    static void backArrow() {
        int c = 0xFFD54F;
        P(arc(17, 17, 7.2, 90, -180, 3.4), c);
        P(rect(10, 22.5, 7.5, 3.4), c);
        P(rect(10, 8.1, 7.5, 3.4), c);
        P(poly(3.5, 9.8, 11, 3.5, 11, 16.1), sh(c, 0.1));
        hl(11, 23);
    }
    static void upArrow(double cx, double cy, int c) {
        P(poly(cx, cy - 6, cx + 5.5, cy, cx + 2.2, cy, cx + 2.2, cy + 5.5, cx - 2.2, cy + 5.5, cx - 2.2, cy, cx - 5.5, cy), c);
    }
    static void goldArrow() {
        P(poly(16, 3.5, 26.5, 14, 20.5, 14, 20.5, 27.5, 11.5, 27.5, 11.5, 14, 5.5, 14), GOLD);
        D(poly(16, 3.5, 16, 27.5, 11.5, 27.5, 11.5, 14, 5.5, 14), sh(GOLD, 0.2));
        D(rect(11.5, 19, 9, 1.4), GOLD_D);
        D(rect(11.5, 23, 9, 1.4), GOLD_D);
        sparkBig(26, 22, 0xFFFFFF);
        spark(6, 22, YELLOW);
        aura(GOLD, 0.35);
    }
    static void multiStar() {
        Shape s = star(16, 16.5, 5, 13, 5.6, -90);
        P(s, 0x00E5FF);
        D(and(s, rect(16, 0, 16, 32)), 0xB388FF);
        D(and(s, poly(0, 32, 32, 0, 32, 32)), sh(0xB388FF, -0.15));
        D(line(13, 14, 19, 20, 1.6), 0xFFFFFF);
        D(line(19, 14, 13, 20, 1.6), 0xFFFFFF);
        sparkBig(26, 5, 0xFFFFFF);
        aura(0x7C9CFF, 0.35);
    }
    static void anvil() {
        P(add(rrect(6, 11, 20, 4.4, 2), poly(2.5, 11, 6.5, 11, 6.5, 14)), IRON);
        P(rect(12, 15, 8, 5), IRON_D);
        P(poly(8, 26.5, 24, 26.5, 22, 20, 10, 20), IRON);
        D(rect(6, 11, 20, 1.2), sh(IRON, 0.4));
        P(rot(rrect(15.5, 1.5, 3, 9, 1), 35, 17, 6), WOOD);
        P(rot(rrect(11.5, 2.5, 11, 4, 1.2), 35, 17, 6), SILVER);
        sparkBig(25, 6, 0xFFD54F);
        spark(6, 7, ORANGE);
        spark(27, 13, YELLOW);
    }
    static void redX(int c) {
        Shape bar = rrect(13.8, 4, 4.4, 24, 2.2);
        P(add(rot(bar, 45, 16, 16), rot(bar, -45, 16, 16)), c);
        hl(9, 8); hl(8, 9);
    }
    static void check() {
        int c = 0x4CD964;
        P(poly(4.5, 17, 8.8, 12.8, 13.5, 17.5, 23.2, 7, 27.5, 11.2, 13.5, 26), c);
        D(poly(4.5, 17, 8.8, 12.8, 13.5, 17.5, 23.2, 7, 24, 7.8, 13.5, 19.5, 8.8, 14.8, 5.3, 17.8), sh(c, 0.3));
        aura(c, 0.25);
    }
    static void trash(int c) {
        P(sub(rrect(12.5, 3.5, 7, 4, 1.6), rect(14.3, 5.3, 3.4, 4)), sh(c, -0.1));
        P(rrect(6, 7, 20, 3.6, 1.4), c);
        P(poly(8, 11, 24, 11, 22.4, 28, 9.6, 28), c);
        for (int k = 0; k < 3; k++) D(rect(11.4 + k * 4, 13.5, 1.3, 12), sh(c, -0.45));
        D(rect(8, 11, 16, 1), sh(c, -0.3));
        hl(9, 12); hl(9, 13); hl(7, 8);
    }
    static void eraser() {
        P(rot(rrect(5, 10.5, 22, 11, 2.5), -32, 16, 16), 0xF48FB1);
        D(rot(rect(5, 10.5, 9, 11), -32, 16, 16), 0x64B5F6);
        D(rot(rect(14, 10.5, 1, 11), -32, 16, 16), 0xFFFFFF);
        sparkBig(7, 26, 0xFFFFFF);
        spark(13, 28, 0xE1F5FE);
    }
    static void belowMulti() {
        Shape s = star(10.5, 10.5, 5, 7.6, 3.2, -90);
        P(s, 0x00E5FF);
        D(and(s, rect(10.5, 0, 16, 32)), 0xB388FF);
        P(poly(21.5, 28.5, 13.5, 20, 18.5, 20, 18.5, 9, 24.5, 9, 24.5, 20, 29.5, 20), 0xFF7043);
        D(rect(18.5, 9, 2.2, 11), sh(0xFF7043, 0.3));
    }
    static void eggSelector() {
        P(ell(8.5, 11, 4, 5), 0xFF8A65);
        D(rect(4, 10, 9, 1.4), 0xFFE082);
        P(ell(16, 7.5, 4, 5), 0x4FC3F7);
        D(rect(11.5, 6.5, 9, 1.4), 0xFFFFFF);
        P(ell(23.5, 11, 4, 5), 0xB388FF);
        D(rect(19, 10, 9, 1.4), 0xE1BEE7);
        P(line(20, 21, 27, 28, 3.4), WOOD);
        P(circ(15, 18, 6), 0x9FD8F0, 0.4);
        P(ring(15, 18, 7.6, 5.8), SILVER);
        hl(11, 13); hl(12, 13); hl(11, 14);
    }
    static void hatchEgg(boolean on) {
        int shell = on ? CREAM : 0x9E9E9E;
        P(ell(16, 17.5, 8.6, 10.5), shell);
        if (on) {
            D(add(line(7.6, 16, 11, 13.5, 1.3), line(11, 13.5, 14, 17, 1.3), line(14, 17, 17.5, 13, 1.3), line(17.5, 13, 21, 16.5, 1.3), line(21, 16.5, 24.4, 14, 1.3)), 0x5D4037);
            D(ell(12.5, 21, 1.8, 2.2), 0x4FC3F7);
            D(ell(19.5, 22.5, 1.4, 1.8), 0xFF8A65);
            sparkBig(26, 6, 0xFFFFFF);
            spark(5, 8, YELLOW);
            spark(27, 25, 0xFFD54F);
            aura(0xFFD54F, 0.3);
        } else {
            D(rrect(11.8, 12.5, 3, 10, 1), DARK);
            D(rrect(17.2, 12.5, 3, 10, 1), DARK);
        }
        hl(11, 10); hl(12, 9);
    }
    static void unknownPet() {
        int c = 0x455A64;
        P(add(circ(16, 18, 9.5), circ(9, 9.5, 3.4), circ(23, 9.5, 3.4)), c, 0.6);
        int q = 0xE0E6EA;
        D(arc(16, 14.5, 3.6, 180, -240, 2.3), q);
        D(line(17.8, 17.3, 16, 20.2, 2.3), q);
        D(circ(16, 24, 1.5), q);
        hl(11, 12);
    }

    // ================================================================== 44: the textured menus' buttons
    // The buttons in the Perks, Enchants, compass, Pets, Rings and Selector menus that were still plain items:
    // abyssal:gui_<name>. The menu backgrounds themselves are drawn by GuiGen.java.
    static final String[] TIER_ROMAN = {"I", "II", "III", "IV", "V"};
    static final int[] TIER_TAB = {0x69F0AE, 0x40C4FF, 0xFFE45C, 0xFF9E40, 0xE040FB};

    static void guiIcons() throws IOException {
        List<String> made = new ArrayList<>();
        // ---- Perks: pity gauge (0-8 of 8 lit) and the "next roll is guaranteed" one
        for (int p = 0; p <= 8; p++) {
            final int prog = p;
            emit("gui_pity_" + p, 1, 1, () -> pityGauge(prog, false));
            made.add("gui_pity_" + p);
        }
        emit("gui_pity_ready", 8, 2, () -> pityGauge(8, true));
        emit("gui_perk_index", 1, 1, () -> {
            Arrays.fill(bg, 0);
            book(0x4527A0, 0xE1BEE7);
            small(0.46, 23, 21.5, () -> {
                P(rrect(8, 3, 16, 26, 4), GOLD);
                D(rrect(10, 5, 12, 22, 3), 0x7C4DFF);
                D(star(16, 16, 5, 5.6, 2.4, -90), WHITE);
            });
            spark(26, 5, 0xFFFFFF);
        });
        emit("gui_confirm", 1, 1, () -> { Arrays.fill(bg, 0); shieldCheck(); });
        emit("gui_roll_max", 8, 2, () -> { Arrays.fill(bg, 0); rollMax(); });
        emit("gui_anim_on", 6, 2, () -> { Arrays.fill(bg, 0); reelGlyph(true); });
        emit("gui_anim_off", 1, 1, () -> { Arrays.fill(bg, 0); reelGlyph(false); });
        made.addAll(List.of("gui_pity_ready", "gui_perk_index", "gui_confirm", "gui_roll_max", "gui_anim_on", "gui_anim_off"));

        // ---- Enchants: tier tabs (stone plaques with the numeral; the open tier glows), keys, abilities, perks, bell
        for (int t = 0; t < 5; t++) {
            final int ti = t;
            emit("gui_tier_" + (t + 1), 1, 1, () -> { plaqueBg(TIER_TAB[ti], false); roman(TIER_ROMAN[ti], 16, 16, 0xC9D3DA); });
            emit("gui_tier_" + (t + 1) + "_on", 8, 3, () -> { plaqueBg(TIER_TAB[ti], true); roman(TIER_ROMAN[ti], 16, 16, WHITE); aura(TIER_TAB[ti], 0.0); });
            made.add("gui_tier_" + (t + 1));
            made.add("gui_tier_" + (t + 1) + "_on");
        }
        emit("gui_keys", 1, 1, () -> { plaqueBg(GOLD, false); small(0.66, 16, 16, () -> key(0xD8B25A, 0x80DEEA)); });
        emit("gui_keys_on", 8, 3, () -> { plaqueBg(GOLD, true); small(0.66, 16, 16, () -> key(GOLD, 0x00E5FF)); });
        emit("gui_abilities", 1, 1, () -> { hexBadge(0x78909C); small(0.68, 16, 16, () -> bolt(0xFFB74D)); });
        emit("gui_perks", 1, 1, () -> { Arrays.fill(bg, 0); cardFan(); });
        emit("gui_bell_on", 8, 3, () -> { Arrays.fill(bg, 0); bellGlyph(true); });
        emit("gui_bell_off", 1, 1, () -> { Arrays.fill(bg, 0); bellGlyph(false); });
        made.addAll(List.of("gui_keys", "gui_keys_on", "gui_abilities", "gui_perks", "gui_bell_on", "gui_bell_off"));

        // ---- compass menu: the row labels (a round emblem in the row's colour) and the page dots
        Object[][] cats = {
                {"travel", CAT_TRAVEL, (Runnable) () -> compassRose(0, false)},
                {"island", CAT_ISLAND, (Runnable) IconGen::islandGlyph},
                {"tool", CAT_TOOL, (Runnable) () -> pickaxe(0x4DD0E1, WOOD)},
                {"progress", CAT_PROGRESS, (Runnable) () -> { P(star(16, 16.5, 5, 12, 5.2, -90), GOLD); D(star(16, 16.5, 5, 6, 2.6, -90), 0xFFF8E1); }},
                {"shop", CAT_SHOP, (Runnable) IconGen::storeBag},
                {"style", CAT_STYLE, (Runnable) () -> crown(GOLD, 0xFF5252)},
                {"help", CAT_HELP, (Runnable) IconGen::helpBubble},
                {"rings", CAT_RINGS, (Runnable) () -> ringGlyph(GOLD, () -> gemFacet(CAT_RINGS), CAT_RINGS)},
        };
        for (Object[] c : cats) {
            String name = "gui_cat_" + c[0];
            int col = (Integer) c[1];
            Runnable sym = (Runnable) c[2];
            emit(name, 1, 1, () -> { emblemBg(col); small(0.6, 16, 16, sym); });
            made.add(name);
        }
        emit("gui_dot_on", 8, 3, () -> {
            Arrays.fill(bg, 0);
            double pulse = 0.5 + 0.5 * Math.sin(frame / 8.0 * Math.PI * 2);
            P(circ(16, 16, 6.4), mix(0xB2F5FF, 0xFFFFFF, 0.3 * pulse));
            D(circ(16, 16, 4.2), mix(0x7FE9F5, 0xE0FFFF, 0.4 * pulse));
            hl(13, 13); hl(14, 12); hl(13, 14);
            aura(0x00E5FF, 0.45 + 0.25 * pulse);
            spark(23, 9, 0xFFFFFF);
        });
        emit("gui_dot_off", 1, 1, () -> {
            Arrays.fill(bg, 0);
            P(circ(16, 16, 4.6), 0x56636E);
            D(circ(16, 16, 2.8), 0x3B4650);
            hl(14, 14);
        });
        made.addAll(List.of("gui_dot_on", "gui_dot_off"));

        // ---- Selector: the "how to read this" key (a book with the three tile looks)
        emit("gui_selector_key", 1, 1, () -> {
            Arrays.fill(bg, 0);
            small(0.82, 12.5, 16.5, () -> book(0x00695C, 0x80CBC4));
            int[][] tiles = {{GOLD, 0x4CD964}, {0x3FE0D0, 0x0D3B4F}, {0x6B7280, 0x20262C}};
            for (int k = 0; k < 3; k++) {
                double y = 4.5 + k * 8.2;
                P(rrect(22, y, 7.5, 7.5, 2.4), tiles[k][0]);
                D(rrect(23.6, y + 1.6, 4.3, 4.3, 1.2), k == 0 ? 0x0D3B4F : tiles[k][1]);
                if (k == 0) D(line(24, y + 3.8, 25.4, y + 5.2, 1), tiles[k][1]);
                if (k == 2) D(rect(25, y + 3.2, 1.6, 2.4), 0xB0BEC5);
            }
        });
        made.add("gui_selector_key");
        for (String n : made) sheet.add(new String[]{n, "44 textured menus", n.substring(4)});
    }

    /** 44: a round emblem: a lit rim in c around a deep field. */
    static void emblemBg(int c) {
        Arrays.fill(bg, 0);
        boolean[] outer = M(circ(16, 16, 14.6));
        boolean[] inner = M(circ(16, 16, 11.6));
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int i = y * S + x;
            if (!outer[i]) continue;
            double dx = x + 0.5 - 16, dy = y + 0.5 - 16;
            int col;
            if (inner[i]) {
                col = mix(sh(c, -0.5), sh(c, -0.86), Math.max(0, Math.min(1, (y - 4) / 24.0)));
                col = sh(col, 0.2 * Math.max(0, 1 - Math.hypot(x + 0.5 - 12, y + 0.5 - 11) / 12));
                if (((x * 5 + y * 3) % 9) == 0) col = sh(col, -0.07);
                if (!in(inner, x - 1, y) || !in(inner, x, y - 1)) col = sh(col, -0.4);
            } else {
                double light = Math.cos(Math.atan2(dy, dx) - Math.toRadians(-135));
                col = sh(c, 0.05 + 0.32 * light);
                if (!in(outer, x + 1, y) || !in(outer, x - 1, y) || !in(outer, x, y + 1) || !in(outer, x, y - 1)) col = sh(c, -0.62);
            }
            bg[i] = col;
        }
        setBg(9, 5, sh(c, 0.85));
        setBg(8, 6, sh(c, 0.7));
    }

    /** 44: a stone plaque for the enchant tier tabs; on = the open tier (rim in its colour, a shine runs over it). */
    static void plaqueBg(int c, boolean on) {
        Arrays.fill(bg, 0);
        double ph = frames > 1 ? frame / (double) frames : 0;
        boolean[] outer = M(rrect(2, 3, 28, 26, 8));
        boolean[] inner = M(rrect(5, 6, 22, 20, 5));
        int rim = on ? c : mix(c, 0x5A646E, 0.6);
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int i = y * S + x;
            if (!outer[i]) continue;
            int col;
            double t = Math.max(0, Math.min(1, (y - 6) / 20.0));
            if (inner[i]) {
                col = on ? mix(sh(c, -0.58), sh(c, -0.86), t) : mix(0x26323C, 0x10171D, t);
                if (((x * 3 + y * 7) % 10) == 0) col = sh(col, -0.08);
                if (!in(inner, x - 1, y) || !in(inner, x, y - 1)) col = sh(col, -0.4);
                else if (!in(inner, x + 1, y) || !in(inner, x, y + 1)) col = sh(col, 0.12);
            } else {
                boolean tl = !in(outer, x - 1, y) || !in(outer, x, y - 1);
                boolean br = !in(outer, x + 1, y) || !in(outer, x, y + 1);
                col = sh(rim, 0.1 - 0.4 * (y / 31.0));
                if (on) {
                    double sweep = ((x + y) / 60.0 - ph * 1.6 + 1.6) % 1.6;
                    if (sweep < 0.14) col = sh(col, 0.6);
                }
                if (tl) col = sh(rim, 0.45);
                if (br) col = sh(rim, -0.62);
            }
            bg[i] = col;
        }
    }

    /** 44: Roman numerals I and V as serifed strokes, centred on (cx, cy), about 12px tall. */
    static void roman(String n, double cx, double cy, int c) {
        double gap = 1.0, w = 0;
        for (char ch : n.toCharArray()) w += (ch == 'V' ? 9 : 5) + gap;
        w -= gap;
        double x = cx - w / 2, y0 = cy - 6;
        Area all = new Area();
        for (char ch : n.toCharArray()) {
            if (ch == 'V') {
                all.add(new Area(poly(x, y0, x + 3, y0, x + 4.5, y0 + 7.5, x + 6, y0, x + 9, y0, x + 6, y0 + 12, x + 3, y0 + 12)));
                x += 9 + gap;
            } else {
                all.add(new Area(add(rect(x, y0, 5, 1.8), rect(x + 1.2, y0, 2.6, 12), rect(x, y0 + 10.2, 5, 1.8))));
                x += 5 + gap;
            }
        }
        P(all, c);
        hl((int) Math.round(cx - w / 2) + 1, (int) y0 + 1);
    }

    static void pityGauge(int prog, boolean ready) {
        emblemBg(ready ? 0xFFC83D : 0x7C4DFF);
        double ph = frames > 1 ? frame / (double) frames : 0;
        for (int k = 0; k < 8; k++) {
            boolean lit = k < prog;
            int c = ready ? mix(GOLD, 0xFFFFFF, 0.45 * Math.max(0, Math.cos((k / 8.0 - ph) * Math.PI * 2))) : lit ? 0xEA80FC : 0x3E3150;
            P(arc(16, 16, 13.1, 90 - k * 45 - 4, -37, 2.6), c, lit || ready ? 1.0 : 0.5);
        }
        small(0.52, 16, 16.2, () -> clover(ready ? 0x69F0AE : 0x5CE0A0));
        if (ready) {
            aura(GOLD, 0.35 + 0.25 * Math.sin(ph * Math.PI * 2));
            double a = ph * Math.PI * 2;
            sparkBig((int) Math.round(16 + Math.cos(a) * 10), (int) Math.round(16 + Math.sin(a) * 10), 0xFFF59D);
        }
    }

    static void shieldCheck() {
        Shape outer = poly(16, 3, 27, 7, 26, 17.5, 16, 29, 6, 17.5, 5, 7);
        Shape inner = poly(16, 6, 24.4, 9, 23.6, 17, 16, 25.8, 8.4, 17, 7.6, 9);
        P(outer, GOLD);
        P(inner, 0x3D6BFF);
        D(poly(16, 6, 16, 25.8, 8.4, 17, 7.6, 9), sh(0x3D6BFF, 0.15));
        small(0.5, 16, 15.6, () -> {
            int c = 0x7CFC9A;
            P(poly(4.5, 17, 8.8, 12.8, 13.5, 17.5, 23.2, 7, 27.5, 11.2, 13.5, 26), c);
        });
        hl(8, 8); hl(9, 8);
        aura(0x7CA3FF, 0.25);
    }

    static void rollMax() {
        double ph = frame / 8.0;
        P(circ(15, 17, 11), 0xEE4035);
        D(circ(15, 17, 8.6), WHITE);
        D(circ(15, 17, 6.2), 0xEE4035);
        D(circ(15, 17, 3.6), WHITE);
        D(circ(15, 17, 1.7), 0xEE4035);
        // an arrow in the bullseye
        P(line(15, 17, 26, 6, 1.6), WOOD);
        P(poly(24, 3, 29.5, 3, 29.5, 8.5, 27, 6.5, 26, 5), 0xB388FF);
        // MAX: two gold chevrons that pulse upward
        double bob = Math.sin(ph * Math.PI * 2) * 1.0;
        for (int k = 0; k < 2; k++) {
            double y = 25.5 - k * 4 + bob;
            P(poly(1.5, y, 6, y - 4.5, 10.5, y, 10.5, y + 2.4, 6, y - 2.1, 1.5, y + 2.4), GOLD);
        }
        aura(GOLD, 0.25);
        spark(28, 13, 0xFFFFFF);
    }

    static void reelGlyph(boolean on) {
        int body = on ? 0x7C4DFF : 0x5B636B;
        P(rrect(2.5, 6, 27, 20, 5), body);
        int[] sym = {0xEE4035, 0x4CD964, 0x40C4FF, GOLD};
        for (int k = 0; k < 3; k++) {
            double x = 5.5 + k * 7.4;
            Shape cell = rect(x, 9, 6.2, 14);
            D(cell, on ? CREAM : 0x9AA3AB);
            if (on) {
                double off = ((frame * 3 + k * 5) % 14);
                for (int s = -1; s <= 1; s++) {
                    double cy = 9 + off + s * 7;
                    D(and(poly(x + 3.1, cy - 2.4, x + 5.4, cy, x + 3.1, cy + 2.4, x + 0.8, cy), cell), sym[(k + s + 4) % 4]);
                }
                D(and(rect(x, 15.4, 6.2, 1), cell), sh(CREAM, -0.35));
            } else {
                D(circ(x + 3.1, 16, 1.6), 0x6B7280);
            }
        }
        D(rect(4, 15.5, 24, 1), on ? GOLD : 0x8E979F);
        if (on) { spark(27, 4, 0xFFFFFF); aura(0xB388FF, 0.2); }
        else P(line(6, 27, 26, 5, 2.6), RED);
    }

    static void cardFan() {
        int[] cols = {0x40C4FF, 0xE040FB, 0xFFD740};
        double[] ang = {-24, 0, 24};
        for (int k = 0; k < 3; k++) {
            double a = ang[k];
            P(rot(rrect(10, 4, 12, 19, 3), a, 16, 27), cols[k]);
            D(rot(rrect(11.7, 5.7, 8.6, 15.6, 2), a, 16, 27), sh(cols[k], -0.55));
            D(rot(star(16, 13.2, 5, 3.6, 1.5, -90), a, 16, 27), WHITE);
        }
        P(circ(16, 26.5, 2.2), GOLD);
        aura(0xB388FF, 0.3);
        sparkBig(26, 5, 0xFFFFFF);
    }

    static void bellGlyph(boolean on) {
        int c = on ? GOLD : 0x8E979F;
        Shape body = add(circ(16, 12.5, 6.2), poly(9.8, 12.5, 22.2, 12.5, 25, 22.5, 7, 22.5), rrect(5.5, 21.2, 21, 3.6, 1.8));
        P(rrect(14.4, 3.6, 3.2, 3.6, 1.2), sh(c, -0.15));
        P(body, c);
        D(rect(11.2, 12, 1.4, 8), sh(c, 0.45));
        D(rect(6.5, 22, 19, 0.9), sh(c, -0.35));
        P(circ(16, 27, 2.3), sh(c, -0.25));
        if (on) {
            double swing = Math.sin(frame / 8.0 * Math.PI * 2);
            int w = mix(0xFFF59D, 0xFFFFFF, 0.3);
            P(arc(16, 15, 12.6 + swing * 0.6, -22, 44, 1.3), w, 0.6);
            P(arc(16, 15, 12.6 + swing * 0.6, 158, 44, 1.3), w, 0.6);
            aura(GOLD, 0.3);
        } else {
            P(line(6, 27, 26, 5, 2.6), RED);
        }
    }

    // ================================================================== preview sheet
    static void preview(Path dir) throws IOException {
        Files.createDirectories(dir);
        Map<String, List<String[]>> groups = new LinkedHashMap<>();
        for (String[] s : sheet) groups.computeIfAbsent(s[1], k -> new ArrayList<>()).add(s);
        int idx = 0;
        for (var g : groups.entrySet()) {
            List<String[]> list = g.getValue();
            int cols = 9, cell = 140, z = 4;
            int rows = (list.size() + cols - 1) / cols;
            BufferedImage img = new BufferedImage(cols * cell, rows * cell + 30, BufferedImage.TYPE_INT_RGB);
            Graphics2D gr = img.createGraphics();
            gr.setColor(new Color(0x1E1F26));
            gr.fillRect(0, 0, img.getWidth(), img.getHeight());
            gr.setColor(Color.WHITE);
            gr.setFont(new Font("SansSerif", Font.BOLD, 16));
            gr.drawString(g.getKey(), 8, 20);
            gr.setFont(new Font("SansSerif", Font.PLAIN, 11));
            for (int i = 0; i < list.size(); i++) {
                int x = (i % cols) * cell, y = 30 + (i / cols) * cell;
                gr.setColor(new Color(0x8B8B8B));
                gr.fillRect(x + 6, y + 2, 128, 128);
                gr.setColor(new Color(0x373737));
                gr.fillRect(x + 6, y + 2, 128, 2);
                gr.fillRect(x + 6, y + 2, 2, 128);
                BufferedImage icon = firstFrames.get(list.get(i)[0]);
                gr.drawImage(icon, x + 6, y + 2, 128, 128, null);
                gr.setColor(Color.WHITE);
                gr.drawString(list.get(i)[2], x + 6, y + 136);
            }
            gr.dispose();
            ImageIO.write(img, "png", dir.resolve("icons" + (++idx) + ".png").toFile());
        }
    }
}
