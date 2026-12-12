package com.ascendinggens.art;

import java.awt.*;
import java.awt.geom.*;
import java.util.HashMap;
import java.util.Map;

/**
 * "Ascendant": the original AscendingGens display typeface (capitals, digits, a little punctuation). High-contrast
 * engraved serif: heavy stems, hairline bars, stressed bowls and sharp wedge serifs, with a slight upward flare on the
 * terminals, like a brush lifting off. Every letter is built here from strokes; no font file is involved.
 *
 * Units: cap height {@link #CAP} = 14, y grows downward, baseline at 14. A glyph's shape spans x 0..advance.
 */
public final class Typeface {

    public static final double CAP = 14;
    /** heavy stem, light stem, hairline, serif slab */
    static final double T = 2.35, M = 1.45, H = 0.85, S = 0.7;

    public record Glyph(Shape shape, double advance) {}

    private static final Map<Character, Glyph> GLYPHS = new HashMap<>();

    private Typeface() {}

    public static Glyph glyph(char c) {
        char u = Character.toUpperCase(c);
        return GLYPHS.computeIfAbsent(u, Typeface::build);
    }

    /** The outline of a whole line of text at cap height {@code cap}, starting at (x, baselineY). */
    public static Shape text(String s, double x, double baselineY, double cap, double tracking) {
        Area all = new Area();
        double k = cap / CAP, pen = x;
        for (char c : s.toCharArray()) {
            Glyph g = glyph(c);
            AffineTransform t = new AffineTransform();
            t.translate(pen, baselineY - cap);
            t.scale(k, k);
            all.add(new Area(t.createTransformedShape(g.shape())));
            pen += (g.advance() + tracking) * k;
        }
        return all;
    }

    /** Width of a line of text (no tracking after the last letter). */
    public static double width(String s, double cap, double tracking) {
        double k = cap / CAP, w = 0;
        for (int i = 0; i < s.length(); i++) {
            w += glyph(s.charAt(i)).advance() * k;
            if (i < s.length() - 1) w += tracking * k;
        }
        return w;
    }

    // ================================================================== primitives
    static Shape rect(double x, double y, double w, double h) { return new Rectangle2D.Double(x, y, w, h); }

    /** a vertical stem, top y0 to bottom y1, left edge x */
    static Shape stem(double x, double y0, double y1, double w) { return rect(x, y0, w, y1 - y0); }

    /** a horizontal bar */
    static Shape bar(double x0, double x1, double y, double th) { return rect(x0, y - th / 2, x1 - x0, th); }

    /** a diagonal with a horizontal thickness w (how a broad pen makes it) */
    static Shape diag(double x0, double y0, double x1, double y1, double w) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x0 - w / 2, y0); p.lineTo(x0 + w / 2, y0); p.lineTo(x1 + w / 2, y1); p.lineTo(x1 - w / 2, y1);
        p.closePath();
        return p;
    }

    /**
     * A wedge serif on a stem end: a thin slab of length {@code len} each side of centre x, at the top (down=false)
     * or the baseline, with curved brackets blending into the stem. The outer tips flare a touch upward/downward.
     */
    static Shape serif(double cx, double y, double stemW, double left, double right, boolean top) {
        double dir = top ? 1 : -1;               // into the letter
        double y0 = y, y1 = y + dir * S;
        Path2D.Double p = new Path2D.Double();
        double l = cx - stemW / 2 - left, r = cx + stemW / 2 + right, br = 1.5;
        p.moveTo(l, y0 - dir * 0.12);                                // flared tip
        p.lineTo(r, y0 - dir * 0.12);
        p.lineTo(r, y1);
        p.quadTo(cx + stemW / 2, y1, cx + stemW / 2, y1 + dir * br); // bracket
        p.lineTo(cx - stemW / 2, y1 + dir * br);
        p.quadTo(cx - stemW / 2, y1, l, y1);
        p.closePath();
        return p;
    }

    /** a stressed ring: outer ellipse minus an inner one thinner at top/bottom (thin) than at the sides (side) */
    static Area bowl(double x0, double y0, double x1, double y1, double side, double thin) {
        Area a = new Area(new Ellipse2D.Double(x0, y0, x1 - x0, y1 - y0));
        a.subtract(new Area(new Ellipse2D.Double(x0 + side, y0 + thin, x1 - x0 - 2 * side, y1 - y0 - 2 * thin)));
        return a;
    }

    /** a D-shaped bowl attached to a stem at x0: straight top/bottom hairlines, a round heavy right side */
    static Area dbowl(double x0, double y0, double x1, double y1, double side, double thin) {
        double h = y1 - y0, rx = Math.min(h * 0.55, (x1 - x0) * 0.75);
        Area out = new Area(rect(x0, y0, x1 - x0 - rx, h));
        out.add(new Area(new Ellipse2D.Double(x1 - 2 * rx, y0, 2 * rx, h)));
        double ih = h - 2 * thin, irx = Math.max(0.5, rx - side);
        Area in = new Area(rect(x0 - 1, y0 + thin, x1 - side - x0 - irx + 1, ih));
        in.add(new Area(new Ellipse2D.Double(x1 - side - 2 * irx, y0 + thin, 2 * irx, ih)));
        out.subtract(in);
        out.intersect(new Area(rect(x0, y0 - 1, x1 - x0 + 1, h + 2)));   // never poke out left of the stem
        return out;
    }

    /** removes the wedge of a shape between two angles (degrees, 0 = right, counter-clockwise, y up) around (cx, cy) */
    static void cut(Area a, double cx, double cy, double fromDeg, double toDeg) {
        Arc2D.Double wedge = new Arc2D.Double(cx - 40, cy - 40, 80, 80, fromDeg, toDeg - fromDeg, Arc2D.PIE);
        a.subtract(new Area(wedge));
    }

    /** a small vertical beak serif hanging from a bar end (down = into the letter) */
    static Shape beak(double x, double y, double len, boolean down) {
        Path2D.Double p = new Path2D.Double();
        double d = down ? 1 : -1;
        p.moveTo(x - 0.75, y); p.lineTo(x + 0.15, y); p.lineTo(x + 0.25, y + d * len); p.quadTo(x - 0.4, y + d * len * 0.55, x - 0.75, y);
        p.closePath();
        return p;
    }

    static Area of(Shape... parts) {
        Area a = new Area();
        for (Shape s : parts) a.add(new Area(s));
        return a;
    }

    // ================================================================== letters
    private static Glyph build(char c) {
        final double B = CAP, TOP = 0;
        return switch (c) {
            case 'A' -> new Glyph(of(
                    diag(5.1, TOP, 1.4, B, H + 0.35), diag(5.7, TOP, 9.9, B, T + 0.2),
                    poly(4.6, TOP, 6.7, TOP, 6.1, 1.6, 5.0, 1.6),
                    bar(3.0, 8.2, 9.6, H),
                    serif(1.4, B, 0.9, 1.0, 1.0, false), serif(9.9, B, 1.6, 1.0, 1.2, false)), 11.2);
            case 'B' -> new Glyph(of(stem(1.1, TOP, B, T), dbowl(1.1 + T - 0.1, TOP, 8.4, 6.9, T * 0.9, H),
                    dbowl(1.1 + T - 0.1, 6.9 - H, 9.3, B, T, H + 0.15),
                    bar(0.2, 1.2, H / 2 + 0.05, H), bar(0.2, 1.2, B - (H + 0.15) / 2, H + 0.15)), 10.2);
            case 'C' -> {
                Area a = bowl(0.6, -0.25, 11.0, B + 0.25, T, H);
                cut(a, 5.8, 7, -38, 36);
                a.add(new Area(beak(10.15, 0.35, 3.4, true)));
                a.add(new Area(beak(10.25, B - 0.35, 2.4, false)));
                yield new Glyph(a, 11.4);
            }
            case 'D' -> new Glyph(of(stem(1.1, TOP, B, T), dbowl(1.1 + T - 0.1, TOP, 11.2, B, T + 0.2, H),
                    bar(0.2, 1.2, H / 2, H), bar(0.2, 1.2, B - H / 2, H)), 12.0);
            case 'E' -> new Glyph(of(stem(1.1, TOP, B, T), bar(1.1, 8.9, H / 2 + 0.05, H + 0.1), bar(1.1, 7.6, 6.9, H),
                    bar(1.1, 9.4, B - (H + 0.1) / 2, H + 0.1), beak(8.9, H, 2.8, true), beak(9.4, B - H, 2.8, false),
                    beak(7.6, 6.9 - H / 2, 1.0, false), beak(7.6, 6.9 + H / 2, 1.0, true),
                    bar(0.2, 1.2, H / 2 + 0.05, H + 0.1), bar(0.2, 1.2, B - (H + 0.1) / 2, H + 0.1)), 10.0);
            case 'F' -> new Glyph(of(stem(1.1, TOP, B, T), bar(1.1, 8.9, H / 2 + 0.05, H + 0.1), bar(1.1, 7.4, 7.2, H),
                    beak(8.9, H, 2.8, true), beak(7.4, 7.2 - H / 2, 1.0, false), beak(7.4, 7.2 + H / 2, 1.0, true),
                    bar(0.2, 1.2, H / 2 + 0.05, H + 0.1), serif(1.1 + T / 2, B, T, 1.0, 1.4, false)), 9.4);
            case 'G' -> {
                Area a = bowl(0.6, -0.25, 11.2, B + 0.25, T, H);
                cut(a, 5.9, 7, -10, 38);
                a.add(new Area(beak(10.3, 0.35, 3.4, true)));
                a.add(new Area(stem(9.0, 7.6, B - 0.3, T * 0.95)));
                a.add(new Area(bar(7.0, 11.6, 7.6 + 0.4, H)));
                yield new Glyph(a, 11.8);
            }
            case 'H' -> new Glyph(of(stem(1.1, TOP, B, T), stem(9.0, TOP, B, T), bar(1.1, 9.5, 6.9, H),
                    serif(1.1 + T / 2, TOP, T, 1.0, 1.0, true), serif(1.1 + T / 2, B, T, 1.0, 1.0, false),
                    serif(9.0 + T / 2, TOP, T, 1.0, 1.0, true), serif(9.0 + T / 2, B, T, 1.0, 1.0, false)), 12.4);
            case 'I' -> new Glyph(of(stem(1.4, TOP, B, T), serif(1.4 + T / 2, TOP, T, 1.1, 1.1, true),
                    serif(1.4 + T / 2, B, T, 1.1, 1.1, false)), 5.2);
            case 'J' -> {
                Area a = of(stem(5.4, TOP, 9.6, T), serif(5.4 + T / 2, TOP, T, 1.3, 1.0, true));
                Area hook = bowl(0.9, 5.2, 5.4 + T, B + 0.2, T * 0.85, H + 0.1);
                hook.intersect(new Area(rect(0, 9.6, 12, 8)));
                a.add(hook);
                a.add(new Area(new Ellipse2D.Double(0.4, 9.6, 2.4, 2.4)));
                yield new Glyph(a, 8.6);
            }
            case 'K' -> new Glyph(of(stem(1.1, TOP, B, T), diag(9.4, TOP, 3.3, 8.6, H + 0.3), diag(5.2, 6.0, 10.0, B, T),
                    serif(1.1 + T / 2, TOP, T, 1.0, 1.0, true), serif(1.1 + T / 2, B, T, 1.0, 1.0, false),
                    bar(8.0, 10.9, H / 2, H), serif(10.0, B, 1.6, 0.9, 1.1, false)), 11.4);
            case 'L' -> new Glyph(of(stem(1.1, TOP, B, T), bar(1.1, 9.0, B - (H + 0.1) / 2, H + 0.1),
                    beak(9.0, B - H, 3.2, false), serif(1.1 + T / 2, TOP, T, 1.0, 1.2, true),
                    bar(0.2, 1.2, B - (H + 0.1) / 2, H + 0.1)), 9.6);
            case 'M' -> new Glyph(of(stem(1.2, 0.2, B, H + 0.3), diag(1.9, TOP, 7.0, B, T), diag(7.0, B, 12.0, TOP, H + 0.3),
                    stem(11.5, TOP, B, T), serif(1.6, B, 1.2, 1.0, 1.0, false), serif(11.5 + T / 2, B, T, 1.0, 1.0, false),
                    serif(11.5 + T / 2, TOP, T, 0.2, 1.0, true), bar(0.4, 2.6, H / 2, H)), 14.6);
            case 'N' -> new Glyph(of(stem(1.2, 0.2, B, H + 0.3), diag(2.0, TOP, 9.6, B + 0.1, T), stem(9.3, TOP, B, H + 0.3),
                    serif(1.6, B, 1.2, 1.0, 1.0, false), serif(9.7, TOP, 1.2, 1.0, 1.0, true), bar(0.3, 2.6, H / 2, H)), 11.4);
            case 'O' -> new Glyph(bowl(0.6, -0.25, 11.6, B + 0.25, T + 0.1, H), 12.2);
            case 'P' -> new Glyph(of(stem(1.1, TOP, B, T), dbowl(1.1 + T - 0.1, TOP, 9.4, 7.8, T, H),
                    bar(0.2, 1.2, H / 2, H), serif(1.1 + T / 2, B, T, 1.0, 1.2, false)), 10.0);
            case 'Q' -> new Glyph(of(bowl(0.6, -0.25, 11.6, B + 0.25, T + 0.1, H),
                    poly(6.0, 11.6, 7.6, 11.6, 11.8, 16.4, 10.4, 16.6)), 12.2);
            case 'R' -> new Glyph(of(stem(1.1, TOP, B, T), dbowl(1.1 + T - 0.1, TOP, 9.4, 7.6, T, H),
                    diag(6.0, 7.2, 9.9, B, T), bar(0.2, 1.2, H / 2, H), serif(1.1 + T / 2, B, T, 1.0, 1.2, false),
                    serif(9.9, B, 1.6, 0.6, 1.1, false)), 11.0);
            case 'S' -> new Glyph(sLetter(), 9.4);
            case 'T' -> new Glyph(of(bar(0.4, 10.6, H / 2 + 0.05, H + 0.1), stem(5.5 - T / 2, TOP, B, T),
                    beak(1.15, H, 2.8, true), beak(10.6, H, 2.8, true), serif(5.5, B, T, 1.2, 1.2, false)), 11.0);
            case 'U' -> {
                Area a = of(stem(1.1, TOP, 9.2, T), stem(9.6, TOP, 9.2, H + 0.3),
                        serif(1.1 + T / 2, TOP, T, 1.0, 1.0, true), serif(10.0, TOP, 1.2, 1.0, 1.0, true));
                Area cup = bowl(1.1, 4.2, 9.6 + H + 0.3, B + 0.25, T * 0.95, H + 0.1);
                cup.intersect(new Area(rect(0, 9.2, 14, 8)));
                a.add(cup);
                yield new Glyph(a, 11.8);
            }
            case 'V' -> new Glyph(of(diag(1.4, TOP, 5.5, B, T + 0.1), diag(9.8, TOP, 5.9, B, H + 0.35),
                    poly(4.6, B, 6.6, B, 6.1, B - 1.4, 5.0, B - 1.4),
                    serif(1.4, TOP, 1.6, 1.0, 1.0, true), serif(9.8, TOP, 1.2, 1.0, 1.0, true)), 11.2);
            case 'W' -> new Glyph(of(diag(1.2, TOP, 4.4, B, T), diag(7.6, TOP, 4.8, B, H + 0.3),
                    diag(7.6, TOP, 10.8, B, T), diag(14.0, TOP, 11.2, B, H + 0.3),
                    serif(1.2, TOP, 1.6, 1.0, 0.8, true), serif(14.0, TOP, 1.2, 0.8, 1.0, true)), 15.2);
            case 'X' -> new Glyph(of(diag(1.6, TOP, 9.6, B, T), diag(9.4, TOP, 1.8, B, H + 0.3),
                    serif(1.6, TOP, 1.6, 1.0, 1.0, true), serif(9.4, TOP, 1.2, 1.0, 1.0, true),
                    serif(1.8, B, 1.2, 1.0, 1.0, false), serif(9.6, B, 1.6, 1.0, 1.0, false)), 11.2);
            case 'Y' -> new Glyph(of(diag(1.4, TOP, 5.5, 7.4, T), diag(9.8, TOP, 5.6, 7.4, H + 0.35),
                    stem(5.55 - T / 2, 7.0, B, T), serif(1.4, TOP, 1.6, 1.0, 1.0, true),
                    serif(9.8, TOP, 1.2, 1.0, 1.0, true), serif(5.55, B, T, 1.2, 1.2, false)), 11.2);
            case 'Z' -> new Glyph(of(bar(1.0, 9.4, H / 2 + 0.05, H + 0.1), diag(8.6, H, 1.6, B - H, T),
                    bar(0.8, 9.8, B - (H + 0.1) / 2, H + 0.1), beak(1.35, H, 2.6, true), beak(9.8, B - H, 3.0, false)), 10.6);
            case '0' -> new Glyph(bowl(0.6, -0.1, 9.0, B + 0.1, T - 0.1, H + 0.1), 9.6);
            case '1' -> new Glyph(of(stem(3.4, TOP, B, T), poly(3.5, 0.1, 3.5, 2.4, 0.8, 3.6, 0.8, 2.8),
                    serif(3.4 + T / 2, B, T, 1.6, 1.6, false)), 7.6);
            case '2' -> {
                Area a = bowl(0.8, -0.1, 8.8, 9.4, T * 0.9, H);
                a.intersect(new Area(rect(0, -1, 12, 5.6)));
                a.add(new Area(diag(7.6, 3.6, 1.6, B - H, T * 0.9)));
                a.add(new Area(bar(0.8, 9.0, B - (H + 0.1) / 2, H + 0.1)));
                a.add(new Area(beak(9.0, B - H, 2.4, false)));
                yield new Glyph(a, 9.8);
            }
            case '3' -> {
                Area top = bowl(1.2, -0.1, 8.4, 7.2, T * 0.85, H);
                cut(top, 4.8, 3.5, 130, 230);
                Area bot = bowl(0.8, 6.4, 9.0, B + 0.1, T, H);
                cut(bot, 4.9, 10.25, 130, 230);
                top.add(bot);
                yield new Glyph(top, 9.8);
            }
            case '4' -> new Glyph(of(stem(6.4, TOP, B, T), diag(6.6, 0.2, 0.8, 10.2, H + 0.3), bar(0.6, 10.0, 10.0, H + 0.1),
                    serif(6.4 + T / 2, B, T, 1.2, 1.2, false)), 10.4);
            case '5' -> {
                Area bot = bowl(0.6, 4.6, 9.0, B + 0.1, T, H);
                cut(bot, 4.8, 9.4, 100, 200);
                yield new Glyph(of(bot, stem(1.4, TOP, 5.6, T * 0.8), bar(1.4, 8.6, H / 2 + 0.05, H + 0.1),
                        beak(8.6, H, 2.2, true)), 9.8);
            }
            case '6' -> {
                Area a = bowl(0.7, 5.0, 9.1, B + 0.1, T, H);
                Area arc = bowl(0.7, -0.1, 12.0, 20.0, T, H);
                arc.intersect(new Area(rect(0, -1, 7.0, 10)));
                a.add(arc);
                yield new Glyph(a, 9.8);
            }
            case '7' -> new Glyph(of(bar(0.8, 9.4, H / 2 + 0.05, H + 0.1), diag(9.0, H, 3.8, B, T), beak(1.15, H, 2.6, true)), 9.8);
            case '8' -> new Glyph(of(bowl(1.3, -0.1, 8.5, 6.9, T * 0.8, H), bowl(0.8, 6.2, 9.0, B + 0.1, T, H)), 9.8);
            case '9' -> {
                Area a = bowl(0.7, -0.1, 9.1, 9.0, T, H);
                Area arc = bowl(-2.2, -6.0, 9.1, B + 0.1, T, H);
                arc.intersect(new Area(rect(2.8, 4.5, 8, 12)));
                a.add(arc);
                yield new Glyph(a, 9.8);
            }
            case '-' -> new Glyph(bar(0.6, 5.0, 8.4, H + 0.4), 5.6);
            case '·', '.' -> new Glyph(new Ellipse2D.Double(0.8, c == '.' ? B - 2.2 : 6.4, 2.2, 2.2), 3.8);
            case '\'' -> new Glyph(poly(1.0, 0, 2.8, 0, 2.0, 4.2, 1.4, 4.2), 3.8);
            case ',' -> new Glyph(poly(1.2, B - 2.2, 3.0, B - 2.2, 2.0, B + 2.2, 1.2, B + 2.2), 4.0);
            case '!' -> new Glyph(of(poly(0.9, 0, 3.1, 0, 2.4, 10.4, 1.6, 10.4), new Ellipse2D.Double(0.9, B - 2.2, 2.2, 2.2)), 4.0);
            case ':' -> new Glyph(of(new Ellipse2D.Double(0.8, 4.0, 2.2, 2.2), new Ellipse2D.Double(0.8, B - 2.2, 2.2, 2.2)), 3.8);
            case '/' -> new Glyph(diag(6.2, -0.5, 0.8, B + 0.5, H + 0.4), 7.0);
            case ' ' -> new Glyph(new Area(), 4.6);
            default -> new Glyph(of(rect(0.8, 0, 7.4, B)), 9.0); // visible placeholder: missing glyph
        };
    }

    /** S: a stroked double curve, hairline at the ends, heavy through the spine, with beak terminals. */
    private static Area sLetter() {
        Path2D.Double spine = new Path2D.Double();
        spine.moveTo(8.0, 2.4);
        spine.curveTo(6.8, -0.3, 1.0, -0.2, 1.3, 3.4);
        spine.curveTo(1.6, 6.4, 7.6, 6.6, 8.0, 10.2);
        spine.curveTo(8.4, 14.6, 1.8, 14.6, 0.9, 11.4);
        Area a = new Area(new BasicStroke((float) (H + 0.15), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND).createStrokedShape(spine));
        // the heavy middle: a second, thicker stroke over the middle third of the curve only
        Path2D.Double mid = new Path2D.Double();
        mid.moveTo(1.5, 4.0);
        mid.curveTo(2.4, 6.4, 7.4, 6.8, 7.9, 9.6);
        a.add(new Area(new BasicStroke((float) T, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(mid)));
        a.add(new Area(beak(8.15, 0.3, 3.0, true)));
        a.add(new Area(beak(1.05, B() - 0.3, 3.2, false)));
        return a;
    }

    private static double B() { return CAP; }

    static Shape poly(double... xy) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
        p.closePath();
        return p;
    }
}
